#!/usr/bin/env python3
"""Remove mods from modlist.json and the lock (with reason) and prune their jars.  usage: drop_mods.py "reason" slug [slug...]

Only the named entries leave the lock: every other mod keeps its tested version. (This used to run
`fetch_mods.py resolve`, which re-picks the newest version of every mod in the pack.) Dependencies that only the
dropped mods needed stay locked; drop them by name too if they should go.
"""
import json, os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
reason, slugs = sys.argv[1], set(sys.argv[2:])
p = os.path.join(ROOT, "scripts", "modlist.json"); c = json.load(open(p, encoding="utf-8"))
c["mods"] = [m for m in c["mods"] if m["slug"] not in slugs]
c.setdefault("excluded", []).extend({"slug": s, "reason": reason} for s in slugs)
json.dump(c, open(p, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
lp = os.path.join(ROOT, "scripts", "modlist.lock.json"); lock = json.load(open(lp, encoding="utf-8"))
gone = [m for m in lock["mods"] if m["slug"] in slugs]
lock["mods"] = [m for m in lock["mods"] if m["slug"] not in slugs]
json.dump(lock, open(lp, "w", encoding="utf-8"), indent=1)
for m in gone:
    print("unlocked", m["slug"], m["version"])
for s in sorted(slugs - {m["slug"] for m in gone}):
    print("not in the lock:", s)
keep = {m["filename"] for m in lock["mods"]}
for d in ("mods", os.path.join("_server", "mods")):
    full = os.path.join(ROOT, d)
    if not os.path.isdir(full):
        continue
    for f in os.listdir(full):
        if f.endswith(".jar") and f in {m["filename"] for m in gone} and f not in keep:
            os.remove(os.path.join(full, f)); print("removed", d, f)
