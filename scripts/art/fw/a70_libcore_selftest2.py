#!/usr/bin/env python3
"""A70 (aosp-art/libcore, files that exist only in the ART libcore): Long.decode("0x"/"#"/"-0x") must throw NumberFormatException (the empty-digits check ran before the index advance),
ClassLoader(null) means the bootstrap loader as in Android 10 (the 5.1 code threw NullPointerException). Found by the self-test triage 2026-12-13. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
def sub(path, old, new):
    p = T + "/" + path; s = open(p, encoding="utf-8").read()
    if new in s: print("already", path); return
    assert old in s, (path, old[:50]); open(p, "w", encoding="utf-8").write(s.replace(old, new)); print("patched", path)
L = "libcore/luni/src/main/java/java/lang/Long.java"
sub(L, "                if (i == length) {\n                    throw invalidLong(string);\n                }\n                i++;\n                base = 16;", "                i++;   // jbr [C74]: check AFTER the prefix\n                if (i == length) {\n                    throw invalidLong(string);\n                }\n                base = 16;")
sub(L, "            if (i == length) {\n                throw invalidLong(string);\n            }\n            i++;\n            base = 16;", "            i++;   // jbr [C74]\n            if (i == length) {\n                throw invalidLong(string);\n            }\n            base = 16;")
sub("libcore/libart/src/main/java/java/lang/ClassLoader.java", "    protected ClassLoader(ClassLoader parentLoader) {\n        this(parentLoader, false);\n    }", "    protected ClassLoader(ClassLoader parentLoader) {\n        // jbr [C75]: Android 10 accepts a null parent (= bootstrap loader); the 5.1 libcore threw NullPointerException\n        this(parentLoader, true);\n    }")

C = "libcore/libart/src/main/java/java/lang/ClassLoader.java"
for old, new in (("URL resource = parent.getResource(resName);", "URL resource = (parent != null ? parent : BootClassLoader.getInstance()).getResource(resName);   // jbr [C75]"),
                 ("Enumeration<URL> first = parent.getResources(resName);", "Enumeration<URL> first = (parent != null ? parent : BootClassLoader.getInstance()).getResources(resName);   // jbr [C75]"),
                 ("clazz = parent.loadClass(className, false);", "clazz = (parent != null ? parent : BootClassLoader.getInstance()).loadClass(className, false);   // jbr [C75]")):
    sub(C, old, new)
