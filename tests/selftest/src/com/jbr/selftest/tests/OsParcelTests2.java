package com.jbr.selftest.tests;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.util.SparseArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.jbr.selftest.JbrCheck.*;

/** Self-tests for android.os.Bundle: typed getters, defaults, copy semantics, parcel round trips. */
public class OsParcelTests2 {

    private static final ClassLoader LOADER = OsParcelTests2.class.getClassLoader();

    private static void assertSameContents(String msg, Bundle expected, Bundle actual) {
        assertNotNull(msg + ": actual", actual);
        assertEquals(msg + ": size", expected.size(), actual.size());
        for (String key : expected.keySet()) {
            assertTrue(msg + ": missing key " + key, actual.containsKey(key));
            assertEquals(msg + ": value for " + key, expected.get(key), actual.get(key));
        }
    }

    // ----------------------------------------------------------------- basics

    public void testNewBundleIsEmpty() {
        Bundle b = new Bundle();
        assertTrue("new Bundle isEmpty", b.isEmpty());
        assertEquals("new Bundle size", 0, b.size());
        assertEquals("new Bundle keySet size", 0, b.keySet().size());
    }

    public void testBundleEmptyConstant() {
        assertTrue("Bundle.EMPTY isEmpty", Bundle.EMPTY.isEmpty());
        assertEquals("Bundle.EMPTY size", 0, Bundle.EMPTY.size());
    }

    public void testPutGetString() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        assertEquals("Bundle.getString", "v", b.getString("k"));
    }

    public void testGetStringMissingReturnsNull() {
        assertNull("Bundle.getString of a missing key", new Bundle().getString("missing"));
    }

    public void testGetStringMissingReturnsDefault() {
        assertEquals("Bundle.getString default", "dflt", new Bundle().getString("missing", "dflt"));
    }

    public void testContainsKeyAfterPutNullValue() {
        Bundle b = new Bundle();
        b.putString("k", null);
        assertTrue("Bundle.containsKey after putString(key, null)", b.containsKey("k"));
        assertNull("Bundle.getString of a null value", b.getString("k"));
    }

    public void testPutGetInt() {
        Bundle b = new Bundle();
        b.putInt("i", 42);
        assertEquals("Bundle.getInt", 42, b.getInt("i"));
    }

    public void testGetIntDefaults() {
        Bundle b = new Bundle();
        assertEquals("Bundle.getInt missing", 0, b.getInt("missing"));
        assertEquals("Bundle.getInt missing default", 7, b.getInt("missing", 7));
        b.putInt("i", 3);
        assertEquals("Bundle.getInt present ignores default", 3, b.getInt("i", 7));
    }

    public void testPutGetLong() {
        Bundle b = new Bundle();
        b.putLong("l", 1234567890123L);
        assertEquals("Bundle.getLong", 1234567890123L, b.getLong("l"));
        assertEquals("Bundle.getLong missing default", 5L, b.getLong("missing", 5L));
    }

    public void testPutGetBoolean() {
        Bundle b = new Bundle();
        b.putBoolean("b", true);
        assertTrue("Bundle.getBoolean", b.getBoolean("b"));
        assertFalse("Bundle.getBoolean missing", b.getBoolean("missing"));
        assertTrue("Bundle.getBoolean missing default", b.getBoolean("missing", true));
    }

    public void testPutGetFloat() {
        Bundle b = new Bundle();
        b.putFloat("f", 1.5f);
        assertEquals("Bundle.getFloat", 1.5, b.getFloat("f"), 0.0);
    }

    public void testPutGetDouble() {
        Bundle b = new Bundle();
        b.putDouble("d", 2.5);
        assertEquals("Bundle.getDouble", 2.5, b.getDouble("d"), 0.0);
    }

    public void testPutGetChar() {
        Bundle b = new Bundle();
        b.putChar("c", 'x');
        assertEquals("Bundle.getChar", 'x', b.getChar("c"));
        assertEquals("Bundle.getChar missing default", 'd', b.getChar("missing", 'd'));
    }

    public void testPutGetShort() {
        Bundle b = new Bundle();
        b.putShort("s", (short) 12);
        assertEquals("Bundle.getShort", (short) 12, b.getShort("s"));
    }

    public void testPutGetByte() {
        Bundle b = new Bundle();
        b.putByte("b", (byte) 5);
        assertEquals("Bundle.getByte", (byte) 5, b.getByte("b"));
    }

    public void testPutGetCharSequence() {
        Bundle b = new Bundle();
        b.putCharSequence("cs", "chars");
        CharSequence out = b.getCharSequence("cs");
        assertNotNull("Bundle.getCharSequence", out);
        assertEquals("Bundle.getCharSequence content", "chars", out.toString());
    }

    public void testPutGetStringArray() {
        Bundle b = new Bundle();
        b.putStringArray("sa", new String[] {"a", null});
        String[] out = b.getStringArray("sa");
        assertNotNull("Bundle.getStringArray", out);
        assertTrue("StringArray content", Arrays.equals(new String[] {"a", null}, out));
    }

    public void testPutGetIntArray() {
        Bundle b = new Bundle();
        b.putIntArray("ia", new int[] {1, 2});
        assertTrue("Bundle.getIntArray", Arrays.equals(new int[] {1, 2}, b.getIntArray("ia")));
    }

    public void testPutGetLongArray() {
        Bundle b = new Bundle();
        b.putLongArray("la", new long[] {3L});
        assertTrue("Bundle.getLongArray", Arrays.equals(new long[] {3L}, b.getLongArray("la")));
    }

    public void testPutGetBooleanArray() {
        Bundle b = new Bundle();
        b.putBooleanArray("ba", new boolean[] {true, false});
        assertTrue("Bundle.getBooleanArray", Arrays.equals(new boolean[] {true, false}, b.getBooleanArray("ba")));
    }

    public void testPutGetBundle() {
        Bundle b = new Bundle();
        Bundle child = new Bundle();
        child.putString("inner", "x");
        b.putBundle("child", child);
        Bundle out = b.getBundle("child");
        assertNotNull("Bundle.getBundle", out);
        assertEquals("nested bundle value", "x", out.getString("inner"));
    }

    public void testPutGetParcelable() {
        Bundle b = new Bundle();
        b.putParcelable("p", new OsParcelTests.Item(4));
        OsParcelTests.Item out = b.getParcelable("p");
        assertEquals("Bundle.getParcelable", new OsParcelTests.Item(4), out);
    }

    public void testPutGetSerializable() {
        Bundle b = new Bundle();
        b.putSerializable("ser", new ArrayList<String>(Arrays.asList("s")));
        Object out = b.getSerializable("ser");
        assertEquals("Bundle.getSerializable", new ArrayList<String>(Arrays.asList("s")), out);
    }

    public void testPutGetStringArrayList() {
        Bundle b = new Bundle();
        b.putStringArrayList("sl", new ArrayList<String>(Arrays.asList("a", "b")));
        ArrayList<String> out = b.getStringArrayList("sl");
        assertEquals("Bundle.getStringArrayList", Arrays.asList("a", "b"), out);
    }

    public void testPutGetIntegerArrayList() {
        Bundle b = new Bundle();
        b.putIntegerArrayList("il", new ArrayList<Integer>(Arrays.asList(Integer.valueOf(1))));
        ArrayList<Integer> out = b.getIntegerArrayList("il");
        assertEquals("Bundle.getIntegerArrayList", 1, out.size());
        assertEquals("Bundle.getIntegerArrayList[0]", (Object) Integer.valueOf(1), out.get(0));
    }

    public void testPutGetParcelableArrayList() {
        Bundle b = new Bundle();
        ArrayList<OsParcelTests.Item> in = new ArrayList<OsParcelTests.Item>();
        in.add(new OsParcelTests.Item(8));
        b.putParcelableArrayList("pl", in);
        ArrayList<OsParcelTests.Item> out = b.getParcelableArrayList("pl");
        assertNotNull("Bundle.getParcelableArrayList", out);
        assertEquals("Bundle.getParcelableArrayList[0]", new OsParcelTests.Item(8), out.get(0));
    }

    public void testPutGetSparseParcelableArray() {
        Bundle b = new Bundle();
        SparseArray<OsParcelTests.Item> in = new SparseArray<OsParcelTests.Item>();
        in.put(2, new OsParcelTests.Item(20));
        b.putSparseParcelableArray("sp", in);
        SparseArray<OsParcelTests.Item> out = b.getSparseParcelableArray("sp");
        assertNotNull("Bundle.getSparseParcelableArray", out);
        assertEquals("Bundle.getSparseParcelableArray[2]", new OsParcelTests.Item(20), out.get(2));
    }

    public void testPutBinderGetBinder() {
        Bundle b = new Bundle();
        IBinder binder = new Binder();
        b.putBinder("binder", binder);
        assertSame("Bundle.getBinder after putBinder", binder, b.getBinder("binder"));
    }

    public void testGetBinderOfNonBinderIsNull() {
        Bundle b = new Bundle();
        b.putString("s", "not a binder");
        assertNull("Bundle.getBinder of a String value", b.getBinder("s"));
    }

    public void testGetObject() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        assertEquals("Bundle.get", (Object) "v", b.get("k"));
        assertNull("Bundle.get of a missing key", b.get("missing"));
    }

    public void testPutAll() {
        Bundle source = new Bundle();
        source.putString("a", "1");
        source.putInt("b", 2);
        Bundle target = new Bundle();
        target.putString("keep", "x");
        target.putAll(source);
        assertEquals("putAll keeps existing keys", "x", target.getString("keep"));
        assertEquals("putAll string", "1", target.getString("a"));
        assertEquals("putAll int", 2, target.getInt("b"));
    }

    public void testRemove() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        b.remove("k");
        assertFalse("containsKey after remove", b.containsKey("k"));
        b.remove("missing");
        assertFalse("still absent", b.containsKey("missing"));
    }

    public void testClear() {
        Bundle b = new Bundle();
        b.putString("a", "1");
        b.putInt("b", 2);
        b.clear();
        assertTrue("Bundle.isEmpty after clear", b.isEmpty());
        assertEquals("Bundle.size after clear", 0, b.size());
    }

    public void testSizeAndKeySet() {
        Bundle b = new Bundle();
        b.putString("a", "1");
        b.putInt("b", 2);
        assertEquals("Bundle.size", 2, b.size());
        assertTrue("keySet contains a", b.keySet().contains("a"));
        assertTrue("keySet contains b", b.keySet().contains("b"));
    }

    public void testOverwriteKeepsSingleKey() {
        Bundle b = new Bundle();
        b.putString("k", "first");
        b.putString("k", "second");
        assertEquals("Bundle.size after overwrite", 1, b.size());
        assertEquals("Bundle.getString after overwrite", "second", b.getString("k"));
    }

    // ------------------------------------------------------------ copy semantics

    public void testBundleCopyConstructorIsIndependent() {
        Bundle a = new Bundle();
        a.putString("k", "v");
        Bundle copy = new Bundle(a);
        copy.putString("k", "changed");
        assertEquals("Bundle(Bundle) does not share the map", "v", a.getString("k"));
        assertEquals("Bundle(Bundle) copy sees the change", "changed", copy.getString("k"));
    }

    public void testCloneIsIndependent() {
        Bundle a = new Bundle();
        a.putString("k", "v");
        Bundle copy = (Bundle) a.clone();
        assertSameContents("Bundle.clone contents", a, copy);
        copy.putString("k", "changed");
        assertEquals("Bundle.clone does not share the map", "v", a.getString("k"));
    }

    public void testDeepCopyRetainsContents() {
        Bundle b = new Bundle();
        b.putString("s", "x");
        b.putInt("i", 3);
        Bundle copy = b.deepCopy();
        assertSameContents("Bundle.deepCopy contents", b, copy);
    }

    public void testDeepCopyIsIndependent() {
        Bundle b = new Bundle();
        b.putString("s", "x");
        Bundle copy = b.deepCopy();
        copy.putString("s", "changed");
        assertEquals("Bundle.deepCopy does not share the map", "x", b.getString("s"));
    }

    public void testClassLoader() {
        Bundle b = new Bundle();
        b.setClassLoader(LOADER);
        assertSame("Bundle.getClassLoader after setClassLoader", LOADER, b.getClassLoader());
    }

    // ------------------------------------------------------- parcel round trips

    public void testParcelRoundTripScalars() {
        Bundle b = new Bundle();
        b.putString("s", "hello");
        b.putInt("i", 42);
        b.putBoolean("b", true);
        b.putLong("l", 1234567890123L);
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = p.readBundle(LOADER);
            assertSameContents("Bundle parcel round trip", b, out);
        } finally {
            p.recycle();
        }
    }

    public void testParcelRoundTripStringArray() {
        Bundle b = new Bundle();
        b.putStringArray("sa", new String[] {"a", null, "c"});
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = p.readBundle();
            assertNotNull("readBundle", out);
            String[] sa = out.getStringArray("sa");
            assertNotNull("StringArray survives the bundle round trip", sa);
            assertEquals("StringArray length", 3, sa.length);
            assertEquals("StringArray[0]", "a", sa[0]);
            assertNull("StringArray[1]", sa[1]);
            assertEquals("StringArray[2]", "c", sa[2]);
        } finally {
            p.recycle();
        }
    }

    public void testParcelRoundTripParcelable() {
        Bundle b = new Bundle();
        b.putParcelable("p", new OsParcelTests.Item(6));
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = p.readBundle(LOADER);
            assertNotNull("readBundle", out);
            assertEquals("Parcelable survives the bundle round trip", new OsParcelTests.Item(6), out.getParcelable("p"));
        } finally {
            p.recycle();
        }
    }

    public void testParcelRoundTripNullBundle() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(null);
            p.setDataPosition(0);
            assertNull("readBundle after writing null", p.readBundle(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testParcelCreator() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = Bundle.CREATOR.createFromParcel(p);
            assertNotNull("Bundle.CREATOR.createFromParcel", out);
            assertEquals("Bundle.CREATOR content", "v", out.getString("k"));
            assertEquals("Bundle.CREATOR.newArray", 3, Bundle.CREATOR.newArray(3).length);
        } finally {
            p.recycle();
        }
    }
}
