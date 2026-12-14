/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.util.Currency;
import android.icu.util.ULocale;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.util.Locale;

/** jbr [compat API 24], hand-written: android.icu NumberFormat delegating to a java.text.NumberFormat. */
public class NumberFormat extends java.text.Format {
    public static final int NUMBERSTYLE = 0, CURRENCYSTYLE = 1, PERCENTSTYLE = 2, INTEGERSTYLE = 4;
    java.text.NumberFormat mFmt;
    NumberFormat(java.text.NumberFormat f) { mFmt = f; }

    public static NumberFormat getInstance() { return new NumberFormat(java.text.NumberFormat.getInstance()); }
    public static NumberFormat getInstance(Locale l) { return new NumberFormat(java.text.NumberFormat.getInstance(l)); }
    public static NumberFormat getInstance(ULocale l) { return getInstance(l.toLocale()); }
    public static NumberFormat getNumberInstance() { return getInstance(); }
    public static NumberFormat getNumberInstance(Locale l) { return getInstance(l); }
    public static NumberFormat getIntegerInstance() { return new NumberFormat(java.text.NumberFormat.getIntegerInstance()); }
    public static NumberFormat getIntegerInstance(Locale l) { return new NumberFormat(java.text.NumberFormat.getIntegerInstance(l)); }
    public static NumberFormat getPercentInstance() { return new NumberFormat(java.text.NumberFormat.getPercentInstance()); }
    public static NumberFormat getPercentInstance(Locale l) { return new NumberFormat(java.text.NumberFormat.getPercentInstance(l)); }
    public static NumberFormat getCurrencyInstance() { return new NumberFormat(java.text.NumberFormat.getCurrencyInstance()); }
    public static NumberFormat getCurrencyInstance(Locale l) { return new NumberFormat(java.text.NumberFormat.getCurrencyInstance(l)); }

    // through format(Object, ...) so that subclasses (CompactDecimalFormat) are honoured
    public final String format(double n) { return format(Double.valueOf(n), new StringBuffer(), new FieldPosition(0)).toString(); }
    public final String format(long n) { return format(Long.valueOf(n), new StringBuffer(), new FieldPosition(0)).toString(); }
    @Override public StringBuffer format(Object o, StringBuffer to, FieldPosition pos) { return mFmt.format(o, to, pos); }
    @Override public Object parseObject(String s, ParsePosition pos) { return mFmt.parseObject(s, pos); }
    public Number parse(String s) throws java.text.ParseException { return mFmt.parse(s); }
    public void setMaximumFractionDigits(int n) { mFmt.setMaximumFractionDigits(n); }
    public void setMinimumFractionDigits(int n) { mFmt.setMinimumFractionDigits(n); }
    public void setMaximumIntegerDigits(int n) { mFmt.setMaximumIntegerDigits(n); }
    public void setMinimumIntegerDigits(int n) { mFmt.setMinimumIntegerDigits(n); }
    public int getMaximumFractionDigits() { return mFmt.getMaximumFractionDigits(); }
    public int getMinimumFractionDigits() { return mFmt.getMinimumFractionDigits(); }
    public void setGroupingUsed(boolean b) { mFmt.setGroupingUsed(b); }
    public boolean isGroupingUsed() { return mFmt.isGroupingUsed(); }
    public void setParseIntegerOnly(boolean b) { mFmt.setParseIntegerOnly(b); }
    public void setRoundingMode(int mode) { mFmt.setRoundingMode(java.math.RoundingMode.valueOf(mode)); }
    /** jbr [compat API 24]: the delegate takes the java.util.Currency with the same ISO code. */
    public void setCurrency(Currency theCurrency) { mFmt.setCurrency(java.util.Currency.getInstance(theCurrency.getCurrencyCode())); }
}
