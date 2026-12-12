#!/usr/bin/env python3
"""Prepare _server/ (a throwaway dedicated test server) from the pack: hard-links server-side jars, junctions config dirs."""
import json, os, subprocess, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
S = os.path.join(ROOT, "_server")
lock = json.load(open(os.path.join(ROOT, "scripts", "modlist.lock.json"), encoding="utf-8"))
os.makedirs(os.path.join(S, "mods"), exist_ok=True)
want = {m["filename"] for m in lock["mods"] if m["server_side"] != "unsupported"}
extra = [f for f in os.listdir(os.path.join(ROOT, "mods")) if f.endswith(".jar") and f not in {m["filename"] for m in lock["mods"]} and not f.startswith("oalgocraft-client")]  # client-only branding mod never goes on the server
for f in os.listdir(os.path.join(S, "mods")):
    if f not in want and f not in extra: os.remove(os.path.join(S, "mods", f))
for f in list(want) + extra:
    d = os.path.join(S, "mods", f)
    if f in extra and os.path.exists(d): os.remove(d)   # locally built jars get rebuilt in place: always relink
    if not os.path.exists(d): os.link(os.path.join(ROOT, "mods", f), d)
for name in ("config", "defaultconfigs", "kubejs"):
    src, dst = os.path.join(ROOT, name), os.path.join(S, name)
    os.makedirs(src, exist_ok=True)
    if not os.path.exists(dst):
        subprocess.run(["cmd", "/c", "mklink", "/J", dst, src], check=True, stdout=subprocess.DEVNULL)
open(os.path.join(S, "eula.txt"), "w").write("eula=true\n")
props = os.path.join(S, "server.properties")
if not os.path.exists(props):
    open(props, "w").write("online-mode=false\nmotd=OalgoCraft test server\nview-distance=6\nsimulation-distance=6\nspawn-protection=0\nenable-rcon=true\nrcon.port=25575\nrcon.password=oalgotest\nlevel-seed=oalgocraft\n")
text = open(props).read()
if "allow-flight=true" not in text:   # flight items (jetpacks, spells) and void teleports otherwise get players kicked
    text = text.replace("allow-flight=false\n", "")
    open(props, "w").write(text.rstrip("\n") + "\nallow-flight=true\n")
open(os.path.join(S, "user_jvm_args.txt"), "w").write("-Xms2G\n-Xmx4G\n-Dneoforge.readTimeout=120\n")
print("server prepared:", len(want) + len(extra), "jars")
