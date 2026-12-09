package com.jbr.selftest.tests;

import java.util.Arrays;
import java.util.IllformedLocaleException;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for java.util.Locale against the documented Android 10 behaviour:
 * constants, constructors, equals/hashCode/clone, default locale, display names,
 * ISO codes, BCP-47 language tags, Locale.Builder, unicode attributes/keywords
 * and extension accessors.
 */
public class LocaleCalendarLocaleTests {

    private interface Thrower {
        void run() throws Throwable;
    }

    private static void expectThrows(Class<? extends Throwable> expected, String msg, Thrower thrower) {
        try {
            thrower.run();
        } catch (Throwable t) {
            if (!expected.isInstance(t)) {
                fail(msg + ": expected " + expected.getSimpleName() + " but got " + t.getClass().getName());
            }
            return;
        }
        fail(msg + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    // ---------------------------------------------------------------- constants

    public void testConstants() {
        assertEquals("US language", "en", Locale.US.getLanguage());
        assertEquals("US country", "US", Locale.US.getCountry());
        assertEquals("UK country", "GB", Locale.UK.getCountry());
        assertEquals("CANADA country", "CA", Locale.CANADA.getCountry());
        assertEquals("CANADA_FRENCH language", "fr", Locale.CANADA_FRENCH.getLanguage());
        assertEquals("FRANCE country", "FR", Locale.FRANCE.getCountry());
        assertEquals("GERMANY country", "DE", Locale.GERMANY.getCountry());
        assertEquals("CHINA country", "CN", Locale.CHINA.getCountry());
        assertEquals("JAPAN country", "JP", Locale.JAPAN.getCountry());
        assertEquals("KOREA country", "KR", Locale.KOREA.getCountry());
    }

    public void testRootLocale() {
        assertEquals("root language", "", Locale.ROOT.getLanguage());
        assertEquals("root country", "", Locale.ROOT.getCountry());
        assertEquals("root variant", "", Locale.ROOT.getVariant());
        assertEquals("root script", "", Locale.ROOT.getScript());
        assertEquals("root toString", "", Locale.ROOT.toString());
        assertEquals("root language tag", "und", Locale.ROOT.toLanguageTag());
    }

    // ------------------------------------------------------------- constructors

    public void testConstructorLanguageOnly() {
        Locale l = new Locale("fr");
        assertEquals("language", "fr", l.getLanguage());
        assertEquals("country", "", l.getCountry());
        assertEquals("variant", "", l.getVariant());
    }

    public void testConstructorLanguageCountryVariant() {
        Locale l = new Locale("es", "ES", "Traditional_WIN");
        assertEquals("language", "es", l.getLanguage());
        assertEquals("country", "ES", l.getCountry());
        assertEquals("variant", "Traditional_WIN", l.getVariant());
    }

    public void testConstructorNormalizesCase() {
        Locale l = new Locale("EN", "us");
        assertEquals("lowercase language", "en", l.getLanguage());
        assertEquals("uppercase country", "US", l.getCountry());
    }

    public void testConstructorEmptyLanguageWithCountry() {
        Locale l = new Locale("", "US");
        assertEquals("empty language", "", l.getLanguage());
        assertEquals("country kept", "US", l.getCountry());
    }

    public void testGetters() {
        Locale l = new Locale("en", "US", "POSIX");
        assertEquals("language", "en", l.getLanguage());
        assertEquals("country", "US", l.getCountry());
        assertEquals("variant", "POSIX", l.getVariant());
        assertEquals("script", "", l.getScript());
    }

    // ----------------------------------------------------------------- toString

    public void testToStringLanguageOnly() {
        assertEquals("toString", "en", Locale.ENGLISH.toString());
    }

    public void testToStringWithCountry() {
        assertEquals("toString", "en_US", Locale.US.toString());
    }

    public void testToStringWithVariant() {
        assertEquals("toString", "en_US_POSIX", new Locale("en", "US", "POSIX").toString());
    }

    public void testToStringNoLanguageAndCountry() {
        assertEquals("variant stands alone", "", new Locale("", "", "POSIX").toString());
    }

    public void testToStringCountryWithoutLanguage() {
        assertEquals("toString", "_US", new Locale("", "US").toString());
    }

    // ----------------------------------------------------------- equals/hashCode

    public void testEqualsSameFields() {
        assertTrue("equal locales", Locale.US.equals(new Locale("en", "US")));
        assertTrue("reflexive", Locale.US.equals(Locale.US));
    }

    public void testEqualsDifferentCountry() {
        assertFalse("different country", Locale.US.equals(Locale.UK));
    }

    public void testEqualsDifferentVariant() {
        assertFalse("different variant", Locale.US.equals(new Locale("en", "US", "POSIX")));
    }

    public void testEqualsDifferentScript() {
        assertFalse("script differs", Locale.forLanguageTag("zh-Hant").equals(Locale.forLanguageTag("zh")));
    }

    public void testEqualsNullOrOtherType() {
        assertFalse("null", Locale.US.equals(null));
        assertFalse("string", Locale.US.equals("en_US"));
    }

    public void testHashCodeMatchesEquals() {
        assertEquals("hashCode", Locale.US.hashCode(), new Locale("en", "US").hashCode());
    }

    public void testClone() {
        Object copy = Locale.US.clone();
        assertTrue("clone is a Locale", copy instanceof Locale);
        assertEquals("clone equals original", Locale.US, copy);
        assertTrue("clone is a new instance", Locale.US != copy);
    }

    // ------------------------------------------------------------ default locale

    public void testGetDefaultNotNull() {
        assertNotNull("default locale", Locale.getDefault());
    }

    public void testSetDefaultNullThrows() {
        expectThrows(NullPointerException.class, "Locale.setDefault(null)", () -> Locale.setDefault(null));
    }

    public void testSetDefaultRoundTrip() {
        Locale saved = Locale.getDefault();
        try {
            Locale.setDefault(Locale.FRANCE);
            assertEquals("default after set", Locale.FRANCE, Locale.getDefault());
        } finally {
            Locale.setDefault(saved);
        }
    }

    public void testDefaultCategory() {
        assertNotNull("FORMAT category", Locale.getDefault(Locale.Category.FORMAT));
        assertNotNull("DISPLAY category", Locale.getDefault(Locale.Category.DISPLAY));
    }

    public void testDefaultCategoryNullThrows() {
        expectThrows(NullPointerException.class, "Locale.getDefault(null)",
                () -> Locale.getDefault((Locale.Category) null));
    }

    public void testSetDefaultCategoryNullLocaleThrows() {
        expectThrows(NullPointerException.class, "Locale.setDefault(FORMAT, null)",
                () -> Locale.setDefault(Locale.Category.FORMAT, null));
    }

    // ------------------------------------------------------------- display names

    public void testDisplayLanguageForRoot() {
        assertEquals("empty language", "", Locale.ROOT.getDisplayLanguage(Locale.US));
    }

    public void testDisplayLanguageEnglish() {
        String name = Locale.US.getDisplayLanguage(Locale.US);
        assertTrue("display language not empty", name.length() > 0);
        assertTrue("display language contains English", name.contains("English"));
    }

    public void testDisplayCountryNoCountry() {
        assertEquals("no country", "", Locale.ENGLISH.getDisplayCountry(Locale.US));
    }

    public void testDisplayCountryUnitedStates() {
        String name = Locale.US.getDisplayCountry(Locale.US);
        assertTrue("country name not empty", name.length() > 0);
        assertFalse("country name is not the code", name.equals("US"));
    }

    public void testDisplayVariantEmpty() {
        assertEquals("no variant", "", Locale.US.getDisplayVariant(Locale.US));
    }

    public void testDisplayVariantForPosix() {
        assertTrue("POSIX variant name not empty",
                new Locale("en", "US", "POSIX").getDisplayVariant(Locale.US).length() > 0);
    }

    public void testDisplayScriptEmpty() {
        assertEquals("no script", "", Locale.US.getDisplayScript(Locale.US));
    }

    public void testDisplayName() {
        String name = Locale.US.getDisplayName(Locale.US);
        assertTrue("display name not empty", name.length() > 0);
        assertTrue("display name contains language", name.contains("English"));
    }

    public void testDisplayNameRoot() {
        assertEquals("root display name", "", Locale.ROOT.getDisplayName(Locale.US));
    }

    // ------------------------------------------------------------------ ISO codes

    public void testAvailableLocalesContainsUS() {
        assertTrue("US is available", Arrays.asList(Locale.getAvailableLocales()).contains(Locale.US));
    }

    public void testISOLanguagesContainsEn() {
        assertTrue("en is an ISO language", Arrays.asList(Locale.getISOLanguages()).contains("en"));
    }

    public void testISOCountriesContainsUS() {
        assertTrue("US is an ISO country", Arrays.asList(Locale.getISOCountries()).contains("US"));
    }

    public void testISO3Language() {
        assertEquals("ISO3 language", "eng", Locale.ENGLISH.getISO3Language());
    }

    public void testISO3LanguageEmpty() {
        assertEquals("no language", "", Locale.ROOT.getISO3Language());
    }

    public void testISO3Country() {
        assertEquals("ISO3 country", "USA", Locale.US.getISO3Country());
    }

    // ----------------------------------------------------------- language tags

    public void testForLanguageTagNullThrows() {
        expectThrows(NullPointerException.class, "Locale.forLanguageTag(null)",
                () -> Locale.forLanguageTag(null));
    }

    public void testForLanguageTagEmpty() {
        Locale l = Locale.forLanguageTag("");
        assertEquals("empty language", "", l.getLanguage());
        assertEquals("empty country", "", l.getCountry());
    }

    public void testForLanguageTagSimple() {
        Locale l = Locale.forLanguageTag("en-US");
        assertEquals("language", "en", l.getLanguage());
        assertEquals("country", "US", l.getCountry());
        assertEquals("script", "", l.getScript());
        assertEquals("variant", "", l.getVariant());
    }

    public void testForLanguageTagScriptAndRegion() {
        Locale l = Locale.forLanguageTag("zh-Hant-TW");
        assertEquals("language", "zh", l.getLanguage());
        assertEquals("script", "Hant", l.getScript());
        assertEquals("country", "TW", l.getCountry());
    }

    public void testForLanguageTagVariant() {
        assertEquals("variant", "POSIX", Locale.forLanguageTag("en-US-POSIX").getVariant());
    }

    public void testForLanguageTagUnicodeExtension() {
        Locale l = Locale.forLanguageTag("en-US-u-ca-buddhist");
        assertEquals("keyword ca", "buddhist", l.getUnicodeLocaleType("ca"));
        assertTrue("key ca present", l.getUnicodeLocaleKeys().contains("ca"));
    }

    public void testForLanguageTagPrivateUse() {
        Locale l = Locale.forLanguageTag("en-US-x-foo");
        assertEquals("private use value", "foo", l.getExtension('x'));
        assertTrue("x key present", l.getExtensionKeys().contains('x'));
    }

    public void testForLanguageTagRoundTrip() {
        Locale l = Locale.forLanguageTag("fr-CA");
        assertEquals("round trip", l, Locale.forLanguageTag(l.toLanguageTag()));
    }

    public void testToLanguageTagSimple() {
        assertEquals("en-US", Locale.US.toLanguageTag());
    }

    public void testToLanguageTagVariant() {
        assertEquals("en-US-POSIX", new Locale("en", "US", "POSIX").toLanguageTag());
    }

    public void testToLanguageTagScript() {
        assertEquals("zh-Hant-TW", Locale.forLanguageTag("zh-Hant-TW").toLanguageTag());
    }

    // ------------------------------------------------------------ Locale.Builder

    public void testBuilderBasic() {
        Locale l = new Locale.Builder().setLanguage("en").setRegion("us").build();
        assertEquals("language", "en", l.getLanguage());
        assertEquals("region normalized", "US", l.getCountry());
    }

    public void testBuilderEmpty() {
        Locale l = new Locale.Builder().build();
        assertEquals("language", "", l.getLanguage());
        assertEquals("country", "", l.getCountry());
        assertEquals("language tag", "und", l.toLanguageTag());
    }

    public void testBuilderLanguageNullClears() {
        Locale.Builder b = new Locale.Builder().setLanguage("en");
        b.setLanguage(null);
        assertEquals("cleared", "", b.build().getLanguage());
    }

    public void testBuilderInvalidLanguageThrows() {
        expectThrows(IllformedLocaleException.class, "setLanguage(e1)",
                () -> new Locale.Builder().setLanguage("e1"));
    }

    public void testBuilderNumericRegion() {
        assertEquals("M.49 region", "419", new Locale.Builder().setRegion("419").build().getCountry());
    }

    public void testBuilderInvalidRegionThrows() {
        expectThrows(IllformedLocaleException.class, "setRegion(USA)",
                () -> new Locale.Builder().setRegion("USA"));
    }

    public void testBuilderScriptTitleCase() {
        assertEquals("script", "Latn", new Locale.Builder().setScript("latn").build().getScript());
    }

    public void testBuilderInvalidScriptThrows() {
        expectThrows(IllformedLocaleException.class, "setScript(lat)",
                () -> new Locale.Builder().setScript("lat"));
    }

    public void testBuilderVariantNormalized() {
        assertEquals("variant", "posix_1996", new Locale.Builder().setVariant("posix-1996").build().getVariant());
    }

    public void testBuilderVariantFourDigits() {
        assertEquals("variant", "1901", new Locale.Builder().setVariant("1901").build().getVariant());
    }

    public void testBuilderVariantFourLettersThrows() {
        expectThrows(IllformedLocaleException.class, "setVariant(abcd)",
                () -> new Locale.Builder().setVariant("abcd"));
    }

    public void testBuilderSetLocaleNullThrows() {
        expectThrows(NullPointerException.class, "setLocale(null)",
                () -> new Locale.Builder().setLocale(null));
    }

    public void testBuilderSetLocale() {
        assertEquals("copied locale", new Locale("fr", "CA"),
                new Locale.Builder().setLocale(new Locale("fr", "CA")).build());
    }

    public void testBuilderClear() {
        Locale.Builder b = new Locale.Builder().setLanguage("en").setRegion("US").clear();
        assertEquals("language cleared", "", b.build().getLanguage());
        assertEquals("country cleared", "", b.build().getCountry());
    }

    public void testBuilderClearExtensions() {
        Locale.Builder b = new Locale.Builder().setExtension('x', "foo");
        b.clearExtensions();
        assertFalse("extensions cleared", b.build().hasExtensions());
    }

    public void testBuilderReuseSnapshots() {
        Locale.Builder b = new Locale.Builder().setLanguage("en");
        Locale first = b.build();
        b.setLanguage("fr");
        assertEquals("first locale unchanged", "en", first.getLanguage());
    }

    public void testBuilderSetLanguageTag() {
        assertEquals("parsed tag", Locale.US, new Locale.Builder().setLanguageTag("en-US").build());
    }

    public void testBuilderSetLanguageTagNullClears() {
        Locale.Builder b = new Locale.Builder().setLanguage("en");
        b.setLanguageTag(null);
        assertEquals("cleared language", "", b.build().getLanguage());
    }

    public void testBuilderSetLanguageTagInvalidThrows() {
        expectThrows(IllformedLocaleException.class, "setLanguageTag(en_US)",
                () -> new Locale.Builder().setLanguageTag("en_US"));
    }

    // ------------------------------------------------------ unicode attributes

    public void testUnicodeAttributeAddRemove() {
        Locale.Builder b = new Locale.Builder().setLanguage("en");
        b.addUnicodeLocaleAttribute("FooBar");
        assertTrue("attribute added lowercased", b.build().getUnicodeLocaleAttributes().contains("foobar"));
        b.removeUnicodeLocaleAttribute("foobar");
        assertFalse("attribute removed", b.build().getUnicodeLocaleAttributes().contains("foobar"));
    }

    public void testUnicodeAttributeNullThrows() {
        expectThrows(NullPointerException.class, "addUnicodeLocaleAttribute(null)",
                () -> new Locale.Builder().addUnicodeLocaleAttribute(null));
        expectThrows(NullPointerException.class, "removeUnicodeLocaleAttribute(null)",
                () -> new Locale.Builder().removeUnicodeLocaleAttribute(null));
    }

    public void testUnicodeAttributeInvalidThrows() {
        expectThrows(IllformedLocaleException.class, "attribute too short",
                () -> new Locale.Builder().addUnicodeLocaleAttribute("ab"));
        expectThrows(IllformedLocaleException.class, "attribute too long",
                () -> new Locale.Builder().addUnicodeLocaleAttribute("123456789"));
    }

    // -------------------------------------------------------- unicode keywords

    public void testUnicodeKeyword() {
        Locale l = new Locale.Builder().setUnicodeLocaleKeyword("CA", "Buddhist").build();
        assertEquals("type", "buddhist", l.getUnicodeLocaleType("ca"));
        assertTrue("key present", l.getUnicodeLocaleKeys().contains("ca"));
    }

    public void testUnicodeKeywordNullKeyThrows() {
        expectThrows(NullPointerException.class, "setUnicodeLocaleKeyword(null, abc)",
                () -> new Locale.Builder().setUnicodeLocaleKeyword(null, "abc"));
    }

    public void testUnicodeKeywordInvalidKeyThrows() {
        expectThrows(IllformedLocaleException.class, "one char key",
                () -> new Locale.Builder().setUnicodeLocaleKeyword("c", "abc"));
    }

    public void testUnicodeKeywordNullTypeRemoves() {
        Locale.Builder b = new Locale.Builder().setUnicodeLocaleKeyword("ca", "buddhist");
        b.setUnicodeLocaleKeyword("ca", null);
        assertNull("keyword removed", b.build().getUnicodeLocaleType("ca"));
    }

    // ------------------------------------------------------------- extensions

    public void testExtensionPrivateUse() {
        Locale l = new Locale.Builder().setExtension('x', "Foo-Bar").build();
        assertEquals("extension value", "foo-bar", l.getExtension('x'));
        assertEquals("language tag", "und-x-foo-bar", l.toLanguageTag());
    }

    public void testExtensionUnicodeSetsKeyword() {
        Locale l = new Locale.Builder().setExtension('u', "ca-buddhist").build();
        assertEquals("keyword", "buddhist", l.getUnicodeLocaleType("ca"));
    }

    public void testExtensionEmptyRemoves() {
        Locale.Builder b = new Locale.Builder().setExtension('x', "foo");
        b.setExtension('x', "");
        assertFalse("extension removed", b.build().hasExtensions());
    }

    public void testExtensionInvalidThrows() {
        expectThrows(IllformedLocaleException.class, "unicode subtag too short",
                () -> new Locale.Builder().setExtension('u', "a"));
    }

    // ------------------------------------------------------ extension accessors

    public void testNoExtensionsOnUS() {
        assertFalse("hasExtensions", Locale.US.hasExtensions());
        assertTrue("extension keys empty", Locale.US.getExtensionKeys().isEmpty());
        assertNull("no u extension", Locale.US.getExtension('u'));
        assertTrue("unicode keys empty", Locale.US.getUnicodeLocaleKeys().isEmpty());
        assertTrue("unicode attributes empty", Locale.US.getUnicodeLocaleAttributes().isEmpty());
    }

    public void testStripExtensions() {
        Locale l = new Locale.Builder().setLanguage("en").setRegion("US").setExtension('x', "foo").build();
        assertTrue("hasExtensions", l.hasExtensions());
        Locale stripped = l.stripExtensions();
        assertFalse("stripped has no extensions", stripped.hasExtensions());
        assertEquals("language kept", "en", stripped.getLanguage());
        assertEquals("country kept", "US", stripped.getCountry());
        assertEquals("equals plain US", Locale.US, stripped);
    }
}
