package com.jbr.selftest.tests;

import android.util.SparseBooleanArray;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class UtilAndroidSparseBooleanArrayTests {

    public UtilAndroidSparseBooleanArrayTests() {
    }

    private static SparseBooleanArray trueArray(int... keys) {
        SparseBooleanArray array = new SparseBooleanArray();
        for (int key : keys) {
            array.put(key, true);
        }
        return array;
    }

    public void testEmptySizeIsZero() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertEquals("new SparseBooleanArray size", 0, array.size());
    }

    public void testConstructorWithCapacityStartsEmpty() {
        SparseBooleanArray array = new SparseBooleanArray(20);
        assertEquals("capacity constructor size", 0, array.size());
        assertEquals("capacity constructor missing key", false, array.get(1));
    }

    public void testConstructorZeroCapacityAllowsPut() {
        SparseBooleanArray array = new SparseBooleanArray(0);
        array.put(7, true);
        assertEquals("zero capacity size", 1, array.size());
        assertEquals("zero capacity get", true, array.get(7));
    }

    public void testGetMissingReturnsFalse() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertEquals("get missing default", false, array.get(42));
    }

    public void testGetMissingReturnsProvidedDefaultTrue() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertEquals("get missing true default", true, array.get(42, true));
    }

    public void testGetMissingReturnsProvidedDefaultFalse() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertEquals("get missing false default", false, array.get(42, false));
    }

    public void testPutTrueRoundTrips() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(3, true);
        assertEquals("put true", true, array.get(3));
        assertEquals("put true size", 1, array.size());
    }

    public void testPutFalseRoundTrips() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(3, false);
        assertEquals("put false", false, array.get(3));
        assertEquals("put false size", 1, array.size());
    }

    public void testPutReplacesExistingValue() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(3, true);
        array.put(3, false);
        assertEquals("replaced value", false, array.get(3));
        assertEquals("replaced value size", 1, array.size());
    }

    public void testPutSameKeyTwiceKeepsSizeOne() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(1, true);
        assertEquals("duplicate put size", 1, array.size());
    }

    public void testGetMappedFalseIgnoresDefaultTrue() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, false);
        assertEquals("mapped false beats default", false, array.get(1, true));
        assertTrue("mapped false indexOfKey", array.indexOfKey(1) >= 0);
    }

    public void testPutKeepsKeysSorted() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(30, true);
        array.put(10, true);
        array.put(20, true);
        assertEquals("sorted key 0", 10, array.keyAt(0));
        assertEquals("sorted key 1", 20, array.keyAt(1));
        assertEquals("sorted key 2", 30, array.keyAt(2));
    }

    public void testPutNegativeKey() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(-5, true);
        assertEquals("negative key value", true, array.get(-5));
        assertEquals("negative key index", 0, array.indexOfKey(-5));
    }

    public void testPutIntegerMinAndMax() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(Integer.MIN_VALUE, true);
        array.put(Integer.MAX_VALUE, false);
        assertEquals("min key value", true, array.get(Integer.MIN_VALUE));
        assertEquals("max key value", false, array.get(Integer.MAX_VALUE));
        assertEquals("min key first", Integer.MIN_VALUE, array.keyAt(0));
        assertEquals("max key last", Integer.MAX_VALUE, array.keyAt(1));
    }

    public void testPutManyKeysGrowsAndPreserves() {
        SparseBooleanArray array = new SparseBooleanArray(1);
        for (int i = 0; i < 100; i++) {
            array.put(i, true);
        }
        assertEquals("many puts size", 100, array.size());
        for (int i = 0; i < 100; i++) {
            assertEquals("many puts get " + i, true, array.get(i));
            assertEquals("many puts key " + i, i, array.keyAt(i));
        }
    }

    public void testPutOutOfOrderKeysSorted() {
        SparseBooleanArray array = new SparseBooleanArray();
        int[] keys = {5, 1, 9, 3, 7, 0, 8, 2, 6, 4};
        for (int key : keys) {
            array.put(key, true);
        }
        for (int i = 0; i < keys.length; i++) {
            assertEquals("out of order key " + i, i, array.keyAt(i));
        }
    }

    public void testDeleteExistingKey() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        array.delete(2);
        assertEquals("delete size", 2, array.size());
        assertEquals("delete missing value", false, array.get(2));
    }

    public void testDeleteMissingKeyKeepsSize() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        array.delete(99);
        assertEquals("delete missing size", 3, array.size());
    }

    public void testDeleteFirstMiddleLast() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        array.delete(1);
        array.delete(2);
        array.delete(3);
        assertEquals("delete all size", 0, array.size());
    }

    public void testDeleteThenGetReturnsDefault() {
        SparseBooleanArray array = trueArray(4);
        array.delete(4);
        assertEquals("deleted get default", true, array.get(4, true));
    }

    public void testDeleteThenReinsert() {
        SparseBooleanArray array = trueArray(4);
        array.delete(4);
        array.put(4, false);
        assertEquals("reinsert value", false, array.get(4, true));
        assertEquals("reinsert size", 1, array.size());
    }

    public void testKeyAtFollowsSortedOrder() {
        SparseBooleanArray array = trueArray(9, 1, 5);
        assertEquals("keyAt 0", 1, array.keyAt(0));
        assertEquals("keyAt 1", 5, array.keyAt(1));
        assertEquals("keyAt 2", 9, array.keyAt(2));
    }

    public void testValueAtMatchesPut() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(10, true);
        array.put(20, false);
        assertEquals("valueAt 0", true, array.valueAt(0));
        assertEquals("valueAt 1", false, array.valueAt(1));
    }

    public void testKeyAtAndValueAtAfterAppend() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(1, true);
        array.append(2, false);
        assertEquals("append keyAt 0", 1, array.keyAt(0));
        assertEquals("append keyAt 1", 2, array.keyAt(1));
        assertEquals("append valueAt 0", true, array.valueAt(0));
        assertEquals("append valueAt 1", false, array.valueAt(1));
    }

    public void testIndexOfKeyExisting() {
        SparseBooleanArray array = trueArray(3, 6, 9);
        int index = array.indexOfKey(6);
        assertTrue("indexOfKey existing nonnegative", index >= 0);
        assertEquals("indexOfKey existing key", 6, array.keyAt(index));
    }

    public void testIndexOfKeyMissingNegative() {
        SparseBooleanArray array = trueArray(3, 6, 9);
        assertTrue("indexOfKey missing negative", array.indexOfKey(5) < 0);
    }

    public void testIndexOfKeyEmpty() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertTrue("indexOfKey empty negative", array.indexOfKey(1) < 0);
    }

    public void testIndexOfKeyAfterDelete() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        array.delete(2);
        assertTrue("indexOfKey deleted negative", array.indexOfKey(2) < 0);
    }

    public void testIndexOfKeyMappedFalseIsNonNegative() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(8, false);
        assertTrue("indexOfKey false mapped", array.indexOfKey(8) >= 0);
    }

    public void testIndexOfValueTrue() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, false);
        array.put(2, true);
        int index = array.indexOfValue(true);
        assertTrue("indexOfValue true", index >= 0);
        assertEquals("indexOfValue true value", true, array.valueAt(index));
    }

    public void testIndexOfValueFalse() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(2, false);
        int index = array.indexOfValue(false);
        assertTrue("indexOfValue false", index >= 0);
        assertEquals("indexOfValue false value", false, array.valueAt(index));
    }

    public void testIndexOfValueNoMatch() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        assertTrue("indexOfValue no false", array.indexOfValue(false) < 0);
    }

    public void testIndexOfValueEmpty() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertTrue("indexOfValue empty", array.indexOfValue(true) < 0);
    }

    public void testIndexOfValueWithDuplicatesReturnsMatchingIndex() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(2, true);
        int index = array.indexOfValue(true);
        assertTrue("duplicate value index", index == 0 || index == 1);
        assertEquals("duplicate value at index", true, array.valueAt(index));
    }

    public void testIndexOfValueAfterSetValueAt() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, false);
        array.setValueAt(0, true);
        int index = array.indexOfValue(true);
        assertTrue("indexOfValue after set", index >= 0);
        assertEquals("indexOfValue after set value", true, array.valueAt(index));
    }

    public void testClearRemovesAll() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        array.clear();
        assertEquals("clear size", 0, array.size());
    }

    public void testClearThenGetDefault() {
        SparseBooleanArray array = trueArray(1);
        array.clear();
        assertEquals("clear get default", true, array.get(1, true));
    }

    public void testClearThenPutWorks() {
        SparseBooleanArray array = trueArray(1);
        array.clear();
        array.put(2, true);
        assertEquals("put after clear", true, array.get(2));
        assertEquals("put after clear size", 1, array.size());
    }

    public void testClearEmptyIsNoOp() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.clear();
        assertEquals("clear empty size", 0, array.size());
    }

    public void testAppendToEmpty() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(5, true);
        assertEquals("append empty size", 1, array.size());
        assertEquals("append empty key", 5, array.keyAt(0));
        assertEquals("append empty value", true, array.valueAt(0));
    }

    public void testAppendAscending() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(1, true);
        array.append(2, false);
        array.append(3, true);
        assertEquals("append ascending size", 3, array.size());
        assertEquals("append ascending key 0", 1, array.keyAt(0));
        assertEquals("append ascending key 1", 2, array.keyAt(1));
        assertEquals("append ascending key 2", 3, array.keyAt(2));
    }

    public void testAppendSmallerUsesPutAndSorts() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(10, true);
        array.append(5, true);
        assertEquals("append smaller key 0", 5, array.keyAt(0));
        assertEquals("append smaller key 1", 10, array.keyAt(1));
    }

    public void testAppendEqualKeyReplaces() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(5, true);
        array.append(5, false);
        assertEquals("append equal size", 1, array.size());
        assertEquals("append equal value", false, array.get(5, true));
    }

    public void testAppendMany() {
        SparseBooleanArray array = new SparseBooleanArray(1);
        for (int i = 0; i < 100; i++) {
            array.append(i, i % 2 == 0);
        }
        assertEquals("append many size", 100, array.size());
        for (int i = 0; i < 100; i++) {
            assertEquals("append many key " + i, i, array.keyAt(i));
            assertEquals("append many value " + i, i % 2 == 0, array.valueAt(i));
        }
    }

    public void testCloneEmpty() {
        SparseBooleanArray array = new SparseBooleanArray();
        SparseBooleanArray clone = array.clone();
        assertEquals("clone empty size", 0, clone.size());
    }

    public void testCloneCopiesEntries() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(2, false);
        SparseBooleanArray clone = array.clone();
        assertEquals("clone size", 2, clone.size());
        assertEquals("clone key 0", 1, clone.keyAt(0));
        assertEquals("clone key 1", 2, clone.keyAt(1));
        assertEquals("clone value 0", true, clone.valueAt(0));
        assertEquals("clone value 1", false, clone.valueAt(1));
    }

    public void testCloneIndependentPut() {
        SparseBooleanArray array = trueArray(1);
        SparseBooleanArray clone = array.clone();
        clone.put(2, true);
        assertEquals("original after clone put", false, array.get(2));
        assertEquals("clone after clone put", true, clone.get(2));
    }

    public void testCloneIndependentDelete() {
        SparseBooleanArray array = trueArray(1, 2);
        SparseBooleanArray clone = array.clone();
        clone.delete(1);
        assertEquals("original after clone delete", true, array.get(1));
        assertEquals("clone after clone delete", false, clone.get(1));
    }

    public void testCloneLarge() {
        SparseBooleanArray array = new SparseBooleanArray();
        for (int i = 0; i < 50; i++) {
            array.put(i, i % 3 == 0);
        }
        SparseBooleanArray clone = array.clone();
        assertEquals("clone large size", array.size(), clone.size());
        for (int i = 0; i < 50; i++) {
            assertEquals("clone large value " + i, array.get(i), clone.get(i));
        }
    }

    public void testRemoveAtFirst() {
        SparseBooleanArray array = trueArray(10, 20, 30);
        array.removeAt(0);
        assertEquals("removeAt first size", 2, array.size());
        assertEquals("removeAt first key", 20, array.keyAt(0));
    }

    public void testRemoveAtMiddle() {
        SparseBooleanArray array = trueArray(10, 20, 30);
        array.removeAt(1);
        assertEquals("removeAt middle size", 2, array.size());
        assertEquals("removeAt middle key 0", 10, array.keyAt(0));
        assertEquals("removeAt middle key 1", 30, array.keyAt(1));
    }

    public void testRemoveAtLast() {
        SparseBooleanArray array = trueArray(10, 20, 30);
        array.removeAt(2);
        assertEquals("removeAt last size", 2, array.size());
        assertEquals("removeAt last missing", false, array.get(30));
    }

    public void testRemoveAtDecreasesSize() {
        SparseBooleanArray array = trueArray(1, 2, 3, 4);
        array.removeAt(1);
        assertEquals("removeAt size", 3, array.size());
    }

    public void testRemoveAtThenGetDefault() {
        SparseBooleanArray array = trueArray(1, 2, 3);
        array.removeAt(1);
        assertEquals("removeAt get default", true, array.get(2, true));
    }

    public void testSetValueAtChangesValue() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, false);
        array.setValueAt(0, true);
        assertEquals("setValueAt true", true, array.valueAt(0));
    }

    public void testSetValueAtToFalse() {
        SparseBooleanArray array = trueArray(1);
        array.setValueAt(0, false);
        assertEquals("setValueAt false", false, array.valueAt(0));
    }

    public void testSetValueAtKeepsSizeAndKey() {
        SparseBooleanArray array = trueArray(5);
        array.setValueAt(0, false);
        assertEquals("setValueAt size", 1, array.size());
        assertEquals("setValueAt key", 5, array.keyAt(0));
    }

    public void testAppendAfterClear() {
        SparseBooleanArray array = trueArray(1, 2);
        array.clear();
        array.append(9, true);
        assertEquals("append after clear size", 1, array.size());
        assertEquals("append after clear key", 9, array.keyAt(0));
    }

    public void testPutAfterDeleteKeepsSorted() {
        SparseBooleanArray array = trueArray(1, 3);
        array.delete(1);
        array.put(2, true);
        assertEquals("put after delete key 0", 2, array.keyAt(0));
        assertEquals("put after delete key 1", 3, array.keyAt(1));
    }

    public void testSizeAfterMixedOperations() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(2, false);
        array.append(3, true);
        array.delete(2);
        array.removeAt(0);
        assertEquals("mixed size", 1, array.size());
        assertEquals("mixed remaining key", 3, array.keyAt(0));
    }
}
