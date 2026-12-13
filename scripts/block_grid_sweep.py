#!/usr/bin/env python3
"""Place every block id from a list file in a grid on the running test server, one block per cell with air around it,
and stop as soon as the server stops answering. Re-run of the 2026-12-12 block_stress.py sweep.

  python block_grid_sweep.py BLOCKS.txt [--items ITEMS.txt] [--exclude EXCLUDE.txt] [--origin 4000 120 4000]
                             [--spacing 2] [--layer-height 3] [--cols 64] [--rows 64] [--batch 500] [--start 0]

Cell of list index i (index into the list AFTER exclusions, so positions stay the same when resuming):
  layer, cell = divmod(i, cols*rows); x = ox + spacing*(cell % cols); z = oz + spacing*(cell // cols); y = oy + layer_height*layer
Exclude file: one entry per line; exact ids ("create:creative_motor") or regexes prefixed with "re:" ("re:portal"); "#" comments.
Log: <server dir>/../_build/block_sweep.log gets "index<TAB>id<TAB>x y z" BEFORE each setblock, so after a crash its last
line is the suspect. Exit code: 0 done, 2 server stopped answering, 3 a new crash report appeared.
"""
import argparse, os, re, sys, time

HERE = os.path.dirname(os.path.abspath(__file__))
# Project root: $BEBBE_ROOT, else the parent of scripts/ if this file lives there, else the current directory.
ROOT = os.environ.get("BEBBE_ROOT") or (os.path.dirname(HERE) if os.path.basename(HERE) == "scripts" else os.getcwd())
sys.path.insert(0, os.path.join(ROOT, "scripts"))
from rcon import Rcon  # noqa: E402  (scripts/rcon.py; reads _server/server.properties for port/password)


def read_ids(path):
    return [l.strip() for l in open(path, encoding="utf-8") if l.strip() and not l.startswith("#")]


def load_exclude(path):
    exact, pats = set(), []
    if path:
        for e in read_ids(path):
            if e.startswith("re:"): pats.append(re.compile(e[3:]))
            else: exact.add(e)
    # Same defaults as block_stress.py, minus its over-broad "light$" (it also dropped froglights, shroomlights and
    # mcwlights lamps); technical/creative blocks only.
    pats.append(re.compile(r"(^|:)air$|_air$|portal|end_gateway|moving_piston|piston_head|structure_block|jigsaw|"
                           r"command_block|barrier$|(^|:)light$|structure_void|debug|creative_|_creative"))
    return lambda b: b in exact or any(p.search(b) for p in pats)


def crash_reports():
    d = os.path.join(ROOT, "_server", "crash-reports")
    return set(os.listdir(d)) if os.path.isdir(d) else set()


def alive(r, last_time):
    """True if the server thread still runs commands and the world is ticking (gametime moves on)."""
    try:
        if "players online" not in r.cmd("list"):
            return False, last_time
        m = re.search(r"(\d+)", r.cmd("time query gametime"))
        t = int(m.group(1)) if m else None
        return (t is None or last_time is None or t > last_time), t
    except (OSError, ConnectionError) as e:   # TimeoutError is an OSError
        print(f"RCON error: {e!r}", flush=True)
        return False, last_time


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("blocks")
    ap.add_argument("--items", help="only place ids that have an item, plus wall_ variants (what block_stress.py did)")
    ap.add_argument("--exclude")
    ap.add_argument("--origin", nargs=3, type=int, default=[4000, 120, 4000], metavar=("X", "Y", "Z"))
    ap.add_argument("--spacing", type=int, default=2)
    ap.add_argument("--layer-height", type=int, default=3)
    ap.add_argument("--cols", type=int, default=64)
    ap.add_argument("--rows", type=int, default=64)
    ap.add_argument("--batch", type=int, default=500, help="setblocks between save-all flush + liveness check")
    ap.add_argument("--start", type=int, default=0, help="resume at this index")
    ap.add_argument("--host", default="127.0.0.1")
    a = ap.parse_args()

    excluded = load_exclude(a.exclude)
    ids = [b for b in read_ids(a.blocks) if not excluded(b)]
    items = set(read_ids(a.items)) if a.items else None
    placeable = (lambda b: True) if items is None else (lambda b: b in items or "wall_" in b)
    per_layer = a.cols * a.rows
    ox, oy, oz = a.origin
    top = oy + a.layer_height * ((len(ids) - 1) // per_layer)
    if top > 318:
        sys.exit(f"grid would reach y={top}; lower --origin Y or raise --cols/--rows")
    x1, z1 = ox + a.spacing * (a.cols - 1), oz + a.spacing * (a.rows - 1)
    print(f"{len(ids)} ids after exclusions; grid {ox},{oy},{oz} .. {x1},{top},{z1}", flush=True)

    r = Rcon(a.host)
    r.sock.settimeout(300)                    # first forceload generates the chunks and can take minutes
    print(r.cmd(f"forceload add {ox} {oz} {x1} {z1}"), flush=True)   # 64x64 cells, spacing 2 -> 8x8 chunks (limit 256)
    r.sock.settimeout(60)

    os.makedirs(os.path.join(ROOT, "_build"), exist_ok=True)
    log = open(os.path.join(ROOT, "_build", "block_sweep.log"), "a", encoding="utf-8")
    crashes0 = crash_reports()
    ok, gt = alive(r, None)
    if not ok:
        sys.exit("server does not answer before the sweep")
    refused, placed, t0 = [], 0, time.time()
    since_check = 0
    for i in range(a.start, len(ids)):
        b = ids[i]
        if not placeable(b):
            continue
        layer, cell = divmod(i, per_layer)
        x, z, y = ox + a.spacing * (cell % a.cols), oz + a.spacing * (cell // a.cols), oy + a.layer_height * layer
        log.write(f"{i}\t{b}\t{x} {y} {z}\n"); log.flush()
        try:
            out = r.cmd(f"setblock {x} {y} {z} {b}")
        except (OSError, ConnectionError) as e:
            print(f"STOPPED at index {i} {b} ({x} {y} {z}): {e!r}", flush=True)
            sys.exit(2)
        placed += 1
        if "Changed" not in out and "Could not set" not in out:
            refused.append((i, b, out.strip().splitlines()[0][:100] if out.strip() else "<empty>"))
        since_check += 1
        if since_check >= a.batch:
            since_check = 0
            try:
                r.sock.settimeout(300); r.cmd("save-all flush"); r.sock.settimeout(60)   # chunk save = saveAdditional path
            except (OSError, ConnectionError) as e:
                print(f"STOPPED on save after index {i} {b}: {e!r}", flush=True); sys.exit(2)
            time.sleep(1.0)                                  # let a few ticks run (ticking block entities, scheduled ticks)
            ok, gt = alive(r, gt)
            new = crash_reports() - crashes0
            print(f"{i + 1}/{len(ids)} index, {placed} placed, {time.time() - t0:.0f}s, alive={ok}", flush=True)
            if new:
                print(f"NEW CRASH REPORT(S) {sorted(new)}; last batch ended at index {i} {b}", flush=True); sys.exit(3)
            if not ok:
                print(f"SERVER NOT ANSWERING after batch ending at index {i} {b}; see _build/block_sweep.log", flush=True)
                sys.exit(2)
    try:                                                    # final save + check (the last ids may have been skipped)
        r.sock.settimeout(300); r.cmd("save-all flush")
    except (OSError, ConnectionError) as e:
        print(f"STOPPED on final save: {e!r}", flush=True); sys.exit(2)
    time.sleep(1.0)
    ok, gt = alive(r, gt)
    if crash_reports() - crashes0 or not ok:
        print(f"FINAL CHECK FAILED: alive={ok}, new crash reports={sorted(crash_reports() - crashes0)}", flush=True); sys.exit(3)
    print(f"done: {placed} placed in {time.time() - t0:.0f}s; refused {len(refused)}")
    for x in refused:
        print("  ", *x)


if __name__ == "__main__":
    main()
