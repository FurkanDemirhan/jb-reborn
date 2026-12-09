#!/usr/bin/env python3
"""ctor-gap: constructors the corpus apps call on framework/core classes that the BUILT image does not have
(gap-scan*.py ignore <init>; the stub generator adds no constructors). Matches by full descriptor.
usage: scripts/ctor-gap.py   (uses artifacts/fwjars, refresh with gap-scan-built.py --refresh)  -> corpus/ctor-gap.md"""
import collections, json, os, re, struct, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

def uleb(d, o):
    v = s = 0
    while True:
        b = d[o]; o += 1; v |= (b & 0x7F) << s; s += 7
        if not b & 0x80: return v, o

def parse(d):
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    ssz, soff, tsz, toff, psz, poff, fsz, foff, msz, moff, csz, coff = struct.unpack_from("<12I", d, 0x38)
    strs = []
    for i in range(ssz):
        o = u32(soff + 4 * i); _, o = uleb(d, o); strs.append(d[o:d.index(b"\0", o)].decode("utf-8", "replace"))
    types = [strs[u32(toff + 4 * i)] for i in range(tsz)]
    protos = []
    for i in range(psz):
        shorty, ret, par = struct.unpack_from("<3I", d, poff + 12 * i)
        ps = []
        if par:
            n = u32(par); ps = [types[struct.unpack_from("<H", d, par + 4 + 2 * k)[0]] for k in range(n)]
        protos.append("(" + "".join(ps) + ")" + types[ret])
    methods = [struct.unpack_from("<HHI", d, moff + 8 * i) for i in range(msz)]
    defined = set(types[u32(coff + 32 * i)] for i in range(csz))
    return strs, types, protos, methods, defined, (csz, coff, u32)

def class_ctors(d, out):
    strs, types, protos, methods, defined, (csz, coff, u32) = parse(d)
    for i in range(csz):
        cdo = u32(coff + 32 * i + 24)
        if not cdo: continue
        o = cdo; sf, o = uleb(d, o); inf, o = uleb(d, o); dm, o = uleb(d, o); vm, o = uleb(d, o)
        for _ in range(sf + inf): _, o = uleb(d, o); _, o = uleb(d, o)
        idx = 0
        for _ in range(dm):
            dd, o = uleb(d, o); _, o = uleb(d, o); _, o = uleb(d, o); idx += dd
            c, p, n = methods[idx]
            if strs[n] == "<init>": out[types[c]].add(protos[p])
        for _ in range(vm): _, o = uleb(d, o); _, o = uleb(d, o); _, o = uleb(d, o)

have = collections.defaultdict(set)
for j in os.listdir(os.path.join(R, "artifacts/fwjars")):
    if j.endswith(".jar"):
        z = zipfile.ZipFile(os.path.join(R, "artifacts/fwjars", j))
        for n in z.namelist():
            if re.fullmatch(r"classes\d*\.dex", n): class_ctors(z.read(n), have)
miss = collections.defaultdict(set)
for app in json.load(open(os.path.join(R, "corpus/corpus.json"))):
    z = zipfile.ZipFile(os.path.join(R, "corpus/apks", app["apk"]))
    for dn in [n for n in z.namelist() if re.fullmatch(r"classes\d*\.dex", n)]:
        d = z.read(dn); strs, types, protos, methods, defined, _ = parse(d)
        for c, p, n in methods:
            t = types[c]
            if strs[n] != "<init>" or t in defined or not t.startswith(("Landroid/", "Ljava/", "Ljavax/")) or t not in have: continue
            if protos[p] not in have[t]: miss[(t, protos[p])].add(app["pkg"])
rows = sorted(miss.items(), key=lambda kv: -len(kv[1]))
md = ["# Missing constructors (scripts/ctor-gap.py)\n", "| constructor | apps | examples |", "|---|---|---|"]
md += ["| `%s.<init>%s` | %d | %s |" % (t[1:-1].replace("/", "."), p, len(v), ", ".join(sorted(v)[:3])) for (t, p), v in rows[:150]]
open(os.path.join(R, "corpus/ctor-gap.md"), "w").write("\n".join(md) + "\n")
print(len(rows), "missing constructors"); print("\n".join(md[3:33]))
