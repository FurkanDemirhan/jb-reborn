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
    final java.text.DecimalFormatSymbols mSyms;
    public DecimalFormatSymbols() { this(Locale.getDefault()); }
    public DecimalFormatSymbols(Locale l) { mSyms = new java.text.DecimalFormatSymbols(l); }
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
    public char getPlusSign() { return '+'; }
    public char getPercent() { return mSyms.getPercent(); }
    public String getInfinity() { return mSyms.getInfinity(); }
    public String getNaN() { return mSyms.getNaN(); }
    public void setDecimalSeparator(char c) { mSyms.setDecimalSeparator(c); }
    public void setGroupingSeparator(char c) { mSyms.setGroupingSeparator(c); }
    @Override public Object clone() { DecimalFormatSymbols s = new DecimalFormatSymbols(); s.mSyms.setDecimalSeparator(getDecimalSeparator()); s.mSyms.setGroupingSeparator(getGroupingSeparator()); return s; }
}
