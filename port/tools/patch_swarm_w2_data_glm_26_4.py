#!/usr/bin/env python3
"""Swarm Wave 2 (#220) GLM & Patchouli WARN patcher for MC 26.4 / NeoForge 26.4.0.32-beta.

Deterministic, idempotent, stdlib-only, Python 3.12-compatible --apply / --check
script covering 9 jars (8 from #220 + modular-routers from #226):

Part A — NeoForge 26.4 LootModifier.codecStart schema (singular "condition" + MC 26.4
LootItemCondition.DIRECT_CODEC dispatch key "type"):
  1. garnished-2.1.9.2+26.4.jar (AddItemModifier extends LootModifier):
     - 9 data/garnished/loot_modifiers/*.json: replace legacy plural "conditions": [c]
       with "condition": c and rename inner dispatch key "condition" -> "type"
       (neoforge:loot_table_id). Fixes 37x artifacts.Artifacts WARNs where garnished
       modifiers fired unconditionally on every loot table.
  2. repurposed_structures-7.8.5+26.4-neoforge.jar (StructureModdedLootImporterApplier):
     - 1 data/repurposed_structures/loot_modifiers/import_modded_loot.json: replace
       "conditions": [c] with "condition": c and inner "condition" -> "type"
       (repurposed_structures:detect_rs_loot_tables).
  3. Immersive-Suite-26.4.jar (ImmersiveArmorsLootModifier extends LootModifier):
     - 1 data/immersive_armors/loot_modifiers/armor_modifier_serializer.json: remove
       empty "conditions": [].
  4. balm-neoforge-26.4-26.4.0.3.jar (NeoForgeBalmLootModifier extends LootModifier):
     - 1 data/balm/loot_modifiers/loot_modifiers.json: remove empty "conditions": [].
  * alexsmobs-2.2.3-neoforge+26.4.jar intentionally NOT modified: bytecode inspection
    confirms all 4 Alex's Mobs modifiers implement IGlobalLootModifier directly with a
    required fieldOf("conditions") array combined via AMPlatform.orConditions(), and
    already use MC 26.4 "type": "neoforge:loot_table_id".

Part B — Patchouli 18/19 fixable WARNs inside owned jars:
  5. pneumaticcraft-repressurized-8.2.25+mc26.4.jar (14 WARNs, 27 files across en_us/
     ja_jp/pt_br; disjoint from patch_swarm_run11_patchouli_26_4.py templates):
     - pneumatic_generator.json & electric_compressor.json: replace removed item icons
       with pneumaticcraft:air_compressor and unknown config flags with
       "!mod:pneumaticcraft" (always-false without triggering unknown-flag WARN).
     - Replace the 3 negated unknown flags (!inWorldPlasticSolidification,
       !securityStationHacking, !inWorldYeastCrafting) with "!mod:pneumaticcraft" and
       remove the 3 positive unknown flags (inWorldPlasticSolidification,
       liquidHopperDispenser, omniHopperDispenser), matching pneumaticcraft-common.toml
       where all 5 settings are true (upstream 26.4 port omitted thirdparty.patchouli).
     - drone_interface.json: convert crafting page referencing absent recipe
       pneumaticcraft:drone_interface to "text" (drop "recipe").
     - upgrades.json: update air_conditioning_upgrade crafting page flag
       "mod:toughasnails" -> "mod:cold_sweat" (matches recipe neoforge:conditions);
       convert radiation_shielding_upgrade crafting page (absent recipe) to "text".
  6. McJty-Suite-26.4.jar (1 WARN):
     - assets/rftoolsbase/patchouli_books/manual/en_us/entries/machines/screen.json:
       remove unregistered "rftoolsutility:computer_module" from extra_recipe_mappings.
  7. irons_spellbooks-26.4-3.16.4.jar (2 WARNs, 4 locales: en_us/ja_jp/zh_cn/zh_tw):
     - entries/progression/late_game.json: update recipe references
       cryomancer_helmet -> cryomancer_helmet_crafting and
       pyromancer_helmet -> pyromancer_helmet_crafting.
  8. Titanium-Suite-26.4.jar (1 WARN, 2 locales: en_us/ja_jp):
     - entries/basics/addons.json: update icon industrialforegoing:range_addon11 ->
       industrialforegoing:range_addon_tier_11.
  9. modular-routers-26.4.0.1.jar (#226, 1 WARN — 19/19th fixable Patchouli WARN,
     2 locales: en_us/ja_jp):
     - entries/filters/ftb_filter_system.json: update icon
       ftbfiltersystem:smart_filter -> modularrouters:bulk_item_filter while keeping
       flag "|mod:ftbfiltersystem" intact (Patchouli parses icon before checking flag).

Notes:
  - Preserves original ZipEntry compress_type (including STORED + size + CRC32) on ALL
    entries, including *-Suite .class entries and nested .jar entries.
  - Strips stale META-INF/*.{SF,RSA,DSA,EC} signatures only when rewriting a jar, and
    performs atomic replacement only when a jar actually changes.
  - --asm-dir is accepted as an optional no-op for CLI parity with sibling patchers.

Usage:
  python port/tools/patch_swarm_w2_data_glm_26_4.py --apply [mods_dir_or_jar...] [--asm-dir <path>]
  python port/tools/patch_swarm_w2_data_glm_26_4.py --check [mods_dir_or_jar...] [--asm-dir <path>]
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import tempfile
import time
import zipfile
import zlib
from pathlib import Path
from typing import Any

GARNISHED_JAR = "garnished-2.1.9.2+26.4.jar"
RS_JAR = "repurposed_structures-7.8.5+26.4-neoforge.jar"
IMMERSIVE_JAR = "Immersive-Suite-26.4.jar"
BALM_JAR = "balm-neoforge-26.4-26.4.0.3.jar"
PNC_JAR = "pneumaticcraft-repressurized-8.2.25+mc26.4.jar"
MCJTY_JAR = "McJty-Suite-26.4.jar"
ISS_JAR = "irons_spellbooks-26.4-3.16.4.jar"
TITANIUM_JAR = "Titanium-Suite-26.4.jar"
MR_JAR = "modular-routers-26.4.0.1.jar"

TARGET_JARS = (
    GARNISHED_JAR,
    RS_JAR,
    IMMERSIVE_JAR,
    BALM_JAR,
    PNC_JAR,
    MCJTY_JAR,
    ISS_JAR,
    TITANIUM_JAR,
    MR_JAR,
)
TARGET_SET = set(TARGET_JARS)

FIXED_ZIP_TIME = (2026, 1, 1, 0, 0, 0)
SIG_RE = re.compile(r"^META-INF/[^/]+\.(?:SF|RSA|DSA|EC)$", re.IGNORECASE)

# Part A: LootModifier JSONs using NeoForge LootModifier.codecStart
GLM_SINGLE_COND_FILES: dict[str, tuple[str, ...]] = {
    GARNISHED_JAR: (
        "data/garnished/loot_modifiers/amber_remnant_from_loot_tables.json",
        "data/garnished/loot_modifiers/antique_swathe_from_loot_tables.json",
        "data/garnished/loot_modifiers/bok_choy_from_loot_tables.json",
        "data/garnished/loot_modifiers/bok_choy_leaf_from_loot_tables.json",
        "data/garnished/loot_modifiers/incandescent_lily_from_loot_tables.json",
        "data/garnished/loot_modifiers/lustrous_pearl_from_loot_tables.json",
        "data/garnished/loot_modifiers/pansophical_daisy_from_loot_tables.json",
        "data/garnished/loot_modifiers/raw_tenebrous_meat_from_loot_tables.json",
        "data/garnished/loot_modifiers/sorrowful_lichen_from_loot_tables.json",
    ),
    RS_JAR: (
        "data/repurposed_structures/loot_modifiers/import_modded_loot.json",
    ),
}
GLM_EMPTY_COND_FILES: dict[str, tuple[str, ...]] = {
    IMMERSIVE_JAR: (
        "data/immersive_armors/loot_modifiers/armor_modifier_serializer.json",
    ),
    BALM_JAR: (
        "data/balm/loot_modifiers/loot_modifiers.json",
    ),
}

# Part B: Patchouli fixes
PNC_LOCALES = ("en_us", "ja_jp", "pt_br")
PNC_FALSE_FLAG = "!mod:pneumaticcraft"
PNC_FALLBACK_ICON = "pneumaticcraft:air_compressor"
PNC_REMOVED_ICONS = frozenset({
    "pneumaticcraft:pneumatic_generator",
    "pneumaticcraft:electric_compressor",
})
PNC_TRUE_FLAGS_REMOVE = frozenset({
    "pneumaticcraft:inWorldPlasticSolidification",
    "pneumaticcraft:liquidHopperDispenser",
    "pneumaticcraft:omniHopperDispenser",
})
PNC_FALSE_FLAGS_REPLACE = frozenset({
    "pneumaticcraft:pneumaticGeneratorEnabled",
    "pneumaticcraft:electricCompressorEnabled",
    "!pneumaticcraft:inWorldPlasticSolidification",
    "!pneumaticcraft:securityStationHacking",
    "!pneumaticcraft:inWorldYeastCrafting",
})
PNC_CONVERT_MISSING_RECIPES = frozenset({
    "pneumaticcraft:drone_interface",
    "pneumaticcraft:radiation_shielding_upgrade",
})
PNC_AC_RECIPE = "pneumaticcraft:air_conditioning_upgrade"
PNC_AC_NEW_FLAG = "mod:cold_sweat"
PNC_ENTRY_RELS = (
    "entries/components/plastic.json",
    "entries/compressors/electric_compressor.json",
    "entries/machines/liquid_hopper.json",
    "entries/machines/omnidirectional_hopper.json",
    "entries/machines/pneumatic_generator.json",
    "entries/machines/security_station.json",
    "entries/renewables/yeast_culture.json",
    "entries/machines/drone_interface.json",
    "entries/base_concepts/upgrades.json",
)

MCJTY_SCREEN = "assets/rftoolsbase/patchouli_books/manual/en_us/entries/machines/screen.json"
MCJTY_BAD_MAPPING = "rftoolsutility:computer_module"

ISS_LATE_GAME_FILES = tuple(
    f"assets/irons_spellbooks/patchouli_books/iss_guide_book/{loc}/entries/progression/late_game.json"
    for loc in ("en_us", "ja_jp", "zh_cn", "zh_tw")
)
ISS_RECIPE_MAP = {
    "irons_spellbooks:cryomancer_helmet": "irons_spellbooks:cryomancer_helmet_crafting",
    "irons_spellbooks:pyromancer_helmet": "irons_spellbooks:pyromancer_helmet_crafting",
}

TITANIUM_ADDONS_FILES = tuple(
    f"assets/industrialforegoing/patchouli_books/industrial_foregoing/{loc}/entries/basics/addons.json"
    for loc in ("en_us", "ja_jp")
)
TITANIUM_OLD_ICON = "industrialforegoing:range_addon11"
TITANIUM_NEW_ICON = "industrialforegoing:range_addon_tier_11"

MR_FTB_FILES = tuple(
    f"assets/modularrouters/patchouli_books/book/{loc}/entries/filters/ftb_filter_system.json"
    for loc in ("en_us", "ja_jp")
)
MR_OLD_ICON = "ftbfiltersystem:smart_filter"
MR_NEW_ICON = "modularrouters:bulk_item_filter"


def default_mods_dir() -> Path:
    env = os.environ.get("OALGO_MODS_DIR")
    if env:
        return Path(env)
    local_app = os.environ.get("LOCALAPPDATA")
    base = Path(local_app) if local_app else (Path.home() / "AppData" / "Local")
    return base / "OalgoCraft" / "_client" / "game" / "mods"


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


def rewrite_jar(jar_path: Path, replacements: dict[str, bytes]) -> None:
    if not replacements:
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
                if SIG_RE.match(name):
                    continue
                if name in replacements:
                    payload = replacements[name]
                    written.add(name)
                    zinfo = zipfile.ZipInfo(filename=name, date_time=FIXED_ZIP_TIME)
                    zinfo.compress_type = zi.compress_type
                    zinfo.external_attr = zi.external_attr
                    if zi.compress_type == zipfile.ZIP_STORED:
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


def _normalize_condition_obj(cond: Any) -> Any:
    """Convert legacy MC 1.21 'condition' dispatch key to MC 26.4 'type' recursively."""
    if not isinstance(cond, dict):
        return cond
    out: dict[str, Any] = {}
    for k, v in cond.items():
        if k == "condition" and "type" not in cond and isinstance(v, str):
            out["type"] = v
        elif k == "terms" and isinstance(v, list):
            out[k] = [_normalize_condition_obj(t) for t in v]
        elif k == "term" and isinstance(v, dict):
            out[k] = _normalize_condition_obj(v)
        else:
            out[k] = v
    return out


def _condition_has_legacy_key(cond: Any) -> bool:
    if not isinstance(cond, dict):
        return False
    if "condition" in cond and isinstance(cond["condition"], str):
        return True
    if "terms" in cond and isinstance(cond["terms"], list):
        return any(_condition_has_legacy_key(t) for t in cond["terms"])
    if "term" in cond and isinstance(cond["term"], dict):
        return _condition_has_legacy_key(cond["term"])
    return False


def _transform_glm_single(data: dict[str, Any]) -> tuple[dict[str, Any], bool]:
    changed = False
    out = dict(data)
    if "conditions" in out:
        conds = out.pop("conditions")
        if not isinstance(conds, list) or len(conds) != 1 or not isinstance(conds[0], dict):
            raise RuntimeError(f"Expected 1-element dict 'conditions' list, got {conds!r}")
        out["condition"] = _normalize_condition_obj(conds[0])
        changed = True
    elif "condition" in out and _condition_has_legacy_key(out["condition"]):
        out["condition"] = _normalize_condition_obj(out["condition"])
        changed = True
    return out, changed


def _check_glm_single(jar_path: Path, files: tuple[str, ...]) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in files:
            if fp not in names:
                issues.append(f"missing {fp}")
                continue
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if "conditions" in d:
                issues.append(f"{fp}: still has plural 'conditions'")
            elif "condition" not in d:
                issues.append(f"{fp}: missing singular 'condition'")
            elif _condition_has_legacy_key(d["condition"]):
                issues.append(f"{fp}: inner condition still uses legacy 'condition' dispatch key")
            elif isinstance(d["condition"], dict) and not isinstance(d["condition"].get("type"), str):
                issues.append(f"{fp}: inner condition missing string 'type'")
    return issues


def _apply_glm_single(jar_path: Path, files: tuple[str, ...]) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in files:
            if fp not in names:
                raise RuntimeError(f"{jar_path.name}: missing {fp}")
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            new_d, changed = _transform_glm_single(d)
            if changed:
                replacements[fp] = dump_json(new_d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"migrated {len(replacements)} GLM file(s) conditions->condition (inner type)"]
    return []


def _check_glm_empty(jar_path: Path, files: tuple[str, ...]) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in files:
            if fp not in names:
                issues.append(f"missing {fp}")
                continue
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if "conditions" in d:
                issues.append(f"{fp}: still has empty 'conditions'")
    return issues


def _apply_glm_empty(jar_path: Path, files: tuple[str, ...]) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in files:
            if fp not in names:
                raise RuntimeError(f"{jar_path.name}: missing {fp}")
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if "conditions" not in d:
                continue
            if d["conditions"] != []:
                raise RuntimeError(f"{jar_path.name}: {fp} expected empty conditions, got {d['conditions']!r}")
            new_d = {k: v for k, v in d.items() if k != "conditions"}
            replacements[fp] = dump_json(new_d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"removed empty 'conditions' from {len(replacements)} GLM file(s)"]
    return []


def _patch_pnc_entry_obj(obj: dict[str, Any]) -> bool:
    changed = False
    if obj.get("icon") in PNC_REMOVED_ICONS:
        obj["icon"] = PNC_FALLBACK_ICON
        changed = True
    flag = obj.get("flag")
    if flag in PNC_TRUE_FLAGS_REMOVE:
        del obj["flag"]
        changed = True
    elif flag in PNC_FALSE_FLAGS_REPLACE:
        obj["flag"] = PNC_FALSE_FLAG
        changed = True

    pages = obj.get("pages")
    if isinstance(pages, list):
        for page in pages:
            if not isinstance(page, dict):
                continue
            pf = page.get("flag")
            if pf in PNC_TRUE_FLAGS_REMOVE:
                del page["flag"]
                changed = True
            elif pf in PNC_FALSE_FLAGS_REPLACE:
                page["flag"] = PNC_FALSE_FLAG
                changed = True
            rec = page.get("recipe")
            ptype = page.get("type")
            if ptype in ("crafting", "patchouli:crafting"):
                if rec == PNC_AC_RECIPE and page.get("flag") != PNC_AC_NEW_FLAG:
                    page["flag"] = PNC_AC_NEW_FLAG
                    changed = True
                elif rec in PNC_CONVERT_MISSING_RECIPES:
                    page["type"] = "text"
                    del page["recipe"]
                    changed = True
    return changed


def _check_pnc(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for loc in PNC_LOCALES:
            for rel in PNC_ENTRY_RELS:
                fp = f"assets/pneumaticcraft/patchouli_books/book/{loc}/{rel}"
                if fp not in names:
                    issues.append(f"missing {fp}")
                    continue
                d = json.loads(zf.read(fp).decode("utf-8-sig"))
                if d.get("icon") in PNC_REMOVED_ICONS:
                    issues.append(f"{fp}: removed icon {d.get('icon')!r}")
                if d.get("flag") in (PNC_TRUE_FLAGS_REMOVE | PNC_FALSE_FLAGS_REPLACE):
                    issues.append(f"{fp}: unknown entry flag {d.get('flag')!r}")
                for i, page in enumerate(d.get("pages") or []):
                    if not isinstance(page, dict):
                        continue
                    pf = page.get("flag")
                    if pf in (PNC_TRUE_FLAGS_REMOVE | PNC_FALSE_FLAGS_REPLACE):
                        issues.append(f"{fp}[{i}]: unknown page flag {pf!r}")
                    if page.get("type") in ("crafting", "patchouli:crafting"):
                        rec = page.get("recipe")
                        if rec == PNC_AC_RECIPE and pf != PNC_AC_NEW_FLAG:
                            issues.append(f"{fp}[{i}]: air_conditioning_upgrade flag={pf!r} != {PNC_AC_NEW_FLAG!r}")
                        elif rec in PNC_CONVERT_MISSING_RECIPES:
                            issues.append(f"{fp}[{i}]: missing crafting recipe {rec!r}")
    return issues


def _apply_pnc(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for loc in PNC_LOCALES:
            for rel in PNC_ENTRY_RELS:
                fp = f"assets/pneumaticcraft/patchouli_books/book/{loc}/{rel}"
                if fp not in names:
                    raise RuntimeError(f"{jar_path.name}: missing {fp}")
                d = json.loads(zf.read(fp).decode("utf-8-sig"))
                if _patch_pnc_entry_obj(d):
                    replacements[fp] = dump_json(d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"patched {len(replacements)} Patchouli entry file(s) (icons/flags/recipes across 3 locales)"]
    return []


def _check_mcjty(jar_path: Path) -> list[str]:
    with zipfile.ZipFile(jar_path, "r") as zf:
        if MCJTY_SCREEN not in zf.namelist():
            return [f"missing {MCJTY_SCREEN}"]
        d = json.loads(zf.read(MCJTY_SCREEN).decode("utf-8-sig"))
        em = d.get("extra_recipe_mappings") or {}
        if MCJTY_BAD_MAPPING in em:
            return [f"{MCJTY_SCREEN}: still maps {MCJTY_BAD_MAPPING}"]
    return []


def _apply_mcjty(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        if MCJTY_SCREEN not in zf.namelist():
            raise RuntimeError(f"{jar_path.name}: missing {MCJTY_SCREEN}")
        d = json.loads(zf.read(MCJTY_SCREEN).decode("utf-8-sig"))
        em = d.get("extra_recipe_mappings")
        if isinstance(em, dict) and MCJTY_BAD_MAPPING in em:
            del em[MCJTY_BAD_MAPPING]
            replacements[MCJTY_SCREEN] = dump_json(d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"screen.json: removed unregistered {MCJTY_BAD_MAPPING}"]
    return []


def _check_iss(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in ISS_LATE_GAME_FILES:
            if fp not in names:
                issues.append(f"missing {fp}")
                continue
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            for i, page in enumerate(d.get("pages") or []):
                if not isinstance(page, dict):
                    continue
                for rk in ("recipe", "recipe2"):
                    if page.get(rk) in ISS_RECIPE_MAP:
                        issues.append(f"{fp}[{i}].{rk}: stale {page[rk]!r}")
    return issues


def _apply_iss(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for new_r in ISS_RECIPE_MAP.values():
            ns, rel = new_r.split(":", 1)
            rp = f"data/{ns}/recipe/{rel}.json"
            if rp not in names:
                raise RuntimeError(f"{jar_path.name}: target recipe {rp} missing")
        for fp in ISS_LATE_GAME_FILES:
            if fp not in names:
                raise RuntimeError(f"{jar_path.name}: missing {fp}")
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            changed = False
            for page in d.get("pages") or []:
                if not isinstance(page, dict):
                    continue
                for rk in ("recipe", "recipe2"):
                    val = page.get(rk)
                    if val in ISS_RECIPE_MAP:
                        page[rk] = ISS_RECIPE_MAP[val]
                        changed = True
            if changed:
                replacements[fp] = dump_json(d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"late_game.json: repointed cryomancer/pyromancer_helmet -> *_crafting in {len(replacements)} locale(s)"]
    return []


def _check_titanium(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in TITANIUM_ADDONS_FILES:
            if fp not in names:
                issues.append(f"missing {fp}")
                continue
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if d.get("icon") == TITANIUM_OLD_ICON:
                issues.append(f"{fp}: stale icon {TITANIUM_OLD_ICON!r}")
            elif d.get("icon") != TITANIUM_NEW_ICON:
                issues.append(f"{fp}: unexpected icon {d.get('icon')!r}")
    return issues


def _apply_titanium(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        if "assets/industrialforegoing/items/range_addon_tier_11.json" not in names:
            raise RuntimeError(f"{jar_path.name}: range_addon_tier_11 item definition missing")
        for fp in TITANIUM_ADDONS_FILES:
            if fp not in names:
                raise RuntimeError(f"{jar_path.name}: missing {fp}")
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if d.get("icon") == TITANIUM_OLD_ICON:
                d["icon"] = TITANIUM_NEW_ICON
                replacements[fp] = dump_json(d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"addons.json: icon range_addon11 -> range_addon_tier_11 in {len(replacements)} locale(s)"]
    return []


def _check_mr(jar_path: Path) -> list[str]:
    issues: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for fp in MR_FTB_FILES:
            if fp not in names:
                issues.append(f"missing {fp}")
                continue
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if d.get("icon") == MR_OLD_ICON:
                issues.append(f"{fp}: stale icon {MR_OLD_ICON!r}")
            elif d.get("icon") != MR_NEW_ICON:
                issues.append(f"{fp}: unexpected icon {d.get('icon')!r}")
            if d.get("flag") != "|mod:ftbfiltersystem":
                issues.append(f"{fp}: unexpected flag {d.get('flag')!r}")
    return issues


def _apply_mr(jar_path: Path) -> list[str]:
    replacements: dict[str, bytes] = {}
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        if "assets/modularrouters/items/bulk_item_filter.json" not in names:
            raise RuntimeError(f"{jar_path.name}: bulk_item_filter item definition missing")
        for fp in MR_FTB_FILES:
            if fp not in names:
                raise RuntimeError(f"{jar_path.name}: missing {fp}")
            d = json.loads(zf.read(fp).decode("utf-8-sig"))
            if d.get("icon") == MR_OLD_ICON:
                d["icon"] = MR_NEW_ICON
                replacements[fp] = dump_json(d)
    if replacements:
        rewrite_jar(jar_path, replacements)
        return [f"ftb_filter_system.json: icon smart_filter -> bulk_item_filter in {len(replacements)} locale(s)"]
    return []


HANDLERS = {
    GARNISHED_JAR: (
        lambda p: _check_glm_single(p, GLM_SINGLE_COND_FILES[GARNISHED_JAR]),
        lambda p: _apply_glm_single(p, GLM_SINGLE_COND_FILES[GARNISHED_JAR]),
    ),
    RS_JAR: (
        lambda p: _check_glm_single(p, GLM_SINGLE_COND_FILES[RS_JAR]),
        lambda p: _apply_glm_single(p, GLM_SINGLE_COND_FILES[RS_JAR]),
    ),
    IMMERSIVE_JAR: (
        lambda p: _check_glm_empty(p, GLM_EMPTY_COND_FILES[IMMERSIVE_JAR]),
        lambda p: _apply_glm_empty(p, GLM_EMPTY_COND_FILES[IMMERSIVE_JAR]),
    ),
    BALM_JAR: (
        lambda p: _check_glm_empty(p, GLM_EMPTY_COND_FILES[BALM_JAR]),
        lambda p: _apply_glm_empty(p, GLM_EMPTY_COND_FILES[BALM_JAR]),
    ),
    PNC_JAR: (_check_pnc, _apply_pnc),
    MCJTY_JAR: (_check_mcjty, _apply_mcjty),
    ISS_JAR: (_check_iss, _apply_iss),
    TITANIUM_JAR: (_check_titanium, _apply_titanium),
    MR_JAR: (_check_mr, _apply_mr),
}


def discover_targets(raw_targets: list[str]) -> list[Path]:
    inputs = raw_targets if raw_targets else [str(default_mods_dir())]
    found: list[Path] = []
    seen: set[Path] = set()
    for raw in inputs:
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
    parser = argparse.ArgumentParser(description="Swarm Wave 2 (#220) GLM & Patchouli patcher.")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--apply", action="store_true", help="Apply patches idempotently.")
    mode.add_argument("--check", action="store_true", help="Verify patches without modifying jars.")
    parser.add_argument(
        "--asm-dir",
        default=None,
        help="Optional OW2 ASM directory (unused; accepted for CLI parity with sibling patchers).",
    )
    parser.add_argument("targets", nargs="*", help="Mods directory or explicit jar path(s).")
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
