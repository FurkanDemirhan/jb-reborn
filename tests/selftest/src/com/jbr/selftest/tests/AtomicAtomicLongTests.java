package com.jbr.selftest.tests;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

import static com.jbr.selftest.JbrCheck.*;

/** Self-tests for {@link AtomicLong} (java.util.concurrent.atomic). */
public class AtomicAtomicLongTests {

    private static void runConcurrently(int threads, Runnable task) throws InterruptedException {
        Thread[] ts = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            ts[i] = new Thread(task);
        }
        for (Thread t : ts) {
            t.start();
        }
        for (Thread t : ts) {
            t.join();
        }
    }

    // ---------------------------------------------------------------- construction / get / set

    public void testDefaultConstructorIsZero() {
        AtomicLong a = new AtomicLong();
        assertEquals("new AtomicLong().get() is 0", 0L, a.get());
    }

    public void testConstructorInitialValue() {
        AtomicLong a = new AtomicLong(42L);
        assertEquals("AtomicLong(42).get()", 42L, a.get());
    }

    public void testConstructorNegativeValue() {
        AtomicLong a = new AtomicLong(-7L);
        assertEquals("AtomicLong(-7).get()", -7L, a.get());
    }

    public void testConstructorMaxValue() {
        AtomicLong a = new AtomicLong(Long.MAX_VALUE);
        assertEquals("AtomicLong(MAX).get()", Long.MAX_VALUE, a.get());
    }

    public void testConstructorMinValue() {
        AtomicLong a = new AtomicLong(Long.MIN_VALUE);
        assertEquals("AtomicLong(MIN).get()", Long.MIN_VALUE, a.get());
    }

    public void testSetThenGet() {
        AtomicLong a = new AtomicLong();
        a.set(123L);
        assertEquals("set/get round-trip", 123L, a.get());
    }

    public void testSetOverwritesPrevious() {
        AtomicLong a = new AtomicLong(1L);
        a.set(2L);
        a.set(3L);
        assertEquals("set keeps last value", 3L, a.get());
    }

    public void testSetNegative() {
        AtomicLong a = new AtomicLong();
        a.set(-99L);
        assertEquals("set negative", -99L, a.get());
    }

    public void testSetMinMax() {
        AtomicLong a = new AtomicLong();
        a.set(Long.MIN_VALUE);
        assertEquals("set MIN", Long.MIN_VALUE, a.get());
        a.set(Long.MAX_VALUE);
        assertEquals("set MAX", Long.MAX_VALUE, a.get());
    }

    public void testLazySetVisibleToGet() {
        AtomicLong a = new AtomicLong();
        a.lazySet(88L);
        assertEquals("lazySet then get", 88L, a.get());
    }

    public void testLazySetOverwrites() {
        AtomicLong a = new AtomicLong(5L);
        a.lazySet(6L);
        assertEquals("lazySet overwrites", 6L, a.get());
    }

    // ---------------------------------------------------------------- getAndSet

    public void testGetAndSetReturnsPrevious() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndSet returns old", 10L, a.getAndSet(20L));
    }

    public void testGetAndSetStoresNew() {
        AtomicLong a = new AtomicLong(10L);
        a.getAndSet(20L);
        assertEquals("getAndSet stores new", 20L, a.get());
    }

    public void testGetAndSetOnEmptyReturnsZero() {
        AtomicLong a = new AtomicLong();
        assertEquals("getAndSet on empty returns 0", 0L, a.getAndSet(1L));
    }

    public void testGetAndSetSameValue() {
        AtomicLong a = new AtomicLong(4L);
        assertEquals("getAndSet same returns old", 4L, a.getAndSet(4L));
        assertEquals("getAndSet same keeps value", 4L, a.get());
    }

    public void testGetAndSetNegative() {
        AtomicLong a = new AtomicLong(3L);
        assertEquals("getAndSet to negative returns old", 3L, a.getAndSet(-3L));
        assertEquals("getAndSet to negative stores", -3L, a.get());
    }

    // ---------------------------------------------------------------- compareAndSet / weak

    public void testCompareAndSetSuccess() {
        AtomicLong a = new AtomicLong(1L);
        assertTrue("CAS matching expected succeeds", a.compareAndSet(1L, 2L));
        assertEquals("CAS success updates value", 2L, a.get());
    }

    public void testCompareAndSetWrongExpectedFails() {
        AtomicLong a = new AtomicLong(1L);
        assertFalse("CAS wrong expected fails", a.compareAndSet(9L, 2L));
    }

    public void testCompareAndSetFailureLeavesValue() {
        AtomicLong a = new AtomicLong(1L);
        a.compareAndSet(9L, 2L);
        assertEquals("CAS failure leaves value", 1L, a.get());
    }

    public void testCompareAndSetSameValue() {
        AtomicLong a = new AtomicLong(5L);
        assertTrue("CAS 5->5 succeeds", a.compareAndSet(5L, 5L));
        assertEquals("CAS 5->5 keeps value", 5L, a.get());
    }

    public void testCompareAndSetZeroToZero() {
        AtomicLong a = new AtomicLong();
        assertTrue("CAS 0->0 succeeds", a.compareAndSet(0L, 0L));
    }

    public void testCompareAndSetMax() {
        AtomicLong a = new AtomicLong(Long.MAX_VALUE);
        assertTrue("CAS MAX->0 succeeds", a.compareAndSet(Long.MAX_VALUE, 0L));
        assertEquals("CAS MAX->0 value", 0L, a.get());
    }

    public void testCompareAndSetMin() {
        AtomicLong a = new AtomicLong(Long.MIN_VALUE);
        assertTrue("CAS MIN->MAX succeeds", a.compareAndSet(Long.MIN_VALUE, Long.MAX_VALUE));
        assertEquals("CAS MIN->MAX value", Long.MAX_VALUE, a.get());
    }

    public void testWeakCompareAndSetWrongExpectedFails() {
        AtomicLong a = new AtomicLong(1L);
        assertFalse("weak CAS wrong expected fails", a.weakCompareAndSet(2L, 3L));
        assertEquals("weak CAS failure leaves value", 1L, a.get());
    }

    public void testWeakCompareAndSetEventuallySucceeds() {
        AtomicLong a = new AtomicLong(0L);
        while (!a.weakCompareAndSet(0L, 5L)) {
            // may fail spuriously; retry until it succeeds
        }
        assertEquals("weak CAS eventually updates", 5L, a.get());
    }

    // ---------------------------------------------------------------- increments / decrements

    public void testGetAndIncrementReturnsPrevious() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndIncrement returns old", 10L, a.getAndIncrement());
    }

    public void testGetAndIncrementUpdates() {
        AtomicLong a = new AtomicLong(10L);
        a.getAndIncrement();
        assertEquals("getAndIncrement increments", 11L, a.get());
    }

    public void testGetAndIncrementWrapsAtMax() {
        AtomicLong a = new AtomicLong(Long.MAX_VALUE);
        assertEquals("getAndIncrement at MAX returns MAX", Long.MAX_VALUE, a.getAndIncrement());
        assertEquals("getAndIncrement at MAX wraps to MIN", Long.MIN_VALUE, a.get());
    }

    public void testIncrementAndGetReturnsNext() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("incrementAndGet returns new", 11L, a.incrementAndGet());
    }

    public void testIncrementAndGetWrapsAtMax() {
        AtomicLong a = new AtomicLong(Long.MAX_VALUE);
        assertEquals("incrementAndGet at MAX wraps to MIN", Long.MIN_VALUE, a.incrementAndGet());
        assertEquals("incrementAndGet at MAX value", Long.MIN_VALUE, a.get());
    }

    public void testGetAndDecrementReturnsPrevious() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndDecrement returns old", 10L, a.getAndDecrement());
        assertEquals("getAndDecrement decrements", 9L, a.get());
    }

    public void testGetAndDecrementWrapsAtMin() {
        AtomicLong a = new AtomicLong(Long.MIN_VALUE);
        assertEquals("getAndDecrement at MIN returns MIN", Long.MIN_VALUE, a.getAndDecrement());
        assertEquals("getAndDecrement at MIN wraps to MAX", Long.MAX_VALUE, a.get());
    }

    public void testDecrementAndGetReturnsNext() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("decrementAndGet returns new", 9L, a.decrementAndGet());
    }

    public void testDecrementAndGetWrapsAtMin() {
        AtomicLong a = new AtomicLong(Long.MIN_VALUE);
        assertEquals("decrementAndGet at MIN wraps to MAX", Long.MAX_VALUE, a.decrementAndGet());
        assertEquals("decrementAndGet at MIN value", Long.MAX_VALUE, a.get());
    }

    // ---------------------------------------------------------------- add

    public void testGetAndAddReturnsPrevious() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndAdd returns old", 10L, a.getAndAdd(5L));
        assertEquals("getAndAdd adds", 15L, a.get());
    }

    public void testGetAndAddZero() {
        AtomicLong a = new AtomicLong(7L);
        assertEquals("getAndAdd(0) returns old", 7L, a.getAndAdd(0L));
        assertEquals("getAndAdd(0) keeps value", 7L, a.get());
    }

    public void testGetAndAddNegative() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndAdd negative returns old", 10L, a.getAndAdd(-4L));
        assertEquals("getAndAdd negative result", 6L, a.get());
    }

    public void testAddAndGetReturnsNext() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("addAndGet returns new", 15L, a.addAndGet(5L));
        assertEquals("addAndGet stores new", 15L, a.get());
    }

    public void testAddAndGetNegative() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("addAndGet negative returns new", 6L, a.addAndGet(-4L));
    }

    public void testAddAndGetZero() {
        AtomicLong a = new AtomicLong(3L);
        assertEquals("addAndGet(0) returns current", 3L, a.addAndGet(0L));
    }

    public void testAddAndGetWraps() {
        AtomicLong a = new AtomicLong(Long.MAX_VALUE);
        assertEquals("addAndGet(1) at MAX wraps", Long.MIN_VALUE, a.addAndGet(1L));
    }

    public void testGetAndAddWraps() {
        AtomicLong a = new AtomicLong(0L);
        assertEquals("getAndAdd(MIN) returns 0", 0L, a.getAndAdd(Long.MIN_VALUE));
        assertEquals("getAndAdd(MIN) value", Long.MIN_VALUE, a.get());
    }

    // ---------------------------------------------------------------- Number conversions

    public void testIntValueSmall() {
        AtomicLong a = new AtomicLong(42L);
        assertEquals("intValue(42)", 42L, (long) a.intValue());
    }

    public void testIntValueNarrows() {
        AtomicLong a = new AtomicLong(0x1_0000_0001L);
        assertEquals("intValue narrows to low 32 bits", 1L, (long) a.intValue());
    }

    public void testIntValueNegative() {
        AtomicLong a = new AtomicLong(-5L);
        assertEquals("intValue(-5)", -5L, (long) a.intValue());
    }

    public void testLongValue() {
        AtomicLong a = new AtomicLong(1234567890123L);
        assertEquals("longValue", 1234567890123L, a.longValue());
    }

    public void testFloatValue() {
        AtomicLong a = new AtomicLong(2L);
        assertTrue("floatValue(2) is 2.0f", a.floatValue() == 2.0f);
    }

    public void testDoubleValue() {
        AtomicLong a = new AtomicLong(3L);
        assertEquals("doubleValue(3)", 3.0, a.doubleValue(), 0.0);
    }

    // ---------------------------------------------------------------- toString

    public void testToStringZero() {
        AtomicLong a = new AtomicLong();
        assertEquals("toString of 0", "0", a.toString());
    }

    public void testToStringPositive() {
        AtomicLong a = new AtomicLong(123L);
        assertEquals("toString of 123", "123", a.toString());
    }

    public void testToStringNegative() {
        AtomicLong a = new AtomicLong(-45L);
        assertEquals("toString of -45", "-45", a.toString());
    }

    public void testToStringAfterUpdate() {
        AtomicLong a = new AtomicLong(1L);
        a.incrementAndGet();
        assertEquals("toString reflects update", "2", a.toString());
    }

    // ---------------------------------------------------------------- Java 8 update/accumulate

    public void testGetAndUpdateReturnsPrevious() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndUpdate returns old", 10L, a.getAndUpdate(x -> x + 1));
    }

    public void testGetAndUpdateStoresResult() {
        AtomicLong a = new AtomicLong(10L);
        a.getAndUpdate(x -> x + 1);
        assertEquals("getAndUpdate stores result", 11L, a.get());
    }

    public void testUpdateAndGetReturnsNext() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("updateAndGet returns new", 11L, a.updateAndGet(x -> x + 1));
    }

    public void testUpdateAndGetStoresResult() {
        AtomicLong a = new AtomicLong(10L);
        a.updateAndGet(x -> x * 2);
        assertEquals("updateAndGet stores result", 20L, a.get());
    }

    public void testUpdateAndGetIdentity() {
        AtomicLong a = new AtomicLong(7L);
        assertEquals("updateAndGet identity", 7L, a.updateAndGet(x -> x));
        assertEquals("updateAndGet identity keeps value", 7L, a.get());
    }

    public void testGetAndUpdateIdentity() {
        AtomicLong a = new AtomicLong(7L);
        assertEquals("getAndUpdate identity returns old", 7L, a.getAndUpdate(x -> x));
    }

    public void testUpdateAndGetNegative() {
        AtomicLong a = new AtomicLong(5L);
        assertEquals("updateAndGet negate", -5L, a.updateAndGet(x -> -x));
    }

    public void testGetAndUpdateWithOperatorVariable() {
        AtomicLong a = new AtomicLong(9L);
        LongUnaryOperator op = x -> x + 100;
        assertEquals("getAndUpdate with operator returns old", 9L, a.getAndUpdate(op));
        assertEquals("getAndUpdate with operator value", 109L, a.get());
    }

    public void testGetAndUpdateRepeated() {
        AtomicLong a = new AtomicLong(1L);
        a.getAndUpdate(x -> x + 1);
        a.getAndUpdate(x -> x + 1);
        assertEquals("two getAndUpdate calls", 3L, a.get());
    }

    public void testUpdateAndGetRepeated() {
        AtomicLong a = new AtomicLong(1L);
        a.updateAndGet(x -> x * 2);
        a.updateAndGet(x -> x * 2);
        assertEquals("two updateAndGet calls", 4L, a.get());
    }

    public void testGetAndAccumulateReturnsPrevious() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("getAndAccumulate returns old", 10L, a.getAndAccumulate(5L, (x, y) -> x + y));
    }

    public void testGetAndAccumulateStoresResult() {
        AtomicLong a = new AtomicLong(10L);
        a.getAndAccumulate(5L, (x, y) -> x + y);
        assertEquals("getAndAccumulate stores sum", 15L, a.get());
    }

    public void testAccumulateAndGetReturnsNext() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("accumulateAndGet returns new", 15L, a.accumulateAndGet(5L, (x, y) -> x + y));
    }

    public void testAccumulateAndGetStoresResult() {
        AtomicLong a = new AtomicLong(10L);
        a.accumulateAndGet(5L, (x, y) -> x + y);
        assertEquals("accumulateAndGet stores sum", 15L, a.get());
    }

    public void testGetAndAccumulateMax() {
        AtomicLong a = new AtomicLong(3L);
        assertEquals("getAndAccumulate max returns old", 3L, a.getAndAccumulate(8L, (x, y) -> Math.max(x, y)));
        assertEquals("getAndAccumulate max stores max", 8L, a.get());
    }

    public void testAccumulateAndGetMax() {
        AtomicLong a = new AtomicLong(3L);
        assertEquals("accumulateAndGet max returns max", 8L, a.accumulateAndGet(8L, (x, y) -> Math.max(x, y)));
    }

    public void testAccumulateAndGetKeepsWhenLarger() {
        AtomicLong a = new AtomicLong(9L);
        assertEquals("accumulateAndGet max keeps 9", 9L, a.accumulateAndGet(2L, (x, y) -> Math.max(x, y)));
    }

    public void testGetAndAccumulateWithOperatorVariable() {
        AtomicLong a = new AtomicLong(4L);
        LongBinaryOperator op = (x, y) -> x * y;
        assertEquals("getAndAccumulate mul returns old", 4L, a.getAndAccumulate(3L, op));
        assertEquals("getAndAccumulate mul stores", 12L, a.get());
    }

    public void testAccumulateAndGetNegative() {
        AtomicLong a = new AtomicLong(10L);
        assertEquals("accumulateAndGet subtract", 6L, a.accumulateAndGet(4L, (x, y) -> x - y));
    }

    // ---------------------------------------------------------------- simple concurrency

    public void testConcurrentIncrement() throws Exception {
        AtomicLong a = new AtomicLong();
        runConcurrently(4, () -> {
            for (int i = 0; i < 1000; i++) {
                a.incrementAndGet();
            }
        });
        assertEquals("4x1000 concurrent increments", 4000L, a.get());
    }

    public void testConcurrentAddAndGet() throws Exception {
        AtomicLong a = new AtomicLong();
        runConcurrently(4, () -> {
            for (int i = 0; i < 500; i++) {
                a.addAndGet(3L);
            }
        });
        assertEquals("4x500 concurrent add 3", 6000L, a.get());
    }

    public void testConcurrentUpdateAndGet() throws Exception {
        AtomicLong a = new AtomicLong();
        runConcurrently(4, () -> {
            for (int i = 0; i < 500; i++) {
                a.updateAndGet(x -> x + 1);
            }
        });
        assertEquals("4x500 concurrent updateAndGet", 2000L, a.get());
    }
}
