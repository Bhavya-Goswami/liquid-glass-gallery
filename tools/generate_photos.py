#!/usr/bin/env python3
"""Generate the gallery's sample photos (flat-illustration wallpapers).

Running this script (re)creates the JPGs in app/src/main/res/drawable-nodpi/.
The images are deliberately detailed (grain, windows, ridgelines, foam)
because Liquid Glass refraction is invisible over flat colour.

Requires Pillow:  pip install Pillow
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

W, H = 900, 1150
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main",
                   "res", "drawable-nodpi")


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def v_gradient(top, bottom):
    """Vertical gradient via a 1px-wide strip stretched up."""
    strip = Image.new("RGB", (1, H))
    px = strip.load()
    for y in range(H):
        px[0, y] = lerp(top, bottom, y / (H - 1))
    return strip.resize((W, H))


def grain(img, amount=18, seed=7):
    noise = Image.effect_noise((W, H), 28).convert("RGB")
    return Image.blend(img, noise, amount / 255.0)


def ridgeline(draw, base_y, amp, color, seed, jag=0.6):
    rnd = random.Random(seed)
    pts = [(0, H)]
    x = 0
    while x <= W:
        y = base_y + rnd.uniform(-amp, amp)
        pts.append((x, y))
        x += rnd.randint(60, 160)
    pts.append((W, H))
    draw.polygon(pts, fill=color)
    return pts


def sun(draw, cx, cy, r, color):
    draw.ellipse([cx - r, cy - r, cx + r, cy + r], fill=color)


# ---------------------------------------------------------------- nature
def alpine_lake():
    img = v_gradient((135, 206, 235), (240, 244, 200))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 680, 240, 70, (255, 233, 150))
    far = ridgeline(d, 430, 90, (110, 150, 180), 1)
    ridgeline(d, 560, 110, (70, 110, 130), 2)
    # snow caps: light triangles near the far peaks
    for (x, y) in far[2:-2:3]:
        d.polygon([(x - 34, y + 46), (x, y), (x + 34, y + 46),
                   (x + 10, y + 30), (x, y + 42), (x - 12, y + 28)],
                  fill=(245, 250, 255))
    # lake
    d.rectangle([0, 760, W, H], fill=(86, 150, 170))
    for i in range(46):  # reflection ripple dashes
        rnd = random.Random(100 + i)
        x, y = rnd.randint(0, W - 120), rnd.randint(780, H - 30)
        d.line([x, y, x + rnd.randint(30, 110), y],
               fill=(220, 240, 245, 150), width=3)
    d.rectangle([0, 1020, W, H], fill=(52, 96, 84))  # near shore
    return img


def misty_pines():
    img = v_gradient((196, 214, 196), (232, 238, 220))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 250, 220, 55, (255, 248, 210))
    rnd = random.Random(5)
    for layer, (base, col, hgt) in enumerate([
            (520, (128, 158, 138), 260), (700, (84, 122, 96), 340),
            (900, (44, 78, 58), 420), (1080, (22, 48, 36), 500)]):
        # tree triangles row
        x = -20
        while x < W + 40:
            th = hgt * rnd.uniform(0.7, 1.15)
            tw = th * 0.42
            d.polygon([(x, base), (x + tw / 2, base - th), (x + tw, base)],
                      fill=col)
            x += tw * rnd.uniform(0.5, 0.8)
        d.rectangle([0, base - 6, W, H], fill=col)
        # fog band between layers
        d.rectangle([0, base - 90, W, base + 10], fill=(240, 245, 238, 70))
    return img


def desert_dunes():
    img = v_gradient((250, 200, 120), (252, 160, 90))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 450, 330, 110, (255, 240, 190))
    sun(d, 450, 330, 150, (255, 240, 190, 60))
    for i, (base, col) in enumerate([(560, (232, 150, 84)),
                                     (740, (216, 118, 58)),
                                     (930, (188, 88, 44)),
                                     (1080, (150, 62, 34))]):
        pts = []
        for x in range(0, W + 1, 30):
            y = base + math.sin(x / 300.0 + i * 1.7) * 70 + math.sin(x / 90.0) * 10
            pts.append((x, y))
        pts += [(W, H), (0, H)]
        d.polygon(pts, fill=col)
        # crest highlight
        d.line(pts[:-2], fill=(255, 214, 150), width=5)
    return img


def canyon_river():
    img = v_gradient((250, 214, 160), (240, 160, 110))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 720, 200, 60, (255, 246, 210))
    # layered mesas
    ridgeline(d, 420, 40, (196, 110, 76), 11)
    ridgeline(d, 560, 50, (172, 84, 60), 12)
    ridgeline(d, 720, 60, (146, 64, 48), 13)
    # river S-curve
    pts = []
    for t in range(0, 101):
        y = 640 + t * 5
        x = 450 + math.sin(t / 14.0) * 190 * (t / 100.0 + 0.2)
        pts.append((x, y))
    d.line(pts, fill=(110, 180, 190), width=52)
    d.line(pts, fill=(170, 225, 230), width=22)
    for i in range(24):
        rnd = random.Random(50 + i)
        x, y = rnd.randint(30, W - 70), rnd.randint(760, H - 40)
        d.line([x, y, x + rnd.randint(20, 70), y], fill=(255, 230, 200, 130), width=4)
    return img


# ------------------------------------------------------------------ city
def skyline(draw, base, heights, color, seed, lit=(255, 214, 120)):
    rnd = random.Random(seed)
    x = -10
    for h in heights:
        wdt = rnd.randint(70, 130)
        draw.rectangle([x, base - h, x + wdt, base], fill=color)
        if rnd.random() < 0.4:  # antenna
            draw.line([x + wdt / 2, base - h, x + wdt / 2, base - h - 40],
                      fill=color, width=4)
            draw.ellipse([x + wdt / 2 - 6, base - h - 48, x + wdt / 2 + 6,
                          base - h - 36], fill=(255, 90, 90))
        for wy in range(int(base - h + 16), int(base - 14), 30):
            for wx in range(int(x + 10), int(x + wdt - 12), 24):
                if rnd.random() < 0.55:
                    draw.rectangle([wx, wy, wx + 12, wy + 16],
                                   fill=lit if rnd.random() < 0.85 else (180, 220, 255))
        x += wdt + rnd.randint(4, 26)


def city_sunset():
    img = v_gradient((252, 150, 96), (120, 70, 140))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 450, 520, 130, (255, 226, 150))
    rnd = random.Random(3)
    skyline(d, 1010, [rnd.randint(220, 480) for _ in range(9)], (74, 52, 96), 21)
    skyline(d, 1150, [rnd.randint(300, 620) for _ in range(8)], (36, 28, 58), 22)
    return img


def neon_street():
    img = v_gradient((24, 20, 48), (52, 28, 84))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(9)
    # sky gap down the middle, moon at the end of the street
    sun(d, 450, 430, 58, (255, 240, 200))
    sun(d, 450, 430, 84, (255, 240, 200, 50))
    # left and right building blocks (stepped heights), signs on inner faces
    sign_cols = [(255, 64, 140), (64, 220, 255), (255, 200, 64), (120, 255, 170)]
    for side in (0, 1):
        x = 0 if side == 0 else W
        step = 1 if side == 0 else -1
        widths = [190, 100, 70, 55]
        tops = [40, 220, 360, 480]
        for i, (bw, top) in enumerate(zip(widths, tops)):
            x1 = x + step * bw
            col = (34 + i * 7, 30 + i * 6, 62 + i * 9)
            d.rectangle([min(x, x1), top, max(x, x1), 920], fill=col)
            # lit windows on the block
            for wy in range(top + 30, 880, 52):
                for wx in range(min(x, x1) + 18, max(x, x1) - 24, 40):
                    if rnd.random() < 0.6:
                        d.rectangle([wx, wy, wx + 20, wy + 28],
                                    fill=(255, 220, 140) if rnd.random() < 0.8
                                    else (170, 220, 255))
            # vertical neon sign hanging off the inner edge
            if i < 3:
                sx = x1 - step * 6
                scol = sign_cols[(i + side * 2) % 4]
                d.rounded_rectangle([sx - 24, top + 70, sx + 24, top + 250], 10,
                                    fill=(16, 14, 34), outline=scol, width=6)
                for glyph in range(3):
                    gy = top + 105 + glyph * 52
                    d.line([sx - 12, gy, sx + 12, gy], fill=scol, width=6)
                    d.line([sx, gy - 12, sx, gy + 12], fill=scol, width=6)
            x = x1 + step * 14
    # street + glow reflections
    d.rectangle([0, 920, W, H], fill=(20, 16, 38))
    for i in range(40):
        rnd2 = random.Random(200 + i)
        x, y = rnd2.randint(30, W - 90), rnd2.randint(935, H - 20)
        col = sign_cols[i % 4]
        d.line([x, y, x + rnd2.randint(16, 70), y], fill=col + (170,), width=5)
    return img


def night_skyline():
    img = v_gradient((14, 22, 52), (44, 62, 108))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(31)
    for _ in range(220):
        x, y = rnd.randint(0, W), rnd.randint(0, 520)
        r = rnd.choice([1, 1, 2, 2, 3])
        d.ellipse([x, y, x + r, y + r], fill=(255, 255, 255, rnd.randint(140, 255)))
    # moon + crater dots
    sun(d, 700, 180, 62, (242, 240, 220))
    for (cx, cy, r) in [(678, 162, 12), (716, 198, 9), (700, 150, 6)]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(214, 212, 196))
    skyline(d, 1150, [rnd.randint(320, 700) for _ in range(9)], (18, 24, 48), 32)
    return img


def harbor_bridge():
    img = v_gradient((250, 178, 120), (90, 110, 170))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 250, 300, 66, (255, 236, 170))
    rnd = random.Random(41)
    skyline(d, 700, [rnd.randint(120, 300) for _ in range(9)], (96, 100, 142), 42,
            lit=(255, 226, 160))
    # water
    d.rectangle([0, 760, W, H], fill=(66, 96, 150))
    # bridge deck + towers + cables
    d.rectangle([0, 742, W, 772], fill=(40, 44, 70))
    for tx in (230, 670):
        d.rectangle([tx - 16, 430, tx + 16, 770], fill=(52, 56, 88))
        d.rectangle([tx - 16, 560, tx + 16, 592], fill=(52, 56, 88))
    for cx in range(30, W, 62):
        d.line([cx, 600 + abs(cx - 230) * 0.12, cx, 752], fill=(210, 220, 240), width=3)
    d.line([60, 520, 230, 452], fill=(230, 238, 250), width=5)
    d.line([230, 452, 670, 452], fill=(230, 238, 250), width=5)
    d.line([670, 452, 840, 520], fill=(230, 238, 250), width=5)
    for i in range(36):  # water sparkles
        r2 = random.Random(300 + i)
        x, y = r2.randint(0, W - 90), r2.randint(790, H - 24)
        d.line([x, y, x + r2.randint(20, 80), y], fill=(255, 220, 170, 150), width=3)
    return img


# ----------------------------------------------------------------- ocean
def ocean_waves():
    img = v_gradient((150, 220, 235), (240, 250, 240))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 180, 170, 52, (255, 248, 200))
    cols = [(36, 140, 178), (26, 116, 162), (18, 92, 140), (12, 70, 116), (8, 52, 96)]
    for i, col in enumerate(cols):
        base = 480 + i * 140
        pts = []
        for x in range(0, W + 1, 20):
            y = base + math.sin(x / 130.0 + i * 1.3) * 42
            pts.append((x, y))
        pts += [(W, H), (0, H)]
        d.polygon(pts, fill=col)
        # foam crest: dots along the wave line
        for (x, y) in pts[:-2]:
            if x % 60 == 0:
                d.ellipse([x - 14, y - 8, x + 14, y + 8], fill=(245, 252, 252))
    return img


def golden_beach():
    img = v_gradient((252, 196, 130), (250, 238, 190))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 450, 470, 105, (255, 242, 180))
    d.rectangle([0, 640, W, 830], fill=(64, 168, 190))
    for i in range(20):
        rnd = random.Random(400 + i)
        x, y = rnd.randint(0, W - 110), rnd.randint(660, 810)
        d.line([x, y, x + rnd.randint(30, 100), y], fill=(220, 248, 250, 160), width=3)
    # wet-sand reflection band then dry sand
    d.rectangle([0, 830, W, 880], fill=(232, 200, 150))
    d.rectangle([0, 880, W, H], fill=(246, 218, 160))
    rnd = random.Random(7)
    for _ in range(500):  # sand speckle
        x, y = rnd.randint(0, W), rnd.randint(880, H)
        d.ellipse([x, y, x + 3, y + 3], fill=(214, 178, 120))
    # sun reflection path on water
    for i in range(26):
        y = 650 + i * 7
        wdt = 30 + i * 3
        d.line([450 - wdt // 2, y, 450 + wdt // 2, y], fill=(255, 236, 170), width=3)
    return img


def coral_reef():
    img = v_gradient((20, 120, 160), (36, 190, 200))
    d = ImageDraw.Draw(img, "RGBA")
    # light rays
    for i, x in enumerate(range(80, W, 170)):
        d.polygon([(x, 0), (x + 60, 0), (x + 190, H), (x + 60, H)],
                  fill=(255, 255, 255, 26))
    rnd = random.Random(55)
    # seaweed
    for i in range(14):
        x = rnd.randint(20, W - 20)
        top = rnd.randint(650, 900)
        d.line([(x, H), (x + rnd.randint(-40, 40), top)], fill=(38, 170, 120), width=10)
    # coral blobs
    coral_cols = [(252, 130, 110), (255, 170, 90), (240, 110, 160), (255, 210, 110)]
    for i in range(26):
        cx, cy = rnd.randint(30, W - 30), rnd.randint(820, H - 30)
        r = rnd.randint(18, 58)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=coral_cols[i % 4])
        for _ in range(4):
            ox, oy = cx + rnd.randint(-r, r), cy + rnd.randint(-r, r)
            d.ellipse([ox - 8, oy - 8, ox + 8, oy + 8], fill=(255, 255, 255, 120))
    # fish silhouettes
    for i in range(9):
        cx, cy = rnd.randint(80, W - 80), rnd.randint(200, 560)
        s = rnd.randint(22, 44)
        col = [(255, 190, 80), (255, 120, 90), (140, 230, 250)][i % 3]
        d.polygon([(cx - s, cy), (cx, cy - s // 2), (cx + s, cy),
                   (cx, cy + s // 2)], fill=col)
        d.polygon([(cx + s, cy), (cx + s + s // 2, cy - s // 2),
                   (cx + s + s // 2, cy + s // 2)], fill=col)
        d.ellipse([cx - s // 2, cy - 4, cx - s // 2 + 8, cy + 4], fill=(20, 40, 60))
    # bubbles
    for i in range(40):
        x, y = rnd.randint(10, W - 20), rnd.randint(30, H)
        r = rnd.randint(3, 12)
        d.ellipse([x, y, x + r, y + r], outline=(230, 250, 255), width=2)
    return img


def lighthouse():
    img = v_gradient((250, 190, 120), (110, 150, 200))
    d = ImageDraw.Draw(img, "RGBA")
    sun(d, 690, 240, 58, (255, 238, 180))
    # sea + rocks
    d.rectangle([0, 760, W, H], fill=(52, 118, 158))
    rnd = random.Random(61)
    for (cx, cy, r, col) in [(300, 880, 240, (70, 74, 84)), (560, 940, 280, (54, 58, 70)),
                             (180, 960, 200, (44, 48, 60)), (760, 900, 220, (60, 64, 78))]:
        d.ellipse([cx - r, cy - r // 2, cx + r, cy + r // 2], fill=col)
    for i in range(30):
        x, y = rnd.randint(0, W - 80), rnd.randint(780, H - 20)
        d.line([x, y, x + rnd.randint(20, 70), y], fill=(220, 244, 250, 140), width=3)
    # lighthouse on the left rock
    lx = 250
    d.polygon([(lx - 52, 820), (lx - 34, 470), (lx + 34, 470), (lx + 52, 820)],
              fill=(246, 240, 232))
    d.polygon([(lx - 44, 700), (lx - 38, 620), (lx + 38, 620), (lx + 44, 700)],
              fill=(214, 64, 64))
    d.polygon([(lx - 38, 560), (lx - 34, 500), (lx + 34, 500), (lx + 38, 560)],
              fill=(214, 64, 64))
    d.rectangle([lx - 42, 430, lx + 42, 478], fill=(40, 44, 56))
    d.rectangle([lx - 26, 442, lx + 26, 468], fill=(255, 236, 160))
    d.polygon([(lx - 50, 430), (lx, 392), (lx + 50, 430)], fill=(40, 44, 56))
    # light beam
    d.polygon([(lx + 26, 452), (W, 330), (W, 560)], fill=(255, 244, 180, 52))
    return img


# -------------------------------------------------------------- abstract
def prism_facets():
    img = Image.new("RGB", (W, H), (24, 26, 46))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(71)
    palette = [(255, 92, 120), (255, 176, 66), (84, 214, 170),
               (84, 160, 255), (176, 120, 255), (255, 110, 200)]
    for i in range(42):
        cx, cy = rnd.randint(-60, W + 60), rnd.randint(-60, H + 60)
        r = rnd.randint(90, 330)
        n = rnd.choice([3, 3, 4, 5])
        pts = [(cx + r * math.cos(2 * math.pi * k / n + rnd.random()),
                cy + r * math.sin(2 * math.pi * k / n + rnd.random()))
               for k in range(n)]
        d.polygon(pts, fill=palette[i % len(palette)] + (150,))
        d.polygon(pts, outline=(255, 255, 255, 90))
    return img


def neon_orbs():
    img = v_gradient((16, 14, 40), (34, 18, 66))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(81)
    orbs = [((250, 340), 190, (255, 64, 150)), ((620, 520), 240, (64, 180, 255)),
            ((430, 800), 160, (150, 90, 255)), ((720, 240), 110, (64, 255, 190)),
            ((180, 860), 120, (255, 190, 64))]
    for (cx, cy), r, col in orbs:
        for rr in range(r, 0, -6):  # soft radial falloff
            t = rr / r
            c = lerp((18, 16, 44), col, (1 - t) * 0.9)
            d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=c)
        d.ellipse([cx - r // 3, cy - r // 2, cx - r // 6, cy - r // 3],
                  fill=(255, 255, 255, 110))
    for _ in range(160):
        x, y = rnd.randint(0, W), rnd.randint(0, H)
        d.ellipse([x, y, x + 2, y + 2], fill=(255, 255, 255, rnd.randint(90, 220)))
    return img


def contour_lines():
    img = v_gradient((244, 238, 224), (232, 222, 198))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(91)
    centers = [(300, 420), (640, 760)]
    for ci, (cx, cy) in enumerate(centers):
        for ring in range(18, 0, -1):
            pts = []
            for k in range(73):
                a = 2 * math.pi * k / 72
                rr = ring * 34 * (1 + 0.16 * math.sin(a * 3 + ring * 0.7 + ci))
                pts.append((cx + rr * math.cos(a) * 1.25,
                            cy + rr * math.sin(a) * 0.82))
            col = (44, 86, 120) if ring % 2 else (196, 96, 70)
            d.line(pts, fill=col, width=3)
    return img


def halftone_pop():
    img = v_gradient((250, 240, 210), (255, 214, 170))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(101)
    palette = [(232, 64, 96), (250, 150, 40), (40, 160, 180), (90, 80, 200)]
    for row in range(18):
        for coln in range(14):
            cx = 50 + coln * 64
            cy = 50 + row * 64
            # radius grows toward a diagonal wave
            r = 4 + 22 * abs(math.sin((cx + cy) / 260.0))
            d.ellipse([cx - r, cy - r, cx + r, cy + r],
                      fill=palette[(row + coln) % 4])
    # big offset circles on top
    for (cx, cy, r, col) in [(660, 300, 150, (232, 64, 96)),
                             (240, 830, 180, (40, 160, 180)),
                             (640, 880, 90, (250, 150, 40))]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(30, 26, 40), width=6)
    return img


PHOTOS = {
    "alpine_lake": alpine_lake, "misty_pines": misty_pines,
    "desert_dunes": desert_dunes, "canyon_river": canyon_river,
    "city_sunset": city_sunset, "neon_street": neon_street,
    "night_skyline": night_skyline, "harbor_bridge": harbor_bridge,
    "ocean_waves": ocean_waves, "golden_beach": golden_beach,
    "coral_reef": coral_reef, "lighthouse": lighthouse,
    "prism_facets": prism_facets, "neon_orbs": neon_orbs,
    "contour_lines": contour_lines, "halftone_pop": halftone_pop,
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, fn in PHOTOS.items():
        img = grain(fn().convert("RGB"), amount=16, seed=hash(name) % 999)
        img = img.filter(ImageFilter.SMOOTH)
        path = os.path.join(OUT, f"photo_{name}.jpg")
        img.save(path, quality=88)
        print("wrote", path, img.size)
