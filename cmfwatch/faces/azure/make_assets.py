#!/usr/bin/env python3
"""'Azure Stack' face: light-blue textured dial, stacked hour/minute, pills, bar gauges."""
import json, math, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

D = os.path.dirname(os.path.abspath(__file__))
os.makedirs(f'{D}/png', exist_ok=True)
S, C = 466, 233
INK = (14, 30, 52)            # dark navy text
INK_SOFT = (14, 30, 52, 70)   # faded segments
PALE = (236, 246, 255)
F = '/usr/share/fonts/noto/'
BIG = F + 'NotoSans-SemiCondensedBlack.ttf'
MID = F + 'NotoSans-CondensedExtraBold.ttf'


def font(path, size):
    return ImageFont.truetype(path, size)


def text_box(txt, path, size, col, box_w, box_h=None, align='center'):
    """render txt into a fixed-size transparent box (so every state lines up)"""
    f = font(path, size)
    asc, desc = f.getmetrics()
    h = box_h or asc + desc
    im = Image.new('RGBA', (box_w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    w = d.textlength(txt, font=f)
    x = {'center': (box_w - w) / 2, 'left': 0, 'right': box_w - w}[align]
    d.text((x, (h - asc - desc) / 2), txt, font=f, fill=col)
    return im


def save(im, name):
    im.save(f'{D}/png/{name}')
    return f'png/{name}'


# ---------- background: 24 hourly gradients + one shared overlay ----------
KEYS = [  # (hour, top colour, bottom colour) - all light enough for dark ink
    (0, (190, 186, 228), (140, 140, 200)),   # night lavender
    (5, (196, 190, 226), (150, 146, 204)),
    (6, (255, 214, 182), (240, 166, 138)),   # dawn peach
    (8, (176, 220, 250), (120, 178, 232)),   # morning blue
    (13, (168, 216, 248), (110, 172, 230)),  # day blue
    (16, (182, 222, 246), (128, 182, 228)),
    (18, (250, 190, 196), (220, 142, 172)),  # dusk coral/pink
    (20, (206, 188, 240), (156, 140, 214)),  # evening violet
    (24, (190, 186, 228), (140, 140, 200)),
]


def palette(h):
    for (h0, t0, b0), (h1, t1, b1) in zip(KEYS, KEYS[1:]):
        if h0 <= h < h1:
            f = (h - h0) / (h1 - h0)
            mix = lambda a, b: tuple(int(a[i] + (b[i] - a[i]) * f) for i in range(3))
            return mix(t0, t1), mix(b0, b1)


def gradient(top, bot):
    im = Image.new('RGB', (S, S))
    d = ImageDraw.Draw(im)
    for y in range(S):            # constant rows: compresses to almost nothing
        f = y / (S - 1)
        d.line((0, y, S, y), fill=tuple(int(top[i] + (bot[i] - top[i]) * f) for i in range(3)))
    return im


bgs = [save(gradient(*palette(h)), f'bg_{h:02d}.png') for h in range(24)]

ov = Image.new('RGBA', (S, S), (0, 0, 0, 0))
opx = ov.load()
for y in range(S):
    for x in range(S):
        if (x + y) % 6 == 0 or (x - y) % 6 == 0:           # fine cross-hatch texture
            opx[x, y] = (14, 30, 52, 16)
ring = Image.new('L', (S, S), 0)
ImageDraw.Draw(ring).ellipse((-6, -6, S + 5, S + 5), outline=255, width=26)
ring = ring.filter(ImageFilter.GaussianBlur(10)).point(lambda v: int(v * 0.4))
shade = Image.new('RGBA', (S, S), (30, 40, 90, 0))
shade.putalpha(ring)
ov.alpha_composite(shade)
d = ImageDraw.Draw(ov)
d.line((128, 236, 338, 236), fill=INK, width=3)          # divider between hour and minute
hx, hy = 92, 214                                         # heart icon
d.ellipse((hx, hy, hx + 14, hy + 14), fill=INK); d.ellipse((hx + 12, hy, hx + 26, hy + 14), fill=INK)
d.polygon([(hx + 1, hy + 10), (hx + 25, hy + 10), (hx + 13, hy + 24)], fill=INK)
d.polygon([(104, 70), (118, 70), (112, 82), (98, 82)], fill=INK)
d.polygon([(338, 72), (348, 72), (342, 84), (350, 84), (334, 102), (338, 88), (330, 88)], fill=INK)
ovp = save(ov, 'overlay.png')
# preview thumbnail: the daytime look
prev = gradient(*palette(12)).convert('RGBA'); prev.alpha_composite(ov)
prevp = save(prev.convert('RGB').resize((270, 270)), 'preview.png')

# ---------- hour: one centered image per value 0..23 ----------
HW, HH = 200, 118
hours = [save(text_box(str(h), BIG, 124, INK, HW, HH), f'h_{h:02d}.png') for h in range(24)]

# ---------- minute digits (fixed-width, zero padded) ----------
mw = 78
mins = [save(text_box(str(i), BIG, 132, INK, mw, HH), f'm_{i}.png') for i in range(10)]


def pill(txt, w, h, size):
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=h // 2, fill=INK)
    t = text_box(txt, MID, size, PALE, w, h)
    im.alpha_composite(t)
    return im


ampm = [save(pill(t, 58, 28, 21), f'ap_{t}.png') for t in ('AM', 'PM')]
days = [save(pill(t, 104, 38, 29), f'wd_{i}.png')
        for i, t in enumerate(['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT'])]
dates = [save(text_box(f'{i}.', MID, 40, INK, 80), f'd_{i:02d}.png') for i in range(32)]

# small digits for steps / heart / battery
sd = [save(text_box(str(i), MID, 34, INK, 21), f's_{i}.png') for i in range(10)]


# ---------- bar gauges ----------
def bars(n_on, n=5, w=16, gap=5, hmin=8, hstep=4, slant=0):
    H = hmin + hstep * (n - 1)
    im = Image.new('RGBA', (n * (w + gap) + slant, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for i in range(n):
        x = i * (w + gap)
        h = hmin + hstep * i
        col = INK if i < n_on else INK_SOFT
        d.polygon([(x + slant, H - h), (x + w + slant, H - h), (x + w, H), (x, H)], fill=col)
    return im


def segs_pct(p):
    return 0 if p <= 0 else min(5, math.ceil(p / 20))


bar_cache = {}


def bar_img(kind, k, **kw):
    key = (kind, k)
    if key not in bar_cache:
        bar_cache[key] = save(bars(k, **kw), f'bar_{kind}_{k}.png')
    return bar_cache[key]


steps_bars = [bar_img('st', segs_pct(p)) for p in range(101)]
batt_bars = [bar_img('bt', segs_pct(p), w=12, gap=5, hmin=10, hstep=5, slant=8) for p in range(101)]


def hr_zone(v):
    return 0 if v <= 0 else 1 if v < 70 else 2 if v < 95 else 3 if v < 120 else 4 if v < 150 else 5


heart_bars = [bar_img('hr', hr_zone(v), w=10, gap=4, hmin=26, hstep=0, slant=8) for v in range(256)]

hb = Image.open(f'{D}/{batt_bars[0]}').size
spec = {
    'name': 'Azure Stack',
    'preview': prevp,
    'elements': [
        {'type': 'image', 'source': 'hour', 'images': bgs, 'x': 0, 'y': 0},
        {'type': 'image', 'image': ovp, 'x': 0, 'y': 0},
        # top-left: steps value + steps-goal bars
        {'type': 'number', 'source': 'steps', 'digits': sd, 'x': 124, 'y': 62, 'length': 5, 'zero_pad': False},
        {'type': 'image', 'source': 'steps_pct', 'images': steps_bars, 'x': 98, 'y': 106},
        # top-right: battery bars + value
        {'type': 'image', 'source': 'battery', 'images': batt_bars, 'x': 302, 'y': 104},
        {'type': 'number', 'source': 'battery', 'digits': sd, 'x': 330, 'y': 140, 'length': 3, 'zero_pad': False},
        # hour (centered per value) + AM/PM
        {'type': 'image', 'source': 'hour_auto', 'images': hours, 'x': C - HW // 2, 'y': 112},
        {'type': 'image', 'source': 'ampm', 'images': ampm, 'x': 322, 'y': 202},
        # minutes, centered fixed width
        {'type': 'number', 'source': 'minute', 'digits': mins, 'x': C - mw, 'y': 240, 'length': 2},
        # heart: zone bars + value
        {'type': 'image', 'source': 'heart_rate', 'images': heart_bars, 'x': 88, 'y': 252},
        {'type': 'number', 'source': 'heart_rate', 'digits': sd, 'x': 78, 'y': 292, 'length': 3, 'zero_pad': False},
        # weekday pill + date
        {'type': 'image', 'source': 'weekday', 'images': days, 'x': C - 52, 'y': 362},
        {'type': 'image', 'source': 'day', 'images': dates, 'x': C - 40, 'y': 400},
    ],
}
json.dump(spec, open(f'{D}/spec.json', 'w'), indent=1)
print('assets written')
