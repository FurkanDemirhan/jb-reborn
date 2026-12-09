package com.jbr.selftest.tests;

import android.util.Size;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.assertFalse;

/**
 * Tests for {@link android.util.Size} against its documented Android 10 behaviour:
 * construction, accessors, equals/hashCode contract, toString and parseSize.
 */
public class UtilAndroidSizeTests {

    private static void assertParseFails(final String input) {
        assertThrows("parseSize(\"" + input + "\") must throw NumberFormatException",
                NumberFormatException.class, () -> Size.parseSize(input));
    }

    // ------------------------------------------------------------------ constructor / accessors

    public void testConstructorStoresWidth() {
        Size s = new Size(480, 800);
        assertEquals("getWidth after new Size(480, 800)", 480, s.getWidth());
    }

    public void testConstructorStoresHeight() {
        Size s = new Size(480, 800);
        assertEquals("getHeight after new Size(480, 800)", 800, s.getHeight());
    }

    public void testConstructorAcceptsZero() {
        Size s = new Size(0, 0);
        assertEquals("width of Size(0,0)", 0, s.getWidth());
        assertEquals("height of Size(0,0)", 0, s.getHeight());
    }

    public void testConstructorAcceptsNegativeValues() {
        Size s = new Size(-10, -20);
        assertEquals("width of Size(-10,-20)", -10, s.getWidth());
        assertEquals("height of Size(-10,-20)", -20, s.getHeight());
    }

    public void testConstructorAcceptsExtremeInts() {
        Size s = new Size(Integer.MAX_VALUE, Integer.MIN_VALUE);
        assertEquals("width of extreme Size", Integer.MAX_VALUE, s.getWidth());
        assertEquals("height of extreme Size", Integer.MIN_VALUE, s.getHeight());
    }

    public void testAccessorsAreStable() {
        Size s = new Size(7, 9);
        assertEquals("first getWidth", 7, s.getWidth());
        assertEquals("second getWidth", 7, s.getWidth());
        assertEquals("first getHeight", 9, s.getHeight());
        assertEquals("second getHeight", 9, s.getHeight());
    }

    // ------------------------------------------------------------------ equals

    public void testEqualsSameInstance() {
        Size s = new Size(3, 4);
        assertTrue("Size must equal itself", s.equals(s));
    }

    public void testEqualsEqualValues() {
        assertTrue("new Size(3,4) equals new Size(3,4)",
                new Size(3, 4).equals(new Size(3, 4)));
    }

    public void testEqualsDifferentWidth() {
        assertFalse("Size(3,4) must not equal Size(5,4)", new Size(3, 4).equals(new Size(5, 4)));
    }

    public void testEqualsDifferentHeight() {
        assertFalse("Size(3,4) must not equal Size(3,5)", new Size(3, 4).equals(new Size(3, 5)));
    }

    public void testEqualsSwappedDimensions() {
        assertFalse("Size(3,4) must not equal Size(4,3)", new Size(3, 4).equals(new Size(4, 3)));
    }

    public void testEqualsNull() {
        assertFalse("Size must not equal null", new Size(3, 4).equals(null));
    }

    public void testEqualsOtherType() {
        assertFalse("Size must not equal a String", new Size(3, 4).equals("3x4"));
    }

    public void testEqualsOtherTypeInteger() {
        assertFalse("Size must not equal an Integer", new Size(3, 4).equals(Integer.valueOf(3)));
    }

    public void testEqualsSymmetric() {
        Size a = new Size(11, 12);
        Size b = new Size(11, 12);
        assertEquals("a.equals(b) must equal b.equals(a)", a.equals(b), b.equals(a));
    }

    public void testEqualsZeroAndNegative() {
        assertTrue("Size(0,0) equals Size(0,0)", new Size(0, 0).equals(new Size(0, 0)));
        assertTrue("Size(-1,-2) equals Size(-1,-2)", new Size(-1, -2).equals(new Size(-1, -2)));
        assertFalse("Size(0,0) must not equal Size(0,-1)", new Size(0, 0).equals(new Size(0, -1)));
    }

    public void testEqualsAfterParse() {
        Size parsed = Size.parseSize("12x34");
        assertTrue("parseSize(\"12x34\") equals new Size(12,34)", parsed.equals(new Size(12, 34)));
    }

    // ------------------------------------------------------------------ hashCode

    public void testHashCodeEqualObjects() {
        assertEquals("equal Sizes must have equal hashCode",
                new Size(100, 200).hashCode(), new Size(100, 200).hashCode());
    }

    public void testHashCodeStable() {
        Size s = new Size(-5, 5);
        assertEquals("hashCode must be stable", s.hashCode(), s.hashCode());
    }

    public void testHashCodeExtremeValuesNoThrow() {
        Size s = new Size(Integer.MAX_VALUE, Integer.MIN_VALUE);
        // Must not throw (e.g. no Math.abs(MIN_VALUE) style failure); value itself is unspecified.
        int h = s.hashCode();
        assertEquals("hashCode of extreme Size is stable", h, s.hashCode());
    }

    public void testHashCodeZero() {
        assertEquals("hashCode of Size(0,0) must be stable",
                new Size(0, 0).hashCode(), new Size(0, 0).hashCode());
    }

    // ------------------------------------------------------------------ toString

    public void testToStringBasic() {
        assertEquals("toString of Size(480,800)", "480x800", new Size(480, 800).toString());
    }

    public void testToStringZero() {
        assertEquals("toString of Size(0,0)", "0x0", new Size(0, 0).toString());
    }

    public void testToStringNegative() {
        assertEquals("toString of Size(-3,-6)", "-3x-6", new Size(-3, -6).toString());
    }

    public void testToStringExtremes() {
        assertEquals("toString of extreme Size", "2147483647x-2147483648",
                new Size(Integer.MAX_VALUE, Integer.MIN_VALUE).toString());
    }

    public void testToStringParseRoundTrip() {
        Size[] sizes = new Size[] {
                new Size(0, 0),
                new Size(1, 2),
                new Size(-3, -6),
                new Size(480, 800),
                new Size(Integer.MAX_VALUE, Integer.MIN_VALUE),
                new Size(Integer.MIN_VALUE, Integer.MAX_VALUE),
                new Size(-1, 0),
        };
        for (Size s : sizes) {
            assertEquals("Size.parseSize(s.toString()) must equal s for " + s.toString(),
                    s, Size.parseSize(s.toString()));
        }
    }

    // ------------------------------------------------------------------ parseSize (valid)

    public void testParseSizeWithX() {
        Size s = Size.parseSize("10x20");
        assertEquals("width of \"10x20\"", 10, s.getWidth());
        assertEquals("height of \"10x20\"", 20, s.getHeight());
    }

    public void testParseSizeWithStar() {
        Size s = Size.parseSize("10*20");
        assertEquals("width of \"10*20\"", 10, s.getWidth());
        assertEquals("height of \"10*20\"", 20, s.getHeight());
    }

    public void testParseSizeStarEqualsX() {
        assertTrue("\"10*20\" must parse equal to \"10x20\"",
                Size.parseSize("10*20").equals(Size.parseSize("10x20")));
    }

    public void testParseSizeSigned() {
        Size s = Size.parseSize("-3x-6");
        assertEquals("width of \"-3x-6\"", -3, s.getWidth());
        assertEquals("height of \"-3x-6\"", -6, s.getHeight());
    }

    public void testParseSizePlusSign() {
        Size s = Size.parseSize("+7*+8");
        assertEquals("width of \"+7*+8\"", 7, s.getWidth());
        assertEquals("height of \"+7*+8\"", 8, s.getHeight());
    }

    public void testParseSizeZero() {
        Size s = Size.parseSize("0x0");
        assertEquals("width of \"0x0\"", 0, s.getWidth());
        assertEquals("height of \"0x0\"", 0, s.getHeight());
    }

    public void testParseSizeExtremes() {
        Size s = Size.parseSize("2147483647x-2147483648");
        assertEquals("width of extreme string", Integer.MAX_VALUE, s.getWidth());
        assertEquals("height of extreme string", Integer.MIN_VALUE, s.getHeight());
    }

    // ------------------------------------------------------------------ parseSize (exceptions)

    public void testParseSizeNull() {
        assertThrows("parseSize(null) must throw NullPointerException",
                NullPointerException.class, () -> Size.parseSize(null));
    }

    public void testParseSizeEmpty() {
        assertParseFails("");
    }

    public void testParseSizeNoSeparator() {
        assertParseFails("4 by 3");
    }

    public void testParseSizeMissingHeight() {
        assertParseFails("10x");
    }

    public void testParseSizeMissingWidth() {
        assertParseFails("x10");
    }

    public void testParseSizeNonNumericWidth() {
        assertParseFails("ax10");
    }

    public void testParseSizeNonNumericHeight() {
        assertParseFails("10xb");
    }

    public void testParseSizeOverflowWidth() {
        assertParseFails("2147483648x1");
    }

    public void testParseSizeOverflowHeight() {
        assertParseFails("1x-2147483649");
    }

    public void testParseSizeDoubleSeparator() {
        assertParseFails("3x4x5");
    }
}
