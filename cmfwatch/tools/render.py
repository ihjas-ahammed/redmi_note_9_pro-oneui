#!/usr/bin/env python3
"""Validate a CMF watchface .bin (same checks as Gadgetbridge) and render its main face."""
import math, struct, sys
import lz4.block
from PIL import Image
sys.path.insert(0, __import__('os').path.dirname(__file__))
from cmfface import crc32raw

SAMPLE = {0x07: 10, 0x0b: 8, 0x17: 9, 0x18: 2, 0x15: 7, 0x16: 7, 0x24: 87, 0x19: 6543, 0x1a: 72,
          0x13: 1}
import os, json
SAMPLE.update({0x01: 10, 0x13: 0, 0x25: 65})
SAMPLE.update({int(k, 16): v for k, v in json.loads(os.environ.get('SAMPLE', '{}')).items()})
HANDS = {0x0a: (10 + 8 / 60) * 30, 0x0e: 8 * 6, 0x12: 36 * 6}   # degrees, 10:08:36


def validate(b):
    assert b[4:8] in (b'\x01\0\0\0', b'\x01\0\0\x02'), 'magic'
    assert b[:36] == b[-36:], 'footer != header'
    crc_h, body, res, crc_r = struct.unpack_from('<I', b, 0)[0], *struct.unpack_from('<III', b, 0x18)
    assert body == len(b) - 36, 'bodyLen'
    assert b[36] == 0x20, 'root tag'
    tl = 3 + struct.unpack_from('<H', b, 37)[0]
    assert 36 + tl + res == len(b) - 36, 'resources do not line up'
    assert crc32raw(b[4:36 + tl]) == crc_h, 'header crc'
    assert crc32raw(b[36 + tl:36 + tl + res]) == crc_r, 'resource crc'


def image(b, o):
    hdr, dl = struct.unpack_from('<II', b, o)
    cf, w, h = hdr & 0x1f, (hdr >> 10) & 0x7ff, hdr >> 21
    bpp = {4: 2, 5: 3, 24: 4}[cf]
    px = lz4.block.decompress(b[o + 8:o + 8 + dl], uncompressed_size=w * h * bpp)
    im = Image.new('RGBA', (w, h))
    if cf == 24:
        im = Image.frombytes('RGBA', (w, h), px, 'raw', 'BGRA')
        return im
    data = []
    for k in range(0, len(px), bpp):
        v = px[k] | px[k + 1] << 8
        data.append(((v >> 11 & 31) * 255 // 31, (v >> 5 & 63) * 255 // 63, (v & 31) * 255 // 31,
                     px[k + 2] if bpp == 3 else 255))
    im.putdata(data)
    return im


def recs(b, off, end):
    while off + 3 <= end:
        n = struct.unpack_from('<H', b, off + 1)[0]
        yield b[off], off + 3, off + 3 + n
        off += 3 + n


def render(b, screen_tag=0x21):
    canvas = Image.new('RGBA', (466, 466), (0, 0, 0, 255))
    tl = struct.unpack_from('<H', b, 37)[0]
    sec = next((r for r in recs(b, 39, 39 + tl) if r[0] == screen_tag), None)
    if sec is None:
        raise SystemExit(f'screen {hex(screen_tag)} not found')
    for kind, s, e in recs(b, sec[1], sec[2]):
        if kind not in (0x30, 0x60, 0x70):
            continue
        r = {t: b[rs:re] for t, rs, re in recs(b, s, e)}
        d = r.get(0x01)
        if not d:
            continue
        x, y = struct.unpack_from('<HH', d, 0)
        src = struct.unpack_from('<H', d, 13)[0]
        i = d.find(b'\x61', 18)
        if i < 0:
            continue
        cnt, off = struct.unpack_from('<HI', d, i + 1)
        offs, o = [], off
        for k in range(cnt):
            offs.append(o)
            o += struct.unpack_from('<H', d, i + 7 + 2 * k)[0]
        if kind == 0x30:
            idx = 0 if cnt == 1 else SAMPLE.get(src, 0) % cnt
            im = image(b, offs[idx])
            canvas.alpha_composite(im, (x, y))
        elif kind == 0x60:
            flag = r.get(0x40, b'\x82')[0]
            n, pad = flag & 0x7f, flag & 0x80
            val = SAMPLE.get(src, 0)
            if cnt == 7:   # weekday drawn with a number element
                canvas.alpha_composite(image(b, offs[val % 7]), (x, y)); continue
            s_ = str(val).zfill(n) if pad else str(val)
            digits = [image(b, offs[int(c)]) for c in s_]
            for im in digits:
                canvas.alpha_composite(im, (x, y)); x += im.width
        elif kind == 0x70:
            _, px, py = struct.unpack('<BHH', r[0x05][:5])
            im = image(b, offs[0])
            cx, cy = x + px, y + py
            big = Image.new('RGBA', (466 * 2, 466 * 2))
            big.alpha_composite(im, (466 - px, 466 - py))
            big = big.rotate(-HANDS.get(src, 0), resample=Image.BICUBIC, center=(466, 466))
            canvas.alpha_composite(big, (cx - 466, cy - 466)) if cx >= 466 or cy >= 466 else \
                canvas.alpha_composite(big.crop((466 - cx, 466 - cy, 466 - cx + 466, 466 - cy + 466)))
    mask = Image.new('L', (466, 466), 0)
    from PIL import ImageDraw
    ImageDraw.Draw(mask).ellipse((0, 0, 465, 465), fill=255)
    out = Image.new('RGBA', (466, 466), (40, 40, 40, 255))
    out.paste(canvas, (0, 0), mask)
    return out


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if a != '--aod']
    tag = 0x22 if '--aod' in sys.argv[1:] else 0x21
    b = open(args[0], 'rb').read()
    validate(b)
    print(args[0], 'valid')
    if len(args) > 1:
        render(b, tag).save(args[1])
