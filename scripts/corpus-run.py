#!/usr/bin/env python3
"""Run the APK corpus on the QEMU harness: install, launch (monkey), detect crashes, screenshot, uninstall.
usage: scripts/corpus-run.py [--limit N] [--only pkg,pkg] [--tag name] [--fast [--base TAG]]    -> corpus/run-<tag>.json (+ artifacts/shots/corpus-<tag>/)
--fast: do not re-test apps that were clean (install OK, launch ok, no fatal) in the base run (default: newest corpus/run-*.json);
        their previous result is carried over (flag "carried": <base tag>) so the tally stays complete. Use it while fixing crashes; run a full
        (non-fast) pass at every milestone because a framework change can regress an app that was clean before.
The APK directory is attached as a virtual FAT disk (QEMU fat:ro:), mounted at /mnt/corpus in the guest."""
import argparse, json, os, re, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import qemu_lib
from qemu_lib import R
ap = argparse.ArgumentParser(); ap.add_argument("--limit", type=int, default=0); ap.add_argument("--only", default="")
ap.add_argument("--tag", default=time.strftime("%Y%m%d-%H%M"))
ap.add_argument("--fast", action="store_true"); ap.add_argument("--base", default="")
ap.add_argument("--scroll", action="store_true", help="after launch, swipe up/down once (exercises nested scrolling etc.)")
ap.add_argument("--shard", default="", help="i/n: test only every n-th app starting at i (run n VMs in parallel with scripts/corpus-parallel.sh)")
ap.add_argument("--retest", default="", help="fast mode: comma-separated packages to test again even if clean in the base run")
a = ap.parse_args()
corpus = json.load(open(os.path.join(R, "corpus/corpus.json")))
if a.only: corpus = [c for c in corpus if c["pkg"] in a.only.split(",")]
corpus.sort(key=lambda c: (c["minSdk"], c["pkg"]))
if a.shard:
    _i, _n = (int(x) for x in a.shard.split("/")); corpus = [c for k, c in enumerate(corpus) if k % _n == _i]
if a.limit: corpus = corpus[:a.limit]
# corpus disk: a real FAT32 image (QEMU's fat: driver is FAT16, max ~516 MB; the corpus is bigger). Rebuilt when an APK is newer or missing.
_img, _apks = os.path.join(R, "artifacts/corpus-fat32.img"), os.path.join(R, "corpus/apks")
_files = [os.path.join(_apks, f) for f in os.listdir(_apks)]
if not os.path.exists(_img) or max(os.path.getmtime(f) for f in _files) > os.path.getmtime(_img) or os.path.getmtime(os.path.join(R, "corpus/corpus.json")) > os.path.getmtime(_img):
    import subprocess as _sp; _sp.run([os.path.join(R, "scripts/corpus-disk.sh")], check=True)
os.environ["QEMU_DRIVES"] = "-drive file=%s,format=raw,if=none,id=corp,readonly=on -device virtio-blk-device,drive=corp" % _img
carry = {}
if a.fast:
    import glob
    runs = glob.glob(os.path.join(R, "corpus/run-*.json"))
    base = os.path.join(R, "corpus/run-%s.json" % a.base) if a.base else max((f for f in runs if os.path.basename(f) != "run-%s.json" % a.tag), key=os.path.getmtime)
    btag = os.path.basename(base)[4:-5]
    for r0 in json.load(open(base)):
        # carry only apps that were clean AND had their own window in front (fg=False results from older runs used a weaker
        # foreground check and would otherwise never be re-tested)
        if r0.get("install") == "OK" and r0.get("launch") == "ok" and not r0.get("fatal") and r0.get("foreground"):
            r0 = dict(r0); r0["carried"] = r0.get("carried") or btag; carry[r0["pkg"]] = r0
    carry = {k: v for k, v in carry.items() if k in {c["pkg"] for c in corpus} and k not in a.retest.split(",")}
    print("fast mode: base=%s, carrying %d clean apps, testing %d" % (btag, len(carry), len(corpus) - len(carry)), flush=True)
shotdir = os.path.join(R, "artifacts/shots/corpus-" + a.tag); os.makedirs(shotdir, exist_ok=True)
out = os.path.join(R, "corpus/run-%s.json" % a.tag)
# every run starts from the pristine /data (leftovers of killed runs and the space system_server keeps pinned after uninstall would skew results)
import subprocess
pr = os.path.join(R, "artifacts/qemu_arm/userdata.pristine.img")
if os.path.exists(pr) and not (a.fast and all(c["pkg"] in carry for c in corpus)): subprocess.run(["cp", "-c", pr, os.path.join(R, "artifacts/qemu_arm/userdata.raw.img")], check=True)
results = []
def save(): json.dump(results, open(out, "w"), indent=1)
if a.fast and all(c["pkg"] in carry for c in corpus):
    results = [carry[c["pkg"]] for c in corpus]; save(); print("nothing to test; results:", out); sys.exit(0)
q = qemu_lib.Qemu()
try:
    assert q.wait_for(r"(?m)^1\s*$", timeout=900, poll="getprop sys.boot_completed"), "boot failed"
    q.send("svc power stayon true", 6); time.sleep(15)
    q.send("input keyevent 224", 8); q.send("input keyevent 82", 10)
    if os.environ.get("CORPUS_SETUP"): print("setup:", q.sh(os.environ["CORPUS_SETUP"], 8))   # e.g. "setprop persist.sys.jbr_sdk_auto 1"
    n = q.send("ls /mnt/corpus", 6).count(".apk"); print("apks visible in guest:", n); assert n, "corpus disk not mounted"
    for app in corpus:
        if app["pkg"] in carry:
            results.append(carry[app["pkg"]]); save(); continue
        r = dict(pkg=app["pkg"], minSdk=app["minSdk"], targetSdk=app["targetSdk"], apk=app["apk"]); t0 = time.time()
        q.sh("logcat -c", 5)
        o = q.run("pm install -r /mnt/corpus/%s" % app["apk"], r"Success|Failure[^\n]*", 240)
        m = re.search(r"Success|Failure \[([A-Z_]+)", o); r["install"] = ("OK" if m and m.group(0) == "Success" else (m.group(1) if m and m.group(1) else "TIMEOUT"))
        if r["install"] == "OK":
            if os.environ.get("CORPUS_ADAPTIVE"):   # ART: wait only as long as dex2oat is really running (max CORPUS_PRELAUNCH s)
                _t = time.time()
                while time.time() - _t < int(os.environ.get("CORPUS_PRELAUNCH", "120")):
                    time.sleep(1)
                    if "dex2oat" not in q.sh("ps | grep [d]ex2oat", 5): break
            else:
                time.sleep(int(os.environ.get("CORPUS_PRELAUNCH", "0")))   # ART: let the background dex2oat of the new app finish
            # --pct-syskeys 0: monkey aborts (-5) on a machine with no physical keys (arm64 virt)
            o = q.run("monkey --pct-syskeys 0 -p %s -c android.intent.category.LAUNCHER 1" % app["pkg"], r"Events injected: \d|monkey aborted|No activities found", 90)
            r["launch"] = "ok" if "Events injected: 1" in o else ("no-activity" if "No activities" in o else "monkey-fail")
            if os.environ.get("CORPUS_ADAPTIVE") and r["launch"] == "ok":   # leave as soon as the app's window has focus (+4 s for the first frame), max CORPUS_SETTLE s
                _t = time.time()
                while time.time() - _t < int(os.environ.get("CORPUS_SETTLE", "45")):
                    if app["pkg"] in q.sh("dumpsys window windows | grep mCurrentFocus", 6): time.sleep(3); break
                    time.sleep(1)
            elif r["launch"] == "ok":
                time.sleep(int(os.environ.get("CORPUS_SETTLE", "8")))
            if a.scroll and r["launch"] == "ok":   # list/nested scrolling paths crash only on a gesture (C33 class of bugs)
                q.send("input swipe 512 600 512 200", 4); q.send("input swipe 512 250 512 650", 4); time.sleep(3)
            logs = q.run("logcat -d -v brief *:E DEBUG:I", r"\$ $", 25)   # DEBUG:I = debuggerd tombstone header: native crashes (faircode libfairemail) have no FATAL EXCEPTION
            fe = re.findall(r"FATAL EXCEPTION[^\n]*\n(?:[^\n]*\n){0,3}", logs)
            mine = [f for f in fe if app["pkg"] in f or "Process: " + app["pkg"] in f] or [f for f in fe if "java." in f or "Error" in f]
            if not mine:   # ACRA/crash reporters catch the exception and kill the process without FATAL EXCEPTION (Amaze, ac3w)
                acra = re.search(r"ACRA caught a [^\n]*%s[^\n]*\n(?:[^\n]*\n){0,3}" % re.escape(app["pkg"]), logs)
                if acra: mine = [acra.group(0)]; r["crash_reporter"] = True
            nat = re.search(r"pid: \d+, tid: \d+[^\n]*>>> %s <<<[^\n]*\n[^\n]*(signal \d+ \([A-Z]+\))" % re.escape(app["pkg"]), logs)
            if nat and not mine: mine = [nat.group(0)]; r["native_crash"] = nat.group(1)
            r["fatal"] = bool(mine)
            if mine and not r.get("native_crash"):   # root cause: the long stack trace above is cut by the console capture, the "Caused by" lines are what matters
                cb = q.sh("logcat -d -v brief '*:E' | grep -e 'Caused by'", 12)
                cl = [re.sub(r"^[A-Z]/\S+\s*\(\s*\d+\):\s*", "", l).strip() for l in cb.splitlines() if "Caused by" in l and "grep" not in l]
                if cl: r["cause"] = [c[:200] for c in cl[-3:]]
            lc = re.search(r"FATAL EXCEPTION[^\n]*\n(?:[^\n]*\n){0,1}[^\n]*Process: com\.android\.launcher[^\n]*\n(?:[^\n]*\n){0,8}", logs)
            if lc:   # the stock Launcher crashed while this app ran (shows as a dialog in the screenshot): keep the trace
                r["launcher_crash"] = True; os.makedirs(os.path.join(R, "artifacts/logs/launcher-crash-%s" % a.tag), exist_ok=True)
                open(os.path.join(R, "artifacts/logs/launcher-crash-%s/%s.txt" % (a.tag, app["pkg"])), "w").write(lc.group(0))
            if mine:
                ex = re.search(r"([A-Za-z0-9_.$]+(?:Error|Exception))[:\s]?([^\n]{0,240})", mine[0]); r["exception"] = (ex.group(1) + ": " + ex.group(2)).strip()[:260] if ex else mine[0][:200]
            fo = q.run("dumpsys window windows | grep Focus", r"\$ $", 20)
            cf = re.search(r"mCurrentFocus=(.*)", fo); cf = cf.group(1) if cf else ""
            fa = re.search(r"mFocusedApp=(.*)", fo); fa = fa.group(1) if fa else ""
            # the app's own window has focus (mCurrentFocus: mFocusedApp alone can still name an app whose window is gone, e.g. VLC
            # in ac3u) -- or a window WITHOUT an activity path (a dialog: Compose dialogs are not titled with the package, satunes
            # ac3w) has focus while mFocusedApp is the app
            r["foreground"] = app["pkg"] in cf or (app["pkg"] in fa and cf.strip() != "" and "/" not in cf and "null" not in cf)
            if not r["foreground"]:   # which window is in front instead (permission dialog, crash dialog, launcher ...)
                r["focus"] = cf.strip()[-100:]
            r["nonblack"] = round(q.shot("corpus-%s/%s" % (a.tag, app["pkg"])), 2)
            q.sh("am force-stop %s" % app["pkg"], 8)
            q.run("pm uninstall %s" % app["pkg"], r"Success|Failure", 60)
        dfo = q.sh("df /data", 6); dm = re.search(r"/data\s+\S+\s+\S+\s+(\d+)([KMG])", dfo)   # free space after the app is gone: a rising "used" = leak
        if dm: r["data_free_mb"] = round(int(dm.group(1)) * {"K": 1 / 1024, "M": 1, "G": 1024}[dm.group(2)])
        if r["install"] != "OK" or r.get("fatal"):
            ld = os.path.join(R, "artifacts/logs/corpus-%s" % a.tag); os.makedirs(ld, exist_ok=True)
            wl = q.run("logcat -d -v brief *:W", r"\$ $", 25)
            # only the crashing/failing app's evidence: runtime crash blocks, verifier, dex and install messages (no system_server noise)
            keep = [l for l in wl.splitlines() if re.search(r"AndroidRuntime|VFY|Verifier|dalvikvm|PackageParser|dexopt|installd", l) and "System.err" not in l and "unable to resolve" not in l and "unable to find class referenced" not in l]
            open(os.path.join(ld, app["pkg"] + ".log"), "w").write("\n".join(keep)[:30000])
        r["secs"] = round(time.time() - t0); results.append(r); save()
        print("%-45s min=%-2s install=%-34s %s" % (r["pkg"], r["minSdk"], r["install"], ("launch=%s fatal=%s fg=%s %s" % (r.get("launch"), r.get("fatal"), r.get("foreground"), r.get("exception", ""))) if r["install"] == "OK" else "") + " free=%sMB" % r.get("data_free_mb"), flush=True)
finally:
    q.stop(os.path.join(R, "artifacts/logs/corpus-run-%s.log" % a.tag)); save()
    print("results:", out)
