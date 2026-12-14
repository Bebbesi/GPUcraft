#!/usr/bin/env python3
"""Client memory A/B for Almost Unified: open a fresh copy of the RamBench singleplayer world, wait until JEI has
started, let it settle, force two full GCs and record the live heap, RSS, start and JEI times.

  python scripts/au_client_measure.py LABEL [--without-au] [--settle 60]

--without-au moves the Almost Unified jars out of mods/ for this run only (they are put back afterwards, also on
error), so both runs use the same pack otherwise. Runs in the interactive desktop session (OpenGL window).
Results: _build/profile/au_client_LABEL.json. Same procedure as RAM pass 3 (documentation/PERFORMANCE.md) without
the teleports, so the two runs load the same chunks.
"""
import argparse, glob, json, os, re, shutil, subprocess, sys, time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "scripts"))
from launch_client import real_java  # noqa: E402

GAME = os.path.join(ROOT, "_client", "game")
JCMD = os.path.join(os.path.dirname(real_java()), "jcmd.exe")
HOLD = os.path.join(ROOT, "_build", "au_off")


def jcmd(pid, *a):
    return subprocess.run([JCMD if os.path.exists(JCMD) else "jcmd", str(pid), *a], capture_output=True, text=True,
                          errors="replace").stdout


def rss_mb(pid):
    out = subprocess.run(["powershell", "-NoProfile", "-Command", f"(Get-Process -Id {pid}).WorkingSet64"],
                         capture_output=True, text=True).stdout.strip()
    return round(int(out) / 2**20) if out.isdigit() else None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("label")
    ap.add_argument("--without-au", action="store_true")
    ap.add_argument("--settle", type=int, default=60)
    ap.add_argument("--timeout", type=int, default=1500)
    ap.add_argument("--xmx", default="8G")
    a = ap.parse_args()
    moved = []
    if a.without_au:
        os.makedirs(HOLD, exist_ok=True)
        for f in glob.glob(os.path.join(ROOT, "mods", "almostunified*.jar")):
            shutil.move(f, HOLD); moved.append(os.path.join(HOLD, os.path.basename(f)))
    save = os.path.join(GAME, "saves", "AuBench")
    shutil.rmtree(save, ignore_errors=True)
    shutil.copytree(os.path.join(GAME, "saves", "RamBench"), save)
    log = os.path.join(GAME, "logs", "latest.log")
    if os.path.exists(log):
        os.remove(log)
    pidf = os.path.join(ROOT, "_build", "client-AuBench.pid")
    t0 = time.time()
    launcher = subprocess.Popen([sys.executable, os.path.join(ROOT, "scripts", "launch_client.py"), "--user", "AuBench",
                                 "--world", "AuBench", "--xmx", a.xmx], cwd=ROOT,
                                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    res, pid = {"label": a.label, "almostunified": not a.without_au, "xmx": a.xmx}, None
    try:
        while time.time() - t0 < a.timeout:
            if pid is None and os.path.exists(pidf):
                pid = int(open(pidf).read().strip() or 0) or None
            txt = open(log, encoding="utf-8", errors="replace").read() if os.path.exists(log) else ""
            if moved and "almostunified" in txt.lower() and "Found mod file \"almostunified" in txt:
                raise SystemExit("Almost Unified still loaded in the run without it")
            m = re.search(r"Starting JEI took ([\d.]+) (seconds|milliseconds)", txt)
            if m:
                res["jei_s"] = float(m.group(1)) / (1000 if m.group(2) == "milliseconds" else 1)
                g = re.search(r"Game took ([\d.]+) seconds to start", txt)
                res["game_took_s"] = float(g.group(1)) if g else None
                res["wall_to_jei_s"] = round(time.time() - t0, 1)
                break
            if launcher.poll() is not None:
                res["error"] = "client exited before JEI started"; return res
            time.sleep(3)
        else:
            res["error"] = "timeout"; return res
        time.sleep(a.settle)
        res["rss_mb"] = max(filter(None, (rss_mb(pid) for _ in range(3))))
        for _ in range(2):
            jcmd(pid, "GC.run"); time.sleep(5)
        info = jcmd(pid, "GC.heap_info")
        m = re.search(r"used (\d+)K", info)
        res["live_heap_mb"] = round(int(m.group(1)) / 1024) if m else None
        hist = jcmd(pid, "GC.class_histogram").splitlines()
        res["histogram_total"] = next((l.strip() for l in hist if l.strip().startswith("Total")), "")
        res["histogram_head"] = hist[:25]
        res["rss_after_gc_mb"] = rss_mb(pid)
        txt = open(log, encoding="utf-8", errors="replace").read()
        res["log_errors"] = len(re.findall(r"/(ERROR|FATAL)\]", txt))
        m = re.search(r"Loaded (\d+) recipes", txt)
        res["client_recipes"] = int(m.group(1)) if m else None
        shutil.copy(log, os.path.join(ROOT, "_build", "logs", f"au_client_{a.label}.log"))
        return res
    finally:
        if pid:
            subprocess.run(["taskkill", "/pid", str(pid), "/t", "/f"], capture_output=True)
        try:
            launcher.wait(60)
        except subprocess.TimeoutExpired:
            launcher.kill()
        for f in moved:
            shutil.move(f, os.path.join(ROOT, "mods"))
        os.makedirs(os.path.join(ROOT, "_build", "profile"), exist_ok=True)
        json.dump(res, open(os.path.join(ROOT, "_build", "profile", f"au_client_{a.label}.json"), "w"), indent=1)
        print(json.dumps({k: v for k, v in res.items() if k != "histogram_head"}, indent=1), flush=True)


if __name__ == "__main__":
    main()
