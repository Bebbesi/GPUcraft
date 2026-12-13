#!/usr/bin/env python3
"""Test helper: post input to the test client's window (title starting with "Minecraft").
Usage: click_window.py right|left [count] [x y]  |  key <scancode hex, e.g. 12 for E, 01 for Esc>  | chord <held> <pressed>  |  type "text"
       | scroll <notches, negative = down> x y
Set OALGO_MC_USER to pick one of several launched clients."""
import ctypes, sys, time
from ctypes import wintypes
u = ctypes.windll.user32
sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
from mcwindow import find_window
h = find_window()[0]   # only the window of the client launch_client.py started
r = wintypes.RECT(); u.GetClientRect(h, ctypes.byref(r))
lp = ((r.bottom // 2) << 16) | (r.right // 2)
if len(sys.argv) > 4: lp = (int(sys.argv[4]) << 16) | int(sys.argv[3])   # right|left count x y
if sys.argv[1] == "move":   # move x y (client coordinates)
    u.PostMessageW(h, 0x0200, 0, (int(sys.argv[3]) << 16) | int(sys.argv[2])); print("moved"); sys.exit(0)
if sys.argv[1] == "scroll":  # scroll n x y: wheel notches over client point x y (wheel messages take screen points)
    n, x, y = int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4])
    pt = wintypes.POINT(x, y); u.ClientToScreen(h, ctypes.byref(pt))
    u.PostMessageW(h, 0x0200, 0, (y << 16) | x)
    for _ in range(abs(n)):
        u.PostMessageW(h, 0x020A, ((120 if n > 0 else -120) & 0xFFFF) << 16, ((pt.y & 0xFFFF) << 16) | (pt.x & 0xFFFF))
        time.sleep(0.05)
    print("scrolled", n, "on", hex(h)); sys.exit(0)
if sys.argv[1] == "type":   # type "text": characters for an open chat or text field
    for ch in sys.argv[2]:
        u.PostMessageW(h, 0x0102, ord(ch), 1); time.sleep(0.02)
    print("typed", len(sys.argv[2]), "chars on", hex(h)); sys.exit(0)
if sys.argv[1] == "chord":   # chord <held sc> <pressed sc>, e.g. 3D 14 for F3+T (reload resource packs)
    hold, press = int(sys.argv[2], 16), int(sys.argv[3], 16)
    u.PostMessageW(h, 0x0100, 0, 1 | (hold << 16)); time.sleep(0.15)
    u.PostMessageW(h, 0x0100, 0, 1 | (press << 16)); time.sleep(0.1)
    u.PostMessageW(h, 0x0101, 0, 1 | (press << 16) | 0xC0000000); time.sleep(0.15)
    u.PostMessageW(h, 0x0101, 0, 1 | (hold << 16) | 0xC0000000)
    print("chord", sys.argv[2], sys.argv[3], "on", hex(h)); sys.exit(0)
if sys.argv[1] == "key":
    sc = int(sys.argv[2], 16)
    u.PostMessageW(h, 0x0100, 0, 1 | (sc << 16)); time.sleep(0.1); u.PostMessageW(h, 0x0101, 0, 1 | (sc << 16) | 0xC0000000)
    print("key", sys.argv[2], "on", hex(h)); sys.exit(0)
down, up, mk = (0x0204, 0x0205, 0x0002) if sys.argv[1] == "right" else (0x0201, 0x0202, 0x0001)
for _ in range(int(sys.argv[2]) if len(sys.argv) > 2 else 1):
    u.PostMessageW(h, down, mk, lp); time.sleep(0.15); u.PostMessageW(h, up, 0, lp); time.sleep(0.6)
print("clicked", sys.argv[1], "on", hex(h))
