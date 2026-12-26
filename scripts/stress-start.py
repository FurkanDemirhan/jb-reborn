#!/usr/bin/env python3
"""Start apps again and again in one QEMU VM and keep every native crash (debuggerd lines in logcat; the console shell may not read /data/tombstones). usage: QEMU_IMAGES=DIR scripts/stress-start.py NAME MINUTES PKG[,PKG]
REINSTALL=1 installs before every start (first start after an install). Result: artifacts/logs/stress-NAME.log, last line "starts N tombstones M".
Check it first with an app that always crashes, e.g. wtf.technodisaster.tldr: every start must count."""
import glob, os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import qemu_lib
from qemu_lib import R
name, minutes, pkgs = sys.argv[1], float(sys.argv[2]), sys.argv[3].split(",")
os.environ["QEMU_DRIVES"] = "-drive file=%s/artifacts/corpus-fat32.img,format=raw,if=none,id=corp,readonly=on -device virtio-blk-device,drive=corp" % R
apk = {p: os.path.basename(glob.glob("%s/corpus/apks/%s_*.apk" % (R, p))[0]) for p in pkgs}
log = open("%s/artifacts/logs/stress-%s.log" % (R, name), "w")
def say(s): print(s, flush=True); log.write(s + "\n"); log.flush()
q = qemu_lib.Qemu()
starts = seen = 0
try:
    assert q.wait_for(r"(?m)^1\s*$", timeout=900, poll="getprop sys.boot_completed"), "boot failed"
    time.sleep(20); q.send("svc power stayon true", 4); q.send("input keyevent 82", 6); q.sh("rm /data/tombstones/*", 5)
    for p in pkgs: say(p + " " + q.run("pm install -r /mnt/corpus/" + apk[p], r"Success|Failure[^\n]*", 300)[-40:].strip())
    end = time.time() + minutes * 60
    while time.time() < end:
        for p in pkgs:
            if os.environ.get("REINSTALL"): q.run("pm install -r /mnt/corpus/" + apk[p], r"Success|Failure[^\n]*", 300)
            q.sh("am force-stop %s; monkey -p %s -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 9" % (p, p), 60); starts += 1
            t = q.sh("logcat -d -v brief -s DEBUG:I | grep -m 70 DEBUG; logcat -c", 20)
            if ">>> %s <<<" % p in t: seen += 1; say("=== start %d %s\n%s" % (starts, p, t[:9000]))
        if starts % 10 < len(pkgs): say("starts %d tombstones %d" % (starts, seen))
finally:
    say("starts %d tombstones %d" % (starts, seen)); q.stop()
