package com.jbr.selftest.tests;

import android.util.DisplayMetrics;
import android.util.TypedValue;

import static com.jbr.selftest.JbrCheck.*;

public class UtilAndroidTypedValueTests {

    private static int complex(int unit, int radix, int mantissa) {
        return (mantissa << TypedValue.COMPLEX_MANTISSA_SHIFT)
                | (radix << TypedValue.COMPLEX_RADIX_SHIFT)
                | unit;
    }

    private static DisplayMetrics metrics(float density, float scaledDensity, float xdpi) {
        DisplayMetrics m = new DisplayMetrics();
        m.density = density;
        m.scaledDensity = scaledDensity;
        m.xdpi = xdpi;
        return m;
    }

    public void testTypeConstants() {
        assertEquals("TYPE_NULL", 0x00, TypedValue.TYPE_NULL);
        assertEquals("TYPE_REFERENCE", 0x01, TypedValue.TYPE_REFERENCE);
        assertEquals("TYPE_ATTRIBUTE", 0x02, TypedValue.TYPE_ATTRIBUTE);
        assertEquals("TYPE_STRING", 0x03, TypedValue.TYPE_STRING);
        assertEquals("TYPE_FLOAT", 0x04, TypedValue.TYPE_FLOAT);
        assertEquals("TYPE_DIMENSION", 0x05, TypedValue.TYPE_DIMENSION);
        assertEquals("TYPE_FRACTION", 0x06, TypedValue.TYPE_FRACTION);
    }

    public void testIntRangeConstants() {
        assertEquals("TYPE_FIRST_INT", 0x10, TypedValue.TYPE_FIRST_INT);
        assertEquals("TYPE_INT_DEC", 0x10, TypedValue.TYPE_INT_DEC);
        assertEquals("TYPE_INT_HEX", 0x11, TypedValue.TYPE_INT_HEX);
        assertEquals("TYPE_INT_BOOLEAN", 0x12, TypedValue.TYPE_INT_BOOLEAN);
        assertEquals("TYPE_LAST_INT", 0x1f, TypedValue.TYPE_LAST_INT);
    }

    public void testColorRangeConstants() {
        assertEquals("TYPE_FIRST_COLOR_INT", 0x1c, TypedValue.TYPE_FIRST_COLOR_INT);
        assertEquals("TYPE_INT_COLOR_ARGB8", 0x1c, TypedValue.TYPE_INT_COLOR_ARGB8);
        assertEquals("TYPE_INT_COLOR_RGB8", 0x1d, TypedValue.TYPE_INT_COLOR_RGB8);
        assertEquals("TYPE_INT_COLOR_ARGB4", 0x1e, TypedValue.TYPE_INT_COLOR_ARGB4);
        assertEquals("TYPE_INT_COLOR_RGB4", 0x1f, TypedValue.TYPE_INT_COLOR_RGB4);
        assertEquals("TYPE_LAST_COLOR_INT", 0x1f, TypedValue.TYPE_LAST_COLOR_INT);
    }

    public void testComplexUnitConstants() {
        assertEquals("COMPLEX_UNIT_SHIFT", 0, TypedValue.COMPLEX_UNIT_SHIFT);
        assertEquals("COMPLEX_UNIT_MASK", 0xf, TypedValue.COMPLEX_UNIT_MASK);
        assertEquals("COMPLEX_UNIT_PX", 0, TypedValue.COMPLEX_UNIT_PX);
        assertEquals("COMPLEX_UNIT_DIP", 1, TypedValue.COMPLEX_UNIT_DIP);
        assertEquals("COMPLEX_UNIT_SP", 2, TypedValue.COMPLEX_UNIT_SP);
        assertEquals("COMPLEX_UNIT_PT", 3, TypedValue.COMPLEX_UNIT_PT);
        assertEquals("COMPLEX_UNIT_IN", 4, TypedValue.COMPLEX_UNIT_IN);
        assertEquals("COMPLEX_UNIT_MM", 5, TypedValue.COMPLEX_UNIT_MM);
        assertEquals("COMPLEX_UNIT_FRACTION", 0, TypedValue.COMPLEX_UNIT_FRACTION);
        assertEquals("COMPLEX_UNIT_FRACTION_PARENT", 1, TypedValue.COMPLEX_UNIT_FRACTION_PARENT);
    }

    public void testComplexRadixAndMantissaConstants() {
        assertEquals("COMPLEX_RADIX_SHIFT", 4, TypedValue.COMPLEX_RADIX_SHIFT);
        assertEquals("COMPLEX_RADIX_MASK", 0x3, TypedValue.COMPLEX_RADIX_MASK);
        assertEquals("COMPLEX_RADIX_23p0", 0, TypedValue.COMPLEX_RADIX_23p0);
        assertEquals("COMPLEX_RADIX_16p7", 1, TypedValue.COMPLEX_RADIX_16p7);
        assertEquals("COMPLEX_RADIX_8p15", 2, TypedValue.COMPLEX_RADIX_8p15);
        assertEquals("COMPLEX_RADIX_0p23", 3, TypedValue.COMPLEX_RADIX_0p23);
        assertEquals("COMPLEX_MANTISSA_SHIFT", 8, TypedValue.COMPLEX_MANTISSA_SHIFT);
        assertEquals("COMPLEX_MANTISSA_MASK", 0xffffff, TypedValue.COMPLEX_MANTISSA_MASK);
    }

    public void testDensityConstants() {
        assertEquals("DENSITY_DEFAULT", 0, TypedValue.DENSITY_DEFAULT);
        assertEquals("DENSITY_NONE", 0xffff, TypedValue.DENSITY_NONE);
    }

    public void testGetComplexUnitPx() {
        TypedValue tv = new TypedValue();
        tv.data = TypedValue.COMPLEX_UNIT_PX;
        assertEquals("getComplexUnit px", TypedValue.COMPLEX_UNIT_PX, tv.getComplexUnit());
    }

    public void testGetComplexUnitExtractsLowNibble() {
        TypedValue tv = new TypedValue();
        tv.data = 0xABCD;
        assertEquals("getComplexUnit low nibble", 0xD, tv.getComplexUnit());
    }

    public void testGetComplexUnitAllNibbles() {
        TypedValue tv = new TypedValue();
        for (int unit = 0; unit <= 0xf; unit++) {
            tv.data = 0xFFFF_FFF0 | unit;
            assertEquals("getComplexUnit " + unit, unit, tv.getComplexUnit());
        }
    }

    public void testIsColorTypeTrueForColorRange() {
        TypedValue tv = new TypedValue();
        for (int type = TypedValue.TYPE_FIRST_COLOR_INT; type <= TypedValue.TYPE_LAST_COLOR_INT; type++) {
            tv.type = type;
            assertTrue("isColorType " + type, tv.isColorType());
        }
    }

    public void testIsColorTypeFalseOutsideColorRange() {
        TypedValue tv = new TypedValue();
        int[] types = {TypedValue.TYPE_NULL, TypedValue.TYPE_INT_DEC, 0x1b, 0x20};
        for (int type : types) {
            tv.type = type;
            assertFalse("isColorType " + type, tv.isColorType());
        }
    }

    public void testComplexToFloatOne() {
        assertEquals("complexToFloat one", 1.0, TypedValue.complexToFloat(complex(0, 0, 0x100)), 0.0001);
    }

    public void testComplexToFloatFractional() {
        assertEquals("complexToFloat 1.5", 1.5, TypedValue.complexToFloat(complex(0, 0, 0x180)), 0.0001);
    }

    public void testComplexToFloatRadix16p7() {
        assertEquals("complexToFloat 16p7", 1.0, TypedValue.complexToFloat(complex(0, 1, 0x80)), 0.0001);
    }

    public void testComplexToFloatRadix8p15() {
        assertEquals("complexToFloat 8p15", 1.0, TypedValue.complexToFloat(complex(0, 2, 0x8000)), 0.0001);
    }

    public void testComplexToFloatRadix0p23() {
        assertEquals("complexToFloat 0p23", 1.0, TypedValue.complexToFloat(complex(0, 3, 0x800000)), 0.0001);
    }

    public void testComplexToFloatZero() {
        assertEquals("complexToFloat zero", 0.0, TypedValue.complexToFloat(0), 0.0);
    }

    public void testApplyDimensionPx() {
        assertEquals("applyDimension px", 7.0, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PX, 7, metrics(2, 3, 160)), 0.0001);
    }

    public void testApplyDimensionDip() {
        assertEquals("applyDimension dip", 14.0, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 7, metrics(2, 3, 160)), 0.0001);
    }

    public void testApplyDimensionSp() {
        assertEquals("applyDimension sp", 21.0, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 7, metrics(2, 3, 160)), 0.0001);
    }

    public void testApplyDimensionPt() {
        assertEquals("applyDimension pt", 160.0, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PT, 72, metrics(2, 3, 160)), 0.0001);
    }

    public void testApplyDimensionIn() {
        assertEquals("applyDimension in", 320.0, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_IN, 2, metrics(2, 3, 160)), 0.0001);
    }

    public void testApplyDimensionMm() {
        assertEquals("applyDimension mm", 160.0, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 25.4f, metrics(2, 3, 160)), 0.001);
    }

    public void testApplyDimensionUnknownUnit() {
        assertEquals("applyDimension unknown", 0.0, TypedValue.applyDimension(99, 7, metrics(2, 3, 160)), 0.0);
    }

    public void testComplexToDimensionPx() {
        assertEquals("complexToDimension px", 1.0, TypedValue.complexToDimension(complex(TypedValue.COMPLEX_UNIT_PX, 0, 0x100), metrics(2, 3, 160)), 0.0001);
    }

    public void testComplexToDimensionDip() {
        assertEquals("complexToDimension dip", 2.0, TypedValue.complexToDimension(complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100), metrics(2, 3, 160)), 0.0001);
    }

    public void testComplexToDimensionSp() {
        assertEquals("complexToDimension sp", 3.0, TypedValue.complexToDimension(complex(TypedValue.COMPLEX_UNIT_SP, 0, 0x100), metrics(2, 3, 160)), 0.0001);
    }

    public void testComplexToDimensionPt() {
        assertEquals("complexToDimension pt", 160.0 / 72.0, TypedValue.complexToDimension(complex(TypedValue.COMPLEX_UNIT_PT, 0, 0x100), metrics(2, 3, 160)), 0.001);
    }

    public void testComplexToDimensionIn() {
        assertEquals("complexToDimension in", 160.0, TypedValue.complexToDimension(complex(TypedValue.COMPLEX_UNIT_IN, 0, 0x100), metrics(2, 3, 160)), 0.0001);
    }

    public void testComplexToDimensionMm() {
        assertEquals("complexToDimension mm", 160.0 / 25.4, TypedValue.complexToDimension(complex(TypedValue.COMPLEX_UNIT_MM, 0, 0x100), metrics(2, 3, 160)), 0.001);
    }

    public void testComplexToDimensionPixelOffsetTruncates() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100);
        assertEquals("complexToDimensionPixelOffset truncates", 1, TypedValue.complexToDimensionPixelOffset(data, metrics(1.9f, 1, 160)));
    }

    public void testComplexToDimensionPixelOffsetPx() {
        int data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 0x100);
        assertEquals("complexToDimensionPixelOffset px", 1, TypedValue.complexToDimensionPixelOffset(data, metrics(2, 3, 160)));
    }

    public void testComplexToDimensionPixelOffsetUnknownUnit() {
        assertEquals("complexToDimensionPixelOffset unknown", 0, TypedValue.complexToDimensionPixelOffset(complex(99, 0, 0x100), metrics(2, 3, 160)));
    }

    public void testComplexToDimensionPixelSizeRoundsUp() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100);
        assertEquals("complexToDimensionPixelSize rounds up", 2, TypedValue.complexToDimensionPixelSize(data, metrics(1.5f, 1, 160)));
    }

    public void testComplexToDimensionPixelSizeRoundsDown() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100);
        assertEquals("complexToDimensionPixelSize rounds down", 1, TypedValue.complexToDimensionPixelSize(data, metrics(1.4f, 1, 160)));
    }

    public void testComplexToDimensionPixelSizePositiveMinimum() {
        int data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100);
        assertEquals("complexToDimensionPixelSize positive minimum", 1, TypedValue.complexToDimensionPixelSize(data, metrics(0.1f, 1, 160)));
    }

    public void testComplexToDimensionPixelSizeZero() {
        assertEquals("complexToDimensionPixelSize zero", 0, TypedValue.complexToDimensionPixelSize(0, metrics(2, 3, 160)));
    }

    public void testGetDimensionPx() {
        TypedValue tv = new TypedValue();
        tv.data = complex(TypedValue.COMPLEX_UNIT_PX, 0, 0x500);
        assertEquals("getDimension px", 5.0, tv.getDimension(metrics(2, 3, 160)), 0.0001);
    }

    public void testGetDimensionDip() {
        TypedValue tv = new TypedValue();
        tv.data = complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100);
        assertEquals("getDimension dip", 2.0, tv.getDimension(metrics(2, 3, 160)), 0.0001);
    }

    public void testGetDimensionSp() {
        TypedValue tv = new TypedValue();
        tv.data = complex(TypedValue.COMPLEX_UNIT_SP, 0, 0x100);
        assertEquals("getDimension sp", 3.0, tv.getDimension(metrics(2, 3, 160)), 0.0001);
    }

    public void testComplexToFraction() {
        assertEquals("complexToFraction", 2.0, TypedValue.complexToFraction(complex(TypedValue.COMPLEX_UNIT_FRACTION, 0, 0x100), 2, 3), 0.0001);
    }

    public void testComplexToFractionParent() {
        assertEquals("complexToFraction parent", 3.0, TypedValue.complexToFraction(complex(TypedValue.COMPLEX_UNIT_FRACTION_PARENT, 0, 0x100), 2, 3), 0.0001);
    }

    public void testComplexToFractionUnknownUnit() {
        assertEquals("complexToFraction unknown", 0.0, TypedValue.complexToFraction(complex(5, 0, 0x100), 2, 3), 0.0);
    }

    public void testComplexToFractionZero() {
        assertEquals("complexToFraction zero", 0.0, TypedValue.complexToFraction(0, 2, 3), 0.0);
    }

    public void testGetFraction() {
        TypedValue tv = new TypedValue();
        tv.data = complex(TypedValue.COMPLEX_UNIT_FRACTION, 0, 0x100);
        assertEquals("getFraction", 2.0, tv.getFraction(2, 3), 0.0001);
    }

    public void testGetFractionParent() {
        TypedValue tv = new TypedValue();
        tv.data = complex(TypedValue.COMPLEX_UNIT_FRACTION_PARENT, 0, 0x100);
        assertEquals("getFraction parent", 3.0, tv.getFraction(2, 3), 0.0001);
    }

    public void testGetFloat() {
        TypedValue tv = new TypedValue();
        tv.data = Float.floatToIntBits(1.5f);
        assertEquals("getFloat", 1.5, tv.getFloat(), 0.0);
    }

    public void testGetFloatNegative() {
        TypedValue tv = new TypedValue();
        tv.data = Float.floatToIntBits(-2.25f);
        assertEquals("getFloat negative", -2.25, tv.getFloat(), 0.0);
    }

    public void testCoerceToStringString() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_STRING;
        tv.string = "hello";
        assertEquals("coerceToString string", "hello", tv.coerceToString());
    }

    public void testCoerceToStringStringNull() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_STRING;
        tv.string = null;
        assertNull("coerceToString null string", tv.coerceToString());
    }

    public void testCoerceToStringIntDelegates() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_INT_DEC;
        tv.data = 42;
        assertEquals("coerceToString int delegates", "42", tv.coerceToString());
    }

    public void testCoerceToStringNull() {
        assertNull("coerceToString TYPE_NULL", TypedValue.coerceToString(TypedValue.TYPE_NULL, 1));
    }

    public void testCoerceToStringReference() {
        assertEquals("coerceToString reference", "@1234", TypedValue.coerceToString(TypedValue.TYPE_REFERENCE, 1234));
    }

    public void testCoerceToStringAttribute() {
        assertEquals("coerceToString attribute", "?1234", TypedValue.coerceToString(TypedValue.TYPE_ATTRIBUTE, 1234));
    }

    public void testCoerceToStringFloat() {
        assertEquals("coerceToString float", "1.5", TypedValue.coerceToString(TypedValue.TYPE_FLOAT, Float.floatToIntBits(1.5f)));
    }

    public void testCoerceToStringDimension() {
        assertEquals("coerceToString dimension", "1.0dip", TypedValue.coerceToString(TypedValue.TYPE_DIMENSION, complex(TypedValue.COMPLEX_UNIT_DIP, 0, 0x100)));
    }

    public void testCoerceToStringFraction() {
        assertEquals("coerceToString fraction", "100.0%", TypedValue.coerceToString(TypedValue.TYPE_FRACTION, complex(TypedValue.COMPLEX_UNIT_FRACTION, 0, 0x100)));
    }

    public void testCoerceToStringFractionParent() {
        assertEquals("coerceToString fraction parent", "100.0%p", TypedValue.coerceToString(TypedValue.TYPE_FRACTION, complex(TypedValue.COMPLEX_UNIT_FRACTION_PARENT, 0, 0x100)));
    }

    public void testCoerceToStringHex() {
        assertEquals("coerceToString hex", "0x1f", TypedValue.coerceToString(TypedValue.TYPE_INT_HEX, 0x1f));
    }

    public void testCoerceToStringBoolean() {
        assertEquals("coerceToString boolean true", "true", TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 1));
        assertEquals("coerceToString boolean false", "false", TypedValue.coerceToString(TypedValue.TYPE_INT_BOOLEAN, 0));
    }

    public void testCoerceToStringColor() {
        assertEquals("coerceToString color", "#ffff0000", TypedValue.coerceToString(TypedValue.TYPE_INT_COLOR_ARGB8, 0xffff0000));
        assertEquals("coerceToString color rgb4", "#abc", TypedValue.coerceToString(TypedValue.TYPE_INT_COLOR_RGB4, 0xabc));
    }

    public void testCoerceToStringPlainInt() {
        assertEquals("coerceToString int dec", "-5", TypedValue.coerceToString(TypedValue.TYPE_INT_DEC, -5));
        assertEquals("coerceToString int range", "7", TypedValue.coerceToString(0x1b, 7));
    }

    public void testCoerceToStringUnknown() {
        assertNull("coerceToString unknown", TypedValue.coerceToString(0x07, 1));
        assertNull("coerceToString above range", TypedValue.coerceToString(0x20, 1));
    }

    public void testCoerceToStringStringTypeReturnsNull() {
        assertNull("coerceToString TYPE_STRING static", TypedValue.coerceToString(TypedValue.TYPE_STRING, 1));
    }

    public void testSetToCopiesFields() {
        TypedValue src = new TypedValue();
        src.type = TypedValue.TYPE_STRING;
        src.string = "s";
        src.data = 7;
        src.assetCookie = 3;
        src.resourceId = 9;
        src.density = 2;
        TypedValue dst = new TypedValue();
        dst.setTo(src);
        assertEquals("setTo type", src.type, dst.type);
        assertEquals("setTo string", src.string, dst.string);
        assertEquals("setTo data", src.data, dst.data);
        assertEquals("setTo assetCookie", src.assetCookie, dst.assetCookie);
        assertEquals("setTo resourceId", src.resourceId, dst.resourceId);
        assertEquals("setTo density", src.density, dst.density);
    }

    public void testSetToOverwritesPrevious() {
        TypedValue src = new TypedValue();
        src.type = TypedValue.TYPE_INT_DEC;
        src.data = 5;
        TypedValue dst = new TypedValue();
        dst.type = TypedValue.TYPE_FLOAT;
        dst.data = 99;
        dst.string = "old";
        dst.setTo(src);
        assertEquals("setTo overwrite type", TypedValue.TYPE_INT_DEC, dst.type);
        assertEquals("setTo overwrite data", 5, dst.data);
        assertNull("setTo overwrite string", dst.string);
    }

    public void testToStringDefault() {
        assertEquals("toString default", "TypedValue{t=0x0/d=0x0}", new TypedValue().toString());
    }

    public void testToStringString() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_STRING;
        tv.string = "hi";
        assertEquals("toString string", "TypedValue{t=0x3/d=0x0 \"hi\"}", tv.toString());
    }

    public void testToStringStringNull() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_STRING;
        tv.string = null;
        assertEquals("toString null string", "TypedValue{t=0x3/d=0x0 \"<null>\"}", tv.toString());
    }

    public void testToStringAssetAndResource() {
        TypedValue tv = new TypedValue();
        tv.type = TypedValue.TYPE_INT_DEC;
        tv.data = 255;
        tv.assetCookie = 5;
        tv.resourceId = 0x7f010000;
        assertEquals("toString asset and resource", "TypedValue{t=0x10/d=0xff a=5 r=0x7f010000}", tv.toString());
    }

    public void testSourceResourceIdDefault() {
        assertEquals("sourceResourceId default", 0, new TypedValue().sourceResourceId);
    }

    public void testSourceResourceIdAssign() {
        TypedValue tv = new TypedValue();
        tv.sourceResourceId = 42;
        assertEquals("sourceResourceId assign", 42, tv.sourceResourceId);
    }
}
