package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for java.util.concurrent.atomic.AtomicBoolean.
 * Oracle: Android 10 (API 29) documented behaviour.
 */
public class AtomicAtomicBooleanTests {

    public AtomicAtomicBooleanTests() {
    }

    private static AtomicBoolean roundTrip(AtomicBoolean a) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(a);
        oos.close();
        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()));
        try {
            return (AtomicBoolean) ois.readObject();
        } finally {
            ois.close();
        }
    }

    private static void joinAll(Thread... ts) throws InterruptedException {
        for (Thread t : ts) {
            t.join();
        }
    }

    // ---------- construction / get ----------

    public void testDefaultConstructorIsFalse() {
        assertFalse("new AtomicBoolean() is false", new AtomicBoolean().get());
    }

    public void testConstructorWithTrue() {
        assertTrue("new AtomicBoolean(true).get()", new AtomicBoolean(true).get());
    }

    public void testConstructorWithFalse() {
        assertFalse("new AtomicBoolean(false).get()", new AtomicBoolean(false).get());
    }

    public void testGetAfterSetTrue() {
        AtomicBoolean a = new AtomicBoolean();
        a.set(true);
        assertTrue("get after set(true)", a.get());
    }

    public void testGetAfterSetFalse() {
        AtomicBoolean a = new AtomicBoolean(true);
        a.set(false);
        assertFalse("get after set(false)", a.get());
    }

    public void testSetIsIdempotent() {
        AtomicBoolean a = new AtomicBoolean();
        a.set(true);
        a.set(true);
        assertTrue("set(true) twice", a.get());
        a.set(false);
        a.set(false);
        assertFalse("set(false) twice", a.get());
    }

    // ---------- compareAndSet ----------

    public void testCompareAndSetFalseToTrue() {
        AtomicBoolean a = new AtomicBoolean();
        assertTrue("cas(false,true) succeeds", a.compareAndSet(false, true));
        assertTrue("value is true", a.get());
    }

    public void testCompareAndSetTrueToFalse() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertTrue("cas(true,false) succeeds", a.compareAndSet(true, false));
        assertFalse("value is false", a.get());
    }

    public void testCompareAndSetMismatchTrueExpected() {
        AtomicBoolean a = new AtomicBoolean();
        assertFalse("cas(true,false) on false fails", a.compareAndSet(true, false));
        assertFalse("value unchanged", a.get());
    }

    public void testCompareAndSetMismatchFalseExpected() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertFalse("cas(false,true) on true fails", a.compareAndSet(false, true));
        assertTrue("value unchanged", a.get());
    }

    public void testCompareAndSetSameValueFalse() {
        AtomicBoolean a = new AtomicBoolean();
        assertTrue("cas(false,false) succeeds", a.compareAndSet(false, false));
        assertFalse("value is false", a.get());
    }

    public void testCompareAndSetSameValueTrue() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertTrue("cas(true,true) succeeds", a.compareAndSet(true, true));
        assertTrue("value is true", a.get());
    }

    public void testCompareAndSetChain() {
        AtomicBoolean a = new AtomicBoolean();
        assertTrue("cas1", a.compareAndSet(false, true));
        assertTrue("cas2", a.compareAndSet(true, false));
        assertTrue("cas3", a.compareAndSet(false, true));
        assertTrue("value is true", a.get());
    }

    public void testCompareAndSetAfterLazySet() {
        AtomicBoolean a = new AtomicBoolean();
        a.lazySet(true);
        assertTrue("cas(true,false) after lazySet", a.compareAndSet(true, false));
        assertFalse("value is false", a.get());
    }

    // ---------- weakCompareAndSet ----------

    public void testWeakCompareAndSetFalseToTrue() {
        AtomicBoolean a = new AtomicBoolean();
        assertTrue("weakCas(false,true) succeeds", a.weakCompareAndSet(false, true));
        assertTrue("value is true", a.get());
    }

    public void testWeakCompareAndSetTrueToFalse() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertTrue("weakCas(true,false) succeeds", a.weakCompareAndSet(true, false));
        assertFalse("value is false", a.get());
    }

    public void testWeakCompareAndSetMismatch() {
        AtomicBoolean a = new AtomicBoolean();
        assertFalse("weakCas(true,false) on false fails", a.weakCompareAndSet(true, false));
        assertFalse("value unchanged", a.get());
    }

    public void testWeakCompareAndSetSameValue() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertTrue("weakCas(true,true) succeeds", a.weakCompareAndSet(true, true));
        assertTrue("value is true", a.get());
    }

    public void testWeakCompareAndSetRepeatedSameValue() {
        AtomicBoolean a = new AtomicBoolean();
        for (int i = 0; i < 5; i++) {
            assertTrue("weakCas(false,false) #" + i, a.weakCompareAndSet(false, false));
        }
        assertFalse("value still false", a.get());
    }

    // ---------- lazySet ----------

    public void testLazySetTrue() {
        AtomicBoolean a = new AtomicBoolean();
        a.lazySet(true);
        assertTrue("lazySet(true) visible to get", a.get());
    }

    public void testLazySetFalse() {
        AtomicBoolean a = new AtomicBoolean(true);
        a.lazySet(false);
        assertFalse("lazySet(false) visible to get", a.get());
    }

    public void testLazySetThenSet() {
        AtomicBoolean a = new AtomicBoolean();
        a.lazySet(true);
        a.set(false);
        assertFalse("set after lazySet wins", a.get());
    }

    // ---------- getAndSet ----------

    public void testGetAndSetReturnsPreviousFalse() {
        AtomicBoolean a = new AtomicBoolean();
        assertFalse("getAndSet(true) returns false", a.getAndSet(true));
        assertTrue("value is true", a.get());
    }

    public void testGetAndSetReturnsPreviousTrue() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertTrue("getAndSet(false) returns true", a.getAndSet(false));
        assertFalse("value is false", a.get());
    }

    public void testGetAndSetSameValue() {
        AtomicBoolean a = new AtomicBoolean(true);
        assertTrue("getAndSet(true) returns true", a.getAndSet(true));
        assertTrue("value is true", a.get());
    }

    public void testGetAndSetAlternating() {
        AtomicBoolean a = new AtomicBoolean();
        for (int i = 0; i < 10; i++) {
            assertFalse("getAndSet(true) round " + i, a.getAndSet(true));
            assertTrue("getAndSet(false) round " + i, a.getAndSet(false));
        }
        assertFalse("value back to false", a.get());
    }

    public void testGetAndSetAfterSet() {
        AtomicBoolean a = new AtomicBoolean();
        a.set(true);
        assertTrue("getAndSet(false) after set(true)", a.getAndSet(false));
        assertFalse("value is false", a.get());
    }

    // ---------- toString ----------

    public void testToStringFalse() {
        assertEquals("toString of false", "false", new AtomicBoolean().toString());
    }

    public void testToStringTrue() {
        assertEquals("toString of true", "true", new AtomicBoolean(true).toString());
    }

    public void testToStringMatchesGet() {
        AtomicBoolean a = new AtomicBoolean();
        a.set(true);
        assertEquals("toString matches get", Boolean.toString(a.get()), a.toString());
        a.set(false);
        assertEquals("toString matches get", Boolean.toString(a.get()), a.toString());
    }

    // ---------- serialization ----------

    public void testImplementsSerializable() {
        assertTrue("AtomicBoolean is Serializable", new AtomicBoolean() instanceof Serializable);
    }

    public void testSerializationRoundTripFalse() throws Exception {
        assertFalse("round trip false", roundTrip(new AtomicBoolean(false)).get());
    }

    public void testSerializationRoundTripTrue() throws Exception {
        assertTrue("round trip true", roundTrip(new AtomicBoolean(true)).get());
    }

    public void testDeserializedIsIndependent() throws Exception {
        AtomicBoolean original = new AtomicBoolean(true);
        AtomicBoolean copy = roundTrip(original);
        copy.set(false);
        assertTrue("original unchanged", original.get());
        assertFalse("copy changed", copy.get());
    }

    public void testSerializationAfterGetAndSet() throws Exception {
        AtomicBoolean a = new AtomicBoolean();
        a.getAndSet(true);
        assertTrue("round trip after getAndSet", roundTrip(a).get());
    }

    // ---------- multi-step state ----------

    public void testManyFlipsKeepConsistency() {
        AtomicBoolean a = new AtomicBoolean();
        boolean expected = false;
        for (int i = 0; i < 50; i++) {
            expected = !expected;
            a.set(expected);
            assertEquals("flip " + i + " matches", expected, a.get());
        }
    }

    public void testCompareAndSetFalseToTrueThenBack() {
        AtomicBoolean a = new AtomicBoolean();
        assertTrue("to true", a.compareAndSet(false, true));
        assertTrue("to false", a.compareAndSet(true, false));
        assertFalse("value is false", a.get());
    }

    public void testGetAndSetInLoopCountsTransitions() {
        AtomicBoolean a = new AtomicBoolean(true);
        for (int i = 0; i < 5; i++) {
            assertTrue("prev true #" + i, a.getAndSet(false));
            assertFalse("prev false #" + i, a.getAndSet(true));
        }
        assertTrue("value is true", a.get());
    }

    // ---------- concurrency (deterministic invariants only) ----------

    public void testSetVisibleAcrossThread() throws Exception {
        final AtomicBoolean a = new AtomicBoolean();
        Thread t = new Thread(new Runnable() {
            public void run() {
                a.set(true);
            }
        });
        t.start();
        joinAll(t);
        assertTrue("set by other thread visible after join", a.get());
    }

    public void testCompareAndSetVisibleAcrossThread() throws Exception {
        final AtomicBoolean a = new AtomicBoolean();
        Thread t = new Thread(new Runnable() {
            public void run() {
                a.compareAndSet(false, true);
            }
        });
        t.start();
        joinAll(t);
        assertTrue("cas by other thread visible after join", a.get());
    }

    public void testOnlyOneCompareAndSetWinner() throws Exception {
        final AtomicBoolean flag = new AtomicBoolean(false);
        final AtomicInteger winners = new AtomicInteger();
        Runnable r = new Runnable() {
            public void run() {
                if (flag.compareAndSet(false, true)) {
                    winners.incrementAndGet();
                }
            }
        };
        Thread[] ts = new Thread[8];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(r);
        }
        for (Thread t : ts) {
            t.start();
        }
        joinAll(ts);
        assertTrue("exactly one cas winner, got " + winners.get(), winners.get() == 1);
        assertTrue("flag is true", flag.get());
    }

    public void testOnlyOneGetAndSetSeesFalse() throws Exception {
        final AtomicBoolean flag = new AtomicBoolean(false);
        final AtomicInteger sawFalse = new AtomicInteger();
        Runnable r = new Runnable() {
            public void run() {
                if (!flag.getAndSet(true)) {
                    sawFalse.incrementAndGet();
                }
            }
        };
        Thread[] ts = new Thread[8];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(r);
        }
        for (Thread t : ts) {
            t.start();
        }
        joinAll(ts);
        assertTrue("exactly one getAndSet saw false, got " + sawFalse.get(), sawFalse.get() == 1);
    }

    public void testSpinLockMutualExclusion() throws Exception {
        final AtomicBoolean lock = new AtomicBoolean(false);
        final AtomicInteger counter = new AtomicInteger();
        Runnable r = new Runnable() {
            public void run() {
                for (int i = 0; i < 500; i++) {
                    while (!lock.compareAndSet(false, true)) {
                        // spin
                    }
                    counter.incrementAndGet();
                    lock.set(false);
                }
            }
        };
        Thread t1 = new Thread(r);
        Thread t2 = new Thread(r);
        t1.start();
        t2.start();
        joinAll(t1, t2);
        assertTrue("spin lock counter is 1000, got " + counter.get(), counter.get() == 1000);
        assertFalse("lock released", lock.get());
    }
}
