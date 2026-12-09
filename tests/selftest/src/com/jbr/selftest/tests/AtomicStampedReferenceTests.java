package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

import java.util.concurrent.atomic.AtomicStampedReference;

/**
 * Behaviour of {@link AtomicStampedReference} as documented by the API 29 Javadoc:
 * an object reference plus an integer stamp updated atomically, with identity
 * comparison of the reference.
 */
public class AtomicStampedReferenceTests {

    // ---------------------------------------------------------------- constructor

    public void testConstructorStoresReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("init", 0);
        assertEquals("constructor stores the reference", "init", asr.getReference());
    }

    public void testConstructorStoresStamp() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("init", 7);
        assertEquals("constructor stores the stamp", 7, asr.getStamp());
    }

    public void testConstructorAcceptsNullReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(null, 0);
        assertNull("constructor accepts a null reference", asr.getReference());
        assertEquals("stamp is kept with a null reference", 0, asr.getStamp());
    }

    public void testConstructorAcceptsExtremeStamps() {
        AtomicStampedReference<Object> min = new AtomicStampedReference<Object>("a", Integer.MIN_VALUE);
        AtomicStampedReference<Object> max = new AtomicStampedReference<Object>("b", Integer.MAX_VALUE);
        assertEquals("Integer.MIN_VALUE stamp is kept", Integer.MIN_VALUE, min.getStamp());
        assertEquals("Integer.MAX_VALUE stamp is kept", Integer.MAX_VALUE, max.getStamp());
    }

    // ---------------------------------------------------------------- getReference / getStamp

    public void testGetReferenceAfterConstruction() {
        Object ref = new Object();
        AtomicStampedReference<Object> asr = new AtomicStampedReference<Object>(ref, 5);
        assertSame("getReference returns the same instance", ref, asr.getReference());
    }

    public void testGetStampAfterConstruction() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("x", 42);
        assertEquals("getStamp returns the initial stamp", 42, asr.getStamp());
    }

    // ---------------------------------------------------------------- get(int[])

    public void testGetHolderReturnsReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("value", 3);
        int[] holder = new int[1];
        assertEquals("get(int[]) returns the reference", "value", asr.get(holder));
    }

    public void testGetHolderFillsStamp() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("value", 3);
        int[] holder = new int[1];
        holder[0] = -99;
        asr.get(holder);
        assertEquals("get(int[]) writes the stamp into holder[0]", 3, holder[0]);
    }

    public void testGetHolderLeavesOtherElementsUntouched() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("value", 8);
        int[] holder = new int[] {-1, -2, -3};
        asr.get(holder);
        assertEquals("holder[0] receives the stamp", 8, holder[0]);
        assertEquals("holder[1] is untouched", -2, holder[1]);
        assertEquals("holder[2] is untouched", -3, holder[2]);
    }

    public void testGetHolderOverwritesOldValue() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("value", 11);
        int[] holder = new int[] {1234};
        asr.get(holder);
        assertEquals("holder[0] is overwritten", 11, holder[0]);
        asr.set("other", 12);
        asr.get(holder);
        assertEquals("holder[0] is overwritten again", 12, holder[0]);
    }

    public void testGetHolderEmptyArrayThrows() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 1);
        try {
            asr.get(new int[0]);
            fail("get with an empty stamp holder must throw ArrayIndexOutOfBoundsException");
        } catch (ArrayIndexOutOfBoundsException expected) {
            // documented: the stamp holder must be of size at least one
        }
    }

    // ---------------------------------------------------------------- set

    public void testSetChangesReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("old", 0);
        asr.set("new", 0);
        assertEquals("set replaces the reference", "new", asr.getReference());
    }

    public void testSetChangesStamp() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("x", 0);
        asr.set("x", 1);
        assertEquals("set replaces the stamp", 1, asr.getStamp());
    }

    public void testSetChangesBoth() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 1);
        asr.set("b", 2);
        assertEquals("set replaces the reference", "b", asr.getReference());
        assertEquals("set replaces the stamp", 2, asr.getStamp());
    }

    public void testSetNullReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 4);
        asr.set(null, 4);
        assertNull("set accepts a null reference", asr.getReference());
        assertEquals("set keeps the stamp", 4, asr.getStamp());
    }

    public void testSetSameValuesKeepsState() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 6);
        asr.set("a", 6);
        assertEquals("set with the same values keeps the reference", "a", asr.getReference());
        assertEquals("set with the same values keeps the stamp", 6, asr.getStamp());
    }

    public void testSetIsUnconditional() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        asr.compareAndSet("a", "b", 0, 1);
        asr.set("c", 2);
        assertEquals("set ignores the current state", "c", asr.getReference());
        assertEquals("set ignores the current stamp", 2, asr.getStamp());
    }

    // ---------------------------------------------------------------- compareAndSet

    public void testCompareAndSetSucceeds() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertTrue("compareAndSet succeeds for matching reference and stamp",
                asr.compareAndSet("a", "b", 0, 1));
        assertEquals("reference updated by compareAndSet", "b", asr.getReference());
        assertEquals("stamp updated by compareAndSet", 1, asr.getStamp());
    }

    public void testCompareAndSetWrongReferenceFails() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertFalse("compareAndSet fails for a wrong reference",
                asr.compareAndSet("other", "b", 0, 1));
    }

    public void testCompareAndSetWrongStampFails() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertFalse("compareAndSet fails for a wrong stamp",
                asr.compareAndSet("a", "b", 5, 1));
    }

    public void testCompareAndSetFailureLeavesState() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 3);
        asr.compareAndSet("a", "b", 4, 9);
        assertEquals("failed compareAndSet keeps the reference", "a", asr.getReference());
        assertEquals("failed compareAndSet keeps the stamp", 3, asr.getStamp());
    }

    public void testCompareAndSetSameValuesReturnsTrue() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 2);
        assertTrue("compareAndSet with identical expected and new values succeeds",
                asr.compareAndSet("a", "a", 2, 2));
        assertEquals("state is unchanged", "a", asr.getReference());
        assertEquals("stamp is unchanged", 2, asr.getStamp());
    }

    public void testCompareAndSetUsesIdentity() {
        String a = new String("x");
        String b = new String("x");
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(a, 0);
        assertFalse("equal but distinct references do not match",
                asr.compareAndSet(b, "y", 0, 1));
        assertSame("reference unchanged after the failed attempt", a, asr.getReference());
    }

    public void testCompareAndSetNullExpectedReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(null, 0);
        assertTrue("null matches a null current reference",
                asr.compareAndSet(null, "b", 0, 1));
        assertEquals("reference set from null", "b", asr.getReference());
    }

    public void testCompareAndSetToNullReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertTrue("compareAndSet may install null",
                asr.compareAndSet("a", null, 0, 1));
        assertNull("reference is now null", asr.getReference());
    }

    public void testCompareAndSetStampOnly() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertTrue("compareAndSet can change only the stamp",
                asr.compareAndSet("a", "a", 0, 1));
        assertEquals("stamp changed", 1, asr.getStamp());
        assertEquals("reference kept", "a", asr.getReference());
    }

    public void testCompareAndSetReferenceOnly() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 5);
        assertTrue("compareAndSet can change only the reference",
                asr.compareAndSet("a", "b", 5, 5));
        assertEquals("reference changed", "b", asr.getReference());
        assertEquals("stamp kept", 5, asr.getStamp());
    }

    public void testCompareAndSetAfterSet() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        asr.set("b", 1);
        assertFalse("the old expectation no longer matches",
                asr.compareAndSet("a", "c", 0, 2));
        assertTrue("the new expectation matches",
                asr.compareAndSet("b", "c", 1, 2));
    }

    public void testCompareAndSetRoundTrip() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertTrue("forward compareAndSet", asr.compareAndSet("a", "b", 0, 1));
        assertTrue("backward compareAndSet", asr.compareAndSet("b", "a", 1, 0));
        assertEquals("reference is back", "a", asr.getReference());
        assertEquals("stamp is back", 0, asr.getStamp());
    }

    public void testCompareAndSetExtremeStamps() {
        AtomicStampedReference<String> asr =
                new AtomicStampedReference<String>("a", Integer.MIN_VALUE);
        assertTrue("compareAndSet from MIN_VALUE to MAX_VALUE",
                asr.compareAndSet("a", "b", Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals("stamp is MAX_VALUE", Integer.MAX_VALUE, asr.getStamp());
    }

    // ---------------------------------------------------------------- weakCompareAndSet

    public void testWeakCompareAndSetWrongReferenceFails() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertFalse("weakCompareAndSet cannot succeed with a wrong reference",
                asr.weakCompareAndSet("other", "b", 0, 1));
    }

    public void testWeakCompareAndSetWrongStampFails() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertFalse("weakCompareAndSet cannot succeed with a wrong stamp",
                asr.weakCompareAndSet("a", "b", 9, 1));
    }

    public void testWeakCompareAndSetOutcomeConsistent() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        boolean ok = asr.weakCompareAndSet("a", "b", 0, 1);
        // may fail spuriously, but must never leave a half-updated state
        if (ok) {
            assertEquals("successful weakCompareAndSet sets the reference", "b", asr.getReference());
            assertEquals("successful weakCompareAndSet sets the stamp", 1, asr.getStamp());
        } else {
            assertEquals("failed weakCompareAndSet keeps the reference", "a", asr.getReference());
            assertEquals("failed weakCompareAndSet keeps the stamp", 0, asr.getStamp());
        }
    }

    // ---------------------------------------------------------------- attemptStamp

    public void testAttemptStampChangesStamp() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertTrue("attemptStamp succeeds for the current reference",
                asr.attemptStamp("a", 5));
        assertEquals("attemptStamp updates the stamp", 5, asr.getStamp());
    }

    public void testAttemptStampKeepsReference() {
        String ref = new String("a");
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(ref, 0);
        asr.attemptStamp(ref, 1);
        assertSame("attemptStamp keeps the reference instance", ref, asr.getReference());
    }

    public void testAttemptStampWrongReferenceFails() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertFalse("attemptStamp fails for a wrong reference",
                asr.attemptStamp("other", 5));
    }

    public void testAttemptStampWrongReferenceKeepsStamp() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 3);
        asr.attemptStamp("other", 9);
        assertEquals("failed attemptStamp keeps the stamp", 3, asr.getStamp());
        assertEquals("failed attemptStamp keeps the reference", "a", asr.getReference());
    }

    public void testAttemptStampSameStampReturnsTrue() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 4);
        assertTrue("attemptStamp with the current stamp succeeds",
                asr.attemptStamp("a", 4));
        assertEquals("stamp is unchanged", 4, asr.getStamp());
    }

    public void testAttemptStampExtremeStamps() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertTrue("attemptStamp to MAX_VALUE", asr.attemptStamp("a", Integer.MAX_VALUE));
        assertEquals("stamp is MAX_VALUE", Integer.MAX_VALUE, asr.getStamp());
        assertTrue("attemptStamp to MIN_VALUE", asr.attemptStamp("a", Integer.MIN_VALUE));
        assertEquals("stamp is MIN_VALUE", Integer.MIN_VALUE, asr.getStamp());
    }

    public void testAttemptStampNullReference() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(null, 0);
        assertTrue("attemptStamp matches a null reference", asr.attemptStamp(null, 1));
        assertEquals("stamp updated for a null reference", 1, asr.getStamp());
    }

    public void testAttemptStampUsesIdentity() {
        String a = new String("x");
        String b = new String("x");
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(a, 0);
        assertFalse("equal but distinct reference does not match", asr.attemptStamp(b, 1));
        assertEquals("stamp unchanged", 0, asr.getStamp());
    }

    public void testAttemptStampThenCompareAndSet() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        asr.attemptStamp("a", 1);
        assertTrue("compareAndSet sees the stamp set by attemptStamp",
                asr.compareAndSet("a", "b", 1, 2));
        assertEquals("reference updated", "b", asr.getReference());
    }

    // ---------------------------------------------------------------- instance / identity

    public void testInstancesAreIndependent() {
        AtomicStampedReference<String> first = new AtomicStampedReference<String>("a", 0);
        AtomicStampedReference<String> second = new AtomicStampedReference<String>("b", 0);
        first.set("x", 9);
        assertEquals("second instance keeps its reference", "b", second.getReference());
        assertEquals("second instance keeps its stamp", 0, second.getStamp());
    }

    public void testBoxedIntegersBeyondCacheAreNotIdentical() {
        Integer a = new Integer(1000);
        Integer b = new Integer(1000);
        AtomicStampedReference<Integer> asr = new AtomicStampedReference<Integer>(a, 0);
        assertFalse("distinct Integer instances do not match",
                asr.compareAndSet(b, Integer.valueOf(5), 0, 1));
        assertSame("reference unchanged", a, asr.getReference());
    }

    public void testEqualStringsAreNotSameReference() {
        String a = new String("same");
        String b = new String("same");
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>(a, 0);
        assertFalse("String equality is not identity", asr.compareAndSet(b, "other", 0, 1));
        assertTrue("the identical instance matches", asr.compareAndSet(a, "other", 0, 1));
    }

    public void testGenericObjectType() {
        Object value = new Object();
        AtomicStampedReference<Object> asr = new AtomicStampedReference<Object>(value, 1);
        assertSame("generic reference is returned", value, asr.getReference());
        assertNotNull("getReference of a stored object is not null", asr.getReference());
        assertTrue("compareAndSet works for Object", asr.compareAndSet(value, null, 1, 2));
        assertNull("reference replaced by null", asr.getReference());
    }

    public void testNegativeAndZeroStamps() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        assertEquals("stamp zero is kept", 0, asr.getStamp());
        asr.set("a", -1);
        assertEquals("negative stamp is kept", -1, asr.getStamp());
        assertTrue("compareAndSet with a negative stamp",
                asr.compareAndSet("a", "b", -1, -2));
        assertEquals("stamp is -2", -2, asr.getStamp());
    }

    public void testGetStampAfterManySets() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("a", 0);
        for (int i = 1; i <= 100; i++) {
            asr.set("a", i);
        }
        assertEquals("last stamp wins", 100, asr.getStamp());
        assertEquals("reference unchanged", "a", asr.getReference());
    }

    public void testSequenceOfOperations() {
        AtomicStampedReference<String> asr = new AtomicStampedReference<String>("start", 0);
        int[] holder = new int[1];
        assertEquals("initial reference", "start", asr.get(holder));
        assertEquals("initial stamp", 0, holder[0]);
        assertTrue("cas 1", asr.compareAndSet("start", "one", 0, 1));
        assertFalse("cas 2 fails on the old stamp", asr.compareAndSet("one", "two", 0, 2));
        assertTrue("attemptStamp", asr.attemptStamp("one", 2));
        assertTrue("cas 3", asr.compareAndSet("one", "two", 2, 3));
        assertEquals("final reference", "two", asr.getReference());
        assertEquals("final stamp", 3, asr.getStamp());
    }
}
