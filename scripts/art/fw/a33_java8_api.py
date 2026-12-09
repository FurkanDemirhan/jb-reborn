#!/usr/bin/env python3
"""A33 (aosp-art/libcore): the Java 8 library bits that modern apps call and 5.1 lacks, found on the phone (ART4 round 6.1):
 - LibreTube (androidx.work): java.lang.Integer.hashCode(int)  (NoSuchMethodError) -> static hashCode(x) for all boxed types + Integer/Long/Double sum/max/min
 - ChatGPT (kotlinx.coroutines): sun.misc.Unsafe.getAndSetObject/getAndAddInt/Long/getAndSetInt/Long (NoSuchMethodError) -> CAS loops over the existing compareAndSwap natives
Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
L = T + "/libcore/"

def add_before_last_brace(path, marker, code):
    s = open(path, encoding="utf-8").read()
    if marker in s:
        print("already", os.path.basename(path)); return
    i = s.rstrip().rfind("}")
    s = s[:i] + "\n    // " + marker + "\n" + code + "\n}\n"
    open(path, "w", encoding="utf-8").write(s); print("patched", os.path.basename(path))

box = {
 "Integer": ("int", "return value;", ["public static int sum(int a, int b) { return a + b; }", "public static int max(int a, int b) { return a >= b ? a : b; }", "public static int min(int a, int b) { return a <= b ? a : b; }"]),
 "Long": ("long", "return (int) (value ^ (value >>> 32));", ["public static long sum(long a, long b) { return a + b; }", "public static long max(long a, long b) { return a >= b ? a : b; }", "public static long min(long a, long b) { return a <= b ? a : b; }"]),
 "Double": ("double", "long bits = Double.doubleToLongBits(value); return (int) (bits ^ (bits >>> 32));", ["public static double sum(double a, double b) { return a + b; }", "public static double max(double a, double b) { return Math.max(a, b); }", "public static double min(double a, double b) { return Math.min(a, b); }"]),
 "Float": ("float", "return Float.floatToIntBits(value);", []),
 "Short": ("short", "return (int) value;", []),
 "Byte": ("byte", "return (int) value;", []),
 "Character": ("char", "return (int) value;", []),
 "Boolean": ("boolean", "return value ? 1231 : 1237;", []),
}
for name, (typ, body, extra) in box.items():
    code = "    public static int hashCode(%s value) { %s }\n" % (typ, body) + "".join("    " + e + "\n" for e in extra)
    add_before_last_brace(L + "luni/src/main/java/java/lang/%s.java" % name, "jbr [A33] Java 8 statics", code)

uns = '''    public final int getAndAddInt(Object obj, long offset, int delta) {
        int v;
        do { v = getIntVolatile(obj, offset); } while (!compareAndSwapInt(obj, offset, v, v + delta));
        return v;
    }
    public final long getAndAddLong(Object obj, long offset, long delta) {
        long v;
        do { v = getLongVolatile(obj, offset); } while (!compareAndSwapLong(obj, offset, v, v + delta));
        return v;
    }
    public final int getAndSetInt(Object obj, long offset, int newValue) {
        int v;
        do { v = getIntVolatile(obj, offset); } while (!compareAndSwapInt(obj, offset, v, newValue));
        return v;
    }
    public final long getAndSetLong(Object obj, long offset, long newValue) {
        long v;
        do { v = getLongVolatile(obj, offset); } while (!compareAndSwapLong(obj, offset, v, newValue));
        return v;
    }
    public final Object getAndSetObject(Object obj, long offset, Object newValue) {
        Object v;
        do { v = getObjectVolatile(obj, offset); } while (!compareAndSwapObject(obj, offset, v, newValue));
        return v;
    }
'''
add_before_last_brace(L + "libart/src/main/java/sun/misc/Unsafe.java", "jbr [A33] Java 8 Unsafe", uns)
