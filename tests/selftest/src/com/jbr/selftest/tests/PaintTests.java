package com.jbr.selftest.tests;

import android.graphics.Color;
import android.graphics.Paint;

import static com.jbr.selftest.JbrCheck.*;

/** android.graphics.Paint state holders against Android 10 behaviour. */
public class PaintTests {

    private static final float EPS = 1e-4f;

    public void testDefaultStyleIsFill() {
        assertEquals("default style", Paint.Style.FILL, new Paint().getStyle());
    }

    public void testSetStyle() {
        Paint p = new Paint();
        p.setStyle(Paint.Style.STROKE);
        assertEquals("style after set", Paint.Style.STROKE, p.getStyle());
    }

    public void testDefaultStrokeCapIsButt() {
        assertEquals("default cap", Paint.Cap.BUTT, new Paint().getStrokeCap());
    }

    public void testSetStrokeCap() {
        Paint p = new Paint();
        p.setStrokeCap(Paint.Cap.ROUND);
        assertEquals("cap after set", Paint.Cap.ROUND, p.getStrokeCap());
    }

    public void testDefaultStrokeJoinIsMiter() {
        assertEquals("default join", Paint.Join.MITER, new Paint().getStrokeJoin());
    }

    public void testSetStrokeJoin() {
        Paint p = new Paint();
        p.setStrokeJoin(Paint.Join.BEVEL);
        assertEquals("join after set", Paint.Join.BEVEL, p.getStrokeJoin());
    }

    public void testDefaultTextAlignIsLeft() {
        assertEquals("default align", Paint.Align.LEFT, new Paint().getTextAlign());
    }

    public void testSetTextAlign() {
        Paint p = new Paint();
        p.setTextAlign(Paint.Align.CENTER);
        assertEquals("align after set", Paint.Align.CENTER, p.getTextAlign());
    }

    public void testSetGetColor() {
        Paint p = new Paint();
        p.setColor(0x80FF0000);
        assertEquals("color after set", 0x80FF0000, p.getColor());
    }

    public void testSetArgb() {
        Paint p = new Paint();
        p.setARGB(0x11, 0x22, 0x33, 0x44);
        assertEquals("color from setARGB", 0x11223344, p.getColor());
    }

    public void testGetAlpha() {
        Paint p = new Paint();
        p.setColor(0x80FF0000);
        assertEquals("alpha of color", 0x80, p.getAlpha());
    }

    public void testSetAlphaKeepsRgb() {
        Paint p = new Paint();
        p.setColor(0x80FF0000);
        p.setAlpha(0x40);
        assertEquals("color after setAlpha", 0x40FF0000, p.getColor());
    }

    public void testAntiAliasFlag() {
        Paint p = new Paint();
        p.setAntiAlias(true);
        assertTrue("isAntiAlias after set true", p.isAntiAlias());
        p.setAntiAlias(false);
        assertFalse("isAntiAlias after set false", p.isAntiAlias());
    }

    public void testDitherFlag() {
        Paint p = new Paint();
        p.setDither(true);
        assertTrue("isDither", p.isDither());
    }

    public void testFilterBitmapFlag() {
        Paint p = new Paint();
        p.setFilterBitmap(true);
        assertTrue("isFilterBitmap", p.isFilterBitmap());
    }

    public void testUnderlineFlag() {
        Paint p = new Paint();
        p.setUnderlineText(true);
        assertTrue("isUnderlineText", p.isUnderlineText());
    }

    public void testStrikeThruFlag() {
        Paint p = new Paint();
        p.setStrikeThruText(true);
        assertTrue("isStrikeThruText", p.isStrikeThruText());
    }

    public void testFakeBoldFlag() {
        Paint p = new Paint();
        p.setFakeBoldText(true);
        assertTrue("isFakeBoldText", p.isFakeBoldText());
    }

    public void testSubpixelTextFlag() {
        Paint p = new Paint();
        p.setSubpixelText(true);
        assertTrue("isSubpixelText", p.isSubpixelText());
    }

    public void testSetFlagsClearsOthers() {
        Paint p = new Paint();
        p.setAntiAlias(true);
        p.setFlags(0);
        assertFalse("flags cleared", p.isAntiAlias());
        assertEquals("getFlags", 0, p.getFlags());
    }

    public void testTextSize() {
        Paint p = new Paint();
        p.setTextSize(24f);
        assertEquals("text size", 24.0, p.getTextSize(), EPS);
    }

    public void testDefaultTextScaleXIsOne() {
        assertEquals("default text scale x", 1.0, new Paint().getTextScaleX(), EPS);
    }

    public void testTextScaleX() {
        Paint p = new Paint();
        p.setTextScaleX(1.5f);
        assertEquals("text scale x", 1.5, p.getTextScaleX(), EPS);
    }

    public void testDefaultTextSkewXIsZero() {
        assertEquals("default text skew x", 0.0, new Paint().getTextSkewX(), EPS);
    }

    public void testTextSkewX() {
        Paint p = new Paint();
        p.setTextSkewX(-0.25f);
        assertEquals("text skew x", -0.25, p.getTextSkewX(), EPS);
    }

    public void testStrokeWidth() {
        Paint p = new Paint();
        p.setStrokeWidth(3f);
        assertEquals("stroke width", 3.0, p.getStrokeWidth(), EPS);
    }

    public void testStrokeMiter() {
        Paint p = new Paint();
        p.setStrokeMiter(2f);
        assertEquals("stroke miter", 2.0, p.getStrokeMiter(), EPS);
    }

    public void testLetterSpacingDefault() {
        assertEquals("default letter spacing", 0.0,
                new Paint().getLetterSpacing(), EPS);
    }

    public void testLetterSpacing() {
        Paint p = new Paint();
        p.setLetterSpacing(0.5f);
        assertEquals("letter spacing", 0.5, p.getLetterSpacing(), EPS);
    }

    public void testWordSpacingDefault() {
        assertEquals("default word spacing", 0.0,
                new Paint().getWordSpacing(), EPS);
    }

    public void testWordSpacing() {
        Paint p = new Paint();
        p.setWordSpacing(2f);
        assertEquals("word spacing", 2.0, p.getWordSpacing(), EPS);
    }

    public void testFontFeatureSettingsDefault() {
        assertNull("default font feature settings", new Paint().getFontFeatureSettings());
    }

    public void testFontFeatureSettings() {
        Paint p = new Paint();
        p.setFontFeatureSettings("'smcp'");
        assertEquals("font feature settings", "'smcp'",
                p.getFontFeatureSettings());
    }

    public void testElegantTextHeight() {
        Paint p = new Paint();
        assertFalse("default elegant text height", p.isElegantTextHeight());
        p.setElegantTextHeight(true);
        assertTrue("elegant text height after set", p.isElegantTextHeight());
    }

    public void testHyphenEdit() {
        Paint p = new Paint();
        assertEquals("default start hyphen edit", 0, p.getStartHyphenEdit());
        assertEquals("default end hyphen edit", 0, p.getEndHyphenEdit());
        p.setStartHyphenEdit(1);
        p.setEndHyphenEdit(2);
        assertEquals("start hyphen edit", 1, p.getStartHyphenEdit());
        assertEquals("end hyphen edit", 2, p.getEndHyphenEdit());
    }

    public void testShadowLayerGetters() {
        Paint p = new Paint();
        p.setShadowLayer(2f, 3f, 4f, Color.RED);
        assertEquals("shadow radius", 2.0, p.getShadowLayerRadius(), EPS);
        assertEquals("shadow dx", 3.0, p.getShadowLayerDx(), EPS);
        assertEquals("shadow dy", 4.0, p.getShadowLayerDy(), EPS);
        assertEquals("shadow color", Color.RED, p.getShadowLayerColor());
    }

    public void testClearShadowLayerResetsRadius() {
        Paint p = new Paint();
        p.setShadowLayer(2f, 3f, 4f, Color.RED);
        p.clearShadowLayer();
        assertEquals("radius after clear", 0.0, p.getShadowLayerRadius(), EPS);
    }

    public void testTextLocaleDefaultIsNotNull() {
        assertNotNull("default text locale", new Paint().getTextLocale());
    }

    public void testSetTextLocale() {
        Paint p = new Paint();
        p.setTextLocale(java.util.Locale.JAPAN);
        assertEquals("text locale", java.util.Locale.JAPAN, p.getTextLocale());
    }

    public void testSetTextLocaleNullThrows() {
        assertThrows("setTextLocale(null) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        new Paint().setTextLocale(null);
                    }
                });
    }

    public void testMeasureTextOfEmptyStringIsZero() {
        assertEquals("measureText(\"\")", 0.0, new Paint().measureText(""), EPS);
    }

    public void testMeasureTextNullThrows() {
        assertThrows("measureText(null) throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        new Paint().measureText((String) null);
                    }
                });
    }

    public void testBreakTextOfEmptyStringIsZero() {
        assertEquals("breakText(\"\")", 0, new Paint().breakText("", true, 100, null));
    }

    public void testGetTextWidthsOfEmptyStringIsZero() {
        assertEquals("getTextWidths(\"\")", 0,
                new Paint().getTextWidths("", new float[0]));
    }

    public void testHasGlyphOfEmptyStringIsFalse() {
        assertFalse("hasGlyph(\"\")", new Paint().hasGlyph(""));
    }

    public void testHasGlyphOfAsciiIsTrue() {
        assertTrue("hasGlyph(\"A\")", new Paint().hasGlyph("A"));
    }

    public void testFontMetricsIsNotNull() {
        assertNotNull("getFontMetrics()", new Paint().getFontMetrics());
    }

    public void testFontMetricsIntIsNotNull() {
        assertNotNull("getFontMetricsInt()", new Paint().getFontMetricsInt());
    }

    public void testAscentIsNotPositive() {
        assertTrue("ascent() <= 0", new Paint().ascent() <= 0f);
    }

    public void testDescentIsNotNegative() {
        assertTrue("descent() >= 0", new Paint().descent() >= 0f);
    }

    public void testResetRestoresDefaultColor() {
        Paint p = new Paint();
        p.setColor(Color.RED);
        p.reset();
        assertEquals("color after reset is opaque black", Color.BLACK, p.getColor());
    }

    public void testResetClearsShader() {
        Paint p = new Paint();
        p.setShader(null);
        p.reset();
        assertNull("shader after reset", p.getShader());
    }

    public void testCopyConstructorCopiesColor() {
        Paint src = new Paint();
        src.setColor(0xFF123456);
        Paint copy = new Paint(src);
        assertEquals("copied color", 0xFF123456, copy.getColor());
    }

    public void testSetPaintCopiesColor() {
        Paint src = new Paint();
        src.setColor(0xFF654321);
        Paint dst = new Paint();
        dst.set(src);
        assertEquals("color copied by set()", 0xFF654321, dst.getColor());
    }

    public void testSetPaintCopiesStyle() {
        Paint src = new Paint();
        src.setStyle(Paint.Style.STROKE);
        Paint dst = new Paint();
        dst.set(src);
        assertEquals("style copied by set()", Paint.Style.STROKE, dst.getStyle());
    }
}
