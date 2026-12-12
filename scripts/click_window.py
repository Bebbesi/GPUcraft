#!/usr/bin/env python3
"""Test helper: post input to the test client's window (title starting with "Minecraft").
Usage: click_window.py right|left [count]   |   click_window.py key <scancode hex, e.g. 12 for E, 01 for Esc>"""
import ctypes, sys, time
from ctypes import wintypes
u = ctypes.windll.user32
found = []
@ctypes.WINFUNCTYPE(wintypes.BOOL, wintypes.HWND, wintypes.LPARAM)
def cb(h, _):
    n = u.GetWindowTextLengthW(h)
    if n:
        b = ctypes.create_unicode_buffer(n + 1); u.GetWindowTextW(h, b, n + 1)
        if b.value.startswith("Minecraft") and u.IsWindowVisible(h): found.append(h)
    return True
u.EnumWindows(cb, 0)
if not found: sys.exit("no Minecraft window")
h = found[0]
r = wintypes.RECT(); u.GetClientRect(h, ctypes.byref(r))
lp = ((r.bottom // 2) << 16) | (r.right // 2)
if len(sys.argv) > 4: lp = (int(sys.argv[4]) << 16) | int(sys.argv[3])   # right|left count x y
if sys.argv[1] == "move":   # move x y (client coordinates)
    u.PostMessageW(h, 0x0200, 0, (int(sys.argv[3]) << 16) | int(sys.argv[2])); print("moved"); sys.exit(0)
if sys.argv[1] == "key":
    sc = int(sys.argv[2], 16)
    u.PostMessageW(h, 0x0100, 0, 1 | (sc << 16)); time.sleep(0.1); u.PostMessageW(h, 0x0101, 0, 1 | (sc << 16) | 0xC0000000)
    print("key", sys.argv[2], "on", hex(h)); sys.exit(0)
down, up, mk = (0x0204, 0x0205, 0x0002) if sys.argv[1] == "right" else (0x0201, 0x0202, 0x0001)
for _ in range(int(sys.argv[2]) if len(sys.argv) > 2 else 1):
    u.PostMessageW(h, down, mk, lp); time.sleep(0.15); u.PostMessageW(h, up, 0, lp); time.sleep(0.6)
print("clicked", sys.argv[1], "on", hex(h))
