package com.jbr.selftest.tests;

import android.icu.text.PluralRules;
import android.icu.util.ULocale;

import java.util.Locale;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.*;

/** Android 10 CLDR cardinal/ordinal plural categories exposed through android.icu.text.PluralRules. */
public class IcuPluralRulesTests {

    private static String sel(String lang, double n) {
        return PluralRules.forLocale(new ULocale(lang)).select(n);
    }

    private static String ord(String lang, double n) {
        return PluralRules.forLocale(new ULocale(lang), PluralRules.PluralType.ORDINAL).select(n);
    }

    public void testKeywordConstants() {
        assertEquals("KEYWORD_ZERO", "zero", PluralRules.KEYWORD_ZERO);
        assertEquals("KEYWORD_ONE", "one", PluralRules.KEYWORD_ONE);
        assertEquals("KEYWORD_TWO", "two", PluralRules.KEYWORD_TWO);
        assertEquals("KEYWORD_FEW", "few", PluralRules.KEYWORD_FEW);
        assertEquals("KEYWORD_MANY", "many", PluralRules.KEYWORD_MANY);
        assertEquals("KEYWORD_OTHER", "other", PluralRules.KEYWORD_OTHER);
    }

    public void testNoUniqueValueIsNegative() {
        assertTrue("NO_UNIQUE_VALUE is negative", PluralRules.NO_UNIQUE_VALUE < 0);
    }

    public void testPluralTypeEnum() {
        assertEquals("PluralType values", 2, PluralRules.PluralType.values().length);
    }

    public void testEnglishOne() {
        assertEquals("PluralRules en 1", "one", sel("en", 1));
    }

    public void testEnglishZero() {
        assertEquals("PluralRules en 0", "other", sel("en", 0));
    }

    public void testEnglishTwo() {
        assertEquals("PluralRules en 2", "other", sel("en", 2));
    }

    public void testEnglishFraction() {
        assertEquals("PluralRules en 1.5", "other", sel("en", 1.5));
    }

    public void testEnglishNegativeUsesAbsoluteValue() {
        assertEquals("PluralRules en -1", "one", sel("en", -1));
    }

    public void testEnglishOrdinal() {
        assertEquals("PluralRules en ordinal 1", "one", ord("en", 1));
        assertEquals("PluralRules en ordinal 2", "two", ord("en", 2));
        assertEquals("PluralRules en ordinal 3", "few", ord("en", 3));
        assertEquals("PluralRules en ordinal 4", "other", ord("en", 4));
        assertEquals("PluralRules en ordinal 11", "other", ord("en", 11));
        assertEquals("PluralRules en ordinal 21", "one", ord("en", 21));
        assertEquals("PluralRules en ordinal 22", "two", ord("en", 22));
    }

    public void testTurkish() {
        assertEquals("PluralRules tr 1", "one", sel("tr", 1));
        assertEquals("PluralRules tr 2", "other", sel("tr", 2));
        assertEquals("PluralRules tr 0", "other", sel("tr", 0));
    }

    public void testRussian() {
        assertEquals("PluralRules ru 1", "one", sel("ru", 1));
        assertEquals("PluralRules ru 2", "few", sel("ru", 2));
        assertEquals("PluralRules ru 4", "few", sel("ru", 4));
        assertEquals("PluralRules ru 5", "many", sel("ru", 5));
        assertEquals("PluralRules ru 11", "many", sel("ru", 11));
        assertEquals("PluralRules ru 12", "many", sel("ru", 12));
        assertEquals("PluralRules ru 21", "one", sel("ru", 21));
        assertEquals("PluralRules ru 22", "few", sel("ru", 22));
        assertEquals("PluralRules ru 0", "many", sel("ru", 0));
        assertEquals("PluralRules ru 1.5", "other", sel("ru", 1.5));
    }

    public void testArabic() {
        assertEquals("PluralRules ar 0", "zero", sel("ar", 0));
        assertEquals("PluralRules ar 1", "one", sel("ar", 1));
        assertEquals("PluralRules ar 2", "two", sel("ar", 2));
        assertEquals("PluralRules ar 3", "few", sel("ar", 3));
        assertEquals("PluralRules ar 10", "few", sel("ar", 10));
        assertEquals("PluralRules ar 11", "many", sel("ar", 11));
        assertEquals("PluralRules ar 99", "many", sel("ar", 99));
        assertEquals("PluralRules ar 100", "other", sel("ar", 100));
        assertEquals("PluralRules ar 103", "few", sel("ar", 103));
    }

    public void testPolish() {
        assertEquals("PluralRules pl 1", "one", sel("pl", 1));
        assertEquals("PluralRules pl 2", "few", sel("pl", 2));
        assertEquals("PluralRules pl 5", "many", sel("pl", 5));
        assertEquals("PluralRules pl 12", "many", sel("pl", 12));
        assertEquals("PluralRules pl 22", "few", sel("pl", 22));
        assertEquals("PluralRules pl 0", "many", sel("pl", 0));
    }

    public void testFrench() {
        assertEquals("PluralRules fr 0", "one", sel("fr", 0));
        assertEquals("PluralRules fr 1", "one", sel("fr", 1));
        assertEquals("PluralRules fr 2", "other", sel("fr", 2));
        assertEquals("PluralRules fr 1000000", "many", sel("fr", 1000000));
    }

    public void testJapanese() {
        assertEquals("PluralRules ja 0", "other", sel("ja", 0));
        assertEquals("PluralRules ja 1", "other", sel("ja", 1));
        assertEquals("PluralRules ja 2", "other", sel("ja", 2));
    }

    public void testHebrew() {
        assertEquals("PluralRules he 1", "one", sel("he", 1));
        assertEquals("PluralRules he 2", "two", sel("he", 2));
        assertEquals("PluralRules he 3", "other", sel("he", 3));
        assertEquals("PluralRules he 0", "other", sel("he", 0));
    }

    public void testCzech() {
        assertEquals("PluralRules cs 1", "one", sel("cs", 1));
        assertEquals("PluralRules cs 2", "few", sel("cs", 2));
        assertEquals("PluralRules cs 4", "few", sel("cs", 4));
        assertEquals("PluralRules cs 5", "other", sel("cs", 5));
        assertEquals("PluralRules cs 1.5", "many", sel("cs", 1.5));
    }

    public void testUnknownLanguageFallsBackToEnglish() {
        assertEquals("PluralRules xx 1", "one", sel("xx", 1));
        assertEquals("PluralRules xx 2", "other", sel("xx", 2));
    }

    public void testForLocaleWithJavaLocale() {
        assertEquals("PluralRules.forLocale(Locale) 1", "one", PluralRules.forLocale(Locale.ENGLISH).select(1));
    }

    public void testForLocaleOrdinalWithJavaLocale() {
        assertEquals("PluralRules.forLocale(Locale, ORDINAL) 2", "two",
                PluralRules.forLocale(Locale.ENGLISH, PluralRules.PluralType.ORDINAL).select(2));
    }

    public void testSelectWithVisibleFractionDigits() {
        assertEquals("PluralRules.select(n, v, f)", "one",
                PluralRules.forLocale(new ULocale("en")).select(1, 0, 0));
    }

    public void testGetKeywordsEnglish() {
        Set<String> k = PluralRules.forLocale(new ULocale("en")).getKeywords();
        assertEquals("PluralRules en keywords size", 2, k.size());
        assertTrue("PluralRules en keywords one", k.contains("one"));
        assertTrue("PluralRules en keywords other", k.contains("other"));
    }

    public void testGetKeywordsArabicContainsZero() {
        Set<String> k = PluralRules.forLocale(new ULocale("ar")).getKeywords();
        assertTrue("PluralRules ar keywords zero", k.contains("zero"));
        assertTrue("PluralRules ar keywords many", k.contains("many"));
    }

    public void testGetKeywordsJapaneseOnlyOther() {
        Set<String> k = PluralRules.forLocale(new ULocale("ja")).getKeywords();
        assertEquals("PluralRules ja keywords size", 1, k.size());
        assertTrue("PluralRules ja keywords other", k.contains("other"));
    }

    public void testGetKeywordsOrdinalEnglish() {
        Set<String> k = PluralRules.forLocale(new ULocale("en"), PluralRules.PluralType.ORDINAL).getKeywords();
        assertTrue("PluralRules en ordinal keywords few", k.contains("few"));
        assertTrue("PluralRules en ordinal keywords two", k.contains("two"));
    }

    public void testGetKeywordsIsUnmodifiable() {
        Set<String> k = PluralRules.forLocale(new ULocale("en")).getKeywords();
        try {
            k.add("bogus");
            fail("getKeywords() must be unmodifiable");
        } catch (UnsupportedOperationException expected) {
        }
    }

    public void testGetUniqueKeywordValue() {
        assertEquals("PluralRules.getUniqueKeywordValue", PluralRules.NO_UNIQUE_VALUE,
                PluralRules.forLocale(new ULocale("en")).getUniqueKeywordValue("one"));
    }

    public void testCreateRules() {
        PluralRules r = PluralRules.createRules("one: n is 1");
        assertNotNull("PluralRules.createRules", r);
        assertEquals("PluralRules.createRules select 1", "one", r.select(1));
    }
}
