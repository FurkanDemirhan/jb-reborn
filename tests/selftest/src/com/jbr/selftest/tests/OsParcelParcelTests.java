package com.jbr.selftest.tests;

import android.os.BadParcelableException;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.ArrayMap;
import android.util.Size;
import android.util.SizeF;
import android.util.SparseArray;
import android.util.SparseBooleanArray;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.jbr.selftest.JbrCheck.*;

public class OsParcelParcelTests {
    private interface ParcelAction { void run(Parcel p) throws Throwable; }
    private interface ThrowingRunnable { void run() throws Throwable; }

    private static void withParcel(ParcelAction action) {
        Parcel p = Parcel.obtain();
        try {
            action.run(p);
        } catch (RuntimeException e) {
            throw e;
        } catch (Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        } finally {
            p.recycle();
        }
    }

    private static void expectThrows(String msg, Class<? extends Throwable> expected,
            ThrowingRunnable action) {
        boolean threw = false;
        try {
            action.run();
        } catch (Throwable t) {
            threw = true;
            if (!expected.isInstance(t)) {
                fail(msg + ": expected " + expected.getSimpleName() + " but was " + t);
            }
        }
        if (!threw) {
            fail(msg + ": expected " + expected.getSimpleName());
        }
    }

    private static ClassLoader loader() {
        return OsParcelParcelTests.class.getClassLoader();
    }

    public static class TestParcelable implements Parcelable {
        public int value;
        public String name;

        public TestParcelable() { }

        public TestParcelable(int value, String name) {
            this.value = value;
            this.name = name;
        }

        public int describeContents() {
            return 0;
        }

        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(value);
            dest.writeString(name);
        }

        public static final Parcelable.Creator<TestParcelable> CREATOR =
                new Parcelable.Creator<TestParcelable>() {
            public TestParcelable createFromParcel(Parcel in) {
                TestParcelable t = new TestParcelable();
                t.value = in.readInt();
                t.name = in.readString();
                return t;
            }

            public TestParcelable[] newArray(int size) {
                return new TestParcelable[size];
            }
        };
    }

    public void testIntRoundTrip() {
        withParcel(p -> {
            p.writeInt(42);
            p.setDataPosition(0);
            assertEquals("readInt", 42, p.readInt());
        });
    }

    public void testLongRoundTrip() {
        withParcel(p -> {
            p.writeLong(1234567890123L);
            p.setDataPosition(0);
            assertEquals("readLong", 1234567890123L, p.readLong());
        });
    }

    public void testFloatRoundTrip() {
        withParcel(p -> {
            p.writeFloat(1.5f);
            p.setDataPosition(0);
            assertTrue("readFloat", 1.5f == p.readFloat());
        });
    }

    public void testDoubleRoundTrip() {
        withParcel(p -> {
            p.writeDouble(2.25d);
            p.setDataPosition(0);
            assertEquals("readDouble", 2.25d, p.readDouble(), 0.0d);
        });
    }

    public void testByteRoundTrip() {
        withParcel(p -> {
            p.writeByte((byte) 7);
            p.setDataPosition(0);
            assertEquals("readByte", (byte) 7, p.readByte());
        });
    }

    public void testStringRoundTrip() {
        withParcel(p -> {
            p.writeString("hello");
            p.setDataPosition(0);
            assertEquals("readString", "hello", p.readString());
        });
    }

    public void testStringNullRoundTrip() {
        withParcel(p -> {
            p.writeString(null);
            p.setDataPosition(0);
            assertNull("readString null", p.readString());
        });
    }

    public void testBooleanCompatRoundTrip() {
        withParcel(p -> {
            p.writeBoolean(true);
            p.writeBoolean(false);
            p.setDataPosition(0);
            assertTrue("readBoolean true", p.readBoolean());
            assertFalse("readBoolean false", p.readBoolean());
        });
    }

    public void testSizeRoundTrip() {
        withParcel(p -> {
            p.writeSize(new Size(480, 800));
            p.setDataPosition(0);
            Size s = p.readSize();
            assertEquals("Size width", 480, s.getWidth());
            assertEquals("Size height", 800, s.getHeight());
        });
    }

    public void testSizeFRoundTrip() {
        withParcel(p -> {
            p.writeSizeF(new SizeF(1.5f, 2.5f));
            p.setDataPosition(0);
            SizeF s = p.readSizeF();
            assertTrue("SizeF width", Math.abs(1.5f - s.getWidth()) < 0.0001f);
            assertTrue("SizeF height", Math.abs(2.5f - s.getHeight()) < 0.0001f);
        });
    }

    public void testBooleanArrayRoundTrip() {
        withParcel(p -> {
            p.writeBooleanArray(new boolean[] { true, false });
            p.setDataPosition(0);
            assertTrue("boolean[]", Arrays.equals(new boolean[] { true, false },
                    p.createBooleanArray()));
        });
    }

    public void testBooleanArrayBadLengthThrows() {
        withParcel(p -> {
            p.writeBooleanArray(new boolean[] { true });
            p.setDataPosition(0);
            expectThrows("readBooleanArray length", RuntimeException.class,
                    () -> p.readBooleanArray(new boolean[2]));
        });
    }

    public void testIntArrayRoundTrip() {
        withParcel(p -> {
            p.writeIntArray(new int[] { 1, -2, 3 });
            p.setDataPosition(0);
            assertTrue("int[]", Arrays.equals(new int[] { 1, -2, 3 }, p.createIntArray()));
        });
    }

    public void testByteArrayOffsetLength() {
        withParcel(p -> {
            p.writeByteArray(new byte[] { 1, 2, 3 }, 1, 1);
            p.setDataPosition(0);
            assertTrue("byte[] offset", Arrays.equals(new byte[] { 2 }, p.createByteArray()));
        });
    }

    public void testStringArrayRoundTrip() {
        withParcel(p -> {
            p.writeStringArray(new String[] { "a", null });
            p.setDataPosition(0);
            assertTrue("String[]", Arrays.equals(new String[] { "a", null },
                    p.createStringArray()));
        });
    }

    public void testStringArrayBadLengthThrows() {
        withParcel(p -> {
            p.writeStringArray(new String[] { "a" });
            p.setDataPosition(0);
            expectThrows("readStringArray length", RuntimeException.class,
                    () -> p.readStringArray(new String[2]));
        });
    }

    public void testTypedObjectRoundTrip() {
        withParcel(p -> {
            p.writeTypedObject(new TestParcelable(3, "t"), 0);
            p.setDataPosition(0);
            TestParcelable out = p.readTypedObject(TestParcelable.CREATOR);
            assertEquals("value", 3, out.value);
            assertEquals("name", "t", out.name);
        });
    }

    public void testTypedObjectNull() {
        withParcel(p -> {
            p.writeTypedObject(null, 0);
            p.setDataPosition(0);
            assertNull("readTypedObject null", p.readTypedObject(TestParcelable.CREATOR));
        });
    }

    public void testTypedArrayRoundTripWithNull() {
        withParcel(p -> {
            p.writeTypedArray(new TestParcelable[] { new TestParcelable(1, "a"), null }, 0);
            p.setDataPosition(0);
            TestParcelable[] out = p.createTypedArray(TestParcelable.CREATOR);
            assertEquals("length", 2, out.length);
            assertNotNull("first", out[0]);
            assertNull("second", out[1]);
        });
    }

    public void testReadTypedArrayBadLengthThrows() {
        withParcel(p -> {
            p.writeTypedArray(new TestParcelable[] {
                    new TestParcelable(1, "a"), new TestParcelable(2, "b") }, 0);
            p.setDataPosition(0);
            expectThrows("readTypedArray length", RuntimeException.class,
                    () -> p.readTypedArray(new TestParcelable[1], TestParcelable.CREATOR));
        });
    }

    public void testTypedListRoundTripWithNull() {
        withParcel(p -> {
            List<TestParcelable> in = new ArrayList<TestParcelable>();
            in.add(new TestParcelable(1, "a"));
            in.add(null);
            p.writeTypedList(in);
            p.setDataPosition(0);
            ArrayList<TestParcelable> out = p.createTypedArrayList(TestParcelable.CREATOR);
            assertEquals("size", 2, out.size());
            assertEquals("value", 1, out.get(0).value);
            assertNull("null item", out.get(1));
        });
    }

    public void testTypedListNull() {
        withParcel(p -> {
            p.writeTypedList(null);
            p.setDataPosition(0);
            assertNull("createTypedArrayList null",
                    p.createTypedArrayList(TestParcelable.CREATOR));
        });
    }

    public void testReadTypedListResizes() {
        withParcel(p -> {
            List<TestParcelable> in = new ArrayList<TestParcelable>();
            in.add(new TestParcelable(1, "a"));
            p.writeTypedList(in);
            p.setDataPosition(0);
            List<TestParcelable> out = new ArrayList<TestParcelable>(Arrays.asList(
                    new TestParcelable(9, "x"), new TestParcelable(8, "y"),
                    new TestParcelable(7, "z")));
            p.readTypedList(out, TestParcelable.CREATOR);
            assertEquals("size", 1, out.size());
            assertEquals("value", 1, out.get(0).value);
        });
    }

    public void testTypedArrayMapRoundTrip() {
        withParcel(p -> {
            ArrayMap<String, TestParcelable> m = new ArrayMap<String, TestParcelable>();
            m.put("a", new TestParcelable(1, "x"));
            m.put("b", null);
            p.writeTypedArrayMap(m, 0);
            p.setDataPosition(0);
            ArrayMap<String, TestParcelable> out =
                    p.createTypedArrayMap(TestParcelable.CREATOR);
            assertEquals("size", 2, out.size());
            assertEquals("a", 1, out.get("a").value);
            assertNull("b", out.get("b"));
        });
    }

    public void testTypedSparseArrayRoundTrip() {
        withParcel(p -> {
            SparseArray<TestParcelable> in = new SparseArray<TestParcelable>();
            in.put(5, new TestParcelable(5, "x"));
            in.put(2, null);
            p.writeTypedSparseArray(in, 0);
            p.setDataPosition(0);
            SparseArray<TestParcelable> out =
                    p.createTypedSparseArray(TestParcelable.CREATOR);
            assertEquals("size", 2, out.size());
            assertEquals("5", 5, out.get(5).value);
            assertNull("2", out.get(2));
        });
    }

    public void testParcelableListNullClears() {
        withParcel(p -> {
            List<TestParcelable> list = new ArrayList<TestParcelable>();
            list.add(new TestParcelable(1, "a"));
            p.writeParcelableList(null, 0);
            p.setDataPosition(0);
            List<TestParcelable> out = p.readParcelableList(list, loader());
            assertSame("returns same list", list, out);
            assertEquals("cleared", 0, out.size());
        });
    }

    public void testParcelableListResizes() {
        withParcel(p -> {
            List<TestParcelable> in = new ArrayList<TestParcelable>();
            in.add(new TestParcelable(1, "a"));
            p.writeParcelableList(in, 0);
            p.setDataPosition(0);
            List<TestParcelable> out = new ArrayList<TestParcelable>(Arrays.asList(
                    new TestParcelable(9, "x"), new TestParcelable(8, "y"),
                    new TestParcelable(7, "z")));
            p.readParcelableList(out, loader());
            assertEquals("size", 1, out.size());
            assertEquals("value", 1, out.get(0).value);
        });
    }

    public void testStringListRoundTripWithNull() {
        withParcel(p -> {
            List<String> in = new ArrayList<String>();
            in.add("a");
            in.add(null);
            p.writeStringList(in);
            p.setDataPosition(0);
            ArrayList<String> out = p.createStringArrayList();
            assertEquals("size", 2, out.size());
            assertEquals("a", "a", out.get(0));
            assertNull("null item", out.get(1));
        });
    }

    public void testReadStringListResizes() {
        withParcel(p -> {
            List<String> in = new ArrayList<String>();
            in.add("a");
            p.writeStringList(in);
            p.setDataPosition(0);
            List<String> out = new ArrayList<String>(Arrays.asList("x", "y", "z"));
            p.readStringList(out);
            assertEquals("size", 1, out.size());
            assertEquals("value", "a", out.get(0));
        });
    }

    public void testStrongBinderNull() {
        withParcel(p -> {
            p.writeStrongBinder(null);
            p.setDataPosition(0);
            assertNull("readStrongBinder null", p.readStrongBinder());
        });
    }

    public void testValueNull() {
        withParcel(p -> {
            p.writeValue(null);
            p.setDataPosition(0);
            assertNull("readValue null", p.readValue(loader()));
        });
    }

    public void testValueString() {
        withParcel(p -> {
            p.writeValue("v");
            p.setDataPosition(0);
            assertEquals("readValue String", "v", p.readValue(loader()));
        });
    }

    public void testValueInteger() {
        withParcel(p -> {
            p.writeValue(Integer.valueOf(7));
            p.setDataPosition(0);
            assertEquals("readValue Integer", 7, p.readValue(loader()));
        });
    }

    public void testValueBoolean() {
        withParcel(p -> {
            p.writeValue(Boolean.TRUE);
            p.setDataPosition(0);
            assertEquals("readValue Boolean", Boolean.TRUE, p.readValue(loader()));
        });
    }

    public void testValueCharSequence() {
        withParcel(p -> {
            p.writeValue(new StringBuilder("cs"));
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertEquals("readValue CharSequence", "cs", out.toString());
        });
    }

    public void testValueMap() {
        withParcel(p -> {
            Map<String, Object> m = new HashMap<String, Object>();
            m.put("a", 1);
            p.writeValue(m);
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertTrue("readValue Map", out instanceof Map);
            assertEquals("map value", 1, ((Map) out).get("a"));
        });
    }

    public void testValueList() {
        withParcel(p -> {
            List<Object> l = new ArrayList<Object>();
            l.add("a");
            l.add(1);
            p.writeValue(l);
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertTrue("readValue List", out instanceof ArrayList);
            assertEquals("list size", 2, ((List) out).size());
        });
    }

    public void testValueSparseArray() {
        withParcel(p -> {
            SparseArray<Object> sa = new SparseArray<Object>();
            sa.put(2, "v");
            p.writeValue(sa);
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertTrue("readValue SparseArray", out instanceof SparseArray);
            assertEquals("sparse value", "v", ((SparseArray) out).get(2));
        });
    }

    public void testValueIntArray() {
        withParcel(p -> {
            p.writeValue(new int[] { 1, 2 });
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertTrue("readValue int[]", out instanceof int[]);
            assertTrue("int[] contents", Arrays.equals(new int[] { 1, 2 }, (int[]) out));
        });
    }

    public void testValueParcelable() {
        withParcel(p -> {
            p.writeValue(new TestParcelable(4, "p"));
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertTrue("readValue Parcelable", out instanceof TestParcelable);
            assertEquals("parcelable value", 4, ((TestParcelable) out).value);
        });
    }

    public void testValueBundle() {
        withParcel(p -> {
            Bundle b = new Bundle();
            b.putString("k", "v");
            p.writeValue(b);
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertTrue("readValue Bundle", out instanceof Bundle);
            assertEquals("bundle value", "v", ((Bundle) out).getString("k"));
        });
    }

    public void testValueSerializable() {
        withParcel(p -> {
            p.writeValue(new BigInteger("123"));
            p.setDataPosition(0);
            Object out = p.readValue(loader());
            assertEquals("readValue Serializable", new BigInteger("123"), out);
        });
    }

    public void testValueUnsupportedThrows() {
        withParcel(p -> expectThrows("writeValue unsupported", RuntimeException.class,
                () -> p.writeValue(new Object())));
    }

    public void testMapRoundTrip() {
        withParcel(p -> {
            Map<String, Object> m = new HashMap<String, Object>();
            m.put("s", "v");
            m.put("i", 3);
            p.writeMap(m);
            p.setDataPosition(0);
            HashMap out = p.readHashMap(loader());
            assertEquals("map string", "v", out.get("s"));
            assertEquals("map int", 3, out.get("i"));
        });
    }

    public void testListRoundTrip() {
        withParcel(p -> {
            List<Object> l = new ArrayList<Object>();
            l.add("a");
            l.add(1);
            l.add(null);
            p.writeList(l);
            p.setDataPosition(0);
            ArrayList out = p.readArrayList(loader());
            assertEquals("list size", 3, out.size());
            assertEquals("list string", "a", out.get(0));
            assertNull("list null", out.get(2));
        });
    }

    public void testSparseArrayRoundTrip() {
        withParcel(p -> {
            SparseArray<Object> sa = new SparseArray<Object>();
            sa.put(3, "x");
            sa.put(1, 2);
            p.writeSparseArray(sa);
            p.setDataPosition(0);
            SparseArray out = p.readSparseArray(loader());
            assertEquals("sparse string", "x", out.get(3));
            assertEquals("sparse int", 2, out.get(1));
        });
    }

    public void testSparseBooleanArrayRoundTrip() {
        withParcel(p -> {
            SparseBooleanArray sba = new SparseBooleanArray();
            sba.put(1, true);
            sba.put(5, false);
            p.writeSparseBooleanArray(sba);
            p.setDataPosition(0);
            SparseBooleanArray out = p.readSparseBooleanArray();
            assertTrue("1", out.get(1));
            assertFalse("5", out.get(5));
        });
    }

    public void testMarshallUnmarshall() {
        withParcel(p -> {
            p.writeInt(7);
            p.writeString("m");
            byte[] data = p.marshall();
            Parcel q = Parcel.obtain();
            try {
                q.unmarshall(data, 0, data.length);
                q.setDataPosition(0);
                assertEquals("int", 7, q.readInt());
                assertEquals("string", "m", q.readString());
            } finally {
                q.recycle();
            }
        });
    }

    public void testAppendFrom() {
        withParcel(p2 -> {
            Parcel p1 = Parcel.obtain();
            try {
                p1.writeInt(11);
                p2.writeInt(22);
                p2.appendFrom(p1, 0, p1.dataSize());
                p2.setDataPosition(0);
                assertEquals("first", 22, p2.readInt());
                assertEquals("appended", 11, p2.readInt());
            } finally {
                p1.recycle();
            }
        });
    }

    public void testDataSizePositionAvail() {
        withParcel(p -> {
            p.writeInt(1);
            assertEquals("dataSize", 4, p.dataSize());
            assertEquals("dataPosition", 4, p.dataPosition());
            assertEquals("dataAvail", 0, p.dataAvail());
            p.setDataPosition(0);
            assertEquals("dataAvail after seek", 4, p.dataAvail());
            assertEquals("read", 1, p.readInt());
        });
    }

    public void testWriteNoException() {
        withParcel(p -> {
            p.writeNoException();
            p.setDataPosition(0);
            p.readException();
        });
    }

    public void testExceptionSecurity() {
        withParcel(p -> {
            p.writeException(new SecurityException("sec"));
            p.setDataPosition(0);
            expectThrows("SecurityException", SecurityException.class, () -> p.readException());
        });
    }

    public void testExceptionIllegalArgument() {
        withParcel(p -> {
            p.writeException(new IllegalArgumentException("arg"));
            p.setDataPosition(0);
            expectThrows("IllegalArgumentException", IllegalArgumentException.class,
                    () -> p.readException());
        });
    }

    public void testReadExceptionUnknownCodeThrows() {
        withParcel(p -> expectThrows("unknown exception code", RuntimeException.class,
                () -> p.readException(99, "x")));
    }

    public void testWriteExceptionUnsupportedThrows() {
        withParcel(p -> expectThrows("unsupported exception", RuntimeException.class,
                () -> p.writeException(new RuntimeException("boom"))));
    }

    public void testInterfaceTokenMatches() {
        withParcel(p -> {
            p.writeInterfaceToken("com.example.IFoo");
            p.setDataPosition(0);
            p.enforceInterface("com.example.IFoo");
        });
    }

    public void testInterfaceTokenMismatchThrows() {
        withParcel(p -> {
            p.writeInterfaceToken("com.example.IFoo");
            p.setDataPosition(0);
            expectThrows("enforceInterface mismatch", SecurityException.class,
                    () -> p.enforceInterface("com.example.IBar"));
        });
    }

    public void testStringCreator() {
        withParcel(p -> {
            p.writeString("s");
            p.setDataPosition(0);
            assertEquals("STRING_CREATOR", "s", Parcel.STRING_CREATOR.createFromParcel(p));
        });
    }

    public void testParcelableRoundTrip() {
        withParcel(p -> {
            p.writeParcelable(new TestParcelable(5, "p"), 0);
            p.setDataPosition(0);
            TestParcelable out = p.readParcelable(loader());
            assertNotNull("parcelable", out);
            assertEquals("value", 5, out.value);
            assertEquals("name", "p", out.name);
        });
    }

    public void testParcelableArrayRoundTripWithNull() {
        withParcel(p -> {
            p.writeParcelableArray(new TestParcelable[] { new TestParcelable(1, "a"), null }, 0);
            p.setDataPosition(0);
            Parcelable[] out = p.readParcelableArray(loader());
            assertEquals("length", 2, out.length);
            assertNotNull("first", out[0]);
            assertNull("second", out[1]);
        });
    }

    public void testSerializableString() {
        withParcel(p -> {
            p.writeSerializable("hello");
            p.setDataPosition(0);
            assertEquals("readSerializable", "hello", p.readSerializable());
        });
    }

    public void testSerializableNull() {
        withParcel(p -> {
            p.writeSerializable(null);
            p.setDataPosition(0);
            assertNull("readSerializable null", p.readSerializable());
        });
    }

    public void testBundlePutGetString() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        assertEquals("Bundle.getString", "v", b.getString("k"));
    }

    public void testBundleGetStringDefault() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        assertEquals("existing", "v", b.getString("k", "d"));
        assertEquals("default", "d", b.getString("missing", "d"));
    }

    public void testBundlePutGetInt() {
        Bundle b = new Bundle();
        b.putInt("k", 7);
        assertEquals("Bundle.getInt", 7, b.getInt("k"));
    }

    public void testBundleGetIntDefault() {
        Bundle b = new Bundle();
        assertEquals("default", 9, b.getInt("missing", 9));
    }

    public void testBundlePutGetBoolean() {
        Bundle b = new Bundle();
        b.putBoolean("k", true);
        assertTrue("Bundle.getBoolean", b.getBoolean("k"));
    }

    public void testBundleGetBooleanDefault() {
        Bundle b = new Bundle();
        assertTrue("default", b.getBoolean("missing", true));
    }

    public void testBundlePutGetStringArray() {
        Bundle b = new Bundle();
        b.putStringArray("a", new String[] { "x", null });
        assertTrue("Bundle.getStringArray", Arrays.equals(new String[] { "x", null },
                b.getStringArray("a")));
    }

    public void testBundlePutGetStringArrayList() {
        Bundle b = new Bundle();
        ArrayList<String> l = new ArrayList<String>();
        l.add("x");
        b.putStringArrayList("l", l);
        assertEquals("Bundle.getStringArrayList", "x", b.getStringArrayList("l").get(0));
    }

    public void testBundlePutGetParcelable() {
        Bundle b = new Bundle();
        b.putParcelable("p", new TestParcelable(1, "a"));
        TestParcelable out = b.getParcelable("p");
        assertNotNull("Bundle.getParcelable", out);
        assertEquals("value", 1, out.value);
    }

    public void testBundlePutGetBundle() {
        Bundle inner = new Bundle();
        inner.putString("k", "v");
        Bundle outer = new Bundle();
        outer.putBundle("inner", inner);
        assertEquals("Bundle.getBundle", "v", outer.getBundle("inner").getString("k"));
    }

    public void testBundlePutGetCharSequence() {
        Bundle b = new Bundle();
        b.putCharSequence("c", "text");
        assertEquals("Bundle.getCharSequence", "text", b.getCharSequence("c").toString());
    }

    public void testBundleContainsRemoveClear() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        assertTrue("contains", b.containsKey("k"));
        b.remove("k");
        assertFalse("removed", b.containsKey("k"));
        b.putInt("i", 1);
        b.clear();
        assertTrue("cleared", b.isEmpty());
    }

    public void testBundleSizeEmptyKeySet() {
        Bundle b = new Bundle();
        assertTrue("empty", b.isEmpty());
        assertEquals("size0", 0, b.size());
        b.putString("a", "1");
        b.putInt("b", 2);
        assertEquals("size2", 2, b.size());
        assertTrue("keySet a", b.keySet().contains("a"));
        assertTrue("keySet b", b.keySet().contains("b"));
    }

    public void testBundlePutAll() {
        Bundle a = new Bundle();
        a.putString("k", "v");
        Bundle b = new Bundle();
        b.putInt("i", 1);
        b.putAll(a);
        assertEquals("copied", "v", b.getString("k"));
        assertEquals("own", 1, b.getInt("i"));
    }

    public void testBundleDeepCopyIfAvailable() throws Exception {
        Bundle b = new Bundle();
        b.putString("k", "v");
        java.lang.reflect.Method m;
        try {
            m = Bundle.class.getMethod("deepCopy");
        } catch (NoSuchMethodException e) {
            skip("Bundle.deepCopy not available");
            return;
        }
        Bundle c = (Bundle) m.invoke(b);
        assertTrue("deepCopy returns new Bundle", c != b);
        assertEquals("deepCopy value", "v", c.getString("k"));
        b.putString("k", "changed");
        assertEquals("deepCopy is independent", "v", c.getString("k"));
    }

    public void testBundleParcelRoundTrip() {
        withParcel(p -> {
            Bundle b = new Bundle();
            b.putString("s", "v");
            b.putInt("i", 3);
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = p.readBundle(loader());
            assertNotNull("bundle", out);
            assertEquals("string", "v", out.getString("s"));
            assertEquals("int", 3, out.getInt("i"));
        });
    }

    public void testBundleParcelNull() {
        withParcel(p -> {
            p.writeBundle(null);
            p.setDataPosition(0);
            assertNull("readBundle null", p.readBundle());
        });
    }

    public void testBundleParcelParcelable() {
        withParcel(p -> {
            Bundle b = new Bundle();
            b.putParcelable("p", new TestParcelable(2, "b"));
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = p.readBundle(loader());
            TestParcelable tp = out.getParcelable("p");
            assertNotNull("parcelable", tp);
            assertEquals("value", 2, tp.value);
        });
    }

    public void testBundleParcelNestedBundle() {
        withParcel(p -> {
            Bundle inner = new Bundle();
            inner.putString("k", "v");
            Bundle outer = new Bundle();
            outer.putBundle("inner", inner);
            p.writeBundle(outer);
            p.setDataPosition(0);
            Bundle out = p.readBundle(loader());
            assertEquals("nested", "v", out.getBundle("inner").getString("k"));
        });
    }
}
