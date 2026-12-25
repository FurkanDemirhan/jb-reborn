#!/usr/bin/env python3
"""api-tracker: one row per public Android 10 (API 29) class member with its status in OUR built image.
usage: scripts/api-gap-full.py --refresh   (copies the built jars, needs docker)   then
       uv run --with openpyxl scripts/api-tracker.py
out:   docs/api-tracker/{members.csv, SUMMARY.md, api-tracker.xlsx}
status: base    = provided by stock Android 4.2.2 and still present
        done    = added by us, has a real body (or is a field / abstract / native)
        partial = some overloads real, some stubbed
        stub    = generated compat stub, or added by us with an empty / constant / throw-only body
        missing = not in the image;  missing_constant = a compile-time constant (javac inlines it, apps do not crash)
Limits: by member NAME (overloads share a row); "done" means "has code", not "behaves like Android 10"."""
import collections, csv, datetime, importlib.util, json, os, re, struct, subprocess, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
def load(name, path):
    s = importlib.util.spec_from_file_location(name, os.path.join(R, path)); m = importlib.util.module_from_spec(s); s.loader.exec_module(m); return m
G = load("gapscan", "scripts/gap-scan.py")
BAD = ("differs", "throws", "setter-lost", "crash", "timeout")
OUT = os.path.join(R, "docs/api-tracker"); JARS = os.path.join(R, "artifacts/fwjars-art")

# deliberate / hardware-absent areas (docs/STUB-AUDIT.md, apiscan/AFTER-2026-12-15.md section 2A)
OUT_PKGS = {"android.icu.": "ICU4J footprint", "java.lang.invoke.": "no invoke-polymorphic", "android.media.tv.": "no TV hardware",
            "android.telephony.mbms.": "no MBMS", "android.telephony.euicc.": "no eSIM", "android.net.wifi.aware.": "no Wi-Fi Aware",
            "android.net.wifi.rtt.": "no Wi-Fi RTT", "android.hardware.camera2.": "camera2 not ported", "android.nfc.cardemulation.": "no NFC HCE",
            "android.service.autofill.": "no autofill on 4.2.2", "android.service.carrier.": "no carrier service", "java.time.chrono.": "footprint",
            "javax.": "footprint", "android.telecom.": "no Telecom stack"}
OUT_NAMES = re.compile(r"\.(DevicePolicyManager|Autofill\w*|VoiceInteract\w*|Mbms\w*|Euicc\w*|Tv[A-Z]\w*|Biometric\w*|MediaDrm|TextClassifier\w*)(\.|$)")
def scope(cls):
    for p, why in OUT_PKGS.items():
        if cls.startswith(p): return "out: " + why
    m = OUT_NAMES.search(cls)
    if m: return "out: " + m.group(1)
    if cls == "android.R" or cls.startswith("android.R."): return "decision: resource ids"
    return "in"

ANNOT = re.compile(r"@[\w.]+(\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))?")
def parse_api(text):
    """{class: {(name, type)}} with type method|constructor|field|constant"""
    out, pkg, cur = {}, "", None
    for line in text.split("\n"):
        if line.startswith("package "): pkg = line.split()[1]; continue
        m = G.class_header(line)
        if m: cur = out.setdefault(pkg + "." + m.group(2), set()); continue
        s = ANNOT.sub("", line).strip()
        if cur is None: continue
        if s.startswith("method "): cur.add((s.split("(")[0].split()[-1], "method"))
        elif s.startswith("ctor "): cur.add(("<init>", "constructor"))
        elif s.startswith("enum_constant "): cur.add((s.split(";")[0].split()[-1], "field"))
        elif s.startswith("field "):
            cur.add((s.split(" = ")[0].split(";")[0].split()[-1], "constant" if " = " in s else "field"))
    return out

def uleb(d, o):
    v = s = 0
    while True:
        b = d[o]; o += 1; v |= (b & 0x7F) << s; s += 7
        if not b & 0x80: return v, o

def body_kind(d, off):
    """'' = real code (or abstract/native), else empty|constant|throw"""
    if not off: return ""
    n = struct.unpack_from("<I", d, off + 12)[0]
    if n > 12: return ""
    u = struct.unpack_from("<%dH" % n, d, off + 16); op = [x & 0xFF for x in u]
    if n == 1 and op[0] == 0x0E: return "empty"
    width = {0x12: 1, 0x13: 2, 0x14: 3, 0x15: 2, 0x16: 2, 0x17: 3, 0x18: 5, 0x19: 2}   # const*
    if op[0] in width and n == width[op[0]] + 1 and op[-1] in (0x0F, 0x10, 0x11): return "constant"
    if op[0] == 0x22 and op[-1] == 0x27: return "throw"                               # new-instance ... throw
    return ""

# instruction widths in 16-bit units, by opcode (Dalvik bytecode formats); anything not listed is 1 unit
WIDTH = {}
for ops, w in (((0x02, 0x05, 0x08, 0x13, 0x15, 0x16, 0x19, 0x1a, 0x1c, 0x1f, 0x20, 0x22, 0x23, 0x29), 2), ((0x03, 0x06, 0x09, 0x14, 0x17, 0x1b, 0x24, 0x25, 0x26, 0x2a, 0x2b, 0x2c), 3),
               ((0x18,), 5), (range(0x2d, 0x3e), 2), (range(0x44, 0x6e), 2), (range(0x6e, 0x73), 3), (range(0x74, 0x79), 3), (range(0x90, 0xb0), 2), (range(0xd0, 0xe3), 2)):
    for o in ops: WIDTH[o] = w
# branches, array/field access, arithmetic: a body that does any of these does real work
WORK = set(range(0x2b, 0x2d)) | set(range(0x32, 0x3e)) | set(range(0x44, 0x6e)) | set(range(0x90, 0xe3))

def placeholder(d, off, method_ref):
    """True if the body only returns a constant / this / a new empty object / an empty collection, or throws: what a compat stub compiles to."""
    if not off: return False                                                          # abstract or native
    n = struct.unpack_from("<I", d, off + 12)[0]
    if n > 24: return False
    u = struct.unpack_from("<%dH" % n, d, off + 16); i = 0
    while i < n:
        op = u[i] & 0xFF
        if op in WORK or (op == 0 and u[i]): return False                             # (nop with a high byte = switch/array payload)
        if 0x6e <= op <= 0x78:                                                        # invoke-*: only constructors and Collections.empty*()
            cls, name = method_ref(u[i + 1])
            if name != "<init>" and not (cls == "Ljava/util/Collections;" and name.startswith("empty")): return False
        i += WIDTH.get(op, 1)
    return True

def dex_index(data, classes):
    u32 = lambda o: struct.unpack_from("<I", data, o)[0]
    ssz, soff, tsz, toff, _, _, fsz, foff, msz, moff, csz, coff = struct.unpack_from("<12I", data, 0x38)
    strings = []
    for i in range(ssz):
        o = u32(soff + 4 * i); _, o = uleb(data, o); strings.append(data[o:data.index(b"\0", o)].decode("utf-8", "replace"))
    types = [strings[u32(toff + 4 * i)] for i in range(tsz)]
    dot = lambda t: t[1:-1].replace("/", ".").replace("$", ".") if t.startswith("L") else None
    method_ref = lambda m: (types[struct.unpack_from("<H", data, moff + 8 * m)[0]], strings[u32(moff + 8 * m + 4)])
    for i in range(csz):
        cidx, acc, sup, ifo, _, _, cdo, _ = struct.unpack_from("<8I", data, coff + 32 * i)
        c = classes.setdefault(dot(types[cidx]), dict(sup=None, ifs=[], m=collections.defaultdict(list), ph=collections.Counter(), f=set(), kind="interface" if acc & 0x200 else "class"))
        c["sup"] = dot(types[sup]) if sup != 0xFFFFFFFF else None
        if ifo: c["ifs"] = [dot(types[struct.unpack_from("<H", data, ifo + 4 + 2 * k)[0]]) for k in range(u32(ifo))]
        if not cdo: continue
        o = cdo; sf, o = uleb(data, o); inf, o = uleb(data, o); dm, o = uleb(data, o); vm, o = uleb(data, o)
        for cnt in (sf, inf):
            idx = 0
            for _ in range(cnt):
                d, o = uleb(data, o); _, o = uleb(data, o); idx += d; c["f"].add(strings[u32(foff + 8 * idx + 4)])
        for cnt in (dm, vm):
            idx = 0
            for _ in range(cnt):
                d, o = uleb(data, o); flags, o = uleb(data, o); code, o = uleb(data, o); idx += d
                if flags & 0x1040: continue                                           # bridge / synthetic
                name = strings[u32(moff + 8 * idx + 4)]
                c["m"][name].append("" if name == "<init>" else body_kind(data, code))
                if name != "<init>" and placeholder(data, code, method_ref): c["ph"][name] += 1

def declarer(classes, cls, name, k, seen=None):
    """class in our build that provides cls.name (superclasses and interfaces), or None"""
    c = classes.get(cls)
    if c is None: return None
    if name in c[k]: return cls
    if name == "<init>": return None
    seen = seen or set()
    for p in ([c["sup"]] if c["sup"] else []) + c["ifs"]:
        if p not in seen:
            seen.add(p); d = declarer(classes, p, name, k, seen)
            if d: return d
    return None

DECL = re.compile(r"^(\s*)(?:(?:public|protected|private|static|final|abstract)\s+)*(?:class|interface|enum|@interface)\s+(\w+)")
def stub_index():
    """{(class, method name): [body kind]} from the marked compat stubs of aosp-art (enclosing class by indentation)"""
    subprocess.run([sys.executable, os.path.join(R, "scripts/stub-inventory.py")], check=True, capture_output=True)
    src, idx = {}, collections.defaultdict(list)
    for s in json.load(open(os.path.join(R, "artifacts/scratch/apiscan/stubs.json"))):
        lines = src.setdefault(s["file"], open(os.path.join(R, "aosp-art", s["file"]), errors="replace").read().split("\n"))
        names, depth = [], None
        at = s["line"] - 1
        while at < len(lines) and s["sig"].split("(")[0] + "(" not in " ".join(lines[at].split()): at += 1   # marker comment -> signature line
        at = min(at, len(lines) - 1)
        depth = len(lines[at]) - len(lines[at].lstrip())
        for ln in reversed(lines[:at]):
            m = DECL.match(ln)
            if m and len(m.group(1)) < depth: names.insert(0, m.group(2)); depth = len(m.group(1))
        name = s["sig"].split("(")[0].split()[-1]
        if names and name == names[-1]: name = "<init>"
        idx[(".".join([s["pkg"]] + names), name)].append(s["kind"])
    return idx

def corpus_use(api):
    """{(class, name): number of corpus apps with a direct dex reference}"""
    use = collections.Counter()
    for app in json.load(open(os.path.join(R, "corpus/corpus.json"))):
        try: z = zipfile.ZipFile(os.path.join(R, "corpus/apks", app["apk"]))
        except Exception: continue
        hit = set()
        for n in z.namelist():
            if re.fullmatch(r"classes\d*\.dex", n):
                for owner, name, _k, _o in G.dex_refs(z.read(n))[2]:
                    if owner in api: hit.add((owner, name)); hit.add((owner, None))
        use.update(hit)
    return use

def main():
    api29 = parse_api(open(G.API29, errors="replace").read())
    base_txt = subprocess.run(["git", "-C", os.path.join(R, "aosp-4.2.2/frameworks/base"), "show", "android-4.2.2_r1.2:api/current.txt"],
                              check=True, capture_output=True, text=True).stdout
    tmp = os.path.join(R, "artifacts/scratch/api17-stock.txt"); open(tmp, "w").write(base_txt)
    stock = G.parse_api(tmp); stock_ctor = {c for c, v in parse_api(base_txt).items() if ("<init>", "constructor") in v}
    classes = {}
    jars = [j for j in sorted(os.listdir(JARS)) if j.endswith(".jar")]
    for jar in jars:
        z = zipfile.ZipFile(os.path.join(JARS, jar))
        for n in z.namelist():
            if re.fullmatch(r"classes\d*\.dex", n): dex_index(z.read(n), classes)
    stubs, use = stub_index(), corpus_use(api29)
    rows, used_stubs = [], set()
    for cls, members in sorted(api29.items()):
        if not cls.startswith(G.PREFIXES): continue
        sc, present = scope(cls), cls in classes
        for name, typ in sorted(members):
            k = "m" if typ in ("method", "constructor") else "f"
            d = declarer(classes, cls, name, k)
            if d is None and typ == "method" and present and (name in G.OBJECT_METHODS or name in ("values", "valueOf")): d = cls
            why = ""
            if d is None:
                st = "missing_constant" if typ == "constant" else "missing"
            else:
                was = cls in stock_ctor if name == "<init>" else G.resolve(stock, cls, name, k)
                bodies = classes.get(d, {}).get("m", {}).get(name, []) if k == "m" else []
                marked = stubs.get((d, name), [])
                if marked: used_stubs.add((d, name))
                hook = name == "describeContents" or re.match(r"on[A-Z]", name)   # empty by default in AOSP too
                trivial = [] if hook else [b for b in bodies if b]
                # a marker says "this was generated as a stub"; only a body that is still a placeholder counts (later rounds replaced many in place)
                left = 0 if hook or name == "<init>" else classes.get(d, {}).get("ph", {}).get(name, 0)
                if marked and name == "<init>":
                    st = "stub" if len(marked) >= len(bodies) else "partial"; why = ",".join(sorted(set(marked)))
                elif marked and left:
                    st = "stub" if left >= len(bodies) else "partial"; why = ",".join(sorted(set(marked)))
                elif was and not marked: st = "base"
                elif marked: st = "done"
                elif trivial:
                    st = "stub" if len(trivial) == len(bodies) else "partial"; why = ",".join(sorted(set(trivial)))
                else: st = "done"
            rows.append(dict(package=cls[:len(cls) - len(re.search(r"\.[A-Z_].*$|\.[^.]*$", cls).group(0))], cls=cls, member=name, type=typ,
                             status=st, stub_kind=why, class_present="yes" if present else "no", scope=sc,
                             apps=use[(cls, name)], apps_class=use[(cls, None)]))

    beh = {}
    if os.path.exists(os.path.join(OUT, "behaviour.csv")):   # written by scripts/api-diff.py report
        beh = {(x["cls"], x["member"]): x["behaviour"] for x in csv.DictReader(open(os.path.join(OUT, "behaviour.csv")))}
    for x in rows:
        x["behaviour"] = beh.get((x["cls"], x["member"]), "")
        if x["behaviour"] == "match" and x["status"] in ("stub", "partial"): x["status"], x["stub_kind"] = "done", ""   # proven identical to Android 10 (e.g. a default that is the AOSP default)

    # triage.csv: placeholders someone compared with the Android 10 source. aosp-default = Android 10 does the same here (so it is done);
    # blocked = needs hardware / a service / native code we do not have (stays a stub, with the reason, and drops out of the work list)
    tri = {}
    for f in ("triage.csv", "verdicts-ac196.csv", "verdicts-ac203.csv", "verdicts-ac207.csv", "verdicts-ac209.csv", "verdicts-ac213.csv", "verdicts-ac221.csv"):   # later files win; done = real code in a subclass or same constant, where only the parent's stub was seen
        for x in csv.DictReader(open(os.path.join(OUT, f))): tri[(x["cls"], x["member"])] = (x["verdict"], x["reason"])
    for x in rows:
        v, x["note"] = tri.get((x["cls"], x["member"]), ("", ""))
        if x["status"] not in ("stub", "partial", "missing"): x["note"] = ""
        elif v in ("aosp-default", "done"): x["status"], x["stub_kind"], x["note"] = "done", "", ""
        elif v == "blocked": x["note"] = "blocked: " + x["note"]

    # self-check: known answers, so a parser regression cannot silently produce a nice-looking table
    r = {(x["cls"], x["member"]): x for x in rows}
    assert r[("android.app.Activity", "onDestroy")]["status"] == "base" and r[("android.app.Activity", "onCreate")]["status"] == "done"   # its 2-arg stub delegates
    # body analysis: a real implementation is not a stub, an untouched placeholder is
    assert r[("android.widget.ProgressBar", "setProgress")]["status"] in ("base", "done")
    assert r[("android.app.Activity", "requireViewById")]["status"] == "done"
    assert r[("android.app.admin.DevicePolicyManager", "lockNow")]["scope"].startswith("out")
    assert not any(x["member"].startswith("@") for x in rows)
    assert len(used_stubs) > 1000, "stub markers are no longer matched to classes"

    os.makedirs(OUT, exist_ok=True)
    cols = list(rows[0])
    with open(os.path.join(OUT, "members.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, cols, lineterminator="\n"); w.writeheader(); w.writerows(rows)

    ST = ["base", "done", "partial", "stub", "missing"]
    def line(label, sel):
        c = collections.Counter(x["status"] for x in sel); t = sum(c[s] for s in ST)
        pct = lambda *k: round(100.0 * sum(c[s] for s in k) / t, 1) if t else 0.0
        return [label, t] + [c[s] for s in ST] + [pct("base", "done"), pct("partial", "stub"), pct("missing"), c["missing_constant"]]
    head = ["area", "members"] + ST + ["% implemented", "% stubbed", "% missing", "missing constants (harmless)"]
    ins = [x for x in rows if x["scope"] == "in"]
    total = [line("ALL Android 10 public API", rows), line("IN SCOPE only", ins),
             line("in scope, used by a corpus app", [x for x in ins if x["apps"]]),
             line("decision needed (resource ids)", [x for x in rows if x["scope"].startswith("decision")]),
             line("out of scope", [x for x in rows if x["scope"].startswith("out")])]
    added = line("added after 4.2.2 (in scope)", [x for x in ins if x["status"] != "base"])
    total.append(added)
    checked = collections.Counter(beh.values())
    by = collections.defaultdict(list)
    for x in ins: by[x["package"]].append(x)
    pkgs = sorted((line(p, v) for p, v in by.items()), key=lambda l: -(l[4] + l[5] + l[6]))
    note = ["Generated %s by scripts/api-tracker.py from the built jars (newest: %s)." % (datetime.date.today(),
            datetime.date.fromtimestamp(max(os.path.getmtime(os.path.join(JARS, j)) for j in jars))),
            "Percentages are of members (methods, constructors, fields, constants); absent constants are counted apart.",
            "'implemented' means the code exists, not that it was verified against Android 10 behaviour. Overloads share one row.",
            "Behaviour check (BEHAVIOUR.md): " + (", ".join("%s %d" % kv for kv in checked.most_common()) or "not run") + "."]
    mdt = lambda data: ["| " + " | ".join(head) + " |", "|" + "---|" * len(head)] + ["| " + " | ".join(map(str, l)) + " |" for l in data]
    open(os.path.join(OUT, "SUMMARY.md"), "w").write("\n".join(["# API tracker summary", ""] + note + [""] + mdt(total) + ["", "## In scope, by package (most work left first)", ""] + mdt(pkgs)) + "\n")

    from openpyxl import Workbook
    from openpyxl.styles import Font
    wb = Workbook()
    def sheet(ws, header, data, widths):
        ws.append(header)
        for row in data: ws.append(row)
        for cell in ws[1]: cell.font = Font(bold=True)
        ws.freeze_panes = "A2"; ws.auto_filter.ref = ws.dimensions
        for letter, wd in zip("ABCDEFGHIJKLM", widths): ws.column_dimensions[letter].width = wd
    s = wb.active; s.title = "Summary"; sheet(s, head, total, [34] + [11] * 10 + [28])
    s.append([])
    for n in note: s.append([n])
    sheet(wb.create_sheet("Packages"), head, pkgs, [38] + [11] * 10 + [28])
    sheet(wb.create_sheet("Members"), cols, [[x[c] for c in cols] for x in rows], [28, 52, 34, 12, 16, 20, 13, 34, 8, 10, 14])
    todo = sorted((x for x in ins if (x["status"] in ("missing", "stub", "partial") and not x["note"]) or x["behaviour"] in BAD), key=lambda x: (-x["apps"], -x["apps_class"], x["cls"], x["member"]))
    sheet(wb.create_sheet("Todo"), cols, [[x[c] for c in cols] for x in todo], [28, 52, 34, 12, 16, 20, 13, 8, 8, 10, 14])
    wb.save(os.path.join(OUT, "api-tracker.xlsx"))
    print("\n".join(mdt(total))); print("rows", len(rows), "todo", len(todo), "stub markers matched", len(used_stubs), "of", len(stubs))

if __name__ == "__main__":
    main()
