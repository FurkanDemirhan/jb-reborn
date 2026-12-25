#!/usr/bin/env python3
"""api-diff: run the members we implemented, and those 4.2.2 already had (status base), on a device and compare the results with real Android 10.
usage: scripts/api-diff.py build                      (docker: tests/apidiff/Probe.java -> artifacts/apidiff/probe.jar)
       scripts/api-diff.py run ours [--serial S]      our ROM (phone or QEMU over adb)
       scripts/api-diff.py run ref  --serial S        an Android 10 device / emulator
       scripts/api-diff.py report                     -> docs/api-tracker/behaviour.csv + BEHAVIOUR.md (api-tracker.py reads the csv)
       scripts/api-diff.py selfcheck
Only side-effect-free value classes are called (SAFE below), as the `shell` user, because the ROM's adb shell is root."""
import argparse, collections, csv, os, re, subprocess, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(R, "artifacts/apidiff"); DOC = os.path.join(R, "docs/api-tracker")
SAFE = re.compile(r"""^(java\.lang\.(?!(Runtime|Process|ProcessBuilder|System|Thread|ThreadGroup|ClassLoader|SecurityManager|Compiler)(\.|$))
 |java\.util\.(?!(logging|prefs)\.) |java\.math\. |java\.text\. |java\.time\. |java\.nio\.(?!(file|channels)\.) |org\.json\.
 |android\.util\.(?!AtomicFile) |android\.text\. |android\.graphics\.
 |android\.os\.(Bundle|PersistableBundle|BaseBundle|LocaleList)(\.|$) |android\.net\.(Uri|LinkAddress)(\.|$)
 |android\.content\.(Intent|IntentFilter|ContentValues|ComponentName|ContentUris|ClipData|ClipDescription|UriMatcher)(\.|$)
 |android\.view\.(MotionEvent|KeyEvent|Gravity)(\.|$) |android\.view\.accessibility\.Accessibility(NodeInfo|Event|WindowInfo|Record)(\.|$)
 |android\.media\.(MediaFormat|AudioAttributes|AudioFormat|MediaDescription|MediaMetadata)(\.|$)
 |android\.app\.(Notification|NotificationChannel|NotificationChannelGroup|Person|RemoteAction|PictureInPictureParams|job\.JobInfo)(\.|$)
 |android\.location\.(Location|Address)(\.|$) |android\.telephony\.PhoneNumberUtils(\.|$))""", re.X)
# data holders are safe in any android.* package (the probe also skips action verbs, see Probe.ACTION)
DATA = re.compile(r"^android\.(?!provider\.|hardware\.|webkit\.|test\.)[\w.]*?\.\w*(Builder|Info|Config|Configuration|Params|Parameters|Attributes|Format|Spec|Description"
                  r"|Range|Capabilities|Span|Policy|Record|Profile|Request|Response|Result|Metrics|State|Event|Options|Metadata|Action|Extender|Style)(\.|$)")
BROKEN = ("!UnsupportedOperationException", "!NoSuchMethodError", "!NoSuchFieldError", "!AbstractMethodError", "!UnsatisfiedLinkError",
          "!NoClassDefFoundError", "!NoSuchMethod", "!NoMethod", "!NoSuchFieldException", "!NoClass", "!VerifyError")

def targets():
    out = []
    for x in csv.DictReader(open(os.path.join(DOC, "members.csv"))):
        if x["scope"] == "in" and x["status"] in ("base", "done", "partial", "stub") and x["type"] != "constructor" and (SAFE.match(x["cls"]) or DATA.match(x["cls"])):
            out.append((x["cls"], x["member"], x["type"], x["status"]))
    return out

def build():
    os.makedirs(ART, exist_ok=True)
    subprocess.run(["docker", "run", "--rm", "--platform", "linux/amd64", "-v", R + ":/w", "-v", R + "/tools/j1:/opt/j1", "jbr-builder", "sh", "-c",
                    "set -e; J=/opt/j1/jdk17-x64/bin; mkdir -p /tmp/p; $J/javac --release 8 -nowarn -d /tmp/p /w/tests/apidiff/*.java; cd /tmp/p; "
                    "$J/java -cp /opt/j1/r8.jar com.android.tools.r8.D8 --min-api 24 --lib /opt/j1/jdk17-x64 --output /w/artifacts/apidiff/probe.jar *.class"], check=True)
    print("built artifacts/apidiff/probe.jar")

def run(name, serial):
    adb = ["adb"] + (["-s", serial] if serial else [])
    t = targets()
    with open(os.path.join(ART, "targets.tsv"), "w") as f:
        f.write("".join("%s\t%s\t%s\n" % x[:3] for x in t))
    d = "/data/local/tmp/apidiff"
    subprocess.run(adb + ["shell", "mkdir -p %s; chmod 755 %s" % (d, d)], check=True, capture_output=True)
    # build each receiver the way the reference run did, so the two results can be compared
    ref = read("ref") if name != "ref" else {}
    with open(os.path.join(ART, "hints.tsv"), "w") as f:
        f.write("".join("%s\t%s\t%s\n" % (c, s, r.partition("~~")[0]) for (c, m), sigs in ref.items() for s, r in sigs.items() if "~~" in r))
    for fn in ("probe.jar", "targets.tsv", "hints.tsv"):
        subprocess.run(adb + ["push", os.path.join(ART, fn), d + "/" + fn], check=True, capture_output=True)
    subprocess.run(adb + ["shell", "chmod 644 %s/*" % d], check=True, capture_output=True)
    root = "uid=0" in subprocess.run(adb + ["shell", "id"], capture_output=True, text=True).stdout
    out, start, crashes, previous = [], 0, collections.Counter(), None
    for attempt in range(1000):                      # a native crash or a hang ends the process: skip that target and go on
        cmd = "cd / && CLASSPATH=%s/probe.jar app_process /system/bin Probe %s/targets.tsv %d %s/hints.tsv" % (d, d, start, d)
        if root: cmd = "su shell sh -c '%s'" % cmd
        try:
            run_ = subprocess.run(adb + ["shell", cmd], capture_output=True, timeout=1800)
            o = run_.stdout.decode("utf-8", "replace")
            err = run_.stderr.decode("utf-8", "replace")
        except subprocess.TimeoutExpired as e: o, err = (e.stdout or b"").decode("utf-8", "replace"), "timeout"
        o = o.replace("\r", "")
        out.append(o)
        if re.search(r"(?m)^END$", o): break
        begun = re.findall(r"(?m)^B\t(\d+)$", o)
        if not begun: sys.exit("probe did not start: " + o[-600:])
        start = int(begun[-1]) + 1
        out.append("\nR\t%s\t%s\tCRASH\n" % (begun[-1], t[int(begun[-1])][1]))
        print("crash at %s.%s, resuming" % t[int(begun[-1])][:2], flush=True)
        with open(os.path.join(ART, name + ".crashes"), "a" if attempt else "w") as f:   # why it died, for the next probe fix
            f.write("== %s.%s\n%s\n%s\n" % (t[int(begun[-1])][:2] + (o[-600:], err[-600:])))
        # jbr [AC221]: skip a whole class only after 8 members in a row died: one bad argument must not hide all of Paint
        c = t[start - 1][0]
        crashes[c] = crashes[c] + 1 if previous == start - 2 else 1   # previous = the last target that died
        previous = start - 1
        while crashes[c] >= 8 and start < len(t) and t[start][0] == c:   # the probe cannot build this class: do not restart for every member
            out.append("R\t%d\t%s\tCRASH\n" % (start, t[start][1])); start += 1
    else: sys.exit("gave up after 1000 crashes")
    with open(os.path.join(ART, name + ".tsv"), "w") as f:
        for ln in "".join(out).split("\n"):
            p = ln.split("\t")
            if p[0] == "R" and len(p) == 4 and p[1].isdigit():
                f.write("%s\t%s\t%s\t%s\n" % (t[int(p[1])][0], t[int(p[1])][1], p[2], p[3]))
    print("wrote artifacts/apidiff/%s.tsv (%d targets)" % (name, len(t)))

def sigs(name, serial):
    """every public constructor and method (full parameter types) of the in-scope classes, one file per system"""
    adb = ["adb"] + (["-s", serial] if serial else [])
    d = "/data/local/tmp/apidiff"
    subprocess.run(adb + ["shell", "mkdir -p %s; chmod 755 %s" % (d, d)], check=True, capture_output=True)
    for fn in ("probe.jar", "classes.txt"):
        subprocess.run(adb + ["push", os.path.join(ART, fn), d + "/" + fn], check=True, capture_output=True)
    subprocess.run(adb + ["shell", "chmod 644 %s/*" % d], check=True, capture_output=True)
    root = "uid=0" in subprocess.run(adb + ["shell", "id"], capture_output=True, text=True).stdout
    cmd = "cd / && CLASSPATH=%s/probe.jar app_process /system/bin Probe sigs %s/classes.txt" % (d, d)
    if root: cmd = "su shell sh -c '%s'" % cmd
    o = subprocess.run(adb + ["shell", cmd], capture_output=True, timeout=1800).stdout.decode("utf-8", "replace").replace("\r", "")
    if not re.search(r"(?m)^END$", o): sys.exit("sigs did not finish: " + o[-500:])
    open(os.path.join(ART, "sigs-%s.tsv" % name), "w").write(o)
    print("wrote sigs-%s.tsv (%d lines)" % (name, o.count("\n")))

def sigdiff():
    """overloads Android 10 has and we lack, for names that exist on our side (a missing name is the tracker's job)"""
    def load(n):
        have, absent = collections.defaultdict(set), set()
        for ln in open(os.path.join(ART, "sigs-%s.tsv" % n), errors="replace"):
            p = ln.rstrip("\n").split("\t")
            if p[0] == "S": have[p[1]].add(p[2])
            elif p[0] == "N": absent.add(p[1])
        return have, absent
    ref, _ = load("ref"); ours, absent = load("ours")
    out = []
    for c, ss in sorted(ref.items()):
        if c not in ours: continue
        names = {s.partition("(")[0] for s in ours[c]}
        ret = {s.partition(":")[0] for s in ours[c]}
        for s in sorted(ss):
            sig = s.partition(":")[0]
            if sig not in ret and sig.partition("(")[0] in names: out.append((c, s))
    with open(os.path.join(ART, "sigdiff.tsv"), "w") as f:
        f.write("".join("%s\t%s\n" % x for x in out))
    print("overloads missing on our side: %d in %d classes (classes absent on ours: %d)" % (len(out), len({c for c, _ in out}), len(absent)))

def read(name):
    p = os.path.join(ART, name + ".tsv")
    res = collections.defaultdict(dict)
    if os.path.exists(p):
        for ln in open(p, errors="replace"):
            c, m, sig, r = ln.rstrip("\n").split("\t", 3)
            res[(c, m)][sig] = r
    return res

SETTER = re.compile(r"^set (.*) before (.*) after (.*)$")
OBJ = re.compile(r"(void )?<\w+>")
def difference(o, a):
    """differs = wrong value or we throw; lenient = only the error handling differs; tostring = one side has no toString()"""
    if a.startswith("!"): return "lenient"
    if o.startswith("!"): return "differs"
    (ov, _, ot), (av, _, at) = o.partition("\u00a7"), a.partition("\u00a7")
    return "tostring" if ot == at and (OBJ.fullmatch(ov) or OBJ.fullmatch(av)) else "differs"

def align(o, a):
    """a result is value[\u00a7state\u00a7k=v..][\u00a7calls\u00a7..]: compare only what both sides reported (we may lack a getter: the tracker's job)"""
    def split(r):
        p = r.split("\u00a7")
        return p[0], {t: v.split("\u00a6") for t, v in zip(p[1::2], p[2::2])}
    (ov, os_), (av, as_) = split(o), split(a)
    if ov.startswith("built ") and av.startswith("built ") and ("state" in os_) != ("state" in as_): return ("nobuild", "nobuild")
    if "state" in os_ and "state" in as_:
        keys = {x.partition("=")[0] for x in os_["state"]} & {x.partition("=")[0] for x in as_["state"]}
        ov, av = (v + "".join(" " + x for x in s["state"] if x.partition("=")[0] in keys) for v, s in ((ov, os_), (av, as_)))
    if "calls" in os_ and "calls" in as_:
        ov, av = (v + " calls " + " ".join(s["calls"]) for v, s in ((ov, os_), (av, as_)))
    return (ov, av)

def judge(ours, ref):
    """(verdict, signature, ours, reference) for one member; ref None = no reference run"""
    skip = ("NORECV", "NONDETERMINISTIC")
    how = lambda r: r.partition("~~")[0] if "~~" in r else ""   # how the probe built the receiver
    val = lambda r: r.partition("~~")[2] if "~~" in r else r
    if ref is not None:
        cmp = [(s,) + align(val(r), val(ref[s])) for s, r in sorted(ours.items()) if s in ref and not s.startswith("now(") and how(r) == how(ref[s]) and val(r) not in skip and val(ref[s]) not in skip]
        cmp = [x for x in cmp if x[2] not in ("CRASH", "TIMEOUT", "!NoMethod", "nobuild") and x[1] != "nobuild"]   # one side could not run it
        bad = [x for x in cmp if x[1] != x[2]]
        for kind in ("differs", "lenient", "tostring"):
            for x in bad:
                if difference(x[1], x[2]) == kind: return (kind,) + x
        if cmp: return ("match", "", "", "")
    ours = {s: val(r) for s, r in ours.items()}
    for s, r in sorted(ours.items()):
        if r == "CRASH" and ref and "CRASH" in ref.values(): return ("untested", s, r, "CRASH")   # Android 10 crashes too: the probe built an invalid object
        if r in ("CRASH", "TIMEOUT"): return (r.lower(), s, r, "")
        if ref is None:
            if r.startswith(BROKEN): return ("throws", s, r, "")
            m = SETTER.match(r)
            if m and m.group(2) == m.group(3) != m.group(1) and s.endswith("#1"): return ("setter-lost", s, r, "")
    if all(r in skip for r in ours.values()): return ("untested", "", "", "")
    return ("ran", "", "", "")

def report():
    ours, ref = read("ours"), read("ref")
    if not ours: sys.exit("no artifacts/apidiff/ours.tsv: run `api-diff.py run ours` first")
    rows = []
    for c, m, typ, status in targets():
        o = ours.get((c, m))
        v = judge(o, ref.get((c, m)) if ref else None) if o else ("untested", "", "", "")
        rows.append([c, m, status, v[0], v[1], v[2], v[3]])
    with open(os.path.join(DOC, "behaviour.csv"), "w", newline="") as f:
        w = csv.writer(f, lineterminator="\n"); w.writerow(["cls", "member", "status", "behaviour", "signature", "ours", "android10"]); w.writerows(rows)
    n = collections.Counter(r[3] for r in rows)
    esc = lambda s: s.replace("|", "\\|").replace("`", "'")[:90]
    order = ("crash", "differs", "throws", "setter-lost", "timeout", "lenient", "tostring")
    bad = sorted((r for r in rows if r[3] in order), key=lambda r: (order.index(r[3]), r[0], r[1]))
    md = ["# Behaviour check (scripts/api-diff.py)", "",
          "Reference: %s. %d members in the safe value classes: %s." % ("Android 10" if ref else "**none yet** (only crashes, missing methods and lost setters are detected)",
                                                                       len(rows), ", ".join("%s %d" % kv for kv in n.most_common())),
          "`differs` = wrong result; `lenient` = Android 10 rejects the input and we accept it (or throws another exception); `tostring` = cosmetic.",
          "`ran` = returned without an obvious fault, NOT verified. `untested` = no instance could be built or the result is random.", "",
          "| class | member | verdict | call | ours | Android 10 |", "|---|---|---|---|---|---|"]
    md += ["| %s | %s | %s | %s | %s | %s |" % (r[0], r[1], r[3], esc(r[4]), esc(r[5]), esc(r[6])) for r in bad]
    open(os.path.join(DOC, "BEHAVIOUR.md"), "w").write("\n".join(md) + "\n")
    print(dict(n))

def selfcheck():
    assert SAFE.match("java.util.Calendar") and SAFE.match("android.os.Bundle") and SAFE.match("android.app.Notification.Builder")
    for c in ("java.lang.Runtime", "java.lang.System", "android.os.PowerManager", "android.telephony.SmsManager", "java.io.File",
              "android.app.WallpaperManager", "android.util.AtomicFile", "java.nio.channels.SocketChannel", "android.os.RecoverySystem"):
        assert not SAFE.match(c), c
    assert judge({"a()#0": "1"}, {"a()#0": "1"})[0] == "match" and judge({"a()#0": "1"}, {"a()#0": "2"})[0] == "differs"
    assert judge({"setX(int,)#1": "set 7 before 0 after 0"}, None)[0] == "setter-lost"
    assert judge({"setX(int,)#1": "set 7 before 0 after 7"}, None)[0] == "ran"
    assert judge({"a()#0": "this"}, {"a()#0": "!IllegalArgumentException"})[0] == "lenient"
    assert judge({"a": "CRASH"}, {"a": "CRASH"})[0] == "untested" and judge({"a": "CRASH"}, {"a()#0": "1"})[0] == "crash"
    assert judge({"a()#0": "<Color>"}, {"a()#0": "Color(0)"})[0] == "tostring" and judge({"a()#0": "1"}, {"a()#0": "CRASH"})[0] == "ran"
    assert judge({"a()#0": "of()~~1"}, {"a()#0": "of()~~1"})[0] == "match" and judge({"a()#0": "of()~~1"}, {"a()#0": "ctor()~~2"})[0] == "ran"
    assert judge({"a()#0": "nobuild"}, {"a()#0": "built 7 get 7"})[0] == "ran" and judge({"a()#0": "built 7 get 0"}, {"a()#0": "built 7 get 7"})[0] == "differs"
    assert judge({"a()#0": "NORECV"}, None)[0] == "untested" and judge({"a()#0": "!UnsupportedOperationException"}, None)[0] == "throws"
    S, C = "\u00a7state\u00a7", "\u00a7calls\u00a7"
    v = lambda o, a: judge({"a()#0": o}, {"a()#0": a})[0]
    assert v("void <X>" + S + "getA=1\u00a6getB=2", "void <X>" + S + "getA=1") == "match" and v("void <X>" + S + "getA=1", "void <X>" + S + "getA=2") == "differs"
    assert v("void <X>", "void <X>" + S + "getA=2") == "match" and v("void" + C + "", "void" + C + "run()") == "differs"
    assert v("built 7" + S + "getA=1", "built 7 get 7") == "ran" and v("<X>" + C, "X(1)") == "tostring"
    assert DATA.match("android.bluetooth.le.ScanSettings.Builder") and DATA.match("android.media.PlaybackParams") and not DATA.match("android.os.PowerManager") and not DATA.match("android.provider.Settings.System")
    print("ok")

if __name__ == "__main__":
    ap = argparse.ArgumentParser(); ap.add_argument("cmd", choices=["build", "run", "sigs", "sigdiff", "report", "selfcheck"]); ap.add_argument("name", nargs="?", choices=["ours", "ref"]); ap.add_argument("--serial")
    a = ap.parse_args()
    if a.cmd == "run":
        if not a.name or (a.name == "ref" and not a.serial): sys.exit("run ours|ref (ref needs --serial)")
        run(a.name, a.serial)
    elif a.cmd == "sigs":
        if not a.name: sys.exit("sigs ours|ref")
        sigs(a.name, a.serial)
    else: {"build": build, "report": report, "selfcheck": selfcheck, "sigdiff": sigdiff}[a.cmd]()
