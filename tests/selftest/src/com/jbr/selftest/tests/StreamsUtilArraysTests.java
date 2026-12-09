package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.util.Arrays;
import java.util.Spliterator;
import java.util.function.IntFunction;
import java.util.function.IntToDoubleFunction;
import java.util.function.IntToLongFunction;
import java.util.function.IntUnaryOperator;

/**
 * Self-tests for the Java 8 members of {@link java.util.Arrays} made real by the
 * jbr compat layer (A51): setAll/parallelSetAll, stream overloads, spliterator,
 * parallelSort.
 */
public class StreamsUtilArraysTests {

    private interface Action {
        void run() throws Throwable;
    }

    private static void expectThrows(String msg, Class<? extends Throwable> expected, Action action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            fail(msg + ": expected " + expected.getSimpleName() + " got " + t.getClass().getName());
        }
        fail(msg + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    // ---------------------------------------------------------------- setAll

    public void testSetAllIntUsesIndex() {
        int[] a = new int[4];
        Arrays.setAll(a, i -> i * 10);
        assertEquals("Arrays.setAll(int[]) indexed values", "[0, 10, 20, 30]", Arrays.toString(a));
    }

    public void testSetAllIntOverwritesExisting() {
        int[] a = {9, 9, 9};
        Arrays.setAll(a, i -> 7 - i);
        assertEquals("Arrays.setAll(int[]) overwrites", "[7, 6, 5]", Arrays.toString(a));
    }

    public void testSetAllIntVisitsIndicesInOrder() {
        final int[] seen = new int[3];
        final int[] pos = {0};
        Arrays.setAll(new int[3], i -> { seen[pos[0]++] = i; return i; });
        assertEquals("Arrays.setAll(int[]) index order", "[0, 1, 2]", Arrays.toString(seen));
    }

    public void testSetAllIntNullGeneratorThrowsNpe() {
        expectThrows("Arrays.setAll(int[], null)", NullPointerException.class,
                () -> Arrays.setAll(new int[2], (IntUnaryOperator) null));
    }

    public void testSetAllIntEmptyArraySkipsGenerator() {
        final int[] calls = {0};
        Arrays.setAll(new int[0], i -> { calls[0]++; return i; });
        assertTrue("Arrays.setAll(int[0]) does not call generator", calls[0] == 0);
    }

    public void testSetAllLongUsesIndex() {
        long[] a = new long[3];
        Arrays.setAll(a, i -> (long) i * 1000000000L);
        assertEquals("Arrays.setAll(long[]) indexed values", "[0, 1000000000, 2000000000]", Arrays.toString(a));
    }

    public void testSetAllLongNullGeneratorThrowsNpe() {
        expectThrows("Arrays.setAll(long[], null)", NullPointerException.class,
                () -> Arrays.setAll(new long[2], (IntToLongFunction) null));
    }

    public void testSetAllDoubleUsesIndex() {
        double[] a = new double[3];
        Arrays.setAll(a, i -> i / 2.0);
        assertEquals("Arrays.setAll(double[]) indexed values", "[0.0, 0.5, 1.0]", Arrays.toString(a));
    }

    public void testSetAllDoubleNullGeneratorThrowsNpe() {
        expectThrows("Arrays.setAll(double[], null)", NullPointerException.class,
                () -> Arrays.setAll(new double[2], (IntToDoubleFunction) null));
    }

    public void testSetAllObjectUsesIndex() {
        String[] a = new String[3];
        Arrays.setAll(a, i -> "s" + i);
        assertEquals("Arrays.setAll(T[]) indexed values", "[s0, s1, s2]", Arrays.toString(a));
    }

    public void testSetAllObjectStoresNullElements() {
        String[] a = {"x", "y"};
        Arrays.setAll(a, i -> (String) null);
        assertEquals("Arrays.setAll(T[]) null elements", "[null, null]", Arrays.toString(a));
    }

    public void testSetAllObjectNullGeneratorThrowsNpe() {
        expectThrows("Arrays.setAll(T[], null)", NullPointerException.class,
                () -> Arrays.setAll(new String[2], (IntFunction<String>) null));
    }

    public void testParallelSetAllIntMatchesSetAll() {
        int[] expected = new int[5];
        int[] actual = new int[5];
        Arrays.setAll(expected, i -> i * i);
        Arrays.parallelSetAll(actual, i -> i * i);
        assertTrue("Arrays.parallelSetAll(int[]) equals setAll", Arrays.equals(expected, actual));
    }

    public void testParallelSetAllLongMatchesSetAll() {
        long[] expected = new long[4];
        long[] actual = new long[4];
        Arrays.setAll(expected, i -> (long) i << 40);
        Arrays.parallelSetAll(actual, i -> (long) i << 40);
        assertTrue("Arrays.parallelSetAll(long[]) equals setAll", Arrays.equals(expected, actual));
    }

    public void testParallelSetAllDoubleMatchesSetAll() {
        double[] expected = new double[4];
        double[] actual = new double[4];
        Arrays.setAll(expected, i -> i * 1.5);
        Arrays.parallelSetAll(actual, i -> i * 1.5);
        assertTrue("Arrays.parallelSetAll(double[]) equals setAll", Arrays.equals(expected, actual));
    }

    public void testParallelSetAllObjectMatchesSetAll() {
        String[] expected = new String[3];
        String[] actual = new String[3];
        Arrays.setAll(expected, i -> "v" + i);
        Arrays.parallelSetAll(actual, i -> "v" + i);
        assertTrue("Arrays.parallelSetAll(T[]) equals setAll", Arrays.equals(expected, actual));
    }

    public void testParallelSetAllIntNullGeneratorThrowsNpe() {
        expectThrows("Arrays.parallelSetAll(int[], null)", NullPointerException.class,
                () -> Arrays.parallelSetAll(new int[2], (IntUnaryOperator) null));
    }

    // --------------------------------------------------------------- streams

    public void testIntStreamSum() {
        assertEquals("Arrays.stream(int[]) sum", 6L, Arrays.stream(new int[] {1, 2, 3}).sum());
    }

    public void testIntStreamCount() {
        assertEquals("Arrays.stream(int[]) count", 3L, Arrays.stream(new int[] {1, 2, 3}).count());
    }

    public void testIntStreamToArray() {
        assertEquals("Arrays.stream(int[]) toArray", "[2, 3, 4]",
                Arrays.toString(Arrays.stream(new int[] {2, 3, 4}).toArray()));
    }

    public void testIntStreamFirstElement() {
        assertEquals("Arrays.stream(int[]) findFirst", 7L, Arrays.stream(new int[] {7, 8}).findFirst().getAsInt());
    }

    public void testIntStreamMapPipeline() {
        assertEquals("Arrays.stream(int[]) map pipeline", 14L,
                Arrays.stream(new int[] {1, 2, 3}).map(i -> i * i).sum());
    }

    public void testIntStreamMinAndMax() {
        assertEquals("Arrays.stream(int[]) min", -3L, Arrays.stream(new int[] {4, -3, 9}).min().getAsInt());
        assertEquals("Arrays.stream(int[]) max", 9L, Arrays.stream(new int[] {4, -3, 9}).max().getAsInt());
    }

    public void testIntStreamMaxEmptyIsEmpty() {
        assertFalse("Arrays.stream(int[0]) max empty", Arrays.stream(new int[0]).max().isPresent());
    }

    public void testIntStreamEmptySumIsZero() {
        assertEquals("Arrays.stream(int[0]) sum", 0L, Arrays.stream(new int[0]).sum());
    }

    public void testIntStreamRangeContents() {
        assertEquals("Arrays.stream(int[],1,4) contents", "[20, 30, 40]",
                Arrays.toString(Arrays.stream(new int[] {10, 20, 30, 40, 50}, 1, 4).toArray()));
    }

    public void testIntStreamRangeExcludesEnd() {
        assertEquals("Arrays.stream(int[],0,2) excludes end", 3L, Arrays.stream(new int[] {1, 2, 3}, 0, 2).sum());
    }

    public void testIntStreamRangeEmptyWhenEqual() {
        assertEquals("Arrays.stream(int[],2,2) count", 0L, Arrays.stream(new int[] {1, 2, 3}, 2, 2).count());
    }

    public void testIntStreamRangeEmptyArrayZeroZero() {
        assertEquals("Arrays.stream(int[0],0,0) count", 0L, Arrays.stream(new int[0], 0, 0).count());
    }

    public void testIntStreamRangeNegativeStartThrows() {
        expectThrows("Arrays.stream(int[], -1, 2)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new int[3], -1, 2));
    }

    public void testIntStreamRangeEndPastLengthThrows() {
        expectThrows("Arrays.stream(int[], 0, 4)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new int[3], 0, 4));
    }

    public void testIntStreamNullArrayThrowsNpe() {
        expectThrows("Arrays.stream((int[]) null)", NullPointerException.class,
                () -> Arrays.stream((int[]) null));
    }

    public void testLongStreamSum() {
        assertEquals("Arrays.stream(long[]) sum", 6000000000L,
                Arrays.stream(new long[] {1000000000L, 2000000000L, 3000000000L}).sum());
    }

    public void testLongStreamRangeToArray() {
        assertEquals("Arrays.stream(long[],1,3) contents", "[2, 3]",
                Arrays.toString(Arrays.stream(new long[] {1, 2, 3, 4}, 1, 3).toArray()));
    }

    public void testLongStreamEmptyCount() {
        assertEquals("Arrays.stream(long[0]) count", 0L, Arrays.stream(new long[0]).count());
    }

    public void testLongStreamRangeEndPastLengthThrows() {
        expectThrows("Arrays.stream(long[], 0, 5)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new long[2], 0, 5));
    }

    public void testDoubleStreamSum() {
        assertEquals("Arrays.stream(double[]) sum", 6.5, Arrays.stream(new double[] {1.5, 2.0, 3.0}).sum(), 0.0001);
    }

    public void testDoubleStreamAverage() {
        assertEquals("Arrays.stream(double[]) average", 2.0,
                Arrays.stream(new double[] {1.0, 3.0}).average().getAsDouble(), 0.0001);
    }

    public void testDoubleStreamEmptyAverageIsEmpty() {
        assertFalse("Arrays.stream(double[0]) average empty", Arrays.stream(new double[0]).average().isPresent());
    }

    public void testDoubleStreamRangeContents() {
        assertEquals("Arrays.stream(double[],1,3) contents", "[2.5, 3.5]",
                Arrays.toString(Arrays.stream(new double[] {1.5, 2.5, 3.5, 4.5}, 1, 3).toArray()));
    }

    public void testDoubleStreamRangeNegativeStartThrows() {
        expectThrows("Arrays.stream(double[], -1, 2)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new double[2], -1, 2));
    }

    public void testObjectStreamCount() {
        assertEquals("Arrays.stream(T[]) count", 2L, Arrays.stream(new String[] {"a", "bb"}).count());
    }

    public void testObjectStreamFirstElement() {
        assertEquals("Arrays.stream(T[]) findFirst", "a", Arrays.stream(new String[] {"a", "bb"}).findFirst().get());
    }

    public void testObjectStreamMapToIntPipeline() {
        assertEquals("Arrays.stream(T[]) mapToInt sum", 3L,
                Arrays.stream(new String[] {"a", "bb"}).mapToInt(s -> s.length()).sum());
    }

    public void testObjectStreamRangeContents() {
        assertEquals("Arrays.stream(T[],1,3) contents", "[b, c]",
                Arrays.toString(Arrays.stream(new String[] {"a", "b", "c", "d"}, 1, 3).toArray()));
    }

    public void testObjectStreamRangeEmptyWhenEqual() {
        assertEquals("Arrays.stream(T[],2,2) count", 0L, Arrays.stream(new String[] {"a", "b"}, 2, 2).count());
    }

    public void testObjectStreamRangeNegativeStartThrows() {
        expectThrows("Arrays.stream(T[], -1, 1)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new String[2], -1, 1));
    }

    public void testObjectStreamNullArrayThrowsNpe() {
        expectThrows("Arrays.stream((T[]) null)", NullPointerException.class,
                () -> Arrays.stream((String[]) null));
    }

    // ----------------------------------------------------------- spliterators

    public void testSpliteratorEstimateSize() {
        assertEquals("Arrays.spliterator(T[]) estimateSize", 3L,
                Arrays.spliterator(new Integer[] {1, 2, 3}).estimateSize());
    }

    public void testSpliteratorCharacteristicsOrderedAndSized() {
        int characteristics = Arrays.spliterator(new Integer[] {1}).characteristics();
        assertTrue("Arrays.spliterator(T[]) ORDERED", (characteristics & Spliterator.ORDERED) != 0);
        assertTrue("Arrays.spliterator(T[]) SIZED", (characteristics & Spliterator.SIZED) != 0);
    }

    public void testSpliteratorTryAdvanceInOrder() {
        Spliterator<Integer> s = Arrays.spliterator(new Integer[] {10, 20});
        final int[] got = {-1};
        assertTrue("Arrays.spliterator(T[]) tryAdvance true", s.tryAdvance(e -> got[0] = e));
        assertTrue("Arrays.spliterator(T[]) first element", got[0] == 10);
        assertTrue("Arrays.spliterator(T[]) tryAdvance second", s.tryAdvance(e -> got[0] = e));
        assertTrue("Arrays.spliterator(T[]) second element", got[0] == 20);
        assertFalse("Arrays.spliterator(T[]) exhausted", s.tryAdvance(e -> got[0] = e));
    }

    public void testSpliteratorEstimateSizeAfterAdvance() {
        Spliterator<Integer> s = Arrays.spliterator(new Integer[] {1, 2, 3});
        s.tryAdvance(e -> { });
        assertEquals("Arrays.spliterator(T[]) estimateSize after one", 2L, s.estimateSize());
    }

    public void testSpliteratorForEachRemainingOrder() {
        final StringBuilder sb = new StringBuilder();
        Arrays.spliterator(new Integer[] {1, 2, 3}).forEachRemaining(e -> sb.append(e));
        assertEquals("Arrays.spliterator(T[]) forEachRemaining", "123", sb.toString());
    }

    public void testSpliteratorEmptyTryAdvanceFalse() {
        assertFalse("Arrays.spliterator(T[0]) tryAdvance", Arrays.spliterator(new Integer[0]).tryAdvance(e -> { }));
    }

    public void testSpliteratorTrySplitCoversAllElements() {
        Spliterator<Integer> s = Arrays.spliterator(new Integer[] {1, 2, 3, 4});
        Spliterator<Integer> prefix = s.trySplit();
        final StringBuilder sb = new StringBuilder();
        if (prefix != null) {
            prefix.forEachRemaining(e -> sb.append(e));
        }
        s.forEachRemaining(e -> sb.append(e));
        assertEquals("Arrays.spliterator(T[]) trySplit + rest covers all", "1234", sb.toString());
    }

    public void testSpliteratorRangeEstimateSize() {
        assertEquals("Arrays.spliterator(T[],1,4) estimateSize", 3L,
                Arrays.spliterator(new Integer[] {1, 2, 3, 4, 5}, 1, 4).estimateSize());
    }

    public void testSpliteratorRangeSkipsPrefixAndEnd() {
        final StringBuilder sb = new StringBuilder();
        Arrays.spliterator(new Integer[] {1, 2, 3, 4, 5}, 1, 4).forEachRemaining(e -> sb.append(e));
        assertEquals("Arrays.spliterator(T[],1,4) elements", "234", sb.toString());
    }

    public void testSpliteratorRangeFirstElement() {
        final int[] got = {-1};
        Arrays.spliterator(new Integer[] {1, 2, 3, 4}, 1, 3).tryAdvance(e -> got[0] = e);
        assertTrue("Arrays.spliterator(T[],1,3) first element", got[0] == 2);
    }

    public void testSpliteratorRangeEmptyWhenEqual() {
        assertEquals("Arrays.spliterator(T[],2,2) estimateSize", 0L,
                Arrays.spliterator(new Integer[] {1, 2}, 2, 2).estimateSize());
    }

    public void testSpliteratorRangeNegativeStartThrows() {
        expectThrows("Arrays.spliterator(T[], -1, 2)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.spliterator(new Integer[3], -1, 2));
    }

    public void testSpliteratorRangeEndPastLengthThrows() {
        expectThrows("Arrays.spliterator(T[], 0, 4)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.spliterator(new Integer[3], 0, 4));
    }

    // ----------------------------------------------------------- parallelSort

    public void testParallelSortInts() {
        int[] a = {5, 1, 4, 2, 3};
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(int[])", "[1, 2, 3, 4, 5]", Arrays.toString(a));
    }

    public void testParallelSortIntsKeepsDuplicates() {
        int[] a = {3, 1, 3, 2, 1};
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(int[]) duplicates", "[1, 1, 2, 3, 3]", Arrays.toString(a));
    }

    public void testParallelSortIntsRangeOnly() {
        int[] a = {9, 5, 1, 4, 2, 8};
        Arrays.parallelSort(a, 1, 5);
        assertEquals("Arrays.parallelSort(int[],1,5)", "[9, 1, 2, 4, 5, 8]", Arrays.toString(a));
    }

    public void testParallelSortIntsEmptyRangeIsNoOp() {
        int[] a = {3, 2, 1};
        Arrays.parallelSort(a, 1, 1);
        assertEquals("Arrays.parallelSort(int[],1,1) no-op", "[3, 2, 1]", Arrays.toString(a));
    }

    public void testParallelSortBytesNegatives() {
        byte[] a = {3, -1, 2, 0};
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(byte[])", "[-1, 0, 2, 3]", Arrays.toString(a));
    }

    public void testParallelSortDoubles() {
        double[] a = {3.5, -1.0, 2.25};
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(double[])", "[-1.0, 2.25, 3.5]", Arrays.toString(a));
    }

    public void testParallelSortEmptyArray() {
        int[] a = new int[0];
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(int[0])", "[]", Arrays.toString(a));
    }

    public void testParallelSortSingleElement() {
        int[] a = {42};
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(int[1])", "[42]", Arrays.toString(a));
    }

    public void testParallelSortObjectsNaturalOrder() {
        String[] a = {"pear", "apple", "fig"};
        Arrays.parallelSort(a);
        assertEquals("Arrays.parallelSort(T[])", "[apple, fig, pear]", Arrays.toString(a));
    }

    public void testParallelSortObjectsWithComparator() {
        String[] a = {"a", "c", "b"};
        Arrays.parallelSort(a, (x, y) -> y.compareTo(x));
        assertEquals("Arrays.parallelSort(T[], comparator)", "[c, b, a]", Arrays.toString(a));
    }

    public void testParallelSortObjectsRangeWithComparatorKeepsPrefix() {
        Integer[] a = {9, 3, 1, 2};
        Arrays.parallelSort(a, 1, 4, (x, y) -> y - x);
        assertEquals("Arrays.parallelSort(T[],1,4, comparator)", "[9, 3, 2, 1]", Arrays.toString(a));
    }

    public void testParallelSortRangeStartAfterEndThrows() {
        expectThrows("Arrays.parallelSort(int[], 2, 1)", IllegalArgumentException.class,
                () -> Arrays.parallelSort(new int[3], 2, 1));
    }

    public void testParallelSortRangeNegativeStartThrows() {
        expectThrows("Arrays.parallelSort(int[], -1, 2)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.parallelSort(new int[3], -1, 2));
    }
}
