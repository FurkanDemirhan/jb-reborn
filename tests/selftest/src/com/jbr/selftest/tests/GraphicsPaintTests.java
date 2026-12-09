package com.jbr.selftest.tests;

import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;

import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for android.graphics.Paint, checked against the documented
 * Android 10 behaviour of its public API. No Context, display or network is
 * needed: Paint is a pure value holder around the native paint.
 */
public class GraphicsPaintTests {

    // ---------------------------------------------------------------- helpers

    private static void assertFloatEquals(String msg, float expected, float actual) {
        if (Math.abs(expected - actual) > 0.0001f) {
            fail(msg + ": expected " + expected + " but was " + actual);
        }
    }

    private static void expectThrows(String msg, Class<? extends Throwable> expected,
                                     Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            fail(msg + ": expected " + expected.getSimpleName()
                    + " but got " + t.getClass().getSimpleName());
            return;
        }
        fail(msg + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    // -------------------------------------------------------------- constants

    public void testFlagConstants() {
        assertEquals("ANTI_ALIAS_FLAG", 0x01, Paint.ANTI_ALIAS_FLAG);
        assertEquals("FILTER_BITMAP_FLAG", 0x02, Paint.FILTER_BITMAP_FLAG);
        assertEquals("DITHER_FLAG", 0x04, Paint.DITHER_FLAG);
        assertEquals("UNDERLINE_TEXT_FLAG", 0x08, Paint.UNDERLINE_TEXT_FLAG);
        assertEquals("STRIKE_THRU_TEXT_FLAG", 0x10, Paint.STRIKE_THRU_TEXT_FLAG);
        assertEquals("FAKE_BOLD_TEXT_FLAG", 0x20, Paint.FAKE_BOLD_TEXT_FLAG);
        assertEquals("LINEAR_TEXT_FLAG", 0x40, Paint.LINEAR_TEXT_FLAG);
        assertEquals("SUBPIXEL_TEXT_FLAG", 0x80, Paint.SUBPIXEL_TEXT_FLAG);
        assertEquals("DEV_KERN_TEXT_FLAG", 0x100, Paint.DEV_KERN_TEXT_FLAG);
    }

    public void testHintingConstants() {
        assertEquals("HINTING_OFF", 0, Paint.HINTING_OFF);
        assertEquals("HINTING_ON", 1, Paint.HINTING_ON);
    }

    // --------------------------------------------------------------- defaults

    public void testDefaultColorFlags() {
        Paint p = new Paint();
        assertFalse("isAntiAlias default", p.isAntiAlias());
        assertFalse("isDither default", p.isDither());
        assertFalse("isFilterBitmap default", p.isFilterBitmap());
    }

    public void testDefaultTextFlags() {
        Paint p = new Paint();
        assertFalse("isUnderlineText default", p.isUnderlineText());
        assertFalse("isStrikeThruText default", p.isStrikeThruText());
        assertFalse("isFakeBoldText default", p.isFakeBoldText());
        assertFalse("isSubpixelText default", p.isSubpixelText());
    }

    public void testDefaultStyle() {
        assertEquals("default style", Paint.Style.FILL, new Paint().getStyle());
    }

    public void testDefaultStrokeCap() {
        assertEquals("default cap", Paint.Cap.BUTT, new Paint().getStrokeCap());
    }

    public void testDefaultStrokeJoin() {
        assertEquals("default join", Paint.Join.MITER, new Paint().getStrokeJoin());
    }

    public void testDefaultTextAlign() {
        assertEquals("default align", Paint.Align.LEFT, new Paint().getTextAlign());
    }

    public void testDefaultStrokeWidth() {
        assertFloatEquals("default stroke width", 0f, new Paint().getStrokeWidth());
    }

    // ----------------------------------------------------------- constructors

    public void testConstructorWithAntiAliasFlag() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        assertTrue("ANTI_ALIAS_FLAG constructor", p.isAntiAlias());
    }

    public void testConstructorWithSeveralFlags() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG
                | Paint.UNDERLINE_TEXT_FLAG);
        assertTrue("anti alias", p.isAntiAlias());
        assertTrue("dither", p.isDither());
        assertTrue("underline", p.isUnderlineText());
    }

    public void testConstructorWithZeroFlags() {
        Paint p = new Paint(0);
        assertFalse("no anti alias", p.isAntiAlias());
        assertFalse("no dither", p.isDither());
    }

    // ----------------------------------------------------------------- flags

    public void testSetAntiAlias() {
        Paint p = new Paint();
        p.setAntiAlias(true);
        assertTrue("anti alias on", p.isAntiAlias());
        p.setAntiAlias(false);
        assertFalse("anti alias off", p.isAntiAlias());
    }

    public void testSetDither() {
        Paint p = new Paint();
        p.setDither(true);
        assertTrue("dither on", p.isDither());
        p.setDither(false);
        assertFalse("dither off", p.isDither());
    }

    public void testSetFilterBitmap() {
        Paint p = new Paint();
        p.setFilterBitmap(true);
        assertTrue("filter on", p.isFilterBitmap());
        p.setFilterBitmap(false);
        assertFalse("filter off", p.isFilterBitmap());
    }

    public void testSetUnderlineText() {
        Paint p = new Paint();
        p.setUnderlineText(true);
        assertTrue("underline on", p.isUnderlineText());
        p.setUnderlineText(false);
        assertFalse("underline off", p.isUnderlineText());
    }

    public void testSetStrikeThruText() {
        Paint p = new Paint();
        p.setStrikeThruText(true);
        assertTrue("strike on", p.isStrikeThruText());
        p.setStrikeThruText(false);
        assertFalse("strike off", p.isStrikeThruText());
    }

    public void testSetFakeBoldText() {
        Paint p = new Paint();
        p.setFakeBoldText(true);
        assertTrue("fake bold on", p.isFakeBoldText());
        p.setFakeBoldText(false);
        assertFalse("fake bold off", p.isFakeBoldText());
    }

    public void testSetSubpixelText() {
        Paint p = new Paint();
        p.setSubpixelText(true);
        assertTrue("subpixel on", p.isSubpixelText());
        p.setSubpixelText(false);
        assertFalse("subpixel off", p.isSubpixelText());
    }

    @SuppressWarnings("deprecation")
    public void testSetLinearText() {
        Paint p = new Paint();
        p.setLinearText(true);
        assertTrue("linear text on", p.isLinearText());
        p.setLinearText(false);
        assertFalse("linear text off", p.isLinearText());
    }

    public void testSetFlagsAddsFlag() {
        Paint p = new Paint();
        p.setFlags(p.getFlags() | Paint.UNDERLINE_TEXT_FLAG);
        assertTrue("underline added through setFlags", p.isUnderlineText());
        p.setFlags(p.getFlags() | Paint.ANTI_ALIAS_FLAG);
        assertTrue("anti alias added through setFlags", p.isAntiAlias());
    }

    // ------------------------------------------------------ style and stroke

    public void testStyleRoundTrip() {
        Paint p = new Paint();
        for (Paint.Style s : Paint.Style.values()) {
            p.setStyle(s);
            assertEquals("style " + s, s, p.getStyle());
        }
    }

    public void testStyleNullThrows() {
        final Paint p = new Paint();
        expectThrows("setStyle(null)", NullPointerException.class, new Runnable() {
            public void run() {
                p.setStyle(null);
            }
        });
    }

    public void testStrokeWidthRoundTrip() {
        Paint p = new Paint();
        p.setStrokeWidth(3.5f);
        assertFloatEquals("stroke width", 3.5f, p.getStrokeWidth());
    }

    public void testStrokeWidthZeroIsHairline() {
        Paint p = new Paint();
        p.setStrokeWidth(4f);
        p.setStrokeWidth(0f);
        assertFloatEquals("hairline width", 0f, p.getStrokeWidth());
    }

    public void testStrokeMiterRoundTrip() {
        Paint p = new Paint();
        p.setStrokeMiter(2.5f);
        assertFloatEquals("stroke miter", 2.5f, p.getStrokeMiter());
    }

    public void testStrokeCapRoundTrip() {
        Paint p = new Paint();
        for (Paint.Cap c : Paint.Cap.values()) {
            p.setStrokeCap(c);
            assertEquals("cap " + c, c, p.getStrokeCap());
        }
    }

    public void testStrokeJoinRoundTrip() {
        Paint p = new Paint();
        for (Paint.Join j : Paint.Join.values()) {
            p.setStrokeJoin(j);
            assertEquals("join " + j, j, p.getStrokeJoin());
        }
    }

    public void testStrokeCapNullThrows() {
        final Paint p = new Paint();
        expectThrows("setStrokeCap(null)", NullPointerException.class, new Runnable() {
            public void run() {
                p.setStrokeCap(null);
            }
        });
    }

    public void testStrokeJoinNullThrows() {
        final Paint p = new Paint();
        expectThrows("setStrokeJoin(null)", NullPointerException.class, new Runnable() {
            public void run() {
                p.setStrokeJoin(null);
            }
        });
    }

    // ----------------------------------------------------------------- color

    public void testColorRoundTrip() {
        Paint p = new Paint();
        p.setColor(0xFF123456);
        assertEquals("color", 0xFF123456, p.getColor());
    }

    public void testSetArgbPacksChannels() {
        Paint p = new Paint();
        p.setARGB(0x80, 0x11, 0x22, 0x33);
        assertEquals("packed color", 0x80112233, p.getColor());
        assertEquals("alpha", 0x80, p.getAlpha());
    }

    public void testGetAlpha() {
        Paint p = new Paint();
        p.setColor(0x7F445566);
        assertEquals("getAlpha", 0x7F, p.getAlpha());
    }

    public void testSetAlphaKeepsRgb() {
        Paint p = new Paint();
        p.setColor(0x80112233);
        p.setAlpha(0x40);
        assertEquals("alpha after setAlpha", 0x40, p.getAlpha());
        assertEquals("rgb preserved", 0x40112233, p.getColor());
    }

    public void testSetAlphaBoundaries() {
        Paint p = new Paint();
        p.setColor(0xFF112233);
        p.setAlpha(0);
        assertEquals("alpha 0", 0, p.getAlpha());
        assertEquals("color with alpha 0", 0x00112233, p.getColor());
        p.setAlpha(255);
        assertEquals("alpha 255", 255, p.getAlpha());
        assertEquals("color with alpha 255", 0xFF112233, p.getColor());
    }

    public void testColorAccessorsAgreeWithColorClass() {
        Paint p = new Paint();
        p.setColor(0x80402010);
        int c = p.getColor();
        assertEquals("Color.alpha", 0x80, Color.alpha(c));
        assertEquals("Color.red", 0x40, Color.red(c));
        assertEquals("Color.green", 0x20, Color.green(c));
        assertEquals("Color.blue", 0x10, Color.blue(c));
    }

    // ------------------------------------------------------------------ text

    public void testTextSizeRoundTrip() {
        Paint p = new Paint();
        p.setTextSize(17.5f);
        assertFloatEquals("text size", 17.5f, p.getTextSize());
    }

    public void testTextScaleXRoundTrip() {
        Paint p = new Paint();
        p.setTextScaleX(2f);
        assertFloatEquals("text scale x", 2f, p.getTextScaleX());
    }

    public void testTextSkewXRoundTrip() {
        Paint p = new Paint();
        p.setTextSkewX(-0.25f);
        assertFloatEquals("text skew x", -0.25f, p.getTextSkewX());
    }

    public void testTextAlignRoundTrip() {
        Paint p = new Paint();
        for (Paint.Align a : Paint.Align.values()) {
            p.setTextAlign(a);
            assertEquals("align " + a, a, p.getTextAlign());
        }
    }

    public void testTextAlignNullThrows() {
        final Paint p = new Paint();
        expectThrows("setTextAlign(null)", NullPointerException.class, new Runnable() {
            public void run() {
                p.setTextAlign(null);
            }
        });
    }

    public void testTextLocaleDefaultNotNull() {
        assertNotNull("default text locale", new Paint().getTextLocale());
    }

    public void testSetTextLocale() {
        Paint p = new Paint();
        p.setTextLocale(Locale.US);
        assertEquals("US locale", Locale.US, p.getTextLocale());
        p.setTextLocale(Locale.JAPAN);
        assertEquals("JAPAN locale", Locale.JAPAN, p.getTextLocale());
    }

    public void testTextLocaleNullThrows() {
        final Paint p = new Paint();
        expectThrows("setTextLocale(null)", IllegalArgumentException.class, new Runnable() {
            public void run() {
                p.setTextLocale(null);
            }
        });
    }

    public void testLetterSpacingRoundTrip() {
        Paint p = new Paint();
        p.setLetterSpacing(0.5f);
        assertFloatEquals("letter spacing", 0.5f, p.getLetterSpacing());
    }

    public void testWordSpacingRoundTrip() {
        Paint p = new Paint();
        p.setWordSpacing(1.25f);
        assertFloatEquals("word spacing", 1.25f, p.getWordSpacing());
    }

    public void testHyphenEditRoundTrip() {
        Paint p = new Paint();
        p.setStartHyphenEdit(1);
        p.setEndHyphenEdit(2);
        assertEquals("start hyphen edit", 1, p.getStartHyphenEdit());
        assertEquals("end hyphen edit", 2, p.getEndHyphenEdit());
    }

    public void testFontFeatureSettingsRoundTrip() {
        Paint p = new Paint();
        p.setFontFeatureSettings("'smcp'");
        assertEquals("font feature settings", "'smcp'", p.getFontFeatureSettings());
        p.setFontFeatureSettings(null);
        assertNull("cleared font feature settings", p.getFontFeatureSettings());
    }

    public void testElegantTextHeightRoundTrip() {
        Paint p = new Paint();
        assertFalse("elegant height default", p.isElegantTextHeight());
        p.setElegantTextHeight(true);
        assertTrue("elegant height on", p.isElegantTextHeight());
        p.setElegantTextHeight(false);
        assertFalse("elegant height off", p.isElegantTextHeight());
    }

    // ------------------------------------------------- copy, set and reset

    public void testCopyConstructorCopiesState() {
        Paint src = new Paint();
        src.setColor(0xFF123456);
        src.setAntiAlias(true);
        src.setStyle(Paint.Style.STROKE);
        src.setStrokeWidth(3f);
        src.setTextSize(17f);
        Paint copy = new Paint(src);
        assertEquals("color", 0xFF123456, copy.getColor());
        assertTrue("anti alias", copy.isAntiAlias());
        assertEquals("style", Paint.Style.STROKE, copy.getStyle());
        assertFloatEquals("stroke width", 3f, copy.getStrokeWidth());
        assertFloatEquals("text size", 17f, copy.getTextSize());
    }

    public void testCopyIsIndependent() {
        Paint src = new Paint();
        src.setColor(0xFFFF0000);
        Paint copy = new Paint(src);
        copy.setColor(0xFF0000FF);
        assertEquals("source unchanged", 0xFFFF0000, src.getColor());
        assertEquals("copy changed", 0xFF0000FF, copy.getColor());
    }

    public void testSetCopiesState() {
        Paint a = new Paint();
        a.setColor(0xFF00FF00);
        a.setStyle(Paint.Style.FILL_AND_STROKE);
        a.setTextAlign(Paint.Align.CENTER);
        Paint b = new Paint();
        b.set(a);
        assertEquals("color copied", 0xFF00FF00, b.getColor());
        assertEquals("style copied", Paint.Style.FILL_AND_STROKE, b.getStyle());
        assertEquals("align copied", Paint.Align.CENTER, b.getTextAlign());
    }

    public void testSetSelfIsNoOp() {
        Paint p = new Paint();
        p.setColor(0xFF00FF00);
        p.set(p);
        assertEquals("color unchanged", 0xFF00FF00, p.getColor());
    }

    public void testSetNullThrows() {
        final Paint p = new Paint();
        expectThrows("set(null)", NullPointerException.class, new Runnable() {
            public void run() {
                p.set(null);
            }
        });
    }

    public void testResetRestoresDefaults() {
        Paint p = new Paint();
        p.setAntiAlias(true);
        p.setDither(true);
        p.setStyle(Paint.Style.STROKE);
        p.reset();
        assertFalse("anti alias cleared", p.isAntiAlias());
        assertFalse("dither cleared", p.isDither());
        assertEquals("style reset", Paint.Style.FILL, p.getStyle());
    }

    // ------------------------------------------------------ shader and filters

    public void testShaderNull() {
        Paint p = new Paint();
        assertNull("setShader(null) returns null", p.setShader(null));
        assertNull("getShader after clear", p.getShader());
    }

    public void testColorFilterNull() {
        Paint p = new Paint();
        assertNull("setColorFilter(null) returns null", p.setColorFilter(null));
        assertNull("getColorFilter after clear", p.getColorFilter());
    }

    public void testPathEffectNull() {
        Paint p = new Paint();
        assertNull("setPathEffect(null) returns null", p.setPathEffect(null));
        assertNull("getPathEffect after clear", p.getPathEffect());
    }

    public void testMaskFilterNull() {
        Paint p = new Paint();
        assertNull("setMaskFilter(null) returns null", p.setMaskFilter(null));
        assertNull("getMaskFilter after clear", p.getMaskFilter());
    }

    public void testXfermodeNull() {
        Paint p = new Paint();
        assertNull("setXfermode(null) returns null", p.setXfermode(null));
        assertNull("getXfermode after clear", p.getXfermode());
    }

    public void testTypefaceNull() {
        Paint p = new Paint();
        assertNull("setTypeface(null) returns null", p.setTypeface(null));
        assertNull("getTypeface after clear", p.getTypeface());
    }

    // -------------------------------------------------------------- measure

    public void testMeasureTextEmpty() {
        Paint p = new Paint();
        assertFloatEquals("empty string", 0f, p.measureText(""));
    }

    public void testMeasureTextNullThrows() {
        final Paint p = new Paint();
        expectThrows("measureText(null)", IllegalArgumentException.class, new Runnable() {
            public void run() {
                p.measureText((String) null);
            }
        });
    }

    public void testMeasureTextPositive() {
        Paint p = new Paint();
        p.setTextSize(18f);
        assertTrue("Hello has a positive width", p.measureText("Hello") > 0f);
    }

    public void testMeasureTextRangeMatchesFull() {
        Paint p = new Paint();
        p.setTextSize(18f);
        float full = p.measureText("Hello");
        float range = p.measureText("Hello", 0, 5);
        assertFloatEquals("range equals full", full, range);
    }

    public void testMeasureTextLongerIsWider() {
        Paint p = new Paint();
        p.setTextSize(18f);
        float a = p.measureText("A");
        float ab = p.measureText("AB");
        assertTrue("AB wider than A", ab > a);
    }

    public void testMeasureTextScalesWithTextSize() {
        Paint p = new Paint();
        p.setTextSize(10f);
        float small = p.measureText("Hello");
        p.setTextSize(20f);
        float big = p.measureText("Hello");
        assertTrue("20pt wider than 10pt", big > small);
    }

    public void testMeasureTextCharArrayEmpty() {
        Paint p = new Paint();
        char[] empty = new char[0];
        assertFloatEquals("empty char array", 0f, p.measureText(empty, 0, 0));
    }

    public void testMeasureTextCharArrayNullThrows() {
        final Paint p = new Paint();
        expectThrows("measureText(null char[])", IllegalArgumentException.class,
                new Runnable() {
                    public void run() {
                        p.measureText((char[]) null, 0, 0);
                    }
                });
    }

    public void testMeasureTextCharArrayBadRange() {
        final Paint p = new Paint();
        final char[] text = "abc".toCharArray();
        expectThrows("measureText count past end", ArrayIndexOutOfBoundsException.class,
                new Runnable() {
                    public void run() {
                        p.measureText(text, 0, 4);
                    }
                });
    }

    public void testMeasureTextStringBadRange() {
        final Paint p = new Paint();
        expectThrows("measureText end past length", IndexOutOfBoundsException.class,
                new Runnable() {
                    public void run() {
                        p.measureText("abc", 0, 4);
                    }
                });
    }

    public void testGetTextWidthsCount() {
        Paint p = new Paint();
        p.setTextSize(18f);
        float[] widths = new float[3];
        int n = p.getTextWidths("ABC", widths);
        assertEquals("width count", 3, n);
        assertTrue("width of A", widths[0] > 0f);
        assertTrue("width of B", widths[1] > 0f);
        assertTrue("width of C", widths[2] > 0f);
    }

    public void testGetTextWidthsEmpty() {
        Paint p = new Paint();
        assertEquals("empty text", 0, p.getTextWidths("", new float[0]));
    }

    public void testGetTextWidthsNullThrows() {
        final Paint p = new Paint();
        expectThrows("getTextWidths(null)", IllegalArgumentException.class,
                new Runnable() {
                    public void run() {
                        p.getTextWidths((String) null, new float[1]);
                    }
                });
    }

    public void testBreakTextFitsAll() {
        Paint p = new Paint();
        p.setTextSize(18f);
        float[] measured = new float[1];
        int n = p.breakText("Hello", true, 1000f, measured);
        assertEquals("all chars fit", 5, n);
        assertTrue("measured width positive", measured[0] > 0f);
        assertTrue("measured width below max", measured[0] <= 1000f);
    }

    public void testBreakTextBackwardsFitsAll() {
        Paint p = new Paint();
        p.setTextSize(18f);
        float[] measured = new float[1];
        int n = p.breakText("Hello", false, 1000f, measured);
        assertEquals("all chars fit backwards", 5, n);
        assertTrue("measured width positive", measured[0] > 0f);
    }

    public void testBreakTextEmpty() {
        Paint p = new Paint();
        assertEquals("empty text", 0, p.breakText("", true, 100f, new float[1]));
    }

    public void testBreakTextNullThrows() {
        final Paint p = new Paint();
        expectThrows("breakText(null)", IllegalArgumentException.class, new Runnable() {
            public void run() {
                p.breakText((String) null, true, 100f, new float[1]);
            }
        });
    }

    public void testHasGlyphNullAndEmpty() {
        Paint p = new Paint();
        assertFalse("null string", p.hasGlyph(null));
        assertFalse("empty string", p.hasGlyph(""));
    }

    public void testHasGlyphLatin() {
        Paint p = new Paint();
        assertTrue("latin A is present", p.hasGlyph("A"));
    }

    // ------------------------------------------------------------- metrics

    public void testFontMetrics() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Paint.FontMetrics fm = p.getFontMetrics();
        assertNotNull("font metrics", fm);
        assertTrue("descent below ascent", fm.descent > fm.ascent);
    }

    public void testFontMetricsInt() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Paint.FontMetricsInt fmi = p.getFontMetricsInt();
        assertNotNull("font metrics int", fmi);
        assertTrue("int descent below ascent", fmi.descent > fmi.ascent);
    }

    public void testAscentDescent() {
        Paint p = new Paint();
        p.setTextSize(20f);
        assertTrue("ascent above baseline", p.ascent() < 0f);
        assertTrue("descent below baseline", p.descent() > 0f);
    }

    public void testFontSpacing() {
        Paint p = new Paint();
        p.setTextSize(20f);
        assertTrue("font spacing positive", p.getFontSpacing() > 0f);
    }

    public void testGetTextBounds() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Rect r = new Rect();
        p.getTextBounds("A", 0, 1, r);
        assertTrue("bounds width positive", r.width() > 0);
        assertTrue("bounds height positive", r.height() > 0);
    }

    public void testGetTextBoundsNullRectThrows() {
        final Paint p = new Paint();
        expectThrows("getTextBounds(null rect)", NullPointerException.class,
                new Runnable() {
                    public void run() {
                        p.getTextBounds("A", 0, 1, null);
                    }
                });
    }

    public void testGetTextPath() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Path path = new Path();
        p.getTextPath("A", 0, 1, 10f, 10f, path);
        assertFalse("text path not empty", path.isEmpty());
    }

    // ----------------------------------------------------------------- path

    public void testGetFillPathStrokedLine() {
        Paint p = new Paint();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(6f);
        Path src = new Path();
        src.moveTo(0f, 0f);
        src.lineTo(20f, 20f);
        Path dst = new Path();
        boolean filled = p.getFillPath(src, dst);
        assertTrue("stroked line returns a fill path", filled);
        assertFalse("fill path is not empty", dst.isEmpty());
    }
}
