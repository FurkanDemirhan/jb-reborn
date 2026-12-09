#!/usr/bin/env python3
"""gap-scan: which framework members do corpus apps call that Android 4.2.2 (API 17) does not provide?
usage: scripts/gap-scan.py            -> corpus/gap-report.json + corpus/gap-report.md
Method: parse every classes*.dex of each APK (method_ids / field_ids), keep references to platform classes
(android.*, java.*, javax.*, org.apache.http.*, org.json.*, ...), resolve them against frameworks/base/api/current.txt of the
4.2.2 tree (declaring class, then superclasses and interfaces), and tag every miss with whether Android 10's API list has it.
Limits: matches by member NAME (not full signature); only direct member references (no reflection); API 29 check uses the A10 ref tree."""
import collections, json, os, re, struct, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
API17 = os.path.join(R, "aosp-4.2.2/frameworks/base/api/current.txt")
API29 = os.path.join(R, "ref/android-10/frameworks/base/api/current.txt")
PREFIXES = ("android.", "java.", "javax.", "org.apache.http.", "org.json.", "org.w3c.", "org.xml.", "org.xmlpull.", "dalvik.", "junit.")

CLS = re.compile(r"^\s{2}(?:@\S+ |[a-z]+ )*?(class|interface|enum|@interface) (\S+)(?: extends (.+?))?(?: implements (.+?))? \{")   # interfaces may extend several: "extends A B"
def strip_generics(line):
    """class headers of the Android 10 api file carry generics (`TreeMap<K, V> extends AbstractMap<K,V>`): drop them"""
    while True:
        n = re.sub(r"<[^<>]*>", "", line)
        if n == line: return line
        line = n

def class_header(line):
    return CLS.match(strip_generics(line)) if line.startswith("  ") and not line.startswith("    ") else None

def parse_api(path):
    classes, pkg, cur = {}, "", None
    for line in open(path, errors="replace"):
        if line.startswith("package "): pkg = line.split()[1]; continue
        m = class_header(line)
        if m:
            kind, name, sup, ifs = m.groups()
            cur = classes.setdefault(pkg + "." + name, dict(sup=None, ifs=[], m=set(), f=set(), kind=kind))
            ifl = (ifs or "").replace(",", " ").split()
            if sup and " " in sup.strip(): ifl = sup.split() + ifl; sup = None      # interface extending several interfaces
            elif sup and kind == "interface": ifl = [sup] + ifl; sup = None
            cur["sup"] = sup; cur["ifs"] = ifl; continue
        if cur is None: continue
        s = line.strip()
        if s.startswith("method "):
            cur["m"].add(s.split("(")[0].split()[-1])
        elif s.startswith("enum_constant "):
            cur["f"].add(s.rstrip(";").split()[-1])
        elif s.startswith("field "):
            cur["f"].add(s.split(" = ")[0].rstrip(";").split()[-1])
    return classes

OBJECT_METHODS = {"equals", "hashCode", "toString", "getClass", "notify", "notifyAll", "wait", "clone", "finalize"}
def resolve(classes, cname, member, kind, seen=None):
    c = classes.get(cname)
    if c is None: return False
    if kind == "m" and member in OBJECT_METHODS: return True           # every reference type inherits Object
    if kind == "m" and c["kind"] == "enum" and member in ("values", "valueOf"): return True   # implicit
    if member in c[kind]: return True
    seen = seen or set()
    for p in ([c["sup"]] if c["sup"] else []) + c["ifs"]:
        if p not in seen:
            seen.add(p)
            if resolve(classes, p, member, kind, seen): return True
    return False

def dex_refs(data):
    """Return (version, app_classes, [(owner,name,kind)]) from one DEX file."""
    ver = data[4:7].decode("ascii", "replace")
    (ssz, soff, tsz, toff, psz, poff, fsz, foff, msz, moff, csz, coff) = struct.unpack_from("<12I", data, 0x38)
    def u32(o): return struct.unpack_from("<I", data, o)[0]
    def uleb(o):
        v = s = 0
        while True:
            b = data[o]; o += 1; v |= (b & 0x7F) << s; s += 7
            if not b & 0x80: return v, o
    strings = []
    for i in range(ssz):
        o = u32(soff + 4 * i); _, o = uleb(o); e = data.index(b"\0", o); strings.append(data[o:e].decode("utf-8", "replace"))
    types = [strings[u32(toff + 4 * i)] for i in range(tsz)]
    app = set(types[u32(coff + 32 * i)] for i in range(csz))
    def dotted(desc):
        while desc.startswith("["): desc = desc[1:]
        return desc[1:-1].replace("/", ".").replace("$", ".") if desc.startswith("L") else None
    refs = []
    for i in range(msz):
        cl, _pr, nm = struct.unpack_from("<HHI", data, moff + 8 * i); refs.append((types[cl], strings[nm], "m"))
    for i in range(fsz):
        cl, _ty, nm = struct.unpack_from("<HHI", data, foff + 8 * i); refs.append((types[cl], strings[nm], "f"))
    return ver, app, [(dotted(o), n, k, o) for o, n, k in refs if dotted(o)]

def main():
    corpus = json.load(open(os.path.join(R, "corpus/corpus.json")))
    a17 = parse_api(API17); a29 = parse_api(API29) if os.path.exists(API29) else {}
    print("API17 classes:", len(a17), " API29 classes:", len(a29))
    per_app, miss_cls, miss_mem = [], collections.defaultdict(set), collections.defaultdict(set)
    for app in corpus:
        path = os.path.join(R, "corpus/apks", app["apk"])
        try: z = zipfile.ZipFile(path)
        except Exception as e: print("skip", app["pkg"], e); continue
        dexes = sorted(n for n in z.namelist() if re.fullmatch(r"classes\d*\.dex", n))
        abis = sorted({n.split("/")[1] for n in z.namelist() if n.startswith("lib/") and n.count("/") >= 2})
        versions, appcls, refs = set(), set(), []
        for dn in dexes:
            v, ac, r = dex_refs(z.read(dn)); versions.add(v); appcls |= ac; refs += r
        missing_c, missing_m = set(), set()
        for owner, name, kind, desc in refs:
            if desc in appcls or not owner.startswith(PREFIXES): continue
            if owner not in a17: missing_c.add(owner); continue
            if name in ("<init>", "<clinit>"): continue
            if not resolve(a17, owner, name, "m" if kind == "m" else "f"): missing_m.add("%s.%s" % (owner, name))
        for c in missing_c: miss_cls[c].add(app["pkg"])
        for m in missing_m: miss_mem[m].add(app["pkg"])
        per_app.append(dict(pkg=app["pkg"], minSdk=app["minSdk"], targetSdk=app["targetSdk"], dexCount=len(dexes), dexVersions=sorted(versions),
                            abis=abis, missingClasses=len(missing_c), missingMembers=len(missing_m)))
    def tag(name, cls_level):
        if cls_level: return name in a29
        owner, _, mem = name.rpartition(".")
        return resolve(a29, owner, mem, "m") or resolve(a29, owner, mem, "f")
    top_c = sorted(miss_cls.items(), key=lambda kv: -len(kv[1]))[:60]
    top_m = sorted(miss_mem.items(), key=lambda kv: -len(kv[1]))[:80]
    rep = dict(apps=per_app,
               missingClasses=[dict(name=k, apps=len(v), inApi29=tag(k, True)) for k, v in top_c],
               missingMembers=[dict(name=k, apps=len(v), inApi29=tag(k, False)) for k, v in top_m])
    json.dump(rep, open(os.path.join(R, "corpus/gap-report.json"), "w"), indent=1)
    n = len(per_app); clean = sum(1 for a in per_app if a["missingClasses"] + a["missingMembers"] == 0)
    multi = sum(1 for a in per_app if a["dexCount"] > 1); d37 = sum(1 for a in per_app if any(v > "035" for v in a["dexVersions"]))
    md = ["# Corpus gap report (API 17 vs corpus)\n", "Generated by `scripts/gap-scan.py` — %d apps. Matches by member name; direct references only.\n" % n,
          "| Metric | Value |\n|---|---|", "| apps with **no** missing framework reference | %d / %d |" % (clean, n),
          "| apps with multi-dex (>1 classes*.dex) | %d |" % multi, "| apps with dex version > 035 | %d |" % d37,
          "| apps with native libs | %d (ABIs: %s) |" % (sum(1 for a in per_app if a["abis"]), ", ".join(sorted({x for a in per_app for x in a["abis"]}))), ""]
    byms = collections.defaultdict(list)
    for a in per_app: byms[a["minSdk"]].append(a)
    md += ["## By minSdk\n", "| minSdk | apps | clean | multi-dex | median missing members |", "|---|---|---|---|---|"]
    for ms in sorted(byms):
        L = byms[ms]; med = sorted(x["missingMembers"] + x["missingClasses"] for x in L)[len(L) // 2]
        md.append("| %s | %d | %d | %d | %d |" % (ms, len(L), sum(1 for x in L if x["missingMembers"] + x["missingClasses"] == 0), sum(1 for x in L if x["dexCount"] > 1), med))
    md += ["", "## Top missing classes (apps referencing)\n", "| class | apps | in API 29 |", "|---|---|---|"] + ["| `%s` | %d | %s |" % (c["name"], c["apps"], "yes" if c["inApi29"] else "no") for c in rep["missingClasses"][:40]]
    md += ["", "## Top missing members\n", "| member | apps | in API 29 |", "|---|---|---|"] + ["| `%s` | %d | %s |" % (c["name"], c["apps"], "yes" if c["inApi29"] else "no") for c in rep["missingMembers"][:60]]
    open(os.path.join(R, "corpus/gap-report.md"), "w").write("\n".join(md) + "\n")
    print("\n".join(md[:24]))

if __name__ == "__main__":
    main()
