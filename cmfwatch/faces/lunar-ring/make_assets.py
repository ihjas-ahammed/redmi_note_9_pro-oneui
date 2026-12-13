#!/usr/bin/env python3
"""Build assets and spec.json for 'Lunar Ring' CMF Watch Pro 2 watchface.

Rebuilt from the uploaded minimalist monochrome watchface design:
- Matte charcoal circular dial with subtle dark outer track, 8 index dots, crescent moon
- Live glowing white outer progress arc bound to battery (0..100%)
- Top-center pill badge with live centered battery % + lightning icon
- Center ultra-thin digital time (bright white hours + medium grey minutes)
- Middle subtle grey live date row (calendar icon + weekday + month + day)
- Bottom crisp white footsteps icon + live step counter
- Minimalist OLED-safe Always-On Display (AOD)
"""
import json
import math
import os
from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont

D = os.path.dirname(os.path.abspath(__file__))
PNG_DIR = os.path.join(D, 'png')
os.makedirs(PNG_DIR, exist_ok=True)

# Locate GoogleSansFlex.ttf (works both in build kit and standalone)
FONT_CANDIDATES = [
    os.path.join(D, '..', 'fonts', 'GoogleSansFlex.ttf'),
    os.path.join(D, 'fonts', 'GoogleSansFlex.ttf'),
    '/working_dir/c_2dec6d7e14adbcb5/work/fonts/GoogleSansFlex.ttf',
]
FONT_PATH = next(p for p in FONT_CANDIDATES if os.path.exists(p))

# Clean dial background generated via Nano Banana 3 (optional; falls back to procedural radial matte)
RAW_BG_PATH = '/working_dir/c_2dec6d7e14adbcb5/user_uploaded_files/ttl=63d/tool_generated/watermarked_img_3822247888252822195.png'

S = 466
C = 233

# Palette (monochrome OLED)
WHITE = (245, 245, 247)
WHITE_SOFT = (232, 232, 236)
GREY_MIN = (146, 146, 150)
GREY_SUB = (154, 154, 158)
TRACK_COL = (42, 42, 44)
PILL_BG = (15, 15, 16)
PILL_BORDER = (70, 70, 74)
AOD_HOUR = (152, 152, 156)
AOD_MIN = (86, 86, 90)
AOD_DOT = (54, 54, 58)


def gsf(size, wght=400, wdth=100, rond=10):
    f = ImageFont.truetype(FONT_PATH, size)
    names = [a['name'].decode() if isinstance(a['name'], bytes) else a['name']
             for a in f.get_variation_axes()]
    want = {
        'Optical Size': min(144, max(1, size)),
        'Width': wdth,
        'Weight': wght,
        'Roundness': rond,
        'Slant': 0,
    }
    f.set_variation_by_axes([want[n] for n in names])
    return f


def save(im, name):
    im.save(os.path.join(PNG_DIR, name), optimize=True)
    return f'png/{name}'


# ---------------------------------------------------------------------------
# Supersampled vector icon helpers (4x AA)
# ---------------------------------------------------------------------------
def draw_crescent(size, col=WHITE):
    k = 4
    W = size * k
    im = Image.new('L', (W, W), 0)
    d = ImageDraw.Draw(im)
    r = W * 0.42
    cx, cy = W * 0.50, W * 0.50
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    # Cut out offset circle to form crescent facing upper-right
    ox, oy = cx + r * 0.38, cy - r * 0.34
    r2 = r * 0.84
    d.ellipse((ox - r2, oy - r2, ox + r2, oy + r2), fill=0)
    m = im.resize((size, size), Image.LANCZOS)
    out = Image.new('RGBA', (size, size), col + (0,))
    out.putalpha(m)
    return out


def draw_bolt(w, h, col=WHITE):
    k = 4
    W, H = w * k, h * k
    im = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(im)
    pts = [
        (W * 0.62, H * 0.04),
        (W * 0.14, H * 0.56),
        (W * 0.48, H * 0.56),
        (W * 0.36, H * 0.96),
        (W * 0.86, H * 0.44),
        (W * 0.52, H * 0.44),
    ]
    d.polygon(pts, fill=255)
    m = im.resize((w, h), Image.LANCZOS)
    out = Image.new('RGBA', (w, h), col + (0,))
    out.putalpha(m)
    return out


def draw_calendar_icon(size, col=GREY_SUB):
    k = 4
    W = size * k
    im = Image.new('L', (W, W), 0)
    d = ImageDraw.Draw(im)
    sw = max(2, int(round(1.6 * k)))
    d.rounded_rectangle((W * 0.10, W * 0.20, W * 0.90, W * 0.90),
                        radius=int(W * 0.14), outline=255, width=sw)
    d.line((W * 0.12, W * 0.42, W * 0.88, W * 0.42), fill=255, width=sw)
    d.line((W * 0.32, W * 0.08, W * 0.32, W * 0.26), fill=255, width=sw)
    d.line((W * 0.68, W * 0.08, W * 0.68, W * 0.26), fill=255, width=sw)
    m = im.resize((size, size), Image.LANCZOS)
    out = Image.new('RGBA', (size, size), col + (0,))
    out.putalpha(m)
    return out


def draw_footprints_icon(w, h, col=WHITE_SOFT):
    k = 4
    W, H = w * k, h * k
    im = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(im)
    # Left footprint (lower-left)
    d.ellipse((W * 0.12, H * 0.28, W * 0.44, H * 0.68), fill=255)
    d.ellipse((W * 0.15, H * 0.72, W * 0.39, H * 0.94), fill=255)
    # Right footprint (higher-right)
    d.ellipse((W * 0.56, H * 0.08, W * 0.88, H * 0.48), fill=255)
    d.ellipse((W * 0.61, H * 0.52, W * 0.85, H * 0.74), fill=255)
    m = im.resize((w, h), Image.LANCZOS)
    out = Image.new('RGBA', (w, h), col + (0,))
    out.putalpha(m)
    return out


# ---------------------------------------------------------------------------
# 1. Background dial (466x466 opaque RGB)
# ---------------------------------------------------------------------------
def build_background():
    if os.path.exists(RAW_BG_PATH):
        raw = Image.open(RAW_BG_PATH).convert('RGB')
        half = 870
        crop = raw.crop((1024 - half, 1024 - half, 1024 + half, 1024 + half))
        bg = crop.resize((S, S), Image.LANCZOS)
        bg = ImageEnhance.Brightness(bg).enhance(0.82).filter(ImageFilter.GaussianBlur(radius=6))
    else:
        bg = Image.new('RGB', (S, S), (0, 0, 0))
        px = bg.load()
        for y in range(S):
            for x in range(S):
                r = math.hypot(x - C, y - C)
                if r <= 230:
                    v = int(max(6, 24 * (1 - (r / 230) ** 1.6)))
                    px[x, y] = (v, v, v)

    # Mask outside circular display radius 233 cleanly to pure black
    bg_rgba = bg.convert('RGBA')
    mask_canvas = Image.new('RGBA', (S, S), (0, 0, 0, 255))
    circle_mask = Image.new('L', (S, S), 0)
    ImageDraw.Draw(circle_mask).ellipse((0, 0, S - 1, S - 1), fill=255)
    mask_canvas.paste(bg_rgba, (0, 0), circle_mask)
    bg_rgba = mask_canvas

    # Supersampled overlay for crisp geometric track ring, 8 index dots, and battery pill border
    k = 4
    ov = Image.new('RGBA', (S * k, S * k), (0, 0, 0, 0))
    od = ImageDraw.Draw(ov)

    R_RING = 219
    RING_W = 8
    r_out = (R_RING + RING_W / 2) * k
    od.ellipse((C * k - r_out, C * k - r_out, C * k + r_out, C * k + r_out),
               outline=TRACK_COL + (255,), width=RING_W * k)

    R_DOTS = 194
    DOT_R = 2.3
    for i in range(8):
        ang = math.radians(i * 45 - 90)
        dx = C + R_DOTS * math.cos(ang)
        dy = C + R_DOTS * math.sin(ang)
        od.ellipse(((dx - DOT_R) * k, (dy - DOT_R) * k,
                    (dx + DOT_R) * k, (dy + DOT_R) * k),
                   fill=(228, 228, 232, 255))

    px0, py0, px1, py1 = 233 - 62, 122 - 19, 233 + 62, 122 + 19
    od.rounded_rectangle((px0 * k, py0 * k, px1 * k, py1 * k),
                         radius=19 * k,
                         fill=PILL_BG + (255,),
                         outline=PILL_BORDER + (255,),
                         width=int(1.6 * k))

    ov_small = ov.resize((S, S), Image.LANCZOS)
    bg_rgba.alpha_composite(ov_small)

    # Crescent moon icon near 10:45 with clean breathing room from battery pill
    moon = draw_crescent(26, WHITE)
    bg_rgba.alpha_composite(moon, (118, 96))

    # Minimalist calendar outline icon on middle status row (left of date)
    cal = draw_calendar_icon(20, GREY_SUB)
    bg_rgba.alpha_composite(cal, (150, 305))

    # Crisp dual-footprint icon on bottom steps row
    foot = draw_footprints_icon(22, 24, WHITE_SOFT)
    bg_rgba.alpha_composite(foot, (172, 355))

    return bg_rgba.convert('RGB')


bg_img = build_background()
bg_path = save(bg_img, 'bg.png')

# ---------------------------------------------------------------------------
# 2. Outer glowing white progress arc (source: battery, 0..100, 101 frames)
#    Tuned for crisp OLED halo AND compact LZ4 compression (<15 KB/frame)
# ---------------------------------------------------------------------------
RING_BOX = 456
RING_OFF = (S - RING_BOX) // 2  # 5
RING_C = RING_BOX / 2.0         # 228.0
R_RING = 219.0
RING_W = 8.0


def render_ring_frame(pct):
    if pct <= 0:
        return Image.new('RGBA', (RING_BOX, RING_BOX), (0, 0, 0, 0))

    k = 2
    W = RING_BOX * k
    cx = cy = RING_C * k
    r = R_RING * k
    sw = RING_W * k

    core_mask = Image.new('L', (W, W), 0)
    d = ImageDraw.Draw(core_mask)
    sweep = 360.0 * (pct / 100.0)

    if pct >= 100:
        r_out = r + sw / 2
        d.ellipse((cx - r_out, cy - r_out, cx + r_out, cy + r_out),
                  outline=255, width=int(round(sw)))
    else:
        r_out = r + sw / 2
        bbox = (cx - r_out, cy - r_out, cx + r_out, cy + r_out)
        d.arc(bbox, start=-90.0, end=-90.0 + sweep, fill=255, width=int(round(sw)))
        cap_r = sw / 2.0
        for deg in (-90.0, -90.0 + sweep):
            rad = math.radians(deg)
            ex = cx + r * math.cos(rad)
            ey = cy + r * math.sin(rad)
            d.ellipse((ex - cap_r, ey - cap_r, ex + cap_r, ey + cap_r), fill=255)

    core_1x = core_mask.resize((RING_BOX, RING_BOX), Image.LANCZOS)

    # Compact crisp glow: tight blur + quantized alpha steps for high LZ4 ratio
    glow_1x = core_1x.filter(ImageFilter.GaussianBlur(radius=1.6))
    # Combine core + glow into a single uniform white color (248, 248, 255) with quantized alpha
    c_px = core_1x.tobytes()
    g_px = glow_1x.tobytes()
    alpha_bytes = bytearray(len(c_px))
    for i in range(len(c_px)):
        cv = c_px[i]
        if cv >= 220:
            alpha_bytes[i] = 255
        elif cv >= 32:
            alpha_bytes[i] = (cv >> 5) << 5
        else:
            gv = g_px[i]
            if gv >= 36:
                alpha_bytes[i] = min(128, ((gv // 2) >> 5) << 5)
            else:
                alpha_bytes[i] = 0

    alpha_im = Image.frombytes('L', (RING_BOX, RING_BOX), bytes(alpha_bytes))
    out = Image.new('RGBA', (RING_BOX, RING_BOX), (248, 248, 255, 0))
    out.putalpha(alpha_im)
    return out


ring_paths = [save(render_ring_frame(p), f'ring_{p:03d}.png') for p in range(101)]

# ---------------------------------------------------------------------------
# 3. Battery pill interior (source: battery, 0..100, 101 opaque RGB frames)
# ---------------------------------------------------------------------------
BAT_W, BAT_H = 104, 28
BAT_X, BAT_Y = 233 - BAT_W // 2, 122 - BAT_H // 2
BAT_FONT = gsf(22, wght=340, wdth=100, rond=10)
BOLT_IM = draw_bolt(13, 18, WHITE)


def render_bat_pill(pct):
    im = Image.new('RGB', (BAT_W, BAT_H), PILL_BG)
    txt = f'{pct}%'
    d = ImageDraw.Draw(im)
    tb = d.textbbox((0, 0), txt, font=BAT_FONT)
    tw = tb[2] - tb[0]
    th = tb[3] - tb[1]
    gap = 6
    total_w = BOLT_IM.width + gap + tw
    x0 = int(round((BAT_W - total_w) / 2))
    bolt_y = (BAT_H - BOLT_IM.height) // 2
    im.paste(BOLT_IM, (x0, bolt_y), BOLT_IM)
    tx = x0 + BOLT_IM.width + gap - tb[0]
    ty = int(round((BAT_H - th) / 2)) - tb[1]
    d.text((tx, ty), txt, font=BAT_FONT, fill=WHITE)
    return im


bat_paths = [save(render_bat_pill(p), f'bat_{p:03d}.png') for p in range(101)]

# ---------------------------------------------------------------------------
# 4. Ultra-thin center time digits (hour white + minute grey, plus AOD dims)
# ---------------------------------------------------------------------------
TIME_FONT = gsf(116, wght=155, wdth=98, rond=15)
DIGIT_W, DIGIT_H = 66, 102


def render_digit(ch, font, col, w, h):
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ref = d.textbbox((0, 0), '0', font=font)
    bb = d.textbbox((0, 0), ch, font=font)
    gw = bb[2] - bb[0]
    rh = ref[3] - ref[1]
    x = (w - gw) / 2.0 - bb[0]
    y = (h - rh) / 2.0 - ref[1]
    d.text((x, y), ch, font=font, fill=col + (255,))
    return im


hour_digits = [save(render_digit(str(i), TIME_FONT, WHITE, DIGIT_W, DIGIT_H), f'h_{i}.png')
               for i in range(10)]
min_digits = [save(render_digit(str(i), TIME_FONT, GREY_MIN, DIGIT_W, DIGIT_H), f'm_{i}.png')
              for i in range(10)]

aod_hour_digits = [save(render_digit(str(i), TIME_FONT, AOD_HOUR, DIGIT_W, DIGIT_H), f'aod_h_{i}.png')
                   for i in range(10)]
aod_min_digits = [save(render_digit(str(i), TIME_FONT, AOD_MIN, DIGIT_W, DIGIT_H), f'aod_m_{i}.png')
                  for i in range(10)]

TIME_GAP = 10
HOUR_X = C - TIME_GAP // 2 - 2 * DIGIT_W   # 96
MIN_X = C + TIME_GAP // 2                  # 238
TIME_Y = 177                               # vertical center ~228

# ---------------------------------------------------------------------------
# 5. Middle row: live Weekday + Month + Day (even, tight typography)
# ---------------------------------------------------------------------------
DATE_FONT = gsf(22, wght=340, wdth=100, rond=10)
DATE_H = 26


def render_label(txt, w, h, font, col, align='center'):
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    if not txt:
        return im
    d = ImageDraw.Draw(im)
    ref = d.textbbox((0, 0), '0A', font=font)
    bb = d.textbbox((0, 0), txt, font=font)
    tw = bb[2] - bb[0]
    rh = ref[3] - ref[1]
    if align == 'center':
        x = (w - tw) / 2.0 - bb[0]
    elif align == 'left':
        x = -bb[0]
    else:
        x = w - tw - bb[0]
    y = (h - rh) / 2.0 - ref[1]
    d.text((x, y), txt, font=font, fill=col + (255,))
    return im


WD_W, MON_W, DAY_W = 50, 44, 30
wd_names = ['Sun,', 'Mon,', 'Tue,', 'Wed,', 'Thu,', 'Fri,', 'Sat,']
mon_names = [''] + ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
                    'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
day_names = [''] + [str(i) for i in range(1, 32)]

wd_paths = [save(render_label(t, WD_W, DATE_H, DATE_FONT, GREY_SUB, 'center'), f'wd_{i}.png')
            for i, t in enumerate(wd_names)]
mon_paths = [save(render_label(t, MON_W, DATE_H, DATE_FONT, GREY_SUB, 'center'), f'mon_{i:02d}.png')
             for i, t in enumerate(mon_names)]
day_paths = [save(render_label(t, DAY_W, DATE_H, DATE_FONT, GREY_SUB, 'left'), f'day_{i:02d}.png')
             for i, t in enumerate(day_names)]

DATE_Y = 302
WD_X = 176
MON_X = WD_X + WD_W + 2     # 228
DAY_X = MON_X + MON_W + 4   # 276

# ---------------------------------------------------------------------------
# 6. Bottom row: live steps digits
# ---------------------------------------------------------------------------
STEP_FONT = gsf(25, wght=380, wdth=100, rond=10)
STEP_W, STEP_H = 15, 28
step_digits = [save(render_digit(str(i), STEP_FONT, WHITE_SOFT, STEP_W, STEP_H), f's_{i}.png')
               for i in range(10)]
STEP_X = 202
STEP_Y = 353

# ---------------------------------------------------------------------------
# 7. AOD background (466x466 pure black with 4 subtle dim cardinal dots)
# ---------------------------------------------------------------------------
aod_bg = Image.new('RGB', (S, S), (0, 0, 0))
ad = ImageDraw.Draw(aod_bg)
for i in range(4):
    ang = math.radians(i * 90 - 90)
    dx = C + 194 * math.cos(ang)
    dy = C + 194 * math.sin(ang)
    ad.ellipse((dx - 2, dy - 2, dx + 2, dy + 2), fill=AOD_DOT)
aod_bg_path = save(aod_bg, 'aod_bg.png')

# ---------------------------------------------------------------------------
# 8. Build spec.json
# ---------------------------------------------------------------------------
spec = {
    'name': 'Lunar Ring',
    'preview': 'thumb.png',
    'elements': [
        {'type': 'image', 'image': bg_path, 'x': 0, 'y': 0},
        {'type': 'image', 'source': 'battery', 'max': 100, 'images': ring_paths,
         'x': RING_OFF, 'y': RING_OFF},
        {'type': 'image', 'source': 'battery', 'max': 100, 'images': bat_paths,
         'x': BAT_X, 'y': BAT_Y},
        {'type': 'number', 'source': 'hour_auto', 'digits': hour_digits,
         'x': HOUR_X, 'y': TIME_Y, 'length': 2, 'zero_pad': True},
        {'type': 'number', 'source': 'minute', 'digits': min_digits,
         'x': MIN_X, 'y': TIME_Y, 'length': 2, 'zero_pad': True},
        {'type': 'image', 'source': 'weekday', 'images': wd_paths,
         'x': WD_X, 'y': DATE_Y},
        {'type': 'image', 'source': 'month', 'images': mon_paths,
         'x': MON_X, 'y': DATE_Y},
        {'type': 'image', 'source': 'day', 'images': day_paths,
         'x': DAY_X, 'y': DATE_Y},
        {'type': 'number', 'source': 'steps', 'digits': step_digits,
         'x': STEP_X, 'y': STEP_Y, 'length': 5, 'zero_pad': False},
    ],
    'aod': {
        'preview': 'aod_thumb.png',
        'elements': [
            {'type': 'image', 'image': aod_bg_path, 'x': 0, 'y': 0},
            {'type': 'number', 'source': 'hour_auto', 'digits': aod_hour_digits,
             'x': HOUR_X, 'y': TIME_Y, 'length': 2, 'zero_pad': True},
            {'type': 'number', 'source': 'minute', 'digits': aod_min_digits,
             'x': MIN_X, 'y': TIME_Y, 'length': 2, 'zero_pad': True},
        ],
    },
}


# ---------------------------------------------------------------------------
# 9. Render populated thumb.png & aod_thumb.png (270x270 RGB)
# ---------------------------------------------------------------------------
def composite_spec(spec_obj, sample, aod=False):
    canvas = Image.new('RGBA', (S, S), (0, 0, 0, 255))
    els = spec_obj['aod']['elements'] if aod else spec_obj['elements']
    for el in els:
        t = el['type']
        x, y = el.get('x', 0), el.get('y', 0)
        src = el.get('source', 'none')
        if t == 'image':
            if 'images' in el:
                paths = el['images']
                val = sample.get(src, 0) % len(paths)
                im = Image.open(os.path.join(D, paths[val])).convert('RGBA')
            else:
                im = Image.open(os.path.join(D, el['image'])).convert('RGBA')
            canvas.alpha_composite(im, (x, y))
        elif t == 'number':
            val = sample.get(src, 0)
            n = el.get('length', 2)
            pad = el.get('zero_pad', True)
            s_val = str(val).zfill(n) if pad else str(val)
            cx = x
            for ch in s_val:
                im = Image.open(os.path.join(D, el['digits'][int(ch)])).convert('RGBA')
                canvas.alpha_composite(im, (cx, y))
                cx += im.width
    return canvas


SAMPLE_MAIN = {
    'hour_auto': 8, 'minute': 30, 'battery': 78,
    'weekday': 0, 'month': 12, 'day': 13, 'steps': 6428,
}
main_full = composite_spec(spec, SAMPLE_MAIN, aod=False)
aod_full = composite_spec(spec, SAMPLE_MAIN, aod=True)

main_full.convert('RGB').resize((270, 270), Image.LANCZOS).save(
    os.path.join(D, 'thumb.png'), optimize=True)
aod_full.convert('RGB').resize((270, 270), Image.LANCZOS).save(
    os.path.join(D, 'aod_thumb.png'), optimize=True)

with open(os.path.join(D, 'spec.json'), 'w') as f:
    json.dump(spec, f, indent=2)

print('Lunar Ring assets, thumbnails, and spec.json generated successfully.')
