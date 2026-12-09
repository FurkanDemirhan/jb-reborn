package com.jbr.selftest.tests;

import android.icu.text.MessageFormat;
import android.icu.util.ULocale;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Android 10 behaviour of android.icu.text.MessageFormat (ICU message syntax over java.text):
 * arguments, number/date/time, choice, plural, selectordinal, select, quoting and errors.
 */
public class IcuMessageFormatTests {

    private static String fmt(String pattern, Object... args) {
        return new MessageFormat(pattern, Locale.US).format(args, new StringBuffer(), null).toString();
    }

    private static String fmtIn(String pattern, Locale locale, Object... args) {
        return new MessageFormat(pattern, locale).format(args, new StringBuffer(), null).toString();
    }

    private static Date at(int year, int month, int day) {
        return new GregorianCalendar(year, month, day).getTime();
    }

    private static Date at(int year, int month, int day, int hour, int minute) {
        return new GregorianCalendar(year, month, day, hour, minute).getTime();
    }

    // ---- text and arguments ----

    public void testPlainTextIsRenderedUnchanged() {
        assertEquals("MessageFormat plain text", "Hello, world", fmt("Hello, world"));
    }

    public void testEmptyPattern() {
        assertEquals("MessageFormat empty pattern", "", fmt(""));
    }

    public void testPositionalArgument() {
        assertEquals("MessageFormat {0}", "Hello Bob", fmt("Hello {0}", "Bob"));
    }

    public void testTwoArguments() {
        assertEquals("MessageFormat a{0}b{1}c", "a1b2c", fmt("a{0}b{1}c", Integer.valueOf(1), Integer.valueOf(2)));
    }

    public void testTextAroundArguments() {
        assertEquals("MessageFormat text around args", "[a] and [b]", fmt("[{0}] and [{1}]", "a", "b"));
    }

    public void testNamedArgumentWithMap() {
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("name", "Ann");
        assertEquals("MessageFormat {name}", "Hi Ann",
                new MessageFormat("Hi {name}", Locale.US).format(m, new StringBuffer(), null).toString());
    }

    public void testUsesNamedArgumentsTrue() {
        assertTrue("usesNamedArguments {name}", new MessageFormat("{name}", Locale.US).usesNamedArguments());
    }

    public void testUsesNamedArgumentsFalse() {
        assertFalse("usesNamedArguments {0}", new MessageFormat("{0}", Locale.US).usesNamedArguments());
    }

    public void testToPatternReturnsOriginal() {
        assertEquals("MessageFormat.toPattern", "x {0,number} y", new MessageFormat("x {0,number} y", Locale.US).toPattern());
    }

    public void testApplyPatternReplacesNodes() {
        MessageFormat mf = new MessageFormat("old {0}", Locale.US);
        mf.applyPattern("new {0}");
        assertEquals("MessageFormat.applyPattern", "new 7",
                mf.format(new Object[] { Integer.valueOf(7) }, new StringBuffer(), null).toString());
        assertEquals("MessageFormat.applyPattern toPattern", "new {0}", mf.toPattern());
    }

    public void testMissingArgumentKeepsPlaceholder() {
        assertEquals("MessageFormat missing argument", "{1}", fmt("{1}", "a"));
    }

    public void testFormatSingleObjectWrapsInArray() {
        StringBuffer sb = new StringBuffer();
        new MessageFormat("{0}", Locale.US).format(Integer.valueOf(42), sb, null);
        assertEquals("MessageFormat.format(Object)", "42", sb.toString());
    }

    // ---- number ----

    public void testNumberDefault() {
        assertEquals("MessageFormat {0} number", "12,345", fmt("{0}", Integer.valueOf(12345)));
    }

    public void testNumberStyleInteger() {
        assertEquals("MessageFormat {0,number,integer}", "1,234", fmt("{0,number,integer}", Integer.valueOf(1234)));
    }

    public void testNumberStylePercent() {
        assertEquals("MessageFormat {0,number,percent}", "25%", fmt("{0,number,percent}", Double.valueOf(0.25)));
    }

    public void testNumberStyleCurrency() {
        assertEquals("MessageFormat {0,number,currency}", "$12.50", fmt("{0,number,currency}", Double.valueOf(12.5)));
    }

    public void testNumberCustomPattern() {
        assertEquals("MessageFormat {0,number,#,##0.00}", "1,234.50",
                fmt("{0,number,#,##0.00}", Double.valueOf(1234.5)));
    }

    public void testNumberGermanLocale() {
        assertEquals("MessageFormat {0,number} de", "1.234,5",
                fmtIn("{0,number}", Locale.GERMANY, Double.valueOf(1234.5)));
    }

    public void testNumberIntegerGermanLocale() {
        assertEquals("MessageFormat {0,number,integer} de", "1.234",
                fmtIn("{0,number,integer}", Locale.GERMANY, Integer.valueOf(1234)));
    }

    // ---- date and time ----

    public void testDateShortMatchesShortStyle() {
        Date d = at(2015, Calendar.JUNE, 15);
        String expected = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, Locale.US).format(d);
        assertEquals("MessageFormat {0,date,short} is DateFormat.SHORT", expected, fmt("{0,date,short}", d));
    }

    public void testTimeShortMatchesShortStyle() {
        Date d = at(2015, Calendar.JUNE, 15, 14, 30);
        String expected = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, Locale.US).format(d);
        assertEquals("MessageFormat {0,time,short} is DateFormat.SHORT", expected, fmt("{0,time,short}", d));
    }

    public void testDefaultArgumentFormatsDate() {
        Date d = at(2015, Calendar.JUNE, 15, 14, 30);
        String expected = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                java.text.DateFormat.SHORT, Locale.US).format(d);
        assertEquals("MessageFormat {0} with Date", expected, fmt("{0}", d));
    }

    public void testDatePattern() {
        assertEquals("MessageFormat {0,date,yyyy-MM-dd}", "2015-06-15",
                fmt("{0,date,yyyy-MM-dd}", at(2015, Calendar.JUNE, 15)));
    }

    public void testDatePatternFromLong() {
        // 2015-06-15T00:00:00Z: the year is 2015 in every time zone
        assertEquals("MessageFormat {0,date,yyyy} from long", "2015",
                fmt("{0,date,yyyy}", Long.valueOf(1434326400000L)));
    }

    public void testTimePattern() {
        assertEquals("MessageFormat {0,time,HH:mm}", "14:30",
                fmt("{0,time,HH:mm}", at(2015, Calendar.JUNE, 15, 14, 30)));
    }

    public void testDateMediumStyleIsLongerThanShort() {
        Date d = at(2015, Calendar.JUNE, 15);
        String medium = fmt("{0,date,medium}", d);
        String shortForm = fmt("{0,date,short}", d);
        assertTrue("MessageFormat {0,date,medium} differs from short", medium.length() > shortForm.length());
    }

    // ---- plural / selectordinal / select ----

    public void testPluralOne() {
        assertEquals("MessageFormat plural one", "1 item",
                fmt("{0,plural,one{# item} other{# items}}", Integer.valueOf(1)));
    }

    public void testPluralOther() {
        assertEquals("MessageFormat plural other", "3 items",
                fmt("{0,plural,one{# item} other{# items}}", Integer.valueOf(3)));
    }

    public void testPluralZeroUsesOtherInEnglish() {
        assertEquals("MessageFormat plural 0", "0 items",
                fmt("{0,plural,one{# item} other{# items}}", Integer.valueOf(0)));
    }

    public void testPluralExplicitEquals() {
        assertEquals("MessageFormat plural =0", "no items",
                fmt("{0,plural,=0{no items} other{# items}}", Integer.valueOf(0)));
    }

    public void testPluralExplicitEqualsWinsOverCategory() {
        assertEquals("MessageFormat plural =1", "exactly one",
                fmt("{0,plural,=1{exactly one} one{# item} other{# items}}", Integer.valueOf(1)));
    }

    public void testPluralOffset() {
        String p = "{0,plural,offset:1 =0{nobody} =1{one person} one{# other person} other{# people}}";
        assertEquals("MessageFormat plural offset 0", "nobody", fmt(p, Integer.valueOf(0)));
        assertEquals("MessageFormat plural offset 1", "one person", fmt(p, Integer.valueOf(1)));
        assertEquals("MessageFormat plural offset 2", "1 other person", fmt(p, Integer.valueOf(2)));
        assertEquals("MessageFormat plural offset 5", "4 people", fmt(p, Integer.valueOf(5)));
    }

    public void testPluralGerman() {
        assertEquals("MessageFormat plural de", "2 Dateien",
                fmtIn("{0,plural,one{# Datei} other{# Dateien}}", Locale.GERMANY, Integer.valueOf(2)));
    }

    public void testPluralFractionUsesOtherInEnglish() {
        assertEquals("MessageFormat plural 1.5", "1.5 items",
                fmt("{0,plural,one{# item} other{# items}}", Double.valueOf(1.5)));
    }

    public void testPluralRussianCategories() {
        String p = "{0,plural,one{one} few{few} many{many} other{other}}";
        Locale ru = new Locale("ru");
        assertEquals("MessageFormat plural ru 1", "one", fmtIn(p, ru, Integer.valueOf(1)));
        assertEquals("MessageFormat plural ru 2", "few", fmtIn(p, ru, Integer.valueOf(2)));
        assertEquals("MessageFormat plural ru 5", "many", fmtIn(p, ru, Integer.valueOf(5)));
        assertEquals("MessageFormat plural ru 11", "many", fmtIn(p, ru, Integer.valueOf(11)));
    }

    public void testNestedSubMessage() {
        String p = "{0,plural,one{{1,number,integer} item} other{{1,number,integer} items}}";
        assertEquals("MessageFormat nested arg one", "5 item", fmt(p, Integer.valueOf(1), Integer.valueOf(5)));
        assertEquals("MessageFormat nested arg other", "5 items", fmt(p, Integer.valueOf(2), Integer.valueOf(5)));
    }

    public void testSelectMale() {
        assertEquals("MessageFormat select male", "He",
                fmt("{0,select,male{He} female{She} other{They}}", "male"));
    }

    public void testSelectFemale() {
        assertEquals("MessageFormat select female", "She",
                fmt("{0,select,male{He} female{She} other{They}}", "female"));
    }

    public void testSelectFallsBackToOther() {
        assertEquals("MessageFormat select other", "They",
                fmt("{0,select,male{He} female{She} other{They}}", "unknown"));
    }

    public void testSelectWithoutOtherRendersNothing() {
        assertEquals("MessageFormat select missing other", "", fmt("{0,select,a{A}}", "b"));
    }

    public void testSelectordinalEnglish() {
        String p = "{0,selectordinal,one{#st} two{#nd} few{#rd} other{#th}}";
        assertEquals("MessageFormat selectordinal 1", "1st", fmt(p, Integer.valueOf(1)));
        assertEquals("MessageFormat selectordinal 2", "2nd", fmt(p, Integer.valueOf(2)));
        assertEquals("MessageFormat selectordinal 3", "3rd", fmt(p, Integer.valueOf(3)));
        assertEquals("MessageFormat selectordinal 4", "4th", fmt(p, Integer.valueOf(4)));
        assertEquals("MessageFormat selectordinal 11", "11th", fmt(p, Integer.valueOf(11)));
        assertEquals("MessageFormat selectordinal 21", "21st", fmt(p, Integer.valueOf(21)));
    }

    public void testChoice() {
        String p = "{0,choice,0#no items|1#one item|1<many items}";
        assertEquals("MessageFormat choice 0", "no items", fmt(p, Integer.valueOf(0)));
        assertEquals("MessageFormat choice 1", "one item", fmt(p, Integer.valueOf(1)));
        assertEquals("MessageFormat choice 5", "many items", fmt(p, Integer.valueOf(5)));
    }

    // ---- quoting ----

    public void testDoubledApostropheIsLiteral() {
        assertEquals("MessageFormat ''", "It's Bob", fmt("It''s {0}", "Bob"));
    }

    public void testQuotedBraceIsLiteral() {
        assertEquals("MessageFormat quoted braces", "{0}", fmt("'{0}'"));
    }

    public void testQuotedOpenBraceOnly() {
        assertEquals("MessageFormat quoted open brace", "a{b", fmt("a'{'b"));
    }

    public void testQuotedHashInsidePlural() {
        assertEquals("MessageFormat quoted # in plural", "#",
                fmt("{0,plural,other{'#'}}", Integer.valueOf(2)));
    }

    public void testHashOutsidePluralIsLiteral() {
        assertEquals("MessageFormat # outside plural", "a # b", fmt("a # b"));
    }

    public void testAutoQuoteApostrophe() {
        assertEquals("MessageFormat.autoQuoteApostrophe", "It''s {0}", MessageFormat.autoQuoteApostrophe("It's {0}"));
    }

    public void testAutoQuoteApostropheLeavesPlainText() {
        assertEquals("MessageFormat.autoQuoteApostrophe plain", "abc", MessageFormat.autoQuoteApostrophe("abc"));
    }

    // ---- errors ----

    public void testUnmatchedClosingBraceThrows() {
        try {
            new MessageFormat("a } b", Locale.US);
            fail("MessageFormat('a } b') must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }

    public void testUnmatchedOpeningBraceThrows() {
        try {
            new MessageFormat("{0", Locale.US);
            fail("MessageFormat('{0') must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }

    public void testEmptyArgumentThrows() {
        try {
            new MessageFormat("{}", Locale.US);
            fail("MessageFormat('{}') must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }

    public void testArrayFormatWithNamedPatternThrows() {
        try {
            new MessageFormat("{name}", Locale.US).format(new Object[] { "x" }, new StringBuffer(), null);
            fail("format(Object[]) with named arguments must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }

    // ---- object behaviour ----

    public void testEqualsSamePatternAndLocale() {
        assertTrue("MessageFormat equals", new MessageFormat("{0}", Locale.US).equals(new MessageFormat("{0}", Locale.US)));
    }

    public void testEqualsDifferentPattern() {
        assertFalse("MessageFormat not equals different pattern",
                new MessageFormat("{0}", Locale.US).equals(new MessageFormat("{1}", Locale.US)));
    }

    public void testEqualsNonMessageFormat() {
        assertFalse("MessageFormat not equals String", new MessageFormat("{0}", Locale.US).equals("{0}"));
    }

    public void testHashCodeEqualForEqualObjects() {
        assertEquals("MessageFormat hashCode", new MessageFormat("{0}", Locale.US).hashCode(),
                new MessageFormat("{0}", Locale.US).hashCode());
    }

    public void testGetLocale() {
        assertEquals("MessageFormat.getLocale", Locale.US, new MessageFormat("{0}", Locale.US).getLocale());
    }

    public void testGetULocale() {
        assertEquals("MessageFormat.getULocale language", "en",
                new MessageFormat("{0}", Locale.US).getULocale().getLanguage());
    }

    public void testSetLocaleChangesNumberFormat() {
        MessageFormat mf = new MessageFormat("{0,number}", Locale.US);
        mf.setLocale(Locale.GERMANY);
        assertEquals("MessageFormat.setLocale", "1.234,5",
                mf.format(new Object[] { Double.valueOf(1234.5) }, new StringBuffer(), null).toString());
    }

    public void testSetLocaleWithULocale() {
        MessageFormat mf = new MessageFormat("{0,number}", Locale.US);
        mf.setLocale(new ULocale("de_DE"));
        assertEquals("MessageFormat.setLocale(ULocale)", "1.234,5",
                mf.format(new Object[] { Double.valueOf(1234.5) }, new StringBuffer(), null).toString());
    }

    public void testUnknownTypeFallsBackToPlainValue() {
        assertEquals("MessageFormat {0,spellout}", "5", fmt("{0,spellout}", Integer.valueOf(5)));
    }

    public void testStaticFormatVarargs() {
        assertEquals("MessageFormat.format(pattern, args)", "Hi Bob", MessageFormat.format("Hi {0}", "Bob"));
    }

    public void testStaticFormatMap() {
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("name", "Ann");
        assertEquals("MessageFormat.format(pattern, map)", "Hi Ann", MessageFormat.format("Hi {name}", m));
    }
}
