#!/usr/bin/env python3
"""Swarm Run 3 (#51) + Run 4 (#63) assets, mipmap & UV patcher for MC 26.4 / NeoForge 26.4.0.32-beta.

Deterministic, idempotent, Python 3.12-compatible --apply / --check script covering
5 jars (4 from #51 + delightful from #63; Draconic-Evolution extended in #63):

  1. environmental-26.4-5.1.0.jar:
     - Top-left transparent RGBA pad all 12 (24x16) huge_shrub_* and large_shrub_*
       block textures to (32x16) (exact integer UV scale 24/32 = 0.75, 16/16 = 1.0) and
       scale visible face UVs [0, 0, 16, 16] -> [0, 0, 12, 16] in the two sole parent
       models using them (extended_cross.json, extended_cross_overlayed.json) so pixel
       art remains 1:1 unstretched. (Without padding the sibling 11 textures,
       SpriteLoader would still drop blocks.png mipmap 4 -> 3.)
     - Place mudglass_pane_side.png (2x16) at offset (7, 0) onto a (16x16) transparent
       RGBA canvas, matching vanilla minecraft:block/template_glass_pane_{post,side,
       side_alt} #edge UVs (u=[7, 9]) with zero model JSON edits.
       Eliminates all 13 non-multiple-of-16 block textures in environmental.
  2. pointblank-neoforge-26.4-2.2.0.jar:
     - Top-left transparent RGBA pad assets/pointblank/textures/block/workstation.png
       (90x90 -> 128x128) (fixes SpriteLoader mip drop 3 -> 1).
     - Update assets/pointblank/geckolib/models/block/workstation.geo.json
       description.texture_width / texture_height 90 -> 128 (all 20 cubes use pixel
       box-UVs [u, v], kept unchanged so GeckoLib renders 1:1 unstretched).
     - Update assets/pointblank/models/block/workstation.json texture_size
       [90, 90] -> [128, 128] (no elements; particle/texture ref only).
  3. Draconic-Evolution-26.4-3.1.4.9999.jar (161 WARNs = 71 + 45 + 45):
     - Move assets/minecraft/atlases/blocks.json (which ONLY adds source "module" /
       prefix "module/") to assets/minecraft/atlases/items.json with canonical type
       "minecraft:directory". In MC 26.4, Material resolves sprites across the split
       blocks/items atlases; ModuleTextures uses its own atlas
       (draconicevolution:textures/atlas/module.png via atlases/module.json) and no
       other mod ships textures/module/. Fixes all 71 CuboidItemModelWrapper
       "Multiple atlases" WARNs on module items (layer0 item/module/* + layer1
       module/* now both live on items.png).
     - Add "textures": {"layer0": "<existing draconicevolution:item/...>"} to the 45
       codechickenlib:class item models inheriting minecraft:item/generated without a
       textures block (matching the 46th model wyvern_shovel.json; 22 tools/chestpieces
       use their exact item/tools/<name>.png and 23 3D-rendered QuadCollection.EMPTY
       items use existing semantic item/*.png textures without inventing art). Fixes
       45 TextureSlots$Resolver (#particle -> #layer0) + 45 MaterialBaker (particle)
       WARNs.
     - (#63) Reparent assets/draconicevolution/models/item/structure_block.json from
       missing draconicevolution:block/structure_block to draconicevolution:block/dummy
       (matching blockstates/structure_block.json; fixes 1 ModelDiscovery WARN).
  4. malum-26.4-1.8.2.jar:
     - Clamp all out-of-bounds UV coordinates in assets/malum/models/item/repair_pylon.json
       (16 faces exceeding 16) to [0, 16], matching the upstream block models
       (models/block/repair_pylon.json and repair_pylon_component_middle.json). Fixes
       NativeImage.computeTransparency IllegalArgumentException ([28, 0, 36, 10] in
       32x32 image).
  5. delightful-neoforge-26.4-3.8.1.jar (#63):
     - Top-left transparent RGBA pad the 3 remaining non-multiple-of-16 coaster block
       textures (0 .mcmeta, preserving all #18 patches):
       * coaster/upgrade_aquatic/pike.png (40x40 -> 64x64)
       * coaster/smore.png (24x24 -> 32x32)
       * coaster/neapolitan/banana_bread.png (18x18 -> 32x32)
     - Scale ONLY face UVs referencing each padded texture in its sole block model by
       (src_w/dst_w, src_h/dst_h) (rounded to 5 decimals) and update texture_size so
       pixel art stays 1:1 unstretched.

Notes:
  - --check uses stdlib only (validates PNG dimensions from the 24-byte IHDR header).
    Pillow (PIL) is lazily imported only in --apply when a PNG actually needs padding.
  - Preserves ZipEntry STORED + CRC32 + size on nested .jar entries, uses deterministic
    timestamps on rewritten entries, strips stale META-INF/*.{SF,RSA,DSA,EC} signatures
    only when rewriting a modified jar, and performs atomic replacement only when a jar
    actually changes.
  - --asm-dir is accepted as an optional no-op for CLI parity with sibling patchers.

Usage:
  python port/tools/patch_swarm_run3_assets_26_4.py --apply <mods_dir_or_jar>... [--asm-dir <path>]
  python port/tools/patch_swarm_run3_assets_26_4.py --check <mods_dir_or_jar>... [--asm-dir <path>]
"""

from __future__ import annotations

import argparse
import io
import json
import os
import re
import struct
import sys
import tempfile
import time
import zipfile
import zlib
from pathlib import Path
from typing import Any

ENV_JAR = "environmental-26.4-5.1.0.jar"
PB_JAR = "pointblank-neoforge-26.4-2.2.0.jar"
DE_JAR = "Draconic-Evolution-26.4-3.1.4.9999.jar"
MALUM_JAR = "malum-26.4-1.8.2.jar"
DELIGHTFUL_JAR = "delightful-neoforge-26.4-3.8.1.jar"

TARGET_JARS = (ENV_JAR, PB_JAR, DE_JAR, MALUM_JAR, DELIGHTFUL_JAR)
TARGET_SET = set(TARGET_JARS)

PNG_SIG = b"\x89PNG\r\n\x1a\n"
FIXED_ZIP_TIME = (2026, 1, 1, 0, 0, 0)
SIG_RE = re.compile(r"^META-INF/[^/]+\.(SF|RSA|DSA|EC)$", re.IGNORECASE)

# 1. environmental-26.4-5.1.0.jar
ENV_SHRUB_PNGS = (
    "assets/environmental/textures/block/huge_shrub_bottom.png",
    "assets/environmental/textures/block/huge_shrub_bottom_flowers.png",
    "assets/environmental/textures/block/huge_shrub_bottom_overlay.png",
    "assets/environmental/textures/block/huge_shrub_middle.png",
    "assets/environmental/textures/block/huge_shrub_middle_flowers.png",
    "assets/environmental/textures/block/huge_shrub_top.png",
    "assets/environmental/textures/block/huge_shrub_top_flowers.png",
    "assets/environmental/textures/block/large_shrub_bottom.png",
    "assets/environmental/textures/block/large_shrub_bottom_flowers.png",
    "assets/environmental/textures/block/large_shrub_bottom_overlay.png",
    "assets/environmental/textures/block/large_shrub_top.png",
    "assets/environmental/textures/block/large_shrub_top_flowers.png",
)
ENV_SHRUB_SRC_SIZE = (24, 16)
ENV_SHRUB_DST_SIZE = (32, 16)
ENV_SHRUB_MODELS = {
    "assets/environmental/models/block/extended_cross.json": 4,
    "assets/environmental/models/block/extended_cross_overlayed.json": 12,
}
ENV_PANE_PNG = "assets/environmental/textures/block/mudglass_pane_side.png"
ENV_PANE_SRC_SIZE = (2, 16)
ENV_PANE_DST_SIZE = (16, 16)
ENV_PANE_OFFSET = (7, 0)

# 2. pointblank-neoforge-26.4-2.2.0.jar
PB_WS_PNG = "assets/pointblank/textures/block/workstation.png"
PB_WS_SRC_SIZE = (90, 90)
PB_WS_DST_SIZE = (128, 128)
PB_WS_GEO = "assets/pointblank/geckolib/models/block/workstation.geo.json"
PB_WS_MODEL = "assets/pointblank/models/block/workstation.json"

# 3. Draconic-Evolution-26.4-3.1.4.9999.jar
DE_BLOCKS_ATLAS = "assets/minecraft/atlases/blocks.json"
DE_ITEMS_ATLAS = "assets/minecraft/atlases/items.json"
DE_ITEMS_ATLAS_OBJ = {
    "sources": [
        {
            "type": "minecraft:directory",
            "source": "module",
            "prefix": "module/",
        }
    ]
}
DE_MODULE_SRC_TYPES = {"directory", "minecraft:directory"}

DE_CCL_FALLBACK_TEXTURES: dict[str, str] = {
    "basic_io_crystal": "draconicevolution:item/components/draconium_core",
    "basic_relay_crystal": "draconicevolution:item/components/draconium_core",
    "basic_wireless_crystal": "draconicevolution:item/components/draconium_core",
    "wyvern_io_crystal": "draconicevolution:item/components/wyvern_core",
    "wyvern_relay_crystal": "draconicevolution:item/components/wyvern_core",
    "wyvern_wireless_crystal": "draconicevolution:item/components/wyvern_core",
    "draconic_io_crystal": "draconicevolution:item/components/awakened_core",
    "draconic_relay_crystal": "draconicevolution:item/components/awakened_core",
    "draconic_wireless_crystal": "draconicevolution:item/components/awakened_core",
    "chaos_shard": "draconicevolution:item/chaos_crystal",
    "small_chaos_frag": "draconicevolution:item/chaos_crystal",
    "medium_chaos_frag": "draconicevolution:item/chaos_crystal",
    "large_chaos_frag": "draconicevolution:item/chaos_crystal",
    "draconium_chest": "draconicevolution:item/components/draconium_ingot",
    "mob_soul": "draconicevolution:item/components/dragon_heart",
    "reactor_core": "draconicevolution:item/components/chaotic_core",
    "reactor_injector": "draconicevolution:item/components/chaotic_core",
    "reactor_stabilizer": "draconicevolution:item/components/chaotic_core",
    "reactor_prt_focus_ring": "draconicevolution:item/components/draconic_energy_core",
    "reactor_prt_in_rotor": "draconicevolution:item/components/draconic_energy_core",
    "reactor_prt_out_rotor": "draconicevolution:item/components/draconic_energy_core",
    "reactor_prt_rotor_full": "draconicevolution:item/components/draconic_energy_core",
    "reactor_prt_stab_frame": "draconicevolution:item/components/draconic_energy_core",
}

DE_CCL_EXPECTED_TOOLS = (
    "chaotic_axe",
    "chaotic_bow",
    "chaotic_chestpiece",
    "chaotic_hoe",
    "chaotic_pickaxe",
    "chaotic_shovel",
    "chaotic_staff",
    "chaotic_sword",
    "draconic_axe",
    "draconic_bow",
    "draconic_chestpiece",
    "draconic_hoe",
    "draconic_pickaxe",
    "draconic_shovel",
    "draconic_staff",
    "draconic_sword",
    "wyvern_axe",
    "wyvern_bow",
    "wyvern_chestpiece",
    "wyvern_hoe",
    "wyvern_pickaxe",
    "wyvern_sword",
)

DE_CCL_LAYER0_MAP: dict[str, str] = {
    **{stem: f"draconicevolution:item/tools/{stem}" for stem in DE_CCL_EXPECTED_TOOLS},
    **DE_CCL_FALLBACK_TEXTURES,
}
DE_STRUCTURE_BLOCK_ITEM = "assets/draconicevolution/models/item/structure_block.json"
DE_STRUCTURE_BLOCK_OLD_PARENT = "draconicevolution:block/structure_block"
DE_STRUCTURE_BLOCK_NEW_PARENT = "draconicevolution:block/dummy"
DE_DUMMY_BLOCK_MODEL = "assets/draconicevolution/models/block/dummy.json"

# 4. malum-26.4-1.8.2.jar
MALUM_PYLON_ITEM = "assets/malum/models/item/repair_pylon.json"

# 5. delightful-neoforge-26.4-3.8.1.jar (#63)
DELIGHTFUL_COASTER_SPECS: tuple[dict[str, Any], ...] = (
    {
        "png": "assets/delightful/textures/block/coaster/upgrade_aquatic/pike.png",
        "tex_id": "delightful:block/coaster/upgrade_aquatic/pike",
        "model": "assets/delightful/models/block/coaster/upgrade_aquatic/pike.json",
        "src_size": (40, 40),
        "dst_size": (64, 64),
    },
    {
        "png": "assets/delightful/textures/block/coaster/smore.png",
        "tex_id": "delightful:block/coaster/smore",
        "model": "assets/delightful/models/block/coaster/smore.json",
        "src_size": (24, 24),
        "dst_size": (32, 32),
    },
    {
        "png": "assets/delightful/textures/block/coaster/neapolitan/banana_bread.png",
        "tex_id": "delightful:block/coaster/neapolitan/banana_bread",
        "model": "assets/delightful/models/block/coaster/neapolitan/banana_bread.json",
        "src_size": (18, 18),
        "dst_size": (32, 32),
    },
)


def read_png_size(data: bytes) -> tuple[int, int]:
    if len(data) < 24 or data[:8] != PNG_SIG or data[12:16] != b"IHDR":
        raise ValueError("Invalid PNG header")
    return struct.unpack(">II", data[16:24])


def pad_png_rgba(
    data: bytes,
    src_size: tuple[int, int],
    dst_size: tuple[int, int],
    offset: tuple[int, int] = (0, 0),
) -> bytes:
    from PIL import Image  # Lazy import so --check stays stdlib-only.

    with Image.open(io.BytesIO(data)) as im:
        if im.size != src_size:
            raise ValueError(f"Expected PNG size {src_size}, got {im.size}")
        rgba = im.convert("RGBA")
        canvas = Image.new("RGBA", dst_size, (0, 0, 0, 0))
        canvas.paste(rgba, offset)
        out = io.BytesIO()
        canvas.save(out, format="PNG", optimize=True)
        return out.getvalue()


def dump_json(obj: Any) -> bytes:
    return (json.dumps(obj, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def _atomic_replace(src: Path, dst: Path, retries: int = 8) -> None:
    last_err: OSError | None = None
    for attempt in range(retries):
        try:
            os.replace(src, dst)
            return
        except PermissionError as exc:
            last_err = exc
            time.sleep(0.15 * (attempt + 1))
    assert last_err is not None
    raise last_err


def rewrite_jar(
    jar_path: Path,
    replacements: dict[str, bytes],
    removals: set[str] | None = None,
) -> None:
    removals = removals or set()
    if not replacements and not removals:
        return

    fd, tmp_name = tempfile.mkstemp(
        prefix=jar_path.name + ".",
        suffix=".tmp",
        dir=str(jar_path.parent),
    )
    os.close(fd)
    tmp_path = Path(tmp_name)
    try:
        written: set[str] = set()
        with (
            zipfile.ZipFile(jar_path, "r") as zin,
            zipfile.ZipFile(tmp_path, "w") as zout,
        ):
            for zi in zin.infolist():
                name = zi.filename
                if name in removals or SIG_RE.match(name):
                    continue
                if name in replacements:
                    payload = replacements[name]
                    written.add(name)
                    zinfo = zipfile.ZipInfo(filename=name, date_time=FIXED_ZIP_TIME)
                    ctype = (
                        zipfile.ZIP_STORED
                        if (name.endswith(".jar") and zi.compress_type == zipfile.ZIP_STORED)
                        else zipfile.ZIP_DEFLATED
                    )
                    zinfo.compress_type = ctype
                    zinfo.external_attr = zi.external_attr
                    if ctype == zipfile.ZIP_STORED:
                        zinfo.file_size = len(payload)
                        zinfo.CRC = zlib.crc32(payload) & 0xFFFFFFFF
                    zout.writestr(zinfo, payload)
                else:
                    payload = zin.read(name)
                    zinfo = zipfile.ZipInfo(filename=name, date_time=zi.date_time)
                    zinfo.compress_type = zi.compress_type
                    zinfo.external_attr = zi.external_attr
                    zinfo.comment = zi.comment
                    zinfo.extra = zi.extra
                    if zi.compress_type == zipfile.ZIP_STORED:
                        zinfo.file_size = len(payload)
                        zinfo.CRC = zlib.crc32(payload) & 0xFFFFFFFF
                    zout.writestr(zinfo, payload)

            for name in sorted(replacements):
                if name in written:
                    continue
                payload = replacements[name]
                zinfo = zipfile.ZipInfo(filename=name, date_time=FIXED_ZIP_TIME)
                zinfo.compress_type = zipfile.ZIP_DEFLATED
                zout.writestr(zinfo, payload)

        _atomic_replace(tmp_path, jar_path)
    finally:
        tmp_path.unlink(missing_ok=True)


def _find_non16_block_pngs(
    zf: zipfile.ZipFile,
    names: set[str],
    prefix: str,
) -> list[str]:
    issues: list[str] = []
    for n in sorted(names):
        if not (n.startswith(prefix) and n.endswith(".png")):
            continue
        w, h = read_png_size(zf.read(n))
        mc = n + ".mcmeta"
        if mc in names:
            meta = json.loads(zf.read(mc).decode("utf-8-sig"))
            anim = meta.get("animation")
            if isinstance(anim, dict):
                fw = int(anim.get("width", min(w, h)))
                fh = int(anim.get("height", min(w, h)))
                if fw <= 0 or fh <= 0 or fw % 16 != 0 or fh % 16 != 0:
                    issues.append(f"{n}: animated frame {fw}x{fh} (sheet {w}x{h}) not divisible by 16")
                frames = anim.get("frames")
                if isinstance(frames, list) and (
                    len(frames) == 0
                    or any((isinstance(f, int) and f < 0) or (isinstance(f, dict) and int(f.get("index", 0)) < 0) for f in frames)
                ):
                    issues.append(f"{mc}: invalid animation frames")
                continue
        if w % 16 != 0 or h % 16 != 0:
            issues.append(f"{n}: size {w}x{h} not divisible by 16")
    return issues


def _is_num(x: Any) -> bool:
    return isinstance(x, (int, float)) and not isinstance(x, bool)


def _clamp_uv_val(v: Any) -> Any:
    if not _is_num(v):
        return v
    fv = float(v)
    if fv < 0.0:
        return 0
    if fv > 16.0:
        return 16
    if isinstance(v, float) and fv.is_integer():
        return int(fv)
    return v


def _is_de_module_blocks_atlas(obj: Any) -> bool:
    if not isinstance(obj, dict):
        return False
    sources = obj.get("sources")
    if not isinstance(sources, list) or len(sources) != 1:
        return False
    s0 = sources[0]
    return (
        isinstance(s0, dict)
        and s0.get("type") in DE_MODULE_SRC_TYPES
        and s0.get("source") == "module"
        and s0.get("prefix") == "module/"
    )


def _check_env(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for n in ENV_SHRUB_PNGS:
            if n not in names:
                issues.append(f"missing {n}")
                continue
            sz = read_png_size(zf.read(n))
            if sz != ENV_SHRUB_DST_SIZE:
                issues.append(f"{n}: size {sz[0]}x{sz[1]} != {ENV_SHRUB_DST_SIZE[0]}x{ENV_SHRUB_DST_SIZE[1]}")
        if ENV_PANE_PNG not in names:
            issues.append(f"missing {ENV_PANE_PNG}")
        else:
            sz = read_png_size(zf.read(ENV_PANE_PNG))
            if sz != ENV_PANE_DST_SIZE:
                issues.append(f"{ENV_PANE_PNG}: size {sz[0]}x{sz[1]} != {ENV_PANE_DST_SIZE[0]}x{ENV_PANE_DST_SIZE[1]}")
        for mpath, expected_scaled in ENV_SHRUB_MODELS.items():
            if mpath not in names:
                issues.append(f"missing {mpath}")
                continue
            data = json.loads(zf.read(mpath).decode("utf-8-sig"))
            scaled = 0
            bad = 0
            for el in data.get("elements") or []:
                for fv in (el.get("faces") or {}).values():
                    uv = fv.get("uv")
                    if uv == [0, 0, 0, 0]:
                        continue
                    if uv == [0, 0, 12, 16]:
                        scaled += 1
                    else:
                        bad += 1
            if scaled != expected_scaled or bad != 0:
                issues.append(f"{mpath}: expected {expected_scaled} faces with [0,0,12,16], got scaled={scaled} bad={bad}")
        for msg in _find_non16_block_pngs(zf, names, "assets/environmental/textures/block/"):
            if msg not in issues and not any(msg.startswith(n + ":") for n in (*ENV_SHRUB_PNGS, ENV_PANE_PNG)):
                issues.append(msg)
    return issues


def _apply_env(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    notes: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        padded_shrubs = 0
        for n in ENV_SHRUB_PNGS:
            raw = zf.read(n)
            sz = read_png_size(raw)
            if sz == ENV_SHRUB_SRC_SIZE:
                replacements[n] = pad_png_rgba(raw, ENV_SHRUB_SRC_SIZE, ENV_SHRUB_DST_SIZE, (0, 0))
                padded_shrubs += 1
            elif sz != ENV_SHRUB_DST_SIZE:
                raise RuntimeError(f"{jar_path.name}: unexpected size {sz} for {n}")
        if padded_shrubs:
            notes.append(f"padded {padded_shrubs} shrub PNGs 24x16->32x16 RGBA")

        raw_pane = zf.read(ENV_PANE_PNG)
        sz_pane = read_png_size(raw_pane)
        if sz_pane == ENV_PANE_SRC_SIZE:
            replacements[ENV_PANE_PNG] = pad_png_rgba(
                raw_pane, ENV_PANE_SRC_SIZE, ENV_PANE_DST_SIZE, ENV_PANE_OFFSET
            )
            notes.append("padded mudglass_pane_side.png 2x16->16x16 RGBA @ (7,0)")
        elif sz_pane != ENV_PANE_DST_SIZE:
            raise RuntimeError(f"{jar_path.name}: unexpected size {sz_pane} for {ENV_PANE_PNG}")

        for mpath in ENV_SHRUB_MODELS:
            if mpath not in names:
                raise RuntimeError(f"{jar_path.name}: missing {mpath}")
            data = json.loads(zf.read(mpath).decode("utf-8-sig"))
            changed_faces = 0
            for el in data.get("elements") or []:
                for fv in (el.get("faces") or {}).values():
                    uv = fv.get("uv")
                    if uv == [0, 0, 16, 16]:
                        fv["uv"] = [0, 0, 12, 16]
                        changed_faces += 1
            if changed_faces:
                replacements[mpath] = dump_json(data)
                notes.append(f"{Path(mpath).name}: scaled {changed_faces} faces [0,0,16,16]->[0,0,12,16]")

    if replacements:
        rewrite_jar(jar_path, replacements)
    return notes


def _check_pb(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        if PB_WS_PNG not in names:
            issues.append(f"missing {PB_WS_PNG}")
        else:
            sz = read_png_size(zf.read(PB_WS_PNG))
            if sz != PB_WS_DST_SIZE:
                issues.append(f"{PB_WS_PNG}: size {sz[0]}x{sz[1]} != {PB_WS_DST_SIZE[0]}x{PB_WS_DST_SIZE[1]}")
        if PB_WS_GEO not in names:
            issues.append(f"missing {PB_WS_GEO}")
        else:
            geo = json.loads(zf.read(PB_WS_GEO).decode("utf-8-sig"))
            desc = (geo.get("minecraft:geometry") or [{}])[0].get("description") or {}
            tw, th = desc.get("texture_width"), desc.get("texture_height")
            if (tw, th) != PB_WS_DST_SIZE:
                issues.append(f"{PB_WS_GEO}: texture_width/height=({tw},{th}) != {PB_WS_DST_SIZE}")
        if PB_WS_MODEL not in names:
            issues.append(f"missing {PB_WS_MODEL}")
        else:
            md = json.loads(zf.read(PB_WS_MODEL).decode("utf-8-sig"))
            ts = md.get("texture_size")
            if ts != list(PB_WS_DST_SIZE):
                issues.append(f"{PB_WS_MODEL}: texture_size={ts} != {list(PB_WS_DST_SIZE)}")
        for msg in _find_non16_block_pngs(zf, names, "assets/pointblank/textures/block/"):
            if not msg.startswith(PB_WS_PNG + ":"):
                issues.append(msg)
    return issues


def _apply_pb(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    notes: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        raw = zf.read(PB_WS_PNG)
        sz = read_png_size(raw)
        if sz == PB_WS_SRC_SIZE:
            replacements[PB_WS_PNG] = pad_png_rgba(raw, PB_WS_SRC_SIZE, PB_WS_DST_SIZE, (0, 0))
            notes.append("padded workstation.png 90x90->128x128 RGBA")
        elif sz != PB_WS_DST_SIZE:
            raise RuntimeError(f"{jar_path.name}: unexpected size {sz} for {PB_WS_PNG}")

        geo = json.loads(zf.read(PB_WS_GEO).decode("utf-8-sig"))
        geoms = geo.get("minecraft:geometry")
        if not isinstance(geoms, list) or not geoms:
            raise RuntimeError(f"{jar_path.name}: invalid minecraft:geometry in {PB_WS_GEO}")
        desc = geoms[0].get("description")
        if not isinstance(desc, dict):
            raise RuntimeError(f"{jar_path.name}: missing description in {PB_WS_GEO}")
        if (desc.get("texture_width"), desc.get("texture_height")) != PB_WS_DST_SIZE:
            desc["texture_width"] = PB_WS_DST_SIZE[0]
            desc["texture_height"] = PB_WS_DST_SIZE[1]
            replacements[PB_WS_GEO] = dump_json(geo)
            notes.append("workstation.geo.json: texture_width/height -> 128")

        md = json.loads(zf.read(PB_WS_MODEL).decode("utf-8-sig"))
        if md.get("texture_size") != list(PB_WS_DST_SIZE):
            md["texture_size"] = [PB_WS_DST_SIZE[0], PB_WS_DST_SIZE[1]]
            replacements[PB_WS_MODEL] = dump_json(md)
            notes.append("workstation.json: texture_size -> [128, 128]")

    if replacements:
        rewrite_jar(jar_path, replacements)
    return notes


def _tex_id_to_jar_path(tex_id: str) -> str:
    ns, rel = tex_id.split(":", 1)
    return f"assets/{ns}/textures/{rel}.png"


def _check_de(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        if DE_BLOCKS_ATLAS in names:
            obj = json.loads(zf.read(DE_BLOCKS_ATLAS).decode("utf-8-sig"))
            if _is_de_module_blocks_atlas(obj):
                issues.append(f"{DE_BLOCKS_ATLAS}: still routes module/ into blocks atlas")
            else:
                issues.append(f"{DE_BLOCKS_ATLAS}: unexpected content {obj!r}")
        if DE_ITEMS_ATLAS not in names:
            issues.append(f"missing {DE_ITEMS_ATLAS} (module/ atlas entry)")
        else:
            obj = json.loads(zf.read(DE_ITEMS_ATLAS).decode("utf-8-sig"))
            if not _is_de_module_blocks_atlas(obj):
                issues.append(f"{DE_ITEMS_ATLAS}: unexpected content {obj!r}")

        # Verify all 45 codechickenlib:class models (and any other CCL generated item model)
        missing_tex = 0
        for n in sorted(names):
            if not (n.startswith("assets/draconicevolution/models/item/") and n.endswith(".json")):
                continue
            md = json.loads(zf.read(n).decode("utf-8-sig"))
            if md.get("loader") != "codechickenlib:class":
                continue
            if md.get("parent") not in ("minecraft:item/generated", "item/generated"):
                continue
            tx = md.get("textures")
            if not isinstance(tx, dict) or not tx.get("layer0"):
                missing_tex += 1
                continue
            l0 = tx["layer0"]
            if isinstance(l0, str) and l0.startswith("draconicevolution:"):
                tp = _tex_id_to_jar_path(l0)
                if tp not in names:
                    issues.append(f"{n}: layer0 target {tp} missing in jar")
        if missing_tex:
            issues.append(f"{missing_tex} codechickenlib:class item model(s) missing textures.layer0")

        # Validate module .mcmeta files have no empty frames or negative indices
        for n in sorted(names):
            if n.startswith("assets/draconicevolution/textures/module/") and n.endswith(".mcmeta"):
                meta = json.loads(zf.read(n).decode("utf-8-sig"))
                anim = meta.get("animation")
                if isinstance(anim, dict):
                    frames = anim.get("frames")
                    if isinstance(frames, list) and (
                        len(frames) == 0
                        or any((isinstance(f, int) and f < 0) or (isinstance(f, dict) and int(f.get("index", 0)) < 0) for f in frames)
                    ):
                        issues.append(f"{n}: invalid animation frames")

        # (#63) structure_block item model parent -> draconicevolution:block/dummy
        if DE_DUMMY_BLOCK_MODEL not in names:
            issues.append(f"missing {DE_DUMMY_BLOCK_MODEL}")
        if DE_STRUCTURE_BLOCK_ITEM not in names:
            issues.append(f"missing {DE_STRUCTURE_BLOCK_ITEM}")
        else:
            sb = json.loads(zf.read(DE_STRUCTURE_BLOCK_ITEM).decode("utf-8-sig"))
            if sb.get("parent") != DE_STRUCTURE_BLOCK_NEW_PARENT:
                issues.append(
                    f"{DE_STRUCTURE_BLOCK_ITEM}: parent={sb.get('parent')!r} != {DE_STRUCTURE_BLOCK_NEW_PARENT!r}"
                )
    return issues


def _apply_de(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    removals: set[str] = set()
    notes: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())

        if DE_BLOCKS_ATLAS in names:
            obj = json.loads(zf.read(DE_BLOCKS_ATLAS).decode("utf-8-sig"))
            if not _is_de_module_blocks_atlas(obj):
                raise RuntimeError(f"{jar_path.name}: unexpected {DE_BLOCKS_ATLAS}: {obj!r}")
            removals.add(DE_BLOCKS_ATLAS)
            notes.append("removed assets/minecraft/atlases/blocks.json (module/)")

        need_items_atlas = True
        if DE_ITEMS_ATLAS in names:
            obj = json.loads(zf.read(DE_ITEMS_ATLAS).decode("utf-8-sig"))
            if _is_de_module_blocks_atlas(obj):
                need_items_atlas = False
            else:
                raise RuntimeError(f"{jar_path.name}: unexpected {DE_ITEMS_ATLAS}: {obj!r}")
        if need_items_atlas:
            replacements[DE_ITEMS_ATLAS] = dump_json(DE_ITEMS_ATLAS_OBJ)
            notes.append("added assets/minecraft/atlases/items.json (module/)")

        patched_ccl = 0
        for stem, tex_id in sorted(DE_CCL_LAYER0_MAP.items()):
            tp = _tex_id_to_jar_path(tex_id)
            if tp not in names:
                raise RuntimeError(f"{jar_path.name}: target texture {tp} missing for {stem}")
            mpath = f"assets/draconicevolution/models/item/{stem}.json"
            if mpath not in names:
                raise RuntimeError(f"{jar_path.name}: missing {mpath}")
            md = json.loads(zf.read(mpath).decode("utf-8-sig"))
            if md.get("loader") != "codechickenlib:class":
                raise RuntimeError(f"{jar_path.name}: {mpath} loader is {md.get('loader')!r}, expected codechickenlib:class")
            tx = md.get("textures")
            if isinstance(tx, dict) and tx.get("layer0"):
                continue
            md["textures"] = {"layer0": tex_id}
            replacements[mpath] = dump_json(md)
            patched_ccl += 1
        if patched_ccl:
            notes.append(f"added textures.layer0 to {patched_ccl} codechickenlib:class item models")

        # (#63) structure_block item model parent -> draconicevolution:block/dummy
        if DE_DUMMY_BLOCK_MODEL not in names:
            raise RuntimeError(f"{jar_path.name}: missing {DE_DUMMY_BLOCK_MODEL}")
        if DE_STRUCTURE_BLOCK_ITEM not in names:
            raise RuntimeError(f"{jar_path.name}: missing {DE_STRUCTURE_BLOCK_ITEM}")
        sb = json.loads(zf.read(DE_STRUCTURE_BLOCK_ITEM).decode("utf-8-sig"))
        sb_parent = sb.get("parent")
        if sb_parent == DE_STRUCTURE_BLOCK_OLD_PARENT:
            sb["parent"] = DE_STRUCTURE_BLOCK_NEW_PARENT
            replacements[DE_STRUCTURE_BLOCK_ITEM] = dump_json(sb)
            notes.append("structure_block.json: parent -> draconicevolution:block/dummy")
        elif sb_parent != DE_STRUCTURE_BLOCK_NEW_PARENT:
            raise RuntimeError(f"{jar_path.name}: unexpected {DE_STRUCTURE_BLOCK_ITEM} parent {sb_parent!r}")

    if replacements or removals:
        rewrite_jar(jar_path, replacements, removals)
    return notes


def _check_malum(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        if MALUM_PYLON_ITEM not in zf.namelist():
            return [f"missing {MALUM_PYLON_ITEM}"]
        md = json.loads(zf.read(MALUM_PYLON_ITEM).decode("utf-8-sig"))
        oob = 0
        for el in md.get("elements") or []:
            for fv in (el.get("faces") or {}).values():
                uv = fv.get("uv")
                if isinstance(uv, list) and any(_is_num(x) and not (0.0 <= float(x) <= 16.0) for x in uv):
                    oob += 1
        if oob:
            issues.append(f"{MALUM_PYLON_ITEM}: {oob} face(s) have UV outside [0, 16]")
    return issues


def _apply_malum(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    notes: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        md = json.loads(zf.read(MALUM_PYLON_ITEM).decode("utf-8-sig"))
        clamped_faces = 0
        for el in md.get("elements") or []:
            for fv in (el.get("faces") or {}).values():
                uv = fv.get("uv")
                if not isinstance(uv, list):
                    continue
                new_uv = [_clamp_uv_val(x) for x in uv]
                if any(float(a) != float(b) for a, b in zip(uv, new_uv) if _is_num(a) and _is_num(b)):
                    fv["uv"] = new_uv
                    clamped_faces += 1
        if clamped_faces:
            replacements[MALUM_PYLON_ITEM] = dump_json(md)
            notes.append(f"repair_pylon.json: clamped {clamped_faces} face UVs to [0, 16]")
    if replacements:
        rewrite_jar(jar_path, replacements)
    return notes


def _resolve_tex_ref(textures: dict[str, Any], ref: Any) -> str | None:
    seen: set[str] = set()
    cur = ref
    while isinstance(cur, str) and cur.startswith("#"):
        key = cur[1:]
        if key in seen:
            return None
        seen.add(key)
        cur = textures.get(key)
    return cur if isinstance(cur, str) else None


def _scale_uv_val(v: Any, scale: float) -> Any:
    if not _is_num(v):
        return v
    rv = round(float(v) * scale, 5)
    if rv == 0.0:
        return 0.0
    return rv


def _check_delightful(jar_path: Path) -> list[str]:
    issues: list[str] = []
    known_pngs = {spec["png"] for spec in DELIGHTFUL_COASTER_SPECS}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for spec in DELIGHTFUL_COASTER_SPECS:
            png = spec["png"]
            model = spec["model"]
            tex_id = spec["tex_id"]
            src_w, src_h = spec["src_size"]
            dst_w, dst_h = spec["dst_size"]
            if png not in names:
                issues.append(f"missing {png}")
            else:
                sz = read_png_size(zf.read(png))
                if sz != (dst_w, dst_h):
                    issues.append(f"{png}: size {sz[0]}x{sz[1]} != {dst_w}x{dst_h}")
            if model not in names:
                issues.append(f"missing {model}")
                continue
            md = json.loads(zf.read(model).decode("utf-8-sig"))
            if md.get("texture_size") != [dst_w, dst_h]:
                issues.append(f"{model}: texture_size={md.get('texture_size')} != [{dst_w}, {dst_h}]")
            textures = md.get("textures") or {}
            max_u = 16.0 * src_w / dst_w + 1e-4
            max_v = 16.0 * src_h / dst_h + 1e-4
            oob = 0
            for el in md.get("elements") or []:
                for fv in (el.get("faces") or {}).values():
                    if _resolve_tex_ref(textures, fv.get("texture")) != tex_id:
                        continue
                    uv = fv.get("uv")
                    if not isinstance(uv, list) or len(uv) != 4:
                        oob += 1
                        continue
                    u0, v0, u1, v1 = (float(x) for x in uv)
                    if not (-1e-4 <= u0 <= max_u and -1e-4 <= u1 <= max_u and -1e-4 <= v0 <= max_v and -1e-4 <= v1 <= max_v):
                        oob += 1
            if oob:
                issues.append(f"{model}: {oob} face(s) referencing {tex_id} exceed padded UV bounds")
        for msg in _find_non16_block_pngs(zf, names, "assets/delightful/textures/block/"):
            if not any(msg.startswith(p + ":") for p in known_pngs):
                issues.append(msg)
    return issues


def _apply_delightful(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    notes: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for spec in DELIGHTFUL_COASTER_SPECS:
            png = spec["png"]
            model = spec["model"]
            tex_id = spec["tex_id"]
            src_w, src_h = spec["src_size"]
            dst_w, dst_h = spec["dst_size"]
            if png not in names:
                raise RuntimeError(f"{jar_path.name}: missing {png}")
            raw = zf.read(png)
            sz = read_png_size(raw)
            if sz == (src_w, src_h):
                replacements[png] = pad_png_rgba(raw, (src_w, src_h), (dst_w, dst_h), (0, 0))
                notes.append(f"padded {Path(png).name} {src_w}x{src_h}->{dst_w}x{dst_h} RGBA")
            elif sz != (dst_w, dst_h):
                raise RuntimeError(f"{jar_path.name}: unexpected size {sz} for {png}")

            if model not in names:
                raise RuntimeError(f"{jar_path.name}: missing {model}")
            md = json.loads(zf.read(model).decode("utf-8-sig"))
            ts = md.get("texture_size")
            if ts == [src_w, src_h]:
                textures = md.get("textures") or {}
                sx = src_w / dst_w
                sy = src_h / dst_h
                scaled_faces = 0
                for el in md.get("elements") or []:
                    for fv in (el.get("faces") or {}).values():
                        if _resolve_tex_ref(textures, fv.get("texture")) != tex_id:
                            continue
                        uv = fv.get("uv")
                        if not isinstance(uv, list) or len(uv) != 4:
                            raise RuntimeError(f"{jar_path.name}: missing/invalid uv in {model}")
                        fv["uv"] = [
                            _scale_uv_val(uv[0], sx),
                            _scale_uv_val(uv[1], sy),
                            _scale_uv_val(uv[2], sx),
                            _scale_uv_val(uv[3], sy),
                        ]
                        scaled_faces += 1
                md["texture_size"] = [dst_w, dst_h]
                replacements[model] = dump_json(md)
                notes.append(f"{Path(model).name}: scaled {scaled_faces} faces & texture_size->[{dst_w},{dst_h}]")
            elif ts != [dst_w, dst_h]:
                raise RuntimeError(f"{jar_path.name}: unexpected texture_size {ts} in {model}")
    if replacements:
        rewrite_jar(jar_path, replacements)
    return notes


HANDLERS = {
    ENV_JAR: (_check_env, _apply_env),
    PB_JAR: (_check_pb, _apply_pb),
    DE_JAR: (_check_de, _apply_de),
    MALUM_JAR: (_check_malum, _apply_malum),
    DELIGHTFUL_JAR: (_check_delightful, _apply_delightful),
}


def discover_targets(raw_targets: list[str]) -> list[Path]:
    found: list[Path] = []
    seen: set[Path] = set()
    for raw in raw_targets:
        p = Path(raw)
        if p.is_dir():
            for name in TARGET_JARS:
                cand = p / name
                if cand.is_file():
                    rc = cand.resolve()
                    if rc not in seen:
                        seen.add(rc)
                        found.append(cand)
        elif p.is_file() and p.name in TARGET_SET:
            rc = p.resolve()
            if rc not in seen:
                seen.add(rc)
                found.append(p)
        elif p.is_file():
            continue
        else:
            raise FileNotFoundError(f"Target not found: {p}")
    return found


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Swarm Run 3 (#51) assets patcher & verifier.")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--apply", action="store_true", help="Apply patches idempotently.")
    mode.add_argument("--check", action="store_true", help="Verify patches without modifying jars.")
    parser.add_argument(
        "--asm-dir",
        default=None,
        help="Optional OW2 ASM directory (unused; accepted for CLI parity with sibling patchers).",
    )
    parser.add_argument("targets", nargs="+", help="Mods directory or explicit jar path(s).")
    args = parser.parse_args(argv)

    jars = discover_targets(args.targets)
    if not jars:
        print("No target jars found.", file=sys.stderr)
        return 1

    if args.check:
        total_issues = 0
        for jp in jars:
            check_fn, _ = HANDLERS[jp.name]
            issues = check_fn(jp)
            if issues:
                print(f"[FAIL] {jp.name}:")
                for msg in issues:
                    print(f"  - {msg}")
                total_issues += len(issues)
            else:
                print(f"[OK]   {jp.name}")
        print(f"Checked {len(jars)} jar(s): {total_issues} problem(s).")
        return 0 if total_issues == 0 else 1

    for jp in jars:
        _, apply_fn = HANDLERS[jp.name]
        notes = apply_fn(jp)
        if notes:
            print(f"[PATCH] {jp.name}: " + "; ".join(notes))
        else:
            print(f"[SKIP]  {jp.name}: already patched")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
