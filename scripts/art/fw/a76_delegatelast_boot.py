#!/usr/bin/env python3
"""A76 (aosp-art/libcore): DelegateLastClassLoader must look at the BOOT classes only first; Class.forName(name, false, null) uses the SYSTEM class loader in this libcore (ObjectInputStream etc. rely on it),
so the loader saw application classes without a parent (self-test ReflectDelegateLastClassLoaderTests).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/dalvik/src/main/java/dalvik/system/DelegateLastClassLoader.java"
s = open(p, encoding="utf-8").read()
if "BOOT.loadClass" in s: print("already")
else:
    s = s.replace("            return Class.forName(name, false, null);                 // boot class path first", "            return BOOT.loadClass(name);                             // boot class path first (Class.forName(.., null) would use the system loader here)")
    s = s.replace("public final class DelegateLastClassLoader extends PathClassLoader {", "public final class DelegateLastClassLoader extends PathClassLoader {\n    private static final ClassLoader BOOT = new ClassLoader((ClassLoader) null) { };   // parent null = bootstrap only\n", 1)
    open(p, "w", encoding="utf-8").write(s); print("patched")
