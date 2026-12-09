package com.jbr.selftest.tests;

import android.graphics.Color;

import static com.jbr.selftest.JbrCheck.*;

/**
 * android.graphics.Color against Android 10 behaviour: the static int helpers and the
 * sRGB Color value class (API 26+).
 */
public class ColorTests {

    private static final float EPS = 1e-4f;

    private static void assertNear(String msg, float expected, float actual) {
        assertTrue(msg + ": expected " + expected + " but was " + actual,
                Math.abs(expected - actual) <= EPS);
    }

    // ---------------- int component helpers ----------------

    public void testAlphaExtractsHighByte() {
        assertEquals("Color.alpha(0x80ABCDEF)", 0x80, Color.alpha(0x80ABCDEF));
    }

    public void testAlphaOfOpaqueIs255() {
        assertEquals("Color.alpha(WHITE)", 255, Color.alpha(Color.WHITE));
    }

    public void testAlphaOfTransparentIsZero() {
        assertEquals("Color.alpha(TRANSPARENT)", 0, Color.alpha(Color.TRANSPARENT));
    }

    public void testRedExtractsSecondByte() {
        assertEquals("Color.red(0x80123456)", 0x12, Color.red(0x80123456));
    }

    public void testGreenExtractsThirdByte() {
        assertEquals("Color.green(0x80123456)", 0x34, Color.green(0x80123456));
    }

    public void testBlueExtractsLowByte() {
        assertEquals("Color.blue(0x80123456)", 0x56, Color.blue(0x80123456));
    }

    public void testRgbIsOpaque() {
        assertEquals("Color.rgb(1,2,3)", 0xFF010203, Color.rgb(1, 2, 3));
    }

    public void testRgbWhite() {
        assertEquals("Color.rgb(255,255,255)", Color.WHITE,
                Color.rgb(255, 255, 255));
    }

    public void testRgbBlack() {
        assertEquals("Color.rgb(0,0,0)", Color.BLACK, Color.rgb(0, 0, 0));
    }

    public void testArgbPacksAllComponents() {
        assertEquals("Color.argb(0x80,0x12,0x34,0x56)", 0x80123456,
                Color.argb(0x80, 0x12, 0x34, 0x56));
    }

    public void testArgbZeroAlphaIsZero() {
        assertEquals("Color.argb(0,0,0,0)", 0, Color.argb(0, 0, 0, 0));
    }

    public void testArgbRoundTripsWithComponentHelpers() {
        int color = 0x7F336699;
        assertEquals("argb(alpha,red,green,blue) round trip", color,
                Color.argb(Color.alpha(color), Color.red(color),
                        Color.green(color), Color.blue(color)));
    }

    // ---------------- parseColor ----------------

    public void testParseColorShortHex() {
        assertEquals("parseColor(\"#FF0000\")", Color.RED, Color.parseColor("#FF0000"));
    }

    public void testParseColorShortHexGetsOpaqueAlpha() {
        assertEquals("parseColor(\"#123456\")", 0xFF123456,
                Color.parseColor("#123456"));
    }

    public void testParseColorLongHex() {
        assertEquals("parseColor(\"#80FF0000\")", 0x80FF0000,
                Color.parseColor("#80FF0000"));
    }

    public void testParseColorLowercaseHexDigits() {
        assertEquals("parseColor(\"#ff0000\")", Color.RED, Color.parseColor("#ff0000"));
    }

    public void testParseColorAllZeroLong() {
        assertEquals("parseColor(\"#00000000\")", 0, Color.parseColor("#00000000"));
    }

    public void testParseColorNamedRed() {
        assertEquals("parseColor(\"red\")", Color.RED, Color.parseColor("red"));
    }

    public void testParseColorNamedBlack() {
        assertEquals("parseColor(\"black\")", Color.BLACK, Color.parseColor("black"));
    }

    public void testParseColorNamedLightgray() {
        assertEquals("parseColor(\"lightgray\")", Color.LTGRAY,
                Color.parseColor("lightgray"));
    }

    public void testParseColorIsCaseInsensitiveForNames() {
        assertEquals("parseColor(\"RED\")", Color.RED, Color.parseColor("RED"));
    }

    public void testParseColorUnknownNameThrows() {
        assertThrows("parseColor(unknown name) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.parseColor("notacolor");
                    }
                });
    }

    public void testParseColorBadLengthThrows() {
        assertThrows("parseColor(\"#12345\") throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.parseColor("#12345");
                    }
                });
    }

    public void testParseColorWithoutHashThrows() {
        assertThrows("parseColor(\"123456\") throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.parseColor("123456");
                    }
                });
    }

    // ---------------- HSV ----------------

    public void testColorToHsvRed() {
        float[] hsv = new float[3];
        Color.colorToHSV(Color.RED, hsv);
        assertNear("hue of RED", 0f, hsv[0]);
        assertNear("saturation of RED", 1f, hsv[1]);
        assertNear("value of RED", 1f, hsv[2]);
    }

    public void testColorToHsvGreen() {
        float[] hsv = new float[3];
        Color.colorToHSV(Color.GREEN, hsv);
        assertNear("hue of GREEN", 120f, hsv[0]);
    }

    public void testColorToHsvBlue() {
        float[] hsv = new float[3];
        Color.colorToHSV(Color.BLUE, hsv);
        assertNear("hue of BLUE", 240f, hsv[0]);
    }

    public void testColorToHsvWhiteHasZeroSaturation() {
        float[] hsv = new float[3];
        Color.colorToHSV(Color.WHITE, hsv);
        assertNear("saturation of WHITE", 0f, hsv[1]);
        assertNear("value of WHITE", 1f, hsv[2]);
    }

    public void testColorToHsvBlackHasZeroValue() {
        float[] hsv = new float[3];
        Color.colorToHSV(Color.BLACK, hsv);
        assertNear("value of BLACK", 0f, hsv[2]);
    }

    public void testRgbToHsvTooShortArrayThrows() {
        assertThrows("RGBToHSV with 2 element array", RuntimeException.class,
                new Block() {
                    public void run() throws Throwable {
                        Color.RGBToHSV(255, 0, 0, new float[2]);
                    }
                });
    }

    public void testHsvToColorRed() {
        assertEquals("HSVToColor(0,1,1)", Color.RED,
                Color.HSVToColor(new float[] {0f, 1f, 1f}));
    }

    public void testHsvToColorGreen() {
        assertEquals("HSVToColor(120,1,1)", Color.GREEN,
                Color.HSVToColor(new float[] {120f, 1f, 1f}));
    }

    public void testHsvToColorBlue() {
        assertEquals("HSVToColor(240,1,1)", Color.BLUE,
                Color.HSVToColor(new float[] {240f, 1f, 1f}));
    }

    public void testHsvToColorKeepsAlpha() {
        int c = Color.HSVToColor(0x80, new float[] {0f, 0f, 0f});
        assertEquals("alpha kept by HSVToColor", 0x80, Color.alpha(c));
    }

    public void testHsvToColorTooShortArrayThrows() {
        assertThrows("HSVToColor with 2 element array", RuntimeException.class,
                new Block() {
                    public void run() throws Throwable {
                        Color.HSVToColor(new float[2]);
                    }
                });
    }

    public void testHsvRoundTripPrimaries() {
        int[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.WHITE,
                Color.BLACK, Color.YELLOW, Color.CYAN, Color.MAGENTA};
        float[] hsv = new float[3];
        for (int i = 0; i < colors.length; i++) {
            Color.colorToHSV(colors[i], hsv);
            assertEquals("HSV round trip of " + Integer.toHexString(colors[i]) + " hsv="
                            + hsv[0] + "," + hsv[1] + "," + hsv[2],
                    colors[i], Color.HSVToColor(hsv));
        }
    }

    // ---------------- luminance ----------------

    public void testLuminanceWhiteIsOne() {
        assertNear("luminance(WHITE)", 1f, Color.luminance(Color.WHITE));
    }

    public void testLuminanceBlackIsZero() {
        assertNear("luminance(BLACK)", 0f, Color.luminance(Color.BLACK));
    }

    public void testLuminanceRed() {
        assertNear("luminance(RED)", 0.2126f, Color.luminance(Color.RED));
    }

    public void testLuminanceGreen() {
        assertNear("luminance(GREEN)", 0.7152f, Color.luminance(Color.GREEN));
    }

    public void testLuminanceBlue() {
        assertNear("luminance(BLUE)", 0.0722f, Color.luminance(Color.BLUE));
    }

    public void testLuminanceYellowIsSumOfRedAndGreen() {
        assertNear("luminance(YELLOW)", 0.2126f + 0.7152f,
                Color.luminance(Color.YELLOW));
    }

    // ---------------- Color value class (API 26) ----------------

    public void testValueOfIntComponents() {
        Color c = Color.valueOf(0xFF336699);
        assertNear("red", 0x33 / 255f, c.red());
        assertNear("green", 0x66 / 255f, c.green());
        assertNear("blue", 0x99 / 255f, c.blue());
        assertNear("alpha", 1f, c.alpha());
    }

    public void testValueOfIntToArgbRoundTrip() {
        int[] values = {0, Color.RED, 0x80ABCDEF, Color.WHITE};
        for (int i = 0; i < values.length; i++) {
            assertEquals("valueOf(" + Integer.toHexString(values[i]) + ").toArgb()",
                    values[i], Color.valueOf(values[i]).toArgb());
        }
    }

    public void testValueOfIntIsSrgb() {
        assertTrue("valueOf(int).isSrgb()", Color.valueOf(Color.RED).isSrgb());
    }

    public void testValueOfIntIsNotWideGamut() {
        assertFalse("valueOf(int).isWideGamut()",
                Color.valueOf(Color.RED).isWideGamut());
    }

    public void testValueOfIntComponentCount() {
        assertEquals("getComponentCount", 4, Color.valueOf(Color.RED).getComponentCount());
    }

    public void testGetComponentReturnsComponents() {
        Color c = Color.valueOf(0xFF336699);
        assertNear("getComponent(0)", c.red(), c.getComponent(0));
        assertNear("getComponent(1)", c.green(), c.getComponent(1));
        assertNear("getComponent(2)", c.blue(), c.getComponent(2));
        assertNear("getComponent(3)", c.alpha(), c.getComponent(3));
    }

    public void testGetComponentOutOfRangeThrows() {
        assertThrows("getComponent(4) throws IndexOutOfBoundsException",
                IndexOutOfBoundsException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(Color.RED).getComponent(4);
                    }
                });
    }

    public void testGetComponentNegativeThrows() {
        assertThrows("getComponent(-1) throws IndexOutOfBoundsException",
                IndexOutOfBoundsException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(Color.RED).getComponent(-1);
                    }
                });
    }

    public void testGetComponentsReturnsFourValues() {
        Color c = Color.valueOf(0x80336699);
        float[] comps = c.getComponents();
        assertEquals("getComponents length", 4, comps.length);
        assertNear("components[0] is red", c.red(), comps[0]);
        assertNear("components[3] is alpha", c.alpha(), comps[3]);
    }

    public void testGetComponentsIntoArrayReturnsSameArray() {
        Color c = Color.valueOf(Color.RED);
        float[] into = new float[4];
        assertSame("getComponents(into) returns into", into, c.getComponents(into));
    }

    public void testGetComponentsIntoShortArrayThrows() {
        assertThrows("getComponents(new float[3]) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(Color.RED).getComponents(new float[3]);
                    }
                });
    }

    public void testGetComponentsIntoNullThrows() {
        assertThrows("getComponents(null) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(Color.RED).getComponents(null);
                    }
                });
    }

    public void testValueOfFloats() {
        assertEquals("valueOf(1,0,0,1).toArgb()", Color.RED,
                Color.valueOf(1f, 0f, 0f, 1f).toArgb());
    }

    public void testValueOfFloatsZeroAlpha() {
        assertEquals("valueOf(0,0,0,0).toArgb()", 0,
                Color.valueOf(0f, 0f, 0f, 0f).toArgb());
    }

    public void testValueOfFloatsOutOfRangeThrows() {
        assertThrows("valueOf(1.5f,...) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(1.5f, 0f, 0f, 1f);
                    }
                });
    }

    public void testValueOfFloatsNegativeThrows() {
        assertThrows("valueOf(-0.1f,...) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(-0.1f, 0f, 0f, 1f);
                    }
                });
    }

    public void testValueOfThreeFloatsIsOpaque() {
        Color c = Color.valueOf(1f, 0f, 0f);
        assertNear("valueOf(1,0,0).alpha()", 1f, c.alpha());
        assertEquals("valueOf(1,0,0).toArgb()", Color.RED, c.toArgb());
    }

    // ---------------- long (packed) forms ----------------

    public void testPackIntIsSrgb() {
        assertTrue("isSrgb(pack(RED))", Color.isSrgb(Color.pack(Color.RED)));
    }

    public void testPackIntRoundTrip() {
        int[] values = {0, Color.RED, 0x80ABCDEF, Color.WHITE};
        for (int i = 0; i < values.length; i++) {
            assertEquals("toArgb(pack(" + Integer.toHexString(values[i]) + "))",
                    values[i], Color.toArgb(Color.pack(values[i])));
        }
    }

    public void testPackFloatRgb() {
        assertEquals("toArgb(pack(1,0,0))", Color.RED,
                Color.toArgb(Color.pack(1f, 0f, 0f)));
    }

    public void testPackFloatArgb() {
        assertEquals("toArgb(pack(0,0,0,0))", 0,
                Color.toArgb(Color.pack(0f, 0f, 0f, 0f)));
    }

    public void testValueOfLongRoundTrip() {
        int color = 0x12345678;
        assertEquals("valueOf(pack(c)).toArgb()", color,
                Color.valueOf(Color.pack(color)).toArgb());
    }

    public void testValueOfLongNonSrgbThrows() {
        assertThrows("valueOf(non sRGB long) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Color.valueOf(1L);
                    }
                });
    }

    public void testStaticRedOfLong() {
        assertNear("Color.red(pack(0xFF804020))", 0x80 / 255f,
                Color.red(Color.pack(0xFF804020)));
    }

    public void testStaticGreenOfLong() {
        assertNear("Color.green(pack(0xFF804020))", 0x40 / 255f,
                Color.green(Color.pack(0xFF804020)));
    }

    public void testStaticBlueOfLong() {
        assertNear("Color.blue(pack(0xFF804020))", 0x20 / 255f,
                Color.blue(Color.pack(0xFF804020)));
    }

    public void testStaticAlphaOfLong() {
        long packed = Color.pack(0x80402010);
        assertNear("Color.alpha(pack(...))", 0x80 / 255f, Color.alpha(packed));
    }

    public void testStaticLuminanceOfLongMatchesInt() {
        long packed = Color.pack(Color.GREEN);
        assertNear("luminance(long) == luminance(int)",
                Color.luminance(Color.GREEN), Color.luminance(packed));
    }

    public void testInstanceLuminanceMatchesStatic() {
        Color c = Color.valueOf(Color.RED);
        assertNear("c.luminance()", Color.luminance(Color.RED), c.luminance());
    }

    public void testInstancePackMatchesStatic() {
        Color c = Color.valueOf(0xFF102030);
        assertEquals("c.pack()", Color.pack(0xFF102030), c.pack());
    }
}
