"""Exercise the ARM64 offload decision and HIDL PCM capability reader on synthetic data."""
import sys
from pathlib import Path
from unicorn import Uc, UC_ARCH_ARM64, UC_MODE_ARM
from unicorn.arm64_const import UC_ARM64_REG_X0, UC_ARM64_REG_PC, UC_ARM64_REG_SP

cpu = Uc(UC_ARCH_ARM64, UC_MODE_ARM)
cpu.mem_map(0, 0x1200000)
cpu.mem_write(0, Path(sys.argv[1]).read_bytes())
cpu.reg_write(UC_ARM64_REG_SP, 0x1100000)


def run(start, stop, count=10):
    cpu.ctl_flush_tb()  # A previous test can have a different stop address.
    cpu.emu_start(start, stop, count=count)
    assert cpu.reg_read(UC_ARM64_REG_PC) == stop, hex(cpu.reg_read(UC_ARM64_REG_PC))


def put(n, val):
    cpu.reg_write(UC_ARM64_REG_X0 + n, val)


def get(n):
    return cpu.reg_read(UC_ARM64_REG_X0 + n)


# Init sets the flag to false and the actual delayed-start check skips ISeh.
put(19, 1)
put(20, 0xf1a688)
cpu.mem_write(0xf1a699, b'\x01')
run(0x69300c, 0x693010)
run(0x693030, 0x6930b4)
run(0x6897f0, 0x68980c)
print('Software path selected, Samsung offload skipped')

for length in (0, 1, 2, 5):
    put(8, length)
    run(0x88312c, 0x883134)
    assert get(1) == 24 * length
    if not length:
        continue
    # Finish exactly at the end of mapped memory to catch a read past PCM.
    base = 0x1200000 - length * 24
    pcm = bytes.fromhex("00000000 cf000000 03070000")
    cpu.mem_write(base, pcm.ljust(24, b"\0") * length)
    cpu.mem_write(0x1000000, base.to_bytes(8, 'little'))
    put(20, 0x1000000)
    run(0x8b2754, 0x8b2788)
    assert get(24) == 24 * length
    for i in range(length):
        assert get(20) == base + 24 * i
        put(18, 0x1000100)  # shadow call stack
        run(0x8b2788, 0x8b27a0, 70)  # include the Samsung copy constructor
        assert cpu.mem_read(0x1100008, 28) == pcm.ljust(28, b"\0")
        run(0x8b277c, 0x8b27c0 if i + 1 == length else 0x8b2788)
    assert get(24) == 0

for tag in (1, 2, 255):
    put(20, base)
    cpu.mem_write(base, bytes([tag]))
    run(0x8b2788, 0x8b27c0)
print('PCM lengths, stride and non-PCM rejection passed')
