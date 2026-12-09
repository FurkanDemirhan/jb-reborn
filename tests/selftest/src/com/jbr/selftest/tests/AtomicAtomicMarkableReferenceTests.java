package com.jbr.selftest.tests;

import java.util.concurrent.atomic.AtomicMarkableReference;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Behaviour of java.util.concurrent.atomic.AtomicMarkableReference as documented
 * for the Android 10 (API 29) public API.
 */
public class AtomicAtomicMarkableReferenceTests {

    private static final String A = "alpha";
    private static final String B = "beta";

    // ---------- construction and simple getters ----------

    public void testConstructorStoresReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertEquals("getReference after ctor", A, r.getReference());
    }

    public void testConstructorStoresMarkTrue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertTrue("isMarked after ctor(true)", r.isMarked());
    }

    public void testConstructorStoresMarkFalse() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("isMarked after ctor(false)", r.isMarked());
    }

    public void testConstructorAcceptsNullReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, false);
        assertNull("getReference is null", r.getReference());
        assertFalse("mark is false", r.isMarked());
    }

    public void testConstructorAcceptsNullReferenceMarked() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, true);
        assertNull("getReference is null", r.getReference());
        assertTrue("mark is true", r.isMarked());
    }

    public void testGetReferenceIndependentOfMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(B, true);
        assertEquals("reference with mark true", B, r.getReference());
        r.set(B, false);
        assertEquals("reference unchanged by mark flip", B, r.getReference());
    }

    // ---------- get(boolean[]) ----------

    public void testGetHolderReceivesMarkTrue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        boolean[] holder = new boolean[1];
        assertEquals("get returns reference", A, r.get(holder));
        assertTrue("holder[0] holds mark", holder[0]);
    }

    public void testGetHolderReceivesMarkFalse() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        boolean[] holder = new boolean[] { true };
        assertEquals("get returns reference", A, r.get(holder));
        assertFalse("holder[0] overwritten with mark", holder[0]);
    }

    public void testGetReturnsNullReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, true);
        boolean[] holder = new boolean[1];
        assertNull("get returns null reference", r.get(holder));
        assertTrue("holder[0] holds mark", holder[0]);
    }

    public void testGetOnlyWritesFirstSlot() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        boolean[] holder = new boolean[] { true, true, true };
        r.get(holder);
        assertFalse("holder[0] is the mark", holder[0]);
        assertTrue("holder[1] untouched", holder[1]);
        assertTrue("holder[2] untouched", holder[2]);
    }

    public void testGetRepeatedIsStable() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        boolean[] h1 = new boolean[1];
        boolean[] h2 = new boolean[1];
        assertEquals("first get", A, r.get(h1));
        assertEquals("second get", A, r.get(h2));
        assertTrue("first mark", h1[0]);
        assertTrue("second mark", h2[0]);
    }

    public void testGetAgreesWithIsMarked() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        boolean[] holder = new boolean[1];
        r.get(holder);
        assertEquals("holder mark equals isMarked", r.isMarked(), holder[0]);
    }

    public void testGetAgreesWithGetReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(B, false);
        boolean[] holder = new boolean[1];
        assertSame("get and getReference agree", r.getReference(), r.get(holder));
    }

    // ---------- set ----------

    public void testSetChangesReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, false);
        assertEquals("reference after set", B, r.getReference());
    }

    public void testSetChangesMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(A, true);
        assertTrue("mark after set", r.isMarked());
    }

    public void testSetChangesBoth() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, true);
        assertEquals("reference after set", B, r.getReference());
        assertTrue("mark after set", r.isMarked());
    }

    public void testSetSameValuesKeepsState() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        r.set(A, true);
        assertEquals("reference unchanged", A, r.getReference());
        assertTrue("mark unchanged", r.isMarked());
    }

    public void testSetNullReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        r.set(null, true);
        assertNull("reference cleared", r.getReference());
        assertTrue("mark kept", r.isMarked());
    }

    public void testSetSameReferenceFlipsMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(A, true);
        assertSame("same reference object", A, r.getReference());
        assertTrue("mark flipped", r.isMarked());
    }

    public void testSetSameMarkChangesReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        r.set(B, true);
        assertEquals("reference replaced", B, r.getReference());
        assertTrue("mark kept", r.isMarked());
    }

    public void testSetLastWriteWins() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, true);
        r.set(A, false);
        r.set(null, true);
        assertNull("last reference wins", r.getReference());
        assertTrue("last mark wins", r.isMarked());
    }

    public void testSetMarkTrueThenFalse() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(A, true);
        assertTrue("mark true", r.isMarked());
        r.set(A, false);
        assertFalse("mark false again", r.isMarked());
    }

    public void testSetVisibleThroughGetHolder() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, true);
        boolean[] holder = new boolean[1];
        assertEquals("holder sees new reference", B, r.get(holder));
        assertTrue("holder sees new mark", holder[0]);
    }

    // ---------- compareAndSet ----------

    public void testCasSucceedsOnMatch() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertTrue("cas with matching ref and mark", r.compareAndSet(A, B, false, true));
    }

    public void testCasFailsOnWrongReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("cas wrong expected reference", r.compareAndSet(B, B, false, true));
    }

    public void testCasFailsOnWrongMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("cas wrong expected mark", r.compareAndSet(A, B, true, true));
    }

    public void testCasFailsOnBothMismatch() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertFalse("cas wrong ref and mark", r.compareAndSet(B, A, false, true));
    }

    public void testCasUpdatesReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.compareAndSet(A, B, false, false);
        assertEquals("reference updated", B, r.getReference());
    }

    public void testCasUpdatesMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.compareAndSet(A, A, false, true);
        assertTrue("mark updated", r.isMarked());
    }

    public void testCasSamePairReturnsTrue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertTrue("cas with identical expected and new", r.compareAndSet(A, A, true, true));
        assertEquals("reference unchanged", A, r.getReference());
        assertTrue("mark unchanged", r.isMarked());
    }

    public void testCasSameReferenceMarkChange() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertTrue("cas mark only", r.compareAndSet(A, A, false, true));
        assertSame("reference kept", A, r.getReference());
        assertTrue("mark changed", r.isMarked());
    }

    public void testCasSameMarkReferenceChange() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertTrue("cas reference only", r.compareAndSet(A, B, true, true));
        assertEquals("reference changed", B, r.getReference());
        assertTrue("mark kept", r.isMarked());
    }

    public void testCasNullExpectedFailsOnNonNull() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("null expected reference does not match", r.compareAndSet(null, B, false, false));
    }

    public void testCasNonNullExpectedFailsOnNull() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, false);
        assertFalse("non-null expected reference does not match null", r.compareAndSet(A, B, false, false));
    }

    public void testCasNullToValue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, true);
        assertTrue("cas from null", r.compareAndSet(null, A, true, false));
        assertEquals("reference set", A, r.getReference());
        assertFalse("mark cleared", r.isMarked());
    }

    public void testCasValueToNull() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertTrue("cas to null", r.compareAndSet(A, null, false, true));
        assertNull("reference cleared", r.getReference());
        assertTrue("mark set", r.isMarked());
    }

    public void testCasNullToNullMarkChange() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, false);
        assertTrue("cas null->null with mark change", r.compareAndSet(null, null, false, true));
        assertNull("reference still null", r.getReference());
        assertTrue("mark changed", r.isMarked());
    }

    public void testCasUsesIdentityNotEquals() {
        String s1 = new String("same");
        String s2 = new String("same");
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(s1, false);
        assertFalse("cas compares with ==, not equals", r.compareAndSet(s2, B, false, false));
        assertSame("reference unchanged", s1, r.getReference());
    }

    public void testCasFailureLeavesState() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        r.compareAndSet(B, null, false, false);
        assertEquals("reference unchanged", A, r.getReference());
        assertTrue("mark unchanged", r.isMarked());
    }

    public void testCasSecondAttemptWithOldExpectationFails() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertTrue("first cas", r.compareAndSet(A, B, false, true));
        assertFalse("old expectation no longer matches", r.compareAndSet(A, A, false, false));
    }

    public void testCasAfterSet() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, true);
        assertTrue("cas on set state", r.compareAndSet(B, A, true, false));
        assertEquals("reference back", A, r.getReference());
        assertFalse("mark back", r.isMarked());
    }

    public void testCasMarkTrueToFalse() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertTrue("cas true->false", r.compareAndSet(A, A, true, false));
        assertFalse("mark now false", r.isMarked());
    }

    public void testCasMarkFalseToTrue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertTrue("cas false->true", r.compareAndSet(A, A, false, true));
        assertTrue("mark now true", r.isMarked());
    }

    // ---------- weakCompareAndSet ----------

    public void testWeakCasUpdatesStateOnSuccess() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        boolean ok = r.weakCompareAndSet(A, B, false, true);
        if (ok) {
            assertEquals("reference updated", B, r.getReference());
            assertTrue("mark updated", r.isMarked());
        } else {
            assertEquals("spurious failure keeps reference", A, r.getReference());
            assertFalse("spurious failure keeps mark", r.isMarked());
        }
    }

    public void testWeakCasFailsOnWrongMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("weak cas wrong mark", r.weakCompareAndSet(A, B, true, true));
    }

    public void testWeakCasFailsOnWrongReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("weak cas wrong reference", r.weakCompareAndSet(B, A, false, true));
    }

    public void testWeakCasFailureLeavesState() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        r.weakCompareAndSet(B, null, false, false);
        assertEquals("reference unchanged", A, r.getReference());
        assertTrue("mark unchanged", r.isMarked());
    }

    public void testWeakCasSamePair() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        boolean ok = r.weakCompareAndSet(A, A, false, false);
        if (ok) {
            assertEquals("reference unchanged", A, r.getReference());
            assertFalse("mark unchanged", r.isMarked());
        } else {
            assertEquals("spurious failure keeps reference", A, r.getReference());
        }
    }

    public void testWeakCasUsesIdentity() {
        String s1 = new String("same");
        String s2 = new String("same");
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(s1, false);
        assertFalse("weak cas compares with ==", r.weakCompareAndSet(s2, B, false, false));
        assertSame("reference unchanged", s1, r.getReference());
    }

    public void testWeakCasAfterSet() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, true);
        boolean ok = r.weakCompareAndSet(B, A, true, false);
        if (ok) {
            assertEquals("reference after weak cas", A, r.getReference());
            assertFalse("mark after weak cas", r.isMarked());
        } else {
            assertEquals("spurious failure keeps reference", B, r.getReference());
            assertTrue("spurious failure keeps mark", r.isMarked());
        }
    }

    public void testWeakCasAfterSuccessfulCas() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.compareAndSet(A, B, false, true);
        boolean ok = r.weakCompareAndSet(B, A, true, false);
        if (ok) {
            assertEquals("weak cas applied", A, r.getReference());
            assertFalse("mark applied", r.isMarked());
        } else {
            assertEquals("state kept on spurious failure", B, r.getReference());
        }
    }

    // ---------- attemptMark ----------

    public void testAttemptMarkSetsTrue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertTrue("attemptMark on matching reference", r.attemptMark(A, true));
        assertTrue("mark now true", r.isMarked());
    }

    public void testAttemptMarkSetsFalse() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertTrue("attemptMark on matching reference", r.attemptMark(A, false));
        assertFalse("mark now false", r.isMarked());
    }

    public void testAttemptMarkWrongReferenceFails() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        assertFalse("attemptMark wrong reference", r.attemptMark(B, true));
        assertFalse("mark unchanged", r.isMarked());
    }

    public void testAttemptMarkKeepsReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.attemptMark(A, true);
        assertSame("reference kept", A, r.getReference());
    }

    public void testAttemptMarkSameMarkReturnsTrue() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        assertTrue("attemptMark with already-set mark", r.attemptMark(A, true));
        assertTrue("mark still true", r.isMarked());
    }

    public void testAttemptMarkUsesIdentity() {
        String s1 = new String("same");
        String s2 = new String("same");
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(s1, false);
        assertFalse("attemptMark compares with ==", r.attemptMark(s2, true));
        assertFalse("mark unchanged", r.isMarked());
    }

    public void testAttemptMarkNullReference() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(null, false);
        assertTrue("attemptMark on null reference", r.attemptMark(null, true));
        assertNull("reference still null", r.getReference());
        assertTrue("mark set", r.isMarked());
    }

    public void testAttemptMarkAfterSet() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.set(B, false);
        assertFalse("old reference no longer matches", r.attemptMark(A, true));
        assertTrue("new reference matches", r.attemptMark(B, true));
    }

    public void testAttemptMarkThenCas() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.attemptMark(A, true);
        assertTrue("cas sees mark set by attemptMark", r.compareAndSet(A, B, true, false));
        assertEquals("reference changed", B, r.getReference());
        assertFalse("mark cleared", r.isMarked());
    }

    public void testCasThenAttemptMark() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, false);
        r.compareAndSet(A, B, false, true);
        assertTrue("attemptMark on cas result", r.attemptMark(B, false));
        assertFalse("mark cleared", r.isMarked());
    }

    // ---------- independence ----------

    public void testTwoInstancesIndependent() {
        AtomicMarkableReference<String> r1 = new AtomicMarkableReference<String>(A, false);
        AtomicMarkableReference<String> r2 = new AtomicMarkableReference<String>(A, false);
        r1.set(B, true);
        assertEquals("r1 reference", B, r1.getReference());
        assertEquals("r2 reference untouched", A, r2.getReference());
        assertFalse("r2 mark untouched", r2.isMarked());
    }

    public void testCasOnOneInstanceDoesNotAffectOther() {
        AtomicMarkableReference<String> r1 = new AtomicMarkableReference<String>(A, false);
        AtomicMarkableReference<String> r2 = new AtomicMarkableReference<String>(A, false);
        r1.compareAndSet(A, B, false, true);
        assertFalse("r2 cas with original state still works", r2.compareAndSet(A, A, false, true) == false);
        assertEquals("r2 reference untouched", A, r2.getReference());
        assertTrue("r2 mark changed by its own cas", r2.isMarked());
    }

    public void testHolderArrayReusable() {
        AtomicMarkableReference<String> r = new AtomicMarkableReference<String>(A, true);
        boolean[] holder = new boolean[1];
        r.get(holder);
        r.set(B, false);
        r.get(holder);
        assertFalse("holder refreshed after set", holder[0]);
        assertEquals("reference refreshed", B, r.get(holder));
    }
}
