package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.util.ArrayMap;
import android.util.AtomicFile;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.LongSparseArray;
import android.util.Pair;
import android.util.Patterns;
import android.util.Size;
import android.util.SizeF;
import android.util.SparseArray;
import android.util.SparseBooleanArray;
import android.util.SparseIntArray;
import android.util.TypedValue;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class UtilAndroidEdgeTests {

    public UtilAndroidEdgeTests() {
    }

    private static int complex(int mantissa, int radix, int unit) {
        return (unit & TypedValue.COMPLEX_UNIT_MASK)
                | ((radix & TypedValue.COMPLEX_RADIX_MASK) << TypedValue.COMPLEX_RADIX_SHIFT)
                | ((mantissa & TypedValue.COMPLEX_MANTISSA_MASK)
                        << TypedValue.COMPLEX_MANTISSA_SHIFT);
    }

    private static DisplayMetrics metrics(float density, float scaledDensity, float xdpi) {
        DisplayMetrics m = new DisplayMetrics();
        m.density = density;
        m.scaledDensity = scaledDensity;
        m.xdpi = xdpi;
        m.ydpi = xdpi;
        m.densityDpi = (int) (density * DisplayMetrics.DENSITY_DEFAULT);
        return m;
    }

    private static byte[] byteRange(int count) {
        byte[] result = new byte[count];
        for (int i = 0; i < count; i++) {
            result[i] = (byte) i;
        }
        return result;
    }

    private static void assertBytes(String msg, byte[] expected, byte[] actual) {
        assertTrue(msg + " expected=" + Arrays.toString(expected) + " actual="
                + Arrays.toString(actual), Arrays.equals(expected, actual));
    }

    // ------------------------------------------------------------------
    // Size
    // ------------------------------------------------------------------

    public void testSizeGettersPreserveValues() {
        Size size = new Size(480, 800);
        assertEquals("Size.getWidth", 480, size.getWidth());
        assertEquals("Size.getHeight", 800, size.getHeight());
    }

    public void testSizeAllowsNegativeAndExtremeValues() {
        Size size = new Size(Integer.MIN_VALUE, Integer.MAX_VALUE);
        assertEquals("Size negative width", Integer.MIN_VALUE, size.getWidth());
        assertEquals("Size max height", Integer.MAX_VALUE, size.getHeight());
    }

    public void testSizeEqualsSameDimensions() {
        assertEquals("Size equals same", new Size(10, 20), new Size(10, 20));
    }

    public void testSizeEqualsNullAndOtherType() {
        Size size = new Size(1, 2);
        assertFalse("Size equals null", size.equals(null));
        assertFalse("Size equals string", size.equals("1x2"));
    }

    public void testSizeEqualsSymmetric() {
        Size a = new Size(3, 4);
        Size b = new Size(3, 4);
        assertTrue("Size equals a,b", a.equals(b));
        assertTrue("Size equals b,a", b.equals(a));
    }

    public void testSizeHashCodeForEqualSizes() {
        assertEquals("Size hashCode equal objects", new Size(7, 9).hashCode(),
                new Size(7, 9).hashCode());
    }

    public void testSizeToStringFormat() {
        assertEquals("Size.toString", "480x800", new Size(480, 800).toString());
        assertEquals("Size.toString negative", "-3x-6", new Size(-3, -6).toString());
    }

    public void testSizeParseSizeRoundTrip() {
        Size size = new Size(123, 456);
        assertEquals("Size.parseSize round trip", size, Size.parseSize(size.toString()));
    }

    public void testSizeParseSizeStarSeparator() {
        assertEquals("Size.parseSize star", new Size(3, 6), Size.parseSize("3*6"));
        assertEquals("Size.parseSize star plus", new Size(3, 6), Size.parseSize("3*+6"));
    }

    public void testSizeParseSizeSigns() {
        assertEquals("Size.parseSize negative", new Size(-3, -6), Size.parseSize("-3x-6"));
        assertEquals("Size.parseSize plus", new Size(7, 5), Size.parseSize("+7x5"));
    }

    public void testSizeParseSizeRejectsMissingSeparator() {
        assertThrows("Size.parseSize no separator", NumberFormatException.class,
                new Block() {
                    public void run() throws Throwable {
                        Size.parseSize("123");
                    }
                });
    }

    public void testSizeParseSizeRejectsMalformedNumber() {
        assertThrows("Size.parseSize empty width", NumberFormatException.class,
                new Block() {
                    public void run() throws Throwable {
                        Size.parseSize("x4");
                    }
                });
        assertThrows("Size.parseSize empty height", NumberFormatException.class,
                new Block() {
                    public void run() throws Throwable {
                        Size.parseSize("4x");
                    }
                });
        assertThrows("Size.parseSize double separator", NumberFormatException.class,
                new Block() {
                    public void run() throws Throwable {
                        Size.parseSize("3x4x5");
                    }
                });
    }

    public void testSizeParseSizeNullThrows() {
        assertThrows("Size.parseSize null", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Size.parseSize(null);
            }
        });
    }

    public void testSizeParseSizeExtremeInts() {
        Size size = Size.parseSize(Integer.MAX_VALUE + "x" + Integer.MIN_VALUE);
        assertEquals("Size.parseSize max width", Integer.MAX_VALUE, size.getWidth());
        assertEquals("Size.parseSize min height", Integer.MIN_VALUE, size.getHeight());
    }

    public void testSizeParseSizeOverflowThrows() {
        assertThrows("Size.parseSize overflow", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Size.parseSize("2147483648x1");
            }
        });
    }

    // ------------------------------------------------------------------
    // SizeF
    // ------------------------------------------------------------------

    public void testSizeFGetters() {
        SizeF size = new SizeF(1.5f, -2.25f);
        assertEquals("SizeF.getWidth", 1.5, (double) size.getWidth(), 0.0001);
        assertEquals("SizeF.getHeight", -2.25, (double) size.getHeight(), 0.0001);
    }

    public void testSizeFConstructorRejectsNaN() {
        assertThrows("SizeF NaN width", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new SizeF(Float.NaN, 1f);
            }
        });
        assertThrows("SizeF NaN height", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new SizeF(1f, Float.NaN);
            }
        });
    }

    public void testSizeFConstructorRejectsInfinities() {
        assertThrows("SizeF positive infinity", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new SizeF(Float.POSITIVE_INFINITY, 1f);
            }
        });
        assertThrows("SizeF negative infinity", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new SizeF(1f, Float.NEGATIVE_INFINITY);
            }
        });
    }

    public void testSizeFEqualsSame() {
        assertEquals("SizeF equals same", new SizeF(2.5f, 3.5f), new SizeF(2.5f, 3.5f));
    }

    public void testSizeFEqualsNullAndOtherType() {
        SizeF size = new SizeF(1f, 2f);
        assertFalse("SizeF equals null", size.equals(null));
        assertFalse("SizeF equals Size", size.equals(new Size(1, 2)));
    }

    public void testSizeFHashCodeForEqualSizes() {
        assertEquals("SizeF hashCode equal objects", new SizeF(1.25f, 2.5f).hashCode(),
                new SizeF(1.25f, 2.5f).hashCode());
    }

    public void testSizeFToStringFormat() {
        assertEquals("SizeF.toString", "1.5x-2.25", new SizeF(1.5f, -2.25f).toString());
    }

    public void testSizeFParseSizeFRoundTrip() {
        SizeF size = new SizeF(3.25f, 6.5f);
        assertEquals("SizeF.parseSizeF round trip", size, SizeF.parseSizeF(size.toString()));
    }

    public void testSizeFParseSizeFStarSeparator() {
        assertEquals("SizeF.parseSizeF star", new SizeF(3.2f, 6f),
                SizeF.parseSizeF("3.2*+6"));
    }

    public void testSizeFParseSizeFScientificNotation() {
        assertEquals("SizeF.parseSizeF exponent", new SizeF(1000f, 2f),
                SizeF.parseSizeF("1e3x2"));
    }

    public void testSizeFParseSizeFRejectsInvalid() {
        assertThrows("SizeF.parseSizeF no separator", NumberFormatException.class,
                new Block() {
                    public void run() throws Throwable {
                        SizeF.parseSizeF("4 by 3");
                    }
                });
        assertThrows("SizeF.parseSizeF bad number", NumberFormatException.class,
                new Block() {
                    public void run() throws Throwable {
                        SizeF.parseSizeF("1x2x3");
                    }
                });
    }

    public void testSizeFParseSizeFNullThrows() {
        assertThrows("SizeF.parseSizeF null", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                SizeF.parseSizeF(null);
            }
        });
    }

    public void testSizeFParseSizeFRejectsNonFinite() {
        assertThrows("SizeF.parseSizeF NaN", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                SizeF.parseSizeF("NaNx1");
            }
        });
        assertThrows("SizeF.parseSizeF infinity", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                SizeF.parseSizeF("Infinityx1");
            }
        });
    }

    // ------------------------------------------------------------------
    // ArrayMap
    // ------------------------------------------------------------------

    public void testArrayMapEmpty() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        assertEquals("ArrayMap empty size", 0, map.size());
        assertTrue("ArrayMap empty isEmpty", map.isEmpty());
        assertNull("ArrayMap empty get", map.get("missing"));
    }

    public void testArrayMapPutGetRoundTrip() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        assertNull("ArrayMap put first returns null", map.put("a", "1"));
        assertEquals("ArrayMap get", "1", map.get("a"));
        assertEquals("ArrayMap size", 1, map.size());
    }

    public void testArrayMapPutExistingReturnsOldValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertEquals("ArrayMap put existing old", "1", map.put("a", "2"));
        assertEquals("ArrayMap put existing new", "2", map.get("a"));
        assertEquals("ArrayMap put existing size", 1, map.size());
    }

    public void testArrayMapEqualButDistinctKeyReplaces() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put(new String("k"), "v1");
        map.put(new String("k"), "v2");
        assertEquals("ArrayMap equal key size", 1, map.size());
        assertEquals("ArrayMap equal key value", "v2", map.get("k"));
    }

    public void testArrayMapNullKeyAndValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put(null, "null-key");
        map.put("null-value", null);
        assertEquals("ArrayMap null key get", "null-key", map.get(null));
        assertTrue("ArrayMap null key contains", map.containsKey(null));
        assertTrue("ArrayMap null value contains key", map.containsKey("null-value"));
        assertNull("ArrayMap null value get", map.get("null-value"));
        assertTrue("ArrayMap null value containsValue", map.containsValue(null));
        assertEquals("ArrayMap remove null key", "null-key", map.remove(null));
    }

    public void testArrayMapContainsKeyAndValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("k", new String("v"));
        assertTrue("ArrayMap containsKey", map.containsKey("k"));
        assertFalse("ArrayMap not containsKey", map.containsKey("x"));
        assertTrue("ArrayMap containsValue equals", map.containsValue(new String("v")));
        assertFalse("ArrayMap not containsValue", map.containsValue("x"));
    }

    public void testArrayMapRemoveReturnsValueAndShrinks() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        assertEquals("ArrayMap remove value", "2", map.remove("b"));
        assertEquals("ArrayMap remove size", 1, map.size());
        assertNull("ArrayMap remove missing", map.remove("b"));
    }

    public void testArrayMapRemoveAtReturnsValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertEquals("ArrayMap removeAt value", "1", map.removeAt(0));
        assertEquals("ArrayMap removeAt size", 0, map.size());
    }

    public void testArrayMapClearResets() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        map.clear();
        assertEquals("ArrayMap clear size", 0, map.size());
        assertTrue("ArrayMap clear isEmpty", map.isEmpty());
        assertNull("ArrayMap clear get", map.get("a"));
    }

    public void testArrayMapIndexOfKeyMissingIsNegative() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertTrue("ArrayMap indexOfKey missing negative", map.indexOfKey("missing") < 0);
        assertTrue("ArrayMap indexOfKey present", map.indexOfKey("a") >= 0);
    }

    public void testArrayMapIndexOfValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        assertEquals("ArrayMap indexOfValue found", 0, map.indexOfValue("1"));
        assertEquals("ArrayMap indexOfValue missing", -1, map.indexOfValue("x"));
    }

    public void testArrayMapKeyAtValueAtSetValueAt() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", "2");
        assertEquals("ArrayMap keyAt", "a", map.keyAt(0));
        assertEquals("ArrayMap valueAt", "1", map.valueAt(0));
        assertEquals("ArrayMap setValueAt old", "1", map.setValueAt(0, "10"));
        assertEquals("ArrayMap setValueAt new", "10", map.get("a"));
    }

    public void testArrayMapPutAllMap() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        Map<String, String> source = new HashMap<String, String>();
        source.put("a", "1");
        source.put("b", "2");
        map.putAll(source);
        assertEquals("ArrayMap putAll map size", 2, map.size());
        assertEquals("ArrayMap putAll map value", "2", map.get("b"));
    }

    public void testArrayMapPutAllArrayMap() {
        ArrayMap<String, String> source = new ArrayMap<String, String>();
        source.put("a", "1");
        source.put("b", "2");
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.putAll(source);
        assertEquals("ArrayMap putAll array size", 2, map.size());
        assertEquals("ArrayMap putAll array value", "1", map.get("a"));
    }

    public void testArrayMapEnsureCapacityKeepsEntries() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.ensureCapacity(100);
        assertEquals("ArrayMap ensureCapacity size", 1, map.size());
        assertEquals("ArrayMap ensureCapacity value", "1", map.get("a"));
    }

    public void testArrayMapEqualsHashMap() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", null);
        Map<String, String> other = new HashMap<String, String>();
        other.put("a", "1");
        other.put("b", null);
        assertTrue("ArrayMap equals HashMap", map.equals(other));
        other.put("c", "3");
        assertFalse("ArrayMap not equals larger HashMap", map.equals(other));
    }

    public void testArrayMapHashCodeMatchesHashMap() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        map.put("b", null);
        map.put(null, "n");
        Map<String, String> other = new HashMap<String, String>();
        other.put("a", "1");
        other.put("b", null);
        other.put(null, "n");
        assertEquals("ArrayMap hashCode Map contract", other.hashCode(), map.hashCode());
    }

    public void testArrayMapToStringEmpty() {
        assertEquals("ArrayMap empty toString", "{}", new ArrayMap<String, String>().toString());
    }

    public void testArrayMapToStringContainsEntries() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        String text = map.toString();
        assertTrue("ArrayMap toString key", text.contains("a"));
        assertTrue("ArrayMap toString value", text.contains("1"));
        assertTrue("ArrayMap toString braces", text.startsWith("{") && text.endsWith("}"));
    }

    public void testArrayMapToStringSelfReference() {
        ArrayMap<Object, Object> map = new ArrayMap<Object, Object>();
        map.put("self-value", map);
        assertTrue("ArrayMap toString self value", map.toString().contains("(this Map)"));
        map.clear();
        map.put(map, "self-key");
        assertTrue("ArrayMap toString self key", map.toString().contains("(this Map)"));
    }

    public void testArrayMapEntrySetSetValue() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        Map.Entry<String, String> entry = map.entrySet().iterator().next();
        assertEquals("ArrayMap entry key", "a", entry.getKey());
        assertEquals("ArrayMap entry setValue old", "1", entry.setValue("2"));
        assertEquals("ArrayMap entry setValue new", "2", map.get("a"));
    }

    public void testArrayMapKeySetRemove() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertTrue("ArrayMap keySet remove", map.keySet().remove("a"));
        assertEquals("ArrayMap keySet remove size", 0, map.size());
    }

    public void testArrayMapValuesRemove() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        map.put("a", "1");
        assertTrue("ArrayMap values remove", map.values().remove("1"));
        assertEquals("ArrayMap values remove size", 0, map.size());
    }

    public void testArrayMapManyEntries() {
        ArrayMap<Integer, Integer> map = new ArrayMap<Integer, Integer>();
        for (int i = 0; i < 500; i++) {
            map.put(i, i * 3);
        }
        assertEquals("ArrayMap many size", 500, map.size());
        for (int i = 0; i < 500; i += 37) {
            assertEquals("ArrayMap many get " + i, Integer.valueOf(i * 3), map.get(i));
        }
    }

    public void testArrayMapEqualsNullAndOtherType() {
        ArrayMap<String, String> map = new ArrayMap<String, String>();
        assertFalse("ArrayMap equals null", map.equals(null));
        assertFalse("ArrayMap equals string", map.equals("x"));
    }

    // ------------------------------------------------------------------
    // SparseArray
    // ------------------------------------------------------------------

    public void testSparseArrayEmpty() {
        SparseArray<String> array = new SparseArray<String>();
        assertEquals("SparseArray empty size", 0, array.size());
        assertNull("SparseArray empty get", array.get(1));
        assertEquals("SparseArray empty index", -1, array.indexOfKey(1));
    }

    public void testSparseArrayPutGet() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(10, "ten");
        assertEquals("SparseArray get", "ten", array.get(10));
        assertEquals("SparseArray size", 1, array.size());
    }

    public void testSparseArrayGetDefault() {
        SparseArray<String> array = new SparseArray<String>();
        assertEquals("SparseArray get default", "missing", array.get(1, "missing"));
        array.put(1, "one");
        assertEquals("SparseArray get present", "one", array.get(1, "missing"));
    }

    public void testSparseArrayAppendAscending() {
        SparseArray<String> array = new SparseArray<String>();
        array.append(1, "a");
        array.append(5, "e");
        array.append(9, "i");
        assertEquals("SparseArray append size", 3, array.size());
        assertEquals("SparseArray append key 0", 1, array.keyAt(0));
        assertEquals("SparseArray append key 1", 5, array.keyAt(1));
        assertEquals("SparseArray append key 2", 9, array.keyAt(2));
    }

    public void testSparseArrayAppendOutOfOrderFallsBackToPut() {
        SparseArray<String> array = new SparseArray<String>();
        array.append(10, "ten");
        array.append(5, "five");
        assertEquals("SparseArray append out of order size", 2, array.size());
        assertEquals("SparseArray append out of order key 0", 5, array.keyAt(0));
        assertEquals("SparseArray append out of order key 1", 10, array.keyAt(1));
    }

    public void testSparseArrayOverwrite() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "old");
        array.put(1, "new");
        assertEquals("SparseArray overwrite size", 1, array.size());
        assertEquals("SparseArray overwrite value", "new", array.get(1));
    }

    public void testSparseArrayDeleteRemoves() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        array.put(2, "b");
        array.delete(2);
        assertEquals("SparseArray delete size", 1, array.size());
        assertNull("SparseArray delete get", array.get(2));
        assertEquals("SparseArray delete remaining", "a", array.get(1));
    }

    public void testSparseArrayRemoveAt() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        array.put(2, "b");
        array.put(3, "c");
        array.removeAt(1);
        assertEquals("SparseArray removeAt size", 2, array.size());
        assertEquals("SparseArray removeAt key 0", 1, array.keyAt(0));
        assertEquals("SparseArray removeAt key 1", 3, array.keyAt(1));
    }

    public void testSparseArrayRemoveAtRangeMiddle() {
        SparseArray<String> array = new SparseArray<String>();
        for (int i = 0; i < 5; i++) {
            array.put(i * 10, "v" + i);
        }
        array.removeAtRange(1, 2);
        assertEquals("SparseArray removeAtRange size", 3, array.size());
        assertEquals("SparseArray removeAtRange key 0", 0, array.keyAt(0));
        assertEquals("SparseArray removeAtRange key 1", 30, array.keyAt(1));
        assertEquals("SparseArray removeAtRange key 2", 40, array.keyAt(2));
    }

    public void testSparseArrayRemoveAtRangeClamps() {
        SparseArray<String> array = new SparseArray<String>();
        for (int i = 0; i < 5; i++) {
            array.put(i, "v" + i);
        }
        array.removeAtRange(3, 100);
        assertEquals("SparseArray removeAtRange clamp size", 3, array.size());
        assertEquals("SparseArray removeAtRange clamp last", 2, array.keyAt(2));
    }

    public void testSparseArrayRemoveAtRangeZeroLength() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        array.put(2, "b");
        array.removeAtRange(0, 0);
        assertEquals("SparseArray removeAtRange zero size", 2, array.size());
        assertEquals("SparseArray removeAtRange zero value", "a", array.get(1));
    }

    public void testSparseArrayKeysSortedAfterRandomPuts() {
        SparseArray<String> array = new SparseArray<String>();
        int[] keys = {7, 3, 9, 1, 5, 8, 2};
        for (int key : keys) {
            array.put(key, "v" + key);
        }
        assertEquals("SparseArray sorted size", keys.length, array.size());
        for (int i = 1; i < array.size(); i++) {
            assertTrue("SparseArray keys sorted at " + i, array.keyAt(i - 1) < array.keyAt(i));
        }
    }

    public void testSparseArrayIndexOfKeyMissingNegative() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(10, "ten");
        assertTrue("SparseArray indexOfKey missing", array.indexOfKey(5) < 0);
        assertEquals("SparseArray indexOfKey present", 0, array.indexOfKey(10));
    }

    public void testSparseArrayIndexOfValueUsesIdentity() {
        SparseArray<String> array = new SparseArray<String>();
        String value = new String("v");
        array.put(1, value);
        assertEquals("SparseArray indexOfValue same instance", 0, array.indexOfValue(value));
        assertEquals("SparseArray indexOfValue equal instance", -1,
                array.indexOfValue(new String("v")));
    }

    public void testSparseArrayCloneIsIndependent() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        SparseArray<String> copy = array.clone();
        copy.put(2, "b");
        assertEquals("SparseArray clone original size", 1, array.size());
        assertEquals("SparseArray clone copy size", 2, copy.size());
        assertNull("SparseArray clone original missing", array.get(2));
    }

    public void testSparseArrayClear() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        array.put(2, "b");
        array.clear();
        assertEquals("SparseArray clear size", 0, array.size());
        assertNull("SparseArray clear get", array.get(1));
    }

    public void testSparseArraySetValueAt() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        array.setValueAt(0, "b");
        assertEquals("SparseArray setValueAt", "b", array.get(1));
        assertEquals("SparseArray setValueAt valueAt", "b", array.valueAt(0));
    }

    public void testSparseArrayValueAtAfterDeleteTriggersGc() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(1, "a");
        array.put(2, "b");
        array.put(3, "c");
        array.delete(2);
        assertEquals("SparseArray gc size", 2, array.size());
        assertEquals("SparseArray gc value 0", "a", array.valueAt(0));
        assertEquals("SparseArray gc value 1", "c", array.valueAt(1));
    }

    public void testSparseArrayManyEntriesGrow() {
        SparseArray<String> array = new SparseArray<String>(1);
        for (int i = 0; i < 300; i++) {
            array.put(i, "v" + i);
        }
        assertEquals("SparseArray many size", 300, array.size());
        for (int i = 0; i < 300; i += 41) {
            assertEquals("SparseArray many get " + i, "v" + i, array.get(i));
        }
    }

    public void testSparseArrayNegativeKeys() {
        SparseArray<String> array = new SparseArray<String>();
        array.put(-5, "minus");
        array.put(5, "plus");
        assertEquals("SparseArray negative key order 0", -5, array.keyAt(0));
        assertEquals("SparseArray negative key order 1", 5, array.keyAt(1));
    }

    // ------------------------------------------------------------------
    // SparseIntArray
    // ------------------------------------------------------------------

    public void testSparseIntArrayEmpty() {
        SparseIntArray array = new SparseIntArray();
        assertEquals("SparseIntArray empty size", 0, array.size());
        assertEquals("SparseIntArray empty get", 0, array.get(1));
        assertEquals("SparseIntArray empty get default", 7, array.get(1, 7));
    }

    public void testSparseIntArrayPutGet() {
        SparseIntArray array = new SparseIntArray();
        array.put(10, 100);
        assertEquals("SparseIntArray get", 100, array.get(10));
        assertEquals("SparseIntArray get default present", 100, array.get(10, 7));
    }

    public void testSparseIntArrayOverwrite() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        array.put(1, 20);
        assertEquals("SparseIntArray overwrite size", 1, array.size());
        assertEquals("SparseIntArray overwrite value", 20, array.get(1));
    }

    public void testSparseIntArrayAppendAscending() {
        SparseIntArray array = new SparseIntArray();
        array.append(1, 10);
        array.append(5, 50);
        assertEquals("SparseIntArray append key 0", 1, array.keyAt(0));
        assertEquals("SparseIntArray append key 1", 5, array.keyAt(1));
    }

    public void testSparseIntArrayAppendOutOfOrder() {
        SparseIntArray array = new SparseIntArray();
        array.append(10, 100);
        array.append(5, 50);
        assertEquals("SparseIntArray append out of order key 0", 5, array.keyAt(0));
        assertEquals("SparseIntArray append out of order value 0", 50, array.valueAt(0));
    }

    public void testSparseIntArrayDelete() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        array.put(2, 20);
        array.put(3, 30);
        array.delete(2);
        assertEquals("SparseIntArray delete size", 2, array.size());
        assertEquals("SparseIntArray delete key 1", 3, array.keyAt(1));
    }

    public void testSparseIntArrayRemoveAt() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        array.put(2, 20);
        array.put(3, 30);
        array.removeAt(0);
        assertEquals("SparseIntArray removeAt size", 2, array.size());
        assertEquals("SparseIntArray removeAt key 0", 2, array.keyAt(0));
    }

    public void testSparseIntArraySetValueAt() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        array.setValueAt(0, 99);
        assertEquals("SparseIntArray setValueAt", 99, array.get(1));
    }

    public void testSparseIntArrayIndexOfKey() {
        SparseIntArray array = new SparseIntArray();
        array.put(10, 1);
        assertEquals("SparseIntArray indexOfKey present", 0, array.indexOfKey(10));
        assertTrue("SparseIntArray indexOfKey missing", array.indexOfKey(5) < 0);
    }

    public void testSparseIntArrayIndexOfValue() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        array.put(2, 20);
        assertEquals("SparseIntArray indexOfValue", 0, array.indexOfValue(10));
        assertEquals("SparseIntArray indexOfValue missing", -1, array.indexOfValue(30));
    }

    public void testSparseIntArrayClear() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        array.clear();
        assertEquals("SparseIntArray clear size", 0, array.size());
        assertEquals("SparseIntArray clear get", 0, array.get(1));
    }

    public void testSparseIntArrayCloneIndependent() {
        SparseIntArray array = new SparseIntArray();
        array.put(1, 10);
        SparseIntArray copy = array.clone();
        copy.put(2, 20);
        assertEquals("SparseIntArray clone original", 1, array.size());
        assertEquals("SparseIntArray clone copy", 2, copy.size());
    }

    public void testSparseIntArrayNegativeKeysSorted() {
        SparseIntArray array = new SparseIntArray();
        array.put(5, 50);
        array.put(-5, -50);
        assertEquals("SparseIntArray negative key 0", -5, array.keyAt(0));
        assertEquals("SparseIntArray negative key 1", 5, array.keyAt(1));
    }

    // ------------------------------------------------------------------
    // SparseBooleanArray
    // ------------------------------------------------------------------

    public void testSparseBooleanArrayEmpty() {
        SparseBooleanArray array = new SparseBooleanArray();
        assertEquals("SparseBooleanArray empty size", 0, array.size());
        assertFalse("SparseBooleanArray empty get", array.get(1));
        assertTrue("SparseBooleanArray empty get default", array.get(1, true));
    }

    public void testSparseBooleanArrayPutGet() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(10, true);
        assertTrue("SparseBooleanArray get true", array.get(10));
        array.put(10, false);
        assertFalse("SparseBooleanArray overwrite false", array.get(10));
    }

    public void testSparseBooleanArrayAppendAscending() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(1, true);
        array.append(5, false);
        assertEquals("SparseBooleanArray append key 0", 1, array.keyAt(0));
        assertEquals("SparseBooleanArray append key 1", 5, array.keyAt(1));
    }

    public void testSparseBooleanArrayAppendOutOfOrder() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.append(10, true);
        array.append(5, false);
        assertEquals("SparseBooleanArray append out of order key 0", 5, array.keyAt(0));
        assertFalse("SparseBooleanArray append out of order value 0", array.valueAt(0));
    }

    public void testSparseBooleanArrayDelete() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(2, false);
        array.put(3, true);
        array.delete(2);
        assertEquals("SparseBooleanArray delete size", 2, array.size());
        assertEquals("SparseBooleanArray delete key 1", 3, array.keyAt(1));
    }

    public void testSparseBooleanArrayRemoveAt() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.put(2, false);
        array.removeAt(0);
        assertEquals("SparseBooleanArray removeAt size", 1, array.size());
        assertEquals("SparseBooleanArray removeAt key", 2, array.keyAt(0));
    }

    public void testSparseBooleanArraySetValueAt() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.setValueAt(0, false);
        assertFalse("SparseBooleanArray setValueAt", array.get(1));
    }

    public void testSparseBooleanArrayIndexOfKey() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(10, true);
        assertEquals("SparseBooleanArray indexOfKey present", 0, array.indexOfKey(10));
        assertTrue("SparseBooleanArray indexOfKey missing", array.indexOfKey(5) < 0);
    }

    public void testSparseBooleanArrayIndexOfValue() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, false);
        array.put(2, true);
        assertEquals("SparseBooleanArray indexOfValue true", 1, array.indexOfValue(true));
        assertEquals("SparseBooleanArray indexOfValue false", 0, array.indexOfValue(false));
    }

    public void testSparseBooleanArrayClear() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        array.clear();
        assertEquals("SparseBooleanArray clear size", 0, array.size());
        assertFalse("SparseBooleanArray clear get", array.get(1));
    }

    public void testSparseBooleanArrayCloneIndependent() {
        SparseBooleanArray array = new SparseBooleanArray();
        array.put(1, true);
        SparseBooleanArray copy = array.clone();
        copy.put(2, true);
        assertEquals("SparseBooleanArray clone original", 1, array.size());
        assertEquals("SparseBooleanArray clone copy", 2, copy.size());
    }

    // ------------------------------------------------------------------
    // LongSparseArray
    // ------------------------------------------------------------------

    public void testLongSparseArrayEmpty() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        assertEquals("LongSparseArray empty size", 0, array.size());
        assertNull("LongSparseArray empty get", array.get(1L));
    }

    public void testLongSparseArrayPutGet() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(10L, "ten");
        assertEquals("LongSparseArray get", "ten", array.get(10L));
        assertEquals("LongSparseArray get default", "missing", array.get(1L, "missing"));
    }

    public void testLongSparseArrayOverwrite() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(1L, "old");
        array.put(1L, "new");
        assertEquals("LongSparseArray overwrite size", 1, array.size());
        assertEquals("LongSparseArray overwrite value", "new", array.get(1L));
    }

    public void testLongSparseArrayAppendAscending() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.append(1L, "a");
        array.append(5L, "e");
        assertEquals("LongSparseArray append key 0", 1L, array.keyAt(0));
        assertEquals("LongSparseArray append key 1", 5L, array.keyAt(1));
    }

    public void testLongSparseArrayAppendOutOfOrder() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.append(10L, "ten");
        array.append(5L, "five");
        assertEquals("LongSparseArray append out of order key 0", 5L, array.keyAt(0));
        assertEquals("LongSparseArray append out of order value 0", "five", array.valueAt(0));
    }

    public void testLongSparseArrayDelete() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(1L, "a");
        array.put(2L, "b");
        array.put(3L, "c");
        array.delete(2L);
        assertEquals("LongSparseArray delete size", 2, array.size());
        assertEquals("LongSparseArray delete key 1", 3L, array.keyAt(1));
    }

    public void testLongSparseArrayRemoveAt() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(1L, "a");
        array.put(2L, "b");
        array.removeAt(0);
        assertEquals("LongSparseArray removeAt size", 1, array.size());
        assertEquals("LongSparseArray removeAt key", 2L, array.keyAt(0));
    }

    public void testLongSparseArraySetValueAt() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(1L, "a");
        array.setValueAt(0, "b");
        assertEquals("LongSparseArray setValueAt", "b", array.get(1L));
    }

    public void testLongSparseArrayIndexOfKey() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(10L, "ten");
        assertEquals("LongSparseArray indexOfKey present", 0, array.indexOfKey(10L));
        assertTrue("LongSparseArray indexOfKey missing", array.indexOfKey(5L) < 0);
    }

    public void testLongSparseArrayIndexOfValueUsesIdentity() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        String value = new String("v");
        array.put(1L, value);
        assertEquals("LongSparseArray indexOfValue same", 0, array.indexOfValue(value));
        assertEquals("LongSparseArray indexOfValue equal", -1,
                array.indexOfValue(new String("v")));
    }

    public void testLongSparseArrayClear() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(1L, "a");
        array.clear();
        assertEquals("LongSparseArray clear size", 0, array.size());
        assertNull("LongSparseArray clear get", array.get(1L));
    }

    public void testLongSparseArrayCloneIndependent() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(1L, "a");
        LongSparseArray<String> copy = array.clone();
        copy.put(2L, "b");
        assertEquals("LongSparseArray clone original", 1, array.size());
        assertEquals("LongSparseArray clone copy", 2, copy.size());
    }

    public void testLongSparseArrayExtremeKeys() {
        LongSparseArray<String> array = new LongSparseArray<String>();
        array.put(Long.MIN_VALUE, "min");
        array.put(Long.MAX_VALUE, "max");
        assertEquals("LongSparseArray min key order", Long.MIN_VALUE, array.keyAt(0));
        assertEquals("LongSparseArray max key order", Long.MAX_VALUE, array.keyAt(1));
    }

    // ------------------------------------------------------------------
    // TypedValue
    // ------------------------------------------------------------------

    public void testTypedValueGetComplexUnit() {
        TypedValue value = new TypedValue();
        value.data = complex(0, 0, TypedValue.COMPLEX_UNIT_MM);
        assertEquals("TypedValue.getComplexUnit mm", TypedValue.COMPLEX_UNIT_MM,
                value.getComplexUnit());
        value.data = complex(0, 0, TypedValue.COMPLEX_UNIT_SP);
        assertEquals("TypedValue.getComplexUnit sp", TypedValue.COMPLEX_UNIT_SP,
                value.getComplexUnit());
    }

    public void testTypedValueGetComplexUnitMasks() {
        TypedValue value = new TypedValue();
        value.data = 0xf;
        assertEquals("TypedValue.getComplexUnit mask", 0xf, value.getComplexUnit());
        value.data = 0x10;
        assertEquals("TypedValue.getComplexUnit ignores radix", 0, value.getComplexUnit());
    }

    public void testTypedValueIsColorTypeBoundaries() {
        TypedValue value = new TypedValue();
        value.type = 0x1b;
        assertFalse("TypedValue.isColorType below", value.isColorType());
        value.type = TypedValue.TYPE_FIRST_COLOR_INT;
        assertTrue("TypedValue.isColorType first", value.isColorType());
        value.type = TypedValue.TYPE_LAST_COLOR_INT;
        assertTrue("TypedValue.isColorType last", value.isColorType());
        value.type = 0x20;
        assertFalse("TypedValue.isColorType above", value.isColorType());
    }

    public void testTypedValueIsColorTypeNonColor() {
        TypedValue value = new TypedValue();
        value.type = TypedValue.TYPE_INT_DEC;
        assertFalse("TypedValue.isColorType int dec", value.isColorType());
        value.type = TypedValue.TYPE_FLOAT;
        assertFalse("TypedValue.isColorType float", value.isColorType());
        value.type = TypedValue.TYPE_NULL;
        assertFalse("TypedValue.isColorType null", value.isColorType());
    }

    public void testTypedValueApplyDimensionPx() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension px", 10.0,
                (double) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PX, 10f, m), 0.0001);
    }

    public void testTypedValueApplyDimensionDip() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension dip", 20.0,
                (double) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10f, m), 0.0001);
    }

    public void testTypedValueApplyDimensionSp() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension sp", 30.0,
                (double) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10f, m), 0.0001);
    }

    public void testTypedValueApplyDimensionPt() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension pt", 160.0,
                (double) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PT, 72f, m), 0.01);
    }

    public void testTypedValueApplyDimensionIn() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension in", 160.0,
                (double) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_IN, 1f, m), 0.01);
    }

    public void testTypedValueApplyDimensionMm() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension mm", 160.0,
                (double) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 25.4f, m), 0.01);
    }

    public void testTypedValueApplyDimensionUnknownUnit() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.applyDimension unknown", 0.0,
                (double) TypedValue.applyDimension(99, 10f, m), 0.0001);
    }

    public void testTypedValueComplexToFloat() {
        assertEquals("TypedValue.complexToFloat zero", 0.0,
                (double) TypedValue.complexToFloat(0), 0.0001);
        assertEquals("TypedValue.complexToFloat one", 1.0,
                (double) TypedValue.complexToFloat(complex(1, 0, 0)), 0.0001);
        assertEquals("TypedValue.complexToFloat half", 0.5,
                (double) TypedValue.complexToFloat(complex(0x400000, TypedValue.COMPLEX_RADIX_0p23, 0)), 0.0001);
    }

    public void testTypedValueComplexToFloatRadix() {
        assertEquals("TypedValue.complexToFloat radix 16p7", 1.0 / 128.0,
                (double) TypedValue.complexToFloat(complex(1, TypedValue.COMPLEX_RADIX_16p7, 0)), 1e-9);
        assertEquals("TypedValue.complexToFloat radix 0p23", 1.0 / 8388608.0,
                (double) TypedValue.complexToFloat(complex(1, TypedValue.COMPLEX_RADIX_0p23, 0)), 1e-12);
    }

    public void testTypedValueComplexToDimensionDip() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        int data = complex(1, 0, TypedValue.COMPLEX_UNIT_DIP);
        assertEquals("TypedValue.complexToDimension dip", 2.0,
                (double) TypedValue.complexToDimension(data, m), 0.0001);
    }

    public void testTypedValueComplexToDimensionPixelOffsetTruncates() {
        DisplayMetrics m = metrics(2.5f, 3f, 160f);
        int data = complex(1, 0, TypedValue.COMPLEX_UNIT_DIP);
        assertEquals("TypedValue.complexToDimensionPixelOffset truncates", 2,
                TypedValue.complexToDimensionPixelOffset(data, m));
    }

    public void testTypedValueComplexToDimensionPixelSizeRounds() {
        DisplayMetrics m = metrics(2.5f, 3f, 160f);
        int data = complex(1, 0, TypedValue.COMPLEX_UNIT_DIP);
        assertEquals("TypedValue.complexToDimensionPixelSize rounds", 3,
                TypedValue.complexToDimensionPixelSize(data, m));
    }

    public void testTypedValueComplexToDimensionPixelSizeZero() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        assertEquals("TypedValue.complexToDimensionPixelSize zero", 0,
                TypedValue.complexToDimensionPixelSize(0, m));
    }

    public void testTypedValueComplexToDimensionPixelSizeTinyPositive() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        int data = complex(1, 3, TypedValue.COMPLEX_UNIT_PX);
        assertEquals("TypedValue.complexToDimensionPixelSize tiny positive", 1,
                TypedValue.complexToDimensionPixelSize(data, m));
    }

    public void testTypedValueComplexToDimensionPixelSizeNegative() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        int data = complex(0x800000, 3, TypedValue.COMPLEX_UNIT_PX);
        assertEquals("TypedValue.complexToDimensionPixelSize negative", -1,
                TypedValue.complexToDimensionPixelSize(data, m));
    }

    public void testTypedValueComplexToFractionBase() {
        int data = complex(0x400000, TypedValue.COMPLEX_RADIX_0p23, TypedValue.COMPLEX_UNIT_FRACTION);
        assertEquals("TypedValue.complexToFraction base", 5.0,
                (double) TypedValue.complexToFraction(data, 10f, 100f), 0.0001);
    }

    public void testTypedValueComplexToFractionParent() {
        int data = complex(0x400000, TypedValue.COMPLEX_RADIX_0p23, TypedValue.COMPLEX_UNIT_FRACTION_PARENT);
        assertEquals("TypedValue.complexToFraction parent", 50.0,
                (double) TypedValue.complexToFraction(data, 10f, 100f), 0.0001);
    }

    public void testTypedValueComplexToFractionUnknownUnit() {
        int data = complex(0x80, 0, 2);
        assertEquals("TypedValue.complexToFraction unknown", 0.0,
                (double) TypedValue.complexToFraction(data, 10f, 100f), 0.0001);
    }

    public void testTypedValueGetFloat() {
        TypedValue value = new TypedValue();
        value.data = Float.floatToIntBits(1.5f);
        assertEquals("TypedValue.getFloat", 1.5, (double) value.getFloat(), 0.0001);
    }

    public void testTypedValueGetDimension() {
        DisplayMetrics m = metrics(2f, 3f, 160f);
        TypedValue value = new TypedValue();
        value.data = complex(1, 0, TypedValue.COMPLEX_UNIT_DIP);
        assertEquals("TypedValue.getDimension", 2.0, (double) value.getDimension(m), 0.0001);
    }

    public void testTypedValueGetFraction() {
        TypedValue value = new TypedValue();
        value.data = complex(0x400000, TypedValue.COMPLEX_RADIX_0p23, TypedValue.COMPLEX_UNIT_FRACTION);
        assertEquals("TypedValue.getFraction", 5.0, (double) value.getFraction(10f, 100f),
                0.0001);
    }


    public void testTypedValueCoerceToStringReferenceAndAttribute() {
        assertEquals("TypedValue.coerceToString reference", "@123",
                TypedValue.coerceToString(TypedValue.TYPE_REFERENCE, 123));
        assertEquals("TypedValue.coerceToString attribute", "?123",
                TypedValue.coerceToString(TypedValue.TYPE_ATTRIBUTE, 123));
    }

    public void testTypedValueCoerceToStringFloat() {
        assertEquals("TypedValue.coerceToString float", "2.5",
                TypedValue.coerceToString(TypedValue.TYPE_FLOAT, Float.floatToIntBits(2.5f)));
    }

    public void testTypedValueCoerceToStringDimension() {
        int data = complex(1, 0, TypedValue.COMPLEX_UNIT_PX);
        assertEquals("TypedValue.coerceToString dimension", "1.0px",
                TypedValue.coerceToString(TypedValue.TYPE_DIMENSION, data));
    }

    public void testTypedValueCoerceToStringFraction() {
        int data = complex(0x400000, TypedValue.COMPLEX_RADIX_0p23, TypedValue.COMPLEX_UNIT_FRACTION);
        assertEquals("TypedValue.coerceToString fraction", "50.0%",
                TypedValue.coerceToString(TypedValue.TYPE_FRACTION, data));
    }

    public void testTypedValueCoerceToStringHexAndBoolean() {
        assertEquals("TypedValue.coerceToString hex", "0x1f",
                TypedValue.coerceToString(TypedValue.TYPE_INT_HEX, 0x1f));
        assertEquals("TypedValue.coerceToString boolean false", "false",
                TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 0));
        assertEquals("TypedValue.coerceToString boolean true", "true",
                TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 7));
    }

    public void testTypedValueCoerceToStringColorAndInt() {
        assertEquals("TypedValue.coerceToString color",
                "#" + Integer.toHexString(0xffff0000),
                TypedValue.coerceToString(TypedValue.TYPE_INT_COLOR_ARGB8, 0xffff0000));
        assertEquals("TypedValue.coerceToString int", "42",
                TypedValue.coerceToString(TypedValue.TYPE_INT_DEC, 42));
        assertNull("TypedValue.coerceToString unknown",
                TypedValue.coerceToString(0x99, 1));
    }

    public void testTypedValueCoerceToStringInstanceString() {
        TypedValue value = new TypedValue();
        value.type = TypedValue.TYPE_STRING;
        value.string = "hello";
        assertEquals("TypedValue.coerceToString instance string", "hello",
                value.coerceToString());
    }

    public void testTypedValueSetToCopiesFields() {
        TypedValue source = new TypedValue();
        source.type = TypedValue.TYPE_STRING;
        source.string = "s";
        source.data = 5;
        source.assetCookie = 2;
        source.resourceId = 0x7f010001;
        source.density = 240;
        TypedValue target = new TypedValue();
        target.setTo(source);
        assertEquals("TypedValue.setTo type", source.type, target.type);
        assertEquals("TypedValue.setTo string", source.string, target.string);
        assertEquals("TypedValue.setTo data", source.data, target.data);
        assertEquals("TypedValue.setTo assetCookie", source.assetCookie, target.assetCookie);
        assertEquals("TypedValue.setTo resourceId", source.resourceId, target.resourceId);
        assertEquals("TypedValue.setTo density", source.density, target.density);
    }

    public void testTypedValueToStringContainsFields() {
        TypedValue value = new TypedValue();
        value.type = TypedValue.TYPE_STRING;
        value.string = "hi";
        value.data = 5;
        value.assetCookie = 2;
        value.resourceId = 0x7f010001;
        String text = value.toString();
        assertTrue("TypedValue.toString type", text.contains("t=0x3"));
        assertTrue("TypedValue.toString data", text.contains("d=0x5"));
        assertTrue("TypedValue.toString string", text.contains("\"hi\""));
        assertTrue("TypedValue.toString asset", text.contains("a=2"));
        assertTrue("TypedValue.toString resource", text.contains("r=0x7f010001"));
    }

    public void testTypedValueToStringNullString() {
        TypedValue value = new TypedValue();
        value.type = TypedValue.TYPE_STRING;
        value.string = null;
        assertTrue("TypedValue.toString null string", value.toString().contains("<null>"));
    }

    // ------------------------------------------------------------------
    // DisplayMetrics
    // ------------------------------------------------------------------

    public void testDisplayMetricsConstants() {
        assertEquals("DisplayMetrics DENSITY_LOW", 120, DisplayMetrics.DENSITY_LOW);
        assertEquals("DisplayMetrics DENSITY_MEDIUM", 160, DisplayMetrics.DENSITY_MEDIUM);
        assertEquals("DisplayMetrics DENSITY_TV", 213, DisplayMetrics.DENSITY_TV);
        assertEquals("DisplayMetrics DENSITY_HIGH", 240, DisplayMetrics.DENSITY_HIGH);
        assertEquals("DisplayMetrics DENSITY_XHIGH", 320, DisplayMetrics.DENSITY_XHIGH);
        assertEquals("DisplayMetrics DENSITY_XXHIGH", 480, DisplayMetrics.DENSITY_XXHIGH);
        assertEquals("DisplayMetrics DENSITY_DEFAULT", DisplayMetrics.DENSITY_MEDIUM,
                DisplayMetrics.DENSITY_DEFAULT);
    }

    public void testDisplayMetricsDefaultConstructorZero() {
        DisplayMetrics m = new DisplayMetrics();
        assertEquals("DisplayMetrics default width", 0, m.widthPixels);
        assertEquals("DisplayMetrics default height", 0, m.heightPixels);
        assertEquals("DisplayMetrics default density", 0.0, (double) m.density, 0.0001);
        assertEquals("DisplayMetrics default densityDpi", 0, m.densityDpi);
    }

    public void testDisplayMetricsSetToCopiesAll() {
        DisplayMetrics source = new DisplayMetrics();
        source.widthPixels = 480;
        source.heightPixels = 800;
        source.density = 1.5f;
        source.densityDpi = 240;
        source.scaledDensity = 1.7f;
        source.xdpi = 250f;
        source.ydpi = 260f;
        source.noncompatWidthPixels = 500;
        source.noncompatHeightPixels = 900;
        source.noncompatDensity = 2f;
        source.noncompatDensityDpi = 320;
        source.noncompatScaledDensity = 2.2f;
        source.noncompatXdpi = 300f;
        source.noncompatYdpi = 310f;
        DisplayMetrics target = new DisplayMetrics();
        target.setTo(source);
        assertEquals("DisplayMetrics setTo width", 480, target.widthPixels);
        assertEquals("DisplayMetrics setTo height", 800, target.heightPixels);
        assertEquals("DisplayMetrics setTo density", 1.5, (double) target.density, 0.0001);
        assertEquals("DisplayMetrics setTo densityDpi", 240, target.densityDpi);
        assertEquals("DisplayMetrics setTo scaledDensity", 1.7, (double) target.scaledDensity,
                0.0001);
        assertEquals("DisplayMetrics setTo xdpi", 250.0, (double) target.xdpi, 0.0001);
        assertEquals("DisplayMetrics setTo ydpi", 260.0, (double) target.ydpi, 0.0001);
        assertEquals("DisplayMetrics setTo noncompatWidth", 500, target.noncompatWidthPixels);
        assertEquals("DisplayMetrics setTo noncompatHeight", 900, target.noncompatHeightPixels);
        assertEquals("DisplayMetrics setTo noncompatDensity", 2.0,
                (double) target.noncompatDensity, 0.0001);
        assertEquals("DisplayMetrics setTo noncompatDensityDpi", 320,
                target.noncompatDensityDpi);
        assertEquals("DisplayMetrics setTo noncompatScaledDensity", 2.2,
                (double) target.noncompatScaledDensity, 0.0001);
        assertEquals("DisplayMetrics setTo noncompatXdpi", 300.0,
                (double) target.noncompatXdpi, 0.0001);
        assertEquals("DisplayMetrics setTo noncompatYdpi", 310.0,
                (double) target.noncompatYdpi, 0.0001);
    }

    public void testDisplayMetricsSetToDefaultsRelationships() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        assertEquals("DisplayMetrics defaults width", 0, m.widthPixels);
        assertEquals("DisplayMetrics defaults height", 0, m.heightPixels);
        assertEquals("DisplayMetrics defaults densityDpi", DisplayMetrics.DENSITY_DEVICE,
                m.densityDpi);
        assertEquals("DisplayMetrics defaults density",
                DisplayMetrics.DENSITY_DEVICE / (float) DisplayMetrics.DENSITY_DEFAULT,
                (double) m.density, 0.0001);
        assertEquals("DisplayMetrics defaults scaledDensity", (double) m.density,
                (double) m.scaledDensity, 0.0001);
        assertEquals("DisplayMetrics defaults xdpi", (double) DisplayMetrics.DENSITY_DEVICE,
                (double) m.xdpi, 0.0001);
    }

    public void testDisplayMetricsEqualsIncludesScaledDensity() {
        DisplayMetrics a = new DisplayMetrics();
        a.setToDefaults();
        DisplayMetrics b = new DisplayMetrics();
        b.setTo(a);
        assertTrue("DisplayMetrics equals copy", a.equals(b));
        b.scaledDensity = a.scaledDensity + 1f;
        assertFalse("DisplayMetrics equals scaled differs", a.equals(b));
        assertTrue("DisplayMetrics equalsPhysical ignores scaled", a.equalsPhysical(b));
    }

    public void testDisplayMetricsEqualsObject() {
        DisplayMetrics a = new DisplayMetrics();
        DisplayMetrics b = new DisplayMetrics();
        assertTrue("DisplayMetrics equals object", a.equals((Object) b));
        assertFalse("DisplayMetrics equals null", a.equals((Object) null));
        assertFalse("DisplayMetrics equals string", a.equals((Object) "x"));
    }

    public void testDisplayMetricsHashCodeFormula() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 2;
        m.heightPixels = 3;
        m.densityDpi = 5;
        assertEquals("DisplayMetrics hashCode formula", 30, m.hashCode());
    }

    public void testDisplayMetricsToStringContainsFields() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 480;
        m.heightPixels = 800;
        m.density = 1.5f;
        m.densityDpi = 240;
        String text = m.toString();
        assertTrue("DisplayMetrics toString prefix", text.startsWith("DisplayMetrics{"));
        assertTrue("DisplayMetrics toString width", text.contains("width=480"));
        assertTrue("DisplayMetrics toString height", text.contains("height=800"));
        assertTrue("DisplayMetrics toString density", text.contains("density=1.5"));
    }

    // ------------------------------------------------------------------
    // Base64
    // ------------------------------------------------------------------

    public void testBase64FlagConstants() {
        assertEquals("Base64.DEFAULT", 0, Base64.DEFAULT);
        assertEquals("Base64.NO_PADDING", 1, Base64.NO_PADDING);
        assertEquals("Base64.NO_WRAP", 2, Base64.NO_WRAP);
        assertEquals("Base64.CRLF", 4, Base64.CRLF);
        assertEquals("Base64.URL_SAFE", 8, Base64.URL_SAFE);
        assertEquals("Base64.NO_CLOSE", 16, Base64.NO_CLOSE);
    }

    public void testBase64EncodeDecodeRoundTrip() {
        byte[] input = {0, 1, 2, 127, (byte) 0xff};
        byte[] decoded = Base64.decode(Base64.encodeToString(input, Base64.DEFAULT),
                Base64.DEFAULT);
        assertBytes("Base64 round trip", input, decoded);
    }

    public void testBase64AllByteValuesRoundTrip() {
        byte[] input = byteRange(256);
        byte[] decoded = Base64.decode(Base64.encodeToString(input, Base64.DEFAULT),
                Base64.DEFAULT);
        assertBytes("Base64 all bytes round trip", input, decoded);
    }

    public void testBase64NoWrapHasNoLineBreaks() {
        String text = Base64.encodeToString(byteRange(100), Base64.NO_WRAP);
        assertFalse("Base64 NO_WRAP no newline", text.contains("\n"));
        assertFalse("Base64 NO_WRAP no carriage return", text.contains("\r"));
    }

    public void testBase64DefaultWrapsLongInput() {
        String text = Base64.encodeToString(byteRange(100), Base64.DEFAULT);
        assertTrue("Base64 DEFAULT wraps with newline", text.contains("\n"));
    }

    public void testBase64CrlfUsesCarriageReturnNewline() {
        String text = Base64.encodeToString(byteRange(100), Base64.CRLF);
        assertTrue("Base64 CRLF contains crlf", text.contains("\r\n"));
    }

    public void testBase64NoPaddingTrimsPadding() {
        String text = Base64.encodeToString(new byte[]{'a'}, Base64.NO_PADDING | Base64.NO_WRAP);
        assertEquals("Base64 NO_PADDING output", "YQ", text);
        assertFalse("Base64 NO_PADDING no equals", text.contains("="));
    }

    public void testBase64DecodeUnpadded() {
        byte[] decoded = Base64.decode("YQ", Base64.NO_PADDING);
        assertBytes("Base64 decode unpadded", new byte[]{'a'}, decoded);
    }

    public void testBase64UrlSafeReplacesPlusAndSlash() {
        byte[] input = {(byte) 0xfb, (byte) 0xff, (byte) 0xbf};
        assertEquals("Base64 URL_SAFE exact", "-_-_",
                Base64.encodeToString(input, Base64.URL_SAFE | Base64.NO_WRAP));
        assertEquals("Base64 standard exact", "+/+/",
                Base64.encodeToString(input, Base64.NO_WRAP));
    }

    public void testBase64UrlSafeRoundTrip() {
        byte[] input = {(byte) 0xfb, (byte) 0xff, (byte) 0xbf, 0, 1};
        byte[] decoded = Base64.decode(
                Base64.encodeToString(input, Base64.URL_SAFE), Base64.URL_SAFE);
        assertBytes("Base64 URL_SAFE round trip", input, decoded);
    }

    public void testBase64DecodeIgnoresNewlines() {
        byte[] decoded = Base64.decode("YQ==\n", Base64.DEFAULT);
        assertBytes("Base64 decode newline", new byte[]{'a'}, decoded);
    }

    public void testBase64EncodeWithOffset() {
        byte[] input = {'a', 'b', 'c', 'd'};
        byte[] encoded = Base64.encode(input, 1, 2, Base64.NO_WRAP);
        assertEquals("Base64 encode offset", "YmM=", new String(encoded));
    }

    public void testBase64DecodeEmptyInput() {
        byte[] decoded = Base64.decode("", Base64.DEFAULT);
        assertEquals("Base64 decode empty length", 0, decoded.length);
    }

    // ------------------------------------------------------------------
    // Log
    // ------------------------------------------------------------------

    public void testLogLevelConstants() {
        assertEquals("Log.VERBOSE", 2, Log.VERBOSE);
        assertEquals("Log.DEBUG", 3, Log.DEBUG);
        assertEquals("Log.INFO", 4, Log.INFO);
        assertEquals("Log.WARN", 5, Log.WARN);
        assertEquals("Log.ERROR", 6, Log.ERROR);
        assertEquals("Log.ASSERT", 7, Log.ASSERT);
    }

    public void testLogGetStackTraceStringContainsMessage() {
        String trace = Log.getStackTraceString(new RuntimeException("boom"));
        assertTrue("Log stack trace class", trace.contains("java.lang.RuntimeException"));
        assertTrue("Log stack trace message", trace.contains("boom"));
    }

    public void testLogGetStackTraceStringNull() {
        assertEquals("Log stack trace null", "", Log.getStackTraceString(null));
    }

    public void testLogGetStackTraceStringNestedCause() {
        Exception cause = new IllegalStateException("inner");
        Exception outer = new RuntimeException("outer", cause);
        String trace = Log.getStackTraceString(outer);
        assertTrue("Log stack trace outer", trace.contains("outer"));
        assertTrue("Log stack trace cause", trace.contains("Caused by: java.lang.IllegalStateException"));
        assertTrue("Log stack trace inner", trace.contains("inner"));
    }

    // ------------------------------------------------------------------
    // Patterns
    // ------------------------------------------------------------------

    public void testPatternsEmailAddress() {
        assertTrue("Patterns.EMAIL_ADDRESS valid",
                Patterns.EMAIL_ADDRESS.matcher("user@example.com").matches());
        assertFalse("Patterns.EMAIL_ADDRESS invalid",
                Patterns.EMAIL_ADDRESS.matcher("user@").matches());
    }

    public void testPatternsWebUrl() {
        assertTrue("Patterns.WEB_URL http",
                Patterns.WEB_URL.matcher("http://www.example.com").matches());
        assertTrue("Patterns.WEB_URL https path",
                Patterns.WEB_URL.matcher("https://example.com/path?q=1").matches());
        assertFalse("Patterns.WEB_URL invalid",
                Patterns.WEB_URL.matcher("not a url").matches());
    }

    public void testPatternsIpAddress() {
        assertTrue("Patterns.IP_ADDRESS valid",
                Patterns.IP_ADDRESS.matcher("192.168.0.1").matches());
        assertFalse("Patterns.IP_ADDRESS out of range",
                Patterns.IP_ADDRESS.matcher("256.1.1.1").matches());
    }

    public void testPatternsDomainName() {
        assertTrue("Patterns.DOMAIN_NAME valid",
                Patterns.DOMAIN_NAME.matcher("example.com").matches());
        assertFalse("Patterns.DOMAIN_NAME space",
                Patterns.DOMAIN_NAME.matcher("exa mple.com").matches());
    }

    public void testPatternsPhone() {
        assertTrue("Patterns.PHONE valid",
                Patterns.PHONE.matcher("555-1234").matches());
        assertFalse("Patterns.PHONE invalid", Patterns.PHONE.matcher("abc").matches());
    }

    public void testPatternsTopLevelDomain() {
        assertTrue("Patterns.TOP_LEVEL_DOMAIN com",
                Patterns.TOP_LEVEL_DOMAIN.matcher("com").matches());
    }

    // ------------------------------------------------------------------
    // Pair
    // ------------------------------------------------------------------

    public void testPairConstructorFields() {
        Pair<String, Integer> pair = new Pair<String, Integer>("a", 1);
        assertEquals("Pair.first", "a", pair.first);
        assertEquals("Pair.second", Integer.valueOf(1), pair.second);
    }

    public void testPairCreate() {
        Pair<String, String> pair = Pair.create("x", "y");
        assertEquals("Pair.create first", "x", pair.first);
        assertEquals("Pair.create second", "y", pair.second);
    }

    public void testPairEqualsSame() {
        assertEquals("Pair equals same", new Pair<String, String>("a", "b"),
                new Pair<String, String>("a", "b"));
    }

    public void testPairEqualsNullFields() {
        assertEquals("Pair equals null fields", new Pair<Object, Object>(null, null),
                new Pair<Object, Object>(null, null));
    }

    public void testPairEqualsDifferent() {
        assertFalse("Pair equals different first", new Pair<String, String>("a", "b")
                .equals(new Pair<String, String>("x", "b")));
        assertFalse("Pair equals different second", new Pair<String, String>("a", "b")
                .equals(new Pair<String, String>("a", "x")));
    }

    public void testPairEqualsOtherTypeAndNull() {
        Pair<String, String> pair = new Pair<String, String>("a", "b");
        assertFalse("Pair equals null", pair.equals(null));
        assertFalse("Pair equals string", pair.equals("a,b"));
    }

    public void testPairHashCodeNulls() {
        assertEquals("Pair hashCode nulls", 0, new Pair<Object, Object>(null, null).hashCode());
    }

    public void testPairHashCodeValues() {
        assertEquals("Pair hashCode values", "a".hashCode() ^ 1,
                new Pair<String, Integer>("a", 1).hashCode());
    }

    public void testPairToStringContainsValues() {
        String text = new Pair<String, Integer>("a", 1).toString();
        assertTrue("Pair toString prefix", text.startsWith("Pair{"));
        assertTrue("Pair toString first", text.contains("a"));
        assertTrue("Pair toString second", text.contains("1"));
    }

    // ------------------------------------------------------------------
    // AtomicFile
    // ------------------------------------------------------------------

    public void testAtomicFileWriteFinishReadFully() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        try {
            FileOutputStream out = file.startWrite();
            out.write(new byte[]{1, 2, 3});
            file.finishWrite(out);
            assertTrue("AtomicFile exists after finish", base.exists());
            assertBytes("AtomicFile readFully", new byte[]{1, 2, 3}, file.readFully());
        } finally {
            file.delete();
        }
    }

    public void testAtomicFileOpenReadAfterWrite() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        try {
            FileOutputStream out = file.startWrite();
            out.write(new byte[]{7, 8});
            file.finishWrite(out);
            FileInputStream in = file.openRead();
            try {
                assertEquals("AtomicFile openRead first", 7, in.read());
                assertEquals("AtomicFile openRead second", 8, in.read());
                assertEquals("AtomicFile openRead eof", -1, in.read());
            } finally {
                in.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testAtomicFileFailWriteDeletesNewFile() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        try {
            FileOutputStream out = file.startWrite();
            out.write(new byte[]{1});
            file.failWrite(out);
            assertFalse("AtomicFile failWrite deletes base", base.exists());
        } finally {
            file.delete();
        }
    }

    public void testAtomicFileFailWriteRestoresPrevious() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        try {
            FileOutputStream first = file.startWrite();
            first.write("old".getBytes("UTF-8"));
            file.finishWrite(first);
            FileOutputStream second = file.startWrite();
            second.write("new".getBytes("UTF-8"));
            file.failWrite(second);
            assertEquals("AtomicFile failWrite restores", "old",
                    new String(file.readFully(), "UTF-8"));
        } finally {
            file.delete();
        }
    }

    public void testAtomicFileDelete() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        FileOutputStream out = file.startWrite();
        out.write(new byte[]{1});
        file.finishWrite(out);
        assertTrue("AtomicFile exists before delete", base.exists());
        file.delete();
        assertFalse("AtomicFile delete removes base", base.exists());
    }

    public void testAtomicFileGetBaseFile() {
        File base = new File("/data/local/tmp/jbrtest-atomic-base.xml");
        AtomicFile file = new AtomicFile(base);
        assertEquals("AtomicFile getBaseFile", base, file.getBaseFile());
    }

    public void testAtomicFileReadFullyMissingThrows() {
        File base = new File("/data/local/tmp/jbrtest-atomic-missing-" + System.nanoTime());
        final AtomicFile file = new AtomicFile(base);
        assertThrows("AtomicFile readFully missing", FileNotFoundException.class,
                new Block() {
                    public void run() throws Throwable {
                        file.readFully();
                    }
                });
    }

    public void testAtomicFileOpenReadMissingThrows() {
        File base = new File("/data/local/tmp/jbrtest-atomic-missing-" + System.nanoTime());
        final AtomicFile file = new AtomicFile(base);
        assertThrows("AtomicFile openRead missing", FileNotFoundException.class,
                new Block() {
                    public void run() throws Throwable {
                        file.openRead();
                    }
                });
    }

    public void testAtomicFileOverwrite() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        try {
            FileOutputStream first = file.startWrite();
            first.write("one".getBytes("UTF-8"));
            file.finishWrite(first);
            FileOutputStream second = file.startWrite();
            second.write("two".getBytes("UTF-8"));
            file.finishWrite(second);
            assertEquals("AtomicFile overwrite", "two", new String(file.readFully(), "UTF-8"));
        } finally {
            file.delete();
        }
    }

    public void testAtomicFileWriteEmpty() throws Exception {
        File base = new File("/data/local/tmp/jbrtest-atomic-" + System.nanoTime() + ".xml");
        AtomicFile file = new AtomicFile(base);
        try {
            FileOutputStream out = file.startWrite();
            file.finishWrite(out);
            assertTrue("AtomicFile empty exists", base.exists());
            assertEquals("AtomicFile empty length", 0, file.readFully().length);
        } finally {
            file.delete();
        }
    }
}
