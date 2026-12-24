package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.FieldPosition;
import java.util.Iterator;
import java.util.Locale;

/**
 * jbr round 12 (r12-1): android.icu behaviour as Android 10 gives it. Members are newer than the compile classpath, so
 * everything goes through the small reflection helpers below (also used by Round12Tests).
 */
public class Round12IcuTests {
    static Class<?> cls(String name) throws Exception { return Class.forName(name); }

    static Object make(String name, Object... args) throws Exception {
        for (Constructor<?> c : cls(name).getConstructors()) {
            if (!fits(c.getParameterTypes(), args)) continue;
            try { return c.newInstance(args); } catch (InvocationTargetException e) { throw rethrow(e); }
        }
        throw new NoSuchMethodException(name + ".<init>/" + args.length);
    }

    /** instance call on an object, static call when the target is a Class */
    static Object on(Object target, String name, Object... args) throws Exception {
        boolean stat = target instanceof Class;
        Class<?> c = stat ? (Class<?>) target : target.getClass();
        Method best = null;
        int bestScore = -1;
        for (Method m : c.getMethods()) {
            if (!m.getName().equals(name) || m.isBridge() || !fits(m.getParameterTypes(), args)) continue;
            int score = 0;
            for (int i = 0; i < args.length; i++) if (args[i] != null && box(m.getParameterTypes()[i]) == args[i].getClass()) score++;
            if (score > bestScore) { best = m; bestScore = score; }
        }
        if (best == null) throw new NoSuchMethodException(c.getName() + "." + name + "/" + args.length);
        best.setAccessible(true);
        try { return best.invoke(stat ? null : target, args); } catch (InvocationTargetException e) { throw rethrow(e); }
    }

    static Object field(String name, String field) throws Exception { return cls(name).getField(field).get(null); }

    private static boolean fits(Class<?>[] types, Object[] args) {
        if (types.length != args.length) return false;
        for (int i = 0; i < types.length; i++) {
            if (args[i] == null ? types[i].isPrimitive() : !box(types[i]).isInstance(args[i])) return false;
        }
        return true;
    }

    private static Class<?> box(Class<?> c) {
        if (!c.isPrimitive()) return c;
        return java.lang.reflect.Array.get(java.lang.reflect.Array.newInstance(c, 1), 0).getClass();
    }

    private static Exception rethrow(InvocationTargetException e) {
        if (e.getCause() instanceof Error) throw (Error) e.getCause();
        return (Exception) e.getCause();
    }

    private static final String ICU = "android.icu.text.", UTIL = "android.icu.util.";
    private static final long JAN_5_2026_NOON_UTC = 1767614400000L;

    // ---- DateFormat (105 apps call setContext) ----

    private static Object skeleton() throws Exception { return on(cls(ICU + "DateFormat"), "getPatternInstance", "yMMMd", Locale.US); }

    public void testDateFormatSetContextKeepsCapitalization() throws Exception {
        Object f = skeleton();
        Object type = field(ICU + "DisplayContext$Type", "CAPITALIZATION");
        assertSame("default", field(ICU + "DisplayContext", "CAPITALIZATION_NONE"), on(f, "getContext", type));
        Object start = field(ICU + "DisplayContext", "CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE");
        on(f, "setContext", start);
        on(f, "setContext", field(ICU + "DisplayContext", "STANDARD_NAMES"));   // not a capitalization: ignored
        assertSame("kept", start, on(f, "getContext", type));
        assertEquals("Jan 5, 2026", on(f, "format", new java.util.Date(JAN_5_2026_NOON_UTC)));
    }

    public void testDateFormatOtherContextTypesReadNone() throws Exception {
        assertSame("A10 answers CAPITALIZATION_NONE for every other type", field(ICU + "DisplayContext", "CAPITALIZATION_NONE"),
                on(skeleton(), "getContext", field(ICU + "DisplayContext$Type", "DIALECT_HANDLING")));
    }

    // ---- DecimalFormat ----

    private static Object decimal(String pattern) throws Exception {
        return make(ICU + "DecimalFormat", pattern, on(cls(ICU + "DecimalFormatSymbols"), "getInstance", Locale.US));
    }

    public void testDecimalFormatSignificantDigits() throws Exception {
        Object f = decimal("#,##0");
        assertEquals("1,235", on(f, "format", 1234.5678));
        on(f, "setSignificantDigitsUsed", true);   // defaults 1..6
        assertEquals("1,234.57", on(f, "format", 1234.5678));
        on(f, "setMaximumSignificantDigits", 3);
        assertEquals("1,230", on(f, "format", 1234.5678));
        on(f, "setMinimumSignificantDigits", 3);
        assertEquals("1.20", on(f, "format", 1.2));
        assertEquals("min", 3, on(f, "getMinimumSignificantDigits"));
    }

    public void testDecimalFormatAffixesAndSymbols() throws Exception {
        Object f = decimal("#,##0.##");
        assertEquals("-", on(f, "getNegativePrefix"));
        assertEquals("", on(f, "getNegativeSuffix"));
        Object s = on(cls(ICU + "DecimalFormatSymbols"), "getInstance", Locale.US);
        assertEquals("plus", '+', on(s, "getPlusSign"));
        assertEquals("-", on(s, "getMinusSignString"));
        on(s, "setCurrencySymbol", "¤¤x");
        assertEquals("¤¤x", on(s, "getCurrencySymbol"));
    }

    // ---- symbols, pattern, relative time, measures ----

    public void testDateSymbolsAndLocalizedPattern() throws Exception {
        Object s = on(cls(ICU + "DateFormatSymbols"), "getInstance", Locale.US);
        assertEquals(new String[] {"AM", "PM"}, on(s, "getAmPmStrings"));
        assertEquals("yyyy-MM-dd", on(make(ICU + "SimpleDateFormat", "yyyy-MM-dd", Locale.US), "toLocalizedPattern"));
    }

    public void testRelativeCombineDateAndTime() throws Exception {
        Object f = on(cls(ICU + "RelativeDateTimeFormatter"), "getInstance", Locale.US);
        assertEquals("yesterday, 3:50 PM", on(f, "combineDateAndTime", "yesterday", "3:50 PM"));
    }

    private static String perSecond(String width) throws Exception {
        Object w = field(ICU + "MeasureFormat$FormatWidth", width);
        Object f = on(cls(ICU + "MeasureFormat"), "getInstance", Locale.US, w);
        Object m = make(UTIL + "Measure", 5, field(UTIL + "MeasureUnit", "METER"));
        return on(f, "formatMeasurePerUnit", m, field(UTIL + "MeasureUnit", "SECOND"), new StringBuilder(), new FieldPosition(0)).toString();
    }

    public void testMeasurePerUnitWide() throws Exception { assertEquals("5 meters per second", perSecond("WIDE")); }

    public void testMeasurePerUnitShort() throws Exception { assertEquals("5 m/s", perSecond("SHORT")); }

    public void testNewMeasureUnits() throws Exception {
        assertEquals("micrometer", on(field(UTIL + "MeasureUnit", "MICROMETER"), "getSubtype"));
        assertEquals("microgram", on(field(UTIL + "MeasureUnit", "MICROGRAM"), "getSubtype"));
        assertEquals("cubic-meter", on(field(UTIL + "MeasureUnit", "CUBIC_METER"), "getSubtype"));
    }

    // ---- LocaleData, ULocale ----

    public void testMeasurementSystem() throws Exception {
        String[][] want = { {"en_US", "US"}, {"en_GB", "UK"}, {"fr_FR", "SI"} };
        for (String[] w : want) {
            assertSame(w[0], field(UTIL + "LocaleData$MeasurementSystem", w[1]),
                    on(cls(UTIL + "LocaleData"), "getMeasurementSystem", make(UTIL + "ULocale", w[0])));
        }
    }

    public void testULocaleBuilder() throws Exception {
        Object b = make(UTIL + "ULocale$Builder");
        on(b, "setLanguageTag", "sr-Latn-RS");
        on(b, "setUnicodeLocaleKeyword", "nu", "thai");
        Object l = on(b, "build");
        assertEquals("sr", on(l, "getLanguage"));
        assertEquals("Latn", on(l, "getScript"));
        assertEquals("RS", on(l, "getCountry"));
        assertEquals("thai", on(l, "getKeywordValue", "numbers"));
        on(b, "clearExtensions");
        assertNull("cleared", on(on(b, "build"), "getKeywords"));
    }

    public void testULocaleKeywordsAndAcceptLanguage() throws Exception {
        Object l = make(UTIL + "ULocale", "de_DE@collation=phonebook");
        assertEquals("collation", ((Iterator<?>) on(l, "getKeywords")).next());
        assertEquals("phonebook", on(l, "getKeywordValue", "collation"));
        Object available = java.lang.reflect.Array.newInstance(cls(UTIL + "ULocale"), 2);
        java.lang.reflect.Array.set(available, 0, make(UTIL + "ULocale", "en"));
        java.lang.reflect.Array.set(available, 1, make(UTIL + "ULocale", "fr"));
        boolean[] fallback = new boolean[1];
        Object got = on(cls(UTIL + "ULocale"), "acceptLanguage", "fr-CH, en;q=0.8", available, fallback);
        assertEquals("fr", String.valueOf(got));
        assertTrue("fallback", fallback[0]);
        assertTrue("available", ((Object[]) on(cls(UTIL + "ULocale"), "getAvailableLocales")).length > 0);
    }

    // ---- Transliterator, collation, Bidi, UCharacter ----

    private static Object translit(String id, String text) throws Exception {
        return on(on(cls(ICU + "Transliterator"), "getInstance", id), "transliterate", text);
    }

    public void testTransliterateToAscii() throws Exception {
        assertEquals("Moskva cafe", translit("Any-Latin; Latin-ASCII", "Москва café"));
    }

    public void testTransliterateNfd() throws Exception { assertEquals("e\u0301", translit("NFD", "\u00e9")); }

    private static Object collator() throws Exception { return on(cls(ICU + "Collator"), "getInstance", Locale.US); }

    private static int cmp(Object collator, String a, String b) throws Exception {
        return Integer.signum((Integer) on(collator, "compare", a, b));
    }

    public void testCollatorNumeric() throws Exception {
        Object c = collator();
        assertEquals("default", 1, cmp(c, "a2", "a10"));
        on(c, "setNumericCollation", true);
        assertEquals("numeric", -1, cmp(c, "a2", "a10"));
        assertEquals("numeric survives clone", -1, cmp(on(c, "clone"), "a2", "a10"));
        assertEquals("other instances unchanged", 1, cmp(collator(), "a2", "a10"));
    }

    public void testCollatorCaseAndAlternate() throws Exception {
        Object c = collator();
        assertEquals("lower first by default", -1, cmp(c, "a", "A"));
        on(c, "setUpperCaseFirst", true);
        assertEquals("upper first", 1, cmp(c, "a", "A"));
        on(c, "setCaseFirstDefault");
        on(c, "setLowerCaseFirst", true);
        assertEquals("lower first", -1, cmp(c, "a", "A"));
        on(c, "setCaseLevel", true);
        assertEquals("case level", true, on(c, "isCaseLevel"));
        on(c, "setCaseLevel", false);
        assertTrue("hyphen matters", cmp(c, "a-b", "ab") != 0);
        on(c, "setAlternateHandlingShifted", true);
        assertEquals("shifted ignores it", 0, cmp(c, "a-b", "ab"));
    }

    public void testBidiRunsAndIndexes() throws Exception {
        Object ltr = field(ICU + "Bidi", "DIRECTION_DEFAULT_LEFT_TO_RIGHT");
        Object bidi = make(ICU + "Bidi", "abc \u05d0\u05d1", ((Number) ltr).intValue());
        assertEquals("hebrew level", (byte) 1, on(bidi, "getLevelAt", 4));
        assertEquals("visual", 5, on(bidi, "getVisualIndex", 4));
        assertEquals("first run", 4, on(on(bidi, "getLogicalRun", 0), "getLimit"));
        assertEquals("line", 3, on(on(bidi, "createLineBidi", 0, 3), "getLength"));
    }

    public void testUCharacterMirrorAndProperties() throws Exception {
        Object u = cls("android.icu.lang.UCharacter");
        assertEquals("paren", (int) ')', on(u, "getMirror", (int) '('));
        assertEquals("less-or-equal", 0x2265, on(u, "getMirror", 0x2264));
        assertEquals("none", (int) 'a', on(u, "getMirror", (int) 'a'));
        assertEquals("script of beh", 2, on(u, "getIntPropertyValue", 0x628, 0x100A));
        assertEquals("bidi class of a", 0, on(u, "getIntPropertyValue", (int) 'a', 0x1000));
    }
}
