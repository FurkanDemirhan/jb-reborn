#!/usr/bin/env python3
"""gap-scan-desc: descriptor-aware corpus scan. For every method reference of every corpus app to a framework class (android./java./javax./...),
check that the BUILT image has a method with that name AND the same prototype (return type is part of the call descriptor, e.g.
LinkProperties.getLinkAddresses()Ljava/util/List; vs ()Ljava/util/Collection; = NoSuchMethodError at run time). Reports name-found-but-prototype-differs cases.
usage: scripts/gap-scan-desc.py [JARDIR=artifacts/fwjars-dev]   -> corpus/gap-desc.md"""
import collections, json, os, re, struct, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JARS = sys.argv[1] if len(sys.argv) > 1 else os.path.join(R, "artifacts/fwjars-dev")
PFX = ("Landroid/", "Ljava/", "Ljavax/", "Ldalvik/", "Lorg/apache/", "Lorg/json/", "Lorg/w3c/", "Lorg/xml/", "Lorg/xmlpull/", "Lcom/android/")

def uleb(d, o):
    v = s = 0
    while True:
        b = d[o]; o += 1; v |= (b & 0x7F) << s; s += 7
        if not b & 0x80: return v, o

def parse(data):
    u32 = lambda o: struct.unpack_from("<I", data, o)[0]
    ssz, soff, tsz, toff, psz, poff, fsz, foff, msz, moff, csz, coff = struct.unpack_from("<12I", data, 0x38)
    strs = []
    for i in range(ssz):
        o = u32(soff + 4 * i); _, o = uleb(data, o); e = data.index(b"\0", o); strs.append(data[o:e].decode("utf-8", "replace"))
    types = [strs[u32(toff + 4 * i)] for i in range(tsz)]
    protos = []
    for i in range(psz):
        _sh, ret, po = struct.unpack_from("<III", data, poff + 12 * i)
        ps = ""
        if po:
            n = u32(po); ps = "".join(types[struct.unpack_from("<H", data, po + 4 + 2 * k)[0]] for k in range(n))
        protos.append("(%s)%s" % (ps, types[ret]))
    mids = [struct.unpack_from("<HHI", data, moff + 8 * i) for i in range(msz)]
    refs = [(types[c], strs[n], protos[p]) for c, p, n in mids]
    classes = {}
    for i in range(csz):
        cidx, acc, sup, ifo, _, _, cdo, _ = struct.unpack_from("<8I", data, coff + 32 * i)
        c = classes.setdefault(types[cidx], dict(sup=None, ifs=[], m=set()))
        c["sup"] = types[sup] if sup != 0xFFFFFFFF else None
        if ifo:
            n = u32(ifo); c["ifs"] = [types[struct.unpack_from("<H", data, ifo + 4 + 2 * k)[0]] for k in range(n)]
        if cdo:
            o = cdo; sf, o = uleb(data, o); inf, o = uleb(data, o); dm, o = uleb(data, o); vm, o = uleb(data, o)
            for _ in range(sf + inf):
                _d, o = uleb(data, o); _a, o = uleb(data, o)
            idx = 0
            for cnt in (dm, vm):
                idx = 0
                for _ in range(cnt):
                    d, o = uleb(data, o); _a, o = uleb(data, o); _c, o = uleb(data, o); idx += d
                    c["m"].add((mids and strs[mids[idx][2]], protos[mids[idx][1]]))
    return classes, refs

built = {}
for jar in sorted(os.listdir(JARS)):
    if not jar.endswith(".jar"): continue
    z = zipfile.ZipFile(os.path.join(JARS, jar))
    for n in z.namelist():
        if re.fullmatch(r"classes\d*\.dex", n): built.update(parse(z.read(n))[0])
print("built classes:", len(built), flush=True)

def find(owner, name, proto, seen=None):
    """True/False = (name,proto) resolved in the hierarchy; None = hierarchy leaves the built set (cannot judge). Also returns the protos with that name."""
    seen = seen if seen is not None else set(); names = set(); incomplete = False
    stack = [owner]
    while stack:
        t = stack.pop()
        if t in seen: continue
        seen.add(t)
        c = built.get(t)
        if c is None:
            if t != "Ljava/lang/Object;" or t == owner: incomplete = True
            continue
        for (n, p) in c["m"]:
            if n == name:
                if p == proto: return True, names
                names.add(p)
        if c["sup"]: stack.append(c["sup"])
        stack.extend(c["ifs"])
    return (None if incomplete and not names else False), names

corpus = json.load(open(os.path.join(R, "corpus/corpus.json")))
corpus = corpus["apps"] if isinstance(corpus, dict) and "apps" in corpus else corpus
bad = collections.defaultdict(lambda: [set(), set()])
for app in corpus:
    try: z = zipfile.ZipFile(os.path.join(R, "corpus/apks", app["apk"]))
    except Exception: continue
    appc, refs = set(), []
    for dn in sorted(n for n in z.namelist() if re.fullmatch(r"classes\d*\.dex", n)):
        cl, r = parse(z.read(dn)); appc |= set(cl); refs += r
    seen_refs = set()
    for owner, name, proto in refs:
        if owner in appc or not owner.startswith(PFX) or name in ("<init>", "<clinit>") or owner.startswith("["): continue
        key = (owner, name, proto)
        if key in seen_refs: continue
        seen_refs.add(key)
        ok, others = find(owner, name, proto)
        if ok is False and others:    # name exists, prototype differs
            b = bad[key]; b[0].add(app["pkg"]); b[1] |= others
rows = sorted(bad.items(), key=lambda kv: -len(kv[1][0]))
md = ["# Prototype mismatches vs the BUILT image (scripts/gap-scan-desc.py)\n", "%d distinct (owner, method, prototype) references whose name exists in the built class hierarchy with a different prototype\n" % len(rows),
      "| call | apps | built prototypes |", "|---|---|---|"]
for (o, n, p), (apps, others) in rows[:200]:
    md.append("| `%s.%s%s` | %d | %s |" % (o[1:-1].replace("/", "."), n, p, len(apps), ", ".join("`%s`" % x for x in sorted(others))))
open(os.path.join(R, "corpus/gap-desc.md"), "w").write("\n".join(md) + "\n")
print("\n".join(md[:2])); print("\n".join(md[4:30]))
