#!/usr/bin/env python3
"""Keypad: a still picture of a phone keypad, shown while text is dialled on the watch. As few bytes as possible:
three flat colours without smooth edges, one picture and its preview. usage: make_face.py [out.bin] [preview.png]"""
import json, os, subprocess, sys
from PIL import Image, ImageDraw, ImageFont

D = os.path.dirname(os.path.abspath(__file__)); S = 466
OUT = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else f'{D}/../../tap-macros/res/raw/keypad.bin'
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
BLACK, WHITE, ORANGE = (0, 0, 0), (255, 255, 255), (255, 160, 0)
KEYS = [('1', ".,?!'"), ('2', 'abc'), ('3', 'def'), ('4', 'ghi'), ('5', 'jkl'), ('6', 'mno'),
        ('7', 'pqrs'), ('8', 'tuv'), ('9', 'wxyz')]  # not * 0 #: he knows those


def text(d, x, y, s, size, colour):
    f = ImageFont.truetype(FONT, size)
    d.text((x, y), s, font=f, fill=colour, anchor='ms')


def twice(im):  # every second line repeats the one above it: half the bytes, hardly visible
    w, h = im.size
    return im.resize((w, h // 2), Image.NEAREST).resize((w, h), Image.NEAREST)


def draw(names):
    im = Image.new('RGB', (S, S), BLACK); d = ImageDraw.Draw(im); d.fontmode = '1'
    for i, (key, does) in enumerate(KEYS):
        x, y = 233 + (i % 3 - 1) * 112, 124 + i // 3 * 112
        text(d, x, y, key, 42 if names else 72, ORANGE)
        if names: text(d, x, y + 33, does, 28 if len(does) > 3 else 32, WHITE)
    return im


os.makedirs(f'{D}/build', exist_ok=True)
twice(draw(True)).save(f'{D}/build/face.png')
twice(draw(False).resize((270, 270), Image.NEAREST)).save(f'{D}/build/thumb.png')  # the list of faces shows this
json.dump({'name': 'Keypad', 'preview': 'thumb.png', 'elements': [{'type': 'image', 'image': 'face.png', 'x': 0, 'y': 0}]},
          open(f'{D}/build/spec.json', 'w'))
sys.path.insert(0, f'{D}/../../tools')
import cmfface, lz4.block
real = lz4.block.compress
lz4.block.compress = lambda b, **k: real(b, store_size=False, mode='high_compression', compression=12)
cmfface.build(f'{D}/build/spec.json', OUT)
shown = sys.argv[2] if len(sys.argv) > 2 else f'{D}/preview.png'
subprocess.run([sys.executable, '-I', f'{D}/../../tools/render.py', OUT, shown], check=True)  # checks the file and draws what is in it
im = Image.open(shown).convert('RGB')  # as on the round screen
mask = Image.new('L', im.size, 0); ImageDraw.Draw(mask).ellipse((0, 0, *im.size), fill=255)
Image.composite(im, Image.new('RGB', im.size, (70, 70, 70)), mask).save(shown)
