#!/usr/bin/env python3
"""A34 (aosp-art): restore the J1 Java 8 library merge (D8 --min-api 24 keeps default/static interface methods, dex 037) into core's dex on the ART tree. A06 had dropped it because ART 5.1
had no default-method support; patch-art.sh A32/A35 now provide the missing runtime pieces. The block comes from scripts/art/j1-block.mk (copied from the 4.2.2 tree's JavaLibrary.mk).
Needs libcore/jbr-java8/{java8.jar,overlap.list} (present in aosp-art) and /opt/j1 (scripts/dsh mounts it). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
jl = T + "/libcore/JavaLibrary.mk"
s = open(jl, encoding="utf-8").read()
if "jbr [J1]" in s:
    print("already")
else:
    blk = open(SRC + "/scripts/art/j1-block.mk", encoding="utf-8").read()
    marker = "# Make the core-tests library."
    assert marker in s
    s = s.replace(marker, blk + "\n" + marker, 1)
    open(jl, "w", encoding="utf-8").write(s); print("patched")

ol = T + "/libcore/jbr-java8/overlap.list"
t = open(ol).read()
for c in ("java/lang/SafeVarargs.class", "java/util/concurrent/CountedCompleter.class"):   # classes that 5.1 core has and J1 also defines (D8: defined multiple times)
    if c not in t:
        t += c + "\n"
open(ol, "w").write(t)
print("overlap.list ok")
