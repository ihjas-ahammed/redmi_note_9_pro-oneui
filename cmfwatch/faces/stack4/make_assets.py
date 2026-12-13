#!/usr/bin/env python3
"""'Pastel Stack' face.

Staggered 2x2 rounded digits (hour tens/ones, minute tens/ones) plus curved edge labels
(date, battery, heart rate) and steps. Every size, angle and position comes from the
reference photo: digits from fit.py (mask-overlap fit), labels measured in the aligned photo.
Usage: make_assets.py [--24h]
"""
import json, math, os, sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

D = os.path.dirname(os.path.abspath(__file__))
FONT = os.path.join(D, '..', '..', 'fonts', 'GoogleSansFlex.ttf')
os.makedirs(f'{D}/png', exist_ok=True)
S, C = 466, 233
H24 = '--24h' in sys.argv
FIT = json.load(open(f'{D}/fit.json'))

LABEL = (226, 230, 238)     # values: one soft white
WEEKDAY = (150, 158, 172)   # weekday: quieter grey, second in the date's hierarchy
ICON = (240, 242, 245)
TRACK = (44, 44, 54)        # unfilled part of the steps-goal arc
LOW = (255, 132, 120)       # battery at 20% or less


def bright(c, k=1.07):
    return tuple(min(255, int(v * k)) for v in c)


COL = {k: bright(v) for k, v in FIT['palette'].items()}


def gsf(size, wght, wdth=100, rond=100):
    f = ImageFont.truetype(FONT, size)
    names = [a['name'].decode() if isinstance(a['name'], bytes) else a['name'] for a in f.get_variation_axes()]
    want = {'Optical Size': min(144, size), 'Width': wdth, 'Weight': wght, 'Roundness': rond, 'Slant': 0}
    f.set_variation_by_axes([want[n] for n in names])
    return f


def save(im, name):
    im.save(f'{D}/png/{name}')
    return f'png/{name}'


blank = save(Image.new('RGBA', (1, 1), (0, 0, 0, 0)), 'blank.png')

# ---------------- big digits ----------------
DF = gsf(FIT['size'], FIT['wght'], FIT['wdth'])
T = 320


def digit_tile(ch, col):
    tile = Image.new('RGBA', (T, T), (0, 0, 0, 0))
    d = ImageDraw.Draw(tile)
    ob = d.textbbox((0, 0), '0', font=DF)
    bb = d.textbbox((0, 0), ch, font=DF)
    d.text((T / 2 - (bb[0] + bb[2]) / 2, T / 2 - (ob[1] + ob[3]) / 2), ch, font=DF, fill=col + (255,),
           stroke_width=FIT['stroke'], stroke_fill=(0, 0, 0, 255))
    return tile.rotate(-FIT['rot'], resample=Image.BICUBIC)


used = {'ht': range(3 if H24 else 2), 'mt': range(6)}      # tens digits never show the rest
sets, origin = {}, {}
for key in ('ht', 'ho', 'mt', 'mo'):
    tiles = {i: digit_tile(str(i), COL[key]) for i in used.get(key, range(10))}
    box = None                                              # common crop for the whole set
    for t in tiles.values():
        b = t.getbbox()
        box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
    sets[key] = [save(tiles[i].crop(box), f'{key}_{i}.png') if i in tiles else blank for i in range(10)]
    dx, dy = FIT['offsets'][key]
    origin[key] = (int(round(C + dx - T / 2 + box[0])), int(round(C + dy - T / 2 + box[1])))

# ---------------- edge labels ----------------
LF = gsf(21, 600, wdth=100, rond=30)


def label_box(txt, w, col=LABEL, align='center', alpha=False):
    h = 24
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0)) if alpha else Image.new('RGB', (w, h), (0, 0, 0))
    d = ImageDraw.Draw(im)
    tw = d.textlength(txt, font=LF)
    x = {'center': (w - tw) / 2, 'left': 2, 'right': w - tw - 2}[align]
    cap = LF.getbbox('0')
    d.text((x, (h - (cap[3] - cap[1])) / 2 - cap[1]), txt, font=LF, fill=col)
    return im


def polar(ang, r):
    a = math.radians(ang)
    return C + r * math.sin(a), C - r * math.cos(a)


def tangent(ang):
    return ang if (ang <= 90 or ang >= 270) else ang - 180     # top reads clockwise, bottom ccw


def place(im, ang, r, rot):
    out = im.rotate(-rot, resample=Image.BICUBIC, expand=True,
                    fillcolor=(0, 0, 0) if im.mode == 'RGB' else None)
    cx, cy = polar(ang, r)
    return out, int(round(cx - out.width / 2)), int(round(cy - out.height / 2))


def pick(name, texts, w, ang, r, align='center', alpha=False, col=LABEL):
    paths, xy = [], None
    for i, t in enumerate(texts):
        im, x, y = place(label_box(t, w, col=col, align=align, alpha=alpha), ang, r, tangent(ang))
        paths.append(save(im, f'{name}_{i:03d}.png'))
        xy = (x, y)
    return paths, xy


# ---- icons: drawn 4x then downsampled, white on black ----
def icon(name, draw, w, h, ang, r, rot, col=ICON):
    k = 4
    big = Image.new('L', (w * k, h * k), 0)
    draw(ImageDraw.Draw(big), w * k, h * k, k)
    m = big.resize((w, h), Image.LANCZOS)
    im = Image.new('RGBA', (w, h), col + (0,))
    im.putalpha(m)
    out, x, y = place(im, ang, r, rot)
    return save(out, f'{name}.png'), x, y


def cal(d, W, H, k):
    d.rounded_rectangle((2.0 * k, 3.6 * k, W - 2.0 * k, H - 1.6 * k), radius=3.2 * k, outline=255, width=int(2.4 * k))
    d.rounded_rectangle((2.0 * k, 3.6 * k, W - 2.0 * k, 8.6 * k), radius=3.2 * k, fill=255)
    d.rectangle((2.0 * k, 6.2 * k, W - 2.0 * k, 8.6 * k), fill=255)
    for x in (6.5 * k, W - 6.5 * k):
        d.rounded_rectangle((x - 1.3 * k, 1.2 * k, x + 1.3 * k, 5.4 * k), radius=1.3 * k, fill=255)


def battery(d, W, H, k):       # lying battery, nub on the left (as in the photo)
    d.rounded_rectangle((0, H / 2 - 1.8 * k, 2.8 * k, H / 2 + 1.8 * k), radius=0.8 * k, fill=255)
    d.rounded_rectangle((2.2 * k, 0, W - 1, H - 1), radius=2 * k, fill=255)


def heart(d, W, H, k):
    pts = []
    for i in range(120):
        t = 2 * math.pi * i / 120
        x = 16 * math.sin(t) ** 3
        y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        pts.append((W / 2 + x * W / 34, H * 0.42 - y * H / 31))
    d.polygon(pts, fill=255)


def steps(d, W, H, k):         # two footprints, right one higher
    for x0, y0 in ((0, 0.30), (0.54, 0.0)):
        x, y = x0 * W, y0 * H
        d.rounded_rectangle((x, y, x + 0.46 * W, y + 0.48 * H), radius=0.2 * W, fill=255)       # sole
        d.rounded_rectangle((x + 0.04 * W, y + 0.53 * H, x + 0.42 * W, y + 0.70 * H), radius=0.1 * W, fill=255)  # heel


MONTHS = ['JAN', 'JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC']
DAYS = ['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT']

# ---- arc layout: everything sits on ONE ring, icon -> gap -> value, in reading direction ----
R = 182                        # ring radius (centre line of every label and icon)
DPP = 180 / (math.pi * R)      # degrees of arc per pixel
GAP = 7                        # icon-to-text gap (px along the arc)


def text_w(t):
    return math.ceil(ImageDraw.Draw(Image.new('L', (1, 1))).textlength(t, font=LF))


class Arc:
    """lay items along the ring from a start angle; dir +1 = clockwise (top half), -1 = ccw (bottom)"""
    def __init__(self, start, direction):
        self.pos, self.dir = start, direction

    def take(self, width, gap_after=0):
        centre = self.pos + self.dir * (width / 2) * DPP
        self.pos += self.dir * (width + gap_after) * DPP
        return centre


def arc_icon(name, draw, w, h, arc, gap_after=GAP, col=ICON):
    ang = arc.take(w, gap_after)
    return icon(name, draw, w, h, ang, R, tangent(ang), col)


def arc_pick(name, texts, arc, col=LABEL, alpha=False, gap_after=0, align='left'):
    w = max(text_w(t) for t in texts) + 2
    ang = arc.take(w, gap_after)
    return pick(name, texts, w, ang, R, align=align, alpha=alpha, col=col)


MONTHS = ['JAN', 'JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC']
DAYS = ['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT']

# ---- top: calendar + weekday + date, centred on 12 o'clock along the ring ----
wd_w = max(text_w(t) for t in DAYS) + 6
day_w = max(text_w(str(i)) for i in range(1, 32)) + 6
TY = C - R                                    # row centre (flat at 12 o'clock)
x0 = C - (22 + 8 + wd_w + 5 + day_w) / 2


def flat_icon(name, draw, w, h, col, x, cy):
    k = 4
    big = Image.new('L', (w * k, h * k), 0)
    draw(ImageDraw.Draw(big), w * k, h * k, k)
    im = Image.new('RGBA', (w, h), col + (0,))
    im.putalpha(big.resize((w, h), Image.LANCZOS))
    return save(im, f'{name}.png'), int(round(x)), int(round(cy - h / 2))


cal_i = flat_icon('i_cal', cal, 22, 22, COL['ho'], x0, TY - 1)
wd_p = [save(label_box(t, wd_w, col=WEEKDAY, align='right', alpha=True), f'wd_{i}.png') for i, t in enumerate(DAYS)]
wd_xy = (int(round(x0 + 30)), TY - 12)
day_p = [save(label_box(str(i), day_w, align='left', alpha=True), f'day_{i:02d}.png') for i in range(32)]
day_xy = (int(round(x0 + 30 + wd_w + 5)), TY - 12)

# bottom concentric progress arcs: smaller battery arc above steps arc, both filling left -> right
def make_arc_set(name, ar, aw, a0, a1, col_fn):
    box = (int(C - ar * math.sin(math.radians(a0 - 180)) - 8),
           int(C + (ar - 8) * math.cos(math.radians(a0 - 180))),
           int(C + ar * math.sin(math.radians(180 - a1)) + 8),
           int(C + ar + 8))
    W, H = box[2] - box[0], box[3] - box[1]
    k = 4

    def render_arc(end_ang, col):
        m = Image.new('L', (W * k, H * k), 0)
        d = ImageDraw.Draw(m)
        cx, cy = (C - box[0]) * k, (C - box[1]) * k
        rr = ar * k
        d.arc((cx - rr - aw * k / 2, cy - rr - aw * k / 2, cx + rr + aw * k / 2, cy + rr + aw * k / 2),
              end_ang - 90, a0 - 90, fill=255, width=aw * k)
        for t in (a0, end_ang):
            px, py = cx + rr * math.sin(math.radians(t)), cy - rr * math.cos(math.radians(t))
            d.ellipse((px - aw * k / 2, py - aw * k / 2, px + aw * k / 2, py + aw * k / 2), fill=255)
        im = Image.new('RGBA', (W, H), col + (0,))
        im.putalpha(m.resize((W, H), Image.LANCZOS))
        if end_ang == a1:
            return im
        ex = C + ar * math.sin(math.radians(end_ang)) - box[0] + aw / 2 + 2
        return im.crop((0, 0, min(W, int(math.ceil(ex))), H))

    track = save(render_arc(a1, TRACK), f'{name}_track.png')
    rings = [blank] + [
        save(render_arc(a0 - (a0 - a1) * min(v, 100) / 100, col_fn(v)), f'{name}_{v:03d}.png')
        for v in range(1, 101)
    ]
    return box, track, rings


bat_box, bat_track, bat_ring = make_arc_set('bat', 196, 4, 202.0, 158.0, lambda v: LOW if v <= 20 else COL['mt'])
st_box, st_track, st_ring = make_arc_set('st', 207, 5, 214.0, 146.0, lambda v: COL['mo'])

bg = save(Image.new('RGB', (S, S), (0, 0, 0)), 'bg.png')
hour_src = (0x05, 0x06) if H24 else (0x02, 0x03)

els = [{'type': 'image', 'image': bg, 'x': 0, 'y': 0},
       {'type': 'image', 'image': bat_track, 'x': bat_box[0], 'y': bat_box[1]},
       {'type': 'image', 'source': 'battery', 'max': 100, 'images': bat_ring, 'x': bat_box[0], 'y': bat_box[1]},
       {'type': 'image', 'image': st_track, 'x': st_box[0], 'y': st_box[1]},
       {'type': 'image', 'source': 'steps_pct', 'max': 100, 'images': st_ring, 'x': st_box[0], 'y': st_box[1]}]
els += [
    {'type': 'image', 'source': 'day', 'images': day_p, 'x': day_xy[0], 'y': day_xy[1]},
    {'type': 'image', 'source': 'weekday', 'images': wd_p, 'x': wd_xy[0], 'y': wd_xy[1]},
    {'type': 'image', 'image': cal_i[0], 'x': cal_i[1], 'y': cal_i[2]},
]
# big digits, back to front: hour ones, hour tens, minute ones, minute tens
for key, src, mx in (('ho', hour_src[1], 9), ('ht', hour_src[0], 2), ('mo', 0x0d, 9), ('mt', 0x0c, 5)):
    els.append({'type': 'image', 'source': src, 'max': mx, 'images': sets[key],
                'x': origin[key][0], 'y': origin[key][1]})

spec = {'name': 'Pastel Stack', 'elements': els}
if os.path.exists(f'{D}/thumb.png'):
    spec['preview'] = 'thumb.png'

# ---------------- AOD screen (0x22): dim date + outline digits ----------------
DIM = 0.62
AOD_COL = {k: tuple(int(v * DIM) for v in c) for k, c in COL.items()}
AOD_DATE = (120, 126, 138)


def aod_digit_tile(ch, col):
    d = ImageDraw.Draw(Image.new('L', (1, 1)))
    ob, bb = d.textbbox((0, 0), '0', font=DF), d.textbbox((0, 0), ch, font=DF)
    xy = (T / 2 - (bb[0] + bb[2]) / 2, T / 2 - (ob[1] + ob[3]) / 2)
    glyph, halo = Image.new('L', (T, T), 0), Image.new('L', (T, T), 0)
    ImageDraw.Draw(glyph).text(xy, ch, font=DF, fill=255)
    ImageDraw.Draw(halo).text(xy, ch, font=DF, fill=255, stroke_width=FIT['stroke'], stroke_fill=255)
    line = ImageChops.subtract(glyph, glyph.filter(ImageFilter.MinFilter(9)))
    out = Image.new('RGBA', (T, T), (0, 0, 0, 0))
    out.paste((0, 0, 0, 255), (0, 0), halo)
    out.paste(col + (255,), (0, 0), line)
    return out.rotate(-FIT['rot'], resample=Image.BICUBIC)


aod_sets, aod_origin = {}, {}
for key in ('ht', 'ho', 'mt', 'mo'):
    tiles = {i: aod_digit_tile(str(i), AOD_COL[key]) for i in used.get(key, range(10))}
    box = None
    for t in tiles.values():
        b = t.getbbox()
        box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
    aod_sets[key] = [save(tiles[i].crop(box), f'aod_{key}_{i}.png') if i in tiles else blank for i in range(10)]
    dx, dy = FIT['offsets'][key]
    aod_origin[key] = (int(round(C + dx - T / 2 + box[0])), int(round(C + dy - T / 2 + box[1])))

aod_wd_p = [save(label_box(t, wd_w, col=AOD_DATE, align='right', alpha=True), f'aod_wd_{i}.png') for i, t in enumerate(DAYS)]
aod_day_p = [save(label_box(str(i), day_w, col=AOD_DATE, align='left', alpha=True), f'aod_day_{i:02d}.png') for i in range(32)]
aod_wd_x, aod_day_x = C - wd_w + 8, C + 13

aod_els = [
    {'type': 'image', 'image': bg, 'x': 0, 'y': 0},
    {'type': 'image', 'source': 'day', 'images': aod_day_p, 'x': aod_day_x, 'y': TY - 12},
    {'type': 'image', 'source': 'weekday', 'images': aod_wd_p, 'x': aod_wd_x, 'y': TY - 12},
]
for key, src, mx in (('ho', hour_src[1], 9), ('ht', hour_src[0], 2), ('mo', 0x0d, 9), ('mt', 0x0c, 5)):
    aod_els.append({'type': 'image', 'source': src, 'max': mx, 'images': aod_sets[key],
                    'x': aod_origin[key][0], 'y': aod_origin[key][1]})

spec['aod'] = {'elements': aod_els}
if os.path.exists(f'{D}/aod_thumb.png'):
    spec['aod']['preview'] = 'aod_thumb.png'

json.dump(spec, open(f'{D}/spec.json', 'w'), indent=1)
print('assets written', '(24h)' if H24 else '(12h)')
