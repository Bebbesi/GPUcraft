#!/usr/bin/env python3
"""Reproducible MC 26.4 live runtime performance config tuner (#220).

Deterministic, idempotent, stdlib-only, Python 3.12-compatible --apply / --check
script targeting ONLY a live 26.4 runtime config directory (defaults to
%LOCALAPPDATA%/OalgoCraft/_client/game/config). Do NOT run against the git root
1.21.1 config/ directory (owned by the pack-config block).

Adjustments applied (only when a config file exists):
  1. DistantHorizons.toml (comments, indentation, and line endings preserved;
     validated with stdlib tomllib):
     - [common.multiThreading] numberOfThreads: cap to <= 4 (was 16).
     - [common.multiThreading] threadRunTimeRatio: cap to <= "0.5" (was "1.0").
     - [client.advanced.graphics.quality] lodChunkRenderDistanceRadius: cap to <= 128
       (was 256).
     - Note: DH 3.4.1 has no `enableDistantGeneration` key (replaced by
       `generatorPlan` under [common.worldGenerator]), and the only
       `enableRendering = false` line in the default TOML lives under
       [client.advanced.debugging.debugWireframe], not main LOD rendering.
       `generatorPlan` is therefore left intact; players with more CPU/VRAM can
       raise the 3 capped values back up at any time.
  2. entityculling.json:
     - Ensure "mts:builder_existing", "mts:builder_rendering", and "mts:builder_seat"
       are present in `entityWhitelist` (prevents Immersive Vehicles render-culling).
  3. servercore/config.yml (comments and formatting preserved):
     - Set top-level `breeding-cap` -> `enabled: true` (safe defaults: 32/64).
     - Set top-level `activation-range` -> `enabled: true` (safe defaults: 16/48/16,
       tick-new-entities: true, villager-tick-panic: true).
  4. immersive_optimization.json:
     - Ensure `"mts": false` is present inside `entities` (matching `"create": false`
       so Immersive Vehicles are not tick-throttled).
  5. nourished/locks.json:
     - Remove duplicate legacy `nourished/locks.json` ONLY when
       `nourished/gameplay/locks.json` also exists and both parse to identical JSON.

Usage:
  python port/tools/apply_26_4_perf_configs.py --check [--config-dir <path>]
  python port/tools/apply_26_4_perf_configs.py --apply [--config-dir <path>]
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import tempfile
import tomllib
from pathlib import Path
from typing import Any

DH_MAX_THREADS = 4
DH_MAX_RUNTIME_RATIO = 0.5
DH_MAX_LOD_RADIUS = 128

EC_REQUIRED_ENTITIES = (
    "mts:builder_existing",
    "mts:builder_rendering",
    "mts:builder_seat",
)

TOML_SECTION_RE = re.compile(r"^\s*\[([^\]]+)\]\s*(?:#.*)?$")
TOML_KV_RE = re.compile(r"^(\s*)([A-Za-z0-9_.-]+)(\s*=\s*)([^\r\n#]+?)(\s*(?:#.*)?)$")

YAML_TOP_SECTION_RE = re.compile(r"^([A-Za-z0-9_-]+):\s*(?:#.*)?$")
YAML_ENABLED_RE = re.compile(r"^(\s{2}enabled:\s*)(true|false)(\s*(?:#.*)?)$", re.IGNORECASE)


def default_config_dir() -> Path:
    env = os.environ.get("OALGO_CONFIG_DIR")
    if env:
        return Path(env)
    local_app = os.environ.get("LOCALAPPDATA")
    base = Path(local_app) if local_app else (Path.home() / "AppData" / "Local")
    return base / "OalgoCraft" / "_client" / "game" / "config"


def _atomic_write(path: Path, data: bytes) -> None:
    fd, tmp_name = tempfile.mkstemp(
        prefix=path.name + ".",
        suffix=".tmp",
        dir=str(path.parent),
    )
    tmp_path = Path(tmp_name)
    try:
        with os.fdopen(fd, "wb") as f:
            f.write(data)
        os.replace(tmp_path, path)
    finally:
        tmp_path.unlink(missing_ok=True)


def _dump_json(obj: Any, eol: str = "\n") -> bytes:
    text = json.dumps(obj, indent=2, ensure_ascii=False) + "\n"
    if eol == "\r\n":
        text = text.replace("\n", "\r\n")
    return text.encode("utf-8")


def _detect_eol(raw: bytes) -> str:
    return "\r\n" if b"\r\n" in raw else "\n"


def _process_dh(path: Path, apply: bool) -> list[str]:
    if not path.is_file():
        return []
    raw = path.read_bytes()
    eol = _detect_eol(raw)
    text = raw.decode("utf-8-sig")
    # Validate input parses cleanly
    tomllib.loads(text)

    lines = text.splitlines()
    new_lines: list[str] = []
    section = ""
    findings: list[str] = []
    seen_keys: set[tuple[str, str]] = set()

    for line in lines:
        sm = TOML_SECTION_RE.match(line)
        if sm:
            section = sm.group(1).strip()
            new_lines.append(line)
            continue
        km = TOML_KV_RE.match(line)
        if km:
            indent, key, eq, val_str, tail = km.groups()
            if section == "common.multiThreading" and key == "numberOfThreads":
                seen_keys.add((section, key))
                try:
                    cur = int(val_str.strip())
                except ValueError:
                    findings.append(f"DistantHorizons.toml: non-int numberOfThreads={val_str!r}")
                    new_lines.append(line)
                    continue
                if cur > DH_MAX_THREADS:
                    findings.append(f"DistantHorizons.toml: numberOfThreads {cur} -> {DH_MAX_THREADS}")
                    new_lines.append(f"{indent}{key}{eq}{DH_MAX_THREADS}{tail}")
                    continue
            elif section == "common.multiThreading" and key == "threadRunTimeRatio":
                seen_keys.add((section, key))
                stripped = val_str.strip()
                quoted = (stripped.startswith('"') and stripped.endswith('"')) or (
                    stripped.startswith("'") and stripped.endswith("'")
                )
                inner = stripped[1:-1] if quoted else stripped
                try:
                    cur_f = float(inner)
                except ValueError:
                    findings.append(f"DistantHorizons.toml: non-float threadRunTimeRatio={val_str!r}")
                    new_lines.append(line)
                    continue
                if cur_f > DH_MAX_RUNTIME_RATIO + 1e-9:
                    repl = f'"{DH_MAX_RUNTIME_RATIO}"' if quoted else f"{DH_MAX_RUNTIME_RATIO}"
                    findings.append(f"DistantHorizons.toml: threadRunTimeRatio {stripped} -> {repl}")
                    new_lines.append(f"{indent}{key}{eq}{repl}{tail}")
                    continue
            elif section == "client.advanced.graphics.quality" and key == "lodChunkRenderDistanceRadius":
                seen_keys.add((section, key))
                try:
                    cur = int(val_str.strip())
                except ValueError:
                    findings.append(f"DistantHorizons.toml: non-int lodChunkRenderDistanceRadius={val_str!r}")
                    new_lines.append(line)
                    continue
                if cur > DH_MAX_LOD_RADIUS:
                    findings.append(f"DistantHorizons.toml: lodChunkRenderDistanceRadius {cur} -> {DH_MAX_LOD_RADIUS}")
                    new_lines.append(f"{indent}{key}{eq}{DH_MAX_LOD_RADIUS}{tail}")
                    continue
        new_lines.append(line)

    if apply and findings:
        out_text = eol.join(new_lines) + (eol if text.endswith(("\n", "\r\n")) else "")
        tomllib.loads(out_text)  # Verify valid TOML before replacing
        _atomic_write(path, out_text.encode("utf-8"))
    return findings


def _process_entityculling(path: Path, apply: bool) -> list[str]:
    if not path.is_file():
        return []
    raw = path.read_bytes()
    eol = _detect_eol(raw)
    data = json.loads(raw.decode("utf-8-sig"))
    wl = data.get("entityWhitelist")
    if not isinstance(wl, list):
        return ["entityculling.json: entityWhitelist is not a list"]
    missing = [e for e in EC_REQUIRED_ENTITIES if e not in wl]
    if not missing:
        return []
    if apply:
        wl.extend(missing)
        _atomic_write(path, _dump_json(data, eol))
    return [f"entityculling.json: add {missing} to entityWhitelist"]


def _process_servercore(path: Path, apply: bool) -> list[str]:
    if not path.is_file():
        return []
    raw = path.read_bytes()
    eol = _detect_eol(raw)
    text = raw.decode("utf-8-sig")
    lines = text.splitlines()
    new_lines: list[str] = []
    section = ""
    findings: list[str] = []
    target_sections = {"breeding-cap", "activation-range"}
    seen: set[str] = set()

    for line in lines:
        tm = YAML_TOP_SECTION_RE.match(line)
        if tm:
            section = tm.group(1)
            new_lines.append(line)
            continue
        if section in target_sections and section not in seen:
            em = YAML_ENABLED_RE.match(line)
            if em:
                seen.add(section)
                prefix, val, tail = em.groups()
                if val.lower() != "true":
                    findings.append(f"servercore/config.yml: {section}.enabled {val} -> true")
                    new_lines.append(f"{prefix}true{tail}")
                    continue
        new_lines.append(line)

    if apply and findings:
        out_text = eol.join(new_lines) + (eol if text.endswith(("\n", "\r\n")) else "")
        _atomic_write(path, out_text.encode("utf-8"))
    return findings


def _process_immersive_opt(path: Path, apply: bool) -> list[str]:
    if not path.is_file():
        return []
    raw = path.read_bytes()
    eol = _detect_eol(raw)
    data = json.loads(raw.decode("utf-8-sig"))
    ents = data.get("entities")
    if not isinstance(ents, dict):
        return ["immersive_optimization.json: entities is not an object"]
    if ents.get("mts") is False:
        return []
    old = ents.get("mts", "<absent>")
    if apply:
        ents["mts"] = False
        _atomic_write(path, _dump_json(data, eol))
    return [f"immersive_optimization.json: entities['mts'] {old!r} -> False"]


def _process_nourished_locks(cfg_dir: Path, apply: bool) -> list[str]:
    legacy = cfg_dir / "nourished" / "locks.json"
    modern = cfg_dir / "nourished" / "gameplay" / "locks.json"
    if not (legacy.is_file() and modern.is_file()):
        return []
    try:
        a = json.loads(legacy.read_bytes().decode("utf-8-sig"))
        b = json.loads(modern.read_bytes().decode("utf-8-sig"))
    except Exception:
        return []
    if a != b:
        return []
    if apply:
        legacy.unlink()
    return ["nourished/locks.json: remove identical legacy duplicate (gameplay/locks.json kept)"]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Apply/check reproducible MC 26.4 performance configs.")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--apply", action="store_true", help="Apply config updates idempotently.")
    mode.add_argument("--check", action="store_true", help="Check configs without modifying files.")
    parser.add_argument(
        "--config-dir",
        default=None,
        help="Runtime config directory (default: %%LOCALAPPDATA%%/OalgoCraft/_client/game/config).",
    )
    args = parser.parse_args(argv)

    cfg_dir = Path(args.config_dir) if args.config_dir else default_config_dir()
    if not cfg_dir.is_dir():
        print(f"Config directory not found: {cfg_dir}", file=sys.stderr)
        return 1

    apply = bool(args.apply)
    changes: list[str] = []
    changes.extend(_process_dh(cfg_dir / "DistantHorizons.toml", apply))
    changes.extend(_process_entityculling(cfg_dir / "entityculling.json", apply))
    changes.extend(_process_servercore(cfg_dir / "servercore" / "config.yml", apply))
    changes.extend(_process_immersive_opt(cfg_dir / "immersive_optimization.json", apply))
    changes.extend(_process_nourished_locks(cfg_dir, apply))

    if apply:
        if changes:
            for c in changes:
                print(f"[APPLY] {c}")
        else:
            print(f"[OK]    {cfg_dir}: already tuned (0 changes)")
        return 0

    if changes:
        print(f"[FAIL]  {cfg_dir}: {len(changes)} change(s) pending:")
        for c in changes:
            print(f"  - {c}")
        return 1
    print(f"[OK]    {cfg_dir}: 0 problem(s).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
