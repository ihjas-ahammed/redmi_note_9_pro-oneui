#!/usr/bin/env python3
"""Runs the watch's own weather parser and face reader (app.bin 1.0.0.73, needs unicorn) on a face file.
  runface.py APP.BIN FACE.bin        checks faces/dial for every temperature
Only memory, memcpy and file reads are ours; every value, condition and angle comes from the firmware's code."""
import struct, sys
from unicorn import *
from unicorn.arm_const import *
BASE, END, HEAP = 0x10000000, 0x103f0000, 0x20400000
app = open(sys.argv[1], 'rb').read(); face = open(sys.argv[2], 'rb').read()
R = [UC_ARM_REG_R0, UC_ARM_REG_R1, UC_ARM_REG_R2, UC_ARM_REG_R3]
u = Uc(UC_ARCH_ARM, UC_MODE_THUMB | UC_MODE_MCLASS)
for at, n in ((BASE, 0x400000), (0x20000000, 0x100000), (HEAP, 0x400000), (0x38000000, 0x1000000), (0x24000000, 0x400000)): u.mem_map(at, n)
u.mem_write(BASE, app); u.mem_write(0x24000000, face); heap = HEAP

def alloc(r):
    global heap
    p = heap; n = r[1] if r[1] < 1 << 20 else 64; u.mem_write(p, b'\0' * n); heap += n + 15 & ~15; return p
def copy(r): u.mem_write(r[0], bytes(u.mem_read(r[1], r[2]))) if r[2] else None; return r[0]
def fill(r): u.mem_write(r[0], bytes([r[2 - 1] & 255]) * r[2]) if r[2] else None; return r[0]
def strlen(r): return bytes(u.mem_read(r[0], 256)).index(0)
def read(r): u.mem_write(r[1], face[r[0]:r[0] + r[2]]); return r[2]
OURS = {0x101bf3aa: copy, 0x101bf3a2: copy, 0x101bf3b2: fill, 0x101bf36a: strlen, 0x101bf39a: lambda r: int(u.mem_read(r[0], r[2]) != u.mem_read(r[1], r[2])),
        0x10188234: alloc, 0x100db43c: read, 0x1014c818: lambda r: 0, 0x1014bd9c: lambda r: 0, 0x100e05ec: lambda r: 0,
        0x100cb56c: lambda r: copy([r[1], r[0], 32]), 0x100e096c: lambda r: (u.mem_write(r[1], bytes(r[2])), 0)[1]}
def hook(uc, at, size, _):
    v = OURS[at]([uc.reg_read(x) for x in R]); uc.reg_write(R[0], (v or 0) & 0xffffffff); uc.reg_write(UC_ARM_REG_PC, uc.reg_read(UC_ARM_REG_LR))
for at in OURS: u.hook_add(UC_HOOK_CODE, hook, begin=at, end=at)

def call(fn, *a):
    for r, v in zip(R, a): u.reg_write(r, v & 0xffffffff)
    u.reg_write(UC_ARM_REG_SP, 0x200f0000); u.reg_write(UC_ARM_REG_LR, END | 1); u.emu_start(fn | 1, END); return u.reg_read(R[0])

def weather(p):
    assert len(p) == 199; u.mem_write(0x3804b0e6, p); call(0x100ce2a4, 199)

LIST = 0x20001000
def update():
    """The face's items as the watch would draw them: (kind, x, y, picture, angle in tenths, pivot)."""
    assert call(0x100db55c, 0x24000000 + 36, LIST, 0) == 0
    at = struct.unpack('<I', u.mem_read(LIST, 4))[0]; out = []
    while at:
        i = bytes(u.mem_read(at, 0x80)); at = struct.unpack_from('<I', i)[0]
        if i[7] & 1: out.append((i[6] & 0x3f, *struct.unpack_from('<hh', i, 0x10), struct.unpack_from('<I', i, 0x24)[0], -struct.unpack_from('<h', i, 0x2a)[0], struct.unpack_from('<hh', i, 0x34), struct.unpack_from('<H', i, 8)[0]))
    return out

def picture(at):
    import lz4.block; from PIL import Image
    h, n = struct.unpack_from('<II', face, at); cf, w, t = h & 31, h >> 10 & 0x7ff, h >> 21; bpp = {4: 2, 5: 3}[cf]
    raw = lz4.block.decompress(face[at + 8:at + 8 + n], uncompressed_size=w * t * bpp); px = bytearray()
    for i in range(0, len(raw), bpp):
        v = raw[i] | raw[i + 1] << 8; px += bytes(((v >> 11) * 255 // 31, (v >> 5 & 63) * 255 // 63, (v & 31) * 255 // 31, raw[i + 2] if bpp == 3 else 255))
    return Image.frombytes('RGBA', (w, t), bytes(px))
def draw(items):
    from PIL import Image
    im = Image.new('RGBA', (466, 466))
    for i in items: im.alpha_composite(picture(i[3]), (i[1] & ~1, i[2]))
    return im.convert('RGB')

if __name__ == '__main__':
    import math, random
    def payload(top, step, word):
        n = [ord(c) - 64 for c in word] + [0] * (6 - len(word)); b = bytearray(199); b[111:115] = b'Dial'
        b[0], b[1], b[2], b[3], b[7] = 54 + n[0], 152 + 26 * step + top, 100 + n[2], 100 + n[3], n[1]
        b[5:7] = next(v for v in range(756) if v % 27 == n[4] and v % 28 == n[5]).to_bytes(2, 'big'); return bytes(b)
    real = bytearray(199); real[0:9] = bytes([3, 127, 131, 122, 80, 1, 44, 7, 12]); real[111:115] = b'Dial'
    weather(bytes(real)); off = update(); weather(payload(0, 0, 'A')); a = update()
    ring = lambda items: {i[1:3]: i[3] for i in items if struct.unpack_from('<I', face, i[3])[0] >> 10 & 0x7ff == 38 and i[1:3] != (0, 0)}
    word = lambda items: [i[3] for i in sorted((i for i in items if struct.unpack_from('<I', face, i[3])[0] >> 10 & 0x7ff == 44), key=lambda i: i[1])]
    assert not ring(off) and not word(off) and len(ring(a)) == 26
    base = sorted(ring(a).values()); assert len(set(base)) == 26
    for step in range(3):
        for top in range(26):
            weather(payload(top, step, 'A')); r = ring(update()); assert len(r) == 26
            for (x, y), at in r.items():
                k = round((math.degrees(math.atan2(x + 19 - 233, 233 - y - 19)) / 360 * 26 + step / 3)) % 26
                assert picture(at).tobytes() == picture(base[(k + top) % 26]).tobytes(), (top, step, k)
                assert abs(math.hypot(x + 19 - 233, y + 19 - 233) - 206) < 1.6
    blank, letters = word(a)[1], {}
    for i in range(26): weather(payload(0, 0, chr(65 + i))); letters[word(update())[0]] = chr(65 + i)
    assert len(letters) == 26 and blank not in letters
    for _ in range(300):
        w = ''.join(random.choice('ABCDEFGHIJKLMNOPQRSTUVWXYZ') for _ in range(random.randint(1, 6)))
        weather(payload(random.randrange(26), random.randrange(3), w)); got = ''.join(letters.get(at, '') for at in word(update())); assert got == w, (w, got)
    ms = min(i[6] for i in a if i[6]) * 10
    print(f'{len(a)} items on screen of the face, a look every {ms} ms; 78 positions and 300 random words right; resting dial when off')
    from PIL import Image
    if len(sys.argv) > 3:
        out = Image.new('RGB', (470 * 4, 466), (90, 90, 90)); out.paste(draw(off), (0, 0))
        for i, p in enumerate(((7, 0, 'H'), (7, 1, 'HEL'), (25, 0, 'WMQKZZ'))): weather(payload(*p)); out.paste(draw(update()), (470 * (i + 1), 0))
        out.save(sys.argv[3])
