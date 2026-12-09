package com.jbr.selftest.tests;

import android.util.LongSparseArray;
import android.util.SparseBooleanArray;
import android.util.SparseIntArray;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class SparseArrayFamilyTests {

    // ---------- SparseIntArray ----------

    public void testIntArrayGetDefault() {
        SparseIntArray a = new SparseIntArray();
        assertEquals("default 0", 0, a.get(1));
        assertEquals("custom default", 7, a.get(1, 7));
    }

    public void testIntArrayPutGet() {
        SparseIntArray a = new SparseIntArray();
        a.put(10, 100);
        assertEquals("get", 100, a.get(10));
        assertEquals("size", 1, a.size());
    }

    public void testIntArrayPutReplaces() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 1);
        a.put(1, 2);
        assertEquals("size", 1, a.size());
        assertEquals("value", 2, a.get(1));
    }

    public void testIntArrayKeysSorted() {
        SparseIntArray a = new SparseIntArray();
        a.put(5, 50);
        a.put(1, 10);
        a.put(3, 30);
        assertEquals("keyAt(0)", 1, a.keyAt(0));
        assertEquals("keyAt(1)", 3, a.keyAt(1));
        assertEquals("keyAt(2)", 5, a.keyAt(2));
        assertEquals("valueAt(0)", 10, a.valueAt(0));
    }

    public void testIntArrayIndexOfKey() {
        SparseIntArray a = new SparseIntArray();
        a.put(7, 70);
        assertEquals("present", 0, a.indexOfKey(7));
        assertTrue("absent negative", a.indexOfKey(8) < 0);
    }

    public void testIntArrayIndexOfValue() {
        SparseIntArray a = new SparseIntArray();
        a.put(7, 70);
        assertEquals("present value", 0, a.indexOfValue(70));
        assertEquals("missing value", -1, a.indexOfValue(71));
    }

    public void testIntArraySetValueAt() {
        SparseIntArray a = new SparseIntArray();
        a.put(5, 1);
        a.setValueAt(0, 9);
        assertEquals("valueAt", 9, a.valueAt(0));
        assertEquals("get", 9, a.get(5));
    }

    public void testIntArrayDelete() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.delete(1);
        assertEquals("size", 0, a.size());
        assertEquals("default after delete", 0, a.get(1));
        a.delete(1);
        assertEquals("double delete noop", 0, a.size());
    }

    public void testIntArrayRemoveAt() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.put(2, 20);
        a.removeAt(0);
        assertEquals("size", 1, a.size());
        assertEquals("remaining key", 2, a.keyAt(0));
        assertEquals("remaining value", 20, a.valueAt(0));
    }

    public void testIntArrayClear() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.clear();
        assertEquals("size", 0, a.size());
        assertEquals("value gone", 0, a.get(1));
    }

    public void testIntArrayAppend() {
        SparseIntArray a = new SparseIntArray();
        a.append(1, 10);
        a.append(5, 50);
        assertEquals("size", 2, a.size());
        assertEquals("keyAt(1)", 5, a.keyAt(1));
        a.append(3, 30);
        assertEquals("out of order append inserted", 3, a.keyAt(1));
    }

    public void testIntArrayClone() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        SparseIntArray b = a.clone();
        assertEquals("clone size", 1, b.size());
        b.put(2, 20);
        assertEquals("original unchanged", 1, a.size());
    }

    public void testIntArrayManyEntries() {
        SparseIntArray a = new SparseIntArray(2);
        for (int i = 0; i < 100; i++) {
            a.put(i, i * 3);
        }
        assertEquals("size", 100, a.size());
        assertEquals("get(50)", 150, a.get(50));
        assertEquals("keyAt(0)", 0, a.keyAt(0));
    }

    // ---------- SparseBooleanArray ----------

    public void testBooleanArrayGetDefault() {
        SparseBooleanArray a = new SparseBooleanArray();
        assertFalse("default false", a.get(1));
        assertTrue("custom default", a.get(1, true));
    }

    public void testBooleanArrayPutGet() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.put(2, false);
        assertTrue("get true", a.get(1));
        assertFalse("get false", a.get(2));
        assertEquals("size", 2, a.size());
    }

    public void testBooleanArrayKeysSorted() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(9, true);
        a.put(2, false);
        a.put(5, true);
        assertEquals("keyAt(0)", 2, a.keyAt(0));
        assertEquals("keyAt(1)", 5, a.keyAt(1));
        assertEquals("keyAt(2)", 9, a.keyAt(2));
        assertFalse("valueAt(0)", a.valueAt(0));
    }

    public void testBooleanArrayIndexOfKey() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(4, true);
        assertEquals("present", 0, a.indexOfKey(4));
        assertTrue("absent negative", a.indexOfKey(5) < 0);
    }

    public void testBooleanArrayIndexOfValue() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(4, false);
        a.put(6, true);
        assertEquals("true at index 1", 1, a.indexOfValue(true));
        assertEquals("false at index 0", 0, a.indexOfValue(false));
    }

    public void testBooleanArrayDelete() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.delete(1);
        assertEquals("size", 0, a.size());
        assertFalse("default after delete", a.get(1));
    }

    public void testBooleanArrayRemoveAt() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.put(2, false);
        a.removeAt(0);
        assertEquals("size", 1, a.size());
        assertEquals("remaining key", 2, a.keyAt(0));
    }

    public void testBooleanArraySetValueAt() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, false);
        a.setValueAt(0, true);
        assertTrue("valueAt", a.valueAt(0));
        assertTrue("get", a.get(1));
    }

    public void testBooleanArrayClear() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.clear();
        assertEquals("size", 0, a.size());
        assertFalse("value gone", a.get(1));
    }

    public void testBooleanArrayAppend() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.append(1, true);
        a.append(5, false);
        assertEquals("size", 2, a.size());
        assertEquals("keyAt(1)", 5, a.keyAt(1));
        a.append(3, true);
        assertEquals("out of order append inserted", 3, a.keyAt(1));
    }

    public void testBooleanArrayClone() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        SparseBooleanArray b = a.clone();
        assertEquals("clone size", 1, b.size());
        b.put(2, true);
        assertEquals("original unchanged", 1, a.size());
    }

    // ---------- LongSparseArray ----------

    public void testLongArrayGetDefault() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        assertNull("default null", a.get(1L));
        assertEquals("custom default", "d", a.get(1L, "d"));
    }

    public void testLongArrayPutGet() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(10L, "ten");
        assertEquals("get", "ten", a.get(10L));
        assertEquals("size", 1, a.size());
    }

    public void testLongArrayPutReplaces() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "a");
        a.put(1L, "b");
        assertEquals("size", 1, a.size());
        assertEquals("value", "b", a.get(1L));
    }

    public void testLongArrayKeysSorted() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(5L, "e");
        a.put(1L, "a");
        a.put(3L, "c");
        assertEquals("keyAt(0)", 1L, a.keyAt(0));
        assertEquals("keyAt(1)", 3L, a.keyAt(1));
        assertEquals("keyAt(2)", 5L, a.keyAt(2));
        assertEquals("valueAt(0)", "a", a.valueAt(0));
    }

    public void testLongArrayIndexOfKeyValue() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        String v = "x";
        a.put(7L, v);
        assertEquals("key index", 0, a.indexOfKey(7L));
        assertEquals("value index", 0, a.indexOfValue(v));
        assertEquals("missing value", -1, a.indexOfValue("y"));
    }

    public void testLongArraySetValueAt() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "a");
        a.setValueAt(0, "z");
        assertEquals("valueAt", "z", a.valueAt(0));
        assertEquals("get", "z", a.get(1L));
    }

    public void testLongArrayDelete() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "a");
        a.delete(1L);
        assertNull("get after delete", a.get(1L));
        assertEquals("size", 0, a.size());
        a.remove(1L);
        assertEquals("remove alias noop", 0, a.size());
    }

    public void testLongArrayRemoveAt() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "a");
        a.put(2L, "b");
        a.removeAt(0);
        assertEquals("size", 1, a.size());
        assertEquals("remaining key", 2L, a.keyAt(0));
    }

    public void testLongArrayClear() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "a");
        a.clear();
        assertEquals("size", 0, a.size());
        assertNull("value gone", a.get(1L));
    }

    public void testLongArrayAppend() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.append(1L, "a");
        a.append(5L, "e");
        assertEquals("size", 2, a.size());
        assertEquals("keyAt(1)", 5L, a.keyAt(1));
        a.append(3L, "c");
        assertEquals("out of order append inserted", 3L, a.keyAt(1));
    }

    public void testLongArrayClone() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "a");
        LongSparseArray<String> b = a.clone();
        assertEquals("clone size", 1, b.size());
        b.put(2L, "b");
        assertEquals("original unchanged", 1, a.size());
    }

    public void testLongArrayManyEntries() {
        LongSparseArray<Integer> a = new LongSparseArray<Integer>(2);
        for (int i = 0; i < 100; i++) {
            a.put((long) i * 1000L, i);
        }
        assertEquals("size", 100, a.size());
        assertEquals("get(50000)", 50, a.get(50000L).intValue());
        assertEquals("keyAt(0)", 0L, a.keyAt(0));
    }
}
