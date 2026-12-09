package com.jbr.selftest.tests;

import java.util.Currency;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self tests for java.util.Currency.
 */
public class CurrencyTests {

    public void testUsdCode() {
        assertEquals("USD code", "USD", Currency.getInstance("USD").getCurrencyCode());
    }

    public void testInstanceByLocaleUs() {
        assertEquals("US uses USD", "USD", Currency.getInstance(Locale.US).getCurrencyCode());
    }

    public void testInstanceByLocaleUk() {
        assertEquals("UK uses GBP", "GBP", Currency.getInstance(Locale.UK).getCurrencyCode());
    }

    public void testInstanceByLocaleJapan() {
        assertEquals("Japan uses JPY", "JPY", Currency.getInstance(Locale.JAPAN).getCurrencyCode());
    }

    public void testInstanceByLocaleFrance() {
        assertEquals("France uses EUR", "EUR", Currency.getInstance(Locale.FRANCE).getCurrencyCode());
    }

    public void testInstanceByLocaleNull() {
        assertThrows("null locale rejected", NullPointerException.class,
                new Block() { public void run() { Currency.getInstance((Locale) null); } });
    }

    public void testUnknownCodeRejected() {
        assertThrows("unknown code rejected", IllegalArgumentException.class,
                new Block() { public void run() { Currency.getInstance("not a currency"); } });
    }

    public void testToStringIsCode() {
        assertEquals("toString is the code", "EUR", Currency.getInstance("EUR").toString());
    }

    public void testDefaultFractionDigitsUsd() {
        assertEquals("USD has 2 fraction digits", 2, Currency.getInstance("USD").getDefaultFractionDigits());
    }

    public void testDefaultFractionDigitsJpy() {
        assertEquals("JPY has 0 fraction digits", 0, Currency.getInstance("JPY").getDefaultFractionDigits());
    }

    public void testDefaultFractionDigitsEur() {
        assertEquals("EUR has 2 fraction digits", 2, Currency.getInstance("EUR").getDefaultFractionDigits());
    }

    public void testSymbolUsdInUs() {
        assertEquals("USD symbol in US", "$", Currency.getInstance("USD").getSymbol(Locale.US));
    }

    public void testSymbolNullLocale() {
        assertThrows("null locale rejected", NullPointerException.class,
                new Block() { public void run() { Currency.getInstance("USD").getSymbol(null); } });
    }

    public void testSymbolNonEmpty() {
        assertFalse("symbol is non-empty", Currency.getInstance("USD").getSymbol(Locale.JAPAN).isEmpty());
    }

    public void testDisplayNameNonEmpty() {
        assertFalse("display name is non-empty",
                Currency.getInstance("USD").getDisplayName(Locale.US).isEmpty());
    }

    public void testAvailableCurrenciesContainsUsd() {
        boolean found = false;
        for (Currency currency : Currency.getAvailableCurrencies()) {
            if ("USD".equals(currency.getCurrencyCode())) {
                found = true;
                break;
            }
        }
        assertTrue("available currencies contain USD", found);
    }

    public void testNumericCodeUsd() {
        assertEquals("USD numeric code", 840, Currency.getInstance("USD").getNumericCode());
    }

    public void testNumericCodeEur() {
        assertEquals("EUR numeric code", 978, Currency.getInstance("EUR").getNumericCode());
    }

    public void testNumericCodeJpy() {
        assertEquals("JPY numeric code", 392, Currency.getInstance("JPY").getNumericCode());
    }

    public void testNumericCodeGbp() {
        assertEquals("GBP numeric code", 826, Currency.getInstance("GBP").getNumericCode());
    }

    public void testNumericCodeInr() {
        assertEquals("INR numeric code", 356, Currency.getInstance("INR").getNumericCode());
    }

    public void testNumericCodeCny() {
        assertEquals("CNY numeric code", 156, Currency.getInstance("CNY").getNumericCode());
    }

    public void testNumericCodeChf() {
        assertEquals("CHF numeric code", 756, Currency.getInstance("CHF").getNumericCode());
    }
}
