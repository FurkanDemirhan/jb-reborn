package com.jbr.selftest.tests;

import android.util.Size;
import android.util.SizeF;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

public class SizeAndSizeFTests {

    private static void assertNear(String msg, float expected, float actual) {
        assertTrue(msg + " expected " + expected + " got " + actual,
                Math.abs(expected - actual) < 0.0001f);
    }

    // ---------- android.util.Size ----------

    public void testSizeWidthHeight() {
        Size s = new Size(3, 4);
        assertEquals("Size.getWidth", 3, s.getWidth());
        assertEquals("Size.getHeight", 4, s.getHeight());
    }

    public void testSizeNegativeDimensions() {
        Size s = new Size(-1, -2);
        assertEquals("negative width kept", -1, s.getWidth());
        assertEquals("negative height kept", -2, s.getHeight());
    }

    public void testSizeZero() {
        Size s = new Size(0, 0);
        assertEquals("zero width", 0, s.getWidth());
        assertEquals("zero height", 0, s.getHeight());
    }

    public void testSizeToString() {
        assertEquals("Size.toString", "3x4", new Size(3, 4).toString());
    }

    public void testSizeToStringNegative() {
        assertEquals("negative Size.toString", "-3x-4", new Size(-3, -4).toString());
    }

    public void testSizeEqualsSameValues() {
        assertTrue("equal sizes", new Size(3, 4).equals(new Size(3, 4)));
    }

    public void testSizeEqualsSelf() {
        Size s = new Size(3, 4);
        assertTrue("size equals itself", s.equals(s));
    }

    public void testSizeEqualsDifferentWidth() {
        assertFalse("different width", new Size(3, 4).equals(new Size(5, 4)));
    }

    public void testSizeEqualsDifferentHeight() {
        assertFalse("different height", new Size(3, 4).equals(new Size(3, 5)));
    }

    public void testSizeEqualsNull() {
        assertFalse("Size not equal null", new Size(1, 1).equals(null));
    }

    public void testSizeEqualsOtherType() {
        assertFalse("Size not equal String", new Size(1, 1).equals("1x1"));
    }

    public void testSizeHashCodeEqualObjects() {
        assertEquals("equal sizes share hashCode",
                new Size(7, 9).hashCode(), new Size(7, 9).hashCode());
    }

    public void testParseSizeWithX() {
        assertEquals("parseSize(\"3x4\")", new Size(3, 4), Size.parseSize("3x4"));
    }

    public void testParseSizeWithStar() {
        assertEquals("parseSize(\"3*4\")", new Size(3, 4), Size.parseSize("3*4"));
    }

    public void testParseSizeSigned() {
        assertEquals("parseSize(\"-3x-6\")", new Size(-3, -6), Size.parseSize("-3x-6"));
        assertEquals("parseSize(\"3*+6\")", new Size(3, 6), Size.parseSize("3*+6"));
    }

    public void testParseSizeZero() {
        assertEquals("parseSize(\"0x0\")", new Size(0, 0), Size.parseSize("0x0"));
    }

    public void testParseSizeRoundTrip() {
        Size s = new Size(-10, 20);
        assertEquals("parseSize(toString)", s, Size.parseSize(s.toString()));
    }

    public void testParseSizeExtremes() {
        Size s = new Size(Integer.MAX_VALUE, Integer.MIN_VALUE);
        assertEquals("parseSize(MAX x MIN)", s,
                Size.parseSize(Integer.MAX_VALUE + "x" + Integer.MIN_VALUE));
    }

    public void testParseSizeNullThrows() {
        try {
            Size.parseSize(null);
            fail("parseSize(null) should throw NullPointerException");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testParseSizeNoSeparatorThrows() {
        try {
            Size.parseSize("4 by 3");
            fail("parseSize(\"4 by 3\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeMissingHeightThrows() {
        try {
            Size.parseSize("3x");
            fail("parseSize(\"3x\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeMissingWidthThrows() {
        try {
            Size.parseSize("x3");
            fail("parseSize(\"x3\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeEmptyThrows() {
        try {
            Size.parseSize("");
            fail("parseSize(\"\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeOverflowThrows() {
        try {
            Size.parseSize("2147483648x1");
            fail("overflowing width should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeExtraSeparatorThrows() {
        try {
            Size.parseSize("3x4x5");
            fail("parseSize(\"3x4x5\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    // ---------- android.util.SizeF ----------

    public void testSizeFWidthHeight() {
        SizeF s = new SizeF(1.5f, 2.5f);
        assertNear("SizeF.getWidth", 1.5f, s.getWidth());
        assertNear("SizeF.getHeight", 2.5f, s.getHeight());
    }

    public void testSizeFAllowsNegativeAndZero() {
        SizeF s = new SizeF(-1.0f, 0.0f);
        assertNear("negative width kept", -1.0f, s.getWidth());
        assertNear("zero height kept", 0.0f, s.getHeight());
    }

    public void testSizeFRejectsNaN() {
        try {
            new SizeF(Float.NaN, 1.0f);
            fail("NaN width should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            new SizeF(1.0f, Float.NaN);
            fail("NaN height should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testSizeFRejectsInfinite() {
        try {
            new SizeF(Float.POSITIVE_INFINITY, 1.0f);
            fail("infinite width should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            new SizeF(1.0f, Float.NEGATIVE_INFINITY);
            fail("infinite height should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testSizeFEqualsSameValues() {
        assertTrue("equal SizeF", new SizeF(1.5f, 2.5f).equals(new SizeF(1.5f, 2.5f)));
    }

    public void testSizeFEqualsSelf() {
        SizeF s = new SizeF(1.5f, 2.5f);
        assertTrue("SizeF equals itself", s.equals(s));
    }

    public void testSizeFEqualsDifferent() {
        assertFalse("different width", new SizeF(1.5f, 2.5f).equals(new SizeF(2.5f, 2.5f)));
        assertFalse("different height", new SizeF(1.5f, 2.5f).equals(new SizeF(1.5f, 3.5f)));
    }

    public void testSizeFEqualsNull() {
        assertFalse("SizeF not equal null", new SizeF(1.0f, 1.0f).equals(null));
    }

    public void testSizeFEqualsOtherType() {
        assertFalse("SizeF not equal String", new SizeF(1.0f, 1.0f).equals("1x1"));
    }

    public void testSizeFHashCodeEqualObjects() {
        assertEquals("equal SizeF share hashCode",
                new SizeF(1.5f, 2.5f).hashCode(), new SizeF(1.5f, 2.5f).hashCode());
    }

    public void testSizeFToString() {
        String s = new SizeF(1.0f, 2.0f).toString();
        assertTrue("toString contains separator, was " + s, s.indexOf('x') > 0);
        assertTrue("toString starts with width, was " + s, s.startsWith("1.0"));
        assertTrue("toString ends with height, was " + s, s.endsWith("2.0"));
    }

    public void testParseSizeFWithStar() {
        assertEquals("parseSizeF(\"3.2*6\")", new SizeF(3.2f, 6.0f), SizeF.parseSizeF("3.2*6"));
    }

    public void testParseSizeFWithX() {
        assertEquals("parseSizeF(\"1x2\")", new SizeF(1.0f, 2.0f), SizeF.parseSizeF("1x2"));
    }

    public void testParseSizeFSigned() {
        assertEquals("parseSizeF(\"-3x-6\")", new SizeF(-3.0f, -6.0f), SizeF.parseSizeF("-3x-6"));
    }

    public void testParseSizeFRoundTrip() {
        SizeF s = new SizeF(1.25f, -7.5f);
        assertEquals("parseSizeF(toString)", s, SizeF.parseSizeF(s.toString()));
    }

    public void testParseSizeFNullThrows() {
        try {
            SizeF.parseSizeF(null);
            fail("parseSizeF(null) should throw NullPointerException");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testParseSizeFNoSeparatorThrows() {
        try {
            SizeF.parseSizeF("4 by 3");
            fail("parseSizeF(\"4 by 3\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeFNaNThrows() {
        try {
            SizeF.parseSizeF("NaNx1");
            fail("parseSizeF(\"NaNx1\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeFInfinityThrows() {
        try {
            SizeF.parseSizeF("1xInfinity");
            fail("parseSizeF(\"1xInfinity\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    public void testParseSizeFMissingPartsThrow() {
        try {
            SizeF.parseSizeF("x1");
            fail("parseSizeF(\"x1\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
        try {
            SizeF.parseSizeF("1x");
            fail("parseSizeF(\"1x\") should throw NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }
}
