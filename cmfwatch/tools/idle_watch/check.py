"""Offline, version-specific CMF Watch Pro 2 firmware experiments. Requires unicorn 2.1.4."""

import hashlib
import subprocess
import tempfile
from pathlib import Path
from struct import pack, unpack
from uuid import UUID

from unicorn import Uc, UC_ARCH_ARM, UC_MODE_THUMB, UC_MODE_MCLASS, UC_HOOK_CODE
from unicorn.arm_const import (
    UC_ARM_REG_R0, UC_ARM_REG_LR, UC_ARM_REG_PC, UC_ARM_REG_SP, UC_CPU_ARM_CORTEX_M33,
)

APP = Path(__file__).resolve().parents[2] / "firmware/TEMP/raw/app.bin"
ROM = 0x10000000
RAM = 0x38000000
CTX, RECORD, TEXT, MSG = (RAM + i for i in (0x71000, 0x72000, 0x73000, 0x74000))
LOGGER = 0x38037E74
HFP = 0x38013A88


class Watch:
    def __init__(self):
        data = APP.read_bytes()
        if hashlib.sha256(data).hexdigest() != "30e7978c39d8fb79b825c7ebf69b4377d214e9cc6739a52f06dbb5ff7f13b490":
            raise ValueError("Expected the extracted JX402 1.0.0.73 application")
        self.cpu = cpu = Uc(UC_ARCH_ARM, UC_MODE_THUMB | UC_MODE_MCLASS)
        cpu.ctl_set_cpu_model(UC_CPU_ARM_CORTEX_M33)
        cpu.mem_map(ROM, 0x260000)
        cpu.mem_write(ROM, data)
        cpu.mem_map(RAM, 0x80000)
        cpu.mem_write(RAM + 0xa78, data[0x25630f:0x25630f + 0x3b2c])
        self.read = lambda addr, n: bytes(cpu.mem_read(addr, n))
        self.write = cpu.mem_write
        self.stubs = {
            0x101ba1ae: self.snprintf, 0x101aa780: self.snprintf,
            0x101bf3b2: lambda dst, c, n: self.write(dst, bytes([c]) * n) or dst,
            0x101bf3aa: lambda dst, src, n: self.write(dst, self.read(src, n)) or dst,
            0x100f96c0: lambda *_: 1234,  # synthetic clock
            0x101be218: None, 0x10199df4: None,  # locks
            0x1019c2a4: None,  # timer registration
            0x101ce8e6: None, 0x101ce9da: None, 0x1014d2f8: None,  # other log sinks
        }
        cpu.hook_add(UC_HOOK_CODE, self.hook)

    def cstr(self, addr):
        return self.read(addr, 128).split(b"\x00")[0]

    def snprintf(self, dst, size, fmt):
        fmt = self.cstr(fmt)
        args = [self.cpu.reg_read(UC_ARM_REG_R0 + 3)]
        sp = self.cpu.reg_read(UC_ARM_REG_SP)
        args.extend(self.word(sp + i*4) for i in range(fmt.count(b"%") - 1))
        if b"%s" in fmt:
            args[1] = self.cstr(args[1])
        text = fmt % tuple(args)
        assert len(text) < size
        self.write(dst, text + b"\0")
        return len(text)

    def hook(self, cpu, pc, size, context):
        if pc in self.stubs:
            fn = self.stubs[pc]
            args = [cpu.reg_read(UC_ARM_REG_R0 + i) for i in range(3)]
            result = fn(*args) if fn else 0
            cpu.reg_write(UC_ARM_REG_R0, result or 0)
            cpu.reg_write(UC_ARM_REG_PC, cpu.reg_read(UC_ARM_REG_LR))

    def run(self, entry, *args, stop=ROM):
        cpu = self.cpu
        for i, arg in enumerate(args):
            cpu.reg_write(UC_ARM_REG_R0 + i, arg)
        cpu.reg_write(UC_ARM_REG_SP, RAM + 0x7ff00)
        cpu.reg_write(UC_ARM_REG_LR, stop | 1)
        try:
            cpu.emu_start(entry | 1, stop, count=50000)
        except Exception:
            print(f"Stopped at {cpu.reg_read(UC_ARM_REG_PC):#x}")
            raise
        assert cpu.reg_read(UC_ARM_REG_PC) == stop, "instruction budget exceeded"
        return cpu.reg_read(UC_ARM_REG_R0)

    def word(self, addr):
        return unpack("<I", self.read(addr, 4))[0]


def check_keys(main):
    w = Watch()
    attrs = w.word(0x101eaeac + 4)
    uuids = [UUID(bytes=w.read(ptr + 1, 16)[::-1]) for ptr in
             (w.word(attrs + 12), w.word(attrs + 40), w.word(attrs + 80))]
    assert [str(u) for u in uuids] == [f"e49a300{i}-f69a-11e8-8eb2-f2801f1b9fd1" for i in (1, 2, 3)]
    if main:
        print("Log service, write, notify:", *uuids)

    incoming, sent, records = bytearray(), [], []
    def receive(stream, dst, n):
        assert n <= len(incoming)
        w.write(dst, bytes(incoming[:n]))
        del incoming[:n]

    w.stubs.update({
        0x101bacb4: None, 0x101bacba: None,  # wake locks
        0x10149190: lambda *_: 1200,
        0x101494b4: lambda *_: 1,
        0x10182098: None,  # UI dispatch
        0x101476ac: lambda *_: len(incoming),
        0x1005cc90: receive,
        0x1005cce0: lambda stream, src, n: sent.append(w.read(src, n)),
        0x1014c7a8: lambda src, n, _: records.append(w.read(src, n)),
    })
    # Initialized log task, normal sinks and module levels from the stock table.
    levels = [w.read(0x101df318 + 8*i, 1)[0] for i in range(106)]
    w.write(LOGGER, bytes([0x1b, len(levels), 6]))
    w.write(LOGGER + 0x104c, pack("<I", CTX + 256))
    w.write(CTX + 256, bytes(a | (b << 4) for a, b in zip(levels[::2], levels[1::2])))
    w.write(CTX + 4, bytes([1, 255, 255]))

    def command(code):
        incoming.extend(bytes.fromhex("1d 10 81 05 00 00 02 00") + pack("<H", code))
        w.run(0x1005d26c, 0, CTX)
        assert not incoming and sent.pop(0) == bytes.fromhex("1d108107007f0400a0860100")

    command(0x20)
    assert w.word(0x38038ed0) == 0x101ad0d5
    assert w.read(CTX + 5, 1) == b'\0'
    records.clear()
    keys = [30, 30, 31, 0x04000001, 0x00200001, 0x04000007] * 4
    assert w.word(0x10054634 + 6 * 4) == 0x100547f7
    for i, key in enumerate(keys):
        if main:
            w.run(0x10054f6c, key)
            expected = f"[os][I][84]:  0x{key:x} 1200 on:1\n"
        else:
            w.run(0x1005db08, 16, key, stop=0x1005db5a)
            assert w.word(0x3800c9c0) == key
            expected = f"[os][I][865]: view 16, key 0x{key:x}"
        assert len(records) == 1
        w.write(RECORD, records.pop())
        size = w.run(0x1014bf4c, RECORD, TEXT, 256)
        assert w.read(TEXT, size).endswith((expected + "\r\n\0").encode()), w.read(TEXT, size)
        w.run(0x1014ce84, RECORD, TEXT, size)
        w.run(0x1005cd9c, CTX)
        if i == 0:
            assert not sent, "partial block flushed immediately"
    packets = sent.copy()
    assert len(packets) >= 2
    sent.clear()
    command(0x21)
    assert w.word(0x38038ed0) == 0
    assert sent == [bytes.fromhex("1df1810000")]
    for packet in packets:
        assert packet[:3] == bytes.fromhex("1df081")
        assert unpack("<HBH", packet[3:8]) == (len(packet)-5, 0, len(packet)-8)
    body = b"".join(packet[8:] for packet in packets)
    assert body.count(b"0x1e " if main else b"key 0x1e") >= 4
    print("Main" if main else "Launcher", "log packets:", list(map(len, packets)))
    emitted = body.count(b"\0")
    assert body.endswith(b"\0") and 12 <= emitted <= len(keys)
    return b"".join(packets), keys[:emitted]


def check_snapshots():
    w = Watch()
    replies, posted = [], []
    w.stubs.update({
        0x100e895c: lambda src, *_: replies.append(w.cstr(src)),
        0x101bf34a: lambda dst, src, _: w.write(dst, w.cstr(src) + b'\0'),
        0x101464b4: lambda target, msg, _: posted.append(w.word(msg + 8)),
        0x101b5982: None,
    })
    for key in [0x04000001, 0x00200001, 0x04000007]:
        w.write(0x3800c9c0, pack("<I", key))
        w.run(0x100ea408, 0, 1)
        assert replies.pop().strip() == b"GETKEYSTATUS:key=%d,OK" % (key & 255 == 1)
    w.run(0x100eac1c, 0, 1)
    assert replies.pop().strip() == b"GETENCODERSTATUS,FAIL"
    for i, direction in enumerate([30] * 6 + [31] * 3):
        w.stubs[0x101db2a6] = lambda *_: 1000 * (i + 1)
        w.write(MSG, pack("<HHI", 1, 1, direction))
        w.run(0x1014b244, 0, MSG)
        for _ in range(2):
            w.run(0x100eac1c, 0, 1)
            assert replies.pop().strip() == b"GETENCODERSTATUS:cw=%d,key=0,OK" % (direction == 30)
    assert posted == [30, 30, 31]
    print("AT snapshots repeat. Nine spaced synthetic knob inputs posted", posted)


def check_audio(factory):
    w = Watch()
    events, actions, replies = [], [], []
    adapter = CTX + 0x200
    upload, download = CTX + 0x300, CTX + 0x400

    def media_open(config, *_):
        assert w.word(config + 12) == download
        assert w.word(config + 40) == upload
        actions.append("both streams passed to player")
        return CTX + 0x500

    w.write(0x38042e58, pack("<I", adapter))
    assert w.word(0x10179710) == 0x38042e58
    w.write(0x38042fe0, pack("<I", 0x1015d719))
    w.stubs.update({
        0x1015d6b4: None, 0x1014c818: None,  # logging
        0x10148ac4: None,  # system notifications
        0x101db002: None,  # delayed work
        0x101d597e: None, 0x101774ac: None,  # single phone, codec setup
        0x1016002c: lambda *_: actions.append("stop advertising requested"),
        0x101600cc: lambda *_: actions.append("start advertising requested"),
        0x100e895c: lambda src, *_: replies.append(w.cstr(src).strip()),
        0x101bf34a: lambda dst, src, _: w.write(dst, w.cstr(src) + b'\0'),
        0x101bf37a: lambda a, b, _: int(w.cstr(a) != w.cstr(b)),
        0x1015c794: lambda event, *_: events.append(event),
        0x101d0b04: lambda *_: 1234,
        0x101ce046: lambda *_: CTX,  # allocate zeroed player context
        0x1019c248: None, 0x1019c338: None,  # timers
        0x101d0aae: None, 0x101ac608: None, 0x100c1f2c: None,
        0x100e07b8: None,  # player cleanup
        0x101d5d58: lambda *_: actions.append("voice stop requested"),
        0x10149c2c: None, 0x10149bd8: None,  # power policy
        0x1017990c: lambda *_: upload,
        0x101ced2a: None, 0x101ced5e: None,  # audio pool
        0x101486c0: lambda *_: download,
        0x101474d4: None,  # stream open
        0x1014dd4c: None, 0x1014dd6c: None,  # mono
        0x1014fca0: media_open,
        0x1014e3cc: None, 0x1014fbf4: None, 0x1015ce50: None,
        0x1014fb5c: lambda *_: actions.append("play requested"),
        0x1014e78c: None, 0x101d0b90: None,
        0x10055970: lambda *_: actions.append("phone number timer"),
        0x10096d3c: lambda *_: actions.append("call view update"),
    })

    def hfp(event, state=0):
        w.write(TEXT, bytes([state]))
        w.run(0x1015d718, event, TEXT, 1)

    def ap(enable):
        w.write(MSG + 4, pack("<I", TEXT))
        w.write(TEXT, b"1\0" if enable else b"0\0")
        w.run(0x100e9a34, 0, 2, MSG)
        assert replies.pop() == b"SETAPMODE,OK"
        assert w.read(0x38053b4e, 2) == bytes([enable, enable])
        assert bool(w.word(adapter) & 2) == enable

    w.run(0x1015d684)
    assert w.read(HFP, 1) == b"\x20" and not w.word(adapter) & 2
    hfp(15, 1)  # phone VR indication alone
    assert w.word(HFP + 4) == 16 and not w.word(adapter) & 2
    hfp(15, 0)
    assert w.word(HFP + 4) == 0
    if factory:
        ap(True)
        assert actions.pop() == "stop advertising requested"
        hfp(15, 1)
    else:
        hfp(15, 2)  # local assistant request
    assert w.word(adapter) & 2
    # Simulate an accepted audio connection on a single idle headset, state 8.
    w.run(0x101774fc, 0, 17, 8)
    assert events == [26, 22, 26, 13]
    assert w.word(HFP + 4) == 16
    for event in events:
        w.write(MSG + 3, bytes([event]))
        w.run(0x1005d7e0, MSG)
    assert actions == ["both streams passed to player", "play requested"]
    print("AP + phone VR" if factory else "Watch VR", "app events", events, actions)
    if not factory:
        del w.stubs[0x100e07b8]
        assert w.word(0x101f1444) == 0x100ad3c9
        w.run(0x100ad3c8, MSG, stop=0x100ad3da)
        assert actions[-1] == "voice stop requested"
        print("Assistant view cleanup:", actions[-1])
    hfp(18)
    assert w.word(HFP + 4) == 0 and events[-2:] == [14, 27]
    assert bool(w.word(adapter) & 2) == factory
    if factory:
        ap(False)
        assert actions.pop() == "start advertising requested"
        print("AP stays enabled after SCO disconnect. Explicit off cleared the tested flags.")


if __name__ == "__main__":
    check_snapshots()
    main, expected = check_keys(True)
    launcher, _ = check_keys(False)
    ack = bytes.fromhex("1d108107007f0400a0860100")
    end = bytes.fromhex("1df1810000")
    with tempfile.TemporaryDirectory() as build:
        folder = Path(__file__).resolve().parent
        subprocess.run(["javac", "--release", "11", "-d", build, "CrownDecoder.java", "CrownDecoderTest.java"],
                       cwd=folder, check=True)
        subprocess.run(["java", "-cp", build, "qr.CrownDecoderTest", *map(str, expected)],
                       input=ack + main + launcher + ack + end, check=True)
    check_audio(False)
    check_audio(True)
