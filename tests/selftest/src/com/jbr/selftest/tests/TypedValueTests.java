package com.jbr.selftest.tests;

import android.util.DisplayMetrics;
import android.util.TypedValue;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class TypedValueTests {

    private static DisplayMetrics metrics() {
        DisplayMetrics m = new DisplayMetrics();
        m.density = 1.5f;
        m.scaledDensity = 2.0f;
        m.xdpi = 72.0f;
        m.ydpi = 72.0f;
        return m;
    }

    private static void assertNear(String msg, float expected, float actual) {
        assertTrue(msg + " expected " + expected + " got " + actual,
                Math.abs(expected - actual) < 0.0001f);
    }

    private static int complex(int unit, int radix, int mantissa) {
        return ((unit & TypedValue.COMPLEX_UNIT_MASK) << TypedValue.COMPLEX_UNIT_SHIFT)
                | ((radix & TypedValue.COMPLEX_RADIX_MASK) << TypedValue.COMPLEX_RADIX_SHIFT)
                | ((mantissa & TypedValue.COMPLEX_MANTISSA_MASK) << TypedValue.COMPLEX_MANTISSA_SHIFT);
    }

    public void testTypeConstants() {
        assertEquals("TYPE_NULL", 0, TypedValue.TYPE_NULL);
        assertEquals("TYPE_REFERENCE", 1, TypedValue.TYPE_REFERENCE);
        assertEquals("TYPE_ATTRIBUTE", 2, TypedValue.TYPE_ATTRIBUTE);
        assertEquals("TYPE_STRING", 3, TypedValue.TYPE_STRING);
        assertEquals("TYPE_FLOAT", 4, TypedValue.TYPE_FLOAT);
        assertEquals("TYPE_DIMENSION", 5, TypedValue.TYPE_DIMENSION);
        assertEquals("TYPE_FRACTION", 6, TypedValue.TYPE_FRACTION);
    }

    public void testIntTypeConstants() {
        assertEquals("TYPE_INT_DEC", 0x10, TypedValue.TYPE_INT_DEC);
        assertEquals("TYPE_INT_HEX", 0x11, TypedValue.TYPE_INT_HEX);
        assertEquals("TYPE_INT_BOOLEAN", 0x12, TypedValue.TYPE_INT_BOOLEAN);
        assertEquals("TYPE_FIRST_INT", TypedValue.TYPE_INT_DEC, TypedValue.TYPE_FIRST_INT);
        assertEquals("TYPE_LAST_INT", 0x1f, TypedValue.TYPE_LAST_INT);
    }

    public void testColorTypeConstants() {
        assertEquals("TYPE_INT_COLOR_ARGB8", 0x1c, TypedValue.TYPE_INT_COLOR_ARGB8);
        assertEquals("TYPE_INT_COLOR_RGB8", 0x1d, TypedValue.TYPE_INT_COLOR_RGB8);
        assertEquals("TYPE_INT_COLOR_ARGB4", 0x1e, TypedValue.TYPE_INT_COLOR_ARGB4);
        assertEquals("TYPE_INT_COLOR_RGB4", 0x1f, TypedValue.TYPE_INT_COLOR_RGB4);
        assertEquals("TYPE_FIRST_COLOR_INT", 0x1c, TypedValue.TYPE_FIRST_COLOR_INT);
        assertEquals("TYPE_LAST_COLOR_INT", 0x1f, TypedValue.TYPE_LAST_COLOR_INT);
    }

    public void testComplexConstants() {
        assertEquals("COMPLEX_UNIT_SHIFT", 0, TypedValue.COMPLEX_UNIT_SHIFT);
        assertEquals("COMPLEX_UNIT_MASK", 0xf, TypedValue.COMPLEX_UNIT_MASK);
        assertEquals("COMPLEX_UNIT_PX", 0, TypedValue.COMPLEX_UNIT_PX);
        assertEquals("COMPLEX_UNIT_DIP", 1, TypedValue.COMPLEX_UNIT_DIP);
        assertEquals("COMPLEX_UNIT_SP", 2, TypedValue.COMPLEX_UNIT_SP);
        assertEquals("COMPLEX_UNIT_PT", 3, TypedValue.COMPLEX_UNIT_PT);
        assertEquals("COMPLEX_UNIT_IN", 4, TypedValue.COMPLEX_UNIT_IN);
        assertEquals("COMPLEX_UNIT_MM", 5, TypedValue.COMPLEX_UNIT_MM);
        assertEquals("COMPLEX_RADIX_SHIFT", 4, TypedValue.COMPLEX_RADIX_SHIFT);
        assertEquals("COMPLEX_MANTISSA_SHIFT", 8, TypedValue.COMPLEX_MANTISSA_SHIFT);
    }

    public void testDensityConstants() {
        assertEquals("DENSITY_DEFAULT", 0, TypedValue.DENSITY_DEFAULT);
        assertEquals("DENSITY_NONE", 0xffff, TypedValue.DENSITY_NONE);
    }

    public void testGetFloat() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_FLOAT;
        tv.data = Float.floatToIntBits(2.25f);
        assertNear("getFloat", 2.25f, tv.getFloat());
    }

    public void testComplexToFloatRadix23p0() {
        assertNear("radix 23p0", 3.0f,
                TypedValue.complexToFloat(complex(0, TypedValue.COMPLEX_RADIX_23p0, 3)));
    }

    public void testComplexToFloatRadix16p7() {
        assertNear("radix 16p7", 2.5f,
                TypedValue.complexToFloat(complex(0, TypedValue.COMPLEX_RADIX_16p7, 320)));
    }

    public void testComplexToFloatRadix8p15() {
        assertNear("radix 8p15", 0.5f,
                TypedValue.complexToFloat(complex(0, TypedValue.COMPLEX_RADIX_8p15, 16384)));
    }

    public void testComplexToFloatRadix0p23() {
        assertNear("radix 0p23", 0.5f,
                TypedValue.complexToFloat(complex(0, TypedValue.COMPLEX_RADIX_0p23, 4194304)));
    }

    public void testGetComplexUnit() {
        TypedValue tv = new TypedValue();
        tv.data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 2);
        assertEquals("dip unit", TypedValue.COMPLEX_UNIT_DIP, tv.getComplexUnit());
        tv.data = complex(TypedValue.COMPLEX_UNIT_MM, 0, 2);
        assertEquals("mm unit", TypedValue.COMPLEX_UNIT_MM, tv.getComplexUnit());
        tv.data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 2);
        assertEquals("px unit", TypedValue.COMPLEX_UNIT_PX, tv.getComplexUnit());
    }

    public void testIsColorType() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_INT_COLOR_ARGB8;
        assertTrue("ARGB8 is color", tv.isColorType());
        tv.type = TypedValue.TYPE_INT_COLOR_RGB4;
        assertTrue("RGB4 is color", tv.isColorType());
        tv.type = TypedValue.TYPE_INT_DEC;
        assertFalse("INT_DEC is not color", tv.isColorType());
        tv.type = TypedValue.TYPE_NULL;
        assertFalse("NULL is not color", tv.isColorType());
        tv.type = TypedValue.TYPE_STRING;
        assertFalse("STRING is not color", tv.isColorType());
    }

    public void testApplyDimensionPx() {
        assertNear("px", 5.0f, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PX, 5.0f, metrics()));
    }

    public void testApplyDimensionDip() {
        assertNear("dip", 3.0f, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2.0f, metrics()));
    }

    public void testApplyDimensionSp() {
        assertNear("sp", 4.0f, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 2.0f, metrics()));
    }

    public void testApplyDimensionPt() {
        assertNear("pt", 72.0f, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PT, 72.0f, metrics()));
    }

    public void testApplyDimensionIn() {
        assertNear("in", 144.0f, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_IN, 2.0f, metrics()));
    }

    public void testApplyDimensionMm() {
        assertNear("mm", 72.0f, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 25.4f, metrics()));
    }

    public void testApplyDimensionUnknownUnit() {
        assertNear("unknown unit", 0.0f,
                TypedValue.applyDimension(6, 10.0f, metrics()));
    }

    public void testComplexToDimensionPx() {
        int data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 5);
        assertNear("px dimension", 5.0f, TypedValue.complexToDimension(data, metrics()));
    }

    public void testComplexToDimensionDip() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 2);
        assertNear("dip dimension", 3.0f, TypedValue.complexToDimension(data, metrics()));
    }

    public void testComplexToDimensionPixelOffsetTruncates() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, TypedValue.COMPLEX_RADIX_16p7, 320);
        // 2.5 dip * 1.5 density = 3.75 -> truncated to 3
        assertEquals("pixel offset", 3, TypedValue.complexToDimensionPixelOffset(data, metrics()));
    }

    public void testComplexToDimensionPixelSizeRounds() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, TypedValue.COMPLEX_RADIX_16p7, 320);
        // 3.75 -> rounded to 4
        assertEquals("pixel size", 4, TypedValue.complexToDimensionPixelSize(data, metrics()));
    }

    public void testComplexToDimensionPixelSizeMinimumOne() {
        int data = complex(TypedValue.COMPLEX_UNIT_PX, TypedValue.COMPLEX_RADIX_16p7, 26);
        // 0.203125 px -> at least 1
        assertEquals("non-zero small size becomes 1", 1,
                TypedValue.complexToDimensionPixelSize(data, metrics()));
    }

    public void testComplexToDimensionPixelSizeZero() {
        int data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 0);
        assertEquals("zero stays zero", 0, TypedValue.complexToDimensionPixelSize(data, metrics()));
    }

    public void testComplexToDimensionPixelSizeNegative() {
        int data = complex(TypedValue.COMPLEX_UNIT_PX, 0, -1);
        assertEquals("negative stays negative", -1,
                TypedValue.complexToDimensionPixelSize(data, metrics()));
    }

    public void testGetDimension() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_DIMENSION;
        tv.data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 7);
        assertNear("getDimension", 7.0f, tv.getDimension(metrics()));
    }

    public void testComplexToFraction() {
        int data = complex(TypedValue.COMPLEX_UNIT_FRACTION, 0, 1);
        assertNear("fraction of base", 3.0f, TypedValue.complexToFraction(data, 3.0f, 5.0f));
    }

    public void testComplexToFractionParent() {
        int data = complex(TypedValue.COMPLEX_UNIT_FRACTION_PARENT, 0, 1);
        assertNear("fraction of parent", 5.0f, TypedValue.complexToFraction(data, 3.0f, 5.0f));
    }

    public void testComplexToFractionUnknownUnit() {
        int data = complex(3, 0, 1);
        assertNear("unknown fraction unit", 0.0f, TypedValue.complexToFraction(data, 3.0f, 5.0f));
    }

    public void testGetFraction() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_FRACTION;
        tv.data = complex(TypedValue.COMPLEX_UNIT_FRACTION, 0, 2);
        assertNear("getFraction", 8.0f, tv.getFraction(4.0f, 100.0f));
    }

    public void testCoerceToStringNull() {
        assertNull("TYPE_NULL coerces to null", TypedValue.coerceToString(TypedValue.TYPE_NULL, 0));
    }

    public void testCoerceToStringReference() {
        int data = 0x7f010001;
        assertEquals("reference", "@" + data, TypedValue.coerceToString(TypedValue.TYPE_REFERENCE, data));
    }

    public void testCoerceToStringAttribute() {
        int data = 0x01010000;
        assertEquals("attribute", "?" + data, TypedValue.coerceToString(TypedValue.TYPE_ATTRIBUTE, data));
    }

    public void testCoerceToStringFloat() {
        assertEquals("float", Float.toString(1.5f),
                TypedValue.coerceToString(TypedValue.TYPE_FLOAT, Float.floatToIntBits(1.5f)));
    }

    public void testCoerceToStringDimension() {
        int data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 3);
        assertEquals("dimension px", "3.0px",
                TypedValue.coerceToString(TypedValue.TYPE_DIMENSION, data));
        int dip = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 3);
        assertEquals("dimension dip", "3.0dip",
                TypedValue.coerceToString(TypedValue.TYPE_DIMENSION, dip));
    }

    public void testCoerceToStringFraction() {
        int data = complex(TypedValue.COMPLEX_UNIT_FRACTION, 0, 1);
        assertEquals("fraction", "100.0%",
                TypedValue.coerceToString(TypedValue.TYPE_FRACTION, data));
        int parent = complex(TypedValue.COMPLEX_UNIT_FRACTION_PARENT, 0, 1);
        assertEquals("parent fraction", "100.0%p",
                TypedValue.coerceToString(TypedValue.TYPE_FRACTION, parent));
    }

    public void testCoerceToStringHex() {
        assertEquals("hex", "0xff", TypedValue.coerceToString(TypedValue.TYPE_INT_HEX, 255));
    }

    public void testCoerceToStringBoolean() {
        assertEquals("true", "true", TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 1));
        assertEquals("false", "false", TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 0));
        assertEquals("non-zero is true", "true",
                TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 2));
    }

    public void testCoerceToStringColor() {
        assertEquals("color", "#ffff0000",
                TypedValue.coerceToString(TypedValue.TYPE_INT_COLOR_ARGB8, 0xffff0000));
    }

    public void testCoerceToStringDecimal() {
        assertEquals("decimal", "42", TypedValue.coerceToString(TypedValue.TYPE_INT_DEC, 42));
    }

    public void testCoerceToStringUnknownType() {
        assertNull("unknown type", TypedValue.coerceToString(0x07, 0));
    }

    public void testInstanceCoerceToStringString() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_STRING;
        tv.string = "hi";
        assertEquals("string type", "hi", tv.coerceToString().toString());
    }

    public void testInstanceCoerceToStringInt() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_INT_DEC;
        tv.data = 5;
        assertEquals("int type", "5", tv.coerceToString().toString());
    }

    public void testSetTo() {
        TypedValue a = new TypedValue();
        a.type = TypedValue.TYPE_STRING;
        a.string = "s";
        a.data = 11;
        a.assetCookie = 2;
        a.resourceId = 3;
        a.density = 240;
        TypedValue b = new TypedValue();
        b.setTo(a);
        assertEquals("type", TypedValue.TYPE_STRING, b.type);
        assertEquals("string", "s", b.string.toString());
        assertEquals("data", 11, b.data);
        assertEquals("assetCookie", 2, b.assetCookie);
        assertEquals("resourceId", 3, b.resourceId);
        assertEquals("density", 240, b.density);
    }

    public void testToStringContainsFields() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_INT_DEC;
        tv.data = 5;
        String s = tv.toString();
        assertTrue("starts with TypedValue{", s.startsWith("TypedValue{"));
        assertTrue("ends with }", s.endsWith("}"));
        assertTrue("contains type, was " + s, s.indexOf("t=0x10") >= 0);
        assertTrue("contains data, was " + s, s.indexOf("d=0x5") >= 0);
    }

    public void testToStringWithString() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_STRING;
        tv.string = "hello";
        String s = tv.toString();
        assertTrue("contains quoted string, was " + s, s.indexOf("\"hello\"") >= 0);
    }

    public void testSourceResourceIdDefault() {
        assertEquals("sourceResourceId default", 0, new TypedValue().sourceResourceId);
    }
}
