#!/usr/bin/env python3
"""C26 (staged while ac3v built): J1e libcore half + attr id reservation. Run from the repo root AFTER the image build finished."""
import os, re, shutil, subprocess, sys
R = "/Volumes/Android-Source"; L = R + "/aosp-4.2.2/libcore"; J = L + "/luni/src/main/java/"
def edit(rel, old, new, once=True):
    p = J + rel; s = open(p).read()
    if new in s: print("already:", rel); return
    assert old in s, (rel, old[:50]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)

# 1. publish J1e java8.jar + overlap additions (CharSequence/Type replaced; Supplier compile stub removed)
shutil.copy(R + "/artifacts/java8/java8.jar", L + "/jbr-java8/java8.jar")
ol = L + "/jbr-java8/overlap.list"; lines = open(ol).read().split()
for x in ("java/lang/CharSequence.class", "java/lang/reflect/Type.class", "java/util/function/Supplier.class"):
    if x not in lines: lines.append(x)
open(ol, "w").write("\n".join(sorted(lines)) + "\n")

# 2. compile-only stub for java.util.function.Supplier (javac 7), deleted before dexing
os.makedirs(J + "java/util/function", exist_ok=True)
open(J + "java/util/function/Supplier.java", "w").write('''/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.util.function;

/**
 * jbr [J1e]: COMPILE-ONLY stub so that javac 7 can compile ThreadLocal.withInitial. Deleted from core.jar before dexing
 * (libcore/jbr-java8/overlap.list); the real interface comes from java8.jar.
 * @hide
 */
public interface Supplier<T> {
    /** @hide */
    T get();
}
''')

# 3. libcore members (Java 8/9/19), @hide = not in the 4.2 SDK API, present at runtime
edit("java/lang/ThreadLocal.java", "    public ThreadLocal() {}\n", '''    public ThreadLocal() {}

    /**
     * jbr [J1e, Java 8]: a thread local whose initial value comes from {@code supplier}.
     * @hide
     */
    public static <S> ThreadLocal<S> withInitial(final java.util.function.Supplier<? extends S> supplier) {
        if (supplier == null) throw new NullPointerException("supplier == null");
        return new ThreadLocal<S>() {
            @Override protected S initialValue() { return supplier.get(); }
        };
    }
''')
for cls in ("Method", "Constructor"):
    edit("java/lang/reflect/%s.java" % cls, "    public Class<?>[] getParameterTypes() {", '''    /**
     * jbr [J1e, Java 8]
     * @hide
     */
    public int getParameterCount() {
        return getParameterTypes().length;
    }

    public Class<?>[] getParameterTypes() {''')
edit("java/math/BigInteger.java", "    public long longValue() {", '''    /**
     * jbr [J1e, Java 8]: exact conversions, ArithmeticException when the value does not fit.
     * @hide
     */
    public long longValueExact() {
        if (bitLength() > 63) throw new ArithmeticException("BigInteger out of long range");
        return longValue();
    }

    /** @hide */
    public int intValueExact() {
        if (bitLength() > 31) throw new ArithmeticException("BigInteger out of int range");
        return intValue();
    }

    /** @hide */
    public short shortValueExact() {
        if (bitLength() > 15) throw new ArithmeticException("BigInteger out of short range");
        return shortValue();
    }

    /** @hide */
    public byte byteValueExact() {
        if (bitLength() > 7) throw new ArithmeticException("BigInteger out of byte range");
        return byteValue();
    }

    public long longValue() {''')
edit("java/io/InputStream.java", "    public int read(byte[] buffer) throws IOException {", '''    /**
     * jbr [J1e, Java 9]: copies the rest of this stream to {@code out}; returns the number of bytes copied.
     * @hide
     */
    public long transferTo(OutputStream out) throws IOException {
        if (out == null) throw new NullPointerException("out == null");
        long n = 0;
        byte[] buf = new byte[8192];
        for (int r; (r = read(buf, 0, buf.length)) >= 0; n += r) out.write(buf, 0, r);
        return n;
    }

    /**
     * jbr [J1e, Java 9]: the rest of this stream.
     * @hide
     */
    public byte[] readAllBytes() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        transferTo(bos);
        return bos.toByteArray();
    }

    public int read(byte[] buffer) throws IOException {''')
edit("java/lang/Thread.java", "    public long getId() {", '''    /**
     * jbr [J1e, Java 19]
     * @hide
     */
    public final long threadId() {
        return getId();
    }

    public long getId() {''')

# 4. framework attr ids of API 22-29 reserved (scripts/res-public-ids.py change)
subprocess.run([sys.executable, R + "/scripts/res-public-ids.py", "--apply"], check=True)
print("C26 applied")
