#!/usr/bin/env python3
"""stub-audit: find code that fakes, ignores or refuses something it should really do, and keep it in a tracked list.
usage: scripts/stub-audit.py        -> docs/STUB-AUDIT.md   (statuses live in docs/stub-audit-status.json, keyed by item id; edit that file, not the .md)
Sections: 1 hand-written compat placeholders (keyword scan of 'jbr [compat' comments), 2 generated stub members the corpus apps actually call (ranked, with what they return),
3 scale of the generated stubs, 4 native placeholders, 5 deliberate workarounds/deviations (manual list in this script)."""
import collections, hashlib, json, os, re, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TREE = os.path.join(R, "aosp-art")
STATUS_F = os.path.join(R, "docs/stub-audit-status.json")
status = json.load(open(STATUS_F)) if os.path.exists(STATUS_F) else {}
def iid(key): return hashlib.sha1(key.encode()).hexdigest()[:8]
def st(i): return status.get(i, {}).get("status", "open"), status.get(i, {}).get("note", "")

# ---- 1. hand-written placeholders
KW = re.compile(r"not supported|unsupported|does not exist|no-op|nothing|never|always|ignored|empty|not implemented|no .{0,30} on this platform|placeholder|approximat|fake|dummy", re.I)
roots = [TREE + "/frameworks/base", TREE + "/frameworks/opt", TREE + "/libcore", TREE + "/packages/apps/Settings", TREE + "/packages/apps/Bluetooth"]
hand = []
for root in roots:
    for dp, dn, fn in os.walk(root):
        dn[:] = [d for d in dn if d not in ("tests", "test", "res", ".git", "docs", "samples")]
        for f in fn:
            if not f.endswith(".java"): continue
            p = os.path.join(dp, f); rel = os.path.relpath(p, TREE)
            try: lines = open(p, errors="replace").read().split("\n")
            except OSError: continue
            for n, l in enumerate(lines, 1):
                if "jbr [compat" in l and "compat stub]" not in l and "jbr-stubgen" not in l and KW.search(l):
                    ctx = " ".join(x.strip() for x in lines[n - 1:n + 2])[:230]
                    key = rel + "|" + re.sub(r"\s+", " ", l.strip())[:120]
                    hand.append((rel, n, re.sub(r"^[/*\s]+", "", l.strip())[:170], iid(key)))
hand = sorted({h[3]: h for h in hand}.values())


import struct
def dex_methods(data):
    """(owner 'a.b.C$D', name, (simple param types)) for every method_id of a dex file"""
    u32 = lambda o: struct.unpack_from("<I", data, o)[0]
    sc, so = u32(56), u32(60); tc, to = u32(64), u32(68); pc, po = u32(72), u32(76); mc, mo = u32(88), u32(92)
    def uleb(o):
        r = sh = 0
        while True:
            b = data[o]; o += 1; r |= (b & 0x7f) << sh; sh += 7
            if not b & 0x80: return r, o
    strs = []
    for i in range(sc):
        o = u32(so + 4 * i); _, o = uleb(o); strs.append(data[o:data.index(b"\0", o)].decode("utf-8", "replace"))
    types = [strs[u32(to + 4 * i)] for i in range(tc)]
    def simple(t):
        d = 0
        while t.startswith("["): t = t[1:]; d += 1
        n = t[1:-1].split("/")[-1].split("$")[-1] if t.startswith("L") else {"I": "int", "J": "long", "Z": "boolean", "B": "byte", "S": "short", "C": "char", "F": "float", "D": "double", "V": "void"}[t]
        return n + "[]" * d
    protos = []
    for i in range(pc):
        _sh, _rt, po2 = struct.unpack_from("<III", data, po + 12 * i)
        if po2: n = struct.unpack_from("<I", data, po2)[0]; protos.append(tuple(simple(types[struct.unpack_from("<H", data, po2 + 4 + 2 * j)[0]]) for j in range(n)))
        else: protos.append(())
    for i in range(mc):
        cl, pr, nm = struct.unpack_from("<HHI", data, mo + 8 * i)
        t = types[cl]
        if t.startswith("L"): yield t[1:-1].replace("/", "."), strs[nm], protos[pr]

# ---- 2. generated stub members used by corpus apps
stub_files = []
for root in (TREE + "/frameworks", TREE + "/libcore"):
    for dp, dn, fn in os.walk(root):
        dn[:] = [d for d in dn if d not in ("tests", "test", ".git", "docs", "res")]
        for f in fn:
            if f.endswith(".java"):
                p = os.path.join(dp, f)
                try: s = open(p, errors="replace").read()
                except OSError: continue
                if "jbr [compat stub]" in s or "jbr-stubgen begin" in s: stub_files.append((p, s))
MEM = re.compile(r"^\s*public\s+((?:static\s+|final\s+|synchronized\s+|abstract\s+|native\s+)*)([\w.<>\[\], ?]+?)\s+(\w+)\s*\(([^)]*)\)\s*(?:throws [\w., ]+)?\{(.*)\}\s*$")
CLS = re.compile(r"^\s*(?:public\s+|protected\s+|private\s+|static\s+|final\s+|abstract\s+)*(?:class|interface|enum)\s+(\w+)")
def body_kind(ret, b):
    b = b.strip()
    if ret == "void": return "no-op" if not b or b == ";" else "other"
    if re.fullmatch(r"return null;", b): return "null"
    if re.fullmatch(r"return (false|0|0L|0f|0\.0|0\.0f|-1);", b): return "zero/false"
    if re.search(r"emptyList|emptyMap|emptySet|new \w+\[0\]|new .*\(\)\s*;", b) and b.startswith("return"): return "empty/new"
    if re.fullmatch(r"return this;", b): return "self"
    return "other"
stubs = {}   # owner.name -> (kind, ret, file)
nclass = 0
for p, s in stub_files:
    rel = os.path.relpath(p, TREE)
    pkg = re.search(r"^package ([\w.]+);", s, re.M)
    if not pkg: continue
    cname = os.path.basename(p)[:-5]
    in_block = "jbr-stubgen begin" in s
    stack = []; depth = 0
    for l in s.split("\n"):
        m = CLS.match(l)
        if m and l.count("{"): stack.append((m.group(1), depth))
        depth += l.count("{") - l.count("}")
        while stack and depth <= stack[-1][1]: stack.pop()
        if not stack: continue
        mm = MEM.match(l)
        if mm:
            owner = pkg.group(1) + "." + "$".join(c for c, _ in stack)
            kind = body_kind(mm.group(2).strip(), mm.group(5))
            if kind != "other":
                params = tuple(re.sub(r"<.*", "", re.sub(r"\s+\w+$", "", x.strip())).split(".")[-1].replace("...", "[]") for x in re.split(r",(?![^<]*>)", mm.group(4)) if x.strip())
                stubs[owner + "." + mm.group(3) + "(" + ",".join(params) + ")"] = (kind, mm.group(2).strip(), rel)
nclass = len({v[2] for v in stubs.values()})
use = collections.defaultdict(set)
for app in json.load(open(os.path.join(R, "corpus/corpus.json"))):
    pth = os.path.join(R, "corpus/apks", app["apk"])
    if not os.path.exists(pth): continue
    z = zipfile.ZipFile(pth)
    for dn in [n for n in z.namelist() if re.fullmatch(r"classes\d*\.dex", n)]:
        try: refs = list(dex_methods(z.read(dn)))
        except Exception: continue
        for owner, name, params in refs:
            k = owner + "." + name + "(" + ",".join(params) + ")"
            if k in stubs: use[k].add(app["pkg"])
rows = sorted(use.items(), key=lambda kv: (-len(kv[1]), kv[0]))
RISK = {"null": "HIGH (null to a caller that uses it)", "zero/false": "MEDIUM (feature query answered 'no' / zero)", "empty/new": "LOW-MEDIUM (empty result)", "no-op": "MEDIUM (call silently does nothing)", "self": "LOW"}

# ---- 4/5 native + manual
native = [("N1", "scripts/art/libc-compat/src/ndk/ndk_*.c", "NDK libraries without an implementation (libmediandk, libvulkan, libcamera2ndk, libaaudio, libamidi, libneuralnetworks, AHardwareBuffer): functions answer an 'unsupported' error / NULL so dlopen succeeds", "real implementations where the hardware exists (camera2ndk/mediandk on top of Java MediaCodec/camera)"),
          ("N2", "scripts/art/libc-compat/src/ndk/stub_libandroid.c, stub_liblog.c (generated)", "A10 libandroid/liblog functions we lack (~150): return 0/-1/NULL", "implement the used ones (Choreographer, sensors extras, android_log_write_list*)"),
          ("N3", "scripts/art/libc-compat/src/libc_misc.c", "mallopt/malloc_info/android_mallopt/fdsan/catopen/android_get_device_api_level are minimal placeholders", "fine unless an app depends on the behaviour"),
          ("N4", "scripts/art/libc-compat/src/libc_pthread.c", "pthread_getname_np only for the calling thread; pthread_gettid_np returns 0 for other threads; barriers/spinlocks are simple", "needs access to bionic's pthread_internal_t for other threads")]
manual = [("M1", "SDK_INT stays 17 (docs/04 AC1) while maxminsdk=99", "apps with minSdk>=18 call unguarded APIs; those that are missing fail with NoSuchMethodError", "per-app opt-in SDK_INT override list (design needed; libGDX 'requires API 19' is the first case)"),
          ("M2", "A45: all /data apks are interpret-only", "no AOT code for user apps: slower than a working compiler would be (the Quick compiler miscompiles small apps, root cause open)", "find the miscompiled method and re-enable compilation"),
          ("M3", "ActivityManager.getTasks/getRecentTasks return an empty list without GET_TASKS", "API 21 semantics would return the app's own tasks", "return the caller's own tasks"),
          ("M4", "BLE scanner/advertiser report 'feature unsupported'", "Bluedroid built without BLE/GATT", "BLE stack backport (backlog; needs LE-capable controller)"),
          ("M5", "android.icu (ICU4J) does not exist", "apps with minSdk>=24 using android.icu.* fail with NoClassDefFoundError (MessageFormat, MeasureUnit, Calendar...)", "ship ICU4J (about 20 MB) or the used subset"),
          ("M6", "java.lang.invoke (MethodHandle/MethodHandles/MethodType/VarHandle) does not exist; only MethodHandleInfo is declared", "apps/libs that need method handles fail", "VM support for invoke-polymorphic (dex 038/039) + a java.lang.invoke implementation"),
          ("M7", "Interface default methods added after API 21 (Animator.AnimatorListener.onAnimationStart(Animator,boolean), MenuItem API 26 members, ...) are declared abstract-style or missing", "app-defined implementors without the new methods hit NoSuchMethodError/AbstractMethodError", "framework dex with real default methods (A35/A43 give the runtime support; needs a build step that emits them)"),
          ("M8", "QEMU image has only a GLES 1.x software renderer", "Flutter/libGDX/JUCE/GL apps cannot run in QEMU (phone only)", "none planned (virgl/SwiftShader port is weeks); test on the phone"),
          ("M9", "WebView is the 4.2.2 WebKit 534.30; getCurrentWebViewPackage reports it", "modern web apps (Capacitor/PWA) run on an ancient engine", "a newer WebView/Chromium is out of scope for the footprint"),
          ("M10", "Autofill/keyboard-shortcut/pointer-capture/Window.Callback additions are no-ops", "features do not exist on 4.2.2", "none needed"),
          ("M12", "scripts/api-stubgen-classes.py emits some classes as `abstract` although they are concrete in Android 10 (AdaptiveIconDrawable, AnimatedImageDrawable, ColorStateListDrawable, CellSignalStrength*, WifiNetworkSpecifier): apps that `new` them get a VerifyError", "fixed for those 7 classes by hand-written/edited overlay copies; the generator itself still decides wrongly (must_be_abstract)", "fix must_be_abstract so inherited abstract methods get concrete default bodies instead of making the class abstract"),
          ("M13", "Typeface.Builder (API 26) maps weight/italic to the BOLD/ITALIC style bits only; variation settings and fallbacks ignored", "variable fonts do not work", "none needed on 4.2.2 FreeType"),
          ("M11", "Notification.Action API 28 getters, NotificationChannel & friends are stubs", "channels/importance are not enforced", "check NotificationChannel handling per app")]

# ---- write
def line(i, *cols):
    s, n = st(i); return "| `%s` | %s | %s | %s |" % ((i, s) + (" ", n)[:0] + ("",)) if False else "| `%s` | %s | %s | %s |" % (i, s, " | ".join(cols), n)
out = ["# Stub / placeholder audit (generated by scripts/stub-audit.py - do not edit; set statuses in docs/stub-audit-status.json)\n",
       "Goal: every place where the platform answers **null / unsupported / no-op / always-false** although a real implementation is possible or the answer depends on the device. `status`: open | planned | fixed | wontfix | device-dependent.\n"]
out.append("## 5. Deliberate workarounds and known deviations (%d)\n" % len(manual)); out.append("| id | status | what | consequence | real fix | note |"); out.append("|---|---|---|---|---|---|")
for i, a, b, c in manual: s, n = st(i); out.append("| `%s` | %s | %s | %s | %s | %s |" % (i, s, a, b, c, n))
out.append("\n## 4. Native placeholders (%d)\n" % len(native)); out.append("| id | status | where | what | real fix | note |"); out.append("|---|---|---|---|---|---|")
for i, a, b, c in native: s, n = st(i); out.append("| `%s` | %s | `%s` | %s | %s | %s |" % (i, s, a, b, c, n))
out.append("\n## 1. Hand-written compat placeholders found by keyword scan (%d)\n" % len(hand)); out.append("Review each: is the answer right for every device, or is it a placeholder?\n")
out.append("| id | status | where | comment | note |"); out.append("|---|---|---|---|---|")
for rel, n, txt, i in hand: s, nt = st(i); out.append("| `%s` | %s | `%s:%d` | %s | %s |" % (i, s, rel, n, txt.replace("|", "/"), nt))
out.append("\n## 2. Generated stub members called by the corpus apps (%d of %d stub members are referenced), ranked by apps\n" % (len(rows), len(stubs)))
out.append("These answer the same default for every device. HIGH = returns null.\n"); out.append("| id | status | apps | stub (returns) | risk | note |"); out.append("|---|---|---|---|---|---|")
for k, v in rows[:300]:
    kind, ret, rel = stubs[k]; i = iid("G|" + k); s, n = st(i)
    out.append("| `%s` | %s | %d | `%s` -> %s | %s | %s |" % (i, s, len(v), k, kind, RISK.get(kind, ""), n))
bypkg = collections.Counter(re.sub(r"\.[A-Z].*", "", k) for k in stubs)
out.append("\n## 3. Scale of the generated stubs: %d members in %d classes. Top packages\n" % (len(stubs), nclass)); out.append("| package | stub members |"); out.append("|---|---|")
for pkg, c in bypkg.most_common(25): out.append("| `%s` | %d |" % (pkg, c))
open(os.path.join(R, "docs/STUB-AUDIT.md"), "w").write("\n".join(out) + "\n")
print("hand-written placeholders:", len(hand), "| stub members:", len(stubs), "| used by corpus:", len(rows), "| manual:", len(manual), "native:", len(native))
