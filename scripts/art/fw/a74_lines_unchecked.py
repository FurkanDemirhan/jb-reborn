#!/usr/bin/env python3
"""A74 (aosp-art/libcore): BufferedReader.lines() wraps an IOException in java.io.UncheckedIOException (Android 10), not RuntimeException (self-test StreamsUtilEdgeTests).
UncheckedIOException comes from java8.jar at run time; javac 7 needs a COMPILE-ONLY stub that is listed in libcore/jbr-java8/overlap.list (deleted from core.jar before dexing).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/luni/src/main/java/java/io/BufferedReader.java"
s = open(p, encoding="utf-8").read()
old = "catch (java.io.IOException e) { throw new RuntimeException(e); } if (next == null) done = true;"
new = "catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } if (next == null) done = true;"
if old in s: open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
else: print("already")
stub = T + "/libcore/luni/src/main/java/java/io/UncheckedIOException.java"
if not os.path.exists(stub):
    open(stub, "w").write('''/*
 * jbr [A74]: COMPILE-ONLY stub (deleted from core.jar before dexing, libcore/jbr-java8/overlap.list); the real type comes from java8.jar.
 * @hide
 */
package java.io;

public class UncheckedIOException extends RuntimeException {
    /** @hide */
    public UncheckedIOException(String message, IOException cause) { super(message, cause); }
    /** @hide */
    public UncheckedIOException(IOException cause) { super(cause); }
}
''')
ov = T + "/libcore/jbr-java8/overlap.list"
l = open(ov).read()
if "java/io/UncheckedIOException.class" not in l:
    open(ov, "a").write(("" if l.endswith("\n") else "\n") + "java/io/UncheckedIOException.class\n")
