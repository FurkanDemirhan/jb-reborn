/*
 * Self-tests for the android.icu compat subset (overlay/jbr-compat-src).
 * Runs on the ROM under app_process as the shell user: no Context, no UI, no network.
 * Expected values are Android 10 (API 29) documented behaviour.
 */
package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.icu.lang.UCharacter;
import android.icu.text.BreakIterator;
import android.icu.text.Collator;
import android.icu.text.DateFormat;
import android.icu.text.DecimalFormat;
import android.icu.text.DecimalFormatSymbols;
import android.icu.text.ListFormatter;
import android.icu.text.MeasureFormat;
import android.icu.text.MessageFormat;
import android.icu.text.NumberFormat;
import android.icu.text.PluralRules;
import android.icu.util.Calendar;
import android.icu.util.Currency;
import android.icu.util.GregorianCalendar;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.icu.util.TimeZone;
import android.icu.util.ULocale;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IcuTests {

    /** Body used by {@link #expect}; an anonymous class, never a lambda (no java.lang.invoke on the ROM). */
    private interface Block {
        void run() throws Throwable;
    }

    private static void expect(String msg, Class<? extends Throwable> type, Block body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            fail(msg + ": unexpected " + t.getClass().getName());
        }
        fail(msg + ": nothing thrown");
    }

    private static String mf(MessageFormat f, Object[] args) {
        return f.format(args, new StringBuffer(), null).toString();
    }

    private static List<Integer> allBoundaries(BreakIterator bi, String text) {
        bi.setText(text);
        List<Integer> out = new ArrayList<Integer>();
        for (int p = bi.first(); p != BreakIterator.DONE; p = bi.next()) {
            out.add(Integer.valueOf(p));
        }
        return out;
    }

    private static void assertBoundaries(String msg, BreakIterator bi, String text) {
        List<Integer> b = allBoundaries(bi, text);
        assertTrue(msg + " has boundaries", b.size() >= 2);
        assertEquals(msg + " starts at 0", 0, b.get(0).intValue());
        assertEquals(msg + " ends at length", text.length(), b.get(b.size() - 1).intValue());
        for (int i = 1; i < b.size(); i++) {
            assertTrue(msg + " increasing at " + i, b.get(i).intValue() > b.get(i - 1).intValue());
        }
    }

    // ------------------------------------------------------------------ MessageFormat

    public void testMessageSimpleIndexArgument() {
        MessageFormat f = new MessageFormat("Hello {0}!", Locale.US);
        assertEquals("MessageFormat {0}", "Hello World!", mf(f, new Object[] {"World"}));
    }

    public void testMessageStaticFormat() {
        assertEquals("MessageFormat.format static", "Hi there", MessageFormat.format("Hi {0}", "there"));
    }

    public void testMessageRepeatedArgument() {
        MessageFormat f = new MessageFormat("{0}-{0}", Locale.US);
        assertEquals("MessageFormat repeated {0}", "ab-ab", mf(f, new Object[] {"ab"}));
    }

    public void testMessageNumberStyle() {
        MessageFormat f = new MessageFormat("{0,number}", Locale.US);
        assertEquals("MessageFormat number", "1,234.5", mf(f, new Object[] {Double.valueOf(1234.5)}));
    }

    public void testMessageNumberIntegerStyle() {
        MessageFormat f = new MessageFormat("{0,number,integer}", Locale.US);
        assertEquals("MessageFormat number integer", "42", mf(f, new Object[] {Integer.valueOf(42)}));
    }

    public void testMessageNumberPercentStyle() {
        MessageFormat f = new MessageFormat("{0,number,percent}", Locale.US);
        assertEquals("MessageFormat number percent", "25%", mf(f, new Object[] {Double.valueOf(0.25)}));
    }

    public void testMessageNumberCurrencyStyle() {
        MessageFormat f = new MessageFormat("{0,number,currency}", Locale.US);
        assertEquals("MessageFormat number currency", "$1.50", mf(f, new Object[] {Double.valueOf(1.5)}));
    }

    public void testMessageNumberPatternStyle() {
        MessageFormat f = new MessageFormat("{0,number,#,##0.00}", Locale.US);
        assertEquals("MessageFormat number pattern", "1,234.50", mf(f, new Object[] {Double.valueOf(1234.5)}));
    }

    public void testMessageDefaultNumberArgument() {
        MessageFormat f = new MessageFormat("{0}", Locale.US);
        assertEquals("MessageFormat default number", "1,234", mf(f, new Object[] {Integer.valueOf(1234)}));
    }

    public void testMessageDefaultStringArgument() {
        MessageFormat f = new MessageFormat("{0}", Locale.US);
        assertEquals("MessageFormat default string", "abc", mf(f, new Object[] {"abc"}));
    }

    public void testMessagePluralOne() {
        MessageFormat f = new MessageFormat("{0, plural, one{# item} other{# items}}", Locale.US);
        assertEquals("MessageFormat plural one", "1 item", mf(f, new Object[] {Integer.valueOf(1)}));
    }

    public void testMessagePluralOther() {
        MessageFormat f = new MessageFormat("{0, plural, one{# item} other{# items}}", Locale.US);
        assertEquals("MessageFormat plural other", "5 items", mf(f, new Object[] {Integer.valueOf(5)}));
    }

    public void testMessagePluralZero() {
        MessageFormat f = new MessageFormat("{0, plural, one{# item} other{# items}}", Locale.US);
        assertEquals("MessageFormat plural zero", "0 items", mf(f, new Object[] {Integer.valueOf(0)}));
    }

    public void testMessagePluralGrouping() {
        MessageFormat f = new MessageFormat("{0, plural, other{# items}}", Locale.US);
        assertEquals("MessageFormat plural # groups", "1,234 items", mf(f, new Object[] {Integer.valueOf(1234)}));
    }

    public void testMessagePluralExplicitValue() {
        MessageFormat f = new MessageFormat("{0, plural, =0{none} one{one} other{# many}}", Locale.US);
        assertEquals("MessageFormat plural =0", "none", mf(f, new Object[] {Integer.valueOf(0)}));
        assertEquals("MessageFormat plural one", "one", mf(f, new Object[] {Integer.valueOf(1)}));
        assertEquals("MessageFormat plural other", "3 many", mf(f, new Object[] {Integer.valueOf(3)}));
    }

    public void testMessagePluralOffset() {
        MessageFormat f = new MessageFormat("{0, plural, offset:1 =0{nobody} one{# guest} other{# guests}}", Locale.US);
        assertEquals("MessageFormat offset =0", "nobody", mf(f, new Object[] {Integer.valueOf(0)}));
        assertEquals("MessageFormat offset one", "1 guest", mf(f, new Object[] {Integer.valueOf(2)}));
        assertEquals("MessageFormat offset other", "4 guests", mf(f, new Object[] {Integer.valueOf(5)}));
    }

    public void testMessageSelect() {
        MessageFormat f = new MessageFormat("{0, select, female{She} male{He} other{They}} did it.", Locale.US);
        assertEquals("MessageFormat select female", "She did it.", mf(f, new Object[] {"female"}));
        assertEquals("MessageFormat select male", "He did it.", mf(f, new Object[] {"male"}));
    }

    public void testMessageSelectOther() {
        MessageFormat f = new MessageFormat("{0, select, female{She} other{They}} did it.", Locale.US);
        assertEquals("MessageFormat select falls back to other", "They did it.", mf(f, new Object[] {"unknown"}));
    }

    public void testMessageSelectOrdinal() {
        MessageFormat f = new MessageFormat("{0, selectordinal, one{#st} two{#nd} few{#rd} other{#th}} place", Locale.US);
        assertEquals("selectordinal 1", "1st place", mf(f, new Object[] {Integer.valueOf(1)}));
        assertEquals("selectordinal 2", "2nd place", mf(f, new Object[] {Integer.valueOf(2)}));
        assertEquals("selectordinal 3", "3rd place", mf(f, new Object[] {Integer.valueOf(3)}));
        assertEquals("selectordinal 4", "4th place", mf(f, new Object[] {Integer.valueOf(4)}));
        assertEquals("selectordinal 11", "11th place", mf(f, new Object[] {Integer.valueOf(11)}));
        assertEquals("selectordinal 21", "21st place", mf(f, new Object[] {Integer.valueOf(21)}));
    }

    public void testMessageChoice() {
        MessageFormat f = new MessageFormat("{0, choice, 0#no files|1#one file|2#two files}", Locale.US);
        assertEquals("choice 0", "no files", mf(f, new Object[] {Integer.valueOf(0)}));
        assertEquals("choice 1", "one file", mf(f, new Object[] {Integer.valueOf(1)}));
        assertEquals("choice 2", "two files", mf(f, new Object[] {Integer.valueOf(2)}));
    }

    public void testMessageChoiceFractional() {
        MessageFormat f = new MessageFormat("{0, choice, 0#none|1#one|2#two}", Locale.US);
        assertEquals("choice 1.5 uses the 1 bucket", "one", mf(f, new Object[] {Double.valueOf(1.5)}));
    }

    public void testMessageNestedArgument() {
        MessageFormat f = new MessageFormat("{0, plural, one{{1} file} other{{1} files}}", Locale.US);
        assertEquals("nested plural one", "a file", mf(f, new Object[] {Integer.valueOf(1), "a"}));
        assertEquals("nested plural other", "b files", mf(f, new Object[] {Integer.valueOf(3), "b"}));
    }

    public void testMessageApostropheQuoting() {
        MessageFormat f = new MessageFormat("It''s {0}", Locale.US);
        assertEquals("doubled apostrophe is literal", "It's x", mf(f, new Object[] {"x"}));
    }

    public void testMessageQuotedBrace() {
        MessageFormat f = new MessageFormat("'{0}'", Locale.US);
        assertEquals("quoted braces stay literal", "{0}", mf(f, new Object[] {"x"}));
    }

    public void testMessagePoundOutsidePlural() {
        MessageFormat f = new MessageFormat("a#b", Locale.US);
        assertEquals("# outside plural is text", "a#b", mf(f, new Object[] {}));
    }

    public void testMessageNamedArguments() {
        MessageFormat f = new MessageFormat("{name} is {n,number,integer}", Locale.US);
        java.util.Map<String, Object> args = new java.util.HashMap<String, Object>();
        args.put("name", "x");
        args.put("n", Integer.valueOf(7));
        assertEquals("named arguments", "x is 7", f.format(args, new StringBuffer(), null).toString());
        assertTrue("usesNamedArguments", f.usesNamedArguments());
    }

    public void testMessageUsesNamedArgumentsFalse() {
        assertFalse("indexed pattern is not named", new MessageFormat("{0}", Locale.US).usesNamedArguments());
    }

    public void testMessageFormatSingleObject() {
        MessageFormat f = new MessageFormat("{0}", Locale.US);
        assertEquals("format(Object) wraps a single value", "abc", f.format("abc", new StringBuffer(), null).toString());
    }

    public void testMessageNamedArgumentsRejectArray() {
        final MessageFormat f = new MessageFormat("{name}", Locale.US);
        expect("format(Object[]) rejects named patterns", IllegalArgumentException.class, new Block() {
            public void run() {
                f.format(new Object[] {"x"}, new StringBuffer(), null);
            }
        });
    }

    public void testMessageDateStyleDelegates() {
        MessageFormat f = new MessageFormat("{0,date,short}", Locale.US);
        Date d = new Date(1041475200000L);
        String expected = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, Locale.US).format(d);
        assertEquals("date short", expected, mf(f, new Object[] {d}));
    }

    public void testMessageTimeStyleDelegates() {
        MessageFormat f = new MessageFormat("{0,time,short}", Locale.US);
        Date d = new Date(1041475200000L);
        String expected = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, Locale.US).format(d);
        assertEquals("time short", expected, mf(f, new Object[] {d}));
    }

    public void testMessageDefaultDateArgument() {
        MessageFormat f = new MessageFormat("{0}", Locale.US);
        Date d = new Date(1041475200000L);
        String expected = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                java.text.DateFormat.SHORT, Locale.US).format(d);
        assertEquals("default date argument", expected, mf(f, new Object[] {d}));
    }

    public void testMessageToPattern() {
        MessageFormat f = new MessageFormat("{0,number,integer}", Locale.US);
        assertEquals("toPattern", "{0,number,integer}", f.toPattern());
    }

    public void testMessageApplyPattern() {
        MessageFormat f = new MessageFormat("{0}", Locale.US);
        f.applyPattern("{0}!");
        assertEquals("applyPattern toPattern", "{0}!", f.toPattern());
        assertEquals("applyPattern formats", "x!", mf(f, new Object[] {"x"}));
    }

    public void testMessageLocaleAccessors() {
        MessageFormat f = new MessageFormat("{0}", Locale.US);
        f.setLocale(Locale.GERMANY);
        assertEquals("setLocale/getLocale", Locale.GERMANY, f.getLocale());
        assertEquals("getULocale language", "de", f.getULocale().getLanguage());
    }

    public void testMessageULocaleConstructor() {
        MessageFormat f = new MessageFormat("{0}", ULocale.US);
        assertEquals("ULocale constructor", "en", f.getULocale().getLanguage());
    }

    public void testMessageEqualsAndHashCode() {
        MessageFormat a = new MessageFormat("{0}", Locale.US);
        MessageFormat b = new MessageFormat("{0}", Locale.US);
        assertEquals("MessageFormat equals", a, b);
        assertEquals("MessageFormat hashCode", a.hashCode(), b.hashCode());
        assertFalse("MessageFormat differs by pattern", a.equals(new MessageFormat("{1}", Locale.US)));
    }

    public void testMessageUnmatchedCloseBrace() {
        expect("unmatched '}' is rejected", IllegalArgumentException.class, new Block() {
            public void run() {
                new MessageFormat("a}b", Locale.US);
            }
        });
    }

    public void testMessageUnmatchedOpenBrace() {
        expect("unmatched '{' is rejected", IllegalArgumentException.class, new Block() {
            public void run() {
                new MessageFormat("a{0", Locale.US);
            }
        });
    }

    public void testMessageEmptyArgument() {
        expect("empty argument is rejected", IllegalArgumentException.class, new Block() {
            public void run() {
                new MessageFormat("{}", Locale.US);
            }
        });
    }

    public void testMessageAutoQuoteApostrophe() {
        assertEquals("autoQuoteApostrophe", "It''s {0}", MessageFormat.autoQuoteApostrophe("It's {0}"));
    }

    public void testMessageAutoQuoteApostropheKeepsQuoted() {
        assertEquals("autoQuoteApostrophe quoted", "'{0}'", MessageFormat.autoQuoteApostrophe("'{0}'"));
    }

    // ------------------------------------------------------------------ PluralRules

    public void testPluralEnglishCardinal() {
        PluralRules r = PluralRules.forLocale(Locale.US);
        assertEquals("en 0", "other", r.select(0));
        assertEquals("en 1", "one", r.select(1));
        assertEquals("en 2", "other", r.select(2));
        assertEquals("en 1.5", "other", r.select(1.5));
    }

    public void testPluralEnglishNegativeUsesAbsoluteValue() {
        PluralRules r = PluralRules.forLocale(Locale.US);
        assertEquals("en -1", "one", r.select(-1));
    }

    public void testPluralEnglishOrdinal() {
        PluralRules r = PluralRules.forLocale(Locale.US, PluralRules.PluralType.ORDINAL);
        assertEquals("ordinal 1", "one", r.select(1));
        assertEquals("ordinal 2", "two", r.select(2));
        assertEquals("ordinal 3", "few", r.select(3));
        assertEquals("ordinal 4", "other", r.select(4));
        assertEquals("ordinal 11", "other", r.select(11));
        assertEquals("ordinal 21", "one", r.select(21));
    }

    public void testPluralRussian() {
        PluralRules r = PluralRules.forLocale(new Locale("ru"));
        assertEquals("ru 1", "one", r.select(1));
        assertEquals("ru 21", "one", r.select(21));
        assertEquals("ru 2", "few", r.select(2));
        assertEquals("ru 22", "few", r.select(22));
        assertEquals("ru 5", "many", r.select(5));
        assertEquals("ru 11", "many", r.select(11));
        assertEquals("ru 1.5", "other", r.select(1.5));
    }

    public void testPluralPolish() {
        PluralRules r = PluralRules.forLocale(new Locale("pl"));
        assertEquals("pl 1", "one", r.select(1));
        assertEquals("pl 2", "few", r.select(2));
        assertEquals("pl 5", "many", r.select(5));
        assertEquals("pl 12", "many", r.select(12));
        assertEquals("pl 22", "few", r.select(22));
    }

    public void testPluralArabic() {
        PluralRules r = PluralRules.forLocale(new Locale("ar"));
        assertEquals("ar 0", "zero", r.select(0));
        assertEquals("ar 1", "one", r.select(1));
        assertEquals("ar 2", "two", r.select(2));
        assertEquals("ar 3", "few", r.select(3));
        assertEquals("ar 11", "many", r.select(11));
        assertEquals("ar 100", "other", r.select(100));
    }

    public void testPluralFrench() {
        PluralRules r = PluralRules.forLocale(Locale.FRANCE);
        assertEquals("fr 0", "one", r.select(0));
        assertEquals("fr 1", "one", r.select(1));
        assertEquals("fr 2", "other", r.select(2));
    }

    public void testPluralJapanese() {
        PluralRules r = PluralRules.forLocale(Locale.JAPAN);
        assertEquals("ja 1", "other", r.select(1));
        assertEquals("ja 0", "other", r.select(0));
    }

    public void testPluralHebrew() {
        PluralRules r = PluralRules.forLocale(new Locale("he"));
        assertEquals("he 1", "one", r.select(1));
        assertEquals("he 2", "two", r.select(2));
        assertEquals("he 3", "other", r.select(3));
    }

    public void testPluralCzech() {
        PluralRules r = PluralRules.forLocale(new Locale("cs"));
        assertEquals("cs 1", "one", r.select(1));
        assertEquals("cs 2", "few", r.select(2));
        assertEquals("cs 5", "other", r.select(5));
        assertEquals("cs 1.5", "many", r.select(1.5));
    }

    public void testPluralTurkish() {
        PluralRules r = PluralRules.forLocale(new Locale("tr"));
        assertEquals("tr 1", "one", r.select(1));
        assertEquals("tr 2", "other", r.select(2));
        assertEquals("tr 0", "other", r.select(0));
    }

    public void testPluralKeywordsEnglish() {
        java.util.Set<String> k = PluralRules.forLocale(Locale.US).getKeywords();
        assertEquals("en keyword count", 2, k.size());
        assertTrue("en has one", k.contains("one"));
        assertTrue("en has other", k.contains("other"));
    }

    public void testPluralKeywordsJapanese() {
        java.util.Set<String> k = PluralRules.forLocale(Locale.JAPAN).getKeywords();
        assertEquals("ja keyword count", 1, k.size());
        assertTrue("ja has other", k.contains("other"));
    }

    public void testPluralKeywordsArabic() {
        assertEquals("ar keyword count", 6, PluralRules.forLocale(new Locale("ar")).getKeywords().size());
    }

    public void testPluralKeywordsRussian() {
        assertEquals("ru keyword count", 4, PluralRules.forLocale(new Locale("ru")).getKeywords().size());
    }

    public void testPluralKeywordConstants() {
        assertEquals("KEYWORD_ZERO", "zero", PluralRules.KEYWORD_ZERO);
        assertEquals("KEYWORD_ONE", "one", PluralRules.KEYWORD_ONE);
        assertEquals("KEYWORD_TWO", "two", PluralRules.KEYWORD_TWO);
        assertEquals("KEYWORD_FEW", "few", PluralRules.KEYWORD_FEW);
        assertEquals("KEYWORD_MANY", "many", PluralRules.KEYWORD_MANY);
        assertEquals("KEYWORD_OTHER", "other", PluralRules.KEYWORD_OTHER);
    }

    public void testPluralUniqueKeywordValue() {
        PluralRules r = PluralRules.forLocale(Locale.US);
        assertEquals("other has no unique value", PluralRules.NO_UNIQUE_VALUE, r.getUniqueKeywordValue("other"), 0.0);
    }

    public void testPluralSelectWithFractionArgs() {
        PluralRules r = PluralRules.forLocale(Locale.US);
        assertEquals("select with fraction args", r.select(2), r.select(2, 0, 0L));
    }

    public void testPluralCreateRulesNonNull() {
        assertNotNull("createRules", PluralRules.createRules("one: n is 1"));
    }

    public void testPluralTypeValues() {
        assertEquals("PluralType CARDINAL", PluralRules.PluralType.CARDINAL, PluralRules.PluralType.valueOf("CARDINAL"));
        assertEquals("PluralType ORDINAL", PluralRules.PluralType.ORDINAL, PluralRules.PluralType.valueOf("ORDINAL"));
    }

    public void testPluralULocaleOverload() {
        assertEquals("forLocale(ULocale)", "one", PluralRules.forLocale(ULocale.US).select(1));
    }

    // ------------------------------------------------------------------ Calendar / GregorianCalendar

    public void testCalendarFields() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertEquals("year", 2000, c.get(Calendar.YEAR));
        assertEquals("month", 0, c.get(Calendar.MONTH));
        assertEquals("day of month", 1, c.get(Calendar.DAY_OF_MONTH));
        assertEquals("day of week of 2000-01-01", Calendar.SATURDAY, c.get(Calendar.DAY_OF_WEEK));
        assertEquals("era", GregorianCalendar.AD, c.get(Calendar.ERA));
    }

    public void testCalendarActualMaximumJanuary() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertEquals("January has 31 days", 31, c.getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testCalendarActualMaximumLeapFebruary() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.FEBRUARY, 1);
        assertEquals("February 2000 has 29 days", 29, c.getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testCalendarActualMaximumNonLeapFebruary() {
        GregorianCalendar c = new GregorianCalendar(1900, Calendar.FEBRUARY, 1);
        assertEquals("February 1900 has 28 days", 28, c.getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testCalendarMinimumAndMaximum() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertEquals("DAY_OF_MONTH minimum", 1, c.getMinimum(Calendar.DAY_OF_MONTH));
        assertEquals("DAY_OF_MONTH maximum", 31, c.getMaximum(Calendar.DAY_OF_MONTH));
        assertEquals("MONTH minimum", 0, c.getMinimum(Calendar.MONTH));
        assertEquals("MONTH maximum", 11, c.getMaximum(Calendar.MONTH));
    }

    public void testCalendarAddMonthClamps() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 31);
        c.add(Calendar.MONTH, 1);
        assertEquals("add month wraps to February", 1, c.get(Calendar.MONTH));
        assertEquals("add month clamps to 29", 29, c.get(Calendar.DAY_OF_MONTH));
    }

    public void testCalendarAddDayAcrossYear() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.DECEMBER, 31);
        c.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals("add day rolls year", 2001, c.get(Calendar.YEAR));
        assertEquals("add day rolls month", 0, c.get(Calendar.MONTH));
        assertEquals("add day rolls day", 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public void testCalendarRollStaysInMonth() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 15);
        c.roll(Calendar.DAY_OF_MONTH, 1);
        assertEquals("roll day", 16, c.get(Calendar.DAY_OF_MONTH));
        assertEquals("roll keeps month", 0, c.get(Calendar.MONTH));
    }

    public void testCalendarSetField() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.set(Calendar.YEAR, 1999);
        assertEquals("set YEAR", 1999, c.get(Calendar.YEAR));
    }

    public void testCalendarClear() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.clear();
        assertFalse("clear unsets YEAR", c.isSet(Calendar.YEAR));
    }

    public void testCalendarClearField() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.clear(Calendar.YEAR);
        assertFalse("clear(YEAR) unsets YEAR", c.isSet(Calendar.YEAR));
        assertTrue("clear(YEAR) keeps MONTH", c.isSet(Calendar.MONTH));
    }

    public void testCalendarTimeRoundTrip() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        Date d = new Date(1234567890000L);
        c.setTime(d);
        assertEquals("setTime/getTimeInMillis", d.getTime(), c.getTimeInMillis());
        assertEquals("getTime", d, c.getTime());
    }

    public void testCalendarSetTimeInMillis() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.setTimeInMillis(0L);
        assertEquals("setTimeInMillis", 0L, c.getTimeInMillis());
        assertEquals("epoch year", 1970, c.get(Calendar.YEAR));
    }

    public void testCalendarTimeZone() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.setTimeZone(TimeZone.getTimeZone("GMT"));
        assertEquals("time zone id", "GMT", c.getTimeZone().getID());
    }

    public void testCalendarFirstDayOfWeek() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.setFirstDayOfWeek(Calendar.MONDAY);
        assertEquals("first day of week", Calendar.MONDAY, c.getFirstDayOfWeek());
    }

    public void testCalendarMinimalDaysInFirstWeek() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        c.setMinimalDaysInFirstWeek(4);
        assertEquals("minimal days in first week", 4, c.getMinimalDaysInFirstWeek());
    }

    public void testCalendarLenient() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertTrue("default lenient", c.isLenient());
        c.setLenient(false);
        assertFalse("setLenient(false)", c.isLenient());
    }

    public void testCalendarCompareToAndBeforeAfter() {
        GregorianCalendar a = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        GregorianCalendar b = new GregorianCalendar(2000, Calendar.JANUARY, 2);
        assertTrue("compareTo earlier is negative", a.compareTo(b) < 0);
        assertTrue("before", a.before(b));
        assertTrue("after", b.after(a));
        assertEquals("compareTo equal", 0, a.compareTo(new GregorianCalendar(2000, Calendar.JANUARY, 1)));
    }

    public void testCalendarCloneIsIndependent() {
        GregorianCalendar a = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        GregorianCalendar b = (GregorianCalendar) a.clone();
        assertEquals("clone equals", a, b);
        assertEquals("clone hashCode", a.hashCode(), b.hashCode());
        b.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals("clone is independent", 1, a.get(Calendar.DAY_OF_MONTH));
    }

    public void testCalendarTypeAndDayOfWeekType() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertEquals("getType", "gregorian", c.getType());
        assertEquals("Saturday is weekend", Calendar.WEEKEND, c.getDayOfWeekType(Calendar.SATURDAY));
        assertEquals("Monday is weekday", Calendar.WEEKDAY, c.getDayOfWeekType(Calendar.MONDAY));
    }

    public void testCalendarFieldDifference() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1, 12, 0, 0);
        Date when = new GregorianCalendar(2000, Calendar.MARCH, 15, 12, 0, 0).getTime();
        assertEquals("fieldDifference months", 2, c.fieldDifference(when, Calendar.MONTH));
        assertEquals("fieldDifference advances calendar", 2, c.get(Calendar.MONTH));
    }

    public void testCalendarGetInstance() {
        Calendar c = Calendar.getInstance();
        assertNotNull("getInstance", c);
        assertEquals("getInstance type", "gregorian", c.getType());
    }

    public void testCalendarGetInstanceWithZoneAndLocale() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"), Locale.US);
        assertNotNull("getInstance(zone, locale)", c);
        assertEquals("getInstance zone", "GMT", c.getTimeZone().getID());
    }

    public void testCalendarDisplayName() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertTrue("display name non-empty", c.getDisplayName(Locale.US).length() > 0);
    }

    public void testCalendarToString() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertTrue("toString contains time", c.toString().indexOf("time=") >= 0);
    }

    public void testGregorianCalendarIsLeapYear() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertTrue("2000 is a leap year", c.isLeapYear(2000));
        assertFalse("1900 is not a leap year", c.isLeapYear(1900));
        assertTrue("2004 is a leap year", c.isLeapYear(2004));
        assertFalse("2100 is not a leap year", c.isLeapYear(2100));
    }

    public void testGregorianCalendarChangeDate() {
        GregorianCalendar c = new GregorianCalendar(2000, Calendar.JANUARY, 1);
        assertNotNull("default gregorian change", c.getGregorianChange());
    }

    // ------------------------------------------------------------------ MeasureUnit / Measure

    public void testMeasureUnitTypeAndSubtype() {
        assertEquals("METER type", "length", MeasureUnit.METER.getType());
        assertEquals("METER subtype", "meter", MeasureUnit.METER.getSubtype());
    }

    public void testMeasureUnitEqualsAndHashCode() {
        assertEquals("METER equals itself", MeasureUnit.METER, MeasureUnit.METER);
        assertFalse("METER differs from KILOGRAM", MeasureUnit.METER.equals(MeasureUnit.KILOGRAM));
        assertFalse("equals(null)", MeasureUnit.METER.equals(null));
        assertEquals("hashCode stable", MeasureUnit.METER.hashCode(), MeasureUnit.forIdentifier("meter").hashCode());
    }

    public void testMeasureUnitForIdentifier() {
        assertEquals("forIdentifier meter", MeasureUnit.METER, MeasureUnit.forIdentifier("meter"));
        assertNull("forIdentifier unknown", MeasureUnit.forIdentifier("no-such-unit"));
    }

    public void testMeasureUnitToString() {
        assertEquals("toString length", "length-meter", MeasureUnit.METER.toString());
        assertEquals("toString mass", "mass-kilogram", MeasureUnit.KILOGRAM.toString());
    }

    public void testMeasureUnitAvailableTypes() {
        java.util.Set<String> types = MeasureUnit.getAvailableTypes();
        assertTrue("has length", types.contains("length"));
        assertTrue("has mass", types.contains("mass"));
        assertTrue("has duration", types.contains("duration"));
    }

    public void testMeasureUnitAvailableByType() {
        java.util.Set<MeasureUnit> length = MeasureUnit.getAvailable("length");
        assertTrue("length contains METER", length.contains(MeasureUnit.METER));
        assertFalse("length does not contain KILOGRAM", length.contains(MeasureUnit.KILOGRAM));
        for (MeasureUnit u : length) {
            assertEquals("all units are length", "length", u.getType());
        }
    }

    public void testMeasureUnitAvailable() {
        java.util.Set<MeasureUnit> all = MeasureUnit.getAvailable();
        assertTrue("available non-empty", all.size() > 10);
        assertTrue("available contains METER", all.contains(MeasureUnit.METER));
    }

    public void testMeasureAccessors() {
        Measure m = new Measure(Integer.valueOf(5), MeasureUnit.METER);
        assertEquals("number", 5, m.getNumber().intValue());
        assertEquals("unit", MeasureUnit.METER, m.getUnit());
    }

    public void testMeasureEqualsAndHashCode() {
        Measure a = new Measure(Integer.valueOf(5), MeasureUnit.METER);
        Measure b = new Measure(Integer.valueOf(5), MeasureUnit.METER);
        assertEquals("Measure equals", a, b);
        assertEquals("Measure hashCode", a.hashCode(), b.hashCode());
        assertFalse("Measure differs by number", a.equals(new Measure(Integer.valueOf(6), MeasureUnit.METER)));
    }

    public void testMeasureToString() {
        Measure m = new Measure(Integer.valueOf(5), MeasureUnit.METER);
        assertTrue("Measure toString has number", m.toString().indexOf("5") >= 0);
        assertTrue("Measure toString has unit", m.toString().indexOf("meter") >= 0);
    }

    public void testMeasureRejectsNull() {
        expect("null number", NullPointerException.class, new Block() {
            public void run() {
                new Measure(null, MeasureUnit.METER);
            }
        });
        expect("null unit", NullPointerException.class, new Block() {
            public void run() {
                new Measure(Integer.valueOf(1), null);
            }
        });
    }

    // ------------------------------------------------------------------ MeasureFormat





    public void testMeasureFormatWideMeasures() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        assertEquals("wide measures", "1 hour, 2 minutes",
                f.formatMeasures(new Measure(Integer.valueOf(1), MeasureUnit.HOUR),
                        new Measure(Integer.valueOf(2), MeasureUnit.MINUTE)));
    }

    public void testMeasureFormatNarrowMeasures() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.NARROW);
        assertEquals("narrow measures", "1h 2m",
                f.formatMeasures(new Measure(Integer.valueOf(1), MeasureUnit.HOUR),
                        new Measure(Integer.valueOf(2), MeasureUnit.MINUTE)));
    }

    public void testMeasureFormatWidth() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.SHORT);
        assertEquals("getWidth", MeasureFormat.FormatWidth.SHORT, f.getWidth());
        assertEquals("getLocale", "en", f.getLocale().getLanguage());
    }

    public void testMeasureFormatUnitDisplayName() {
        MeasureFormat wide = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        assertTrue("wide display name mentions meter", wide.getUnitDisplayName(MeasureUnit.METER).indexOf("meter") >= 0);
        MeasureFormat sh = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.SHORT);
        assertEquals("short display name", "m", sh.getUnitDisplayName(MeasureUnit.METER));
    }

    public void testMeasureFormatAppendsToStringBuilder() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        StringBuilder sb = new StringBuilder("x:");
        f.formatMeasure(new Measure(Integer.valueOf(2), MeasureUnit.HOUR), sb);
        assertEquals("formatMeasure appends", "x:2 hours", sb.toString());
    }

    public void testMeasureFormatMeasuresAppends() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        StringBuilder sb = new StringBuilder();
        f.formatMeasures(sb, new java.text.FieldPosition(0), new Measure(Integer.valueOf(1), MeasureUnit.HOUR));
        assertEquals("formatMeasures(StringBuilder,...)", "1 hour", sb.toString());
    }

    public void testMeasureFormatFormatObject() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        assertEquals("format(Measure)", "1 hour",
                f.format(new Measure(Integer.valueOf(1), MeasureUnit.HOUR), new StringBuffer(), null).toString());
    }

    public void testMeasureFormatFormatArray() {
        MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        Measure[] ms = new Measure[] {new Measure(Integer.valueOf(1), MeasureUnit.HOUR),
                new Measure(Integer.valueOf(2), MeasureUnit.MINUTE)};
        assertEquals("format(Measure[])", "1 hour, 2 minutes", f.format(ms, new StringBuffer(), null).toString());
    }

    public void testMeasureFormatRejectsOtherObject() {
        final MeasureFormat f = MeasureFormat.getInstance(Locale.US, MeasureFormat.FormatWidth.WIDE);
        expect("format(non-Measure)", IllegalArgumentException.class, new Block() {
            public void run() {
                f.format("nope", new StringBuffer(), null);
            }
        });
    }




    // ------------------------------------------------------------------ ListFormatter

    public void testListEmpty() {
        assertEquals("empty list", "", ListFormatter.getInstance(Locale.US).format());
    }

    public void testListSingle() {
        assertEquals("single item", "a", ListFormatter.getInstance(Locale.US).format("a"));
    }

    public void testListTwo() {
        assertEquals("two items", "a and b", ListFormatter.getInstance(Locale.US).format("a", "b"));
    }

    public void testListThreeUS() {
        assertEquals("three items US", "a, b, and c", ListFormatter.getInstance(Locale.US).format("a", "b", "c"));
    }

    public void testListThreeGB() {
        assertEquals("three items GB", "a, b and c", ListFormatter.getInstance(Locale.UK).format("a", "b", "c"));
    }

    public void testListCollection() {
        assertEquals("collection", "a, b, and c",
                ListFormatter.getInstance(Locale.US).format(Arrays.asList("a", "b", "c")));
    }

    public void testListNonStringItems() {
        assertEquals("non-string items", "1, 2, and 3",
                ListFormatter.getInstance(Locale.US).format(Integer.valueOf(1), Integer.valueOf(2), Integer.valueOf(3)));
    }

    public void testListFrench() {
        assertEquals("French conjunction", "a et b", ListFormatter.getInstance(Locale.FRANCE).format("a", "b"));
    }

    public void testListGerman() {
        assertEquals("German conjunction", "a und b", ListFormatter.getInstance(Locale.GERMANY).format("a", "b"));
    }

    public void testListULocale() {
        assertEquals("ULocale getInstance", "a and b", ListFormatter.getInstance(ULocale.US).format("a", "b"));
    }

    public void testListPatternForNumItems() {
        String p = ListFormatter.getInstance(Locale.US).getPatternForNumItems(2);
        assertNotNull("pattern not null", p);
        assertTrue("pattern non-empty", p.length() > 0);
    }

    // ------------------------------------------------------------------ BreakIterator

    public void testBreakDoneConstant() {
        assertEquals("DONE", -1, BreakIterator.DONE);
    }

    public void testBreakKinds() {
        assertEquals("KIND_CHARACTER", 0, BreakIterator.KIND_CHARACTER);
        assertEquals("KIND_WORD", 1, BreakIterator.KIND_WORD);
        assertEquals("KIND_LINE", 2, BreakIterator.KIND_LINE);
        assertEquals("KIND_SENTENCE", 3, BreakIterator.KIND_SENTENCE);
        assertEquals("KIND_TITLE", 4, BreakIterator.KIND_TITLE);
    }

    public void testBreakCharacterBoundaries() {
        BreakIterator bi = BreakIterator.getCharacterInstance(Locale.US);
        assertEquals("character boundaries of abc", Arrays.asList(Integer.valueOf(0), Integer.valueOf(1),
                Integer.valueOf(2), Integer.valueOf(3)), allBoundaries(bi, "abc"));
    }

    public void testBreakWordFirstLast() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        assertEquals("word first", 0, bi.first());
        assertEquals("word last", 11, bi.last());
        assertEquals("word current after last", 11, bi.current());
    }

    public void testBreakWordBoundariesMonotonic() {
        assertBoundaries("word", BreakIterator.getWordInstance(Locale.US), "Hello world");
    }

    public void testBreakLineBoundariesMonotonic() {
        assertBoundaries("line", BreakIterator.getLineInstance(Locale.US), "a b\nc");
    }

    public void testBreakSentenceBoundariesMonotonic() {
        assertBoundaries("sentence", BreakIterator.getSentenceInstance(Locale.US), "First. Second.");
    }

    public void testBreakCharacterNextAndPrevious() {
        BreakIterator bi = BreakIterator.getCharacterInstance(Locale.US);
        bi.setText("abc");
        assertEquals("first", 0, bi.first());
        assertEquals("next", 1, bi.next());
        assertEquals("next(2)", 3, bi.next(2));
        assertEquals("previous", 2, bi.previous());
    }

    public void testBreakIsBoundary() {
        BreakIterator bi = BreakIterator.getCharacterInstance(Locale.US);
        bi.setText("abc");
        assertTrue("isBoundary(0)", bi.isBoundary(0));
        assertTrue("isBoundary(3)", bi.isBoundary(3));
        assertFalse("isBoundary(5) out of range", bi.isBoundary(5));
    }

    public void testBreakFollowingPreceding() {
        BreakIterator bi = BreakIterator.getCharacterInstance(Locale.US);
        bi.setText("abc");
        assertEquals("following(1)", 2, bi.following(1));
        assertEquals("preceding(2)", 1, bi.preceding(2));
    }

    public void testBreakGetText() {
        BreakIterator bi = BreakIterator.getCharacterInstance(Locale.US);
        bi.setText("abcd");
        assertEquals("text begin", 0, bi.getText().getBeginIndex());
        assertEquals("text end", 4, bi.getText().getEndIndex());
    }

    public void testBreakClone() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        bi.first();
        BreakIterator copy = (BreakIterator) bi.clone();
        assertEquals("clone current", bi.current(), copy.current());
        assertEquals("clone text length", bi.getText().getEndIndex(), copy.getText().getEndIndex());
    }

    public void testBreakTitleInstanceIsWordLike() {
        BreakIterator bi = BreakIterator.getTitleInstance(Locale.US);
        bi.setText("Hello world");
        assertEquals("title first", 0, bi.first());
        assertTrue("title has more boundaries", bi.next() > 0);
    }

    public void testBreakULocaleInstances() {
        assertNotNull("word ULocale", BreakIterator.getWordInstance(ULocale.US));
        assertNotNull("line ULocale", BreakIterator.getLineInstance(ULocale.US));
        assertNotNull("sentence ULocale", BreakIterator.getSentenceInstance(ULocale.US));
        assertNotNull("character ULocale", BreakIterator.getCharacterInstance(ULocale.US));
    }

    public void testBreakDefaultInstances() {
        assertNotNull("default word", BreakIterator.getWordInstance());
        assertNotNull("default line", BreakIterator.getLineInstance());
        assertNotNull("default sentence", BreakIterator.getSentenceInstance());
        assertNotNull("default character", BreakIterator.getCharacterInstance());
    }

    // ------------------------------------------------------------------ Collator

    public void testCollatorCompareOrdering() {
        Collator c = Collator.getInstance(Locale.US);
        assertTrue("a < b", c.compare("a", "b") < 0);
        assertTrue("b > a", c.compare("b", "a") > 0);
        assertEquals("a == a", 0, c.compare("a", "a"));
    }

    public void testCollatorEquals() {
        Collator c = Collator.getInstance(Locale.US);
        assertTrue("equals(a,a)", c.equals("a", "a"));
        assertFalse("equals(a,b)", c.equals("a", "b"));
    }

    public void testCollatorPrimaryStrengthIgnoresCase() {
        Collator c = Collator.getInstance(Locale.US);
        c.setStrength(Collator.PRIMARY);
        assertEquals("PRIMARY getStrength", Collator.PRIMARY, c.getStrength());
        assertEquals("PRIMARY ignores case", 0, c.compare("a", "A"));
    }

    public void testCollatorTertiaryStrengthSeesCase() {
        Collator c = Collator.getInstance(Locale.US);
        c.setStrength(Collator.TERTIARY);
        assertTrue("TERTIARY sees case", c.compare("a", "A") != 0);
    }

    public void testCollatorDefaultStrength() {
        assertEquals("default strength TERTIARY", Collator.TERTIARY, Collator.getInstance(Locale.US).getStrength());
    }

    public void testCollatorRejectsBadStrength() {
        final Collator c = Collator.getInstance(Locale.US);
        expect("bad strength", IllegalArgumentException.class, new Block() {
            public void run() {
                c.setStrength(99);
            }
        });
    }

    public void testCollatorDecomposition() {
        Collator c = Collator.getInstance(Locale.US);
        c.setDecomposition(Collator.CANONICAL_DECOMPOSITION);
        assertEquals("canonical decomposition", Collator.CANONICAL_DECOMPOSITION, c.getDecomposition());
        c.setDecomposition(Collator.NO_DECOMPOSITION);
        assertEquals("no decomposition", Collator.NO_DECOMPOSITION, c.getDecomposition());
    }

    public void testCollatorConstants() {
        assertEquals("PRIMARY", 0, Collator.PRIMARY);
        assertEquals("SECONDARY", 1, Collator.SECONDARY);
        assertEquals("TERTIARY", 2, Collator.TERTIARY);
        assertEquals("QUATERNARY", 3, Collator.QUATERNARY);
        assertEquals("IDENTICAL", 15, Collator.IDENTICAL);
    }

    public void testCollatorCompareObject() {
        Collator c = Collator.getInstance(Locale.US);
        assertTrue("compare(Object,Object)", c.compare((Object) "a", (Object) "b") < 0);
    }

    public void testCollatorClone() {
        Collator c = Collator.getInstance(Locale.US);
        Collator copy = (Collator) c.clone();
        assertEquals("clone compares the same", c.compare("a", "b"), copy.compare("a", "b"));
    }

    public void testCollatorULocale() {
        assertTrue("getInstance(ULocale)", Collator.getInstance(ULocale.US).compare("a", "b") < 0);
    }

    // ------------------------------------------------------------------ Currency

    public void testCurrencyCodeAndToString() {
        Currency usd = Currency.getInstance("USD");
        assertEquals("currency code", "USD", usd.getCurrencyCode());
        assertEquals("currency toString", "USD", usd.toString());
        assertEquals("currency subtype", "USD", usd.getSubtype());
    }

    public void testCurrencyFractionDigits() {
        assertEquals("USD fraction digits", 2, Currency.getInstance("USD").getDefaultFractionDigits());
        assertEquals("JPY fraction digits", 0, Currency.getInstance("JPY").getDefaultFractionDigits());
        assertEquals("BHD fraction digits", 3, Currency.getInstance("BHD").getDefaultFractionDigits());
    }

    public void testCurrencyInstanceFromLocale() {
        assertEquals("getInstance(Locale.US)", Currency.getInstance("USD"), Currency.getInstance(Locale.US));
    }

    public void testCurrencyInstanceFromULocale() {
        assertEquals("getInstance(ULocale.US)", Currency.getInstance("USD"), Currency.getInstance(ULocale.US));
    }

    public void testCurrencySymbol() {
        assertEquals("USD symbol", "$", Currency.getInstance("USD").getSymbol(Locale.US));
        assertEquals("USD symbol ULocale", "$", Currency.getInstance("USD").getSymbol(ULocale.US));
    }

    public void testCurrencyDisplayName() {
        assertTrue("USD display name", Currency.getInstance("USD").getDisplayName(Locale.US).indexOf("Dollar") >= 0);
        assertEquals("display name ULocale", Currency.getInstance("USD").getDisplayName(Locale.US),
                Currency.getInstance("USD").getDisplayName(ULocale.US));
    }

    public void testCurrencyNameStyle() {
        Currency usd = Currency.getInstance("USD");
        assertEquals("SYMBOL_NAME", "$", usd.getName(Locale.US, Currency.SYMBOL_NAME, new boolean[1]));
        assertTrue("LONG_NAME", usd.getName(Locale.US, Currency.LONG_NAME, new boolean[1]).length() > 0);
    }

    public void testCurrencyEqualsAndHashCode() {
        Currency a = Currency.getInstance("USD");
        Currency b = Currency.getInstance("USD");
        assertEquals("Currency equals", a, b);
        assertEquals("Currency hashCode", a.hashCode(), b.hashCode());
        assertFalse("USD != EUR", a.equals(Currency.getInstance("EUR")));
    }

    public void testCurrencyInvalidCode() {
        expect("invalid currency code", IllegalArgumentException.class, new Block() {
            public void run() {
                Currency.getInstance("US");
            }
        });
    }

    public void testCurrencyNameConstants() {
        assertEquals("SYMBOL_NAME", 0, Currency.SYMBOL_NAME);
        assertEquals("LONG_NAME", 1, Currency.LONG_NAME);
        assertEquals("PLURAL_LONG_NAME", 2, Currency.PLURAL_LONG_NAME);
    }

    // ------------------------------------------------------------------ UCharacter

    public void testCharCodePointConstants() {
        assertEquals("MIN_VALUE", 0, UCharacter.MIN_VALUE);
        assertEquals("MAX_VALUE", 0x10ffff, UCharacter.MAX_VALUE);
        assertEquals("MIN_SUPPLEMENTARY_CODE_POINT", 0x10000, UCharacter.MIN_SUPPLEMENTARY_CODE_POINT);
        assertEquals("MAX_CODE_POINT", 0x10ffff, UCharacter.MAX_CODE_POINT);
    }

    public void testCharIsLetter() {
        assertTrue("isLetter('a')", UCharacter.isLetter('a'));
        assertFalse("isLetter('1')", UCharacter.isLetter('1'));
    }

    public void testCharIsDigit() {
        assertTrue("isDigit('7')", UCharacter.isDigit('7'));
        assertFalse("isDigit('a')", UCharacter.isDigit('a'));
    }

    public void testCharIsLetterOrDigit() {
        assertTrue("isLetterOrDigit('a')", UCharacter.isLetterOrDigit('a'));
        assertTrue("isLetterOrDigit('7')", UCharacter.isLetterOrDigit('7'));
        assertFalse("isLetterOrDigit(' ') ", UCharacter.isLetterOrDigit(' '));
    }

    public void testCharWhitespace() {
        assertTrue("isWhitespace(' ')", UCharacter.isWhitespace(' '));
        assertTrue("isWhitespace(newline)", UCharacter.isWhitespace('\n'));
        assertTrue("isSpaceChar(' ')", UCharacter.isSpaceChar(' '));
        assertFalse("isSpaceChar(newline)", UCharacter.isSpaceChar('\n'));
    }

    public void testCharCasePredicates() {
        assertTrue("isUpperCase('A')", UCharacter.isUpperCase('A'));
        assertFalse("isUpperCase('a')", UCharacter.isUpperCase('a'));
        assertTrue("isLowerCase('a')", UCharacter.isLowerCase('a'));
        assertFalse("isTitleCase('A')", UCharacter.isTitleCase('A'));
    }

    public void testCharToUpperCaseLower() {
        assertEquals("toUpperCase('a')", (int) 'A', UCharacter.toUpperCase('a'));
        assertEquals("toLowerCase('A')", (int) 'a', UCharacter.toLowerCase('A'));
        assertEquals("toTitleCase('a')", (int) 'A', UCharacter.toTitleCase('a'));
    }

    public void testCharStringCase() {
        assertEquals("toUpperCase(String)", "ABC", UCharacter.toUpperCase("abc"));
        assertEquals("toLowerCase(String)", "abc", UCharacter.toLowerCase("ABC"));
    }

    public void testCharStringCaseWithLocale() {
        assertEquals("toUpperCase(Locale)", "ABC", UCharacter.toUpperCase(Locale.US, "abc"));
        assertEquals("toLowerCase(ULocale)", "abc", UCharacter.toLowerCase(ULocale.US, "ABC"));
    }

    public void testCharSupplementary() {
        assertTrue("isSupplementaryCodePoint(0x10000)", UCharacter.isSupplementaryCodePoint(0x10000));
        assertFalse("isSupplementaryCodePoint('a')", UCharacter.isSupplementaryCodePoint('a'));
        assertEquals("charCount supplementary", 2, UCharacter.charCount(0x10000));
        assertEquals("charCount BMP", 1, UCharacter.charCount('a'));
    }

    public void testCharIsValidCodePoint() {
        assertTrue("valid MAX", UCharacter.isValidCodePoint(UCharacter.MAX_CODE_POINT));
        assertFalse("invalid above MAX", UCharacter.isValidCodePoint(0x110000));
        assertFalse("invalid negative", UCharacter.isValidCodePoint(-1));
    }

    public void testCharToStringAndCodePointAt() {
        String s = UCharacter.toString(0x1F600);
        assertEquals("supplementary toString length", 2, s.length());
        assertEquals("codePointAt round trip", 0x1F600, UCharacter.codePointAt(s, 0));
    }

    public void testCharSurrogates() {
        char[] pair = UCharacter.toChars(0x1F600);
        assertEquals("toChars length", 2, pair.length);
        assertTrue("isHighSurrogate", UCharacter.isHighSurrogate(pair[0]));
        assertTrue("isLowSurrogate", UCharacter.isLowSurrogate(pair[1]));
        assertEquals("toCodePoint", 0x1F600, UCharacter.toCodePoint(pair[0], pair[1]));
    }

    public void testCharCodePointAtCharArray() {
        char[] a = new char[] {'a', 'b'};
        assertEquals("codePointAt(char[],i)", (int) 'b', UCharacter.codePointAt(a, 1));
    }

    public void testCharDigit() {
        assertEquals("digit('5',10)", 5, UCharacter.digit('5', 10));
        assertEquals("digit('A',16)", 10, UCharacter.digit('A', 16));
        assertEquals("digit('7')", 7, UCharacter.digit('7'));
        assertEquals("forDigit(10,16)", (int) 'a', UCharacter.forDigit(10, 16));
    }

    public void testCharNumericValue() {
        assertEquals("getNumericValue('7')", 7, UCharacter.getNumericValue('7'));
    }

    public void testCharGetType() {
        assertEquals("getType('A')", (int) Character.UPPERCASE_LETTER, UCharacter.getType('A'));
        assertEquals("getType('a')", (int) Character.LOWERCASE_LETTER, UCharacter.getType('a'));
        assertEquals("getType('7')", (int) Character.DECIMAL_DIGIT_NUMBER, UCharacter.getType('7'));
    }

    public void testCharDefinedAndControl() {
        assertTrue("isDefined('a')", UCharacter.isDefined('a'));
        assertTrue("isISOControl(newline)", UCharacter.isISOControl('\n'));
        assertFalse("isISOControl('a')", UCharacter.isISOControl('a'));
    }

    public void testCharMirrored() {
        assertTrue("isMirrored('(')", UCharacter.isMirrored('('));
        assertFalse("isMirrored('a')", UCharacter.isMirrored('a'));
    }

    public void testCharDirectionality() {
        assertEquals("LTR for 'a'", (int) Character.DIRECTIONALITY_LEFT_TO_RIGHT, UCharacter.getDirectionality('a'));
    }

    // ------------------------------------------------------------------ ULocale

    public void testLocaleParse() {
        ULocale l = new ULocale("en_US");
        assertEquals("language", "en", l.getLanguage());
        assertEquals("country", "US", l.getCountry());
        assertEquals("variant empty", "", l.getVariant());
        assertEquals("toString", "en_US", l.toString());
    }

    public void testLocaleParseDashForm() {
        assertEquals("dash form equals underscore form", new ULocale("en_US"), new ULocale("en-US"));
    }

    public void testLocaleLanguageOnly() {
        ULocale l = new ULocale("en");
        assertEquals("language", "en", l.getLanguage());
        assertEquals("country empty", "", l.getCountry());
        assertEquals("toString", "en", l.toString());
    }

    public void testLocaleVariant() {
        assertEquals("variant", "POSIX", new ULocale("en_US_POSIX").getVariant());
    }

    public void testLocaleEmpty() {
        ULocale l = new ULocale("");
        assertEquals("empty language", "", l.getLanguage());
        assertEquals("empty toString", "", l.toString());
    }

    public void testLocaleRootAndConstants() {
        assertEquals("ROOT language", "", ULocale.ROOT.getLanguage());
        assertEquals("ENGLISH language", "en", ULocale.ENGLISH.getLanguage());
        assertEquals("US country", "US", ULocale.US.getCountry());
    }

    public void testLocaleForLocale() {
        assertEquals("forLocale(Locale.US)", "en", ULocale.forLocale(Locale.US).getLanguage());
        assertNull("forLocale(null)", ULocale.forLocale(null));
    }

    public void testLocaleDefault() {
        assertNotNull("getDefault", ULocale.getDefault());
    }

    public void testLocaleToLocale() {
        assertEquals("toLocale", Locale.US, new ULocale("en_US").toLocale());
    }

    public void testLocaleLanguageTag() {
        assertEquals("toLanguageTag", "en-US", new ULocale("en_US").toLanguageTag());
    }

    public void testLocaleNameAndBaseName() {
        ULocale l = new ULocale("en_US");
        assertEquals("getName", l.toString(), l.getName());
        assertEquals("getBaseName", l.getName(), l.getBaseName());
    }

    public void testLocaleScriptEmpty() {
        assertEquals("script empty", "", new ULocale("en_US").getScript());
    }

    public void testLocaleAddLikelySubtagsCyrillic() {
        assertEquals("ru script", "Cyrl", ULocale.addLikelySubtags(new ULocale("ru")).getScript());
    }

    public void testLocaleAddLikelySubtagsChinese() {
        assertEquals("zh_TW script", "Hant", ULocale.addLikelySubtags(new ULocale("zh_TW")).getScript());
        assertEquals("zh_CN script", "Hans", ULocale.addLikelySubtags(new ULocale("zh_CN")).getScript());
    }

    public void testLocaleAddLikelySubtagsJapanese() {
        assertEquals("ja script", "Jpan", ULocale.addLikelySubtags(new ULocale("ja")).getScript());
    }

    public void testLocaleAddLikelySubtagsLatin() {
        assertEquals("en script", "Latn", ULocale.addLikelySubtags(new ULocale("en")).getScript());
    }

    public void testLocaleAddLikelySubtagsArabic() {
        assertEquals("ar script", "Arab", ULocale.addLikelySubtags(new ULocale("ar")).getScript());
        assertEquals("he script", "Hebr", ULocale.addLikelySubtags(new ULocale("he")).getScript());
    }

    public void testLocaleCompareTo() {
        assertTrue("en before en_US", ULocale.ENGLISH.compareTo(ULocale.US) < 0);
        assertEquals("compareTo equal", 0, ULocale.ENGLISH.compareTo(new ULocale("en")));
    }

    public void testLocaleEqualsAndHashCode() {
        ULocale a = new ULocale("en_US");
        ULocale b = new ULocale("en-US");
        assertEquals("ULocale equals", a, b);
        assertEquals("ULocale hashCode", a.hashCode(), b.hashCode());
        assertFalse("differs", a.equals(ULocale.ENGLISH));
    }

    // ------------------------------------------------------------------ TimeZone

    public void testTimeZoneGMT() {
        assertEquals("GMT id", "GMT", TimeZone.getTimeZone("GMT").getID());
        assertEquals("GMT raw offset", 0, TimeZone.getTimeZone("GMT").getRawOffset());
        assertEquals("GMT offset at epoch", 0, TimeZone.getTimeZone("GMT").getOffset(0L));
    }

    public void testTimeZoneGMTOffsetWithDate() {
        assertEquals("GMT offset for a date", 0, TimeZone.getTimeZone("GMT").getOffset(1234567890000L));
    }

    public void testTimeZoneStaticConstants() {
        assertEquals("GMT_ZONE id", "GMT", TimeZone.GMT_ZONE.getID());
        assertNotNull("UNKNOWN_ZONE", TimeZone.UNKNOWN_ZONE);
    }

    public void testTimeZoneRawOffsetNewYork() {
        assertEquals("New York raw offset", -5 * 60 * 60 * 1000, TimeZone.getTimeZone("America/New_York").getRawOffset());
    }

    public void testTimeZoneDefault() {
        assertNotNull("getDefault", TimeZone.getDefault());
    }

    public void testTimeZoneDaylightSaving() {
        assertFalse("GMT has no DST", TimeZone.GMT_ZONE.inDaylightTime(new Date(1234567890000L)));
    }

    public void testTimeZoneClone() {
        TimeZone z = TimeZone.getTimeZone("GMT");
        TimeZone copy = (TimeZone) z.clone();
        assertEquals("clone id", z.getID(), copy.getID());
    }

    public void testTimeZoneDisplayName() {
        assertTrue("display name non-empty", TimeZone.getTimeZone("GMT").getDisplayName().length() > 0);
    }

    // ------------------------------------------------------------------ DecimalFormat / DecimalFormatSymbols

    public void testDecimalFormatFixedPattern() {
        DecimalFormat f = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.US));
        assertEquals("0.00 of 1.5", "1.50", f.format(1.5));
        assertEquals("0.00 of 2", "2.00", f.format(2));
    }

    public void testDecimalFormatGrouping() {
        DecimalFormat f = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));
        assertEquals("grouping", "1,234,567", f.format(1234567));
    }

    public void testDecimalFormatApplyPattern() {
        DecimalFormat f = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.US));
        f.applyPattern("#,##0.0");
        assertEquals("toPattern after applyPattern", "#,##0.0", f.toPattern());
        assertEquals("applied pattern formats", "1,234.5", f.format(1234.5));
    }

    public void testDecimalFormatPositivePrefix() {
        DecimalFormat f = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.US));
        f.setPositivePrefix("+");
        assertEquals("getPositivePrefix", "+", f.getPositivePrefix());
        assertEquals("positive prefix applied", "+5", f.format(5));
    }

    public void testDecimalFormatNegativeAffixes() {
        DecimalFormat f = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.US));
        f.setNegativePrefix("(");
        f.setNegativeSuffix(")");
        assertEquals("negative affixes", "(5)", f.format(-5));
    }

    public void testDecimalFormatDecimalSeparatorAlwaysShown() {
        DecimalFormat f = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.US));
        f.setDecimalSeparatorAlwaysShown(true);
        assertEquals("always shown separator", "1.", f.format(1));
    }

    public void testDecimalFormatMultiplier() {
        DecimalFormat f = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.US));
        f.setMultiplier(100);
        assertEquals("multiplier 100", "25", f.format(0.25));
    }

    public void testDecimalFormatSymbolsRoundTrip() {
        DecimalFormat f = new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(Locale.US));
        assertEquals("decimal separator", '.', f.getDecimalFormatSymbols().getDecimalSeparator());
        f.setDecimalFormatSymbols(new DecimalFormatSymbols(Locale.GERMANY));
        assertEquals("German decimal separator applied", "1,5", f.format(1.5));
    }

    public void testDecimalFormatSymbolsUS() {
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.US);
        assertEquals("decimal separator", '.', s.getDecimalSeparator());
        assertEquals("grouping separator", ',', s.getGroupingSeparator());
        assertEquals("zero digit", '0', s.getZeroDigit());
        assertEquals("minus sign", '-', s.getMinusSign());
        assertEquals("percent", '%', s.getPercent());
    }

    public void testDecimalFormatSymbolsDigitStrings() {
        String[] digits = DecimalFormatSymbols.getInstance(Locale.US).getDigitStrings();
        assertEquals("digit strings length", 10, digits.length);
        assertEquals("digit 0", "0", digits[0]);
        assertEquals("digit 5", "5", digits[5]);
        assertEquals("digit 9", "9", digits[9]);
    }

    public void testDecimalFormatSymbolsSetters() {
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.US);
        s.setDecimalSeparator(';');
        s.setGroupingSeparator('.');
        assertEquals("set decimal separator", ';', s.getDecimalSeparator());
        assertEquals("set grouping separator", '.', s.getGroupingSeparator());
    }

    public void testDecimalFormatSymbolsClone() {
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.US);
        s.setDecimalSeparator(';');
        DecimalFormatSymbols copy = (DecimalFormatSymbols) s.clone();
        assertEquals("clone keeps separator", ';', copy.getDecimalSeparator());
    }

    public void testDecimalFormatSymbolsSpecialValues() {
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.US);
        assertTrue("infinity non-empty", s.getInfinity().length() > 0);
        assertTrue("NaN non-empty", s.getNaN().length() > 0);
    }

    public void testDecimalFormatSymbolsULocale() {
        assertEquals("ULocale symbols", '.', DecimalFormatSymbols.getInstance(ULocale.US).getDecimalSeparator());
    }

    // ------------------------------------------------------------------ NumberFormat

    public void testNumberFormatStyleConstants() {
        assertEquals("NUMBERSTYLE", 0, NumberFormat.NUMBERSTYLE);
        assertEquals("CURRENCYSTYLE", 1, NumberFormat.CURRENCYSTYLE);
        assertEquals("PERCENTSTYLE", 2, NumberFormat.PERCENTSTYLE);
        assertEquals("INTEGERSTYLE", 4, NumberFormat.INTEGERSTYLE);
    }

    public void testNumberFormatInstance() {
        assertEquals("getInstance(US)", "1,234.5", NumberFormat.getInstance(Locale.US).format(1234.5));
    }

    public void testNumberFormatLongOverload() {
        assertEquals("format(long)", "1,234,567", NumberFormat.getInstance(Locale.US).format(1234567L));
    }

    public void testNumberFormatIntegerInstance() {
        assertEquals("integer instance rounds", "3", NumberFormat.getIntegerInstance(Locale.US).format(2.7));
    }

    public void testNumberFormatPercentInstance() {
        assertEquals("percent instance", "25%", NumberFormat.getPercentInstance(Locale.US).format(0.25));
    }

    public void testNumberFormatCurrencyInstance() {
        assertEquals("currency instance", "$1.50", NumberFormat.getCurrencyInstance(Locale.US).format(1.5));
    }

    public void testNumberFormatParse() throws Exception {
        Number n = NumberFormat.getInstance(Locale.US).parse("1,234");
        assertEquals("parse grouping", 1234L, n.longValue());
    }

    public void testNumberFormatParseObject() {
        NumberFormat f = NumberFormat.getInstance(Locale.US);
        java.text.ParsePosition pos = new java.text.ParsePosition(0);
        Object o = f.parseObject("42abc", pos);
        assertEquals("parseObject value", 42L, ((Number) o).longValue());
        assertEquals("parseObject index", 2, pos.getIndex());
    }

    public void testNumberFormatMaximumFractionDigits() {
        NumberFormat f = NumberFormat.getInstance(Locale.US);
        f.setMaximumFractionDigits(2);
        assertEquals("max fraction digits", 2, f.getMaximumFractionDigits());
        assertEquals("max fraction digits applied", "1.23", f.format(1.23456));
    }

    public void testNumberFormatMinimumFractionDigits() {
        NumberFormat f = NumberFormat.getInstance(Locale.US);
        f.setMinimumFractionDigits(2);
        assertEquals("min fraction digits", 2, f.getMinimumFractionDigits());
        assertEquals("min fraction digits applied", "1.20", f.format(1.2));
    }

    public void testNumberFormatGroupingUsed() {
        NumberFormat f = NumberFormat.getInstance(Locale.US);
        assertTrue("grouping on by default", f.isGroupingUsed());
        f.setGroupingUsed(false);
        assertFalse("grouping off", f.isGroupingUsed());
        assertEquals("no grouping", "1234", f.format(1234));
    }

    public void testNumberFormatULocale() {
        assertEquals("getInstance(ULocale)", "42", NumberFormat.getInstance(ULocale.US).format(42));
    }

    public void testNumberFormatNumberInstance() {
        assertEquals("getNumberInstance", "1,234", NumberFormat.getNumberInstance(Locale.US).format(1234));
    }

    public void testNumberFormatSetIntegerDigits() {
        NumberFormat f = NumberFormat.getInstance(Locale.US);
        f.setMinimumIntegerDigits(3);
        assertEquals("min integer digits", "007", f.format(7));
    }

    // ------------------------------------------------------------------ DateFormat

    public void testDateFormatStyleConstants() {
        assertEquals("FULL", 0, DateFormat.FULL);
        assertEquals("LONG", 1, DateFormat.LONG);
        assertEquals("MEDIUM", 2, DateFormat.MEDIUM);
        assertEquals("SHORT", 3, DateFormat.SHORT);
        assertEquals("NONE", -1, DateFormat.NONE);
    }

    public void testDateFormatDateInstanceDelegates() {
        Date d = new Date(1041475200000L);
        DateFormat f = DateFormat.getDateInstance(DateFormat.SHORT, Locale.US);
        assertEquals("date short delegates", java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, Locale.US).format(d), f.format(d));
    }

    public void testDateFormatTimeInstanceDelegates() {
        Date d = new Date(1041475200000L);
        DateFormat f = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.US);
        assertEquals("time short delegates", java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, Locale.US).format(d), f.format(d));
    }

    public void testDateFormatDateTimeInstance() {
        Date d = new Date(1041475200000L);
        DateFormat f = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.US);
        assertEquals("dateTime delegates", java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                java.text.DateFormat.SHORT, Locale.US).format(d), f.format(d));
    }

    public void testDateFormatDefaultDateTimeInstance() {
        Date d = new Date(1041475200000L);
        DateFormat f = DateFormat.getDateTimeInstance();
        assertEquals("default dateTime delegates", java.text.DateFormat.getDateTimeInstance().format(d), f.format(d));
    }

    public void testDateFormatTimeZone() {
        Date d = new Date(0L);
        DateFormat f = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("GMT"));
        java.text.DateFormat j = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                java.text.DateFormat.SHORT, Locale.US);
        j.setTimeZone(java.util.TimeZone.getTimeZone("GMT"));
        assertEquals("time zone applied", j.format(d), f.format(d));
    }

    public void testDateFormatRoundTrip() throws Exception {
        Date d = new Date(1041475200000L);
        DateFormat f = DateFormat.getDateInstance(DateFormat.SHORT, Locale.US);
        String s = f.format(d);
        Date parsed = f.parse(s);
        assertEquals("format/parse round trip", s, f.format(parsed));
    }

    public void testDateFormatParseGarbageThrows() {
        final DateFormat f = DateFormat.getDateInstance(DateFormat.SHORT, Locale.US);
        expect("garbage parse", java.text.ParseException.class, new Block() {
            public void run() throws Throwable {
                f.parse("not a date at all");
            }
        });
    }

    public void testDateFormatSkeleton() {
        DateFormat f = DateFormat.getInstanceForSkeleton("yMd", Locale.US);
        assertNotNull("skeleton format", f);
        String s = f.format(new Date(1041475200000L));
        assertTrue("yMd skeleton contains the year: " + s, s.indexOf("2003") >= 0);
    }

    public void testDateFormatFormatObject() {
        Date d = new Date(1041475200000L);
        DateFormat f = DateFormat.getDateInstance(DateFormat.SHORT, Locale.US);
        assertEquals("format(Object)", f.format(d), f.format((Object) d, new StringBuffer(), new java.text.FieldPosition(0)).toString());
    }

    public void testDateFormatULocaleSkeleton() {
        assertNotNull("skeleton with ULocale", DateFormat.getInstanceForSkeleton("yMd", ULocale.US));
    }
}
