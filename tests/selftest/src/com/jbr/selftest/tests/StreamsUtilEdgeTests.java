package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Edge cases for java.util streams and the stream helpers made real in A51:
 * Random.ints/longs/doubles, Arrays.spliterator/setAll/parallelSetAll/stream,
 * BitSet.stream, Pattern.splitAsStream, BufferedReader.lines, ZipFile.stream,
 * PriorityQueue.spliterator, plus general java.util.stream/Optional/Collectors
 * behaviour of the merged J1 Java 8 library.
 */
public class StreamsUtilEdgeTests {

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static <T> List<T> collectAll(Spliterator<T> sp) {
        final List<T> out = new ArrayList<T>();
        while (sp.tryAdvance(new Consumer<T>() {
            public void accept(T t) {
                out.add(t);
            }
        })) {
            // keep draining
        }
        return out;
    }

    private File makeZip(String[] names, String[] contents) throws IOException {
        File f = File.createTempFile("jbrtest-zip", ".zip", new File("/data/local/tmp"));
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(f));
        try {
            for (int i = 0; i < names.length; i++) {
                zos.putNextEntry(new ZipEntry(names[i]));
                if (contents[i] != null) {
                    zos.write(contents[i].getBytes("UTF-8"));
                }
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
        return f;
    }

    private String readEntry(ZipFile zf, ZipEntry e) throws IOException {
        InputStream is = zf.getInputStream(e);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[256];
            int n;
            while ((n = is.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            is.close();
        }
    }

    // ------------------------------------------------------------------
    // java.util.Random: seeded determinism and bounds of the A51 streams
    // ------------------------------------------------------------------

    public void testSeededRandomIntsAreDeterministic() {
        Random a = new Random(42L);
        Random b = new Random(42L);
        for (int i = 0; i < 100; i++) {
            assertEquals("nextInt at " + i, a.nextInt(), b.nextInt());
        }
    }

    public void testSeededRandomLongsAndDoublesAreDeterministic() {
        Random a = new Random(7L);
        Random b = new Random(7L);
        for (int i = 0; i < 50; i++) {
            assertEquals("nextLong at " + i, a.nextLong(), b.nextLong());
            assertTrue("nextDouble at " + i, a.nextDouble() == b.nextDouble());
        }
    }

    public void testSeededRandomBooleansAndFloatsAreDeterministic() {
        Random a = new Random(123L);
        Random b = new Random(123L);
        for (int i = 0; i < 100; i++) {
            assertEquals("nextBoolean at " + i, a.nextBoolean(), b.nextBoolean());
            assertTrue("nextFloat at " + i, a.nextFloat() == b.nextFloat());
        }
    }

    public void testSeededRandomGaussiansAreDeterministicAndFinite() {
        Random a = new Random(9L);
        Random b = new Random(9L);
        for (int i = 0; i < 20; i++) {
            double x = a.nextGaussian();
            assertTrue("gaussian " + i + " is finite", !Double.isNaN(x) && !Double.isInfinite(x));
            assertTrue("gaussian " + i + " repeats for the same seed", x == b.nextGaussian());
        }
    }

    public void testSetSeedRestartsTheSequence() {
        Random r = new Random(5L);
        int first = r.nextInt();
        r.nextInt();
        r.setSeed(5L);
        assertEquals("setSeed restarts the sequence", first, r.nextInt());
    }

    public void testSetSeedResetsTheGaussianCache() {
        Random a = new Random(3L);
        a.nextGaussian(); // primes the cached second value
        a.setSeed(3L);
        Random b = new Random(3L);
        assertTrue("setSeed drops the cached gaussian", a.nextGaussian() == b.nextGaussian());
    }

    public void testNextIntBoundOneIsAlwaysZero() {
        Random r = new Random(1L);
        for (int i = 0; i < 100; i++) {
            assertEquals("nextInt(1) is always 0", 0, r.nextInt(1));
        }
    }

    public void testNextIntBoundIsExclusiveAndNonNegative() {
        Random r = new Random(2L);
        int max = -1;
        for (int i = 0; i < 500; i++) {
            int v = r.nextInt(6);
            assertTrue("nextInt(6) in [0,6): " + v, v >= 0 && v < 6);
            if (v > max) {
                max = v;
            }
        }
        assertEquals("nextInt(6) reaches 5", 5, max);
    }

    public void testNextIntLargeBoundStaysNonNegative() {
        Random r = new Random(3L);
        for (int i = 0; i < 100; i++) {
            int v = r.nextInt(Integer.MAX_VALUE);
            assertTrue("nextInt(MAX_VALUE) >= 0: " + v, v >= 0);
        }
    }

    public void testNextIntNonPositiveBoundThrows() {
        final Random r = new Random(4L);
        assertThrows("nextInt(0)", IllegalArgumentException.class, () -> r.nextInt(0));
        assertThrows("nextInt(-1)", IllegalArgumentException.class, () -> r.nextInt(-1));
    }

    public void testNextDoubleIsInUnitInterval() {
        Random r = new Random(6L);
        for (int i = 0; i < 1000; i++) {
            double v = r.nextDouble();
            assertTrue("nextDouble in [0,1): " + v, v >= 0.0 && v < 1.0);
        }
    }

    public void testNextFloatIsInUnitInterval() {
        Random r = new Random(8L);
        for (int i = 0; i < 1000; i++) {
            float v = r.nextFloat();
            assertTrue("nextFloat in [0,1): " + v, v >= 0.0f && v < 1.0f);
        }
    }

    public void testNextBytesFillsTheWholeArray() {
        byte[] a = new byte[32];
        byte[] b = new byte[32];
        new Random(10L).nextBytes(a);
        new Random(10L).nextBytes(b);
        assertTrue("nextBytes is deterministic for a seed", Arrays.equals(a, b));
        boolean nonZero = false;
        for (byte x : a) {
            if (x != 0) {
                nonZero = true;
            }
        }
        assertTrue("nextBytes writes something", nonZero);
    }

    public void testNextBytesNullThrows() {
        final Random r = new Random(11L);
        assertThrows("nextBytes(null)", NullPointerException.class, () -> r.nextBytes(null));
    }

    public void testIntsStreamSizeIsRespected() {
        Random r = new Random(12L);
        assertEquals("ints(17) count", 17L, r.ints(17).count());
        assertEquals("ints(17) array length", 17, r.ints(17).toArray().length);
        assertEquals("ints(0) is empty", 0L, r.ints(0).count());
    }

    public void testLongsAndDoublesStreamSizeIsRespected() {
        Random r = new Random(13L);
        assertEquals("longs(9) count", 9L, r.longs(9).count());
        assertEquals("doubles(9) count", 9L, r.doubles(9).count());
    }

    public void testIntsUnboundedStreamCanBeLimited() {
        Random r = new Random(14L);
        assertEquals("ints().limit(10)", 10L, r.ints().limit(10).count());
        assertEquals("longs().limit(10)", 10L, r.longs().limit(10).count());
        assertEquals("doubles().limit(10)", 10L, r.doubles().limit(10).count());
    }

    public void testNegativeStreamSizeThrows() {
        final Random r = new Random(15L);
        assertThrows("ints(-1)", IllegalArgumentException.class, () -> r.ints(-1L));
        assertThrows("longs(-1)", IllegalArgumentException.class, () -> r.longs(-1L));
        assertThrows("doubles(-1)", IllegalArgumentException.class, () -> r.doubles(-1L));
        assertThrows("ints(-1, 0, 1)", IllegalArgumentException.class, () -> r.ints(-1L, 0, 1));
        assertThrows("longs(-1, 0, 1)", IllegalArgumentException.class, () -> r.longs(-1L, 0, 1));
        assertThrows("doubles(-1, 0, 1)", IllegalArgumentException.class, () -> r.doubles(-1L, 0.0, 1.0));
    }

    public void testIntsBoundedRange() {
        Random r = new Random(16L);
        int[] vals = r.ints(500, 10, 20).toArray();
        Set<Integer> seen = new HashSet<Integer>();
        for (int v : vals) {
            assertTrue("ints(10,20) in range: " + v, v >= 10 && v < 20);
            seen.add(v);
        }
        assertTrue("ints(10,20) is not constant", seen.size() > 1);
    }

    public void testIntsSingleValueRangeIsConstant() {
        Random r = new Random(17L);
        int[] vals = r.ints(20, 5, 6).toArray();
        for (int v : vals) {
            assertEquals("ints(5,6) is always 5", 5, v);
        }
    }

    public void testIntsOverflowingRangeStaysInRange() {
        Random r = new Random(18L);
        int[] vals = r.ints(100, Integer.MIN_VALUE, Integer.MAX_VALUE).toArray();
        for (int v : vals) {
            assertTrue("overflowing range < MAX_VALUE: " + v, v < Integer.MAX_VALUE);
        }
    }

    public void testIntsEqualOrInvertedBoundsThrow() {
        final Random r = new Random(19L);
        assertThrows("ints(3,3)", IllegalArgumentException.class, () -> r.ints(3, 3));
        assertThrows("ints(4,3)", IllegalArgumentException.class, () -> r.ints(4, 3));
        assertThrows("ints(5,3,3)", IllegalArgumentException.class, () -> r.ints(5, 3, 3));
    }

    public void testLongsBoundedRange() {
        Random r = new Random(20L);
        long[] vals = r.longs(200, -100L, 100L).toArray();
        for (long v : vals) {
            assertTrue("longs(-100,100) in range: " + v, v >= -100L && v < 100L);
        }
    }

    public void testLongsNarrowRangeNearMinValue() {
        Random r = new Random(21L);
        long[] vals = r.longs(100, Long.MIN_VALUE, Long.MIN_VALUE + 10L).toArray();
        for (long v : vals) {
            assertTrue("longs near MIN_VALUE in range: " + v,
                    v >= Long.MIN_VALUE && v < Long.MIN_VALUE + 10L);
        }
    }

    public void testLongsEqualOrInvertedBoundsThrow() {
        final Random r = new Random(22L);
        assertThrows("longs(7,7)", IllegalArgumentException.class, () -> r.longs(7L, 7L));
        assertThrows("longs(9,7)", IllegalArgumentException.class, () -> r.longs(9L, 7L));
    }

    public void testDoublesBoundedRange() {
        Random r = new Random(23L);
        double[] vals = r.doubles(300, -2.5, 2.5).toArray();
        for (double v : vals) {
            assertTrue("doubles(-2.5,2.5) in range: " + v, v >= -2.5 && v < 2.5);
        }
    }

    public void testDoublesBoundedNeverReturnsTheHighBound() {
        Random r = new Random(24L);
        double[] vals = r.doubles(1000, 0.0, 0.5).toArray();
        for (double v : vals) {
            assertTrue("doubles(0,0.5) < 0.5: " + v, v >= 0.0 && v < 0.5);
        }
    }

    public void testDoublesEqualOrInvertedBoundsThrow() {
        final Random r = new Random(25L);
        assertThrows("doubles(1,1)", IllegalArgumentException.class, () -> r.doubles(1.0, 1.0));
        assertThrows("doubles(2,1)", IllegalArgumentException.class, () -> r.doubles(2.0, 1.0));
        assertThrows("doubles(5,2,1)", IllegalArgumentException.class, () -> r.doubles(5L, 2.0, 1.0));
    }

    // ------------------------------------------------------------------
    // java.util.Arrays: stream / setAll / parallelSetAll / spliterator
    // ------------------------------------------------------------------

    public void testArraysStreamIntSum() {
        assertEquals("Arrays.stream(int[]) sum", 6, Arrays.stream(new int[] { 1, 2, 3 }).sum());
    }

    public void testArraysStreamIntRange() {
        assertEquals("Arrays.stream(int[],1,3)",
                "[2, 3]", Arrays.toString(Arrays.stream(new int[] { 1, 2, 3, 4, 5 }, 1, 3).toArray()));
    }

    public void testArraysStreamIntEmpty() {
        assertEquals("empty int stream count", 0L, Arrays.stream(new int[0]).count());
        assertFalse("empty int stream average", Arrays.stream(new int[0]).average().isPresent());
    }

    public void testArraysStreamIntRangeInvalid() {
        final int[] a = new int[] { 1, 2, 3 };
        assertThrows("start < 0", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(a, -1, 2));
        assertThrows("end > length", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(a, 0, 4));
        assertThrows("start > end", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(a, 2, 1));
    }

    public void testArraysStreamLongAndDouble() {
        assertEquals("Arrays.stream(long[]) sum", 6L, Arrays.stream(new long[] { 1L, 2L, 3L }).sum());
        assertTrue("Arrays.stream(double[]) sum",
                Math.abs(Arrays.stream(new double[] { 0.5, 0.25 }).sum() - 0.75) < 1e-12);
    }

    public void testArraysStreamObjectOrder() {
        List<String> out = Arrays.stream(new String[] { "a", "b", "c" }).collect(Collectors.toList());
        assertEquals("Arrays.stream(T[]) keeps order", Arrays.asList("a", "b", "c"), out);
    }

    public void testArraysStreamObjectRange() {
        List<String> out = Arrays.stream(new String[] { "a", "b", "c", "d" }, 1, 3)
                .collect(Collectors.toList());
        assertEquals("Arrays.stream(T[],1,3)", Arrays.asList("b", "c"), out);
    }

    public void testArraysStreamObjectNullThrows() {
        assertThrows("Arrays.stream((T[])null)", NullPointerException.class,
                () -> Arrays.stream((String[]) null));
    }

    public void testArraysSetAllInt() {
        int[] a = new int[4];
        Arrays.setAll(a, i -> i * 2);
        assertEquals("setAll(int[])", "[0, 2, 4, 6]", Arrays.toString(a));
    }

    public void testArraysSetAllLongAndDouble() {
        long[] l = new long[3];
        Arrays.setAll(l, i -> i + 10L);
        assertEquals("setAll(long[])", "[10, 11, 12]", Arrays.toString(l));
        double[] d = new double[3];
        Arrays.setAll(d, i -> i / 2.0);
        assertEquals("setAll(double[])", "[0.0, 0.5, 1.0]", Arrays.toString(d));
    }

    public void testArraysSetAllObject() {
        String[] s = new String[3];
        Arrays.setAll(s, i -> "v" + i);
        assertEquals("setAll(T[])", "[v0, v1, v2]", Arrays.toString(s));
    }

    public void testArraysSetAllNullGeneratorThrows() {
        assertThrows("setAll(int[], null)", NullPointerException.class,
                () -> Arrays.setAll(new int[2], (java.util.function.IntUnaryOperator) null));
        assertThrows("setAll(long[], null)", NullPointerException.class,
                () -> Arrays.setAll(new long[2], (java.util.function.IntToLongFunction) null));
        assertThrows("setAll(double[], null)", NullPointerException.class,
                () -> Arrays.setAll(new double[2], (java.util.function.IntToDoubleFunction) null));
        assertThrows("setAll(T[], null)", NullPointerException.class,
                () -> Arrays.setAll(new String[2], (java.util.function.IntFunction<String>) null));
    }

    public void testArraysSetAllEmptyArrayDoesNotCallGenerator() {
        final int[] calls = { 0 };
        Arrays.setAll(new int[0], i -> {
            calls[0]++;
            return i;
        });
        assertEquals("generator calls on an empty array", 0, calls[0]);
    }

    public void testArraysParallelSetAllMatchesSetAll() {
        int[] a = new int[64];
        int[] b = new int[64];
        Arrays.setAll(a, i -> i * i);
        Arrays.parallelSetAll(b, i -> i * i);
        assertEquals("parallelSetAll(int[]) equals setAll", Arrays.toString(a), Arrays.toString(b));
        String[] s = new String[8];
        Arrays.parallelSetAll(s, i -> "p" + i);
        assertEquals("parallelSetAll(T[])", "[p0, p1, p2, p3, p4, p5, p6, p7]", Arrays.toString(s));
    }

    public void testArraysParallelSortIntsEqualsSort() {
        int[] a = { 5, 3, 9, 1, 7, 3, -2 };
        int[] b = a.clone();
        Arrays.sort(a);
        Arrays.parallelSort(b);
        assertEquals("parallelSort(int[]) equals sort", Arrays.toString(a), Arrays.toString(b));
    }

    public void testArraysParallelSortRange() {
        int[] a = { 5, 4, 3, 2, 1 };
        Arrays.parallelSort(a, 1, 4);
        assertEquals("parallelSort(int[],1,4)", "[5, 2, 3, 4, 1]", Arrays.toString(a));
    }

    public void testArraysParallelSortObjectsIsStable() {
        String[] a = { "b1", "a1", "b2", "a2" };
        Arrays.parallelSort(a, new Comparator<String>() {
            public int compare(String x, String y) {
                return x.charAt(0) - y.charAt(0);
            }
        });
        assertEquals("parallelSort keeps equal keys in order", "[a1, a2, b1, b2]", Arrays.toString(a));
    }

    public void testArraysSpliteratorCharacteristics() {
        Spliterator<String> sp = Arrays.spliterator(new String[] { "a", "b" });
        assertTrue("ORDERED", sp.hasCharacteristics(Spliterator.ORDERED));
        assertTrue("IMMUTABLE", sp.hasCharacteristics(Spliterator.IMMUTABLE));
        assertTrue("SIZED", sp.hasCharacteristics(Spliterator.SIZED));
        assertFalse("not DISTINCT", sp.hasCharacteristics(Spliterator.DISTINCT));
    }

    public void testArraysSpliteratorEstimateSize() {
        Spliterator<String> sp = Arrays.spliterator(new String[] { "a", "b", "c" });
        assertEquals("estimateSize before", 3L, sp.estimateSize());
        sp.tryAdvance(s -> {
        });
        assertEquals("estimateSize after one", 2L, sp.estimateSize());
    }

    public void testArraysSpliteratorTrySplit() {
        Spliterator<String> sp = Arrays.spliterator(new String[] { "a", "b", "c", "d" });
        Spliterator<String> half = sp.trySplit();
        assertNotNull("trySplit returns a part", half);
        assertEquals("split size", 2L, half.estimateSize());
        assertEquals("remaining size", 2L, sp.estimateSize());
        assertEquals("split elements", Arrays.asList("a", "b"), collectAll(half));
        assertEquals("remaining elements", Arrays.asList("c", "d"), collectAll(sp));
    }

    public void testArraysSpliteratorTraversesInOrder() {
        Spliterator<Integer> sp = Arrays.spliterator(new Integer[] { 3, 1, 2 });
        assertEquals("array spliterator order", Arrays.asList(3, 1, 2), collectAll(sp));
    }

    public void testArraysSpliteratorRange() {
        Spliterator<String> sp = Arrays.spliterator(new String[] { "a", "b", "c", "d" }, 1, 3);
        assertEquals("range estimateSize", 2L, sp.estimateSize());
        assertEquals("range elements", Arrays.asList("b", "c"), collectAll(sp));
    }

    public void testArraysSpliteratorRangeInvalid() {
        final String[] a = { "a", "b", "c" };
        assertThrows("start < 0", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.spliterator(a, -1, 2));
        assertThrows("end > length", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.spliterator(a, 0, 4));
        assertThrows("start > end", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.spliterator(a, 2, 1));
    }

    public void testArraysSpliteratorEmpty() {
        Spliterator<String> sp = Arrays.spliterator(new String[0]);
        assertEquals("empty estimateSize", 0L, sp.estimateSize());
        assertNull("empty trySplit", sp.trySplit());
        assertFalse("empty tryAdvance", sp.tryAdvance(s -> {
        }));
    }

    // ------------------------------------------------------------------
    // BitSet.stream
    // ------------------------------------------------------------------

    public void testBitSetStreamEmpty() {
        assertEquals("empty BitSet stream", 0L, new BitSet().stream().count());
    }

    public void testBitSetStreamYieldsSetBitsInOrder() {
        BitSet bs = new BitSet();
        bs.set(65);
        bs.set(0);
        bs.set(3);
        assertEquals("set bits in ascending order", "[0, 3, 65]",
                Arrays.toString(bs.stream().toArray()));
    }

    public void testBitSetStreamAfterClearIsEmpty() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(70);
        bs.clear();
        assertEquals("cleared BitSet stream", 0L, bs.stream().count());
    }

    public void testBitSetStreamAfterFlip() {
        BitSet bs = new BitSet();
        bs.set(2);
        bs.flip(2);
        bs.flip(9);
        assertEquals("flipped BitSet stream", "[9]", Arrays.toString(bs.stream().toArray()));
    }

    public void testBitSetStreamIsDistinctAndAscending() {
        BitSet bs = new BitSet();
        bs.set(100);
        bs.set(5);
        bs.set(64);
        bs.set(63);
        int[] got = bs.stream().toArray();
        assertEquals("bit count", 4, got.length);
        for (int i = 1; i < got.length; i++) {
            assertTrue("strictly ascending at " + i, got[i] > got[i - 1]);
        }
    }

    public void testBitSetStreamMatchesNextSetBitLoop() {
        BitSet bs = new BitSet();
        Random r = new Random(9L);
        for (int i = 0; i < 200; i++) {
            if (r.nextInt(4) == 0) {
                bs.set(r.nextInt(300));
            }
        }
        List<Integer> manual = new ArrayList<Integer>();
        for (int i = bs.nextSetBit(0); i >= 0; i = bs.nextSetBit(i + 1)) {
            manual.add(i);
        }
        int[] viaStream = bs.stream().toArray();
        assertEquals("stream length equals nextSetBit count", manual.size(), viaStream.length);
        for (int i = 0; i < viaStream.length; i++) {
            assertEquals("bit " + i, (int) manual.get(i), viaStream[i]);
        }
    }

    public void testBitSetStreamsAreIndependent() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(200);
        IntStream first = bs.stream();
        IntStream second = bs.stream();
        assertEquals("second stream sees the same bits", first.count(), second.count());
        assertEquals("stream can be requested again", 2L, bs.stream().count());
    }

    public void testBitSetStreamLargeIndex() {
        BitSet bs = new BitSet();
        bs.set(1000);
        assertEquals("bit 1000", "[1000]", Arrays.toString(bs.stream().toArray()));
    }

    // ------------------------------------------------------------------
    // Pattern.splitAsStream
    // ------------------------------------------------------------------

    public void testSplitAsStreamBasic() {
        List<String> out = Pattern.compile(",").splitAsStream("a,b,c").collect(Collectors.toList());
        assertEquals("splitAsStream basic", Arrays.asList("a", "b", "c"), out);
    }

    public void testSplitAsStreamRemovesTrailingEmptyStrings() {
        List<String> out = Pattern.compile(",").splitAsStream("a,b,,").collect(Collectors.toList());
        assertEquals("trailing empties removed", Arrays.asList("a", "b"), out);
    }

    public void testSplitAsStreamKeepsLeadingEmptyString() {
        List<String> out = Pattern.compile(",").splitAsStream(",a").collect(Collectors.toList());
        assertEquals("leading empty kept", Arrays.asList("", "a"), out);
    }

    public void testSplitAsStreamNoMatch() {
        List<String> out = Pattern.compile(",").splitAsStream("abc").collect(Collectors.toList());
        assertEquals("no match gives the input", Arrays.asList("abc"), out);
    }

    public void testSplitAsStreamAllSeparatorsIsEmpty() {
        List<String> out = Pattern.compile(",").splitAsStream(",,,").collect(Collectors.toList());
        assertEquals("only separators gives no elements", 0, out.size());
    }

    public void testSplitAsStreamLeadingAndTrailingMatches() {
        List<String> out = Pattern.compile("\\d+").splitAsStream("12abc34").collect(Collectors.toList());
        assertEquals("leading match keeps empty, trailing is dropped", Arrays.asList("", "abc"), out);
    }

    public void testSplitAsStreamConsecutiveSeparators() {
        List<String> out = Pattern.compile(" ").splitAsStream("  a  b ").collect(Collectors.toList());
        assertEquals("consecutive separators", Arrays.asList("", "", "a", "", "b"), out);
    }

    public void testSplitAsStreamMatchesSplitArray() {
        Pattern p = Pattern.compile("[,;]");
        String[] inputs = { "a,b;c", ",a", "a,", "abc", "a,,b;;c" };
        for (String input : inputs) {
            List<String> viaStream = p.splitAsStream(input).collect(Collectors.toList());
            List<String> viaSplit = Arrays.asList(p.split(input));
            assertEquals("splitAsStream == split for \"" + input + "\"", viaSplit, viaStream);
        }
    }

    // ------------------------------------------------------------------
    // BufferedReader.lines
    // ------------------------------------------------------------------

    public void testLinesBasic() {
        BufferedReader r = new BufferedReader(new StringReader("a\nb\nc"));
        assertEquals("lines basic", Arrays.asList("a", "b", "c"), r.lines().collect(Collectors.toList()));
    }

    public void testLinesTrailingNewline() {
        BufferedReader r = new BufferedReader(new StringReader("a\nb\n"));
        assertEquals("trailing newline gives no extra element",
                Arrays.asList("a", "b"), r.lines().collect(Collectors.toList()));
    }

    public void testLinesEmptyInput() {
        BufferedReader r = new BufferedReader(new StringReader(""));
        assertEquals("empty input gives empty stream", 0L, r.lines().count());
    }

    public void testLinesKeepsEmptyLines() {
        BufferedReader r = new BufferedReader(new StringReader("a\n\nb\n\n"));
        assertEquals("empty lines are kept", Arrays.asList("a", "", "b", ""),
                r.lines().collect(Collectors.toList()));
    }

    public void testLinesHandlesCRAndCRLF() {
        BufferedReader r = new BufferedReader(new StringReader("a\rb\r\nc\n"));
        assertEquals("\\r, \\r\\n and \\n", Arrays.asList("a", "b", "c"),
                r.lines().collect(Collectors.toList()));
    }

    public void testLinesSingleLineWithoutTerminator() {
        BufferedReader r = new BufferedReader(new StringReader("abc"));
        assertEquals("single unterminated line", Arrays.asList("abc"),
                r.lines().collect(Collectors.toList()));
    }

    public void testLinesIsLazy() throws IOException {
        BufferedReader r = new BufferedReader(new StringReader("a\nb"));
        Stream<String> s = r.lines();
        assertEquals("nothing is read before the terminal operation", "a", r.readLine());
        assertEquals("stream yields the remaining line", 1L, s.count());
    }

    public void testLinesLongLineWithSmallBuffer() throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20000; i++) {
            sb.append('x');
        }
        String longLine = sb.toString();
        BufferedReader r = new BufferedReader(new StringReader(longLine + "\nshort\n"), 16);
        assertEquals("long line preserved", longLine, r.readLine());
        assertEquals("line after the long line", "short", r.readLine());
        assertNull("end of reader", r.readLine());
    }

    public void testLinesCRLFSplitAcrossTinyBuffer() {
        BufferedReader r = new BufferedReader(new StringReader("a\r\nb"), 1);
        assertEquals("CRLF split over two fills", Arrays.asList("a", "b"),
                r.lines().collect(Collectors.toList()));
    }

    public void testLinesWrapsIOExceptionAsUncheckedIOException() {
        Reader failing = new Reader() {
            public int read(char[] cbuf, int off, int len) throws IOException {
                throw new IOException("boom");
            }

            public void close() {
            }
        };
        BufferedReader r = new BufferedReader(failing);
        try {
            r.lines().count();
            fail("lines() should throw an unchecked exception for an IOException");
        } catch (RuntimeException e) {
            assertEquals("lines() wraps IOException as UncheckedIOException",
                    "java.io.UncheckedIOException", e.getClass().getName());
        }
    }

    // ------------------------------------------------------------------
    // ZipFile.stream
    // ------------------------------------------------------------------

    public void testZipFileStreamCountsEntries() throws Exception {
        File f = makeZip(new String[] { "a.txt", "b.txt" }, new String[] { "alpha", "beta" });
        ZipFile zf = new ZipFile(f);
        try {
            assertEquals("zip entry count", 2L, zf.stream().count());
        } finally {
            zf.close();
            f.delete();
        }
    }


    public void testZipFileStreamEntryContents() throws Exception {
        File f = makeZip(new String[] { "a.txt", "b.txt" }, new String[] { "alpha", "beta" });
        ZipFile zf = new ZipFile(f);
        try {
            Map<String, String> got = new LinkedHashMap<String, String>();
            zf.stream().forEach(e -> {
                try {
                    got.put(e.getName(), readEntry(zf, e));
                } catch (IOException ioe) {
                    throw new RuntimeException(ioe);
                }
            });
            assertEquals("a.txt content", "alpha", got.get("a.txt"));
            assertEquals("b.txt content", "beta", got.get("b.txt"));
        } finally {
            zf.close();
            f.delete();
        }
    }

    public void testZipFileStreamCanBeRequestedTwice() throws Exception {
        File f = makeZip(new String[] { "x" }, new String[] { "1" });
        ZipFile zf = new ZipFile(f);
        try {
            assertEquals("first stream", 1L, zf.stream().count());
            assertEquals("second stream", 1L, zf.stream().count());
        } finally {
            zf.close();
            f.delete();
        }
    }

    public void testZipFileStreamAfterCloseThrows() throws Exception {
        File f = makeZip(new String[] { "x" }, new String[] { "1" });
        ZipFile zf = new ZipFile(f);
        try {
            zf.close();
            assertThrows("stream() after close", IllegalStateException.class,
                    () -> zf.stream().count());
        } finally {
            f.delete();
        }
    }

    public void testZipFileCommentRoundTrip() throws Exception {
        File f = File.createTempFile("jbrtest-zipc", ".zip", new File("/data/local/tmp"));
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(f));
        try {
            zos.setComment("hello");
            zos.putNextEntry(new ZipEntry("e"));
            zos.write('x');
            zos.closeEntry();
        } finally {
            zos.close();
        }
        ZipFile zf = new ZipFile(f);
        try {
            assertEquals("zip comment round trip", "hello", zf.getComment());
        } finally {
            zf.close();
            f.delete();
        }
    }

    // ------------------------------------------------------------------
    // PriorityQueue.spliterator
    // ------------------------------------------------------------------

    public void testPqSpliteratorEstimateSize() {
        PriorityQueue<Integer> pq = new PriorityQueue<Integer>();
        pq.add(3);
        pq.add(1);
        pq.add(2);
        assertEquals("estimateSize equals size", 3L, pq.spliterator().estimateSize());
    }

    public void testPqSpliteratorCharacteristics() {
        PriorityQueue<Integer> pq = new PriorityQueue<Integer>();
        pq.add(1);
        Spliterator<Integer> sp = pq.spliterator();
        assertTrue("SIZED", sp.hasCharacteristics(Spliterator.SIZED));
        assertTrue("SUBSIZED", sp.hasCharacteristics(Spliterator.SUBSIZED));
        assertTrue("NONNULL", sp.hasCharacteristics(Spliterator.NONNULL));
        assertFalse("not ORDERED", sp.hasCharacteristics(Spliterator.ORDERED));
        assertFalse("not SORTED", sp.hasCharacteristics(Spliterator.SORTED));
        assertFalse("not DISTINCT", sp.hasCharacteristics(Spliterator.DISTINCT));
    }

    public void testPqSpliteratorCoversEveryElementOnce() {
        PriorityQueue<Integer> pq = new PriorityQueue<Integer>();
        Random r = new Random(5L);
        List<Integer> expected = new ArrayList<Integer>();
        for (int i = 0; i < 100; i++) {
            int v = r.nextInt(1000);
            pq.add(v);
            expected.add(v);
        }
        List<Integer> got = collectAll(pq.spliterator());
        Collections.sort(expected);
        Collections.sort(got);
        assertEquals("spliterator covers every element once", expected, got);
    }

    public void testPqSpliteratorTrySplitCoversAll() {
        PriorityQueue<Integer> pq = new PriorityQueue<Integer>();
        Random r = new Random(6L);
        List<Integer> expected = new ArrayList<Integer>();
        for (int i = 0; i < 40; i++) {
            int v = r.nextInt(100);
            pq.add(v);
            expected.add(v);
        }
        Spliterator<Integer> sp = pq.spliterator();
        Spliterator<Integer> part = sp.trySplit();
        assertNotNull("trySplit on a non-empty queue", part);
        List<Integer> all = collectAll(part);
        all.addAll(collectAll(sp));
        Collections.sort(expected);
        Collections.sort(all);
        assertEquals("split plus remainder covers all", expected, all);
    }

    public void testPqSpliteratorGetComparatorThrows() {
        PriorityQueue<Integer> pq = new PriorityQueue<Integer>();
        pq.add(1);
        final Spliterator<Integer> sp = pq.spliterator();
        assertThrows("getComparator on a non-SORTED spliterator", IllegalStateException.class,
                () -> sp.getComparator());
    }

    public void testPqSpliteratorEmptyQueue() {
        Spliterator<Integer> sp = new PriorityQueue<Integer>().spliterator();
        assertEquals("empty estimateSize", 0L, sp.estimateSize());
        assertFalse("empty tryAdvance", sp.tryAdvance(v -> {
        }));
    }

    // ------------------------------------------------------------------
    // general java.util.stream / Optional / Collectors
    // ------------------------------------------------------------------

    public void testIntStreamRangeAndRangeClosed() {
        assertEquals("range sum", 10, IntStream.range(0, 5).sum());
        assertEquals("range count", 5L, IntStream.range(0, 5).count());
        assertEquals("rangeClosed sum", 15, IntStream.rangeClosed(0, 5).sum());
        assertEquals("rangeClosed count", 6L, IntStream.rangeClosed(0, 5).count());
    }

    public void testIntStreamRangeEmpty() {
        assertEquals("range equal bounds", 0L, IntStream.range(5, 5).count());
        assertEquals("range inverted bounds", 0L, IntStream.range(5, 3).count());
    }

    public void testIntStreamOfToArray() {
        assertEquals("IntStream.of toArray", "[1, 2, 3]",
                Arrays.toString(IntStream.of(1, 2, 3).toArray()));
    }

    public void testIntStreamSummaryStatistics() {
        IntSummaryStatistics st = IntStream.of(1, 2, 3, 4).summaryStatistics();
        assertEquals("count", 4L, st.getCount());
        assertEquals("sum", 10L, st.getSum());
        assertEquals("min", 1, st.getMin());
        assertEquals("max", 4, st.getMax());
        assertTrue("average", Math.abs(st.getAverage() - 2.5) < 1e-9);
    }

    public void testIntStreamSummaryStatisticsEmpty() {
        IntSummaryStatistics st = IntStream.empty().summaryStatistics();
        assertEquals("empty count", 0L, st.getCount());
        assertEquals("empty sum", 0L, st.getSum());
        assertEquals("empty min", Integer.MAX_VALUE, st.getMin());
        assertEquals("empty max", Integer.MIN_VALUE, st.getMax());
        assertTrue("empty average is 0.0", st.getAverage() == 0.0);
    }

    public void testIntStreamAverageEmpty() {
        OptionalDouble avg = IntStream.empty().average();
        assertFalse("empty average not present", avg.isPresent());
        assertThrows("getAsDouble on empty average", NoSuchElementException.class, () -> avg.getAsDouble());
    }

    public void testIntStreamMinMaxEmpty() {
        assertFalse("empty min", IntStream.empty().min().isPresent());
        assertFalse("empty max", IntStream.empty().max().isPresent());
        assertEquals("min of 3,1,2", 1, IntStream.of(3, 1, 2).min().getAsInt());
        assertEquals("max of 3,1,2", 3, IntStream.of(3, 1, 2).max().getAsInt());
    }

    public void testIntStreamSortedDistinct() {
        assertEquals("sorted", "[1, 1, 2, 3]",
                Arrays.toString(IntStream.of(3, 1, 2, 1).sorted().toArray()));
        assertEquals("distinct sum", 6, IntStream.of(1, 1, 2, 3, 3).distinct().sum());
    }

    public void testIntStreamMapFilter() {
        assertEquals("map/filter", 18,
                IntStream.of(1, 2, 3, 4, 5).filter(i -> i % 2 == 1).map(i -> i * 2).sum());
    }

    public void testIntStreamFlatMap() {
        assertEquals("flatMap", "[1, 1, 2, 2]",
                Arrays.toString(IntStream.of(1, 2).flatMap(i -> IntStream.of(i, i)).toArray()));
    }

    public void testIntStreamSkipLimit() {
        assertEquals("skip(3).limit(3)", "[4, 5, 6]",
                Arrays.toString(IntStream.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).skip(3).limit(3).toArray()));
    }

    public void testIntStreamBoxedList() {
        List<Integer> l = IntStream.of(3, 1, 2).boxed().collect(Collectors.toList());
        assertEquals("boxed", Arrays.asList(3, 1, 2), l);
    }

    public void testIntStreamBuilder() {
        IntStream.Builder b = IntStream.builder();
        b.add(1);
        b.add(2);
        assertEquals("IntStream.Builder", 3, b.build().sum());
    }

    public void testIntStreamGenerate() {
        assertEquals("generate + limit", 14, IntStream.generate(() -> 7).limit(2).sum());
    }

    public void testIntStreamConcat() {
        assertEquals("concat", "[1, 2, 3, 4]",
                Arrays.toString(IntStream.concat(IntStream.of(1, 2), IntStream.of(3, 4)).toArray()));
    }

    public void testIntStreamAsLongAndDouble() {
        assertEquals("asLongStream", 6L, IntStream.of(1, 2, 3).asLongStream().sum());
        assertTrue("asDoubleStream", Math.abs(IntStream.of(1, 2, 3).asDoubleStream().sum() - 6.0) < 1e-12);
    }

    public void testLongStreamRangeSum() {
        assertEquals("LongStream.range sum", 6L, LongStream.range(0L, 4L).sum());
        assertEquals("LongStream.of sum", 3L, LongStream.of(1L, 2L).sum());
    }

    public void testDoubleStreamAverage() {
        OptionalDouble avg = DoubleStream.of(1.0, 2.0).average();
        assertTrue("DoubleStream average", avg.isPresent() && Math.abs(avg.getAsDouble() - 1.5) < 1e-12);
    }

    public void testStreamEmpty() {
        assertEquals("empty count", 0L, Stream.empty().count());
        assertFalse("empty anyMatch", Stream.empty().anyMatch(o -> true));
        assertTrue("empty allMatch", Stream.empty().allMatch(o -> false));
        assertTrue("empty noneMatch", Stream.empty().noneMatch(o -> true));
        assertFalse("empty findFirst", Stream.empty().findFirst().isPresent());
    }

    public void testStreamConcatAndDistinct() {
        assertEquals("concat", "[a, b, c]",
                Stream.concat(Stream.of("a", "b"), Stream.of("c")).collect(Collectors.toList()).toString());
        assertEquals("distinct", Arrays.asList("a", "b"),
                Stream.of("a", "a", "b").distinct().collect(Collectors.toList()));
    }

    public void testStreamSortedWithComparator() {
        List<String> out = Stream.of("bb", "a", "ccc").sorted(new Comparator<String>() {
            public int compare(String x, String y) {
                return x.length() - y.length();
            }
        }).collect(Collectors.toList());
        assertEquals("sorted by length", Arrays.asList("a", "bb", "ccc"), out);
    }

    public void testStreamPeekSeesEncounterOrder() {
        final List<Integer> seen = new ArrayList<Integer>();
        List<Integer> out = Stream.of(1, 2, 3).peek(i -> seen.add(i)).collect(Collectors.toList());
        assertEquals("peek order", Arrays.asList(1, 2, 3), seen);
        assertEquals("peek does not change the result", Arrays.asList(1, 2, 3), out);
    }

    public void testStreamFlatMap() {
        assertEquals("flatMap", "[1, 10, 2, 20]",
                Stream.of(1, 2).flatMap(i -> Stream.of(i, i * 10)).collect(Collectors.toList()).toString());
    }


    public void testStreamMatches() {
        assertTrue("anyMatch", Stream.of(1, 2, 3).anyMatch(i -> i == 2));
        assertFalse("anyMatch false", Stream.of(1, 2, 3).anyMatch(i -> i == 9));
        assertTrue("allMatch", Stream.of(1, 2, 3).allMatch(i -> i > 0));
        assertTrue("noneMatch", Stream.of(1, 2, 3).noneMatch(i -> i > 10));
    }

    public void testStreamFindFirst() {
        assertEquals("findFirst", Optional.of(1), Stream.of(1, 2, 3).findFirst());
    }

    public void testStreamToArray() {
        assertEquals("Stream.toArray", "[1, 2, 3]", Arrays.toString(Stream.of(1, 2, 3).toArray()));
    }

    public void testStreamOfArrayElements() {
        assertEquals("Stream.of(T[]) has the elements", 2L, Stream.of(new String[] { "a", "b" }).count());
    }

    public void testStreamOfSingleNullElement() {
        assertEquals("null element counts", 1L, Stream.of((String) null).count());
        List<String> l = Stream.of((String) null).collect(Collectors.toList());
        assertNull("null element is collected", l.get(0));
    }

    public void testStreamGenerateAndIterate() {
        assertEquals("generate", Arrays.asList("x", "x", "x"),
                Stream.generate(() -> "x").limit(3).collect(Collectors.toList()));
        assertEquals("iterate", Arrays.asList(1, 2, 3, 4, 5),
                Stream.iterate(1, i -> i + 1).limit(5).collect(Collectors.toList()));
    }

    public void testStreamBuilder() {
        Stream.Builder<String> b = Stream.builder();
        b.add("x");
        b.add("y");
        assertEquals("Stream.Builder", Arrays.asList("x", "y"), b.build().collect(Collectors.toList()));
    }

    public void testStreamTerminalOperationTwiceThrows() {
        final Stream<Integer> s = Stream.of(1, 2);
        assertEquals("first terminal op", 2L, s.count());
        assertThrows("second terminal op", IllegalStateException.class, () -> s.count());
    }

    public void testStreamOnCloseHandler() {
        final int[] calls = { 0 };
        Stream<Integer> s = Stream.of(1).onClose(() -> calls[0]++);
        s.count();
        assertEquals("close handler not run by a terminal op", 0, calls[0]);
        s.close();
        assertEquals("close handler run by close()", 1, calls[0]);
    }

    public void testParallelIntStreamSum() {
        assertEquals("parallel sum", 49995000, IntStream.range(0, 10000).parallel().sum());
    }

    public void testStreamSupportOverArraysSpliterator() {
        String[] a = { "x", "y", "z" };
        List<String> out = StreamSupport.stream(Arrays.spliterator(a), false)
                .collect(Collectors.toList());
        assertEquals("StreamSupport over Arrays.spliterator", Arrays.asList("x", "y", "z"), out);
    }

    public void testCollectorsJoining() {
        assertEquals("joining", "a,b,c", Stream.of("a", "b", "c").collect(Collectors.joining(",")));
        assertEquals("joining prefix/suffix", "[a-b]", Stream.of("a", "b").collect(Collectors.joining("-", "[", "]")));
        assertEquals("joining empty", "", Stream.<String>empty().collect(Collectors.joining(",")));
    }

    public void testCollectorsGroupingBy() {
        Map<Integer, List<String>> byLen = Stream.of("a", "bb", "cc", "d")
                .collect(Collectors.groupingBy(s -> s.length()));
        assertEquals("group count", 2, byLen.size());
        assertEquals("length 1 group", Arrays.asList("a", "d"), byLen.get(1));
        assertEquals("length 2 group", Arrays.asList("bb", "cc"), byLen.get(2));
        assertNull("absent key is not in the map", byLen.get(3));
    }

    public void testCollectorsPartitioningBy() {
        Map<Boolean, List<Integer>> parts = IntStream.rangeClosed(1, 4).boxed()
                .collect(Collectors.partitioningBy(i -> i % 2 == 0));
        assertEquals("even group", Arrays.asList(2, 4), parts.get(true));
        assertEquals("odd group", Arrays.asList(1, 3), parts.get(false));
    }

    public void testCollectorsPartitioningByAlwaysHasBothKeys() {
        Map<Boolean, List<Integer>> parts = Stream.of(2, 4)
                .collect(Collectors.partitioningBy(i -> i % 2 == 0));
        assertNotNull("false key is present", parts.get(false));
        assertTrue("false group is empty", parts.get(false).isEmpty());
        assertEquals("true group", Arrays.asList(2, 4), parts.get(true));
    }

    public void testCollectorsToMapDuplicateKeyThrows() {
        assertThrows("toMap with duplicate keys", IllegalStateException.class,
                () -> Stream.of("a", "b", "cc").collect(Collectors.toMap(s -> s.length(), s -> s)));
    }

    public void testCollectorsToMapMergeFunction() {
        Map<Integer, String> m = Stream.of("a", "b", "cc").collect(
                Collectors.toMap(s -> s.length(), s -> s, (x, y) -> x + y));
        assertEquals("merged length 1", "ab", m.get(1));
        assertEquals("length 2", "cc", m.get(2));
    }


    public void testCollectorsSummarizingInt() {
        IntSummaryStatistics st = Stream.of("a", "bb", "ccc")
                .collect(Collectors.summarizingInt(s -> s.length()));
        assertEquals("count", 3L, st.getCount());
        assertEquals("sum", 6L, st.getSum());
        assertEquals("max", 3, st.getMax());
    }

    public void testCollectorsMapping() {
        List<Integer> lengths = Stream.of("a", "bb")
                .collect(Collectors.mapping(s -> s.length(), Collectors.toList()));
        assertEquals("mapping", Arrays.asList(1, 2), lengths);
    }

    public void testCollectorsMaxBy() {
        Optional<String> longest = Stream.of("a", "bbb", "cc").collect(
                Collectors.maxBy(new Comparator<String>() {
                    public int compare(String x, String y) {
                        return x.length() - y.length();
                    }
                }));
        assertEquals("maxBy", Optional.of("bbb"), longest);
    }

    public void testCollectorsToCollection() {
        LinkedList<String> l = Stream.of("a", "b")
                .collect(Collectors.toCollection(() -> new LinkedList<String>()));
        assertEquals("toCollection type and content", Arrays.asList("a", "b"), l);
    }

    public void testCollectorsToSetDeduplicates() {
        Set<String> s = Stream.of("a", "a", "b").collect(Collectors.toSet());
        assertEquals("toSet size", 2, s.size());
        assertTrue("toSet contains b", s.contains("b"));
    }

    public void testOptionalOfNullThrows() {
        assertThrows("Optional.of(null)", NullPointerException.class, () -> Optional.of(null));
    }

    public void testOptionalOfNullableNull() {
        assertFalse("ofNullable(null) is empty", Optional.ofNullable(null).isPresent());
        assertTrue("empty equals ofNullable(null)", Optional.empty().equals(Optional.ofNullable(null)));
    }

    public void testOptionalMapFilter() {
        assertEquals("map", Optional.of(3), Optional.of("abc").map(s -> s.length()));
        assertEquals("filter keeps", Optional.of("abc"), Optional.of("abc").filter(s -> s.length() == 3));
        assertEquals("filter drops", Optional.empty(), Optional.of("abc").filter(s -> s.isEmpty()));
    }

    public void testOptionalFlatMap() {
        assertEquals("flatMap", Optional.of(3),
                Optional.of("abc").flatMap(s -> s.isEmpty() ? Optional.<Integer>empty() : Optional.of(s.length())));
    }

    public void testOptionalOrElseAndOrElseGet() {
        assertEquals("orElse on present", "x", Optional.of("x").orElse("y"));
        assertEquals("orElse on empty", "y", Optional.<String>empty().orElse("y"));
        final int[] calls = { 0 };
        assertEquals("orElseGet when present", "x",
                Optional.of("x").orElseGet(() -> {
                    calls[0]++;
                    return "fallback";
                }));
        assertEquals("supplier not called when present", 0, calls[0]);
        assertEquals("orElseGet when empty", "fallback",
                Optional.<String>empty().orElseGet(() -> "fallback"));
    }

    public void testOptionalOrElseThrow() {
        assertThrows("orElseThrow on empty", IllegalStateException.class,
                () -> Optional.<String>empty().orElseThrow(() -> new IllegalStateException("none")));
        assertEquals("orElseThrow when present", "x", Optional.of("x").orElseThrow(() -> new IllegalStateException()));
    }

    public void testOptionalIfPresent() {
        final List<String> seen = new ArrayList<String>();
        Optional.of("x").ifPresent(v -> seen.add(v));
        Optional.<String>empty().ifPresent(v -> seen.add(v));
        assertEquals("ifPresent called once", Arrays.asList("x"), seen);
    }

    public void testOptionalGetThrowsWhenEmpty() {
        assertThrows("get on empty", NoSuchElementException.class, () -> Optional.empty().get());
    }

    public void testOptionalEqualsAndHashCode() {
        assertTrue("equals for equal values", Optional.of("x").equals(Optional.of("x")));
        assertFalse("not equal for different values", Optional.of("x").equals(Optional.of("y")));
        assertEquals("hashCode agrees", Optional.of("x").hashCode(), Optional.of("x").hashCode());
    }

    public void testOptionalIntBasics() {
        assertEquals("getAsInt", 5, OptionalInt.of(5).getAsInt());
        assertFalse("empty isPresent", OptionalInt.empty().isPresent());
        assertTrue("equals", OptionalInt.of(5).equals(OptionalInt.of(5)));
        assertFalse("not equals empty", OptionalInt.of(5).equals(OptionalInt.empty()));
        assertThrows("getAsInt on empty", NoSuchElementException.class,
                () -> OptionalInt.empty().getAsInt());
    }
}
