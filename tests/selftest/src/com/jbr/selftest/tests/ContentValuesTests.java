package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ContentValues;
import android.os.Parcel;

import java.util.Arrays;

public class ContentValuesTests {

    public void testPutGetString() {
        ContentValues values = new ContentValues();
        values.put("k", "v");
        assertEquals("string value", "v", values.getAsString("k"));
    }

    public void testPutOverwrites() {
        ContentValues values = new ContentValues();
        values.put("k", "first");
        values.put("k", "second");
        assertEquals("overwritten value", "second", values.getAsString("k"));
        assertEquals("size after overwrite", 1, values.size());
    }

    public void testGetAsStringFromInteger() {
        ContentValues values = new ContentValues();
        values.put("i", 7);
        assertEquals("integer as string", "7", values.getAsString("i"));
    }

    public void testGetAsStringMissingIsNull() {
        assertNull("missing key as string", new ContentValues().getAsString("missing"));
    }

    public void testPutNullContainsKey() {
        ContentValues values = new ContentValues();
        values.put("n", (String) null);
        assertTrue("null key present", values.containsKey("n"));
        assertNull("null value", values.get("n"));
        assertNull("null as string", values.getAsString("n"));
    }

    public void testGetAsLongFromLong() {
        ContentValues values = new ContentValues();
        values.put("l", 9L);
        assertEquals("long value", Long.valueOf(9L), values.getAsLong("l"));
    }

    public void testGetAsLongFromString() {
        ContentValues values = new ContentValues();
        values.put("l", "123");
        assertEquals("numeric string as long", Long.valueOf(123L), values.getAsLong("l"));
    }

    public void testGetAsLongFromNonNumericString() {
        ContentValues values = new ContentValues();
        values.put("l", "abc");
        assertNull("non numeric string as long", values.getAsLong("l"));
    }

    public void testGetAsIntegerFromInteger() {
        ContentValues values = new ContentValues();
        values.put("i", 5);
        assertEquals("integer value", Integer.valueOf(5), values.getAsInteger("i"));
    }

    public void testGetAsIntegerFromString() {
        ContentValues values = new ContentValues();
        values.put("i", "12");
        assertEquals("numeric string as integer", Integer.valueOf(12), values.getAsInteger("i"));
    }

    public void testGetAsBooleanFromBoolean() {
        ContentValues values = new ContentValues();
        values.put("b", true);
        assertEquals("boolean value", Boolean.TRUE, values.getAsBoolean("b"));
    }

    public void testGetAsBooleanFromString() {
        ContentValues values = new ContentValues();
        values.put("b", "true");
        assertEquals("string as boolean", Boolean.TRUE, values.getAsBoolean("b"));
    }

    public void testGetAsByte() {
        ContentValues values = new ContentValues();
        values.put("y", (byte) 3);
        assertEquals("byte value", Byte.valueOf((byte) 3), values.getAsByte("y"));
    }

    public void testGetAsShort() {
        ContentValues values = new ContentValues();
        values.put("s", (short) 4);
        assertEquals("short value", Short.valueOf((short) 4), values.getAsShort("s"));
    }

    public void testGetAsFloat() {
        ContentValues values = new ContentValues();
        values.put("f", 1.5f);
        assertEquals("float value", Float.valueOf(1.5f), values.getAsFloat("f"));
    }

    public void testGetAsDouble() {
        ContentValues values = new ContentValues();
        values.put("d", 2.5d);
        assertEquals("double value", Double.valueOf(2.5d), values.getAsDouble("d"));
    }

    public void testGetAsByteArray() {
        ContentValues values = new ContentValues();
        byte[] data = new byte[] { 1, 2, 3 };
        values.put("bytes", data);
        byte[] out = values.getAsByteArray("bytes");
        assertNotNull("byte array", out);
        assertTrue("byte array content", Arrays.equals(data, out));
    }

    public void testContainsKey() {
        ContentValues values = new ContentValues();
        values.put("k", 1);
        assertTrue("contains key", values.containsKey("k"));
        assertFalse("does not contain other", values.containsKey("other"));
    }

    public void testRemove() {
        ContentValues values = new ContentValues();
        values.put("k", 1);
        values.remove("k");
        assertFalse("removed key", values.containsKey("k"));
        assertNull("removed value", values.get("k"));
    }

    public void testSize() {
        ContentValues values = new ContentValues();
        values.put("a", 1);
        values.put("b", 2);
        assertEquals("size", 2, values.size());
    }

    public void testKeySet() {
        ContentValues values = new ContentValues();
        values.put("k", 1);
        assertTrue("key set contains key", values.keySet().contains("k"));
    }

    public void testValueSetSize() {
        ContentValues values = new ContentValues();
        values.put("k", 1);
        assertEquals("value set size", 1, values.valueSet().size());
    }

    public void testPutAll() {
        ContentValues a = new ContentValues();
        a.put("a", 1);
        ContentValues b = new ContentValues();
        b.put("b", 2);
        a.putAll(b);
        assertEquals("existing value", Integer.valueOf(1), a.getAsInteger("a"));
        assertEquals("added value", Integer.valueOf(2), a.getAsInteger("b"));
    }

    public void testEquals() {
        ContentValues a = new ContentValues();
        a.put("k", "v");
        ContentValues b = new ContentValues();
        b.put("k", "v");
        assertTrue("equal values", a.equals(b));
    }

    public void testEqualsDifferentValues() {
        ContentValues a = new ContentValues();
        a.put("k", "v");
        ContentValues b = new ContentValues();
        b.put("k", "other");
        assertFalse("different values", a.equals(b));
    }

    public void testHashCode() {
        ContentValues a = new ContentValues();
        a.put("k", "v");
        ContentValues b = new ContentValues();
        b.put("k", "v");
        assertEquals("hash code", a.hashCode(), b.hashCode());
    }

    public void testToStringContainsKey() {
        ContentValues values = new ContentValues();
        values.put("k", "v");
        assertTrue("toString contains key", values.toString().contains("k"));
    }

    public void testParcelRoundTrip() {
        ContentValues values = new ContentValues();
        values.put("s", "text");
        values.put("i", 3);
        Parcel parcel = Parcel.obtain();
        try {
            values.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            ContentValues copy = ContentValues.CREATOR.createFromParcel(parcel);
            assertEquals("equals after parcel", values, copy);
            assertEquals("string survives", "text", copy.getAsString("s"));
            assertEquals("int survives", Integer.valueOf(3), copy.getAsInteger("i"));
        } finally {
            parcel.recycle();
        }
    }
}
