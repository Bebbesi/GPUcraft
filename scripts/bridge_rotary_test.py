#!/usr/bin/env python3
"""Run every Mekanism rotary bridge recipe (kubejs/data/oalgocraft/recipe/bridge/rotary/*.json) on the running test
server: place a Rotary Condensentrator in fluid -> chemical mode with energy and 1000 mB of the input fluid set by NBT,
wait, and read both tanks back. No player is needed (the chunk is force-loaded).

  python scripts/bridge_rotary_test.py [--at 20 200 20] [--wait 6]
"""
import argparse, glob, json, os, re, sys, time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "scripts"))
from rcon import Rcon  # noqa: E402


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--at", nargs=3, type=int, default=[20, 200, 20])
    ap.add_argument("--wait", type=float, default=6)
    a = ap.parse_args()
    x, y, z = a.at
    r = Rcon()
    r.cmd(f"forceload add {x} {z}")
    r.cmd(f"setblock {x} {y - 1} {z} minecraft:stone")
    failed = 0
    files = sorted(glob.glob(os.path.join(ROOT, "kubejs", "data", "oalgocraft", "recipe", "bridge", "rotary", "*.json")))
    for f in files:
        rec = json.load(open(f, encoding="utf-8"))
        fluid, chem = rec["fluid_input"]["fluid"], rec["chemical_output"]["id"]
        r.cmd(f"setblock {x} {y} {z} minecraft:air")
        out = r.cmd(f'setblock {x} {y} {z} mekanism:rotary_condensentrator{{mode:1b,'
                    f'energy_containers:[{{container:0b,stored:20000L}}],'
                    f'fluid_tanks:[{{tank:0b,stored:{{id:"{fluid}",amount:1000}}}}]}}')
        start = r.cmd(f"data get block {x} {y} {z} fluid_tanks")
        time.sleep(a.wait)
        tanks = r.cmd(f"data get block {x} {y} {z} fluid_tanks")
        chems = r.cmd(f"data get block {x} {y} {z} chemical_tanks")
        left = re.search(r'amount:\s*(\d+)', tanks)
        made = re.search(r'id:\s*"([^"]+)",\s*amount:\s*(\d+)', chems) or re.search(r'amount:\s*(\d+)L?,\s*id:\s*"([^"]+)"', chems)
        got_id, got_amt = (None, 0)
        if made:
            g = made.groups()
            got_id, got_amt = (g[0], int(g[1])) if not g[0].isdigit() else (g[1], int(g[0]))
        ok = fluid in start and got_id == chem and got_amt > 0
        failed += not ok
        print(f"{'PASS' if ok else 'FAIL'} {fluid} -> {chem}: placed={'yes' if fluid in start else 'NO (' + out.strip()[:60] + ')'}"
              f" fluid left={left.group(1) if left else 0} mB, made {got_amt} of {got_id}", flush=True)
    r.cmd(f"setblock {x} {y} {z} minecraft:air")
    print(f"{len(files) - failed}/{len(files)} passed")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
