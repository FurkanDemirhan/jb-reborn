package com.jbr.selftest.tests;

import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;
import static com.jbr.selftest.JbrCheck.skip;

/** Self-tests for java.util.concurrent.atomic.AtomicLongArray (public API, Android 10 behaviour). */
public class AtomicAtomicLongArrayTests {

    public AtomicAtomicLongArrayTests() {
    }

    private static AtomicLongArray of(long... values) {
        return new AtomicLongArray(values);
    }

    private static void expect(String msg, Class<? extends Throwable> type, Runnable r) {
        boolean threw = false;
        try {
            r.run();
        } catch (Throwable t) {
            threw = true;
            if (!type.isInstance(t)) {
                fail(msg + ": wrong exception " + t.getClass().getName());
            }
        }
        if (!threw) {
            fail(msg + ": no exception, expected " + type.getSimpleName());
        }
    }

    private static void expectIndex(String msg, Runnable r) {
        expect(msg, IndexOutOfBoundsException.class, r);
    }

    // ---- constructors ----

    public void testConstructorLengthZeroInitialized() {
        AtomicLongArray a = new AtomicLongArray(3);
        assertEquals("length()", 3L, a.length());
        assertEquals("get(0) initial", 0L, a.get(0));
        assertEquals("get(1) initial", 0L, a.get(1));
        assertEquals("get(2) initial", 0L, a.get(2));
    }

    public void testConstructorFromArrayCopiesValues() {
        AtomicLongArray a = of(1L, -2L, Long.MAX_VALUE);
        assertEquals("length", 3L, a.length());
        assertEquals("copy 0", 1L, a.get(0));
        assertEquals("copy 1", -2L, a.get(1));
        assertEquals("copy 2", Long.MAX_VALUE, a.get(2));
    }

    public void testConstructorFromArrayClones() {
        long[] src = {1L, 2L};
        AtomicLongArray a = new AtomicLongArray(src);
        src[0] = 99L;
        assertEquals("source mutation not visible", 1L, a.get(0));
        a.set(1, 42L);
        assertEquals("array mutation not visible in source", 2L, src[1]);
    }

    public void testConstructorFromEmptyArray() {
        AtomicLongArray a = new AtomicLongArray(new long[0]);
        assertEquals("length", 0L, a.length());
        assertEquals("toString", "[]", a.toString());
    }

    public void testConstructorZeroLength() {
        AtomicLongArray a = new AtomicLongArray(0);
        assertEquals("length", 0L, a.length());
        expectIndex("get on empty", () -> a.get(0));
    }

    public void testConstructorNegativeLengthThrows() {
        expect("new AtomicLongArray(-1)", NegativeArraySizeException.class,
                () -> new AtomicLongArray(-1));
    }

    public void testConstructorNullArrayThrows() {
        expect("new AtomicLongArray((long[]) null)", NullPointerException.class,
                () -> new AtomicLongArray((long[]) null));
    }

    // ---- length ----

    public void testLengthUnchangedByWrites() {
        AtomicLongArray a = new AtomicLongArray(4);
        a.set(3, 7L);
        a.incrementAndGet(0);
        assertEquals("length after writes", 4L, a.length());
    }

    // ---- get / set ----

    public void testGetReturnsSetValue() {
        AtomicLongArray a = new AtomicLongArray(1);
        a.set(0, 123L);
        assertEquals("get after set", 123L, a.get(0));
    }

    public void testSetExtremeValues() {
        AtomicLongArray a = new AtomicLongArray(2);
        a.set(0, Long.MIN_VALUE);
        a.set(1, Long.MAX_VALUE);
        assertEquals("MIN", Long.MIN_VALUE, a.get(0));
        assertEquals("MAX", Long.MAX_VALUE, a.get(1));
    }

    public void testSetLastIndex() {
        AtomicLongArray a = new AtomicLongArray(3);
        a.set(2, 5L);
        assertEquals("last index", 5L, a.get(2));
    }

    public void testIndicesIndependent() {
        AtomicLongArray a = new AtomicLongArray(3);
        a.set(0, 1L);
        a.set(2, 3L);
        assertEquals("middle untouched", 0L, a.get(1));
        assertEquals("first", 1L, a.get(0));
        assertEquals("last", 3L, a.get(2));
    }

    public void testSetOverwrites() {
        AtomicLongArray a = new AtomicLongArray(1);
        a.set(0, 1L);
        a.set(0, -1L);
        assertEquals("overwrite", -1L, a.get(0));
    }

    public void testGetNegativeIndexThrows() {
        AtomicLongArray a = new AtomicLongArray(2);
        expectIndex("get(-1)", () -> a.get(-1));
    }

    public void testGetIndexEqualToLengthThrows() {
        AtomicLongArray a = new AtomicLongArray(2);
        expectIndex("get(2)", () -> a.get(2));
    }

    public void testSetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(2);
        expectIndex("set(-1)", () -> a.set(-1, 0L));
        expectIndex("set(2)", () -> a.set(2, 0L));
    }

    // ---- lazySet ----

    public void testLazySetVisibleToGet() {
        AtomicLongArray a = new AtomicLongArray(2);
        a.lazySet(1, 77L);
        assertEquals("lazySet then get", 77L, a.get(1));
    }

    public void testLazySetOverwrites() {
        AtomicLongArray a = of(5L);
        a.lazySet(0, 6L);
        assertEquals("lazySet overwrite", 6L, a.get(0));
    }

    public void testLazySetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("lazySet(1)", () -> a.lazySet(1, 0L));
    }

    // ---- getAndSet ----

    public void testGetAndSetReturnsPrevious() {
        AtomicLongArray a = of(10L);
        assertEquals("previous", 10L, a.getAndSet(0, 20L));
        assertEquals("new value", 20L, a.get(0));
    }

    public void testGetAndSetOnZero() {
        AtomicLongArray a = new AtomicLongArray(1);
        assertEquals("previous of unset", 0L, a.getAndSet(0, -5L));
        assertEquals("stored", -5L, a.get(0));
    }

    public void testGetAndSetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("getAndSet(1)", () -> a.getAndSet(1, 0L));
    }

    // ---- compareAndSet / weakCompareAndSet ----

    public void testCompareAndSetSuccess() {
        AtomicLongArray a = of(1L);
        assertTrue("CAS match", a.compareAndSet(0, 1L, 2L));
        assertEquals("CAS stored", 2L, a.get(0));
    }

    public void testCompareAndSetFailureKeepsValue() {
        AtomicLongArray a = of(1L);
        assertTrue("CAS mismatch returns false", !a.compareAndSet(0, 9L, 2L));
        assertEquals("value unchanged", 1L, a.get(0));
    }

    public void testCompareAndSetSameValue() {
        AtomicLongArray a = of(4L);
        assertTrue("CAS same value", a.compareAndSet(0, 4L, 4L));
        assertEquals("still 4", 4L, a.get(0));
    }

    public void testCompareAndSetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("CAS(1)", () -> a.compareAndSet(1, 0L, 1L));
    }

    public void testWeakCompareAndSetMismatchReturnsFalse() {
        AtomicLongArray a = of(1L);
        assertTrue("weak CAS mismatch", !a.weakCompareAndSet(0, 2L, 3L));
        assertEquals("value unchanged", 1L, a.get(0));
    }

    public void testWeakCompareAndSetMatchStoresValue() {
        AtomicLongArray a = of(1L);
        if (a.weakCompareAndSet(0, 1L, 5L)) {
            assertEquals("weak CAS stored", 5L, a.get(0));
        } else {
            skip("weakCompareAndSet failed spuriously (allowed by spec)");
        }
    }

    public void testWeakCompareAndSetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("weak CAS(1)", () -> a.weakCompareAndSet(1, 0L, 1L));
    }

    // ---- getAndIncrement / getAndDecrement ----

    public void testGetAndIncrementReturnsOld() {
        AtomicLongArray a = of(7L);
        assertEquals("old value", 7L, a.getAndIncrement(0));
        assertEquals("incremented", 8L, a.get(0));
    }

    public void testGetAndIncrementWrapsAtMax() {
        AtomicLongArray a = of(Long.MAX_VALUE);
        assertEquals("returns MAX", Long.MAX_VALUE, a.getAndIncrement(0));
        assertEquals("wrapped to MIN", Long.MIN_VALUE, a.get(0));
    }

    public void testGetAndIncrementOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("getAndIncrement(-1)", () -> a.getAndIncrement(-1));
    }

    public void testGetAndDecrementReturnsOld() {
        AtomicLongArray a = of(7L);
        assertEquals("old value", 7L, a.getAndDecrement(0));
        assertEquals("decremented", 6L, a.get(0));
    }

    public void testGetAndDecrementWrapsAtMin() {
        AtomicLongArray a = of(Long.MIN_VALUE);
        assertEquals("returns MIN", Long.MIN_VALUE, a.getAndDecrement(0));
        assertEquals("wrapped to MAX", Long.MAX_VALUE, a.get(0));
    }

    public void testGetAndDecrementOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("getAndDecrement(1)", () -> a.getAndDecrement(1));
    }

    // ---- getAndAdd ----

    public void testGetAndAddReturnsOld() {
        AtomicLongArray a = of(10L);
        assertEquals("old value", 10L, a.getAndAdd(0, 5L));
        assertEquals("sum", 15L, a.get(0));
    }

    public void testGetAndAddNegativeDelta() {
        AtomicLongArray a = of(10L);
        assertEquals("old value", 10L, a.getAndAdd(0, -3L));
        assertEquals("difference", 7L, a.get(0));
    }

    public void testGetAndAddZero() {
        AtomicLongArray a = of(10L);
        assertEquals("old value", 10L, a.getAndAdd(0, 0L));
        assertEquals("unchanged", 10L, a.get(0));
    }

    public void testGetAndAddOverflowWraps() {
        AtomicLongArray a = of(Long.MAX_VALUE);
        assertEquals("returns MAX", Long.MAX_VALUE, a.getAndAdd(0, 1L));
        assertEquals("wrapped", Long.MIN_VALUE, a.get(0));
    }

    public void testGetAndAddOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("getAndAdd(1)", () -> a.getAndAdd(1, 1L));
    }

    // ---- incrementAndGet / decrementAndGet ----

    public void testIncrementAndGetReturnsNew() {
        AtomicLongArray a = of(-1L);
        assertEquals("new value", 0L, a.incrementAndGet(0));
        assertEquals("stored", 0L, a.get(0));
    }

    public void testIncrementAndGetWrapsAtMax() {
        AtomicLongArray a = of(Long.MAX_VALUE);
        assertEquals("wrapped", Long.MIN_VALUE, a.incrementAndGet(0));
    }

    public void testIncrementAndGetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("incrementAndGet(1)", () -> a.incrementAndGet(1));
    }

    public void testDecrementAndGetReturnsNew() {
        AtomicLongArray a = of(1L);
        assertEquals("new value", 0L, a.decrementAndGet(0));
        assertEquals("stored", 0L, a.get(0));
    }

    public void testDecrementAndGetWrapsAtMin() {
        AtomicLongArray a = of(Long.MIN_VALUE);
        assertEquals("wrapped", Long.MAX_VALUE, a.decrementAndGet(0));
    }

    public void testDecrementAndGetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("decrementAndGet(-1)", () -> a.decrementAndGet(-1));
    }

    // ---- addAndGet ----

    public void testAddAndGetReturnsNew() {
        AtomicLongArray a = of(1L);
        assertEquals("sum", 6L, a.addAndGet(0, 5L));
        assertEquals("stored", 6L, a.get(0));
    }

    public void testAddAndGetNegative() {
        AtomicLongArray a = of(1L);
        assertEquals("difference", -4L, a.addAndGet(0, -5L));
    }

    public void testAddAndGetZero() {
        AtomicLongArray a = of(9L);
        assertEquals("unchanged", 9L, a.addAndGet(0, 0L));
    }

    public void testAddAndGetOverflow() {
        AtomicLongArray a = of(Long.MAX_VALUE);
        assertEquals("wrapped", Long.MIN_VALUE, a.addAndGet(0, 1L));
    }

    public void testAddAndGetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("addAndGet(1)", () -> a.addAndGet(1, 1L));
    }

    // ---- toString ----

    public void testToStringEmpty() {
        assertEquals("empty", "[]", new AtomicLongArray(0).toString());
    }

    public void testToStringSingle() {
        assertEquals("single", "[5]", of(5L).toString());
    }

    public void testToStringMultiple() {
        assertEquals("multiple", "[1, 2, 3]", of(1L, 2L, 3L).toString());
    }

    public void testToStringReflectsUpdates() {
        AtomicLongArray a = of(1L, 2L);
        a.set(0, -1L);
        a.incrementAndGet(1);
        assertEquals("after updates", "[-1, 3]", a.toString());
    }

    public void testToStringExtremes() {
        String s = of(Long.MIN_VALUE, Long.MAX_VALUE).toString();
        assertTrue("contains MIN", s.indexOf(String.valueOf(Long.MIN_VALUE)) >= 0);
        assertTrue("contains MAX", s.indexOf(String.valueOf(Long.MAX_VALUE)) >= 0);
        assertEquals("separator", "[", s.substring(0, 1));
    }

    // ---- Java 8 update methods (jbr-real) ----

    public void testGetAndUpdateReturnsPrevious() {
        AtomicLongArray a = of(5L);
        assertEquals("previous", 5L, a.getAndUpdate(0, x -> x + 1));
        assertEquals("stored", 6L, a.get(0));
    }

    public void testUpdateAndGetReturnsNew() {
        AtomicLongArray a = of(5L);
        assertEquals("new", 6L, a.updateAndGet(0, x -> x + 1));
        assertEquals("stored", 6L, a.get(0));
    }

    public void testGetAndUpdateIdentity() {
        AtomicLongArray a = of(42L);
        assertEquals("previous", 42L, a.getAndUpdate(0, x -> x));
        assertEquals("unchanged", 42L, a.get(0));
    }

    public void testUpdateAndGetMax() {
        AtomicLongArray a = of(3L);
        assertEquals("max of 3,10", 10L, a.updateAndGet(0, x -> Math.max(x, 10L)));
        assertEquals("kept max", 10L, a.updateAndGet(0, x -> Math.max(x, 10L)));
    }

    public void testUpdateAndGetAffectsOnlyGivenIndex() {
        AtomicLongArray a = of(1L, 2L);
        a.updateAndGet(0, x -> x * 10);
        assertEquals("index 0", 10L, a.get(0));
        assertEquals("index 1", 2L, a.get(1));
    }

    public void testGetAndAccumulateReturnsPrevious() {
        AtomicLongArray a = of(5L);
        assertEquals("previous", 5L, a.getAndAccumulate(0, 3L, (x, y) -> x + y));
        assertEquals("stored", 8L, a.get(0));
    }

    public void testAccumulateAndGetReturnsNew() {
        AtomicLongArray a = of(5L);
        assertEquals("new", 8L, a.accumulateAndGet(0, 3L, (x, y) -> x + y));
        assertEquals("stored", 8L, a.get(0));
    }

    public void testAccumulateAndGetMultiply() {
        AtomicLongArray a = of(5L);
        assertEquals("product", 20L, a.accumulateAndGet(0, 4L, (x, y) -> x * y));
    }

    public void testGetAndAccumulateArgumentOrder() {
        AtomicLongArray a = of(10L);
        assertEquals("previous", 10L, a.getAndAccumulate(0, 3L, (x, y) -> x - y));
        assertEquals("10 - 3", 7L, a.get(0));
    }

    public void testUpdateAndGetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("updateAndGet(1)", () -> a.updateAndGet(1, x -> x));
    }

    public void testGetAndUpdateOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("getAndUpdate(-1)", () -> a.getAndUpdate(-1, x -> x));
    }

    public void testAccumulateAndGetOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("accumulateAndGet(1)", () -> a.accumulateAndGet(1, 0L, (x, y) -> x));
    }

    public void testGetAndAccumulateOutOfBoundsThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        expectIndex("getAndAccumulate(-1)", () -> a.getAndAccumulate(-1, 0L, (x, y) -> x));
    }

    public void testUpdateAndGetNullFunctionThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        LongUnaryOperator f = null;
        expect("updateAndGet null", NullPointerException.class, () -> a.updateAndGet(0, f));
    }

    public void testGetAndUpdateNullFunctionThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        LongUnaryOperator f = null;
        expect("getAndUpdate null", NullPointerException.class, () -> a.getAndUpdate(0, f));
    }

    public void testAccumulateAndGetNullFunctionThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        LongBinaryOperator f = null;
        expect("accumulateAndGet null", NullPointerException.class, () -> a.accumulateAndGet(0, 1L, f));
    }

    public void testGetAndAccumulateNullFunctionThrows() {
        AtomicLongArray a = new AtomicLongArray(1);
        LongBinaryOperator f = null;
        expect("getAndAccumulate null", NullPointerException.class, () -> a.getAndAccumulate(0, 1L, f));
    }
}
