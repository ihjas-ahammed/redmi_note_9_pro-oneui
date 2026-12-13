#!/usr/bin/env python3
"""AOD look for Pastel Stack: outline digits + dim date. Usage: aod_preview.py HHMM out.png"""
import json, os, sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont
D = os.path.dirname(os.path.abspath(__file__))
FONT = os.path.join(D, '..', '..', 'fonts', 'GoogleSansFlex.ttf')
FIT = json.load(open(f'{D}/fit.json'))
C, T = 233, 320


def gsf(size, wght, wdth=100, rond=100):
    f = ImageFont.truetype(FONT, size)
    names = [a['name'].decode() if isinstance(a['name'], bytes) else a['name'] for a in f.get_variation_axes()]
    want = {'Optical Size': min(144, size), 'Width': wdth, 'Weight': wght, 'Roundness': rond, 'Slant': 0}
    f.set_variation_by_axes([want[n] for n in names])
    return f


DF = gsf(FIT['size'], FIT['wght'], FIT['wdth'])
DIM = 0.62                                   # AOD brightness factor


def tile(ch, col):
    """thin outline of the glyph (glyph minus a 4 px erosion), over a black halo like the main face"""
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


hhmm, outp = sys.argv[1], sys.argv[2]
im = Image.new('RGB', (466, 466), (0, 0, 0))
cols = {k: tuple(int(min(255, v * 1.07) * DIM) for v in c) for k, c in FIT['palette'].items()}
for key, ch in (('ho', hhmm[1]), ('ht', hhmm[0]), ('mo', hhmm[3]), ('mt', hhmm[2])):
    dx, dy = FIT['offsets'][key]
    t = tile(ch, cols[key])
    im.paste(t, (int(round(C + dx - T / 2)), int(round(C + dy - T / 2))), t)
LF = gsf(21, 600, rond=30)
d = ImageDraw.Draw(im)
txt = sys.argv[3] if len(sys.argv) > 3 else 'FRI 22'
w = d.textlength(txt, font=LF)
d.text((C - w / 2, C - 182 - 8), txt, font=LF, fill=(120, 126, 138))
im.save(outp)
lit = sum(1 for p in im.get_flattened_data() if max(p) > 8) / (466 * 466)
print(f'{outp}: {lit:.1%} of pixels lit')
