"""Download only the pack jars the mod builds compile against (modsrc/*/build.gradle packJar(...)) into mods/.

CI has no mods/ folder: this takes the exact files from scripts/modlist.lock.json (Modrinth CDN, FTB maven) and checks
their hash, so the build sees the same versions as the pack. Usage: python scripts/ci_compile_jars.py
"""
import glob, hashlib, json, os, re, sys, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main():
    prefixes = set()
    for gradle in glob.glob(os.path.join(ROOT, "modsrc", "*", "build.gradle")):
        prefixes |= set(re.findall(r"packJar\('([^']+)'\)", open(gradle, encoding="utf-8").read()))
    lock = json.load(open(os.path.join(ROOT, "scripts", "modlist.lock.json"), encoding="utf-8"))["mods"]
    mods = os.path.join(ROOT, "mods")
    os.makedirs(mods, exist_ok=True)
    for prefix in sorted(prefixes):
        entry = next((m for m in lock if m["filename"].startswith(prefix)), None)
        if entry is None:
            sys.exit(f"no locked jar starts with {prefix!r}")
        req = urllib.request.Request(entry["url"], headers={"User-Agent": "oalgocraft-ci/1.0"})
        data = urllib.request.urlopen(req, timeout=120).read()
        algo = "sha512" if entry.get("sha512") else "sha1"  # FTB mods come from maven.ftb.dev with a SHA-1 only
        if hashlib.new(algo, data).hexdigest() != entry[algo]:
            sys.exit(f"{algo} mismatch for {entry['filename']}")
        open(os.path.join(mods, entry["filename"]), "wb").write(data)
        print(f"{prefix:28} -> {entry['filename']}")


if __name__ == "__main__":
    main()
