package com.jbr.selftest.tests;

import android.icu.text.MeasureFormat;
import android.icu.text.UFormat;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.icu.util.ULocale;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

public class IcuMeasureFormatTests {

    private static MeasureFormat wide() {
        return MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE);
    }

    private static MeasureFormat shortWidth() {
        return MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.SHORT);
    }

    private static MeasureFormat narrow() {
        return MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.NARROW);
    }

    private static Measure meter(int n) {
        return new Measure(n, MeasureUnit.METER);
    }

    private static Measure second(int n) {
        return new Measure(n, MeasureUnit.SECOND);
    }

    private static DecimalFormat df(String pattern) {
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ENGLISH));
    }

    private static int count(String hay, String needle) {
        int c = 0, i = 0;
        while ((i = hay.indexOf(needle, i)) >= 0) {
            c++;
            i += needle.length();
        }
        return c;
    }

    private static String measureText(MeasureFormat f, Measure m) {
        StringBuilder sb = new StringBuilder();
        f.formatMeasure(m, sb);
        return sb.toString();
    }

    // ---------- construction / width / locale ----------

    public void testGetInstanceLocaleNonNull() {
        assertNotNull("getInstance(Locale) returns instance", wide());
    }

    public void testGetInstanceULocaleNonNull() {
        MeasureFormat f = MeasureFormat.getInstance(new ULocale("en"), MeasureFormat.FormatWidth.WIDE);
        assertNotNull("getInstance(ULocale) returns instance", f);
    }

    public void testGetInstanceWithNumberFormatNonNull() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("0.00"));
        assertNotNull("getInstance(Locale, width, NumberFormat)", f);
    }

    public void testGetInstanceULocaleWithNumberFormatNonNull() {
        MeasureFormat f = MeasureFormat.getInstance(new ULocale("en"), MeasureFormat.FormatWidth.SHORT, df("0"));
        assertNotNull("getInstance(ULocale, width, NumberFormat)", f);
        assertEquals("width kept with custom format", MeasureFormat.FormatWidth.SHORT, f.getWidth());
    }

    public void testGetWidthWide() {
        assertEquals("getWidth WIDE", MeasureFormat.FormatWidth.WIDE, wide().getWidth());
    }

    public void testGetWidthShort() {
        assertEquals("getWidth SHORT", MeasureFormat.FormatWidth.SHORT, shortWidth().getWidth());
    }

    public void testGetWidthNarrow() {
        assertEquals("getWidth NARROW", MeasureFormat.FormatWidth.NARROW, narrow().getWidth());
    }

    public void testGetWidthNumeric() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.NUMERIC);
        assertEquals("getWidth NUMERIC", MeasureFormat.FormatWidth.NUMERIC, f.getWidth());
    }

    public void testFormatWidthValuesLength() {
        assertEquals("FormatWidth has 4 values", 4, MeasureFormat.FormatWidth.values().length);
    }

    public void testFormatWidthValueOf() {
        assertEquals("valueOf(WIDE)", MeasureFormat.FormatWidth.WIDE, MeasureFormat.FormatWidth.valueOf("WIDE"));
        assertEquals("valueOf(NUMERIC)", MeasureFormat.FormatWidth.NUMERIC, MeasureFormat.FormatWidth.valueOf("NUMERIC"));
    }

    public void testGetLocaleLanguage() {
        assertEquals("getLocale().getLanguage() for ENGLISH", "en", wide().getLocale().getLanguage());
    }

    public void testGetLocaleCountry() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        assertEquals("getLocale().getCountry() for US", "US", f.getLocale().getCountry());
    }

    public void testGetLocaleFromULocale() {
        MeasureFormat f = MeasureFormat.getInstance(new ULocale("fr"), MeasureFormat.FormatWidth.WIDE);
        assertEquals("getLocale language from ULocale(fr)", "fr", f.getLocale().getLanguage());
    }

    public void testFormatIsUFormat() {
        assertTrue("MeasureFormat is a UFormat", wide() instanceof UFormat);
    }

    // ---------- formatMeasure(Measure, StringBuilder) ----------

    public void testFormatMeasureAppends() {
        StringBuilder sb = new StringBuilder();
        wide().formatMeasure(meter(1), sb);
        assertTrue("formatMeasure appends something", sb.length() > 0);
    }

    public void testFormatMeasureSameBuilder() {
        StringBuilder sb = new StringBuilder();
        StringBuilder ret = wide().formatMeasure(meter(1), sb);
        assertSame("formatMeasure returns the same builder", sb, ret);
    }

    public void testFormatMeasureBuilderInitialContentKept() {
        StringBuilder sb = new StringBuilder("X");
        wide().formatMeasure(meter(1), sb);
        assertTrue("existing builder content kept", sb.toString().startsWith("X"));
    }

    public void testFormatMeasureZeroStartsWithZero() {
        assertTrue("0 meters starts with 0", measureText(wide(), meter(0)).startsWith("0"));
    }

    public void testFormatMeasureNegativeStartsWithMinus() {
        assertTrue("-1 meters starts with -1", measureText(wide(), meter(-1)).startsWith("-1"));
    }

    public void testFormatMeasureDefaultFraction() {
        assertTrue("1.5 keeps one fraction digit", measureText(wide(), new Measure(1.5, MeasureUnit.METER)).startsWith("1.5"));
    }

    public void testFormatMeasureInjectedFormat() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("0.00"));
        assertTrue("injected 0.00 format used", measureText(f, meter(1)).startsWith("1.00"));
    }

    public void testFormatMeasureInjectedFraction() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("0.0"));
        assertTrue("injected 0.0 format used", measureText(f, new Measure(2.5, MeasureUnit.METER)).startsWith("2.5"));
    }

    public void testFormatMeasureInjectedGrouping() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("#,##0"));
        assertTrue("injected grouping used", measureText(f, meter(1234)).startsWith("1,234"));
    }

    public void testFormatMeasureContainsUnitText() {
        String s = measureText(wide(), meter(1));
        assertTrue("number plus unit text", s.length() > "1".length());
    }

    public void testFormatMeasureWideAndShortShareNumber() {
        String w = measureText(wide(), meter(2));
        String s = measureText(shortWidth(), meter(2));
        assertTrue("WIDE starts with number", w.startsWith("2"));
        assertTrue("SHORT starts with number", s.startsWith("2"));
    }

    // ---------- formatMeasures(Measure...) ----------

    public void testFormatMeasuresEmpty() {
        assertEquals("empty measures -> empty string", "", wide().formatMeasures());
    }

    public void testFormatMeasuresSingleEqualsDirect() {
        MeasureFormat f = wide();
        assertEquals("single measure matches formatMeasure", measureText(f, meter(3)), f.formatMeasures(meter(3)));
    }

    public void testFormatMeasuresSingleNoComma() {
        assertFalse("single measure has no list separator", wide().formatMeasures(meter(3)).contains(", "));
    }

    public void testFormatMeasuresTwoContainsBothNumbers() {
        String s = wide().formatMeasures(meter(1), second(2));
        assertTrue("contains 1", s.contains("1"));
        assertTrue("contains 2", s.contains("2"));
    }

    public void testFormatMeasuresOrderPreserved() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("0"));
        String s = f.formatMeasures(meter(1), second(2), meter(3));
        assertTrue("1 before 2", s.indexOf("1") < s.indexOf("2"));
        assertTrue("2 before 3", s.indexOf("2") < s.indexOf("3"));
    }

    public void testFormatMeasuresWideCommaSeparator() {
        assertTrue("WIDE uses comma-space", wide().formatMeasures(meter(1), second(2)).contains(", "));
    }

    public void testFormatMeasuresShortCommaSeparator() {
        assertTrue("SHORT uses comma-space", shortWidth().formatMeasures(meter(1), second(2)).contains(", "));
    }

    public void testFormatMeasuresNarrowNoComma() {
        assertFalse("NARROW has no comma separator", narrow().formatMeasures(meter(1), second(2)).contains(", "));
    }

    public void testFormatMeasuresWideSeparatorCount() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("0"));
        String s = f.formatMeasures(meter(1), second(2), meter(3));
        assertEquals("two separators for three measures", 2, count(s, ", "));
    }

    public void testFormatMeasuresNarrowSeparatorBetween() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.NARROW, df("0"));
        String s = f.formatMeasures(meter(1), second(2));
        assertTrue("NARROW joins with a space", s.contains(" "));
        assertEquals("exactly one join space", 1, count(s, " "));
    }

    public void testFormatMeasuresInjectedFormatBothNumbers() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE, df("0.00"));
        String s = f.formatMeasures(meter(1), second(2));
        assertTrue("first number has 2 decimals", s.startsWith("1.00"));
        assertTrue("second number has 2 decimals", s.contains("2.00"));
    }

    // ---------- formatMeasures(StringBuilder, FieldPosition, Measure...) ----------

    public void testFormatMeasuresBuilderReturnsSame() {
        StringBuilder sb = new StringBuilder();
        StringBuilder ret = wide().formatMeasures(sb, new FieldPosition(0), meter(1));
        assertSame("builder variant returns same builder", sb, ret);
    }

    public void testFormatMeasuresBuilderMatchesString() {
        MeasureFormat f = wide();
        StringBuilder sb = new StringBuilder();
        f.formatMeasures(sb, new FieldPosition(0), meter(1), second(2));
        assertEquals("builder variant matches varargs", f.formatMeasures(meter(1), second(2)), sb.toString());
    }

    public void testFormatMeasuresBuilderNarrowMatches() {
        MeasureFormat f = narrow();
        StringBuilder sb = new StringBuilder();
        f.formatMeasures(sb, new FieldPosition(0), meter(1), second(2));
        assertEquals("NARROW builder variant matches varargs", f.formatMeasures(meter(1), second(2)), sb.toString());
    }

    public void testFormatMeasuresBuilderAppends() {
        StringBuilder sb = new StringBuilder("pre|");
        wide().formatMeasures(sb, new FieldPosition(0), meter(1));
        assertTrue("builder content kept", sb.toString().startsWith("pre|"));
    }

    public void testFormatMeasuresBuilderEmpty() {
        StringBuilder sb = new StringBuilder();
        wide().formatMeasures(sb, new FieldPosition(0));
        assertEquals("no measures -> nothing appended", "", sb.toString());
    }

    // ---------- getUnitDisplayName ----------

    public void testGetUnitDisplayNameWideNonEmpty() {
        String s = wide().getUnitDisplayName(MeasureUnit.METER);
        assertNotNull("WIDE unit display name not null", s);
        assertTrue("WIDE unit display name not empty", s.length() > 0);
    }

    public void testGetUnitDisplayNameShortNonEmpty() {
        String s = shortWidth().getUnitDisplayName(MeasureUnit.METER);
        assertNotNull("SHORT unit display name not null", s);
        assertTrue("SHORT unit display name not empty", s.length() > 0);
    }

    public void testGetUnitDisplayNameTrimmedWide() {
        String s = wide().getUnitDisplayName(MeasureUnit.SECOND);
        assertEquals("WIDE unit display name is trimmed", s.trim(), s);
    }

    public void testGetUnitDisplayNameTrimmedShort() {
        String s = shortWidth().getUnitDisplayName(MeasureUnit.SECOND);
        assertEquals("SHORT unit display name is trimmed", s.trim(), s);
    }

    // ---------- format(Object, StringBuffer, FieldPosition) ----------

    public void testFormatObjectMeasure() {
        MeasureFormat f = wide();
        StringBuffer sb = new StringBuffer();
        f.format(meter(1), sb, new FieldPosition(0));
        assertEquals("format(Measure)", measureText(f, meter(1)), sb.toString());
    }

    public void testFormatObjectMeasureArray() {
        MeasureFormat f = wide();
        StringBuffer sb = new StringBuffer();
        f.format(new Measure[] { meter(1), second(2) }, sb, new FieldPosition(0));
        assertEquals("format(Measure[])", f.formatMeasures(meter(1), second(2)), sb.toString());
    }

    public void testFormatObjectEmptyArray() {
        StringBuffer sb = new StringBuffer();
        wide().format(new Measure[0], sb, new FieldPosition(0));
        assertEquals("format(empty Measure[])", "", sb.toString());
    }

    public void testFormatObjectAppends() {
        StringBuffer sb = new StringBuffer("pre");
        wide().format(meter(1), sb, new FieldPosition(0));
        assertTrue("existing buffer content kept", sb.toString().startsWith("pre"));
    }

    public void testFormatObjectReturnsBuffer() {
        StringBuffer sb = new StringBuffer();
        Object ret = wide().format(meter(1), sb, new FieldPosition(0));
        assertSame("format returns same buffer", sb, ret);
    }

    public void testFormatObjectStringThrowsIAE() {
        try {
            wide().format("not a measure", new StringBuffer(), new FieldPosition(0));
            fail("format(String) should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // documented: only Measure and Measure[] are accepted
        }
    }

    public void testFormatObjectIntegerThrowsIAE() {
        try {
            wide().format(Integer.valueOf(5), new StringBuffer(), new FieldPosition(0));
            fail("format(Integer) should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // documented: only Measure and Measure[] are accepted
        }
    }

    // ---------- parseObject ----------

    public void testParseObjectThrowsUnsupported() {
        try {
            wide().parseObject("1 m", new ParsePosition(0));
            fail("parseObject should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
            // MeasureFormat does not parse
        }
    }

    public void testParseObjectEmptyThrowsUnsupported() {
        try {
            wide().parseObject("", new ParsePosition(0));
            fail("parseObject(\"\") should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
            // MeasureFormat does not parse
        }
    }

    public void testParseObjectPositionThrowsUnsupported() {
        ParsePosition pos = new ParsePosition(0);
        try {
            narrow().parseObject("2 s", pos);
            fail("parseObject should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
            assertEquals("position not advanced", 0, pos.getIndex());
        }
    }

    // ---------- independence ----------

    public void testTwoInstancesIndependentWidths() {
        MeasureFormat a = wide();
        MeasureFormat b = narrow();
        assertEquals("first width", MeasureFormat.FormatWidth.WIDE, a.getWidth());
        assertEquals("second width", MeasureFormat.FormatWidth.NARROW, b.getWidth());
    }

    public void testTwoInstancesIndependentLocales() {
        MeasureFormat en = MeasureFormat.getInstance(Locale.ENGLISH, MeasureFormat.FormatWidth.WIDE);
        MeasureFormat fr = MeasureFormat.getInstance(Locale.FRENCH, MeasureFormat.FormatWidth.WIDE);
        assertEquals("english instance", "en", en.getLocale().getLanguage());
        assertEquals("french instance", "fr", fr.getLocale().getLanguage());
    }
}
