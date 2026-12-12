#!/usr/bin/env python3
"""Generate original OalgoCraft pixel-art gear icons and worn armor atlases with Pillow."""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
SPEC_PATH = ROOT / "scripts" / "gear_spec.json"
AGE_SLUGS = [
    "primitive", "stone", "copper", "bronze", "wrought_iron", "medieval_steel",
    "arcane_steel", "industrial_steel", "voltaic", "irradiated", "titanium",
    "quantum", "celestial_gold", "dimensional", "abyssal", "singularity",
]
QUEST_AGE_KEYS = [
    "primitive", "stone", "copper", "bronze", "iron", "medieval",
    "renaissance", "industrial", "electrical", "atomic", "futuristic",
    "cosmic", "divine", "dimensional", "oblivion", "singularity",
]
# Per-Age body, highlight, shadow, outline, and accent colors.
PALETTES = [
    ("#A99670", "#E0D0A7", "#67563F", "#342D27", "#B6DDD2"),
    ("#7F8585", "#C1C3B6", "#4D5559", "#282F34", "#B9A47C"),
    ("#B9673D", "#F1B878", "#743D32", "#392B2A", "#FFE0A0"),
    ("#B78342", "#E7C77D", "#704B31", "#382D2A", "#F7E5AC"),
    ("#899097", "#D5D7D1", "#59636C", "#2B333A", "#EAF0EA"),
    ("#758491", "#C4CFD2", "#465563", "#252D39", "#D8E0E2"),
    ("#65658D", "#B9A6E5", "#45415F", "#24243C", "#75D8C8"),
    ("#697681", "#B7BEC1", "#394956", "#202B32", "#CA8C56"),
    ("#48A6A7", "#B2FAE3", "#28646F", "#183342", "#F6D75A"),
    ("#7C8950", "#D8DE72", "#50572F", "#292E25", "#B7F45A"),
    ("#648C9D", "#C9E6E7", "#37596D", "#233748", "#6FDED0"),
    ("#8065C7", "#D3B4FF", "#4A378A", "#261D50", "#72F2E3"),
    ("#D2A743", "#FFF0A0", "#8F5F2A", "#483527", "#FFFCE2"),
    ("#4E89AE", "#C5E7F5", "#344E9B", "#232B56", "#B991FF"),
    ("#40395E", "#9A83C7", "#28233F", "#171622", "#6F54A0"),
    ("#262638", "#7163A9", "#171722", "#0B0B12", "#74E5EF"),
]


def polygon(draw: ImageDraw.ImageDraw, points, colors):
    body, light, shadow, edge, accent = colors
    draw.polygon(points, fill=shadow, outline=edge)
    cx = sum(point[0] for point in points) / len(points)
    cy = sum(point[1] for point in points) / len(points)
    inner = [
        (round(cx + (x - cx) * 0.72), round(cy + (y - cy) * 0.72))
        for x, y in points
    ]
    draw.polygon(inner, fill=body)
    if len(points) >= 2:
        draw.line((points[0], points[1]), fill=light, width=1)


def line(draw: ImageDraw.ImageDraw, points, colors, width=2):
    body, light, shadow, edge, accent = colors
    draw.line(points, fill=edge, width=width + 2)
    draw.line(points, fill=shadow, width=width)
    draw.line(points, fill=body, width=max(1, width - 1))
    if points:
        x, y = points[0]
        draw.point((max(0, min(15, x - 1)), max(0, min(15, y - 1))), fill=light)
        x, y = points[-1]
        draw.point((max(0, min(15, x - 1)), max(0, min(15, y - 1))), fill=accent)


def icon(kind, colors):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    body, light, shadow, edge, accent = colors
    if kind == "pickaxe":
        line(draw, [(7, 7), (8, 10), (8, 15)], colors, 2)
        polygon(draw, [(1, 3), (3, 1), (6, 2), (7, 4), (10, 4), (12, 2),
                       (15, 3), (14, 6), (11, 7), (5, 6), (3, 7)], colors)
        draw.point((3, 3), fill=light)
        draw.point((12, 4), fill=accent)
    elif kind in ("axe", "battle_axe"):
        line(draw, [(8, 6), (8, 15)], colors, 2)
        if kind == "axe":
            polygon(draw, [(6, 2), (12, 1), (15, 3), (14, 7), (11, 8),
                           (8, 6), (5, 7), (3, 5)], colors)
        else:
            polygon(draw, [(6, 2), (10, 1), (11, 3), (14, 2), (15, 5),
                           (13, 8), (10, 7), (8, 9), (6, 7), (3, 8),
                           (1, 5), (3, 2), (5, 3)], colors)
        draw.point((12, 4), fill=light)
    elif kind in ("shovel", "spear", "dagger", "sword", "greatsword", "halberd"):
        if kind == "shovel":
            line(draw, [(8, 7), (8, 15)], colors, 2)
            polygon(draw, [(6, 1), (10, 1), (11, 4), (10, 8), (8, 10),
                           (6, 8), (5, 4)], colors)
            draw.point((7, 3), fill=light)
        elif kind == "spear":
            line(draw, [(8, 4), (8, 15)], colors, 2)
            polygon(draw, [(8, 0), (11, 4), (9, 6), (8, 5), (7, 6), (5, 4)], colors)
            draw.point((8, 2), fill=light)
        elif kind == "dagger":
            line(draw, [(9, 7), (7, 14)], colors, 2)
            polygon(draw, [(8, 1), (11, 5), (10, 8), (7, 7), (5, 5)], colors)
            draw.point((9, 3), fill=light)
        elif kind == "greatsword":
            line(draw, [(8, 9), (8, 15)], colors, 2)
            polygon(draw, [(7, 0), (10, 1), (11, 6), (10, 10), (8, 11),
                           (6, 9), (5, 5)], colors)
            draw.line((6, 7, 10, 5), fill=light, width=1)
            draw.point((9, 3), fill=accent)
        elif kind == "halberd":
            line(draw, [(7, 3), (8, 15)], colors, 2)
            polygon(draw, [(5, 2), (10, 0), (13, 2), (12, 5), (10, 7),
                           (6, 6), (3, 5)], colors)
            draw.point((10, 2), fill=light)
        else:
            line(draw, [(8, 7), (8, 15)], colors, 2)
            polygon(draw, [(7, 0), (9, 1), (12, 6), (10, 8), (6, 8), (4, 6)], colors)
            draw.line((6, 5, 10, 5), fill=light, width=1)
    elif kind == "hoe":
        line(draw, [(7, 5), (8, 15)], colors, 2)
        line(draw, [(5, 4), (11, 3), (13, 4)], colors, 2)
        draw.point((5, 3), fill=light)
        draw.point((12, 3), fill=accent)
    elif kind == "helmet":
        polygon(draw, [(3, 3), (5, 1), (11, 1), (13, 3), (14, 10), (11, 11),
                       (10, 9), (6, 9), (5, 11), (2, 10)], colors)
        draw.line((4, 5, 12, 5), fill=light, width=1)
        draw.rectangle((6, 7, 10, 8), fill=accent)
    elif kind == "chestplate":
        polygon(draw, [(3, 2), (6, 1), (8, 3), (10, 1), (13, 2), (15, 5),
                       (13, 8), (12, 14), (4, 14), (3, 8), (1, 5)], colors)
        draw.line((8, 4, 8, 12), fill=light, width=1)
        draw.point((5, 6), fill=accent)
        draw.point((11, 6), fill=accent)
    elif kind == "leggings":
        polygon(draw, [(2, 2), (14, 2), (13, 7), (11, 8), (11, 14), (9, 15),
                       (8, 9), (7, 15), (5, 14), (5, 8), (3, 7)], colors)
        draw.line((3, 4, 13, 4), fill=light, width=1)
        draw.point((6, 10), fill=accent)
    elif kind == "boots":
        polygon(draw, [(2, 2), (7, 2), (7, 9), (9, 10), (13, 10), (14, 14),
                       (11, 15), (2, 14)], colors)
        polygon(draw, [(9, 2), (14, 2), (14, 8), (12, 9), (12, 13), (10, 14), (8, 12)], colors)
        draw.point((4, 12), fill=light)
        draw.point((11, 11), fill=accent)
    elif kind == "relic":
        polygon(draw, [(8, 0), (12, 3), (15, 8), (11, 13), (8, 15), (5, 13), (1, 8), (4, 3)], colors)
        draw.line((8, 1, 8, 13), fill=light, width=1)
        draw.line((4, 6, 8, 8, 12, 5), fill=accent, width=1)
        draw.point((8, 11), fill=accent)
    elif kind == "attunement":
        draw.ellipse((2, 1, 13, 14), outline=edge, width=2)
        draw.ellipse((4, 3, 11, 12), outline=body, width=2)
        draw.line((4, 8, 12, 8), fill=accent, width=1)
        draw.point((8, 5), fill=light)
        draw.point((8, 11), fill=shadow)
    elif kind == "guide":
        polygon(draw, [(2, 2), (7, 3), (8, 5), (9, 3), (14, 2), (14, 13),
                       (9, 14), (8, 15), (7, 14), (2, 13)], colors)
        draw.line((8, 5, 8, 13), fill=light, width=1)
        draw.line((4, 6, 6, 7), fill=accent, width=1)
        draw.line((10, 6, 12, 6), fill=accent, width=1)
    elif kind == "catalyst":
        polygon(draw, [(8, 0), (10, 5), (15, 8), (10, 10), (8, 16), (6, 10), (1, 8), (6, 5)], colors)
        draw.rectangle((7, 6, 9, 9), fill=light, outline=edge)
        draw.point((8, 7), fill=accent)
    elif kind in ("ingot", "crystal", "core"):
        if kind == "ingot":
            polygon(draw, [(2, 6), (5, 3), (12, 3), (14, 5), (13, 10),
                           (10, 13), (3, 12), (1, 9)], colors)
            draw.line((4, 7, 12, 6), fill=light, width=1)
            draw.line((4, 10, 11, 10), fill=shadow, width=1)
            draw.point((12, 5), fill=accent)
        elif kind == "crystal":
            polygon(draw, [(8, 0), (12, 4), (13, 9), (8, 15), (3, 10), (4, 4)], colors)
            draw.line((8, 1, 8, 13), fill=light, width=1)
            draw.line((5, 5, 8, 7, 11, 4), fill=accent, width=1)
        else:
            polygon(draw, [(8, 1), (12, 3), (14, 7), (12, 12), (8, 15),
                           (4, 12), (2, 7), (4, 3)], colors)
            draw.rectangle((6, 5, 10, 10), fill=body, outline=light)
            draw.point((8, 7), fill=accent)
    else:
        polygon(draw, [(3, 2), (12, 2), (14, 5), (13, 12), (9, 14), (3, 12), (1, 6)], colors)
    return image


def armor_atlas(age_index, leggings=False):
    body, light, shadow, edge, accent = PALETTES[age_index]
    image = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)

    def panel(box):
        x1, y1, x2, y2 = box
        draw.rectangle((x1, y1, x2 - 1, y2 - 1), fill=shadow, outline=edge)
        if x2 - x1 > 3 and y2 - y1 > 3:
            draw.rectangle((x1 + 1, y1 + 1, x2 - 2, y2 - 2), fill=body)
            draw.line((x1 + 1, y1 + 1, x2 - 2, y1 + 1), fill=light, width=1)
            if x2 - x1 > 5:
                draw.line((x1 + 2, y1 + 3, x1 + 2, y2 - 3), fill=accent, width=1)

    if not leggings:
        # Hand-authored helmet, torso, arm, and boot-cuff islands.
        for box in [(0, 0, 16, 16), (16, 16, 40, 32), (40, 16, 56, 32),
                    (48, 0, 64, 16), (0, 16, 16, 32), (16, 0, 32, 16)]:
            panel(box)
        draw.rectangle((4, 6, 11, 7), fill=accent)
        draw.line((19, 20, 37, 20), fill=light, width=1)
    else:
        # Separate leg atlas for the leggings armor material.
        for box in [(0, 0, 16, 16), (16, 0, 32, 16), (0, 16, 16, 32), (16, 16, 32, 32)]:
            panel(box)
        draw.line((7, 3, 7, 12), fill=accent, width=1)
        draw.line((23, 3, 23, 12), fill=light, width=1)
    return image


def main():
    spec = json.loads(SPEC_PATH.read_text(encoding="utf-8"))
    item_dir = ROOT / "kubejs/assets/oalgocraft/textures/item"
    armor_dir = ROOT / "kubejs/assets/oalgocraft/textures/models/armor"
    item_dir.mkdir(parents=True, exist_ok=True)
    armor_dir.mkdir(parents=True, exist_ok=True)

    for item_id, entry in spec.items():
        namespace, path = item_id.split(":", 1)
        if namespace != "oalgocraft":
            continue
        age_index = int(entry["age"]) - 1
        kind = entry["type"]
        if kind == "material":
            shape = "crystal" if path.endswith("_crystal") else "core" if path.endswith("_core") else "ingot"
        else:
            shape = kind
        icon(shape, PALETTES[age_index]).save(item_dir / f"{path}.png")

    # Quest relics and progression items use the same per-Age palettes but have
    # distinct pixel-art templates from the equipment silhouettes.
    for index, key in enumerate(QUEST_AGE_KEYS):
        icon("relic", PALETTES[index]).save(item_dir / f"relic_{key}.png")
    for age in (7, 9, 13, 14, 15, 16):
        icon("attunement", PALETTES[age - 1]).save(item_dir / f"attunement_age{age:02d}.png")
    icon("guide", PALETTES[0]).save(item_dir / "age_guide.png")
    icon("catalyst", PALETTES[15]).save(item_dir / "singularity_catalyst.png")

    for index, slug in enumerate(AGE_SLUGS):
        armor_atlas(index, leggings=False).save(armor_dir / f"{slug}_layer_1.png")
        armor_atlas(index, leggings=True).save(armor_dir / f"{slug}_layer_2.png")
    special_count = len(AGE_SLUGS) + 6 + 2
    print(f"Generated {len(spec) + special_count} item icons and {len(AGE_SLUGS) * 2} armor layer textures.")


if __name__ == "__main__":
    main()
