#!/usr/bin/env python3
"""A53 (aosp-art/libcore): more COMPILE-ONLY stubs of the Java 8 library, so that the real bodies of A51 (Random.ints(), Atomic*.updateAndGet,
BitSet.stream, ...) compile under javac 7.  Like the A33/J1f stubs they are deleted from core.jar before dexing (libcore/jbr-java8/overlap.list)
and the real classes come from java8.jar.  Rules: an *instance* method called on a Java 8 interface must be declared on a stub *interface* (invokeinterface),
static interface methods cannot be stubbed at all (Java 7), so A51 uses StreamSupport/Spliterators (classes) instead.  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
L = T + "/libcore/luni/src/main/java/java/util/"
HDR = '''/*
 * jbr [J1g]: COMPILE-ONLY stub (see scripts/art/fw/a53_j1_compile_stubs.py). Deleted from core.jar before dexing (libcore/jbr-java8/overlap.list);
 * the real type comes from java8.jar.
 * @hide
 */
'''
def w(rel, pkg, body):
    p = L + rel
    if os.path.exists(p) and "J1g" in open(p).read(): return
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, "w").write(HDR + "package %s;\n\n%s\n" % (pkg, body)); print("stub", rel)

F = "function/"
for n, sig in (("IntBinaryOperator", "int applyAsInt(int left, int right);"), ("LongUnaryOperator", "long applyAsLong(long operand);"),
               ("LongBinaryOperator", "long applyAsLong(long left, long right);"), ("IntPredicate", "boolean test(int value);"),
               ("IntConsumer", "void accept(int value);"), ("LongConsumer", "void accept(long value);"), ("DoubleConsumer", "void accept(double value);")):
    w(F + n + ".java", "java.util.function", "public interface %s {\n    /** @hide */\n    %s\n}" % (n, sig))
w(F + "UnaryOperator.java", "java.util.function", "public interface UnaryOperator<T> {\n    /** @hide */\n    T apply(T t);\n}")
w(F + "BinaryOperator.java", "java.util.function", "public interface BinaryOperator<T> {\n    /** @hide */\n    T apply(T a, T b);\n}")

# members on the existing J1f stubs (replace the file: they were empty / tiny)
def rewrite(rel, pkg, body):
    p = L + rel
    s = open(p).read() if os.path.exists(p) else ""
    if "J1g" in s: return
    open(p, "w").write(HDR + "package %s;\n\n%s\n" % (pkg, body)); print("rewrote", rel)
rewrite("stream/IntStream.java", "java.util.stream", "public interface IntStream {\n    /** @hide */ IntStream limit(long maxSize);\n    /** @hide */ IntStream filter(java.util.function.IntPredicate p);\n}")
rewrite("stream/LongStream.java", "java.util.stream", "public interface LongStream {\n    /** @hide */ LongStream limit(long maxSize);\n}")
rewrite("stream/DoubleStream.java", "java.util.stream", "public interface DoubleStream {\n    /** @hide */ DoubleStream limit(long maxSize);\n}")
w("stream/StreamSupport.java", "java.util.stream", '''public final class StreamSupport {
    private StreamSupport() { }
    /** @hide */ public static <T> Stream<T> stream(java.util.Spliterator<T> spliterator, boolean parallel) { throw new UnsupportedOperationException(); }
    /** @hide */ public static IntStream intStream(java.util.Spliterator.OfInt spliterator, boolean parallel) { throw new UnsupportedOperationException(); }
    /** @hide */ public static LongStream longStream(java.util.Spliterator.OfLong spliterator, boolean parallel) { throw new UnsupportedOperationException(); }
    /** @hide */ public static DoubleStream doubleStream(java.util.Spliterator.OfDouble spliterator, boolean parallel) { throw new UnsupportedOperationException(); }
}''')
w("Spliterators.java", "java.util", '''public final class Spliterators {
    private Spliterators() { }
    /** @hide */ public static <T> Spliterator<T> spliterator(Object[] array, int additionalCharacteristics) { throw new UnsupportedOperationException(); }
    /** @hide */ public static <T> Spliterator<T> spliterator(Object[] array, int fromIndex, int toIndex, int additionalCharacteristics) { throw new UnsupportedOperationException(); }
    /** @hide */ public static <T> Spliterator<T> spliterator(Collection<? extends T> c, int characteristics) { throw new UnsupportedOperationException(); }
    /** @hide */ public static <T> Spliterator<T> spliteratorUnknownSize(Iterator<? extends T> iterator, int characteristics) { throw new UnsupportedOperationException(); }
    /** @hide */ public abstract static class AbstractIntSpliterator implements Spliterator.OfInt {
        protected AbstractIntSpliterator(long est, int additionalCharacteristics) { }
        public abstract boolean tryAdvance(java.util.function.IntConsumer action);
    }
    /** @hide */ public abstract static class AbstractLongSpliterator implements Spliterator.OfLong {
        protected AbstractLongSpliterator(long est, int additionalCharacteristics) { }
        public abstract boolean tryAdvance(java.util.function.LongConsumer action);
    }
    /** @hide */ public abstract static class AbstractDoubleSpliterator implements Spliterator.OfDouble {
        protected AbstractDoubleSpliterator(long est, int additionalCharacteristics) { }
        public abstract boolean tryAdvance(java.util.function.DoubleConsumer action);
    }
}''')

# Spliterator stub: constants + primitive sub-interfaces
p = L + "Spliterator.java"; s = open(p).read()
if "J1g" not in s:
    print("Spliterator stub BEFORE:\n" + s[-700:])
if "J1g" not in s:
    s = s.replace("public interface Spliterator<T> {", "public interface Spliterator<T> {   // J1g: constants are inlined by javac, the real values are the same\n    /** @hide */ int ORDERED = 0x10, DISTINCT = 0x1, SORTED = 0x4, SIZED = 0x40, NONNULL = 0x100, IMMUTABLE = 0x400, CONCURRENT = 0x1000, SUBSIZED = 0x4000;", 1)
    open(p, "w").write(s); print("Spliterator constants")
ol = T + "/libcore/jbr-java8/overlap.list"
have = set(open(ol).read().split())
add = ["java/util/function/%s.class" % n for n in ("IntBinaryOperator", "LongUnaryOperator", "LongBinaryOperator", "IntPredicate", "IntConsumer", "LongConsumer", "DoubleConsumer", "UnaryOperator", "BinaryOperator")]
add += ["java/util/stream/StreamSupport.class", "java/util/Spliterators.class", "java/util/Spliterators$*"]
new = [a for a in add if a not in have]
if new:
    with open(ol, "a") as f:
        f.write("\n".join(new) + "\n")
    print("overlap.list +", new)
