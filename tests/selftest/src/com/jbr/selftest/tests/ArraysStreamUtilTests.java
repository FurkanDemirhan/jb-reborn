package com.jbr.selftest.tests;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Spliterator;
import java.util.function.IntToLongFunction;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the Java 8 stream helpers made real in A51:
 * Arrays.stream/spliterator/setAll/parallelSetAll, BitSet.stream, PriorityQueue.spliterator.
 */
public class ArraysStreamUtilTests {

    private static void checkThrows(String message, Class<? extends Throwable> expected, Runnable block) {
        try {
            block.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            fail(message + ": expected " + expected.getSimpleName() + " but got " + t);
            return;
        }
        fail(message + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    // ---- Arrays.stream(int[]) ----

    public void testIntStreamSum() {
        assertEquals("Arrays.stream(int[]) sum", 6L, Arrays.stream(new int[] {1, 2, 3}).sum());
    }

    public void testIntStreamCount() {
        assertEquals("Arrays.stream(int[]) count", 3L, Arrays.stream(new int[] {1, 2, 3}).count());
    }

    public void testIntStreamToArray() {
        assertTrue("Arrays.stream(int[]) toArray",
                Arrays.equals(new int[] {1, 2, 3}, Arrays.stream(new int[] {1, 2, 3}).toArray()));
    }

    public void testIntStreamEmpty() {
        assertEquals("Arrays.stream(int[0]) count", 0L, Arrays.stream(new int[0]).count());
        assertEquals("Arrays.stream(int[0]) sum", 0L, Arrays.stream(new int[0]).sum());
    }

    public void testIntStreamMaxMin() {
        assertEquals("Arrays.stream(int[]) max", 3, Arrays.stream(new int[] {3, 1, 2}).max().getAsInt());
        assertEquals("Arrays.stream(int[]) min", 1, Arrays.stream(new int[] {3, 1, 2}).min().getAsInt());
    }

    public void testIntStreamAverage() {
        double average = Arrays.stream(new int[] {1, 2, 3, 4}).average().getAsDouble();
        assertEquals("Arrays.stream(int[]) average", 2.5, average, 1e-9);
    }

    public void testIntStreamRange() {
        assertTrue("Arrays.stream(int[], 1, 3)",
                Arrays.equals(new int[] {2, 3}, Arrays.stream(new int[] {1, 2, 3, 4}, 1, 3).toArray()));
    }

    public void testIntStreamRangeEmpty() {
        assertEquals("Arrays.stream(int[], 2, 2) count", 0L,
                Arrays.stream(new int[] {1, 2, 3}, 2, 2).count());
    }

    public void testIntStreamRangeFullEqualsWhole() {
        assertTrue("Arrays.stream(int[], 0, 2) equals stream(int[])",
                Arrays.equals(Arrays.stream(new int[] {4, 5}).toArray(),
                        Arrays.stream(new int[] {4, 5}, 0, 2).toArray()));
    }

    public void testIntStreamRangeOutOfBoundsThrows() {
        checkThrows("Arrays.stream(int[], 0, 4)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new int[] {1, 2, 3}, 0, 4).count());
    }

    public void testIntStreamRangeNegativeStartThrows() {
        checkThrows("Arrays.stream(int[], -1, 2)", ArrayIndexOutOfBoundsException.class,
                () -> Arrays.stream(new int[] {1, 2, 3}, -1, 2).count());
    }

    public void testIntStreamSequential() {
        assertFalse("Arrays.stream(int[]) is sequential", Arrays.stream(new int[] {1}).isParallel());
    }

    public void testIntStreamBoxed() {
        assertEquals("Arrays.stream(int[]) boxed", Arrays.asList(1, 2, 3),
                Arrays.stream(new int[] {1, 2, 3}).boxed().collect(Collectors.toList()));
    }

    public void testIntStreamFilterSum() {
        assertEquals("Arrays.stream(int[]) filter sum", 6L,
                Arrays.stream(new int[] {1, 2, 3, 4}).filter(i -> i % 2 == 0).sum());
    }

    // ---- Arrays.stream(long[]/double[]/T[]) ----

    public void testLongStreamSum() {
        assertEquals("Arrays.stream(long[]) sum", 6L, Arrays.stream(new long[] {1L, 2L, 3L}).sum());
    }

    public void testLongStreamRangeSum() {
        assertEquals("Arrays.stream(long[], 1, 3) sum", 5L,
                Arrays.stream(new long[] {1L, 2L, 3L}, 1, 3).sum());
    }

    public void testLongStreamEmpty() {
        assertEquals("Arrays.stream(long[0]) count", 0L, Arrays.stream(new long[0]).count());
    }

    public void testDoubleStreamSum() {
        assertEquals("Arrays.stream(double[]) sum", 3.5,
                Arrays.stream(new double[] {1.0, 2.5}).sum(), 1e-9);
    }

    public void testDoubleStreamRangeCount() {
        assertEquals("Arrays.stream(double[], 0, 2) count", 2L,
                Arrays.stream(new double[] {1.0, 2.0, 3.0}, 0, 2).count());
    }

    public void testDoubleStreamEmpty() {
        assertEquals("Arrays.stream(double[0]) count", 0L, Arrays.stream(new double[0]).count());
    }

    public void testDoubleStreamAverage() {
        double average = Arrays.stream(new double[] {1.0, 3.0}).average().getAsDouble();
        assertEquals("Arrays.stream(double[]) average", 2.0, average, 1e-9);
    }

    public void testObjectStreamElements() {
        List<String> out = Arrays.stream(new String[] {"a", "bb"}).collect(Collectors.toList());
        assertEquals("Arrays.stream(T[]) elements", Arrays.asList("a", "bb"), out);
    }

    public void testObjectStreamRange() {
        List<String> out = Arrays.stream(new String[] {"a", "b", "c"}, 1, 3).collect(Collectors.toList());
        assertEquals("Arrays.stream(T[], 1, 3)", Arrays.asList("b", "c"), out);
    }

    public void testObjectStreamEmptyRange() {
        assertEquals("Arrays.stream(T[], 1, 1) count", 0L, Arrays.stream(new String[] {"a"}, 1, 1).count());
    }

    public void testObjectStreamSequential() {
        assertFalse("Arrays.stream(T[]) is sequential", Arrays.stream(new String[] {"a"}).isParallel());
    }

    public void testObjectStreamMap() {
        List<Integer> lengths = Arrays.stream(new String[] {"a", "bb"})
                .map(s -> s.length()).collect(Collectors.toList());
        assertEquals("Arrays.stream(T[]) map", Arrays.asList(1, 2), lengths);
    }

    // ---- Arrays.spliterator ----

    public void testSpliteratorEstimateSize() {
        Spliterator<String> s = Arrays.spliterator(new String[] {"a", "b", "c"});
        assertEquals("Arrays.spliterator estimateSize", 3L, s.estimateSize());
    }

    public void testSpliteratorRangeEstimateSize() {
        Spliterator<String> s = Arrays.spliterator(new String[] {"a", "b", "c"}, 1, 3);
        assertEquals("Arrays.spliterator(1,3) estimateSize", 2L, s.estimateSize());
    }

    public void testSpliteratorCharacteristics() {
        Spliterator<String> s = Arrays.spliterator(new String[] {"b", "a"});
        assertTrue("Arrays.spliterator ORDERED", s.hasCharacteristics(Spliterator.ORDERED));
        assertTrue("Arrays.spliterator IMMUTABLE", s.hasCharacteristics(Spliterator.IMMUTABLE));
        assertFalse("Arrays.spliterator not SORTED", s.hasCharacteristics(Spliterator.SORTED));
    }

    public void testSpliteratorForEachRemaining() {
        List<String> out = new ArrayList<String>();
        Arrays.spliterator(new String[] {"a", "b", "c"}, 1, 3).forEachRemaining(out::add);
        assertEquals("Arrays.spliterator(1,3) elements", Arrays.asList("b", "c"), out);
    }

    public void testSpliteratorTryAdvance() {
        Spliterator<String> s = Arrays.spliterator(new String[] {"a", "b"});
        final String[] first = {null};
        assertTrue("Arrays.spliterator tryAdvance returns true", s.tryAdvance(x -> first[0] = x));
        assertEquals("Arrays.spliterator tryAdvance value", "a", first[0]);
        assertEquals("Arrays.spliterator estimateSize after advance", 1L, s.estimateSize());
    }

    public void testSpliteratorTrySplitPreservesOrder() {
        Spliterator<String> s = Arrays.spliterator(new String[] {"a", "b", "c", "d"});
        Spliterator<String> prefix = s.trySplit();
        assertNotNull("Arrays.spliterator trySplit non-null", prefix);
        List<String> out = new ArrayList<String>();
        prefix.forEachRemaining(out::add);
        s.forEachRemaining(out::add);
        assertEquals("Arrays.spliterator trySplit order", Arrays.asList("a", "b", "c", "d"), out);
    }

    public void testSpliteratorEmptyArray() {
        Spliterator<String> s = Arrays.spliterator(new String[0]);
        assertEquals("Arrays.spliterator empty estimateSize", 0L, s.estimateSize());
        assertFalse("Arrays.spliterator empty tryAdvance",
                s.tryAdvance(x -> fail("advanced an empty spliterator")));
    }

    // ---- Arrays.setAll ----

    public void testSetAllInt() {
        int[] a = new int[4];
        Arrays.setAll(a, i -> i * i);
        assertTrue("Arrays.setAll(int[]) values", Arrays.equals(new int[] {0, 1, 4, 9}, a));
    }

    public void testSetAllIntVisitOrder() {
        final List<Integer> seen = new ArrayList<Integer>();
        Arrays.setAll(new int[3], i -> { seen.add(i); return i; });
        assertEquals("Arrays.setAll(int[]) visits 0,1,2 in order", Arrays.asList(0, 1, 2), seen);
    }

    public void testSetAllLong() {
        long[] a = new long[3];
        Arrays.setAll(a, i -> i * 10L);
        assertTrue("Arrays.setAll(long[]) values", Arrays.equals(new long[] {0L, 10L, 20L}, a));
    }

    public void testSetAllDouble() {
        double[] a = new double[3];
        Arrays.setAll(a, i -> i / 2.0);
        assertTrue("Arrays.setAll(double[]) values", Arrays.equals(new double[] {0.0, 0.5, 1.0}, a));
    }

    public void testSetAllObject() {
        String[] a = new String[3];
        Arrays.setAll(a, i -> "s" + i);
        assertTrue("Arrays.setAll(T[]) values", Arrays.equals(new String[] {"s0", "s1", "s2"}, a));
    }

    public void testSetAllEmptyArrayCallsNothing() {
        final int[] calls = {0};
        Arrays.setAll(new int[0], i -> calls[0]++);
        assertEquals("Arrays.setAll(int[0]) generator calls", 0, calls[0]);
    }

    public void testSetAllNullGeneratorThrows() {
        checkThrows("Arrays.setAll(int[], null)", NullPointerException.class,
                () -> Arrays.setAll(new int[2], (IntUnaryOperator) null));
    }

    // ---- Arrays.parallelSetAll ----

    public void testParallelSetAllInt() {
        int[] a = new int[5];
        Arrays.parallelSetAll(a, i -> i + 1);
        assertTrue("Arrays.parallelSetAll(int[]) values", Arrays.equals(new int[] {1, 2, 3, 4, 5}, a));
    }

    public void testParallelSetAllLong() {
        long[] a = new long[3];
        Arrays.parallelSetAll(a, i -> i + 5L);
        assertTrue("Arrays.parallelSetAll(long[]) values", Arrays.equals(new long[] {5L, 6L, 7L}, a));
    }

    public void testParallelSetAllDouble() {
        double[] a = new double[2];
        Arrays.parallelSetAll(a, i -> i + 0.5);
        assertTrue("Arrays.parallelSetAll(double[]) values", Arrays.equals(new double[] {0.5, 1.5}, a));
    }

    public void testParallelSetAllObject() {
        Integer[] a = new Integer[3];
        Arrays.parallelSetAll(a, i -> Integer.valueOf(i * 2));
        assertTrue("Arrays.parallelSetAll(T[]) values", Arrays.equals(new Integer[] {0, 2, 4}, a));
    }

    public void testParallelSetAllNullGeneratorThrows() {
        checkThrows("Arrays.parallelSetAll(long[], null)", NullPointerException.class,
                () -> Arrays.parallelSetAll(new long[2], (IntToLongFunction) null));
    }

    public void testParallelSetAllSameAsSetAll() {
        int[] serial = new int[10];
        int[] parallel = new int[10];
        Arrays.setAll(serial, i -> i * 3);
        Arrays.parallelSetAll(parallel, i -> i * 3);
        assertTrue("Arrays.parallelSetAll equals setAll", Arrays.equals(serial, parallel));
    }

    // ---- Arrays.parallelSort ----

    public void testParallelSortInt() {
        int[] a = {3, 1, 2};
        Arrays.parallelSort(a);
        assertTrue("Arrays.parallelSort(int[])", Arrays.equals(new int[] {1, 2, 3}, a));
    }

    public void testParallelSortIntRange() {
        int[] a = {3, 1, 2};
        Arrays.parallelSort(a, 0, 2);
        assertTrue("Arrays.parallelSort(int[], 0, 2)", Arrays.equals(new int[] {1, 3, 2}, a));
    }

    public void testParallelSortObjectComparator() {
        String[] a = {"b", "c", "a"};
        Arrays.parallelSort(a, (x, y) -> y.compareTo(x));
        assertTrue("Arrays.parallelSort(T[], comparator)", Arrays.equals(new String[] {"c", "b", "a"}, a));
    }

    // ---- BitSet.stream ----

    public void testBitSetStreamSetBits() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(1);
        bs.set(5);
        bs.set(70);
        bs.set(200);
        assertTrue("BitSet.stream values", Arrays.equals(new int[] {0, 1, 5, 70, 200}, bs.stream().toArray()));
    }

    public void testBitSetStreamEmpty() {
        assertEquals("BitSet.stream empty count", 0L, new BitSet().stream().count());
    }

    public void testBitSetStreamCountEqualsCardinality() {
        BitSet bs = new BitSet();
        for (int i = 0; i < 100; i += 7) {
            bs.set(i);
        }
        assertEquals("BitSet.stream count == cardinality", (long) bs.cardinality(), bs.stream().count());
    }

    public void testBitSetStreamOnlySetBits() {
        BitSet bs = new BitSet();
        bs.set(3);
        bs.set(64);
        bs.set(65);
        assertTrue("BitSet.stream only set bits", bs.stream().allMatch(i -> bs.get(i)));
    }

    public void testBitSetStreamAfterClear() {
        BitSet bs = new BitSet();
        bs.set(4);
        bs.clear();
        assertEquals("BitSet.stream after clear", 0L, bs.stream().count());
    }

    public void testBitSetStreamAfterFlip() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(2);
        bs.flip(2);
        assertTrue("BitSet.stream after flip", Arrays.equals(new int[] {1}, bs.stream().toArray()));
    }

    public void testBitSetStreamSum() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(2);
        bs.set(3);
        assertEquals("BitSet.stream sum", 6L, bs.stream().sum());
    }

    public void testBitSetStreamFirst() {
        BitSet bs = new BitSet();
        bs.set(9);
        bs.set(2);
        assertEquals("BitSet.stream first", 2, bs.stream().findFirst().getAsInt());
    }

    public void testBitSetStreamLimit() {
        BitSet bs = new BitSet();
        for (int i = 0; i < 5; i++) {
            bs.set(i);
        }
        assertTrue("BitSet.stream limit(2)", Arrays.equals(new int[] {0, 1}, bs.stream().limit(2).toArray()));
    }

    public void testBitSetStreamWordBoundary() {
        BitSet bs = new BitSet();
        bs.set(63);
        bs.set(64);
        bs.set(127);
        bs.set(128);
        assertTrue("BitSet.stream across word boundaries",
                Arrays.equals(new int[] {63, 64, 127, 128}, bs.stream().toArray()));
    }

    public void testBitSetStreamBoxed() {
        BitSet bs = new BitSet();
        bs.set(2);
        bs.set(4);
        assertEquals("BitSet.stream boxed", Arrays.asList(2, 4),
                bs.stream().boxed().collect(Collectors.toList()));
    }

    public void testBitSetStreamSequential() {
        assertFalse("BitSet.stream is sequential", new BitSet().stream().isParallel());
    }

    // ---- PriorityQueue.spliterator ----

    public void testPriorityQueueSpliteratorEstimateSize() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(5, 3, 1));
        assertEquals("PriorityQueue.spliterator estimateSize", 3L, queue.spliterator().estimateSize());
    }

    public void testPriorityQueueSpliteratorCharacteristics() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(1, 2));
        Spliterator<Integer> spliterator = queue.spliterator();
        assertTrue("PriorityQueue.spliterator SIZED", spliterator.hasCharacteristics(Spliterator.SIZED));
        assertTrue("PriorityQueue.spliterator SUBSIZED", spliterator.hasCharacteristics(Spliterator.SUBSIZED));
        assertTrue("PriorityQueue.spliterator NONNULL", spliterator.hasCharacteristics(Spliterator.NONNULL));
    }

    public void testPriorityQueueSpliteratorElements() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(5, 3, 1, 4));
        List<Integer> out = new ArrayList<Integer>();
        queue.spliterator().forEachRemaining(out::add);
        Collections.sort(out);
        assertEquals("PriorityQueue.spliterator elements", Arrays.asList(1, 3, 4, 5), out);
    }

    public void testPriorityQueueSpliteratorTryAdvance() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(2, 9));
        final int[] first = {-1};
        assertTrue("PriorityQueue.spliterator tryAdvance", queue.spliterator().tryAdvance(x -> first[0] = x));
        assertTrue("PriorityQueue.spliterator first element in queue", queue.contains(first[0]));
    }

    public void testPriorityQueueSpliteratorEmpty() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>();
        assertEquals("empty PriorityQueue.spliterator estimateSize", 0L, queue.spliterator().estimateSize());
        assertFalse("empty PriorityQueue.spliterator tryAdvance",
                queue.spliterator().tryAdvance(x -> fail("advanced an empty spliterator")));
    }

    public void testPriorityQueueSpliteratorTrySplitElements() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Arrays.asList(1, 2, 3, 4, 5, 6));
        Spliterator<Integer> spliterator = queue.spliterator();
        Spliterator<Integer> prefix = spliterator.trySplit();
        assertNotNull("PriorityQueue.spliterator trySplit non-null", prefix);
        List<Integer> out = new ArrayList<Integer>();
        prefix.forEachRemaining(out::add);
        spliterator.forEachRemaining(out::add);
        Collections.sort(out);
        assertEquals("PriorityQueue.spliterator trySplit elements", Arrays.asList(1, 2, 3, 4, 5, 6), out);
    }

    public void testPriorityQueueComparatorSpliteratorElements() {
        PriorityQueue<Integer> queue = new PriorityQueue<Integer>(Collections.reverseOrder());
        queue.addAll(Arrays.asList(1, 5, 3));
        List<Integer> out = new ArrayList<Integer>();
        queue.spliterator().forEachRemaining(out::add);
        Collections.sort(out);
        assertEquals("PriorityQueue(comparator).spliterator elements", Arrays.asList(1, 3, 5), out);
    }
}
