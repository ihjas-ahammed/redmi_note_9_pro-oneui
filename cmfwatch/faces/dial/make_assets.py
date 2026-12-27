#!/usr/bin/env python3
"""Dial: a circle of letters that turns with the crown, like an old phone, and a word of up to 6 in the middle (Tap Macros, dial 77).
Every letter is stored once and used in every place, so the file is small and the watch only draws small pictures.
What the phone sends as weather (values from 27 or 54 up never meet real weather):
  temperature now   52 + 26 * step + letter at the top; 3 steps from one letter to the next. Below 52: the resting dial
  weather type      54 + first letter of the word (0 = empty, 1..26); below 54 the word is hidden
  UV, high, low     letters 2, 3, 4          air quality   letter 5 = value % 27, letter 6 = value % 28
Element positions must be even: the watch clears the last bit. Source 0x3d asks for a look every 50 ms.
An earlier version turned full-screen pictures as clock hands every 20 ms: it froze the watch."""
import json, math, os, shutil
from PIL import Image, ImageDraw, ImageFont
D = os.path.dirname(os.path.abspath(__file__)); P = D + '/png'; shutil.rmtree(P, ignore_errors=True); os.makedirs(P)
S, C, R, N, STEPS, TILE = 4, 233, 206, 26, 3, 38
CW, CH, PITCH = 44, 58, 48                      # a letter of the word
NOW, TYPE, UV, HIGH, LOW, AQI, TICK = 0x36, 0x30, 0x8a, 0x60, 0x61, 0x8b, 0x3d
LT, GE = 4, 5
RED, GREY = (215, 25, 33), (90, 90, 95)

def font(size, weight):
    f = ImageFont.truetype(D + '/../../fonts/GoogleSansFlex.ttf', size)
    f.set_variation_by_axes([weight if b'eight' in (a['name'] if isinstance(a['name'], bytes) else a['name'].encode()) else a['default'] for a in f.get_variation_axes()])
    return f
def glyph(ch, w, h, f):
    im = Image.new('L', (w * S, h * S)); d = ImageDraw.Draw(im); b = d.textbbox((0, 0), ch, font=f); t = d.textbbox((0, 0), 'H', font=f)
    d.text((w * S / 2 - (b[0] + b[2]) / 2, h * S / 2 - (t[1] + t[3]) / 2), ch, font=f, fill=255)
    return im.resize((w, h), Image.BOX).point(lambda v: round(v / 51) * 51).convert('RGB')
def even(v): return round(v / 2) * 2
def place(k, step):
    a = math.radians(360 / N * (k - step / STEPS))
    return even(C + R * math.sin(a) - TILE / 2), even(C - R * math.cos(a) - TILE / 2)

ring, word = font(34 * S, 700), font(46 * S, 600)
for i in range(N):
    glyph(chr(65 + i), TILE, TILE, ring).save(f'{P}/r{i}.png'); glyph(chr(65 + i), CW, CH, word).save(f'{P}/w{i + 1}.png')
Image.new('RGB', (CW, CH)).save(P + '/w0.png'); Image.new('RGB', (2, 2)).save(P + '/dot.png')
bg = Image.new('RGB', (466, 466)); d = ImageDraw.Draw(bg)
cells = [even(C - 3 * PITCH + (PITCH - CW) / 2 + PITCH * i) for i in range(6)]
for x in cells: d.rectangle([x + 4, C + 36, x + CW - 5, C + 38], fill=GREY)
bg.save(P + '/bg.png')
stop = Image.new('L', (52 * S, 52 * S)); ImageDraw.Draw(stop).ellipse([S, S, 51 * S, 51 * S], outline=255, width=3 * S)
m = stop.resize((52, 52), Image.BOX); stop = Image.new('RGBA', (52, 52), RED + (0,)); stop.putalpha(m); stop.save(P + '/stop.png')
rest = Image.new('RGB', (466, 466))
for k in range(N): rest.paste(Image.open(f'{P}/r{k}.png'), place(k, 0))
rest.save(P + '/rest.png'); t = rest.convert('RGBA'); t.alpha_composite(stop, (C - 27, C - R - 26)); t.convert('RGB').resize((270, 270), Image.LANCZOS).save(P + '/thumb.png'); t.save(D + '/preview.png')

R_ = [f'png/r{i % N}.png' for i in range(2 * N)]; W = [f'png/w{i}.png' for i in range(27)]
img = lambda image, x, y, **k: {'type': 'image', 'image': image, 'x': x, 'y': y, **k}
pick = lambda source, images, x, y, *when: {'type': 'image', 'source': source, 'max': 255, 'images': images, 'x': x, 'y': y, 'when': list(when)}
# Under the background, outside the round screen: keeps the letters in memory, so turning reads nothing from storage.
el = [{'type': 'image', 'run': R_, 'at': i, 'x': 0, 'y': 0} for i in range(2 * N - 1)]
el += [img('png/bg.png', 0, 0), img('png/dot.png', 232, 120, source=TICK), img('png/rest.png', 0, 0, when=[[NOW, LT, 52]])]
for s in range(STEPS):
    for k in range(N):
        x, y = place(k, s); el.append(pick(NOW, R_[k:k + N], x, y, [NOW, GE, 52 + N * s], [NOW, LT, 52 + N * (s + 1)]))
for i, src in reversed(list(enumerate((TYPE, UV, HIGH, LOW, AQI, AQI)))):  # the longest list first, so the others share it
    el.append(pick(src, W + ['png/w0.png'] if i == 5 else W, cells[i], C - 27, [TYPE, GE, 54]))
el.append(img('png/stop.png', C - 27, C - R - 26))
json.dump({'name': 'Dial', 'preview': 'png/thumb.png', 'elements': el}, open(D + '/spec.json', 'w'), indent=None)
print(len(el), 'elements')
