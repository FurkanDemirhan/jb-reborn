#!/usr/bin/env python3
"""A48 (aosp-art): Android 10 sun.misc.Unsafe members that apps use (wifi_password_manager: getInt(long) ...): raw-address access via libcore.io.Memory, allocateMemory/freeMemory/copyMemory/setMemory on
non-movable arrays, sub-word / float / double field access with CAS on the aligned word. Pure Java, no libart change. The block lives in a48_unsafe_block.java.txt. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/libart/src/main/java/sun/misc/Unsafe.java"
s = open(p, encoding="utf-8").read()
if "jbr [A48]" in s:
    print("already")
else:
    block = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "a48_unsafe_block.java.txt"), encoding="utf-8").read()
    a = s.index("    // jbr [A33] Java 8 Unsafe")
    open(p, "w", encoding="utf-8").write(s[:a] + block + "\n" + s[a:]); print("patched")
