package com.jbr.selftest.tests;

import android.icu.text.BreakIterator;
import android.icu.text.Collator;
import android.icu.util.Currency;
import android.icu.util.ULocale;

import java.text.StringCharacterIterator;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/** BreakIterator, Collator and Currency: Android 10 behaviour of the compat wrappers. */
public class IcuTextTests {

    // ---- BreakIterator ----

    public void testWordBoundaries() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        assertEquals("BreakIterator word first", 0, bi.first());
        assertEquals("BreakIterator word next 1", 5, bi.next());
        assertEquals("BreakIterator word next 2", 6, bi.next());
        assertEquals("BreakIterator word next 3", 11, bi.next());
        assertEquals("BreakIterator word DONE", BreakIterator.DONE, bi.next());
    }

    public void testIsBoundary() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        assertTrue("BreakIterator.isBoundary(5)", bi.isBoundary(5));
        assertFalse("BreakIterator.isBoundary(2)", bi.isBoundary(2));
    }

    public void testFollowingAndPreceding() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        assertEquals("BreakIterator.following(1)", 5, bi.following(1));
        assertEquals("BreakIterator.preceding(7)", 6, bi.preceding(7));
    }

    public void testLastAndCurrent() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        assertEquals("BreakIterator.last", 11, bi.last());
        assertEquals("BreakIterator.current", 11, bi.current());
    }

    public void testNextN() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        bi.first();
        assertEquals("BreakIterator.next(2)", 6, bi.next(2));
    }

    public void testPrevious() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        bi.last();
        assertEquals("BreakIterator.previous", 6, bi.previous());
    }

    public void testGetText() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        assertNotNull("BreakIterator.getText", bi.getText());
        assertEquals("BreakIterator.getText end", 11, bi.getText().getEndIndex());
    }

    public void testSetTextCharSequence() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText(new StringBuilder("abc def"));
        assertEquals("BreakIterator.setText(CharSequence) last", 7, bi.last());
    }

    public void testSetTextCharacterIterator() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText(new StringCharacterIterator("abc"));
        assertEquals("BreakIterator.setText(CharacterIterator) last", 3, bi.last());
    }

    public void testCharacterInstance() {
        BreakIterator bi = BreakIterator.getCharacterInstance(Locale.US);
        bi.setText("abc");
        assertEquals("BreakIterator character first", 0, bi.first());
        assertEquals("BreakIterator character next", 1, bi.next());
    }

    public void testLineInstance() {
        BreakIterator bi = BreakIterator.getLineInstance(Locale.US);
        bi.setText("a b");
        assertEquals("BreakIterator line first", 0, bi.first());
        assertEquals("BreakIterator line last", 3, bi.last());
    }

    public void testSentenceInstance() {
        BreakIterator bi = BreakIterator.getSentenceInstance(Locale.US);
        bi.setText("Hi. There.");
        assertEquals("BreakIterator sentence first", 0, bi.first());
        assertEquals("BreakIterator sentence last", 10, bi.last());
    }

    public void testCloneIsIndependent() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello world");
        BreakIterator copy = (BreakIterator) bi.clone();
        copy.setText("ab");
        assertEquals("BreakIterator.clone original", 11, bi.last());
        assertEquals("BreakIterator.clone copy", 2, copy.last());
    }

    public void testRuleStatus() {
        BreakIterator bi = BreakIterator.getWordInstance(Locale.US);
        bi.setText("Hello");
        assertEquals("BreakIterator.getRuleStatus", 0, bi.getRuleStatus());
    }

    public void testConstants() {
        assertEquals("BreakIterator.DONE", -1, BreakIterator.DONE);
        assertEquals("BreakIterator.KIND_WORD", 1, BreakIterator.KIND_WORD);
        assertEquals("BreakIterator.KIND_LINE", 2, BreakIterator.KIND_LINE);
    }

    public void testTitleInstance() {
        assertNotNull("BreakIterator.getTitleInstance", BreakIterator.getTitleInstance(Locale.US));
    }

    // ---- Collator ----

    public void testCompareOrdering() {
        Collator c = Collator.getInstance(Locale.US);
        assertTrue("Collator a<b", c.compare("a", "b") < 0);
        assertTrue("Collator b>a", c.compare("b", "a") > 0);
        assertEquals("Collator a=a", 0, c.compare("a", "a"));
    }

    public void testEqualsStrings() {
        Collator c = Collator.getInstance(Locale.US);
        assertTrue("Collator.equals(a,a)", c.equals("a", "a"));
        assertFalse("Collator.equals(a,b)", c.equals("a", "b"));
    }

    public void testDefaultStrength() {
        assertEquals("Collator default strength", Collator.TERTIARY, Collator.getInstance(Locale.US).getStrength());
    }

    public void testPrimaryStrengthIgnoresCase() {
        Collator c = Collator.getInstance(Locale.US);
        c.setStrength(Collator.PRIMARY);
        assertEquals("Collator PRIMARY a=A", 0, c.compare("a", "A"));
        assertEquals("Collator getStrength", Collator.PRIMARY, c.getStrength());
    }

    public void testTertiaryStrengthDistinguishesCase() {
        Collator c = Collator.getInstance(Locale.US);
        assertTrue("Collator TERTIARY a!=A", c.compare("a", "A") != 0);
    }

    public void testInvalidStrengthThrows() {
        try {
            Collator.getInstance(Locale.US).setStrength(99);
            fail("Collator.setStrength(99) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }

    public void testCloneKeepsComparisonBehaviour() {
        Collator c = Collator.getInstance(Locale.US);
        c.setStrength(Collator.PRIMARY);
        Collator copy = (Collator) c.clone();
        assertEquals("Collator.clone compare", 0, copy.compare("a", "A"));
    }

    public void testCompareObjects() {
        Collator c = Collator.getInstance(Locale.US);
        assertEquals("Collator.compare(Object,Object)", 0, c.compare((Object) "a", (Object) "a"));
    }

    public void testDecomposition() {
        Collator c = Collator.getInstance(Locale.US);
        c.setDecomposition(16);   // ICU4J NO_DECOMPOSITION; a stale compile classpath would inline 0
        assertEquals("Collator.getDecomposition", 16, c.getDecomposition());
    }

    public void testGetInstanceULocale() {
        assertNotNull("Collator.getInstance(ULocale)", Collator.getInstance(new ULocale("en_US")));
    }

    // ---- Currency ----

    public void testCurrencyCode() {
        assertEquals("Currency USD code", "USD", Currency.getInstance("USD").getCurrencyCode());
        assertEquals("Currency EUR code", "EUR", Currency.getInstance("EUR").getCurrencyCode());
    }

    public void testCurrencySymbol() {
        assertEquals("Currency USD symbol", "$", Currency.getInstance("USD").getSymbol(Locale.US));
        assertEquals("Currency USD symbol ULocale", "$", Currency.getInstance("USD").getSymbol(ULocale.US));
    }

    public void testCurrencyFractionDigits() {
        assertEquals("Currency USD fraction digits", 2, Currency.getInstance("USD").getDefaultFractionDigits());
        assertEquals("Currency JPY fraction digits", 0, Currency.getInstance("JPY").getDefaultFractionDigits());
    }

    public void testCurrencyEquals() {
        assertTrue("Currency USD equals Locale.US", Currency.getInstance("USD").equals(Currency.getInstance(Locale.US)));
        assertFalse("Currency USD not equals EUR", Currency.getInstance("USD").equals(Currency.getInstance("EUR")));
    }

    public void testCurrencyHashCode() {
        assertEquals("Currency hashCode", Currency.getInstance("USD").hashCode(),
                Currency.getInstance(Locale.US).hashCode());
    }

    public void testCurrencyToString() {
        assertEquals("Currency.toString", "USD", Currency.getInstance("USD").toString());
    }

    public void testCurrencySubtype() {
        assertEquals("Currency.getSubtype", "USD", Currency.getInstance("USD").getSubtype());
    }

    public void testCurrencyNumericCode() {
        assertEquals("Currency.getNumericCode USD", 840, Currency.getInstance("USD").getNumericCode());
    }

    public void testCurrencyRoundingIncrement() {
        assertEquals("Currency.getRoundingIncrement USD", 0.0,
                Currency.getInstance("USD").getRoundingIncrement(), 0.0);
    }

    public void testCurrencyDisplayName() {
        assertTrue("Currency.getDisplayName contains Dollar",
                Currency.getInstance("USD").getDisplayName(Locale.US).indexOf("Dollar") >= 0);
    }

    public void testCurrencyName() {
        boolean[] isChoice = new boolean[1];
        assertEquals("Currency.getName SYMBOL_NAME", "$",
                Currency.getInstance("USD").getName(Locale.US, Currency.SYMBOL_NAME, isChoice));
        assertTrue("Currency.getName LONG_NAME contains Dollar",
                Currency.getInstance("USD").getName(Locale.US, Currency.LONG_NAME, isChoice).indexOf("Dollar") >= 0);
    }

    public void testCurrencyGetInstanceULocale() {
        assertEquals("Currency.getInstance(ULocale)", "USD",
                Currency.getInstance(new ULocale("en_US")).getCurrencyCode());
    }

    public void testCurrencyInvalidCodeThrows() {
        try {
            Currency.getInstance("NOT-A-CODE");
            fail("Currency.getInstance(invalid) must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
        }
    }
}
