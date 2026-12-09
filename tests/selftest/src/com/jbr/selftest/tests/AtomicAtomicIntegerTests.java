package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.atomic.AtomicInteger;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the public API of {@link AtomicInteger} against Android 10 behaviour.
 * Runnable under app_process: no Context, no UI, no network.
 */
public class AtomicAtomicIntegerTests {

    public AtomicAtomicIntegerTests() {
    }

    // ---------------------------------------------------------------- construction

    public void testDefaultConstructorIsZero() {
        assertEquals("new AtomicInteger() is 0", 0, new AtomicInteger().get());
    }

    public void testConstructorStoresInitialValue() {
        assertEquals("AtomicInteger(42)", 42, new AtomicInteger(42).get());
    }

    public void testConstructorNegativeValue() {
        assertEquals("AtomicInteger(-7)", -7, new AtomicInteger(-7).get());
    }

    public void testConstructorMaxValue() {
        assertEquals("AtomicInteger(MAX)", Integer.MAX_VALUE, new AtomicInteger(Integer.MAX_VALUE).get());
    }

    public void testConstructorMinValue() {
        assertEquals("AtomicInteger(MIN)", Integer.MIN_VALUE, new AtomicInteger(Integer.MIN_VALUE).get());
    }

    // ---------------------------------------------------------------- get / set

    public void testGetReflectsSet() {
        AtomicInteger ai = new AtomicInteger();
        ai.set(123);
        assertEquals("get after set(123)", 123, ai.get());
    }

    public void testSetOverwritesPreviousValue() {
        AtomicInteger ai = new AtomicInteger(1);
        ai.set(2);
        ai.set(3);
        assertEquals("set overwrites", 3, ai.get());
    }

    public void testSetNegativeValue() {
        AtomicInteger ai = new AtomicInteger(5);
        ai.set(-5);
        assertEquals("set(-5)", -5, ai.get());
    }

    public void testSetMaxAndMin() {
        AtomicInteger ai = new AtomicInteger();
        ai.set(Integer.MAX_VALUE);
        assertEquals("set(MAX)", Integer.MAX_VALUE, ai.get());
        ai.set(Integer.MIN_VALUE);
        assertEquals("set(MIN)", Integer.MIN_VALUE, ai.get());
    }

    public void testLazySetVisibleInSameThread() {
        AtomicInteger ai = new AtomicInteger();
        ai.lazySet(42);
        assertEquals("lazySet then get", 42, ai.get());
    }

    public void testLazySetOverwrites() {
        AtomicInteger ai = new AtomicInteger(9);
        ai.lazySet(10);
        assertEquals("lazySet overwrites", 10, ai.get());
    }

    // ---------------------------------------------------------------- getAndSet

    public void testGetAndSetReturnsPreviousValue() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndSet returns old", 5, ai.getAndSet(8));
    }

    public void testGetAndSetStoresNewValue() {
        AtomicInteger ai = new AtomicInteger(5);
        ai.getAndSet(8);
        assertEquals("getAndSet stores new", 8, ai.get());
    }

    public void testGetAndSetSameValue() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndSet(same) returns old", 5, ai.getAndSet(5));
        assertEquals("getAndSet(same) keeps value", 5, ai.get());
    }

    public void testGetAndSetFromMaxToMin() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("old is MAX", Integer.MAX_VALUE, ai.getAndSet(Integer.MIN_VALUE));
        assertEquals("now MIN", Integer.MIN_VALUE, ai.get());
    }

    // ---------------------------------------------------------------- compareAndSet

    public void testCompareAndSetSucceedsOnMatch() {
        AtomicInteger ai = new AtomicInteger(1);
        assertEquals("CAS(1,2) succeeds", true, ai.compareAndSet(1, 2));
        assertEquals("CAS(1,2) value", 2, ai.get());
    }

    public void testCompareAndSetFailsOnMismatch() {
        AtomicInteger ai = new AtomicInteger(1);
        assertEquals("CAS(0,2) fails", false, ai.compareAndSet(0, 2));
    }

    public void testCompareAndSetFailureKeepsValue() {
        AtomicInteger ai = new AtomicInteger(1);
        ai.compareAndSet(99, 2);
        assertEquals("failed CAS keeps value", 1, ai.get());
    }

    public void testCompareAndSetSameExpectedAndUpdate() {
        AtomicInteger ai = new AtomicInteger(1);
        assertEquals("CAS(1,1) succeeds", true, ai.compareAndSet(1, 1));
        assertEquals("CAS(1,1) value", 1, ai.get());
    }

    public void testCompareAndSetSequential() {
        AtomicInteger ai = new AtomicInteger();
        assertEquals("CAS(0,1)", true, ai.compareAndSet(0, 1));
        assertEquals("CAS(1,2)", true, ai.compareAndSet(1, 2));
        assertEquals("CAS(0,3) fails", false, ai.compareAndSet(0, 3));
        assertEquals("final value", 2, ai.get());
    }

    public void testWeakCompareAndSetConsistentOnMatch() {
        AtomicInteger ai = new AtomicInteger(5);
        boolean ok = ai.weakCompareAndSet(5, 7);
        if (ok) {
            assertEquals("weak CAS succeeded -> new value", 7, ai.get());
        } else {
            assertEquals("weak CAS failed -> old value kept", 5, ai.get());
        }
    }

    public void testWeakCompareAndSetMismatchFails() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("weak CAS on mismatch cannot succeed", false, ai.weakCompareAndSet(6, 7));
        assertEquals("weak CAS mismatch keeps value", 5, ai.get());
    }

    // ---------------------------------------------------------------- increment / decrement

    public void testGetAndIncrementReturnsOld() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndIncrement returns old", 5, ai.getAndIncrement());
        assertEquals("getAndIncrement stores new", 6, ai.get());
    }

    public void testIncrementAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("incrementAndGet returns new", 6, ai.incrementAndGet());
        assertEquals("incrementAndGet stores new", 6, ai.get());
    }

    public void testGetAndDecrementReturnsOld() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndDecrement returns old", 5, ai.getAndDecrement());
        assertEquals("getAndDecrement stores new", 4, ai.get());
    }

    public void testDecrementAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("decrementAndGet returns new", 4, ai.decrementAndGet());
        assertEquals("decrementAndGet stores new", 4, ai.get());
    }

    public void testIncrementWrapsFromMaxToMin() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("incrementAndGet at MAX returns MIN", Integer.MIN_VALUE, ai.incrementAndGet());
        assertEquals("value wrapped to MIN", Integer.MIN_VALUE, ai.get());
    }

    public void testGetAndIncrementWrapsFromMaxToMin() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("getAndIncrement at MAX returns MAX", Integer.MAX_VALUE, ai.getAndIncrement());
        assertEquals("value wrapped to MIN", Integer.MIN_VALUE, ai.get());
    }

    public void testDecrementWrapsFromMinToMax() {
        AtomicInteger ai = new AtomicInteger(Integer.MIN_VALUE);
        assertEquals("decrementAndGet at MIN returns MAX", Integer.MAX_VALUE, ai.decrementAndGet());
        assertEquals("value wrapped to MAX", Integer.MAX_VALUE, ai.get());
    }

    public void testIncrementSequence() {
        AtomicInteger ai = new AtomicInteger();
        for (int i = 0; i < 10; i++) {
            ai.incrementAndGet();
        }
        assertEquals("10 increments", 10, ai.get());
    }

    public void testDecrementSequence() {
        AtomicInteger ai = new AtomicInteger();
        for (int i = 0; i < 10; i++) {
            ai.decrementAndGet();
        }
        assertEquals("10 decrements", -10, ai.get());
    }

    // ---------------------------------------------------------------- add

    public void testGetAndAddReturnsOld() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndAdd returns old", 5, ai.getAndAdd(3));
        assertEquals("getAndAdd stores sum", 8, ai.get());
    }

    public void testAddAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("addAndGet returns new", 8, ai.addAndGet(3));
        assertEquals("addAndGet stores sum", 8, ai.get());
    }

    public void testGetAndAddNegativeDelta() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndAdd(-3) returns old", 5, ai.getAndAdd(-3));
        assertEquals("getAndAdd(-3) stores 2", 2, ai.get());
    }

    public void testAddAndGetNegativeDelta() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("addAndGet(-3) returns 2", 2, ai.addAndGet(-3));
        assertEquals("addAndGet(-3) stores 2", 2, ai.get());
    }

    public void testGetAndAddZero() {
        AtomicInteger ai = new AtomicInteger(7);
        assertEquals("getAndAdd(0) returns old", 7, ai.getAndAdd(0));
        assertEquals("getAndAdd(0) keeps value", 7, ai.get());
    }

    public void testAddAndGetZero() {
        AtomicInteger ai = new AtomicInteger(7);
        assertEquals("addAndGet(0) returns 7", 7, ai.addAndGet(0));
    }

    public void testAddWrapsOverflow() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("addAndGet(1) at MAX returns MIN", Integer.MIN_VALUE, ai.addAndGet(1));
        assertEquals("value wrapped", Integer.MIN_VALUE, ai.get());
    }

    public void testGetAndAddWrapsOverflow() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("getAndAdd(1) at MAX returns MAX", Integer.MAX_VALUE, ai.getAndAdd(1));
        assertEquals("value wrapped", Integer.MIN_VALUE, ai.get());
    }

    public void testAddMinValue() {
        AtomicInteger ai = new AtomicInteger(0);
        assertEquals("addAndGet(MIN) returns MIN", Integer.MIN_VALUE, ai.addAndGet(Integer.MIN_VALUE));
        assertEquals("value is MIN", Integer.MIN_VALUE, ai.get());
    }

    // ---------------------------------------------------------------- Number conversions

    public void testIntValue() {
        assertEquals("intValue", 5, new AtomicInteger(5).intValue());
    }

    public void testLongValue() {
        assertEquals("longValue", 5L, new AtomicInteger(5).longValue());
    }

    public void testFloatValue() {
        assertEquals("floatValue", 5.0, (double) new AtomicInteger(5).floatValue(), 0.0);
    }

    public void testDoubleValue() {
        assertEquals("doubleValue", 5.0, new AtomicInteger(5).doubleValue(), 0.0);
    }

    public void testNumberConversionsNegative() {
        AtomicInteger ai = new AtomicInteger(-5);
        assertEquals("intValue(-5)", -5, ai.intValue());
        assertEquals("longValue(-5)", -5L, ai.longValue());
        assertEquals("doubleValue(-5)", -5.0, ai.doubleValue(), 0.0);
    }

    public void testNumberConversionsTrackMutations() {
        AtomicInteger ai = new AtomicInteger(1);
        ai.set(9);
        assertEquals("intValue after set", 9, ai.intValue());
        assertEquals("longValue after set", 9L, ai.longValue());
        assertEquals("doubleValue after set", 9.0, ai.doubleValue(), 0.0);
    }

    public void testIsANumber() {
        assertTrue("AtomicInteger is a Number", new AtomicInteger() instanceof Number);
    }

    // ---------------------------------------------------------------- toString

    public void testToStringZero() {
        assertEquals("toString of 0", "0", new AtomicInteger().toString());
    }

    public void testToStringPositive() {
        assertEquals("toString of 123", "123", new AtomicInteger(123).toString());
    }

    public void testToStringNegative() {
        assertEquals("toString of -9", "-9", new AtomicInteger(-9).toString());
    }

    public void testToStringExtremes() {
        assertEquals("toString of MAX", Integer.toString(Integer.MAX_VALUE),
                new AtomicInteger(Integer.MAX_VALUE).toString());
        assertEquals("toString of MIN", Integer.toString(Integer.MIN_VALUE),
                new AtomicInteger(Integer.MIN_VALUE).toString());
    }

    public void testToStringTracksMutation() {
        AtomicInteger ai = new AtomicInteger(1);
        ai.addAndGet(41);
        assertEquals("toString after addAndGet", "42", ai.toString());
    }

    // ---------------------------------------------------------------- update / accumulate (Java 8)

    public void testGetAndUpdateReturnsOld() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("getAndUpdate returns old", 5, ai.getAndUpdate(v -> v + 1));
        assertEquals("getAndUpdate stores new", 6, ai.get());
    }

    public void testUpdateAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("updateAndGet returns new", 6, ai.updateAndGet(v -> v + 1));
        assertEquals("updateAndGet stores new", 6, ai.get());
    }

    public void testGetAndUpdateAppliesOperator() {
        AtomicInteger ai = new AtomicInteger(2);
        ai.getAndUpdate(v -> v * 10);
        assertEquals("getAndUpdate applied operator", 20, ai.get());
    }

    public void testUpdateAndGetAppliesOperator() {
        AtomicInteger ai = new AtomicInteger(2);
        assertEquals("updateAndGet applied operator", 20, ai.updateAndGet(v -> v * 10));
    }

    public void testUpdateAndGetOperatorSeesCurrentValue() {
        AtomicInteger ai = new AtomicInteger(10);
        final int[] seen = { -1 };
        int r = ai.updateAndGet(v -> { seen[0] = v; return v + 1; });
        assertEquals("operator saw current value", 10, seen[0]);
        assertEquals("updateAndGet result", 11, r);
    }

    public void testGetAndUpdateOperatorSeesCurrentValue() {
        AtomicInteger ai = new AtomicInteger(10);
        final int[] seen = { -1 };
        int r = ai.getAndUpdate(v -> { seen[0] = v; return v + 5; });
        assertEquals("operator saw current value", 10, seen[0]);
        assertEquals("getAndUpdate returned old", 10, r);
        assertEquals("getAndUpdate stored new", 15, ai.get());
    }

    public void testUpdateAndGetIdentityOperator() {
        AtomicInteger ai = new AtomicInteger(7);
        assertEquals("identity updateAndGet", 7, ai.updateAndGet(v -> v));
    }

    public void testGetAndUpdateWithNegate() {
        AtomicInteger ai = new AtomicInteger(3);
        assertEquals("getAndUpdate(-v) returns old", 3, ai.getAndUpdate(v -> -v));
        assertEquals("stored negated", -3, ai.get());
    }

    public void testUpdateAndGetWrapsOverflow() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("updateAndGet(+1) at MAX returns MIN", Integer.MIN_VALUE, ai.updateAndGet(v -> v + 1));
    }

    public void testGetAndUpdateOperatorThrowingKeepsValue() {
        AtomicInteger ai = new AtomicInteger(5);
        try {
            ai.getAndUpdate(v -> { throw new IllegalStateException("boom"); });
            fail("expected IllegalStateException");
        } catch (IllegalStateException expected) {
        }
        assertEquals("value unchanged when operator throws", 5, ai.get());
    }

    public void testUpdateAndGetNullOperatorThrows() {
        AtomicInteger ai = new AtomicInteger(1);
        try {
            ai.updateAndGet(null);
            fail("expected NullPointerException");
        } catch (NullPointerException expected) {
        }
        assertEquals("value unchanged after NPE", 1, ai.get());
    }

    public void testGetAndAccumulateReturnsOld() {
        AtomicInteger ai = new AtomicInteger(10);
        assertEquals("getAndAccumulate returns old", 10, ai.getAndAccumulate(3, (prev, x) -> prev + x));
        assertEquals("getAndAccumulate stores sum", 13, ai.get());
    }

    public void testAccumulateAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(10);
        assertEquals("accumulateAndGet returns new", 13, ai.accumulateAndGet(3, (prev, x) -> prev + x));
        assertEquals("accumulateAndGet stores sum", 13, ai.get());
    }

    public void testAccumulateMax() {
        AtomicInteger ai = new AtomicInteger(10);
        assertEquals("accumulate max(7)", 10, ai.accumulateAndGet(7, (prev, x) -> Math.max(prev, x)));
        assertEquals("accumulate max(20)", 20, ai.accumulateAndGet(20, (prev, x) -> Math.max(prev, x)));
    }

    public void testAccumulateArgumentOrderPrevX() {
        AtomicInteger ai = new AtomicInteger(10);
        assertEquals("f(prev, x) = prev - x", 7, ai.accumulateAndGet(3, (prev, x) -> prev - x));
    }

    public void testAccumulateArgumentOrderXPrev() {
        AtomicInteger ai = new AtomicInteger(10);
        assertEquals("f(prev, x) = x - prev", -7, ai.accumulateAndGet(3, (prev, x) -> x - prev));
    }

    public void testGetAndAccumulateArgumentOrder() {
        AtomicInteger ai = new AtomicInteger(10);
        assertEquals("getAndAccumulate returns old", 10, ai.getAndAccumulate(3, (prev, x) -> prev - x));
        assertEquals("stored prev - x", 7, ai.get());
    }

    public void testAccumulateWithZero() {
        AtomicInteger ai = new AtomicInteger(5);
        assertEquals("accumulate +0", 5, ai.accumulateAndGet(0, (prev, x) -> prev + x));
        assertEquals("accumulate *0", 0, ai.accumulateAndGet(0, (prev, x) -> prev * x));
    }

    // ---------------------------------------------------------------- serialization

    public void testSerializationRoundTrip() throws Exception {
        AtomicInteger ai = new AtomicInteger(123);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(ai);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        AtomicInteger copy = (AtomicInteger) in.readObject();
        in.close();
        assertEquals("serialized value preserved", 123, copy.get());
    }

    public void testSerializationOfZero() throws Exception {
        AtomicInteger ai = new AtomicInteger();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(ai);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        AtomicInteger copy = (AtomicInteger) in.readObject();
        in.close();
        assertEquals("serialized zero", 0, copy.get());
    }

    public void testSerializedCopyIsIndependent() throws Exception {
        AtomicInteger ai = new AtomicInteger(1);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(ai);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        AtomicInteger copy = (AtomicInteger) in.readObject();
        in.close();
        copy.set(99);
        assertEquals("original unchanged by copy", 1, ai.get());
        assertEquals("copy changed", 99, copy.get());
    }

    // ---------------------------------------------------------------- equals / hashCode

    public void testEqualsIsIdentity() {
        AtomicInteger a = new AtomicInteger(5);
        AtomicInteger b = new AtomicInteger(5);
        assertFalse("distinct instances are not equal", a.equals(b));
        assertTrue("an instance equals itself", a.equals(a));
    }

    public void testHashCodeStableForSameObject() {
        AtomicInteger a = new AtomicInteger(5);
        int before = a.hashCode();
        a.set(6);
        assertEquals("hashCode unaffected by value change", before, a.hashCode());
    }

    // ---------------------------------------------------------------- concurrency (deterministic outcome)

    public void testConcurrentIncrementAndGet() throws Exception {
        final AtomicInteger ai = new AtomicInteger();
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(new Runnable() {
                public void run() {
                    for (int j = 0; j < 1000; j++) {
                        ai.incrementAndGet();
                    }
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join(10000);
            assertFalse("worker thread finished", t.isAlive());
        }
        assertEquals("4000 concurrent increments", 4000, ai.get());
    }
}
