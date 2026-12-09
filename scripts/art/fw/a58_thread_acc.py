#!/usr/bin/env python3
"""A58 (aosp-art/libcore): java.lang.Thread.inheritedAccessControlContext. The merged Java 8 library's ForkJoinWorkerThread (OpenJDK) reads it through Unsafe in its static initialiser:
Thread.class.getDeclaredField("inheritedAccessControlContext") -> NoSuchFieldException -> ExceptionInInitializerError for EVERY use of ForkJoinPool.commonPool()
(CompletableFuture.supplyAsync, parallel streams): found by the crash triage of com.mrbimc.selinux (2026-12-09).  The 4.2.2 Thread has the field, the ART 5.1 libart Thread had not.  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
tf = T + "/libcore/libart/src/main/java/java/lang/Thread.java"
s = open(tf, encoding="utf-8").read()
if "inheritedAccessControlContext" in s: print("already")
else:
    a = "    int threadLocalRandomSecondarySeed;\n"
    assert a in s
    s = s.replace(a, a + "    Object inheritedAccessControlContext;   // jbr [A58]: read through Unsafe by ForkJoinWorkerThread (J1)\n", 1)
    open(tf, "w", encoding="utf-8").write(s); print("patched Thread")
