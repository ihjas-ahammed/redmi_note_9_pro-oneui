#!/usr/bin/env python3
"""Fit the 2x2 digit cluster to the reference photo by maximising per-colour mask overlap."""
import itertools, json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

D = os.path.dirname(os.path.abspath(__file__))
FONT = os.path.join(D, '..', '..', 'fonts', 'GoogleSansFlex.ttf')
ref = np.asarray(Image.open(sys.argv[1]).convert('RGB')).astype(float)   # 466x466 aligned reference
S, C = 466, 233
yy, xx = np.mgrid[0:S, 0:S]
inner = (xx - C) ** 2 + (yy - C) ** 2 < 150 ** 2          # digits only, not the edge labels

SEED = {'ht': (243, 166, 200), 'ho': (159, 195, 238), 'mt': (227, 232, 242), 'mo': (196, 155, 230)}


def masks_of(img, cols):
    px = img.reshape(-1, 3)
    d = np.stack([np.linalg.norm(px - np.array(c), axis=1) for c in cols.values()], 1)
    lab = d.argmin(1).reshape(S, S)
    lum = img.max(2)
    ok = (d.min(1).reshape(S, S) < 70) & (lum > 90) & inner
    return {k: (lab == i) & ok for i, k in enumerate(cols)}


# refine the palette from the photo itself
cols = dict(SEED)
for _ in range(3):
    m = masks_of(ref, cols)
    cols = {k: tuple(np.median(ref[m[k]], 0)) for k in cols}
refm = masks_of(ref, cols)
print('palette', {k: tuple(int(v) for v in c) for k, c in cols.items()})
for k in refm:
    ys, xs = np.nonzero(refm[k]); print(k, 'ref bbox', xs.min(), ys.min(), xs.max(), ys.max(), 'area', len(xs))

fonts = {}


def gsf(size, wght, wdth, slnt=0):
    key = (size, wght, wdth, slnt)
    if key not in fonts:
        f = ImageFont.truetype(FONT, size)
        names = [a['name'].decode() if isinstance(a['name'], bytes) else a['name'] for a in f.get_variation_axes()]
        want = {'Optical Size': min(144, size), 'Width': wdth, 'Weight': wght, 'Roundness': 100, 'Slant': slnt}
        f.set_variation_by_axes([want[n] for n in names])
        fonts[key] = f
    return fonts[key]


ORDER = [('ho', '6'), ('ht', '0'), ('mo', '9'), ('mt', '0')]   # back to front


def render(p):
    f = gsf(p['size'], p['wght'], p['wdth'], p['slnt'])
    im = Image.new('RGBA', (S, S), (0, 0, 0, 255))
    T = 320
    for k, ch in ORDER:
        tile = Image.new('RGBA', (T, T), (0, 0, 0, 0))
        d = ImageDraw.Draw(tile)
        ob = d.textbbox((0, 0), '0', font=f)
        bb = d.textbbox((0, 0), ch, font=f)
        x = T / 2 - (bb[0] + bb[2]) / 2
        y = T / 2 - (ob[1] + ob[3]) / 2
        d.text((x, y), ch, font=f, fill=tuple(int(v) for v in cols[k]) + (255,), stroke_width=p['stroke'],
               stroke_fill=(0, 0, 0, 255))
        tile = tile.rotate(-p['rot'], resample=Image.BICUBIC)
        cx, cy = p[k]
        im.alpha_composite(tile, (int(round(cx - T / 2)), int(round(cy - T / 2))))
    return np.asarray(im.convert('RGB')).astype(float)


def score(p):
    m = masks_of(render(p), cols)
    s = 0
    for k in refm:
        a, b = refm[k], m[k]
        s += (a & b).sum() / max(1, (a | b).sum())
    return s / 4


p = {'size': 166, 'wght': 925, 'wdth': 108, 'stroke': 9, 'slnt': 0, 'rot': 12,
     'ho': [C + 33, C - 70], 'ht': [C - 69, C - 44], 'mo': [C + 62, C + 32], 'mt': [C - 39, C + 56]}
best = score(p)
print('start', round(best, 4))
q = dict(p, rot=0); print('same but unrotated:', round(score(q), 4))
steps = {'size': [8, 4, 2, 1], 'wght': [100, 50, 25], 'wdth': [10, 5, 2], 'stroke': [2, 1], 'slnt': [2, 1], 'rot': [4, 2, 1]}
for rnd in range(4):
    for key in ('rot', 'size', 'wght', 'wdth', 'stroke'):
        st = steps[key][min(rnd, len(steps[key]) - 1)]
        for sgn in (1, -1):
            while True:
                q = json.loads(json.dumps(p)); q[key] += sgn * st
                lim = {'wght': (300, 1000), 'wdth': (25, 151), 'stroke': (2, 12), 'size': (80, 220), 'slnt': (-10, 0), 'rot': (-25, 25)}[key]
                if not lim[0] <= q[key] <= lim[1]:
                    break
                s = score(q)
                if s > best + 1e-4:
                    p, best = q, s
                else:
                    break
    for k in ('ho', 'ht', 'mo', 'mt'):
        for st in (6, 3, 1):
            improved = True
            while improved:
                improved = False
                for dx, dy in ((st, 0), (-st, 0), (0, st), (0, -st)):
                    q = json.loads(json.dumps(p)); q[k][0] += dx; q[k][1] += dy
                    s = score(q)
                    if s > best + 1e-4:
                        p, best, improved = q, s, True
    print('round', rnd, round(best, 4), {k: p[k] for k in ('size', 'wght', 'wdth', 'stroke', 'rot')})

p['palette'] = {k: [int(v) for v in c] for k, c in cols.items()}
p['offsets'] = {k: [p[k][0] - C, p[k][1] - C] for k in ('ho', 'ht', 'mo', 'mt')}
json.dump(p, open(os.path.join(D, 'fit.json'), 'w'), indent=1)
Image.fromarray(render(p).astype('uint8')).save(sys.argv[2])
print('final IoU', round(best, 4), p['offsets'])
