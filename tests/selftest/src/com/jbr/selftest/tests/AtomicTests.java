package com.jbr.selftest.tests;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicLongFieldUpdater;
import java.util.concurrent.atomic.AtomicMarkableReference;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.concurrent.atomic.AtomicStampedReference;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for java.util.concurrent.atomic: scalar atomics, atomic arrays,
 * stamped/markable references and the field updaters, including the Java 8
 * functional update methods.
 */
public class AtomicTests {

    // ---------------------------------------------------------------- helpers

    public static class IntHolder {
        public volatile int value;
        public IntHolder(int v) { value = v; }
    }

    public static class NonVolatileIntHolder {
        public int value;
    }

    public static class LongHolder {
        public volatile long value;
        public LongHolder(long v) { value = v; }
    }

    public static class NonVolatileLongHolder {
        public long value;
    }

    public static class StringHolder {
        public volatile String value;
    }

    public static class RefHolder {
        public volatile Object ref;
        public volatile String str;
        public volatile int num;
    }

    public static class NonVolatileRefHolder {
        public Object ref;
    }

    // ---------------------------------------------------------------- AtomicInteger

    public void testAtomicIntegerDefaultIsZero() {
        AtomicInteger a = new AtomicInteger();
        assertEquals("AtomicInteger() initial value", 0, a.get());
    }

    public void testAtomicIntegerInitialValue() {
        AtomicInteger a = new AtomicInteger(-7);
        assertEquals("AtomicInteger(int) initial value", -7, a.get());
    }

    public void testAtomicIntegerSetAndGet() {
        AtomicInteger a = new AtomicInteger(1);
        a.set(42);
        assertEquals("set visible through get", 42, a.get());
    }

    public void testAtomicIntegerLazySet() {
        AtomicInteger a = new AtomicInteger(1);
        a.lazySet(9);
        assertEquals("lazySet eventually visible", 9, a.get());
    }

    public void testAtomicIntegerGetAndSetReturnsPrevious() {
        AtomicInteger a = new AtomicInteger(3);
        assertEquals("getAndSet returns old value", 3, a.getAndSet(8));
        assertEquals("getAndSet stores new value", 8, a.get());
    }

    public void testAtomicIntegerCompareAndSetSuccess() {
        AtomicInteger a = new AtomicInteger(5);
        assertTrue("compareAndSet on matching expect", a.compareAndSet(5, 6));
        assertEquals("compareAndSet stores update", 6, a.get());
    }

    public void testAtomicIntegerCompareAndSetFailure() {
        AtomicInteger a = new AtomicInteger(5);
        assertFalse("compareAndSet on wrong expect", a.compareAndSet(4, 6));
        assertEquals("failed compareAndSet keeps value", 5, a.get());
    }

    public void testAtomicIntegerWeakCompareAndSetSuccess() {
        AtomicInteger a = new AtomicInteger(5);
        assertTrue("weakCompareAndSet on matching expect", a.weakCompareAndSet(5, 6));
        assertEquals("weakCompareAndSet stores update", 6, a.get());
    }

    public void testAtomicIntegerWeakCompareAndSetFailure() {
        AtomicInteger a = new AtomicInteger(5);
        assertFalse("weakCompareAndSet on wrong expect", a.weakCompareAndSet(4, 6));
        assertEquals("failed weakCompareAndSet keeps value", 5, a.get());
    }

    public void testAtomicIntegerGetAndIncrement() {
        AtomicInteger a = new AtomicInteger(10);
        assertEquals("getAndIncrement returns old", 10, a.getAndIncrement());
        assertEquals("getAndIncrement increments", 11, a.get());
    }

    public void testAtomicIntegerIncrementAndGet() {
        AtomicInteger a = new AtomicInteger(10);
        assertEquals("incrementAndGet returns new", 11, a.incrementAndGet());
    }

    public void testAtomicIntegerGetAndDecrement() {
        AtomicInteger a = new AtomicInteger(10);
        assertEquals("getAndDecrement returns old", 10, a.getAndDecrement());
        assertEquals("getAndDecrement decrements", 9, a.get());
    }

    public void testAtomicIntegerDecrementAndGet() {
        AtomicInteger a = new AtomicInteger(10);
        assertEquals("decrementAndGet returns new", 9, a.decrementAndGet());
    }

    public void testAtomicIntegerGetAndAdd() {
        AtomicInteger a = new AtomicInteger(10);
        assertEquals("getAndAdd returns old", 10, a.getAndAdd(5));
        assertEquals("getAndAdd adds delta", 15, a.get());
    }

    public void testAtomicIntegerAddAndGet() {
        AtomicInteger a = new AtomicInteger(10);
        assertEquals("addAndGet returns new", 7, a.addAndGet(-3));
        assertEquals("addAndGet stores new", 7, a.get());
    }

    public void testAtomicIntegerIncrementOverflowWraps() {
        AtomicInteger a = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("MAX_VALUE + 1 wraps to MIN_VALUE", Integer.MIN_VALUE, a.incrementAndGet());
    }

    public void testAtomicIntegerIncrementFromMin() {
        AtomicInteger a = new AtomicInteger(Integer.MIN_VALUE);
        assertEquals("getAndIncrement from MIN_VALUE returns MIN_VALUE",
                Integer.MIN_VALUE, a.getAndIncrement());
        assertEquals("MIN_VALUE + 1", Integer.MIN_VALUE + 1, a.get());
    }

    public void testAtomicIntegerToString() {
        assertEquals("AtomicInteger.toString", "-12", new AtomicInteger(-12).toString());
    }

    public void testAtomicIntegerNumberConversions() {
        AtomicInteger a = new AtomicInteger(7);
        assertEquals("intValue", 7, a.intValue());
        assertEquals("longValue", 7L, a.longValue());
        assertEquals("floatValue", 7.0f, a.floatValue(), 0.0);
        assertEquals("doubleValue", 7.0, a.doubleValue(), 0.0);
    }

    public void testAtomicIntegerNumberConversionAfterSet() {
        AtomicInteger a = new AtomicInteger();
        a.set(123);
        assertEquals("longValue follows value", 123L, a.longValue());
    }

    public void testAtomicIntegerUpdateAndGet() {
        AtomicInteger a = new AtomicInteger(3);
        assertEquals("updateAndGet returns new value", 6, a.updateAndGet(x -> x * 2));
        assertEquals("updateAndGet stores new value", 6, a.get());
    }

    public void testAtomicIntegerGetAndUpdate() {
        AtomicInteger a = new AtomicInteger(3);
        assertEquals("getAndUpdate returns old value", 3, a.getAndUpdate(x -> x + 4));
        assertEquals("getAndUpdate stores new value", 7, a.get());
    }

    public void testAtomicIntegerUpdateAndGetIdentity() {
        AtomicInteger a = new AtomicInteger(5);
        assertEquals("identity update returns same value", 5, a.updateAndGet(x -> x));
        assertEquals("identity update keeps value", 5, a.get());
    }

    public void testAtomicIntegerAccumulateAndGet() {
        AtomicInteger a = new AtomicInteger(3);
        assertEquals("accumulateAndGet returns new", 8, a.accumulateAndGet(5, (x, y) -> x + y));
        assertEquals("accumulateAndGet stores new", 8, a.get());
    }

    public void testAtomicIntegerGetAndAccumulate() {
        AtomicInteger a = new AtomicInteger(3);
        assertEquals("getAndAccumulate returns old", 3, a.getAndAccumulate(5, (x, y) -> x + y));
        assertEquals("getAndAccumulate stores new", 8, a.get());
    }

    public void testAtomicIntegerAccumulateMax() {
        AtomicInteger a = new AtomicInteger(9);
        assertEquals("accumulate max returns new", 9, a.accumulateAndGet(4, (x, y) -> Math.max(x, y)));
        assertEquals("accumulate max keeps value", 9, a.get());
    }

    // ---------------------------------------------------------------- AtomicLong

    public void testAtomicLongDefaultIsZero() {
        assertEquals("AtomicLong() initial value", 0L, new AtomicLong().get());
    }

    public void testAtomicLongInitialValue() {
        assertEquals("AtomicLong(long) initial value", 1234567890123L, new AtomicLong(1234567890123L).get());
    }

    public void testAtomicLongSetAndGet() {
        AtomicLong a = new AtomicLong(1);
        a.set(2L * Integer.MAX_VALUE);
        assertEquals("set visible through get", 2L * Integer.MAX_VALUE, a.get());
    }

    public void testAtomicLongLazySet() {
        AtomicLong a = new AtomicLong(1);
        a.lazySet(99L);
        assertEquals("lazySet eventually visible", 99L, a.get());
    }

    public void testAtomicLongGetAndSet() {
        AtomicLong a = new AtomicLong(4);
        assertEquals("getAndSet returns old", 4L, a.getAndSet(5L));
        assertEquals("getAndSet stores new", 5L, a.get());
    }

    public void testAtomicLongCompareAndSetSuccess() {
        AtomicLong a = new AtomicLong(5);
        assertTrue("compareAndSet on matching expect", a.compareAndSet(5L, 6L));
        assertEquals("compareAndSet stores update", 6L, a.get());
    }

    public void testAtomicLongCompareAndSetFailure() {
        AtomicLong a = new AtomicLong(5);
        assertFalse("compareAndSet on wrong expect", a.compareAndSet(4L, 6L));
        assertEquals("failed compareAndSet keeps value", 5L, a.get());
    }

    public void testAtomicLongWeakCompareAndSet() {
        AtomicLong a = new AtomicLong(5);
        assertTrue("weakCompareAndSet on matching expect", a.weakCompareAndSet(5L, 6L));
        assertFalse("weakCompareAndSet on wrong expect", a.weakCompareAndSet(5L, 7L));
        assertEquals("weakCompareAndSet final value", 6L, a.get());
    }

    public void testAtomicLongGetAndIncrement() {
        AtomicLong a = new AtomicLong(10);
        assertEquals("getAndIncrement returns old", 10L, a.getAndIncrement());
        assertEquals("getAndIncrement increments", 11L, a.get());
    }

    public void testAtomicLongIncrementAndGet() {
        AtomicLong a = new AtomicLong(10);
        assertEquals("incrementAndGet returns new", 11L, a.incrementAndGet());
    }

    public void testAtomicLongGetAndDecrement() {
        AtomicLong a = new AtomicLong(10);
        assertEquals("getAndDecrement returns old", 10L, a.getAndDecrement());
        assertEquals("getAndDecrement decrements", 9L, a.get());
    }

    public void testAtomicLongDecrementAndGet() {
        AtomicLong a = new AtomicLong(10);
        assertEquals("decrementAndGet returns new", 9L, a.decrementAndGet());
    }

    public void testAtomicLongGetAndAdd() {
        AtomicLong a = new AtomicLong(10);
        assertEquals("getAndAdd returns old", 10L, a.getAndAdd(5L));
        assertEquals("getAndAdd adds delta", 15L, a.get());
    }

    public void testAtomicLongAddAndGet() {
        AtomicLong a = new AtomicLong(10);
        assertEquals("addAndGet returns new", 7L, a.addAndGet(-3L));
        assertEquals("addAndGet stores new", 7L, a.get());
    }

    public void testAtomicLongOverflowWraps() {
        AtomicLong a = new AtomicLong(Long.MAX_VALUE);
        assertEquals("MAX_VALUE + 1 wraps to MIN_VALUE", Long.MIN_VALUE, a.incrementAndGet());
    }

    public void testAtomicLongToString() {
        assertEquals("AtomicLong.toString", "-12", new AtomicLong(-12L).toString());
    }

    public void testAtomicLongIntValueNarrows() {
        AtomicLong a = new AtomicLong(0x100000001L);
        assertEquals("intValue keeps low 32 bits", 1, a.intValue());
    }

    public void testAtomicLongNumberConversions() {
        AtomicLong a = new AtomicLong(7L);
        assertEquals("longValue", 7L, a.longValue());
        assertEquals("floatValue", 7.0f, a.floatValue(), 0.0);
        assertEquals("doubleValue", 7.0, a.doubleValue(), 0.0);
    }

    public void testAtomicLongUpdateAndGet() {
        AtomicLong a = new AtomicLong(3);
        assertEquals("updateAndGet returns new", 9L, a.updateAndGet(x -> x * 3));
        assertEquals("updateAndGet stores new", 9L, a.get());
    }

    public void testAtomicLongGetAndUpdate() {
        AtomicLong a = new AtomicLong(3);
        assertEquals("getAndUpdate returns old", 3L, a.getAndUpdate(x -> x + 1));
        assertEquals("getAndUpdate stores new", 4L, a.get());
    }

    public void testAtomicLongAccumulateAndGet() {
        AtomicLong a = new AtomicLong(3);
        assertEquals("accumulateAndGet returns new", 15L, a.accumulateAndGet(5L, (x, y) -> x * y));
        assertEquals("accumulateAndGet stores new", 15L, a.get());
    }

    public void testAtomicLongGetAndAccumulate() {
        AtomicLong a = new AtomicLong(3);
        assertEquals("getAndAccumulate returns old", 3L, a.getAndAccumulate(5L, (x, y) -> x * y));
        assertEquals("getAndAccumulate stores new", 15L, a.get());
    }

    // ---------------------------------------------------------------- AtomicBoolean

    public void testAtomicBooleanDefaultIsFalse() {
        assertFalse("AtomicBoolean() initial value", new AtomicBoolean().get());
    }

    public void testAtomicBooleanInitialValue() {
        assertTrue("AtomicBoolean(boolean) initial value", new AtomicBoolean(true).get());
    }

    public void testAtomicBooleanSetAndGet() {
        AtomicBoolean b = new AtomicBoolean();
        b.set(true);
        assertTrue("set true visible", b.get());
        b.set(false);
        assertFalse("set false visible", b.get());
    }

    public void testAtomicBooleanLazySet() {
        AtomicBoolean b = new AtomicBoolean();
        b.lazySet(true);
        assertTrue("lazySet eventually visible", b.get());
    }

    public void testAtomicBooleanGetAndSetReturnsPrevious() {
        AtomicBoolean b = new AtomicBoolean(true);
        assertTrue("getAndSet returns old", b.getAndSet(false));
        assertFalse("getAndSet stores new", b.get());
    }

    public void testAtomicBooleanCompareAndSetSuccess() {
        AtomicBoolean b = new AtomicBoolean(false);
        assertTrue("compareAndSet on matching expect", b.compareAndSet(false, true));
        assertTrue("compareAndSet stores update", b.get());
    }

    public void testAtomicBooleanCompareAndSetFailure() {
        AtomicBoolean b = new AtomicBoolean(false);
        assertFalse("compareAndSet on wrong expect", b.compareAndSet(true, false));
        assertFalse("failed compareAndSet keeps value", b.get());
    }

    public void testAtomicBooleanWeakCompareAndSet() {
        AtomicBoolean b = new AtomicBoolean(false);
        assertTrue("weakCompareAndSet on matching expect", b.weakCompareAndSet(false, true));
        assertFalse("weakCompareAndSet on wrong expect", b.weakCompareAndSet(false, true));
        assertTrue("weakCompareAndSet final value", b.get());
    }

    public void testAtomicBooleanToString() {
        assertEquals("toString false", "false", new AtomicBoolean(false).toString());
        assertEquals("toString true", "true", new AtomicBoolean(true).toString());
    }

    public void testAtomicBooleanToStringFollowsSet() {
        AtomicBoolean b = new AtomicBoolean();
        b.set(true);
        assertEquals("toString follows value", "true", b.toString());
    }

    // ---------------------------------------------------------------- AtomicReference

    public void testAtomicReferenceDefaultIsNull() {
        assertNull("AtomicReference() initial value", new AtomicReference<String>().get());
    }

    public void testAtomicReferenceInitialValue() {
        assertEquals("AtomicReference(V) initial value", "a", new AtomicReference<String>("a").get());
    }

    public void testAtomicReferenceSetAndGet() {
        AtomicReference<String> r = new AtomicReference<String>();
        r.set("x");
        assertEquals("set visible through get", "x", r.get());
    }

    public void testAtomicReferenceLazySet() {
        AtomicReference<String> r = new AtomicReference<String>();
        r.lazySet("y");
        assertEquals("lazySet eventually visible", "y", r.get());
    }

    public void testAtomicReferenceCompareAndSetNullOnDefault() {
        AtomicReference<String> r = new AtomicReference<String>();
        assertTrue("compareAndSet(null, x) on default", r.compareAndSet(null, "x"));
        assertEquals("value after CAS", "x", r.get());
    }

    public void testAtomicReferenceCompareAndSetUsesIdentity() {
        AtomicReference<String> r = new AtomicReference<String>(new String("a"));
        assertFalse("compareAndSet with equal but distinct reference",
                r.compareAndSet(new String("a"), "b"));
        assertEquals("value unchanged after failed CAS", "a", r.get());
    }

    public void testAtomicReferenceCompareAndSetFailure() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertFalse("compareAndSet on wrong expect", r.compareAndSet("b", "c"));
        assertEquals("failed compareAndSet keeps value", "a", r.get());
    }

    public void testAtomicReferenceWeakCompareAndSet() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertTrue("weakCompareAndSet on matching expect", r.weakCompareAndSet("a", "b"));
        assertEquals("weakCompareAndSet stores update", "b", r.get());
    }

    public void testAtomicReferenceGetAndSet() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertEquals("getAndSet returns old", "a", r.getAndSet("b"));
        assertEquals("getAndSet stores new", "b", r.get());
    }

    public void testAtomicReferenceToStringNull() {
        assertEquals("toString of null reference", "null", new AtomicReference<String>().toString());
    }

    public void testAtomicReferenceToStringValue() {
        assertEquals("toString of value", "a", new AtomicReference<String>("a").toString());
    }

    public void testAtomicReferenceSetNull() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        r.set(null);
        assertNull("set(null) visible", r.get());
    }

    public void testAtomicReferenceGetReturnsSameInstance() {
        Object o = new Object();
        AtomicReference<Object> r = new AtomicReference<Object>(o);
        assertSame("get returns stored instance", o, r.get());
    }

    public void testAtomicReferenceUpdateAndGet() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertEquals("updateAndGet returns new", "a!", r.updateAndGet(s -> s + "!"));
        assertEquals("updateAndGet stores new", "a!", r.get());
    }

    public void testAtomicReferenceGetAndUpdate() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertEquals("getAndUpdate returns old", "a", r.getAndUpdate(s -> s + "?"));
        assertEquals("getAndUpdate stores new", "a?", r.get());
    }

    public void testAtomicReferenceAccumulateAndGet() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertEquals("accumulateAndGet returns new", "ab", r.accumulateAndGet("b", (p, x) -> p + x));
        assertEquals("accumulateAndGet stores new", "ab", r.get());
    }

    public void testAtomicReferenceGetAndAccumulate() {
        AtomicReference<String> r = new AtomicReference<String>("a");
        assertEquals("getAndAccumulate returns old", "a", r.getAndAccumulate("b", (p, x) -> p + x));
        assertEquals("getAndAccumulate stores new", "ab", r.get());
    }

    // ---------------------------------------------------------------- AtomicIntegerArray

    public void testAtomicIntegerArrayLengthConstructor() {
        AtomicIntegerArray a = new AtomicIntegerArray(4);
        assertEquals("length from constructor", 4, a.length());
        assertEquals("elements initially zero", 0, a.get(3));
    }

    public void testAtomicIntegerArrayCopyConstructor() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 1, 2, 3 });
        assertEquals("length from array", 3, a.length());
        assertEquals("element copied", 2, a.get(1));
    }

    public void testAtomicIntegerArrayCopyConstructorIsolates() {
        int[] src = { 1, 2 };
        AtomicIntegerArray a = new AtomicIntegerArray(src);
        src[0] = 99;
        assertEquals("constructor copies elements", 1, a.get(0));
    }

    public void testAtomicIntegerArrayGetSet() {
        AtomicIntegerArray a = new AtomicIntegerArray(2);
        a.set(0, 7);
        assertEquals("set visible through get", 7, a.get(0));
        assertEquals("other element untouched", 0, a.get(1));
    }

    public void testAtomicIntegerArrayLazySet() {
        AtomicIntegerArray a = new AtomicIntegerArray(1);
        a.lazySet(0, 5);
        assertEquals("lazySet eventually visible", 5, a.get(0));
    }

    public void testAtomicIntegerArrayGetAndSet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 3 });
        assertEquals("getAndSet returns old", 3, a.getAndSet(0, 8));
        assertEquals("getAndSet stores new", 8, a.get(0));
    }

    public void testAtomicIntegerArrayCompareAndSetSuccess() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 1 });
        assertTrue("compareAndSet on matching expect", a.compareAndSet(0, 1, 2));
        assertEquals("compareAndSet stores update", 2, a.get(0));
    }

    public void testAtomicIntegerArrayCompareAndSetFailure() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 1 });
        assertFalse("compareAndSet on wrong expect", a.compareAndSet(0, 2, 3));
        assertEquals("failed compareAndSet keeps value", 1, a.get(0));
    }

    public void testAtomicIntegerArrayWeakCompareAndSet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 1 });
        assertTrue("weakCompareAndSet on matching expect", a.weakCompareAndSet(0, 1, 2));
        assertEquals("weakCompareAndSet stores update", 2, a.get(0));
    }

    public void testAtomicIntegerArrayGetAndIncrement() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 5 });
        assertEquals("getAndIncrement returns old", 5, a.getAndIncrement(0));
        assertEquals("getAndIncrement increments", 6, a.get(0));
    }

    public void testAtomicIntegerArrayIncrementAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 5 });
        assertEquals("incrementAndGet returns new", 6, a.incrementAndGet(0));
    }

    public void testAtomicIntegerArrayGetAndDecrement() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 5 });
        assertEquals("getAndDecrement returns old", 5, a.getAndDecrement(0));
        assertEquals("getAndDecrement decrements", 4, a.get(0));
    }

    public void testAtomicIntegerArrayGetAndAdd() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 5 });
        assertEquals("getAndAdd returns old", 5, a.getAndAdd(0, 3));
        assertEquals("getAndAdd adds", 8, a.get(0));
    }

    public void testAtomicIntegerArrayAddAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 5 });
        assertEquals("addAndGet returns new", 2, a.addAndGet(0, -3));
    }

    public void testAtomicIntegerArrayToString() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 1, -2, 3 });
        assertEquals("toString format", "[1, -2, 3]", a.toString());
    }

    public void testAtomicIntegerArrayToStringEmpty() {
        assertEquals("toString of empty array", "[]", new AtomicIntegerArray(0).toString());
    }

    public void testAtomicIntegerArrayGetNegativeIndex() {
        AtomicIntegerArray a = new AtomicIntegerArray(2);
        assertThrows("get(-1) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.get(-1));
    }

    public void testAtomicIntegerArrayGetIndexAtLength() {
        AtomicIntegerArray a = new AtomicIntegerArray(2);
        assertThrows("get(length) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.get(2));
    }

    public void testAtomicIntegerArraySetOutOfBounds() {
        AtomicIntegerArray a = new AtomicIntegerArray(2);
        assertThrows("set(length) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.set(2, 1));
    }

    public void testAtomicIntegerArrayNullArray() {
        assertThrows("AtomicIntegerArray(null) throws NullPointerException", NullPointerException.class,
                () -> new AtomicIntegerArray((int[]) null));
    }

    public void testAtomicIntegerArrayUpdateAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 3 });
        assertEquals("updateAndGet returns new", 6, a.updateAndGet(0, x -> x * 2));
        assertEquals("updateAndGet stores new", 6, a.get(0));
    }

    public void testAtomicIntegerArrayGetAndUpdate() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 3 });
        assertEquals("getAndUpdate returns old", 3, a.getAndUpdate(0, x -> x + 1));
        assertEquals("getAndUpdate stores new", 4, a.get(0));
    }

    public void testAtomicIntegerArrayAccumulateAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 3 });
        assertEquals("accumulateAndGet returns new", 8, a.accumulateAndGet(0, 5, (x, y) -> x + y));
        assertEquals("accumulateAndGet stores new", 8, a.get(0));
    }

    public void testAtomicIntegerArrayGetAndAccumulate() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[] { 3 });
        assertEquals("getAndAccumulate returns old", 3, a.getAndAccumulate(0, 5, (x, y) -> x + y));
        assertEquals("getAndAccumulate stores new", 8, a.get(0));
    }

    // ---------------------------------------------------------------- AtomicLongArray

    public void testAtomicLongArrayLengthConstructor() {
        AtomicLongArray a = new AtomicLongArray(4);
        assertEquals("length from constructor", 4, a.length());
        assertEquals("elements initially zero", 0L, a.get(3));
    }

    public void testAtomicLongArrayCopyConstructor() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 1L, 2L, 3L });
        assertEquals("length from array", 3, a.length());
        assertEquals("element copied", 2L, a.get(1));
    }

    public void testAtomicLongArrayCopyConstructorIsolates() {
        long[] src = { 1L, 2L };
        AtomicLongArray a = new AtomicLongArray(src);
        src[0] = 99L;
        assertEquals("constructor copies elements", 1L, a.get(0));
    }

    public void testAtomicLongArrayGetSet() {
        AtomicLongArray a = new AtomicLongArray(2);
        a.set(1, 7L);
        assertEquals("set visible through get", 7L, a.get(1));
    }

    public void testAtomicLongArrayGetAndSet() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 3L });
        assertEquals("getAndSet returns old", 3L, a.getAndSet(0, 8L));
        assertEquals("getAndSet stores new", 8L, a.get(0));
    }

    public void testAtomicLongArrayCompareAndSet() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 1L });
        assertTrue("compareAndSet on matching expect", a.compareAndSet(0, 1L, 2L));
        assertFalse("compareAndSet on wrong expect", a.compareAndSet(0, 1L, 3L));
        assertEquals("value after CAS calls", 2L, a.get(0));
    }

    public void testAtomicLongArrayGetAndAdd() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 5L });
        assertEquals("getAndAdd returns old", 5L, a.getAndAdd(0, 3L));
        assertEquals("getAndAdd adds", 8L, a.get(0));
    }

    public void testAtomicLongArrayAddAndGet() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 5L });
        assertEquals("addAndGet returns new", 2L, a.addAndGet(0, -3L));
    }

    public void testAtomicLongArrayOverflowWraps() {
        AtomicLongArray a = new AtomicLongArray(new long[] { Long.MAX_VALUE });
        assertEquals("MAX_VALUE + 1 wraps", Long.MIN_VALUE, a.addAndGet(0, 1L));
    }

    public void testAtomicLongArrayToString() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 1L, -2L });
        assertEquals("toString format", "[1, -2]", a.toString());
    }

    public void testAtomicLongArrayOutOfBounds() {
        AtomicLongArray a = new AtomicLongArray(2);
        assertThrows("get(-1) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.get(-1));
        assertThrows("addAndGet(length) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.addAndGet(2, 1L));
    }

    public void testAtomicLongArrayNullArray() {
        assertThrows("AtomicLongArray(null) throws NullPointerException", NullPointerException.class,
                () -> new AtomicLongArray((long[]) null));
    }

    public void testAtomicLongArrayUpdateAndGet() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 3L });
        assertEquals("updateAndGet returns new", 6L, a.updateAndGet(0, x -> x * 2));
        assertEquals("updateAndGet stores new", 6L, a.get(0));
    }

    public void testAtomicLongArrayAccumulateAndGet() {
        AtomicLongArray a = new AtomicLongArray(new long[] { 3L });
        assertEquals("accumulateAndGet returns new", 8L, a.accumulateAndGet(0, 5L, (x, y) -> x + y));
        assertEquals("accumulateAndGet stores new", 8L, a.get(0));
    }

    // ---------------------------------------------------------------- AtomicReferenceArray

    public void testAtomicReferenceArrayLengthConstructor() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(3);
        assertEquals("length from constructor", 3, a.length());
        assertNull("elements initially null", a.get(0));
    }

    public void testAtomicReferenceArrayCopyConstructor() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a", "b" });
        assertEquals("length from array", 2, a.length());
        assertEquals("element copied", "b", a.get(1));
    }

    public void testAtomicReferenceArrayCopyConstructorIsolates() {
        String[] src = { "a", "b" };
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(src);
        src[0] = "z";
        assertEquals("constructor copies slots", "a", a.get(0));
    }

    public void testAtomicReferenceArrayGetSet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(2);
        a.set(0, "x");
        assertEquals("set visible through get", "x", a.get(0));
        assertNull("other element untouched", a.get(1));
    }

    public void testAtomicReferenceArrayLazySet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(1);
        a.lazySet(0, "y");
        assertEquals("lazySet eventually visible", "y", a.get(0));
    }

    public void testAtomicReferenceArrayGetAndSet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertEquals("getAndSet returns old", "a", a.getAndSet(0, "b"));
        assertEquals("getAndSet stores new", "b", a.get(0));
    }

    public void testAtomicReferenceArrayCompareAndSetUsesIdentity() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(1);
        String v = new String("v");
        a.set(0, v);
        assertTrue("compareAndSet on same instance", a.compareAndSet(0, v, "w"));
        assertFalse("compareAndSet with equal but distinct reference",
                a.compareAndSet(0, new String("w"), "z"));
    }

    public void testAtomicReferenceArrayCompareAndSetFailure() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertFalse("compareAndSet on wrong expect", a.compareAndSet(0, "b", "c"));
        assertEquals("failed compareAndSet keeps value", "a", a.get(0));
    }

    public void testAtomicReferenceArrayWeakCompareAndSet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertTrue("weakCompareAndSet on matching expect", a.weakCompareAndSet(0, "a", "b"));
        assertEquals("weakCompareAndSet stores update", "b", a.get(0));
    }

    public void testAtomicReferenceArrayToString() {
        AtomicReferenceArray<String> a =
                new AtomicReferenceArray<String>(new String[] { "a", null, "c" });
        assertEquals("toString format", "[a, null, c]", a.toString());
    }

    public void testAtomicReferenceArrayOutOfBounds() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(2);
        assertThrows("get(-1) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.get(-1));
        assertThrows("set(length) throws IndexOutOfBoundsException", IndexOutOfBoundsException.class,
                () -> a.set(2, "x"));
    }

    public void testAtomicReferenceArrayNullArray() {
        assertThrows("AtomicReferenceArray(null) throws NullPointerException",
                NullPointerException.class, () -> new AtomicReferenceArray<String>((String[]) null));
    }

    public void testAtomicReferenceArraySetNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        a.set(0, null);
        assertNull("set(null) visible", a.get(0));
    }

    public void testAtomicReferenceArrayUpdateAndGet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertEquals("updateAndGet returns new", "a!", a.updateAndGet(0, s -> s + "!"));
        assertEquals("updateAndGet stores new", "a!", a.get(0));
    }

    public void testAtomicReferenceArrayGetAndUpdate() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertEquals("getAndUpdate returns old", "a", a.getAndUpdate(0, s -> s + "?"));
        assertEquals("getAndUpdate stores new", "a?", a.get(0));
    }

    public void testAtomicReferenceArrayAccumulateAndGet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertEquals("accumulateAndGet returns new", "ab",
                a.accumulateAndGet(0, "b", (p, x) -> p + x));
        assertEquals("accumulateAndGet stores new", "ab", a.get(0));
    }

    public void testAtomicReferenceArrayGetAndAccumulate() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[] { "a" });
        assertEquals("getAndAccumulate returns old", "a",
                a.getAndAccumulate(0, "b", (p, x) -> p + x));
        assertEquals("getAndAccumulate stores new", "ab", a.get(0));
    }

    // ---------------------------------------------------------------- AtomicStampedReference

    public void testAtomicStampedReferenceInitial() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertEquals("initial reference", "a", r.getReference());
        assertEquals("initial stamp", 1, r.getStamp());
    }

    public void testAtomicStampedReferenceGetHolder() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        int[] holder = new int[1];
        assertEquals("get returns reference", "a", r.get(holder));
        assertEquals("get fills stamp", 1, holder[0]);
        holder[0] = 99;
        r.get(holder);
        assertEquals("get overwrites stamp", 1, holder[0]);
    }

    public void testAtomicStampedReferenceCompareAndSetSuccess() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertTrue("compareAndSet on matching pair", r.compareAndSet("a", "b", 1, 2));
        assertEquals("reference updated", "b", r.getReference());
        assertEquals("stamp updated", 2, r.getStamp());
    }

    public void testAtomicStampedReferenceCompareAndSetWrongStamp() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertFalse("compareAndSet with wrong stamp", r.compareAndSet("a", "b", 0, 2));
        assertEquals("reference unchanged", "a", r.getReference());
        assertEquals("stamp unchanged", 1, r.getStamp());
    }

    public void testAtomicStampedReferenceCompareAndSetWrongRef() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertFalse("compareAndSet with wrong reference", r.compareAndSet("z", "b", 1, 2));
        assertEquals("reference unchanged after wrong ref", "a", r.getReference());
    }

    public void testAtomicStampedReferenceCompareAndSetUsesIdentity() {
        AtomicStampedReference<String> r =
                new AtomicStampedReference<String>(new String("a"), 1);
        assertFalse("compareAndSet with equal but distinct reference",
                r.compareAndSet(new String("a"), "b", 1, 2));
    }

    public void testAtomicStampedReferenceCompareAndSetSamePair() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertTrue("compareAndSet with same pair returns true", r.compareAndSet("a", "a", 1, 1));
        assertEquals("reference kept", "a", r.getReference());
        assertEquals("stamp kept", 1, r.getStamp());
    }

    public void testAtomicStampedReferenceSet() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        r.set("x", 5);
        assertEquals("set updates reference", "x", r.getReference());
        assertEquals("set updates stamp", 5, r.getStamp());
    }

    public void testAtomicStampedReferenceAttemptStamp() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertTrue("attemptStamp with matching reference", r.attemptStamp("a", 2));
        assertEquals("stamp updated", 2, r.getStamp());
        assertEquals("reference kept", "a", r.getReference());
    }

    public void testAtomicStampedReferenceAttemptStampWrongRef() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertFalse("attemptStamp with wrong reference", r.attemptStamp("b", 2));
        assertEquals("stamp unchanged", 1, r.getStamp());
    }

    public void testAtomicStampedReferenceAttemptStampSameStamp() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertTrue("attemptStamp to current stamp returns true", r.attemptStamp("a", 1));
    }

    public void testAtomicStampedReferenceWeakCompareAndSet() {
        AtomicStampedReference<String> r = new AtomicStampedReference<String>("a", 1);
        assertTrue("weakCompareAndSet on matching pair", r.weakCompareAndSet("a", "b", 1, 2));
        assertEquals("weakCompareAndSet reference", "b", r.getReference());
        assertEquals("weakCompareAndSet stamp", 2, r.getStamp());
    }

    // ---------------------------------------------------------------- AtomicMarkableReference

    public void testAtomicMarkableReferenceInitial() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", true);
        assertEquals("initial reference", "a", r.getReference());
        assertTrue("initial mark", r.isMarked());
    }

    public void testAtomicMarkableReferenceGetHolder() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", true);
        boolean[] holder = new boolean[1];
        assertEquals("get returns reference", "a", r.get(holder));
        assertTrue("get fills mark", holder[0]);
        holder[0] = false;
        r.get(holder);
        assertTrue("get overwrites mark", holder[0]);
    }

    public void testAtomicMarkableReferenceCompareAndSetSuccess() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        assertTrue("compareAndSet on matching pair", r.compareAndSet("a", "b", false, true));
        assertEquals("reference updated", "b", r.getReference());
        assertTrue("mark updated", r.isMarked());
    }

    public void testAtomicMarkableReferenceCompareAndSetWrongMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        assertFalse("compareAndSet with wrong mark", r.compareAndSet("a", "b", true, true));
        assertEquals("reference unchanged", "a", r.getReference());
        assertFalse("mark unchanged", r.isMarked());
    }

    public void testAtomicMarkableReferenceCompareAndSetWrongRef() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        assertFalse("compareAndSet with wrong reference", r.compareAndSet("z", "b", false, true));
        assertEquals("reference unchanged after wrong ref", "a", r.getReference());
    }

    public void testAtomicMarkableReferenceSet() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        r.set("x", true);
        assertEquals("set updates reference", "x", r.getReference());
        assertTrue("set updates mark", r.isMarked());
    }

    public void testAtomicMarkableReferenceAttemptMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        assertTrue("attemptMark with matching reference", r.attemptMark("a", true));
        assertTrue("mark updated", r.isMarked());
        assertEquals("reference kept", "a", r.getReference());
    }

    public void testAtomicMarkableReferenceAttemptMarkWrongRef() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        assertFalse("attemptMark with wrong reference", r.attemptMark("b", true));
        assertFalse("mark unchanged", r.isMarked());
    }

    public void testAtomicMarkableReferenceWeakCompareAndSet() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>("a", false);
        assertTrue("weakCompareAndSet on matching pair", r.weakCompareAndSet("a", "b", false, true));
        assertEquals("weakCompareAndSet reference", "b", r.getReference());
        assertTrue("weakCompareAndSet mark", r.isMarked());
    }

    // ---------------------------------------------------------------- AtomicIntegerFieldUpdater

    public void testIntUpdaterGetSet() {
        IntHolder h = new IntHolder(1);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("get reads field", 1, u.get(h));
        u.set(h, 5);
        assertEquals("set writes field", 5, h.value);
    }

    public void testIntUpdaterLazySet() {
        IntHolder h = new IntHolder(1);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        u.lazySet(h, 7);
        assertEquals("lazySet eventually visible", 7, u.get(h));
    }

    public void testIntUpdaterGetAndSet() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("getAndSet returns old", 3, u.getAndSet(h, 8));
        assertEquals("getAndSet stores new", 8, h.value);
    }

    public void testIntUpdaterCompareAndSetSuccess() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertTrue("compareAndSet on matching expect", u.compareAndSet(h, 3, 4));
        assertEquals("compareAndSet stores update", 4, h.value);
    }

    public void testIntUpdaterCompareAndSetFailure() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertFalse("compareAndSet on wrong expect", u.compareAndSet(h, 2, 4));
        assertEquals("failed compareAndSet keeps value", 3, h.value);
    }

    public void testIntUpdaterWeakCompareAndSet() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertTrue("weakCompareAndSet on matching expect", u.weakCompareAndSet(h, 3, 4));
        assertEquals("weakCompareAndSet stores update", 4, h.value);
    }

    public void testIntUpdaterGetAndIncrement() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("getAndIncrement returns old", 3, u.getAndIncrement(h));
        assertEquals("getAndIncrement increments", 4, h.value);
    }

    public void testIntUpdaterIncrementAndGet() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("incrementAndGet returns new", 4, u.incrementAndGet(h));
    }

    public void testIntUpdaterGetAndDecrement() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("getAndDecrement returns old", 3, u.getAndDecrement(h));
        assertEquals("getAndDecrement decrements", 2, h.value);
    }

    public void testIntUpdaterGetAndAdd() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("getAndAdd returns old", 3, u.getAndAdd(h, 5));
        assertEquals("getAndAdd adds", 8, h.value);
    }

    public void testIntUpdaterAddAndGet() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("addAndGet returns new", 1, u.addAndGet(h, -2));
    }

    public void testIntUpdaterUpdateAndGet() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("updateAndGet returns new", 6, u.updateAndGet(h, x -> x * 2));
        assertEquals("updateAndGet stores new", 6, h.value);
    }

    public void testIntUpdaterGetAndUpdate() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("getAndUpdate returns old", 3, u.getAndUpdate(h, x -> x + 1));
        assertEquals("getAndUpdate stores new", 4, h.value);
    }

    public void testIntUpdaterAccumulateAndGet() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("accumulateAndGet returns new", 8, u.accumulateAndGet(h, 5, (x, y) -> x + y));
        assertEquals("accumulateAndGet stores new", 8, h.value);
    }

    public void testIntUpdaterGetAndAccumulate() {
        IntHolder h = new IntHolder(3);
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertEquals("getAndAccumulate returns old", 3, u.getAndAccumulate(h, 5, (x, y) -> x + y));
        assertEquals("getAndAccumulate stores new", 8, h.value);
    }

    public void testIntUpdaterRejectsNonVolatile() {
        assertThrows("non-volatile int field rejected", IllegalArgumentException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(NonVolatileIntHolder.class, "value"));
    }

    public void testIntUpdaterRejectsWrongType() {
        assertThrows("String field rejected by int updater", IllegalArgumentException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(StringHolder.class, "value"));
    }

    public void testIntUpdaterMissingField() {
        assertThrows("missing field throws RuntimeException", RuntimeException.class,
                () -> AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "missing"));
    }

    // ---------------------------------------------------------------- AtomicLongFieldUpdater

    public void testLongUpdaterGetSet() {
        LongHolder h = new LongHolder(1L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("get reads field", 1L, u.get(h));
        u.set(h, 5L);
        assertEquals("set writes field", 5L, h.value);
    }

    public void testLongUpdaterCompareAndSet() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertTrue("compareAndSet on matching expect", u.compareAndSet(h, 3L, 4L));
        assertFalse("compareAndSet on wrong expect", u.compareAndSet(h, 3L, 5L));
        assertEquals("field after CAS calls", 4L, h.value);
    }

    public void testLongUpdaterGetAndIncrement() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("getAndIncrement returns old", 3L, u.getAndIncrement(h));
        assertEquals("getAndIncrement increments", 4L, h.value);
    }

    public void testLongUpdaterGetAndAdd() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("getAndAdd returns old", 3L, u.getAndAdd(h, 5L));
        assertEquals("getAndAdd adds", 8L, h.value);
    }

    public void testLongUpdaterAddAndGet() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("addAndGet returns new", 1L, u.addAndGet(h, -2L));
    }

    public void testLongUpdaterUpdateAndGet() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("updateAndGet returns new", 9L, u.updateAndGet(h, x -> x * 3));
        assertEquals("updateAndGet stores new", 9L, h.value);
    }

    public void testLongUpdaterGetAndUpdate() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("getAndUpdate returns old", 3L, u.getAndUpdate(h, x -> x + 1));
        assertEquals("getAndUpdate stores new", 4L, h.value);
    }

    public void testLongUpdaterAccumulateAndGet() {
        LongHolder h = new LongHolder(3L);
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        assertEquals("accumulateAndGet returns new", 15L, u.accumulateAndGet(h, 5L, (x, y) -> x * y));
        assertEquals("accumulateAndGet stores new", 15L, h.value);
    }

    public void testLongUpdaterRejectsNonVolatile() {
        assertThrows("non-volatile long field rejected", IllegalArgumentException.class,
                () -> AtomicLongFieldUpdater.newUpdater(NonVolatileLongHolder.class, "value"));
    }

    public void testLongUpdaterRejectsWrongType() {
        assertThrows("int field rejected by long updater", IllegalArgumentException.class,
                () -> AtomicLongFieldUpdater.newUpdater(IntHolder.class, "value"));
    }

    public void testLongUpdaterMissingField() {
        assertThrows("missing field throws RuntimeException", RuntimeException.class,
                () -> AtomicLongFieldUpdater.newUpdater(LongHolder.class, "missing"));
    }

    // ---------------------------------------------------------------- AtomicReferenceFieldUpdater

    public void testRefUpdaterGetSet() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        assertNull("initial field is null", u.get(h));
        u.set(h, "a");
        assertEquals("set writes field", "a", h.str);
        assertEquals("get reads field", "a", u.get(h));
    }

    public void testRefUpdaterLazySet() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.lazySet(h, "b");
        assertEquals("lazySet eventually visible", "b", u.get(h));
    }

    public void testRefUpdaterGetAndSet() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.set(h, "a");
        assertEquals("getAndSet returns old", "a", u.getAndSet(h, "b"));
        assertEquals("getAndSet stores new", "b", h.str);
    }

    public void testRefUpdaterCompareAndSetSuccess() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        String v = new String("a");
        u.set(h, v);
        assertTrue("compareAndSet on same instance", u.compareAndSet(h, v, "b"));
        assertEquals("compareAndSet stores update", "b", h.str);
    }

    public void testRefUpdaterCompareAndSetUsesIdentity() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.set(h, "b");
        assertFalse("compareAndSet with equal but distinct reference",
                u.compareAndSet(h, new String("b"), "c"));
        assertEquals("failed compareAndSet keeps value", "b", h.str);
    }

    public void testRefUpdaterWeakCompareAndSet() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.set(h, "a");
        assertTrue("weakCompareAndSet on matching expect", u.weakCompareAndSet(h, "a", "b"));
        assertEquals("weakCompareAndSet stores update", "b", h.str);
    }

    public void testRefUpdaterObjectField() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, Object> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, Object.class, "ref");
        u.set(h, Integer.valueOf(5));
        assertEquals("Object field holds Integer", Integer.valueOf(5), u.get(h));
        assertEquals("getAndSet returns old", Integer.valueOf(5), u.getAndSet(h, "s"));
        assertEquals("getAndSet stores new", "s", h.ref);
    }

    public void testRefUpdaterUpdateAndGet() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.set(h, "a");
        assertEquals("updateAndGet returns new", "a!", u.updateAndGet(h, s -> s + "!"));
        assertEquals("updateAndGet stores new", "a!", h.str);
    }

    public void testRefUpdaterGetAndUpdate() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.set(h, "a");
        assertEquals("getAndUpdate returns old", "a", u.getAndUpdate(h, s -> s + "?"));
        assertEquals("getAndUpdate stores new", "a?", h.str);
    }

    public void testRefUpdaterAccumulateAndGet() {
        RefHolder h = new RefHolder();
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "str");
        u.set(h, "a");
        assertEquals("accumulateAndGet returns new", "ab",
                u.accumulateAndGet(h, "b", (p, x) -> p + x));
        assertEquals("accumulateAndGet stores new", "ab", h.str);
    }

    public void testRefUpdaterRejectsVclassMismatch() {
        assertThrows("vclass mismatch throws ClassCastException", ClassCastException.class,
                () -> AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "ref"));
    }

    public void testRefUpdaterRejectsNonVolatile() {
        assertThrows("non-volatile reference field rejected", IllegalArgumentException.class,
                () -> AtomicReferenceFieldUpdater.newUpdater(NonVolatileRefHolder.class, Object.class, "ref"));
    }

    public void testRefUpdaterMissingField() {
        assertThrows("missing field throws RuntimeException", RuntimeException.class,
                () -> AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "missing"));
    }
}
