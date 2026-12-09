package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.concurrent.atomic.AtomicReference;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

/**
 * Tests for the public API of {@link AtomicReference}: construction, get/set,
 * lazySet, compareAndSet (identity semantics), weakCompareAndSet, getAndSet,
 * toString and the Java 8 update/accumulate methods.
 */
public class AtomicAtomicReferenceTests {

    /** Returns a fresh String instance, equal to but not identical with s. */
    private static String distinct(String s) {
        return new String(s);
    }

    static final class Named {
        private final String name;

        Named(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return "Named[" + name + "]";
        }
    }

    // ---------------------------------------------------------------- construction / get / set

    public void testDefaultConstructorStartsWithNull() {
        AtomicReference<String> ref = new AtomicReference<String>();
        assertNull("new AtomicReference() holds null", ref.get());
    }

    public void testInitialValueConstructorStoresValue() {
        AtomicReference<String> ref = new AtomicReference<String>("initial");
        assertEquals("constructor stores the initial value", "initial", ref.get());
    }

    public void testInitialValueConstructorAcceptsNull() {
        AtomicReference<String> ref = new AtomicReference<String>(null);
        assertNull("constructor accepts null", ref.get());
    }

    public void testGetReturnsSameInstance() {
        Object o = new Object();
        AtomicReference<Object> ref = new AtomicReference<Object>(o);
        assertSame("get returns the stored instance", o, ref.get());
    }

    public void testSetReplacesValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.set("b");
        assertEquals("set replaces the value", "b", ref.get());
    }

    public void testSetAcceptsNull() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.set(null);
        assertNull("set(null) stores null", ref.get());
    }

    public void testSetIsVisibleToGet() {
        AtomicReference<String> ref = new AtomicReference<String>();
        for (int i = 0; i < 5; i++) {
            ref.set("v" + i);
            assertEquals("set is visible to get, iteration " + i, "v" + i, ref.get());
        }
    }

    // ---------------------------------------------------------------- lazySet

    public void testLazySetStoresValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.lazySet("b");
        assertEquals("lazySet stores the value", "b", ref.get());
    }

    public void testLazySetAcceptsNull() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.lazySet(null);
        assertNull("lazySet(null) stores null", ref.get());
    }

    public void testLazySetIsVisibleToCompareAndSet() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.lazySet("b");
        assertTrue("compareAndSet sees the lazySet value", ref.compareAndSet("b", "c"));
        assertEquals("value after lazySet and CAS", "c", ref.get());
    }

    public void testLazySetThenSet() {
        AtomicReference<String> ref = new AtomicReference<String>();
        ref.lazySet("a");
        ref.set("b");
        assertEquals("set wins over an earlier lazySet", "b", ref.get());
    }

    // ---------------------------------------------------------------- compareAndSet

    public void testCompareAndSetSucceeds() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertTrue("CAS with the current value succeeds", ref.compareAndSet("a", "b"));
        assertEquals("value updated by CAS", "b", ref.get());
    }

    public void testCompareAndSetFailsForDifferentValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertFalse("CAS with a wrong expectation fails", ref.compareAndSet("z", "b"));
        assertEquals("value unchanged after failed CAS", "a", ref.get());
    }

    public void testCompareAndSetFailsForEqualButNotSameInstance() {
        AtomicReference<String> ref = new AtomicReference<String>(distinct("a"));
        assertFalse("CAS compares by identity, not equals", ref.compareAndSet(distinct("a"), "b"));
        assertEquals("value unchanged after identity-mismatch CAS", "a", ref.get());
    }

    public void testCompareAndSetFromNull() {
        AtomicReference<String> ref = new AtomicReference<String>();
        assertTrue("CAS(null, x) succeeds on a null reference", ref.compareAndSet(null, "a"));
        assertEquals("value after CAS from null", "a", ref.get());
    }

    public void testCompareAndSetToNull() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertTrue("CAS(x, null) succeeds", ref.compareAndSet("a", null));
        assertNull("CAS can store null", ref.get());
    }

    public void testCompareAndSetSameReferenceSucceeds() {
        String s = distinct("a");
        AtomicReference<String> ref = new AtomicReference<String>(s);
        assertTrue("CAS with the same instance succeeds", ref.compareAndSet(s, s));
        assertSame("value kept after CAS(s, s)", s, ref.get());
    }

    public void testCompareAndSetRetryLoop() {
        AtomicReference<Integer> ref = new AtomicReference<Integer>(Integer.valueOf(0));
        boolean done = false;
        for (int i = 0; i < 10 && !done; i++) {
            Integer current = ref.get();
            done = ref.compareAndSet(current, Integer.valueOf(current.intValue() + 1));
        }
        assertTrue("CAS succeeded within ten attempts", done);
        assertEquals("value incremented exactly once", 1L, ref.get().longValue());
    }

    // ---------------------------------------------------------------- weakCompareAndSet

    public void testWeakCompareAndSetSucceeds() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertTrue("weak CAS with the current value succeeds", ref.weakCompareAndSet("a", "b"));
        assertEquals("value updated by weak CAS", "b", ref.get());
    }

    public void testWeakCompareAndSetFails() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertFalse("weak CAS with a wrong expectation fails", ref.weakCompareAndSet("z", "b"));
    }

    public void testWeakCompareAndSetFromNull() {
        AtomicReference<String> ref = new AtomicReference<String>();
        assertTrue("weak CAS(null, x) succeeds on a null reference", ref.weakCompareAndSet(null, "a"));
        assertEquals("value after weak CAS from null", "a", ref.get());
    }

    public void testWeakCompareAndSetLeavesValueOnFailure() {
        AtomicReference<String> ref = new AtomicReference<String>("keep");
        ref.weakCompareAndSet("other", "changed");
        assertEquals("value unchanged after failed weak CAS", "keep", ref.get());
    }

    // ---------------------------------------------------------------- getAndSet

    public void testGetAndSetReturnsPreviousValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertEquals("getAndSet returns the previous value", "a", ref.getAndSet("b"));
        assertEquals("getAndSet stores the new value", "b", ref.get());
    }

    public void testGetAndSetReturnsSameInstance() {
        Object first = new Object();
        Object second = new Object();
        AtomicReference<Object> ref = new AtomicReference<Object>(first);
        assertSame("getAndSet returns the very same instance", first, ref.getAndSet(second));
        assertSame("getAndSet stores the new instance", second, ref.get());
    }

    public void testGetAndSetFromNull() {
        AtomicReference<String> ref = new AtomicReference<String>();
        assertNull("getAndSet from null returns null", ref.getAndSet("a"));
        assertEquals("value after getAndSet from null", "a", ref.get());
    }

    public void testGetAndSetToNull() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertEquals("getAndSet(null) returns the old value", "a", ref.getAndSet(null));
        assertNull("getAndSet can store null", ref.get());
    }

    public void testGetAndSetSequence() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertEquals("first getAndSet", "a", ref.getAndSet("b"));
        assertEquals("second getAndSet", "b", ref.getAndSet("c"));
        assertEquals("final value", "c", ref.get());
    }

    public void testGetAndSetSameValue() {
        AtomicReference<String> ref = new AtomicReference<String>("same");
        assertEquals("getAndSet of the same value returns it", "same", ref.getAndSet("same"));
        assertEquals("value still stored", "same", ref.get());
    }

    // ---------------------------------------------------------------- toString

    public void testToStringOfNull() {
        AtomicReference<String> ref = new AtomicReference<String>();
        assertEquals("toString of a null value", "null", ref.toString());
    }

    public void testToStringOfString() {
        AtomicReference<String> ref = new AtomicReference<String>("abc");
        assertEquals("toString of a String value", "abc", ref.toString());
    }

    public void testToStringOfInteger() {
        AtomicReference<Integer> ref = new AtomicReference<Integer>(Integer.valueOf(42));
        assertEquals("toString of an Integer value", "42", ref.toString());
    }

    public void testToStringTracksCurrentValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.set("b");
        assertEquals("toString follows set", "b", ref.toString());
        ref.getAndSet("c");
        assertEquals("toString follows getAndSet", "c", ref.toString());
    }

    public void testToStringUsesObjectsOwnToString() {
        AtomicReference<Named> ref = new AtomicReference<Named>(new Named("x"));
        assertEquals("toString delegates to the value", "Named[x]", ref.toString());
    }

    // ---------------------------------------------------------------- getAndUpdate / updateAndGet

    public void testGetAndUpdateReturnsPreviousValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String prev = ref.getAndUpdate(s -> s + "b");
        assertEquals("getAndUpdate returns the previous value", "a", prev);
        assertEquals("getAndUpdate stores the result", "ab", ref.get());
    }

    public void testUpdateAndGetReturnsNewValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String next = ref.updateAndGet(s -> s + "b");
        assertEquals("updateAndGet returns the new value", "ab", next);
        assertEquals("updateAndGet stores the result", "ab", ref.get());
    }

    public void testUpdateAndGetReturnsStoredInstance() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String next = ref.updateAndGet(s -> s + "b");
        assertSame("updateAndGet returns the instance that is stored", ref.get(), next);
    }

    public void testUpdateAndGetWithIdentityFunction() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertEquals("identity update returns the value", "a", ref.updateAndGet(s -> s));
        assertEquals("identity update keeps the value", "a", ref.get());
    }

    public void testGetAndUpdateFromNull() {
        AtomicReference<String> ref = new AtomicReference<String>();
        String prev = ref.getAndUpdate(s -> s == null ? "x" : s);
        assertNull("getAndUpdate from null returns null", prev);
        assertEquals("getAndUpdate from null stores the result", "x", ref.get());
    }

    public void testUpdateAndGetToNull() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String next = ref.updateAndGet(s -> null);
        assertNull("updateAndGet can return null", next);
        assertNull("updateAndGet can store null", ref.get());
    }

    public void testUpdateAndGetNullOperatorThrows() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        try {
            ref.updateAndGet(null);
            fail("updateAndGet(null) should throw NullPointerException");
        } catch (NullPointerException expected) {
            // documented: f.apply is invoked, a null f throws NPE
        }
        assertEquals("value unchanged after null operator", "a", ref.get());
    }

    public void testGetAndUpdateExceptionLeavesValueUnchanged() {
        AtomicReference<String> ref = new AtomicReference<String>("keep");
        try {
            ref.getAndUpdate(s -> {
                throw new IllegalStateException("boom");
            });
            fail("exception from the update function should propagate");
        } catch (IllegalStateException expected) {
            // expected
        }
        assertEquals("value unchanged after throwing getAndUpdate", "keep", ref.get());
    }

    public void testUpdateAndGetExceptionLeavesValueUnchanged() {
        AtomicReference<String> ref = new AtomicReference<String>("keep");
        try {
            ref.updateAndGet(s -> {
                throw new IllegalArgumentException("boom");
            });
            fail("exception from the update function should propagate");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        assertEquals("value unchanged after throwing updateAndGet", "keep", ref.get());
    }

    // ---------------------------------------------------------------- getAndAccumulate / accumulateAndGet

    public void testGetAndAccumulateReturnsPreviousValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String prev = ref.getAndAccumulate("b", (current, x) -> current + x);
        assertEquals("getAndAccumulate returns the previous value", "a", prev);
        assertEquals("getAndAccumulate stores the result", "ab", ref.get());
    }

    public void testAccumulateAndGetReturnsNewValue() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String next = ref.accumulateAndGet("b", (current, x) -> current + x);
        assertEquals("accumulateAndGet returns the new value", "ab", next);
        assertEquals("accumulateAndGet stores the result", "ab", ref.get());
    }

    public void testGetAndAccumulateArgumentOrder() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        ref.getAndAccumulate("b", (current, x) -> current + "," + x);
        assertEquals("function is called as f(current, x)", "a,b", ref.get());
    }

    public void testAccumulateAndGetArgumentOrder() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String next = ref.accumulateAndGet("b", (current, x) -> current + "," + x);
        assertEquals("function is called as f(current, x)", "a,b", next);
    }

    public void testAccumulateAcceptsNullArgument() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        String next = ref.accumulateAndGet(null, (current, x) -> current + ":" + x);
        assertEquals("null is passed as the function argument", "a:null", next);
    }

    public void testAccumulateOnNullReference() {
        AtomicReference<String> ref = new AtomicReference<String>();
        String next = ref.accumulateAndGet("b", (current, x) -> current == null ? x : current + x);
        assertEquals("accumulate from a null reference", "b", next);
        assertEquals("accumulate from a null reference stores the result", "b", ref.get());
    }

    public void testAccumulateAndGetNullOperatorThrows() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        try {
            ref.accumulateAndGet("b", null);
            fail("accumulateAndGet with a null operator should throw NullPointerException");
        } catch (NullPointerException expected) {
            // expected
        }
        assertEquals("value unchanged after null operator", "a", ref.get());
    }

    // ---------------------------------------------------------------- concurrency (deterministic outcomes)

    public void testUpdateAndGetUnderContention() throws InterruptedException {
        final AtomicReference<Integer> ref = new AtomicReference<Integer>(Integer.valueOf(0));
        Runnable task = () -> {
            for (int i = 0; i < 500; i++) {
                ref.updateAndGet(v -> Integer.valueOf(v.intValue() + 1));
            }
        };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        assertEquals("no update is lost under contention", 1000L, ref.get().longValue());
    }

    public void testAccumulateAndGetUnderContention() throws InterruptedException {
        final AtomicReference<Long> ref = new AtomicReference<Long>(Long.valueOf(0L));
        Runnable task = () -> {
            for (int i = 0; i < 250; i++) {
                ref.accumulateAndGet(Long.valueOf(2L), (a, b) -> Long.valueOf(a.longValue() + b.longValue()));
            }
        };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        assertEquals("accumulate loses nothing under contention", 1000L, ref.get().longValue());
    }

    public void testCompareAndSetRaceHasExactlyOneWinner() throws InterruptedException {
        final AtomicReference<String> ref = new AtomicReference<String>("start");
        final boolean[] wins = new boolean[2];
        Thread t1 = new Thread(() -> {
            wins[0] = ref.compareAndSet("start", "winner");
        });
        Thread t2 = new Thread(() -> {
            wins[1] = ref.compareAndSet("start", "winner");
        });
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        long count = (wins[0] ? 1L : 0L) + (wins[1] ? 1L : 0L);
        assertEquals("exactly one compareAndSet wins the race", 1L, count);
        assertEquals("the winner's value is stored", "winner", ref.get());
    }

    // ---------------------------------------------------------------- serialization

    public void testIsSerializable() {
        AtomicReference<String> ref = new AtomicReference<String>("a");
        assertTrue("AtomicReference is Serializable", ref instanceof Serializable);
    }

    public void testSerializationRoundTrip() throws Exception {
        AtomicReference<String> original = new AtomicReference<String>("payload");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(buffer);
        out.writeObject(original);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(buffer.toByteArray()));
        AtomicReference<?> copy = (AtomicReference<?>) in.readObject();
        in.close();
        assertEquals("deserialized reference keeps its value", "payload", copy.get());
    }

    public void testSerializationOfNullValue() throws Exception {
        AtomicReference<String> original = new AtomicReference<String>();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(buffer);
        out.writeObject(original);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(buffer.toByteArray()));
        AtomicReference<?> copy = (AtomicReference<?>) in.readObject();
        in.close();
        assertNull("deserialized null value stays null", copy.get());
    }

    // ---------------------------------------------------------------- generics / nesting

    public void testGenericIntegerReference() {
        AtomicReference<Integer> ref = new AtomicReference<Integer>(Integer.valueOf(7));
        assertEquals("integer value stored", 7L, ref.get().longValue());
        assertTrue("CAS with the cached box succeeds", ref.compareAndSet(Integer.valueOf(7), Integer.valueOf(8)));
        assertEquals("integer value updated", 8L, ref.get().longValue());
    }

    public void testGenericNestedReference() {
        AtomicReference<String> inner = new AtomicReference<String>("inner");
        AtomicReference<AtomicReference<String>> outer = new AtomicReference<AtomicReference<String>>(inner);
        assertSame("nested reference stored as-is", inner, outer.get());
        assertEquals("inner value is reachable", "inner", outer.get().get());
    }
}
