#!/usr/bin/env python3
"""Run any heavy full-pack command (e.g. a full-pack client smoke test) while holding the global boot lock
used by mc_server_test.py, so only one full-pack Minecraft runs at a time.
   python scripts/boot_lock.py --owner branding -- gradlew.bat runClient
"""
import os, subprocess, sys, time
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOCK = os.path.join(ROOT, "_build", "mcboot.lock")
args = sys.argv[1:]; owner = "anon"
if args[:1] == ["--owner"]: owner, args = args[1], args[2:]
if args[:1] == ["--"]: args = args[1:]
while True:
    try:
        fd = os.open(LOCK, os.O_CREAT | os.O_EXCL | os.O_WRONLY); os.write(fd, f"{owner} pid={os.getpid()} t={time.time()}".encode()); os.close(fd); break
    except FileExistsError:
        try:
            age = time.time() - os.path.getmtime(LOCK)
            if age > 1500: os.remove(LOCK); continue
            print(f"[lock] waiting, held by: {open(LOCK).read()} ({age:.0f}s)", flush=True)
        except FileNotFoundError: continue
        time.sleep(15)
try:
    sys.exit(subprocess.call(args, shell=os.name == "nt"))
finally:
    if os.path.exists(LOCK): os.remove(LOCK)
