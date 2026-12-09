package com.jbr.selftest.tests;

import java.util.Arrays;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self tests for java.util.Locale (construction, accessors, string forms, BCP-47 tags).
 */
public class LocaleTests {

    public void testUsConstantLanguage() {
        assertEquals("Locale.US language", "en", Locale.US.getLanguage());
    }

    public void testUsConstantCountry() {
        assertEquals("Locale.US country", "US", Locale.US.getCountry());
    }

    public void testRootLocaleIsEmpty() {
        assertEquals("Locale.ROOT language", "", Locale.ROOT.getLanguage());
        assertEquals("Locale.ROOT country", "", Locale.ROOT.getCountry());
        assertEquals("Locale.ROOT variant", "", Locale.ROOT.getVariant());
    }

    public void testConstructorLowercasesLanguage() {
        assertEquals("language normalized to lower case", "en", new Locale("EN").getLanguage());
    }

    public void testConstructorUppercasesCountry() {
        assertEquals("country normalized to upper case", "US", new Locale("en", "us").getCountry());
    }

    public void testConstructorKeepsVariant() {
        assertEquals("variant preserved", "POSIX", new Locale("en", "US", "POSIX").getVariant());
    }

    public void testConstructorDefaultsCountryAndVariantToEmpty() {
        Locale locale = new Locale("fr");
        assertEquals("country defaults to empty", "", locale.getCountry());
        assertEquals("variant defaults to empty", "", locale.getVariant());
    }

    public void testHebrewLanguageCodeAdjusted() {
        assertEquals("he is rewritten to iw", "iw", new Locale("he").getLanguage());
    }

    public void testIndonesianLanguageCodeAdjusted() {
        assertEquals("id is rewritten to in", "in", new Locale("id").getLanguage());
    }

    public void testYiddishLanguageCodeAdjusted() {
        assertEquals("yi is rewritten to ji", "ji", new Locale("yi").getLanguage());
    }

    public void testHebrewWithCountryAdjusted() {
        Locale locale = new Locale("he", "IL");
        assertEquals("he-IL language rewritten", "iw", locale.getLanguage());
        assertEquals("country kept", "IL", locale.getCountry());
    }

    public void testToStringLanguageOnly() {
        assertEquals("language only form", "en", new Locale("en").toString());
    }

    public void testToStringLanguageAndCountry() {
        assertEquals("language_country form", "en_US", Locale.US.toString());
    }

    public void testToStringCountryOnly() {
        assertEquals("country only starts with underscore", "_US", new Locale("", "US").toString());
    }

    public void testToStringWithVariant() {
        assertEquals("language_country_variant form", "en_US_POSIX",
                new Locale("en", "US", "POSIX").toString());
    }

    public void testToStringVariantOnlyIsEmpty() {
        assertEquals("variant alone has empty string form", "", new Locale("", "", "POSIX").toString());
    }

    public void testToStringRoot() {
        assertEquals("root locale string form", "", Locale.ROOT.toString());
    }

    public void testEqualsSameFields() {
        assertTrue("same language and country are equal", Locale.US.equals(new Locale("en", "US")));
    }

    public void testEqualsSelf() {
        assertTrue("locale equals itself", Locale.US.equals(Locale.US));
    }

    public void testEqualsDifferentCountry() {
        assertFalse("en_US differs from en_GB", Locale.US.equals(Locale.UK));
    }

    public void testEqualsDifferentType() {
        assertFalse("locale differs from string", Locale.US.equals("en_US"));
    }

    public void testEqualsNull() {
        assertFalse("locale differs from null", Locale.US.equals(null));
    }

    public void testHashCodeConsistentWithEquals() {
        assertEquals("equal locales share hashCode", Locale.US.hashCode(), new Locale("en", "US").hashCode());
    }

    public void testCloneEqualsOriginal() {
        Object clone = Locale.US.clone();
        assertTrue("clone is a Locale", clone instanceof Locale);
        assertEquals("clone equals original", Locale.US, clone);
    }

    public void testGetScriptEmptyByDefault() {
        assertEquals("no script on Locale.US", "", Locale.US.getScript());
    }

    public void testGetDisplayLanguageEmptyForRoot() {
        assertEquals("root has no display language", "", Locale.ROOT.getDisplayLanguage(Locale.US));
    }

    public void testGetDisplayCountryEmptyWithoutCountry() {
        assertEquals("no display country without country code", "",
                new Locale("en").getDisplayCountry(Locale.US));
    }

    public void testGetDisplayLanguageNonEmpty() {
        assertFalse("fr has a display language", Locale.FRENCH.getDisplayLanguage(Locale.US).isEmpty());
    }

    public void testGetDisplayCountryNonEmpty() {
        assertFalse("US has a display country", Locale.US.getDisplayCountry(Locale.US).isEmpty());
    }

    public void testGetDisplayNameWithCountryIsParenthesized() {
        String name = Locale.US.getDisplayName(Locale.US);
        assertTrue("display name contains '(' for country: " + name, name.indexOf('(') > 0);
        assertTrue("display name ends with ')': " + name, name.endsWith(")"));
    }

    public void testGetDisplayNameLanguageOnlyHasNoParens() {
        String name = new Locale("en").getDisplayName(Locale.US);
        assertTrue("language-only display name has no '(': " + name, name.indexOf('(') < 0);
    }

    public void testGetDisplayScriptEmpty() {
        assertEquals("no display script without script", "", Locale.US.getDisplayScript(Locale.US));
    }

    public void testGetDisplayVariantEmpty() {
        assertEquals("no display variant without variant", "", Locale.US.getDisplayVariant(Locale.US));
    }

    public void testGetISO3LanguageEnglish() {
        assertEquals("ISO3 language for en", "eng", Locale.US.getISO3Language());
    }

    public void testGetISO3LanguageJapanese() {
        assertEquals("ISO3 language for ja", "jpn", Locale.JAPAN.getISO3Language());
    }

    public void testGetISO3LanguageEmptyForRoot() {
        assertEquals("ISO3 language empty for root", "", Locale.ROOT.getISO3Language());
    }

    public void testGetISO3CountryUs() {
        assertEquals("ISO3 country for US", "USA", Locale.US.getISO3Country());
    }

    public void testGetISO3CountryJapan() {
        assertEquals("ISO3 country for JP", "JPN", Locale.JAPAN.getISO3Country());
    }

    public void testGetISO3CountryEmptyWithoutCountry() {
        assertEquals("ISO3 country empty without country", "", new Locale("en").getISO3Country());
    }

    public void testGetISOCountriesNonEmpty() {
        String[] countries = Locale.getISOCountries();
        assertNotNull("ISO countries not null", countries);
        assertTrue("ISO countries non-empty", countries.length > 0);
        for (String country : countries) {
            assertNotNull("country code not null", country);
        }
    }

    public void testGetISOLanguagesNonEmpty() {
        String[] languages = Locale.getISOLanguages();
        assertNotNull("ISO languages not null", languages);
        assertTrue("ISO languages non-empty", languages.length > 0);
        for (String language : languages) {
            assertNotNull("language code not null", language);
        }
    }

    public void testAvailableLocalesContainsUs() {
        Locale[] locales = Locale.getAvailableLocales();
        assertNotNull("available locales not null", locales);
        assertTrue("available locales include en_US", Arrays.asList(locales).contains(Locale.US));
    }

    public void testGetDefaultNonNull() {
        assertNotNull("default locale not null", Locale.getDefault());
    }

    public void testSetDefaultRoundTrip() {
        Locale saved = Locale.getDefault();
        try {
            Locale.setDefault(Locale.JAPAN);
            assertEquals("default updated", Locale.JAPAN, Locale.getDefault());
        } finally {
            Locale.setDefault(saved);
        }
    }

    public void testGetDefaultCategoryNonNull() {
        assertNotNull("DISPLAY category not null", Locale.getDefault(Locale.Category.DISPLAY));
        assertNotNull("FORMAT category not null", Locale.getDefault(Locale.Category.FORMAT));
    }

    public void testGetDefaultCategoryNullThrows() {
        assertThrows("null category rejected", NullPointerException.class,
                new Block() { public void run() { Locale.getDefault(null); } });
    }

    public void testSetDefaultCategoryNullLocaleThrows() {
        assertThrows("null locale rejected", NullPointerException.class,
                new Block() { public void run() { Locale.setDefault(Locale.Category.FORMAT, null); } });
    }

    public void testSetDefaultCategoryRoundTrip() {
        Locale saved = Locale.getDefault();
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.FRANCE);
            assertEquals("category default updated", Locale.FRANCE,
                    Locale.getDefault(Locale.Category.FORMAT));
        } finally {
            Locale.setDefault(saved);
        }
    }

    public void testToLanguageTagUs() {
        assertEquals("en-US language tag", "en-US", Locale.US.toLanguageTag());
    }

    public void testToLanguageTagLanguageOnly() {
        assertEquals("language-only tag", "en", new Locale("en").toLanguageTag());
    }

    public void testToLanguageTagRoot() {
        assertEquals("root language tag is und", "und", Locale.ROOT.toLanguageTag());
    }

    public void testToLanguageTagWithVariant() {
        assertEquals("variant uses hyphen", "en-US-POSIX", new Locale("en", "US", "POSIX").toLanguageTag());
    }

    public void testToLanguageTagNorwegianSpecialCase() {
        assertEquals("no-NO-NY becomes nn-NO", "nn-NO", new Locale("no", "NO", "NY").toLanguageTag());
    }

    public void testForLanguageTagUs() {
        assertEquals("parse en-US", Locale.US, Locale.forLanguageTag("en-US"));
    }

    public void testForLanguageTagNormalizesCase() {
        Locale locale = Locale.forLanguageTag("en-us");
        assertEquals("country upper-cased", "US", locale.getCountry());
        assertEquals("language lower-cased", "en", locale.getLanguage());
    }

    public void testForLanguageTagNull() {
        assertThrows("forLanguageTag(null) throws NPE", NullPointerException.class,
                new Block() { public void run() { Locale.forLanguageTag(null); } });
    }

    public void testForLanguageTagEmptyIsRoot() {
        assertEquals("empty tag parses to root", Locale.ROOT, Locale.forLanguageTag(""));
    }

    public void testForLanguageTagScript() {
        Locale locale = Locale.forLanguageTag("zh-Hant-CN");
        assertEquals("language parsed", "zh", locale.getLanguage());
        assertEquals("script parsed", "Hant", locale.getScript());
        assertEquals("region parsed", "CN", locale.getCountry());
    }

    public void testForLanguageTagVariant() {
        assertEquals("numeric variant parsed", "1901", Locale.forLanguageTag("de-DE-1901").getVariant());
    }

    public void testForLanguageTagMultipleVariantsJoinedWithUnderscore() {
        assertEquals("variants joined", "1901_posix",
                Locale.forLanguageTag("de-DE-1901-posix").getVariant());
    }

    public void testForLanguageTagUnicodeExtension() {
        Locale locale = Locale.forLanguageTag("en-US-u-ca-buddhist");
        assertEquals("unicode keyword parsed", "buddhist", locale.getUnicodeLocaleType("ca"));
    }

    public void testForLanguageTagPrivateUse() {
        assertEquals("private use extension parsed", "foo",
                Locale.forLanguageTag("en-x-foo").getExtension('x'));
    }

    public void testForLanguageTagGrandfathered() {
        assertEquals("i-klingon maps to tlh", "tlh", Locale.forLanguageTag("i-klingon").getLanguage());
    }

    public void testForLanguageTagIgnoresTrailingGarbage() {
        assertEquals("garbage after a valid tag is ignored", Locale.US,
                Locale.forLanguageTag("en-US-!!!"));
    }
}
