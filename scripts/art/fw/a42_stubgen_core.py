#!/usr/bin/env python3
"""A42 (aosp-art/libcore): run the project's api-stubgen (default-behaviour stubs for API 18-29 java.*/javax.* methods the 5.1 core lacks) against the ART core, then strip the generated
block again from the hand-sized core classes (java.lang.Class / String / Object, java.lang.ref.Reference: ART pre-allocates their class objects with a hard-coded vtable size, see patch-art.sh A36,
so any virtual method added there breaks boot). Idempotent."""
import os, re, subprocess, sys
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
env = dict(os.environ, JBR_STUB_ROOTS=os.path.relpath(T, SRC) + "/libcore")
subprocess.run([sys.executable, SRC + "/scripts/api-stubgen.py", "--pkgs", "java.,javax.", "--apply"], env=env, check=True, stdout=subprocess.DEVNULL)
for rel in ("libart/src/main/java/java/lang/Class.java", "libart/src/main/java/java/lang/String.java", "libart/src/main/java/java/lang/Object.java",
            "libart/src/main/java/java/lang/ref/Reference.java", "luni/src/main/java/java/lang/Object.java",
            "luni/src/main/java/java/util/regex/Matcher.java"):   # Matcher: stub bodies call jbrGroupIndex (named groups) that only the 4.2.2 Matcher has
    f = T + "/libcore/" + rel
    if not os.path.exists(f): continue
    s = open(f, encoding="utf-8").read()
    n = re.sub(r"[ \t]*// jbr-stubgen begin.*?// jbr-stubgen end\n", "", s, flags=re.S)
    if n != s:
        open(f, "w", encoding="utf-8").write(n); print("stripped stubgen block from", rel)
