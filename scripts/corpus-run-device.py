#!/usr/bin/env python3
"""Run the APK corpus on a real device over adb: install, launch (monkey), detect crashes, screenshot, uninstall.

usage: scripts/corpus-run-device.py [--limit N] [--only pkg,pkg] [--tag name] [--fast [--base TAG]]
                                    [--scroll] [--retest pkg,pkg] [--serial SERIAL]
                                    [--corpus PATH] [--apks DIR]

Outputs:
  corpus/run-device-<tag>.json  (same JSON schema as corpus/run-*.json; compare with scripts/corpus-diff.py <base> device-<tag>)
  artifacts/shots/corpus-device-<tag>/<pkg>.png
  artifacts/logs/corpus-device-<tag>/<pkg>.log  (on install failure or fatal)
"""
import argparse
import glob
import json
import os
import re
import struct
import subprocess
import sys
import tempfile
import time

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def adb_cmd(serial, *args, timeout=60):
    cmd = ["adb"]
    if serial:
        cmd += ["-s", serial]
    cmd += list(args)
    try:
        p = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        return p.returncode, (p.stdout or "") + (p.stderr or "")
    except subprocess.TimeoutExpired as e:
        out = (e.stdout or b"").decode("utf-8", "replace") if isinstance(e.stdout, bytes) else (e.stdout or "")
        err = (e.stderr or b"").decode("utf-8", "replace") if isinstance(e.stderr, bytes) else (e.stderr or "")
        return -1, out + err + "\nTIMEOUT"


def adb_shell(serial, shell_cmd, timeout=60):
    return adb_cmd(serial, "shell", shell_cmd, timeout=timeout)


def get_screen_size(serial):
    _, out = adb_shell(serial, "dumpsys window displays", timeout=15)
    m = re.search(r"init=(\d+)x(\d+)", out) or re.search(r"cur=(\d+)x(\d+)", out)
    if m:
        return int(m.group(1)), int(m.group(2))
    return 480, 800


def png_nonblack(png_path):
    """Compute fraction of non-black pixels from a PNG using macOS sips -> BMP."""
    if not os.path.exists(png_path) or os.path.getsize(png_path) == 0:
        return 0.0
    fd, bmp_path = tempfile.mkstemp(suffix=".bmp")
    os.close(fd)
    try:
        res = subprocess.run(
            ["sips", "-s", "format", "bmp", png_path, "--out", bmp_path],
            capture_output=True,
            timeout=20,
        )
        if res.returncode != 0 or not os.path.exists(bmp_path):
            return 0.0
        with open(bmp_path, "rb") as f:
            d = f.read()
        if len(d) < 54 or d[:2] != b"BM":
            return 0.0
        offset = struct.unpack_from("<I", d, 10)[0]
        bpp = struct.unpack_from("<H", d, 28)[0]
        step = max(3, bpp // 8)
        px = d[offset:]
        stride = step * 97
        if len(px) < 3:
            return 0.0
        nonblack = sum(1 for i in range(0, len(px) - 2, stride) if px[i] or px[i + 1] or px[i + 2])
        return round(nonblack / max(1, len(px) // stride), 2)
    except Exception:
        return 0.0
    finally:
        if os.path.exists(bmp_path):
            os.remove(bmp_path)


def take_screenshot(serial, local_png):
    remote = "/data/local/tmp/_corpus_shot.png"
    adb_shell(serial, "rm -f " + remote, timeout=10)
    rc, _ = adb_shell(serial, "screencap -p " + remote, timeout=20)
    if rc != 0:
        return 0.0
    rc, _ = adb_cmd(serial, "pull", remote, local_png, timeout=20)
    adb_shell(serial, "rm -f " + remote, timeout=10)
    if rc != 0:
        return 0.0
    return png_nonblack(local_png)


def resolve_base_run(base_arg, current_out):
    if base_arg:
        candidates = [
            os.path.join(R, "corpus/run-device-%s.json" % base_arg),
            os.path.join(R, "corpus/run-%s.json" % base_arg),
        ]
        for c in candidates:
            if os.path.exists(c):
                return c
        raise FileNotFoundError("Base run not found for --base %s (tried %s)" % (base_arg, ", ".join(candidates)))
    device_runs = [f for f in glob.glob(os.path.join(R, "corpus/run-device-*.json")) if os.path.abspath(f) != os.path.abspath(current_out)]
    if device_runs:
        return max(device_runs, key=os.path.getmtime)
    all_runs = [f for f in glob.glob(os.path.join(R, "corpus/run-*.json")) if os.path.abspath(f) != os.path.abspath(current_out)]
    if not all_runs:
        raise FileNotFoundError("No previous corpus/run-*.json found for --fast")
    return max(all_runs, key=os.path.getmtime)


def main():
    ap = argparse.ArgumentParser(description="Run APK corpus on a real Android device over adb.")
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--only", default="")
    ap.add_argument("--tag", default=time.strftime("%Y%m%d-%H%M"))
    ap.add_argument("--fast", action="store_true")
    ap.add_argument("--base", default="")
    ap.add_argument("--scroll", action="store_true", help="after launch, swipe up/down once")
    ap.add_argument("--retest", default="", help="fast mode: comma-separated packages to test again even if clean in the base run")
    ap.add_argument("--serial", "-s", default=os.environ.get("ANDROID_SERIAL", ""), help="adb device serial")
    ap.add_argument("--corpus", default=os.path.join(R, "corpus/corpus.json"), help="path to corpus.json")
    ap.add_argument("--apks", default=os.path.join(R, "corpus/apks"), help="directory containing APK files")
    ap.add_argument("--install-timeout", type=int, default=240, help="adb install timeout in seconds")
    a = ap.parse_args()

    with open(a.corpus) as f:
        corpus = json.load(f)
    if a.only:
        only_set = set(a.only.split(","))
        corpus = [c for c in corpus if c["pkg"] in only_set]
    corpus.sort(key=lambda c: (c["minSdk"], c["pkg"]))
    if a.limit:
        corpus = corpus[: a.limit]

    out = os.path.join(R, "corpus/run-device-%s.json" % a.tag)
    shotdir = os.path.join(R, "artifacts/shots/corpus-device-" + a.tag)
    os.makedirs(shotdir, exist_ok=True)
    os.makedirs(os.path.dirname(out), exist_ok=True)

    carry = {}
    if a.fast:
        base_path = resolve_base_run(a.base, out)
        btag = os.path.basename(base_path)[4:-5]  # strip "run-" and ".json"
        with open(base_path) as f:
            base_data = json.load(f)
        for r0 in (base_data if isinstance(base_data, list) else base_data["results"]):
            if r0.get("install") == "OK" and r0.get("launch") == "ok" and not r0.get("fatal") and r0.get("foreground"):
                r0 = dict(r0)
                r0["carried"] = r0.get("carried") or btag
                carry[r0["pkg"]] = r0
        retest_set = set(a.retest.split(",")) if a.retest else set()
        corpus_pkgs = {c["pkg"] for c in corpus}
        carry = {k: v for k, v in carry.items() if k in corpus_pkgs and k not in retest_set}
        print("fast mode: base=%s, carrying %d clean apps, testing %d" % (btag, len(carry), len(corpus) - len(carry)), flush=True)

    results = []

    def save():
        with open(out, "w") as f:
            json.dump(results, f, indent=1)

    if a.fast and all(c["pkg"] in carry for c in corpus):
        results = [carry[c["pkg"]] for c in corpus]
        save()
        print("nothing to test; results:", out)
        return

    rc, _ = adb_cmd(a.serial, "wait-for-device", timeout=30)
    if rc != 0:
        raise RuntimeError("adb wait-for-device failed")
    _, boot = adb_shell(a.serial, "getprop sys.boot_completed", timeout=10)
    if boot.strip() != "1":
        raise RuntimeError("device not booted (sys.boot_completed=%r)" % boot.strip())

    adb_shell(a.serial, "svc power stayon true", timeout=10)
    adb_shell(a.serial, "input keyevent 224", timeout=10)
    adb_shell(a.serial, "input keyevent 82", timeout=10)
    sw, sh = get_screen_size(a.serial)

    try:
        for app in corpus:
            if app["pkg"] in carry:
                results.append(carry[app["pkg"]])
                save()
                continue

            r = dict(pkg=app["pkg"], minSdk=app["minSdk"], targetSdk=app["targetSdk"], apk=app["apk"])
            t0 = time.time()
            apk_path = os.path.join(a.apks, app["apk"])
            if not os.path.exists(apk_path):
                r["install"] = "MISSING_APK"
                r["secs"] = round(time.time() - t0)
                results.append(r)
                save()
                print("%-45s min=%-2s install=%-34s" % (r["pkg"], r["minSdk"], r["install"]), flush=True)
                continue

            adb_cmd(a.serial, "logcat", "-c", timeout=10)
            rc, o = adb_cmd(a.serial, "install", "-r", apk_path, timeout=a.install_timeout)
            m = re.search(r"Success|Failure \[([A-Z_]+)", o)
            if m and m.group(0) == "Success":
                r["install"] = "OK"
            elif m and m.group(1):
                r["install"] = m.group(1)
            elif rc == -1:
                r["install"] = "TIMEOUT"
            else:
                r["install"] = "FAIL"

            if r["install"] == "OK":
                _, o = adb_shell(
                    a.serial,
                    "monkey -p %s -c android.intent.category.LAUNCHER 1" % app["pkg"],
                    timeout=90,
                )
                r["launch"] = "ok" if "Events injected: 1" in o else ("no-activity" if "No activities" in o else "monkey-fail")
                time.sleep(8)

                if a.scroll and r["launch"] == "ok":
                    x = sw // 2
                    adb_shell(a.serial, "input swipe %d %d %d %d" % (x, int(sh * 0.78), x, int(sh * 0.26)), timeout=15)
                    adb_shell(a.serial, "input swipe %d %d %d %d" % (x, int(sh * 0.32), x, int(sh * 0.84)), timeout=15)
                    time.sleep(3)

                _, logs = adb_cmd(a.serial, "logcat", "-d", "-v", "brief", "*:E", timeout=25)
                fe = re.findall(r"FATAL EXCEPTION[^\n]*\n(?:[^\n]*\n){0,3}", logs)
                mine = [f for f in fe if app["pkg"] in f or "Process: " + app["pkg"] in f] or [
                    f for f in fe if "java." in f or "Error" in f
                ]
                if not mine:
                    acra = re.search(r"ACRA caught a [^\n]*%s[^\n]*\n(?:[^\n]*\n){0,3}" % re.escape(app["pkg"]), logs)
                    if acra:
                        mine = [acra.group(0)]
                        r["crash_reporter"] = True
                r["fatal"] = bool(mine)

                lc = re.search(
                    r"FATAL EXCEPTION[^\n]*\n(?:[^\n]*\n){0,1}[^\n]*Process: com\.android\.launcher[^\n]*\n(?:[^\n]*\n){0,8}",
                    logs,
                )
                if lc:
                    r["launcher_crash"] = True
                    lcp = os.path.join(R, "artifacts/logs/launcher-crash-device-%s" % a.tag)
                    os.makedirs(lcp, exist_ok=True)
                    with open(os.path.join(lcp, app["pkg"] + ".txt"), "w") as lf:
                        lf.write(lc.group(0))

                if mine:
                    ex = re.search(r"([A-Za-z0-9_.$]+(?:Error|Exception))[:\s]?([^\n]{0,240})", mine[0])
                    r["exception"] = (ex.group(1) + ": " + ex.group(2)).strip()[:260] if ex else mine[0][:200]

                _, fo = adb_shell(a.serial, "dumpsys window windows", timeout=20)
                cf_m = re.search(r"mCurrentFocus=(.*)", fo)
                cf = cf_m.group(1).strip() if cf_m else ""
                fa_m = re.search(r"mFocusedApp=(.*)", fo)
                fa = fa_m.group(1).strip() if fa_m else ""
                r["foreground"] = app["pkg"] in cf or (
                    app["pkg"] in fa and cf != "" and "/" not in cf and "null" not in cf
                )
                if not r["foreground"]:
                    r["focus"] = cf[-100:]

                r["nonblack"] = take_screenshot(a.serial, os.path.join(shotdir, app["pkg"] + ".png"))
                adb_shell(a.serial, "am force-stop %s" % app["pkg"], timeout=10)
                adb_cmd(a.serial, "uninstall", app["pkg"], timeout=60)

            _, dfo = adb_shell(a.serial, "df /data", timeout=10)
            dm = re.search(r"/data\s+\S+\s+\S+\s+(\d+(?:\.\d+)?)([KMG])", dfo)
            if dm:
                r["data_free_mb"] = round(float(dm.group(1)) * {"K": 1 / 1024, "M": 1, "G": 1024}[dm.group(2)])

            if r["install"] != "OK" or r.get("fatal"):
                ld = os.path.join(R, "artifacts/logs/corpus-device-%s" % a.tag)
                os.makedirs(ld, exist_ok=True)
                _, wl = adb_cmd(a.serial, "logcat", "-d", "-v", "brief", "*:W", timeout=25)
                keep = [
                    l
                    for l in wl.splitlines()
                    if re.search(r"AndroidRuntime|VFY|Verifier|dalvikvm|PackageParser|dexopt|installd", l)
                    and "System.err" not in l
                    and "unable to resolve" not in l
                    and "unable to find class referenced" not in l
                ]
                with open(os.path.join(ld, app["pkg"] + ".log"), "w") as lf:
                    lf.write("\n".join(keep)[:30000])

            r["secs"] = round(time.time() - t0)
            results.append(r)
            save()
            status_tail = (
                "launch=%s fatal=%s fg=%s %s" % (r.get("launch"), r.get("fatal"), r.get("foreground"), r.get("exception", ""))
                if r["install"] == "OK"
                else ""
            )
            print(
                "%-45s min=%-2s install=%-34s %s free=%sMB"
                % (r["pkg"], r["minSdk"], r["install"], status_tail, r.get("data_free_mb")),
                flush=True,
            )
    finally:
        save()
        print("results:", out)


if __name__ == "__main__":
    main()
