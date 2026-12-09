package com.jbr.selftest.tests;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.SortedSet;
import java.util.Spliterator;
import java.util.TreeSet;
import java.util.function.IntFunction;
import java.util.function.IntToDoubleFunction;
import java.util.function.IntToLongFunction;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

/**
 * Self-tests for the Java 8 streams helpers made real in A51 and for the
 * general java.util.stream / Optional / Collectors behaviour of the merged
 * J1 Java 8 library.
 */
public class StreamsUtilTests {

    private interface Thrower {
        void run() throws Throwable;
    }

    private static void assertThrowsType(String msg, Class<? extends Throwable> expected, Thrower body) {
        boolean thrown = false;
        try {
            body.run();
        } catch (Throwable t) {
            thrown = true;
            if (!expected.isInstance(t)) {
                fail(msg + ": expected " + expected.getName() + " but got " + t.getClass().getName());
            }
        }
        if (!thrown) {
            fail(msg + ": expected " + expected.getName() + " but nothing was thrown");
        }
    }

    private static void assertIntArray(String msg, int[] expected, int[] actual) {
        if (!Arrays.equals(expected, actual)) {
            fail(msg + ": expected " + Arrays.toString(expected) + " but was " + Arrays.toString(actual));
        }
    }

    private static void assertLongArray(String msg, long[] expected, long[] actual) {
        if (!Arrays.equals(expected, actual)) {
            fail(msg + ": expected " + Arrays.toString(expected) + " but was " + Arrays.toString(actual));
        }
    }

    private static void assertDoubleArray(String msg, double[] expected, double[] actual) {
        if (!Arrays.equals(expected, actual)) {
            fail(msg + ": expected " + Arrays.toString(expected) + " but was " + Arrays.toString(actual));
        }
    }

    private static File createZip(String[] names) throws IOException {
        File file = new File("/data/local/tmp/jbrtest-zip-" + System.nanoTime() + ".zip");
        ZipOutputStream out = new ZipOutputStream(new FileOutputStream(file));
        try {
            for (int i = 0; i < names.length; i++) {
                out.putNextEntry(new ZipEntry(names[i]));
                out.write(("content-" + names[i]).getBytes("UTF-8"));
                out.closeEntry();
            }
        } finally {
            out.close();
        }
        return file;
    }

    // ---------------------------------------------------------------- Random

    public void testRandomIntsSizeAndCount() {
        int[] values = new Random(1).ints(5).toArray();
        assertEquals("Random.ints(5) length", 5L, (long) values.length);
        long count = new Random(2).ints(0).count();
        assertEquals("Random.ints(0) count", 0L, count);
    }

    public void testRandomIntsInfiniteLimit() {
        long count = new Random(3).ints().limit(20).count();
        assertEquals("Random.ints().limit(20) count", 20L, count);
    }

    public void testRandomIntsNegativeSizeThrows() {
        assertThrowsType("Random.ints(-1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(4).ints(-1);
            }
        });
    }

    public void testRandomIntsOriginBoundExclusive() {
        int[] values = new Random(5).ints(500, -3, 7).toArray();
        for (int i = 0; i < values.length; i++) {
            assertTrue("Random.ints origin/bound value " + values[i], values[i] >= -3 && values[i] < 7);
        }
    }

    public void testRandomIntsSingletonRange() {
        int[] values = new Random(6).ints(20, 4, 5).toArray();
        for (int i = 0; i < values.length; i++) {
            assertEquals("Random.ints(4,5)", 4L, (long) values[i]);
        }
    }

    public void testRandomIntsBadOriginBoundThrows() {
        assertThrowsType("Random.ints(5,5)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(7).ints(10, 5, 5);
            }
        });
        assertThrowsType("Random.ints(6,5)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(7).ints(10, 6, 5);
            }
        });
    }

    public void testRandomIntsSizeAndBoundsTogether() {
        int[] values = new Random(8).ints(7, 10, 20).toArray();
        assertEquals("Random.ints(size, origin, bound) length", 7L, (long) values.length);
        for (int i = 0; i < values.length; i++) {
            assertTrue("Random.ints(size, origin, bound) value", values[i] >= 10 && values[i] < 20);
        }
    }

    public void testRandomIntsDeterministicWithSeed() {
        int[] first = new Random(1234).ints(30).toArray();
        int[] second = new Random(1234).ints(30).toArray();
        assertIntArray("Random.ints same seed", first, second);
        int[] firstBounded = new Random(99).ints(30, -5, 5).toArray();
        int[] secondBounded = new Random(99).ints(30, -5, 5).toArray();
        assertIntArray("Random.ints bounded same seed", firstBounded, secondBounded);
    }

    public void testRandomLongsSizeAndCount() {
        long[] values = new Random(10).longs(4).toArray();
        assertEquals("Random.longs(4) length", 4L, (long) values.length);
        assertEquals("Random.longs(0) count", 0L, new Random(10).longs(0).count());
    }

    public void testRandomLongsNegativeSizeThrows() {
        assertThrowsType("Random.longs(-1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(11).longs(-1);
            }
        });
    }

    public void testRandomLongsOriginBoundExclusive() {
        long[] values = new Random(12).longs(400, -100L, 100L).toArray();
        for (int i = 0; i < values.length; i++) {
            assertTrue("Random.longs origin/bound value " + values[i], values[i] >= -100L && values[i] < 100L);
        }
    }

    public void testRandomLongsBadOriginBoundThrows() {
        assertThrowsType("Random.longs(1,1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(13).longs(10, 1L, 1L);
            }
        });
        assertThrowsType("Random.longs(2,1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(13).longs(10, 2L, 1L);
            }
        });
    }

    public void testRandomLongsDeterministicWithSeed() {
        long[] first = new Random(77).longs(25).toArray();
        long[] second = new Random(77).longs(25).toArray();
        assertLongArray("Random.longs same seed", first, second);
        long[] firstBounded = new Random(78).longs(25, 0L, 1000L).toArray();
        long[] secondBounded = new Random(78).longs(25, 0L, 1000L).toArray();
        assertLongArray("Random.longs bounded same seed", firstBounded, secondBounded);
    }

    public void testRandomDoublesSizeAndCount() {
        double[] values = new Random(14).doubles(6).toArray();
        assertEquals("Random.doubles(6) length", 6L, (long) values.length);
        assertEquals("Random.doubles(0) count", 0L, new Random(14).doubles(0).count());
    }

    public void testRandomDoublesNegativeSizeThrows() {
        assertThrowsType("Random.doubles(-1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(15).doubles(-1);
            }
        });
    }

    public void testRandomDoublesOriginBoundHalfOpen() {
        double[] values = new Random(16).doubles(500, 0.0, 1.0).toArray();
        for (int i = 0; i < values.length; i++) {
            assertTrue("Random.doubles [0,1) value " + values[i], values[i] >= 0.0 && values[i] < 1.0);
        }
        double[] negative = new Random(17).doubles(200, -2.5, -1.5).toArray();
        for (int i = 0; i < negative.length; i++) {
            assertTrue("Random.doubles [-2.5,-1.5) value " + negative[i],
                    negative[i] >= -2.5 && negative[i] < -1.5);
        }
    }

    public void testRandomDoublesBadOriginBoundThrows() {
        assertThrowsType("Random.doubles(1,1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(18).doubles(10, 1.0, 1.0);
            }
        });
        assertThrowsType("Random.doubles(2,1)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new Random(18).doubles(10, 2.0, 1.0);
            }
        });
    }

    public void testRandomDoublesDeterministicWithSeed() {
        double[] first = new Random(4321).doubles(20).toArray();
        double[] second = new Random(4321).doubles(20).toArray();
        assertDoubleArray("Random.doubles same seed", first, second);
        double[] firstBounded = new Random(4322).doubles(20, -1.0, 1.0).toArray();
        double[] secondBounded = new Random(4322).doubles(20, -1.0, 1.0).toArray();
        assertDoubleArray("Random.doubles bounded same seed", firstBounded, secondBounded);
    }

    // ---------------------------------------------------------------- Arrays

    public void testArraysSpliteratorTraversesAll() {
        String[] array = {"a", "b", "c"};
        Spliterator<String> spliterator = Arrays.spliterator(array);
        List<String> seen = new ArrayList<String>();
        spliterator.forEachRemaining(seen::add);
        assertEquals("Arrays.spliterator elements", "[a, b, c]", seen.toString());
    }

    public void testArraysSpliteratorRange() {
        String[] array = {"a", "b", "c", "d"};
        Spliterator<String> spliterator = Arrays.spliterator(array, 1, 3);
        List<String> seen = new ArrayList<String>();
        spliterator.forEachRemaining(seen::add);
        assertEquals("Arrays.spliterator range elements", "[b, c]", seen.toString());
    }

    public void testArraysSpliteratorEmptyRange() {
        Spliterator<String> spliterator = Arrays.spliterator(new String[]{"a", "b"}, 1, 1);
        assertEquals("Arrays.spliterator empty estimate", 0L, spliterator.estimateSize());
        assertFalse("Arrays.spliterator empty tryAdvance", spliterator.tryAdvance(s -> fail("empty should not advance")));
    }

    public void testArraysSpliteratorCharacteristics() {
        Spliterator<String> spliterator = Arrays.spliterator(new String[]{"a"});
        assertTrue("Arrays.spliterator ORDERED", spliterator.hasCharacteristics(Spliterator.ORDERED));
    }

    public void testArraysSpliteratorEstimateSize() {
        Spliterator<Integer> spliterator = Arrays.spliterator(new Integer[]{1, 2, 3, 4});
        assertEquals("Arrays.spliterator estimate", 4L, spliterator.estimateSize());
    }

    public void testArraysSpliteratorInvalidRangeThrows() {
        assertThrowsType("Arrays.spliterator start>end", ArrayIndexOutOfBoundsException.class, new Thrower() {
            public void run() {
                Arrays.spliterator(new String[]{"a"}, 1, 0);
            }
        });
        assertThrowsType("Arrays.spliterator end>length", ArrayIndexOutOfBoundsException.class, new Thrower() {
            public void run() {
                Arrays.spliterator(new String[]{"a"}, 0, 2);
            }
        });
        assertThrowsType("Arrays.spliterator start<0", ArrayIndexOutOfBoundsException.class, new Thrower() {
            public void run() {
                Arrays.spliterator(new String[]{"a"}, -1, 1);
            }
        });
    }

    public void testArraysSetAllInt() {
        int[] array = new int[4];
        Arrays.setAll(array, new IntUnaryOperator() {
            public int applyAsInt(int index) {
                return index * index;
            }
        });
        assertIntArray("Arrays.setAll(int[])", new int[]{0, 1, 4, 9}, array);
    }

    public void testArraysSetAllLong() {
        long[] array = new long[3];
        Arrays.setAll(array, new IntToLongFunction() {
            public long applyAsLong(int index) {
                return (index + 1) * 10L;
            }
        });
        assertLongArray("Arrays.setAll(long[])", new long[]{10L, 20L, 30L}, array);
    }

    public void testArraysSetAllDouble() {
        double[] array = new double[3];
        Arrays.setAll(array, new IntToDoubleFunction() {
            public double applyAsDouble(int index) {
                return index / 2.0;
            }
        });
        assertDoubleArray("Arrays.setAll(double[])", new double[]{0.0, 0.5, 1.0}, array);
    }

    public void testArraysSetAllObject() {
        String[] array = new String[3];
        Arrays.setAll(array, new IntFunction<String>() {
            public String apply(int index) {
                return "v" + index;
            }
        });
        assertEquals("Arrays.setAll(T[])", "[v0, v1, v2]", Arrays.toString(array));
    }

    public void testArraysSetAllNullGeneratorThrows() {
        assertThrowsType("Arrays.setAll(int[], null)", NullPointerException.class, new Thrower() {
            public void run() {
                Arrays.setAll(new int[1], (IntUnaryOperator) null);
            }
        });
        assertThrowsType("Arrays.setAll(T[], null)", NullPointerException.class, new Thrower() {
            public void run() {
                Arrays.setAll(new String[1], (IntFunction<String>) null);
            }
        });
    }

    public void testArraysParallelSetAllMatchesSetAll() {
        int[] serial = new int[5];
        int[] parallel = new int[5];
        IntUnaryOperator op = new IntUnaryOperator() {
            public int applyAsInt(int index) {
                return index + 2;
            }
        };
        Arrays.setAll(serial, op);
        Arrays.parallelSetAll(parallel, op);
        assertIntArray("Arrays.parallelSetAll(int[])", serial, parallel);

        String[] serialObjects = new String[3];
        String[] parallelObjects = new String[3];
        IntFunction<String> generator = new IntFunction<String>() {
            public String apply(int index) {
                return "s" + index;
            }
        };
        Arrays.setAll(serialObjects, generator);
        Arrays.parallelSetAll(parallelObjects, generator);
        assertEquals("Arrays.parallelSetAll(T[])", Arrays.toString(serialObjects), Arrays.toString(parallelObjects));
    }

    public void testArraysStreamInt() {
        int sum = Arrays.stream(new int[]{1, 2, 3, 4}).sum();
        assertEquals("Arrays.stream(int[]).sum", 10L, (long) sum);
    }

    public void testArraysStreamIntRange() {
        int[] values = Arrays.stream(new int[]{10, 20, 30, 40}, 1, 3).toArray();
        assertIntArray("Arrays.stream(int[], start, end)", new int[]{20, 30}, values);
    }

    public void testArraysStreamLong() {
        long sum = Arrays.stream(new long[]{1L, 2L, 3L}).sum();
        assertEquals("Arrays.stream(long[]).sum", 6L, sum);
    }

    public void testArraysStreamDouble() {
        double sum = Arrays.stream(new double[]{1.5, 2.5}).sum();
        assertEquals("Arrays.stream(double[]).sum", 4.0, sum, 1e-9);
    }

    public void testArraysStreamObject() {
        String joined = Arrays.stream(new String[]{"a", "b", "c"}).collect(Collectors.joining("-"));
        assertEquals("Arrays.stream(T[])", "a-b-c", joined);
    }

    public void testArraysStreamEmpty() {
        assertEquals("Arrays.stream empty int count", 0L, Arrays.stream(new int[0]).count());
        assertEquals("Arrays.stream empty object count", 0L, Arrays.stream(new String[0]).count());
    }

    public void testArraysStreamInvalidRangeThrows() {
        assertThrowsType("Arrays.stream start>end", ArrayIndexOutOfBoundsException.class, new Thrower() {
            public void run() {
                Arrays.stream(new int[]{1, 2}, 2, 1);
            }
        });
        assertThrowsType("Arrays.stream end>length", ArrayIndexOutOfBoundsException.class, new Thrower() {
            public void run() {
                Arrays.stream(new int[]{1, 2}, 0, 3);
            }
        });
    }

    // ---------------------------------------------------------------- BitSet

    public void testBitSetStreamIndices() {
        BitSet bitSet = new BitSet();
        bitSet.set(1);
        bitSet.set(5);
        bitSet.set(70);
        int[] values = bitSet.stream().toArray();
        assertIntArray("BitSet.stream indices", new int[]{1, 5, 70}, values);
    }

    public void testBitSetStreamEmpty() {
        assertEquals("BitSet.stream empty count", 0L, new BitSet().stream().count());
    }

    public void testBitSetStreamAfterClear() {
        BitSet bitSet = new BitSet();
        bitSet.set(2);
        bitSet.set(9);
        bitSet.clear();
        assertEquals("BitSet.stream after clear", 0L, bitSet.stream().count());
    }

    public void testBitSetStreamDistinctSorted() {
        BitSet bitSet = new BitSet();
        bitSet.set(9);
        bitSet.set(2);
        bitSet.set(4);
        int[] values = bitSet.stream().toArray();
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        assertIntArray("BitSet.stream sorted", sorted, values);
        for (int i = 1; i < values.length; i++) {
            assertTrue("BitSet.stream distinct", values[i - 1] != values[i]);
        }
    }

    public void testBitSetStreamSum() {
        BitSet bitSet = new BitSet();
        bitSet.set(1);
        bitSet.set(2);
        bitSet.set(3);
        assertEquals("BitSet.stream sum", 6L, (long) bitSet.stream().sum());
    }

    // ---------------------------------------------------------------- Pattern

    public void testPatternSplitAsStreamBasic() {
        Object[] parts = Pattern.compile(",").splitAsStream("a,b,c").toArray();
        assertEquals("Pattern.splitAsStream basic", "[a, b, c]", Arrays.toString(parts));
    }

    public void testPatternSplitAsStreamEmptyFields() {
        Object[] parts = Pattern.compile(",").splitAsStream("a,,b").toArray();
        assertEquals("Pattern.splitAsStream empty fields", "[a, , b]", Arrays.toString(parts));
    }

    public void testPatternSplitAsStreamNoMatch() {
        Object[] parts = Pattern.compile(",").splitAsStream("abc").toArray();
        assertEquals("Pattern.splitAsStream no match", "[abc]", Arrays.toString(parts));
    }

    public void testPatternSplitAsStreamWhitespace() {
        Object[] parts = Pattern.compile("\\s+").splitAsStream("a  b\tc").toArray();
        assertEquals("Pattern.splitAsStream whitespace", "[a, b, c]", Arrays.toString(parts));
    }

    public void testPatternSplitAsStreamLeadingSeparator() {
        Object[] parts = Pattern.compile(",").splitAsStream(",a").toArray();
        assertEquals("Pattern.splitAsStream leading separator", "[, a]", Arrays.toString(parts));
    }

    public void testPatternSplitAsStreamCount() {
        long count = Pattern.compile(":").splitAsStream("1:2:3:4").count();
        assertEquals("Pattern.splitAsStream count", 4L, count);
    }

    // ------------------------------------------------------------ BufferedReader

    public void testBufferedReaderLinesBasic() {
        BufferedReader reader = new BufferedReader(new StringReader("a\nb\nc"));
        List<String> lines = reader.lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines basic", "[a, b, c]", lines.toString());
    }

    public void testBufferedReaderLinesCrLf() {
        BufferedReader reader = new BufferedReader(new StringReader("a\r\nb\r\nc"));
        List<String> lines = reader.lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines CRLF", "[a, b, c]", lines.toString());
    }

    public void testBufferedReaderLinesEmptyLines() {
        BufferedReader reader = new BufferedReader(new StringReader("a\n\nb\n"));
        List<String> lines = reader.lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines empty lines", "[a, , b]", lines.toString());
    }

    public void testBufferedReaderLinesTrailingNewlineGivesNoEmptyLine() {
        BufferedReader reader = new BufferedReader(new StringReader("a\n"));
        List<String> lines = reader.lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines trailing newline", "[a]", lines.toString());
    }

    public void testBufferedReaderLinesEmptyInput() {
        BufferedReader reader = new BufferedReader(new StringReader(""));
        assertEquals("BufferedReader.lines empty input", 0L, reader.lines().count());
    }

    public void testBufferedReaderLinesNoTrailingNewline() {
        BufferedReader reader = new BufferedReader(new StringReader("a\nb"));
        List<String> lines = reader.lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines no trailing newline", "[a, b]", lines.toString());
    }

    // ---------------------------------------------------------------- ZipFile

    public void testZipFileStreamEntryNames() throws Exception {
        File file = createZip(new String[]{"a.txt", "b.txt", "dir/c.txt"});
        try {
            ZipFile zipFile = new ZipFile(file);
            try {
                Set<String> names = zipFile.stream().map(ZipEntry::getName).collect(Collectors.toSet());
                assertEquals("ZipFile.stream entry count", 3L, (long) names.size());
                assertTrue("ZipFile.stream contains a.txt", names.contains("a.txt"));
                assertTrue("ZipFile.stream contains b.txt", names.contains("b.txt"));
                assertTrue("ZipFile.stream contains dir/c.txt", names.contains("dir/c.txt"));
            } finally {
                zipFile.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamMatchesSize() throws Exception {
        File file = createZip(new String[]{"one", "two"});
        try {
            ZipFile zipFile = new ZipFile(file);
            try {
                assertEquals("ZipFile.stream count equals size", (long) zipFile.size(), zipFile.stream().count());
            } finally {
                zipFile.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamAfterCloseThrows() throws Exception {
        File file = createZip(new String[]{"x"});
        try {
            final ZipFile zipFile = new ZipFile(file);
            zipFile.close();
            assertThrowsType("ZipFile.stream after close", IllegalStateException.class, new Thrower() {
                public void run() {
                    zipFile.stream();
                }
            });
        } finally {
            file.delete();
        }
    }

    // ----------------------------------------------------------- PriorityQueue

    public void testPriorityQueueSpliteratorCharacteristics() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(3, 1, 2));
        Spliterator<Integer> spliterator = queue.spliterator();
        assertTrue("PriorityQueue.spliterator SIZED", spliterator.hasCharacteristics(Spliterator.SIZED));
        assertTrue("PriorityQueue.spliterator SUBSIZED", spliterator.hasCharacteristics(Spliterator.SUBSIZED));
        assertTrue("PriorityQueue.spliterator NONNULL", spliterator.hasCharacteristics(Spliterator.NONNULL));
    }

    public void testPriorityQueueSpliteratorElements() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(5, 1, 3));
        Spliterator<Integer> spliterator = queue.spliterator();
        Set<Integer> seen = new HashSet<Integer>();
        spliterator.forEachRemaining(seen::add);
        assertEquals("PriorityQueue.spliterator elements", new HashSet<Integer>(Arrays.asList(1, 3, 5)), seen);
    }

    public void testPriorityQueueSpliteratorEstimateSize() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(5, 1, 3));
        assertEquals("PriorityQueue.spliterator estimate", 3L, queue.spliterator().estimateSize());
    }

    public void testPriorityQueueSpliteratorEmpty() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>();
        Spliterator<Integer> spliterator = queue.spliterator();
        assertEquals("PriorityQueue.spliterator empty estimate", 0L, spliterator.estimateSize());
        assertFalse("PriorityQueue.spliterator empty tryAdvance", spliterator.tryAdvance(v -> fail("empty should not advance")));
    }

    public void testPriorityQueueSpliteratorAfterPoll() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(5, 1, 3));
        queue.poll();
        Spliterator<Integer> spliterator = queue.spliterator();
        assertEquals("PriorityQueue.spliterator after poll estimate", 2L, spliterator.estimateSize());
        Set<Integer> seen = new HashSet<Integer>();
        spliterator.forEachRemaining(seen::add);
        assertEquals("PriorityQueue.spliterator after poll elements", 2L, (long) seen.size());
    }

    public void testPriorityQueueSpliteratorTryAdvance() {
        PriorityQueue<String> queue = new PriorityQueue<String>(Arrays.asList("b", "a"));
        Spliterator<String> spliterator = queue.spliterator();
        final List<String> one = new ArrayList<String>();
        assertTrue("PriorityQueue.spliterator tryAdvance", spliterator.tryAdvance(one::add));
        assertEquals("PriorityQueue.spliterator tryAdvance count", 1L, (long) one.size());
        assertEquals("PriorityQueue.spliterator tryAdvance remaining", 1L, spliterator.estimateSize());
    }

    // ------------------------------------------------------ general streams

    public void testStreamOfMapFilterCollect() {
        List<Integer> lengths = Stream.of("a", "bb", "ccc")
                .filter(s -> s.length() > 1)
                .map(String::length)
                .collect(Collectors.toList());
        assertEquals("Stream map/filter/collect", "[2, 3]", lengths.toString());
    }

    public void testIntStreamRangeSum() {
        assertEquals("IntStream.range sum", 10L, (long) IntStream.range(1, 5).sum());
    }

    public void testIntStreamRangeClosedCount() {
        assertEquals("IntStream.rangeClosed count", 5L, IntStream.rangeClosed(1, 5).count());
    }

    public void testIntStreamAverage() {
        OptionalDouble average = IntStream.of(1, 2, 3).average();
        assertTrue("IntStream.average present", average.isPresent());
        assertEquals("IntStream.average value", 2.0, average.getAsDouble(), 1e-9);
    }

    public void testIntStreamMinMax() {
        OptionalInt min = IntStream.of(5, 1, 3).min();
        OptionalInt max = IntStream.of(5, 1, 3).max();
        assertEquals("IntStream.min", 1L, (long) min.getAsInt());
        assertEquals("IntStream.max", 5L, (long) max.getAsInt());
    }

    public void testIntStreamSummaryStatistics() {
        IntSummaryStatistics stats = IntStream.of(1, 2, 3, 4).summaryStatistics();
        assertEquals("IntSummaryStatistics count", 4L, stats.getCount());
        assertEquals("IntSummaryStatistics sum", 10L, stats.getSum());
        assertEquals("IntSummaryStatistics min", 1L, (long) stats.getMin());
        assertEquals("IntSummaryStatistics max", 4L, (long) stats.getMax());
    }

    public void testStreamSortedDistinct() {
        List<Integer> values = Stream.of(3, 1, 2, 1).sorted().distinct().collect(Collectors.toList());
        assertEquals("Stream sorted/distinct", "[1, 2, 3]", values.toString());
    }

    public void testStreamFlatMap() {
        List<String> values = Stream.of("a,b", "c")
                .flatMap(s -> Arrays.stream(s.split(",")))
                .collect(Collectors.toList());
        assertEquals("Stream flatMap", "[a, b, c]", values.toString());
    }

    public void testStreamReduce() {
        int sum = Stream.of(1, 2, 3, 4).reduce(0, (x, y) -> x + y);
        assertEquals("Stream.reduce identity", 10L, (long) sum);
        Optional<Integer> product = Stream.of(2, 3, 4).reduce((x, y) -> x * y);
        assertEquals("Stream.reduce optional", 24L, (long) product.get());
    }

    public void testStreamAnyAllNoneMatch() {
        assertTrue("anyMatch", Stream.of(1, 2, 3).anyMatch(i -> i == 2));
        assertTrue("allMatch", Stream.of(2, 4, 6).allMatch(i -> i % 2 == 0));
        assertTrue("noneMatch", Stream.of(1, 3, 5).noneMatch(i -> i % 2 == 0));
    }

    public void testStreamFindFirst() {
        Optional<String> first = Stream.of("a", "b").filter(s -> s.length() == 1).findFirst();
        assertTrue("findFirst present", first.isPresent());
        assertEquals("findFirst value", "a", first.get());
    }

    public void testStreamLimitSkip() {
        int[] values = IntStream.range(0, 10).skip(2).limit(3).toArray();
        assertIntArray("Stream skip/limit", new int[]{2, 3, 4}, values);
    }

    public void testStreamCollectorsJoining() {
        String joined = Stream.of("a", "b", "c").collect(Collectors.joining(", "));
        assertEquals("Collectors.joining", "a, b, c", joined);
    }

    public void testStreamCollectorsJoiningPrefixSuffix() {
        String joined = Stream.of("a", "b").collect(Collectors.joining("-", "[", "]"));
        assertEquals("Collectors.joining prefix/suffix", "[a-b]", joined);
    }

    public void testStreamCollectorsCounting() {
        assertEquals("Collectors.counting", (Object) Long.valueOf(3L), Stream.of("a", "b", "c").collect(Collectors.counting()));
    }

    public void testStreamCollectorsSummingInt() {
        int sum = Stream.of("a", "bb", "ccc").collect(Collectors.summingInt(String::length));
        assertEquals("Collectors.summingInt", 6L, (long) sum);
    }

    public void testStreamCollectorsAveragingInt() {
        double average = Stream.of("a", "bb", "ccc").collect(Collectors.averagingInt(String::length));
        assertEquals("Collectors.averagingInt", 2.0, average, 1e-9);
    }

    public void testStreamCollectorsGroupingBy() {
        Map<Integer, List<String>> groups = Stream.of("a", "bb", "cc", "d")
                .collect(Collectors.groupingBy(String::length));
        assertEquals("Collectors.groupingBy keys", new HashSet<Integer>(Arrays.asList(1, 2)), groups.keySet());
        assertEquals("Collectors.groupingBy size 1", "[a, d]", groups.get(1).toString());
        assertEquals("Collectors.groupingBy size 2", "[bb, cc]", groups.get(2).toString());
    }

    public void testStreamCollectorsPartitioningBy() {
        Map<Boolean, List<Integer>> parts = Stream.of(1, 2, 3, 4)
                .collect(Collectors.partitioningBy(i -> i % 2 == 0));
        assertEquals("Collectors.partitioningBy true", "[2, 4]", parts.get(Boolean.TRUE).toString());
        assertEquals("Collectors.partitioningBy false", "[1, 3]", parts.get(Boolean.FALSE).toString());
    }

    public void testStreamCollectorsToMap() {
        Map<String, Integer> map = Stream.of("a", "bb")
                .collect(Collectors.toMap(s -> s, String::length));
        assertEquals("Collectors.toMap size", 2L, (long) map.size());
        assertEquals("Collectors.toMap a", 1L, (long) map.get("a"));
        assertEquals("Collectors.toMap bb", 2L, (long) map.get("bb"));
    }

    public void testStreamCollectorsToSet() {
        Set<Integer> set = Stream.of(1, 2, 1, 3).collect(Collectors.toSet());
        assertEquals("Collectors.toSet", new HashSet<Integer>(Arrays.asList(1, 2, 3)), set);
    }

    public void testStreamCollectorsMapping() {
        List<Integer> lengths = Stream.of("a", "bb", "ccc")
                .collect(Collectors.mapping(String::length, Collectors.toList()));
        assertEquals("Collectors.mapping", "[1, 2, 3]", lengths.toString());
    }

    public void testStreamCollectorsReducing() {
        int sum = Stream.of(1, 2, 3).collect(Collectors.reducing(0, (x, y) -> x + y));
        assertEquals("Collectors.reducing", 6L, (long) sum);
    }

    public void testOptionalOfMapFilter() {
        Optional<String> value = Optional.of("hello").map(String::toUpperCase).filter(s -> s.startsWith("H"));
        assertTrue("Optional map/filter present", value.isPresent());
        assertEquals("Optional map/filter value", "HELLO", value.get());
    }

    public void testOptionalEmptyOrElse() {
        Optional<String> empty = Optional.empty();
        assertFalse("Optional.empty isPresent", empty.isPresent());
        assertEquals("Optional.orElse", "fallback", empty.orElse("fallback"));
        assertEquals("Optional.orElse other", "x", Optional.of("x").orElse("fallback"));
    }

    public void testOptionalIfPresent() {
        final String[] holder = new String[1];
        Optional.of("seen").ifPresent(v -> holder[0] = v);
        assertEquals("Optional.ifPresent", "seen", holder[0]);
        final boolean[] called = new boolean[1];
        Optional.empty().ifPresent(v -> called[0] = true);
        assertFalse("Optional.empty ifPresent", called[0]);
    }

    public void testOptionalGetThrowsNoSuchElement() {
        assertThrowsType("Optional.empty get", java.util.NoSuchElementException.class, new Thrower() {
            public void run() {
                Optional.empty().get();
            }
        });
    }

    public void testIntStreamBoxed() {
        List<Integer> values = IntStream.range(1, 4).boxed().collect(Collectors.toList());
        assertEquals("IntStream.boxed", "[1, 2, 3]", values.toString());
    }

    public void testIntStreamMapToObj() {
        List<String> values = IntStream.range(1, 4).mapToObj(i -> "n" + i).collect(Collectors.toList());
        assertEquals("IntStream.mapToObj", "[n1, n2, n3]", values.toString());
    }

    public void testDoubleStreamSum() {
        assertEquals("DoubleStream.sum", 4.0, DoubleStream.of(1.5, 2.5).sum(), 1e-9);
    }

    public void testLongStreamRangeSum() {
        assertEquals("LongStream.range sum", 6L, LongStream.range(1, 4).sum());
    }

    public void testStreamIterateLimit() {
        List<Integer> values = Stream.iterate(1, x -> x * 2).limit(5).collect(Collectors.toList());
        assertEquals("Stream.iterate", "[1, 2, 4, 8, 16]", values.toString());
    }

    public void testStreamGenerateLimit() {
        List<String> values = Stream.generate(() -> "x").limit(3).collect(Collectors.toList());
        assertEquals("Stream.generate", "[x, x, x]", values.toString());
    }

    public void testStreamConcat() {
        List<String> values = Stream.concat(Stream.of("a"), Stream.of("b", "c")).collect(Collectors.toList());
        assertEquals("Stream.concat", "[a, b, c]", values.toString());
    }

    public void testStreamMapToIntSum() {
        int sum = Stream.of(1, 2, 3).mapToInt(Integer::intValue).sum();
        assertEquals("Stream.mapToInt sum", 6L, (long) sum);
    }

    public void testStreamFlatMapToIntCount() {
        long count = Stream.of("a", "bb").flatMapToInt(s -> s.chars()).count();
        assertEquals("Stream.flatMapToInt count", 3L, count);
    }

    public void testStreamComparatorReverseOrder() {
        List<String> values = Stream.of("a", "c", "b")
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());
        assertEquals("Stream sorted reverse", "[c, b, a]", values.toString());
    }

    public void testStreamFindAnyNonEmpty() {
        Optional<Integer> any = Stream.of(1, 2, 3).findAny();
        assertTrue("Stream.findAny present", any.isPresent());
        assertTrue("Stream.findAny value", any.get() >= 1 && any.get() <= 3);
    }

    public void testStreamEmptyAllMatch() {
        assertTrue("Stream.empty allMatch", Stream.empty().allMatch(o -> false));
        assertTrue("Stream.empty noneMatch", Stream.empty().noneMatch(o -> true));
    }

    public void testIntStreamConcat() {
        int[] values = IntStream.concat(IntStream.of(1, 2), IntStream.of(3)).toArray();
        assertIntArray("IntStream.concat", new int[]{1, 2, 3}, values);
    }

    public void testIntStreamDistinctSorted() {
        int[] values = IntStream.of(3, 1, 2, 1, 3).distinct().sorted().toArray();
        assertIntArray("IntStream distinct/sorted", new int[]{1, 2, 3}, values);
    }

    public void testOptionalOfNullable() {
        assertFalse("Optional.ofNullable(null) empty", Optional.ofNullable(null).isPresent());
        assertTrue("Optional.ofNullable(x) present", Optional.ofNullable("x").isPresent());
    }

    public void testOptionalOrElseGet() {
        assertEquals("Optional.orElseGet", "supplied", Optional.empty().orElseGet(() -> "supplied"));
    }

    public void testCollectorsJoiningEmpty() {
        assertEquals("Collectors.joining empty", "", Stream.<CharSequence>empty().collect(Collectors.joining(",")));
    }

    public void testStreamPeekPreservesElements() {
        List<Integer> seen = new ArrayList<Integer>();
        List<Integer> result = Stream.of(1, 2, 3).peek(seen::add).collect(Collectors.toList());
        assertEquals("Stream.peek elements", "[1, 2, 3]", result.toString());
        assertEquals("Stream.peek seen", "[1, 2, 3]", seen.toString());
    }

    public void testPriorityQueueNaturalOrderPoll() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(5, 1, 3));
        assertEquals("PriorityQueue poll 1", 1L, (long) queue.poll());
        assertEquals("PriorityQueue poll 2", 3L, (long) queue.poll());
        assertEquals("PriorityQueue poll 3", 5L, (long) queue.poll());
        assertNull("PriorityQueue poll empty", queue.poll());
    }


    public void testSortedSetStream() {
        SortedSet<Integer> set = new TreeSet<Integer>(Arrays.asList(3, 1, 2));
        List<Integer> values = set.stream().collect(Collectors.toList());
        assertEquals("SortedSet.stream", "[1, 2, 3]", values.toString());
    }

    public void testIteratorToStream() {
        Iterator<String> iterator = Arrays.asList("a", "b").iterator();
        List<String> values = new ArrayList<String>();
        iterator.forEachRemaining(values::add);
        assertEquals("Iterator.forEachRemaining", "[a, b]", values.toString());
    }
}
