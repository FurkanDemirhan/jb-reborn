#!/usr/bin/env python3
"""api-gap-full: EVERY public Android 10 (API 29) class and member name against the BUILT framework jars (name level, inheritance-aware).
Unlike gap-scan-built.py this does not depend on what the corpus apps happen to call, so it finds hand-written classes that are only partly implemented
(e.g. NetworkCapabilities.getLinkUpstreamBandwidthKbps).
usage: scripts/api-gap-full.py [--refresh [VOLUME=jbr-out-art]] [--out docs/API-GAP-FULL.md]
--refresh copies the framework jars of a docker volume into artifacts/fwjars-art (the ART build's jars, of the product built last)."""
import collections, importlib.util, json, os, re, struct, subprocess, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
_s = importlib.util.spec_from_file_location("gapscan", os.path.join(R, "scripts/gap-scan.py")); G = importlib.util.module_from_spec(_s); _s.loader.exec_module(G)
JARS = os.path.join(R, "artifacts/fwjars-art")
if "--refresh" in sys.argv:
    i = sys.argv.index("--refresh"); vol = sys.argv[i + 1] if i + 1 < len(sys.argv) and not sys.argv[i + 1].startswith("--") else "jbr-out-art"
    os.makedirs(JARS, exist_ok=True)
    subprocess.run(["docker", "run", "--rm", "-v", vol + ":/out", "-v", JARS + ":/dst", "alpine", "sh", "-c",
                    "cd $(dirname $(ls -t /out/target/product/*/system/framework/framework.jar | head -n 1)) && pwd && cp core.jar framework.jar framework-compat.jar ext.jar bouncycastle.jar apache-xml.jar android.policy.jar telephony-common.jar jbr-legacy-net.jar mms-common.jar javax.obex.jar com.android.location.provider.jar core-junit.jar android.test.runner.jar /dst/ 2>/dev/null; ls /dst"], check=True)
def uleb(d, o):
    v = s = 0
    while True:
        b = d[o]; o += 1; v |= (b & 0x7F) << s; s += 7
        if not b & 0x80: return v, o

def dex_index(data, classes):
    u32 = lambda o: struct.unpack_from("<I", data, o)[0]
    ssz, soff, tsz, toff, psz, poff, fsz, foff, msz, moff, csz, coff = struct.unpack_from("<12I", data, 0x38)
    strings = []
    for i in range(ssz):
        o = u32(soff + 4 * i); _, o = uleb(data, o); e = data.index(b"\0", o); strings.append(data[o:e].decode("utf-8", "replace"))
    types = [strings[u32(toff + 4 * i)] for i in range(tsz)]
    dot = lambda t: t[1:-1].replace("/", ".").replace("$", ".") if t.startswith("L") else None
    mids = [struct.unpack_from("<HHI", data, moff + 8 * i) for i in range(msz)]
    fids = [struct.unpack_from("<HHI", data, foff + 8 * i) for i in range(fsz)]
    for i in range(csz):
        cidx, acc, sup, ifo, _, _, cdo, _ = struct.unpack_from("<8I", data, coff + 32 * i)
        name = dot(types[cidx]); c = classes.setdefault(name, dict(sup=None, ifs=[], m=set(), f=set(), kind="class"))
        c["sup"] = dot(types[sup]) if sup != 0xFFFFFFFF else None
        if acc & 0x200: c["kind"] = "interface"
        if ifo:
            n = u32(ifo)
            c["ifs"] = [dot(types[struct.unpack_from("<H", data, ifo + 4 + 2 * k)[0]]) for k in range(n)]
        if cdo:
            o = cdo; sf, o = uleb(data, o); inf, o = uleb(data, o); dm, o = uleb(data, o); vm, o = uleb(data, o)
            idx = 0
            for _ in range(sf):
                d, o = uleb(data, o); _a, o = uleb(data, o); idx += d; c["f"].add(strings[fids[idx][2]])
            idx = 0
            for _ in range(inf):
                d, o = uleb(data, o); _a, o = uleb(data, o); idx += d; c["f"].add(strings[fids[idx][2]])
            for cnt in (dm, vm):
                idx = 0
                for _ in range(cnt):
                    d, o = uleb(data, o); _a, o = uleb(data, o); _c, o = uleb(data, o); idx += d; c["m"].add(strings[mids[idx][2]])


classes = {}
for jar in sorted(os.listdir(JARS)):
    if not jar.endswith(".jar"): continue
    z = zipfile.ZipFile(os.path.join(JARS, jar))
    for n in z.namelist():
        if re.fullmatch(r"classes\d*\.dex", n): dex_index(z.read(n), classes)
a29 = G.parse_api(G.API29)
miss_c, miss_m = [], collections.defaultdict(list)
for cname, c in sorted(a29.items()):
    if not cname.startswith(G.PREFIXES): continue
    if cname not in classes: miss_c.append(cname); continue
    for m in sorted(c["m"]):
        if not G.resolve(classes, cname, m, "m"): miss_m[cname].append("m:" + m)
    for f in sorted(c["f"]):
        if not G.resolve(classes, cname, f, "f"): miss_m[cname].append("f:" + f)
out = sys.argv[sys.argv.index("--out") + 1] if "--out" in sys.argv else os.path.join(R, "docs/API-GAP-FULL.md")
n_mem = sum(len(v) for v in miss_m.values())
md = ["# Full API gap: Android 10 public API vs the built ART image (scripts/api-gap-full.py, generated)\n",
      "built classes %d; A10 classes %d; **missing classes %d, classes with missing members %d (%d member names)**\n" % (len(classes), len(a29), len(miss_c), len(miss_m), n_mem),
      "Name-level check (overloads are not distinguished). Known deliberate gaps: see docs/STUB-AUDIT.md (android.icu.number, java.lang.invoke, ...).\n", "## Missing classes\n"]
bypkg = collections.defaultdict(list)
for c in miss_c: bypkg[c.rsplit(".", 1)[0] if c.rsplit(".", 1)[0].islower() or "." in c else c].append(c)
for p, v in sorted(bypkg.items()): md.append("- `%s`: %s" % (p, ", ".join(x[len(p) + 1:] for x in v)))
md += ["", "## Missing members (class: names)\n"]
for c, v in sorted(miss_m.items(), key=lambda kv: (-len(kv[1]), kv[0])): md.append("- `%s` (%d): %s" % (c, len(v), ", ".join(v[:40]) + (" ..." if len(v) > 40 else "")))
open(out, "w").write("\n".join(md) + "\n")
print("\n".join(md[:3]))
if "--json" in sys.argv:   # full lists (the .md caps members at 40 per class): {"classes": [...], "members": {class: [m:name|f:name]}}
    json.dump({"classes": miss_c, "members": miss_m}, open(sys.argv[sys.argv.index("--json") + 1], "w"), indent=0)
