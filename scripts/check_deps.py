#!/usr/bin/env python3
"""Offline dependency check: read every mod jar's neoforge.mods.toml and report mandatory dependencies that nothing in mods/ provides.
   python scripts/check_deps.py [mods_dir] [--server]   (--server: only jars present in _server/mods)"""
import io, os, sys, tomllib, zipfile
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
d = next((a for a in sys.argv[1:] if not a.startswith("--")), os.path.join(ROOT, "_server", "mods" if "--server" in sys.argv else "..\\mods"))
d = os.path.normpath(os.path.join(ROOT, d)) if not os.path.isabs(d) else d
provided, needs = {"neoforge", "minecraft", "forge", "java"}, []
def scan(z, label):
    for name in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
        if name in z.namelist():
            t = tomllib.loads(z.read(name).decode("utf-8", "replace"))
            mods = t.get("mods", [])
            if isinstance(mods, dict): mods = [mods]
            for m in mods:
                if isinstance(m, dict) and m.get("modId"): provided.add(m["modId"])

            # NeoForge metadata appears as [[dependencies]], [dependencies.modid],
            # or [[dependencies.modid]]. Normalize all three TOML shapes.
            raw_deps = t.get("dependencies") or []
            if isinstance(raw_deps, dict):
                deps = []
                for entries in raw_deps.values():
                    if isinstance(entries, dict):
                        if "modId" in entries:
                            deps.append(entries)
                        else:
                            deps.extend(value for value in entries.values()
                                        if isinstance(value, dict) and "modId" in value)
                    elif isinstance(entries, list):
                        deps.extend(value for value in entries if isinstance(value, dict))
            elif isinstance(raw_deps, list):
                deps = [value for value in raw_deps if isinstance(value, dict)]
            else:
                deps = []

            requested_side = "SERVER" if "--server" in sys.argv else "CLIENT"
            for dep in deps:
                owner = dep.get("modId", "?")
                kind = str(dep.get("type", "required" if dep.get("mandatory", True) else "optional")).lower()
                side = str(dep.get("side", "BOTH")).upper()
                if kind == "required" and side in ("BOTH", requested_side):
                    needs.append((owner, dep["modId"], dep.get("versionRange", ""), label))
            break
    for n in z.namelist():
        if n.startswith("META-INF/jarjar/") and n.endswith(".jar"):
            scan(zipfile.ZipFile(io.BytesIO(z.read(n))), label + "!" + n.rsplit("/", 1)[1])
for f in sorted(os.listdir(d)):
    if f.endswith(".jar"):
        try: scan(zipfile.ZipFile(os.path.join(d, f)), f)
        except Exception as e: print("cannot read", f, e)
missing = {}
for mid, dep, rng, src in needs:
    if dep not in provided: missing.setdefault(dep, []).append(f"{mid}{rng}")
print(f"{len(provided)} mod ids provided; missing mandatory deps: {len(missing)}")
for k, v in sorted(missing.items()): print(f"  {k:28s} needed by {', '.join(sorted(set(v)))}")
