#!/usr/bin/env python3
"""Which arm64 libraries in corpus/apks can live on 16 KB pages? usage: page16-scan.py [DIR]
ok = segments aligned to 16 KB; tail = aligned, but PT_GNU_RELRO ends inside a page that also holds writable data (the plain linker
makes that data read-only; page-size.patch rounds down there, page16/convert-elf.py trims the header); easy = 4 KB library, but no 16 KB page holds both code and writable data (only the file layout must change);
relro = the shared page is writable only until relocation is done
(the plain linker would then drop its execute right: trim PT_GNU_RELRO, which leaves the page writable and executable); mixed = code and lasting writable data share a page."""
import collections, glob, os, struct, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))); P = 16384
def kind(b):
    if b[:5] != b"\x7fELF\x02": return "notelf64"
    off, = struct.unpack_from("<Q", b, 32); size, n = struct.unpack_from("<HH", b, 54)
    ph = [struct.unpack_from("<IIQQQQQQ", b, off + i * size) for i in range(n)]   # type flags off vaddr paddr filesz memsz align
    load = [p for p in ph if p[0] == 1]; relro = [(p[3], p[3] + p[6]) for p in ph if p[0] == 0x6474e552]
    if all(p[7] >= P for p in load):
        tail = any(e % P and any(p[1] & 2 and p[3] + p[6] > e and p[3] < -(-e // P) * P for p in load) for _, e in relro)
        return "tail" if tail else "ok"
    x, w = set(), set()
    for p in load:
        pages = range(p[3] // P, (p[3] + p[6] + P - 1) // P)
        if p[1] & 1: x |= set(pages)
        if p[1] & 2: w |= set(pages)
    if not x & w: return "easy"
    for a, e in relro: 
        last = set()
        for p in load:
            if p[1] & 2:
                s, t = p[3], p[3] + p[6]
                if a <= s < e: s = min(e, t)
                if s < t: last |= set(range(s // P, (t + P - 1) // P))
        if not x & last: return "relro"
    return "mixed"
libs, apps, worst = collections.Counter(), collections.Counter(), ["none", "ok", "tail", "easy", "relro", "mixed"]
names = collections.defaultdict(collections.Counter)
for apk in sorted(glob.glob((sys.argv[1] if len(sys.argv) > 1 else R + "/corpus/apks") + "/*.apk")):
    z = zipfile.ZipFile(apk); all_libs = [n for n in z.namelist() if n.startswith("lib/") and n.endswith(".so")]
    k = [(kind(z.read(n)), n) for n in all_libs if "/arm64-v8a/" in n]; k = [q for q in k if q[0] != "notelf64"]
    for a, n in k: libs[a] += 1; names[a][os.path.basename(n)] += 1
    apps[max((a for a, _ in k), key=worst.index) if k else ("32-bit only" if all_libs else "none")] += 1
print("libraries", dict(libs)); print("apps by their worst library", dict(apps), "total", sum(apps.values()))
for a in ("mixed", "relro", "easy", "tail"): print(a, names[a].most_common(8))
