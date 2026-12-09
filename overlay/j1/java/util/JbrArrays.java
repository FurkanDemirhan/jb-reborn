/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.util;

import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * jbr [J1f]: the Java 8 members of java.util.Arrays that the Android 10 stream sources call (Stream.of, IntStream.of, sorted(),
 * Nodes/SpinedBuffer spliterators). 4.2's core Arrays is Java 7, so tools/j1/prepare.py rewrites those calls to this class.
 * shortcut: parallelSort sorts sequentially (same result, no fork/join), upgrade if a profile shows big parallel sorts.
 * @hide
 */
public final class JbrArrays {
    private static final int CH = Spliterator.ORDERED | Spliterator.IMMUTABLE;

    private JbrArrays() { }

    public static <T> Spliterator<T> spliterator(T[] array) { return Spliterators.spliterator(array, CH); }
    public static <T> Spliterator<T> spliterator(T[] array, int from, int to) { return Spliterators.spliterator(array, from, to, CH); }
    public static Spliterator.OfInt spliterator(int[] array) { return Spliterators.spliterator(array, CH); }
    public static Spliterator.OfInt spliterator(int[] array, int from, int to) { return Spliterators.spliterator(array, from, to, CH); }
    public static Spliterator.OfLong spliterator(long[] array) { return Spliterators.spliterator(array, CH); }
    public static Spliterator.OfLong spliterator(long[] array, int from, int to) { return Spliterators.spliterator(array, from, to, CH); }
    public static Spliterator.OfDouble spliterator(double[] array) { return Spliterators.spliterator(array, CH); }
    public static Spliterator.OfDouble spliterator(double[] array, int from, int to) { return Spliterators.spliterator(array, from, to, CH); }

    public static <T> Stream<T> stream(T[] array) { return StreamSupport.stream(spliterator(array), false); }
    public static <T> Stream<T> stream(T[] array, int from, int to) { return StreamSupport.stream(spliterator(array, from, to), false); }
    public static IntStream stream(int[] array) { return StreamSupport.intStream(spliterator(array), false); }
    public static IntStream stream(int[] array, int from, int to) { return StreamSupport.intStream(spliterator(array, from, to), false); }
    public static LongStream stream(long[] array) { return StreamSupport.longStream(spliterator(array), false); }
    public static LongStream stream(long[] array, int from, int to) { return StreamSupport.longStream(spliterator(array, from, to), false); }
    public static DoubleStream stream(double[] array) { return StreamSupport.doubleStream(spliterator(array), false); }
    public static DoubleStream stream(double[] array, int from, int to) { return StreamSupport.doubleStream(spliterator(array, from, to), false); }

    public static <T> void parallelSort(T[] a, Comparator<? super T> cmp) { Arrays.sort(a, cmp); }
    public static void parallelSort(int[] a) { Arrays.sort(a); }
    public static void parallelSort(long[] a) { Arrays.sort(a); }
    public static void parallelSort(double[] a) { Arrays.sort(a); }
}
