#!/usr/bin/env python3
"""Swarm W2-Loot (MC 26.4) loot_table JSON schema migration patcher & verifier.

Deterministic, idempotent --apply / --check script for MC 26.4 / NeoForge 26.4.0.32-beta.
Only rewrites jars where at least one `data/*/loot_table/**/*.json` changes.
Preserves `ZipEntry` `STORED` + CRC32 + size on nested `.jar` entries (and all originally
`STORED` entries), strips JAR signatures/manifest digests if rewriting a signed jar, and
uses atomic temp files with cleanup on failure.

Verified MC 26.4 loot table schema migrations (checked against vanilla 26.4.jar
`LootTable.DIRECT_CODEC` and `javap` bytecode):
1. Root `LootTable.DIRECT_CODEC`:
   - `functions` -> `modifier` (0 omit, 1 single object, 2+ JSON array).
   - If both `modifier` and `functions` exist, keeps `modifier` (normalized) and drops
     stale `functions`.
   - NEVER modifies root `conditions` (legacy Forge load conditions),
     `neoforge:conditions`, or `fabric:load_conditions`.
2. `LootPool.CODEC`, `LootPoolEntryContainer.commonFields` (incl. `children`), and
   `LootItemConditionalFunction.commonFields`:
   - `conditions` -> `condition` (0 omit, 1 single condition, 2+ `minecraft:all_of` with
     `terms`). If both `condition` and `conditions` exist, keeps `condition` (normalized)
     and drops stale `conditions`.
   - `functions` -> `modifier` (0 omit, 1 single object, 2+ JSON array). If both
     `modifier` and `functions` exist, keeps `modifier` (normalized) and drops stale
     `functions`.
   - NEVER renames `functions` inside `minecraft:sequence` (`SequenceFunction.MAP_CODEC`
     retains `functions`).
3. Condition dispatch (`LootItemCondition.DIRECT_CODEC`):
   - Renames `condition` dispatch key -> `type` (adds `minecraft:` if unqualified).
   - String shorthand `Holder` references (e.g. `"minecraft:tool/can_silk_touch"`) are
     preserved untouched.
   - `minecraft:block_state_property` -> `minecraft:match_block` (`block` -> `blocks`,
     `properties` -> `state`).
   - Recurses into `term` (`inverted`) and `terms` (`all_of` / `any_of`).
   - `entity_properties` & `damage_source_properties` (`direct_entity`, `source_entity`):
     - `EntityPredicate` root `type` -> `minecraft:entity_type`.
     - `type_specific: {"type": "slime", ...}` -> `minecraft:type_specific/cube_mob`.
     - `type_specific: {"type": "fishing_hook"|"lightning"|"player"|"raider"|"sheep", ...}`
       -> `minecraft:type_specific/<kind>`.
     - Recurses into `vehicle`, `passenger`, `targeted_entity`.
4. Function/Modifier dispatch (`LootItemFunctions.TYPED_CODEC` & `DIRECT_CODEC`):
   - Renames `function` dispatch key -> `type` (adds `minecraft:` if unqualified).
   - `minecraft:set_nbt` -> `minecraft:set_custom_data` (keeps `tag`).
   - `minecraft:looting_enchant` -> `minecraft:enchanted_count_increase`
     (`enchantment: "minecraft:looting"`, `value` -> `count` if `count` absent).
   - `minecraft:filtered`: renames legacy `modifier` -> `on_pass` if `on_pass` absent.
   - `minecraft:exploration_map` (only when migrating from legacy `function` key):
     prefixes bare string `destination` with `#` (1.21 `TagKey.codec` -> 26.4
     `RegistryCodecs.holderSet`).
   - `minecraft:enchant_randomly` (only when migrating from legacy `function` key):
     renames `enchantments` -> `options` if `options` absent.
   - Recurses into `sequence.functions`, `modifier`, `on_pass`, `on_fail`, and
     `set_contents.entries`.
5. `ContextIntProviders` / `ContextFloatProviders`:
   - In provider positions (`rolls`, `bonus_rolls`, `set_count.count`,
     `enchanted_count_increase.count`, `set_damage.damage`,
     `enchant_with_levels.levels`, `set_ominous_bottle_amplifier.amplifier`,
     `set_stew_effect.effects[].duration`, `set_attributes.modifiers[].amount`,
     `set_enchantments.enchantments.*`, `limit_count.limit.{min,max}`,
     `{value,int_value,float_value}_check.{value,range.{min,max}}`,
     `entity_scores.scores.*.{min,max}`, `time_check.value.{min,max}`,
     `random_chance.chance`, and nested arithmetic/uniform/binomial providers):
     adds `"type": "minecraft:uniform"` to bare `{"min": ..., "max": ...}` objects.
     Does NOT touch `MinMaxBounds` objects.

Explicitly skipped:
- `data/alexsmobs/loot_table/gameplay/seal_reward.json` (already fixed by misc patcher).

Usage:
    python port/tools/patch_swarm_loot_26_4.py --apply <mods_dir_or_jar>... [--exclude jar1,jar2]
    python port/tools/patch_swarm_loot_26_4.py --check <mods_dir_or_jar>... [--exclude jar1,jar2]
"""

from __future__ import annotations

import argparse
import json
import os
import sys
import zipfile
from collections import Counter
from pathlib import Path
from typing import Any

SKIP_ENTRIES: frozenset[str] = frozenset(
    {
        "data/alexsmobs/loot_table/gameplay/seal_reward.json",
    }
)

SIGNATURE_SUFFIXES: tuple[str, ...] = (".SF", ".DSA", ".RSA", ".EC")

UNARY_PROVIDERS: frozenset[str] = frozenset(
    {
        "negate",
        "abs",
        "ceil",
        "floor",
        "round",
        "sqrt",
        "sin",
        "cos",
        "truncate",
        "from_int",
        "from_float",
    }
)

BINARY_OR_VARIADIC_PROVIDERS: frozenset[str] = frozenset(
    {
        "add",
        "sub",
        "mul",
        "div",
        "floor_div",
        "floor_mod",
        "mod",
        "pow",
        "min",
        "max",
        "avg",
    }
)

ENTITY_SUB_PREDICATE_DIRECT: frozenset[str] = frozenset(
    {
        "fishing_hook",
        "lightning",
        "player",
        "raider",
        "sheep",
    }
)

NESTED_ENTITY_KEYS: tuple[str, ...] = (
    "vehicle",
    "passenger",
    "targeted_entity",
    "minecraft:vehicle",
    "minecraft:passenger",
    "minecraft:targeted_entity",
)


def _mc_short(type_id: Any) -> str | None:
    if not isinstance(type_id, str):
        return None
    if ":" not in type_id:
        return type_id
    if type_id.startswith("minecraft:"):
        return type_id[len("minecraft:") :]
    return None


def _qualify_mc(type_id: Any) -> Any:
    if isinstance(type_id, str) and ":" not in type_id:
        return f"minecraft:{type_id}"
    return type_id


def _is_loot_table_entry(name: str) -> bool:
    if not name.endswith(".json") or name in SKIP_ENTRIES:
        return False
    parts = name.split("/")
    return len(parts) >= 4 and parts[0] == "data" and parts[2] == "loot_table"


def norm_provider(provider: Any, stats: Counter[str]) -> Any:
    if not isinstance(provider, dict):
        return provider
    out = dict(provider)
    if "type" not in out and "min" in out and "max" in out:
        out["type"] = "minecraft:uniform"
        stats["implicit_uniform"] += 1
    short = _mc_short(out.get("type"))
    if short == "uniform":
        if "min" in out:
            out["min"] = norm_provider(out["min"], stats)
        if "max" in out:
            out["max"] = norm_provider(out["max"], stats)
    elif short == "binomial":
        if "n" in out:
            out["n"] = norm_provider(out["n"], stats)
        if "p" in out:
            out["p"] = norm_provider(out["p"], stats)
    elif short in UNARY_PROVIDERS:
        if "value" in out:
            out["value"] = norm_provider(out["value"], stats)
    elif short in BINARY_OR_VARIADIC_PROVIDERS:
        if isinstance(out.get("values"), list):
            out["values"] = [norm_provider(x, stats) for x in out["values"]]
        if "first" in out:
            out["first"] = norm_provider(out["first"], stats)
        if "second" in out:
            out["second"] = norm_provider(out["second"], stats)
    return out


def norm_int_range(rng: Any, stats: Counter[str]) -> Any:
    if not isinstance(rng, dict):
        return rng
    out = dict(rng)
    if "min" in out:
        out["min"] = norm_provider(out["min"], stats)
    if "max" in out:
        out["max"] = norm_provider(out["max"], stats)
    return out


def norm_entity_predicate(pred: Any, stats: Counter[str]) -> Any:
    if not isinstance(pred, dict):
        return pred
    out = dict(pred)
    if "type" in out and "minecraft:entity_type" not in out and "entity_type" not in out:
        out["minecraft:entity_type"] = out.pop("type")
        stats["entity_pred_type"] += 1
    if isinstance(out.get("type_specific"), dict):
        ts = dict(out["type_specific"])
        tst = ts.pop("type", None)
        short = _mc_short(tst)
        if short == "slime":
            out.pop("type_specific")
            out["minecraft:type_specific/cube_mob"] = ts
            stats["entity_pred_type_specific"] += 1
        elif short in ENTITY_SUB_PREDICATE_DIRECT:
            out.pop("type_specific")
            out[f"minecraft:type_specific/{short}"] = ts
            stats["entity_pred_type_specific"] += 1
    for key in NESTED_ENTITY_KEYS:
        if isinstance(out.get(key), dict):
            out[key] = norm_entity_predicate(out[key], stats)
    return out


def norm_condition(cond: Any, stats: Counter[str]) -> Any:
    if isinstance(cond, str) or not isinstance(cond, dict):
        return cond
    out = dict(cond)
    if "condition" in out:
        legacy_type = out.pop("condition")
        if "type" not in out and legacy_type is not None:
            out["type"] = _qualify_mc(legacy_type)
        stats["cond_key_renamed"] += 1
    short = _mc_short(out.get("type"))
    if short == "block_state_property":
        out["type"] = "minecraft:match_block"
        if "block" in out and "blocks" not in out:
            out["blocks"] = out.pop("block")
        if "properties" in out and "state" not in out:
            out["state"] = out.pop("properties")
        stats["block_state_property"] += 1
    elif short == "entity_properties":
        if isinstance(out.get("predicate"), dict):
            out["predicate"] = norm_entity_predicate(out["predicate"], stats)
    elif short == "damage_source_properties":
        if isinstance(out.get("predicate"), dict):
            dp = dict(out["predicate"])
            for ek in ("direct_entity", "source_entity"):
                if isinstance(dp.get(ek), dict):
                    dp[ek] = norm_entity_predicate(dp[ek], stats)
            out["predicate"] = dp
    elif short in ("value_check", "int_value_check", "float_value_check"):
        if "value" in out:
            out["value"] = norm_provider(out["value"], stats)
        if "range" in out:
            out["range"] = norm_int_range(out["range"], stats)
    elif short == "entity_scores":
        if isinstance(out.get("scores"), dict):
            out["scores"] = {k: norm_int_range(v, stats) for k, v in out["scores"].items()}
    elif short == "time_check":
        if "value" in out:
            out["value"] = norm_int_range(out["value"], stats)
    elif short == "random_chance":
        if "chance" in out:
            out["chance"] = norm_provider(out["chance"], stats)
    if "term" in out:
        out["term"] = norm_condition(out["term"], stats)
    if isinstance(out.get("terms"), list):
        out["terms"] = [norm_condition(x, stats) for x in out["terms"]]
    return out


def apply_condition_field(obj: dict[str, Any], stats: Counter[str]) -> None:
    if "condition" in obj and "conditions" in obj:
        obj.pop("conditions")
        stats["dropped_dup_conditions"] += 1
        obj["condition"] = norm_condition(obj["condition"], stats)
    elif "conditions" in obj:
        cs = obj.pop("conditions")
        stats["conditions_to_condition"] += 1
        if isinstance(cs, list):
            migrated = [norm_condition(x, stats) for x in cs]
            if len(migrated) == 1:
                obj["condition"] = migrated[0]
            elif len(migrated) > 1:
                obj["condition"] = {"type": "minecraft:all_of", "terms": migrated}
                stats["all_of_wrapped"] += 1
        else:
            obj["conditions"] = cs
    elif "condition" in obj:
        obj["condition"] = norm_condition(obj["condition"], stats)


def norm_function(fn: Any, stats: Counter[str]) -> Any:
    if isinstance(fn, str):
        return fn
    if isinstance(fn, list):
        return [norm_function(x, stats) for x in fn]
    if not isinstance(fn, dict):
        return fn
    out = dict(fn)
    had_legacy_fn = "function" in out
    if had_legacy_fn:
        legacy_type = out.pop("function")
        if "type" not in out and legacy_type is not None:
            out["type"] = _qualify_mc(legacy_type)
        stats["func_key_renamed"] += 1
    short = _mc_short(out.get("type"))
    if short == "set_nbt":
        out["type"] = "minecraft:set_custom_data"
        short = "set_custom_data"
        stats["set_nbt"] += 1
    elif short == "looting_enchant":
        out["type"] = "minecraft:enchanted_count_increase"
        short = "enchanted_count_increase"
        out.setdefault("enchantment", "minecraft:looting")
        if "count" not in out and "value" in out:
            out["count"] = out.pop("value")
        stats["looting_enchant"] += 1
    elif short == "filtered":
        if "modifier" in out and "on_pass" not in out:
            out["on_pass"] = out.pop("modifier")
            stats["filtered_modifier"] += 1
    elif short == "exploration_map":
        dest = out.get("destination")
        if had_legacy_fn and isinstance(dest, str) and not dest.startswith("#"):
            out["destination"] = f"#{dest}"
            stats["exploration_map_hash"] += 1
    elif short == "enchant_randomly":
        if had_legacy_fn and "enchantments" in out and "options" not in out:
            out["options"] = out.pop("enchantments")
            stats["enchant_randomly_options"] += 1

    if short in ("set_count", "enchanted_count_increase"):
        if "count" in out:
            out["count"] = norm_provider(out["count"], stats)
    elif short == "set_damage":
        if "damage" in out:
            out["damage"] = norm_provider(out["damage"], stats)
    elif short == "enchant_with_levels":
        if "levels" in out:
            out["levels"] = norm_provider(out["levels"], stats)
    elif short == "set_ominous_bottle_amplifier":
        if "amplifier" in out:
            out["amplifier"] = norm_provider(out["amplifier"], stats)
    elif short == "set_stew_effect":
        if isinstance(out.get("effects"), list):
            new_effects = []
            for ef in out["effects"]:
                if isinstance(ef, dict) and "duration" in ef:
                    ef2 = dict(ef)
                    ef2["duration"] = norm_provider(ef2["duration"], stats)
                    new_effects.append(ef2)
                else:
                    new_effects.append(ef)
            out["effects"] = new_effects
    elif short == "set_attributes":
        if isinstance(out.get("modifiers"), list):
            new_mods = []
            for md in out["modifiers"]:
                if isinstance(md, dict) and "amount" in md:
                    md2 = dict(md)
                    md2["amount"] = norm_provider(md2["amount"], stats)
                    new_mods.append(md2)
                else:
                    new_mods.append(md)
            out["modifiers"] = new_mods
    elif short == "set_enchantments":
        if isinstance(out.get("enchantments"), dict):
            out["enchantments"] = {
                k: norm_provider(v, stats) for k, v in out["enchantments"].items()
            }
    elif short == "limit_count":
        if "limit" in out:
            out["limit"] = norm_int_range(out["limit"], stats)

    apply_condition_field(out, stats)
    if short == "sequence":
        if isinstance(out.get("functions"), list):
            out["functions"] = [norm_function(x, stats) for x in out["functions"]]
    if "modifier" in out:
        out["modifier"] = norm_function(out["modifier"], stats)
    if "on_pass" in out:
        out["on_pass"] = norm_function(out["on_pass"], stats)
    if "on_fail" in out:
        out["on_fail"] = norm_function(out["on_fail"], stats)
    if isinstance(out.get("entries"), list):
        out["entries"] = [norm_entry(e, stats) for e in out["entries"]]
    return out


def apply_function_field(obj: dict[str, Any], stats: Counter[str]) -> None:
    if "modifier" in obj and "functions" in obj:
        obj.pop("functions")
        stats["dropped_dup_functions"] += 1
        obj["modifier"] = norm_function(obj["modifier"], stats)
    elif "functions" in obj:
        fs = obj.pop("functions")
        stats["functions_to_modifier"] += 1
        if isinstance(fs, list):
            migrated = [norm_function(x, stats) for x in fs]
            if len(migrated) == 1:
                obj["modifier"] = migrated[0]
            elif len(migrated) > 1:
                obj["modifier"] = migrated
        else:
            obj["functions"] = fs
    elif "modifier" in obj:
        obj["modifier"] = norm_function(obj["modifier"], stats)


def norm_entry(entry: Any, stats: Counter[str]) -> Any:
    if not isinstance(entry, dict):
        return entry
    out = dict(entry)
    apply_condition_field(out, stats)
    apply_function_field(out, stats)
    if isinstance(out.get("children"), list):
        out["children"] = [norm_entry(ch, stats) for ch in out["children"]]
    return out


def migrate_loot_table(obj: Any, stats: Counter[str]) -> Any:
    if not isinstance(obj, dict):
        return obj
    out = dict(obj)
    # Note: root `conditions` (legacy Forge load condition), `neoforge:conditions`,
    # and `fabric:load_conditions` are intentionally NOT touched.
    apply_function_field(out, stats)
    if isinstance(out.get("pools"), list):
        new_pools = []
        for pool in out["pools"]:
            if not isinstance(pool, dict):
                new_pools.append(pool)
                continue
            np = dict(pool)
            if "rolls" in np:
                np["rolls"] = norm_provider(np["rolls"], stats)
            if "bonus_rolls" in np:
                np["bonus_rolls"] = norm_provider(np["bonus_rolls"], stats)
            apply_condition_field(np, stats)
            apply_function_field(np, stats)
            if isinstance(np.get("entries"), list):
                np["entries"] = [norm_entry(e, stats) for e in np["entries"]]
            new_pools.append(np)
        out["pools"] = new_pools
    return out


def _is_signature_entry(name: str) -> bool:
    if not name.startswith("META-INF/") or "/" in name[len("META-INF/") :]:
        return False
    return name.upper().endswith(SIGNATURE_SUFFIXES)


def _strip_manifest_digests(raw: bytes) -> bytes:
    text = raw.decode("utf-8", errors="surrogateescape")
    lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
    main_lines: list[str] = []
    for line in lines:
        if line == "":
            break
        main_lines.append(line)
    # Preserve non-digest attributes in the main section and strip signed per-entry sections.
    kept = [
        ln
        for ln in main_lines
        if not ln.lower().startswith(
            ("sha-256-digest-manifest", "sha1-digest-manifest", "sha-512-digest-manifest")
        )
    ]
    return ("\r\n".join(kept) + "\r\n\r\n").encode("utf-8", errors="surrogateescape")


def _clone_zipinfo(src: zipfile.ZipInfo, compress_type: int) -> zipfile.ZipInfo:
    dst = zipfile.ZipInfo(filename=src.filename, date_time=src.date_time)
    dst.compress_type = compress_type
    dst.comment = src.comment
    dst.extra = src.extra
    dst.create_system = src.create_system
    dst.create_version = src.create_version
    dst.extract_version = src.extract_version
    # Clear data-descriptor bit (bit 3) since writestr supplies exact CRC/sizes upfront.
    dst.flag_bits = src.flag_bits & ~0x8
    dst.internal_attr = src.internal_attr
    dst.external_attr = src.external_attr
    return dst


def process_jar(
    jar_path: Path, apply: bool, stats: Counter[str], verbose: bool = False
) -> tuple[int, list[str]]:
    changes: dict[str, bytes] = {}
    problems: list[str] = []
    with zipfile.ZipFile(jar_path, "r") as zin:
        infos = zin.infolist()
        is_signed = any(_is_signature_entry(zi.filename) for zi in infos)
        for zi in infos:
            name = zi.filename
            if not _is_loot_table_entry(name):
                continue
            raw = zin.read(name)
            try:
                obj = json.loads(raw.decode("utf-8-sig"))
            except (UnicodeDecodeError, json.JSONDecodeError) as exc:
                problems.append(f"{jar_path.name}::{name}: JSON parse error: {exc}")
                continue
            local_stats: Counter[str] = Counter()
            migrated = migrate_loot_table(obj, local_stats)
            if migrated != obj:
                if not apply:
                    changes[name] = b""
                    stats.update(local_stats)
                    if verbose:
                        problems.append(f"{jar_path.name}::{name}: needs migration")
                else:
                    serialized = (json.dumps(migrated, indent=2, ensure_ascii=False) + "\n").encode(
                        "utf-8"
                    )
                    # Sanity check round-trip parse before writing.
                    json.loads(serialized.decode("utf-8"))
                    changes[name] = serialized
                    stats.update(local_stats)

        if not apply or not changes:
            return len(changes), problems

        tmp_path = jar_path.with_name(jar_path.name + ".swarmloot.tmp")
        try:
            with zipfile.ZipFile(tmp_path, "w", allowZip64=True) as zout:
                for zi in infos:
                    name = zi.filename
                    if is_signed and _is_signature_entry(name):
                        stats["stripped_sig_entries"] += 1
                        continue
                    if name in changes:
                        data = changes[name]
                        out_zi = _clone_zipinfo(zi, zipfile.ZIP_DEFLATED)
                        zout.writestr(out_zi, data, compress_type=zipfile.ZIP_DEFLATED)
                    else:
                        data = zin.read(name)
                        if is_signed and name.upper() == "META-INF/MANIFEST.MF":
                            data = _strip_manifest_digests(data)
                            stats["stripped_manifests"] += 1
                        keep_stored = (
                            zi.is_dir()
                            or zi.compress_type == zipfile.ZIP_STORED
                            or name.lower().endswith(".jar")
                        )
                        ctype = zipfile.ZIP_STORED if keep_stored else zipfile.ZIP_DEFLATED
                        out_zi = _clone_zipinfo(zi, ctype)
                        zout.writestr(out_zi, data, compress_type=ctype)
        except BaseException:
            if tmp_path.exists():
                tmp_path.unlink(missing_ok=True)
            raise

    try:
        os.replace(tmp_path, jar_path)
    except BaseException:
        if tmp_path.exists():
            tmp_path.unlink(missing_ok=True)
        raise

    return len(changes), problems


def collect_jars(targets: list[str], excluded_lower: set[str]) -> tuple[list[Path], list[Path]]:
    jars: list[Path] = []
    skipped: list[Path] = []
    seen: set[Path] = set()
    for raw in targets:
        p = Path(raw)
        if not p.exists():
            raise FileNotFoundError(f"Target not found: {p}")
        candidates = sorted(p.glob("*.jar")) if p.is_dir() else [p]
        for c in candidates:
            rp = c.resolve()
            if rp in seen or not c.is_file():
                continue
            seen.add(rp)
            if c.name.lower() in excluded_lower:
                skipped.append(c)
            else:
                jars.append(c)
    return jars, skipped


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Migrate legacy MC 1.21.1 loot_table JSONs to MC 26.4 schema."
    )
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument(
        "--apply",
        nargs="+",
        metavar="PATH",
        help="Apply migrations in-place to .jar file(s) or all .jar files in directory(ies).",
    )
    mode.add_argument(
        "--check",
        nargs="+",
        metavar="PATH",
        help="Check .jar file(s) or directory(ies) without modifying files (exit 1 if unmigrated).",
    )
    parser.add_argument(
        "--exclude",
        action="append",
        default=[],
        metavar="JAR[,JAR...]",
        help="Jar basename(s) to exclude (comma-separated and/or repeatable).",
    )
    parser.add_argument(
        "--verbose",
        action="store_true",
        help="Print each individual unmigrated entry during --check.",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(sys.argv[1:] if argv is None else argv)
    apply = args.apply is not None
    targets = args.apply if apply else args.check
    excluded_lower: set[str] = set()
    for item in args.exclude:
        for part in item.split(","):
            name = part.strip()
            if name:
                excluded_lower.add(name.lower())

    try:
        jars, skipped = collect_jars(targets, excluded_lower)
    except FileNotFoundError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 2

    total_files = 0
    touched_jars = 0
    all_problems: list[str] = []
    stats: Counter[str] = Counter()

    for jp in jars:
        n_changed, problems = process_jar(jp, apply=apply, stats=stats, verbose=args.verbose)
        all_problems.extend(problems)
        if n_changed > 0:
            touched_jars += 1
            total_files += n_changed
            tag = "PATCHED" if apply else "PENDING"
            print(f"[{tag}] {jp.name}: {n_changed} loot table(s)")

    for prob in all_problems:
        print(prob, file=sys.stderr)

    mode_label = "apply" if apply else "check"
    stats_summary = ", ".join(f"{k}={v}" for k, v in sorted(stats.items())) or "none"
    print(
        f"W2-Loot {mode_label}: scanned={len(jars)} excluded={len(skipped)} "
        f"{'patched' if apply else 'pending'}_jars={touched_jars} "
        f"{'patched' if apply else 'pending'}_files={total_files} "
        f"stats=({stats_summary})"
    )

    if not apply and (total_files > 0 or all_problems):
        return 1
    if apply and all_problems:
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
