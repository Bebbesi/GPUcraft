#!/usr/bin/env python3
"""MC 26.4 worldgen schema patcher and verifier (Nullscape, Incendium, OalgoCraft).

Deterministic and idempotent:
1. Patches Nullscape_26.3_v2.0.1+26.3.jar and Incendium_26.3_v5.5.4+26.3.jar:
   - Converts removed `minecraft:interpolated` density functions to `minecraft:upscale`
     with explicit `x`/`y`/`z` axis configs (`cell_size` + `mode: "interpolate_linear"`).
   - Migrates Nullscape's `the_end.json` `bed_rule` key `explodes` -> `destroy_on_use`.
   - Removes deprecated `modLoader="lowcodefml"` / `loaderVersion` lines from Nullscape's
     `META-INF/neoforge.mods.toml` (per NeoForge FML LanguageProviderLoader guidance).
   - Prunes empty legacy `worldgen/configured_feature/` directory entries.
2. Converts OalgoCraft's 1.21.1 datapack (`kubejs/data/oalgocraft`, read-only) into
   MC 26.4 format under:
   - `port/mods-src/oalgocraft-core/src/main/resources/data/oalgocraft/`
   - Live client `kubejs/data/oalgocraft/` (when present), removing legacy
     `worldgen/configured_feature/` so git-tracked 1.21.1 `kubejs/` remains intact.
3. Validates all worldgen JSONs in `--check` mode against MC 26.4 schemas and vanilla
   `26.4.jar` registry keys.

Usage:
    python port/tools/patch_worldgen_26_4.py --apply
    python port/tools/patch_worldgen_26_4.py --check
"""

from __future__ import annotations

import argparse
import copy
import json
import os
import re
import shutil
import sys
import zipfile
from pathlib import Path
from typing import Any

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_MODS_DIR = Path(os.environ.get(
    "OALGO_MODS_DIR",
    str(Path(os.environ.get("LOCALAPPDATA") or (Path.home() / "AppData" / "Local")) / "OalgoCraft" / "_client" / "game" / "mods"),
))
DEFAULT_CLIENT_KUBEJS_OALGO = Path(os.environ.get(
    "OALGO_CLIENT_KUBEJS_DATA",
    str(Path(os.environ.get("LOCALAPPDATA") or (Path.home() / "AppData" / "Local")) / "OalgoCraft" / "_client" / "game" / "kubejs" / "data" / "oalgocraft"),
))
DEFAULT_VANILLA_JAR = Path(os.environ.get(
    "OALGO_VANILLA_26_4_JAR",
    str(Path(os.environ.get("LOCALAPPDATA") or (Path.home() / "AppData" / "Local")) / "OalgoCraft" / "_client" / "versions" / "26.4" / "26.4.jar"),
))
DEFAULT_SRC_OALGO = REPO_ROOT / "kubejs" / "data" / "oalgocraft"
DEFAULT_CORE_RES_OALGO = (
    REPO_ROOT / "port" / "mods-src" / "oalgocraft-core" / "src" / "main" / "resources" / "data" / "oalgocraft"
)

TARGET_JARS = (
    "Nullscape_26.3_v2.0.1+26.3.jar",
    "Incendium_26.3_v5.5.4+26.3.jar",
)

DETERMINISTIC_ZIP_TIME = (2026, 4, 1, 0, 0, 0)

VALID_DF_TYPES = {
    "constant", "blend_alpha", "blend_offset", "beardifier", "noise", "end_outer_islands",
    "distance_to_point", "gradient", "shift_a", "shift_b", "shift",
    "abs", "square", "cube", "sqrt", "half_negative", "quarter_negative", "reciprocal",
    "negate", "squeeze", "log", "sign",
    "floor", "round", "ceil", "truncate",
    "add", "sub", "mul", "div", "min", "max",
    "pow", "spline", "lerp", "clamp", "range_choice", "interval_select", "cache",
    "blend_density", "upscale", "slice", "find_top_surface", "domain_warp", "old_blended_noise",
}
VALID_DF_TYPES = VALID_DF_TYPES | {f"minecraft:{t}" for t in VALID_DF_TYPES}

FORBIDDEN_LEGACY_KEYS = {
    "surface_rule", "Name", "Properties", "argument1", "argument2",
    "size_horizontal", "size_vertical", "aquifers_enabled", "fixed_time",
    "bed_works", "respawn_anchor_works", "piglin_safe", "natural", "ultrawarm",
}


def hex_rgb(val: int) -> str:
    return f"#{val & 0xFFFFFF:06x}"


def convert_block_state(state: Any) -> Any:
    if isinstance(state, str):
        return state
    if not isinstance(state, dict):
        return state
    if "id" in state:
        out: dict[str, Any] = {"id": state["id"]}
        if state.get("properties"):
            out["properties"] = state["properties"]
        return out
    if "Name" in state:
        props = state.get("Properties")
        if props:
            return {"id": state["Name"], "properties": props}
        return state["Name"]
    return state


def convert_block_states_recursive(node: Any) -> Any:
    if isinstance(node, list):
        return [convert_block_states_recursive(v) for v in node]
    if isinstance(node, dict):
        if "Name" in node and (set(node.keys()) <= {"Name", "Properties"}):
            return convert_block_state(node)
        out: dict[str, Any] = {}
        for k, v in node.items():
            if k in ("result_state", "state", "default_block", "default_fluid") and isinstance(v, dict) and "Name" in v:
                out[k] = convert_block_state(v)
            else:
                out[k] = convert_block_states_recursive(v)
        return out
    return node


def convert_density_function(node: Any, cell_xz: int = 8, cell_y: int = 4) -> Any:
    """Recursively converts 1.21.1 / 26.3 density functions to MC 26.4 format."""
    if isinstance(node, (int, float, str, bool)) or node is None:
        return node
    if isinstance(node, list):
        return [convert_density_function(v, cell_xz, cell_y) for v in node]
    if not isinstance(node, dict):
        return node

    t = node.get("type")
    if t in ("minecraft:interpolated", "interpolated"):
        cxz = int(node.get("cell_size_xz", cell_xz))
        cy = int(node.get("cell_size_y", cell_y))
        inner = node.get("input", node.get("argument"))
        return {
            "type": "minecraft:upscale",
            "input": convert_density_function(inner, cell_xz, cell_y),
            "x": {"cell_size": cxz, "mode": "interpolate_linear"},
            "y": {"cell_size": cy, "mode": "interpolate_linear"},
            "z": {"cell_size": cxz, "mode": "interpolate_linear"},
        }

    if t in ("minecraft:y_clamped_gradient", "y_clamped_gradient"):
        return {
            "type": "minecraft:gradient",
            "axis": "y",
            "from_coordinate": node["from_y"],
            "to_coordinate": node["to_y"],
            "from_value": node["from_value"],
            "to_value": node["to_value"],
        }

    if t in ("minecraft:shifted_noise", "shifted_noise"):
        out: dict[str, Any] = {
            "type": "minecraft:noise",
            "noise": node["noise"],
            "xz_scale": node["xz_scale"],
            "y_scale": node["y_scale"],
        }
        for sk in ("shift_x", "shift_y", "shift_z"):
            if sk in node and node[sk] != 0.0:
                out[sk] = convert_density_function(node[sk], cell_xz, cell_y)
        return out

    if t in ("minecraft:cache_2d", "cache_2d"):
        inner = node.get("input", node.get("argument"))
        if isinstance(inner, dict) and inner.get("type") in ("minecraft:end_islands", "end_islands"):
            return "minecraft:end/islands"
        return {
            "type": "minecraft:cache",
            "input": convert_density_function(inner, cell_xz, cell_y),
        }

    if t in ("minecraft:end_islands", "end_islands"):
        return "minecraft:end/islands"

    # Generic structural migration (argument -> input, argument1/argument2 -> left/right)
    out = {}
    for k, v in node.items():
        if k == "argument":
            out["input"] = convert_density_function(v, cell_xz, cell_y)
        elif k == "argument1":
            out["left"] = convert_density_function(v, cell_xz, cell_y)
        elif k == "argument2":
            out["right"] = convert_density_function(v, cell_xz, cell_y)
        else:
            out[k] = convert_density_function(v, cell_xz, cell_y)
    return out


def convert_oalgocraft_dimension_type(old: dict[str, Any]) -> dict[str, Any]:
    effects = old.get("effects", "minecraft:overworld")
    bed_works = bool(old.get("bed_works", True))
    ultrawarm = bool(old.get("ultrawarm", False))
    natural = bool(old.get("natural", False))
    piglin_safe = bool(old.get("piglin_safe", False))

    attrs: dict[str, Any] = {
        "minecraft:gameplay/bed_rule": (
            {
                "can_set_spawn": "always",
                "can_sleep": "when_dark",
                "error_message": {"translate": "block.minecraft.bed.no_sleep"},
            }
            if bed_works
            else {
                "can_set_spawn": "never",
                "can_sleep": "never",
                "destroy_on_use": True,
            }
        ),
        "minecraft:gameplay/can_start_raid": bool(old.get("has_raids", False)),
        "minecraft:gameplay/nether_portal_spawns_piglin": natural,
        "minecraft:gameplay/piglins_zombify": not piglin_safe,
        "minecraft:gameplay/respawn_anchor_works": bool(old.get("respawn_anchor_works", False)),
        "minecraft:gameplay/water_evaporates": ultrawarm,
        "minecraft:gameplay/fast_lava": ultrawarm,
    }

    if effects == "minecraft:overworld":
        attrs["minecraft:visual/fog_color"] = "#c0d8ff"
        attrs["minecraft:visual/sky_color"] = "#78a7ff"
        attrs["minecraft:visual/cloud_color"] = "#ccffffff"
        attrs["minecraft:visual/cloud_height"] = 192.33
        attrs["minecraft:visual/has_sky_occluder"] = True
        attrs["minecraft:visual/ambient_light_color"] = "#0a0a0a"
        skybox = "overworld"
        cardinal_light = "default"
        timelines = "#minecraft:in_overworld"
        default_clock: str | None = "minecraft:overworld"
    elif effects == "minecraft:the_end":
        attrs["minecraft:visual/fog_color"] = "#181318"
        attrs["minecraft:visual/sky_color"] = "#000000"
        attrs["minecraft:visual/ambient_light_color"] = "#3f473f"
        attrs["minecraft:visual/sky_light_color"] = "#ac60cd"
        attrs["minecraft:visual/sky_light_factor"] = 0.0
        skybox = "end"
        cardinal_light = "default"
        timelines = "#minecraft:in_end"
        default_clock = "minecraft:the_end"
    else:  # minecraft:the_nether
        attrs["minecraft:visual/fog_color"] = "#200808"
        attrs["minecraft:visual/sky_color"] = "#000000"
        attrs["minecraft:visual/ambient_light_color"] = "#302821"
        attrs["minecraft:visual/sky_light_color"] = "#7a7aff"
        attrs["minecraft:visual/sky_light_factor"] = 0.0
        skybox = "none"
        cardinal_light = "nether"
        timelines = "#minecraft:in_nether"
        default_clock = None

    out: dict[str, Any] = {
        "ambient_light": old["ambient_light"],
        "attributes": attrs,
        "cardinal_light": cardinal_light,
        "coordinate_scale": old["coordinate_scale"],
        "has_ceiling": old["has_ceiling"],
        "has_ender_dragon_fight": False,
        "has_skylight": old["has_skylight"],
        "height": old["height"],
        "infiniburn": old["infiniburn"],
        "logical_height": old["logical_height"],
        "min_y": old["min_y"],
        "monster_spawn_block_light_limit": old["monster_spawn_block_light_limit"],
        "monster_spawn_light_level": old["monster_spawn_light_level"],
        "skybox": skybox,
        "timelines": timelines,
    }
    if "fixed_time" in old:
        out["has_fixed_time"] = True
    if default_clock is not None:
        out["default_clock"] = default_clock
    return out


def convert_oalgocraft_biome(old: dict[str, Any]) -> dict[str, Any]:
    old_effects = old.get("effects", {})
    attrs: dict[str, Any] = {}

    # Visual attributes
    if "fog_color" in old_effects:
        attrs["minecraft:visual/fog_color"] = hex_rgb(old_effects["fog_color"])
    if "water_fog_color" in old_effects:
        attrs["minecraft:visual/water_fog_color"] = hex_rgb(old_effects["water_fog_color"])
    if "sky_color" in old_effects:
        attrs["minecraft:visual/sky_color"] = hex_rgb(old_effects["sky_color"])
    if "particle" in old_effects:
        p = old_effects["particle"]
        attrs["minecraft:visual/ambient_particles"] = {
            "argument": [
                {
                    "particle": p["options"],
                    "probability": p["probability"],
                }
            ],
            "modifier": "append",
        }

    # Audio attributes
    ambient_sounds: dict[str, Any] = {}
    if "ambient_sound" in old_effects:
        ambient_sounds["loop"] = old_effects["ambient_sound"]
    if "mood_sound" in old_effects:
        ambient_sounds["mood"] = old_effects["mood_sound"]
    if "additions_sound" in old_effects:
        ambient_sounds["additions"] = old_effects["additions_sound"]
    if ambient_sounds:
        attrs["minecraft:audio/ambient_sounds"] = ambient_sounds

    if "music" in old_effects:
        attrs["minecraft:audio/background_music"] = {"default": old_effects["music"]}

    # Gameplay mob spawns attribute
    spawns_by_cat: dict[str, list[dict[str, Any]]] = {}
    for cat, entries in old.get("spawners", {}).items():
        if not entries:
            continue
        converted_entries: list[dict[str, Any]] = []
        for entry in entries:
            lo = int(entry["minCount"])
            hi = int(entry["maxCount"])
            count: Any = lo if lo == hi else {
                "type": "minecraft:uniform",
                "min_inclusive": lo,
                "max_inclusive": hi,
            }
            converted_entries.append({
                "type": entry["type"],
                "count": count,
                "weight": entry["weight"],
            })
        spawns_by_cat[cat] = converted_entries

    attrs["minecraft:gameplay/natural_mob_spawns"] = {
        "argument": {
            "spawn_costs": old.get("spawn_costs", {}),
            "spawns_by_category": spawns_by_cat,
        },
        "modifier": "overlay",
    }

    # Effects (only water_color + optional foliage/grass color modifiers remain in 26.4)
    new_effects: dict[str, Any] = {
        "water_color": hex_rgb(old_effects.get("water_color", 0x3F76E4)),
    }
    for color_key in ("foliage_color", "dry_foliage_color", "grass_color"):
        if color_key in old_effects:
            new_effects[color_key] = hex_rgb(old_effects[color_key])
    if "grass_color_modifier" in old_effects:
        new_effects["grass_color_modifier"] = old_effects["grass_color_modifier"]

    # Carvers: 1.21.1 map {"air": [...]} or {} -> 26.4 list/HolderSet [...]
    old_carvers = old.get("carvers", {})
    new_carvers: list[str] = []
    if isinstance(old_carvers, dict):
        for lst in old_carvers.values():
            if isinstance(lst, list):
                for c in lst:
                    if c not in new_carvers:
                        new_carvers.append(c)
    elif isinstance(old_carvers, list):
        new_carvers = list(old_carvers)

    return {
        "attributes": attrs,
        "carvers": new_carvers,
        "downfall": old["downfall"],
        "effects": new_effects,
        "features": old["features"],
        "has_precipitation": old["has_precipitation"],
        "temperature": old["temperature"],
    }


def convert_feature_provider(node: Any) -> Any:
    if isinstance(node, list):
        return [convert_feature_provider(v) for v in node]
    if isinstance(node, dict):
        if "Name" in node and set(node.keys()) <= {"Name", "Properties"}:
            return convert_block_state(node)
        out: dict[str, Any] = {}
        for k, v in node.items():
            if k == "type" and v == "minecraft:simple_state_provider":
                out[k] = "minecraft:simple"
            elif k == "state" and isinstance(v, dict) and "Name" in v:
                out[k] = convert_block_state(v)
            else:
                out[k] = convert_feature_provider(v)
        return out
    return node


def convert_oalgocraft_feature(old: dict[str, Any]) -> dict[str, Any]:
    out: dict[str, Any] = {"type": old["type"]}
    cfg = old.get("config", {})
    for k, v in cfg.items():
        out[k] = convert_feature_provider(v)
    return out


def convert_oalgocraft_noise_settings(old: dict[str, Any], name: str) -> dict[str, Any]:
    old_noise = old["noise"]
    cell_xz = int(old_noise.get("size_horizontal", 2)) * 4
    cell_y = int(old_noise.get("size_vertical", 1)) * 4

    old_router = old["noise_router"]
    is_overworld_like = name == "age09.json" or bool(old.get("aquifers_enabled", False))

    new_router: dict[str, Any] = {
        "temperature": (
            "minecraft:overworld/temperature"
            if is_overworld_like
            else convert_density_function(old_router["temperature"], cell_xz, cell_y)
        ),
        "vegetation": (
            "minecraft:overworld/vegetation"
            if is_overworld_like
            else convert_density_function(old_router["vegetation"], cell_xz, cell_y)
        ),
        "continents": convert_density_function(old_router["continents"], cell_xz, cell_y),
        "erosion": convert_density_function(old_router["erosion"], cell_xz, cell_y),
        "depth": convert_density_function(old_router["depth"], cell_xz, cell_y),
        "ridges": convert_density_function(old_router["ridges"], cell_xz, cell_y),
        "chunk_surface_level": (
            "minecraft:overworld/chunk_surface_level"
            if is_overworld_like
            else convert_density_function(old_router.get("initial_density_without_jaggedness", 0.0), cell_xz, cell_y)
        ),
        "final_density": convert_density_function(old_router["final_density"], cell_xz, cell_y),
    }

    spawn_key_map = {
        "continentalness": "minecraft:overworld/continents",
        "erosion": "minecraft:overworld/erosion",
        "weirdness": "minecraft:overworld/ridges",
        "temperature": "minecraft:overworld/temperature",
        "humidity": "minecraft:overworld/vegetation",
    }
    new_spawn_target: list[dict[str, Any]] = []
    for point in old.get("spawn_target", []):
        mapped: dict[str, Any] = {}
        for pk, pv in point.items():
            if pk in spawn_key_map:
                mapped[spawn_key_map[pk]] = pv
        if mapped:
            new_spawn_target.append(mapped)

    out: dict[str, Any] = {
        "default_block": convert_block_state(old["default_block"]),
        "default_fluid": convert_block_state(old["default_fluid"]),
        "disable_mob_generation": old["disable_mob_generation"],
        "legacy_random_source": old["legacy_random_source"],
        "material_rule": convert_block_states_recursive(old["surface_rule"]),
        "noise": {
            "height": old_noise["height"],
            "min_y": old_noise["min_y"],
        },
        "noise_router": new_router,
        "sea_level": old["sea_level"],
        "spawn_target": new_spawn_target,
    }

    if old.get("aquifers_enabled", False):
        out["aquifers"] = {
            "barrier": convert_density_function(old_router["barrier"], cell_xz, cell_y),
            "exclusion": {
                "type": "minecraft:min",
                "left": {
                    "type": "minecraft:sub",
                    "left": -0.225,
                    "right": "minecraft:overworld/erosion",
                },
                "right": {
                    "type": "minecraft:max",
                    "left": {
                        "type": "minecraft:sub",
                        "left": "minecraft:overworld/depth",
                        "right": 0.9,
                    },
                    "right": 0.0,
                },
            },
            "fluid_level_floodedness": convert_density_function(old_router["fluid_level_floodedness"], cell_xz, cell_y),
            "fluid_level_spread": convert_density_function(old_router["fluid_level_spread"], cell_xz, cell_y),
            "lava": convert_density_function(old_router["lava"], cell_xz, cell_y),
            "surface_level": "minecraft:overworld/preliminary_surface_level",
        }

    return out


def build_oalgocraft_26_4_files(src_dir: Path) -> dict[str, dict[str, Any]]:
    """Generates relative_path -> parsed JSON dict for all MC 26.4 oalgocraft worldgen files."""
    files: dict[str, dict[str, Any]] = {}

    for p in sorted((src_dir / "dimension_type").glob("*.json")):
        old = json.loads(p.read_text(encoding="utf-8"))
        files[f"dimension_type/{p.name}"] = convert_oalgocraft_dimension_type(old)

    for p in sorted((src_dir / "dimension").glob("*.json")):
        old = json.loads(p.read_text(encoding="utf-8"))
        files[f"dimension/{p.name}"] = old

    for p in sorted((src_dir / "worldgen" / "biome").glob("*.json")):
        old = json.loads(p.read_text(encoding="utf-8"))
        files[f"worldgen/biome/{p.name}"] = convert_oalgocraft_biome(old)

    for p in sorted((src_dir / "worldgen" / "configured_feature").glob("*.json")):
        old = json.loads(p.read_text(encoding="utf-8"))
        files[f"worldgen/feature/{p.name}"] = convert_oalgocraft_feature(old)

    for p in sorted((src_dir / "worldgen" / "placed_feature").glob("*.json")):
        old = json.loads(p.read_text(encoding="utf-8"))
        files[f"worldgen/placed_feature/{p.name}"] = convert_block_states_recursive(old)

    for p in sorted((src_dir / "worldgen" / "noise_settings").glob("*.json")):
        old = json.loads(p.read_text(encoding="utf-8"))
        files[f"worldgen/noise_settings/{p.name}"] = convert_oalgocraft_noise_settings(old, p.name)

    return files


def sync_oalgocraft_target(expected: dict[str, dict[str, Any]], dst_dir: Path, apply: bool, clean_legacy: bool) -> list[str]:
    problems: list[str] = []
    for rel, data in expected.items():
        target = dst_dir / rel
        rendered = json.dumps(data, indent=2, sort_keys=True) + "\n"
        if apply:
            target.parent.mkdir(parents=True, exist_ok=True)
            if not target.exists() or target.read_text(encoding="utf-8") != rendered:
                target.write_text(rendered, encoding="utf-8")
        else:
            if not target.is_file():
                problems.append(f"MISSING {target}")
            else:
                try:
                    actual = json.loads(target.read_text(encoding="utf-8"))
                except Exception as exc:
                    problems.append(f"INVALID_JSON {target}: {exc}")
                    continue
                if actual != data:
                    problems.append(f"DRIFT {target}")

    legacy_cf = dst_dir / "worldgen" / "configured_feature"
    if legacy_cf.exists():
        if apply and clean_legacy:
            shutil.rmtree(legacy_cf)
        elif clean_legacy:
            problems.append(f"LEGACY_DIR_PRESENT {legacy_cf}")

    return problems


def load_vanilla_refs(vanilla_jar: Path) -> tuple[set[str], set[str]]:
    if not vanilla_jar.is_file():
        return set(), set()
    with zipfile.ZipFile(vanilla_jar) as z:
        dfs = {
            "minecraft:" + n[len("data/minecraft/worldgen/density_function/"):-5]
            for n in z.namelist()
            if n.startswith("data/minecraft/worldgen/density_function/") and n.endswith(".json")
        }
        feats = {
            "minecraft:" + n[len("data/minecraft/worldgen/feature/"):-5]
            for n in z.namelist()
            if n.startswith("data/minecraft/worldgen/feature/") and n.endswith(".json")
        }
    return dfs, feats


def validate_df_tree(node: Any, ctx: str, all_dfs: set[str], errors: list[str]) -> None:
    if isinstance(node, dict):
        t = node.get("type")
        if t and t not in VALID_DF_TYPES:
            errors.append(f"{ctx}: invalid density_function type '{t}'")
        for k in ("argument", "argument1", "argument2", "cell_size_xz", "cell_size_y"):
            if k in node:
                errors.append(f"{ctx}: legacy key '{k}'")
        for k, v in node.items():
            validate_df_tree(v, f"{ctx}.{k}", all_dfs, errors)
    elif isinstance(node, list):
        for i, v in enumerate(node):
            validate_df_tree(v, f"{ctx}[{i}]", all_dfs, errors)
    elif isinstance(node, str) and ":" in node and all_dfs:
        leaf = ctx.rsplit(".", 1)[-1]
        if leaf in (
            "input", "left", "right", "first", "second", "alpha", "coordinate",
            "when_in_range", "when_out_of_range", "shift_x", "shift_y", "shift_z",
            "final_density", "chunk_surface_level", "temperature", "vegetation",
            "continents", "erosion", "depth", "ridges", "surface_level",
        ):
            if node not in all_dfs:
                errors.append(f"{ctx}: unknown density_function ref '{node}'")


def patch_bed_rule_26_4(obj: dict[str, Any]) -> tuple[dict[str, Any], bool]:
    changed = False
    attrs = obj.get("attributes")
    if isinstance(attrs, dict):
        bed_rule = attrs.get("minecraft:gameplay/bed_rule")
        if isinstance(bed_rule, dict) and "explodes" in bed_rule:
            bed_rule = copy.deepcopy(bed_rule)
            val = bed_rule.pop("explodes")
            bed_rule.setdefault("destroy_on_use", val)
            obj = copy.deepcopy(obj)
            obj["attributes"]["minecraft:gameplay/bed_rule"] = bed_rule
            changed = True
    return obj, changed


CLIMATE_AXES = ("temperature", "humidity", "continentalness", "erosion", "weirdness", "depth")


def _climate_range(val: Any) -> tuple[int, int]:
    if isinstance(val, (int, float)):
        q = int(round(float(val) * 10000))
        return (q, q)
    return (int(round(float(val[0]) * 10000)), int(round(float(val[1]) * 10000)))


def _parameters_overlap(a: tuple[int, int], b: tuple[int, int]) -> bool:
    return a == b or max(a[0], b[0]) < min(a[1], b[1])


def find_climate_overlaps(biomes: list[dict[str, Any]]) -> list[tuple[int, int, str, str]]:
    """Matches MC 26.4 Climate$ParameterList.validate overlap detection."""
    overlaps: list[tuple[int, int, str, str]] = []
    for i in range(len(biomes)):
        b1 = biomes[i].get("biome")
        p1 = biomes[i].get("parameters", {})
        if not isinstance(p1, dict) or "offset" not in p1:
            continue
        off1 = int(round(float(p1["offset"]) * 10000))
        for j in range(i + 1, len(biomes)):
            b2 = biomes[j].get("biome")
            p2 = biomes[j].get("parameters", {})
            if not isinstance(p2, dict) or "offset" not in p2 or b1 == b2:
                continue
            off2 = int(round(float(p2["offset"]) * 10000))
            if off1 == off2 and all(
                axis in p1 and axis in p2 and _parameters_overlap(_climate_range(p1[axis]), _climate_range(p2[axis]))
                for axis in CLIMATE_AXES
            ):
                overlaps.append((i, j, str(b1), str(b2)))
    return overlaps


def patch_dimension_climate_overlaps_26_4(obj: dict[str, Any]) -> tuple[dict[str, Any], bool]:
    """Splits identical/overlapping multi_noise entries (e.g. Nullscape the_end) for MC 26.4 ParameterList."""
    gen = obj.get("generator")
    if not isinstance(gen, dict):
        return obj, False
    bs = gen.get("biome_source")
    if not isinstance(bs, dict) or bs.get("type") != "minecraft:multi_noise":
        return obj, False
    biomes = bs.get("biomes")
    if not isinstance(biomes, list):
        return obj, False

    overlaps = find_climate_overlaps(biomes)
    if not overlaps:
        return obj, False

    updated = copy.deepcopy(obj)
    updated_biomes = updated["generator"]["biome_source"]["biomes"]
    changed = False
    for i, j, b1, b2 in overlaps:
        p1 = updated_biomes[i].get("parameters", {})
        p2 = updated_biomes[j].get("parameters", {})
        for axis in ("humidity", "weirdness", "erosion", "temperature", "continentalness", "depth"):
            v1 = p1.get(axis)
            v2 = p2.get(axis)
            if isinstance(v1, list) and len(v1) == 2 and v1 == v2:
                lo, hi = float(v1[0]), float(v1[1])
                if lo < hi:
                    mid = round((lo + hi) / 2.0, 4)
                    p1[axis] = [lo, mid]
                    p2[axis] = [mid, hi]
                    changed = True
                    break
    return updated, changed


def patch_mods_toml_lowcode(text: str) -> tuple[str, bool]:
    lines = text.splitlines(keepends=True)
    kept = []
    changed = False
    for line in lines:
        stripped = line.strip()
        if stripped.startswith("modLoader") and "lowcodefml" in stripped:
            changed = True
            continue
        if stripped.startswith("loaderVersion") and changed:
            changed = True
            continue
        kept.append(line)
    return "".join(kept), changed


def process_worldgen_jar(
    jar_path: Path,
    apply: bool,
    vanilla_dfs: set[str],
    vanilla_feats: set[str],
) -> tuple[int, list[str]]:
    """Applies or checks MC 26.4 worldgen fixes inside a mod jar. Returns (patched_entries, problems)."""
    problems: list[str] = []
    patched_count = 0

    with zipfile.ZipFile(jar_path, "r") as zin:
        entries = zin.infolist()
        raw_map = {e.filename: zin.read(e.filename) for e in entries}

    local_dfs = {
        f"{n.split('/')[1]}:{'/'.join(n.split('/')[4:])[:-5]}"
        for n in raw_map
        if "/worldgen/density_function/" in n and n.endswith(".json")
    }
    local_feats = {
        f"{n.split('/')[1]}:{'/'.join(n.split('/')[4:])[:-5]}"
        for n in raw_map
        if "/worldgen/feature/" in n and n.endswith(".json")
    }
    all_dfs = vanilla_dfs | local_dfs
    all_feats = vanilla_feats | local_feats

    new_contents: dict[str, bytes] = {}
    removed_entries: set[str] = set()

    for e in entries:
        name = e.filename
        if e.is_dir() and "/worldgen/configured_feature/" in name:
            removed_entries.add(name)
            patched_count += 1
            continue

        data = raw_map[name]
        if name == "META-INF/neoforge.mods.toml":
            txt = data.decode("utf-8")
            updated_txt, changed = patch_mods_toml_lowcode(txt)
            if changed:
                if apply:
                    new_contents[name] = updated_txt.encode("utf-8")
                    patched_count += 1
                else:
                    problems.append(f"{jar_path.name}: {name} uses deprecated lowcodefml")
            continue

        if not name.endswith(".json") or ("/worldgen/" not in name and "/dimension_type/" not in name and "/dimension/" not in name):
            continue

        try:
            obj = json.loads(data.decode("utf-8"))
        except Exception:
            continue

        if "/worldgen/density_function/" in name:
            converted = convert_density_function(obj)
            if converted != obj:
                if apply:
                    new_contents[name] = (json.dumps(converted, indent=2) + "\n").encode("utf-8")
                    patched_count += 1
                else:
                    problems.append(f"{jar_path.name}: {name} still needs interpolated->upscale conversion")
            else:
                validate_df_tree(obj, f"{jar_path.name}:{name}", all_dfs, problems)

        elif "/worldgen/noise_settings/" in name:
            if isinstance(obj, dict):
                converted = copy.deepcopy(obj)
                if "noise_router" in converted:
                    converted["noise_router"] = convert_density_function(converted["noise_router"])
                if "aquifers" in converted:
                    converted["aquifers"] = convert_density_function(converted["aquifers"])
                if converted != obj:
                    if apply:
                        new_contents[name] = (json.dumps(converted, indent=2) + "\n").encode("utf-8")
                        patched_count += 1
                    else:
                        problems.append(f"{jar_path.name}: {name} still needs 26.4 noise_settings conversion")
                else:
                    validate_df_tree(obj.get("noise_router"), f"{jar_path.name}:{name}.noise_router", all_dfs, problems)
                    if "aquifers" in obj:
                        validate_df_tree(obj["aquifers"], f"{jar_path.name}:{name}.aquifers", all_dfs, problems)
                    for i, st in enumerate(obj.get("spawn_target", [])):
                        for dk in st:
                            if all_dfs and dk not in all_dfs:
                                problems.append(f"{jar_path.name}:{name}.spawn_target[{i}]: unknown DF '{dk}'")

        elif "/dimension_type/" in name and isinstance(obj, dict):
            updated_obj, changed = patch_bed_rule_26_4(obj)
            if changed:
                if apply:
                    new_contents[name] = (json.dumps(updated_obj, indent=2) + "\n").encode("utf-8")
                    patched_count += 1
                else:
                    problems.append(f"{jar_path.name}: {name} bed_rule uses 'explodes' instead of 'destroy_on_use'")

        elif "/dimension/" in name and isinstance(obj, dict):
            updated_obj, changed = patch_dimension_climate_overlaps_26_4(obj)
            if changed:
                if apply:
                    new_contents[name] = (json.dumps(updated_obj, indent=2) + "\n").encode("utf-8")
                    patched_count += 1
                else:
                    problems.append(f"{jar_path.name}: {name} has overlapping Climate$ParameterList entries")
            else:
                biomes = obj.get("generator", {}).get("biome_source", {}).get("biomes")
                if isinstance(biomes, list):
                    for i, j, b1, b2 in find_climate_overlaps(biomes):
                        problems.append(f"{jar_path.name}:{name}: Entries {i} ({b1}) and {j} ({b2}) overlap in all noise parameters")

        elif "/worldgen/placed_feature/" in name and isinstance(obj, dict):
            feat_ref = obj.get("feature")
            if isinstance(feat_ref, str) and all_feats and feat_ref not in all_feats:
                problems.append(f"{jar_path.name}:{name}: unknown feature '{feat_ref}'")

    if apply and (new_contents or removed_entries):
        tmp = jar_path.with_suffix(".jar.wg26_4.tmp")
        with zipfile.ZipFile(jar_path, "r") as zin, zipfile.ZipFile(tmp, "w") as zout:
            for e in entries:
                if e.filename in removed_entries:
                    continue
                if e.filename in new_contents:
                    zi = zipfile.ZipInfo(e.filename, date_time=DETERMINISTIC_ZIP_TIME)
                    zi.compress_type = zipfile.ZIP_DEFLATED
                    zout.writestr(zi, new_contents[e.filename])
                else:
                    zi = zipfile.ZipInfo(e.filename, date_time=e.date_time)
                    zi.compress_type = e.compress_type
                    zi.external_attr = e.external_attr
                    zout.writestr(zi, raw_map[e.filename])
        tmp.replace(jar_path)

    return patched_count, problems


def validate_oalgocraft_26_4(
    expected: dict[str, dict[str, Any]],
    vanilla_dfs: set[str],
    vanilla_feats: set[str],
) -> list[str]:
    errors: list[str] = []
    local_feats = {
        f"oalgocraft:{k[len('worldgen/feature/'):-5]}"
        for k in expected
        if k.startswith("worldgen/feature/")
    }
    all_feats = vanilla_feats | local_feats

    def check_no_legacy(node: Any, ctx: str) -> None:
        if isinstance(node, dict):
            for k, v in node.items():
                if k in FORBIDDEN_LEGACY_KEYS:
                    errors.append(f"{ctx}: forbidden legacy key '{k}'")
                check_no_legacy(v, f"{ctx}.{k}")
        elif isinstance(node, list):
            for i, v in enumerate(node):
                check_no_legacy(v, f"{ctx}[{i}]")

    for rel, obj in expected.items():
        check_no_legacy(obj, rel)
        if rel.startswith("dimension/"):
            biomes = obj.get("generator", {}).get("biome_source", {}).get("biomes")
            if isinstance(biomes, list):
                for i, j, b1, b2 in find_climate_overlaps(biomes):
                    errors.append(f"{rel}: Entries {i} ({b1}) and {j} ({b2}) overlap in all noise parameters")
        elif rel.startswith("dimension_type/"):
            for req in ("has_ender_dragon_fight", "attributes", "timelines"):
                if req not in obj:
                    errors.append(f"{rel}: missing '{req}'")
        elif rel.startswith("worldgen/biome/"):
            if not isinstance(obj.get("carvers"), list):
                errors.append(f"{rel}: carvers must be a list")
            if "spawners" in obj or "spawn_costs" in obj:
                errors.append(f"{rel}: legacy spawners/spawn_costs at top level")
        elif rel.startswith("worldgen/feature/"):
            if "config" in obj:
                errors.append(f"{rel}: legacy 'config' wrapper")
        elif rel.startswith("worldgen/placed_feature/"):
            feat = obj.get("feature")
            if isinstance(feat, str) and all_feats and feat not in all_feats:
                errors.append(f"{rel}: unknown feature '{feat}'")
        elif rel.startswith("worldgen/noise_settings/"):
            if "material_rule" not in obj:
                errors.append(f"{rel}: missing 'material_rule'")
            if "chunk_surface_level" not in obj.get("noise_router", {}):
                errors.append(f"{rel}: missing 'noise_router.chunk_surface_level'")
            validate_df_tree(obj.get("noise_router"), f"{rel}.noise_router", vanilla_dfs, errors)
            if "aquifers" in obj:
                validate_df_tree(obj["aquifers"], f"{rel}.aquifers", vanilla_dfs, errors)
            for i, st in enumerate(obj.get("spawn_target", [])):
                for dk in st:
                    if vanilla_dfs and dk not in vanilla_dfs:
                        errors.append(f"{rel}.spawn_target[{i}]: unknown DF '{dk}'")
    return errors


LEGACY_OPTIONAL_KUBEJS_MODS = ("spelunkery", "hexerei", "chemica", "tfmg")


def collect_installed_mod_ids(mods_dir: Path) -> set[str]:
    mod_ids: set[str] = set()
    if not mods_dir.is_dir():
        return mod_ids
    for jar in mods_dir.glob("*.jar"):
        try:
            with zipfile.ZipFile(jar) as z:
                if "META-INF/neoforge.mods.toml" not in z.namelist():
                    continue
                toml_text = z.read("META-INF/neoforge.mods.toml").decode("utf-8", errors="replace")
                for section in re.split(r"(?m)^\s*(?=\[\[)", toml_text):
                    if not re.match(r"^\[\[mods\]\]", section):
                        continue
                    m = re.search(r'(?m)^\s*modId\s*=\s*"([^"]+)"', section)
                    if m:
                        mod_ids.add(m.group(1))
        except Exception:
            continue
    return mod_ids


def _json_refs_unloaded_mod(node: Any, unloaded_mods: set[str], in_conditions: bool = False) -> bool:
    if isinstance(node, str):
        if not in_conditions and ":" in node:
            ns = node.split(":", 1)[0]
            return ns in unloaded_mods
        return False
    if isinstance(node, list):
        return any(_json_refs_unloaded_mod(item, unloaded_mods, in_conditions) for item in node)
    if isinstance(node, dict):
        for k, v in node.items():
            if k == "neoforge:conditions":
                continue
            if _json_refs_unloaded_mod(v, unloaded_mods, in_conditions):
                return True
    return False


def _has_legacy_object_ingredients(obj: Any) -> bool:
    if not isinstance(obj, dict):
        return False
    ingredients = obj.get("ingredients")
    return isinstance(ingredients, list) and any(isinstance(item, dict) for item in ingredients)


def find_stale_kubejs_overrides(kubejs_data_dir: Path, installed_mods: set[str]) -> list[Path]:
    """Identifies stale 1.21.1 KubeJS data overrides in live client data/ without touching git kubejs/."""
    if not kubejs_data_dir.is_dir():
        return []
    unloaded = {m for m in LEGACY_OPTIONAL_KUBEJS_MODS if m not in installed_mods}
    stale: list[Path] = []
    for ns_dir in sorted(kubejs_data_dir.iterdir()):
        if not ns_dir.is_dir():
            continue
        ns = ns_dir.name
        if ns == "oalgocraft":
            # Preserves oalgocraft/recipe/bridge/* and synced 26.4 worldgen
            continue
        if ns in unloaded:
            for sub in ("loot_table", "recipe"):
                sub_dir = ns_dir / sub
                if sub_dir.is_dir():
                    stale.extend(sorted(sub_dir.rglob("*.json")))
            continue
        if ns == "create":
            for sub in ("loot_table", "recipe"):
                sub_dir = ns_dir / sub
                if not sub_dir.is_dir():
                    continue
                for p in sorted(sub_dir.rglob("*.json")):
                    try:
                        obj = json.loads(p.read_text(encoding="utf-8"))
                    except Exception:
                        continue
                    if _json_refs_unloaded_mod(obj, unloaded):
                        stale.append(p)
        elif ns == "createdeco":
            rec_dir = ns_dir / "recipe"
            if rec_dir.is_dir():
                for p in sorted(rec_dir.rglob("*.json")):
                    try:
                        obj = json.loads(p.read_text(encoding="utf-8"))
                    except Exception:
                        continue
                    if _has_legacy_object_ingredients(obj):
                        stale.append(p)
    return stale


def sync_live_kubejs_overrides(kubejs_data_dir: Path, mods_dir: Path, apply: bool) -> list[str]:
    if not kubejs_data_dir.is_dir():
        return []
    installed_mods = collect_installed_mod_ids(mods_dir)
    stale = find_stale_kubejs_overrides(kubejs_data_dir, installed_mods)
    if not stale:
        return []
    if not apply:
        return [f"STALE_KUBEJS_OVERRIDE {p}" for p in stale]
    for p in stale:
        if p.is_file():
            p.unlink()
    # Prune empty directories left under cleaned namespaces (never remove kubejs_data_dir itself)
    for ns in (*LEGACY_OPTIONAL_KUBEJS_MODS, "create", "createdeco"):
        ns_dir = kubejs_data_dir / ns
        if not ns_dir.is_dir():
            continue
        for dp in sorted((d for d in ns_dir.rglob("*") if d.is_dir()), reverse=True):
            if not any(dp.iterdir()):
                dp.rmdir()
        if not any(ns_dir.iterdir()):
            ns_dir.rmdir()
    print(f"Removed {len(stale)} stale 1.21.1 KubeJS override(s) from {kubejs_data_dir}")
    return []


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="MC 26.4 worldgen schema patcher and verifier")
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--apply", action="store_true", help="Apply 26.4 worldgen fixes to jars and OalgoCraft data")
    group.add_argument("--check", action="store_true", help="Verify 26.4 worldgen compliance without modifying files")
    parser.add_argument("--mods-dir", type=Path, default=DEFAULT_MODS_DIR)
    parser.add_argument("--src-oalgocraft", type=Path, default=DEFAULT_SRC_OALGO)
    parser.add_argument("--core-res-oalgocraft", type=Path, default=DEFAULT_CORE_RES_OALGO)
    parser.add_argument("--client-kubejs-oalgocraft", type=Path, default=DEFAULT_CLIENT_KUBEJS_OALGO)
    parser.add_argument("--vanilla-jar", type=Path, default=DEFAULT_VANILLA_JAR)
    args = parser.parse_args(argv)

    vanilla_dfs, vanilla_feats = load_vanilla_refs(args.vanilla_jar)
    all_problems: list[str] = []

    expected_oalgo = build_oalgocraft_26_4_files(args.src_oalgocraft)
    all_problems.extend(validate_oalgocraft_26_4(expected_oalgo, vanilla_dfs, vanilla_feats))

    all_problems.extend(sync_oalgocraft_target(expected_oalgo, args.core_res_oalgocraft, args.apply, clean_legacy=True))
    if args.client_kubejs_oalgocraft.parent.exists():
        all_problems.extend(sync_oalgocraft_target(expected_oalgo, args.client_kubejs_oalgocraft, args.apply, clean_legacy=True))
        all_problems.extend(sync_live_kubejs_overrides(args.client_kubejs_oalgocraft.parent, args.mods_dir, args.apply))

    for jar_name in TARGET_JARS:
        jar_path = args.mods_dir / jar_name
        if not jar_path.is_file():
            all_problems.append(f"MISSING_JAR {jar_path}")
            continue
        patched, probs = process_worldgen_jar(jar_path, args.apply, vanilla_dfs, vanilla_feats)
        all_problems.extend(probs)
        action = "Applied" if args.apply else "Checked"
        print(f"{action} {jar_name}: {patched} modified entries, {len(probs)} problem(s)")

    if args.apply and not all_problems:
        # Re-run strict check after applying to confirm idempotency & zero remaining problems
        for jar_name in TARGET_JARS:
            jar_path = args.mods_dir / jar_name
            if jar_path.is_file():
                _, probs = process_worldgen_jar(jar_path, False, vanilla_dfs, vanilla_feats)
                all_problems.extend(probs)
        all_problems.extend(sync_oalgocraft_target(expected_oalgo, args.core_res_oalgocraft, False, clean_legacy=True))
        if args.client_kubejs_oalgocraft.parent.exists():
            all_problems.extend(sync_oalgocraft_target(expected_oalgo, args.client_kubejs_oalgocraft, False, clean_legacy=True))
            all_problems.extend(sync_live_kubejs_overrides(args.client_kubejs_oalgocraft.parent, args.mods_dir, False))

    if all_problems:
        for p in all_problems:
            print(f"ERROR: {p}", file=sys.stderr)
        return 1

    print(f"OK: {len(expected_oalgo)} OalgoCraft 26.4 worldgen files + {len(TARGET_JARS)} worldgen jars verified (0 problems).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
