#!/usr/bin/env python3
"""Checks that read the mod jars, for CI after `python scripts/ci_compile_jars.py --all`. Usage: python scripts/ci_jar_checks.py

- check_deps.py: no mandatory dependency is missing. Its own exit code is always 0, so its report is read here. A jar
  that lists itself as a dependency (its jar-in-jar metadata does, e.g. esl) is satisfied by itself.
- check_bridge_recipes.py: every bridge recipe names fluids and chemicals that exist in the jars.
"""
import os, re, subprocess, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def run(*args):
    p = subprocess.run([sys.executable, *args], cwd=ROOT, capture_output=True, encoding="utf-8", errors="replace")
    print(p.stdout + p.stderr)
    return p


def real_missing(report):
    """Missing dependencies from check_deps.py's report, without jars that only depend on themselves."""
    missing = [(m[1], m[2]) for m in re.finditer(r"^  (\S+)\s+needed by (.+)$", report, re.M)]
    return [(dep, by) for dep, by in missing if not all(b.split("[")[0] == dep for b in by.split(", "))]


def main():
    failed = []
    deps = run("scripts/check_deps.py", "mods")
    real = real_missing(deps.stdout)
    if real or "missing mandatory deps:" not in deps.stdout:
        failed.append("check_deps.py: " + (", ".join(f"{d} (needed by {b})" for d, b in real) or "no report"))
    if run("scripts/check_bridge_recipes.py").returncode:
        failed.append("check_bridge_recipes.py")
    for f in failed:
        print(f"FAILED: {f}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
