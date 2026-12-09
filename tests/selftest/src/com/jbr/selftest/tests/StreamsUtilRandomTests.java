package com.jbr.selftest.tests;

import java.util.Arrays;
import java.util.Random;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * Self-tests for the API 24+ stream methods of {@link java.util.Random}.
 * The oracle is the documented Java 8 / Android 10 behaviour, not the values
 * of any particular implementation.
 */
public class StreamsUtilRandomTests {

    private static final long SEED = 0x1234abcdL;

    private static int[] take(IntStream s, int n) {
        return s.limit(n).toArray();
    }

    private static long[] take(LongStream s, int n) {
        return s.limit(n).toArray();
    }

    private static double[] take(DoubleStream s, int n) {
        return s.limit(n).toArray();
    }

    private static void assertAllInRange(String msg, int[] values, int lo, int hi) {
        for (int v : values) {
            assertTrue(msg + " value " + v, v >= lo && v < hi);
        }
    }

    private static void assertAllInRange(String msg, long[] values, long lo, long hi) {
        for (long v : values) {
            assertTrue(msg + " value " + v, v >= lo && v < hi);
        }
    }

    private static void assertAllInRange(String msg, double[] values, double lo, double hi) {
        for (double v : values) {
            assertTrue(msg + " value " + v, v >= lo && v < hi);
        }
    }

    private static void assertHasNegativeAndNonNegative(String msg, int[] values) {
        boolean negative = false;
        boolean nonNegative = false;
        for (int v : values) {
            if (v < 0) {
                negative = true;
            } else {
                nonNegative = true;
            }
        }
        assertTrue(msg + " has a negative value", negative);
        assertTrue(msg + " has a non-negative value", nonNegative);
    }

    private static void assertHasNegativeAndNonNegative(String msg, long[] values) {
        boolean negative = false;
        boolean nonNegative = false;
        for (long v : values) {
            if (v < 0) {
                negative = true;
            } else {
                nonNegative = true;
            }
        }
        assertTrue(msg + " has a negative value", negative);
        assertTrue(msg + " has a non-negative value", nonNegative);
    }

    // ---------------------------------------------------------------- nextInt

    public void testNextIntSameSeedSameSequence() {
        int[] a = new int[50];
        int[] b = new int[50];
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < a.length; i++) {
            a[i] = ra.nextInt();
            b[i] = rb.nextInt();
        }
        assertTrue("nextInt same seed same sequence", Arrays.equals(a, b));
    }

    public void testNextIntDifferentSeedsDiffer() {
        Random ra = new Random(1L);
        Random rb = new Random(2L);
        boolean differs = false;
        for (int i = 0; i < 20; i++) {
            if (ra.nextInt() != rb.nextInt()) {
                differs = true;
            }
        }
        assertTrue("nextInt different seeds differ", differs);
    }

    public void testNextIntHasNegativeAndNonNegativeValues() {
        Random r = new Random(SEED);
        int[] values = new int[200];
        for (int i = 0; i < values.length; i++) {
            values[i] = r.nextInt();
        }
        assertHasNegativeAndNonNegative("nextInt", values);
    }

    public void testNextIntBoundOneAlwaysZero() {
        Random r = new Random(SEED);
        for (int i = 0; i < 50; i++) {
            assertEquals("nextInt(1)", 0L, (long) r.nextInt(1));
        }
    }

    public void testNextIntPowerOfTwoBounds() {
        int[] bounds = {2, 4, 8, 16, 1024};
        for (int bound : bounds) {
            Random r = new Random(SEED + bound);
            for (int i = 0; i < 100; i++) {
                int v = r.nextInt(bound);
                assertTrue("nextInt(" + bound + ") value " + v, v >= 0 && v < bound);
            }
        }
    }

    public void testNextIntNonPowerOfTwoBounds() {
        int[] bounds = {3, 5, 7, 10, 1000};
        for (int bound : bounds) {
            Random r = new Random(SEED + bound);
            for (int i = 0; i < 100; i++) {
                int v = r.nextInt(bound);
                assertTrue("nextInt(" + bound + ") value " + v, v >= 0 && v < bound);
            }
        }
    }

    public void testNextIntLargeBoundInRange() {
        Random r = new Random(SEED);
        for (int i = 0; i < 500; i++) {
            int v = r.nextInt(Integer.MAX_VALUE);
            assertTrue("nextInt(MAX_VALUE) value " + v, v >= 0 && v < Integer.MAX_VALUE);
        }
    }

    public void testNextIntZeroThrows() {
        assertThrows("nextInt(0)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).nextInt(0);
            }
        });
    }

    public void testNextIntNegativeThrows() {
        assertThrows("nextInt(-1)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).nextInt(-1);
            }
        });
    }

    public void testNextIntBoundSameSeedSameSequence() {
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < 50; i++) {
            assertEquals("nextInt(7) same seed", (long) ra.nextInt(7), (long) rb.nextInt(7));
        }
    }

    // --------------------------------------------------------------- nextLong

    public void testNextLongSameSeedSameSequence() {
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < 50; i++) {
            assertEquals("nextLong same seed", ra.nextLong(), rb.nextLong());
        }
    }

    public void testNextLongEqualsTwoNextInts() {
        Random ra = new Random(99L);
        Random rb = new Random(99L);
        long actual = ra.nextLong();
        long expected = ((long) rb.nextInt() << 32) + rb.nextInt();
        assertEquals("nextLong equals two nextInt calls", expected, actual);
    }

    public void testNextLongHasNegativeAndNonNegativeValues() {
        Random r = new Random(SEED);
        long[] values = new long[200];
        for (int i = 0; i < values.length; i++) {
            values[i] = r.nextLong();
        }
        assertHasNegativeAndNonNegative("nextLong", values);
    }

    public void testNextLongDifferentSeedsDiffer() {
        Random ra = new Random(1L);
        Random rb = new Random(2L);
        boolean differs = false;
        for (int i = 0; i < 20; i++) {
            if (ra.nextLong() != rb.nextLong()) {
                differs = true;
            }
        }
        assertTrue("nextLong different seeds differ", differs);
    }

    // ------------------------------------------------------------ nextBoolean

    public void testNextBooleanSameSeedSameSequence() {
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < 100; i++) {
            assertEquals("nextBoolean same seed", ra.nextBoolean(), rb.nextBoolean());
        }
    }

    public void testNextBooleanProducesBothValues() {
        Random r = new Random(SEED);
        boolean seenTrue = false;
        boolean seenFalse = false;
        for (int i = 0; i < 100; i++) {
            if (r.nextBoolean()) {
                seenTrue = true;
            } else {
                seenFalse = true;
            }
        }
        assertTrue("nextBoolean produced true", seenTrue);
        assertTrue("nextBoolean produced false", seenFalse);
    }

    // -------------------------------------------------------------- nextBytes

    public void testNextBytesEmptyArray() {
        byte[] bytes = new byte[0];
        new Random(SEED).nextBytes(bytes);
        assertEquals("nextBytes empty length", 0L, (long) bytes.length);
    }

    public void testNextBytesSameSeedSameBytes() {
        byte[] a = new byte[32];
        byte[] b = new byte[32];
        new Random(SEED).nextBytes(a);
        new Random(SEED).nextBytes(b);
        assertTrue("nextBytes same seed same bytes", Arrays.equals(a, b));
    }

    public void testNextBytesFillsWholeArray() {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, (byte) 0x5A);
        new Random(SEED).nextBytes(bytes);
        int changed = 0;
        for (byte b : bytes) {
            if (b != (byte) 0x5A) {
                changed++;
            }
        }
        assertTrue("nextBytes changed at least one byte", changed > 0);
    }

    public void testNextBytesDifferentSeedsDiffer() {
        byte[] a = new byte[32];
        byte[] b = new byte[32];
        new Random(1L).nextBytes(a);
        new Random(2L).nextBytes(b);
        assertFalse("nextBytes different seeds differ", Arrays.equals(a, b));
    }

    // ------------------------------------------------------------- nextDouble

    public void testNextDoubleInUnitInterval() {
        Random r = new Random(SEED);
        for (int i = 0; i < 1000; i++) {
            double v = r.nextDouble();
            assertTrue("nextDouble in [0,1) value " + v, v >= 0.0 && v < 1.0);
        }
    }

    public void testNextDoubleSameSeedSameSequence() {
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < 100; i++) {
            assertEquals("nextDouble same seed bits",
                    Double.doubleToLongBits(ra.nextDouble()),
                    Double.doubleToLongBits(rb.nextDouble()));
        }
    }

    public void testNextDoubleNeverReturnsOne() {
        Random r = new Random(SEED);
        for (int i = 0; i < 1000; i++) {
            assertTrue("nextDouble is less than 1.0", r.nextDouble() < 1.0);
        }
    }

    public void testNextDoubleDifferentSeedsDiffer() {
        Random ra = new Random(1L);
        Random rb = new Random(2L);
        boolean differs = false;
        for (int i = 0; i < 20; i++) {
            if (Double.doubleToLongBits(ra.nextDouble())
                    != Double.doubleToLongBits(rb.nextDouble())) {
                differs = true;
            }
        }
        assertTrue("nextDouble different seeds differ", differs);
    }

    // -------------------------------------------------------------- nextFloat

    public void testNextFloatInUnitInterval() {
        Random r = new Random(SEED);
        for (int i = 0; i < 1000; i++) {
            float v = r.nextFloat();
            assertTrue("nextFloat in [0,1) value " + v, v >= 0.0f && v < 1.0f);
        }
    }

    public void testNextFloatSameSeedSameSequence() {
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < 100; i++) {
            assertEquals("nextFloat same seed",
                    (long) Float.floatToIntBits(ra.nextFloat()),
                    (long) Float.floatToIntBits(rb.nextFloat()));
        }
    }

    public void testNextFloatNeverReturnsOne() {
        Random r = new Random(SEED);
        for (int i = 0; i < 1000; i++) {
            assertTrue("nextFloat is less than 1.0", r.nextFloat() < 1.0f);
        }
    }

    public void testNextFloatDifferentSeedsDiffer() {
        Random ra = new Random(1L);
        Random rb = new Random(2L);
        boolean differs = false;
        for (int i = 0; i < 20; i++) {
            if (Float.floatToIntBits(ra.nextFloat())
                    != Float.floatToIntBits(rb.nextFloat())) {
                differs = true;
            }
        }
        assertTrue("nextFloat different seeds differ", differs);
    }

    // ----------------------------------------------------------- nextGaussian

    public void testNextGaussianSameSeedSameSequence() {
        Random ra = new Random(SEED);
        Random rb = new Random(SEED);
        for (int i = 0; i < 50; i++) {
            assertEquals("nextGaussian same seed bits",
                    Double.doubleToLongBits(ra.nextGaussian()),
                    Double.doubleToLongBits(rb.nextGaussian()));
        }
    }

    public void testNextGaussianFinite() {
        Random r = new Random(SEED);
        for (int i = 0; i < 200; i++) {
            double v = r.nextGaussian();
            assertFalse("nextGaussian is not NaN", Double.isNaN(v));
            assertFalse("nextGaussian is finite", Double.isInfinite(v));
        }
    }

    public void testNextGaussianProducesBothSigns() {
        Random r = new Random(SEED);
        boolean negative = false;
        boolean positive = false;
        for (int i = 0; i < 200; i++) {
            double v = r.nextGaussian();
            if (v < 0.0) {
                negative = true;
            } else if (v > 0.0) {
                positive = true;
            }
        }
        assertTrue("nextGaussian produced a negative value", negative);
        assertTrue("nextGaussian produced a positive value", positive);
    }

    public void testNextGaussianDifferentSeedsDiffer() {
        Random ra = new Random(1L);
        Random rb = new Random(2L);
        boolean differs = false;
        for (int i = 0; i < 20; i++) {
            if (Double.doubleToLongBits(ra.nextGaussian())
                    != Double.doubleToLongBits(rb.nextGaussian())) {
                differs = true;
            }
        }
        assertTrue("nextGaussian different seeds differ", differs);
    }

    // --------------------------------------------------------------- setSeed

    public void testSetSeedReproducesIntSequence() {
        Random r = new Random(1L);
        r.nextInt();
        r.nextInt();
        r.setSeed(SEED);
        Random fresh = new Random(SEED);
        for (int i = 0; i < 20; i++) {
            assertEquals("setSeed reproduces nextInt", (long) fresh.nextInt(), (long) r.nextInt());
        }
    }

    public void testSetSeedReproducesLongSequence() {
        Random r = new Random(1L);
        r.nextLong();
        r.setSeed(SEED);
        Random fresh = new Random(SEED);
        for (int i = 0; i < 20; i++) {
            assertEquals("setSeed reproduces nextLong", fresh.nextLong(), r.nextLong());
        }
    }

    public void testSetSeedReproducesGaussianSequence() {
        Random r = new Random(1L);
        r.nextGaussian();
        r.setSeed(SEED);
        Random fresh = new Random(SEED);
        for (int i = 0; i < 20; i++) {
            assertEquals("setSeed reproduces nextGaussian",
                    Double.doubleToLongBits(fresh.nextGaussian()),
                    Double.doubleToLongBits(r.nextGaussian()));
        }
    }

    public void testSetSeedResetsGaussianCache() {
        Random r = new Random(SEED);
        r.nextGaussian();
        r.setSeed(SEED);
        Random fresh = new Random(SEED);
        assertEquals("setSeed resets cached Gaussian",
                Double.doubleToLongBits(fresh.nextGaussian()),
                Double.doubleToLongBits(r.nextGaussian()));
    }

    // ----------------------------------------------------------------- ints()

    public void testIntsUnlimitedStreamIsInfinite() {
        assertEquals("ints() limit count", 50L, new Random(SEED).ints().limit(50).count());
    }

    public void testIntsUnlimitedSameSeedSameValues() {
        assertTrue("ints() same seed same values",
                Arrays.equals(take(new Random(SEED).ints(), 50),
                        take(new Random(SEED).ints(), 50)));
    }

    public void testIntsSizeExact() {
        int[] values = new Random(SEED).ints(7).toArray();
        assertEquals("ints(7) length", 7L, (long) values.length);
    }

    public void testIntsSizeZeroEmpty() {
        int[] values = new Random(SEED).ints(0).toArray();
        assertEquals("ints(0) length", 0L, (long) values.length);
    }

    public void testIntsNegativeSizeThrows() {
        assertThrows("ints(-1)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).ints(-1);
            }
        });
    }

    public void testIntsOriginBoundInRange() {
        int[] values = take(new Random(SEED).ints(-10, 10), 500);
        assertAllInRange("ints(-10,10)", values, -10, 10);
    }

    public void testIntsOriginBoundSingleValue() {
        int[] values = take(new Random(SEED).ints(0, 1), 100);
        assertAllInRange("ints(0,1)", values, 0, 1);
    }

    public void testIntsOriginEqualBoundThrows() {
        assertThrows("ints(5,5)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).ints(5, 5);
            }
        });
    }

    public void testIntsOriginGreaterBoundThrows() {
        assertThrows("ints(6,5)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).ints(6, 5);
            }
        });
    }

    public void testIntsSizeOriginBoundExact() {
        int[] values = new Random(SEED).ints(9, -3, 4).toArray();
        assertEquals("ints(9,-3,4) length", 9L, (long) values.length);
        assertAllInRange("ints(9,-3,4)", values, -3, 4);
    }

    public void testIntsSizeOriginBoundNegativeSizeThrows() {
        assertThrows("ints(-1,0,10)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).ints(-1, 0, 10);
            }
        });
    }

    public void testIntsOverflowRangeExcludesMaxValue() {
        int[] values = take(new Random(SEED).ints(Integer.MIN_VALUE, Integer.MAX_VALUE), 1000);
        for (int v : values) {
            assertTrue("ints(MIN,MAX) excludes MAX_VALUE", v != Integer.MAX_VALUE);
        }
    }

    public void testIntsStreamIsSequential() {
        assertFalse("ints() is sequential", new Random(SEED).ints().isParallel());
    }

    public void testIntsDifferentSeedsDiffer() {
        assertFalse("ints() different seeds differ",
                Arrays.equals(take(new Random(1L).ints(), 50),
                        take(new Random(2L).ints(), 50)));
    }

    // ---------------------------------------------------------------- longs()

    public void testLongsUnlimitedStreamIsInfinite() {
        assertEquals("longs() limit count", 50L, new Random(SEED).longs().limit(50).count());
    }

    public void testLongsUnlimitedSameSeedSameValues() {
        assertTrue("longs() same seed same values",
                Arrays.equals(take(new Random(SEED).longs(), 50),
                        take(new Random(SEED).longs(), 50)));
    }

    public void testLongsSizeExact() {
        long[] values = new Random(SEED).longs(7).toArray();
        assertEquals("longs(7) length", 7L, (long) values.length);
    }

    public void testLongsSizeZeroEmpty() {
        long[] values = new Random(SEED).longs(0).toArray();
        assertEquals("longs(0) length", 0L, (long) values.length);
    }

    public void testLongsNegativeSizeThrows() {
        assertThrows("longs(-1)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).longs(-1);
            }
        });
    }

    public void testLongsOriginBoundInRange() {
        long[] values = take(new Random(SEED).longs(-10L, 10L), 500);
        assertAllInRange("longs(-10,10)", values, -10L, 10L);
    }

    public void testLongsOriginEqualBoundThrows() {
        assertThrows("longs(5,5)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).longs(5L, 5L);
            }
        });
    }

    public void testLongsOriginGreaterBoundThrows() {
        assertThrows("longs(6,5)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).longs(6L, 5L);
            }
        });
    }

    public void testLongsPowerOfTwoRange() {
        long[] values = take(new Random(SEED).longs(0L, 16L), 500);
        assertAllInRange("longs(0,16)", values, 0L, 16L);
    }

    public void testLongsSizeOriginBoundExact() {
        long[] values = new Random(SEED).longs(9, -3L, 4L).toArray();
        assertEquals("longs(9,-3,4) length", 9L, (long) values.length);
        assertAllInRange("longs(9,-3,4)", values, -3L, 4L);
    }

    public void testLongsSizeOriginBoundNegativeSizeThrows() {
        assertThrows("longs(-1,0,10)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).longs(-1, 0L, 10L);
            }
        });
    }

    public void testLongsOverflowRangeExcludesMaxValue() {
        long[] values = take(new Random(SEED).longs(Long.MIN_VALUE, Long.MAX_VALUE), 1000);
        for (long v : values) {
            assertTrue("longs(MIN,MAX) excludes MAX_VALUE", v != Long.MAX_VALUE);
        }
    }

    public void testLongsDifferentSeedsDiffer() {
        assertFalse("longs() different seeds differ",
                Arrays.equals(take(new Random(1L).longs(), 50),
                        take(new Random(2L).longs(), 50)));
    }

    // -------------------------------------------------------------- doubles()

    public void testDoublesUnlimitedStreamIsInfinite() {
        assertEquals("doubles() limit count", 50L, new Random(SEED).doubles().limit(50).count());
    }

    public void testDoublesUnlimitedSameSeedSameValues() {
        assertTrue("doubles() same seed same values",
                Arrays.equals(take(new Random(SEED).doubles(), 50),
                        take(new Random(SEED).doubles(), 50)));
    }

    public void testDoublesSizeExact() {
        double[] values = new Random(SEED).doubles(7).toArray();
        assertEquals("doubles(7) length", 7L, (long) values.length);
    }

    public void testDoublesSizeZeroEmpty() {
        double[] values = new Random(SEED).doubles(0).toArray();
        assertEquals("doubles(0) length", 0L, (long) values.length);
    }

    public void testDoublesNegativeSizeThrows() {
        assertThrows("doubles(-1)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).doubles(-1);
            }
        });
    }

    public void testDoublesOriginBoundInRange() {
        double[] values = take(new Random(SEED).doubles(-2.5, 3.5), 500);
        assertAllInRange("doubles(-2.5,3.5)", values, -2.5, 3.5);
    }

    public void testDoublesOriginBoundTinyRange() {
        double[] values = take(new Random(SEED).doubles(1.0, 1.0000001), 500);
        assertAllInRange("doubles(1.0,1.0000001)", values, 1.0, 1.0000001);
    }

    public void testDoublesOriginEqualBoundThrows() {
        assertThrows("doubles(2.0,2.0)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).doubles(2.0, 2.0);
            }
        });
    }

    public void testDoublesOriginGreaterBoundThrows() {
        assertThrows("doubles(3.0,2.0)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).doubles(3.0, 2.0);
            }
        });
    }

    public void testDoublesSizeOriginBoundExact() {
        double[] values = new Random(SEED).doubles(9, -0.5, 0.5).toArray();
        assertEquals("doubles(9,-0.5,0.5) length", 9L, (long) values.length);
        assertAllInRange("doubles(9,-0.5,0.5)", values, -0.5, 0.5);
    }

    public void testDoublesSizeOriginBoundNegativeSizeThrows() {
        assertThrows("doubles(-1,0,10)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new Random(1L).doubles(-1, 0.0, 10.0);
            }
        });
    }

    public void testDoublesDifferentSeedsDiffer() {
        assertFalse("doubles() different seeds differ",
                Arrays.equals(take(new Random(1L).doubles(), 50),
                        take(new Random(2L).doubles(), 50)));
    }

    public void testRandomStreamsAreNotNull() {
        Random r = new Random(SEED);
        assertNotNull("ints()", r.ints());
        assertNotNull("longs()", r.longs());
        assertNotNull("doubles()", r.doubles());
    }
}
