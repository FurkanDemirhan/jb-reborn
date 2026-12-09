package com.jbr.selftest.tests;

import android.util.ArrayMap;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

public class ArrayMapTests {

    public void testNewMapIsEmpty() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        assertEquals("size", 0, map.size());
        assertTrue("isEmpty", map.isEmpty());
        assertNull("get on empty", map.get("k"));
    }

    public void testPutGet() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        assertNull("first put returns null", map.put("a", "1"));
        assertEquals("get", "1", map.get("a"));
        assertEquals("size", 1, map.size());
        assertFalse("not empty", map.isEmpty());
    }

    public void testPutReplacesValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertEquals("put returns old value", "1", map.put("a", "2"));
        assertEquals("size unchanged", 1, map.size());
        assertEquals("new value", "2", map.get("a"));
    }

    public void testNullKey() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put(null, "v");
        assertEquals("null key value", "v", map.get(null));
        assertTrue("containsKey(null)", map.containsKey(null));
        assertEquals("remove(null)", "v", map.remove(null));
        assertNull("null key gone", map.get(null));
    }

    public void testContainsKeyAndValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertTrue("containsKey present", map.containsKey("a"));
        assertFalse("containsKey absent", map.containsKey("b"));
        assertTrue("containsValue present", map.containsValue("1"));
        assertFalse("containsValue absent", map.containsValue("2"));
    }

    public void testContainsValueUsesEquals() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "value");
        assertTrue("equal but not identical value found",
                map.containsValue(new String("value")));
    }

    public void testIndexOfKeyAndValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        assertTrue("indexOfKey present", map.indexOfKey("a") >= 0);
        assertTrue("indexOfKey absent negative", map.indexOfKey("z") < 0);
        assertEquals("indexOfValue", 1, map.indexOfValue("2"));
        assertEquals("indexOfValue missing", -1, map.indexOfValue("9"));
    }

    public void testKeyOrderFollowsHash() {
        ArrayMap<Integer, String> map = new ArrayMap<Integer, String>();
        map.put(5, "e");
        map.put(1, "a");
        map.put(3, "c");
        assertEquals("size", 3, map.size());
        assertEquals("keyAt(0)", 1, map.keyAt(0).intValue());
        assertEquals("keyAt(1)", 3, map.keyAt(1).intValue());
        assertEquals("keyAt(2)", 5, map.keyAt(2).intValue());
    }

    public void testValueAtAndSetValueAt() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertEquals("valueAt", "1", map.valueAt(0));
        assertEquals("setValueAt returns old", "1", map.setValueAt(0, "9"));
        assertEquals("setValueAt applied", "9", map.get("a"));
    }

    public void testRemove() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        assertEquals("remove returns value", "1", map.remove("a"));
        assertNull("remove missing", map.remove("a"));
        assertEquals("size", 1, map.size());
        assertNull("get removed", map.get("a"));
        assertEquals("other kept", "2", map.get("b"));
    }

    public void testRemoveAt() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        int idx = map.indexOfKey("a");
        assertEquals("removeAt returns value", "1", map.removeAt(idx));
        assertEquals("size", 1, map.size());
        assertFalse("key gone", map.containsKey("a"));
        assertTrue("other key kept", map.containsKey("b"));
    }

    public void testIndexesShiftAfterRemove() {
        ArrayMap<Integer, String> map = new ArrayMap<Integer, String>();
        map.put(1, "a");
        map.put(2, "b");
        map.put(3, "c");
        map.removeAt(map.indexOfKey(1));
        assertEquals("size", 2, map.size());
        assertEquals("keyAt(0) is 2", 2, map.keyAt(0).intValue());
        assertEquals("keyAt(1) is 3", 3, map.keyAt(1).intValue());
    }

    public void testClear() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.clear();
        assertEquals("size", 0, map.size());
        assertTrue("isEmpty", map.isEmpty());
        assertNull("get after clear", map.get("a"));
    }

    public void testEraseKeepsMapUsable() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.erase();
        assertEquals("size", 0, map.size());
        map.put("b", "2");
        assertEquals("usable after erase", "2", map.get("b"));
    }

    public void testEnsureCapacityKeepsEntries() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.ensureCapacity(20);
        assertEquals("size", 1, map.size());
        assertEquals("value", "1", map.get("a"));
        map.ensureCapacity(1);
        assertEquals("smaller capacity keeps entries", 1, map.size());
    }

    public void testPutAllArrayMap() {
        ArrayMap<String, String> src = new ArrayMap<String, String>();
        src.put("a", "1");
        src.put("b", "2");
        ArrayMap<String, String> dst = new ArrayMap<String, String>();
        dst.putAll(src);
        assertEquals("size", 2, dst.size());
        assertEquals("a", "1", dst.get("a"));
        assertEquals("b", "2", dst.get("b"));
    }

    public void testPutAllMap() {
        Map<String, String> src = new HashMap<String, String>();
        src.put("x", "7");
        ArrayMap<String, String> dst = new ArrayMap<String, String>();
        dst.putAll(src);
        assertEquals("size", 1, dst.size());
        assertEquals("x", "7", dst.get("x"));
    }

    public void testCopyConstructor() {
        ArrayMap<String, String> src = new ArrayMap<String, String>();
        src.put("a", "1");
        ArrayMap<String, String> copy = new ArrayMap<String, String>(src);
        assertEquals("size", 1, copy.size());
        assertEquals("value", "1", copy.get("a"));
        copy.put("b", "2");
        assertEquals("source unchanged", 1, src.size());
    }

    public void testEqualsWithHashMap() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        Map<String, String> hm = new HashMap<String, String>();
        hm.put("a", "1");
        assertTrue("ArrayMap equals HashMap", map.equals(hm));
        assertTrue("HashMap equals ArrayMap", hm.equals(map));
        hm.put("b", "2");
        assertFalse("different size", map.equals(hm));
    }

    public void testEqualsSelf() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertTrue("equals self", map.equals(map));
    }

    public void testEqualsNonMap() {
        assertFalse("not equal String", new ArrayMap<String, String>().equals("x"));
        assertFalse("not equal null", new ArrayMap<String, String>().equals(null));
    }

    public void testHashCodeMatchesMapContract() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        Map<String, String> hm = new HashMap<String, String>();
        hm.put("a", "1");
        hm.put("b", "2");
        assertEquals("hashCode equals HashMap.hashCode", hm.hashCode(), map.hashCode());
    }

    public void testToStringEmpty() {
        assertEquals("empty toString", "{}", new ArrayMap<String, String>().toString());
    }

    public void testToStringSingleEntry() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertEquals("single entry toString", "{a=1}", map.toString());
    }

    public void testToStringMultipleEntries() {
        ArrayMap<Integer, String> map = new ArrayMap<Integer, String>();
        map.put(2, "b");
        map.put(1, "a");
        assertEquals("entries in index order", "{1=a, 2=b}", map.toString());
    }

    public void testKeySetIsBackedByMap() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        Set<String> keys = map.keySet();
        assertEquals("keySet size", 2, keys.size());
        assertTrue("keySet contains a", keys.contains("a"));
        assertTrue("keySet remove", keys.remove("a"));
        assertEquals("map size after keySet remove", 1, map.size());
        assertFalse("key really gone", map.containsKey("a"));
    }

    public void testValues() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        Collection<String> values = map.values();
        assertEquals("values size", 1, values.size());
        assertTrue("values contains", values.contains("1"));
    }

    public void testEntrySet() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        Set<Map.Entry<String, String>> entries = map.entrySet();
        assertEquals("entrySet size", 2, entries.size());
        int found = 0;
        for (Map.Entry<String, String> e : entries) {
            if ("a".equals(e.getKey()) && "1".equals(e.getValue())) {
                found++;
            }
        }
        assertEquals("entry a=1 seen once", 1, found);
    }

    public void testAppendInOrder() {
        ArrayMap<Integer, String> map = new ArrayMap<Integer, String>(4);
        map.append(1, "a");
        map.append(2, "b");
        map.append(3, "c");
        assertEquals("size", 3, map.size());
        assertEquals("keyAt(0)", 1, map.keyAt(0).intValue());
        assertEquals("keyAt(2)", 3, map.keyAt(2).intValue());
    }

    public void testAppendOutOfOrderFallsBackToPut() {
        ArrayMap<Integer, String> map = new ArrayMap<Integer, String>(4);
        map.append(5, "e");
        map.append(1, "a");
        assertEquals("size", 2, map.size());
        assertEquals("keyAt(0)", 1, map.keyAt(0).intValue());
        assertEquals("keyAt(1)", 5, map.keyAt(1).intValue());
    }

    public void testValidateAcceptsNormalMap() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        map.validate();
        assertEquals("size", 2, map.size());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testValidateRejectsDuplicateAppend() {
        ArrayMap map = new ArrayMap(4);
        map.append(1, "a");
        map.append(1, "b");
        try {
            map.validate();
            fail("validate() should throw IllegalArgumentException on duplicate key");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testEmptySingletonIsImmutable() {
        ArrayMap empty = ArrayMap.EMPTY;
        assertEquals("EMPTY size", 0, empty.size());
        try {
            empty.put("a", "b");
            fail("ArrayMap.EMPTY.put should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
            // expected
        }
        assertEquals("EMPTY still empty", 0, empty.size());
    }

    public void testContainsAllRemoveAllRetainAll() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        map.put("c", "3");
        assertTrue("containsAll", map.containsAll(Arrays.asList("a", "b")));
        assertFalse("not containsAll", map.containsAll(Arrays.asList("a", "z")));
        assertTrue("removeAll removes a", map.removeAll(Arrays.asList("a")));
        assertEquals("size after removeAll", 2, map.size());
        assertTrue("retainAll removes c", map.retainAll(Arrays.asList("b")));
        assertEquals("size after retainAll", 1, map.size());
        assertEquals("b kept", "2", map.get("b"));
    }

    public void testManyEntries() {
        ArrayMap<Integer, Integer> map = new ArrayMap<Integer, Integer>();
        for (int i = 0; i < 100; i++) {
            map.put(i, i * 2);
        }
        assertEquals("size after growth", 100, map.size());
        for (int i = 0; i < 100; i++) {
            assertEquals("get " + i, i * 2, map.get(i).intValue());
        }
        for (int i = 0; i < 100; i += 2) {
            map.remove(i);
        }
        assertEquals("size after removals", 50, map.size());
    }

    public void testPutRemovePut() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.remove("a");
        map.put("a", "2");
        assertEquals("size", 1, map.size());
        assertEquals("value after re-put", "2", map.get("a"));
    }
}
