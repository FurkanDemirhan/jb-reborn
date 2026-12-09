package com.jbr.selftest.tests;

import android.icu.text.DecimalFormat;
import android.icu.text.ListFormatter;
import android.icu.text.MeasureFormat;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.icu.util.ULocale;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.*;

/** MeasureUnit, Measure, MeasureFormat and ListFormatter: Android 10 behaviour of the compat subset. */
public class IcuMeasureTests {

    private static String measure(Locale locale, MeasureFormat.FormatWidth width, double number, MeasureUnit unit) {
        return MeasureFormat.getInstance(locale, width)
                .formatMeasure(new Measure(Double.valueOf(number), unit), new StringBuilder()).toString();
    }

    // ---- MeasureUnit ----

    public void testMeasureUnitTypeAndSubtype() {
        assertEquals("MeasureUnit.METER type", "length", MeasureUnit.METER.getType());
        assertEquals("MeasureUnit.METER subtype", "meter", MeasureUnit.METER.getSubtype());
    }

    public void testMeasureUnitToString() {
        assertEquals("MeasureUnit.METER toString", "length-meter", MeasureUnit.METER.toString());
    }

    public void testMeasureUnitAvailableTypes() {
        Set<String> types = MeasureUnit.getAvailableTypes();
        assertTrue("MeasureUnit types contains length", types.contains("length"));
        assertTrue("MeasureUnit types contains mass", types.contains("mass"));
        assertTrue("MeasureUnit types contains duration", types.contains("duration"));
        assertTrue("MeasureUnit types contains temperature", types.contains("temperature"));
    }

    public void testMeasureUnitGetAvailableForType() {
        Set<MeasureUnit> lengths = MeasureUnit.getAvailable("length");
        assertFalse("MeasureUnit.getAvailable(length) not empty", lengths.isEmpty());
        assertTrue("MeasureUnit.getAvailable(length) contains METER", lengths.contains(MeasureUnit.METER));
    }

    public void testMeasureUnitGetAvailableAll() {
        assertTrue("MeasureUnit.getAvailable() contains KILOGRAM",
                MeasureUnit.getAvailable().contains(MeasureUnit.KILOGRAM));
    }

    public void testMeasureUnitForIdentifier() {
        assertEquals("MeasureUnit.forIdentifier(meter)", MeasureUnit.METER, MeasureUnit.forIdentifier("meter"));
        assertNull("MeasureUnit.forIdentifier(unknown)", MeasureUnit.forIdentifier("no-such-unit"));
    }

    public void testMeasureUnitEquals() {
        assertTrue("MeasureUnit equals same unit", MeasureUnit.METER.equals(MeasureUnit.forIdentifier("meter")));
        assertFalse("MeasureUnit not equals other unit", MeasureUnit.METER.equals(MeasureUnit.KILOMETER));
        assertFalse("MeasureUnit not equals String", MeasureUnit.METER.equals("length-meter"));
    }

    public void testMeasureUnitHashCode() {
        assertEquals("MeasureUnit hashCode of equal units", MeasureUnit.METER.hashCode(),
                MeasureUnit.forIdentifier("meter").hashCode());
    }

    public void testMeasureUnitTypesOfSpecificUnits() {
        assertEquals("SQUARE_METER type", "area", MeasureUnit.SQUARE_METER.getType());
        assertEquals("KILOGRAM type", "mass", MeasureUnit.KILOGRAM.getType());
        assertEquals("CELSIUS subtype", "celsius", MeasureUnit.CELSIUS.getSubtype());
    }

    // ---- Measure ----

    public void testMeasureAccessors() {
        Measure m = new Measure(Integer.valueOf(3), MeasureUnit.KILOGRAM);
        assertEquals("Measure.getNumber", Integer.valueOf(3), m.getNumber());
        assertEquals("Measure.getUnit", MeasureUnit.KILOGRAM, m.getUnit());
    }

    public void testMeasureEqualsAndHashCode() {
        Measure a = new Measure(Double.valueOf(2.5), MeasureUnit.LITER);
        Measure b = new Measure(Double.valueOf(2.5), MeasureUnit.LITER);
        assertTrue("Measure equals", a.equals(b));
        assertEquals("Measure hashCode", a.hashCode(), b.hashCode());
        assertFalse("Measure not equals other unit", a.equals(new Measure(Double.valueOf(2.5), MeasureUnit.GALLON)));
    }

    public void testMeasureNullNumberThrows() {
        try {
            new Measure(null, MeasureUnit.METER);
            fail("Measure(null, unit) must throw NullPointerException");
        } catch (NullPointerException expected) {
        }
    }

    public void testMeasureNullUnitThrows() {
        try {
            new Measure(Integer.valueOf(1), null);
            fail("Measure(number, null) must throw NullPointerException");
        } catch (NullPointerException expected) {
        }
    }

    public void testMeasureToStringContainsUnit() {
        String s = new Measure(Integer.valueOf(7), MeasureUnit.METER).toString();
        assertTrue("Measure.toString contains unit", s.indexOf("length-meter") >= 0);
    }

    // ---- MeasureFormat ----

    public void testMeasureFormatWideSingular() {
        assertEquals("MeasureFormat WIDE 1 meter", "1 meter",
                measure(Locale.US, MeasureFormat.FormatWidth.WIDE, 1, MeasureUnit.METER));
    }

    public void testMeasureFormatWidePlural() {
        assertEquals("MeasureFormat WIDE 2 meters", "2 meters",
                measure(Locale.US, MeasureFormat.FormatWidth.WIDE, 2, MeasureUnit.METER));
    }

    public void testMeasureFormatShort() {
        assertEquals("MeasureFormat SHORT", "1 m",
                measure(Locale.US, MeasureFormat.FormatWidth.SHORT, 1, MeasureUnit.METER));
    }

    public void testMeasureFormatNarrow() {
        assertEquals("MeasureFormat NARROW", "1m",
                measure(Locale.US, MeasureFormat.FormatWidth.NARROW, 1, MeasureUnit.METER));
    }

    public void testMeasureFormatGetWidth() {
        assertEquals("MeasureFormat.getWidth", MeasureFormat.FormatWidth.SHORT,
                MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.SHORT).getWidth());
    }

    public void testMeasureFormatGetLocale() {
        assertEquals("MeasureFormat.getLocale language", "en",
                MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE).getLocale().getLanguage());
    }

    public void testMeasureFormatFromULocale() {
        MeasureFormat mf = MeasureFormat.getInstance(new ULocale("en_US"), MeasureFormat.FormatWidth.WIDE);
        assertEquals("MeasureFormat(ULocale) 3 kilograms", "3 kilograms",
                mf.formatMeasure(new Measure(Integer.valueOf(3), MeasureUnit.KILOGRAM), new StringBuilder()).toString());
    }

    public void testFormatMeasuresWide() {
        assertEquals("MeasureFormat.formatMeasures", "1 meter, 2 meters",
                MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE)
                        .formatMeasures(new Measure(Integer.valueOf(1), MeasureUnit.METER),
                                new Measure(Integer.valueOf(2), MeasureUnit.METER)));
    }

    public void testFormatMeasuresNarrowJoinsWithSpace() {
        assertEquals("MeasureFormat.formatMeasures NARROW", "1m 2m",
                MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.NARROW)
                        .formatMeasures(new Measure(Integer.valueOf(1), MeasureUnit.METER),
                                new Measure(Integer.valueOf(2), MeasureUnit.METER)));
    }

    public void testFormatMeasuresAppendTo() {
        StringBuilder sb = new StringBuilder("x:");
        MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE)
                .formatMeasures(sb, null, new Measure(Integer.valueOf(1), MeasureUnit.METER));
        assertEquals("MeasureFormat.formatMeasures(StringBuilder)", "x:1 meter", sb.toString());
    }

    public void testFormatObjectMeasure() {
        StringBuffer sb = new StringBuffer();
        MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE)
                .format(new Measure(Integer.valueOf(3), MeasureUnit.KILOGRAM), sb, null);
        assertEquals("MeasureFormat.format(Measure)", "3 kilograms", sb.toString());
    }

    public void testFormatObjectMeasureArray() {
        StringBuffer sb = new StringBuffer();
        MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE)
                .format(new Measure[] { new Measure(Integer.valueOf(1), MeasureUnit.HOUR),
                        new Measure(Integer.valueOf(2), MeasureUnit.MINUTE) }, sb, null);
        assertEquals("MeasureFormat.format(Measure[])", "1 hour, 2 minutes", sb.toString());
    }

    public void testFormatObjectRejectsOtherTypes() {
        try {
            MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE)
                    .format("not a measure", new StringBuffer(), null);
            fail("format(String) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }

    public void testMeasureFormatWithCustomNumberFormat() {
        MeasureFormat mf = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE, new DecimalFormat("0.0"));
        assertEquals("MeasureFormat custom number format", "2.0 meters",
                mf.formatMeasure(new Measure(Integer.valueOf(2), MeasureUnit.METER), new StringBuilder()).toString());
    }

    public void testMeasureFormatParseUnsupported() {
        try {
            MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE)
                    .parseObject("1 meter", new java.text.ParsePosition(0));
            fail("MeasureFormat.parseObject must throw UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
        }
    }

    public void testUnitDisplayNameIsNotEmpty() {
        MeasureFormat wide = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        MeasureFormat narrow = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.NARROW);
        String wideName = wide.getUnitDisplayName(MeasureUnit.METER);
        String narrowName = narrow.getUnitDisplayName(MeasureUnit.METER);
        assertTrue("MeasureFormat.getUnitDisplayName WIDE non-empty", wideName.length() > 0);
        assertTrue("MeasureFormat.getUnitDisplayName NARROW shorter than WIDE", narrowName.length() < wideName.length());
    }

    // ---- ListFormatter ----

    public void testListTwoItems() {
        assertEquals("ListFormatter en two", "a and b", ListFormatter.getInstance(Locale.US).format("a", "b"));
    }

    public void testListThreeItemsUsesOxfordComma() {
        assertEquals("ListFormatter en three", "a, b, and c",
                ListFormatter.getInstance(Locale.US).format("a", "b", "c"));
    }

    public void testListFourItems() {
        assertEquals("ListFormatter en four", "a, b, c, and d",
                ListFormatter.getInstance(Locale.US).format("a", "b", "c", "d"));
    }

    public void testListOneItem() {
        assertEquals("ListFormatter one", "a", ListFormatter.getInstance(Locale.US).format("a"));
    }

    public void testListNoItems() {
        assertEquals("ListFormatter none", "", ListFormatter.getInstance(Locale.US).format());
    }

    public void testListBritishEnglishHasNoOxfordComma() {
        assertEquals("ListFormatter en_GB three", "a, b and c",
                ListFormatter.getInstance(Locale.UK).format("a", "b", "c"));
    }

    public void testListGerman() {
        assertEquals("ListFormatter de three", "a, b und c",
                ListFormatter.getInstance(Locale.GERMANY).format("a", "b", "c"));
    }

    public void testListFrench() {
        assertEquals("ListFormatter fr two", "a et b",
                ListFormatter.getInstance(Locale.FRANCE).format("a", "b"));
    }

    public void testListTurkish() {
        assertEquals("ListFormatter tr two", "a ve b",
                ListFormatter.getInstance(new Locale("tr")).format("a", "b"));
    }

    public void testListRussian() {
        assertEquals("ListFormatter ru two", "a \u0438 b",
                ListFormatter.getInstance(new Locale("ru")).format("a", "b"));
    }

    public void testListJapaneseFallsBackToComma() {
        assertEquals("ListFormatter ja three", "a, b, c",
                ListFormatter.getInstance(Locale.JAPAN).format("a", "b", "c"));
    }

    public void testListFromCollection() {
        assertEquals("ListFormatter.format(Collection)", "a, b, and c",
                ListFormatter.getInstance(Locale.US).format(Arrays.asList("a", "b", "c")));
    }

    public void testListFromEmptyCollection() {
        assertEquals("ListFormatter.format(empty)", "",
                ListFormatter.getInstance(Locale.US).format(Collections.emptyList()));
    }

    public void testListNonStringItems() {
        assertEquals("ListFormatter numbers", "1, 2, and 3",
                ListFormatter.getInstance(Locale.US).format(Integer.valueOf(1), Integer.valueOf(2), Integer.valueOf(3)));
    }

    public void testListFromULocale() {
        assertEquals("ListFormatter(ULocale)", "a and b",
                ListFormatter.getInstance(new ULocale("en_US")).format("a", "b"));
    }

    public void testListGetPatternForNumItems() {
        assertEquals("ListFormatter.getPatternForNumItems", "{0}",
                ListFormatter.getInstance(Locale.US).getPatternForNumItems(3));
    }

    public void testListGetInstanceDefault() {
        assertNotNull("ListFormatter.getInstance()", ListFormatter.getInstance());
    }
}
