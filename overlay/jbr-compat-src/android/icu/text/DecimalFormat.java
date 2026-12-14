/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

/** jbr [compat API 24], hand-written: android.icu DecimalFormat over java.text.DecimalFormat. */
public class DecimalFormat extends NumberFormat {
    public DecimalFormat() { super(new java.text.DecimalFormat()); }
    public DecimalFormat(String pattern) { super(new java.text.DecimalFormat(pattern)); }
    public DecimalFormat(String pattern, DecimalFormatSymbols symbols) { super(new java.text.DecimalFormat(pattern, symbols.mSyms)); }
    private java.text.DecimalFormat df() { return (java.text.DecimalFormat) mFmt; }
    public void applyPattern(String pattern) { df().applyPattern(pattern); }
    public String toPattern() { return df().toPattern(); }
    public void setPositivePrefix(String s) { df().setPositivePrefix(s); }
    public void setNegativePrefix(String s) { df().setNegativePrefix(s); }
    public void setPositiveSuffix(String s) { df().setPositiveSuffix(s); }
    public void setNegativeSuffix(String s) { df().setNegativeSuffix(s); }
    public String getPositivePrefix() { return df().getPositivePrefix(); }
    public void setDecimalSeparatorAlwaysShown(boolean b) { df().setDecimalSeparatorAlwaysShown(b); }
    public void setMultiplier(int m) { df().setMultiplier(m); }
    public void setDecimalFormatSymbols(DecimalFormatSymbols s) { df().setDecimalFormatSymbols(s.mSyms); }
    public int getMinimumIntegerDigits() { return df().getMinimumIntegerDigits(); }
    public void setCurrency(android.icu.util.Currency currency) { df().setCurrency(java.util.Currency.getInstance(currency.getCurrencyCode())); }
    /** jbr [compat API 24]: ICU-only formatting options have no java.text equivalent; accepted and ignored (shortcut). */
    public void setMaximumSignificantDigits(int max) { }
    public void setSignificantDigitsUsed(boolean useSignificantDigits) { }
    public void setScientificNotation(boolean useScientificNotation) { }
    public void setRoundingIncrement(double increment) { }
    public void setRoundingIncrement(java.math.BigDecimal increment) { }
    public DecimalFormatSymbols getDecimalFormatSymbols() { DecimalFormatSymbols s = new DecimalFormatSymbols(); s.mSyms.setDecimalSeparator(df().getDecimalFormatSymbols().getDecimalSeparator()); s.mSyms.setGroupingSeparator(df().getDecimalFormatSymbols().getGroupingSeparator()); return s; }
}
