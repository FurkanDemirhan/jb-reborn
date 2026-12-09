package com.jbr.selftest.tests;

import java.util.IllformedLocaleException;
import java.util.Locale;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self tests for Locale.Builder, unicode locale extensions and the extension accessors.
 */
public class LocaleBuilderTests {

    public void testSetLanguageNormalizesCase() {
        assertEquals("language lower-cased", "en",
                new Locale.Builder().setLanguage("EN").build().getLanguage());
    }

    public void testSetLanguageNullClears() {
        Locale.Builder builder = new Locale.Builder().setLanguage("en");
        builder.setLanguage(null);
        assertEquals("null clears language", "", builder.build().getLanguage());
    }

    public void testSetLanguageEmptyClears() {
        Locale.Builder builder = new Locale.Builder().setLanguage("en");
        builder.setLanguage("");
        assertEquals("empty clears language", "", builder.build().getLanguage());
    }

    public void testSetLanguageThreeLetters() {
        assertEquals("three letter language accepted", "fil",
                new Locale.Builder().setLanguage("fil").build().getLanguage());
    }

    public void testSetLanguageTooShort() {
        assertThrows("1-letter language rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setLanguage("e"); } });
    }

    public void testSetLanguageTooLong() {
        assertThrows("4-letter language rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setLanguage("engl"); } });
    }

    public void testSetLanguageDigitsRejected() {
        assertThrows("digit in language rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setLanguage("e1"); } });
    }

    public void testSetRegionNormalizesCase() {
        assertEquals("region upper-cased", "US",
                new Locale.Builder().setRegion("us").build().getCountry());
    }

    public void testSetRegionNumeric() {
        assertEquals("UN M.49 region accepted", "419",
                new Locale.Builder().setRegion("419").build().getCountry());
    }

    public void testSetRegionNullClears() {
        Locale.Builder builder = new Locale.Builder().setRegion("US");
        builder.setRegion(null);
        assertEquals("null clears region", "", builder.build().getCountry());
    }

    public void testSetRegionTooLong() {
        assertThrows("3-letter region rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setRegion("USA"); } });
    }

    public void testSetRegionNumericWithLetter() {
        assertThrows("mixed region rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setRegion("41a"); } });
    }

    public void testSetScriptTitleCase() {
        assertEquals("script title-cased", "Latn",
                new Locale.Builder().setScript("latn").build().getScript());
    }

    public void testSetScriptTooShort() {
        assertThrows("3-letter script rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setScript("lat"); } });
    }

    public void testSetScriptDigitsRejected() {
        assertThrows("digit in script rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setScript("lat1"); } });
    }

    public void testSetScriptNullClears() {
        Locale.Builder builder = new Locale.Builder().setScript("Latn");
        builder.setScript(null);
        assertEquals("null clears script", "", builder.build().getScript());
    }

    public void testSetVariant() {
        assertEquals("variant kept", "POSIX",
                new Locale.Builder().setVariant("POSIX").build().getVariant());
    }

    public void testSetVariantHyphenBecomesUnderscore() {
        assertEquals("separators normalized", "1901_posix",
                new Locale.Builder().setVariant("1901-posix").build().getVariant());
    }

    public void testSetVariantFourCharsStartingWithDigit() {
        assertEquals("1901 accepted", "1901",
                new Locale.Builder().setVariant("1901").build().getVariant());
    }

    public void testSetVariantTooShort() {
        assertThrows("3-letter variant rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setVariant("abc"); } });
    }

    public void testSetVariantFourLettersNotStartingWithDigit() {
        assertThrows("4-letter non numeric variant rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setVariant("abcd"); } });
    }

    public void testSetVariantNineChars() {
        assertThrows("9-char variant rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setVariant("abcdefghi"); } });
    }

    public void testSetLocaleCopiesFields() {
        assertEquals("builder from Locale.US", Locale.US,
                new Locale.Builder().setLocale(Locale.US).build());
    }

    public void testSetLocaleNull() {
        assertThrows("setLocale(null) rejected", NullPointerException.class,
                new Block() { public void run() { new Locale.Builder().setLocale(null); } });
    }

    public void testSetLocaleDiscardsAttributeState() {
        Locale.Builder builder = new Locale.Builder().addUnicodeLocaleAttribute("foobar");
        builder.setLocale(Locale.US);
        assertTrue("attributes cleared by setLocale",
                builder.build().getUnicodeLocaleAttributes().isEmpty());
    }

    public void testClearResetsToRoot() {
        assertEquals("clear returns to root",
                Locale.ROOT, new Locale.Builder().setLanguage("fr").clear().build());
    }

    public void testBuildDoesNotShareState() {
        Locale.Builder builder = new Locale.Builder().setLanguage("en");
        Locale first = builder.build();
        builder.setRegion("US");
        Locale second = builder.build();
        assertEquals("first locale unchanged", "", first.getCountry());
        assertEquals("second locale has region", "US", second.getCountry());
    }

    public void testBuildIsIdempotent() {
        Locale.Builder builder = new Locale.Builder().setLanguage("en").setRegion("US");
        assertEquals("build twice gives equal locales", builder.build(), builder.build());
    }

    public void testSetLanguageTag() {
        assertEquals("builder from language tag", Locale.US,
                new Locale.Builder().setLanguageTag("en-US").build());
    }

    public void testSetLanguageTagEmptyClears() {
        Locale.Builder builder = new Locale.Builder().setLanguage("fr");
        builder.setLanguageTag("");
        assertEquals("empty tag clears builder", Locale.ROOT, builder.build());
    }

    public void testSetLanguageTagNullClears() {
        Locale.Builder builder = new Locale.Builder().setLanguage("fr");
        builder.setLanguageTag(null);
        assertEquals("null tag clears builder", Locale.ROOT, builder.build());
    }

    public void testSetLanguageTagStrictRejectsGarbage() {
        assertThrows("strict parsing rejects garbage", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setLanguageTag("en-US-!!!"); } });
    }

    public void testSetLanguageTagWithExtension() {
        assertEquals("extension from tag", "bc",
                new Locale.Builder().setLanguageTag("en-a-bc").build().getExtension('a'));
    }

    public void testAddUnicodeLocaleAttributeLowerCases() {
        Locale locale = new Locale.Builder().addUnicodeLocaleAttribute("FOOBAR").build();
        assertTrue("attribute lower-cased", locale.getUnicodeLocaleAttributes().contains("foobar"));
    }

    public void testAddUnicodeLocaleAttributeNull() {
        assertThrows("null attribute rejected", NullPointerException.class,
                new Block() { public void run() { new Locale.Builder().addUnicodeLocaleAttribute(null); } });
    }

    public void testAddUnicodeLocaleAttributeTooShort() {
        assertThrows("2-char attribute rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().addUnicodeLocaleAttribute("ab"); } });
    }

    public void testAddUnicodeLocaleAttributeTooLong() {
        assertThrows("9-char attribute rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().addUnicodeLocaleAttribute("abcdefghi"); } });
    }

    public void testAddUnicodeLocaleAttributeDuplicatesCollapse() {
        Locale locale = new Locale.Builder().addUnicodeLocaleAttribute("foobar")
                .addUnicodeLocaleAttribute("foobar").build();
        assertEquals("duplicate attribute collapses", 1, locale.getUnicodeLocaleAttributes().size());
    }

    public void testRemoveUnicodeLocaleAttribute() {
        Locale.Builder builder = new Locale.Builder().addUnicodeLocaleAttribute("foobar");
        builder.removeUnicodeLocaleAttribute("foobar");
        assertTrue("attribute removed", builder.build().getUnicodeLocaleAttributes().isEmpty());
    }

    public void testRemoveUnicodeLocaleAttributeNotPresent() {
        Locale.Builder builder = new Locale.Builder().addUnicodeLocaleAttribute("foobar");
        builder.removeUnicodeLocaleAttribute("bazqux");
        assertEquals("unrelated attribute kept", 1, builder.build().getUnicodeLocaleAttributes().size());
    }

    public void testRemoveUnicodeLocaleAttributeInvalid() {
        assertThrows("invalid attribute rejected on remove", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().removeUnicodeLocaleAttribute("ab"); } });
    }

    public void testSetUnicodeLocaleKeyword() {
        Locale locale = new Locale.Builder().setUnicodeLocaleKeyword("KA", "AAA").build();
        assertEquals("keyword lower-cased", "aaa", locale.getUnicodeLocaleType("ka"));
    }

    public void testSetUnicodeLocaleKeywordKeyTooShort() {
        assertThrows("1-char key rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setUnicodeLocaleKeyword("k", "aaa"); } });
    }

    public void testSetUnicodeLocaleKeywordKeyTooLong() {
        assertThrows("3-char key rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setUnicodeLocaleKeyword("abc", "aaa"); } });
    }

    public void testSetUnicodeLocaleKeywordTypeTooShort() {
        assertThrows("2-char type rejected", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setUnicodeLocaleKeyword("ka", "aa"); } });
    }

    public void testSetUnicodeLocaleKeywordNullTypeRemoves() {
        Locale.Builder builder = new Locale.Builder().setUnicodeLocaleKeyword("ka", "aaa");
        builder.setUnicodeLocaleKeyword("ka", null);
        assertNull("null type removes keyword", builder.build().getUnicodeLocaleType("ka"));
    }

    public void testSetUnicodeLocaleKeywordNullKey() {
        assertThrows("null key rejected", NullPointerException.class,
                new Block() { public void run() { new Locale.Builder().setUnicodeLocaleKeyword(null, "aaa"); } });
    }

    public void testSetUnicodeLocaleKeywordMultiSubtagType() {
        Locale locale = new Locale.Builder().setUnicodeLocaleKeyword("ka", "aaa-bbb").build();
        assertEquals("multi subtag type", "aaa-bbb", locale.getUnicodeLocaleType("ka"));
    }

    public void testSetUnicodeLocaleKeywordUnderscoreNormalized() {
        Locale locale = new Locale.Builder().setUnicodeLocaleKeyword("ka", "aaa_bbb").build();
        assertEquals("underscore normalized to hyphen", "aaa-bbb", locale.getUnicodeLocaleType("ka"));
    }

    public void testUnicodeExtensionFromKeyword() {
        Locale locale = new Locale.Builder().setLanguage("en")
                .setUnicodeLocaleKeyword("ca", "buddhist").build();
        assertEquals("unicode extension generated", "ca-buddhist", locale.getExtension('u'));
    }

    public void testUnicodeExtensionFromAttributeAndKeyword() {
        Locale locale = new Locale.Builder().setLanguage("en")
                .addUnicodeLocaleAttribute("foobar").setUnicodeLocaleKeyword("ca", "buddhist").build();
        assertEquals("attribute before keyword", "foobar-ca-buddhist", locale.getExtension('u'));
    }

    public void testUnicodeAttributesSorted() {
        Locale locale = new Locale.Builder().addUnicodeLocaleAttribute("zzz")
                .addUnicodeLocaleAttribute("aaa").build();
        assertEquals("attributes sorted", "aaa-zzz", locale.getExtension('u'));
    }

    public void testSetExtensionPrivateUseSingleCharSubtags() {
        assertEquals("x allows 1-char subtags", "a-bc",
                new Locale.Builder().setExtension('x', "a-bc").build().getExtension('x'));
    }

    public void testSetExtensionNormalizesCase() {
        assertEquals("extension lower-cased", "bc-de",
                new Locale.Builder().setExtension('a', "BC-DE").build().getExtension('a'));
    }

    public void testSetExtensionUnderscoreBecomesHyphen() {
        assertEquals("underscore normalized", "bc-de",
                new Locale.Builder().setExtension('a', "bc_de").build().getExtension('a'));
    }

    public void testSetExtensionEmptyRemoves() {
        Locale.Builder builder = new Locale.Builder().setExtension('a', "bc");
        builder.setExtension('a', "");
        assertNull("empty value removes extension", builder.build().getExtension('a'));
    }

    public void testSetExtensionNullRemoves() {
        Locale.Builder builder = new Locale.Builder().setExtension('a', "bc");
        builder.setExtension('a', null);
        assertNull("null value removes extension", builder.build().getExtension('a'));
    }

    public void testSetExtensionShortSubtagRejected() {
        assertThrows("1-char subtag rejected for non private extension", IllformedLocaleException.class,
                new Block() { public void run() { new Locale.Builder().setExtension('a', "b"); } });
    }

    public void testSetExtensionUnicodeParsesKeywords() {
        Locale locale = new Locale.Builder().setExtension('u', "ka-aaa").build();
        assertEquals("unicode keyword parsed", "aaa", locale.getUnicodeLocaleType("ka"));
    }

    public void testSetExtensionUnicodeParsesAttributes() {
        Locale locale = new Locale.Builder().setExtension('u', "foobar-ka-aaa").build();
        assertTrue("unicode attribute parsed", locale.getUnicodeLocaleAttributes().contains("foobar"));
    }

    public void testClearExtensionsRemovesAll() {
        Locale.Builder builder = new Locale.Builder().setExtension('a', "bc")
                .setUnicodeLocaleKeyword("ka", "aaa");
        builder.clearExtensions();
        Locale locale = builder.build();
        assertNull("extension removed", locale.getExtension('a'));
        assertTrue("keywords removed", locale.getUnicodeLocaleKeys().isEmpty());
    }

    public void testGetExtensionKeys() {
        Locale locale = new Locale.Builder().setExtension('a', "bc").setExtension('x', "y").build();
        Set<Character> keys = locale.getExtensionKeys();
        assertEquals("two extension keys", 2, keys.size());
        assertTrue("contains a", keys.contains('a'));
        assertTrue("contains x", keys.contains('x'));
    }

    public void testGetExtensionMissingIsNull() {
        assertNull("no unicode extension on Locale.US", Locale.US.getExtension('u'));
    }

    public void testHasExtensionsFalse() {
        assertFalse("Locale.US has no extensions", Locale.US.hasExtensions());
    }

    public void testHasExtensionsTrue() {
        assertTrue("builder extension is visible",
                new Locale.Builder().setExtension('a', "bc").build().hasExtensions());
    }

    public void testStripExtensionsRemovesThem() {
        Locale locale = new Locale.Builder().setLanguage("en").setExtension('a', "bc").build();
        Locale stripped = locale.stripExtensions();
        assertNull("extension removed", stripped.getExtension('a'));
        assertEquals("language kept", "en", stripped.getLanguage());
    }

    public void testStripExtensionsKeepsPlainLocale() {
        assertEquals("strip is a no-op without extensions", Locale.US, Locale.US.stripExtensions());
    }

    public void testAttributesAffectEquality() {
        Locale withAttribute = new Locale.Builder().setLanguage("en")
                .addUnicodeLocaleAttribute("foobar").build();
        assertFalse("unicode attribute makes locales different", withAttribute.equals(new Locale("en")));
    }
}
