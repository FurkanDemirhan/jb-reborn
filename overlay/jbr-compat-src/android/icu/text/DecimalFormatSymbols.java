/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.util.ULocale;
import java.util.Locale;

/** jbr [compat API 24], hand-written: android.icu DecimalFormatSymbols over java.text.DecimalFormatSymbols. */
public class DecimalFormatSymbols implements Cloneable, java.io.Serializable {
    private static final long serialVersionUID = 1L;
    java.text.DecimalFormatSymbols mSyms;
    private final Locale mLocale;
    private char mPlus = '+';
    public DecimalFormatSymbols() { this(Locale.getDefault()); }
    public DecimalFormatSymbols(Locale l) { mLocale = l; mSyms = new java.text.DecimalFormatSymbols(l); }
    DecimalFormatSymbols(java.text.DecimalFormatSymbols syms) { mLocale = Locale.getDefault(); mSyms = syms; }
    public DecimalFormatSymbols(ULocale l) { this(l.toLocale()); }
    public static DecimalFormatSymbols getInstance() { return new DecimalFormatSymbols(); }
    public static DecimalFormatSymbols getInstance(Locale l) { return new DecimalFormatSymbols(l); }
    public static DecimalFormatSymbols getInstance(ULocale l) { return new DecimalFormatSymbols(l); }
    public char getZeroDigit() { return mSyms.getZeroDigit(); }
    public String[] getDigitStrings() {
        String[] d = new String[10]; char z = mSyms.getZeroDigit();
        for (int i = 0; i < 10; i++) d[i] = String.valueOf((char) (z + i));
        return d;
    }
    public char getDecimalSeparator() { return mSyms.getDecimalSeparator(); }
    public char getGroupingSeparator() { return mSyms.getGroupingSeparator(); }
    public char getMinusSign() { return mSyms.getMinusSign(); }
    /** jbr [compat API 24]: java.text has no plus-sign symbol; '+' is what ICU returns for the locales this ROM ships. */
    public char getPlusSign() { return mPlus; }
    public void setPlusSign(char plus) { mPlus = plus; }
    public char getPercent() { return mSyms.getPercent(); }
    public String getInfinity() { return mSyms.getInfinity(); }
    public String getNaN() { return mSyms.getNaN(); }
    public void setDecimalSeparator(char c) { mSyms.setDecimalSeparator(c); }
    public void setGroupingSeparator(char c) { mSyms.setGroupingSeparator(c); }
    public char getDigit() { return mSyms.getDigit(); }
    public void setDigit(char value) { mSyms.setDigit(value); }
    public char getMonetaryDecimalSeparator() { return mSyms.getMonetaryDecimalSeparator(); }
    public void setMonetaryDecimalSeparator(char value) { mSyms.setMonetaryDecimalSeparator(value); }
    public char getPatternSeparator() { return mSyms.getPatternSeparator(); }
    public void setPatternSeparator(char value) { mSyms.setPatternSeparator(value); }
    public char getPerMill() { return mSyms.getPerMill(); }
    public void setPerMill(char value) { mSyms.setPerMill(value); }
    public String getInternationalCurrencySymbol() { return mSyms.getInternationalCurrencySymbol(); }
    public void setInternationalCurrencySymbol(String value) { mSyms.setInternationalCurrencySymbol(value); }
    public String getCurrencySymbol() { return mSyms.getCurrencySymbol(); }
    public void setCurrencySymbol(String value) { mSyms.setCurrencySymbol(value); }
    public String getExponentSeparator() { return mSyms.getExponentSeparator(); }
    public void setExponentSeparator(String value) { mSyms.setExponentSeparator(value); }
    public void setZeroDigit(char value) { mSyms.setZeroDigit(value); }
    public void setMinusSign(char value) { mSyms.setMinusSign(value); }
    public void setPercent(char value) { mSyms.setPercent(value); }
    public void setInfinity(String value) { mSyms.setInfinity(value); }
    public void setNaN(String value) { mSyms.setNaN(value); }
    public char[] getDigits() {
        char[] d = new char[10];
        for (int i = 0; i < 10; i++) d[i] = (char) (mSyms.getZeroDigit() + i);
        return d;
    }
    /** shortcut: java.text holds digits as a zero digit, so only the first string sets them; a multi-character symbol needs ICU4J. */
    public void setDigitStrings(String[] digitStrings) {
        if (digitStrings.length != 10) throw new IllegalArgumentException("Number of digit strings is not 10");
        mSyms.setZeroDigit(digitStrings[0].charAt(0));
    }
    public String getDecimalSeparatorString() { return String.valueOf(getDecimalSeparator()); }
    public void setDecimalSeparatorString(String value) { setDecimalSeparator(value.charAt(0)); }
    public String getGroupingSeparatorString() { return String.valueOf(getGroupingSeparator()); }
    public void setGroupingSeparatorString(String value) { setGroupingSeparator(value.charAt(0)); }
    public String getMinusSignString() { return String.valueOf(getMinusSign()); }
    public void setMinusSignString(String value) { setMinusSign(value.charAt(0)); }
    public String getPercentString() { return String.valueOf(getPercent()); }
    public void setPercentString(String value) { setPercent(value.charAt(0)); }
    public String getPerMillString() { return String.valueOf(getPerMill()); }
    public void setPerMillString(String value) { setPerMill(value.charAt(0)); }
    public String getMonetaryDecimalSeparatorString() { return String.valueOf(getMonetaryDecimalSeparator()); }
    public void setMonetaryDecimalSeparatorString(String value) { setMonetaryDecimalSeparator(value.charAt(0)); }
    public String getPlusSignString() { return String.valueOf(getPlusSign()); }
    public void setPlusSignString(String value) { setPlusSign(value.charAt(0)); }
    public android.icu.util.Currency getCurrency() { return android.icu.util.Currency.fromJavaCurrency(mSyms.getCurrency()); }
    public void setCurrency(android.icu.util.Currency currency) { mSyms.setCurrency(currency.toJavaCurrency()); }
    public Locale getLocale() { return mLocale; }
    public ULocale getULocale() { return ULocale.forLocale(mLocale); }
    public static Locale[] getAvailableLocales() { return java.text.DecimalFormatSymbols.getAvailableLocales(); }
    public static DecimalFormatSymbols forNumberingSystem(Locale locale, NumberingSystem ns) { return new DecimalFormatSymbols(locale); }
    public static DecimalFormatSymbols forNumberingSystem(ULocale locale, NumberingSystem ns) { return new DecimalFormatSymbols(locale); }
    @Override public Object clone() {
        DecimalFormatSymbols s = new DecimalFormatSymbols((java.text.DecimalFormatSymbols) mSyms.clone());
        s.mPlus = mPlus;
        s.mMonetaryGrouping = mMonetaryGrouping;
        s.mTimes = mTimes;
        s.mPadEscape = mPadEscape;
        s.mSignificantDigit = mSignificantDigit;
        s.mSpacing = mSpacing == null ? null : mSpacing.clone();
        return s;
    }
    @Override public boolean equals(Object o) { return o instanceof DecimalFormatSymbols && ((DecimalFormatSymbols) o).mPlus == mPlus && ((DecimalFormatSymbols) o).mSyms.equals(mSyms); }
    @Override public int hashCode() { return mSyms.hashCode(); }

    // ---- jbr [compat API 24]: ICU's symbols that java.text does not have ----
    public static final int CURRENCY_SPC_CURRENCY_MATCH = 0, CURRENCY_SPC_SURROUNDING_MATCH = 1, CURRENCY_SPC_INSERT = 2;
    private static final String[] ROOT_SPACING = { "[[:^S:]&[:^Z:]]", "[:digit:]", "\u00a0" };
    String mMonetaryGrouping;    // null: the grouping separator
    private String mTimes = "\u00d7";
    private char mPadEscape = '*', mSignificantDigit = '@';
    private String[] mSpacing;   // before-currency then after-currency entries, null when untouched

    /** shortcut: defaults to the grouping separator; a few locales (de_AT) have their own, which needs unum_getSymbol. */
    public String getMonetaryGroupingSeparatorString() {
        return mMonetaryGrouping != null ? mMonetaryGrouping : getGroupingSeparatorString();
    }
    public char getMonetaryGroupingSeparator() { return getMonetaryGroupingSeparatorString().charAt(0); }
    public void setMonetaryGroupingSeparator(char sep) { mMonetaryGrouping = String.valueOf(sep); }
    public void setMonetaryGroupingSeparatorString(String sep) {
        if (sep == null) throw new NullPointerException("The input symbol is null");
        mMonetaryGrouping = sep;
    }
    public String getExponentMultiplicationSign() { return mTimes; }
    public void setExponentMultiplicationSign(String exponentMultiplicationSign) { mTimes = exponentMultiplicationSign; }
    public char getPadEscape() { return mPadEscape; }
    public void setPadEscape(char c) { mPadEscape = c; }
    public char getSignificantDigit() { return mSignificantDigit; }
    public void setSignificantDigit(char sigDigit) { mSignificantDigit = sigDigit; }
    public String getPatternForCurrencySpacing(int itemType, boolean beforeCurrency) {
        checkSpacing(itemType);
        return mSpacing == null ? ROOT_SPACING[itemType] : mSpacing[(beforeCurrency ? 0 : 3) + itemType];
    }
    public void setPatternForCurrencySpacing(int itemType, boolean beforeCurrency, String pattern) {
        checkSpacing(itemType);
        if (mSpacing == null) {
            mSpacing = new String[6];
            System.arraycopy(ROOT_SPACING, 0, mSpacing, 0, 3);
            System.arraycopy(ROOT_SPACING, 0, mSpacing, 3, 3);
        }
        mSpacing[(beforeCurrency ? 0 : 3) + itemType] = pattern;
    }
    private static void checkSpacing(int itemType) {
        if (itemType < CURRENCY_SPC_CURRENCY_MATCH || itemType > CURRENCY_SPC_INSERT) {
            throw new IllegalArgumentException("unknown currency spacing: " + itemType);
        }
    }
}
