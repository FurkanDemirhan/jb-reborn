/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.util;

/**
 * jbr [J1f]: COMPILE-ONLY stub so that javac 7 can compile java.util.Arrays.stream/spliterator. Deleted from core.jar before
 * dexing (libcore/jbr-java8/overlap.list); the real type comes from java8.jar.
 * @hide
 */
public final class JbrArrays {
    private JbrArrays() { }
    /** @hide */ public static <T> Spliterator<T> spliterator(T[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static Spliterator.OfInt spliterator(int[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static Spliterator.OfLong spliterator(long[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static Spliterator.OfDouble spliterator(double[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static <T> java.util.stream.Stream<T> stream(T[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static java.util.stream.IntStream stream(int[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static java.util.stream.LongStream stream(long[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
    /** @hide */ public static java.util.stream.DoubleStream stream(double[] a, int from, int to) { throw new AssertionError("compile-only stub"); }
}
