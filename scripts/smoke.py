#!/usr/bin/env python3
"""Smoke suite for the JB-Reborn QEMU harness: boot, processes, no fatal exceptions, screens, app launch, APK install.
usage: scripts/smoke.py          -> PASS/FAIL table, log in artifacts/logs/smoke-<time>.log, screenshots in artifacts/shots/smoke-*.png
Exit status 0 only if every check passes."""
import os, re, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from qemu_lib import Qemu, R

results = []
def check(name, ok, detail=""):
    results.append((name, bool(ok), detail)); print(("PASS " if ok else "FAIL ") + name + (" — " + detail if detail else ""), flush=True)

q = Qemu()
log = os.path.join(R, "artifacts/logs/smoke-%s.log" % time.strftime("%Y%m%d-%H%M%S"))
try:
    booted = q.wait_for(r"(?m)^1\s*$", timeout=240, poll="getprop sys.boot_completed")
    check("boot: sys.boot_completed=1", booted, "%.0fs wall" % (time.time() - q.t0))
    if not booted: raise SystemExit
    q.send("svc power stayon true", 8)  # keep the display on for the screenshots
    time.sleep(20)  # let launcher / SystemUI settle

    ps = q.send("ps", 5)
    for proc in ("zygote", "surfaceflinger", "system_server", "com.android.systemui", "com.android.launcher"):
        check("process: " + proc, proc in ps)

    def fatals():
        out = q.send("logcat -d -v brief *:E", 12)
        return re.findall(r"FATAL EXCEPTION[^\n]*", out), out
    f, errs = fatals()
    check("no FATAL EXCEPTION after boot", not f, "; ".join(f[:3]))
    netd_bad = len(re.findall(r"Netd.*res=768", errs))
    check("netd iptables works (kernel netfilter)", netd_bad == 0, "%d failing iptables calls" % netd_bad)

    q.send("input keyevent 224", 10)  # WAKEUP
    q.send("input keyevent 82", 15)  # MENU = unlock
    frac = q.shot("smoke-home")
    check("screen: home visible (non-black %.0f%%)" % (frac * 100), frac > 0.3)

    for name, cmd in (("Settings", "am start -n com.android.settings/.Settings"),
                      ("Browser", "am start -n com.android.browser/.BrowserActivity")):
        q.send(cmd, 25)
        frac = q.shot("smoke-" + name.lower())
        f, _ = fatals()
        check("app launch: %s (non-black %.0f%%)" % (name, frac * 100), frac > 0.3 and not f, "; ".join(f[-2:]))

    q.send("cat /system/app/Calculator.apk > /data/local/tmp/calc.apk", 6)
    q.send("chmod 644 /data/local/tmp/calc.apk", 3)  # system_server must be able to read it
    out = q.run("pm install -r /data/local/tmp/calc.apk", r"Success|Failure", 120)
    lines = [l for l in out.strip().splitlines() if l.strip()]
    check("pm install APK", "Success" in out, "" if "Success" in out else (lines[-2] if len(lines) > 1 else out.strip()[:120]))

    # time zone database (tzdata refresh): a broken zoneinfo.dat silently falls back to UTC
    for zone, abbr in (("Europe/Kyiv", "EET"), ("America/Los_Angeles", "PST"), ("Asia/Kolkata", "IST")):
        out = q.send("TZ=%s date" % zone, 4)
        check("tzdata: %s -> %s" % (zone, abbr), abbr in out, out.strip().splitlines()[-2] if len(out.strip().splitlines()) > 1 else out.strip()[:60])

    mem = q.send("cat /proc/meminfo", 4)
    m = re.search(r"MemFree:\s+(\d+)", mem); t = re.search(r"MemTotal:\s+(\d+)", mem)
    print("info: MemFree %s kB of %s kB" % (m and m.group(1), t and t.group(1)))
except SystemExit:
    pass
except Exception:
    import traceback; traceback.print_exc(); check("suite ran to completion", False, "exception (see traceback)")
finally:
    q.stop(log)
print("\n== %d/%d passed ==  log: %s" % (sum(1 for r in results if r[1]), len(results), log))
sys.exit(0 if results and all(r[1] for r in results) else 1)
