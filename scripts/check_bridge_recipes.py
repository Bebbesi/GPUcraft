#!/usr/bin/env python3
"""Validate the cross-mod bridge recipes in kubejs/data/oalgocraft/recipe/bridge/.

  python scripts/check_bridge_recipes.py [--dir kubejs/data/oalgocraft/recipe/bridge]

Checks, per recipe JSON:
  * the file parses and has the fields its recipe type needs (mekanism:rotary, create:mixing, plus the
    common Mekanism item machines and vanilla cooking, in case bridges of those kinds are added later);
  * every neoforge:mod_loaded modid is the modId of a jar in mods/;
  * every item id is in _build/registry/items.txt (the /oalgocraft dump);
  * every fluid id is registered. There is no fluid registry dump, so fluids are looked up in the jars:
    an id counts as registered when a jar lists it in a data/*/tags/fluid/ tag, or has a
    "fluid.<ns>.<path>" / "fluid_type.<ns>.<path>" lang key. The matching "<id>_bucket" item in
    items.txt is shown as extra evidence;
  * every chemical id has a "chemical.<ns>.<path>" lang key in a jar (Mekanism and addons name every
    registered chemical that way; there is no chemical registry dump either);
  * Age order: the recipe output must not be from a later Age than the machine that runs it or the
    latest-Age input (fluids and chemicals use their bucket item's Age, else their namespace Age).

Exit code 1 if anything fails.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REG = ROOT / "_build" / "registry"
MODS = ROOT / "mods"
AGES = ROOT / "config" / "oalgocraft" / "ages.json"

# Block that runs each recipe type, for the Age check.
MACHINE = {
    "mekanism:rotary": "mekanism:rotary_condensentrator",
    "mekanism:enriching": "mekanism:enrichment_chamber",
    "mekanism:crushing": "mekanism:crusher",
    "mekanism:combining": "mekanism:combiner",
    "create:mixing": "create:mechanical_mixer",
    "create:crushing": "create:crushing_wheel",
    "minecraft:smelting": "minecraft:furnace",
    "minecraft:blasting": "minecraft:blast_furnace",
}


def load_rows(name: str) -> list[dict]:
    lines = (REG / name).read_text(encoding="utf-8").splitlines()
    head = lines[0].split("\t")
    return [dict(zip(head, l.split("\t"))) for l in lines[1:] if l]


def scan_jars(namespaces: set[str]):
    """Return (mod ids, fluid ids, chemical ids, fluid tags) found in mods/*.jar."""
    modids, fluids, chemicals, fluid_tags = set(), {}, {}, {}
    lang_re = re.compile(r"assets/([a-z0-9_.-]+)/lang/en_us\.json$")
    tag_re = re.compile(r"data/([a-z0-9_.-]+)/tags/fluids?/(.+)\.json$")
    for jar in sorted(MODS.glob("*.jar")):
        try:
            z = zipfile.ZipFile(jar)
        except (zipfile.BadZipFile, OSError):
            continue
        with z:
            names = z.namelist()
            if "META-INF/neoforge.mods.toml" in names:
                toml = z.read("META-INF/neoforge.mods.toml").decode("utf-8", "replace")
                modids.update(re.findall(r'^\s*modId\s*=\s*"([^"]+)"', toml, re.M))
            for n in names:
                m = tag_re.match(n)
                if m:
                    try:
                        values = json.loads(z.read(n)).get("values", [])
                    except (ValueError, UnicodeDecodeError):
                        continue
                    tag = f"{m.group(1)}:{m.group(2)}"
                    for v in values:
                        v = v if isinstance(v, str) else v.get("id", "")
                        if v.startswith("#"):
                            continue
                        fluid_tags.setdefault(tag, set()).add(v)
                        fluids.setdefault(v, f"fluid tag #{tag} in {jar.name}")
                    continue
                m = lang_re.match(n)
                if m and m.group(1) in namespaces:
                    try:
                        lang = json.loads(z.read(n).decode("utf-8", "replace"))
                    except ValueError:
                        continue
                    for key in lang:
                        parts = key.split(".")
                        if len(parts) == 3 and parts[0] in ("fluid", "fluid_type"):
                            fluids.setdefault(f"{parts[1]}:{parts[2]}", f"lang {key} in {jar.name}")
                        elif len(parts) == 3 and parts[0] == "chemical":
                            chemicals.setdefault(f"{parts[1]}:{parts[2]}", f"lang {key} in {jar.name}")
    return modids, fluids, chemicals, fluid_tags


def refs(recipe: dict, errors: list[str]):
    """Yield (kind, id, role) for one recipe; kind is item/fluid/chemical/item_tag/fluid_tag."""
    t = recipe.get("type")

    def need(*keys):
        for k in keys:
            if k not in recipe:
                errors.append(f"{t}: missing field '{k}'")

    if t == "mekanism:rotary":
        f2c = "fluid_input" in recipe or "chemical_output" in recipe
        c2f = "chemical_input" in recipe or "fluid_output" in recipe
        if not (f2c or c2f):
            errors.append("mekanism:rotary: no conversion in either direction")
        if f2c:
            need("fluid_input", "chemical_output")
            fi = recipe.get("fluid_input", {})
            yield ("fluid_tag", fi["tag"], "in") if "tag" in fi else ("fluid", fi.get("fluid"), "in")
            yield "chemical", recipe.get("chemical_output", {}).get("id"), "out"
        if c2f:
            need("chemical_input", "fluid_output")
            ci = recipe.get("chemical_input", {})
            yield "chemical", ci.get("chemical") or ci.get("tag"), "in"
            yield "fluid", recipe.get("fluid_output", {}).get("id"), "out"
    elif t in ("create:mixing", "create:crushing", "create:compacting"):
        need("ingredients", "results")
        for ing in recipe.get("ingredients", []):
            if ing.get("type") == "neoforge:single":
                yield "fluid", ing.get("fluid"), "in"
            elif ing.get("type") == "neoforge:tag":
                yield "fluid_tag", ing.get("tag"), "in"
            elif "item" in ing:
                yield "item", ing["item"], "in"
            elif "tag" in ing:
                yield "item_tag", ing["tag"], "in"
            else:
                errors.append(f"{t}: unrecognised ingredient {ing}")
        for res in recipe.get("results", []):
            # Create 6: fluid results carry "amount", item results "count" (or nothing).
            yield ("fluid" if "amount" in res else "item"), res.get("id"), "out"
    elif t in ("mekanism:enriching", "mekanism:crushing"):
        need("input", "output")
        i = recipe.get("input", {})
        yield ("item_tag", i["tag"], "in") if "tag" in i else ("item", i.get("item"), "in")
        yield "item", recipe.get("output", {}).get("id"), "out"
    elif t in ("minecraft:smelting", "minecraft:blasting"):
        need("ingredient", "result")
        i = recipe.get("ingredient", {})
        yield ("item_tag", i["tag"], "in") if "tag" in i else ("item", i.get("item"), "in")
        yield "item", recipe.get("result", {}).get("id"), "out"
    else:
        errors.append(f"recipe type {t!r} is not known to this checker; add it")


def show(path: Path) -> str:
    try:
        return path.relative_to(ROOT).as_posix()
    except ValueError:
        return str(path)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dir", default=str(ROOT / "kubejs" / "data" / "oalgocraft" / "recipe" / "bridge"))
    a = ap.parse_args()
    files = sorted(Path(a.dir).rglob("*.json"))
    if not files:
        print(f"no recipe JSON under {a.dir}")
        return 1

    items = {l.strip() for l in (REG / "items.txt").read_text(encoding="utf-8").splitlines() if ":" in l}
    item_age = {r["item"]: int(r["age"]) for r in load_rows("item_ages.tsv")}
    item_tags = {}
    for r in load_rows("item_tags.tsv"):
        for tag in filter(None, r.get("tags", "").split(",")):
            item_tags.setdefault(tag, set()).add(r["item"])
    cfg = json.loads(AGES.read_text(encoding="utf-8"))
    ns_age, fallback = cfg.get("namespaces", {}), cfg.get("fallback_age", 16)

    parsed, failures = {}, 0
    for f in files:
        try:
            parsed[f] = json.loads(f.read_text(encoding="utf-8"))
        except ValueError as e:
            print(f"FAIL {show(f)}: JSON parse error: {e}")
            failures += 1
    namespaces = set()
    for r in parsed.values():
        for v in re.findall(r'"([a-z0-9_.-]+):[a-z0-9_/.-]+"', json.dumps(r)):
            namespaces.add(v)
    modids, fluids, chemicals, fluid_tags = scan_jars(namespaces)
    print(f"scanned {len(list(MODS.glob('*.jar')))} jars: {len(modids)} mod ids, {len(fluids)} fluid ids, "
          f"{len(chemicals)} chemical ids (fluids/chemicals: jar tags + lang keys; no registry dump exists)")

    def age_of(kind, rid):
        if kind in ("item",):
            return item_age.get(rid, fallback)
        if kind == "fluid" and f"{rid}_bucket" in item_age:
            return item_age[f"{rid}_bucket"]
        if kind in ("item_tag", "fluid_tag"):
            members = item_tags.get(rid) if kind == "item_tag" else {f"{m}_bucket" for m in fluid_tags.get(rid, ())}
            ages = [item_age[m] for m in (members or ()) if m in item_age]
            return min(ages) if ages else fallback
        return ns_age.get(rid.split(":")[0], fallback)

    for f, r in parsed.items():
        errors, notes = [], []
        for c in r.get("neoforge:conditions", []):
            if c.get("type") == "neoforge:mod_loaded" and c.get("modid") not in modids:
                errors.append(f"mod_loaded modid {c.get('modid')!r} is not a modId of any jar in mods/")
        if not any(c.get("type") == "neoforge:mod_loaded" for c in r.get("neoforge:conditions", [])):
            errors.append("no neoforge:mod_loaded condition")
        in_ages, out_ages = [], []
        for kind, rid, role in list(refs(r, errors)):
            if not rid:
                errors.append(f"empty {kind} id ({role})")
                continue
            if kind == "item" and rid not in items:
                errors.append(f"item {rid} not in items.txt")
            elif kind == "fluid":
                if rid not in fluids:
                    errors.append(f"fluid {rid} not found in any jar fluid tag or lang key")
                else:
                    bucket = f"{rid}_bucket"
                    notes.append(f"fluid {rid}: {fluids[rid]}" + (f"; bucket {bucket} in items.txt" if bucket in items else ""))
            elif kind == "chemical" and rid not in chemicals:
                errors.append(f"chemical {rid} has no chemical.* lang key in any jar")
            elif kind == "item_tag" and rid not in item_tags:
                errors.append(f"item tag #{rid} has no members in item_tags.tsv")
            elif kind == "fluid_tag" and rid not in fluid_tags:
                errors.append(f"fluid tag #{rid} not defined by any jar")
            (in_ages if role == "in" else out_ages).append((age_of(kind, rid), f"{kind} {rid}"))
        machine = MACHINE.get(r.get("type"))
        m_age = item_age.get(machine, fallback) if machine else fallback
        gate = max([m_age] + [x[0] for x in in_ages])
        worst = max(out_ages) if out_ages else (0, "-")
        if worst[0] > gate:
            errors.append(f"Age skip: output {worst[1]} is Age {worst[0]} but machine {machine} is Age {m_age} "
                          f"and inputs top out at Age {max([0] + [x[0] for x in in_ages])}")
        rel = show(f)
        status = "FAIL" if errors else "ok  "
        print(f"{status} {rel}\n       {', '.join(x[1] for x in in_ages)} -> {', '.join(x[1] for x in out_ages)}"
              f" | machine {machine} (Age {m_age}); gate Age {gate}, output Age {worst[0]}")
        for n in notes:
            print(f"       {n}")
        for e in errors:
            print(f"       ERROR {e}")
        failures += bool(errors)
    # KubeJS refuses to start (fatal "Invalid file name") on any upper-case character under kubejs/data or assets
    for top in ("data", "assets"):
        for d, _dirs, names in os.walk(os.path.join(ROOT, "kubejs", top)):
            for n in names:
                rel = os.path.relpath(os.path.join(d, n), ROOT).replace(os.sep, "/")
                if rel != rel.lower():
                    print(f"FAIL {rel}: upper-case file name, KubeJS will not start")
                    failures += 1
    print(f"\n{len(files)} files, {failures} failing")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
