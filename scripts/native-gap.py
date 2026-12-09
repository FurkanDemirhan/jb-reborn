#!/usr/bin/env python3
"""native-gap: which symbols do the corpus apps' native libraries import that our system libraries do not export?
usage: scripts/native-gap.py [--refresh]   -> corpus/native-gap.md
--refresh copies out/target/product/qemu_arm/system/lib/*.so from the jbr-out docker volume into artifacts/syslibs first.
Only armeabi-v7a / armeabi libraries are checked (what this ROM can run). Symbols an app library resolves from another library
shipped in the same APK are not counted. Weak undefined symbols are ignored (the linker allows them to stay unresolved)."""
import collections, json, os, re, struct, subprocess, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SYS = os.path.join(R, "artifacts/syslibs")
if "--refresh" in sys.argv:
    os.makedirs(SYS, exist_ok=True)
    subprocess.run(["docker", "run", "--rm", "-v", "jbr-out:/out", "-v", SYS + ":/dst", "alpine", "sh", "-c",
                    "cp /out/target/product/qemu_arm/system/lib/*.so /dst/"], check=True)

def dynsyms(data):
    """-> (needed, defined, undefined_strong) of a 32-bit little-endian ELF shared object."""
    if data[:4] != b"\x7fELF" or data[4] != 1: return None
    shoff, = struct.unpack_from("<I", data, 0x20); shentsize, shnum = struct.unpack_from("<HH", data, 0x2E)
    secs = [struct.unpack_from("<10I", data, shoff + i * shentsize) for i in range(shnum)]
    dyn = next((s for s in secs if s[1] == 11), None)   # SHT_DYNSYM
    if dyn is None: return [], set(), set()
    stro = secs[dyn[6]][4]   # sh_link -> .dynstr offset
    name = lambda o: data[stro + o:data.index(b"\0", stro + o)].decode("latin1")
    defined, undef = set(), set()
    for i in range(1, dyn[5] // 16):
        st_name, _v, _s, info, _o, shndx = struct.unpack_from("<IIIBBH", data, dyn[4] + 16 * i)
        bind = info >> 4
        if not st_name: continue
        n = name(st_name)
        if shndx == 0:
            if bind != 2: undef.add(n)   # STB_WEAK undefined may stay unresolved
        elif bind in (1, 2): defined.add(n)
    needed = []
    dsec = next((s for s in secs if s[1] == 6), None)   # SHT_DYNAMIC
    if dsec:
        for k in range(dsec[5] // 8):
            tag, val = struct.unpack_from("<iI", data, dsec[4] + 8 * k)
            if tag == 0: break
            if tag == 1: needed.append(name(val))
    return needed, defined, undef

sysdef = {}
for f in os.listdir(SYS):
    if f.endswith(".so"):
        r = dynsyms(open(os.path.join(SYS, f), "rb").read())
        if r: sysdef[f] = r[1]
allsys = set().union(*sysdef.values())

corpus = json.load(open(os.path.join(R, "corpus/corpus.json")))
miss_sym, miss_lib, per_app = collections.defaultdict(set), collections.defaultdict(set), {}
for app in corpus:
    z = zipfile.ZipFile(os.path.join(R, "corpus/apks", app["apk"]))
    libs = [n for n in z.namelist() if re.match(r"lib/armeabi-v7a/[^/]+\.so$", n)] or [n for n in z.namelist() if re.match(r"lib/armeabi/[^/]+\.so$", n)]
    if not libs: continue
    parsed = {os.path.basename(n): dynsyms(z.read(n)) for n in libs}
    parsed = {k: v for k, v in parsed.items() if v}
    own = set().union(*(v[1] for v in parsed.values())) if parsed else set()
    ms, ml = set(), set()
    for lib, (needed, _d, undef) in parsed.items():
        for nd in needed:
            if nd not in parsed and nd not in sysdef: ml.add(nd)
        for s in undef - own - allsys: ms.add(s)
    for s in ms: miss_sym[s].add(app["pkg"])
    for l in ml: miss_lib[l].add(app["pkg"])
    per_app[app["pkg"]] = dict(libs=sorted(parsed), missing_libs=sorted(ml), missing_symbols=sorted(ms))

native = len(per_app); clean = sum(1 for v in per_app.values() if not v["missing_libs"] and not v["missing_symbols"])
md = ["# Native symbol gap (scripts/native-gap.py)\n",
      "apps with ARM native libraries: **%d**; fully resolvable against our system/lib: **%d**\n" % (native, clean),
      "## Missing system libraries\n", "| library | apps |", "|---|---|"]
md += ["| `%s` | %d: %s |" % (k, len(v), ", ".join(sorted(v)[:4])) for k, v in sorted(miss_lib.items(), key=lambda kv: -len(kv[1]))]
md += ["", "## Missing symbols\n", "| symbol | apps |", "|---|---|"]
md += ["| `%s` | %d: %s |" % (k, len(v), ", ".join(sorted(v)[:3])) for k, v in sorted(miss_sym.items(), key=lambda kv: (-len(kv[1]), kv[0]))[:300]]
md += ["", "## Per app\n"] + ["- `%s`: %d libs, missing libs %s, missing symbols %d" % (k, len(v["libs"]), v["missing_libs"] or "-", len(v["missing_symbols"])) for k, v in sorted(per_app.items())]
open(os.path.join(R, "corpus/native-gap.md"), "w").write("\n".join(md) + "\n")
json.dump(per_app, open(os.path.join(R, "corpus/native-gap.json"), "w"), indent=1)
print("\n".join(md[:2])); print("missing libs:", sorted(((k, len(v)) for k, v in miss_lib.items()), key=lambda x: -x[1])[:10])
print("top symbols:", [(k, len(v)) for k, v in sorted(miss_sym.items(), key=lambda kv: -len(kv[1]))[:40]])
