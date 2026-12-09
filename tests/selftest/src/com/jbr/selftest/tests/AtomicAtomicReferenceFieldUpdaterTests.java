package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

public class AtomicAtomicReferenceFieldUpdaterTests {

    public static class StringHolder { public volatile String value; }
    public static class IntegerHolder { public volatile Integer value; }
    public static class ObjectHolder { public volatile Object value; }
    public static class CharSequenceHolder { public volatile CharSequence value; }
    public static class NonVolatileHolder { public String value; }
    public static class ParentHolder { public volatile String value; }
    public static class ChildHolder extends ParentHolder { }

    private static AtomicReferenceFieldUpdater<StringHolder, String> stringUpdater() {
        return AtomicReferenceFieldUpdater.newUpdater(StringHolder.class, String.class, "value");
    }

    private static AtomicReferenceFieldUpdater<IntegerHolder, Integer> integerUpdater() {
        return AtomicReferenceFieldUpdater.newUpdater(IntegerHolder.class, Integer.class, "value");
    }

    private static AtomicReferenceFieldUpdater<ObjectHolder, Object> objectUpdater() {
        return AtomicReferenceFieldUpdater.newUpdater(ObjectHolder.class, Object.class, "value");
    }

    private static AtomicReferenceFieldUpdater<CharSequenceHolder, CharSequence> charSequenceUpdater() {
        return AtomicReferenceFieldUpdater.newUpdater(CharSequenceHolder.class, CharSequence.class, "value");
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static AtomicReferenceFieldUpdater rawStringUpdater() {
        return AtomicReferenceFieldUpdater.newUpdater(StringHolder.class, String.class, "value");
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static AtomicReferenceFieldUpdater rawCharSequenceUpdater() {
        return AtomicReferenceFieldUpdater.newUpdater(CharSequenceHolder.class, CharSequence.class, "value");
    }

    public void testNewUpdaterReturnsNonNull() {
        assertNotNull("newUpdater returns non-null", stringUpdater());
    }

    public void testNewUpdaterWorksForVolatileStringField() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("newUpdater string field get", "a", stringUpdater().get(h));
    }

    public void testNewUpdaterRejectsNonVolatileField() {
        assertThrows("newUpdater non-volatile field", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                AtomicReferenceFieldUpdater.newUpdater(NonVolatileHolder.class, String.class, "value");
            }
        });
    }

    public void testNewUpdaterRejectsMissingField() {
        assertThrows("newUpdater missing field", RuntimeException.class, new Block() {
            public void run() throws Throwable {
                AtomicReferenceFieldUpdater.newUpdater(StringHolder.class, String.class, "missing");
            }
        });
    }

    public void testNewUpdaterRejectsWrongFieldType() {
        assertThrows("newUpdater wrong field type", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                AtomicReferenceFieldUpdater.newUpdater(StringHolder.class, Integer.class, "value");
            }
        });
    }

    public void testNewUpdaterRejectsInheritedField() {
        assertThrows("newUpdater inherited field", RuntimeException.class, new Block() {
            public void run() throws Throwable {
                AtomicReferenceFieldUpdater.newUpdater(ChildHolder.class, String.class, "value");
            }
        });
    }

    public void testNewUpdaterAcceptsObjectField() {
        ObjectHolder h = new ObjectHolder();
        h.value = Integer.valueOf(1);
        assertEquals("newUpdater object field", Integer.valueOf(1), objectUpdater().get(h));
    }

    public void testNewUpdaterAcceptsCharSequenceField() {
        CharSequenceHolder h = new CharSequenceHolder();
        h.value = "a";
        assertEquals("newUpdater CharSequence field", "a", charSequenceUpdater().get(h));
    }

    public void testGetInitiallyNull() {
        assertNull("get initially null", stringUpdater().get(new StringHolder()));
    }

    public void testSetStoresValue() {
        StringHolder h = new StringHolder();
        stringUpdater().set(h, "a");
        assertEquals("set stores value", "a", h.value);
    }

    public void testSetNullClearsValue() {
        StringHolder h = new StringHolder();
        h.value = "a";
        stringUpdater().set(h, null);
        assertNull("set null clears value", h.value);
    }

    public void testSetVisibleThroughGet() {
        StringHolder h = new StringHolder();
        AtomicReferenceFieldUpdater<StringHolder, String> u = stringUpdater();
        u.set(h, "a");
        assertEquals("set visible through get", "a", u.get(h));
    }

    public void testLazySetStoresValue() {
        StringHolder h = new StringHolder();
        stringUpdater().lazySet(h, "a");
        assertEquals("lazySet stores value", "a", h.value);
    }

    public void testLazySetNullClearsValue() {
        StringHolder h = new StringHolder();
        h.value = "a";
        stringUpdater().lazySet(h, null);
        assertNull("lazySet null clears value", h.value);
    }

    public void testGetAfterLazySet() {
        StringHolder h = new StringHolder();
        AtomicReferenceFieldUpdater<StringHolder, String> u = stringUpdater();
        u.lazySet(h, "a");
        assertEquals("get after lazySet", "a", u.get(h));
    }

    public void testGetWrongTargetClassCastException() {
        assertThrows("get wrong target", ClassCastException.class, new Block() {
            public void run() throws Throwable { rawStringUpdater().get(new Object()); }
        });
    }

    public void testGetNullTargetClassCastException() {
        assertThrows("get null target", ClassCastException.class, new Block() {
            public void run() throws Throwable { stringUpdater().get(null); }
        });
    }

    public void testSetWrongTargetClassCastException() {
        assertThrows("set wrong target", ClassCastException.class, new Block() {
            public void run() throws Throwable { rawStringUpdater().set(new Object(), "a"); }
        });
    }

    public void testSetNullTargetClassCastException() {
        assertThrows("set null target", ClassCastException.class, new Block() {
            public void run() throws Throwable { stringUpdater().set(null, "a"); }
        });
    }

    public void testSetWrongUpdateTypeClassCastException() {
        assertThrows("set wrong update type", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                StringHolder h = new StringHolder();
                h.value = "a";
                rawStringUpdater().set(h, Integer.valueOf(1));
            }
        });
    }

    public void testSetNullUpdateAllowed() {
        StringHolder h = new StringHolder();
        AtomicReferenceFieldUpdater<StringHolder, String> u = stringUpdater();
        u.set(h, "a");
        u.set(h, null);
        assertNull("set null update allowed", h.value);
    }

    public void testLazySetWrongTargetClassCastException() {
        assertThrows("lazySet wrong target", ClassCastException.class, new Block() {
            public void run() throws Throwable { rawStringUpdater().lazySet(new Object(), "a"); }
        });
    }

    public void testLazySetWrongUpdateTypeClassCastException() {
        assertThrows("lazySet wrong update type", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                StringHolder h = new StringHolder();
                h.value = "a";
                rawStringUpdater().lazySet(h, Integer.valueOf(1));
            }
        });
    }

    public void testCompareAndSetSucceedsWhenExpected() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertTrue("compareAndSet succeeds", stringUpdater().compareAndSet(h, "a", "b"));
        assertEquals("compareAndSet success value", "b", h.value);
    }

    public void testCompareAndSetFailsWhenExpectedDifferent() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertFalse("compareAndSet fails", stringUpdater().compareAndSet(h, "b", "c"));
        assertEquals("compareAndSet failure leaves value", "a", h.value);
    }

    public void testCompareAndSetUsesIdentityNotEquals() {
        StringHolder h = new StringHolder();
        String first = new String("x");
        h.value = first;
        assertFalse("compareAndSet uses identity", stringUpdater().compareAndSet(h, new String("x"), "y"));
        assertSame("compareAndSet identity keeps value", first, h.value);
    }

    public void testCompareAndSetNullExpected() {
        StringHolder h = new StringHolder();
        assertTrue("compareAndSet null expected", stringUpdater().compareAndSet(h, null, "a"));
        assertEquals("compareAndSet null expected value", "a", h.value);
    }

    public void testCompareAndSetToNull() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertTrue("compareAndSet to null", stringUpdater().compareAndSet(h, "a", null));
        assertNull("compareAndSet to null value", h.value);
    }

    public void testCompareAndSetWrongTargetClassCastException() {
        assertThrows("compareAndSet wrong target", ClassCastException.class, new Block() {
            public void run() throws Throwable { rawStringUpdater().compareAndSet(new Object(), null, "a"); }
        });
    }

    public void testCompareAndSetNullTargetClassCastException() {
        assertThrows("compareAndSet null target", ClassCastException.class, new Block() {
            public void run() throws Throwable { stringUpdater().compareAndSet(null, null, "a"); }
        });
    }

    public void testCompareAndSetWrongUpdateTypeClassCastException() {
        assertThrows("compareAndSet wrong update type", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                StringHolder h = new StringHolder();
                h.value = "a";
                rawStringUpdater().compareAndSet(h, "a", Integer.valueOf(1));
            }
        });
    }

    public void testWeakCompareAndSetFailsWithWrongExpected() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertFalse("weakCompareAndSet wrong expected", stringUpdater().weakCompareAndSet(h, "b", "c"));
        assertEquals("weakCompareAndSet wrong expected leaves value", "a", h.value);
    }

    public void testWeakCompareAndSetWrongTargetClassCastException() {
        assertThrows("weakCompareAndSet wrong target", ClassCastException.class, new Block() {
            public void run() throws Throwable { rawStringUpdater().weakCompareAndSet(new Object(), null, "a"); }
        });
    }

    public void testWeakCompareAndSetWrongUpdateTypeClassCastException() {
        assertThrows("weakCompareAndSet wrong update type", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                StringHolder h = new StringHolder();
                h.value = "a";
                rawStringUpdater().weakCompareAndSet(h, "a", Integer.valueOf(1));
            }
        });
    }

    public void testGetAndSetReturnsPrevious() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("getAndSet returns previous", "a", stringUpdater().getAndSet(h, "b"));
        assertEquals("getAndSet sets new", "b", h.value);
    }

    public void testGetAndSetFromNull() {
        StringHolder h = new StringHolder();
        assertNull("getAndSet from null returns null", stringUpdater().getAndSet(h, "a"));
        assertEquals("getAndSet from null sets value", "a", h.value);
    }

    public void testGetAndSetToNull() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("getAndSet to null returns previous", "a", stringUpdater().getAndSet(h, null));
        assertNull("getAndSet to null sets null", h.value);
    }

    public void testGetAndSetReplacesValue() {
        StringHolder h = new StringHolder();
        h.value = "a";
        stringUpdater().getAndSet(h, "b");
        assertEquals("getAndSet replaces value", "b", h.value);
    }

    public void testGetAndSetWrongTargetClassCastException() {
        assertThrows("getAndSet wrong target", ClassCastException.class, new Block() {
            public void run() throws Throwable { rawStringUpdater().getAndSet(new Object(), "a"); }
        });
    }

    public void testGetAndSetWrongUpdateTypeClassCastException() {
        assertThrows("getAndSet wrong update type", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                StringHolder h = new StringHolder();
                h.value = "a";
                rawStringUpdater().getAndSet(h, Integer.valueOf(1));
            }
        });
    }

    public void testGetAndUpdateReturnsPrevious() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("getAndUpdate returns previous", "a", stringUpdater().getAndUpdate(h, s -> s + "!"));
    }

    public void testGetAndUpdateAppliesFunction() {
        StringHolder h = new StringHolder();
        h.value = "a";
        stringUpdater().getAndUpdate(h, s -> s + "!");
        assertEquals("getAndUpdate applies function", "a!", h.value);
    }

    public void testGetAndUpdateIdentity() {
        StringHolder h = new StringHolder();
        h.value = new String("a");
        String result = stringUpdater().getAndUpdate(h, s -> s);
        assertSame("getAndUpdate identity returns same", h.value, result);
    }

    public void testGetAndUpdateNullPrevious() {
        StringHolder h = new StringHolder();
        assertNull("getAndUpdate null previous returns null", stringUpdater().getAndUpdate(h, s -> s == null ? "n" : s + "!"));
        assertEquals("getAndUpdate null previous sets value", "n", h.value);
    }

    public void testGetAndUpdateNullResult() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("getAndUpdate null result returns previous", "a", stringUpdater().getAndUpdate(h, s -> null));
        assertNull("getAndUpdate null result sets null", h.value);
    }

    public void testUpdateAndGetReturnsUpdated() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("updateAndGet returns updated", "a!", stringUpdater().updateAndGet(h, s -> s + "!"));
    }

    public void testUpdateAndGetAppliesFunction() {
        StringHolder h = new StringHolder();
        h.value = "a";
        stringUpdater().updateAndGet(h, s -> s + "!");
        assertEquals("updateAndGet applies function", "a!", h.value);
    }

    public void testUpdateAndGetIdentity() {
        StringHolder h = new StringHolder();
        h.value = new String("a");
        String result = stringUpdater().updateAndGet(h, s -> s);
        assertSame("updateAndGet identity returns same", h.value, result);
    }

    public void testUpdateAndGetNullPrevious() {
        StringHolder h = new StringHolder();
        assertEquals("updateAndGet null previous returns next", "n", stringUpdater().updateAndGet(h, s -> s == null ? "n" : s + "!"));
        assertEquals("updateAndGet null previous sets value", "n", h.value);
    }

    public void testUpdateAndGetNullResult() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertNull("updateAndGet null result returns null", stringUpdater().updateAndGet(h, s -> null));
        assertNull("updateAndGet null result sets null", h.value);
    }

    public void testGetAndAccumulateReturnsPrevious() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("getAndAccumulate returns previous", "a", stringUpdater().getAndAccumulate(h, "b", (a, b) -> a + b));
        assertEquals("getAndAccumulate sets next", "ab", h.value);
    }

    public void testGetAndAccumulateAppliesBinary() {
        IntegerHolder h = new IntegerHolder();
        h.value = Integer.valueOf(1);
        assertEquals("getAndAccumulate integer returns previous", Integer.valueOf(1), integerUpdater().getAndAccumulate(h, Integer.valueOf(2), (a, b) -> a + b));
        assertEquals("getAndAccumulate integer sets next", Integer.valueOf(3), h.value);
    }

    public void testGetAndAccumulateArgumentOrder() {
        StringHolder h = new StringHolder();
        h.value = "A";
        BinaryOperator<String> f = (a, b) -> a + b;
        assertEquals("getAndAccumulate argument order returns previous", "A", stringUpdater().getAndAccumulate(h, "X", f));
        assertEquals("getAndAccumulate argument order sets next", "AX", h.value);
    }

    public void testGetAndAccumulateNullPrevious() {
        StringHolder h = new StringHolder();
        assertNull("getAndAccumulate null previous returns null", stringUpdater().getAndAccumulate(h, "X", (a, b) -> (a == null ? "" : a) + b));
        assertEquals("getAndAccumulate null previous sets value", "X", h.value);
    }

    public void testAccumulateAndGetReturnsUpdated() {
        StringHolder h = new StringHolder();
        h.value = "a";
        assertEquals("accumulateAndGet returns updated", "ab", stringUpdater().accumulateAndGet(h, "b", (a, b) -> a + b));
        assertEquals("accumulateAndGet sets next", "ab", h.value);
    }

    public void testAccumulateAndGetAppliesBinary() {
        IntegerHolder h = new IntegerHolder();
        h.value = Integer.valueOf(1);
        assertEquals("accumulateAndGet integer returns next", Integer.valueOf(3), integerUpdater().accumulateAndGet(h, Integer.valueOf(2), (a, b) -> a + b));
        assertEquals("accumulateAndGet integer sets next", Integer.valueOf(3), h.value);
    }

    public void testAccumulateAndGetArgumentOrder() {
        StringHolder h = new StringHolder();
        h.value = "A";
        BinaryOperator<String> f = (a, b) -> a + b;
        assertEquals("accumulateAndGet argument order returns next", "AX", stringUpdater().accumulateAndGet(h, "X", f));
        assertEquals("accumulateAndGet argument order sets next", "AX", h.value);
    }

    public void testAccumulateAndGetNullPrevious() {
        StringHolder h = new StringHolder();
        assertEquals("accumulateAndGet null previous returns next", "X", stringUpdater().accumulateAndGet(h, "X", (a, b) -> (a == null ? "" : a) + b));
        assertEquals("accumulateAndGet null previous sets value", "X", h.value);
    }

    public void testObjectUpdaterAcceptsDifferentUpdateTypes() {
        ObjectHolder h = new ObjectHolder();
        AtomicReferenceFieldUpdater<ObjectHolder, Object> u = objectUpdater();
        u.set(h, "a");
        u.set(h, Integer.valueOf(1));
        assertEquals("object updater accepts different types", Integer.valueOf(1), h.value);
    }

    public void testCharSequenceUpdaterAcceptsString() {
        CharSequenceHolder h = new CharSequenceHolder();
        h.value = "a";
        StringBuilder sb = new StringBuilder("b");
        charSequenceUpdater().set(h, sb);
        assertSame("CharSequence updater accepts StringBuilder", sb, h.value);
    }

    public void testCharSequenceUpdaterRejectsInteger() {
        assertThrows("CharSequence updater rejects Integer", ClassCastException.class, new Block() {
            public void run() throws Throwable {
                CharSequenceHolder h = new CharSequenceHolder();
                h.value = "a";
                rawCharSequenceUpdater().set(h, Integer.valueOf(1));
            }
        });
    }

    public void testCompareAndSetAfterLazySet() {
        StringHolder h = new StringHolder();
        AtomicReferenceFieldUpdater<StringHolder, String> u = stringUpdater();
        u.lazySet(h, "a");
        assertTrue("compareAndSet after lazySet", u.compareAndSet(h, "a", "b"));
        assertEquals("compareAndSet after lazySet value", "b", h.value);
    }

    public void testUpdateAndGetIsAtomicAcrossThreads() throws Exception {
        IntegerHolder h = new IntegerHolder();
        h.value = Integer.valueOf(0);
        AtomicReferenceFieldUpdater<IntegerHolder, Integer> u = integerUpdater();
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    u.updateAndGet(h, v -> v + 1);
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }
        assertEquals("updateAndGet atomic total", Integer.valueOf(4000), h.value);
    }
}
