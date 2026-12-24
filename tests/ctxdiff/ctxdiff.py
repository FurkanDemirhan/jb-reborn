#!/usr/bin/env python3
"""ctxdiff.py run ref|ours --serial S [--areas a,b] [--no-install]  -> ref.tsv / ours.tsv
   ctxdiff.py report [ref.tsv ours.tsv]                            -> diff.tsv
   ctxdiff.py selfcheck"""
import argparse, collections, importlib.util, os, re, subprocess, sys, time
D = os.path.dirname(os.path.abspath(__file__)); R = os.path.dirname(os.path.dirname(D))
spec = importlib.util.spec_from_file_location("apidiff", os.path.join(R, "scripts/api-diff.py")); apidiff = importlib.util.module_from_spec(spec); spec.loader.exec_module(apidiff)
PKG = "jbr.ctxdiff"; SPLITS = ["aaa_native", "bbb_assets", "ccc_feature", "config.fr"]
AREAS = "ctx res theme config split pm loader files locale system provider sqlite prefs handler parcel view text webview component activity".split()
# internal storage (4.2 needs a permission for the SD card): read as root on our ROM, with run-as on the reference
OUT = "/data/data/%s/files/ctxdiff.tsv" % PKG
def on_out(cmd): return "%s %s 2>/dev/null || run-as %s %s files/ctxdiff.tsv 2>/dev/null" % (cmd, OUT, PKG, cmd)

def adb(serial, *a, check=True, timeout=120):
    p = subprocess.run(["adb", "-s", serial] + list(a), capture_output=True, timeout=timeout)
    o = (p.stdout + p.stderr).decode("utf-8", "replace").replace("\r", "")
    if check and p.returncode: sys.exit("adb %s: %s" % (" ".join(a), o))
    return o

def install(name, s):
    adb(s, "uninstall", PKG, check=False)
    apks = [os.path.join(D, "out", n + ".apk") for n in ["base"] + SPLITS]
    if name == "ref":
        adb(s, "install-multiple", *apks); return
    d = "/data/local/tmp/ctxdiff"   # 4.2 has no `pm install-create`: our pm takes the splits in the path (r128)
    adb(s, "shell", "mkdir -p %s; chmod 755 %s" % (d, d))
    for f in apks: adb(s, "push", f, d + "/")
    adb(s, "shell", "chmod 644 %s/*" % d)
    path = "%s/base.apk?jbr_splits=%s" % (d, ":".join("%s/%s.apk" % (d, n) for n in SPLITS))
    out = adb(s, "shell", "pm install '%s'" % path, check=False)
    if "Success" in out: time.sleep(10); return
    print(out)
    sys.exit("not installed")

def run(name, s, areas, noinstall):
    if not noinstall: install(name, s)
    out, todo = [], areas
    while todo:
        adb(s, "shell", "input keyevent 224; wm dismiss-keyguard", check=False)
        adb(s, "shell", "am force-stop %s; %s" % (PKG, on_out("rm")), check=False)
        time.sleep(1)
        adb(s, "shell", "am start -n %s/.Main --es areas %s" % (PKG, ",".join(todo)))
        text, last, still = "", "", 0
        while not re.search(r"(?m)^END$", text):
            time.sleep(3)
            text = adb(s, "shell", on_out("cat"), check=False)
            still = still + 1 if text == last else 0; last = text
            alive = re.search(r"\b%s\n" % PKG.replace(".", r"\."), adb(s, "shell", "ps; ps -A 2>/dev/null", check=False) + "\n")
            if (still >= 3 and not alive) or still >= 30: break
        out.append(text.replace("\nEND\n", "\n"))
        if re.search(r"(?m)^END$", text): break
        begun = re.findall(r"(?m)^B\t(\w+)\t(.*)$", text)
        if not begun: sys.exit("app did not run: " + adb(s, "shell", "logcat -d -s AndroidRuntime:E CTXDIFF:*", check=False)[-2000:])
        area, call = begun[-1]
        verdict = "CRASH" if still < 30 else "TIMEOUT"
        out.append("%s\t%s\t%s\n" % (area, call, verdict))
        print("%s in %s / %s, continuing with the next area" % (verdict, area, call))
        todo = todo[todo.index(area) + 1:]
    path = os.path.join(D, name + ".tsv")
    open(path, "w").write("".join(out))
    r = read(path)
    print("wrote %s: %d calls, %d with a value, %d exceptions" % (path, len(r), sum(not v.startswith("!") for v in r.values()), sum(v.startswith("!") for v in r.values())))

def read(path):
    res = {}
    for ln in open(path, errors="replace"):
        p = ln.rstrip("\n").split("\t")
        if len(p) == 3 and p[0] != "B": res[(p[0], p[1])] = p[2]
    return res

def judge(ours, ref):
    if ours == ref: return "same"
    if ours is None: return "not-run-ours"
    if ref is None: return "not-run-ref"
    if ours in ("CRASH", "TIMEOUT"): return "crash"
    if ours.startswith("!") and not ref.startswith("!"): return "throws"
    return apidiff.difference(ours, ref)

def report(ref, ours):
    a, b = read(ref), read(ours)
    keys = list(a) + [k for k in b if k not in a]
    rows = [(judge(b.get(k), a.get(k)), k[0], k[1], b.get(k, "-"), a.get(k, "-")) for k in keys]
    order = ["crash", "throws", "differs", "lenient", "tostring", "not-run-ours", "not-run-ref", "same"]
    rows.sort(key=lambda r: order.index(r[0]))
    with open(os.path.join(D, "diff.tsv"), "w") as f:
        f.write("verdict\tarea\tcall\tours\tandroid10\n" + "".join("\t".join(r) + "\n" for r in rows if r[0] != "same"))
    print(dict(collections.Counter(r[0] for r in rows)))

def selfcheck():
    assert judge("1", "1") == "same" and judge("2", "1") == "differs" and judge("!X", "1") == "throws" and judge("1", "!X") == "lenient"
    assert judge("!Y", "!X") == "lenient" and judge(None, "1") == "not-run-ours" and judge("CRASH", "1") == "crash"
    print("ok")

if __name__ == "__main__":
    ap = argparse.ArgumentParser(); ap.add_argument("cmd", choices=["run", "report", "selfcheck"]); ap.add_argument("args", nargs="*"); ap.add_argument("--serial"); ap.add_argument("--areas"); ap.add_argument("--no-install", action="store_true")
    a = ap.parse_args()
    if a.cmd == "run":
        if a.args[:1] not in (["ref"], ["ours"]) or not a.serial: sys.exit("run ref|ours --serial S")
        run(a.args[0], a.serial, a.areas.split(",") if a.areas else AREAS, a.no_install)
    elif a.cmd == "report": report(*(a.args or [os.path.join(D, "ref.tsv"), os.path.join(D, "ours.tsv")]))
    else: selfcheck()
