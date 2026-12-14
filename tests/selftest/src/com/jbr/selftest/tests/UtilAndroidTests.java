package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

import android.util.ArrayMap;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.LongSparseArray;
import android.util.Pair;
import android.util.Size;
import android.util.SizeF;
import android.util.SparseArray;
import android.util.SparseBooleanArray;
import android.util.SparseIntArray;
import android.util.TypedValue;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Self-tests for the android.util compat layer and value classes.
 * Runs inside app_process as the shell user: no Context, no UI, no network.
 */
public class UtilAndroidTests {

    // ------------------------------------------------------------------
    // android.util.Size
    // ------------------------------------------------------------------

    public void testSizeConstructorAndGetters() {
        Size s = new Size(3, 7);
        int w = s.getWidth();
        int h = s.getHeight();
        assertEquals("Size.getWidth", 3, w);
        assertEquals("Size.getHeight", 7, h);
    }

    public void testSizeEqualsSameValues() {
        Size a = new Size(10, 20);
        Size b = new Size(10, 20);
        assertTrue("Size.equals same width/height", a.equals(b));
    }

    public void testSizeEqualsDifferentValues() {
        Size a = new Size(10, 20);
        Size b = new Size(10, 21);
        Size c = new Size(11, 20);
        assertFalse("Size.equals differs in height", a.equals(b));
        assertFalse("Size.equals differs in width", a.equals(c));
    }

    public void testSizeEqualsNull() {
        Size a = new Size(1, 2);
        assertFalse("Size.equals(null)", a.equals(null));
    }

    public void testSizeEqualsOtherType() {
        Size a = new Size(1, 2);
        assertFalse("Size.equals(String)", a.equals("1x2"));
        assertFalse("Size.equals(Integer)", a.equals(Integer.valueOf(1)));
    }

    public void testSizeEqualsSameInstance() {
        Size a = new Size(4, 5);
        assertTrue("Size.equals(self)", a.equals(a));
    }

    public void testSizeHashCodeContract() {
        Size a = new Size(123, 456);
        Size b = new Size(123, 456);
        int ha = a.hashCode();
        int hb = b.hashCode();
        assertEquals("Size.hashCode equal objects", ha, hb);
    }

    public void testSizeHashCodeZero() {
        Size zero = new Size(0, 0);
        int h = zero.hashCode();
        assertEquals("Size(0,0).hashCode", 0, h);
    }

    public void testSizeToString() {
        Size s = new Size(12, 34);
        assertEquals("Size.toString", "12x34", s.toString());
    }

    public void testSizeParseSizeWithX() {
        Size s = Size.parseSize("12x34");
        assertTrue("parseSize(\"12x34\")", s.equals(new Size(12, 34)));
    }

    public void testSizeParseSizeWithStar() {
        Size s = Size.parseSize("12*34");
        assertTrue("parseSize(\"12*34\")", s.equals(new Size(12, 34)));
    }

    public void testSizeParseSizeSigned() {
        Size s = Size.parseSize("-3x+6");
        assertTrue("parseSize(\"-3x+6\")", s.equals(new Size(-3, 6)));
    }

    public void testSizeParseSizeRoundTrip() {
        Size original = new Size(480, 800);
        Size parsed = Size.parseSize(original.toString());
        assertTrue("parseSize(toString()) round-trip", original.equals(parsed));
    }

    public void testSizeParseSizeNegative() {
        Size s = Size.parseSize("-3x-6");
        assertTrue("parseSize(\"-3x-6\")", s.equals(new Size(-3, -6)));
    }

    public void testSizeParseSizeNoSeparatorThrows() {
        try {
            Size.parseSize("4 by 3");
            fail("parseSize without separator must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeParseSizeEmptyPartThrows() {
        try {
            Size.parseSize("x5");
            fail("parseSize(\"x5\") must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
        try {
            Size.parseSize("5x");
            fail("parseSize(\"5x\") must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeParseSizeTooManySeparatorsThrows() {
        try {
            Size.parseSize("5x6x7");
            fail("parseSize(\"5x6x7\") must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeParseSizeOverflowThrows() {
        try {
            Size.parseSize("99999999999x1");
            fail("parseSize with overflowing width must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeParseSizeNullThrows() {
        try {
            Size.parseSize(null);
            fail("parseSize(null) must throw NullPointerException");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testSizeNegativeDimensionsAllowed() {
        Size s = new Size(-1, -2);
        int w = s.getWidth();
        int h = s.getHeight();
        assertEquals("Size negative width", -1, w);
        assertEquals("Size negative height", -2, h);
    }

    // ------------------------------------------------------------------
    // android.util.SizeF
    // ------------------------------------------------------------------

    public void testSizeFConstructorAndGetters() {
        SizeF s = new SizeF(1.5f, 2.5f);
        float w = s.getWidth();
        float h = s.getHeight();
        assertTrue("SizeF.getWidth", w == 1.5f);
        assertTrue("SizeF.getHeight", h == 2.5f);
    }

    public void testSizeFConstructorRejectsNaN() {
        try {
            new SizeF(Float.NaN, 1.0f);
            fail("SizeF(NaN, 1) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            new SizeF(1.0f, Float.NaN);
            fail("SizeF(1, NaN) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testSizeFConstructorRejectsPositiveInfinity() {
        try {
            new SizeF(Float.POSITIVE_INFINITY, 1.0f);
            fail("SizeF(+Inf, 1) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testSizeFConstructorRejectsNegativeInfinity() {
        try {
            new SizeF(1.0f, Float.NEGATIVE_INFINITY);
            fail("SizeF(1, -Inf) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testSizeFEqualsSameValues() {
        SizeF a = new SizeF(1.25f, 2.5f);
        SizeF b = new SizeF(1.25f, 2.5f);
        assertTrue("SizeF.equals same values", a.equals(b));
    }

    public void testSizeFEqualsDifferentValues() {
        SizeF a = new SizeF(1.25f, 2.5f);
        SizeF b = new SizeF(1.25f, 2.75f);
        SizeF c = new SizeF(1.5f, 2.5f);
        assertFalse("SizeF.equals differs in height", a.equals(b));
        assertFalse("SizeF.equals differs in width", a.equals(c));
    }

    public void testSizeFEqualsNull() {
        SizeF a = new SizeF(1.0f, 2.0f);
        assertFalse("SizeF.equals(null)", a.equals(null));
    }

    public void testSizeFEqualsOtherType() {
        SizeF a = new SizeF(1.0f, 2.0f);
        assertFalse("SizeF.equals(Size)", a.equals(new Size(1, 2)));
        assertFalse("SizeF.equals(String)", a.equals("1.0x2.0"));
    }

    public void testSizeFHashCodeContract() {
        SizeF a = new SizeF(3.5f, 4.5f);
        SizeF b = new SizeF(3.5f, 4.5f);
        int ha = a.hashCode();
        int hb = b.hashCode();
        assertEquals("SizeF.hashCode equal objects", ha, hb);
    }

    public void testSizeFToString() {
        SizeF s = new SizeF(1.5f, 2.5f);
        String str = s.toString();
        assertTrue("SizeF.toString contains separator", str.indexOf('x') >= 0);
        assertTrue("SizeF.toString contains width", str.indexOf("1.5") >= 0);
        assertTrue("SizeF.toString contains height", str.indexOf("2.5") >= 0);
    }

    public void testSizeFParseSizeFWithX() {
        SizeF s = SizeF.parseSizeF("3.2x6");
        assertTrue("parseSizeF(\"3.2x6\")", s.equals(new SizeF(3.2f, 6.0f)));
    }

    public void testSizeFParseSizeFWithStar() {
        SizeF s = SizeF.parseSizeF("3.2*+6");
        assertTrue("parseSizeF(\"3.2*+6\")", s.equals(new SizeF(3.2f, 6.0f)));
    }

    public void testSizeFParseSizeFSigned() {
        SizeF s = SizeF.parseSizeF("-3x-6");
        assertTrue("parseSizeF(\"-3x-6\")", s.equals(new SizeF(-3.0f, -6.0f)));
    }

    public void testSizeFParseSizeFRoundTrip() {
        SizeF original = new SizeF(480.5f, 800.25f);
        SizeF parsed = SizeF.parseSizeF(original.toString());
        assertTrue("parseSizeF(toString()) round-trip", original.equals(parsed));
    }

    public void testSizeFParseSizeFNoSeparatorThrows() {
        try {
            SizeF.parseSizeF("4 by 3");
            fail("parseSizeF without separator must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeFParseSizeFNaNThrows() {
        try {
            SizeF.parseSizeF("NaNx1");
            fail("parseSizeF(\"NaNx1\") must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeFParseSizeFInfinityThrows() {
        try {
            SizeF.parseSizeF("Infinityx1");
            fail("parseSizeF(\"Infinityx1\") must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeFParseSizeFEmptyPartThrows() {
        try {
            SizeF.parseSizeF("x1");
            fail("parseSizeF(\"x1\") must throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testSizeFParseSizeFNullThrows() {
        try {
            SizeF.parseSizeF(null);
            fail("parseSizeF(null) must throw NullPointerException");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    // ------------------------------------------------------------------
    // android.util.ArrayMap
    // ------------------------------------------------------------------

    public void testArrayMapEmpty() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        int size = map.size();
        assertEquals("new ArrayMap size", 0, size);
        assertTrue("new ArrayMap isEmpty", map.isEmpty());
    }

    public void testArrayMapPutAndGet() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        Integer v = map.get("a");
        assertEquals("ArrayMap.get after put", Integer.valueOf(1), v);
    }

    public void testArrayMapPutReplacesReturnsOld() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        Integer old = map.put("a", Integer.valueOf(2));
        assertEquals("ArrayMap.put returns old value", Integer.valueOf(1), old);
        int size = map.size();
        assertEquals("ArrayMap.put replace keeps size", 1, size);
        int v = map.get("a").intValue();
        assertEquals("ArrayMap.put replace stores new value", 2, v);
    }

    public void testArrayMapPutNullKey() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put(null, Integer.valueOf(7));
        assertTrue("ArrayMap contains null key", map.containsKey(null));
        int v = map.get(null).intValue();
        assertEquals("ArrayMap get null key", 7, v);
        Integer removed = map.remove(null);
        assertEquals("ArrayMap remove null key", Integer.valueOf(7), removed);
    }

    public void testArrayMapGetMissingReturnsNull() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        assertNull("ArrayMap.get missing", map.get("nope"));
    }

    public void testArrayMapSize() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        map.put("c", Integer.valueOf(3));
        int size = map.size();
        assertEquals("ArrayMap size after 3 puts", 3, size);
    }

    public void testArrayMapContainsKey() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        assertTrue("ArrayMap.containsKey present", map.containsKey("a"));
        assertFalse("ArrayMap.containsKey absent", map.containsKey("b"));
    }

    public void testArrayMapContainsValue() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        assertTrue("ArrayMap.containsValue present", map.containsValue(Integer.valueOf(1)));
        assertFalse("ArrayMap.containsValue absent", map.containsValue(Integer.valueOf(2)));
    }

    public void testArrayMapContainsValueNull() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", null);
        assertTrue("ArrayMap.containsValue(null)", map.containsValue(null));
    }

    public void testArrayMapIndexOfKey() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        int index = map.indexOfKey("a");
        assertEquals("ArrayMap.indexOfKey present", 0, index);
    }

    public void testArrayMapIndexOfKeyMissingNegative() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        int index = map.indexOfKey("zzz");
        assertTrue("ArrayMap.indexOfKey missing is negative", index < 0);
    }

    public void testArrayMapIndexOfValueEquals() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", new Integer(5));
        int index = map.indexOfValue(new Integer(5));
        assertEquals("ArrayMap.indexOfValue uses equals", 0, index);
    }

    public void testArrayMapIndexOfValueNull() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", null);
        int index = map.indexOfValue(null);
        assertEquals("ArrayMap.indexOfValue(null)", 0, index);
    }

    public void testArrayMapIndexOfValueMissing() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        int index = map.indexOfValue(Integer.valueOf(99));
        assertEquals("ArrayMap.indexOfValue missing", -1, index);
    }

    public void testArrayMapKeyAtValueAt() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("only", Integer.valueOf(42));
        String k = map.keyAt(0);
        int v = map.valueAt(0).intValue();
        assertEquals("ArrayMap.keyAt(0)", "only", k);
        assertEquals("ArrayMap.valueAt(0)", 42, v);
    }

    public void testArrayMapSetValueAtReturnsOld() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        Integer old = map.setValueAt(0, Integer.valueOf(2));
        assertEquals("ArrayMap.setValueAt returns old", Integer.valueOf(1), old);
        int v = map.valueAt(0).intValue();
        assertEquals("ArrayMap.setValueAt stores new", 2, v);
    }

    public void testArrayMapRemove() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        Integer removed = map.remove("a");
        assertEquals("ArrayMap.remove returns value", Integer.valueOf(1), removed);
        int size = map.size();
        assertEquals("ArrayMap size after remove", 0, size);
    }

    public void testArrayMapRemoveMissing() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        assertNull("ArrayMap.remove missing", map.remove("b"));
    }

    public void testArrayMapRemoveAt() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        Integer removed = map.removeAt(0);
        assertNotNull("ArrayMap.removeAt returns value", removed);
        int size = map.size();
        assertEquals("ArrayMap size after removeAt", 1, size);
        assertFalse("ArrayMap removed key gone", map.containsKey("a"));
    }

    public void testArrayMapClear() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        map.clear();
        int size = map.size();
        assertEquals("ArrayMap size after clear", 0, size);
        assertTrue("ArrayMap isEmpty after clear", map.isEmpty());
    }

    public void testArrayMapEnsureCapacityPreserves() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.ensureCapacity(64);
        int size = map.size();
        assertEquals("ArrayMap size after ensureCapacity", 1, size);
        int v = map.get("a").intValue();
        assertEquals("ArrayMap value after ensureCapacity", 1, v);
    }

    public void testArrayMapPutAllArrayMap() {
        ArrayMap<String, Integer> src = new ArrayMap<String, Integer>();
        src.put("a", Integer.valueOf(1));
        src.put("b", Integer.valueOf(2));
        ArrayMap<String, Integer> dst = new ArrayMap<String, Integer>();
        dst.putAll(src);
        int size = dst.size();
        assertEquals("ArrayMap.putAll(ArrayMap) size", 2, size);
        int v = dst.get("b").intValue();
        assertEquals("ArrayMap.putAll(ArrayMap) value", 2, v);
    }

    public void testArrayMapPutAllMap() {
        HashMap<String, Integer> src = new HashMap<String, Integer>();
        src.put("a", Integer.valueOf(1));
        src.put("b", Integer.valueOf(2));
        ArrayMap<String, Integer> dst = new ArrayMap<String, Integer>();
        dst.putAll(src);
        int size = dst.size();
        assertEquals("ArrayMap.putAll(Map) size", 2, size);
    }

    public void testArrayMapRemoveAll() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        map.put("c", Integer.valueOf(3));
        boolean changed = map.removeAll(Arrays.asList("a", "c"));
        assertTrue("ArrayMap.removeAll reported change", changed);
        int size = map.size();
        assertEquals("ArrayMap size after removeAll", 1, size);
        assertTrue("ArrayMap keeps b", map.containsKey("b"));
    }

    public void testArrayMapRetainAll() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        map.put("c", Integer.valueOf(3));
        boolean changed = map.retainAll(Arrays.asList("b"));
        assertTrue("ArrayMap.retainAll reported change", changed);
        int size = map.size();
        assertEquals("ArrayMap size after retainAll", 1, size);
        assertTrue("ArrayMap keeps b", map.containsKey("b"));
    }

    public void testArrayMapContainsAll() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        assertTrue("ArrayMap.containsAll subset", map.containsAll(Arrays.asList("a")));
        assertFalse("ArrayMap.containsAll superset", map.containsAll(Arrays.asList("a", "z")));
    }

    public void testArrayMapEqualsWithHashMap() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        HashMap<String, Integer> hm = new HashMap<String, Integer>();
        hm.put("a", Integer.valueOf(1));
        hm.put("b", Integer.valueOf(2));
        assertTrue("ArrayMap.equals(HashMap)", map.equals(hm));
        assertTrue("HashMap.equals(ArrayMap)", hm.equals(map));
    }

    public void testArrayMapEqualsSelf() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        assertTrue("ArrayMap.equals(self)", map.equals(map));
    }

    public void testArrayMapEqualsNonMap() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        assertFalse("ArrayMap.equals(String)", map.equals("not a map"));
    }

    public void testArrayMapHashCodeContractWithHashMap() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        HashMap<String, Integer> hm = new HashMap<String, Integer>();
        hm.put("a", Integer.valueOf(1));
        hm.put("b", Integer.valueOf(2));
        assertTrue("maps equal", map.equals(hm));
        int h1 = map.hashCode();
        int h2 = hm.hashCode();
        assertEquals("equal maps equal hashCode", h1, h2);
    }

    public void testArrayMapToStringEmpty() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        assertEquals("empty ArrayMap.toString", "{}", map.toString());
    }

    public void testArrayMapToStringSingle() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        assertEquals("single entry ArrayMap.toString", "{a=1}", map.toString());
    }

    public void testArrayMapToStringMultipleContains() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        String s = map.toString();
        assertTrue("toString starts with brace", s.startsWith("{"));
        assertTrue("toString ends with brace", s.endsWith("}"));
        assertTrue("toString contains a=1", s.indexOf("a=1") >= 0);
        assertTrue("toString contains b=2", s.indexOf("b=2") >= 0);
    }

    public void testArrayMapEntrySet() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.put("b", Integer.valueOf(2));
        Set<Map.Entry<String, Integer>> entries = map.entrySet();
        int count = entries.size();
        assertEquals("ArrayMap.entrySet size", 2, count);
        HashMap<String, Integer> copy = new HashMap<String, Integer>();
        for (Map.Entry<String, Integer> e : entries) {
            copy.put(e.getKey(), e.getValue());
        }
        int v = copy.get("b").intValue();
        assertEquals("ArrayMap.entrySet contents", 2, v);
    }

    public void testArrayMapKeySet() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        Set<String> keys = map.keySet();
        assertTrue("ArrayMap.keySet contains a", keys.contains("a"));
        int size = keys.size();
        assertEquals("ArrayMap.keySet size", 1, size);
    }

    public void testArrayMapValues() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        Collection<Integer> values = map.values();
        assertTrue("ArrayMap.values contains 1", values.contains(Integer.valueOf(1)));
        int size = values.size();
        assertEquals("ArrayMap.values size", 1, size);
    }

    public void testArrayMapConstructorFromArrayMap() {
        ArrayMap<String, Integer> src = new ArrayMap<String, Integer>();
        src.put("a", Integer.valueOf(1));
        ArrayMap<String, Integer> copy = new ArrayMap<String, Integer>(src);
        int size = copy.size();
        assertEquals("ArrayMap(ArrayMap) size", 1, size);
        int v = copy.get("a").intValue();
        assertEquals("ArrayMap(ArrayMap) value", 1, v);
        copy.put("b", Integer.valueOf(2));
        int srcSize = src.size();
        assertEquals("ArrayMap copy is independent", 1, srcSize);
    }

    public void testArrayMapConstructorCapacity() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>(16);
        int size = map.size();
        assertEquals("ArrayMap(capacity) size", 0, size);
        map.put("a", Integer.valueOf(1));
        int v = map.get("a").intValue();
        assertEquals("ArrayMap(capacity) put/get", 1, v);
    }

    public void testArrayMapIsEmptyAfterClear() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(1));
        map.clear();
        assertTrue("ArrayMap.isEmpty after clear", map.isEmpty());
    }

    public void testArrayMapRemoveReturnsValue() {
        ArrayMap<String, Integer> map = new ArrayMap<String, Integer>();
        map.put("a", Integer.valueOf(11));
        Integer removed = map.remove("a");
        assertEquals("ArrayMap.remove value", Integer.valueOf(11), removed);
        assertNull("ArrayMap.get after remove", map.get("a"));
    }

    // ------------------------------------------------------------------
    // android.util.SparseArray
    // ------------------------------------------------------------------

    public void testSparseArrayEmpty() {
        SparseArray<String> a = new SparseArray<String>();
        int size = a.size();
        assertEquals("new SparseArray size", 0, size);
        assertNull("empty SparseArray get", a.get(1));
    }

    public void testSparseArrayPutGet() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(3, "three");
        String v = a.get(3);
        assertEquals("SparseArray get after put", "three", v);
    }

    public void testSparseArrayGetWithDefault() {
        SparseArray<String> a = new SparseArray<String>();
        String v = a.get(9, "def");
        assertEquals("SparseArray get missing default", "def", v);
    }

    public void testSparseArrayPutReplaces() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.put(1, "uno");
        int size = a.size();
        assertEquals("SparseArray replace keeps size", 1, size);
        String v = a.get(1);
        assertEquals("SparseArray replace value", "uno", v);
    }

    public void testSparseArraySizeAndOrdering() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(5, "five");
        a.put(1, "one");
        a.put(3, "three");
        int size = a.size();
        assertEquals("SparseArray size", 3, size);
        int k0 = a.keyAt(0);
        int k1 = a.keyAt(1);
        int k2 = a.keyAt(2);
        assertEquals("SparseArray keyAt sorted 0", 1, k0);
        assertEquals("SparseArray keyAt sorted 1", 3, k1);
        assertEquals("SparseArray keyAt sorted 2", 5, k2);
    }

    public void testSparseArrayKeyAt() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(42, "x");
        int k = a.keyAt(0);
        assertEquals("SparseArray.keyAt", 42, k);
    }

    public void testSparseArrayValueAt() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(42, "x");
        String v = a.valueAt(0);
        assertEquals("SparseArray.valueAt", "x", v);
    }

    public void testSparseArraySetValueAt() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.setValueAt(0, "uno");
        String v = a.valueAt(0);
        assertEquals("SparseArray.setValueAt", "uno", v);
    }

    public void testSparseArrayDelete() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.delete(1);
        assertNull("SparseArray get after delete", a.get(1));
        int size = a.size();
        assertEquals("SparseArray size after delete", 0, size);
    }

    public void testSparseArrayDeleteMissing() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.delete(99);
        int size = a.size();
        assertEquals("SparseArray delete missing keeps size", 1, size);
    }

    public void testSparseArrayRemoveAlias() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.remove(1);
        assertNull("SparseArray get after remove", a.get(1));
    }

    public void testSparseArrayRemoveAt() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.put(2, "two");
        a.removeAt(0);
        int size = a.size();
        assertEquals("SparseArray size after removeAt", 1, size);
        int k = a.keyAt(0);
        assertEquals("SparseArray remaining key", 2, k);
    }

    public void testSparseArrayIndexOfKey() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(7, "seven");
        int i = a.indexOfKey(7);
        assertEquals("SparseArray.indexOfKey present", 0, i);
    }

    public void testSparseArrayIndexOfKeyMissingNegative() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(7, "seven");
        int i = a.indexOfKey(8);
        assertTrue("SparseArray.indexOfKey missing is negative", i < 0);
    }

    public void testSparseArrayIndexOfValueIdentity() {
        SparseArray<String> a = new SparseArray<String>();
        String shared = new String("v");
        a.put(1, shared);
        a.put(2, new String("v"));
        int i = a.indexOfValue(shared);
        assertEquals("SparseArray.indexOfValue same instance", 0, i);
        int j = a.indexOfValue(new String("v"));
        assertEquals("SparseArray.indexOfValue different instance", -1, j);
    }

    public void testSparseArrayIndexOfValueMissing() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        int i = a.indexOfValue("nope");
        assertEquals("SparseArray.indexOfValue missing", -1, i);
    }

    public void testSparseArrayClear() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.put(2, "two");
        a.clear();
        int size = a.size();
        assertEquals("SparseArray size after clear", 0, size);
        assertNull("SparseArray get after clear", a.get(1));
    }

    public void testSparseArrayAppendIncreasing() {
        SparseArray<String> a = new SparseArray<String>();
        a.append(1, "one");
        a.append(2, "two");
        a.append(3, "three");
        int size = a.size();
        assertEquals("SparseArray append size", 3, size);
        String v = a.get(3);
        assertEquals("SparseArray append value", "three", v);
    }

    public void testSparseArrayAppendSmallerKeyUsesPut() {
        SparseArray<String> a = new SparseArray<String>();
        a.append(5, "five");
        a.append(1, "one");
        int size = a.size();
        assertEquals("SparseArray append smaller size", 2, size);
        int k0 = a.keyAt(0);
        assertEquals("SparseArray append smaller sorted", 1, k0);
    }

    public void testSparseArrayCloneIndependent() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        SparseArray<String> b = a.clone();
        b.put(2, "two");
        int sizeA = a.size();
        int sizeB = b.size();
        assertEquals("SparseArray original size", 1, sizeA);
        assertEquals("SparseArray clone size", 2, sizeB);
    }

    public void testSparseArrayRemoveAtRange() {
        SparseArray<String> a = new SparseArray<String>();
        for (int i = 0; i < 10; i++) {
            a.put(i, "v" + i);
        }
        a.removeAtRange(2, 3);
        int size = a.size();
        assertEquals("SparseArray.removeAtRange size", 7, size);
        assertNull("removed key 2", a.get(2));
        assertNull("removed key 4", a.get(4));
        String v = a.get(5);
        assertEquals("kept key 5", "v5", v);
    }

    public void testSparseArrayRemoveAtRangeClamps() {
        SparseArray<String> a = new SparseArray<String>();
        for (int i = 0; i < 5; i++) {
            a.put(i, "v" + i);
        }
        a.removeAtRange(3, 100);
        int size = a.size();
        assertEquals("SparseArray.removeAtRange clamped size", 3, size);
    }

    public void testSparseArraySizeAfterDeleteTriggersGc() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.put(2, "two");
        a.put(3, "three");
        a.delete(2);
        int size = a.size();
        assertEquals("SparseArray size after delete+gc", 2, size);
        int k0 = a.keyAt(0);
        int k1 = a.keyAt(1);
        assertEquals("SparseArray gc key 0", 1, k0);
        assertEquals("SparseArray gc key 1", 3, k1);
    }

    public void testSparseArrayGetAfterDeleteReturnsDefault() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        a.delete(1);
        String v = a.get(1, "def");
        assertEquals("SparseArray get deleted default", "def", v);
    }

    // ------------------------------------------------------------------
    // android.util.SparseIntArray
    // ------------------------------------------------------------------

    public void testSparseIntArrayEmpty() {
        SparseIntArray a = new SparseIntArray();
        int size = a.size();
        assertEquals("new SparseIntArray size", 0, size);
        int v = a.get(1);
        assertEquals("empty SparseIntArray get", 0, v);
    }

    public void testSparseIntArrayPutGet() {
        SparseIntArray a = new SparseIntArray();
        a.put(3, 30);
        int v = a.get(3);
        assertEquals("SparseIntArray get after put", 30, v);
    }

    public void testSparseIntArrayGetDefault() {
        SparseIntArray a = new SparseIntArray();
        int v = a.get(9);
        assertEquals("SparseIntArray get missing default 0", 0, v);
    }

    public void testSparseIntArrayGetCustomDefault() {
        SparseIntArray a = new SparseIntArray();
        int v = a.get(9, -1);
        assertEquals("SparseIntArray get missing custom default", -1, v);
    }

    public void testSparseIntArrayPutReplaces() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.put(1, 11);
        int size = a.size();
        assertEquals("SparseIntArray replace keeps size", 1, size);
        int v = a.get(1);
        assertEquals("SparseIntArray replace value", 11, v);
    }

    public void testSparseIntArraySizeOrdering() {
        SparseIntArray a = new SparseIntArray();
        a.put(5, 50);
        a.put(1, 10);
        a.put(3, 30);
        int size = a.size();
        assertEquals("SparseIntArray size", 3, size);
        int k0 = a.keyAt(0);
        assertEquals("SparseIntArray keyAt sorted 0", 1, k0);
    }

    public void testSparseIntArrayKeyAtValueAt() {
        SparseIntArray a = new SparseIntArray();
        a.put(7, 70);
        int k = a.keyAt(0);
        int v = a.valueAt(0);
        assertEquals("SparseIntArray.keyAt", 7, k);
        assertEquals("SparseIntArray.valueAt", 70, v);
    }

    public void testSparseIntArraySetValueAt() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.setValueAt(0, 99);
        int v = a.valueAt(0);
        assertEquals("SparseIntArray.setValueAt", 99, v);
    }

    public void testSparseIntArrayDelete() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.delete(1);
        int v = a.get(1);
        assertEquals("SparseIntArray get after delete", 0, v);
        int size = a.size();
        assertEquals("SparseIntArray size after delete", 0, size);
    }

    public void testSparseIntArrayRemoveAt() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.put(2, 20);
        a.removeAt(0);
        int size = a.size();
        assertEquals("SparseIntArray size after removeAt", 1, size);
        int k = a.keyAt(0);
        assertEquals("SparseIntArray remaining key", 2, k);
    }

    public void testSparseIntArrayIndexOfKey() {
        SparseIntArray a = new SparseIntArray();
        a.put(4, 40);
        int i = a.indexOfKey(4);
        assertEquals("SparseIntArray.indexOfKey", 0, i);
    }

    public void testSparseIntArrayIndexOfKeyMissingNegative() {
        SparseIntArray a = new SparseIntArray();
        a.put(4, 40);
        int i = a.indexOfKey(5);
        assertTrue("SparseIntArray.indexOfKey missing negative", i < 0);
    }

    public void testSparseIntArrayIndexOfValue() {
        SparseIntArray a = new SparseIntArray();
        a.put(4, 40);
        int i = a.indexOfValue(40);
        assertEquals("SparseIntArray.indexOfValue", 0, i);
    }

    public void testSparseIntArrayIndexOfValueMissing() {
        SparseIntArray a = new SparseIntArray();
        a.put(4, 40);
        int i = a.indexOfValue(41);
        assertEquals("SparseIntArray.indexOfValue missing", -1, i);
    }

    public void testSparseIntArrayClear() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        a.put(2, 20);
        a.clear();
        int size = a.size();
        assertEquals("SparseIntArray size after clear", 0, size);
    }

    public void testSparseIntArrayAppend() {
        SparseIntArray a = new SparseIntArray();
        a.append(1, 10);
        a.append(2, 20);
        int size = a.size();
        assertEquals("SparseIntArray append size", 2, size);
        int v = a.get(2);
        assertEquals("SparseIntArray append value", 20, v);
    }

    public void testSparseIntArrayAppendSmallerUsesPut() {
        SparseIntArray a = new SparseIntArray();
        a.append(5, 50);
        a.append(1, 10);
        int size = a.size();
        assertEquals("SparseIntArray append smaller size", 2, size);
        int k0 = a.keyAt(0);
        assertEquals("SparseIntArray append smaller sorted", 1, k0);
    }

    public void testSparseIntArrayCloneIndependent() {
        SparseIntArray a = new SparseIntArray();
        a.put(1, 10);
        SparseIntArray b = a.clone();
        b.put(2, 20);
        int sizeA = a.size();
        int sizeB = b.size();
        assertEquals("SparseIntArray original size", 1, sizeA);
        assertEquals("SparseIntArray clone size", 2, sizeB);
    }

    // ------------------------------------------------------------------
    // android.util.SparseBooleanArray
    // ------------------------------------------------------------------

    public void testSparseBooleanArrayEmpty() {
        SparseBooleanArray a = new SparseBooleanArray();
        int size = a.size();
        assertEquals("new SparseBooleanArray size", 0, size);
        assertFalse("empty SparseBooleanArray get", a.get(1));
    }

    public void testSparseBooleanArrayPutGet() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(3, true);
        assertTrue("SparseBooleanArray get after put", a.get(3));
    }

    public void testSparseBooleanArrayGetDefault() {
        SparseBooleanArray a = new SparseBooleanArray();
        assertFalse("SparseBooleanArray get missing default false", a.get(9));
    }

    public void testSparseBooleanArrayGetCustomDefault() {
        SparseBooleanArray a = new SparseBooleanArray();
        assertTrue("SparseBooleanArray get missing custom default", a.get(9, true));
    }

    public void testSparseBooleanArrayPutReplaces() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.put(1, false);
        int size = a.size();
        assertEquals("SparseBooleanArray replace keeps size", 1, size);
        assertFalse("SparseBooleanArray replace value", a.get(1));
    }

    public void testSparseBooleanArraySizeOrdering() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(5, true);
        a.put(1, true);
        a.put(3, true);
        int size = a.size();
        assertEquals("SparseBooleanArray size", 3, size);
        int k0 = a.keyAt(0);
        assertEquals("SparseBooleanArray keyAt sorted 0", 1, k0);
    }

    public void testSparseBooleanArrayKeyAtValueAt() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(7, true);
        int k = a.keyAt(0);
        boolean v = a.valueAt(0);
        assertEquals("SparseBooleanArray.keyAt", 7, k);
        assertTrue("SparseBooleanArray.valueAt", v);
    }

    public void testSparseBooleanArraySetValueAt() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.setValueAt(0, false);
        assertFalse("SparseBooleanArray.setValueAt", a.valueAt(0));
    }

    public void testSparseBooleanArrayDelete() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.delete(1);
        int size = a.size();
        assertEquals("SparseBooleanArray size after delete", 0, size);
    }

    public void testSparseBooleanArrayRemoveAt() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.put(2, false);
        a.removeAt(0);
        int size = a.size();
        assertEquals("SparseBooleanArray size after removeAt", 1, size);
        int k = a.keyAt(0);
        assertEquals("SparseBooleanArray remaining key", 2, k);
    }

    public void testSparseBooleanArrayIndexOfKey() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(4, true);
        int i = a.indexOfKey(4);
        assertEquals("SparseBooleanArray.indexOfKey", 0, i);
        int j = a.indexOfKey(5);
        assertTrue("SparseBooleanArray.indexOfKey missing negative", j < 0);
    }

    public void testSparseBooleanArrayIndexOfValue() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(4, true);
        int i = a.indexOfValue(true);
        assertEquals("SparseBooleanArray.indexOfValue", 0, i);
        int j = a.indexOfValue(false);
        assertEquals("SparseBooleanArray.indexOfValue missing", -1, j);
    }

    public void testSparseBooleanArrayClear() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        a.put(2, true);
        a.clear();
        int size = a.size();
        assertEquals("SparseBooleanArray size after clear", 0, size);
    }

    public void testSparseBooleanArrayAppend() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.append(1, true);
        a.append(2, false);
        int size = a.size();
        assertEquals("SparseBooleanArray append size", 2, size);
        assertFalse("SparseBooleanArray append value", a.get(2));
    }

    public void testSparseBooleanArrayCloneIndependent() {
        SparseBooleanArray a = new SparseBooleanArray();
        a.put(1, true);
        SparseBooleanArray b = a.clone();
        b.put(2, true);
        int sizeA = a.size();
        int sizeB = b.size();
        assertEquals("SparseBooleanArray original size", 1, sizeA);
        assertEquals("SparseBooleanArray clone size", 2, sizeB);
    }

    // ------------------------------------------------------------------
    // android.util.LongSparseArray
    // ------------------------------------------------------------------

    public void testLongSparseArrayEmpty() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        int size = a.size();
        assertEquals("new LongSparseArray size", 0, size);
        assertNull("empty LongSparseArray get", a.get(1L));
    }

    public void testLongSparseArrayPutGet() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(3L, "three");
        String v = a.get(3L);
        assertEquals("LongSparseArray get after put", "three", v);
    }

    public void testLongSparseArrayGetDefault() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        String v = a.get(9L, "def");
        assertEquals("LongSparseArray get missing default", "def", v);
    }

    public void testLongSparseArrayPutReplaces() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "one");
        a.put(1L, "uno");
        int size = a.size();
        assertEquals("LongSparseArray replace keeps size", 1, size);
        String v = a.get(1L);
        assertEquals("LongSparseArray replace value", "uno", v);
    }

    public void testLongSparseArraySizeOrdering() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(5L, "five");
        a.put(1L, "one");
        a.put(3L, "three");
        int size = a.size();
        assertEquals("LongSparseArray size", 3, size);
        long k0 = a.keyAt(0);
        assertEquals("LongSparseArray keyAt sorted 0", 1L, k0);
    }

    public void testLongSparseArrayKeyAtValueAt() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(42L, "x");
        long k = a.keyAt(0);
        String v = a.valueAt(0);
        assertEquals("LongSparseArray.keyAt", 42L, k);
        assertEquals("LongSparseArray.valueAt", "x", v);
    }

    public void testLongSparseArraySetValueAt() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "one");
        a.setValueAt(0, "uno");
        String v = a.valueAt(0);
        assertEquals("LongSparseArray.setValueAt", "uno", v);
    }

    public void testLongSparseArrayDelete() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "one");
        a.delete(1L);
        assertNull("LongSparseArray get after delete", a.get(1L));
        int size = a.size();
        assertEquals("LongSparseArray size after delete", 0, size);
    }

    public void testLongSparseArrayRemoveAt() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "one");
        a.put(2L, "two");
        a.removeAt(0);
        int size = a.size();
        assertEquals("LongSparseArray size after removeAt", 1, size);
        long k = a.keyAt(0);
        assertEquals("LongSparseArray remaining key", 2L, k);
    }

    public void testLongSparseArrayIndexOfKey() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(7L, "seven");
        int i = a.indexOfKey(7L);
        assertEquals("LongSparseArray.indexOfKey", 0, i);
        int j = a.indexOfKey(8L);
        assertTrue("LongSparseArray.indexOfKey missing negative", j < 0);
    }

    public void testLongSparseArrayIndexOfValueIdentity() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        String shared = new String("v");
        a.put(1L, shared);
        a.put(2L, new String("v"));
        int i = a.indexOfValue(shared);
        assertEquals("LongSparseArray.indexOfValue same instance", 0, i);
        int j = a.indexOfValue(new String("v"));
        assertEquals("LongSparseArray.indexOfValue different instance", -1, j);
    }

    public void testLongSparseArrayClear() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "one");
        a.put(2L, "two");
        a.clear();
        int size = a.size();
        assertEquals("LongSparseArray size after clear", 0, size);
    }

    public void testLongSparseArrayAppend() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.append(1L, "one");
        a.append(2L, "two");
        int size = a.size();
        assertEquals("LongSparseArray append size", 2, size);
        String v = a.get(2L);
        assertEquals("LongSparseArray append value", "two", v);
    }

    public void testLongSparseArrayCloneIndependent() {
        LongSparseArray<String> a = new LongSparseArray<String>();
        a.put(1L, "one");
        LongSparseArray<String> b = a.clone();
        b.put(2L, "two");
        int sizeA = a.size();
        int sizeB = b.size();
        assertEquals("LongSparseArray original size", 1, sizeA);
        assertEquals("LongSparseArray clone size", 2, sizeB);
    }

    // ------------------------------------------------------------------
    // android.util.TypedValue
    // ------------------------------------------------------------------

    public void testTypedValueDefaults() {
        TypedValue v = new TypedValue();
        assertEquals("TypedValue default type", 0, v.type);
        assertEquals("TypedValue default data", 0, v.data);
        assertNull("TypedValue default string", v.string);
        assertEquals("TypedValue default sourceResourceId", 0, v.sourceResourceId);
    }

    public void testTypedValueGetFloat() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_FLOAT;
        v.data = Float.floatToIntBits(1.5f);
        float f = v.getFloat();
        assertTrue("TypedValue.getFloat", f == 1.5f);
    }

    public void testTypedValueGetComplexUnit() {
        TypedValue v = new TypedValue();
        v.data = TypedValue.COMPLEX_UNIT_SP;
        int unit = v.getComplexUnit();
        assertEquals("TypedValue.getComplexUnit sp", TypedValue.COMPLEX_UNIT_SP, unit);
        v.data = TypedValue.COMPLEX_UNIT_DIP | (1 << TypedValue.COMPLEX_RADIX_SHIFT);
        int unit2 = v.getComplexUnit();
        assertEquals("TypedValue.getComplexUnit dip+radix", TypedValue.COMPLEX_UNIT_DIP, unit2);
    }

    public void testTypedValueIsColorType() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_INT_COLOR_ARGB8;
        assertTrue("isColorType ARGB8", v.isColorType());
        v.type = TypedValue.TYPE_INT_COLOR_RGB4;
        assertTrue("isColorType RGB4", v.isColorType());
    }

    public void testTypedValueIsColorTypeNonColor() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_INT_DEC;
        assertFalse("isColorType INT_DEC", v.isColorType());
        v.type = TypedValue.TYPE_NULL;
        assertFalse("isColorType NULL", v.isColorType());
        v.type = TypedValue.TYPE_STRING;
        assertFalse("isColorType STRING", v.isColorType());
    }

    public void testTypedValueComplexToFloatZero() {
        float f = TypedValue.complexToFloat(0);
        assertTrue("complexToFloat(0)", f == 0.0f);
    }

    public void testTypedValueComplexToFloatOne() {
        // mantissa 1<<8 with 23p0 radix is 1.0
        float f = TypedValue.complexToFloat(1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        assertTrue("complexToFloat(1.0)", Math.abs(f - 1.0f) < 0.0001f);
    }

    private static DisplayMetrics metricsForDimensionTests() {
        DisplayMetrics m = new DisplayMetrics();
        m.density = 2.0f;
        m.scaledDensity = 3.0f;
        m.xdpi = 72.0f;
        m.ydpi = 72.0f;
        return m;
    }

    public void testTypedValueApplyDimensionPx() {
        float f = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PX, 5.0f,
                metricsForDimensionTests());
        assertTrue("applyDimension px", Math.abs(f - 5.0f) < 0.0001f);
    }

    public void testTypedValueApplyDimensionDip() {
        float f = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2.0f,
                metricsForDimensionTests());
        assertTrue("applyDimension dip", Math.abs(f - 4.0f) < 0.0001f);
    }

    public void testTypedValueApplyDimensionSp() {
        float f = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 2.0f,
                metricsForDimensionTests());
        assertTrue("applyDimension sp", Math.abs(f - 6.0f) < 0.0001f);
    }

    public void testTypedValueApplyDimensionPt() {
        float f = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PT, 1.0f,
                metricsForDimensionTests());
        assertTrue("applyDimension pt", Math.abs(f - 1.0f) < 0.0001f);
    }

    public void testTypedValueApplyDimensionIn() {
        float f = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_IN, 1.0f,
                metricsForDimensionTests());
        assertTrue("applyDimension in", Math.abs(f - 72.0f) < 0.0001f);
    }

    public void testTypedValueApplyDimensionMm() {
        float f = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 25.4f,
                metricsForDimensionTests());
        assertTrue("applyDimension mm", Math.abs(f - 72.0f) < 0.01f);
    }

    public void testTypedValueApplyDimensionUnknownUnit() {
        float f = TypedValue.applyDimension(99, 5.0f, metricsForDimensionTests());
        assertTrue("applyDimension unknown unit", f == 0.0f);
    }

    public void testTypedValueComplexToDimension() {
        // unit dip, value 1.0 -> density 2
        int data = TypedValue.COMPLEX_UNIT_DIP | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        float f = TypedValue.complexToDimension(data, metricsForDimensionTests());
        assertTrue("complexToDimension dip", Math.abs(f - 2.0f) < 0.0001f);
    }

    public void testTypedValueComplexToDimensionPixelOffsetTruncates() {
        // 0.5 dip with density 1 -> 0.5 -> truncated to 0
        DisplayMetrics m = new DisplayMetrics();
        m.density = 1.0f;
        int data = TypedValue.COMPLEX_UNIT_DIP | (TypedValue.COMPLEX_RADIX_0p23 << TypedValue.COMPLEX_RADIX_SHIFT) | (0x400000 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        int px = TypedValue.complexToDimensionPixelOffset(data, m);
        assertEquals("complexToDimensionPixelOffset truncates", 0, px);
    }

    public void testTypedValueComplexToDimensionPixelSizeRounds() {
        // 0.5 dip with density 1 -> rounds to 1
        DisplayMetrics m = new DisplayMetrics();
        m.density = 1.0f;
        int data = TypedValue.COMPLEX_UNIT_DIP | (TypedValue.COMPLEX_RADIX_0p23 << TypedValue.COMPLEX_RADIX_SHIFT) | (0x400000 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        int px = TypedValue.complexToDimensionPixelSize(data, m);
        assertEquals("complexToDimensionPixelSize rounds", 1, px);
    }

    public void testTypedValueComplexToDimensionPixelSizeZero() {
        int px = TypedValue.complexToDimensionPixelSize(0, metricsForDimensionTests());
        assertEquals("complexToDimensionPixelSize zero", 0, px);
    }

    public void testTypedValueComplexToFractionBase() {
        int data = TypedValue.COMPLEX_UNIT_FRACTION | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        float f = TypedValue.complexToFraction(data, 100.0f, 200.0f);
        assertTrue("complexToFraction base", Math.abs(f - 100.0f) < 0.0001f);
    }

    public void testTypedValueComplexToFractionParent() {
        int data = TypedValue.COMPLEX_UNIT_FRACTION_PARENT | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        float f = TypedValue.complexToFraction(data, 100.0f, 200.0f);
        assertTrue("complexToFraction parent", Math.abs(f - 200.0f) < 0.0001f);
    }

    public void testTypedValueComplexToFractionUnknownUnit() {
        int data = 2 | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        float f = TypedValue.complexToFraction(data, 100.0f, 200.0f);
        assertTrue("complexToFraction unknown unit", f == 0.0f);
    }

    public void testTypedValueGetDimension() {
        TypedValue v = new TypedValue();
        v.data = TypedValue.COMPLEX_UNIT_DIP | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        float f = v.getDimension(metricsForDimensionTests());
        assertTrue("TypedValue.getDimension", Math.abs(f - 2.0f) < 0.0001f);
    }

    public void testTypedValueGetFraction() {
        TypedValue v = new TypedValue();
        v.data = TypedValue.COMPLEX_UNIT_FRACTION | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        float f = v.getFraction(2.0f, 3.0f);
        assertTrue("TypedValue.getFraction", Math.abs(f - 2.0f) < 0.0001f);
    }

    public void testTypedValueCoerceToStringNull() {
        assertNull("coerceToString TYPE_NULL", TypedValue.coerceToString(TypedValue.TYPE_NULL, 0));
    }

    public void testTypedValueCoerceToStringReference() {
        String s = TypedValue.coerceToString(TypedValue.TYPE_REFERENCE, 123);
        assertEquals("coerceToString reference", "@123", s);
    }

    public void testTypedValueCoerceToStringAttribute() {
        String s = TypedValue.coerceToString(TypedValue.TYPE_ATTRIBUTE, 123);
        assertEquals("coerceToString attribute", "?123", s);
    }

    public void testTypedValueCoerceToStringFloat() {
        String s = TypedValue.coerceToString(TypedValue.TYPE_FLOAT,
                Float.floatToIntBits(1.5f));
        assertEquals("coerceToString float", "1.5", s);
    }

    public void testTypedValueCoerceToStringHex() {
        String s = TypedValue.coerceToString(TypedValue.TYPE_INT_HEX, 255);
        assertEquals("coerceToString hex", "0xff", s);
    }

    public void testTypedValueCoerceToStringBoolean() {
        String t = TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 1);
        String f = TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 0);
        assertEquals("coerceToString boolean true", "true", t);
        assertEquals("coerceToString boolean false", "false", f);
    }

    public void testTypedValueCoerceToStringDecimal() {
        String s = TypedValue.coerceToString(TypedValue.TYPE_INT_DEC, 42);
        assertEquals("coerceToString decimal", "42", s);
    }

    public void testTypedValueCoerceToStringColor() {
        String s = TypedValue.coerceToString(TypedValue.TYPE_INT_COLOR_RGB8, 0xff0000);
        assertEquals("coerceToString color", "#ff0000", s);
    }

    public void testTypedValueCoerceToStringDimension() {
        int data = TypedValue.COMPLEX_UNIT_DIP | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        String s = TypedValue.coerceToString(TypedValue.TYPE_DIMENSION, data);
        assertEquals("coerceToString dimension", "1.0dip", s);
    }

    public void testTypedValueCoerceToStringFraction() {
        int data = TypedValue.COMPLEX_UNIT_FRACTION | (1 << TypedValue.COMPLEX_MANTISSA_SHIFT);
        String s = TypedValue.coerceToString(TypedValue.TYPE_FRACTION, data);
        assertEquals("coerceToString fraction", "100.0%", s);
    }

    public void testTypedValueCoerceToStringInstanceString() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_STRING;
        v.string = "hi";
        CharSequence cs = v.coerceToString();
        assertEquals("coerceToString instance string", "hi", cs.toString());
    }

    public void testTypedValueCoerceToStringInstanceInt() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_INT_DEC;
        v.data = 42;
        CharSequence cs = v.coerceToString();
        assertEquals("coerceToString instance int", "42", cs.toString());
    }

    public void testTypedValueSetTo() {
        TypedValue a = new TypedValue();
        a.type = TypedValue.TYPE_INT_DEC;
        a.data = 5;
        a.string = "s";
        a.assetCookie = 1;
        a.resourceId = 2;
        a.density = 3;
        TypedValue b = new TypedValue();
        b.setTo(a);
        assertEquals("setTo type", a.type, b.type);
        assertEquals("setTo data", a.data, b.data);
        assertEquals("setTo string", a.string, b.string);
        assertEquals("setTo assetCookie", a.assetCookie, b.assetCookie);
        assertEquals("setTo resourceId", a.resourceId, b.resourceId);
        assertEquals("setTo density", a.density, b.density);
    }

    public void testTypedValueToStringContainsTypeData() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_INT_DEC;
        v.data = 42;
        String s = v.toString();
        assertTrue("toString contains type", s.indexOf("t=0x10") >= 0);
        assertTrue("toString contains data", s.indexOf("d=0x2a") >= 0);
    }

    public void testTypedValueToStringStringValue() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_STRING;
        v.string = "hi";
        String s = v.toString();
        assertTrue("toString contains quoted string", s.indexOf("\"hi\"") >= 0);
    }

    public void testTypedValueSourceResourceIdDefault() {
        TypedValue v = new TypedValue();
        v.sourceResourceId = 77;
        int id = v.sourceResourceId;
        assertEquals("TypedValue.sourceResourceId field", 77, id);
    }

    // ------------------------------------------------------------------
    // android.util.DisplayMetrics
    // ------------------------------------------------------------------

    public void testDisplayMetricsDefaults() {
        DisplayMetrics m = new DisplayMetrics();
        assertEquals("DisplayMetrics default width", 0, m.widthPixels);
        assertEquals("DisplayMetrics default height", 0, m.heightPixels);
        assertTrue("DisplayMetrics default density", m.density == 0.0f);
        assertEquals("DisplayMetrics default densityDpi", 0, m.densityDpi);
    }

    public void testDisplayMetricsConstants() {
        assertEquals("DENSITY_LOW", 120, DisplayMetrics.DENSITY_LOW);
        assertEquals("DENSITY_MEDIUM", 160, DisplayMetrics.DENSITY_MEDIUM);
        assertEquals("DENSITY_HIGH", 240, DisplayMetrics.DENSITY_HIGH);
        assertEquals("DENSITY_XHIGH", 320, DisplayMetrics.DENSITY_XHIGH);
        assertEquals("DENSITY_XXHIGH", 480, DisplayMetrics.DENSITY_XXHIGH);
        assertEquals("DENSITY_TV", 213, DisplayMetrics.DENSITY_TV);
    }

    public void testDisplayMetricsDefaultDensityIsMedium() {
        assertEquals("DENSITY_DEFAULT is MEDIUM",
                DisplayMetrics.DENSITY_MEDIUM, DisplayMetrics.DENSITY_DEFAULT);
    }

    public void testDisplayMetricsSetToCopies() {
        DisplayMetrics a = new DisplayMetrics();
        a.widthPixels = 480;
        a.heightPixels = 800;
        a.density = 1.5f;
        a.densityDpi = 240;
        a.scaledDensity = 1.6f;
        a.xdpi = 250.0f;
        a.ydpi = 251.0f;
        a.noncompatWidthPixels = 481;
        a.noncompatHeightPixels = 801;
        a.noncompatDensity = 1.51f;
        a.noncompatDensityDpi = 241;
        a.noncompatScaledDensity = 1.61f;
        a.noncompatXdpi = 252.0f;
        a.noncompatYdpi = 253.0f;
        DisplayMetrics b = new DisplayMetrics();
        b.setTo(a);
        assertEquals("setTo width", a.widthPixels, b.widthPixels);
        assertEquals("setTo height", a.heightPixels, b.heightPixels);
        assertTrue("setTo density", a.density == b.density);
        assertEquals("setTo densityDpi", a.densityDpi, b.densityDpi);
        assertTrue("setTo scaledDensity", a.scaledDensity == b.scaledDensity);
        assertTrue("setTo xdpi", a.xdpi == b.xdpi);
        assertTrue("setTo ydpi", a.ydpi == b.ydpi);
        assertEquals("setTo noncompatWidthPixels", a.noncompatWidthPixels, b.noncompatWidthPixels);
        assertEquals("setTo noncompatHeightPixels", a.noncompatHeightPixels, b.noncompatHeightPixels);
        assertTrue("setTo noncompatDensity", a.noncompatDensity == b.noncompatDensity);
        assertEquals("setTo noncompatDensityDpi", a.noncompatDensityDpi, b.noncompatDensityDpi);
        assertTrue("setTo noncompatScaledDensity",
                a.noncompatScaledDensity == b.noncompatScaledDensity);
        assertTrue("setTo noncompatXdpi", a.noncompatXdpi == b.noncompatXdpi);
        assertTrue("setTo noncompatYdpi", a.noncompatYdpi == b.noncompatYdpi);
    }

    private static DisplayMetrics filledMetrics() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 480;
        m.heightPixels = 800;
        m.density = 1.5f;
        m.densityDpi = 240;
        m.scaledDensity = 1.6f;
        m.xdpi = 250.0f;
        m.ydpi = 251.0f;
        m.noncompatWidthPixels = 480;
        m.noncompatHeightPixels = 800;
        m.noncompatDensity = 1.5f;
        m.noncompatDensityDpi = 240;
        m.noncompatScaledDensity = 1.6f;
        m.noncompatXdpi = 250.0f;
        m.noncompatYdpi = 251.0f;
        return m;
    }

    public void testDisplayMetricsEqualsSame() {
        DisplayMetrics a = filledMetrics();
        DisplayMetrics b = filledMetrics();
        assertTrue("DisplayMetrics.equals same fields", a.equals(b));
    }

    public void testDisplayMetricsEqualsDifferentScaledDensity() {
        DisplayMetrics a = filledMetrics();
        DisplayMetrics b = filledMetrics();
        b.scaledDensity = 9.9f;
        assertFalse("DisplayMetrics.equals differs scaledDensity", a.equals(b));
    }

    public void testDisplayMetricsEqualsObject() {
        DisplayMetrics a = filledMetrics();
        DisplayMetrics b = filledMetrics();
        assertTrue("DisplayMetrics.equals(Object)", a.equals((Object) b));
    }

    public void testDisplayMetricsEqualsNonMetrics() {
        DisplayMetrics a = filledMetrics();
        assertFalse("DisplayMetrics.equals(String)", a.equals((Object) "metrics"));
    }

    public void testDisplayMetricsEqualsNull() {
        DisplayMetrics a = filledMetrics();
        assertFalse("DisplayMetrics.equals(Object null)", a.equals((Object) null));
        assertFalse("DisplayMetrics.equals(DisplayMetrics null)",
                a.equals((DisplayMetrics) null));
    }

    public void testDisplayMetricsEqualsPhysicalIgnoresScaledDensity() {
        DisplayMetrics a = filledMetrics();
        DisplayMetrics b = filledMetrics();
        b.scaledDensity = 9.9f;
        b.noncompatScaledDensity = 9.9f;
        assertTrue("equalsPhysical ignores scaledDensity", a.equalsPhysical(b));
        assertFalse("equals still checks scaledDensity", a.equals(b));
    }

    public void testDisplayMetricsHashCodeContract() {
        DisplayMetrics a = filledMetrics();
        DisplayMetrics b = filledMetrics();
        assertTrue("metrics equal", a.equals(b));
        int h1 = a.hashCode();
        int h2 = b.hashCode();
        assertEquals("equal metrics equal hashCode", h1, h2);
    }

    public void testDisplayMetricsToString() {
        DisplayMetrics m = filledMetrics();
        String s = m.toString();
        assertTrue("toString starts with class name", s.startsWith("DisplayMetrics{"));
        assertTrue("toString contains density", s.indexOf("density=") >= 0);
        assertTrue("toString contains width", s.indexOf("width=") >= 0);
    }

    public void testDisplayMetricsSetToDefaults() {
        DisplayMetrics m = filledMetrics();
        m.setToDefaults();
        assertEquals("setToDefaults width", 0, m.widthPixels);
        assertEquals("setToDefaults height", 0, m.heightPixels);
        assertEquals("setToDefaults densityDpi", DisplayMetrics.DENSITY_DEVICE, m.densityDpi);
        assertTrue("setToDefaults scaledDensity equals density",
                m.scaledDensity == m.density);
        assertTrue("setToDefaults xdpi", m.xdpi == (float) DisplayMetrics.DENSITY_DEVICE);
    }

    public void testDisplayMetricsDeviceStableConstant() {
        assertEquals("DENSITY_DEVICE_STABLE is DENSITY_DEVICE",
                DisplayMetrics.DENSITY_DEVICE, DisplayMetrics.DENSITY_DEVICE_STABLE);
    }

    // ------------------------------------------------------------------
    // android.util.Base64
    // ------------------------------------------------------------------

    public void testBase64RoundTrip() throws Exception {
        byte[] data = "hello world".getBytes("UTF-8");
        String enc = Base64.encodeToString(data, Base64.DEFAULT);
        byte[] dec = Base64.decode(enc, Base64.DEFAULT);
        assertTrue("Base64 round-trip", Arrays.equals(data, dec));
    }

    public void testBase64NoWrapHasNoNewline() throws Exception {
        byte[] data = "hello world hello world hello world".getBytes("UTF-8");
        String enc = Base64.encodeToString(data, Base64.NO_WRAP);
        assertFalse("NO_WRAP has no newline", enc.indexOf('\n') >= 0);
        assertFalse("NO_WRAP has no carriage return", enc.indexOf('\r') >= 0);
    }

    public void testBase64DefaultEndsWithNewline() throws Exception {
        byte[] data = "hello".getBytes("UTF-8");
        String enc = Base64.encodeToString(data, Base64.DEFAULT);
        assertTrue("DEFAULT ends with newline", enc.endsWith("\n"));
    }

    public void testBase64NoPadding() throws Exception {
        byte[] data = "hello".getBytes("UTF-8");
        String enc = Base64.encodeToString(data, Base64.NO_WRAP | Base64.NO_PADDING);
        assertFalse("NO_PADDING has no '='", enc.indexOf('=') >= 0);
        byte[] dec = Base64.decode(enc, Base64.DEFAULT);
        assertTrue("NO_PADDING decodes back", Arrays.equals(data, dec));
    }

    public void testBase64UrlSafeRoundTrip() throws Exception {
        byte[] data = new byte[] { (byte) 0xfb, (byte) 0xff, (byte) 0xfe };
        String enc = Base64.encodeToString(data, Base64.URL_SAFE | Base64.NO_WRAP);
        assertFalse("URL_SAFE has no '+'", enc.indexOf('+') >= 0);
        assertFalse("URL_SAFE has no '/'", enc.indexOf('/') >= 0);
        byte[] dec = Base64.decode(enc, Base64.URL_SAFE);
        assertTrue("URL_SAFE round-trip", Arrays.equals(data, dec));
    }

    public void testBase64DecodeInvalidThrows() {
        try {
            Base64.decode("=AAA", Base64.DEFAULT);
            fail("Base64.decode invalid must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    // ------------------------------------------------------------------
    // android.util.Pair
    // ------------------------------------------------------------------

    public void testPairCreateAndFields() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        assertNotNull("Pair.create not null", p);
        assertEquals("Pair.first", "a", p.first);
        assertEquals("Pair.second", Integer.valueOf(1), p.second);
    }

    public void testPairEqualsSameValues() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        Pair<String, Integer> q = Pair.create("a", Integer.valueOf(1));
        assertTrue("Pair.equals same values", p.equals(q));
    }

    public void testPairEqualsDifferentValues() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        Pair<String, Integer> q = Pair.create("b", Integer.valueOf(1));
        Pair<String, Integer> r = Pair.create("a", Integer.valueOf(2));
        assertFalse("Pair.equals differs first", p.equals(q));
        assertFalse("Pair.equals differs second", p.equals(r));
    }

    public void testPairEqualsNull() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        assertFalse("Pair.equals(null)", p.equals(null));
    }

    public void testPairEqualsOtherType() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        assertFalse("Pair.equals(String)", p.equals("a"));
    }

    public void testPairEqualsHashCodeContract() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        Pair<String, Integer> q = Pair.create("a", Integer.valueOf(1));
        assertTrue("pairs equal", p.equals(q));
        int h1 = p.hashCode();
        int h2 = q.hashCode();
        assertEquals("equal pairs equal hashCode", h1, h2);
    }
}
