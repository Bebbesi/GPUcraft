#!/usr/bin/env python3
"""Launch a *production* NeoForge 21.1.268 client with the full pack (offline user), like the official launcher.

  python scripts/launch_client.py [--user Dev] [--join localhost:25565] [--xmx 5G]

Expects `_client/` created by the official installer:
  java -jar _server/neoforge-installer.jar --installClient _client   (needs an empty launcher_profiles.json)
Missing vanilla libraries are downloaded from Mojang (libraries.minecraft.net) with sha1 checks.
The game directory `_client/game` gets every jar of `mods/` hard-linked and junctions to config/defaultconfigs/kubejs.
(The ModDevGradle dev client is not usable for the full pack: it recompiles Minecraft, so mixins that target
lambdas by name fail there although they work in production.)
"""
import argparse, hashlib, json, os, subprocess, sys, urllib.request, uuid

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
C = os.path.join(ROOT, "_client")
LIB = os.path.join(C, "libraries")
ASSETS = os.path.expanduser(os.path.join("~", ".gradle", "caches", "neoformruntime", "assets"))


def offline_uuid(name):
    """Same UUID a vanilla offline-mode server assigns (Java UUID.nameUUIDFromBytes("OfflinePlayer:" + name))."""
    b = bytearray(hashlib.md5(("OfflinePlayer:" + name).encode("utf-8")).digest())
    b[6] = (b[6] & 0x0F) | 0x30
    b[8] = (b[8] & 0x3F) | 0x80
    return bytes(b).hex()


def allowed(rules):
    if not rules:
        return True
    ok = False
    for r in rules:
        match = True
        if "os" in r and r["os"].get("name") not in (None, "windows"):
            match = False
        if "os" in r and r["os"].get("arch") == "x86":
            match = False
        if "features" in r:
            match = False
        if match:
            ok = r["action"] == "allow"
    return ok


def fetch(art):
    path = os.path.join(LIB, art["path"])
    if os.path.exists(path):
        return path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = urllib.request.urlopen(art["url"], timeout=60).read()
    if "sha1" in art and hashlib.sha1(data).hexdigest() != art["sha1"]:
        raise SystemExit("sha1 mismatch for " + art["url"])
    open(path, "wb").write(data)
    return path


def prepare_game(game, fresh_options=False):
    os.makedirs(os.path.join(game, "mods"), exist_ok=True)
    src_mods = os.path.join(ROOT, "mods")
    want = {f for f in os.listdir(src_mods) if f.endswith(".jar")}
    for f in os.listdir(os.path.join(game, "mods")):
        if f not in want:
            os.remove(os.path.join(game, "mods", f))
    for f in want:
        d = os.path.join(game, "mods", f)
        if f.startswith("oalgocraft") and os.path.exists(d):
            os.remove(d)  # locally rebuilt: relink
        if not os.path.exists(d):
            os.link(os.path.join(src_mods, f), d)
    for name in ("config", "defaultconfigs", "kubejs"):
        dst = os.path.join(game, name)
        if not os.path.exists(dst):
            subprocess.run(["cmd", "/c", "mklink", "/J", dst, os.path.join(ROOT, name)], check=True, stdout=subprocess.DEVNULL)
    opts = os.path.join(game, "options.txt")
    if fresh_options:
        # Behave like a brand-new instance: no options.txt, so Default Options applies config/defaultoptions/*.
        if os.path.exists(opts): os.replace(opts, opts + ".bak")
    elif not os.path.exists(opts):
        open(opts, "w").write("renderDistance:6\nsimulationDistance:6\nonboardAccessibility:false\n"
                              "skipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\n")
    return len(want)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--user", default="Dev")
    ap.add_argument("--join")
    ap.add_argument("--world", help="open this singleplayer world from _client/game/saves")
    ap.add_argument("--fresh-options", action="store_true", help="start without options.txt (old one kept as options.txt.bak)")
    ap.add_argument("--xmx", default="5G")
    a = ap.parse_args()
    neo = json.load(open(os.path.join(C, "versions", "neoforge-21.1.268", "neoforge-21.1.268.json")))
    van = json.load(open(os.path.join(C, "versions", "1.21.1", "1.21.1.json")))
    cp = []
    for lib in neo["libraries"] + van["libraries"]:
        if not allowed(lib.get("rules")):
            continue
        art = lib.get("downloads", {}).get("artifact")
        if art:
            p = fetch(art)
            if p not in cp:
                cp.append(p)
    # The vanilla client jar is not added: FML loads the installer-patched client from libraries/ (the official
    # launcher adds it as neoforge-21.1.268.jar, which -DignoreList then skips).
    game = os.path.join(C, "game")
    n = prepare_game(game, a.fresh_options)
    natives = os.path.join(C, "natives")
    os.makedirs(natives, exist_ok=True)
    sub = {
        "${natives_directory}": natives, "${launcher_name}": "oalgocraft-test", "${launcher_version}": "1",
        "${classpath}": ";".join(cp), "${library_directory}": LIB, "${classpath_separator}": ";",
        "${version_name}": "neoforge-21.1.268", "${auth_player_name}": a.user, "${game_directory}": game,
        "${assets_root}": ASSETS, "${assets_index_name}": van["assetIndex"]["id"],
        "${auth_uuid}": offline_uuid(a.user),
        "${auth_access_token}": "0", "${clientid}": "0", "${auth_xuid}": "0", "${user_type}": "legacy",
        "${version_type}": "release",
    }

    def expand(args):
        out = []
        for x in args:
            if isinstance(x, dict):
                if not allowed(x.get("rules")):
                    continue
                vals = x["value"] if isinstance(x["value"], list) else [x["value"]]
            else:
                vals = [x]
            for v in vals:
                for k, r in sub.items():
                    v = v.replace(k, r)
                out.append(v)
        return out

    jvm = [f"-Xmx{a.xmx}", "-Xms2G"] + expand(van["arguments"]["jvm"]) + expand(neo["arguments"]["jvm"])
    gargs = expand(van["arguments"]["game"]) + expand(neo["arguments"]["game"])
    if a.join:
        gargs += ["--quickPlayMultiplayer", a.join]
    elif a.world:
        gargs += ["--quickPlaySingleplayer", a.world]
    cmd = ["java"] + jvm + [neo["mainClass"]] + gargs
    print(f"launching production client: {n} mods, user {a.user}, game dir {game}", flush=True)
    return subprocess.call(cmd, cwd=game)


if __name__ == "__main__":
    sys.exit(main())
