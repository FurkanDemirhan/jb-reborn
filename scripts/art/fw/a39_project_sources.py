#!/usr/bin/env python3
"""A39 (aosp-art/libcore): the project's added core sources that the 5.1 tree replacement (A06) dropped: the compile-time stubs of Java 8 packages (java.util.function/stream, java.nio.file,
java.time, JbrArrays, Spliterator; replaced by the real J1 classes at the D8 merge via overlap.list) go back into luni; the com.android.org.conscrypt compat classes (OpenSSLSocketFactoryImpl,
OpenSSLSocketImpl, SSLParametersImpl - apps/okhttp probe them) go into the jbr-legacy-net boot jar next to the harmony JSSE they delegate to. Idempotent."""
import os, shutil
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OLD = SRC + "/aosp-4.2.2/libcore/luni/src/main/java/"
files = """java/nio/file/FileSystem.java java/nio/file/FileSystems.java java/nio/file/Path.java java/time/Instant.java java/time/ZoneId.java java/util/JbrArrays.java java/util/Spliterator.java
java/util/function/IntFunction.java java/util/function/IntToDoubleFunction.java java/util/function/IntToLongFunction.java java/util/function/IntUnaryOperator.java java/util/function/Supplier.java java/util/function/Function.java
java/util/stream/DoubleStream.java java/util/stream/IntStream.java java/util/stream/LongStream.java java/util/stream/Stream.java""".split()
for f in files:
    d = T + "/libcore/luni/src/main/java/" + f
    if not os.path.exists(d):
        os.makedirs(os.path.dirname(d), exist_ok=True); shutil.copy(OLD + f, d); print("added", f)
for f in ("OpenSSLSocketFactoryImpl", "OpenSSLSocketImpl", "SSLParametersImpl"):
    rel = "com/android/org/conscrypt/%s.java" % f
    d = T + "/libcore/jbr-legacy-net/src/main/java/" + rel
    if not os.path.exists(d):
        os.makedirs(os.path.dirname(d), exist_ok=True); shutil.copy(OLD + rel, d); print("added", rel)
