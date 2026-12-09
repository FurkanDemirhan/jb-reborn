#!/usr/bin/env python3
"""J1 overlap list: which classes must be deleted from core's javac output before the D8 merge with java8.jar.

A class of java8.jar REPLACES core's class of the same name; all of core's nested classes of that outer class go too (4.2's
ConcurrentHashMap$Segment etc. would otherwise stay behind, referencing fields the new outer class does not have).
usage: tools/j1/overlap.py [core-classes.jar]     (default: core's javac output copied out of the jbr-out volume)
writes aosp-4.2.2/libcore/jbr-java8/overlap.list (one zip pattern per line; `zip -d` treats them as wildcards)."""
import os, re, struct, subprocess, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
J8 = os.path.join(R, "artifacts/java8/java8.jar")
OUT = os.path.join(R, "aosp-4.2.2/libcore/jbr-java8/overlap.list")

def dex_classes(data):
    u = lambda o: struct.unpack_from("<I", data, o)[0]
    def uleb(o):
        v = s = 0
        while True:
            b = data[o]; o += 1; v |= (b & 0x7F) << s; s += 7
            if not b & 0x80: return v, o
    ssz, soff, tsz, toff = struct.unpack_from("<4I", data, 0x38); csz, coff = struct.unpack_from("<2I", data, 0x60)
    out = set()
    for i in range(csz):
        o = u(soff + 4 * u(toff + 4 * u(coff + 32 * i))); _, o = uleb(o)
        out.add(data[o:data.index(b"\0", o)].decode()[1:-1])
    return out

core_jar = sys.argv[1] if len(sys.argv) > 1 else os.path.join(R, "artifacts/scratch/core-classes.jar")
if len(sys.argv) <= 1:
    subprocess.run(["docker", "run", "--rm", "-v", "jbr-out:/out:ro", "-v", os.path.dirname(core_jar) + ":/d", "alpine", "cp",
                    "/out/target/common/obj/JAVA_LIBRARIES/core_intermediates/classes.jar", "/d/" + os.path.basename(core_jar)], check=True)
core = {n[:-6] for n in zipfile.ZipFile(core_jar).namelist() if n.endswith(".class")}
j8 = dex_classes(zipfile.ZipFile(J8).read("classes.dex"))
outers = sorted({c.split("$")[0] for c in j8 if c.split("$")[0] in core})
lines = []
for o in outers:
    lines.append(o + ".class")
    if any(c.startswith(o + "$") for c in core): lines.append(o + "$*")
open(OUT, "w").write("\n".join(lines) + "\n")
print("overlap: %d outer classes replaced (%d patterns) -> %s" % (len(outers), len(lines), OUT))
for o in outers: print("  ", o)
