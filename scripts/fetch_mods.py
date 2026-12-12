#!/usr/bin/env python3
"""Resolve + download OalgoCraft mods.

  python scripts/fetch_mods.py resolve      # resolve modlist.json -> scripts/modlist.lock.json (no downloads)
  python scripts/fetch_mods.py download     # download every jar in the lock (sha verified) into _build/cache and mods/
Only hosts used: api.modrinth.com / cdn.modrinth.com (Modrinth) and maven.ftb.dev (FTB's official maven).
"""
import hashlib, json, os, sys, urllib.parse, urllib.request, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
UA = {"User-Agent": "oalgocraft-modpack-builder/0.1"}
LIST = os.path.join(ROOT, "scripts", "modlist.json")
LOCK = os.path.join(ROOT, "scripts", "modlist.lock.json")
CACHE = os.path.join(ROOT, "_build", "cache")

def http_json(url):
    for attempt in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                return json.load(r)
        except urllib.error.HTTPError as e:
            if e.code == 404: return None
            if attempt == 2: raise
        except Exception:
            if attempt == 2: raise

def versions_for(slug, cfg):
    q = urllib.parse.urlencode({"game_versions": json.dumps([cfg["mc"]]), "loaders": json.dumps([cfg["loader"]])})
    return http_json(f"https://api.modrinth.com/v2/project/{slug}/version?{q}")

def pick(vs):
    order = {"release": 0, "beta": 1, "alpha": 2}
    vs = sorted(vs, key=lambda v: (order.get(v["version_type"], 3), -int(v["date_published"].replace("-", "").replace(":", "").replace("T", "").split(".")[0].replace("Z", "") or 0)))
    return vs[0]

def resolve():
    cfg = json.load(open(LIST, encoding="utf-8"))
    out, errors, queue, seen = {}, [], [(m["slug"], m.get("role", ""), True) for m in cfg["mods"]], set()
    while queue:
        key, role, explicit = queue.pop(0)
        if key in seen: continue
        seen.add(key)
        proj = http_json(f"https://api.modrinth.com/v2/project/{key}")
        if not proj:
            errors.append((key, "project not found", role)); continue
        vs = versions_for(proj["id"], cfg)
        if not vs:
            errors.append((proj["slug"], "no 1.21.1 neoforge version", role)); continue
        v = pick(vs)
        f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
        out[proj["slug"]] = {
            "slug": proj["slug"], "title": proj["title"], "role": role or "dependency",
            "explicit": explicit, "version": v["version_number"], "channel": v["version_type"],
            "client_side": proj["client_side"], "server_side": proj["server_side"],
            "license": (proj.get("license") or {}).get("id"),
            "filename": f["filename"], "url": f["url"], "sha512": f["hashes"]["sha512"], "size": f["size"],
        }
        for d in v["dependencies"]:
            if d["dependency_type"] == "required" and d.get("project_id") and d["project_id"] not in seen:
                queue.append((d["project_id"], "dependency of " + proj["slug"], False))
        # dependency ids are project ids; map seen by slug after fetching
        seen.add(proj["id"])
    for m in cfg["maven"]:
        fn = m["url"].rsplit("/", 1)[1]
        sha1 = urllib.request.urlopen(urllib.request.Request(m["url"] + ".sha1", headers=UA), timeout=60).read().decode().strip().split()[0]
        out[m["id"]] = {"slug": m["id"], "title": m["id"], "role": m["role"], "explicit": True, "version": fn, "channel": "release",
                        "client_side": "required", "server_side": "required", "license": "see FTB maven", "filename": fn,
                        "url": m["url"], "sha1": sha1, "size": 0}
    json.dump({"mc": cfg["mc"], "loader": cfg["loader"], "neoforge": cfg["neoforge"], "mods": sorted(out.values(), key=lambda x: x["slug"])},
              open(LOCK, "w", encoding="utf-8"), indent=1)
    print(f"resolved {len(out)} mods ({sum(1 for m in out.values() if m['explicit'])} explicit)")
    for e in errors: print("  UNRESOLVED:", *e)
    nonrel = [m["slug"] for m in out.values() if m["channel"] != "release"]
    if nonrel: print("  non-release builds:", ", ".join(nonrel))

def download():
    lock = json.load(open(LOCK, encoding="utf-8"))
    os.makedirs(CACHE, exist_ok=True); os.makedirs(os.path.join(ROOT, "mods"), exist_ok=True)
    for m in lock["mods"]:
        dst = os.path.join(CACHE, m["filename"])
        def ok(p):
            if not os.path.exists(p): return False
            h = hashlib.sha512() if "sha512" in m else hashlib.sha1()
            with open(p, "rb") as fh:
                for b in iter(lambda: fh.read(1 << 20), b""): h.update(b)
            return h.hexdigest() == m.get("sha512", m.get("sha1"))
        if not ok(dst):
            print("downloading", m["filename"])
            req = urllib.request.Request(m["url"], headers=UA)
            with urllib.request.urlopen(req, timeout=300) as r, open(dst, "wb") as w: shutil.copyfileobj(r, w)
            if not ok(dst): raise SystemExit("HASH MISMATCH " + m["filename"])
        tgt = os.path.join(ROOT, "mods", m["filename"])
        if not os.path.exists(tgt): os.link(dst, tgt)   # hard link: no second copy on disk
    print("done")

if __name__ == "__main__":
    {"resolve": resolve, "download": download}[sys.argv[1]]()
