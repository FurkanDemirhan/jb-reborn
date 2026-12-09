package com.jbr.selftest.tests;

import android.util.LongSparseArray;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Behaviour tests for android.util.LongSparseArray against the Android 10 contract.
 * Each test is self-contained (fresh array), so order does not matter.
 */
public class UtilAndroidLongSparseArrayTests {

    private static LongSparseArray<String> filled(long... keys) {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long k : keys) {
            a.put(k, "v" + k);
        }
        return a;
    }

    public void testNewArrayIsEmpty() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        assertEquals("size of new array", 0, a.size());
        assertNull("get on empty", a.get(42));
        assertTrue("indexOfKey on empty is negative", a.indexOfKey(42) < 0);
        assertEquals("indexOfValue on empty", -1, a.indexOfValue("x"));
    }

    public void testGetMissingReturnsNull() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        assertNull("get zero on empty", a.get(0));
        assertNull("get negative on empty", a.get(-1));
        assertNull("get max on empty", a.get(Long.MAX_VALUE));
    }

    public void testGetMissingReturnsDefault() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        assertEquals("default for missing key", "fallback", a.get(42, "fallback"));
    }

    public void testGetExistingReturnsSameReference() {
        String v = new String("value");
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(7, v);
        assertSame("get returns stored reference", v, a.get(7));
    }

    public void testGetWithDefaultExistingIgnoresDefault() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1, "one");
        assertEquals("existing mapping wins over default", "one", a.get(1, "fallback"));
    }

    public void testPutAndGet() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(11, "eleven");
        assertEquals("size after one put", 1, a.size());
        assertEquals("get after put", "eleven", a.get(11));
    }

    public void testPutReplacesExistingValue() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1, "one");
        a.put(1, "uno");
        assertEquals("replaced value", "uno", a.get(1));
    }

    public void testPutSameKeyKeepsSize() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1, "one");
        a.put(1, "uno");
        a.put(1, "un");
        assertEquals("size after replacements", 1, a.size());
    }

    public void testKeysAreSortedAfterPut() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(30, "c");
        a.put(10, "a");
        a.put(20, "b");
        assertEquals("keyAt 0", 10L, a.keyAt(0));
        assertEquals("keyAt 1", 20L, a.keyAt(1));
        assertEquals("keyAt 2", 30L, a.keyAt(2));
    }

    public void testKeyAtMatchesIndexOfKey() {
        LongSparseArray<String> a = filled(7, 3, 9);
        for (int i = 0; i < a.size(); i++) {
            assertEquals("indexOfKey(keyAt(i))", i, a.indexOfKey(a.keyAt(i)));
        }
    }

    public void testValueAtMatchesGet() {
        LongSparseArray<String> a = filled(4, 8);
        for (int i = 0; i < a.size(); i++) {
            assertEquals("valueAt matches get", a.get(a.keyAt(i)), a.valueAt(i));
        }
    }

    public void testSetValueAtChangesValue() {
        LongSparseArray<String> a = filled(1, 2);
        a.setValueAt(0, "changed");
        assertEquals("valueAt sees change", "changed", a.valueAt(0));
        assertEquals("get sees change", "changed", a.get(1));
        assertEquals("other untouched", "v2", a.get(2));
    }

    public void testSetValueAtIndexAfterDelete() {
        LongSparseArray<String> a = filled(1, 2, 3);
        a.delete(1);
        a.setValueAt(0, "changed");
        assertEquals("setValueAt after gc", "changed", a.valueAt(0));
        assertEquals("key still 2", 2L, a.keyAt(0));
        assertEquals("get sees change", "changed", a.get(2));
    }

    public void testIndexOfKeyMissingIsNegative() {
        LongSparseArray<String> a = filled(10, 20);
        assertTrue("missing below is negative", a.indexOfKey(5) < 0);
        assertTrue("missing between is negative", a.indexOfKey(15) < 0);
        assertTrue("missing above is negative", a.indexOfKey(25) < 0);
    }

    public void testIndexOfValueReturnsIndex() {
        LongSparseArray<String> a = filled(1, 2, 3);
        String v = a.valueAt(1);
        assertEquals("indexOfValue finds same reference", 1, a.indexOfValue(v));
        assertEquals("key at that index", 2L, a.keyAt(1));
    }

    public void testIndexOfValueMissingReturnsMinusOne() {
        LongSparseArray<String> a = filled(1, 2);
        assertEquals("absent value", -1, a.indexOfValue("nope"));
    }

    public void testIndexOfValueUsesIdentity() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        String stored = new String("same");
        String equalButDifferent = new String("same");
        a.put(1, stored);
        assertEquals("same reference found", 0, a.indexOfValue(stored));
        assertEquals("equal but different reference not found", -1,
                a.indexOfValue(equalButDifferent));
    }

    public void testIndexOfValueReturnsFirstMatch() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        String shared = "shared";
        a.put(7, shared);
        a.put(2, shared);
        int idx = a.indexOfValue(shared);
        assertEquals("first matching slot", 0, idx);
        assertEquals("first matching key", 2L, a.keyAt(idx));
    }

    public void testDeleteRemovesMapping() {
        LongSparseArray<String> a = filled(1, 2);
        a.delete(1);
        assertNull("deleted mapping", a.get(1));
        assertNotNull("other mapping kept", a.get(2));
        assertEquals("size", 1, a.size());
    }

    public void testDeleteMissingIsNoOp() {
        LongSparseArray<String> a = filled(1);
        a.delete(99);
        assertEquals("size unchanged", 1, a.size());
        assertEquals("value kept", "v1", a.get(1));
    }

    public void testRemoveIsAliasForDelete() {
        LongSparseArray<String> a = filled(5);
        a.remove(5);
        assertNull("removed mapping", a.get(5));
        assertEquals("size", 0, a.size());
    }

    public void testDeleteThenSizeCompacts() {
        LongSparseArray<String> a = filled(1, 2, 3);
        a.delete(2);
        assertEquals("size hides deleted", 2, a.size());
        assertEquals("keyAt after size", 1L, a.keyAt(0));
        assertEquals("keyAt after size", 3L, a.keyAt(1));
    }

    public void testKeyAtAfterDeleteCompacts() {
        LongSparseArray<String> a = filled(1, 2, 3);
        a.delete(1);
        assertEquals("keyAt compacts", 2L, a.keyAt(0));
        assertEquals("keyAt compacts", 3L, a.keyAt(1));
    }

    public void testValueAtAfterDeleteCompacts() {
        LongSparseArray<String> a = filled(1, 2, 3);
        a.delete(1);
        assertEquals("valueAt compacts", "v2", a.valueAt(0));
        assertEquals("valueAt compacts", "v3", a.valueAt(1));
    }

    public void testDeleteThenReinsert() {
        LongSparseArray<String> a = filled(1);
        a.delete(1);
        a.put(1, "again");
        assertEquals("size", 1, a.size());
        assertEquals("reinserted", "again", a.get(1));
    }

    public void testDeleteThenPutNewKeyBetween() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1, "one");
        a.put(3, "three");
        a.delete(1);
        a.put(2, "two");
        assertEquals("size", 2, a.size());
        assertNull("deleted gone", a.get(1));
        assertEquals("new key", "two", a.get(2));
        assertEquals("order", 2L, a.keyAt(0));
        assertEquals("order", 3L, a.keyAt(1));
    }

    public void testRemoveAtRemovesMapping() {
        LongSparseArray<String> a = filled(10, 20, 30);
        a.removeAt(1);
        assertNull("removed value", a.get(20));
        assertEquals("size", 2, a.size());
    }

    public void testRemoveAtThenIndexesShift() {
        LongSparseArray<String> a = filled(10, 20, 30);
        a.removeAt(0);
        assertEquals("size", 2, a.size());
        assertEquals("shifted", 20L, a.keyAt(0));
        assertEquals("shifted", 30L, a.keyAt(1));
    }

    public void testRemoveAtSameIndexTwice() {
        LongSparseArray<String> a = filled(1, 2);
        a.removeAt(0);
        a.removeAt(0);
        assertEquals("second removeAt is no-op", 1, a.size());
        assertEquals("remaining key", 2L, a.keyAt(0));
    }

    public void testClearEmptiesArray() {
        LongSparseArray<String> a = filled(1, 2, 3);
        a.clear();
        assertEquals("size after clear", 0, a.size());
        assertNull("get after clear", a.get(1));
        assertTrue("indexOfKey after clear negative", a.indexOfKey(2) < 0);
    }

    public void testClearThenReuse() {
        LongSparseArray<String> a = filled(1, 2);
        a.clear();
        a.put(5, "five");
        a.append(6, "six");
        assertEquals("size", 2, a.size());
        assertEquals("first", 5L, a.keyAt(0));
        assertEquals("second", 6L, a.keyAt(1));
    }

    public void testCloneEmpty() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        LongSparseArray<String> c = a.clone();
        assertNotNull("clone not null", c);
        assertEquals("clone size", 0, c.size());
        c.put(1, "one");
        assertEquals("clone is usable", "one", c.get(1));
        assertEquals("original stays empty", 0, a.size());
    }

    public void testClonePreservesMappings() {
        LongSparseArray<String> a = filled(1, 2, 3);
        LongSparseArray<String> c = a.clone();
        assertEquals("clone size", 3, c.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals("clone key", a.keyAt(i), c.keyAt(i));
            assertEquals("clone value", a.valueAt(i), c.valueAt(i));
        }
    }

    public void testCloneIsIndependent() {
        LongSparseArray<String> a = filled(1);
        LongSparseArray<String> c = a.clone();
        c.put(2, "two");
        assertEquals("clone size", 2, c.size());
        assertEquals("original size", 1, a.size());
        assertNull("original unaffected", a.get(2));
        c.delete(1);
        assertNotNull("original keeps key", a.get(1));
    }

    public void testCloneAfterDelete() {
        LongSparseArray<String> a = filled(1, 2, 3);
        a.delete(2);
        LongSparseArray<String> c = a.clone();
        assertNull("clone has deleted key", c.get(2));
        assertEquals("clone size", 2, c.size());
        assertEquals("clone first", 1L, c.keyAt(0));
        assertEquals("clone second", 3L, c.keyAt(1));
    }

    public void testAppendToEmpty() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.append(5, "five");
        assertEquals("size", 1, a.size());
        assertEquals("key", 5L, a.keyAt(0));
        assertEquals("value", "five", a.get(5));
    }

    public void testAppendIncreasingKeys() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long i = 1; i <= 5; i++) {
            a.append(i, "v" + i);
        }
        assertEquals("size", 5, a.size());
        for (int i = 0; i < 5; i++) {
            assertEquals("key order", i + 1L, a.keyAt(i));
            assertEquals("value order", "v" + (i + 1), a.valueAt(i));
        }
    }

    public void testAppendSmallerKeyUsesPut() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.append(5, "five");
        a.append(1, "one");
        assertEquals("size", 2, a.size());
        assertEquals("keyAt 0", 1L, a.keyAt(0));
        assertEquals("keyAt 1", 5L, a.keyAt(1));
    }

    public void testAppendEqualKeyReplaces() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.append(5, "first");
        a.append(5, "second");
        assertEquals("size", 1, a.size());
        assertEquals("replaced", "second", a.get(5));
    }

    public void testAppendAfterDelete() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1, "one");
        a.put(2, "two");
        a.delete(2);
        a.append(3, "three");
        assertEquals("size after append", 2, a.size());
        assertEquals("keys compacted", 1L, a.keyAt(0));
        assertEquals("appended key", 3L, a.keyAt(1));
        assertEquals("appended value", "three", a.get(3));
    }

    public void testAppendEqualDeletedLastKey() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1, "one");
        a.put(2, "two");
        a.delete(2);
        a.append(2, "again");
        assertEquals("size", 2, a.size());
        assertEquals("value restored", "again", a.get(2));
    }

    public void testAppendNegativeKeys() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.append(-3, "a");
        a.append(-1, "b");
        a.append(-7, "c");
        assertEquals("size", 3, a.size());
        assertEquals("order", -7L, a.keyAt(0));
        assertEquals("order", -3L, a.keyAt(1));
        assertEquals("order", -1L, a.keyAt(2));
    }

    public void testAppendManyKeys() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long i = 0; i < 100; i++) {
            a.append(i, "v" + i);
        }
        assertEquals("size", 100, a.size());
        assertEquals("first", 0L, a.keyAt(0));
        assertEquals("last", 99L, a.keyAt(99));
        assertEquals("get middle", "v50", a.get(50));
    }

    public void testAppendAfterMassDeleteGrows() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long i = 0; i < 30; i++) {
            a.put(i, "v" + i);
        }
        for (long i = 0; i < 30; i += 2) {
            a.delete(i);
        }
        a.append(100, "hundred");
        assertEquals("size after gc append", 16, a.size());
        assertEquals("last key", 100L, a.keyAt(15));
    }

    public void testNegativeKeysSorted() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(-5, "m5");
        a.put(-1, "m1");
        a.put(-10, "m10");
        assertEquals("first", -10L, a.keyAt(0));
        assertEquals("second", -5L, a.keyAt(1));
        assertEquals("third", -1L, a.keyAt(2));
        assertEquals("get", "m5", a.get(-5));
    }

    public void testZeroKey() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(0, "zero");
        assertEquals("size", 1, a.size());
        assertEquals("index", 0, a.indexOfKey(0));
        assertEquals("value", "zero", a.get(0));
        a.put(0, "zilch");
        assertEquals("replaced", "zilch", a.get(0));
        assertEquals("size", 1, a.size());
    }

    public void testLongMinAndMaxKeys() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(Long.MAX_VALUE, "max");
        a.put(Long.MIN_VALUE, "min");
        a.put(0, "zero");
        assertEquals("min first", Long.MIN_VALUE, a.keyAt(0));
        assertEquals("zero second", 0L, a.keyAt(1));
        assertEquals("max last", Long.MAX_VALUE, a.keyAt(2));
        assertEquals("get max", "max", a.get(Long.MAX_VALUE));
        assertEquals("get min", "min", a.get(Long.MIN_VALUE));
    }

    public void testLargeSparseKeys() {
        long big = 1L << 40;
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(0, "zero");
        a.put(big, "big");
        a.put(-big, "neg");
        assertEquals("neg first", -big, a.keyAt(0));
        assertEquals("zero second", 0L, a.keyAt(1));
        assertEquals("big last", big, a.keyAt(2));
        assertEquals("get big", "big", a.get(big));
        assertEquals("get neg", "neg", a.get(-big));
    }

    public void testGrowthBeyondInitialCapacity() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long i = 0; i < 100; i++) {
            a.put(i, "v" + i);
        }
        assertEquals("size", 100, a.size());
        assertEquals("first", 0L, a.keyAt(0));
        assertEquals("last", 99L, a.keyAt(99));
        assertEquals("get middle", "v50", a.get(50));
    }

    public void testSmallInitialCapacityGrowth() {
        LongSparseArray<String> a = new LongSparseArray<String>(1);
        a.put(5, "five");
        a.put(1, "one");
        a.put(3, "three");
        assertEquals("size", 3, a.size());
        assertEquals("order", 1L, a.keyAt(0));
        assertEquals("order", 3L, a.keyAt(1));
        assertEquals("order", 5L, a.keyAt(2));
    }

    public void testPutDescendingOrderStaysSorted() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long i = 50; i >= 0; i--) {
            a.put(i * 2, "v" + i);
        }
        assertEquals("size", 51, a.size());
        for (int i = 0; i <= 50; i++) {
            assertEquals("sorted key", i * 2L, a.keyAt(i));
        }
    }

    public void testAlternatingPutDelete() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long i = 0; i < 50; i++) {
            a.put(i, "v" + i);
            if (i % 2 == 0) {
                a.delete(i);
            }
        }
        assertEquals("size", 25, a.size());
        for (long i = 0; i < 50; i++) {
            if (i % 2 == 0) {
                assertNull("even deleted", a.get(i));
            } else {
                assertEquals("odd kept", "v" + i, a.get(i));
            }
        }
        assertEquals("first odd", 1L, a.keyAt(0));
        assertEquals("last odd", 49L, a.keyAt(24));
    }

    public void testDeleteAllThenSizeZero() {
        LongSparseArray<String> a = filled(1, 2, 3, 4, 5);
        for (long k = 1; k <= 5; k++) {
            a.delete(k);
        }
        assertEquals("size", 0, a.size());
        assertTrue("no keys", a.indexOfKey(3) < 0);
    }

    public void testIterationAllEntries() {
        long[] keys = {40, 10, 30, 20};
        LongSparseArray<String> a = new LongSparseArray<String>();
        for (long k : keys) {
            a.put(k, "v" + k);
        }
        assertEquals("size", 4, a.size());
        for (int i = 0; i < a.size(); i++) {
            long k = a.keyAt(i);
            assertEquals("value matches key", "v" + k, a.valueAt(i));
            assertEquals("get matches keyAt", "v" + k, a.get(k));
            assertEquals("indexOfKey matches", i, a.indexOfKey(k));
        }
        assertEquals("sorted 0", 10L, a.keyAt(0));
        assertEquals("sorted 1", 20L, a.keyAt(1));
        assertEquals("sorted 2", 30L, a.keyAt(2));
        assertEquals("sorted 3", 40L, a.keyAt(3));
    }

    public void testPutNullValue() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(5, null);
        assertNull("get null value", a.get(5));
        assertNull("get with default returns mapped null", a.get(5, "fallback"));
        assertEquals("size counts mapping", 1, a.size());
        assertEquals("indexOfValue null", 0, a.indexOfValue(null));
    }

    public void testGetAfterDeleteReturnsDefault() {
        LongSparseArray<String> a = filled(1);
        a.delete(1);
        assertEquals("default after delete", "fallback", a.get(1, "fallback"));
        assertNull("plain get after delete", a.get(1));
    }

    public void testKeyAtOutOfRangeThrows() {
        final LongSparseArray<String> a = new LongSparseArray<String>();
        assertThrows("keyAt past capacity", ArrayIndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                a.keyAt(1000);
            }
        });
    }

    public void testValueAtOutOfRangeThrows() {
        final LongSparseArray<String> a = new LongSparseArray<String>();
        assertThrows("valueAt past capacity", ArrayIndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                a.valueAt(1000);
            }
        });
    }

    public void testSetValueAtOutOfRangeThrows() {
        final LongSparseArray<String> a = new LongSparseArray<String>();
        assertThrows("setValueAt past capacity", ArrayIndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                a.setValueAt(1000, "x");
            }
        });
    }

    public void testRemoveAtOutOfRangeThrows() {
        final LongSparseArray<String> a = new LongSparseArray<String>();
        assertThrows("removeAt past capacity", ArrayIndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                a.removeAt(1000);
            }
        });
    }
}
