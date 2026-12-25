#!/usr/bin/env python3
"""M0: how long do the corpus steps take on a hardware-accelerated arm64 Android? Same steps and waits as corpus-run.py, over adb.
usage: corpus-time.py SERIAL [EVERY=6]   (every 6th app of corpus/run-art141.json, compares with its secs)"""
import json, subprocess, sys, time, os
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))); S = sys.argv[1]; N = int(sys.argv[2]) if len(sys.argv) > 2 else 6
assert S.startswith("emulator-"), "emulators only"
def adb(*a, t=240):
    try: return subprocess.run(["adb", "-s", S, *a], capture_output=True, text=True, timeout=t).stdout
    except subprocess.TimeoutExpired: return "TIMEOUT"
sh = lambda c, t=60: adb("shell", c, t=t)
base = [x for x in json.load(open(R + "/corpus/run-art141.json")) if x.get("install") == "OK" and x.get("launch") == "ok"][::N]
old = new = 0; good = 0
for x in base:
    p = x["pkg"]; t0 = time.time(); r = adb("install", "-r", "-g", R + "/corpus/apks/" + x["apk"]); ti = time.time() - t0
    if "Success" not in r: print(p, "install failed, not counted"); continue
    sh("cmd package compile -m speed -f " + p, 240); tc = time.time() - t0 - ti   # our installd compiles too
    sh("logcat -c"); sh("monkey --pct-syskeys 0 -p %s -c android.intent.category.LAUNCHER 1" % p, 90)
    t = time.time(); fg = False
    while time.time() - t < 45:
        if p in sh("dumpsys window | grep mCurrentFocus"): fg = True; time.sleep(3); break
        time.sleep(1)
    sh("logcat -d -v brief '*:E'"); sh("screencap -p /sdcard/s.png"); sh("am force-stop " + p); adb("uninstall", p)
    s = time.time() - t0; old += x["secs"]; new += s; good += fg
    print("%-45s now %3d s  32-bit %3d s  (install %d, compile %d) fg=%s" % (p, s, x["secs"], ti, tc, fg), flush=True)
print("apps in front %d of %d; total %.0f s against %.0f s = %.1fx" % (good, len(base), new, old, old / new))
