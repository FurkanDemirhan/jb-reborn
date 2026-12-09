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

/** jbr [compat API 24], hand-written: English-style short/long compact numbers (1.2K, 3.4M, 5.6B); no locale data on this platform. */
public class CompactDecimalFormat extends DecimalFormat {
    public enum CompactStyle { SHORT, LONG }
    private final CompactStyle mStyle;
    private CompactDecimalFormat(CompactStyle style) { mStyle = style; setMaximumFractionDigits(1); }
    public static CompactDecimalFormat getInstance(Locale l, CompactStyle style) { return new CompactDecimalFormat(style); }
    public static CompactDecimalFormat getInstance(ULocale l, CompactStyle style) { return new CompactDecimalFormat(style); }
    @Override public StringBuffer format(Object o, StringBuffer to, java.text.FieldPosition pos) {
        double v = ((Number) o).doubleValue(), a = Math.abs(v);
        String[] s = mStyle == CompactStyle.SHORT ? new String[] { "", "K", "M", "B", "T" } : new String[] { "", " thousand", " million", " billion", " trillion" };
        int i = 0; while (a >= 1000 && i < 4) { a /= 1000; v /= 1000; i++; }
        java.text.DecimalFormat f = new java.text.DecimalFormat(a < 10 && i > 0 ? "0.#" : "0");
        return to.append(f.format(v)).append(s[i]);
    }
}
