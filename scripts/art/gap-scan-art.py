#!/usr/bin/env python3
"""gap-scan-built: like gap-scan.py, but resolves corpus framework references against the *built* jars (what the image really has,
including hidden methods and our backports) instead of 4.2.2's api/current.txt.
usage: scripts/gap-scan-built.py [--refresh]   -> corpus/gap-art.md (+ .json)
--refresh copies the jars from the jbr-out docker volume into artifacts/fwjars-art first."""
import collections, importlib.util, json, os, re, struct, subprocess, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
_s = importlib.util.spec_from_file_location("gapscan", os.path.join(R, "scripts/gap-scan.py")); G = importlib.util.module_from_spec(_s); _s.loader.exec_module(G)
JARS = os.path.join(R, "artifacts/fwjars-art")
if "--refresh" in sys.argv:
    subprocess.run(["docker", "run", "--rm", "-v", "jbr-out-art:/out", "-v", JARS + ":/dst", "alpine", "sh", "-c",
                    "cd /out/target/product/qemu_arm/system/framework && cp core.jar framework.jar framework-compat.jar ext.jar bouncycastle.jar apache-xml.jar android.policy.jar telephony-common.jar /dst/"], check=True)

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
print("built classes:", len(classes), flush=True)

a29 = G.parse_api(G.API29)
corpus = json.load(open(os.path.join(R, "corpus/corpus.json")))
per_app, miss_cls, miss_mem = {}, collections.defaultdict(set), collections.defaultdict(set)
for app in corpus:
    z = zipfile.ZipFile(os.path.join(R, "corpus/apks", app["apk"]))
    appcls, refs = set(), []
    for dn in sorted(n for n in z.namelist() if re.fullmatch(r"classes\d*\.dex", n)):
        _v, ac, r = G.dex_refs(z.read(dn)); appcls |= ac; refs += r
    mc, mm = set(), set()
    for owner, name, kind, desc in refs:
        if desc in appcls or not owner.startswith(G.PREFIXES): continue
        if owner not in classes: mc.add(owner); continue
        if name in ("<init>", "<clinit>"): continue
        if not G.resolve(classes, owner, name, "m" if kind == "m" else "f"): mm.add("%s.%s" % (owner, name))
    for c in mc: miss_cls[c].add(app["pkg"])
    for m in mm: miss_mem[m].add(app["pkg"])
    per_app[app["pkg"]] = (sorted(mc), sorted(mm))
def in29(name, cls):
    if cls: return name in a29
    o, _, m = name.rpartition("."); return G.resolve(a29, o, m, "m") or G.resolve(a29, o, m, "f")
top_c = sorted(miss_cls.items(), key=lambda kv: -len(kv[1])); top_m = sorted(miss_mem.items(), key=lambda kv: -len(kv[1]))
clean = sum(1 for c, m in per_app.values() if not c and not m)
md = ["# Corpus gap vs the BUILT image (scripts/gap-scan-built.py)\n",
      "apps with no unresolved framework reference: **%d / %d**; distinct missing classes %d, members %d\n" % (clean, len(per_app), len(top_c), len(top_m)),
      "## Missing classes\n", "| class | apps | in API 29 |", "|---|---|---|"]
md += ["| `%s` | %d | %s |" % (k, len(v), "yes" if in29(k, True) else "no") for k, v in top_c[:80]]
md += ["", "## Missing members\n", "| member | apps | in API 29 |", "|---|---|---|"]
md += ["| `%s` | %d | %s |" % (k, len(v), "yes" if in29(k, False) else "no") for k, v in top_m[:120]]
open(os.path.join(R, "corpus/gap-art.md"), "w").write("\n".join(md) + "\n")
json.dump({k: dict(classes=v[0], members=v[1]) for k, v in per_app.items()}, open(os.path.join(R, "corpus/gap-art.json"), "w"), indent=1)
print("\n".join(md[:2])); print("top classes:", [(k, len(v)) for k, v in top_c[:12]]); print("top members:", [(k, len(v)) for k, v in top_m[:12]])
