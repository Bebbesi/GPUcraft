#!/usr/bin/env python3
"""Find the window of the test client that scripts/launch_client.py started (and nothing else).

launch_client.py writes the java PID to _build/client-<user>.pid. Only visible top-level windows owned by that
process are returned, so input never reaches another program (e.g. the official Minecraft Launcher).
Pick the client with the OALGO_MC_USER environment variable when more than one test client is running.
"""
import ctypes
import glob
import os
import sys
from ctypes import wintypes

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PID_DIR = os.path.join(ROOT, "_build")


def pid_file(user):
    return os.path.join(PID_DIR, f"client-{user}.pid")


def client_pid():
    user = os.environ.get("OALGO_MC_USER")
    if user:
        files = [pid_file(user)]
    else:
        files = glob.glob(os.path.join(PID_DIR, "client-*.pid"))
        if len(files) > 1:
            sys.exit("several test clients are running: set OALGO_MC_USER to one of "
                     + ", ".join(os.path.basename(f)[7:-4] for f in files))
    if not files or not os.path.exists(files[0]):
        sys.exit("no test client started by launch_client.py is running")
    return int(open(files[0]).read().strip())


def find_window():
    """Returns (hwnd, title) of the visible 'Minecraft*' window owned by the launched test client."""
    u = ctypes.windll.user32
    pid = client_pid()
    found = []

    def cb(h, _):
        n = u.GetWindowTextLengthW(h)
        if n and u.IsWindowVisible(h):
            owner = wintypes.DWORD()
            u.GetWindowThreadProcessId(h, ctypes.byref(owner))
            if owner.value == pid:
                b = ctypes.create_unicode_buffer(n + 1)
                u.GetWindowTextW(h, b, n + 1)
                if b.value.startswith("Minecraft"):
                    found.append((h, b.value))
        return True

    u.EnumWindows(ctypes.WINFUNCTYPE(ctypes.c_bool, wintypes.HWND, wintypes.LPARAM)(cb), 0)
    if not found:
        sys.exit(f"no Minecraft window owned by the test client (pid {pid})")
    return found[0]
