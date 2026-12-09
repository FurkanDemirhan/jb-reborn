package com.jbr.selftest.tests;

import java.util.concurrent.atomic.AtomicLongFieldUpdater;
import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class AtomicLongFieldUpdaterTests {

    public static class Holder {
        public volatile long value;
        public volatile long other;
    }

    public static class SubHolder extends Holder {
    }

    public static class OtherHolder {
        public volatile long value;
    }

    public static class IntHolder {
        public volatile int value;
    }

    public static class PlainLongHolder {
        public long value;
    }

    public static class NoFieldHolder {
    }

    private static final LongUnaryOperator PLUS_ONE = new LongUnaryOperator() {
        public long applyAsLong(long x) { return x + 1; }
    };
    private static final LongUnaryOperator NEGATE = new LongUnaryOperator() {
        public long applyAsLong(long x) { return -x; }
    };
    private static final LongUnaryOperator IDENTITY = new LongUnaryOperator() {
        public long applyAsLong(long x) { return x; }
    };
    private static final LongBinaryOperator ADD = new LongBinaryOperator() {
        public long applyAsLong(long a, long b) { return a + b; }
    };
    private static final LongBinaryOperator MULTIPLY = new LongBinaryOperator() {
        public long applyAsLong(long a, long b) { return a * b; }
    };
    private static final LongBinaryOperator MAX = new LongBinaryOperator() {
        public long applyAsLong(long a, long b) { return a > b ? a : b; }
    };
    private static final LongBinaryOperator SUBTRACT = new LongBinaryOperator() {
        public long applyAsLong(long a, long b) { return a - b; }
    };

    private static AtomicLongFieldUpdater<Holder> newValueUpdater() {
        return AtomicLongFieldUpdater.newUpdater(Holder.class, "value");
    }

    public void testNewUpdaterNotNull() {
        assertNotNull("newUpdater returns an updater", newValueUpdater());
    }

    public void testGetInitialValueIsZero() {
        Holder h = new Holder();
        assertEquals("fresh field is 0", 0L, newValueUpdater().get(h));
    }

    public void testSetThenGet() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        u.set(h, 123L);
        assertEquals("set is visible to get", 123L, u.get(h));
    }

    public void testLazySetThenGet() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        u.lazySet(h, 77L);
        assertEquals("lazySet is visible to get", 77L, u.get(h));
    }

    public void testGetAndSetReturnsPrevious() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 5L;
        assertEquals("getAndSet returns old value", 5L, u.getAndSet(h, 9L));
    }

    public void testGetAndSetStoresNew() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 5L;
        u.getAndSet(h, 9L);
        assertEquals("getAndSet stores new value", 9L, u.get(h));
    }

    public void testCompareAndSetSucceeds() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 3L;
        assertEquals("CAS with matching expect succeeds", true, u.compareAndSet(h, 3L, 8L));
        assertEquals("CAS stored update", 8L, u.get(h));
    }

    public void testCompareAndSetFailsOnWrongExpect() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 3L;
        assertEquals("CAS with wrong expect fails", false, u.compareAndSet(h, 4L, 8L));
    }

    public void testCompareAndSetFailureLeavesValue() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 3L;
        u.compareAndSet(h, 4L, 8L);
        assertEquals("failed CAS leaves value", 3L, u.get(h));
    }

    public void testWeakCompareAndSetSucceeds() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 11L;
        assertEquals("weak CAS with matching expect succeeds", true, u.weakCompareAndSet(h, 11L, 12L));
        assertEquals("weak CAS stored update", 12L, u.get(h));
    }

    public void testWeakCompareAndSetFailsOnWrongExpect() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 11L;
        assertEquals("weak CAS with wrong expect fails", false, u.weakCompareAndSet(h, 10L, 12L));
        assertEquals("failed weak CAS leaves value", 11L, u.get(h));
    }

    public void testGetAndIncrementReturnsPrevious() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 20L;
        assertEquals("getAndIncrement returns old", 20L, u.getAndIncrement(h));
        assertEquals("getAndIncrement stored next", 21L, u.get(h));
    }

    public void testIncrementAndGetReturnsNext() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 20L;
        assertEquals("incrementAndGet returns new", 21L, u.incrementAndGet(h));
        assertEquals("incrementAndGet stored next", 21L, u.get(h));
    }

    public void testGetAndDecrementReturnsPrevious() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 20L;
        assertEquals("getAndDecrement returns old", 20L, u.getAndDecrement(h));
        assertEquals("getAndDecrement stored next", 19L, u.get(h));
    }

    public void testDecrementAndGetReturnsNext() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 20L;
        assertEquals("decrementAndGet returns new", 19L, u.decrementAndGet(h));
        assertEquals("decrementAndGet stored next", 19L, u.get(h));
    }

    public void testGetAndAddReturnsPrevious() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 20L;
        assertEquals("getAndAdd returns old", 20L, u.getAndAdd(h, 7L));
        assertEquals("getAndAdd stored sum", 27L, u.get(h));
    }

    public void testAddAndGetReturnsUpdated() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 20L;
        assertEquals("addAndGet returns new", 27L, u.addAndGet(h, 7L));
        assertEquals("addAndGet stored sum", 27L, u.get(h));
    }

    public void testGetAndAddZeroLeavesValue() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 42L;
        assertEquals("getAndAdd(0) returns old", 42L, u.getAndAdd(h, 0L));
        assertEquals("getAndAdd(0) leaves value", 42L, u.get(h));
    }

    public void testAddAndGetNegativeDelta() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 42L;
        assertEquals("addAndGet(-10) returns 32", 32L, u.addAndGet(h, -10L));
        assertEquals("addAndGet(-10) stored 32", 32L, u.get(h));
    }

    public void testGetAndIncrementWrapsAtMax() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MAX_VALUE;
        assertEquals("getAndIncrement at MAX returns MAX", Long.MAX_VALUE, u.getAndIncrement(h));
        assertEquals("getAndIncrement at MAX wraps", Long.MIN_VALUE, u.get(h));
    }

    public void testGetAndDecrementWrapsAtMin() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MIN_VALUE;
        assertEquals("getAndDecrement at MIN returns MIN", Long.MIN_VALUE, u.getAndDecrement(h));
        assertEquals("getAndDecrement at MIN wraps", Long.MAX_VALUE, u.get(h));
    }

    public void testIncrementAndGetWrapsAtMax() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MAX_VALUE;
        assertEquals("incrementAndGet at MAX wraps", Long.MIN_VALUE, u.incrementAndGet(h));
    }

    public void testDecrementAndGetWrapsAtMin() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MIN_VALUE;
        assertEquals("decrementAndGet at MIN wraps", Long.MAX_VALUE, u.decrementAndGet(h));
    }

    public void testAddAndGetOverflowWraps() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MAX_VALUE;
        assertEquals("addAndGet(1) at MAX wraps", Long.MIN_VALUE, u.addAndGet(h, 1L));
    }

    public void testSetNegativeValue() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        u.set(h, -123L);
        assertEquals("negative value round-trips", -123L, u.get(h));
    }

    public void testSetMinThenMaxRoundTrip() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        u.set(h, Long.MIN_VALUE);
        assertEquals("MIN round-trips", Long.MIN_VALUE, u.get(h));
        u.set(h, Long.MAX_VALUE);
        assertEquals("MAX round-trips", Long.MAX_VALUE, u.get(h));
    }

    public void testTwoFieldsAreIndependent() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> uv = newValueUpdater();
        AtomicLongFieldUpdater<Holder> uo = AtomicLongFieldUpdater.newUpdater(Holder.class, "other");
        uv.set(h, 1L);
        uo.set(h, 2L);
        assertEquals("value field is 1", 1L, uv.get(h));
        assertEquals("other field is 2", 2L, uo.get(h));
    }

    public void testTwoUpdatersShareSameField() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u1 = newValueUpdater();
        AtomicLongFieldUpdater<Holder> u2 = newValueUpdater();
        u1.set(h, 55L);
        assertEquals("second updater sees first updater's write", 55L, u2.get(h));
    }

    public void testSubclassInstanceAccepted() {
        SubHolder s = new SubHolder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        u.set(s, 17L);
        assertEquals("subclass instance accepted", 17L, u.get(s));
    }

    public void testWrongClassThrowsClassCastException() {
        final AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        @SuppressWarnings({"rawtypes", "unchecked"})
        final AtomicLongFieldUpdater raw = u;
        assertThrows("get rejects unrelated class", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                raw.get(new OtherHolder());
            }
        });
    }

    public void testNonVolatileFieldRejected() {
        assertThrows("non-volatile field rejected", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                AtomicLongFieldUpdater.newUpdater(PlainLongHolder.class, "value");
            }
        });
    }

    public void testIntFieldRejected() {
        assertThrows("int field rejected", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                AtomicLongFieldUpdater.newUpdater(IntHolder.class, "value");
            }
        });
    }

    public void testMissingFieldRejected() {
        assertThrows("missing field rejected", RuntimeException.class, new Block() {
            public void run() throws Throwable {
                AtomicLongFieldUpdater.newUpdater(NoFieldHolder.class, "value");
            }
        });
    }

    public void testGetAndUpdateReturnsPrevious() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("getAndUpdate returns previous", 10L, u.getAndUpdate(h, PLUS_ONE));
    }

    public void testGetAndUpdateStoresUpdated() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        u.getAndUpdate(h, PLUS_ONE);
        assertEquals("getAndUpdate stores updated", 11L, u.get(h));
    }

    public void testUpdateAndGetReturnsUpdated() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("updateAndGet returns updated", 11L, u.updateAndGet(h, PLUS_ONE));
        assertEquals("updateAndGet stored updated", 11L, u.get(h));
    }

    public void testUpdateAndGetNegate() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("updateAndGet negate returns -10", -10L, u.updateAndGet(h, NEGATE));
        assertEquals("updateAndGet negate stored -10", -10L, u.get(h));
    }

    public void testGetAndAccumulateReturnsPrevious() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("getAndAccumulate returns previous", 10L, u.getAndAccumulate(h, 5L, ADD));
    }

    public void testGetAndAccumulateStoresResult() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        u.getAndAccumulate(h, 5L, ADD);
        assertEquals("getAndAccumulate stores sum", 15L, u.get(h));
    }

    public void testAccumulateAndGetReturnsResult() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("accumulateAndGet returns sum", 15L, u.accumulateAndGet(h, 5L, ADD));
        assertEquals("accumulateAndGet stored sum", 15L, u.get(h));
    }

    public void testAccumulateAndGetMultiply() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 6L;
        assertEquals("accumulateAndGet multiply returns 42", 42L, u.accumulateAndGet(h, 7L, MULTIPLY));
    }

    public void testAccumulateAndGetMaxKeepsLarger() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("max(10, 3) is 10", 10L, u.accumulateAndGet(h, 3L, MAX));
        assertEquals("max(10, 3) stored 10", 10L, u.get(h));
    }

    public void testAccumulateAndGetMaxTakesLarger() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 3L;
        assertEquals("max(3, 10) is 10", 10L, u.accumulateAndGet(h, 10L, MAX));
    }

    public void testGetAndAccumulateSubtract() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 10L;
        assertEquals("getAndAccumulate subtract returns 10", 10L, u.getAndAccumulate(h, 4L, SUBTRACT));
        assertEquals("getAndAccumulate subtract stored 6", 6L, u.get(h));
    }

    public void testUpdateAndGetIdentity() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 42L;
        assertEquals("identity update returns 42", 42L, u.updateAndGet(h, IDENTITY));
        assertEquals("identity update stored 42", 42L, u.get(h));
    }

    public void testUpdateAndGetAtMaxWraps() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MAX_VALUE;
        assertEquals("updateAndGet(+1) at MAX wraps", Long.MIN_VALUE, u.updateAndGet(h, PLUS_ONE));
    }

    public void testUpdateAndGetAtMin() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MIN_VALUE;
        assertEquals("updateAndGet(+1) at MIN is MIN+1", Long.MIN_VALUE + 1, u.updateAndGet(h, PLUS_ONE));
    }

    public void testGetAndAccumulateWithZero() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 42L;
        assertEquals("accumulate with 0 returns 42", 42L, u.getAndAccumulate(h, 0L, ADD));
        assertEquals("accumulate with 0 stores 42", 42L, u.get(h));
    }

    public void testAccumulateAndGetWithNegative() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 42L;
        assertEquals("accumulate -8 returns 34", 34L, u.accumulateAndGet(h, -8L, ADD));
    }

    public void testGetAndSetAtMin() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MIN_VALUE;
        assertEquals("getAndSet at MIN returns MIN", Long.MIN_VALUE, u.getAndSet(h, 0L));
        assertEquals("getAndSet at MIN stored 0", 0L, u.get(h));
    }

    public void testCompareAndSetThenIncrement() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 5L;
        assertTrue("CAS to 6 succeeds", u.compareAndSet(h, 5L, 6L));
        assertEquals("increment after CAS is 7", 7L, u.incrementAndGet(h));
    }

    public void testLazySetDoesNotAffectOtherField() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> uv = newValueUpdater();
        AtomicLongFieldUpdater<Holder> uo = AtomicLongFieldUpdater.newUpdater(Holder.class, "other");
        uo.set(h, 99L);
        uv.lazySet(h, 1L);
        assertEquals("other field untouched", 99L, uo.get(h));
    }

    public void testMultipleSequentialUpdates() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        for (int i = 0; i < 5; i++) {
            u.incrementAndGet(h);
        }
        assertEquals("five increments give 5", 5L, u.get(h));
    }

    public void testGetAndAddMinWraps() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 0L;
        assertEquals("getAndAdd(MIN) returns 0", 0L, u.getAndAdd(h, Long.MIN_VALUE));
        assertEquals("getAndAdd(MIN) stored MIN", Long.MIN_VALUE, u.get(h));
    }

    public void testAddAndGetMinTwiceIsZero() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MIN_VALUE;
        assertEquals("MIN + MIN wraps to 0", 0L, u.addAndGet(h, Long.MIN_VALUE));
    }

    public void testDecrementAndGetFromZero() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        assertEquals("decrement from 0 gives -1", -1L, u.decrementAndGet(h));
    }

    public void testGetAndIncrementNegative() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = -5L;
        assertEquals("getAndIncrement(-5) returns -5", -5L, u.getAndIncrement(h));
        assertEquals("getAndIncrement(-5) stored -4", -4L, u.get(h));
    }

    public void testCompareAndSetAtMax() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MAX_VALUE;
        assertEquals("CAS at MAX succeeds", true, u.compareAndSet(h, Long.MAX_VALUE, 0L));
        assertEquals("CAS at MAX stored 0", 0L, u.get(h));
    }

    public void testWeakCompareAndSetAtMin() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = Long.MIN_VALUE;
        assertEquals("weak CAS at MIN succeeds", true, u.weakCompareAndSet(h, Long.MIN_VALUE, 1L));
        assertEquals("weak CAS at MIN stored 1", 1L, u.get(h));
    }

    public void testGetAndUpdateMultipleTimes() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 0L;
        u.getAndUpdate(h, PLUS_ONE);
        u.getAndUpdate(h, PLUS_ONE);
        assertEquals("two getAndUpdate(+1) give 2", 2L, u.get(h));
    }

    public void testUpdateAndGetThenAccumulate() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        h.value = 1L;
        u.updateAndGet(h, PLUS_ONE);
        assertEquals("update then accumulate gives 12", 12L, u.accumulateAndGet(h, 10L, ADD));
    }

    public void testSetThenCompareAndSetWithNewValue() {
        Holder h = new Holder();
        AtomicLongFieldUpdater<Holder> u = newValueUpdater();
        u.set(h, 8L);
        assertEquals("CAS(8, 9) succeeds after set", true, u.compareAndSet(h, 8L, 9L));
        assertEquals("CAS(8, 9) stored 9", 9L, u.get(h));
    }
}
