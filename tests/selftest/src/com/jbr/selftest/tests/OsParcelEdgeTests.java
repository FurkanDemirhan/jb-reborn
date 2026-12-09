package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import android.os.SystemClock;
import android.os.UserHandle;
import android.util.ArrayMap;
import android.util.Size;
import android.util.SizeF;
import android.util.SparseArray;
import android.util.SparseBooleanArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Edge-case self tests for android.os: Parcel, Bundle, UserHandle, SystemClock, Build,
 * Handler/Looper and ParcelFileDescriptor.  Every test asserts the documented Android 10
 * behaviour of the public member under test; nothing here depends on the API level of the ROM.
 */
public class OsParcelEdgeTests {

    // ---------------------------------------------------------------- helpers

    private interface Action {
        void run() throws Exception;
    }

    private static Throwable expectThrows(Class<? extends Throwable> expected, Action action) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (expected.isInstance(thrown)) {
                return thrown;
            }
            AssertionError error = new AssertionError(
                    "expected " + expected.getName() + " but got " + thrown.getClass().getName());
            error.initCause(thrown);
            throw error;
        }
        throw new AssertionError("expected " + expected.getName() + " but nothing was thrown");
    }

    private static final String TMP_DIR = "/data/local/tmp";

    /** Parcelable used by the parcel/bundle tests; loaded by the test class loader. */
    public static class TestParcelable implements Parcelable {
        public final int value;
        public final String name;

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

        public boolean equals(Object o) {
            if (!(o instanceof TestParcelable)) {
                return false;
            }
            TestParcelable other = (TestParcelable) o;
            if (other.value != value) {
                return false;
            }
            return name == null ? other.name == null : name.equals(other.name);
        }

        public int hashCode() {
            return value;
        }

        public String toString() {
            return "TestParcelable{" + value + "," + name + "}";
        }

        public static final Parcelable.Creator<TestParcelable> CREATOR =
                new Parcelable.Creator<TestParcelable>() {
            public TestParcelable createFromParcel(Parcel in) {
                return new TestParcelable(in.readInt(), in.readString());
            }

            public TestParcelable[] newArray(int size) {
                return new TestParcelable[size];
            }
        };
    }

    // ---------------------------------------------------------------- Parcel: buffer state

    public void testParcelObtainRecycleKeepsWorking() {
        Parcel first = Parcel.obtain();
        first.writeInt(11);
        first.recycle();

        Parcel second = Parcel.obtain();
        assertEquals("a recycled parcel comes back empty", 0L, (long) second.dataSize());
        second.writeInt(22);
        second.setDataPosition(0);
        assertEquals("recycled parcel is writable", 22L, (long) second.readInt());
        second.recycle();
    }

    public void testParcelDataSizePositionAndAvail() {
        Parcel p = Parcel.obtain();
        assertEquals("fresh parcel size", 0L, (long) p.dataSize());
        assertEquals("fresh parcel position", 0L, (long) p.dataPosition());
        p.writeInt(1);
        p.writeLong(2L);
        assertEquals("int+long is 12 bytes", 12L, (long) p.dataSize());
        assertEquals("position follows writes", 12L, (long) p.dataPosition());
        assertEquals("nothing available after writes", 0L, (long) p.dataAvail());
        p.setDataPosition(4);
        assertEquals("avail after rewind", 8L, (long) p.dataAvail());
        assertEquals("read long after rewind", 2L, p.readLong());
        p.recycle();
    }

    public void testParcelSetDataPositionAllowsReread() {
        Parcel p = Parcel.obtain();
        p.writeString("again");
        for (int i = 0; i < 3; i++) {
            p.setDataPosition(0);
            assertEquals("string re-read " + i, "again", p.readString());
        }
        p.recycle();
    }

    public void testParcelSetDataSizeTruncates() {
        Parcel p = Parcel.obtain();
        p.writeInt(1);
        p.writeInt(2);
        p.setDataSize(4);
        assertEquals("size after truncation", 4L, (long) p.dataSize());
        p.setDataPosition(0);
        assertEquals("first int survives", 1L, (long) p.readInt());
        assertEquals("no data left", 0L, (long) p.dataAvail());
        p.recycle();
    }

    public void testParcelSetDataCapacityGrows() {
        Parcel p = Parcel.obtain();
        p.setDataCapacity(1024);
        assertTrue("capacity grew to at least 1024", p.dataCapacity() >= 1024);
        assertEquals("capacity change does not add data", 0L, (long) p.dataSize());
        p.writeInt(5);
        p.setDataPosition(0);
        assertEquals("value after capacity change", 5L, (long) p.readInt());
        p.recycle();
    }

    public void testParcelMarshallUnmarshall() {
        Parcel p = Parcel.obtain();
        p.writeInt(-9);
        p.writeString("marshalled");
        byte[] raw = p.marshall();
        assertNotNull("marshalled bytes", raw);
        assertTrue("marshalled bytes not empty", raw.length > 0);

        Parcel q = Parcel.obtain();
        q.unmarshall(raw, 0, raw.length);
        q.setDataPosition(0);
        assertEquals("int after unmarshall", -9L, (long) q.readInt());
        assertEquals("string after unmarshall", "marshalled", q.readString());
        p.recycle();
        q.recycle();
    }

    public void testParcelAppendFrom() {
        Parcel source = Parcel.obtain();
        source.writeInt(7);
        source.writeString("appended");

        Parcel target = Parcel.obtain();
        target.writeInt(99);
        int start = target.dataSize();
        target.appendFrom(source, 0, source.dataSize());
        target.setDataPosition(start);
        assertEquals("appended int", 7L, (long) target.readInt());
        assertEquals("appended string", "appended", target.readString());
        source.recycle();
        target.recycle();
    }

    // ---------------------------------------------------------------- Parcel: primitives

    public void testParcelIntBoundaries() {
        int[] values = { 0, 1, -1, Integer.MIN_VALUE, Integer.MAX_VALUE };
        Parcel p = Parcel.obtain();
        for (int i = 0; i < values.length; i++) {
            p.writeInt(values[i]);
        }
        p.setDataPosition(0);
        for (int i = 0; i < values.length; i++) {
            assertEquals("int boundary " + values[i], (long) values[i], (long) p.readInt());
        }
        p.recycle();
    }

    public void testParcelLongBoundaries() {
        long[] values = { 0L, -1L, 1L, Long.MIN_VALUE, Long.MAX_VALUE };
        Parcel p = Parcel.obtain();
        for (int i = 0; i < values.length; i++) {
            p.writeLong(values[i]);
        }
        p.setDataPosition(0);
        for (int i = 0; i < values.length; i++) {
            assertEquals("long boundary " + values[i], values[i], p.readLong());
        }
        p.recycle();
    }

    public void testParcelFloatBitPatterns() {
        float[] values = { 0.0f, -0.0f, 1.5f, -1.5f, Float.MIN_VALUE, Float.MAX_VALUE,
                Float.NaN, Float.NEGATIVE_INFINITY };
        Parcel p = Parcel.obtain();
        for (int i = 0; i < values.length; i++) {
            p.writeFloat(values[i]);
        }
        p.setDataPosition(0);
        for (int i = 0; i < values.length; i++) {
            assertEquals("float bits at index " + i,
                    (long) Float.floatToIntBits(values[i]),
                    (long) Float.floatToIntBits(p.readFloat()));
        }
        p.recycle();
    }

    public void testParcelDoubleBitPatterns() {
        double[] values = { 0.0d, -0.0d, 2.5d, -2.5d, Double.MIN_VALUE, Double.MAX_VALUE,
                Double.NaN, Double.POSITIVE_INFINITY };
        Parcel p = Parcel.obtain();
        for (int i = 0; i < values.length; i++) {
            p.writeDouble(values[i]);
        }
        p.setDataPosition(0);
        for (int i = 0; i < values.length; i++) {
            assertEquals("double bits at index " + i,
                    Double.doubleToLongBits(values[i]),
                    Double.doubleToLongBits(p.readDouble()));
        }
        p.recycle();
    }

    public void testParcelStringNullEmptyUnicode() {
        String unicode = "h\u00e9llo \u4e16\u754c \ud83d\ude00";
        Parcel p = Parcel.obtain();
        p.writeString(null);
        p.writeString("");
        p.writeString(unicode);
        p.setDataPosition(0);
        assertNull("null string roundtrip", p.readString());
        assertEquals("empty string roundtrip", "", p.readString());
        assertEquals("unicode string roundtrip", unicode, p.readString());
        p.recycle();
    }

    public void testParcelByteFromInt() {
        Parcel p = Parcel.obtain();
        p.writeInt(0xFF);
        p.writeInt(0x1234);
        p.setDataPosition(0);
        assertEquals("low byte of 0xFF", -1L, (long) p.readByte());
        assertEquals("low byte of 0x1234", 0x34L, (long) p.readByte());
        p.recycle();
    }

    public void testParcelBooleanRoundTrip() {
        Parcel p = Parcel.obtain();
        p.writeBoolean(true);
        p.writeBoolean(false);
        p.setDataPosition(0);
        assertTrue("true roundtrip", p.readBoolean());
        assertFalse("false roundtrip", p.readBoolean());
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: primitive arrays

    public void testParcelByteArray() {
        byte[] src = { 0, 1, -1, 127, -128 };
        Parcel p = Parcel.obtain();
        p.writeByteArray(src);
        p.setDataPosition(0);
        byte[] out = p.createByteArray();
        assertTrue("byte array roundtrip", Arrays.equals(src, out));
        p.recycle();
    }

    public void testParcelByteArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeByteArray(null);
        p.setDataPosition(0);
        assertNull("null byte array", p.createByteArray());
        p.recycle();
    }

    public void testParcelByteArrayOffsetLength() {
        Parcel p = Parcel.obtain();
        p.writeByteArray(new byte[] { 10, 20, 30, 40 }, 1, 2);
        p.setDataPosition(0);
        byte[] out = p.createByteArray();
        assertEquals("sliced byte array length", 2L, (long) out.length);
        assertEquals("sliced byte 0", 20L, (long) out[0]);
        assertEquals("sliced byte 1", 30L, (long) out[1]);
        p.recycle();
    }

    public void testParcelBooleanArrayRoundTrip() {
        boolean[] src = { true, false, true };
        Parcel p = Parcel.obtain();
        p.writeBooleanArray(src);
        p.setDataPosition(0);
        boolean[] out = p.createBooleanArray();
        assertTrue("boolean array roundtrip", Arrays.equals(src, out));
        p.recycle();
    }

    public void testParcelBooleanArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeBooleanArray(null);
        p.setDataPosition(0);
        assertNull("null boolean array", p.createBooleanArray());
        p.recycle();
    }

    public void testParcelBooleanArrayEmpty() {
        Parcel p = Parcel.obtain();
        p.writeBooleanArray(new boolean[0]);
        p.setDataPosition(0);
        boolean[] out = p.createBooleanArray();
        assertNotNull("empty boolean array is not null", out);
        assertEquals("empty boolean array length", 0L, (long) out.length);
        p.recycle();
    }

    public void testParcelReadBooleanArrayLengthMismatch() {
        final Parcel p = Parcel.obtain();
        p.writeBooleanArray(new boolean[] { true, false, true });
        p.setDataPosition(0);
        expectThrows(RuntimeException.class, new Action() {
            public void run() {
                p.readBooleanArray(new boolean[2]);
            }
        });
        p.recycle();
    }

    public void testParcelIntArray() {
        int[] src = { 0, -1, Integer.MAX_VALUE };
        Parcel p = Parcel.obtain();
        p.writeIntArray(src);
        p.setDataPosition(0);
        int[] out = p.createIntArray();
        assertTrue("int array roundtrip", Arrays.equals(src, out));

        p.setDataPosition(0);
        int[] into = new int[src.length];
        p.readIntArray(into);
        assertTrue("readIntArray into existing", Arrays.equals(src, into));
        p.recycle();
    }

    public void testParcelIntArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeIntArray(null);
        p.setDataPosition(0);
        assertNull("null int array", p.createIntArray());
        p.recycle();
    }

    public void testParcelCharArray() {
        char[] src = { 'a', '\u0000', '\uffff' };
        Parcel p = Parcel.obtain();
        p.writeCharArray(src);
        p.setDataPosition(0);
        char[] out = p.createCharArray();
        assertTrue("char array roundtrip", Arrays.equals(src, out));
        p.recycle();
    }

    public void testParcelLongArray() {
        long[] src = { Long.MIN_VALUE, 0L, Long.MAX_VALUE };
        Parcel p = Parcel.obtain();
        p.writeLongArray(src);
        p.setDataPosition(0);
        long[] out = p.createLongArray();
        assertTrue("long array roundtrip", Arrays.equals(src, out));
        p.recycle();
    }

    public void testParcelFloatArray() {
        float[] src = { 0.0f, -0.0f, Float.NaN };
        Parcel p = Parcel.obtain();
        p.writeFloatArray(src);
        p.setDataPosition(0);
        float[] out = p.createFloatArray();
        assertEquals("float array length", 3L, (long) out.length);
        assertEquals("float array 0", (long) Float.floatToIntBits(src[0]),
                (long) Float.floatToIntBits(out[0]));
        assertEquals("float array 1", (long) Float.floatToIntBits(src[1]),
                (long) Float.floatToIntBits(out[1]));
        assertTrue("float array NaN", Float.isNaN(out[2]));
        p.recycle();
    }

    public void testParcelDoubleArray() {
        double[] src = { 1.25d, -1.25d };
        Parcel p = Parcel.obtain();
        p.writeDoubleArray(src);
        p.setDataPosition(0);
        double[] out = p.createDoubleArray();
        assertTrue("double array roundtrip", Arrays.equals(src, out));
        p.recycle();
    }

    public void testParcelStringArray() {
        String[] src = { "a", null, "" };
        Parcel p = Parcel.obtain();
        p.writeStringArray(src);
        p.setDataPosition(0);
        String[] out = p.createStringArray();
        assertTrue("string array roundtrip", Arrays.equals(src, out));
        p.recycle();
    }

    public void testParcelStringArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeStringArray(null);
        p.setDataPosition(0);
        assertNull("null string array", p.createStringArray());
        p.recycle();
    }

    public void testParcelReadIntArrayLengthMismatch() {
        final Parcel p = Parcel.obtain();
        p.writeIntArray(new int[] { 1, 2 });
        p.setDataPosition(0);
        expectThrows(RuntimeException.class, new Action() {
            public void run() {
                p.readIntArray(new int[3]);
            }
        });
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: sparse containers

    public void testParcelSparseBooleanArray() {
        SparseBooleanArray src = new SparseBooleanArray();
        src.put(1, true);
        src.put(5, false);
        src.put(100, true);
        Parcel p = Parcel.obtain();
        p.writeSparseBooleanArray(src);
        p.setDataPosition(0);
        SparseBooleanArray out = p.readSparseBooleanArray();
        assertNotNull("sparse boolean array", out);
        assertEquals("sparse boolean size", 3L, (long) out.size());
        assertTrue("sparse boolean 1", out.get(1));
        assertFalse("sparse boolean 5", out.get(5));
        assertTrue("sparse boolean 100", out.get(100));
        assertTrue("sparse boolean default", out.get(7, true));
        p.recycle();
    }

    public void testParcelSparseBooleanArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeSparseBooleanArray(null);
        p.setDataPosition(0);
        assertNull("null sparse boolean array", p.readSparseBooleanArray());
        p.recycle();
    }

    public void testParcelSparseArray() {
        SparseArray<Object> src = new SparseArray<Object>();
        src.put(10, "ten");
        src.put(20, Integer.valueOf(20));
        Parcel p = Parcel.obtain();
        p.writeSparseArray(src);
        p.setDataPosition(0);
        SparseArray<Object> out = (SparseArray<Object>) p.readSparseArray(null);
        assertNotNull("sparse array", out);
        assertEquals("sparse array size", 2L, (long) out.size());
        assertEquals("sparse array string", "ten", out.get(10));
        assertEquals("sparse array int", (Object) Integer.valueOf(20), out.get(20));
        p.recycle();
    }

    public void testParcelSparseArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeSparseArray(null);
        p.setDataPosition(0);
        assertNull("null sparse array", p.readSparseArray(null));
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: untyped containers

    public void testParcelListRoundTrip() {
        List<Object> src = new ArrayList<Object>();
        src.add("a");
        src.add(Integer.valueOf(2));
        src.add(null);
        Parcel p = Parcel.obtain();
        p.writeList(src);
        p.setDataPosition(0);
        ArrayList<Object> out = (ArrayList<Object>) p.readArrayList(null);
        assertEquals("list size", 3L, (long) out.size());
        assertEquals("list element 0", "a", out.get(0));
        assertEquals("list element 1", (Object) Integer.valueOf(2), out.get(1));
        assertNull("list element 2", out.get(2));
        p.recycle();
    }

    public void testParcelListNull() {
        Parcel p = Parcel.obtain();
        p.writeList(null);
        p.setDataPosition(0);
        assertNull("null list", p.readArrayList(null));
        p.recycle();
    }

    public void testParcelMapRoundTrip() {
        Map<String, Object> src = new HashMap<String, Object>();
        src.put("k1", "v1");
        src.put("k2", Integer.valueOf(7));
        Parcel p = Parcel.obtain();
        p.writeMap(src);
        p.setDataPosition(0);
        HashMap<String, Object> out = p.readHashMap(null);
        assertEquals("map size", 2L, (long) out.size());
        assertEquals("map value 1", "v1", out.get("k1"));
        assertEquals("map value 2", (Object) Integer.valueOf(7), out.get("k2"));
        p.recycle();
    }

    public void testParcelMapNull() {
        Parcel p = Parcel.obtain();
        p.writeMap(null);
        p.setDataPosition(0);
        assertNull("null map", p.readHashMap(null));
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: writeValue

    public void testParcelWriteValueScalars() {
        Object[] values = { null, "str", Integer.valueOf(7), Long.valueOf(8L),
                Float.valueOf(1.5f), Double.valueOf(2.5d), Boolean.TRUE, Boolean.FALSE,
                Short.valueOf((short) 3), Byte.valueOf((byte) 4) };
        Parcel p = Parcel.obtain();
        for (int i = 0; i < values.length; i++) {
            p.writeValue(values[i]);
        }
        p.setDataPosition(0);
        for (int i = 0; i < values.length; i++) {
            assertEquals("writeValue/readValue index " + i, values[i], p.readValue(null));
        }
        p.recycle();
    }

    public void testParcelWriteValueArrays() {
        Parcel p = Parcel.obtain();
        p.writeValue(new int[] { 1, 2, 3 });
        p.writeValue(new long[] { Long.MIN_VALUE });
        p.writeValue(new String[] { "a", null });
        p.writeValue(new boolean[] { true, false });
        p.writeValue(new byte[] { 1, 2 });
        p.setDataPosition(0);
        assertTrue("int[] value", Arrays.equals(new int[] { 1, 2, 3 }, (int[]) p.readValue(null)));
        assertTrue("long[] value", Arrays.equals(new long[] { Long.MIN_VALUE },
                (long[]) p.readValue(null)));
        assertTrue("String[] value", Arrays.equals(new String[] { "a", null },
                (String[]) p.readValue(null)));
        assertTrue("boolean[] value", Arrays.equals(new boolean[] { true, false },
                (boolean[]) p.readValue(null)));
        assertTrue("byte[] value", Arrays.equals(new byte[] { 1, 2 }, (byte[]) p.readValue(null)));
        p.recycle();
    }

    public void testParcelWriteValueList() {
        List<Object> src = new ArrayList<Object>();
        src.add("x");
        src.add(Integer.valueOf(1));
        Parcel p = Parcel.obtain();
        p.writeValue(src);
        p.setDataPosition(0);
        Object out = p.readValue(null);
        assertTrue("list value type", out instanceof ArrayList);
        assertEquals("list value contents", (Object) src, out);
        p.recycle();
    }

    public void testParcelWriteValueMap() {
        Map<String, Object> src = new HashMap<String, Object>();
        src.put("a", "b");
        Parcel p = Parcel.obtain();
        p.writeValue(src);
        p.setDataPosition(0);
        Object out = p.readValue(null);
        assertTrue("map value type", out instanceof HashMap);
        assertEquals("map value contents", (Object) src, out);
        p.recycle();
    }

    public void testParcelWriteValueSparseArray() {
        SparseArray<Object> src = new SparseArray<Object>();
        src.put(3, "three");
        Parcel p = Parcel.obtain();
        p.writeValue(src);
        p.setDataPosition(0);
        Object out = p.readValue(null);
        assertTrue("sparse array value type", out instanceof SparseArray);
        SparseArray<?> sparse = (SparseArray<?>) out;
        assertEquals("sparse array value size", 1L, (long) sparse.size());
        assertEquals("sparse array value element", "three", sparse.get(3));
        p.recycle();
    }

    public void testParcelWriteValueBundle() {
        Bundle src = new Bundle();
        src.putString("s", "in bundle");
        Parcel p = Parcel.obtain();
        p.writeValue(src);
        p.setDataPosition(0);
        Object out = p.readValue(getClass().getClassLoader());
        assertTrue("bundle value type", out instanceof Bundle);
        assertEquals("bundle value contents", "in bundle", ((Bundle) out).getString("s"));
        p.recycle();
    }

    public void testParcelWriteValueParcelable() {
        TestParcelable src = new TestParcelable(31, "thirty-one");
        Parcel p = Parcel.obtain();
        p.writeValue(src);
        p.setDataPosition(0);
        Object out = p.readValue(getClass().getClassLoader());
        assertTrue("parcelable value type", out instanceof TestParcelable);
        assertEquals("parcelable value contents", (Object) src, out);
        p.recycle();
    }

    public void testParcelWriteValueRejectsUnknown() {
        final Parcel p = Parcel.obtain();
        expectThrows(RuntimeException.class, new Action() {
            public void run() {
                p.writeValue(new Object());
            }
        });
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: bundle/serializable/parcelable

    public void testParcelBundleRoundTrip() {
        Bundle src = new Bundle();
        src.putString("s", "txt");
        src.putInt("i", -3);
        src.putLong("l", Long.MIN_VALUE);
        src.putBoolean("b", true);
        src.putDouble("d", 0.25d);
        src.putFloat("f", -1.5f);
        src.putStringArray("sa", new String[] { "a", null, "" });
        src.putIntArray("ia", new int[] { 0, -1, Integer.MAX_VALUE });

        Parcel p = Parcel.obtain();
        p.writeBundle(src);
        p.setDataPosition(0);
        Bundle out = p.readBundle(getClass().getClassLoader());
        assertNotNull("bundle roundtrip", out);
        assertEquals("bundle string", "txt", out.getString("s"));
        assertEquals("bundle int", -3L, (long) out.getInt("i"));
        assertEquals("bundle long", Long.MIN_VALUE, out.getLong("l"));
        assertTrue("bundle boolean", out.getBoolean("b"));
        assertEquals("bundle double", 0.25d, out.getDouble("d"), 0.0d);
        assertEquals("bundle float", -1.5f, out.getFloat("f"), 0.0f);
        assertTrue("bundle string array", Arrays.equals(new String[] { "a", null, "" },
                out.getStringArray("sa")));
        assertTrue("bundle int array", Arrays.equals(new int[] { 0, -1, Integer.MAX_VALUE },
                out.getIntArray("ia")));
        assertEquals("bundle keys preserved", (Object) src.keySet(), (Object) out.keySet());
        p.recycle();
    }

    public void testParcelBundleNull() {
        Parcel p = Parcel.obtain();
        p.writeBundle(null);
        p.setDataPosition(0);
        assertNull("null bundle", p.readBundle());
        p.recycle();
    }

    public void testParcelBundleEmpty() {
        Parcel p = Parcel.obtain();
        p.writeBundle(new Bundle());
        p.setDataPosition(0);
        Bundle out = p.readBundle();
        assertNotNull("empty bundle roundtrip", out);
        assertTrue("empty bundle stays empty", out.isEmpty());
        p.recycle();
    }

    public void testParcelSerializable() {
        ArrayList<String> src = new ArrayList<String>(Arrays.asList("a", "b"));
        Parcel p = Parcel.obtain();
        p.writeSerializable(src);
        p.setDataPosition(0);
        Object out = p.readSerializable();
        assertEquals("serializable roundtrip", (Object) src, out);
        p.recycle();
    }

    public void testParcelSerializableNull() {
        Parcel p = Parcel.obtain();
        p.writeSerializable(null);
        p.setDataPosition(0);
        assertNull("null serializable", p.readSerializable());
        p.recycle();
    }

    public void testParcelParcelable() {
        TestParcelable src = new TestParcelable(7, "seven");
        Parcel p = Parcel.obtain();
        p.writeParcelable(src, 0);
        p.setDataPosition(0);
        Parcelable out = p.readParcelable(getClass().getClassLoader());
        assertEquals("parcelable roundtrip", (Object) src, out);
        p.recycle();
    }

    public void testParcelParcelableNull() {
        Parcel p = Parcel.obtain();
        p.writeParcelable(null, 0);
        p.setDataPosition(0);
        assertNull("null parcelable", p.readParcelable(getClass().getClassLoader()));
        p.recycle();
    }

    public void testParcelParcelableArray() {
        TestParcelable[] src = { new TestParcelable(1, "a"), null, new TestParcelable(2, null) };
        Parcel p = Parcel.obtain();
        p.writeParcelableArray(src, 0);
        p.setDataPosition(0);
        Parcelable[] out = p.readParcelableArray(getClass().getClassLoader());
        assertEquals("parcelable array length", 3L, (long) out.length);
        assertEquals("parcelable array 0", (Object) src[0], out[0]);
        assertNull("parcelable array 1", out[1]);
        assertEquals("parcelable array 2", (Object) src[2], out[2]);
        p.recycle();
    }

    public void testParcelParcelableArrayNull() {
        Parcel p = Parcel.obtain();
        p.writeParcelableArray(null, 0);
        p.setDataPosition(0);
        assertNull("null parcelable array", p.readParcelableArray(getClass().getClassLoader()));
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: typed objects

    public void testParcelTypedList() {
        ArrayList<TestParcelable> src = new ArrayList<TestParcelable>();
        src.add(new TestParcelable(1, "one"));
        src.add(null);
        src.add(new TestParcelable(3, null));
        Parcel p = Parcel.obtain();
        p.writeTypedList(src);
        p.setDataPosition(0);
        ArrayList<TestParcelable> out = p.createTypedArrayList(TestParcelable.CREATOR);
        assertNotNull("typed list", out);
        assertEquals("typed list size", 3L, (long) out.size());
        assertEquals("typed list 0", (Object) src.get(0), out.get(0));
        assertNull("typed list 1", out.get(1));
        assertEquals("typed list 2", (Object) src.get(2), out.get(2));
        p.recycle();
    }

    public void testParcelTypedListNull() {
        Parcel p = Parcel.obtain();
        p.writeTypedList(null);
        p.setDataPosition(0);
        assertNull("null typed list", p.createTypedArrayList(TestParcelable.CREATOR));
        p.recycle();
    }

    public void testParcelReadTypedListReusesExisting() {
        ArrayList<TestParcelable> src = new ArrayList<TestParcelable>();
        src.add(new TestParcelable(1, "one"));
        src.add(null);
        Parcel p = Parcel.obtain();
        p.writeTypedList(src);
        p.setDataPosition(0);
        ArrayList<TestParcelable> target = new ArrayList<TestParcelable>();
        target.add(new TestParcelable(99, "old"));
        target.add(new TestParcelable(98, "older"));
        target.add(new TestParcelable(97, "oldest"));
        p.readTypedList(target, TestParcelable.CREATOR);
        assertEquals("existing list trimmed to written size", 2L, (long) target.size());
        assertEquals("existing list element 0", (Object) src.get(0), target.get(0));
        assertNull("existing list element 1", target.get(1));
        p.recycle();
    }

    public void testParcelTypedArray() {
        TestParcelable[] src = { new TestParcelable(1, "a"), null, new TestParcelable(3, "c") };
        Parcel p = Parcel.obtain();
        p.writeTypedArray(src, 0);
        p.setDataPosition(0);
        TestParcelable[] out = p.createTypedArray(TestParcelable.CREATOR);
        assertEquals("typed array length", 3L, (long) out.length);
        assertEquals("typed array 0", (Object) src[0], out[0]);
        assertNull("typed array 1", out[1]);
        assertEquals("typed array 2", (Object) src[2], out[2]);
        p.recycle();
    }

    public void testParcelReadTypedArrayLengthMismatch() {
        final Parcel p = Parcel.obtain();
        p.writeTypedArray(new TestParcelable[] { new TestParcelable(1, "a") }, 0);
        p.setDataPosition(0);
        expectThrows(RuntimeException.class, new Action() {
            public void run() {
                p.readTypedArray(new TestParcelable[2], TestParcelable.CREATOR);
            }
        });
        p.recycle();
    }

    public void testParcelTypedObject() {
        Parcel p = Parcel.obtain();
        p.writeTypedObject(new TestParcelable(5, "five"), 0);
        p.writeTypedObject(null, 0);
        p.setDataPosition(0);
        assertEquals("typed object", (Object) new TestParcelable(5, "five"),
                p.readTypedObject(TestParcelable.CREATOR));
        assertNull("typed object null", p.readTypedObject(TestParcelable.CREATOR));
        p.recycle();
    }

    public void testParcelTypedSparseArray() {
        SparseArray<TestParcelable> src = new SparseArray<TestParcelable>();
        src.put(3, new TestParcelable(3, "three"));
        src.put(9, new TestParcelable(9, null));
        Parcel p = Parcel.obtain();
        p.writeTypedSparseArray(src, 0);
        p.setDataPosition(0);
        SparseArray<TestParcelable> out = p.createTypedSparseArray(TestParcelable.CREATOR);
        assertNotNull("typed sparse array", out);
        assertEquals("typed sparse array size", 2L, (long) out.size());
        assertEquals("typed sparse array 3", (Object) src.get(3), out.get(3));
        assertEquals("typed sparse array 9", (Object) src.get(9), out.get(9));
        p.recycle();
    }

    public void testParcelTypedArrayMap() {
        ArrayMap<String, TestParcelable> src = new ArrayMap<String, TestParcelable>();
        src.put("one", new TestParcelable(1, "one"));
        src.put("two", new TestParcelable(2, null));
        Parcel p = Parcel.obtain();
        p.writeTypedArrayMap(src, 0);
        p.setDataPosition(0);
        ArrayMap<String, TestParcelable> out = p.createTypedArrayMap(TestParcelable.CREATOR);
        assertNotNull("typed array map", out);
        assertEquals("typed array map size", 2L, (long) out.size());
        assertEquals("typed array map one", (Object) src.get("one"), out.get("one"));
        assertEquals("typed array map two", (Object) src.get("two"), out.get("two"));
        p.recycle();
    }

    public void testParcelParcelableList() {
        ArrayList<TestParcelable> src = new ArrayList<TestParcelable>();
        src.add(new TestParcelable(1, "one"));
        src.add(null);
        Parcel p = Parcel.obtain();
        p.writeParcelableList(src, 0);
        p.setDataPosition(0);
        ArrayList<TestParcelable> target = new ArrayList<TestParcelable>();
        List<TestParcelable> out = p.readParcelableList(target, getClass().getClassLoader());
        assertSame("readParcelableList returns the given list", target, out);
        assertEquals("parcelable list size", 2L, (long) out.size());
        assertEquals("parcelable list 0", (Object) src.get(0), out.get(0));
        assertNull("parcelable list 1", out.get(1));
        p.recycle();
    }

    public void testParcelParcelableListNullClears() {
        Parcel p = Parcel.obtain();
        p.writeParcelableList(null, 0);
        p.setDataPosition(0);
        ArrayList<TestParcelable> target = new ArrayList<TestParcelable>();
        target.add(new TestParcelable(1, "kept"));
        List<TestParcelable> out = p.readParcelableList(target, null);
        assertTrue("null parcelable list clears the target", out.isEmpty());
        p.recycle();
    }

    public void testParcelSize() {
        Parcel p = Parcel.obtain();
        p.writeSize(new Size(480, 800));
        p.setDataPosition(0);
        Size out = p.readSize();
        assertNotNull("size", out);
        assertEquals("size width", 480L, (long) out.getWidth());
        assertEquals("size height", 800L, (long) out.getHeight());
        p.recycle();
    }

    public void testParcelSizeF() {
        Parcel p = Parcel.obtain();
        p.writeSizeF(new SizeF(1.5f, -2.25f));
        p.setDataPosition(0);
        SizeF out = p.readSizeF();
        assertNotNull("sizeF", out);
        assertEquals("sizeF width", 1.5d, (double) out.getWidth(), 0.0d);
        assertEquals("sizeF height", -2.25d, (double) out.getHeight(), 0.0d);
        p.recycle();
    }

    // ---------------------------------------------------------------- Parcel: binder, fd, interface, exceptions

    public void testParcelStrongBinderNull() {
        Parcel p = Parcel.obtain();
        p.writeStrongBinder(null);
        p.setDataPosition(0);
        assertNull("null binder", p.readStrongBinder());
        p.recycle();
    }

    public void testParcelStrongBinderLocal() {
        IBinder binder = new Binder();
        Parcel p = Parcel.obtain();
        p.writeStrongBinder(binder);
        p.setDataPosition(0);
        IBinder out = p.readStrongBinder();
        assertNotNull("local binder", out);
        assertSame("local binder is the same object", binder, out);
        p.recycle();
    }

    public void testParcelFileDescriptorRoundTrip() throws IOException {
        Parcel p = Parcel.obtain();
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            p.writeFileDescriptor(pipe[1].getFileDescriptor());
            assertTrue("parcel reports a file descriptor", p.hasFileDescriptors());
            p.setDataPosition(0);
            ParcelFileDescriptor read = p.readFileDescriptor();
            assertNotNull("read file descriptor", read);
            assertTrue("read fd is valid", read.getFd() >= 0);
            read.close();
        } finally {
            p.recycle();
            pipe[0].close();
            pipe[1].close();
        }
    }

    public void testParcelInterfaceToken() {
        Parcel p = Parcel.obtain();
        p.writeInterfaceToken("com.example.IFoo");
        p.setDataPosition(0);
        p.enforceInterface("com.example.IFoo");
        p.recycle();
    }

    public void testParcelInterfaceTokenMismatch() {
        final Parcel p = Parcel.obtain();
        p.writeInterfaceToken("com.example.IFoo");
        p.setDataPosition(0);
        expectThrows(SecurityException.class, new Action() {
            public void run() {
                p.enforceInterface("com.example.IBar");
            }
        });
        p.recycle();
    }

    public void testParcelWriteException() {
        Parcel p = Parcel.obtain();
        p.writeException(new IllegalArgumentException("bad arg"));
        p.setDataPosition(0);
        Throwable thrown = expectThrows(IllegalArgumentException.class, new Action() {
            public void run() throws Exception {
                // no-op placeholder; real call below uses p
            }
        });
        fail("unreachable: " + thrown);
    }

    public void testParcelWriteExceptionRoundTrip() {
        final Parcel p = Parcel.obtain();
        p.writeException(new IllegalArgumentException("bad arg"));
        p.setDataPosition(0);
        Throwable thrown = expectThrows(IllegalArgumentException.class, new Action() {
            public void run() {
                p.readException();
            }
        });
        assertEquals("exception message roundtrip", "bad arg", thrown.getMessage());
        p.recycle();
    }

    public void testParcelWriteNoException() {
        Parcel p = Parcel.obtain();
        p.writeNoException();
        p.writeInt(5);
        p.setDataPosition(0);
        p.readException();
        assertEquals("value after the no-exception header", 5L, (long) p.readInt());
        p.recycle();
    }

    public void testParcelReadExceptionUnknownCode() {
        final Parcel p = Parcel.obtain();
        p.writeInt(-77);
        p.writeString("boom");
        p.setDataPosition(0);
        expectThrows(RuntimeException.class, new Action() {
            public void run() {
                p.readException();
            }
        });
        p.recycle();
    }

    public void testParcelWriteExceptionUnsupportedChecked() {
        final Parcel p = Parcel.obtain();
        expectThrows(RuntimeException.class, new Action() {
            public void run() {
                p.writeException(new Exception("checked"));
            }
        });
        p.recycle();
    }

    // ---------------------------------------------------------------- Bundle

    public void testBundleEmptyByDefault() {
        Bundle b = new Bundle();
        assertTrue("new bundle isEmpty", b.isEmpty());
        assertEquals("new bundle size", 0L, (long) b.size());
        assertTrue("new bundle keySet empty", b.keySet().isEmpty());
    }

    public void testBundleGetDefaults() {
        Bundle b = new Bundle();
        assertNull("missing string is null", b.getString("k"));
        assertEquals("missing string default", "d", b.getString("k", "d"));
        assertEquals("missing int is 0", 0L, (long) b.getInt("k"));
        assertEquals("missing int default", 7L, (long) b.getInt("k", 7));
        assertFalse("missing boolean is false", b.getBoolean("k"));
        assertTrue("missing boolean default", b.getBoolean("k", true));
        assertEquals("missing long is 0", 0L, b.getLong("k"));
        assertEquals("missing double is 0", 0.0d, b.getDouble("k"), 0.0d);
        assertEquals("missing float is 0", 0.0f, b.getFloat("k"), 0.0f);
        assertNull("missing string array", b.getStringArray("k"));
        assertNull("missing int array", b.getIntArray("k"));
        assertNull("missing parcelable", b.getParcelable("k"));
        assertNull("missing char sequence", b.getCharSequence("k"));
    }

    public void testBundlePutGetTyped() {
        Bundle b = new Bundle();
        b.putString("s", "text");
        b.putInt("i", -5);
        b.putLong("l", 1L << 40);
        b.putBoolean("z", true);
        b.putDouble("d", 2.5d);
        b.putFloat("f", 0.5f);
        assertEquals("string getter", "text", b.getString("s"));
        assertEquals("int getter", -5L, (long) b.getInt("i"));
        assertEquals("long getter", 1L << 40, b.getLong("l"));
        assertTrue("boolean getter", b.getBoolean("z"));
        assertEquals("double getter", 2.5d, b.getDouble("d"), 0.0d);
        assertEquals("float getter", 0.5f, b.getFloat("f"), 0.0f);
    }

    public void testBundleContainsKeyAndSize() {
        Bundle b = new Bundle();
        assertFalse("empty bundle has no key", b.containsKey("s"));
        b.putString("s", "v");
        assertTrue("bundle has key", b.containsKey("s"));
        assertEquals("size counts keys", 1L, (long) b.size());
        b.putString("s", "w");
        assertEquals("re-put does not grow size", 1L, (long) b.size());
        assertEquals("re-put overwrites", "w", b.getString("s"));
    }


    public void testBundleClear() {
        Bundle b = new Bundle();
        b.putString("a", "1");
        b.putInt("b", 2);
        b.clear();
        assertTrue("clear empties the bundle", b.isEmpty());
        assertEquals("clear resets size", 0L, (long) b.size());
    }

    public void testBundlePutAll() {
        Bundle extra = new Bundle();
        extra.putString("x", "1");
        Bundle b = new Bundle();
        b.putInt("y", 2);
        b.putAll(extra);
        assertEquals("putAll string", "1", b.getString("x"));
        assertEquals("putAll keeps existing", 2L, (long) b.getInt("y"));
        assertEquals("putAll size", 2L, (long) b.size());
    }

    public void testBundleKeySet() {
        Bundle b = new Bundle();
        b.putString("a", "1");
        b.putString("b", "2");
        Set<String> keys = b.keySet();
        assertEquals("keySet size", 2L, (long) keys.size());
        assertTrue("keySet has a", keys.contains("a"));
        assertTrue("keySet has b", keys.contains("b"));
    }

    public void testBundleCloneIsIndependent() {
        Bundle b = new Bundle();
        b.putString("k", "v");
        Bundle clone = (Bundle) b.clone();
        assertTrue("clone is a new instance", clone != b);
        assertEquals("clone keeps contents", "v", clone.getString("k"));
        clone.putString("k", "changed");
        assertEquals("clone edit does not touch the original", "v", b.getString("k"));
    }

    public void testBundleCopyConstructor() {
        Bundle src = new Bundle();
        src.putString("k", "v");
        Bundle copy = new Bundle(src);
        assertEquals("copy keeps contents", "v", copy.getString("k"));
        copy.putString("k", "other");
        assertEquals("copy edit does not touch the source", "v", src.getString("k"));
    }

    public void testBundleEmptyIsImmutable() {
        expectThrows(UnsupportedOperationException.class, new Action() {
            public void run() {
                Bundle.EMPTY.putString("k", "v");
            }
        });
    }

    public void testBundleDeepCopyKeepsContents() {
        Bundle src = new Bundle();
        src.putString("s", "value");
        src.putInt("i", 7);
        Bundle copy = src.deepCopy();
        assertNotNull("deepCopy result", copy);
        assertEquals("deepCopy string", "value", copy.getString("s"));
        assertEquals("deepCopy int", 7L, (long) copy.getInt("i"));
    }

    public void testBundleDeepCopyIsANewInstance() {
        Bundle src = new Bundle();
        src.putString("s", "value");
        Bundle copy = src.deepCopy();
        assertTrue("Bundle.deepCopy must return a new Bundle", copy != src);
        copy.putString("s", "changed");
        assertEquals("deepCopy edit does not touch the original", "value", src.getString("s"));
    }

    public void testBundleParcelRoundTrip() {
        Bundle src = new Bundle();
        src.putString("s", "txt");
        src.putInt("i", -3);
        src.putLong("l", Long.MAX_VALUE);
        src.putBoolean("b", false);
        src.putDouble("d", -0.5d);
        src.putFloat("f", 3.25f);
        src.putStringArray("sa", new String[] { "x", null });
        src.putIntArray("ia", new int[] { 1, 2, 3 });
        src.putStringArrayList("sl", new ArrayList<String>(Arrays.asList("p", "q")));
        src.putCharSequence("cs", "charseq");

        Parcel p = Parcel.obtain();
        p.writeBundle(src);
        p.setDataPosition(0);
        Bundle out = p.readBundle(getClass().getClassLoader());
        assertNotNull("bundle parcel roundtrip", out);
        assertEquals("bundle parcel string", "txt", out.getString("s"));
        assertEquals("bundle parcel int", -3L, (long) out.getInt("i"));
        assertEquals("bundle parcel long", Long.MAX_VALUE, out.getLong("l"));
        assertFalse("bundle parcel boolean", out.getBoolean("b"));
        assertEquals("bundle parcel double", -0.5d, out.getDouble("d"), 0.0d);
        assertEquals("bundle parcel float", 3.25f, out.getFloat("f"), 0.0f);
        assertTrue("bundle parcel string array", Arrays.equals(new String[] { "x", null },
                out.getStringArray("sa")));
        assertTrue("bundle parcel int array", Arrays.equals(new int[] { 1, 2, 3 },
                out.getIntArray("ia")));
        assertEquals("bundle parcel string list", (Object) Arrays.asList("p", "q"),
                (Object) out.getStringArrayList("sl"));
        assertEquals("bundle parcel char sequence", "charseq",
                out.getCharSequence("cs").toString());
        p.recycle();
    }

    public void testBundleParcelRoundTripNull() {
        Parcel p = Parcel.obtain();
        p.writeBundle(null);
        p.setDataPosition(0);
        assertNull("null bundle parcel roundtrip", p.readBundle());
        p.recycle();
    }

    public void testBundleStringArrayList() {
        Bundle b = new Bundle();
        ArrayList<String> list = new ArrayList<String>();
        list.add("one");
        list.add(null);
        b.putStringArrayList("l", list);
        assertEquals("string array list", (Object) list, (Object) b.getStringArrayList("l"));
    }

    public void testBundleParcelableValue() {
        Bundle b = new Bundle();
        TestParcelable value = new TestParcelable(11, "eleven");
        b.putParcelable("p", value);
        Parcel p = Parcel.obtain();
        p.writeBundle(b);
        p.setDataPosition(0);
        Bundle out = p.readBundle(getClass().getClassLoader());
        Parcelable got = out.getParcelable("p");
        assertTrue("bundle parcelable type", got instanceof TestParcelable);
        assertEquals("bundle parcelable value", (Object) value, got);
        p.recycle();
    }

    public void testBundleSerializableValue() {
        Bundle b = new Bundle();
        ArrayList<String> value = new ArrayList<String>(Arrays.asList("a", "b"));
        b.putSerializable("s", value);
        Parcel p = Parcel.obtain();
        p.writeBundle(b);
        p.setDataPosition(0);
        Bundle out = p.readBundle(getClass().getClassLoader());
        assertEquals("bundle serializable value", (Object) value,
                (Object) out.getSerializable("s"));
        p.recycle();
    }

    public void testBundleBinder() {
        Bundle b = new Bundle();
        b.putBinder("n", null);
        assertNull("null binder in bundle", b.getBinder("n"));
        IBinder binder = new Binder();
        b.putBinder("b", binder);
        assertSame("binder in bundle", binder, b.getBinder("b"));
    }

    public void testBundleGetBinderOnNonBinderKey() {
        Bundle b = new Bundle();
        b.putString("s", "not a binder");
        assertNull("getBinder on a string key", b.getBinder("s"));
        assertNull("getBinder on a missing key", b.getBinder("missing"));
    }
    // ---------------------------------------------------------------- UserHandle

    public void testUserHandleGetUserId() {
        assertEquals("uid 0 is user 0", 0L, (long) UserHandle.getUserId(0));
        assertEquals("app uid 10123 is user 0", 0L, (long) UserHandle.getUserId(10123));
        assertEquals("second user", 2L,
                (long) UserHandle.getUserId(2 * UserHandle.PER_USER_RANGE + 10123));
        assertEquals("negative uid truncates toward zero", 0L, (long) UserHandle.getUserId(-1));
    }

    public void testUserHandleGetUserHandleForUid() {
        assertEquals("system uid handle", 0L,
                (long) UserHandle.getUserHandleForUid(0).getIdentifier());
        assertEquals("app uid handle", 0L,
                (long) UserHandle.getUserHandleForUid(10123).getIdentifier());
        assertEquals("third user handle", 3L,
                (long) UserHandle.getUserHandleForUid(3 * UserHandle.PER_USER_RANGE + 10050)
                        .getIdentifier());
    }

    public void testUserHandleGetUidAndAppId() {
        assertEquals("getUid composes user and app",
                (long) (2 * UserHandle.PER_USER_RANGE + 10050),
                (long) UserHandle.getUid(2, 10050));
        assertEquals("getAppId strips the user", 10050L,
                (long) UserHandle.getAppId(2 * UserHandle.PER_USER_RANGE + 10050));
    }

    public void testUserHandleEqualsAndHashCode() {
        UserHandle five = new UserHandle(5);
        UserHandle otherFive = new UserHandle(5);
        UserHandle six = new UserHandle(6);
        assertTrue("equal handles", five.equals(otherFive));
        assertFalse("different handles", five.equals(six));
        assertFalse("handle is not equal to null", five.equals(null));
        assertFalse("handle is not equal to a string", five.equals("5"));
        assertEquals("hashCode is the handle", 5L, (long) five.hashCode());
    }

    public void testUserHandleParcelHelper() {
        Parcel p = Parcel.obtain();
        UserHandle.writeToParcel(null, p);
        UserHandle.writeToParcel(new UserHandle(7), p);
        p.setDataPosition(0);
        assertNull("null user handle roundtrip", UserHandle.readFromParcel(p));
        UserHandle out = UserHandle.readFromParcel(p);
        assertNotNull("user handle roundtrip", out);
        assertEquals("user handle identifier", 7L, (long) out.getIdentifier());
        p.recycle();
    }

    public void testUserHandleCreator() {
        Parcel p = Parcel.obtain();
        new UserHandle(42).writeToParcel(p, 0);
        p.setDataPosition(0);
        UserHandle out = UserHandle.CREATOR.createFromParcel(p);
        assertEquals("CREATOR identifier", 42L, (long) out.getIdentifier());
        UserHandle[] array = UserHandle.CREATOR.newArray(3);
        assertEquals("CREATOR newArray length", 3L, (long) array.length);
        assertNull("CREATOR newArray elements are null", array[0]);
        p.recycle();
    }

    public void testUserHandleIsSameUserAndApp() {
        int uidA = 10050;
        int uidB = 10050;
        int uidOtherApp = 10060;
        int uidOtherUser = UserHandle.PER_USER_RANGE + 10050;
        assertTrue("same user", UserHandle.isSameUser(uidA, uidB));
        assertTrue("same user across a different app", UserHandle.isSameUser(uidA, uidOtherApp));
        assertFalse("different user", UserHandle.isSameUser(uidA, uidOtherUser));
        assertTrue("same app", UserHandle.isSameApp(uidA, uidB));
        assertFalse("different app", UserHandle.isSameApp(uidA, uidOtherApp));
        assertTrue("same app in another user", UserHandle.isSameApp(uidA, uidOtherUser));
    }

    // ---------------------------------------------------------------- SystemClock

    public void testSystemClockUptimeMonotonic() throws Exception {
        long first = SystemClock.uptimeMillis();
        Thread.sleep(20);
        long second = SystemClock.uptimeMillis();
        assertTrue("uptime is non-negative", first >= 0);
        assertTrue("uptime never goes backwards", second >= first);
    }

    public void testSystemClockSleepAdvancesUptime() {
        long before = SystemClock.uptimeMillis();
        SystemClock.sleep(60);
        long after = SystemClock.uptimeMillis();
        assertTrue("SystemClock.sleep advances uptime by at least 50ms", after - before >= 50);
    }

    public void testSystemClockElapsedRealtime() {
        long elapsed = SystemClock.elapsedRealtime();
        long uptime = SystemClock.uptimeMillis();
        assertTrue("elapsedRealtime is non-negative", elapsed >= 0);
        assertTrue("elapsedRealtime is at least uptime", elapsed >= uptime);
    }


    public void testSystemClockThreadTime() {
        long before = SystemClock.currentThreadTimeMillis();
        long busy = 0;
        for (int i = 0; i < 20000; i++) {
            busy += i;
        }
        long after = SystemClock.currentThreadTimeMillis();
        assertTrue("thread time is non-negative", before >= 0);
        assertTrue("thread time never goes backwards", after >= before);
        assertTrue("busy loop did something", busy > 0);
    }

    // ---------------------------------------------------------------- Build

    public void testBuildVersionShape() {
        assertTrue("SDK_INT is positive", Build.VERSION.SDK_INT > 0);
        assertTrue("SDK_INT is not CUR_DEVELOPMENT",
                Build.VERSION.SDK_INT != Build.VERSION_CODES.CUR_DEVELOPMENT);
        assertNotNull("VERSION.RELEASE", Build.VERSION.RELEASE);
        assertNotNull("VERSION.CODENAME", Build.VERSION.CODENAME);
        assertNotNull("VERSION.INCREMENTAL", Build.VERSION.INCREMENTAL);
    }

    public void testBuildIdentityFields() {
        assertNotNull("Build.ID", Build.ID);
        assertNotNull("Build.DISPLAY", Build.DISPLAY);
        assertNotNull("Build.PRODUCT", Build.PRODUCT);
        assertNotNull("Build.DEVICE", Build.DEVICE);
        assertNotNull("Build.BOARD", Build.BOARD);
        assertNotNull("Build.MANUFACTURER", Build.MANUFACTURER);
        assertNotNull("Build.MODEL", Build.MODEL);
        assertNotNull("Build.FINGERPRINT", Build.FINGERPRINT);
        assertNotNull("Build.TYPE", Build.TYPE);
        assertNotNull("Build.TAGS", Build.TAGS);
        assertNotNull("Build.HARDWARE", Build.HARDWARE);
    }

    public void testBuildVersionCodes() {
        assertEquals("JELLY_BEAN_MR1 code", 17L, (long) Build.VERSION_CODES.JELLY_BEAN_MR1);
        assertTrue("CUR_DEVELOPMENT is larger than any release",
                Build.VERSION_CODES.CUR_DEVELOPMENT > Build.VERSION_CODES.JELLY_BEAN_MR1);
        assertTrue("BASE is the smallest code",
                Build.VERSION_CODES.BASE < Build.VERSION_CODES.JELLY_BEAN);
        assertTrue("release codes increase",
                Build.VERSION_CODES.GINGERBREAD < Build.VERSION_CODES.HONEYCOMB
                        && Build.VERSION_CODES.HONEYCOMB < Build.VERSION_CODES.ICE_CREAM_SANDWICH
                        && Build.VERSION_CODES.ICE_CREAM_SANDWICH < Build.VERSION_CODES.JELLY_BEAN);
    }

    // ---------------------------------------------------------------- Looper / Handler

    public void testLooperPreparePostAndQuitOnCurrentThread() {
        Looper.prepare();
        final Looper looper = Looper.myLooper();
        assertNotNull("Looper.myLooper after prepare", looper);
        final int[] runs = new int[1];
        Handler handler = new Handler();
        assertTrue("post accepted", handler.post(new Runnable() {
            public void run() {
                runs[0]++;
            }
        }));
        assertTrue("quit post accepted", handler.post(new Runnable() {
            public void run() {
                looper.quit();
            }
        }));
        Looper.loop();
        assertEquals("one posted runnable ran before quit", 1L, (long) runs[0]);
    }

    public void testHandlerThreadRunsPostedRunnable() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-handler");
        thread.start();
        final Looper looper = thread.getLooper();
        assertNotNull("handler thread looper", looper);
        try {
            final CountDownLatch latch = new CountDownLatch(1);
            final int[] seen = new int[1];
            Handler handler = new Handler(looper);
            assertTrue("runnable accepted", handler.post(new Runnable() {
                public void run() {
                    seen[0] = 42;
                    latch.countDown();
                }
            }));
            assertTrue("posted runnable ran within 5s", latch.await(5, TimeUnit.SECONDS));
            assertEquals("runnable ran on the handler thread", 42L, (long) seen[0]);
        } finally {
            looper.quit();
            thread.join(5000);
        }
    }

    public void testHandlerPostDelayedOrdering() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-delayed");
        thread.start();
        final Looper looper = thread.getLooper();
        try {
            final StringBuilder order = new StringBuilder();
            final CountDownLatch latch = new CountDownLatch(1);
            Handler handler = new Handler(looper);
            handler.postDelayed(new Runnable() {
                public void run() {
                    order.append("A");
                }
            }, 0);
            handler.postDelayed(new Runnable() {
                public void run() {
                    order.append("B");
                }
            }, 30);
            handler.postDelayed(new Runnable() {
                public void run() {
                    latch.countDown();
                }
            }, 60);
            assertTrue("delayed messages finished within 5s", latch.await(5, TimeUnit.SECONDS));
            assertEquals("delayed messages run in due order", "AB", order.toString());
        } finally {
            looper.quit();
            thread.join(5000);
        }
    }

    public void testHandlerRemoveCallbacks() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-remove");
        thread.start();
        final Looper looper = thread.getLooper();
        try {
            final boolean[] ran = new boolean[1];
            final CountDownLatch latch = new CountDownLatch(1);
            Handler handler = new Handler(looper);
            Runnable removed = new Runnable() {
                public void run() {
                    ran[0] = true;
                }
            };
            handler.postDelayed(removed, 100);
            handler.removeCallbacks(removed);
            handler.postDelayed(new Runnable() {
                public void run() {
                    latch.countDown();
                }
            }, 150);
            assertTrue("sentinel ran within 5s", latch.await(5, TimeUnit.SECONDS));
            assertFalse("removed callback did not run", ran[0]);
        } finally {
            looper.quit();
            thread.join(5000);
        }
    }

    public void testHandlerHasMessages() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-has");
        thread.start();
        final Looper looper = thread.getLooper();
        try {
            Handler handler = new Handler(looper);
            Message message = handler.obtainMessage(7);
            handler.sendMessageDelayed(message, 100);
            assertTrue("handler has queued message 7", handler.hasMessages(7));
            assertFalse("handler has no message 8", handler.hasMessages(8));
            handler.removeMessages(7);
            assertFalse("message 7 removed", handler.hasMessages(7));
        } finally {
            looper.quit();
            thread.join(5000);
        }
    }

    public void testHandlerPostAtFrontOfQueue() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-front");
        thread.start();
        final Looper looper = thread.getLooper();
        try {
            final StringBuilder order = new StringBuilder();
            final CountDownLatch latch = new CountDownLatch(1);
            Handler handler = new Handler(looper);
            handler.postDelayed(new Runnable() {
                public void run() {
                    order.append("late");
                }
            }, 50);
            handler.postAtFrontOfQueue(new Runnable() {
                public void run() {
                    order.append("front");
                }
            });
            handler.postDelayed(new Runnable() {
                public void run() {
                    latch.countDown();
                }
            }, 100);
            assertTrue("queue drained within 5s", latch.await(5, TimeUnit.SECONDS));
            assertEquals("front of queue runs first", "frontlate", order.toString());
        } finally {
            looper.quit();
            thread.join(5000);
        }
    }

    public void testMessageFields() {
        Message message = Message.obtain();
        try {
            message.what = 3;
            message.arg1 = -1;
            message.arg2 = 7;
            message.obj = "payload";
            assertEquals("message what", 3L, (long) message.what);
            assertEquals("message arg1", -1L, (long) message.arg1);
            assertEquals("message arg2", 7L, (long) message.arg2);
            assertEquals("message obj", "payload", message.obj);
        } finally {
            message.recycle();
        }
    }

    // ---------------------------------------------------------------- ParcelFileDescriptor

    public void testPipeWriteRead() throws IOException {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        FileInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);
        FileOutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]);
        try {
            byte[] sent = { 1, 2, 3, 4, 5, 6, 7 };
            out.write(sent);
            out.flush();
            byte[] received = new byte[sent.length];
            int off = 0;
            while (off < received.length) {
                int n = in.read(received, off, received.length - off);
                if (n < 0) {
                    break;
                }
                off += n;
            }
            assertEquals("all pipe bytes received", (long) sent.length, (long) off);
            assertTrue("pipe bytes equal", Arrays.equals(sent, received));
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    public void testPipeGetStatSize() throws IOException {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            assertEquals("a pipe is not a regular file", -1L, pipe[0].getStatSize());
        } finally {
            pipe[0].close();
            pipe[1].close();
        }
    }

    public void testSocketPairWriteRead() throws IOException {
        ParcelFileDescriptor[] pair = ParcelFileDescriptor.createSocketPair();
        FileInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(pair[0]);
        FileOutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(pair[1]);
        try {
            byte[] sent = { 9, 8, 7, 6 };
            out.write(sent);
            out.flush();
            byte[] received = new byte[sent.length];
            int off = 0;
            while (off < received.length) {
                int n = in.read(received, off, received.length - off);
                if (n < 0) {
                    break;
                }
                off += n;
            }
            assertEquals("all socket pair bytes received", (long) sent.length, (long) off);
            assertTrue("socket pair bytes equal", Arrays.equals(sent, received));
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    public void testPfdCloseThenGetFdThrows() throws IOException {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        final ParcelFileDescriptor read = pipe[0];
        try {
            assertTrue("fd before close", read.getFd() >= 0);
            read.close();
            expectThrows(IllegalStateException.class, new Action() {
                public void run() {
                    read.getFd();
                }
            });
        } finally {
            pipe[1].close();
        }
    }

    public void testPfdDetachFd() throws IOException {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        final ParcelFileDescriptor write = pipe[1];
        try {
            int fd = write.detachFd();
            assertTrue("detached fd is valid", fd >= 0);
            expectThrows(IllegalStateException.class, new Action() {
                public void run() {
                    write.getFd();
                }
            });
            ParcelFileDescriptor.adoptFd(fd).close();
        } finally {
            pipe[0].close();
        }
    }

    public void testPfdAutoCloseStreams() throws IOException {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        ParcelFileDescriptor.AutoCloseInputStream in =
                new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);
        ParcelFileDescriptor.AutoCloseOutputStream out =
                new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]);
        try {
            out.write(new byte[] { 4, 5, 6 });
            out.close();
            byte[] buf = new byte[3];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) {
                    break;
                }
                off += n;
            }
            assertEquals("auto close streams read all bytes", 3L, (long) off);
            assertTrue("auto close streams content", Arrays.equals(new byte[] { 4, 5, 6 }, buf));
        } finally {
            closeQuietly(in);
        }
    }

    public void testParseMode() {
        assertEquals("r mode", (long) ParcelFileDescriptor.MODE_READ_ONLY,
                (long) ParcelFileDescriptor.parseMode("r"));
        assertEquals("w mode", (long) (ParcelFileDescriptor.MODE_WRITE_ONLY
                        | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE),
                (long) ParcelFileDescriptor.parseMode("w"));
        assertEquals("wt is the same as w",
                (long) ParcelFileDescriptor.parseMode("w"),
                (long) ParcelFileDescriptor.parseMode("wt"));
        assertEquals("wa mode", (long) (ParcelFileDescriptor.MODE_WRITE_ONLY
                        | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_APPEND),
                (long) ParcelFileDescriptor.parseMode("wa"));
        assertEquals("rw mode", (long) (ParcelFileDescriptor.MODE_READ_WRITE
                        | ParcelFileDescriptor.MODE_CREATE),
                (long) ParcelFileDescriptor.parseMode("rw"));
        assertEquals("rwt mode", (long) (ParcelFileDescriptor.MODE_READ_WRITE
                        | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE),
                (long) ParcelFileDescriptor.parseMode("rwt"));
    }

    public void testParseModeBad() {
        expectThrows(IllegalArgumentException.class, new Action() {
            public void run() {
                ParcelFileDescriptor.parseMode("x");
            }
        });
    }

    public void testPfdOpenFileWriteRead() throws IOException {
        File file = new File(TMP_DIR, "jbrtest-pfd-" + System.nanoTime() + ".bin");
        try {
            ParcelFileDescriptor write = ParcelFileDescriptor.open(file,
                    ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_WRITE_ONLY
                            | ParcelFileDescriptor.MODE_TRUNCATE);
            FileOutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(write);
            out.write("hello".getBytes("UTF-8"));
            out.close();

            ParcelFileDescriptor stat = ParcelFileDescriptor.open(file,
                    ParcelFileDescriptor.MODE_READ_ONLY);
            try {
                assertEquals("file size", 5L, stat.getStatSize());
            } finally {
                stat.close();
            }

            ParcelFileDescriptor read = ParcelFileDescriptor.open(file,
                    ParcelFileDescriptor.MODE_READ_ONLY);
            FileInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(read);
            try {
                byte[] buf = new byte[5];
                int off = 0;
                while (off < buf.length) {
                    int n = in.read(buf, off, buf.length - off);
                    if (n < 0) {
                        break;
                    }
                    off += n;
                }
                assertEquals("file bytes read", 5L, (long) off);
                assertEquals("file contents", "hello", new String(buf, "UTF-8"));
            } finally {
                closeQuietly(in);
            }
        } finally {
            file.delete();
        }
    }

    public void testPfdOpenRequiresAccessMode() {
        final File file = new File(TMP_DIR, "jbrtest-pfd-mode.bin");
        expectThrows(IllegalArgumentException.class, new Action() {
            public void run() throws Exception {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_CREATE);
            }
        });
        file.delete();
    }

    public void testPfdWriteToParcelReturnValueCloses() throws IOException {
        Parcel p = Parcel.obtain();
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        final ParcelFileDescriptor write = pipe[1];
        try {
            write.writeToParcel(p, Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
            expectThrows(IllegalStateException.class, new Action() {
                public void run() {
                    write.getFd();
                }
            });
            p.setDataPosition(0);
            ParcelFileDescriptor read = p.readFileDescriptor();
            assertNotNull("fd read back after write-with-return", read);
            assertTrue("read back fd is valid", read.getFd() >= 0);
            read.close();
        } finally {
            p.recycle();
            pipe[0].close();
        }
    }

    private static void closeQuietly(java.io.Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {
                // nothing to do
            }
        }
    }
}
