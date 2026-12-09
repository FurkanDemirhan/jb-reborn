package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

public class AtomicIntegerArrayTests {
    public AtomicIntegerArrayTests() {}

    private static AtomicIntegerArray of(int... values) {
        return new AtomicIntegerArray(values);
    }

    public void testLengthFromLengthConstructor() {
        assertEquals("length constructor", 3, new AtomicIntegerArray(3).length());
    }

    public void testLengthFromArrayConstructor() {
        assertEquals("array constructor length", 2, of(4, 5).length());
    }

    public void testConstructorNegativeLengthThrows() {
        assertThrows("negative length", NegativeArraySizeException.class, new Block() {
            public void run() throws Throwable {
                new AtomicIntegerArray(-1);
            }
        });
    }

    public void testConstructorNullArrayThrows() {
        assertThrows("null array", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                new AtomicIntegerArray((int[]) null);
            }
        });
    }

    public void testCopyConstructorCopiesValues() {
        AtomicIntegerArray a = of(1, 2, 3);
        assertEquals("copy value 0", 1, a.get(0));
        assertEquals("copy value 2", 3, a.get(2));
    }

    public void testCopyConstructorClonesInputArray() {
        int[] source = { 1, 2, 3 };
        AtomicIntegerArray a = new AtomicIntegerArray(source);
        source[0] = 99;
        assertEquals("input array isolated", 1, a.get(0));
    }

    public void testCopyConstructorClonesStoredArray() {
        int[] source = { 1, 2, 3 };
        AtomicIntegerArray a = new AtomicIntegerArray(source);
        a.set(0, 99);
        assertEquals("stored array isolated", 1, source[0]);
    }

    public void testGetInitialValueZero() {
        assertEquals("initial zero", 0, new AtomicIntegerArray(2).get(1));
    }

    public void testGetReturnsSetValue() {
        AtomicIntegerArray a = of(0);
        a.set(0, 42);
        assertEquals("get after set", 42, a.get(0));
    }

    public void testGetNegativeIndexThrows() {
        assertThrows("get negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).get(-1);
            }
        });
    }

    public void testGetIndexAtLengthThrows() {
        assertThrows("get at length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).get(1);
            }
        });
    }

    public void testSetNegativeIndexThrows() {
        assertThrows("set negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).set(-1, 5);
            }
        });
    }

    public void testSetIndexAtLengthThrows() {
        assertThrows("set at length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).set(1, 5);
            }
        });
    }

    public void testSetOnlyAffectsGivenIndex() {
        AtomicIntegerArray a = of(0, 0, 0);
        a.set(1, 7);
        assertEquals("other index unchanged", 0, a.get(0));
        assertEquals("target index set", 7, a.get(1));
        assertEquals("later index unchanged", 0, a.get(2));
    }

    public void testLazySetVisibleToGet() {
        AtomicIntegerArray a = of(0);
        a.lazySet(0, 11);
        assertEquals("lazySet visible", 11, a.get(0));
    }

    public void testLazySetNegativeIndexThrows() {
        assertThrows("lazySet negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).lazySet(-1, 5);
            }
        });
    }

    public void testGetAndSetReturnsPrevious() {
        AtomicIntegerArray a = of(3);
        assertEquals("getAndSet previous", 3, a.getAndSet(0, 8));
    }

    public void testGetAndSetStoresNewValue() {
        AtomicIntegerArray a = of(3);
        a.getAndSet(0, 8);
        assertEquals("getAndSet new value", 8, a.get(0));
    }

    public void testGetAndSetNegativeIndexThrows() {
        assertThrows("getAndSet negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).getAndSet(-1, 5);
            }
        });
    }

    public void testCompareAndSetSuccess() {
        AtomicIntegerArray a = of(1);
        assertTrue("CAS success", a.compareAndSet(0, 1, 2));
        assertEquals("CAS updated", 2, a.get(0));
    }

    public void testCompareAndSetFailureLeavesValue() {
        AtomicIntegerArray a = of(1);
        assertFalse("CAS failure", a.compareAndSet(0, 9, 2));
        assertEquals("CAS failure unchanged", 1, a.get(0));
    }

    public void testCompareAndSetNegativeIndexThrows() {
        assertThrows("CAS negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).compareAndSet(-1, 0, 1);
            }
        });
    }

    public void testWeakCompareAndSetMismatch() {
        AtomicIntegerArray a = of(1);
        assertFalse("weak CAS mismatch", a.weakCompareAndSet(0, 9, 2));
        assertEquals("weak CAS mismatch unchanged", 1, a.get(0));
    }

    public void testWeakCompareAndSetResultMatchesValue() {
        AtomicIntegerArray a = of(1);
        boolean ok = a.weakCompareAndSet(0, 1, 2);
        assertEquals("weak CAS result", ok ? 2 : 1, a.get(0));
    }

    public void testGetAndIncrementReturnsPrevious() {
        AtomicIntegerArray a = of(5);
        assertEquals("getAndIncrement previous", 5, a.getAndIncrement(0));
    }

    public void testIncrementAndGetReturnsUpdated() {
        AtomicIntegerArray a = of(5);
        assertEquals("incrementAndGet updated", 6, a.incrementAndGet(0));
    }

    public void testGetAndDecrementReturnsPrevious() {
        AtomicIntegerArray a = of(5);
        assertEquals("getAndDecrement previous", 5, a.getAndDecrement(0));
    }

    public void testDecrementAndGetReturnsUpdated() {
        AtomicIntegerArray a = of(5);
        assertEquals("decrementAndGet updated", 4, a.decrementAndGet(0));
    }

    public void testGetAndAddReturnsPrevious() {
        AtomicIntegerArray a = of(5);
        assertEquals("getAndAdd previous", 5, a.getAndAdd(0, 3));
        assertEquals("getAndAdd updated", 8, a.get(0));
    }

    public void testAddAndGetReturnsUpdated() {
        AtomicIntegerArray a = of(5);
        assertEquals("addAndGet updated", 8, a.addAndGet(0, 3));
        assertEquals("addAndGet stored", 8, a.get(0));
    }

    public void testGetAndAddNegativeDelta() {
        AtomicIntegerArray a = of(5);
        assertEquals("negative getAndAdd previous", 5, a.getAndAdd(0, -2));
        assertEquals("negative getAndAdd updated", 3, a.get(0));
    }

    public void testAddAndGetNegativeDelta() {
        AtomicIntegerArray a = of(5);
        assertEquals("negative addAndGet updated", 3, a.addAndGet(0, -2));
    }

    public void testGetAndIncrementWrapsFromMax() {
        AtomicIntegerArray a = of(Integer.MAX_VALUE);
        assertEquals("getAndIncrement max previous", Integer.MAX_VALUE, a.getAndIncrement(0));
        assertEquals("getAndIncrement max wrapped", Integer.MIN_VALUE, a.get(0));
    }

    public void testIncrementAndGetWrapsFromMax() {
        AtomicIntegerArray a = of(Integer.MAX_VALUE);
        assertEquals("incrementAndGet max wrapped", Integer.MIN_VALUE, a.incrementAndGet(0));
    }

    public void testGetAndDecrementWrapsFromMin() {
        AtomicIntegerArray a = of(Integer.MIN_VALUE);
        assertEquals("getAndDecrement min previous", Integer.MIN_VALUE, a.getAndDecrement(0));
        assertEquals("getAndDecrement min wrapped", Integer.MAX_VALUE, a.get(0));
    }

    public void testDecrementAndGetWrapsFromMin() {
        AtomicIntegerArray a = of(Integer.MIN_VALUE);
        assertEquals("decrementAndGet min wrapped", Integer.MAX_VALUE, a.decrementAndGet(0));
    }

    public void testGetAndAddOverflow() {
        AtomicIntegerArray a = of(Integer.MAX_VALUE);
        assertEquals("getAndAdd overflow previous", Integer.MAX_VALUE, a.getAndAdd(0, 1));
        assertEquals("getAndAdd overflow wrapped", Integer.MIN_VALUE, a.get(0));
    }

    public void testAddAndGetOverflow() {
        AtomicIntegerArray a = of(Integer.MAX_VALUE);
        assertEquals("addAndGet overflow wrapped", Integer.MIN_VALUE, a.addAndGet(0, 1));
    }

    public void testGetAndAddNegativeIndexThrows() {
        assertThrows("getAndAdd negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).getAndAdd(-1, 2);
            }
        });
    }

    public void testAddAndGetIndexAtLengthThrows() {
        assertThrows("addAndGet at length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).addAndGet(1, 2);
            }
        });
    }

    public void testIncrementAndGetNegativeIndexThrows() {
        assertThrows("incrementAndGet negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).incrementAndGet(-1);
            }
        });
    }

    public void testDecrementAndGetIndexAtLengthThrows() {
        assertThrows("decrementAndGet at length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).decrementAndGet(1);
            }
        });
    }

    public void testToStringEmpty() {
        assertEquals("toString empty", "[]", new AtomicIntegerArray(0).toString());
    }

    public void testToStringSingle() {
        assertEquals("toString single", "[5]", of(5).toString());
    }

    public void testToStringMultiple() {
        assertEquals("toString multiple", "[1, 2, 3]", of(1, 2, 3).toString());
    }

    public void testToStringReflectsUpdates() {
        AtomicIntegerArray a = of(1, 2);
        a.set(1, 9);
        assertEquals("toString updated", "[1, 9]", a.toString());
    }

    public void testToStringNegativeValues() {
        assertEquals("toString negative", "[-1, 0]", of(-1, 0).toString());
    }

    public void testGetAndUpdateReturnsPrevious() {
        AtomicIntegerArray a = of(5);
        IntUnaryOperator inc = x -> x + 1;
        assertEquals("getAndUpdate previous", 5, a.getAndUpdate(0, inc));
    }

    public void testUpdateAndGetReturnsUpdated() {
        AtomicIntegerArray a = of(5);
        IntUnaryOperator inc = x -> x + 1;
        assertEquals("updateAndGet updated", 6, a.updateAndGet(0, inc));
    }

    public void testGetAndUpdateAppliesOperator() {
        AtomicIntegerArray a = of(5);
        a.getAndUpdate(0, x -> x * 2);
        assertEquals("getAndUpdate applied", 10, a.get(0));
    }

    public void testUpdateAndGetAppliesOperator() {
        AtomicIntegerArray a = of(5);
        a.updateAndGet(0, x -> x * 2);
        assertEquals("updateAndGet applied", 10, a.get(0));
    }

    public void testGetAndUpdateIdentity() {
        AtomicIntegerArray a = of(7);
        assertEquals("getAndUpdate identity return", 7, a.getAndUpdate(0, x -> x));
        assertEquals("getAndUpdate identity value", 7, a.get(0));
    }

    public void testGetAndUpdateNullOperatorThrows() {
        assertThrows("getAndUpdate null", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                of(1).getAndUpdate(0, null);
            }
        });
    }

    public void testUpdateAndGetNullOperatorThrows() {
        assertThrows("updateAndGet null", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                of(1).updateAndGet(0, null);
            }
        });
    }

    public void testGetAndUpdateNegativeIndexThrows() {
        assertThrows("getAndUpdate negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).getAndUpdate(-1, x -> x);
            }
        });
    }

    public void testUpdateAndGetIndexAtLengthThrows() {
        assertThrows("updateAndGet at length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).updateAndGet(1, x -> x);
            }
        });
    }

    public void testGetAndAccumulateReturnsPrevious() {
        AtomicIntegerArray a = of(5);
        IntBinaryOperator sum = (x, y) -> x + y;
        assertEquals("getAndAccumulate previous", 5, a.getAndAccumulate(0, 10, sum));
    }

    public void testAccumulateAndGetReturnsUpdated() {
        AtomicIntegerArray a = of(5);
        IntBinaryOperator sum = (x, y) -> x + y;
        assertEquals("accumulateAndGet updated", 15, a.accumulateAndGet(0, 10, sum));
    }

    public void testGetAndAccumulateAppliesOperator() {
        AtomicIntegerArray a = of(5);
        a.getAndAccumulate(0, 10, (x, y) -> x + y);
        assertEquals("getAndAccumulate applied", 15, a.get(0));
    }

    public void testAccumulateAndGetAppliesOperator() {
        AtomicIntegerArray a = of(5);
        a.accumulateAndGet(0, 10, (x, y) -> x + y);
        assertEquals("accumulateAndGet applied", 15, a.get(0));
    }

    public void testGetAndAccumulateUsesArgument() {
        AtomicIntegerArray a = of(2);
        assertEquals("getAndAccumulate argument result", 2, a.getAndAccumulate(0, 3, (x, y) -> x * y));
        assertEquals("getAndAccumulate argument stored", 6, a.get(0));
    }

    public void testAccumulateAndGetUsesArgument() {
        AtomicIntegerArray a = of(2);
        assertEquals("accumulateAndGet argument result", 6, a.accumulateAndGet(0, 3, (x, y) -> x * y));
    }

    public void testGetAndAccumulateNullOperatorThrows() {
        assertThrows("getAndAccumulate null", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                of(1).getAndAccumulate(0, 1, null);
            }
        });
    }

    public void testAccumulateAndGetNullOperatorThrows() {
        assertThrows("accumulateAndGet null", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                of(1).accumulateAndGet(0, 1, null);
            }
        });
    }

    public void testGetAndAccumulateNegativeIndexThrows() {
        assertThrows("getAndAccumulate negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).getAndAccumulate(-1, 1, (x, y) -> x + y);
            }
        });
    }

    public void testAccumulateAndGetIndexAtLengthThrows() {
        assertThrows("accumulateAndGet at length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                of(1).accumulateAndGet(1, 1, (x, y) -> x + y);
            }
        });
    }

    public void testSerializationRoundTrip() throws Exception {
        AtomicIntegerArray a = of(1, 2, 3);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(a);
        }
        AtomicIntegerArray copy;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = (AtomicIntegerArray) in.readObject();
        }
        assertEquals("serialized length", a.length(), copy.length());
        assertEquals("serialized value", a.get(1), copy.get(1));
        copy.set(1, 99);
        assertEquals("serialized copy independent", 2, a.get(1));
    }
}
