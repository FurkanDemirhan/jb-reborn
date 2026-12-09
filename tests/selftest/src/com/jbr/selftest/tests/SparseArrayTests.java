package com.jbr.selftest.tests;

import android.util.SparseArray;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class SparseArrayTests {

    public void testNewArrayIsEmpty() {
        SparseArray<String> a = new SparseArray<String>();
        assertEquals("size", 0, a.size());
        assertNull("get missing", a.get(1));
        assertEquals("get with default", "d", a.get(1, "d"));
    }

    public void testPutGet() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(10, "ten");
        assertEquals("get", "ten", a.get(10));
        assertEquals("size", 1, a.size());
    }

    public void testPutReplaces() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.put(1, "b");
        assertEquals("size", 1, a.size());
        assertEquals("value", "b", a.get(1));
    }

    public void testKeysAreSorted() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(5, "e");
        a.put(1, "a");
        a.put(3, "c");
        assertEquals("keyAt(0)", 1, a.keyAt(0));
        assertEquals("keyAt(1)", 3, a.keyAt(1));
        assertEquals("keyAt(2)", 5, a.keyAt(2));
        assertEquals("valueAt(0)", "a", a.valueAt(0));
    }

    public void testNegativeKeys() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(-5, "neg");
        a.put(5, "pos");
        assertEquals("keyAt(0)", -5, a.keyAt(0));
        assertEquals("negative key value", "neg", a.get(-5));
    }

    public void testIndexOfKey() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(7, "x");
        assertEquals("present key index", 0, a.indexOfKey(7));
        assertTrue("absent key negative", a.indexOfKey(8) < 0);
    }

    public void testIndexOfValue() {
        SparseArray<String> a = new SparseArray<String>();
        String v = "x";
        a.put(7, v);
        assertEquals("same instance found", 0, a.indexOfValue(v));
        assertEquals("missing value", -1, a.indexOfValue("y"));
    }

    public void testSetValueAt() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.setValueAt(0, "z");
        assertEquals("valueAt", "z", a.valueAt(0));
        assertEquals("get", "z", a.get(1));
    }

    public void testDelete() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.delete(1);
        assertNull("get after delete", a.get(1));
        assertEquals("size after delete", 0, a.size());
        a.delete(1);
        assertEquals("size after double delete", 0, a.size());
    }

    public void testDeleteMissingKeyIsNoop() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.delete(99);
        assertEquals("size", 1, a.size());
        assertEquals("value kept", "a", a.get(1));
    }

    public void testRemoveIsAliasOfDelete() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.remove(1);
        assertNull("removed", a.get(1));
        assertEquals("size", 0, a.size());
    }

    public void testRemoveAt() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.put(2, "b");
        a.removeAt(0);
        assertEquals("size", 1, a.size());
        assertEquals("remaining key", 2, a.keyAt(0));
        assertEquals("remaining value", "b", a.valueAt(0));
    }

    public void testRemoveAtRange() {
        SparseArray<String> a = new SparseArray<String>();
        for (int i = 0; i < 6; i++) {
            a.put(i, "v" + i);
        }
        a.removeAtRange(1, 3);
        assertEquals("size", 3, a.size());
        assertEquals("keyAt(0)", 0, a.keyAt(0));
        assertEquals("keyAt(1)", 4, a.keyAt(1));
        assertEquals("keyAt(2)", 5, a.keyAt(2));
    }

    public void testRemoveAtRangePastEnd() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.put(2, "b");
        a.removeAtRange(0, 100);
        assertEquals("size", 0, a.size());
    }

    public void testRemoveAtRangeBeyondSizeIsNoop() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.removeAtRange(5, 2);
        assertEquals("size", 1, a.size());
        assertEquals("value kept", "a", a.get(1));
    }

    public void testClear() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.put(2, "b");
        a.clear();
        assertEquals("size", 0, a.size());
        assertNull("get after clear", a.get(1));
    }

    public void testAppendIncreasingKeys() {
        SparseArray<String> a = new SparseArray<String>();
        a.append(1, "a");
        a.append(5, "b");
        a.append(9, "c");
        assertEquals("size", 3, a.size());
        assertEquals("keyAt(1)", 5, a.keyAt(1));
        assertEquals("valueAt(2)", "c", a.valueAt(2));
    }

    public void testAppendSmallerKeyFallsBackToPut() {
        SparseArray<String> a = new SparseArray<String>();
        a.append(5, "e");
        a.append(1, "a");
        assertEquals("size", 2, a.size());
        assertEquals("sorted keyAt(0)", 1, a.keyAt(0));
        assertEquals("sorted keyAt(1)", 5, a.keyAt(1));
    }

    public void testCloneIsIndependent() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        SparseArray<String> b = a.clone();
        assertEquals("clone size", 1, b.size());
        assertEquals("clone value", "a", b.get(1));
        b.put(2, "b");
        assertEquals("original unchanged", 1, a.size());
    }

    public void testDeletedSlotIsReused() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "a");
        a.delete(1);
        a.put(1, "b");
        assertEquals("size", 1, a.size());
        assertEquals("value", "b", a.get(1));
    }

    public void testGrowthWithManyEntries() {
        SparseArray<Integer> a = new SparseArray<Integer>(2);
        for (int i = 0; i < 100; i++) {
            a.put(i, i);
        }
        assertEquals("size", 100, a.size());
        assertEquals("get(50)", 50, a.get(50).intValue());
        assertEquals("keyAt(0)", 0, a.keyAt(0));
        assertEquals("keyAt(99)", 99, a.keyAt(99));
    }
}
