#!/usr/bin/env python3
"""chat-reply-time.py [PROMPT]: time from tapping Send in ChatGPT (guest chat; after am start the input is at the bottom (y 745)) until text appears in the answer area (dark pixels in y 240-300 of a 480x800 screenshot).
usage: python3 scripts/perf/chat-reply-time.py "Name three colors"   (phone awake, ChatGPT in the foreground at the 'How can I help?' screen)"""
import subprocess, sys, time
prompt = (sys.argv[1] if len(sys.argv) > 1 else "Name three colors").replace(" ", "%s")
adb = lambda *a: subprocess.run(["adb", *a], capture_output=True)
def dark(y0, y1):
    adb("shell", "screencap /data/local/tmp/s.raw")   # exec-out screencap returns nothing on this adb: pull the raw file instead
    adb("pull", "/data/local/tmp/s.raw", "/tmp/s.raw")
    raw = open("/tmp/s.raw", "rb").read()
    if len(raw) < 12 + 480 * 800 * 4: return -1
    w = int.from_bytes(raw[0:4], "little"); n = 0
    for y in range(y0, y1, 2):
        row = raw[12 + y * w * 4: 12 + (y + 1) * w * 4]
        n += sum(1 for x in range(0, w * 4, 8) if row[x] < 90 and row[x + 1] < 90 and row[x + 2] < 90)
    return n
adb("shell", "input tap 240 745"); time.sleep(1); adb("shell", "input text " + prompt); time.sleep(1)
base = dark(255, 300)
t0 = time.time(); adb("shell", "input tap 423 377"); time.sleep(4); base = dark(255, 300)
while time.time() - t0 < 180:
    time.sleep(1.5)
    if dark(255, 300) > max(base, 0) + 10: print("reply after %.1f s" % (time.time() - t0)); break
else: print("no reply within 180 s")
