package com.jbr.selftest.tests;

import android.icu.util.ULocale;

import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/** android.icu.util.ULocale over java.util.Locale: ids, tags, equality, likely subtags. */
public class IcuLocaleTests {

    public void testParseLanguageCountry() {
        ULocale l = new ULocale("en_US");
        assertEquals("ULocale(en_US).getLanguage", "en", l.getLanguage());
        assertEquals("ULocale(en_US).getCountry", "US", l.getCountry());
    }

    public void testParseHyphenatedId() {
        ULocale l = new ULocale("en-US");
        assertEquals("ULocale(en-US).getLanguage", "en", l.getLanguage());
        assertEquals("ULocale(en-US).getCountry", "US", l.getCountry());
    }

    public void testToString() {
        assertEquals("ULocale(en_US).toString", "en_US", new ULocale("en_US").toString());
    }

    public void testToLanguageTag() {
        assertEquals("ULocale.toLanguageTag", "en-US", new ULocale("en_US").toLanguageTag());
    }

    public void testRoot() {
        assertEquals("ULocale.ROOT language", "", ULocale.ROOT.getLanguage());
    }

    public void testConstants() {
        assertEquals("ULocale.ENGLISH language", "en", ULocale.ENGLISH.getLanguage());
        assertEquals("ULocale.US language", "en", ULocale.US.getLanguage());
        assertEquals("ULocale.US country", "US", ULocale.US.getCountry());
    }

    public void testForLocale() {
        assertEquals("ULocale.forLocale(Locale.ENGLISH)", "en", ULocale.forLocale(Locale.ENGLISH).getLanguage());
        assertNull("ULocale.forLocale(null)", ULocale.forLocale(null));
    }

    public void testGetDefault() {
        assertNotNull("ULocale.getDefault()", ULocale.getDefault());
    }

    public void testToLocale() {
        assertEquals("ULocale.toLocale", Locale.US, new ULocale("en_US").toLocale());
    }

    public void testScriptIsEmptyWithoutSubtags() {
        assertEquals("ULocale.getScript plain", "", new ULocale("en").getScript());
    }

    public void testVariant() {
        assertEquals("ULocale variant", "POSIX", new ULocale("en_US_POSIX").getVariant());
    }

    public void testGetNameAndBaseName() {
        ULocale l = new ULocale("de_DE");
        assertEquals("ULocale.getName", l.toString(), l.getName());
        assertEquals("ULocale.getBaseName", l.toString(), l.getBaseName());
    }

    public void testEquals() {
        assertTrue("ULocale equals", new ULocale("de_DE").equals(new ULocale("de_DE")));
        assertFalse("ULocale not equals other country", new ULocale("de_DE").equals(new ULocale("de_AT")));
        assertFalse("ULocale not equals String", new ULocale("de_DE").equals("de_DE"));
    }

    public void testHashCode() {
        assertEquals("ULocale hashCode", new ULocale("de_DE").hashCode(), new ULocale("de_DE").hashCode());
    }

    public void testCompareTo() {
        assertTrue("ULocale.compareTo de<en", new ULocale("de").compareTo(new ULocale("en")) < 0);
        assertEquals("ULocale.compareTo equal", 0, new ULocale("en").compareTo(new ULocale("en")));
    }

    public void testAddLikelySubtagsCyrillic() {
        assertEquals("ULocale.addLikelySubtags(ru) script", "Cyrl",
                ULocale.addLikelySubtags(new ULocale("ru")).getScript());
    }

    public void testAddLikelySubtagsLatin() {
        assertEquals("ULocale.addLikelySubtags(en) script", "Latn",
                ULocale.addLikelySubtags(new ULocale("en")).getScript());
    }

    public void testAddLikelySubtagsArabic() {
        assertEquals("ULocale.addLikelySubtags(ar) script", "Arab",
                ULocale.addLikelySubtags(new ULocale("ar")).getScript());
    }

    public void testAddLikelySubtagsHebrew() {
        assertEquals("ULocale.addLikelySubtags(he) script", "Hebr",
                ULocale.addLikelySubtags(new ULocale("he")).getScript());
    }

    public void testAddLikelySubtagsGreek() {
        assertEquals("ULocale.addLikelySubtags(el) script", "Grek",
                ULocale.addLikelySubtags(new ULocale("el")).getScript());
    }

    public void testAddLikelySubtagsHindi() {
        assertEquals("ULocale.addLikelySubtags(hi) script", "Deva",
                ULocale.addLikelySubtags(new ULocale("hi")).getScript());
    }

    public void testAddLikelySubtagsJapanese() {
        assertEquals("ULocale.addLikelySubtags(ja) script", "Jpan",
                ULocale.addLikelySubtags(new ULocale("ja")).getScript());
    }

    public void testAddLikelySubtagsThai() {
        assertEquals("ULocale.addLikelySubtags(th) script", "Thai",
                ULocale.addLikelySubtags(new ULocale("th")).getScript());
    }

    public void testAddLikelySubtagsChineseTraditional() {
        assertEquals("ULocale.addLikelySubtags(zh_TW) script", "Hant",
                ULocale.addLikelySubtags(new ULocale("zh_TW")).getScript());
    }

    public void testAddLikelySubtagsChineseSimplified() {
        assertEquals("ULocale.addLikelySubtags(zh_CN) script", "Hans",
                ULocale.addLikelySubtags(new ULocale("zh_CN")).getScript());
    }

    public void testAddLikelySubtagsRoot() {
        assertEquals("ULocale.addLikelySubtags(ROOT) script", "",
                ULocale.addLikelySubtags(ULocale.ROOT).getScript());
    }
}
