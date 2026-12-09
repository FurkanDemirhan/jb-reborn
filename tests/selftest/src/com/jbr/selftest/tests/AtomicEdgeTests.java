package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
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

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * Edge-case self-tests for java.util.concurrent.atomic on the compat layer.
 * The basic cases live in SmokeTests; this class covers boundaries, documented
 * exceptions, identity semantics, view/state round trips and the Java 8
 * update/accumulate members.
 */
public class AtomicEdgeTests {

    public AtomicEdgeTests() {
    }

    // ------------------------------------------------------------------
    // AtomicInteger
    // ------------------------------------------------------------------

    public void testAtomicIntegerGetAndUpdateReturnsPrevious() {
        AtomicInteger ai = new AtomicInteger(5);
        int prev = ai.getAndUpdate(x -> x * 2);
        assertEquals("getAndUpdate returns previous", 5, prev);
        assertEquals("getAndUpdate stores result", 10, ai.get());
    }

    public void testAtomicIntegerGetAndUpdateOnZero() {
        AtomicInteger ai = new AtomicInteger();
        int prev = ai.getAndUpdate(x -> x + 7);
        assertEquals("getAndUpdate from 0 returns 0", 0, prev);
        assertEquals("getAndUpdate from 0 stores 7", 7, ai.get());
    }

    public void testAtomicIntegerUpdateAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(5);
        int next = ai.updateAndGet(x -> x * 3);
        assertEquals("updateAndGet returns new", 15, next);
        assertEquals("updateAndGet stores new", 15, ai.get());
    }

    public void testAtomicIntegerUpdateAndGetIdentity() {
        AtomicInteger ai = new AtomicInteger(9);
        assertEquals("updateAndGet identity returns same", 9, ai.updateAndGet(x -> x));
    }

    public void testAtomicIntegerGetAndAccumulateReturnsPrevious() {
        AtomicInteger ai = new AtomicInteger(4);
        int prev = ai.getAndAccumulate(6, (a, b) -> a + b);
        assertEquals("getAndAccumulate returns previous", 4, prev);
        assertEquals("getAndAccumulate stores sum", 10, ai.get());
    }

    public void testAtomicIntegerAccumulateAndGetReturnsNew() {
        AtomicInteger ai = new AtomicInteger(4);
        int next = ai.accumulateAndGet(6, (a, b) -> a * b);
        assertEquals("accumulateAndGet returns new", 24, next);
        assertEquals("accumulateAndGet stores product", 24, ai.get());
    }

    public void testAtomicIntegerAccumulateArgumentOrder() {
        AtomicInteger ai = new AtomicInteger(10);
        // the function receives (current, x)
        int next = ai.accumulateAndGet(3, (a, b) -> a - b);
        assertEquals("accumulateAndGet passes current first", 7, next);
    }

    public void testAtomicIntegerGetAndUpdateWrapsAtMax() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        int prev = ai.getAndUpdate(x -> x + 1);
        assertEquals("getAndUpdate at MAX returns MAX", Integer.MAX_VALUE, prev);
        assertEquals("getAndUpdate at MAX wraps to MIN", Integer.MIN_VALUE, ai.get());
    }

    public void testAtomicIntegerUpdateAndGetWrapsAtMin() {
        AtomicInteger ai = new AtomicInteger(Integer.MIN_VALUE);
        assertEquals("updateAndGet at MIN wraps to MAX", Integer.MAX_VALUE, ai.updateAndGet(x -> x - 1));
    }

    public void testAtomicIntegerUpdateFunctionAppliedOnce() {
        final AtomicInteger ai = new AtomicInteger(3);
        final AtomicInteger calls = new AtomicInteger();
        int next = ai.updateAndGet(x -> {
            calls.incrementAndGet();
            return x + 4;
        });
        assertEquals("updateAndGet result", 7, next);
        assertEquals("updateAndGet calls function once", 1, calls.get());
    }

    public void testAtomicIntegerGetAndAddWrapsAtMax() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("getAndAdd at MAX returns MAX", Integer.MAX_VALUE, ai.getAndAdd(1));
        assertEquals("getAndAdd at MAX wraps to MIN", Integer.MIN_VALUE, ai.get());
    }

    public void testAtomicIntegerAddAndGetWrapsAtMin() {
        AtomicInteger ai = new AtomicInteger(Integer.MIN_VALUE);
        assertEquals("addAndGet at MIN wraps to MAX", Integer.MAX_VALUE, ai.addAndGet(-1));
    }

    public void testAtomicIntegerGetAndIncrementAtMax() {
        AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
        assertEquals("getAndIncrement at MAX returns MAX", Integer.MAX_VALUE, ai.getAndIncrement());
        assertEquals("getAndIncrement at MAX wraps", Integer.MIN_VALUE, ai.get());
    }

    public void testAtomicIntegerGetAndDecrementAtMin() {
        AtomicInteger ai = new AtomicInteger(Integer.MIN_VALUE);
        assertEquals("getAndDecrement at MIN returns MIN", Integer.MIN_VALUE, ai.getAndDecrement());
        assertEquals("getAndDecrement at MIN wraps", Integer.MAX_VALUE, ai.get());
    }

    public void testAtomicIntegerGetAndSetReturnsPrevious() {
        AtomicInteger ai = new AtomicInteger(11);
        assertEquals("getAndSet returns previous", 11, ai.getAndSet(12));
        assertEquals("getAndSet stores new", 12, ai.get());
    }

    public void testAtomicIntegerCompareAndSetFailsKeepsValue() {
        AtomicInteger ai = new AtomicInteger(1);
        assertFalse("cas with wrong expect fails", ai.compareAndSet(2, 3));
        assertEquals("failed cas keeps value", 1, ai.get());
    }

    public void testAtomicIntegerCompareAndSetSameValueSucceeds() {
        AtomicInteger ai = new AtomicInteger(1);
        assertTrue("cas same value succeeds", ai.compareAndSet(1, 1));
        assertEquals("cas same value unchanged", 1, ai.get());
    }

    public void testAtomicIntegerWeakCompareAndSetUpdates() {
        AtomicInteger ai = new AtomicInteger(1);
        assertTrue("weakCas succeeds", ai.weakCompareAndSet(1, 2));
        assertEquals("weakCas value", 2, ai.get());
        assertFalse("weakCas wrong expect fails", ai.weakCompareAndSet(1, 3));
        assertEquals("weakCas failure keeps value", 2, ai.get());
    }

    public void testAtomicIntegerLazySetIsVisible() {
        AtomicInteger ai = new AtomicInteger(1);
        ai.lazySet(5);
        assertEquals("lazySet visible", 5, ai.get());
    }

    public void testAtomicIntegerNumberConversions() {
        AtomicInteger ai = new AtomicInteger(7);
        assertEquals("intValue", 7, ai.intValue());
        assertEquals("longValue", 7L, ai.longValue());
        assertEquals("floatValue", 7.0, ai.floatValue(), 0.0);
        assertEquals("doubleValue", 7.0, ai.doubleValue(), 0.0);
    }

    public void testAtomicIntegerNumberConversionsNegative() {
        AtomicInteger ai = new AtomicInteger(-5);
        assertEquals("negative intValue", -5, ai.intValue());
        assertEquals("negative longValue", -5L, ai.longValue());
        assertEquals("negative floatValue", -5.0, ai.floatValue(), 0.0);
        assertEquals("negative doubleValue", -5.0, ai.doubleValue(), 0.0);
    }

    public void testAtomicIntegerToStringForm() {
        AtomicInteger ai = new AtomicInteger(-42);
        assertEquals("toString", "-42", ai.toString());
    }

    public void testAtomicIntegerDefaultIsZero() {
        AtomicInteger ai = new AtomicInteger();
        assertEquals("default value is 0", 0, ai.get());
        assertEquals("default toString", "0", ai.toString());
    }

    public void testAtomicIntegerSetAndGet() {
        AtomicInteger ai = new AtomicInteger();
        ai.set(-1);
        assertEquals("set then get", -1, ai.get());
    }

    // ------------------------------------------------------------------
    // AtomicLong
    // ------------------------------------------------------------------

    public void testAtomicLongGetAndUpdate() {
        AtomicLong al = new AtomicLong(5L);
        assertEquals("long getAndUpdate returns previous", 5L, al.getAndUpdate(x -> x * 2));
        assertEquals("long getAndUpdate stores result", 10L, al.get());
    }

    public void testAtomicLongUpdateAndGet() {
        AtomicLong al = new AtomicLong(5L);
        assertEquals("long updateAndGet returns new", 15L, al.updateAndGet(x -> x * 3));
    }

    public void testAtomicLongGetAndAccumulate() {
        AtomicLong al = new AtomicLong(5L);
        assertEquals("long getAndAccumulate returns previous", 5L, al.getAndAccumulate(3L, (a, b) -> a + b));
        assertEquals("long getAndAccumulate stores sum", 8L, al.get());
    }

    public void testAtomicLongAccumulateAndGet() {
        AtomicLong al = new AtomicLong(5L);
        assertEquals("long accumulateAndGet returns new", 15L, al.accumulateAndGet(3L, (a, b) -> a * b));
    }

    public void testAtomicLongOverflowAtMax() {
        AtomicLong al = new AtomicLong(Long.MAX_VALUE);
        assertEquals("long getAndIncrement at MAX returns MAX", Long.MAX_VALUE, al.getAndIncrement());
        assertEquals("long getAndIncrement at MAX wraps", Long.MIN_VALUE, al.get());
    }

    public void testAtomicLongAddAndGetCrossesZero() {
        AtomicLong al = new AtomicLong(Long.MAX_VALUE);
        assertEquals("MAX + MIN == -1", -1L, al.addAndGet(Long.MIN_VALUE));
    }

    public void testAtomicLongGetAndAddReturnsPrevious() {
        AtomicLong al = new AtomicLong(100L);
        assertEquals("long getAndAdd returns previous", 100L, al.getAndAdd(-30L));
        assertEquals("long getAndAdd stores result", 70L, al.get());
    }

    public void testAtomicLongIntValueNarrows() {
        AtomicLong al = new AtomicLong(0x1FFFFFFFFL);
        assertEquals("intValue narrows to low 32 bits", -1, al.intValue());
        assertEquals("longValue keeps value", 0x1FFFFFFFFL, al.longValue());
    }

    public void testAtomicLongFloatAndDouble() {
        AtomicLong al = new AtomicLong(7L);
        assertEquals("long floatValue", 7.0, al.floatValue(), 0.0);
        assertEquals("long doubleValue", 7.0, al.doubleValue(), 0.0);
    }

    public void testAtomicLongCompareAndSetBeyondInt() {
        AtomicLong al = new AtomicLong(0x1_0000_0000L);
        assertTrue("cas above int range", al.compareAndSet(0x1_0000_0000L, 0x1_0000_0001L));
        assertEquals("value above int range", 0x1_0000_0001L, al.get());
    }

    public void testAtomicLongGetAndDecrementAtMin() {
        AtomicLong al = new AtomicLong(Long.MIN_VALUE);
        assertEquals("long getAndDecrement at MIN returns MIN", Long.MIN_VALUE, al.getAndDecrement());
        assertEquals("long getAndDecrement at MIN wraps", Long.MAX_VALUE, al.get());
    }

    public void testAtomicLongToString() {
        assertEquals("long toString", "-9223372036854775808", new AtomicLong(Long.MIN_VALUE).toString());
    }

    public void testAtomicLongWeakCompareAndSet() {
        AtomicLong al = new AtomicLong(3L);
        assertTrue("long weakCas", al.weakCompareAndSet(3L, 4L));
        assertEquals("long weakCas value", 4L, al.get());
    }

    // ------------------------------------------------------------------
    // AtomicBoolean
    // ------------------------------------------------------------------

    public void testAtomicBooleanDefaultFalse() {
        AtomicBoolean ab = new AtomicBoolean();
        assertFalse("default is false", ab.get());
        assertEquals("default toString", "false", ab.toString());
    }

    public void testAtomicBooleanGetAndSet() {
        AtomicBoolean ab = new AtomicBoolean(true);
        assertTrue("getAndSet returns previous", ab.getAndSet(false));
        assertFalse("getAndSet stores new", ab.get());
    }

    public void testAtomicBooleanCompareAndSetFailure() {
        AtomicBoolean ab = new AtomicBoolean(false);
        assertFalse("cas wrong expect fails", ab.compareAndSet(true, true));
        assertFalse("failed cas keeps value", ab.get());
    }

    public void testAtomicBooleanWeakCompareAndSet() {
        AtomicBoolean ab = new AtomicBoolean(false);
        assertTrue("weakCas succeeds", ab.weakCompareAndSet(false, true));
        assertTrue("weakCas value", ab.get());
    }

    public void testAtomicBooleanLazySet() {
        AtomicBoolean ab = new AtomicBoolean();
        ab.lazySet(true);
        assertTrue("lazySet visible", ab.get());
    }

    public void testAtomicBooleanCompareAndSetSameValue() {
        AtomicBoolean ab = new AtomicBoolean(true);
        assertTrue("cas same value succeeds", ab.compareAndSet(true, true));
        assertTrue("cas same value unchanged", ab.get());
    }

    public void testAtomicBooleanToStringAfterSet() {
        AtomicBoolean ab = new AtomicBoolean();
        ab.set(true);
        assertEquals("toString after set", "true", ab.toString());
    }

    // ------------------------------------------------------------------
    // AtomicReference
    // ------------------------------------------------------------------

    public void testAtomicReferenceDefaultNull() {
        AtomicReference<String> ar = new AtomicReference<String>();
        assertNull("default reference is null", ar.get());
        assertEquals("null toString", "null", ar.toString());
    }

    public void testAtomicReferenceGetAndSetNull() {
        AtomicReference<String> ar = new AtomicReference<String>("a");
        assertEquals("getAndSet returns previous", "a", ar.getAndSet(null));
        assertNull("getAndSet stores null", ar.get());
    }

    public void testAtomicReferenceCompareAndSetUsesIdentity() {
        AtomicReference<String> ar = new AtomicReference<String>("x");
        assertFalse("cas equal-but-not-same fails", ar.compareAndSet(new String("x"), "y"));
        assertEquals("value unchanged after identity failure", "x", ar.get());
    }

    public void testAtomicReferenceCompareAndSetSameReference() {
        String s = new String("x");
        AtomicReference<String> ar = new AtomicReference<String>(s);
        assertTrue("cas same reference succeeds", ar.compareAndSet(s, "y"));
        assertEquals("cas same reference stores new", "y", ar.get());
    }

    public void testAtomicReferenceGetAndUpdate() {
        AtomicReference<String> ar = new AtomicReference<String>("a");
        assertEquals("ref getAndUpdate returns previous", "a", ar.getAndUpdate(s -> s + "b"));
        assertEquals("ref getAndUpdate stores result", "ab", ar.get());
    }

    public void testAtomicReferenceUpdateAndGet() {
        AtomicReference<String> ar = new AtomicReference<String>("a");
        assertEquals("ref updateAndGet returns new", "ab", ar.updateAndGet(s -> s + "b"));
    }

    public void testAtomicReferenceGetAndAccumulate() {
        AtomicReference<Integer> ar = new AtomicReference<Integer>(2);
        assertEquals("ref getAndAccumulate returns previous", Integer.valueOf(2),
                ar.getAndAccumulate(3, (a, b) -> a + b));
        assertEquals("ref getAndAccumulate stores sum", Integer.valueOf(5), ar.get());
    }

    public void testAtomicReferenceAccumulateAndGet() {
        AtomicReference<Integer> ar = new AtomicReference<Integer>(2);
        assertEquals("ref accumulateAndGet returns new", Integer.valueOf(6),
                ar.accumulateAndGet(3, (a, b) -> a * b));
    }

    public void testAtomicReferenceSetNull() {
        AtomicReference<String> ar = new AtomicReference<String>("a");
        ar.set(null);
        assertNull("set null", ar.get());
    }

    // ------------------------------------------------------------------
    // AtomicMarkableReference
    // ------------------------------------------------------------------

    public void testAtomicMarkableInitialState() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", true);
        assertEquals("markable reference", "a", mr.getReference());
        assertTrue("markable mark", mr.isMarked());
    }

    public void testAtomicMarkableGetHolder() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", true);
        boolean[] holder = new boolean[1];
        assertEquals("markable get returns reference", "a", mr.get(holder));
        assertTrue("markable get fills holder", holder[0]);
    }

    public void testAtomicMarkableCompareAndSet() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        assertTrue("markable cas succeeds", mr.compareAndSet("a", "b", false, true));
        assertEquals("markable cas reference", "b", mr.getReference());
        assertTrue("markable cas mark", mr.isMarked());
    }

    public void testAtomicMarkableCompareAndSetWrongMark() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        assertFalse("markable cas wrong mark fails", mr.compareAndSet("a", "b", true, true));
        assertEquals("markable value unchanged", "a", mr.getReference());
    }

    public void testAtomicMarkableCompareAndSetUsesIdentity() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        assertFalse("markable cas identity", mr.compareAndSet(new String("a"), "b", false, true));
    }

    public void testAtomicMarkableAttemptMark() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        assertTrue("attemptMark flips", mr.attemptMark("a", true));
        assertTrue("attemptMark result", mr.isMarked());
        assertTrue("attemptMark same mark succeeds", mr.attemptMark("a", true));
    }

    public void testAtomicMarkableAttemptMarkWrongReference() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        assertFalse("attemptMark wrong ref fails", mr.attemptMark("b", true));
        assertFalse("mark unchanged", mr.isMarked());
    }

    public void testAtomicMarkableSet() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        mr.set("b", true);
        assertEquals("markable set reference", "b", mr.getReference());
        assertTrue("markable set mark", mr.isMarked());
        mr.set("b", true);
        assertEquals("markable set same reference", "b", mr.getReference());
    }

    public void testAtomicMarkableWeakCompareAndSet() {
        AtomicMarkableReference<String> mr = new AtomicMarkableReference<String>("a", false);
        assertTrue("markable weakCas", mr.weakCompareAndSet("a", "c", false, true));
        assertEquals("markable weakCas value", "c", mr.getReference());
    }

    // ------------------------------------------------------------------
    // AtomicStampedReference
    // ------------------------------------------------------------------

    public void testAtomicStampedInitialState() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 7);
        assertEquals("stamped reference", "a", sr.getReference());
        assertEquals("stamped stamp", 7, sr.getStamp());
    }

    public void testAtomicStampedGetHolder() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 7);
        int[] holder = new int[1];
        assertEquals("stamped get returns reference", "a", sr.get(holder));
        assertEquals("stamped get fills holder", 7, holder[0]);
    }

    public void testAtomicStampedCompareAndSet() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        assertTrue("stamped cas succeeds", sr.compareAndSet("a", "b", 1, 2));
        assertEquals("stamped cas reference", "b", sr.getReference());
        assertEquals("stamped cas stamp", 2, sr.getStamp());
    }

    public void testAtomicStampedCompareAndSetWrongStamp() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        assertFalse("stamped cas wrong stamp fails", sr.compareAndSet("a", "b", 2, 3));
        assertEquals("stamped unchanged reference", "a", sr.getReference());
        assertEquals("stamped unchanged stamp", 1, sr.getStamp());
    }

    public void testAtomicStampedCompareAndSetUsesIdentity() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        assertFalse("stamped cas identity", sr.compareAndSet(new String("a"), "b", 1, 2));
    }

    public void testAtomicStampedAttemptStamp() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        assertTrue("attemptStamp updates", sr.attemptStamp("a", 5));
        assertEquals("attemptStamp result", 5, sr.getStamp());
        assertTrue("attemptStamp same stamp succeeds", sr.attemptStamp("a", 5));
    }

    public void testAtomicStampedAttemptStampWrongReference() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        assertFalse("attemptStamp wrong ref fails", sr.attemptStamp("b", 5));
        assertEquals("stamp unchanged", 1, sr.getStamp());
    }

    public void testAtomicStampedSet() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        sr.set("b", 2);
        assertEquals("stamped set reference", "b", sr.getReference());
        assertEquals("stamped set stamp", 2, sr.getStamp());
    }

    public void testAtomicStampedWeakCompareAndSet() {
        AtomicStampedReference<String> sr = new AtomicStampedReference<String>("a", 1);
        assertTrue("stamped weakCas", sr.weakCompareAndSet("a", "b", 1, 2));
        assertEquals("stamped weakCas stamp", 2, sr.getStamp());
    }

    // ------------------------------------------------------------------
    // AtomicIntegerArray
    // ------------------------------------------------------------------

    public void testAtomicIntegerArrayLengthConstructorZeros() {
        AtomicIntegerArray a = new AtomicIntegerArray(3);
        assertEquals("intArray length", 3, a.length());
        assertEquals("intArray zero at 0", 0, a.get(0));
        assertEquals("intArray zero at 2", 0, a.get(2));
    }

    public void testAtomicIntegerArrayCopiesInput() {
        int[] src = new int[]{1, 2, 3};
        AtomicIntegerArray a = new AtomicIntegerArray(src);
        a.set(0, 99);
        assertEquals("constructor copies input", 1, src[0]);
        assertEquals("intArray copied value", 99, a.get(0));
    }

    public void testAtomicIntegerArrayNullConstructor() {
        assertThrows("intArray null constructor throws NPE", NullPointerException.class, new Block() {
            public void run() {
                new AtomicIntegerArray((int[]) null);
            }
        });
    }

    public void testAtomicIntegerArrayNegativeLength() {
        assertThrows("intArray negative length", NegativeArraySizeException.class, new Block() {
            public void run() {
                new AtomicIntegerArray(-1);
            }
        });
    }

    public void testAtomicIntegerArrayGetSet() {
        AtomicIntegerArray a = new AtomicIntegerArray(2);
        a.set(1, 42);
        assertEquals("intArray set/get", 42, a.get(1));
        assertEquals("intArray neighbour untouched", 0, a.get(0));
    }

    public void testAtomicIntegerArrayGetAndSetReturnsOld() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{5});
        assertEquals("intArray getAndSet returns old", 5, a.getAndSet(0, 6));
        assertEquals("intArray getAndSet stores new", 6, a.get(0));
    }

    public void testAtomicIntegerArrayCompareAndSet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{5});
        assertTrue("intArray cas succeeds", a.compareAndSet(0, 5, 6));
        assertEquals("intArray cas value", 6, a.get(0));
        assertFalse("intArray cas wrong expect", a.compareAndSet(0, 5, 7));
        assertEquals("intArray cas failure keeps value", 6, a.get(0));
    }

    public void testAtomicIntegerArrayWeakCompareAndSet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{5});
        assertTrue("intArray weakCas", a.weakCompareAndSet(0, 5, 6));
        assertEquals("intArray weakCas value", 6, a.get(0));
    }

    public void testAtomicIntegerArrayGetNegativeOutOfBounds() {
        final AtomicIntegerArray a = new AtomicIntegerArray(3);
        assertThrows("intArray get(-1) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.get(-1);
            }
        });
    }

    public void testAtomicIntegerArrayGetUpperOutOfBounds() {
        final AtomicIntegerArray a = new AtomicIntegerArray(3);
        assertThrows("intArray get(length) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.get(3);
            }
        });
    }

    public void testAtomicIntegerArraySetOutOfBounds() {
        final AtomicIntegerArray a = new AtomicIntegerArray(3);
        assertThrows("intArray set(length) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.set(3, 1);
            }
        });
    }

    public void testAtomicIntegerArrayGetAndSetOutOfBounds() {
        final AtomicIntegerArray a = new AtomicIntegerArray(3);
        assertThrows("intArray getAndSet(-1) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.getAndSet(-1, 1);
            }
        });
    }

    public void testAtomicIntegerArrayIncrementWraps() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{Integer.MAX_VALUE});
        assertEquals("intArray incrementAndGet wraps", Integer.MIN_VALUE, a.incrementAndGet(0));
        assertEquals("intArray decrementAndGet wraps", Integer.MAX_VALUE, a.decrementAndGet(0));
    }

    public void testAtomicIntegerArrayAddAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{10});
        assertEquals("intArray addAndGet", 13, a.addAndGet(0, 3));
        assertEquals("intArray addAndGet negative", 10, a.addAndGet(0, -3));
    }

    public void testAtomicIntegerArrayGetAndAddReturnsPrevious() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{10});
        assertEquals("intArray getAndAdd returns previous", 10, a.getAndAdd(0, 5));
        assertEquals("intArray getAndAdd stores result", 15, a.get(0));
    }

    public void testAtomicIntegerArrayToString() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{1, 2, 3});
        assertEquals("intArray toString", "[1, 2, 3]", a.toString());
    }

    public void testAtomicIntegerArrayEmptyToString() {
        assertEquals("empty intArray toString", "[]", new AtomicIntegerArray(0).toString());
    }

    public void testAtomicIntegerArrayGetAndUpdate() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{4});
        assertEquals("intArray getAndUpdate previous", 4, a.getAndUpdate(0, x -> x + 1));
        assertEquals("intArray getAndUpdate result", 5, a.get(0));
    }

    public void testAtomicIntegerArrayUpdateAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{4});
        assertEquals("intArray updateAndGet new", 8, a.updateAndGet(0, x -> x * 2));
    }

    public void testAtomicIntegerArrayGetAndAccumulate() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{4});
        assertEquals("intArray getAndAccumulate previous", 4, a.getAndAccumulate(0, 3, (x, y) -> x * y));
        assertEquals("intArray getAndAccumulate result", 12, a.get(0));
    }

    public void testAtomicIntegerArrayAccumulateAndGet() {
        AtomicIntegerArray a = new AtomicIntegerArray(new int[]{4});
        assertEquals("intArray accumulateAndGet new", 7, a.accumulateAndGet(0, 3, (x, y) -> x + y));
    }

    public void testAtomicIntegerArrayLazySet() {
        AtomicIntegerArray a = new AtomicIntegerArray(1);
        a.lazySet(0, 9);
        assertEquals("intArray lazySet visible", 9, a.get(0));
    }

    public void testAtomicIntegerArrayIncrementIndexOutOfBounds() {
        final AtomicIntegerArray a = new AtomicIntegerArray(1);
        assertThrows("intArray incrementAndGet(1) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.incrementAndGet(1);
            }
        });
    }

    public void testAtomicIntegerArraySerializationRoundTrip() throws Exception {
        AtomicIntegerArray original = new AtomicIntegerArray(new int[]{1, 2, 3});
        AtomicIntegerArray copy = (AtomicIntegerArray) serializeRoundTrip(original);
        assertEquals("intArray serialized length", 3, copy.length());
        assertEquals("intArray serialized value", 2, copy.get(1));
        copy.set(1, 20);
        assertEquals("intArray copy independent", 2, original.get(1));
    }

    // ------------------------------------------------------------------
    // AtomicLongArray
    // ------------------------------------------------------------------

    public void testAtomicLongArrayLengthConstructorZeros() {
        AtomicLongArray a = new AtomicLongArray(2);
        assertEquals("longArray length", 2, a.length());
        assertEquals("longArray zero", 0L, a.get(0));
    }

    public void testAtomicLongArrayCopiesInput() {
        long[] src = new long[]{1L, 2L};
        AtomicLongArray a = new AtomicLongArray(src);
        a.set(0, 99L);
        assertEquals("longArray constructor copies", 1L, src[0]);
    }

    public void testAtomicLongArrayGetSet() {
        AtomicLongArray a = new AtomicLongArray(2);
        a.set(1, 0x1_0000_0000L);
        assertEquals("longArray set/get", 0x1_0000_0000L, a.get(1));
    }

    public void testAtomicLongArrayGetAndAdd() {
        AtomicLongArray a = new AtomicLongArray(new long[]{10L});
        assertEquals("longArray getAndAdd previous", 10L, a.getAndAdd(0, 5L));
        assertEquals("longArray getAndAdd result", 15L, a.get(0));
    }

    public void testAtomicLongArrayCompareAndSet() {
        AtomicLongArray a = new AtomicLongArray(new long[]{5L});
        assertTrue("longArray cas", a.compareAndSet(0, 5L, 6L));
        assertEquals("longArray cas value", 6L, a.get(0));
    }

    public void testAtomicLongArrayOutOfBounds() {
        final AtomicLongArray a = new AtomicLongArray(2);
        assertThrows("longArray get(2) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.get(2);
            }
        });
    }

    public void testAtomicLongArrayToString() {
        AtomicLongArray a = new AtomicLongArray(new long[]{1L, -2L});
        assertEquals("longArray toString", "[1, -2]", a.toString());
    }

    public void testAtomicLongArrayUpdateAndGet() {
        AtomicLongArray a = new AtomicLongArray(new long[]{3L});
        assertEquals("longArray updateAndGet", 4L, a.updateAndGet(0, x -> x + 1));
    }

    public void testAtomicLongArrayAccumulateAndGet() {
        AtomicLongArray a = new AtomicLongArray(new long[]{3L});
        assertEquals("longArray accumulateAndGet", 9L, a.accumulateAndGet(0, 3L, (x, y) -> x * y));
    }

    // ------------------------------------------------------------------
    // AtomicReferenceArray
    // ------------------------------------------------------------------

    public void testAtomicReferenceArrayLengthConstructorNulls() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(3);
        assertEquals("refArray length", 3, a.length());
        assertNull("refArray initial null", a.get(0));
    }

    public void testAtomicReferenceArrayCopiesInput() {
        String[] src = new String[]{"a", "b"};
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(src);
        a.set(0, "z");
        assertEquals("refArray constructor copies", "a", src[0]);
    }

    public void testAtomicReferenceArrayNullConstructor() {
        assertThrows("refArray null constructor throws NPE", NullPointerException.class, new Block() {
            public void run() {
                new AtomicReferenceArray<String>((String[]) null);
            }
        });
    }

    public void testAtomicReferenceArraySetGet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(2);
        a.set(1, "x");
        assertEquals("refArray set/get", "x", a.get(1));
        assertNull("refArray neighbour null", a.get(0));
    }

    public void testAtomicReferenceArrayGetAndSet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[]{"a"});
        assertEquals("refArray getAndSet previous", "a", a.getAndSet(0, "b"));
        assertEquals("refArray getAndSet result", "b", a.get(0));
    }

    public void testAtomicReferenceArrayCompareAndSetIdentity() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[]{"x"});
        assertFalse("refArray cas identity", a.compareAndSet(0, new String("x"), "y"));
        assertEquals("refArray value unchanged", "x", a.get(0));
        assertTrue("refArray cas same reference", a.compareAndSet(0, a.get(0), "y"));
    }

    public void testAtomicReferenceArrayOutOfBounds() {
        final AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(1);
        assertThrows("refArray get(1) throws IOOBE", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                a.get(1);
            }
        });
    }

    public void testAtomicReferenceArrayToString() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(2);
        a.set(0, "x");
        assertEquals("refArray toString", "[x, null]", a.toString());
    }

    public void testAtomicReferenceArrayUpdateAndGet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<String>(new String[]{"a"});
        assertEquals("refArray updateAndGet", "ab", a.updateAndGet(0, s -> s + "b"));
    }

    public void testAtomicReferenceArrayAccumulateAndGet() {
        AtomicReferenceArray<Integer> a = new AtomicReferenceArray<Integer>(new Integer[]{2});
        assertEquals("refArray accumulateAndGet", Integer.valueOf(6), a.accumulateAndGet(0, 3, (x, y) -> x * y));
    }

    // ------------------------------------------------------------------
    // Field updaters
    // ------------------------------------------------------------------

    public void testIntUpdaterBasic() {
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        IntHolder h = new IntHolder(10);
        assertEquals("intUpdater get", 10, u.get(h));
        u.set(h, 20);
        assertEquals("intUpdater set", 20, h.value);
        assertTrue("intUpdater cas", u.compareAndSet(h, 20, 30));
        assertEquals("intUpdater cas value", 30, h.value);
        assertFalse("intUpdater cas wrong expect", u.compareAndSet(h, 20, 40));
        assertEquals("intUpdater failed cas keeps value", 30, h.value);
    }

    public void testIntUpdaterIncrementFamily() {
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        IntHolder h = new IntHolder(10);
        assertEquals("intUpdater getAndIncrement previous", 10, u.getAndIncrement(h));
        assertEquals("intUpdater incrementAndGet", 12, u.incrementAndGet(h));
        assertEquals("intUpdater getAndDecrement previous", 12, u.getAndDecrement(h));
        assertEquals("intUpdater decrementAndGet", 10, u.decrementAndGet(h));
        assertEquals("intUpdater getAndAdd previous", 10, u.getAndAdd(h, 5));
        assertEquals("intUpdater addAndGet", 20, u.addAndGet(h, 5));
        assertEquals("intUpdater getAndSet previous", 20, u.getAndSet(h, 7));
        assertEquals("intUpdater getAndSet value", 7, h.value);
    }

    public void testIntUpdaterUpdateFamily() {
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        IntHolder h = new IntHolder(5);
        assertEquals("intUpdater getAndUpdate previous", 5, u.getAndUpdate(h, x -> x * 3));
        assertEquals("intUpdater after getAndUpdate", 15, h.value);
        assertEquals("intUpdater updateAndGet new", 16, u.updateAndGet(h, x -> x + 1));
        assertEquals("intUpdater getAndAccumulate previous", 16, u.getAndAccumulate(h, 4, (a, b) -> a * b));
        assertEquals("intUpdater after getAndAccumulate", 64, h.value);
        assertEquals("intUpdater accumulateAndGet new", 68, u.accumulateAndGet(h, 4, (a, b) -> a + b));
    }

    public void testIntUpdaterLazySetAndWeakCas() {
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        IntHolder h = new IntHolder();
        u.lazySet(h, 9);
        assertEquals("intUpdater lazySet visible", 9, h.value);
        assertTrue("intUpdater weakCas", u.weakCompareAndSet(h, 9, 10));
        assertEquals("intUpdater weakCas value", 10, h.value);
    }

    public void testIntUpdaterRejectsNonVolatile() {
        assertThrows("intUpdater non-volatile field", IllegalArgumentException.class, new Block() {
            public void run() {
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "plain");
            }
        });
    }

    public void testIntUpdaterRejectsWrongType() {
        assertThrows("intUpdater long field", IllegalArgumentException.class, new Block() {
            public void run() {
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "longValue");
            }
        });
    }

    public void testIntUpdaterMissingField() {
        assertThrows("intUpdater missing field", RuntimeException.class, new Block() {
            public void run() {
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "noSuchField");
            }
        });
    }

    public void testIntUpdaterAcceptsSubclass() {
        AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        IntSubHolder sub = new IntSubHolder(5);
        assertEquals("intUpdater subclass get", 5, u.get(sub));
        assertTrue("intUpdater subclass cas", u.compareAndSet(sub, 5, 6));
        assertEquals("intUpdater subclass value", 6, sub.value);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testIntUpdaterRejectsForeignObject() {
        final AtomicIntegerFieldUpdater<IntHolder> u =
                AtomicIntegerFieldUpdater.newUpdater(IntHolder.class, "value");
        assertThrows("intUpdater foreign object", ClassCastException.class, new Block() {
            public void run() {
                ((AtomicIntegerFieldUpdater) u).get("not a holder");
            }
        });
    }

    public void testLongUpdaterBasic() {
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        LongHolder h = new LongHolder(0x1_0000_0000L);
        assertEquals("longUpdater get", 0x1_0000_0000L, u.get(h));
        assertTrue("longUpdater cas", u.compareAndSet(h, 0x1_0000_0000L, 0x1_0000_0001L));
        assertEquals("longUpdater cas value", 0x1_0000_0001L, h.value);
    }

    public void testLongUpdaterAddFamily() {
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        LongHolder h = new LongHolder(10L);
        assertEquals("longUpdater getAndAdd previous", 10L, u.getAndAdd(h, 5L));
        assertEquals("longUpdater addAndGet", 20L, u.addAndGet(h, 5L));
        assertEquals("longUpdater incrementAndGet", 21L, u.incrementAndGet(h));
        assertEquals("longUpdater getAndIncrement previous", 21L, u.getAndIncrement(h));
    }

    public void testLongUpdaterUpdateFamily() {
        AtomicLongFieldUpdater<LongHolder> u =
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "value");
        LongHolder h = new LongHolder(5L);
        assertEquals("longUpdater getAndUpdate previous", 5L, u.getAndUpdate(h, x -> x * 2));
        assertEquals("longUpdater updateAndGet", 11L, u.updateAndGet(h, x -> x + 1));
        assertEquals("longUpdater getAndAccumulate previous", 11L, u.getAndAccumulate(h, 2L, (a, b) -> a + b));
        assertEquals("longUpdater accumulateAndGet", 16L, u.accumulateAndGet(h, 3L, (a, b) -> a + b));
    }

    public void testLongUpdaterRejectsNonVolatile() {
        assertThrows("longUpdater non-volatile field", IllegalArgumentException.class, new Block() {
            public void run() {
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "plain");
            }
        });
    }

    public void testLongUpdaterRejectsWrongType() {
        assertThrows("longUpdater int field", IllegalArgumentException.class, new Block() {
            public void run() {
                AtomicLongFieldUpdater.newUpdater(LongHolder.class, "intValue");
            }
        });
    }

    public void testRefUpdaterBasic() {
        AtomicReferenceFieldUpdater<RefHolder, Object> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, Object.class, "ref");
        RefHolder h = new RefHolder();
        assertNull("refUpdater initial null", u.get(h));
        u.set(h, "a");
        assertEquals("refUpdater set", "a", h.ref);
        assertTrue("refUpdater cas", u.compareAndSet(h, "a", "b"));
        assertFalse("refUpdater cas identity", u.compareAndSet(h, new String("b"), "c"));
        assertEquals("refUpdater getAndSet previous", "b", u.getAndSet(h, "d"));
        assertEquals("refUpdater getAndSet value", "d", h.ref);
    }

    public void testRefUpdaterUpdateFamily() {
        AtomicReferenceFieldUpdater<RefHolder, Object> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, Object.class, "ref");
        RefHolder h = new RefHolder();
        h.ref = "d";
        assertEquals("refUpdater getAndUpdate previous", "d", u.getAndUpdate(h, s -> s + "!"));
        assertEquals("refUpdater after getAndUpdate", "d!", h.ref);
        assertEquals("refUpdater updateAndGet", "d!!", u.updateAndGet(h, s -> s + "!"));
        assertEquals("refUpdater getAndAccumulate previous", "d!!",
                u.getAndAccumulate(h, "?", (a, b) -> (String) a + (String) b));
        assertEquals("refUpdater after getAndAccumulate", "d!!?", h.ref);
        assertEquals("refUpdater accumulateAndGet", "d!!??",
                u.accumulateAndGet(h, "?", (a, b) -> (String) a + (String) b));
    }

    public void testRefUpdaterStringField() {
        AtomicReferenceFieldUpdater<RefHolder, String> u =
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "text");
        RefHolder h = new RefHolder();
        u.set(h, "x");
        assertEquals("string refUpdater set", "x", h.text);
        assertTrue("string refUpdater cas", u.compareAndSet(h, "x", "y"));
        assertEquals("string refUpdater value", "y", h.text);
    }

    public void testRefUpdaterRejectsNonVolatile() {
        assertThrows("refUpdater non-volatile field", IllegalArgumentException.class, new Block() {
            public void run() {
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "plainText");
            }
        });
    }

    public void testRefUpdaterRejectsWrongVclass() {
        assertThrows("refUpdater wrong vclass", RuntimeException.class, new Block() {
            public void run() {
                AtomicReferenceFieldUpdater.newUpdater(RefHolder.class, String.class, "ref");
            }
        });
    }

    // ------------------------------------------------------------------
    // Serialization
    // ------------------------------------------------------------------

    public void testAtomicIntegerSerializationRoundTrip() throws Exception {
        AtomicInteger original = new AtomicInteger(42);
        AtomicInteger copy = (AtomicInteger) serializeRoundTrip(original);
        assertNotNull("deserialized AtomicInteger", copy);
        assertEquals("deserialized value", 42, copy.get());
        assertTrue("copy independent cas", copy.compareAndSet(42, 43));
        assertEquals("original unchanged", 42, original.get());
    }

    // ------------------------------------------------------------------
    // Helpers and holder types
    // ------------------------------------------------------------------

    private static Object serializeRoundTrip(Object o) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(o);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        Object result = in.readObject();
        in.close();
        return result;
    }

    public static class IntHolder {
        public volatile int value;
        public volatile long longValue;
        public int plain;

        public IntHolder() {
        }

        public IntHolder(int v) {
            value = v;
        }
    }

    public static class IntSubHolder extends IntHolder {
        public IntSubHolder(int v) {
            super(v);
        }
    }

    public static class LongHolder {
        public volatile long value;
        public volatile int intValue;
        public long plain;

        public LongHolder() {
        }

        public LongHolder(long v) {
            value = v;
        }
    }

    public static class RefHolder {
        public volatile Object ref;
        public volatile String text;
        public String plainText;
    }
}
