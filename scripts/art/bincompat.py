#!/usr/bin/env python3
"""ART R4b scout: binary-compatibility scan. For every class in the "client" jars (e.g. the 4.2.2 framework/services jars as class files) it resolves each
class/method/field reference that points INTO the library jar's namespace (any class present in the OLD core jar) against the NEW library jar (5.1 core-libart
classes), following super classes and interfaces, and prints what is missing. Usage: bincompat.py NEW_LIB.jar OLD_LIB.jar CLIENT.jar [CLIENT2.jar ...]
No dependencies (constant-pool parser)."""
import sys, struct, zipfile, collections

def parse(data):
    p = 8
    n = struct.unpack(">H", data[p:p+2])[0]; p += 2
    cp = [None] * n
    i = 1
    while i < n:
        t = data[p]; p += 1
        if t == 1:
            l = struct.unpack(">H", data[p:p+2])[0]; cp[i] = ("u", data[p+2:p+2+l].decode("utf-8", "replace")); p += 2 + l
        elif t in (3, 4): p += 4
        elif t in (5, 6): p += 8; i += 1
        elif t in (7, 8, 16): cp[i] = ("c" if t == 7 else "x", struct.unpack(">H", data[p:p+2])[0]); p += 2
        elif t in (9, 10, 11, 12): cp[i] = (chr(ord("a") + t - 9), struct.unpack(">HH", data[p:p+4])); p += 4
        elif t == 15: p += 3
        elif t == 18: p += 4
        else: raise ValueError("tag %d" % t)
        i += 1
    def u(ix): return cp[ix][1]
    p += 2
    this = u(cp[struct.unpack(">H", data[p:p+2])[0]][1]); p += 2
    sc = struct.unpack(">H", data[p:p+2])[0]; p += 2
    sup = u(cp[sc][1]) if sc else None
    ni = struct.unpack(">H", data[p:p+2])[0]; p += 2
    ifs = []
    for _ in range(ni):
        ifs.append(u(cp[struct.unpack(">H", data[p:p+2])[0]][1])); p += 2
    members = set()
    for kind in ("f", "m"):
        cnt = struct.unpack(">H", data[p:p+2])[0]; p += 2
        for _ in range(cnt):
            acc, ni_, di, na = struct.unpack(">HHHH", data[p:p+8]); p += 8
            members.add((kind, u(ni_), u(di)))
            for _ in range(na):
                p += 2; l = struct.unpack(">I", data[p:p+4])[0]; p += 4 + l
    refs = []
    for e in cp:
        if not e: continue
        if e[0] in ("a", "b", "c") and False: pass
    for e in cp:
        if not e: continue
        if e[0] in ("a", "b", "k"):   # fieldref / methodref / imethodref
            ci, nt = e[1]
            owner = u(cp[ci][1]); nm, ds = cp[nt][1]
            refs.append(("f" if e[0] == "a" else "m", owner, u(nm), u(ds)))
    return this, sup, ifs, members, refs

def load(jar):
    cls = {}
    with zipfile.ZipFile(jar) as z:
        for n in z.namelist():
            if n.endswith(".class"):
                try: t, s, i, m, r = parse(z.read(n))
                except Exception as ex: continue
                cls[t] = (s, i, m, r)
    return cls

new = load(sys.argv[1]); old = load(sys.argv[2])
def resolve(lib, owner, kind, name, desc, seen=None):
    if owner not in lib: return None   # unknown owner
    seen = seen or set()
    if owner in seen: return False
    seen.add(owner)
    s, i, m, _ = lib[owner]
    if (kind, name, desc) in m: return True
    for sup in ([s] if s else []) + i:
        if sup in lib:
            r = resolve(lib, sup, kind, name, desc, seen)
            if r: return True
        else:
            pass   # super outside the lib (e.g. java/lang/Object resolved elsewhere): treat as found-later
    return False
missing_cls = collections.Counter(); missing_m = collections.Counter(); users = collections.defaultdict(set)
total = 0
for jar in sys.argv[3:]:
    cl = load(jar)
    for cname, (s, i, m, refs) in cl.items():
        for kind, owner, name, desc in refs:
            o = owner.lstrip("[")
            if o.startswith("L") and o.endswith(";"): o = o[1:-1]
            if o not in old: continue   # not a library class in the old world
            total += 1
            if o not in new:
                missing_cls[o] += 1; users[o].add(cname); continue
            if name.startswith("<"): 
                if kind == "m" and (kind, name, desc) not in new[o][2] and name == "<init>": missing_m[(o, name, desc)] += 1; users[(o, name, desc)].add(cname)
                continue
            r = resolve(new, o, kind, name, desc)
            if r is False:
                # maybe inherited from a super outside `new` (Object): ignore
                missing_m[(o, name, desc)] += 1; users[(o, name, desc)].add(cname)
print("library refs checked: %d" % total)
print("== missing classes (%d)" % len(missing_cls))
for c, n in missing_cls.most_common(60): print("  %5d %s   e.g. %s" % (n, c, sorted(users[c])[0]))
print("== missing members (%d)" % len(missing_m))
for k, n in missing_m.most_common(120): print("  %5d %s.%s%s   e.g. %s" % (n, k[0], k[1], k[2], sorted(users[k])[0]))
