package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.SparseArray;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;

public class OsParcelBundleTests {

    // ---------- Bundle basics ----------

    public void testEmptyBundleIsEmpty() {
        Bundle b = new Bundle();
        assertTrue("Bundle empty", b.isEmpty());
        assertEquals("Bundle size", 0L, b.size());
        assertFalse("containsKey on empty", b.containsKey("k"));
        assertTrue("keySet empty", b.keySet().isEmpty());
    }

    public void testEmptyGetterDefaults() {
        Bundle b = new Bundle();
        assertNull("getString default null", b.getString("k"));
        assertEquals("getString explicit default", "d", b.getString("k", "d"));
        assertEquals("getInt default", 7L, b.getInt("k", 7));
        assertEquals("getBoolean default", true, b.getBoolean("k", true));
        assertEquals("getLong default", 9L, b.getLong("k", 9L));
        assertEquals("getFloat default", 1.5d, (double) b.getFloat("k", 1.5f), 0.0d);
        assertEquals("getDouble default", 2.5d, b.getDouble("k", 2.5d), 0.0d);
        assertNull("getStringArray default null", b.getStringArray("k"));
        assertNull("getIntArray default null", b.getIntArray("k"));
        assertNull("getParcelable default null", b.getParcelable("k"));
        assertNull("getSerializable default null", b.getSerializable("k"));
        assertNull("getBundle default null", b.getBundle("k"));
        assertNull("getCharSequence default null", b.getCharSequence("k"));
    }

    public void testPutGetString() {
        Bundle b = new Bundle();
        b.putString("s", "value");
        assertTrue("key present", b.containsKey("s"));
        assertEquals("getString", "value", b.getString("s"));
        assertEquals("getString default ignored", "value", b.getString("s", "d"));
        assertEquals("size after put", 1L, b.size());
    }

    public void testPutGetNullString() {
        Bundle b = new Bundle();
        b.putString("s", null);
        assertTrue("null value keeps key", b.containsKey("s"));
        assertNull("getString of null value", b.getString("s"));
        assertEquals("default for null value", "d", b.getString("s", "d"));
    }

    public void testPutGetInt() {
        Bundle b = new Bundle();
        b.putInt("i", 5);
        assertEquals("getInt", 5L, b.getInt("i"));
        assertEquals("getInt default ignored", 5L, b.getInt("i", 9));
        assertEquals("getInt missing default", 9L, b.getInt("missing", 9));
        b.putInt("neg", -3);
        assertEquals("getInt negative", -3L, b.getInt("neg"));
    }

    public void testPutGetLong() {
        Bundle b = new Bundle();
        b.putLong("l", Long.MAX_VALUE);
        assertEquals("getLong", Long.MAX_VALUE, b.getLong("l"));
        assertEquals("getLong missing default", 4L, b.getLong("missing", 4L));
    }

    public void testPutGetBoolean() {
        Bundle b = new Bundle();
        b.putBoolean("t", true);
        b.putBoolean("f", false);
        assertEquals("getBoolean true", true, b.getBoolean("t"));
        assertEquals("getBoolean false", false, b.getBoolean("f"));
        assertEquals("getBoolean missing default", true, b.getBoolean("missing", true));
    }

    public void testPutGetFloat() {
        Bundle b = new Bundle();
        b.putFloat("f", 1.5f);
        assertEquals("getFloat", 1.5d, (double) b.getFloat("f"), 0.0d);
        assertEquals("getFloat missing default", 2.5d, (double) b.getFloat("missing", 2.5f), 0.0d);
    }

    public void testPutGetDouble() {
        Bundle b = new Bundle();
        b.putDouble("d", -2.25d);
        assertEquals("getDouble", -2.25d, b.getDouble("d"), 0.0d);
        assertEquals("getDouble missing default", 3.5d, b.getDouble("missing", 3.5d), 0.0d);
    }

    public void testPutGetCharSequence() {
        Bundle b = new Bundle();
        b.putCharSequence("c", "cs");
        assertEquals("getCharSequence", "cs", b.getCharSequence("c").toString());
        assertNull("getCharSequence missing", b.getCharSequence("missing"));
    }

    public void testPutGetStringArray() {
        Bundle b = new Bundle();
        b.putStringArray("sa", new String[] {"a", null, "b"});
        String[] out = b.getStringArray("sa");
        assertEquals("StringArray length", 3L, out.length);
        assertEquals("StringArray [0]", "a", out[0]);
        assertNull("StringArray [1]", out[1]);
        assertEquals("StringArray [2]", "b", out[2]);
    }

    public void testPutGetIntArray() {
        Bundle b = new Bundle();
        b.putIntArray("ia", new int[] {1, 2, 3});
        int[] out = b.getIntArray("ia");
        assertEquals("IntArray length", 3L, out.length);
        assertEquals("IntArray [2]", 3L, out[2]);
    }

    public void testPutGetBooleanArray() {
        Bundle b = new Bundle();
        b.putBooleanArray("ba", new boolean[] {true, false});
        boolean[] out = b.getBooleanArray("ba");
        assertTrue("BooleanArray equals", Arrays.equals(new boolean[] {true, false}, out));
    }

    public void testPutGetByteArray() {
        Bundle b = new Bundle();
        b.putByteArray("bya", new byte[] {1, 2, 3});
        byte[] out = b.getByteArray("bya");
        assertTrue("ByteArray equals", Arrays.equals(new byte[] {1, 2, 3}, out));
    }

    public void testPutGetLongArray() {
        Bundle b = new Bundle();
        b.putLongArray("la", new long[] {1L, Long.MAX_VALUE});
        long[] out = b.getLongArray("la");
        assertEquals("LongArray length", 2L, out.length);
        assertEquals("LongArray [1]", Long.MAX_VALUE, out[1]);
    }

    public void testPutGetFloatArray() {
        Bundle b = new Bundle();
        b.putFloatArray("fa", new float[] {1.5f, -2.0f});
        float[] out = b.getFloatArray("fa");
        assertEquals("FloatArray length", 2L, out.length);
        assertEquals("FloatArray [1]", -2.0d, (double) out[1], 0.0d);
    }

    public void testPutGetDoubleArray() {
        Bundle b = new Bundle();
        b.putDoubleArray("da", new double[] {0.5d, -1.25d});
        double[] out = b.getDoubleArray("da");
        assertEquals("DoubleArray length", 2L, out.length);
        assertEquals("DoubleArray [0]", 0.5d, out[0], 0.0d);
    }

    public void testPutGetParcelable() {
        Uri u = Uri.parse("content://jbr/selftest/1");
        Bundle b = new Bundle();
        b.putParcelable("p", u);
        assertSame("same instance before parcel", u, b.getParcelable("p"));
    }

    public void testPutGetParcelableArray() {
        Parcelable[] arr = new Parcelable[] {Uri.parse("content://jbr/a"), Uri.parse("content://jbr/b")};
        Bundle b = new Bundle();
        b.putParcelableArray("pa", arr);
        Parcelable[] out = b.getParcelableArray("pa");
        assertEquals("ParcelableArray length", 2L, out.length);
        assertEquals("ParcelableArray [1]", arr[1], out[1]);
    }

    public void testPutGetParcelableArrayList() {
        ArrayList<Parcelable> list = new ArrayList<Parcelable>();
        list.add(Uri.parse("content://jbr/x"));
        Bundle b = new Bundle();
        b.putParcelableArrayList("pal", list);
        ArrayList<Parcelable> out = b.getParcelableArrayList("pal");
        assertEquals("ParcelableArrayList size", 1L, out.size());
        assertEquals("ParcelableArrayList [0]", list.get(0), out.get(0));
    }

    public void testPutGetStringArrayList() {
        ArrayList<String> list = new ArrayList<String>();
        list.add("a");
        list.add("b");
        Bundle b = new Bundle();
        b.putStringArrayList("sl", list);
        ArrayList<String> out = b.getStringArrayList("sl");
        assertEquals("StringArrayList size", 2L, out.size());
        assertEquals("StringArrayList [1]", "b", out.get(1));
    }

    public void testPutGetIntegerArrayList() {
        ArrayList<Integer> list = new ArrayList<Integer>();
        list.add(Integer.valueOf(7));
        Bundle b = new Bundle();
        b.putIntegerArrayList("il", list);
        ArrayList<Integer> out = b.getIntegerArrayList("il");
        assertEquals("IntegerArrayList size", 1L, out.size());
        assertEquals("IntegerArrayList [0]", Integer.valueOf(7), out.get(0));
    }

    public void testPutGetSerializable() {
        Bundle b = new Bundle();
        b.putSerializable("s", "serial");
        Serializable out = b.getSerializable("s");
        assertEquals("getSerializable", "serial", out);
    }

    public void testPutGetBundle() {
        Bundle inner = new Bundle();
        inner.putInt("i", 1);
        Bundle b = new Bundle();
        b.putBundle("inner", inner);
        Bundle out = b.getBundle("inner");
        assertNotNull("getBundle", out);
        assertEquals("nested int", 1L, out.getInt("i"));
    }

    public void testPutGetSparseParcelableArray() {
        SparseArray<Parcelable> sa = new SparseArray<Parcelable>();
        sa.put(1, Uri.parse("content://jbr/1"));
        Bundle b = new Bundle();
        b.putSparseParcelableArray("sp", sa);
        SparseArray<Parcelable> out = b.getSparseParcelableArray("sp");
        assertEquals("SparseArray size", 1L, out.size());
        assertEquals("SparseArray [1]", sa.get(1), out.get(1));
    }


    public void testClear() {
        Bundle b = new Bundle();
        b.putString("a", "1");
        b.putInt("b", 2);
        b.clear();
        assertTrue("empty after clear", b.isEmpty());
        assertEquals("size after clear", 0L, b.size());
        assertNull("value after clear", b.getString("a"));
    }

    public void testPutAll() {
        Bundle src = new Bundle();
        src.putString("a", "1");
        Bundle dst = new Bundle();
        dst.putInt("n", 2);
        dst.putAll(src);
        assertEquals("putAll string", "1", dst.getString("a"));
        assertEquals("putAll keeps own", 2L, dst.getInt("n"));
        src.putString("a", "changed");
        assertEquals("putAll copies entries", "1", dst.getString("a"));
    }

    public void testCopyConstructor() {
        Bundle src = new Bundle();
        src.putString("s", "v");
        src.putInt("i", 3);
        Bundle copy = new Bundle(src);
        assertEquals("copy string", "v", copy.getString("s"));
        assertEquals("copy int", 3L, copy.getInt("i"));
        assertEquals("copy size", 2L, copy.size());
    }

    public void testClone() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        Bundle c = (Bundle) b.clone();
        assertNotNull("clone", c);
        assertTrue("clone is distinct", b != c);
        assertEquals("clone content", "v", c.getString("k"));
    }

    public void testKeySetIsLive() {
        Bundle b = new Bundle();
        b.putString("a", "1");
        Set<String> keys = b.keySet();
        assertTrue("keySet contains a", keys.contains("a"));
        b.putString("b", "2");
        assertTrue("keySet sees later put", keys.contains("b"));
        b.remove("a");
        assertFalse("keySet sees remove", keys.contains("a"));
    }

    public void testSizeAndOverwrite() {
        Bundle b = new Bundle();
        assertTrue("new bundle empty", b.isEmpty());
        b.putInt("k", 1);
        assertEquals("size one", 1L, b.size());
        assertFalse("not empty", b.isEmpty());
        b.putInt("k", 2);
        assertEquals("overwrite keeps size", 1L, b.size());
        assertEquals("overwrite value", 2L, b.getInt("k"));
        b.putInt("k2", 3);
        assertEquals("size two", 2L, b.size());
    }

    public void testGetBinder() {
        Bundle b = new Bundle();
        Binder binder = new Binder();
        b.putBinder("b", binder);
        assertSame("getBinder same instance", binder, b.getBinder("b"));
        b.putString("s", "not a binder");
        assertNull("getBinder wrong type", b.getBinder("s"));
        b.putBinder("n", null);
        assertNull("getBinder null", b.getBinder("n"));
    }

    public void testEmptySingleton() {
        assertNotNull("Bundle.EMPTY", Bundle.EMPTY);
        assertTrue("Bundle.EMPTY empty", Bundle.EMPTY.isEmpty());
    }

    public void testCapacityConstructor() {
        Bundle b = new Bundle(8);
        assertTrue("capacity bundle empty", b.isEmpty());
        b.putString("k", "v");
        assertEquals("capacity bundle usable", "v", b.getString("k"));
        Bundle z = new Bundle(0);
        assertTrue("zero capacity empty", z.isEmpty());
    }

    public void testClassLoaderConstructor() {
        Bundle b = new Bundle(getClass().getClassLoader());
        assertTrue("loader bundle empty", b.isEmpty());
        b.putInt("i", 1);
        assertEquals("loader bundle usable", 1L, b.getInt("i"));
    }

    // ---------- Bundle through Parcel ----------

    public void testBundleParcelRoundTrip() {
        Bundle b = new Bundle();
        b.putString("s", "str");
        b.putInt("i", 42);
        b.putBoolean("z", true);
        b.putLong("l", 1234567890123L);
        b.putStringArray("sa", new String[] {"a", "b"});
        b.putIntArray("ia", new int[] {1, 2, 3});
        Bundle out = parcelBundle(b);
        assertNotNull("round trip bundle", out);
        assertEquals("round trip string", "str", out.getString("s"));
        assertEquals("round trip int", 42L, out.getInt("i"));
        assertEquals("round trip boolean", true, out.getBoolean("z"));
        assertEquals("round trip long", 1234567890123L, out.getLong("l"));
        assertEquals("round trip string array length", 2L, out.getStringArray("sa").length);
        assertEquals("round trip string array [1]", "b", out.getStringArray("sa")[1]);
        int[] ia = out.getIntArray("ia");
        assertEquals("round trip int array length", 3L, ia.length);
        assertEquals("round trip int array [1]", 2L, ia[1]);
    }

    public void testBundleParcelEmpty() {
        Bundle out = parcelBundle(new Bundle());
        assertNotNull("empty bundle round trip", out);
        assertTrue("empty bundle stays empty", out.isEmpty());
        assertNull("empty bundle no value", out.getString("s"));
    }

    public void testBundleParcelNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(null);
            p.setDataPosition(0);
            assertNull("null bundle round trip", Bundle.CREATOR.createFromParcel(p));
        } finally {
            p.recycle();
        }
    }

    public void testBundleParcelNested() {
        Bundle inner = new Bundle();
        inner.putInt("i", 7);
        Bundle b = new Bundle();
        b.putBundle("in", inner);
        Bundle out = parcelBundle(b);
        Bundle oi = out.getBundle("in");
        assertNotNull("nested bundle", oi);
        assertEquals("nested bundle value", 7L, oi.getInt("i"));
    }

    public void testBundleParcelArrayList() {
        ArrayList<String> list = new ArrayList<String>();
        list.add("x");
        list.add("y");
        Bundle b = new Bundle();
        b.putStringArrayList("sl", list);
        Bundle out = parcelBundle(b);
        ArrayList<String> ol = out.getStringArrayList("sl");
        assertEquals("array list size", 2L, ol.size());
        assertEquals("array list [1]", "y", ol.get(1));
    }

    public void testBundleParcelParcelable() {
        Uri u = Uri.parse("content://jbr/parcel/1");
        Bundle b = new Bundle();
        b.putParcelable("u", u);
        Bundle out = parcelBundle(b);
        assertEquals("parcelable survives", u, out.getParcelable("u"));
    }

    public void testBundleParcelSerializable() {
        Bundle b = new Bundle();
        b.putSerializable("s", "ser");
        Bundle out = parcelBundle(b);
        assertEquals("serializable survives", "ser", out.getSerializable("s"));
    }

    public void testBundleCreatorNewArray() {
        Bundle[] arr = Bundle.CREATOR.newArray(3);
        assertEquals("newArray length", 3L, arr.length);
        assertNull("newArray element", arr[0]);
    }

    public void testBundleWriteValue() {
        Parcel p = Parcel.obtain();
        ClassLoader loader = getClass().getClassLoader();
        try {
            Bundle b = new Bundle();
            b.putString("k", "v");
            p.writeValue(b);
            p.setDataPosition(0);
            Object o = p.readValue(loader);
            assertTrue("value is Bundle", o instanceof Bundle);
            assertEquals("value bundle content", "v", ((Bundle) o).getString("k"));
        } finally {
            p.recycle();
        }
    }

    public void testBundleWriteParcelable() {
        Parcel p = Parcel.obtain();
        ClassLoader loader = getClass().getClassLoader();
        try {
            Bundle b = new Bundle();
            b.putInt("i", 9);
            p.writeParcelable(b, 0);
            p.setDataPosition(0);
            Bundle out = p.readParcelable(loader);
            assertNotNull("writeParcelable bundle", out);
            assertEquals("writeParcelable content", 9L, out.getInt("i"));
        } finally {
            p.recycle();
        }
    }

    // ---------- Parcel primitives ----------

    public void testParcelInt() {
        assertParcelInt(0);
        assertParcelInt(-1);
        assertParcelInt(Integer.MAX_VALUE);
    }

    public void testParcelLong() {
        assertParcelLong(0L);
        assertParcelLong(-1L);
        assertParcelLong(Long.MAX_VALUE);
    }

    public void testParcelFloat() {
        assertParcelFloat(0f);
        assertParcelFloat(1.5f);
        assertParcelFloat(-2.25f);
    }

    public void testParcelDouble() {
        assertParcelDouble(0d);
        assertParcelDouble(1.5d);
        assertParcelDouble(-2.25d);
    }

    public void testParcelString() {
        assertParcelString("jbr");
        assertParcelString("");
        assertParcelString(null);
    }

    public void testParcelIntArray() {
        assertParcelIntArray(new int[] {1, 2, 3});
        assertParcelIntArray(new int[0]);
    }

    public void testParcelStringArray() {
        assertParcelStringArray(new String[] {"a", null, "b"});
    }

    public void testParcelByteArray() {
        assertParcelByteArray(new byte[] {1, 2, 3});
        assertParcelByteArray(null);
    }

    public void testParcelBooleanArray() {
        assertParcelBooleanArray(new boolean[] {true, false});
    }

    public void testParcelOrderAndReposition() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(7);
            p.writeString("seven");
            p.setDataPosition(0);
            assertEquals("first int", 7L, p.readInt());
            assertEquals("then string", "seven", p.readString());
            p.setDataPosition(0);
            assertEquals("reread int", 7L, p.readInt());
        } finally {
            p.recycle();
        }
    }

    public void testParcelDataSize() {
        Parcel p = Parcel.obtain();
        try {
            p.writeString("data");
            assertTrue("dataSize grew", p.dataSize() > 0);
        } finally {
            p.recycle();
        }
    }

    public void testParcelBundle() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = Bundle.CREATOR.createFromParcel(p);
            assertNotNull("parcel bundle", out);
            assertEquals("parcel bundle content", "v", out.getString("k"));
        } finally {
            p.recycle();
        }
    }

    public void testParcelParcelable() {
        Uri u = Uri.parse("content://jbr/parcelable/2");
        Parcel p = Parcel.obtain();
        ClassLoader loader = getClass().getClassLoader();
        try {
            p.writeParcelable(u, 0);
            p.setDataPosition(0);
            Uri out = p.readParcelable(loader);
            assertEquals("parcel parcelable", u, out);
        } finally {
            p.recycle();
        }
    }

    public void testParcelSerializable() {
        ArrayList<String> list = new ArrayList<String>();
        list.add("a");
        list.add("b");
        Parcel p = Parcel.obtain();
        try {
            p.writeSerializable(list);
            p.setDataPosition(0);
            Serializable out = p.readSerializable();
            assertEquals("parcel serializable", list, out);
        } finally {
            p.recycle();
        }
    }

    public void testParcelValue() {
        Parcel p = Parcel.obtain();
        ClassLoader loader = getClass().getClassLoader();
        try {
            p.writeValue("v");
            p.writeValue(Integer.valueOf(3));
            p.setDataPosition(0);
            assertEquals("value string", "v", p.readValue(loader));
            assertEquals("value int", Integer.valueOf(3), p.readValue(loader));
        } finally {
            p.recycle();
        }
    }

    public void testParcelSparseArray() {
        SparseArray<Object> sa = new SparseArray<Object>();
        sa.put(2, "two");
        sa.put(5, Integer.valueOf(5));
        Parcel p = Parcel.obtain();
        ClassLoader loader = getClass().getClassLoader();
        try {
            p.writeSparseArray(sa);
            p.setDataPosition(0);
            SparseArray<Object> out = p.readSparseArray(loader);
            assertEquals("sparse [2]", "two", out.get(2));
            assertEquals("sparse [5]", Integer.valueOf(5), out.get(5));
        } finally {
            p.recycle();
        }
    }

    public void testParcelTypedArray() {
        Bundle b1 = new Bundle();
        b1.putString("k", "v");
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedArray(new Bundle[] {b1}, 0);
            p.setDataPosition(0);
            Bundle[] out = p.createTypedArray(Bundle.CREATOR);
            assertEquals("typed array length", 1L, out.length);
            assertEquals("typed array content", "v", out[0].getString("k"));
        } finally {
            p.recycle();
        }
    }

    public void testParcelParcelableArray() {
        Bundle b1 = new Bundle();
        b1.putString("k", "v1");
        Parcel p = Parcel.obtain();
        ClassLoader loader = getClass().getClassLoader();
        try {
            p.writeParcelableArray(new Bundle[] {b1}, 0);
            p.setDataPosition(0);
            Parcelable[] out = p.readParcelableArray(loader);
            assertEquals("parcelable array length", 1L, out.length);
            assertEquals("parcelable array content", "v1", ((Bundle) out[0]).getString("k"));
        } finally {
            p.recycle();
        }
    }

    // ---------- helpers ----------

    private static Bundle parcelBundle(Bundle in) {
        Parcel p = Parcel.obtain();
        try {
            in.writeToParcel(p, 0);
            p.setDataPosition(0);
            return Bundle.CREATOR.createFromParcel(p);
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelInt(int v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(v);
            p.setDataPosition(0);
            assertEquals("Parcel int " + v, (long) v, p.readInt());
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelLong(long v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeLong(v);
            p.setDataPosition(0);
            assertEquals("Parcel long " + v, v, p.readLong());
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelFloat(float v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeFloat(v);
            p.setDataPosition(0);
            assertEquals("Parcel float " + v, (double) v, (double) p.readFloat(), 0.0d);
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelDouble(double v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeDouble(v);
            p.setDataPosition(0);
            assertEquals("Parcel double " + v, v, p.readDouble(), 0.0d);
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelString(String v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeString(v);
            p.setDataPosition(0);
            String out = p.readString();
            if (v == null) {
                assertNull("Parcel null string", out);
            } else {
                assertEquals("Parcel string " + v, v, out);
            }
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelIntArray(int[] v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeIntArray(v);
            p.setDataPosition(0);
            assertTrue("Parcel int array", Arrays.equals(v, p.createIntArray()));
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelStringArray(String[] v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeStringArray(v);
            p.setDataPosition(0);
            assertTrue("Parcel string array", Arrays.equals(v, p.createStringArray()));
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelByteArray(byte[] v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeByteArray(v);
            p.setDataPosition(0);
            byte[] out = p.createByteArray();
            if (v == null) {
                assertNull("Parcel null byte array", out);
            } else {
                assertTrue("Parcel byte array", Arrays.equals(v, out));
            }
        } finally {
            p.recycle();
        }
    }

    private static void assertParcelBooleanArray(boolean[] v) {
        Parcel p = Parcel.obtain();
        try {
            p.writeBooleanArray(v);
            p.setDataPosition(0);
            assertTrue("Parcel boolean array", Arrays.equals(v, p.createBooleanArray()));
        } finally {
            p.recycle();
        }
    }
}
