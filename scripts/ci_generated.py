#!/usr/bin/env python3
"""Run the generators and fail if their output differs from the committed files. Usage: python scripts/ci_generated.py

Text is compared without line-ending differences, images by their pixels (Pillow versions encode the same image to
different PNG bytes). Needs the registry snapshot (python scripts/ci_registry.py unpack) and Pillow.
"""
import io, subprocess, sys
from PIL import Image

GENERATORS = ["gen_ages", "gen_unify", "gen_docs", "gen_ui_theme", "gen_classes", "gen_gear_textures"]


def git(*args, binary=False):
    return subprocess.run(["git", "-c", "core.quotepath=false", *args], capture_output=True, check=True,
                          **({} if binary else {"encoding": "utf-8"})).stdout


def pixels(data):
    img = Image.open(io.BytesIO(data)).convert("RGBA")
    return img.size, img.tobytes()


def main():
    for g in GENERATORS:
        subprocess.run([sys.executable, f"scripts/{g}.py"], check=True)
    changed = git("status", "--porcelain", "--untracked-files=all").splitlines()
    stale = []
    for line in changed:
        path = line[3:]
        if line.startswith("??"):
            stale.append(f"{path} (new file, not committed)")
            continue
        old, new = git("show", f"HEAD:{path}", binary=True), open(path, "rb").read()
        if path.endswith(".png"):
            same = pixels(old) == pixels(new)
        else:
            same = old.replace(b"\r\n", b"\n") == new.replace(b"\r\n", b"\n")
        if not same:
            stale.append(path)
    for path in stale:
        print(f"stale: {path}")
    if stale:
        print("committed output is older than its generator: run " + ", ".join(GENERATORS) + " and commit the result")
        return 1
    print(f"{len(GENERATORS)} generators: committed output is current")
    return 0


if __name__ == "__main__":
    sys.exit(main())
