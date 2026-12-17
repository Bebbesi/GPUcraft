#!/usr/bin/env python3
"""Generates the OalgoCraft-UI resource pack (resourcepacks/OalgoCraft-UI): original pixel art only.

Widgets follow the title-screen buttons drawn by TitleButtonMixin: dark outline, gold edge, dark brown face and a
gold bevel line. Container backgrounds stay vanilla grey on purpose (modded GUIs are drawn for them).

Every sprite keeps the size of the texture it replaces, and its .mcmeta is copied verbatim: Minecraft reads sprite
metadata from the same pack as the PNG, so a PNG shipped without its .mcmeta would lose the nine-slice scaling.

Run:  python art/gen_ui_pack.py      (from modsrc/oalgocraft-client; needs Pillow + numpy, like gen_art.py)
"""
import json
import os
import random

from PIL import Image, ImageDraw, ImageFilter

from gen_art import GLYPHS, hx, mix, shade

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(HERE)))
PACK = os.path.join(ROOT, "resourcepacks", "OalgoCraft-UI")
MC_WIDGET = os.path.join(PACK, "assets", "minecraft", "textures", "gui", "sprites", "widget")
MC_TITLE = os.path.join(PACK, "assets", "minecraft", "textures", "gui", "title")
JEI_SPRITES = os.path.join(PACK, "assets", "jei", "textures", "gui", "sprites")
JEI_GUI = os.path.join(PACK, "assets", "jei", "gui")


def c(s, a=255):
    return hx(s) + (a,)


# Palette (TitleButtonMixin, launcher, title art)
OUTLINE = (12, 8, 6, 255)            # the mixin's 0xC9000000 drop ring, made opaque
EDGE, EDGE_LIT, EDGE_OFF = c("#C59A47"), c("#FFD977"), c("#665A49")
FACE, FACE_LIT, FACE_OFF = c("#2B211C"), c("#4D3021"), c("#292523")
LINE, LINE_LIT = c("#AD7B39"), c("#FFE6A3")
PANEL, DARK_GOLD = c("#1C1714"), c("#6B5238")
TAGLINE = hx("#E9C77A")

NINE = lambda w, h, b: {"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h, "border": b}}}
# Verbatim copies of the vanilla 1.21.1 metadata (client jar, assets/minecraft/textures/gui/sprites/widget/*.mcmeta).
VANILLA_META = {
    "button": NINE(200, 20, 3), "button_highlighted": NINE(200, 20, 3), "button_disabled": NINE(200, 20, 1),
    "slider": NINE(200, 20, 1), "slider_highlighted": NINE(200, 20, 1),
    "slider_handle": NINE(8, 20, {"left": 2, "top": 2, "right": 2, "bottom": 3}),
    "slider_handle_highlighted": NINE(8, 20, {"left": 2, "top": 2, "right": 2, "bottom": 3}),
    "text_field": NINE(200, 20, 1), "text_field_highlighted": NINE(200, 20, 1),
}
# Verbatim copy of JEI 19.76.1's button_*_v2.png.mcmeta (MIT, mezz).
JEI_META = NINE(20, 20, {"left": 6, "right": 6, "top": 6, "bottom": 6})


def rect(d, x0, y0, x1, y1, col):
    """Inclusive rectangle."""
    if x1 >= x0 and y1 >= y0:
        d.rectangle((x0, y0, x1, y1), fill=col)


def framed(w, h, edge, face, line=None, shade_row=None, outline=OUTLINE):
    """Outline ring, 1px edge ring, flat face; optional bevel line across the first face row and a darker last
    face row. Everything that is not flat lives in the outer 3 px (the nine-slice border)."""
    img = Image.new("RGBA", (w, h), face)
    d = ImageDraw.Draw(img)
    if outline is not None:
        d.rectangle((0, 0, w - 1, h - 1), outline=outline)
        d.rectangle((1, 1, w - 2, h - 2), outline=edge)
        top, bottom = 2, h - 3
    else:
        d.rectangle((0, 0, w - 1, h - 1), outline=edge)
        top, bottom = 1, h - 2
    if shade_row is not None:
        rect(d, top, bottom, w - 1 - top, bottom, shade_row)
    if line is not None:
        rect(d, top, top, w - 1 - top, top, line)
    return img


def save(img, folder, name, meta=None):
    os.makedirs(folder, exist_ok=True)
    path = os.path.join(folder, name + ".png")
    img.save(path, optimize=True)
    if meta is not None:
        with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
            json.dump(meta, f, indent=2)
            f.write("\n")
    print(f"  {os.path.relpath(path, ROOT)}  {img.size[0]}x{img.size[1]}" + ("  +mcmeta" if meta else ""))
    return img


# ----------------------------------------------------------------------------------------------- vanilla widgets
def vanilla_widgets():
    out = {}
    # Buttons (border 3): outline / edge / bevel line on row 2 / face / shade row 17 / edge / outline.
    out["button"] = framed(200, 20, EDGE, FACE, LINE, c("#221A16"))
    out["button_highlighted"] = framed(200, 20, EDGE_LIT, FACE_LIT, LINE_LIT, c("#3D261A"))
    # Disabled buttons have a 1 px border in vanilla: a single muted ring around a flat face.
    out["button_disabled"] = framed(200, 20, EDGE_OFF, FACE_OFF, outline=None)
    # Slider track (border 1): recessed dark panel, dark-gold ring; gold ring when focused.
    out["slider"] = framed(200, 20, DARK_GOLD, PANEL, outline=None)
    out["slider_highlighted"] = framed(200, 20, EDGE_LIT, PANEL, outline=None)
    # Slider handle 8x20 (border l2 t2 r2 b3): a small gold-edged slab with a bright left bevel.
    for name, edge, face, bevel, sh in (("slider_handle", EDGE, c("#5A3F2A"), LINE, c("#3A2A1F")),
                                        ("slider_handle_highlighted", EDGE_LIT, c("#7A5432"), LINE_LIT, c("#523822"))):
        img = framed(8, 20, edge, face, shade_row=sh)
        d = ImageDraw.Draw(img)
        # Left bevel only: rows 2..16 are the vertically tiled centre, so they must stay identical row to row;
        # the centre columns are never tiled because handles are always drawn 8 wide.
        rect(d, 2, 2, 2, 16, bevel)
        out[name] = img
    # Text fields (border 1): near-black well, bevel-gold ring; bright gold ring when focused.
    out["text_field"] = framed(200, 20, LINE, c("#0E0B09"), outline=None)
    out["text_field_highlighted"] = framed(200, 20, EDGE_LIT, c("#0E0B09"), outline=None)
    for name, img in out.items():
        save(img, MC_WIDGET, name, VANILLA_META[name])
    return out


# ----------------------------------------------------------------------------------------------- JEI
JEI_FACE, JEI_FACE_LIT = c("#5C4330"), c("#6E4E34")   # lighter than the vanilla buttons: JEI's grey icons sit on it


def jei_buttons():
    out = {}
    out["button_enabled_v2"] = framed(20, 20, EDGE, JEI_FACE, LINE, c("#46331F"))
    out["button_highlight_v2"] = framed(20, 20, EDGE_LIT, JEI_FACE_LIT, LINE_LIT, c("#553C27"))
    out["button_disabled_v2"] = framed(20, 20, EDGE_OFF, FACE_OFF, c("#3A332D"))
    # Pressed (toggled on): sunk face, dark bevel on top instead of the gold one.
    out["button_pressed_v2"] = framed(20, 20, EDGE, c("#3E2D20"), c("#1E1610"))
    out["button_pressed_highlight_v2"] = framed(20, 20, EDGE_LIT, c("#4D3021"), c("#24180F"))
    for name, img in out.items():
        save(img, JEI_SPRITES, name, JEI_META)
    return out


JEI_COLORS = {
    "_comment": "OalgoCraft-UI: gold accents for JEI. Only keys that exist in JEI 19.76.1's own colors.json; "
                "error/red keys and text on JEI's light-grey panels are left at JEI's defaults.",
    "recipeTransferButtonHighlight": "0x80FFD977",
    "ghostIngredientDragHoverHighlight": "0x80FFD977",
    "ghostIngredientDragTargetHighlight": "0x40C59A47",
    "bookmarkDragPageFlipHighlight": "0x80FFD977",
    "bookmarkDragPageFlipHint": "0x40C59A47",
    "bookmarkedRecipeOverlay": "0x18FFD977",
    "searchFieldText": "0xFFFFF1D2",
    "pageNavigationText": "0xFFFFF1D2",
}


def jei_colors():
    os.makedirs(JEI_GUI, exist_ok=True)
    path = os.path.join(JEI_GUI, "colors.json")
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(JEI_COLORS, f, indent=2)
        f.write("\n")
    print(f"  {os.path.relpath(path, ROOT)}")


# ----------------------------------------------------------------------------------------------- logo pieces
WARM = [hx("#fff1a8"), hx("#ffd04a"), hx("#f0a028"), hx("#c8701c"), hx("#93461a"), hx("#6c2e12")]   # gen_art ramps
COOL = [hx("#f0fbff"), hx("#bfe8f6"), hx("#7cc6e4"), hx("#4c94c0"), hx("#2e6490"), hx("#1c3e62")]


def word_width(word, gap=1):
    return sum(len(GLYPHS[ch][0]) for ch in word) + gap * (len(word) - 1)


def draw_word(face, mask, word, x, y, cell, ramp_for, seed=16, bevel=True):
    """Same blocky letterforms, ramps and block bevel as gen_art.make_logo, at any cell size."""
    fd, md = ImageDraw.Draw(face), ImageDraw.Draw(mask)
    rnd = random.Random(seed)
    for n, ch in enumerate(word):
        g = GLYPHS[ch]
        ramp = ramp_for(n)
        for r, line in enumerate(g):
            for col, v in enumerate(line):
                if v != "#":
                    continue
                x0, y0 = x + col * cell, y + r * cell
                md.rectangle((x0, y0, x0 + cell - 1, y0 + cell - 1), fill=255)
                t = r / 7.0
                base = mix(ramp[min(4, int(t * 5))], ramp[min(5, int(t * 5) + 1)], (t * 5) % 1)
                fd.rectangle((x0, y0, x0 + cell - 1, y0 + cell - 1), fill=base + (255,))
                if not bevel:
                    continue
                sub = max(1, cell // 5)
                if cell >= 8:
                    for yy in range(y0, y0 + cell, sub):
                        for xx in range(x0, x0 + cell, sub):
                            fd.rectangle((xx, yy, xx + sub - 1, yy + sub - 1),
                                         fill=shade(base, 0.9 + 0.2 * rnd.random()) + (255,))
                b = max(1, cell // 6)
                fd.rectangle((x0, y0, x0 + cell - 1, y0 + b - 1), fill=shade(base, 1.25) + (255,))
                fd.rectangle((x0, y0, x0 + b - 1, y0 + cell - 1), fill=shade(base, 1.12) + (255,))
                fd.rectangle((x0, y0 + cell - b, x0 + cell - 1, y0 + cell - 1), fill=shade(base, 0.72) + (255,))
                fd.rectangle((x0 + cell - b, y0, x0 + cell - 1, y0 + cell - 1), fill=shade(base, 0.8) + (255,))
        x += (len(g[0]) + 1) * cell
    return x


# 5x7 capitals for the tagline (original).
FONT = {
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "E": ["#####", "#....", "#....", "####.", "#....", "#....", "#####"],
    "G": [".####", "#....", "#....", "#..##", "#...#", "#...#", ".###."],
    "H": ["#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "I": ["###", ".#.", ".#.", ".#.", ".#.", ".#.", "###"],
    "J": ["..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."],
    "N": ["#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "X": ["#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"],
    "Y": ["#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."],
    " ": ["...", "...", "...", "...", "...", "...", "..."],
}


def text_width(s, px):
    return (sum(len(FONT[ch][0]) for ch in s) + (len(s) - 1)) * px


def draw_text(d, s, x, y, px, col):
    for ch in s:
        g = FONT[ch]
        for r, line in enumerate(g):
            for k, v in enumerate(line):
                if v == "#":
                    d.rectangle((x + k * px, y + r * px, x + (k + 1) * px - 1, y + (r + 1) * px - 1), fill=col)
        x += (len(g[0]) + 1) * px


# ----------------------------------------------------------------------------------------------- loading logo
def mojang_studios():
    """1024x256 banner split in two: LoadingOverlay draws the texture's top half as the left half of the logo
    and its bottom half as the right half (each 120x60 of a 120x120 UV space), additively on the dark background,
    so black means transparent and outlines/shadows are pointless."""
    W, H = 1024, 256
    cell = 14
    face = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    mask = Image.new("L", (W, H), 0)
    total = word_width("OalgoCraft") * cell                  # 64 cells -> 896 px; "Craft" starts exactly at 512
    x0 = (W - total) // 2
    draw_word(face, mask, "OalgoCraft", x0, 34, cell, lambda n: WARM if n < 5 else COOL)
    d = ImageDraw.Draw(face)
    tag = "A JOURNEY THROUGH SIXTEEN AGES"
    px = 4
    tw = text_width(tag, px)
    ty = 34 + 8 * cell + 26
    draw_text(d, tag, (W - tw) // 2, ty, px, TAGLINE + (255,))
    # thin gold rules either side of the tagline
    gold_dim = shade(TAGLINE, 0.55) + (255,)
    for side in (-1, 1):
        xa = (W - tw) // 2 - 28 if side < 0 else (W + tw) // 2 + 28
        xb = x0 + 8 if side < 0 else x0 + total - 8
        rect(d, min(xa, xb), ty + 12, max(xa, xb), ty + 15, gold_dim)
    banner = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    banner.alpha_composite(face)
    tex = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    tex.paste(banner.crop((0, 0, 512, 256)), (0, 0))
    tex.paste(banner.crop((512, 0, 1024, 256)), (0, 256))
    save(tex, MC_TITLE, "mojangstudios")
    return banner, tex


# ----------------------------------------------------------------------------------------------- pack.png
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def pack_png():
    S = 128
    img = Image.new("RGBA", (S, S))
    stops = [(0.0, hx("#14204E")), (0.45, hx("#6A4AC8")), (0.78, hx("#FF9A52")), (1.0, hx("#FFC88A"))]

    def grad(t):
        for (ta, ca), (tb, cb) in zip(stops, stops[1:]):
            if t <= tb:
                return mix(ca, cb, (t - ta) / (tb - ta))
        return stops[-1][1]

    step = 12
    for y in range(0, S, 2):                      # 2x2 "pixels", ordered dither between colour bands
        for x in range(0, S, 2):
            base = grad(y / (S - 1))
            b = BAYER[(y // 2) % 4][(x // 2) % 4] / 16.0 - 0.5
            q = tuple(max(0, min(255, int((v / step + 0.5 + b)) * step)) for v in base)
            img.paste(q + (255,), (x, y, x + 2, y + 2))
    d = ImageDraw.Draw(img)
    rnd = random.Random(7)
    for _ in range(26):                            # a few stars in the night band
        x, y = rnd.randrange(8, S - 8) // 2 * 2, rnd.randrange(8, 44) // 2 * 2
        d.rectangle((x, y, x + 1, y + 1), fill=(255, 244, 214, 255))
    # silhouette hills along the bottom (title art's foreground mood)
    for x in range(0, S, 2):
        h = int(108 + 4 * __import__("math").sin(x * 0.09) + 3 * __import__("math").sin(x * 0.23 + 1))
        h = h // 2 * 2
        d.rectangle((x, h, x + 1, S - 1), fill=(28, 20, 30, 255))
    # logo: two lines, cell 3, black outline + drop shadow like the title logo
    face = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    mask = Image.new("L", (S, S), 0)
    cell = 3
    w1, w2 = word_width("Oalgo") * cell, word_width("Craft") * cell
    y1, y2 = 26, 64
    draw_word(face, mask, "Oalgo", (S - w1) // 2, y1, cell, lambda n: WARM)
    draw_word(face, mask, "Craft", (S - w2) // 2 + 1, y2, cell, lambda n: COOL)
    outline = mask.filter(ImageFilter.MaxFilter(5))
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shadow.paste((8, 4, 12, 150), (2, 2), outline)
    ol = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ol.paste((22, 12, 10, 255), (0, 0), outline)
    img.alpha_composite(shadow)
    img.alpha_composite(ol)
    img.alpha_composite(face)
    # frame: outline + gold edge + bevel, like the buttons
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, S - 1, S - 1), outline=OUTLINE)
    d.rectangle((1, 1, S - 2, S - 2), outline=EDGE)
    d.rectangle((2, 2, S - 3, S - 3), outline=OUTLINE)
    os.makedirs(PACK, exist_ok=True)
    img.save(os.path.join(PACK, "pack.png"), optimize=True)
    print(f"  {os.path.relpath(os.path.join(PACK, 'pack.png'), ROOT)}  {S}x{S}")
    return img


def main():
    print("generating OalgoCraft-UI ...")
    vanilla_widgets()
    jei_buttons()
    jei_colors()
    mojang_studios()
    pack_png()


if __name__ == "__main__":
    main()
