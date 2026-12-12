#!/usr/bin/env python3
"""Remove mods from modlist.json (with reason), re-resolve and prune jars no longer in the lock.  usage: drop_mods.py "reason" slug [slug...]"""
import json, os, subprocess, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
reason, slugs = sys.argv[1], set(sys.argv[2:])
p = os.path.join(ROOT, "scripts", "modlist.json"); c = json.load(open(p, encoding="utf-8"))
c["mods"] = [m for m in c["mods"] if m["slug"] not in slugs]
c.setdefault("excluded", []).extend({"slug": s, "reason": reason} for s in slugs)
json.dump(c, open(p, "w", encoding="utf-8"), indent=1)
subprocess.run([sys.executable, os.path.join(ROOT, "scripts", "fetch_mods.py"), "resolve"], check=True)
lock = {m["filename"] for m in json.load(open(os.path.join(ROOT, "scripts", "modlist.lock.json"), encoding="utf-8"))["mods"]}
for d in ("mods", os.path.join("_server", "mods")):
    for f in os.listdir(os.path.join(ROOT, d)):
        if f.endswith(".jar") and f not in lock and not f.startswith("oalgocraft"):
            os.remove(os.path.join(ROOT, d, f)); print("removed", d, f)
