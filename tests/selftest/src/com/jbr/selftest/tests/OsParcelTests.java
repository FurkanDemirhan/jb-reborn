package com.jbr.selftest.tests;

import android.os.Bundle;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import android.util.ArrayMap;
import android.util.SparseArray;
import android.util.SparseBooleanArray;
import android.util.Size;
import android.util.SizeF;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.jbr.selftest.JbrCheck.*;

/** Self-tests for android.os.Parcel: documented read/write pairs, arrays, values, typed objects. */
public class OsParcelTests {

    /** Minimal Parcelable used by the typed-object tests. */
    public static final class Item implements Parcelable {
        public final int value;

        public Item(int value) {
            this.value = value;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(value);
        }

        public static final Parcelable.Creator<Item> CREATOR = new Parcelable.Creator<Item>() {
            @Override
            public Item createFromParcel(Parcel in) {
                return new Item(in.readInt());
            }

            @Override
            public Item[] newArray(int size) {
                return new Item[size];
            }
        };

        @Override
        public boolean equals(Object o) {
            return o instanceof Item && ((Item) o).value == value;
        }

        @Override
        public int hashCode() {
            return value;
        }
    }

    private static final ClassLoader LOADER = OsParcelTests.class.getClassLoader();

    // ---------------------------------------------------------------- scalars

    public void testWriteReadInt() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(42);
            p.setDataPosition(0);
            assertEquals("Parcel.readInt round trip", 42, p.readInt());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadIntBoundaries() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(Integer.MIN_VALUE);
            p.writeInt(Integer.MAX_VALUE);
            p.writeInt(0);
            p.writeInt(-1);
            p.setDataPosition(0);
            assertEquals("Parcel.readInt MIN_VALUE", Integer.MIN_VALUE, p.readInt());
            assertEquals("Parcel.readInt MAX_VALUE", Integer.MAX_VALUE, p.readInt());
            assertEquals("Parcel.readInt 0", 0, p.readInt());
            assertEquals("Parcel.readInt -1", -1, p.readInt());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadLong() {
        Parcel p = Parcel.obtain();
        try {
            p.writeLong(1234567890123L);
            p.writeLong(Long.MIN_VALUE);
            p.writeLong(Long.MAX_VALUE);
            p.setDataPosition(0);
            assertEquals("Parcel.readLong round trip", 1234567890123L, p.readLong());
            assertEquals("Parcel.readLong MIN_VALUE", Long.MIN_VALUE, p.readLong());
            assertEquals("Parcel.readLong MAX_VALUE", Long.MAX_VALUE, p.readLong());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadFloat() {
        Parcel p = Parcel.obtain();
        try {
            p.writeFloat(3.5f);
            p.writeFloat(-0.25f);
            p.setDataPosition(0);
            assertEquals("Parcel.readFloat 3.5", 3.5, p.readFloat(), 0.0);
            assertEquals("Parcel.readFloat -0.25", -0.25, p.readFloat(), 0.0);
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadFloatSpecialValues() {
        Parcel p = Parcel.obtain();
        try {
            p.writeFloat(Float.NaN);
            p.writeFloat(Float.POSITIVE_INFINITY);
            p.setDataPosition(0);
            assertTrue("Parcel.readFloat NaN", Float.isNaN(p.readFloat()));
            float inf = p.readFloat();\n            assertTrue("Parcel.readFloat +Inf", inf == Float.POSITIVE_INFINITY);
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadDouble() {
        Parcel p = Parcel.obtain();
        try {
            p.writeDouble(Math.PI);
            p.writeDouble(Double.MIN_VALUE);
            p.setDataPosition(0);
            assertEquals("Parcel.readDouble PI", Math.PI, p.readDouble(), 0.0);
            assertEquals("Parcel.readDouble MIN_VALUE", Double.MIN_VALUE, p.readDouble(), 0.0);
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadDoubleSpecialValues() {
        Parcel p = Parcel.obtain();
        try {
            p.writeDouble(Double.NaN);
            p.setDataPosition(0);
            assertTrue("Parcel.readDouble NaN", Double.isNaN(p.readDouble()));
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadByte() {
        Parcel p = Parcel.obtain();
        try {
            p.writeByte((byte) 0);
            p.writeByte((byte) 127);
            p.writeByte((byte) -1);
            p.writeByte((byte) -128);
            p.setDataPosition(0);
            assertEquals("Parcel.readByte 0", (byte) 0, p.readByte());
            assertEquals("Parcel.readByte 127", (byte) 127, p.readByte());
            assertEquals("Parcel.readByte -1", (byte) -1, p.readByte());
            assertEquals("Parcel.readByte -128", (byte) -128, p.readByte());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadBoolean() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBoolean(true);
            p.writeBoolean(false);
            p.setDataPosition(0);
            assertTrue("Parcel.readBoolean true", p.readBoolean());
            assertFalse("Parcel.readBoolean false", p.readBoolean());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadString() {
        Parcel p = Parcel.obtain();
        try {
            p.writeString("hello");
            p.setDataPosition(0);
            assertEquals("Parcel.readString round trip", "hello", p.readString());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadStringNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeString(null);
            p.setDataPosition(0);
            assertNull("Parcel.readString of null", p.readString());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadStringEmpty() {
        Parcel p = Parcel.obtain();
        try {
            p.writeString("");
            p.setDataPosition(0);
            assertEquals("Parcel.readString of empty string", "", p.readString());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadStringUnicode() {
        Parcel p = Parcel.obtain();
        try {
            String value = "gr\u00fc\u00dfe \u4f60\u597d \ud83d\ude00";
            p.writeString(value);
            p.setDataPosition(0);
            assertEquals("Parcel.readString unicode round trip", value, p.readString());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadStringLong() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            sb.append((char) ('a' + (i % 26)));
        }
        String value = sb.toString();
        Parcel p = Parcel.obtain();
        try {
            p.writeString(value);
            p.setDataPosition(0);
            assertEquals("Parcel.readString 5000 chars", value, p.readString());
        } finally {
            p.recycle();
        }
    }

    public void testWriteCharSequenceReadCharSequence() {
        Parcel p = Parcel.obtain();
        try {
            p.writeCharSequence("seq");
            p.setDataPosition(0);
            CharSequence out = p.readCharSequence();
            assertNotNull("Parcel.readCharSequence", out);
            assertEquals("Parcel.readCharSequence content", "seq", out.toString());
        } finally {
            p.recycle();
        }
    }

    public void testMultipleValuesKeepOrder() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(1);
            p.writeString("two");
            p.writeLong(3L);
            p.setDataPosition(0);
            assertEquals("first value", 1, p.readInt());
            assertEquals("second value", "two", p.readString());
            assertEquals("third value", 3L, p.readLong());
        } finally {
            p.recycle();
        }
    }

    // ------------------------------------------------------------ data layout

    public void testDataSizeAfterWriteInt() {
        Parcel p = Parcel.obtain();
        try {
            assertEquals("new Parcel dataSize", 0, p.dataSize());
            p.writeInt(1);
            assertEquals("dataSize after writeInt", 4, p.dataSize());
            assertEquals("dataPosition after writeInt", 4, p.dataPosition());
            assertEquals("dataAvail after writeInt", 0, p.dataAvail());
        } finally {
            p.recycle();
        }
    }

    public void testSetDataPositionRewinds() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(7);
            p.writeInt(8);
            p.setDataPosition(0);
            assertEquals("dataAvail after rewind", 8, p.dataAvail());
            assertEquals("first int after rewind", 7, p.readInt());
            assertEquals("second int after rewind", 8, p.readInt());
        } finally {
            p.recycle();
        }
    }

    public void testSetDataPositionRereads() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(5);
            p.setDataPosition(0);
            assertEquals("first read", 5, p.readInt());
            p.setDataPosition(0);
            assertEquals("second read of the same data", 5, p.readInt());
        } finally {
            p.recycle();
        }
    }

    public void testSetDataSizeGrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(1);
            p.setDataSize(8);
            assertEquals("dataSize after setDataSize(8)", 8, p.dataSize());
        } finally {
            p.recycle();
        }
    }

    public void testSetDataCapacity() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(1);
            p.setDataCapacity(1024);
            assertTrue("dataCapacity after setDataCapacity(1024)", p.dataCapacity() >= 1024);
        } finally {
            p.recycle();
        }
    }

    public void testMarshallUnmarshall() {
        Parcel p = Parcel.obtain();
        Parcel q = Parcel.obtain();
        try {
            p.writeInt(7);
            p.writeString("x");
            byte[] data = p.marshall();
            assertNotNull("Parcel.marshall", data);
            assertEquals("marshalled size", p.dataSize(), data.length);
            q.unmarshall(data, 0, data.length);
            q.setDataPosition(0);
            assertEquals("unmarshalled int", 7, q.readInt());
            assertEquals("unmarshalled string", "x", q.readString());
        } finally {
            p.recycle();
            q.recycle();
        }
    }

    public void testMarshallUnmarshallWithOffset() {
        Parcel p = Parcel.obtain();
        Parcel q = Parcel.obtain();
        try {
            p.writeInt(9);
            byte[] data = p.marshall();
            byte[] padded = new byte[data.length + 3];
            System.arraycopy(data, 0, padded, 3, data.length);
            q.unmarshall(padded, 3, data.length);
            q.setDataPosition(0);
            assertEquals("unmarshall with offset", 9, q.readInt());
        } finally {
            p.recycle();
            q.recycle();
        }
    }

    public void testAppendFrom() {
        Parcel a = Parcel.obtain();
        Parcel b = Parcel.obtain();
        try {
            a.writeInt(1);
            a.writeInt(2);
            b.appendFrom(a, 0, a.dataSize());
            b.setDataPosition(0);
            assertEquals("appendFrom first", 1, b.readInt());
            assertEquals("appendFrom second", 2, b.readInt());
        } finally {
            a.recycle();
            b.recycle();
        }
    }

    public void testHasFileDescriptorsFalseForPlainData() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(1);
            p.writeString("no fds here");
            assertFalse("hasFileDescriptors for plain data", p.hasFileDescriptors());
        } finally {
            p.recycle();
        }
    }

    public void testWriteReadFileDescriptor() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        Parcel p = Parcel.obtain();
        ParcelFileDescriptor read = null;
        try {
            p.writeFileDescriptor(pipe[0].getFileDescriptor());
            assertTrue("hasFileDescriptors after writeFileDescriptor", p.hasFileDescriptors());
            p.setDataPosition(0);
            read = p.readFileDescriptor();
            assertNotNull("Parcel.readFileDescriptor", read);
            assertTrue("readFileDescriptor is a valid fd", read.getFd() >= 0);
        } finally {
            if (read != null) {
                read.close();
            }
            p.recycle();
            pipe[0].close();
            pipe[1].close();
        }
    }

    public void testStringCreator() {
        Parcel p = Parcel.obtain();
        try {
            p.writeString("creator");
            p.setDataPosition(0);
            assertEquals("Parcel.STRING_CREATOR", "creator", Parcel.STRING_CREATOR.createFromParcel(p));
            assertEquals("Parcel.STRING_CREATOR.newArray", 4, Parcel.STRING_CREATOR.newArray(4).length);
        } finally {
            p.recycle();
        }
    }

    public void testWriteInterfaceTokenEnforceInterface() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInterfaceToken("com.jbr.ITest");
            p.setDataPosition(0);
            p.enforceInterface("com.jbr.ITest");
        } finally {
            p.recycle();
        }
    }

    public void testEnforceInterfaceMismatchThrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInterfaceToken("com.jbr.ITest");
            p.setDataPosition(0);
            try {
                p.enforceInterface("com.jbr.IOther");
                fail("Parcel.enforceInterface should throw SecurityException on a token mismatch");
            } catch (SecurityException expected) {
                // expected
            }
        } finally {
            p.recycle();
        }
    }

    // --------------------------------------------------------- primitive arrays

    public void testBooleanArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBooleanArray(new boolean[] {true, false, true});
            p.setDataPosition(0);
            boolean[] out = p.createBooleanArray();
            assertNotNull("createBooleanArray", out);
            assertEquals("boolean[] length", 3, out.length);
            assertTrue("boolean[0]", out[0]);
            assertFalse("boolean[1]", out[1]);
            assertTrue("boolean[2]", out[2]);
        } finally {
            p.recycle();
        }
    }

    public void testBooleanArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBooleanArray(null);
            p.setDataPosition(0);
            assertNull("createBooleanArray after writing null", p.createBooleanArray());
        } finally {
            p.recycle();
        }
    }

    public void testBooleanArrayReadIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBooleanArray(new boolean[] {false, true});
            p.setDataPosition(0);
            boolean[] target = new boolean[2];
            p.readBooleanArray(target);
            assertFalse("readBooleanArray[0]", target[0]);
            assertTrue("readBooleanArray[1]", target[1]);
        } finally {
            p.recycle();
        }
    }

    public void testBooleanArrayWrongLengthThrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBooleanArray(new boolean[] {true});
            p.setDataPosition(0);
            try {
                p.readBooleanArray(new boolean[2]);
                fail("readBooleanArray with a wrong length should throw RuntimeException");
            } catch (RuntimeException expected) {
                // expected
            }
        } finally {
            p.recycle();
        }
    }

    public void testCharArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeCharArray(new char[] {'a', '\u00e9', '\u4f60'});
            p.setDataPosition(0);
            char[] out = p.createCharArray();
            assertNotNull("createCharArray", out);
            assertTrue("char[] content", Arrays.equals(new char[] {'a', '\u00e9', '\u4f60'}, out));
        } finally {
            p.recycle();
        }
    }

    public void testCharArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeCharArray(null);
            p.setDataPosition(0);
            assertNull("createCharArray after writing null", p.createCharArray());
        } finally {
            p.recycle();
        }
    }

    public void testIntArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeIntArray(new int[] {1, -2, Integer.MAX_VALUE});
            p.setDataPosition(0);
            int[] out = p.createIntArray();
            assertNotNull("createIntArray", out);
            assertTrue("int[] content", Arrays.equals(new int[] {1, -2, Integer.MAX_VALUE}, out));
        } finally {
            p.recycle();
        }
    }

    public void testIntArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeIntArray(null);
            p.setDataPosition(0);
            assertNull("createIntArray after writing null", p.createIntArray());
        } finally {
            p.recycle();
        }
    }

    public void testIntArrayReadIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            p.writeIntArray(new int[] {4, 5});
            p.setDataPosition(0);
            int[] target = new int[2];
            p.readIntArray(target);
            assertEquals("readIntArray[0]", 4, target[0]);
            assertEquals("readIntArray[1]", 5, target[1]);
        } finally {
            p.recycle();
        }
    }

    public void testIntArrayWrongLengthThrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeIntArray(new int[] {1, 2, 3});
            p.setDataPosition(0);
            try {
                p.readIntArray(new int[2]);
                fail("readIntArray with a wrong length should throw RuntimeException");
            } catch (RuntimeException expected) {
                // expected
            }
        } finally {
            p.recycle();
        }
    }

    public void testLongArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeLongArray(new long[] {1L, -1L, Long.MAX_VALUE});
            p.setDataPosition(0);
            long[] out = p.createLongArray();
            assertNotNull("createLongArray", out);
            assertTrue("long[] content", Arrays.equals(new long[] {1L, -1L, Long.MAX_VALUE}, out));
        } finally {
            p.recycle();
        }
    }

    public void testLongArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeLongArray(null);
            p.setDataPosition(0);
            assertNull("createLongArray after writing null", p.createLongArray());
        } finally {
            p.recycle();
        }
    }

    public void testFloatArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeFloatArray(new float[] {1.5f, -2.25f});
            p.setDataPosition(0);
            float[] out = p.createFloatArray();
            assertNotNull("createFloatArray", out);
            assertEquals("float[] length", 2, out.length);
            assertEquals("float[0]", 1.5, out[0], 0.0);
            assertEquals("float[1]", -2.25, out[1], 0.0);
        } finally {
            p.recycle();
        }
    }

    public void testDoubleArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeDoubleArray(new double[] {Math.E, -0.5});
            p.setDataPosition(0);
            double[] out = p.createDoubleArray();
            assertNotNull("createDoubleArray", out);
            assertEquals("double[] length", 2, out.length);
            assertEquals("double[0]", Math.E, out[0], 0.0);
            assertEquals("double[1]", -0.5, out[1], 0.0);
        } finally {
            p.recycle();
        }
    }

    public void testStringArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeStringArray(new String[] {"a", null, ""});
            p.setDataPosition(0);
            String[] out = p.createStringArray();
            assertNotNull("createStringArray", out);
            assertEquals("String[] length", 3, out.length);
            assertEquals("String[0]", "a", out[0]);
            assertNull("String[1]", out[1]);
            assertEquals("String[2]", "", out[2]);
        } finally {
            p.recycle();
        }
    }

    public void testStringArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeStringArray(null);
            p.setDataPosition(0);
            assertNull("createStringArray after writing null", p.createStringArray());
        } finally {
            p.recycle();
        }
    }

    public void testReadStringArrayNoArg() {
        Parcel p = Parcel.obtain();
        try {
            p.writeStringArray(new String[] {"x", "y"});
            p.setDataPosition(0);
            String[] out = p.readStringArray();
            assertNotNull("readStringArray()", out);
            assertTrue("readStringArray() content", Arrays.equals(new String[] {"x", "y"}, out));
        } finally {
            p.recycle();
        }
    }

    public void testByteArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeByteArray(new byte[] {1, 2, 3});
            p.setDataPosition(0);
            byte[] out = p.createByteArray();
            assertNotNull("createByteArray", out);
            assertTrue("byte[] content", Arrays.equals(new byte[] {1, 2, 3}, out));
        } finally {
            p.recycle();
        }
    }

    public void testByteArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeByteArray(null);
            p.setDataPosition(0);
            assertNull("createByteArray after writing null", p.createByteArray());
        } finally {
            p.recycle();
        }
    }

    public void testByteArrayEmpty() {
        Parcel p = Parcel.obtain();
        try {
            p.writeByteArray(new byte[0]);
            p.setDataPosition(0);
            byte[] out = p.createByteArray();
            assertNotNull("createByteArray of an empty array", out);
            assertEquals("empty byte[] length", 0, out.length);
        } finally {
            p.recycle();
        }
    }

    public void testByteArrayOffsetLength() {
        Parcel p = Parcel.obtain();
        try {
            p.writeByteArray(new byte[] {0, 1, 2, 3, 4, 5}, 2, 3);
            p.setDataPosition(0);
            byte[] out = p.createByteArray();
            assertNotNull("createByteArray after an offset write", out);
            assertTrue("offset write content", Arrays.equals(new byte[] {2, 3, 4}, out));
        } finally {
            p.recycle();
        }
    }

    public void testByteArrayReadIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            p.writeByteArray(new byte[] {7, 8});
            p.setDataPosition(0);
            byte[] target = new byte[2];
            p.readByteArray(target);
            assertTrue("readByteArray copies", Arrays.equals(new byte[] {7, 8}, target));
        } finally {
            p.recycle();
        }
    }

    // ------------------------------------------------------------ writeValue

    public void testWriteValueNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(null);
            p.setDataPosition(0);
            assertNull("readValue after writeValue(null)", p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueString() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue("value");
            p.setDataPosition(0);
            assertEquals("readValue(String)", (Object) "value", p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueInteger() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Integer.valueOf(7));
            p.setDataPosition(0);
            assertEquals("readValue(Integer)", (Object) Integer.valueOf(7), p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueBoolean() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Boolean.TRUE);
            p.setDataPosition(0);
            assertEquals("readValue(Boolean)", (Object) Boolean.TRUE, p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueLong() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Long.valueOf(1234567890123L));
            p.setDataPosition(0);
            assertEquals("readValue(Long)", (Object) Long.valueOf(1234567890123L), p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueFloat() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Float.valueOf(1.5f));
            p.setDataPosition(0);
            assertEquals("readValue(Float)", (Object) Float.valueOf(1.5f), p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueDouble() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Double.valueOf(2.5));
            p.setDataPosition(0);
            assertEquals("readValue(Double)", (Object) Double.valueOf(2.5), p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueShort() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Short.valueOf((short) -3));
            p.setDataPosition(0);
            assertEquals("readValue(Short)", (Object) Short.valueOf((short) -3), p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueByte() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(Byte.valueOf((byte) 9));
            p.setDataPosition(0);
            assertEquals("readValue(Byte)", (Object) Byte.valueOf((byte) 9), p.readValue(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueIntArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new int[] {3, 1});
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(int[]) returns int[]", v instanceof int[]);
            assertTrue("int[] content", Arrays.equals(new int[] {3, 1}, (int[]) v));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueLongArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new long[] {5L});
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(long[]) returns long[]", v instanceof long[]);
            assertTrue("long[] content", Arrays.equals(new long[] {5L}, (long[]) v));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueByteArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new byte[] {4, 5});
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(byte[]) returns byte[]", v instanceof byte[]);
            assertTrue("byte[] content", Arrays.equals(new byte[] {4, 5}, (byte[]) v));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueBooleanArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new boolean[] {true, false});
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(boolean[]) returns boolean[]", v instanceof boolean[]);
            assertTrue("boolean[] content", Arrays.equals(new boolean[] {true, false}, (boolean[]) v));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueStringArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new String[] {"s1", "s2"});
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(String[]) returns String[]", v instanceof String[]);
            assertTrue("String[] content", Arrays.equals(new String[] {"s1", "s2"}, (String[]) v));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueList() {
        Parcel p = Parcel.obtain();
        try {
            List<Object> list = new ArrayList<Object>();
            list.add("x");
            list.add(Integer.valueOf(3));
            p.writeValue(list);
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(List) returns a List", v instanceof List);
            List<?> out = (List<?>) v;
            assertEquals("List size", 2, out.size());
            assertEquals("List[0]", (Object) "x", out.get(0));
            assertEquals("List[1]", (Object) Integer.valueOf(3), out.get(1));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueMap() {
        Parcel p = Parcel.obtain();
        try {
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("a", Integer.valueOf(1));
            p.writeValue(map);
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(Map) returns a Map", v instanceof Map);
            Map<?, ?> out = (Map<?, ?>) v;
            assertEquals("Map size", 1, out.size());
            assertEquals("Map[a]", (Object) Integer.valueOf(1), out.get("a"));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueBundle() {
        Parcel p = Parcel.obtain();
        try {
            Bundle b = new Bundle();
            b.putString("k", "v");
            p.writeValue(b);
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(Bundle) returns a Bundle", v instanceof Bundle);
            assertEquals("Bundle value", "v", ((Bundle) v).getString("k"));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueSparseArray() {
        Parcel p = Parcel.obtain();
        try {
            SparseArray<Object> sa = new SparseArray<Object>();
            sa.append(3, "three");
            p.writeValue(sa);
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(SparseArray) returns a SparseArray", v instanceof SparseArray);
            assertEquals("SparseArray value", (Object) "three", ((SparseArray<?>) v).get(3));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueObjectArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new Object[] {"x", Integer.valueOf(2)});
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(Object[]) returns Object[]", v instanceof Object[]);
            Object[] out = (Object[]) v;
            assertEquals("Object[] length", 2, out.length);
            assertEquals("Object[0]", (Object) "x", out[0]);
            assertEquals("Object[1]", (Object) Integer.valueOf(2), out[1]);
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueParcelable() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new Item(9));
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(Parcelable) returns an Item", v instanceof Item);
            assertEquals("Parcelable payload", 9, ((Item) v).value);
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueUnsupportedThrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new Object());
            fail("writeValue of a non-marshallable object should throw RuntimeException");
        } catch (RuntimeException expected) {
            // expected
        } finally {
            p.recycle();
        }
    }

    // ------------------------------------------------------------- containers

    public void testWriteSparseArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            SparseArray<Object> in = new SparseArray<Object>();
            in.append(5, "five");
            in.append(2, Integer.valueOf(2));
            p.writeSparseArray(in);
            p.setDataPosition(0);
            SparseArray<?> out = p.readSparseArray(LOADER);
            assertNotNull("readSparseArray", out);
            assertEquals("SparseArray size", 2, out.size());
            assertEquals("SparseArray[5]", (Object) "five", out.get(5));
            assertEquals("SparseArray[2]", (Object) Integer.valueOf(2), out.get(2));
        } finally {
            p.recycle();
        }
    }

    public void testWriteSparseArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeSparseArray(null);
            p.setDataPosition(0);
            assertNull("readSparseArray after writing null", p.readSparseArray(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteSparseBooleanArrayRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            SparseBooleanArray in = new SparseBooleanArray();
            in.append(3, true);
            in.append(9, false);
            p.writeSparseBooleanArray(in);
            p.setDataPosition(0);
            SparseBooleanArray out = p.readSparseBooleanArray();
            assertNotNull("readSparseBooleanArray", out);
            assertEquals("SparseBooleanArray size", 2, out.size());
            assertTrue("SparseBooleanArray[3]", out.get(3));
            assertFalse("SparseBooleanArray[9]", out.get(9));
        } finally {
            p.recycle();
        }
    }

    public void testWriteSparseBooleanArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeSparseBooleanArray(null);
            p.setDataPosition(0);
            assertNull("readSparseBooleanArray after writing null", p.readSparseBooleanArray());
        } finally {
            p.recycle();
        }
    }

    public void testWriteMapReadHashMap() {
        Parcel p = Parcel.obtain();
        try {
            Map<String, Object> in = new HashMap<String, Object>();
            in.put("a", Integer.valueOf(1));
            in.put("b", "two");
            p.writeMap(in);
            p.setDataPosition(0);
            HashMap<?, ?> out = p.readHashMap(LOADER);
            assertNotNull("readHashMap", out);
            assertEquals("HashMap size", 2, out.size());
            assertEquals("HashMap[a]", (Object) Integer.valueOf(1), out.get("a"));
            assertEquals("HashMap[b]", (Object) "two", out.get("b"));
        } finally {
            p.recycle();
        }
    }

    public void testWriteMapNullReadHashMapNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeMap(null);
            p.setDataPosition(0);
            assertNull("readHashMap after writing null", p.readHashMap(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testReadMapIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            Map<String, Object> in = new HashMap<String, Object>();
            in.put("k", "v");
            p.writeMap(in);
            p.setDataPosition(0);
            Map<String, Object> out = new HashMap<String, Object>();
            p.readMap(out, LOADER);
            assertEquals("readMap size", 1, out.size());
            assertEquals("readMap value", (Object) "v", out.get("k"));
        } finally {
            p.recycle();
        }
    }

    public void testWriteListReadArrayList() {
        Parcel p = Parcel.obtain();
        try {
            List<Object> in = new ArrayList<Object>();
            in.add("x");
            in.add(Integer.valueOf(3));
            p.writeList(in);
            p.setDataPosition(0);
            ArrayList<?> out = p.readArrayList(LOADER);
            assertNotNull("readArrayList", out);
            assertEquals("ArrayList size", 2, out.size());
            assertEquals("ArrayList[0]", (Object) "x", out.get(0));
            assertEquals("ArrayList[1]", (Object) Integer.valueOf(3), out.get(1));
        } finally {
            p.recycle();
        }
    }

    public void testWriteListNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeList(null);
            p.setDataPosition(0);
            assertNull("readArrayList after writing null", p.readArrayList(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testReadListIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            List<Object> in = new ArrayList<Object>();
            in.add("one");
            in.add("two");
            p.writeList(in);
            p.setDataPosition(0);
            List<Object> out = new ArrayList<Object>();
            p.readList(out, LOADER);
            assertEquals("readList size", 2, out.size());
            assertEquals("readList[1]", (Object) "two", out.get(1));
        } finally {
            p.recycle();
        }
    }

    public void testWriteArrayReadArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeArray(new Object[] {"x", Integer.valueOf(2)});
            p.setDataPosition(0);
            Object[] out = p.readArray(LOADER);
            assertNotNull("readArray", out);
            assertEquals("Object[] length", 2, out.length);
            assertEquals("Object[0]", (Object) "x", out[0]);
            assertEquals("Object[1]", (Object) Integer.valueOf(2), out[1]);
        } finally {
            p.recycle();
        }
    }

    public void testWriteArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeArray(null);
            p.setDataPosition(0);
            assertNull("readArray after writing null", p.readArray(LOADER));
        } finally {
            p.recycle();
        }
    }

    // ----------------------------------------------------------- typed objects

    public void testWriteTypedListCreateTypedArrayList() {
        Parcel p = Parcel.obtain();
        try {
            List<Item> in = new ArrayList<Item>();
            in.add(new Item(1));
            in.add(new Item(2));
            p.writeTypedList(in);
            p.setDataPosition(0);
            ArrayList<Item> out = p.createTypedArrayList(Item.CREATOR);
            assertNotNull("createTypedArrayList", out);
            assertEquals("typed list size", 2, out.size());
            assertEquals("typed list[0]", new Item(1), out.get(0));
            assertEquals("typed list[1]", new Item(2), out.get(1));
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedListWithNullElement() {
        Parcel p = Parcel.obtain();
        try {
            List<Item> in = new ArrayList<Item>();
            in.add(new Item(4));
            in.add(null);
            p.writeTypedList(in);
            p.setDataPosition(0);
            ArrayList<Item> out = p.createTypedArrayList(Item.CREATOR);
            assertNotNull("createTypedArrayList with a null element", out);
            assertEquals("typed list size", 2, out.size());
            assertEquals("typed list[0]", new Item(4), out.get(0));
            assertNull("typed list[1]", out.get(1));
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedListNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedList(null);
            p.setDataPosition(0);
            assertNull("createTypedArrayList after writing null", p.createTypedArrayList(Item.CREATOR));
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedArrayCreateTypedArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedArray(new Item[] {new Item(7), null}, 0);
            p.setDataPosition(0);
            Item[] out = p.createTypedArray(Item.CREATOR);
            assertNotNull("createTypedArray", out);
            assertEquals("typed array length", 2, out.length);
            assertEquals("typed array[0]", new Item(7), out[0]);
            assertNull("typed array[1]", out[1]);
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedArray(null, 0);
            p.setDataPosition(0);
            assertNull("createTypedArray after writing null", p.createTypedArray(Item.CREATOR));
        } finally {
            p.recycle();
        }
    }

    public void testReadTypedArrayIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedArray(new Item[] {new Item(1), new Item(2)}, 0);
            p.setDataPosition(0);
            Item[] target = new Item[2];
            p.readTypedArray(target, Item.CREATOR);
            assertEquals("readTypedArray[0]", new Item(1), target[0]);
            assertEquals("readTypedArray[1]", new Item(2), target[1]);
        } finally {
            p.recycle();
        }
    }

    public void testReadTypedArrayWrongLengthThrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedArray(new Item[] {new Item(1)}, 0);
            p.setDataPosition(0);
            try {
                p.readTypedArray(new Item[2], Item.CREATOR);
                fail("readTypedArray with a wrong length should throw RuntimeException");
            } catch (RuntimeException expected) {
                // expected
            }
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedObjectRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedObject(new Item(11), 0);
            p.setDataPosition(0);
            Item out = p.readTypedObject(Item.CREATOR);
            assertEquals("readTypedObject", new Item(11), out);
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedObjectNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeTypedObject(null, 0);
            p.setDataPosition(0);
            assertNull("readTypedObject after writing null", p.readTypedObject(Item.CREATOR));
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedArrayMap() {
        Parcel p = Parcel.obtain();
        try {
            ArrayMap<String, Item> in = new ArrayMap<String, Item>();
            in.put("k1", new Item(5));
            in.put("k2", new Item(6));
            p.writeTypedArrayMap(in, 0);
            p.setDataPosition(0);
            ArrayMap<String, Item> out = p.createTypedArrayMap(Item.CREATOR);
            assertNotNull("createTypedArrayMap", out);
            assertEquals("typed array map size", 2, out.size());
            assertEquals("typed array map[k1]", new Item(5), out.get("k1"));
            assertEquals("typed array map[k2]", new Item(6), out.get("k2"));
        } finally {
            p.recycle();
        }
    }

    public void testWriteTypedSparseArray() {
        Parcel p = Parcel.obtain();
        try {
            SparseArray<Item> in = new SparseArray<Item>();
            in.put(4, new Item(40));
            p.writeTypedSparseArray(in, 0);
            p.setDataPosition(0);
            SparseArray<Item> out = p.createTypedSparseArray(Item.CREATOR);
            assertNotNull("createTypedSparseArray", out);
            assertEquals("typed sparse array size", 1, out.size());
            assertEquals("typed sparse array[4]", new Item(40), out.get(4));
        } finally {
            p.recycle();
        }
    }

    public void testWriteParcelableRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelable(new Item(3), 0);
            p.setDataPosition(0);
            Item out = p.readParcelable(LOADER);
            assertEquals("readParcelable", new Item(3), out);
        } finally {
            p.recycle();
        }
    }

    public void testWriteParcelableNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelable(null, 0);
            p.setDataPosition(0);
            assertNull("readParcelable after writing null", p.readParcelable(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteParcelableArray() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelableArray(new Item[] {new Item(1), new Item(2)}, 0);
            p.setDataPosition(0);
            Parcelable[] out = p.readParcelableArray(LOADER);
            assertNotNull("readParcelableArray", out);
            assertEquals("Parcelable[] length", 2, out.length);
            assertEquals("Parcelable[0]", new Item(1), out[0]);
            assertEquals("Parcelable[1]", new Item(2), out[1]);
        } finally {
            p.recycle();
        }
    }

    public void testWriteParcelableArrayNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelableArray(null, 0);
            p.setDataPosition(0);
            assertNull("readParcelableArray after writing null", p.readParcelableArray(LOADER));
        } finally {
            p.recycle();
        }
    }

    public void testWriteParcelableList() {
        Parcel p = Parcel.obtain();
        try {
            List<Item> in = new ArrayList<Item>();
            in.add(new Item(1));
            in.add(null);
            in.add(new Item(3));
            p.writeParcelableList(in, 0);
            p.setDataPosition(0);
            List<Item> out = p.readParcelableList(new ArrayList<Item>(), LOADER);
            assertNotNull("readParcelableList", out);
            assertEquals("parcelable list size", 3, out.size());
            assertEquals("parcelable list[0]", new Item(1), out.get(0));
            assertNull("parcelable list[1]", out.get(1));
            assertEquals("parcelable list[2]", new Item(3), out.get(2));
        } finally {
            p.recycle();
        }
    }

    public void testReadParcelableListClearsOnNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelableList(null, 0);
            p.setDataPosition(0);
            List<Item> out = new ArrayList<Item>();
            out.add(new Item(1));
            List<Item> result = p.readParcelableList(out, LOADER);
            assertSame("readParcelableList returns the given list", out, result);
            assertEquals("readParcelableList cleared the list", 0, out.size());
        } finally {
            p.recycle();
        }
    }

    public void testWriteStringList() {
        Parcel p = Parcel.obtain();
        try {
            List<String> in = new ArrayList<String>();
            in.add("a");
            in.add(null);
            p.writeStringList(in);
            p.setDataPosition(0);
            ArrayList<String> out = p.createStringArrayList();
            assertNotNull("createStringArrayList", out);
            assertEquals("string list size", 2, out.size());
            assertEquals("string list[0]", "a", out.get(0));
            assertNull("string list[1]", out.get(1));
        } finally {
            p.recycle();
        }
    }

    public void testWriteStringListNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeStringList(null);
            p.setDataPosition(0);
            assertNull("createStringArrayList after writing null", p.createStringArrayList());
        } finally {
            p.recycle();
        }
    }

    public void testReadStringListIntoExisting() {
        Parcel p = Parcel.obtain();
        try {
            List<String> in = new ArrayList<String>();
            in.add("x");
            in.add("y");
            in.add("z");
            p.writeStringList(in);
            p.setDataPosition(0);
            List<String> out = new ArrayList<String>();
            out.add("old");
            p.readStringList(out);
            assertEquals("readStringList size", 3, out.size());
            assertEquals("readStringList[0]", "x", out.get(0));
            assertEquals("readStringList[2]", "z", out.get(2));
        } finally {
            p.recycle();
        }
    }

    // ------------------------------------------------------------------- size

    public void testWriteSizeReadSize() {
        Parcel p = Parcel.obtain();
        try {
            p.writeSize(new Size(10, 20));
            p.setDataPosition(0);
            Size out = p.readSize();
            assertNotNull("readSize", out);
            assertEquals("Size width", 10, out.getWidth());
            assertEquals("Size height", 20, out.getHeight());
        } finally {
            p.recycle();
        }
    }

    public void testWriteSizeFReadSizeF() {
        Parcel p = Parcel.obtain();
        try {
            p.writeSizeF(new SizeF(1.5f, 2.5f));
            p.setDataPosition(0);
            SizeF out = p.readSizeF();
            assertNotNull("readSizeF", out);
            assertEquals("SizeF width", 1.5, out.getWidth(), 0.0);
            assertEquals("SizeF height", 2.5, out.getHeight(), 0.0);
        } finally {
            p.recycle();
        }
    }

    // ----------------------------------------------------------- serializable

    public void testWriteSerializableRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            Serializable in = new ArrayList<String>(Arrays.asList("a", "b"));
            p.writeSerializable(in);
            p.setDataPosition(0);
            Serializable out = p.readSerializable();
            assertEquals("readSerializable", in, out);
        } finally {
            p.recycle();
        }
    }

    public void testWriteSerializableNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeSerializable(null);
            p.setDataPosition(0);
            assertNull("readSerializable after writing null", p.readSerializable());
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueSerializable() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(new java.util.Date(1000L));
            p.setDataPosition(0);
            Object v = p.readValue(LOADER);
            assertTrue("readValue(Serializable) returns a Date", v instanceof java.util.Date);
            assertEquals("Date payload", 1000L, ((java.util.Date) v).getTime());
        } finally {
            p.recycle();
        }
    }

    // ----------------------------------------------------------------- bundle

    public void testWriteBundleReadBundle() {
        Parcel p = Parcel.obtain();
        try {
            Bundle b = new Bundle();
            b.putString("s", "x");
            b.putInt("i", 3);
            p.writeBundle(b);
            p.setDataPosition(0);
            Bundle out = p.readBundle(LOADER);
            assertNotNull("readBundle", out);
            assertEquals("bundle string", "x", out.getString("s"));
            assertEquals("bundle int", 3, out.getInt("i"));
        } finally {
            p.recycle();
        }
    }

    public void testWriteBundleNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(null);
            p.setDataPosition(0);
            assertNull("readBundle after writing null", p.readBundle());
        } finally {
            p.recycle();
        }
    }

    // -------------------------------------------------------------- exceptions

    public void testWriteNoExceptionReadException() {
        Parcel p = Parcel.obtain();
        try {
            p.writeNoException();
            p.setDataPosition(0);
            p.readException();
        } finally {
            p.recycle();
        }
    }

    public void testReadExceptionCodeNoException() {
        Parcel p = Parcel.obtain();
        try {
            p.writeNoException();
            p.setDataPosition(0);
            assertEquals("readExceptionCode after writeNoException", 0, p.readExceptionCode());
        } finally {
            p.recycle();
        }
    }

    public void testWriteExceptionIllegalArgument() {
        Parcel p = Parcel.obtain();
        try {
            p.writeException(new IllegalArgumentException("bad arg"));
            p.setDataPosition(0);
            try {
                p.readException();
                fail("readException should rethrow IllegalArgumentException");
            } catch (IllegalArgumentException e) {
                assertEquals("exception message", "bad arg", e.getMessage());
            }
        } finally {
            p.recycle();
        }
    }

    public void testWriteExceptionSecurity() {
        Parcel p = Parcel.obtain();
        try {
            p.writeException(new SecurityException("denied"));
            p.setDataPosition(0);
            try {
                p.readException();
                fail("readException should rethrow SecurityException");
            } catch (SecurityException expected) {
                // expected
            }
        } finally {
            p.recycle();
        }
    }

    public void testWriteExceptionIllegalState() {
        Parcel p = Parcel.obtain();
        try {
            p.writeException(new IllegalStateException("state"));
            p.setDataPosition(0);
            try {
                p.readException();
                fail("readException should rethrow IllegalStateException");
            } catch (IllegalStateException expected) {
                // expected
            }
        } finally {
            p.recycle();
        }
    }

    public void testWriteExceptionUnsupportedRethrows() {
        Parcel p = Parcel.obtain();
        try {
            p.writeException(new RuntimeException("not a parcelable exception"));
            fail("writeException of an unsupported exception should rethrow it");
        } catch (RuntimeException expected) {
            assertEquals("rethrown message", "not a parcelable exception", expected.getMessage());
        } finally {
            p.recycle();
        }
    }
}
