package com.jbr.selftest.tests;

import java.util.Arrays;
import java.util.Random;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the Random.ints/longs/doubles stream methods made real in A51.
 */
public class RandomStreamsTests {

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

    // ---- ints ----

    public void testIntsSizeCount() {
        assertEquals("Random.ints(10) count", 10L, new Random(1).ints(10).count());
    }

    public void testIntsSizeArrayLength() {
        assertEquals("Random.ints(7) array length", 7, new Random(1).ints(7).toArray().length);
    }

    public void testIntsZeroSize() {
        assertEquals("Random.ints(0) count", 0L, new Random(1).ints(0).count());
        assertEquals("Random.ints(0) array length", 0, new Random(1).ints(0).toArray().length);
    }

    public void testIntsNegativeSizeThrows() {
        checkThrows("Random.ints(-1)", IllegalArgumentException.class, () -> new Random(1).ints(-1));
    }

    public void testIntsUnboundedLimit() {
        assertEquals("Random.ints() limit(4) count", 4L, new Random(1).ints().limit(4).count());
    }

    public void testIntsSequential() {
        assertFalse("Random.ints(3) is sequential", new Random(1).ints(3).isParallel());
    }

    public void testIntsDeterministicSameSeed() {
        assertTrue("Random.ints(20) same seed equals",
                Arrays.equals(new Random(7).ints(20).toArray(), new Random(7).ints(20).toArray()));
    }

    public void testIntsDifferentSeedsDiffer() {
        assertFalse("Random.ints(20) different seeds differ",
                Arrays.equals(new Random(1).ints(20).toArray(), new Random(2).ints(20).toArray()));
    }

    public void testIntsMatchesNextIntSequence() {
        Random direct = new Random(42);
        int[] expected = new int[] { direct.nextInt(), direct.nextInt(), direct.nextInt(),
                direct.nextInt(), direct.nextInt() };
        assertTrue("Random.ints(5) equals nextInt sequence",
                Arrays.equals(expected, new Random(42).ints(5).toArray()));
    }

    public void testIntsUnboundedMatchesNextInt() {
        Random direct = new Random(9);
        int[] expected = new int[] { direct.nextInt(), direct.nextInt(), direct.nextInt() };
        assertTrue("Random.ints() equals nextInt sequence",
                Arrays.equals(expected, new Random(9).ints().limit(3).toArray()));
    }

    public void testIntsBoundedInRange() {
        assertTrue("Random.ints(100, 5, 10) in [5,10)",
                new Random(3).ints(100, 5, 10).allMatch(x -> x >= 5 && x < 10));
    }

    public void testIntsBoundedSingleValueRange() {
        assertTrue("Random.ints(20, 3, 4) all 3", new Random(3).ints(20, 3, 4).allMatch(x -> x == 3));
    }

    public void testIntsBoundedNegativeRange() {
        assertTrue("Random.ints(50, -1, 0) all -1", new Random(3).ints(50, -1, 0).allMatch(x -> x == -1));
    }

    public void testIntsBoundedOriginEqualsBoundThrows() {
        checkThrows("Random.ints(10, 5, 5)", IllegalArgumentException.class, () -> new Random(1).ints(10, 5, 5));
    }

    public void testIntsBoundedOriginGreaterBoundThrows() {
        checkThrows("Random.ints(10, 6, 5)", IllegalArgumentException.class, () -> new Random(1).ints(10, 6, 5));
    }

    public void testIntsBoundedNegativeSizeThrows() {
        checkThrows("Random.ints(-1, 0, 5)", IllegalArgumentException.class, () -> new Random(1).ints(-1, 0, 5));
    }

    public void testIntsBoundedZeroSize() {
        assertEquals("Random.ints(0, 0, 5) count", 0L, new Random(1).ints(0, 0, 5).count());
    }

    public void testIntsBoundedDeterministic() {
        assertTrue("Random.ints(20, 0, 100) same seed equals",
                Arrays.equals(new Random(5).ints(20, 0, 100).toArray(),
                        new Random(5).ints(20, 0, 100).toArray()));
    }

    public void testIntsBoundedVaries() {
        assertEquals("Random.ints(100, 0, 2) covers both values", 2L,
                new Random(1).ints(100, 0, 2).distinct().count());
    }

    // ---- longs ----

    public void testLongsSizeCount() {
        assertEquals("Random.longs(10) count", 10L, new Random(1).longs(10).count());
    }

    public void testLongsZeroSize() {
        assertEquals("Random.longs(0) count", 0L, new Random(1).longs(0).count());
    }

    public void testLongsNegativeSizeThrows() {
        checkThrows("Random.longs(-1)", IllegalArgumentException.class, () -> new Random(1).longs(-1));
    }

    public void testLongsUnboundedLimit() {
        assertEquals("Random.longs() limit(3) count", 3L, new Random(1).longs().limit(3).count());
    }

    public void testLongsSequential() {
        assertFalse("Random.longs(3) is sequential", new Random(1).longs(3).isParallel());
    }

    public void testLongsDeterministicSameSeed() {
        assertTrue("Random.longs(20) same seed equals",
                Arrays.equals(new Random(7).longs(20).toArray(), new Random(7).longs(20).toArray()));
    }

    public void testLongsMatchesNextLongSequence() {
        Random direct = new Random(42);
        long[] expected = new long[] { direct.nextLong(), direct.nextLong(), direct.nextLong() };
        assertTrue("Random.longs(3) equals nextLong sequence",
                Arrays.equals(expected, new Random(42).longs(3).toArray()));
    }

    public void testLongsBoundedInRange() {
        assertTrue("Random.longs(100, -7, 7) in [-7,7)",
                new Random(3).longs(100, -7L, 7L).allMatch(x -> x >= -7L && x < 7L));
    }

    public void testLongsBoundedSingleValueRange() {
        assertTrue("Random.longs(20, 1, 2) all 1", new Random(3).longs(20, 1L, 2L).allMatch(x -> x == 1L));
    }

    public void testLongsBoundedOriginEqualsBoundThrows() {
        checkThrows("Random.longs(10, 4, 4)", IllegalArgumentException.class,
                () -> new Random(1).longs(10, 4L, 4L));
    }

    public void testLongsBoundedOriginGreaterBoundThrows() {
        checkThrows("Random.longs(10, 5, 4)", IllegalArgumentException.class,
                () -> new Random(1).longs(10, 5L, 4L));
    }

    public void testLongsBoundedNegativeSizeThrows() {
        checkThrows("Random.longs(-1, 0, 4)", IllegalArgumentException.class,
                () -> new Random(1).longs(-1, 0L, 4L));
    }

    public void testLongsBoundedZeroSize() {
        assertEquals("Random.longs(0, 0, 4) count", 0L, new Random(1).longs(0, 0L, 4L).count());
    }

    public void testLongsBoundedDeterministic() {
        assertTrue("Random.longs(20, 0, 100) same seed equals",
                Arrays.equals(new Random(5).longs(20, 0L, 100L).toArray(),
                        new Random(5).longs(20, 0L, 100L).toArray()));
    }

    public void testLongsBoundedVaries() {
        assertEquals("Random.longs(100, 0, 2) covers both values", 2L,
                new Random(1).longs(100, 0L, 2L).distinct().count());
    }

    // ---- doubles ----

    public void testDoublesSizeCount() {
        assertEquals("Random.doubles(10) count", 10L, new Random(1).doubles(10).count());
    }

    public void testDoublesZeroSize() {
        assertEquals("Random.doubles(0) count", 0L, new Random(1).doubles(0).count());
    }

    public void testDoublesNegativeSizeThrows() {
        checkThrows("Random.doubles(-1)", IllegalArgumentException.class, () -> new Random(1).doubles(-1));
    }

    public void testDoublesUnboundedUnitInterval() {
        assertTrue("Random.doubles(100) in [0,1)",
                new Random(1).doubles(100).allMatch(d -> d >= 0.0 && d < 1.0));
    }

    public void testDoublesSequential() {
        assertFalse("Random.doubles(3) is sequential", new Random(1).doubles(3).isParallel());
    }

    public void testDoublesDeterministicSameSeed() {
        assertTrue("Random.doubles(20) same seed equals",
                Arrays.equals(new Random(7).doubles(20).toArray(), new Random(7).doubles(20).toArray()));
    }

    public void testDoublesMatchesNextDoubleSequence() {
        Random direct = new Random(42);
        double[] expected = new double[] { direct.nextDouble(), direct.nextDouble(), direct.nextDouble() };
        assertTrue("Random.doubles(3) equals nextDouble sequence",
                Arrays.equals(expected, new Random(42).doubles(3).toArray()));
    }

    public void testDoublesBoundedInRange() {
        assertTrue("Random.doubles(100, -2.5, 2.5) in [-2.5,2.5)",
                new Random(3).doubles(100, -2.5, 2.5).allMatch(d -> d >= -2.5 && d < 2.5));
    }

    public void testDoublesBoundedSizeCount() {
        assertEquals("Random.doubles(5, 3, 4) count", 5L, new Random(1).doubles(5, 3.0, 4.0).count());
    }

    public void testDoublesBoundedRangeValues() {
        assertTrue("Random.doubles(50, 3, 4) in [3,4)",
                new Random(1).doubles(50, 3.0, 4.0).allMatch(d -> d >= 3.0 && d < 4.0));
    }

    public void testDoublesBoundedOriginEqualsBoundThrows() {
        checkThrows("Random.doubles(10, 2, 2)", IllegalArgumentException.class,
                () -> new Random(1).doubles(10, 2.0, 2.0));
    }

    public void testDoublesBoundedOriginGreaterBoundThrows() {
        checkThrows("Random.doubles(10, 2, 1)", IllegalArgumentException.class,
                () -> new Random(1).doubles(10, 2.0, 1.0));
    }

    public void testDoublesBoundedNegativeSizeThrows() {
        checkThrows("Random.doubles(-1, 0, 1)", IllegalArgumentException.class,
                () -> new Random(1).doubles(-1, 0.0, 1.0));
    }

    public void testDoublesBoundedDeterministic() {
        assertTrue("Random.doubles(20, 0, 100) same seed equals",
                Arrays.equals(new Random(5).doubles(20, 0.0, 100.0).toArray(),
                        new Random(5).doubles(20, 0.0, 100.0).toArray()));
    }
}
