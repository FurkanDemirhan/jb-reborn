package com.jbr.selftest.tests;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Tests for the public API of AtomicIntegerFieldUpdater.
 */
public class AtomicAtomicIntegerFieldUpdaterTests {

    public static class Holder {
        public volatile int value;

        public Holder() {
        }

        public Holder(int v) {
            this.value = v;
        }
    }

    public static class SubHolder extends Holder {
        public SubHolder(int v) {
            super(v);
        }
    }

    public static class Other {
        public volatile int value;
    }

    public static class NonVolatile {
        public int value;
    }

    public static class LongHolder {
        public volatile long value;
    }

    public static class StringHolder {
        public volatile String value;
    }

    public static class IntegerHolder {
        public volatile Integer value;
    }

    public static class PrivateHolder {
        private volatile int value;

        public PrivateHolder(int v) {
            this.value = v;
        }

        public int peek() {
            return value;
        }
    }

    public static class Pair {
        public volatile int a;
        public volatile int b;
    }

    private static AtomicIntegerFieldUpdater<Holder> updater() {
        return AtomicIntegerFieldUpdater.newUpdater(Holder.class, "value");
    }

    // ---------- newUpdater / construction ----------

    public void testNewUpdaterNotNull() {
        assertNotNull("newUpdater returned null", updater());
    }

    public void testNewUpdaterReturnsUsableUpdater() {
        AtomicIntegerFieldUpdater<Holder> u = updater();
        Holder h = new Holder(7);
        assertEquals("get from fresh updater", 7, u.get(h));
    }

    public void testNonVolatileFieldRejected() {
        assertThrows("non-volatile int field must be rejected", IllegalArgumentException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(NonVolatile.class, "value"));
    }

    public void testLongFieldRejected() {
        assertThrows("volatile long field must be rejected", IllegalArgumentException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(LongHolder.class, "value"));
    }

    public void testStringFieldRejected() {
        assertThrows("volatile String field must be rejected", IllegalArgumentException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(StringHolder.class, "value"));
    }

    public void testIntegerWrapperFieldRejected() {
        assertThrows("volatile Integer field must be rejected", IllegalArgumentException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(IntegerHolder.class, "value"));
    }

    public void testMissingFieldThrowsRuntimeException() {
        assertThrows("missing field must throw RuntimeException", RuntimeException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(Holder.class, "noSuchField"));
    }

    public void testInheritedFieldNotFound() {
        assertThrows("inherited field is not declared in the class", RuntimeException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(SubHolder.class, "value"));
    }

    // ---------- get / set / lazySet ----------

    public void testGetDoesNotModify() {
        Holder h = new Holder(3);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.get(h);
        u.get(h);
        assertEquals("get must not change the field", 3, h.value);
    }

    public void testSet() {
        Holder h = new Holder(0);
        updater().set(h, 42);
        assertEquals("set stores new value", 42, h.value);
    }

    public void testSetNegative() {
        Holder h = new Holder(0);
        updater().set(h, -17);
        assertEquals("set stores negative value", -17, h.value);
    }

    public void testSetThenGet() {
        Holder h = new Holder(0);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.set(h, Integer.MAX_VALUE);
        assertEquals("get after set", Integer.MAX_VALUE, u.get(h));
    }

    public void testSetIsIdempotent() {
        Holder h = new Holder(0);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.set(h, 5);
        u.set(h, 5);
        assertEquals("setting the same value twice", 5, u.get(h));
    }

    public void testLazySet() {
        Holder h = new Holder(0);
        updater().lazySet(h, 11);
        assertEquals("lazySet eventually stores the value", 11, h.value);
    }

    public void testLazySetThenCompareAndSet() {
        Holder h = new Holder(0);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.lazySet(h, 9);
        assertTrue("compareAndSet sees lazySet value", u.compareAndSet(h, 9, 10));
        assertEquals("value after CAS", 10, u.get(h));
    }

    // ---------- compareAndSet / weakCompareAndSet ----------

    public void testCompareAndSetSuccess() {
        Holder h = new Holder(1);
        assertTrue("CAS with matching expect", updater().compareAndSet(h, 1, 2));
    }

    public void testCompareAndSetStoresUpdate() {
        Holder h = new Holder(1);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.compareAndSet(h, 1, 2);
        assertEquals("CAS stored the update", 2, h.value);
    }

    public void testCompareAndSetFailure() {
        Holder h = new Holder(1);
        assertFalse("CAS with wrong expect", updater().compareAndSet(h, 5, 6));
    }

    public void testCompareAndSetFailureLeavesValue() {
        Holder h = new Holder(1);
        updater().compareAndSet(h, 5, 6);
        assertEquals("failed CAS must not change the field", 1, h.value);
    }

    public void testCompareAndSetSameValue() {
        Holder h = new Holder(4);
        assertTrue("CAS expect == update", updater().compareAndSet(h, 4, 4));
        assertEquals("value unchanged", 4, h.value);
    }

    public void testWeakCompareAndSetSuccess() {
        Holder h = new Holder(2);
        assertTrue("weak CAS with matching expect", updater().weakCompareAndSet(h, 2, 3));
        assertEquals("weak CAS stored the update", 3, h.value);
    }

    public void testWeakCompareAndSetFailure() {
        Holder h = new Holder(2);
        assertFalse("weak CAS with wrong expect", updater().weakCompareAndSet(h, 8, 9));
        assertEquals("failed weak CAS must not change the field", 2, h.value);
    }

    // ---------- getAndSet ----------

    public void testGetAndSetReturnsOld() {
        Holder h = new Holder(5);
        assertEquals("getAndSet returns previous", 5, updater().getAndSet(h, 6));
    }

    public void testGetAndSetStoresNew() {
        Holder h = new Holder(5);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.getAndSet(h, 6);
        assertEquals("getAndSet stored new value", 6, u.get(h));
    }

    public void testGetAndSetSameValue() {
        Holder h = new Holder(8);
        assertEquals("getAndSet with equal value returns old", 8, updater().getAndSet(h, 8));
    }

    // ---------- increment / decrement ----------

    public void testGetAndIncrement() {
        Holder h = new Holder(0);
        assertEquals("getAndIncrement returns old", 0, updater().getAndIncrement(h));
        assertEquals("getAndIncrement stored +1", 1, h.value);
    }

    public void testGetAndIncrementFromNegative() {
        Holder h = new Holder(-3);
        assertEquals("getAndIncrement returns old", -3, updater().getAndIncrement(h));
        assertEquals("getAndIncrement stored -2", -2, h.value);
    }

    public void testIncrementAndGet() {
        Holder h = new Holder(0);
        assertEquals("incrementAndGet returns new", 1, updater().incrementAndGet(h));
    }

    public void testIncrementAndGetOverflow() {
        Holder h = new Holder(Integer.MAX_VALUE);
        assertEquals("incrementAndGet wraps to MIN_VALUE",
                Integer.MIN_VALUE, updater().incrementAndGet(h));
    }

    public void testGetAndDecrement() {
        Holder h = new Holder(0);
        assertEquals("getAndDecrement returns old", 0, updater().getAndDecrement(h));
        assertEquals("getAndDecrement stored -1", -1, h.value);
    }

    public void testDecrementAndGet() {
        Holder h = new Holder(0);
        assertEquals("decrementAndGet returns new", -1, updater().decrementAndGet(h));
    }

    public void testDecrementAndGetUnderflow() {
        Holder h = new Holder(Integer.MIN_VALUE);
        assertEquals("decrementAndGet wraps to MAX_VALUE",
                Integer.MAX_VALUE, updater().decrementAndGet(h));
    }

    // ---------- add ----------

    public void testGetAndAdd() {
        Holder h = new Holder(10);
        assertEquals("getAndAdd returns old", 10, updater().getAndAdd(h, 4));
        assertEquals("getAndAdd stored sum", 14, h.value);
    }

    public void testGetAndAddZero() {
        Holder h = new Holder(10);
        assertEquals("getAndAdd(0) returns old", 10, updater().getAndAdd(h, 0));
        assertEquals("getAndAdd(0) leaves value", 10, h.value);
    }

    public void testGetAndAddNegative() {
        Holder h = new Holder(10);
        assertEquals("getAndAdd(-15) returns old", 10, updater().getAndAdd(h, -15));
        assertEquals("getAndAdd(-15) stored -5", -5, h.value);
    }

    public void testAddAndGet() {
        Holder h = new Holder(10);
        assertEquals("addAndGet returns new", 14, updater().addAndGet(h, 4));
    }

    public void testAddAndGetOverflow() {
        Holder h = new Holder(Integer.MAX_VALUE);
        assertEquals("addAndGet wraps", Integer.MIN_VALUE, updater().addAndGet(h, 1));
    }

    public void testAddAndGetNegative() {
        Holder h = new Holder(3);
        assertEquals("addAndGet(-7) returns -4", -4, updater().addAndGet(h, -7));
        assertEquals("field is -4", -4, h.value);
    }

    // ---------- Java 8 functional members ----------

    public void testGetAndUpdate() {
        Holder h = new Holder(5);
        IntUnaryOperator op = x -> x + 10;
        assertEquals("getAndUpdate returns previous", 5, updater().getAndUpdate(h, op));
        assertEquals("getAndUpdate stored result", 15, h.value);
    }

    public void testUpdateAndGet() {
        Holder h = new Holder(5);
        IntUnaryOperator op = x -> x + 10;
        assertEquals("updateAndGet returns result", 15, updater().updateAndGet(h, op));
        assertEquals("updateAndGet stored result", 15, h.value);
    }

    public void testGetAndUpdateIdentity() {
        Holder h = new Holder(7);
        assertEquals("identity getAndUpdate returns old", 7, updater().getAndUpdate(h, x -> x));
        assertEquals("identity leaves value", 7, h.value);
    }

    public void testUpdateAndGetOverflow() {
        Holder h = new Holder(Integer.MAX_VALUE);
        assertEquals("updateAndGet wraps", Integer.MIN_VALUE,
                updater().updateAndGet(h, x -> x + 1));
    }

    public void testGetAndAccumulate() {
        Holder h = new Holder(5);
        IntBinaryOperator f = (a, b) -> a + b;
        assertEquals("getAndAccumulate returns previous", 5,
                updater().getAndAccumulate(h, 3, f));
        assertEquals("getAndAccumulate stored f(prev,x)", 8, h.value);
    }

    public void testAccumulateAndGet() {
        Holder h = new Holder(5);
        IntBinaryOperator f = (a, b) -> a + b;
        assertEquals("accumulateAndGet returns result", 8,
                updater().accumulateAndGet(h, 3, f));
        assertEquals("accumulateAndGet stored result", 8, h.value);
    }

    public void testGetAndAccumulateMax() {
        Holder h = new Holder(5);
        IntBinaryOperator max = (a, b) -> a >= b ? a : b;
        assertEquals("getAndAccumulate(max) returns previous", 5,
                updater().getAndAccumulate(h, 9, max));
        assertEquals("max stored", 9, h.value);
    }

    public void testAccumulateAndGetMin() {
        Holder h = new Holder(5);
        IntBinaryOperator min = (a, b) -> a <= b ? a : b;
        assertEquals("accumulateAndGet(min) returns result", 2,
                updater().accumulateAndGet(h, 2, min));
        assertEquals("min stored", 2, h.value);
    }

    public void testGetAndAccumulateNegativeX() {
        Holder h = new Holder(5);
        IntBinaryOperator f = (a, b) -> a * b;
        assertEquals("getAndAccumulate returns previous", 5,
                updater().getAndAccumulate(h, -2, f));
        assertEquals("product stored", -10, h.value);
    }

    // ---------- object checks ----------

    public void testSubclassInstanceAllowed() {
        SubHolder s = new SubHolder(4);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        assertEquals("subclass instance is an instance of tclass", 4, u.get(s));
        u.set(s, 5);
        assertEquals("set on subclass instance", 5, s.value);
    }


    public void testNullGetThrows() {
        AtomicIntegerFieldUpdater<Holder> u = updater();
        assertThrows("get(null) must throw ClassCastException", ClassCastException.class,
                () -> u.get(null));
    }

    public void testNullSetThrows() {
        AtomicIntegerFieldUpdater<Holder> u = updater();
        assertThrows("set(null) must throw ClassCastException", ClassCastException.class,
                () -> u.set(null, 1));
    }

    public void testNullLazySetThrows() {
        AtomicIntegerFieldUpdater<Holder> u = updater();
        assertThrows("lazySet(null) must throw ClassCastException", ClassCastException.class,
                () -> u.lazySet(null, 1));
    }

    public void testNullCompareAndSetThrows() {
        AtomicIntegerFieldUpdater<Holder> u = updater();
        assertThrows("compareAndSet(null) must throw ClassCastException", ClassCastException.class,
                () -> u.compareAndSet(null, 0, 1));
    }

    public void testNullGetAndSetThrows() {
        AtomicIntegerFieldUpdater<Holder> u = updater();
        assertThrows("getAndSet(null) must throw ClassCastException", ClassCastException.class,
                () -> u.getAndSet(null, 1));
    }

    public void testPrivateVolatileFieldWorks() {
        AtomicIntegerFieldUpdater<PrivateHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(PrivateHolder.class, "value");
        PrivateHolder p = new PrivateHolder(2);
        assertEquals("get private volatile int", 2, u.get(p));
        assertTrue("CAS private volatile int", u.compareAndSet(p, 2, 3));
        assertEquals("private field updated", 3, p.peek());
    }

    // ---------- independence ----------

    public void testTwoInstancesIndependent() {
        Holder h1 = new Holder(1);
        Holder h2 = new Holder(2);
        AtomicIntegerFieldUpdater<Holder> u = updater();
        u.incrementAndGet(h1);
        assertEquals("second instance untouched", 2, u.get(h2));
    }

    public void testTwoUpdatersSameField() {
        Holder h = new Holder(0);
        AtomicIntegerFieldUpdater<Holder> u1 = updater();
        AtomicIntegerFieldUpdater<Holder> u2 = updater();
        u1.set(h, 4);
        assertEquals("second updater sees first updater's set", 4, u2.get(h));
    }

    public void testTwoFieldsIndependent() {
        Pair p = new Pair();
        AtomicIntegerFieldUpdater<Pair> ua =
                AtomicIntegerFieldUpdater.newUpdater(Pair.class, "a");
        AtomicIntegerFieldUpdater<Pair> ub =
                AtomicIntegerFieldUpdater.newUpdater(Pair.class, "b");
        ua.set(p, 10);
        ub.set(p, 20);
        assertEquals("field a", 10, ua.get(p));
        assertEquals("field b", 20, ub.get(p));
    }

    // ---------- concurrency (deterministic totals) ----------

    public void testConcurrentIncrement() throws Exception {
        final Holder h = new Holder(0);
        final AtomicIntegerFieldUpdater<Holder> u = updater();
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 500; j++) {
                    u.incrementAndGet(h);
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }
        assertEquals("4 threads x 500 increments", 2000, h.value);
    }

    public void testConcurrentCompareAndSetSingleWinner() throws Exception {
        final Holder h = new Holder(0);
        final AtomicIntegerFieldUpdater<Holder> u = updater();
        final AtomicInteger wins = new AtomicInteger();
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                if (u.compareAndSet(h, 0, 1)) {
                    wins.incrementAndGet();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }
        assertEquals("only one CAS from 0 to 1 wins", 1, wins.get());
        assertEquals("final value", 1, h.value);
    }
}
