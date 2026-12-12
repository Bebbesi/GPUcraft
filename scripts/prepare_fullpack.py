#!/usr/bin/env python3
"""Prepare modsrc/oalgocraft-client/run-full/ for the `fullpack` dev-client run (full-pack client smoke test).

Hard-links every client-capable jar from mods/ (the branding mod itself is loaded from source by the dev run,
so its jar is skipped) and junctions config/, defaultconfigs/, kubejs/ to the pack root.
"""
import json, os, subprocess
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
R = os.path.join(ROOT, "modsrc", "oalgocraft-client", "run-full")
lock = json.load(open(os.path.join(ROOT, "scripts", "modlist.lock.json"), encoding="utf-8"))
locked = {m["filename"] for m in lock["mods"]}
want = {m["filename"] for m in lock["mods"]}  # same as the client zip: every jar (Modrinth side flags are unreliable for libraries)
extra = [f for f in os.listdir(os.path.join(ROOT, "mods"))
         if f.endswith(".jar") and f not in locked and not f.startswith("oalgocraft-client")]
# Dev-launcher only: ModDevGradle forces GameTests on and Create Central Kitchen ships a GameTest class that references
# the absent Hearth & Harvest mod (NoClassDefFoundError). Production clients never load GameTests, so the jar stays in the pack.
DEV_SKIP = ("create-central-kitchen",)
want = {f for f in want if not f.startswith(DEV_SKIP)}
os.makedirs(os.path.join(R, "mods"), exist_ok=True)
for f in os.listdir(os.path.join(R, "mods")):
    if f not in want and f not in extra: os.remove(os.path.join(R, "mods", f))
for f in list(want) + extra:
    d = os.path.join(R, "mods", f)
    if f in extra and os.path.exists(d): os.remove(d)
    if not os.path.exists(d): os.link(os.path.join(ROOT, "mods", f), d)
for name in ("config", "defaultconfigs", "kubejs"):
    src, dst = os.path.join(ROOT, name), os.path.join(R, name)
    os.makedirs(src, exist_ok=True)
    if not os.path.exists(dst):
        subprocess.run(["cmd", "/c", "mklink", "/J", dst, src], check=True, stdout=subprocess.DEVNULL)
opts = os.path.join(R, "options.txt")
if not os.path.exists(opts):
    open(opts, "w").write("renderDistance:6\nsimulationDistance:6\nsoundCategory_master:1.0\nonboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\n")
print("client prepared:", len(want) + len(extra), "jars ->", R)
