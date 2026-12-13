#!/usr/bin/env python3
"""Generate PNG assets + spec.json for the 'Dot Grid' face (original design)."""
import json, math, os
from PIL import Image, ImageDraw, ImageFont

D = os.path.dirname(os.path.abspath(__file__))
os.makedirs(f'{D}/png', exist_ok=True)
S = 466
WHITE, GREY, DIM, RED = (240, 240, 236), (120, 120, 120), (48, 48, 48), (235, 40, 30)
FONT = '/usr/share/fonts/noto/NotoSansMono-CondensedBold.ttf'

GLYPHS = {  # 5x7 dot glyphs, drawn by hand
    '0': ['01110', '10001', '10011', '10101', '11001', '10001', '01110'],
    '1': ['00100', '01100', '00100', '00100', '00100', '00100', '01110'],
    '2': ['01110', '10001', '00001', '00110', '01000', '10000', '11111'],
    '3': ['11110', '00001', '00001', '01110', '00001', '00001', '11110'],
    '4': ['00010', '00110', '01010', '10010', '11111', '00010', '00010'],
    '5': ['11111', '10000', '11110', '00001', '00001', '10001', '01110'],
    '6': ['00110', '01000', '10000', '11110', '10001', '10001', '01110'],
    '7': ['11111', '00001', '00010', '00100', '01000', '01000', '01000'],
    '8': ['01110', '10001', '10001', '01110', '10001', '10001', '01110'],
    '9': ['01110', '10001', '10001', '01111', '00001', '00010', '01100'],
}


def dot_digit(ch, pitch, r, on, off=None):
    w, h = 5 * pitch, 7 * pitch
    im = Image.new('RGBA', (w + pitch // 2, h), (0, 0, 0, 0))   # right gap = letter spacing
    d = ImageDraw.Draw(im)
    for y, row in enumerate(GLYPHS[ch]):
        for x, bit in enumerate(row):
            cx, cy = x * pitch + pitch / 2, y * pitch + pitch / 2
            col = on if bit == '1' else off
            if col:
                d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=col)
    return im


def text_img(txt, size, col, w=None):
    f = ImageFont.truetype(FONT, size)
    l, t, r, b = f.getbbox(txt)
    im = Image.new('RGBA', (w or (r - l + 2), b - t + 2), (0, 0, 0, 0))
    ImageDraw.Draw(im).text((-l + 1, -t + 1), txt, font=f, fill=col)
    return im


def save(im, name):
    im.save(f'{D}/png/{name}')
    return f'png/{name}'


# background: black, 60-dot ring with red dot at 12, small labels
bg = Image.new('RGB', (S, S), (0, 0, 0))
d = ImageDraw.Draw(bg)
for i in range(60):
    a = math.radians(i * 6 - 90)
    R = 214
    x, y = S / 2 + R * math.cos(a), S / 2 + R * math.sin(a)
    r = 5 if i % 5 == 0 else 2.5
    d.ellipse((x - r, y - r, x + r, y + r), fill=RED if i == 0 else (WHITE if i % 15 == 0 else GREY))
# separator dots between hours and minutes
for yy in (178, 206):
    d.ellipse((S / 2 - 6, yy - 6, S / 2 + 6, yy + 6), fill=RED)
# labels for the data row
for x, label in ((128, 'BAT'), (233, 'STEPS'), (338, 'BPM')):
    t = text_img(label, 15, GREY)
    bg.paste(t, (int(x - t.width / 2), 352), t)
d.line((96, 340, 370, 340), fill=DIM, width=2)
bgp = save(bg, 'bg.png')

big = {c: save(dot_digit(c, 14, 5.5, WHITE, DIM), f'big_{c}.png') for c in '0123456789'}
small = {c: save(dot_digit(c, 5, 2.1, WHITE), f'small_{c}.png') for c in '0123456789'}
red = {c: save(dot_digit(c, 5, 2.1, RED), f'red_{c}.png') for c in '0123456789'}
days = [save(text_img(n, 26, WHITE, 64), f'wd_{i}.png')
        for i, n in enumerate(['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT'])]

bw = Image.open(f'{D}/{big["0"]}').width          # 77 px per big digit incl. gap
sw = Image.open(f'{D}/{small["0"]}').width        # 27 px per small digit
spec = {
    'name': 'Dot Grid',
    'elements': [
        {'type': 'image', 'image': bgp, 'x': 0, 'y': 0},
        {'type': 'number', 'source': 'hour', 'digits': [big[c] for c in '0123456789'],
         'x': S // 2 - 14 - 2 * bw, 'y': 143, 'length': 2},
        {'type': 'number', 'source': 'minute', 'digits': [big[c] for c in '0123456789'],
         'x': S // 2 + 21, 'y': 143, 'length': 2},
        {'type': 'image', 'source': 'weekday', 'images': days, 'x': 150, 'y': 284},
        {'type': 'number', 'source': 'day', 'digits': [red[c] for c in '0123456789'],
         'x': 250, 'y': 284, 'length': 2},
        {'type': 'number', 'source': 'battery', 'digits': [small[c] for c in '0123456789'],
         'x': 128 - sw * 3 // 2, 'y': 378, 'length': 3, 'zero_pad': False},
        {'type': 'number', 'source': 'steps', 'digits': [small[c] for c in '0123456789'],
         'x': 233 - sw * 5 // 2, 'y': 378, 'length': 5, 'zero_pad': False},
        {'type': 'number', 'source': 'heart_rate', 'digits': [small[c] for c in '0123456789'],
         'x': 338 - sw * 3 // 2, 'y': 378, 'length': 3, 'zero_pad': False},
    ],
}
json.dump(spec, open(f'{D}/spec.json', 'w'), indent=1)
print('assets written')
