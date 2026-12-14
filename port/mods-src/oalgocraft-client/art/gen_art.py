#!/usr/bin/env python3
"""Procedurally generates ALL OalgoCraft client art (original, no third-party textures).

Outputs (pixel art drawn at 1/4 resolution, then upscaled 4x with nearest neighbour):
  textures/gui/title/sky.png   1920x1080  RGB   slowest parallax layer (sky through the 16 Ages)
  textures/gui/title/far.png   2880x1080  RGBA  distant silhouettes
  textures/gui/title/near.png  3840x1080  RGBA  foreground terrain + age landmarks
  textures/gui/title/logo.png  2x logo (the 1x copy goes to the jar root as the mod-list logo)
  documentation/assets/logo.png, logo_1x.png, background_1920x1080.png, panorama_preview.png

Run:  python art/gen_art.py      (from modsrc/oalgocraft-client)
"""
import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
PROJ = os.path.dirname(HERE)
PACK = os.path.dirname(os.path.dirname(PROJ))
RES = os.path.join(PROJ, "src", "main", "resources")
TEX = os.path.join(RES, "assets", "oalgocraft_client", "textures", "gui", "title")
DOC = os.path.join(PACK, "documentation", "assets")
UP = 4          # upscale factor
H = 270         # base height  (x4 = 1080)

AGES = ["Primitive", "Stone", "Copper", "Bronze", "Iron", "Medieval", "Renaissance", "Industrial",
        "Electrical", "Atomic", "Futuristic", "Cosmic", "Divine", "Dimensional", "Oblivion", "Singularity"]


def hx(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


# (sky top, sky horizon, ground top, emissive accent) per age
PAL = [
    ("#3b2d5c", "#ff9a52", "#4f8a32", "#ffb03a"),  # 1 primitive  - dawn
    ("#4d5f9c", "#ffbf7a", "#5a9238", "#e8d9b0"),  # 2 stone
    ("#5f8fcc", "#f4d39a", "#5e9a3a", "#3fd6a8"),  # 3 copper
    ("#6ea6dc", "#ffe3a0", "#6a9c3c", "#ffc84a"),  # 4 bronze
    ("#5a90c8", "#d8ecf4", "#5f9437", "#ff8a3a"),  # 5 iron
    ("#4b74ae", "#f0d2a8", "#5b8c36", "#ffd25a"),  # 6 medieval
    ("#3f5c98", "#f6b676", "#628a3a", "#ffe08a"),  # 7 renaissance
    ("#4c4d60", "#c7a988", "#6e6a5e", "#ff7a2a"),  # 8 industrial
    ("#28365e", "#8ea2c6", "#5d6470", "#7fe0ff"),  # 9 electrical
    ("#263a34", "#d6c070", "#596b4c", "#9dff5a"),  # 10 atomic
    ("#14204e", "#4fc8f0", "#4a5a78", "#4ff0ff"),  # 11 futuristic
    ("#0a0a28", "#6a4ac8", "#3c3f58", "#b28aff"),  # 12 cosmic
    ("#8a6cc8", "#ffe7a6", "#e8dcc0", "#fff2b0"),  # 13 divine
    ("#2a0e4e", "#38d8bc", "#3a2a6a", "#5affe0"),  # 14 dimensional
    ("#0c0412", "#4a1248", "#1a0c22", "#c040ff"),  # 15 oblivion
    ("#000000", "#2a0e06", "#0a0606", "#ff9a3a"),  # 16 singularity
]
PAL = [tuple(hx(c) for c in p) for p in PAL]

BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]], dtype=np.float32) / 16.0 - 0.5


def age_at(u):
    """u in [0,1] across a layer -> continuous age index 0..15"""
    return max(0.0, min(15.0, u * 15.0))


def pal_at(a, k):
    i = int(math.floor(a)); f = a - i
    if i >= 15: return PAL[15][k]
    return mix(PAL[i][k], PAL[i + 1][k], f)


def dither_quantize(arr, step=10):
    h, w = arr.shape[:2]
    b = np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w][..., None]
    q = np.floor(arr[..., :3] / step + 0.5 + b) * step
    out = arr.copy(); out[..., :3] = np.clip(q, 0, 255)
    return out


def upscale(img):
    return img.resize((img.width * UP, img.height * UP), Image.NEAREST)


def save_png(img, path, colors=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if colors:
        if img.mode == "RGBA":
            img = img.quantize(colors=colors, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
        else:
            img = img.quantize(colors=colors, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    img.save(path, optimize=True)
    print(f"  {os.path.relpath(path, PACK)}  {img.size[0]}x{img.size[1]}  {os.path.getsize(path) // 1024} KB")


# ----------------------------------------------------------------------------------------------- SKY
def make_sky():
    W = 480
    rnd = random.Random(1601)
    arr = np.zeros((H, W, 3), dtype=np.float32)
    horizon = 205
    for x in range(W):
        a = age_at(x / (W - 1))
        top, hor = np.array(pal_at(a, 0), np.float32), np.array(pal_at(a, 1), np.float32)
        for y in range(H):
            t = min(1.0, y / horizon) ** 1.6
            arr[y, x] = top + (hor - top) * t
    arr = dither_quantize(arr, 9)
    img = Image.fromarray(arr.astype(np.uint8), "RGB")
    d = ImageDraw.Draw(img)
    # stars: density rises with the ages (night falls over history)
    for _ in range(1400):
        x, y = rnd.randrange(W), rnd.randrange(0, 185)
        a = age_at(x / W)
        if a < 7.5 or rnd.random() > (a - 7.5) / 7.5: continue
        if 12.0 <= a < 13.3: continue  # divine sky is bright
        c = rnd.choice([(255, 255, 255), (255, 240, 200), (200, 220, 255), (255, 210, 255)])
        b = 0.45 + 0.55 * rnd.random()
        bg = img.getpixel((x, y))
        d.point((x, y), fill=mix(bg, c, b))
        if rnd.random() < 0.06:  # sparkle cross
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                d.point((x + dx, y + dy), fill=mix(bg, c, b * 0.5))
    # dawn sun (Primitive)
    cx, cy = 38, 168
    for r, c in ((30, (255, 170, 90)), (24, (255, 190, 110)), (18, (255, 214, 140)), (13, (255, 236, 186)), (9, (255, 250, 230))):
        bg = img.getpixel((cx + r + 2, cy))
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=mix(bg, c, 0.55 if r > 13 else 1.0))
    # moon (Electrical night)
    cx, cy = 262, 46
    d.ellipse((cx - 9, cy - 9, cx + 9, cy + 9), fill=(226, 230, 240))
    d.ellipse((cx - 4, cy - 9, cx + 13, cy + 7), fill=img.getpixel((cx + 16, cy - 12)))
    # Cosmic: ringed planet + small moon
    cx, cy = 344, 58
    d.ellipse((cx - 30, cy - 6, cx + 30, cy + 6), outline=(214, 180, 255))
    d.ellipse((cx - 14, cy - 14, cx + 14, cy + 14), fill=(150, 98, 220))
    d.chord((cx - 14, cy - 14, cx + 14, cy + 14), 200, 340, fill=(186, 140, 250))
    d.arc((cx - 30, cy - 6, cx + 30, cy + 6), 0, 180, fill=(236, 214, 255))
    d.ellipse((318, 96, 326, 104), fill=(120, 200, 230))
    # Divine: god rays
    ray = Image.new("RGBA", (W, H), (0, 0, 0, 0)); rd = ImageDraw.Draw(ray)
    for i, ang in enumerate((-0.45, -0.2, 0.05, 0.3, 0.55)):
        x0 = 386 + i * 4
        rd.polygon([(x0 - 3, -4), (x0 + 3, -4), (x0 + int(200 * math.sin(ang)) + 10, 230), (x0 + int(200 * math.sin(ang)) - 10, 230)],
                   fill=(255, 244, 200, 46))
    img = Image.alpha_composite(img.convert("RGBA"), ray).convert("RGB"); d = ImageDraw.Draw(img)
    # Dimensional: aurora ribbons
    for k, col in enumerate(((90, 255, 220), (220, 90, 255))):
        for x in range(404, 440):
            y = int(40 + 14 * math.sin(x * 0.21 + k * 2.1) + k * 18)
            for j in range(10):
                if (x + j) % 2 == 0:
                    d.point((x, y + j), fill=mix(img.getpixel((x, y + j)), col, 0.55 - j * 0.05))
    # Singularity: black hole + accretion disk + lensing halo
    cx, cy = 458, 74
    for r, c, al in ((26, (255, 120, 40), 0.25), (21, (255, 150, 60), 0.4), (17, (255, 190, 110), 0.6)):
        for yy in range(cy - r, cy + r + 1):
            for xx in range(cx - r, cx + r + 1):
                if 0 <= xx < W and (xx - cx) ** 2 + (yy - cy) ** 2 <= r * r:
                    img.putpixel((xx, yy), mix(img.getpixel((xx, yy)), c, al))
    d.ellipse((cx - 36, cy - 5, cx + 36, cy + 5), outline=(255, 200, 120))
    d.ellipse((cx - 30, cy - 3, cx + 30, cy + 3), outline=(255, 240, 200))
    d.ellipse((cx - 12, cy - 12, cx + 12, cy + 12), fill=(0, 0, 0))
    d.arc((cx - 36, cy - 5, cx + 36, cy + 5), 0, 180, fill=(255, 226, 170))
    return img


# ----------------------------------------------------------------------------------------------- shapes
def R(d, x0, y0, x1, y1, c):
    d.rectangle((min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1)), fill=c)


def P(d, pts, c):
    d.polygon(pts, fill=c)


# ----------------------------------------------------------------------------------------------- FAR
def make_far():
    W = 720
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    rnd = random.Random(77)
    seg = W / 16
    def col(x, k=0.5):
        a = age_at(x / W)
        return mix(pal_at(a, 1), shade(pal_at(a, 0), 0.6), k) + (255,)
    # stepped hills
    for x in range(0, W, 3):
        hgt = 196 + 7 * math.sin(x * 0.031) + 5 * math.sin(x * 0.083 + 1.3) + rnd.randint(-1, 1)
        hgt = int(hgt // 3 * 3)
        R(d, x, hgt, x + 2, H, col(x, 0.55))
    for i in range(16):
        cx = int((i + 0.5) * seg); c = col(cx, 0.68); gy = 200
        lit = PAL[i][3] + (255,)
        if i == 0:   # volcano + smoke
            P(d, [(cx - 22, gy), (cx - 4, gy - 40), (cx + 4, gy - 40), (cx + 22, gy)], c)
            R(d, cx - 2, gy - 41, cx + 2, gy - 39, lit)
            for k in range(6): R(d, cx - 2 + k * 2, gy - 46 - k * 5, cx + 3 + k * 2, gy - 43 - k * 5, col(cx, 0.35))
        elif i == 1:  # jagged mountains
            P(d, [(cx - 22, gy), (cx - 10, gy - 34), (cx - 3, gy - 22), (cx + 6, gy - 44), (cx + 22, gy)], c)
            P(d, [(cx + 3, gy - 38), (cx + 6, gy - 44), (cx + 9, gy - 38)], (236, 236, 240, 255))
        elif i == 2:  # mesas
            R(d, cx - 18, gy - 20, cx - 4, gy, c); R(d, cx + 2, gy - 28, cx + 16, gy, c)
        elif i == 3:  # pyramids
            P(d, [(cx - 20, gy), (cx - 6, gy - 26), (cx + 8, gy)], c)
            P(d, [(cx - 4, gy), (cx + 10, gy - 18), (cx + 24, gy)], col(cx, 0.6))
            R(d, cx - 7, gy - 27, cx - 5, gy - 25, lit)
        elif i == 4:  # hill fort
            P(d, [(cx - 22, gy), (cx - 8, gy - 16), (cx + 8, gy - 16), (cx + 22, gy)], c)
            for k in range(-8, 9, 3): R(d, cx + k, gy - 22, cx + k + 1, gy - 16, c)
        elif i == 5:  # castle on hill
            P(d, [(cx - 22, gy), (cx - 10, gy - 12), (cx + 10, gy - 12), (cx + 22, gy)], c)
            R(d, cx - 9, gy - 30, cx + 9, gy - 12, c); R(d, cx - 12, gy - 38, cx - 7, gy - 12, c); R(d, cx + 7, gy - 38, cx + 12, gy - 12, c)
            for k in (-12, -10, -8, 7, 9, 11): R(d, cx + k, gy - 40, cx + k, gy - 38, c)
            R(d, cx - 1, gy - 24, cx + 1, gy - 21, lit)
        elif i == 6:  # domes
            R(d, cx - 18, gy - 14, cx + 18, gy, c); d.pieslice((cx - 10, gy - 30, cx + 10, gy - 6), 180, 360, fill=c)
            R(d, cx - 1, gy - 36, cx + 1, gy - 18, c); R(d, cx + 14, gy - 30, cx + 17, gy - 14, c)
        elif i == 7:  # factories
            R(d, cx - 20, gy - 14, cx + 20, gy, c)
            for k in range(-20, 20, 8): P(d, [(cx + k, gy - 14), (cx + k + 8, gy - 20), (cx + k + 8, gy - 14)], c)
            for k in (-14, 4, 12):
                R(d, cx + k, gy - 40, cx + k + 3, gy - 14, c)
                for s in range(4): R(d, cx + k + s * 3, gy - 45 - s * 5, cx + k + s * 3 + 4, gy - 42 - s * 5, col(cx, 0.3))
        elif i == 8:  # pylons
            for k in (-16, 0, 16):
                P(d, [(cx + k - 4, gy), (cx + k, gy - 34), (cx + k + 4, gy)], c); R(d, cx + k - 5, gy - 30, cx + k + 5, gy - 29, c)
            for k in (-16, 0):
                for s in range(17): d.point((cx + k + s, gy - 29 + int(3 * math.sin(s / 16 * math.pi))), fill=c)
        elif i == 9:  # cooling towers
            for k, h in ((-10, 30), (10, 26)):
                P(d, [(cx + k - 9, gy), (cx + k - 5, gy - h // 2), (cx + k - 6, gy - h), (cx + k + 6, gy - h), (cx + k + 5, gy - h // 2), (cx + k + 9, gy)], c)
                for s in range(5): R(d, cx + k - 4 + s, gy - h - 4 - s * 5, cx + k + 4 + s, gy - h - 1 - s * 5, (230, 230, 220, 150))
        elif i == 10:  # skyline
            for k, h in ((-20, 30), (-12, 46), (-4, 38), (4, 58), (12, 34), (18, 44)):
                R(d, cx + k, gy - h, cx + k + 6, gy, c)
                for wy in range(gy - h + 3, gy - 2, 4):
                    if rnd.random() < 0.55: d.point((cx + k + 2 + rnd.randint(0, 2), wy), fill=lit)
        elif i == 11:  # launch tower + dish
            R(d, cx - 4, gy - 50, cx + 4, gy, c); R(d, cx - 8, gy - 30, cx + 8, gy - 28, c)
            d.pieslice((cx + 10, gy - 22, cx + 26, gy - 6), 160, 340, fill=c); R(d, cx + 17, gy - 12, cx + 18, gy, c)
            R(d, cx, gy - 54, cx, gy - 50, lit)
        elif i == 12:  # floating islands
            for (ox, oy, w) in ((-14, -70, 12), (10, -92, 9), (2, -50, 6)):
                P(d, [(cx + ox - w, gy + oy), (cx + ox + w, gy + oy), (cx + ox + 2, gy + oy + w), (cx + ox - 2, gy + oy + w)], c)
                R(d, cx + ox - w, gy + oy - 2, cx + ox + w, gy + oy, (240, 232, 200, 255))
        elif i == 13:  # shards
            for k in range(7):
                x0 = cx - 20 + k * 6; y0 = gy - 30 - rnd.randint(0, 40); s = rnd.randint(3, 6)
                P(d, [(x0, y0 - s), (x0 + s, y0), (x0, y0 + s), (x0 - s, y0)], c if k % 2 else lit[:3] + (180,))
        elif i == 14:  # dark spires
            for k in (-18, -8, 2, 12, 20):
                h = rnd.randint(24, 52); P(d, [(cx + k - 4, gy), (cx + k, gy - h), (cx + k + 4, gy)], (20, 6, 26, 255))
        elif i == 15:  # debris spiralling inwards
            for k in range(40):
                ang = k * 0.5; r = 4 + k * 0.9
                x0 = int(cx + r * math.cos(ang)); y0 = int(gy - 70 + r * math.sin(ang) * 0.5)
                R(d, x0, y0, x0 + 1 + k % 2, y0 + 1, (40, 18, 14, 255) if k % 3 else (255, 150, 60, 255))
    return img


# ----------------------------------------------------------------------------------------------- NEAR
BLK = 6  # one "block" in base pixels


def block(d, x, y, top, side, grass=False):
    R(d, x, y, x + BLK - 1, y + BLK - 1, side)
    R(d, x, y, x + BLK - 1, y, shade(side, 1.18) if not grass else top)
    R(d, x + BLK - 1, y, x + BLK - 1, y + BLK - 1, shade(side, 0.8))
    if grass:
        R(d, x, y, x + BLK - 1, y + 1, top)
        d.point((x + 1, y + 2), fill=top); d.point((x + 4, y + 2), fill=top)


def make_near():
    W = 960
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    rnd = random.Random(2024)
    seg = W / 16
    base = 234
    cols = W // BLK
    heights = []
    for c in range(cols):
        x = c * BLK
        local = (x % seg) / seg
        flat = abs(local - 0.5) < 0.30
        k = 0 if flat else int(1.2 + math.sin(c * 0.7) + math.sin(c * 0.23 + 2))
        heights.append(base - BLK * max(0, k))
    # terrain
    for c, top_y in enumerate(heights):
        x = c * BLK; a = age_at(x / W); i = min(15, int(a))
        g = pal_at(a, 2)
        dirt = mix((92, 62, 40), (40, 34, 44), a / 15) if i < 12 else mix((50, 40, 70), (12, 8, 14), (a - 12) / 3)
        if i == 12: dirt = (196, 184, 156)
        y = top_y
        first = True
        while y < H:
            if i == 15 and y > top_y + BLK * 2 and rnd.random() < 0.35:  # singularity: ground dissolving
                y += BLK; continue
            sidecol = shade(dirt, 0.92 + 0.12 * rnd.random()) if not first else g
            block(d, x, y, shade(g, 1.15), sidecol if not first else shade(g, 0.85), grass=first and i < 12)
            if i >= 13 and first: R(d, x, y, x + BLK - 1, y, PAL[i][3])
            first = False; y += BLK
        # ores / glints in deeper blocks
        if rnd.random() < 0.25:
            oy = top_y + BLK * rnd.randint(2, 5) + 2
            R(d, x + 2, oy, x + 3, oy + 1, PAL[i][3])
    # landmarks
    for i in range(16):
        cx = int((i + 0.5) * seg); gy = base
        a = age_at(cx / W)
        sil = mix((14, 10, 18), pal_at(a, 0), 0.18) + (255,)
        rim = mix(pal_at(a, 1), (255, 255, 255), 0.1) + (255,)
        lit = PAL[i][3] + (255,)
        dk = shade(sil[:3], 0.7) + (255,)
        if i == 0:  # campfire, lean-to, trees
            P(d, [(cx - 22, gy), (cx - 12, gy - 18), (cx - 2, gy)], sil); P(d, [(cx - 12, gy - 18), (cx - 9, gy - 18), (cx + 1, gy)], rim)
            R(d, cx + 6, gy - 2, cx + 14, gy - 1, dk)
            for k, cc in enumerate(((255, 80, 30), (255, 150, 40), (255, 220, 120))):
                P(d, [(cx + 7 + k, gy - 2), (cx + 10, gy - 12 + k * 3), (cx + 13 - k, gy - 2)], cc + (255,))
            R(d, cx + 18, gy - 26, cx + 20, gy, sil); R(d, cx + 12, gy - 40, cx + 26, gy - 24, sil); R(d, cx + 14, gy - 42, cx + 24, gy - 40, sil)
            R(d, cx - 28, gy - 22, cx - 26, gy, sil); R(d, cx - 33, gy - 34, cx - 21, gy - 20, sil)
        elif i == 1:  # trilithons
            for k in (-18, 6):
                R(d, cx + k, gy - 24, cx + k + 4, gy, sil); R(d, cx + k + 10, gy - 24, cx + k + 14, gy, sil); R(d, cx + k - 1, gy - 29, cx + k + 15, gy - 25, sil)
                R(d, cx + k - 1, gy - 29, cx + k + 15, gy - 29, rim)
            R(d, cx - 4, gy - 16, cx, gy, sil)
        elif i == 2:  # copper hut + green dome
            R(d, cx - 16, gy - 16, cx + 6, gy, sil); d.pieslice((cx - 14, gy - 28, cx + 4, gy - 6), 180, 360, fill=lit)
            d.pieslice((cx - 12, gy - 26, cx + 2, gy - 8), 200, 300, fill=shade(lit[:3], 1.25) + (255,)); R(d, cx - 8, gy - 8, cx - 4, gy, (255, 170, 80, 255))
            R(d, cx + 14, gy - 10, cx + 22, gy, sil)
        elif i == 3:  # bronze ziggurat
            for s in range(5):
                R(d, cx - 22 + s * 4, gy - 7 * (s + 1), cx + 22 - s * 4, gy - 7 * s, sil)
                R(d, cx - 22 + s * 4, gy - 7 * (s + 1), cx + 22 - s * 4, gy - 7 * (s + 1), rim)
            R(d, cx - 3, gy - 39, cx + 3, gy - 35, lit); R(d, cx - 2, gy - 10, cx + 2, gy, (255, 190, 90, 255))
        elif i == 4:  # iron-age roundhouse + palisade + forge glow
            R(d, cx - 12, gy - 12, cx + 12, gy, sil); P(d, [(cx - 16, gy - 12), (cx, gy - 30), (cx + 16, gy - 12)], sil)
            P(d, [(cx - 1, gy - 30), (cx, gy - 30), (cx + 16, gy - 12), (cx + 14, gy - 12)], rim)
            R(d, cx - 3, gy - 7, cx + 3, gy, lit)
            for k in range(18, 30, 3): P(d, [(cx + k, gy), (cx + k + 1, gy - 16), (cx + k + 2, gy)], sil)
        elif i == 5:  # medieval castle
            R(d, cx - 18, gy - 22, cx + 18, gy, sil); R(d, cx - 24, gy - 36, cx - 14, gy, sil); R(d, cx + 14, gy - 36, cx + 24, gy, sil)
            R(d, cx - 6, gy - 44, cx + 6, gy - 22, sil)
            for k in range(-24, 25, 4):
                top = gy - 40 if abs(k) >= 14 else (gy - 48 if abs(k) <= 6 else gy - 26)
                R(d, cx + k, top, cx + k + 1, top + 3, sil)
            R(d, cx, gy - 58, cx, gy - 48, sil); P(d, [(cx + 1, gy - 58), (cx + 8, gy - 55), (cx + 1, gy - 52)], (200, 40, 40, 255))
            R(d, cx - 4, gy - 10, cx + 4, gy, dk)
            for wx, wy in ((-20, -28), (18, -28), (-2, -36), (10, -14), (-12, -14)): R(d, cx + wx, gy + wy, cx + wx + 1, gy + wy + 2, lit)
        elif i == 6:  # renaissance cathedral
            R(d, cx - 24, gy - 20, cx + 24, gy, sil); R(d, cx - 12, gy - 30, cx + 12, gy - 20, sil)
            d.pieslice((cx - 12, gy - 46, cx + 12, gy - 18), 180, 360, fill=sil); d.arc((cx - 12, gy - 46, cx + 12, gy - 18), 200, 290, fill=rim)
            R(d, cx - 2, gy - 52, cx + 2, gy - 45, sil); R(d, cx, gy - 56, cx, gy - 52, lit)
            R(d, cx + 26, gy - 44, cx + 31, gy, sil); P(d, [(cx + 25, gy - 44), (cx + 28, gy - 52), (cx + 32, gy - 44)], sil)
            for k in range(-20, 21, 6): R(d, cx + k, gy - 14, cx + k + 2, gy - 6, lit)
        elif i == 7:  # industrial factory + smoke
            R(d, cx - 26, gy - 18, cx + 22, gy, sil)
            for k in range(-26, 22, 8): P(d, [(cx + k, gy - 18), (cx + k + 8, gy - 26), (cx + k + 8, gy - 18)], sil); R(d, cx + k + 7, gy - 26, cx + k + 7, gy - 18, rim)
            for k, h in ((-20, 50), (8, 58)):
                R(d, cx + k, gy - h, cx + k + 5, gy - 18, sil)
                for s in range(7):
                    r = 2 + s; sx = cx + k + 2 + s * 4; sy = gy - h - 4 - s * 6
                    d.ellipse((sx - r, sy - r, sx + r, sy + r), fill=(120, 110, 104, max(40, 200 - s * 24)))
            for k in range(-22, 20, 5): R(d, cx + k, gy - 10, cx + k + 2, gy - 7, lit)
        elif i == 8:  # electrical pylon + wires + street lamps
            P(d, [(cx - 10, gy), (cx - 2, gy - 56), (cx + 2, gy - 56), (cx + 10, gy)], sil)
            P(d, [(cx - 6, gy), (cx - 1, gy - 50), (cx + 1, gy - 50), (cx + 6, gy)], (0, 0, 0, 0))
            for yy in range(gy - 50, gy, 8): R(d, cx - 6 + (gy - yy) // 14, yy, cx + 6 - (gy - yy) // 14, yy, sil)
            R(d, cx - 16, gy - 48, cx + 16, gy - 46, sil); R(d, cx - 12, gy - 38, cx + 12, gy - 36, sil)
            for s in range(-30, 31):
                d.point((cx + s, gy - 45 + int(6 * (1 - (abs(s) / 30) ** 2)) - 0), fill=dk)
            for k in (-24, 22):
                R(d, cx + k, gy - 22, cx + k + 1, gy, sil); R(d, cx + k - 1, gy - 24, cx + k + 3, gy - 22, lit)
                d.ellipse((cx + k - 4, gy - 27, cx + k + 6, gy - 18), fill=lit[:3] + (60,))
        elif i == 9:  # atomic cooling tower + reactor dome
            P(d, [(cx - 20, gy), (cx - 13, gy - 22), (cx - 15, gy - 44), (cx + 3, gy - 44), (cx + 1, gy - 22), (cx + 8, gy)], sil)
            R(d, cx - 15, gy - 44, cx + 3, gy - 44, rim)
            for s in range(7):
                r = 4 + s; sx = cx - 6 + s * 2; sy = gy - 50 - s * 6
                d.ellipse((sx - r, sy - r // 2, sx + r, sy + r // 2), fill=(236, 236, 228, max(40, 190 - s * 22)))
            d.pieslice((cx + 10, gy - 22, cx + 30, gy + 2), 180, 360, fill=sil); d.arc((cx + 10, gy - 22, cx + 30, gy + 2), 200, 300, fill=lit)
            d.ellipse((cx + 17, gy - 16, cx + 23, gy - 10), outline=lit)
        elif i == 10:  # futuristic towers
            for k, h, w in ((-24, 46, 8), (-12, 70, 9), (2, 56, 7), (14, 82, 8), (26, 40, 6)):
                P(d, [(cx + k, gy), (cx + k + 1, gy - h), (cx + k + w - 1, gy - h - 4), (cx + k + w, gy)], sil)
                R(d, cx + k + 1, gy - h, cx + k + 1, gy, rim)
                for wy in range(gy - h + 4, gy - 3, 5): R(d, cx + k + 3, wy, cx + k + w - 2, wy, lit if (wy // 5 + k) % 3 else dk)
            R(d, cx - 30, gy - 30, cx + 34, gy - 29, lit[:3] + (200,))
        elif i == 11:  # cosmic rocket
            R(d, cx - 2, gy - 8, cx + 14, gy, sil)
            R(d, cx + 2, gy - 50, cx + 8, gy - 8, (210, 214, 226, 255)); P(d, [(cx + 2, gy - 50), (cx + 5, gy - 60), (cx + 8, gy - 50)], (200, 40, 50, 255))
            P(d, [(cx + 2, gy - 18), (cx - 2, gy - 10), (cx + 2, gy - 10)], (200, 40, 50, 255)); P(d, [(cx + 8, gy - 18), (cx + 12, gy - 10), (cx + 8, gy - 10)], (200, 40, 50, 255))
            R(d, cx + 4, gy - 40, cx + 6, gy - 38, lit)
            R(d, cx - 12, gy - 64, cx - 9, gy, sil)
            for yy in range(gy - 64, gy, 6): R(d, cx - 12, yy, cx - 2, yy, sil)
            d.pieslice((cx + 18, gy - 26, cx + 34, gy - 10), 160, 340, fill=sil); R(d, cx + 25, gy - 16, cx + 26, gy, sil); d.point((cx + 21, gy - 24), fill=lit)
        elif i == 12:  # divine floating temple
            oy = gy - 46
            P(d, [(cx - 22, oy), (cx + 22, oy), (cx + 8, oy + 16), (cx - 8, oy + 16)], (120, 104, 90, 255))
            R(d, cx - 22, oy - 2, cx + 22, oy, (250, 244, 214, 255))
            for k in range(-16, 17, 8): R(d, cx + k, oy - 18, cx + k + 3, oy - 2, (246, 238, 220, 255)); R(d, cx + k + 3, oy - 18, cx + k + 3, oy - 2, (200, 186, 160, 255))
            P(d, [(cx - 20, oy - 18), (cx, oy - 28), (cx + 20, oy - 18)], (255, 236, 160, 255))
            d.ellipse((cx - 5, oy - 38, cx + 5, oy - 34), outline=(255, 246, 190, 255))
            for s in range(8): R(d, cx - 2 + (s % 2), oy + 16 + s * 4, cx - 1 + (s % 2), oy + 18 + s * 4, (190, 230, 255, 200))
        elif i == 13:  # dimensional portal frames
            for k, h in ((-20, 34), (8, 44)):
                R(d, cx + k, gy - h, cx + k + 14, gy, sil); R(d, cx + k + 3, gy - h + 3, cx + k + 11, gy, lit[:3] + (190,))
                for s in range(6): d.point((cx + k + 4 + (s * 3) % 7, gy - h + 6 + s * 5), fill=(255, 255, 255, 255))
            for k in range(5):
                x0 = cx - 24 + k * 12; y0 = gy - 56 - (k % 3) * 8
                R(d, x0, y0, x0 + 4, y0 + 4, sil); R(d, x0, y0, x0 + 4, y0, lit)
        elif i == 14:  # oblivion void cracks + spires
            for k in (-24, -12, 4, 18):
                h = 30 + (k * 7) % 22; P(d, [(cx + k - 5, gy), (cx + k, gy - h), (cx + k + 5, gy)], (10, 2, 14, 255))
                d.line((cx + k, gy - h + 4, cx + k - 2, gy - 4), fill=lit)
            d.line((cx - 30, gy + 4, cx - 10, gy + 16, cx + 4, gy + 8, cx + 26, gy + 22), fill=lit, width=1)
        elif i == 15:  # singularity: ground torn upward into the void
            for k in range(60):
                ang = k * 0.37; r = 2 + k * 0.5
                x0 = int(cx + r * math.cos(ang) * 1.4); y0 = int(gy - 30 - r * math.sin(ang) * 0.7 - k * 0.6)
                c = (60, 28, 20, 255) if k % 4 else lit
                R(d, x0, y0, x0 + (2 if k < 30 else 1), y0 + (2 if k < 30 else 1), c)
    return img


# ----------------------------------------------------------------------------------------------- LOGO
GLYPHS = {  # 8 rows: 0..6 body (x-height rows 2..6), row 7 descender. Original blocky letterforms.
    "O": [".####.", "##..##", "##..##", "##..##", "##..##", "##..##", ".####.", "......"],
    "C": [".#####", "##....", "##....", "##....", "##....", "##....", ".#####", "......"],
    "a": ["......", "......", ".####.", "....##", ".#####", "##..##", ".#####", "......"],
    "l": ["##.", "##.", "##.", "##.", "##.", "##.", ".##", "..."],
    "g": ["......", "......", ".#####", "##..##", "##..##", ".#####", "....##", "#####."],
    "o": ["......", "......", ".####.", "##..##", "##..##", "##..##", ".####.", "......"],
    "r": ["......", "......", "##.###", "####..", "##....", "##....", "##....", "......"],
    "f": ["..###", ".##..", "####.", ".##..", ".##..", ".##..", ".##..", "....."],
    "t": [".##..", ".##..", "#####", ".##..", ".##..", ".##..", "..###", "....."],
}


def make_logo(cell):
    word = "OalgoCraft"
    rows = 8; gap = 1
    width_cells = sum(len(GLYPHS[ch][0]) for ch in word) + gap * (len(word) - 1)
    pad = cell * 2
    Wd, Hd = width_cells * cell + pad * 2, rows * cell + pad * 2
    mask = Image.new("L", (Wd, Hd), 0); md = ImageDraw.Draw(mask)
    face = Image.new("RGBA", (Wd, Hd), (0, 0, 0, 0)); fd = ImageDraw.Draw(face)
    rnd = random.Random(16)
    warm = [hx("#fff1a8"), hx("#ffd04a"), hx("#f0a028"), hx("#c8701c"), hx("#93461a"), hx("#6c2e12")]
    cool = [hx("#f0fbff"), hx("#bfe8f6"), hx("#7cc6e4"), hx("#4c94c0"), hx("#2e6490"), hx("#1c3e62")]
    x = pad
    for n, ch in enumerate(word):
        g = GLYPHS[ch]; ramp = warm if n < 5 else cool
        for r, line in enumerate(g):
            for c, v in enumerate(line):
                if v != "#": continue
                x0, y0 = x + c * cell, pad + r * cell
                md.rectangle((x0, y0, x0 + cell - 1, y0 + cell - 1), fill=255)
                t = r / 7.0
                base = mix(ramp[min(4, int(t * 5))], ramp[min(5, int(t * 5) + 1)], (t * 5) % 1)
                fd.rectangle((x0, y0, x0 + cell - 1, y0 + cell - 1), fill=base + (255,))
                # per-block texture speckle (pixel noise, chunked to 1/5 cell)
                sub = max(1, cell // 5)
                for yy in range(y0, y0 + cell, sub):
                    for xx in range(x0, x0 + cell, sub):
                        k = 0.9 + 0.2 * rnd.random()
                        fd.rectangle((xx, yy, xx + sub - 1, yy + sub - 1), fill=shade(base, k) + (255,))
                b = max(1, cell // 6)
                fd.rectangle((x0, y0, x0 + cell - 1, y0 + b - 1), fill=shade(base, 1.25) + (255,))
                fd.rectangle((x0, y0, x0 + b - 1, y0 + cell - 1), fill=shade(base, 1.12) + (255,))
                fd.rectangle((x0, y0 + cell - b, x0 + cell - 1, y0 + cell - 1), fill=shade(base, 0.72) + (255,))
                fd.rectangle((x0 + cell - b, y0, x0 + cell - 1, y0 + cell - 1), fill=shade(base, 0.8) + (255,))
        x += (len(g[0]) + gap) * cell
    o = max(2, cell // 4)
    outline = mask.filter(ImageFilter.MaxFilter(o * 2 + 1))
    shadow = Image.new("RGBA", (Wd, Hd), (0, 0, 0, 0))
    sh_off = max(3, cell // 2)
    shadow.paste((8, 4, 12, 170), (sh_off, sh_off), outline)
    out = Image.new("RGBA", (Wd, Hd), (0, 0, 0, 0))
    out = Image.alpha_composite(out, shadow)
    ol = Image.new("RGBA", (Wd, Hd), (0, 0, 0, 0)); ol.paste((22, 12, 10, 255), (0, 0), outline)
    out = Image.alpha_composite(out, ol)
    out = Image.alpha_composite(out, face)
    return out.crop(out.getbbox())


def main():
    print("generating OalgoCraft art ...")
    sky, far, near = make_sky(), make_far(), make_near()
    sky4, far4, near4 = upscale(sky), upscale(far), upscale(near)
    save_png(sky4, os.path.join(TEX, "sky.png"))
    save_png(far4, os.path.join(TEX, "far.png"), colors=96)
    save_png(near4, os.path.join(TEX, "near.png"), colors=160)
    logo2 = make_logo(20); logo1 = make_logo(10)
    save_png(logo2, os.path.join(TEX, "logo.png"))
    save_png(logo1, os.path.join(RES, "oalgocraft_logo.png"))
    save_png(logo2, os.path.join(DOC, "logo.png")); save_png(logo1, os.path.join(DOC, "logo_1x.png"))
    # composite 1920x1080 background (middle of the pan) for docs / launcher use
    def crop_mid(layer, t=0.5):
        w = layer.width; x0 = int(t * (w - 1920)); return layer.crop((x0, 0, x0 + 1920, 1080))
    comp = sky4.convert("RGBA")
    comp = Image.alpha_composite(comp, crop_mid(far4)); comp = Image.alpha_composite(comp, crop_mid(near4))
    save_png(comp.convert("RGB"), os.path.join(DOC, "background_1920x1080.png"))
    # full panorama preview (all layers, squeezed to 1920 wide)
    pano = Image.alpha_composite(sky4.resize((3840, 1080), Image.NEAREST).convert("RGBA"), far4.resize((3840, 1080), Image.NEAREST))
    pano = Image.alpha_composite(pano, near4).resize((1920, 540), Image.LANCZOS)
    pd = ImageDraw.Draw(pano)
    for i, nme in enumerate(AGES): pd.text((int((i + 0.5) * 120) - 3 * len(nme), 8), nme, fill=(255, 255, 255, 255))
    save_png(pano.convert("RGB"), os.path.join(DOC, "panorama_preview.png"))


if __name__ == "__main__":
    main()
