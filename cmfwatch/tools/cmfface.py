#!/usr/bin/env python3
"""Build CMF Watch Pro 2 watchface .bin files from PNGs and a JSON spec.

Format (reverse-engineered from official Nothing X faces):
  header(36) | tree: 20 <len16> [21 <len16> (86 name64) elements...] | images | footer(=header)
  header: crc32raw(header[4:36]+tree) | 01 00 00 00 | name[15] | 0x0a |
          bodyLen=filelen-36 | resLen | crc32raw(resources)
  element: <kind> <len16> ( 01 <len16> x y w h 00*5 src16 max24 61 count16 off32 size16*count ) [extra]
  image:   LVGL header u32 (cf | w<<10 | h<<21) | datalen u32 | LZ4 block
           cf 4 = RGB565, cf 5 = RGB565 + A8 (3 bytes/pixel)
"""
import json, os, struct, sys
import lz4.block
from PIL import Image

W = H = 466
SOURCES = {  # data source codes and their max values
    'none': (0x00, 0), 'hour': (0x07, 23), 'hour12': (0x07, 12), 'minute': (0x0b, 59),
    'hour_hand': (0x0a, 60), 'minute_hand': (0x0e, 60), 'second_hand': (0x12, 60),
    'day': (0x17, 31), 'weekday': (0x18, 6), 'month': (0x15, 12),
    'battery': (0x24, 100), 'hour_auto': (0x01, 23), 'ampm': (0x13, 1),
    'steps_pct': (0x25, 100), 'steps': (0x19, 99999), 'heart_rate': (0x1a, 255),
}


def crc32raw(data):
    crc = 0
    for x in data:
        crc ^= x
        for _ in range(8):
            crc = (crc >> 1) ^ 0xEDB88320 if crc & 1 else crc >> 1
    return crc & 0xFFFFFFFF


def rec(tag, payload):
    assert len(payload) < 0x10000
    return bytes([tag]) + struct.pack('<H', len(payload)) + payload


def encode_image(img):
    img = img.convert('RGBA')
    w, h = img.size
    raw = img.tobytes()
    alpha = any(raw[i] < 255 for i in range(3, len(raw), 4))
    out = bytearray()
    for i in range(0, len(raw), 4):
        r, g, b, a = raw[i:i + 4]
        v = ((r >> 3) << 11) | ((g >> 2) << 5) | (b >> 3)
        out += struct.pack('<H', v)
        if alpha:
            out.append(a)
    cf = 5 if alpha else 4
    comp = lz4.block.compress(bytes(out), store_size=False, mode='high_compression')
    return struct.pack('<II', cf | (w << 10) | (h << 21), len(comp)) + comp


class Builder:
    def __init__(self, base):
        self.base = base
        self.blobs = []          # encoded images, in file order
        self.index = {}          # dedupe: blob -> position
        self.cache = {}

    def load(self, path):
        if path not in self.cache:
            self.cache[path] = Image.open(os.path.join(self.base, path))
        return self.cache[path]

    def add(self, path):
        img = self.load(path)
        blob = encode_image(img)
        if blob not in self.index:
            self.index[blob] = len(self.blobs)
            self.blobs.append(blob)
        return self.index[blob], img.size

    def imglist(self, paths):
        """images of one list must be stored back to back; reuse an existing run if the
        exact sequence is already there, otherwise append it (repeats stored again)"""
        blobs = []
        for p in paths:
            key = ('enc', p)
            if key not in self.cache:
                self.cache[key] = encode_image(self.load(p))
            blobs.append(self.cache[key])
        n = len(blobs)
        for start in range(len(self.blobs) - n + 1):
            if self.blobs[start:start + n] == blobs:
                return list(range(start, start + n))
        start = len(self.blobs)
        self.blobs.extend(blobs)
        for i, b in enumerate(blobs):
            self.index.setdefault(b, start + i)
        return list(range(start, start + n))

    def ref(self, ids):  # placeholder, patched once offsets are known
        return ('REF', ids)


def element_payload(b, el):
    """returns (kind, list of parts) where parts are bytes or ('REF', ids)"""
    t = el['type']
    sv = el.get('source', 'none')
    src, mx = (sv, el.get('max', 0)) if isinstance(sv, int) else SOURCES[sv]
    if 'max' in el:
        mx = el['max']
    if t == 'image':
        paths = el['run'] if 'run' in el else el['images'] if 'images' in el else [el['image']]
        ids = b.imglist(paths)
        if 'run' in el:  # one picture of a list another element uses, to keep it loaded
            ids = [ids[el['at']]]; paths = [paths[el['at']]]
        w, h = b.load(paths[0]).size
        kind, extra = 0x30, b''
    elif t == 'number':
        paths = el['digits']
        assert len(paths) == 10, 'number needs 10 digit images (0-9)'
        ids = b.imglist(paths)
        w, h = b.load(paths[0]).size
        flag = el.get('length', 2) | (0x80 if el.get('zero_pad', True) else 0)
        kind, extra = 0x60, rec(0x40, bytes([flag]))
    elif t == 'hand':
        ids = b.imglist([el['image']])
        w, h = b.load(el['image']).size
        px, py = el['pivot']                     # pivot point inside the hand image
        cx, cy = el.get('center', [W // 2, H // 2])
        el = dict(el, x=cx - px, y=cy - py)
        kind, extra = 0x70, rec(0x05, struct.pack('<BHH', 1, px, py))
    else:
        raise SystemExit(f'unknown element type {t}')
    if 'when' in el:  # shown only while all of [source, op, number] hold; op 1 ==, 2 !=, 3 >, 4 <, 5 >=, 6 <=
        extra += rec(0x02, bytes([len(el['when'])]) + b''.join(
            bytes([src_, op]) + (n & 0xFFFFFF).to_bytes(3, 'little') for src_, op, n in el['when']))
    head = struct.pack('<HHHH', el.get('x', 0), el.get('y', 0), w, h) + b'\0' * 5 \
        + struct.pack('<H', src) + struct.pack('<I', mx)[:3]
    return kind, head, ids, extra


def build(spec_path, out_path):
    spec = json.load(open(spec_path))
    base = os.path.dirname(os.path.abspath(spec_path))
    b = Builder(base)
    name = spec['name'][:15]

    # preview (270x270) for the app/watch face list, auto-made from background if absent
    prev = spec.get('preview')
    if not prev:
        im = b.load(spec['elements'][0]['image']).convert('RGB').resize((270, 270), Image.LANCZOS)
        b.cache['__preview__'] = im
        prev = '__preview__'
    prev_ids = b.imglist([prev])
    els = [element_payload(b, e) for e in spec['elements']]

    aod = spec.get('aod')
    aod_els = aod_prev_ids = None
    if aod is not None:
        aod_spec = {'elements': aod} if isinstance(aod, list) else aod
        aod_prev = aod_spec.get('preview')
        aod_prev_ids = b.imglist([aod_prev]) if aod_prev else prev_ids
        aod_els = [element_payload(b, e) for e in aod_spec['elements']]

    def tree(offsets, sizes):
        def lst(ids):
            return b'\x61' + struct.pack('<HI', len(ids), offsets[ids[0]]) + \
                b''.join(struct.pack('<H', min(sizes[i], 0xFFFF)) for i in ids)
        body = rec(0x86, name.encode().ljust(64, b'\0'))
        body += rec(0x28, rec(0x08, b'\0' * 5 + lst(prev_ids)))
        for kind, head, ids, extra in els:
            body += rec(kind, rec(0x01, head + lst(ids)) + extra)
        screens = rec(0x21, body)
        if aod_els is not None:
            abody = rec(0x28, rec(0x08, b'\0' * 5 + lst(aod_prev_ids)))
            for kind, head, ids, extra in aod_els:
                abody += rec(kind, rec(0x01, head + lst(ids)) + extra)
            screens += rec(0x22, abody)
        return rec(0x20, screens)

    sizes = [len(x) for x in b.blobs]
    tlen = len(tree([0] * len(sizes), sizes))
    offsets, o = [], 36 + tlen
    for s in sizes:
        offsets.append(o)
        o += s
    t = tree(offsets, sizes)
    res = b''.join(b.blobs)
    total = 36 + len(t) + len(res) + 36
    h = bytearray(36)
    h[4:8] = b'\x01\0\0\0'
    h[8:23] = name.encode().ljust(15, b'\0')
    h[23] = 0x0a
    struct.pack_into('<III', h, 0x18, total - 36, len(res), crc32raw(res))
    struct.pack_into('<I', h, 0, crc32raw(bytes(h[4:]) + t))
    data = bytes(h) + t + res + bytes(h)
    open(out_path, 'wb').write(data)
    big = [s for s in sizes if s > 0xFFFF]
    print(f'{out_path}: {len(data)} bytes, {len(b.blobs)} images'
          + (f'  WARNING: {len(big)} images >64KB compressed' if big else ''))


if __name__ == '__main__':
    if len(sys.argv) != 3:
        sys.exit('usage: cmfface.py spec.json out.bin')
    build(sys.argv[1], sys.argv[2])
