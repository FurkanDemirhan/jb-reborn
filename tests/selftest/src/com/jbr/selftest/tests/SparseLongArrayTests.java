package com.jbr.selftest.tests;

import android.util.SparseLongArray;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class SparseLongArrayTests {

    public void testGetDefault() {
        SparseLongArray a = new SparseLongArray();
        assertEquals("default 0", 0L, a.get(1));
        assertEquals("custom default", 9L, a.get(1, 9L));
    }

    public void testPutGet() {
        SparseLongArray a = new SparseLongArray();
        a.put(10, 100L);
        assertEquals("get", 100L, a.get(10));
        assertEquals("size", 1, a.size());
    }

    public void testPutReplaces() {
        SparseLongArray a = new SparseLongArray();
        a.put(1, 1L);
        a.put(1, 2L);
        assertEquals("size", 1, a.size());
        assertEquals("value", 2L, a.get(1));
    }

    public void testKeysSorted() {
        SparseLongArray a = new SparseLongArray();
        a.put(5, 50L);
        a.put(1, 10L);
        a.put(3, 30L);
        assertEquals("keyAt(0)", 1, a.keyAt(0));
        assertEquals("keyAt(1)", 3, a.keyAt(1));
        assertEquals("keyAt(2)", 5, a.keyAt(2));
        assertEquals("valueAt(0)", 10L, a.valueAt(0));
    }

    public void testIndexOfKey() {
        SparseLongArray a = new SparseLongArray();
        a.put(7, 70L);
        assertEquals("present", 0, a.indexOfKey(7));
        assertTrue("absent negative", a.indexOfKey(8) < 0);
    }

    public void testIndexOfValue() {
        SparseLongArray a = new SparseLongArray();
        a.put(7, 70L);
        assertEquals("present value", 0, a.indexOfValue(70L));
        assertEquals("missing value", -1, a.indexOfValue(71L));
    }

    public void testDelete() {
        SparseLongArray a = new SparseLongArray();
        a.put(1, 10L);
        a.delete(1);
        assertEquals("size", 0, a.size());
        assertEquals("default after delete", 0L, a.get(1));
    }

    public void testRemoveAt() {
        SparseLongArray a = new SparseLongArray();
        a.put(1, 10L);
        a.put(2, 20L);
        a.removeAt(0);
        assertEquals("size", 1, a.size());
        assertEquals("remaining key", 2, a.keyAt(0));
        assertEquals("remaining value", 20L, a.valueAt(0));
    }

    public void testClear() {
        SparseLongArray a = new SparseLongArray();
        a.put(1, 10L);
        a.clear();
        assertEquals("size", 0, a.size());
        assertEquals("value gone", 0L, a.get(1));
    }

    public void testAppend() {
        SparseLongArray a = new SparseLongArray();
        a.append(1, 10L);
        a.append(5, 50L);
        assertEquals("size", 2, a.size());
        assertEquals("keyAt(1)", 5, a.keyAt(1));
        a.append(3, 30L);
        assertEquals("out of order append inserted", 3, a.keyAt(1));
    }

    public void testClone() {
        SparseLongArray a = new SparseLongArray();
        a.put(1, 10L);
        SparseLongArray b = a.clone();
        assertEquals("clone size", 1, b.size());
        b.put(2, 20L);
        assertEquals("original unchanged", 1, a.size());
    }

    public void testManyEntries() {
        SparseLongArray a = new SparseLongArray(2);
        for (int i = 0; i < 100; i++) {
            a.put(i, (long) i * 7L);
        }
        assertEquals("size", 100, a.size());
        assertEquals("get(50)", 350L, a.get(50));
        assertEquals("keyAt(0)", 0, a.keyAt(0));
    }
}
