package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

/**
 * Self-tests for java.util.concurrent.atomic.AtomicReferenceArray.
 *
 * Oracle: Android 10 / JDK 8 javadoc of AtomicReferenceArray.
 */
public class AtomicAtomicReferenceArrayTests {

    private static void expectIndexOutOfBounds(String msg, Runnable r) {
        try {
            r.run();
            fail(msg + ": expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException expected) {
            // expected
        }
    }

    private static void expectNullPointer(String msg, Runnable r) {
        try {
            r.run();
            fail(msg + ": expected NullPointerException");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    @SuppressWarnings("unchecked")
    private static <E> AtomicReferenceArray<E> roundTrip(AtomicReferenceArray<E> in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(in);
        oos.close();
        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()));
        AtomicReferenceArray<E> out = (AtomicReferenceArray<E>) ois.readObject();
        ois.close();
        return out;
    }

    // ---- constructors and length ----

    public void testIntConstructorLength() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(5);
        assertEquals("length() after new AtomicReferenceArray(5)", 5, a.length());
    }

    public void testIntConstructorZeroLength() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(0);
        assertEquals("length() of empty array", 0, a.length());
        assertEquals("toString() of empty array", "[]", a.toString());
    }

    public void testIntConstructorElementsAreNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(3);
        assertNull("element 0 initially", a.get(0));
        assertNull("element 1 initially", a.get(1));
        assertNull("element 2 initially", a.get(2));
    }

    public void testArrayConstructorCopiesValues() {
        String[] src = {"a", "b", "c"};
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(src);
        assertEquals("length from source array", 3, a.length());
        assertEquals("element 0", "a", a.get(0));
        assertEquals("element 1", "b", a.get(1));
        assertEquals("element 2", "c", a.get(2));
    }

    public void testArrayConstructorEmptyArray() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(new String[0]);
        assertEquals("length of empty source array", 0, a.length());
    }

    public void testArrayConstructorNullThrowsNpe() {
        expectNullPointer("new AtomicReferenceArray((E[]) null)", () -> {
            new AtomicReferenceArray<String>((String[]) null);
        });
    }

    public void testArrayConstructorIsCopiedNotAliased() {
        String[] src = {"a", "b"};
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(src);
        src[0] = "changed";
        assertEquals("source array change must not affect the atomic array", "a", a.get(0));
    }

    public void testArrayConstructorKeepsSameElements() {
        String s = new String("shared");
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(new String[]{s});
        assertSame("element reference preserved", s, a.get(0));
    }

    public void testLengthDoesNotChange() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        a.set(0, "x");
        a.set(1, "y");
        assertEquals("length() after sets", 2, a.length());
    }

    // ---- get / set ----

    public void testGetInitiallyNull() {
        AtomicReferenceArray<Object> a = new AtomicReferenceArray<>(1);
        assertNull("get(0) initially", a.get(0));
    }

    public void testSetThenGet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        a.set(1, "v");
        assertEquals("get after set", "v", a.get(1));
    }

    public void testSetNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "v");
        a.set(0, null);
        assertNull("set(index, null)", a.get(0));
    }

    public void testSetDoesNotAffectOtherElements() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(3);
        a.set(1, "m");
        assertNull("element 0 untouched", a.get(0));
        assertNull("element 2 untouched", a.get(2));
    }

    public void testSetOverwrites() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "first");
        a.set(0, "second");
        assertEquals("last set wins", "second", a.get(0));
    }

    public void testGetNegativeIndexThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        expectIndexOutOfBounds("get(-1)", () -> a.get(-1));
    }

    public void testGetIndexEqualToLengthThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        expectIndexOutOfBounds("get(2) on length 2", () -> a.get(2));
    }

    public void testGetOnEmptyArrayThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(0);
        expectIndexOutOfBounds("get(0) on empty", () -> a.get(0));
    }

    public void testSetNegativeIndexThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        expectIndexOutOfBounds("set(-1, v)", () -> a.set(-1, "v"));
    }

    public void testSetIndexTooLargeThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        expectIndexOutOfBounds("set(5, v)", () -> a.set(5, "v"));
    }

    public void testLazySetThenGet() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        a.lazySet(0, "lazy");
        assertEquals("get after lazySet", "lazy", a.get(0));
    }

    public void testLazySetNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.lazySet(0, "x");
        a.lazySet(0, null);
        assertNull("lazySet(index, null)", a.get(0));
    }

    public void testLazySetOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("lazySet(1, v)", () -> a.lazySet(1, "v"));
    }

    // ---- getAndSet ----

    public void testGetAndSetReturnsPrevious() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "old");
        assertEquals("getAndSet returns previous", "old", a.getAndSet(0, "new"));
    }

    public void testGetAndSetStoresNew() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.getAndSet(0, "new");
        assertEquals("getAndSet stores new value", "new", a.get(0));
    }

    public void testGetAndSetFromNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        assertNull("getAndSet on null element returns null", a.getAndSet(0, "x"));
        assertEquals("value after getAndSet", "x", a.get(0));
    }

    public void testGetAndSetToNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        assertEquals("getAndSet to null returns old", "x", a.getAndSet(0, null));
        assertNull("element is null after getAndSet(0, null)", a.get(0));
    }

    public void testGetAndSetReturnsSameReference() {
        String s = new String("obj");
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, s);
        assertSame("getAndSet returns the stored reference", s, a.getAndSet(0, "other"));
    }

    public void testGetAndSetOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("getAndSet(1, v)", () -> a.getAndSet(1, "v"));
    }

    // ---- compareAndSet / weakCompareAndSet ----

    public void testCompareAndSetSucceeds() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "a");
        assertTrue("compareAndSet(a -> b)", a.compareAndSet(0, "a", "b"));
        assertEquals("value after successful CAS", "b", a.get(0));
    }

    public void testCompareAndSetFailsOnMismatch() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "a");
        assertTrue("compareAndSet(mismatch) must return false", !a.compareAndSet(0, "x", "b"));
    }

    public void testCompareAndSetDoesNotChangeOnFailure() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "a");
        a.compareAndSet(0, "x", "b");
        assertEquals("value unchanged after failed CAS", "a", a.get(0));
    }

    public void testCompareAndSetNullExpected() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        assertTrue("compareAndSet(null -> v) on null element", a.compareAndSet(0, null, "v"));
        assertEquals("value after CAS from null", "v", a.get(0));
    }

    public void testCompareAndSetUsesReferenceEquality() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, new String("equal"));
        assertTrue("CAS must fail for equal-but-not-same reference",
                !a.compareAndSet(0, new String("equal"), "other"));
    }

    public void testCompareAndSetSameReferenceSucceeds() {
        String s = new String("s");
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, s);
        assertTrue("CAS with the same reference", a.compareAndSet(0, s, "next"));
    }

    public void testCompareAndSetOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("compareAndSet(1, a, b)", () -> a.compareAndSet(1, "a", "b"));
    }

    public void testWeakCompareAndSetSucceeds() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "a");
        // weak CAS may fail spuriously, but when it returns true the value must be set
        if (a.weakCompareAndSet(0, "a", "b")) {
            assertEquals("value after successful weak CAS", "b", a.get(0));
        }
    }

    public void testWeakCompareAndSetMismatchFails() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "a");
        assertTrue("weak CAS with wrong expected must not succeed",
                !a.weakCompareAndSet(0, "z", "b"));
        assertEquals("value unchanged after failed weak CAS", "a", a.get(0));
    }

    public void testWeakCompareAndSetFromNull() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        if (a.weakCompareAndSet(0, null, "v")) {
            assertEquals("value after weak CAS from null", "v", a.get(0));
        }
    }

    public void testWeakCompareAndSetOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("weakCompareAndSet(2, a, b)", () -> a.weakCompareAndSet(2, "a", "b"));
    }

    // ---- toString ----

    public void testToStringEmpty() {
        assertEquals("toString of empty array", "[]", new AtomicReferenceArray<String>(0).toString());
    }

    public void testToStringSingle() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        assertEquals("toString of single element", "[x]", a.toString());
    }

    public void testToStringMultiple() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(3);
        a.set(0, "a");
        a.set(1, "b");
        a.set(2, "c");
        assertEquals("toString separator is ', '", "[a, b, c]", a.toString());
    }

    public void testToStringWithNulls() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        a.set(0, "a");
        assertEquals("null element rendered as 'null'", "[a, null]", a.toString());
    }

    public void testToStringReflectsUpdates() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "before");
        a.set(0, "after");
        assertEquals("toString reflects the current value", "[after]", a.toString());
    }

    public void testToStringOfAllNulls() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        assertEquals("all-null array", "[null, null]", a.toString());
    }

    // ---- Java 8: getAndUpdate / updateAndGet ----

    public void testGetAndUpdateReturnsPrevious() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        assertEquals("getAndUpdate returns previous", "x", a.getAndUpdate(0, s -> s + "!"));
    }

    public void testGetAndUpdateStoresResult() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        a.getAndUpdate(0, s -> s + "!");
        assertEquals("getAndUpdate stores f(prev)", "x!", a.get(0));
    }

    public void testUpdateAndGetReturnsNew() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        assertEquals("updateAndGet returns new value", "x!", a.updateAndGet(0, s -> s + "!"));
    }

    public void testUpdateAndGetStoresResult() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        a.updateAndGet(0, s -> s + "!");
        assertEquals("updateAndGet stores f(prev)", "x!", a.get(0));
    }

    public void testGetAndUpdateOnNullElement() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        assertNull("getAndUpdate on null returns null", a.getAndUpdate(0, s -> s == null ? "n" : s));
        assertEquals("value after update of null", "n", a.get(0));
    }

    public void testUpdateAndGetOnNullElement() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        assertEquals("updateAndGet on null", "n", a.updateAndGet(0, s -> s == null ? "n" : s));
    }

    public void testGetAndUpdateAppliedOnceWithoutContention() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        final int[] calls = {0};
        a.getAndUpdate(0, s -> {
            calls[0]++;
            return s + "!";
        });
        assertEquals("update function applied exactly once", 1, calls[0]);
    }

    public void testUpdateAndGetAppliedOnceWithoutContention() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        final int[] calls = {0};
        a.updateAndGet(0, s -> {
            calls[0]++;
            return s + "!";
        });
        assertEquals("update function applied exactly once", 1, calls[0]);
    }

    public void testGetAndUpdateIdentity() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "same");
        assertEquals("identity update returns same value", "same", a.getAndUpdate(0, s -> s));
        assertEquals("identity update keeps value", "same", a.get(0));
    }

    public void testGetAndUpdateOnlyTouchesIndex() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(2);
        a.set(0, "a");
        a.set(1, "b");
        a.getAndUpdate(0, s -> s + "!");
        assertEquals("other index untouched", "b", a.get(1));
    }

    public void testGetAndUpdateOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("getAndUpdate(1, f)", () -> a.getAndUpdate(1, s -> s));
    }

    public void testUpdateAndGetOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("updateAndGet(1, f)", () -> a.updateAndGet(1, s -> s));
    }

    // ---- Java 8: getAndAccumulate / accumulateAndGet ----

    public void testGetAndAccumulateReturnsPrevious() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "A");
        assertEquals("getAndAccumulate returns previous", "A",
                a.getAndAccumulate(0, "B", (prev, x) -> prev + x));
    }

    public void testGetAndAccumulateStoresResult() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "A");
        a.getAndAccumulate(0, "B", (prev, x) -> prev + x);
        assertEquals("getAndAccumulate stores f(prev, x)", "AB", a.get(0));
    }

    public void testGetAndAccumulateArgumentOrder() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "prev");
        a.getAndAccumulate(0, "x", (p, x) -> p + "|" + x);
        assertEquals("f is called as f(prev, x)", "prev|x", a.get(0));
    }

    public void testAccumulateAndGetReturnsNew() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "A");
        assertEquals("accumulateAndGet returns new value", "AB",
                a.accumulateAndGet(0, "B", (prev, x) -> prev + x));
    }

    public void testAccumulateAndGetStoresResult() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "A");
        a.accumulateAndGet(0, "B", (prev, x) -> prev + x);
        assertEquals("accumulateAndGet stores f(prev, x)", "AB", a.get(0));
    }

    public void testAccumulateAndGetOnNullElement() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        assertEquals("accumulateAndGet on null", "n",
                a.accumulateAndGet(0, "x", (prev, x) -> prev == null ? "n" : prev + x));
    }

    public void testGetAndAccumulateOnNullElement() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        assertNull("getAndAccumulate on null returns null",
                a.getAndAccumulate(0, "x", (prev, x) -> prev == null ? "n" : prev + x));
        assertEquals("value after accumulate on null", "n", a.get(0));
    }

    public void testGetAndAccumulateNumeric() {
        AtomicReferenceArray<Integer> a = new AtomicReferenceArray<>(1);
        a.set(0, 10);
        assertEquals("getAndAccumulate sum returns previous", Integer.valueOf(10),
                a.getAndAccumulate(0, 5, (prev, x) -> prev + x));
        assertEquals("getAndAccumulate sum stores result", Integer.valueOf(15), a.get(0));
    }

    public void testAccumulateAndGetNumeric() {
        AtomicReferenceArray<Integer> a = new AtomicReferenceArray<>(1);
        a.set(0, 10);
        assertEquals("accumulateAndGet max returns new", Integer.valueOf(20),
                a.accumulateAndGet(0, 20, (prev, x) -> Math.max(prev, x)));
        assertEquals("accumulateAndGet max stores result", Integer.valueOf(20), a.get(0));
    }

    public void testGetAndAccumulateOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("getAndAccumulate(1, x, f)",
                () -> a.getAndAccumulate(1, "x", (p, x) -> p));
    }

    public void testAccumulateAndGetOutOfBoundsThrows() {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        expectIndexOutOfBounds("accumulateAndGet(1, x, f)",
                () -> a.accumulateAndGet(1, "x", (p, x) -> p));
    }

    // ---- generic elements ----

    public void testHoldsMixedTypes() {
        AtomicReferenceArray<Object> a = new AtomicReferenceArray<>(3);
        a.set(0, "s");
        a.set(1, Integer.valueOf(7));
        a.set(2, Boolean.TRUE);
        assertEquals("String element", "s", a.get(0));
        assertEquals("Integer element", Integer.valueOf(7), a.get(1));
        assertEquals("Boolean element", Boolean.TRUE, a.get(2));
    }

    public void testHoldsArrayElements() {
        AtomicReferenceArray<int[]> a = new AtomicReferenceArray<>(1);
        int[] v = {1, 2, 3};
        a.set(0, v);
        assertSame("array element is stored by reference", v, a.get(0));
    }

    // ---- serialization ----

    public void testIsSerializable() {
        assertTrue("AtomicReferenceArray is Serializable",
                new AtomicReferenceArray<String>(1) instanceof Serializable);
    }

    public void testSerializationRoundTrip() throws Exception {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(3);
        a.set(0, "a");
        a.set(2, "c");
        AtomicReferenceArray<String> b = roundTrip(a);
        assertEquals("length after round trip", 3, b.length());
        assertEquals("element 0 after round trip", "a", b.get(0));
        assertNull("null element after round trip", b.get(1));
        assertEquals("element 2 after round trip", "c", b.get(2));
    }

    public void testSerializationEmpty() throws Exception {
        AtomicReferenceArray<String> b = roundTrip(new AtomicReferenceArray<String>(0));
        assertEquals("length of deserialized empty array", 0, b.length());
        assertEquals("toString of deserialized empty array", "[]", b.toString());
    }

    public void testSerializationAfterUpdates() throws Exception {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "x");
        a.updateAndGet(0, s -> s + "!");
        AtomicReferenceArray<String> b = roundTrip(a);
        assertEquals("updated value survives serialization", "x!", b.get(0));
    }

    public void testSerializationIndependentCopy() throws Exception {
        AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "orig");
        AtomicReferenceArray<String> b = roundTrip(a);
        b.set(0, "copy");
        assertEquals("deserialized array is independent", "orig", a.get(0));
    }

    // ---- simple deterministic concurrency ----

    public void testConcurrentUpdateAndGet() throws Exception {
        final AtomicReferenceArray<Integer> a = new AtomicReferenceArray<>(1);
        a.set(0, 0);
        Thread[] ts = new Thread[4];
        for (int t = 0; t < ts.length; t++) {
            ts[t] = new Thread(() -> {
                for (int k = 0; k < 100; k++) {
                    a.updateAndGet(0, v -> v + 1);
                }
            });
        }
        for (Thread t : ts) {
            t.start();
        }
        for (Thread t : ts) {
            t.join();
        }
        assertEquals("4 threads x 100 increments", 400, a.get(0).intValue());
    }

    public void testConcurrentCompareAndSetSingleWinner() throws Exception {
        final AtomicReferenceArray<String> a = new AtomicReferenceArray<>(1);
        a.set(0, "start");
        final AtomicInteger wins = new AtomicInteger();
        Thread t1 = new Thread(() -> {
            if (a.compareAndSet(0, "start", "one")) {
                wins.incrementAndGet();
            }
        });
        Thread t2 = new Thread(() -> {
            if (a.compareAndSet(0, "start", "two")) {
                wins.incrementAndGet();
            }
        });
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        assertEquals("exactly one CAS from the same expected value succeeds", 1, wins.get());
    }
}
