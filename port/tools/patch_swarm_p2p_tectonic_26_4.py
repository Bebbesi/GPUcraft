#!/usr/bin/env python3
"""Swarm Phase 2p Tectonic MC 26.4 worldgen schema & performance patcher.

Deterministic, idempotent --apply / --check patcher fixing all 4 MC 26.4 port defects in
`tectonic-3.0.1-neoforge-26.4.jar` that caused drained oceans, sheer 55-72 block water
cliffs, mid-ocean player spawns, missing structure foundations, and ~80x excessive 3D
noise CPU evaluations per chunk:

1. Aquifers & preliminary surface level (`preliminary_surface_level.json` + `overworld.json`):
   - `tectonic-3.0.1-neoforge-26.4.jar` shipped `overworld/noise_router/initial_density_without_jaggedness.json`
     with 0 references anywhere in the jar, while all 6 `noise_settings/overworld.json` files
     left `aquifers.surface_level` and `noise_router.chunk_surface_level` reading unmodified
     vanilla `minecraft:overworld/preliminary_surface_level` (vanilla continents/offset) and
     `aquifers.exclusion` reading unmodified vanilla `minecraft:overworld/{erosion,depth}`.
   - Where Tectonic carved a deep ocean (`ocean_offset=-0.8`, `continents_scale=0.13`) and
     vanilla predicted high inland terrain, MC 26.4 `Aquifer$NoiseBasedAquifer` treated Y=9..63
     as a dry underground cave and drained entire ocean chunks to `minecraft:air`, producing
     sheer straight water walls and suspended water plateaus.
   - Adds `tectonic:preliminary_surface_level` in base `resourcepacks/tectonic/`
     (`upper_bound=320.0`) and `overlay.increased_height/` (`upper_bound=640.0`) using MC 26.4
     `minecraft:find_top_surface` (`cell_height=8`, `-0.390625` shift) over Tectonic's
     `minecraft:overworld/noise_router/initial_density_without_jaggedness`, plus
     `tectonic:chunk_surface_level` (`16x1x16` linear upscale of `tectonic:preliminary_surface_level`),
     and repoints `aquifers.surface_level`, `noise_router.chunk_surface_level`, and
     `aquifers.exclusion` (`minecraft:overworld/noise_router/{erosion,depth}`) in all 6
     `overworld.json` files. Leaving `minecraft:overworld/preliminary_surface_level` untouched
     preserves vanilla-terrain dimensions (such as `oalgocraft:age09`) cleanly.
2. 4x8x4 linear upscaling (`minecraft:upscale`) replacing misplaced `minecraft:cache`:
   - Tectonic's 26.4 port converted every pre-26.4 `minecraft:interpolated` node into bare
     `minecraft:cache` (1x1x1 block evaluation -> 98,304 evals/chunk instead of 1,225 cell
     corners -> ~80x more 3D noise CPU work and jagged per-block noise artifacts).
   - Restores MC 26.4 `minecraft:upscale` (`x=4, y=8, z=4, mode="interpolate_linear"`) at the
     exact 5 files that used `minecraft:interpolated` in upstream Tectonic:
     - `data/minecraft/worldgen/density_function/overworld/noise_router/final_density.json`
     - `overlay.terratonic/data/minecraft/worldgen/density_function/overworld/noise_router/final_density.json`
     - `data/tectonic/worldgen/density_function/underground_river/total.json`
     - `data/minecraft/worldgen/density_function/overworld/noise_router/vein_toggle.json`
     - `data/minecraft/worldgen/density_function/overworld/noise_router/vein_ridged.json`
3. Structure terrain adaptation (`minecraft:beardifier`):
   - MC 26.4 moved structure terrain adaptation from Java `NoiseChunk` into `final_density.json`
     as a root `"right": {"type": "minecraft:beardifier"}` add node. Tectonic 3.0.1 omitted it.
   - Wraps both `final_density.json` roots (base and `overlay.terratonic`) in
     `{"type": "minecraft:add", "left": <existing>, "right": {"type": "minecraft:beardifier"}}`.
4. Spawn target density function holders (`spawn_target` in all 6 `overworld.json` files):
   - In MC 26.4 `SpawnTargetPoint` samples the exact `DensityFunction` holders listed as map
     keys in `spawn_target`. Tectonic 3.0.1 left vanilla `minecraft:overworld/{continents,
     erosion,ridges,temperature,vegetation}`, causing `NoiseSpawnFinder` to evaluate vanilla
     continents and spawn players in the middle of Tectonic oceans.
   - Repoints all 5 `spawn_target` keys in all 6 `overworld.json` files to
     `minecraft:overworld/noise_router/{continents,erosion,ridges,temperature,vegetation}`.

Pure Python 3.12+ standard library, zero external dependencies, preserves ZIP entry
compression types and metadata on untouched entries, verifies zero duplicate entries and
CRC integrity via `testzip()` before atomic replacement.

Usage:
    python port/tools/patch_swarm_p2p_tectonic_26_4.py --apply <mods_dir>
    python port/tools/patch_swarm_p2p_tectonic_26_4.py --check <mods_dir>
"""

from __future__ import annotations

import argparse
import copy
import json
import os
import sys
import time
import zipfile
from pathlib import Path
from typing import Any

TECTONIC_JAR = "tectonic-3.0.1-neoforge-26.4.jar"
CANONICAL_ZIP_DATE = (2026, 4, 1, 0, 0, 0)

BASE_PREFIX = "resourcepacks/tectonic"

OVERWORLD_NOISE_SETTINGS: tuple[str, ...] = (
    f"{BASE_PREFIX}/data/minecraft/worldgen/noise_settings/overworld.json",
    f"{BASE_PREFIX}/overlay.increased_height/data/minecraft/worldgen/noise_settings/overworld.json",
    f"{BASE_PREFIX}/overlay.clifftree/data/minecraft/worldgen/noise_settings/overworld.json",
    f"{BASE_PREFIX}/overlay.clifftree_increased_height/data/minecraft/worldgen/noise_settings/overworld.json",
    f"{BASE_PREFIX}/overlay.terratonic/data/minecraft/worldgen/noise_settings/overworld.json",
    f"{BASE_PREFIX}/overlay.terratonic_increased_height/data/minecraft/worldgen/noise_settings/overworld.json",
)

FINAL_DENSITY_FILES: tuple[str, ...] = (
    f"{BASE_PREFIX}/data/minecraft/worldgen/density_function/overworld/noise_router/final_density.json",
    f"{BASE_PREFIX}/overlay.terratonic/data/minecraft/worldgen/density_function/overworld/noise_router/final_density.json",
)

UNDERGROUND_RIVER_TOTAL = (
    f"{BASE_PREFIX}/data/tectonic/worldgen/density_function/underground_river/total.json"
)
VEIN_TOGGLE = (
    f"{BASE_PREFIX}/data/minecraft/worldgen/density_function/overworld/noise_router/vein_toggle.json"
)
VEIN_RIDGED = (
    f"{BASE_PREFIX}/data/minecraft/worldgen/density_function/overworld/noise_router/vein_ridged.json"
)

PRELIM_BASE = (
    f"{BASE_PREFIX}/data/tectonic/worldgen/density_function/preliminary_surface_level.json"
)
PRELIM_INCREASED = (
    f"{BASE_PREFIX}/overlay.increased_height/data/tectonic/worldgen/density_function/preliminary_surface_level.json"
)
CHUNK_SURFACE_BASE = (
    f"{BASE_PREFIX}/data/tectonic/worldgen/density_function/chunk_surface_level.json"
)

FORBIDDEN_VANILLA_OVERRIDES: tuple[str, ...] = (
    f"{BASE_PREFIX}/data/minecraft/worldgen/density_function/overworld/preliminary_surface_level.json",
    f"{BASE_PREFIX}/overlay.increased_height/data/minecraft/worldgen/density_function/overworld/preliminary_surface_level.json",
)

TECTONIC_PRELIM_REF = "tectonic:preliminary_surface_level"
TECTONIC_CHUNK_SURFACE_REF = "tectonic:chunk_surface_level"

EXCLUSION_REMAP: dict[str, str] = {
    "minecraft:overworld/erosion": "minecraft:overworld/noise_router/erosion",
    "minecraft:overworld/depth": "minecraft:overworld/noise_router/depth",
}

SPAWN_TARGET_REMAP: dict[str, str] = {
    "minecraft:overworld/continents": "minecraft:overworld/noise_router/continents",
    "minecraft:overworld/erosion": "minecraft:overworld/noise_router/erosion",
    "minecraft:overworld/ridges": "minecraft:overworld/noise_router/ridges",
    "minecraft:overworld/temperature": "minecraft:overworld/noise_router/temperature",
    "minecraft:overworld/vegetation": "minecraft:overworld/noise_router/vegetation",
}


def make_preliminary_surface_level(upper_bound: float) -> dict[str, Any]:
    return {
        "type": "minecraft:find_top_surface",
        "cell_height": 8,
        "density": {
            "type": "minecraft:add",
            "left": "minecraft:overworld/noise_router/initial_density_without_jaggedness",
            "right": -0.390625,
        },
        "lower_bound": -64,
        "upper_bound": upper_bound,
    }


def make_chunk_surface_level() -> dict[str, Any]:
    return {
        "type": "minecraft:upscale",
        "input": TECTONIC_PRELIM_REF,
        "x": {"cell_size": 16, "mode": "interpolate_linear"},
        "y": {"cell_size": 1, "mode": "interpolate_linear"},
        "z": {"cell_size": 16, "mode": "interpolate_linear"},
    }


REQUIRED_NEW_ENTRIES: dict[str, dict[str, Any]] = {
    PRELIM_BASE: make_preliminary_surface_level(320.0),
    PRELIM_INCREASED: make_preliminary_surface_level(640.0),
    CHUNK_SURFACE_BASE: make_chunk_surface_level(),
}


def make_upscale(inner: Any) -> dict[str, Any]:
    return {
        "type": "minecraft:upscale",
        "input": inner,
        "x": {"cell_size": 4, "mode": "interpolate_linear"},
        "y": {"cell_size": 8, "mode": "interpolate_linear"},
        "z": {"cell_size": 4, "mode": "interpolate_linear"},
    }


def is_expected_upscale(node: Any) -> bool:
    return (
        isinstance(node, dict)
        and node.get("type") == "minecraft:upscale"
        and node.get("x") == {"cell_size": 4, "mode": "interpolate_linear"}
        and node.get("y") == {"cell_size": 8, "mode": "interpolate_linear"}
        and node.get("z") == {"cell_size": 4, "mode": "interpolate_linear"}
        and "input" in node
    )


def dump_json_bytes(obj: Any) -> bytes:
    return (json.dumps(obj, indent=2) + "\n").encode("utf-8")


def _remap_strings_recursive(node: Any, mapping: dict[str, str]) -> Any:
    if isinstance(node, str):
        return mapping.get(node, node)
    if isinstance(node, list):
        return [_remap_strings_recursive(item, mapping) for item in node]
    if isinstance(node, dict):
        return {k: _remap_strings_recursive(v, mapping) for k, v in node.items()}
    return node


def transform_overworld_noise_settings(obj: dict[str, Any], path: str) -> tuple[dict[str, Any], bool]:
    """Repoint aquifers surface/exclusion, chunk_surface_level, and spawn_target to Tectonic."""
    out = copy.deepcopy(obj)

    aquifers = out.get("aquifers")
    if not isinstance(aquifers, dict) or "exclusion" not in aquifers:
        raise ValueError(f"{path}: missing aquifers.exclusion block")
    aquifers["surface_level"] = TECTONIC_PRELIM_REF
    aquifers["exclusion"] = _remap_strings_recursive(aquifers["exclusion"], EXCLUSION_REMAP)

    noise_router = out.get("noise_router")
    if not isinstance(noise_router, dict) or "chunk_surface_level" not in noise_router:
        raise ValueError(f"{path}: missing noise_router.chunk_surface_level")
    noise_router["chunk_surface_level"] = TECTONIC_CHUNK_SURFACE_REF

    spawn_target = out.get("spawn_target")
    if not isinstance(spawn_target, list) or not spawn_target:
        raise ValueError(f"{path}: missing spawn_target list")
    new_spawn_target = []
    for entry in spawn_target:
        if not isinstance(entry, dict):
            raise ValueError(f"{path}: non-object spawn_target entry")
        remapped = {SPAWN_TARGET_REMAP.get(k, k): v for k, v in entry.items()}
        new_spawn_target.append(remapped)
    out["spawn_target"] = new_spawn_target

    changed = out != obj
    return out, changed


def _check_overworld_noise_settings(obj: dict[str, Any], path: str) -> list[str]:
    problems: list[str] = []
    aquifers = obj.get("aquifers")
    if not isinstance(aquifers, dict) or "exclusion" not in aquifers:
        return [f"{path}: missing aquifers.exclusion"]

    excl_text = json.dumps(aquifers["exclusion"])
    for old_ref, new_ref in EXCLUSION_REMAP.items():
        if f'"{old_ref}"' in excl_text:
            problems.append(f"{path}: aquifers.exclusion still references vanilla {old_ref}")
        if f'"{new_ref}"' not in excl_text:
            problems.append(f"{path}: aquifers.exclusion missing {new_ref}")

    if aquifers.get("surface_level") != TECTONIC_PRELIM_REF:
        problems.append(
            f"{path}: expected aquifers.surface_level={TECTONIC_PRELIM_REF!r}, got {aquifers.get('surface_level')!r}"
        )

    noise_router = obj.get("noise_router")
    if not isinstance(noise_router, dict) or noise_router.get("chunk_surface_level") != TECTONIC_CHUNK_SURFACE_REF:
        got = noise_router.get("chunk_surface_level") if isinstance(noise_router, dict) else None
        problems.append(
            f"{path}: expected noise_router.chunk_surface_level={TECTONIC_CHUNK_SURFACE_REF!r}, got {got!r}"
        )

    spawn_target = obj.get("spawn_target")
    if not isinstance(spawn_target, list) or not spawn_target:
        problems.append(f"{path}: missing spawn_target")
    else:
        for idx, entry in enumerate(spawn_target):
            if not isinstance(entry, dict):
                problems.append(f"{path}: spawn_target[{idx}] not an object")
                continue
            for old_k, new_k in SPAWN_TARGET_REMAP.items():
                if old_k in entry:
                    problems.append(f"{path}: spawn_target[{idx}] still uses vanilla key {old_k}")
                if new_k not in entry:
                    problems.append(f"{path}: spawn_target[{idx}] missing {new_k}")
    return problems


def _replace_blend_density_cache(node: Any) -> tuple[Any, int]:
    """Replace the `minecraft:cache` directly wrapping `minecraft:blend_density` with `upscale`."""
    if isinstance(node, dict):
        if (
            node.get("type") == "minecraft:cache"
            and isinstance(node.get("input"), dict)
            and node["input"].get("type") == "minecraft:blend_density"
        ):
            return make_upscale(node["input"]), 1
        total = 0
        out = {}
        for k, v in node.items():
            nv, cnt = _replace_blend_density_cache(v)
            out[k] = nv
            total += cnt
        return out, total
    if isinstance(node, list):
        total = 0
        out_list = []
        for item in node:
            ni, cnt = _replace_blend_density_cache(item)
            out_list.append(ni)
            total += cnt
        return out_list, total
    return node, 0


def _count_blend_density_upscale(node: Any) -> int:
    if isinstance(node, dict):
        here = (
            1
            if (
                is_expected_upscale(node)
                and isinstance(node.get("input"), dict)
                and node["input"].get("type") == "minecraft:blend_density"
            )
            else 0
        )
        return here + sum(_count_blend_density_upscale(v) for v in node.values())
    if isinstance(node, list):
        return sum(_count_blend_density_upscale(v) for v in node)
    return 0


def _has_root_beardifier(obj: dict[str, Any]) -> bool:
    return (
        obj.get("type") == "minecraft:add"
        and isinstance(obj.get("right"), dict)
        and obj["right"].get("type") == "minecraft:beardifier"
        and "left" in obj
    )


def transform_final_density(obj: dict[str, Any], path: str) -> tuple[dict[str, Any], bool]:
    out = copy.deepcopy(obj)
    out, replaced = _replace_blend_density_cache(out)
    upscaled = _count_blend_density_upscale(out)
    if upscaled != 1:
        raise ValueError(
            f"{path}: expected exactly 1 upscale(blend_density), found {upscaled} (replaced={replaced})"
        )
    if not _has_root_beardifier(out):
        out = {
            "type": "minecraft:add",
            "left": out,
            "right": {"type": "minecraft:beardifier"},
        }
    return out, (out != obj)


def _check_final_density(obj: dict[str, Any], path: str) -> list[str]:
    problems: list[str] = []
    if not _has_root_beardifier(obj):
        problems.append(f"{path}: missing root add(..., minecraft:beardifier)")
    upscaled = _count_blend_density_upscale(obj)
    if upscaled != 1:
        problems.append(f"{path}: expected 1 upscale(blend_density), found {upscaled}")
    _, unpatched = _replace_blend_density_cache(obj)
    if unpatched != 0:
        problems.append(f"{path}: still has unpatched cache(blend_density)")
    return problems


def transform_root_cache_to_upscale(obj: dict[str, Any], path: str) -> tuple[dict[str, Any], bool]:
    if is_expected_upscale(obj):
        return copy.deepcopy(obj), False
    if obj.get("type") == "minecraft:cache" and "input" in obj:
        return make_upscale(copy.deepcopy(obj["input"])), True
    raise ValueError(f"{path}: unexpected root type={obj.get('type')!r}")


def _check_root_upscale(obj: dict[str, Any], path: str) -> list[str]:
    if not is_expected_upscale(obj):
        return [f"{path}: root is not 4x8x4 linear minecraft:upscale (type={obj.get('type')!r})"]
    return []


def transform_vein_ridged(obj: dict[str, Any], path: str) -> tuple[dict[str, Any], bool]:
    """Replace the two `minecraft:cache` wrappers inside `abs(...)` with `4x8x4` `upscale`."""
    out = copy.deepcopy(obj)
    try:
        max_node = out["right"]
        left_abs = max_node["left"]
        right_abs = max_node["right"]
    except (KeyError, TypeError) as exc:
        raise ValueError(f"{path}: unexpected vein_ridged structure: {exc}") from exc

    if left_abs.get("type") != "minecraft:abs" or right_abs.get("type") != "minecraft:abs":
        raise ValueError(f"{path}: expected minecraft:abs children in vein_ridged")

    changed = False
    for branch_name, abs_node in (("left", left_abs), ("right", right_abs)):
        inner = abs_node.get("input")
        if is_expected_upscale(inner):
            continue
        if isinstance(inner, dict) and inner.get("type") == "minecraft:cache" and "input" in inner:
            abs_node["input"] = make_upscale(inner["input"])
            changed = True
        else:
            raise ValueError(f"{path}: unexpected {branch_name} abs input: {type(inner).__name__}")
    return out, changed


def _check_vein_ridged(obj: dict[str, Any], path: str) -> list[str]:
    problems: list[str] = []
    try:
        left_in = obj["right"]["left"]["input"]
        right_in = obj["right"]["right"]["input"]
    except (KeyError, TypeError):
        return [f"{path}: unexpected vein_ridged structure"]
    if not is_expected_upscale(left_in):
        problems.append(f"{path}: left ore_vein_a branch not 4x8x4 linear upscale")
    if not is_expected_upscale(right_in):
        problems.append(f"{path}: right ore_vein_b branch not 4x8x4 linear upscale")
    return problems


def _collect_density_refs(node: Any, out: set[str]) -> None:
    if isinstance(node, dict):
        ntype = node.get("type")
        for k, v in node.items():
            if k in ("type", "noise", "axis", "mode", "name", "argument"):
                continue
            if k == "spline" and isinstance(v, dict):
                _collect_density_refs(v, out)
                continue
            if k == "coordinate" and isinstance(v, str):
                out.add(v)
                continue
            if isinstance(v, str) and ":" in v and ntype is not None:
                # Density function references appear as string values for operand fields.
                if k in ("input", "left", "right", "when_in_range", "when_out_of_range", "first", "second", "alpha", "upper_bound", "density"):
                    out.add(v)
            else:
                _collect_density_refs(v, out)
    elif isinstance(node, list):
        for item in node:
            _collect_density_refs(item, out)


def validate_internal_density_refs(zf: zipfile.ZipFile) -> list[str]:
    """Verify every tectonic:* and minecraft:overworld/noise_router/* ref resolves inside the jar."""
    defined: set[str] = set()
    df_entries: list[str] = []
    for name in zf.namelist():
        if not name.endswith(".json"):
            continue
        if "/worldgen/density_function/" not in name:
            continue
        df_entries.append(name)
        # Extract namespace + relative path after /data/<ns>/worldgen/density_function/
        parts = name.split("/data/", 1)
        if len(parts) != 2:
            continue
        ns_and_rest = parts[1].split("/worldgen/density_function/", 1)
        if len(ns_and_rest) != 2:
            continue
        ns, rel = ns_and_rest
        defined.add(f"{ns}:{rel[:-5]}")

    problems: list[str] = []
    checked_entries = list(OVERWORLD_NOISE_SETTINGS) + list(FINAL_DENSITY_FILES) + [
        UNDERGROUND_RIVER_TOTAL,
        VEIN_TOGGLE,
        VEIN_RIDGED,
        PRELIM_BASE,
        PRELIM_INCREASED,
        CHUNK_SURFACE_BASE,
    ]
    for entry in checked_entries:
        if entry not in zf.namelist():
            continue
        try:
            obj = json.loads(zf.read(entry).decode("utf-8"))
        except Exception as exc:
            problems.append(f"{entry}: invalid JSON ({exc})")
            continue
        refs: set[str] = set()
        if entry in OVERWORLD_NOISE_SETTINGS:
            _collect_density_refs(obj.get("aquifers", {}).get("exclusion"), refs)
            for st in obj.get("spawn_target", []):
                if isinstance(st, dict):
                    refs.update(st.keys())
            for val in obj.get("noise_router", {}).values():
                if isinstance(val, str):
                    refs.add(val)
            surf = obj.get("aquifers", {}).get("surface_level")
            if isinstance(surf, str):
                refs.add(surf)
        else:
            _collect_density_refs(obj, refs)

        for ref in sorted(refs):
            if ref.startswith("tectonic:") or ref.startswith("minecraft:overworld/noise_router/"):
                if ref not in defined:
                    problems.append(f"{entry}: unresolved density_function ref {ref}")
    return problems


def verify_zip_integrity(jar_path: Path) -> None:
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = [info.filename for info in zf.infolist()]
        if len(names) != len(set(names)):
            seen: set[str] = set()
            dups = [n for n in names if n in seen or seen.add(n)]
            raise RuntimeError(f"DUPLICATE_ZIP_ENTRIES: {jar_path.name} -> {dups[:5]}")
        bad = zf.testzip()
        if bad is not None:
            raise RuntimeError(f"CORRUPT_ZIP: {jar_path.name} -> {bad}")


def check_tectonic_jar(jar_path: Path) -> list[str]:
    problems: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        if len(zf.infolist()) != len(names):
            problems.append(f"{jar_path.name}: duplicate ZIP entries detected")
        bad = zf.testzip()
        if bad is not None:
            problems.append(f"{jar_path.name}: corrupt ZIP entry {bad}")

        # Ensure global vanilla preliminary_surface_level is NOT overridden (protects oalgocraft:age09).
        for forbidden in FORBIDDEN_VANILLA_OVERRIDES:
            if forbidden in names:
                problems.append(f"FORBIDDEN_VANILLA_OVERRIDE: {forbidden}")

        # Fix 1a: tectonic:preliminary_surface_level (base + overlay.increased_height) & tectonic:chunk_surface_level
        for p_path, expected in REQUIRED_NEW_ENTRIES.items():
            if p_path not in names:
                problems.append(f"MISSING_ENTRY: {p_path}")
                continue
            try:
                obj = json.loads(zf.read(p_path).decode("utf-8"))
            except Exception as exc:
                problems.append(f"{p_path}: invalid JSON ({exc})")
                continue
            if obj != expected:
                problems.append(f"{p_path}: content does not match expected MC 26.4 density_function")

        # Fix 1b + Fix 4: all 6 overworld.json files
        for ov_path in OVERWORLD_NOISE_SETTINGS:
            if ov_path not in names:
                problems.append(f"MISSING_ENTRY: {ov_path}")
                continue
            obj = json.loads(zf.read(ov_path).decode("utf-8"))
            problems.extend(_check_overworld_noise_settings(obj, ov_path))

        # Fix 2 + Fix 3: final_density.json (base + overlay.terratonic)
        for fd_path in FINAL_DENSITY_FILES:
            if fd_path not in names:
                problems.append(f"MISSING_ENTRY: {fd_path}")
                continue
            obj = json.loads(zf.read(fd_path).decode("utf-8"))
            problems.extend(_check_final_density(obj, fd_path))

        # Fix 2: underground_river/total.json, vein_toggle.json, vein_ridged.json
        for simple_path in (UNDERGROUND_RIVER_TOTAL, VEIN_TOGGLE):
            if simple_path not in names:
                problems.append(f"MISSING_ENTRY: {simple_path}")
                continue
            obj = json.loads(zf.read(simple_path).decode("utf-8"))
            problems.extend(_check_root_upscale(obj, simple_path))

        if VEIN_RIDGED not in names:
            problems.append(f"MISSING_ENTRY: {VEIN_RIDGED}")
        else:
            obj = json.loads(zf.read(VEIN_RIDGED).decode("utf-8"))
            problems.extend(_check_vein_ridged(obj, VEIN_RIDGED))

        # Graph ref integrity
        problems.extend(validate_internal_density_refs(zf))

    return problems


def atomic_replace(tmp_path: Path, target_path: Path) -> None:
    last_exc: Exception | None = None
    for attempt in range(8):
        try:
            os.replace(tmp_path, target_path)
            return
        except OSError as exc:
            last_exc = exc
            if attempt < 7:
                time.sleep(0.5)
    raise RuntimeError(f"Failed to replace {target_path} after 8 attempts: {last_exc}")


def apply_tectonic_jar(jar_path: Path) -> str:
    # Fast-path idempotency: if already fully patched and clean, do not rewrite bytes.
    if not check_tectonic_jar(jar_path):
        return "ALREADY_PATCHED"

    replacements: dict[str, bytes] = {}
    additions: dict[str, bytes] = {}

    with zipfile.ZipFile(jar_path, "r") as zin:
        infolist = zin.infolist()
        existing_names = {info.filename for info in infolist}

        for ov_path in OVERWORLD_NOISE_SETTINGS:
            if ov_path not in existing_names:
                raise FileNotFoundError(f"{jar_path.name}: missing {ov_path}")
            obj = json.loads(zin.read(ov_path).decode("utf-8"))
            new_obj, changed = transform_overworld_noise_settings(obj, ov_path)
            if changed:
                replacements[ov_path] = dump_json_bytes(new_obj)

        for fd_path in FINAL_DENSITY_FILES:
            if fd_path not in existing_names:
                raise FileNotFoundError(f"{jar_path.name}: missing {fd_path}")
            obj = json.loads(zin.read(fd_path).decode("utf-8"))
            new_obj, changed = transform_final_density(obj, fd_path)
            if changed:
                replacements[fd_path] = dump_json_bytes(new_obj)

        for simple_path in (UNDERGROUND_RIVER_TOTAL, VEIN_TOGGLE):
            if simple_path not in existing_names:
                raise FileNotFoundError(f"{jar_path.name}: missing {simple_path}")
            obj = json.loads(zin.read(simple_path).decode("utf-8"))
            new_obj, changed = transform_root_cache_to_upscale(obj, simple_path)
            if changed:
                replacements[simple_path] = dump_json_bytes(new_obj)

        if VEIN_RIDGED not in existing_names:
            raise FileNotFoundError(f"{jar_path.name}: missing {VEIN_RIDGED}")
        vr_obj = json.loads(zin.read(VEIN_RIDGED).decode("utf-8"))
        vr_new, vr_changed = transform_vein_ridged(vr_obj, VEIN_RIDGED)
        if vr_changed:
            replacements[VEIN_RIDGED] = dump_json_bytes(vr_new)

        for p_path, expected_obj in REQUIRED_NEW_ENTRIES.items():
            expected_bytes = dump_json_bytes(expected_obj)
            if p_path in existing_names:
                if zin.read(p_path) != expected_bytes:
                    replacements[p_path] = expected_bytes
            else:
                additions[p_path] = expected_bytes

        removals = set(FORBIDDEN_VANILLA_OVERRIDES) & existing_names

        tmp_path = jar_path.with_name(f".{jar_path.name}.p2p.tmp")
        try:
            with zipfile.ZipFile(tmp_path, "w") as zout:
                seen: set[str] = set()
                for info in infolist:
                    name = info.filename
                    if name in seen or name in removals:
                        continue
                    seen.add(name)
                    new_info = zipfile.ZipInfo(filename=name, date_time=info.date_time)
                    new_info.external_attr = info.external_attr
                    new_info.create_system = info.create_system
                    new_info.flag_bits = info.flag_bits & ~0x08  # clear data-descriptor bit

                    if name in replacements:
                        data = replacements[name]
                        new_info.compress_type = zipfile.ZIP_DEFLATED
                        zout.writestr(new_info, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
                    else:
                        data = zin.read(name)
                        if info.is_dir() or info.compress_type == zipfile.ZIP_STORED:
                            new_info.compress_type = zipfile.ZIP_STORED
                            zout.writestr(new_info, data, compress_type=zipfile.ZIP_STORED)
                        else:
                            new_info.compress_type = zipfile.ZIP_DEFLATED
                            zout.writestr(new_info, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)

                for add_name in sorted(additions):
                    add_info = zipfile.ZipInfo(filename=add_name, date_time=CANONICAL_ZIP_DATE)
                    add_info.compress_type = zipfile.ZIP_DEFLATED
                    add_info.external_attr = 0o644 << 16
                    zout.writestr(
                        add_info,
                        additions[add_name],
                        compress_type=zipfile.ZIP_DEFLATED,
                        compresslevel=6,
                    )

            verify_zip_integrity(tmp_path)
            post_problems = check_tectonic_jar(tmp_path)
            if post_problems:
                raise RuntimeError(
                    "Post-apply verification failed:\n  " + "\n  ".join(post_problems)
                )
        except Exception:
            if tmp_path.exists():
                try:
                    tmp_path.unlink()
                except OSError:
                    pass
            raise

    try:
        atomic_replace(tmp_path, jar_path)
    except Exception:
        if tmp_path.exists():
            try:
                tmp_path.unlink()
            except OSError:
                pass
        raise

    return f"PATCHED (modified={len(replacements)}, added={len(additions)})"


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Swarm Phase 2p Tectonic MC 26.4 worldgen schema & performance patcher."
    )
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--apply", metavar="MODS_DIR", help="Mods directory to patch.")
    group.add_argument("--check", metavar="MODS_DIR", help="Mods directory to verify.")
    args = parser.parse_args()

    mode = "apply" if args.apply else "check"
    mods_dir = Path(args.apply if args.apply else args.check)
    if not mods_dir.is_dir():
        print(f"MISSING_MODS_DIR: {mods_dir}", file=sys.stderr)
        return 1

    jar_path = mods_dir / TECTONIC_JAR
    if not jar_path.is_file():
        print(f"MISSING_JAR: {jar_path}", file=sys.stderr)
        return 1

    t0 = time.monotonic()
    if mode == "check":
        problems = check_tectonic_jar(jar_path)
        dt = time.monotonic() - t0
        if problems:
            print(f"FAIL {TECTONIC_JAR}: {len(problems)} problem(s) ({dt:.2f}s):", file=sys.stderr)
            for p in problems:
                print(f"  - {p}", file=sys.stderr)
            return 1
        print(f"OK {TECTONIC_JAR}: 0 problem(s) ({dt:.2f}s).")
        return 0

    status = apply_tectonic_jar(jar_path)
    dt = time.monotonic() - t0
    print(f"{status} {TECTONIC_JAR} ({dt:.2f}s).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
