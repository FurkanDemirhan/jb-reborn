/* jbr [compat API 24], hand-written: "1.23×10⁴" / markup form of a scientific DecimalFormat. */
package android.icu.text;

import android.icu.util.ULocale;

public final class ScientificNumberFormatter {
    private static final String SUPERSCRIPT_DIGITS = "\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079";

    private final DecimalFormat mFormat;
    private final String mBegin, mEnd;   // mBegin == null: superscript

    private ScientificNumberFormatter(DecimalFormat format, String begin, String end) { mFormat = format; mBegin = begin; mEnd = end; }

    public static ScientificNumberFormatter getSuperscriptInstance(ULocale locale) {
        return getSuperscriptInstance((DecimalFormat) NumberFormat.getScientificInstance(locale));
    }
    public static ScientificNumberFormatter getSuperscriptInstance(DecimalFormat df) {
        return new ScientificNumberFormatter((DecimalFormat) df.clone(), null, null);
    }
    public static ScientificNumberFormatter getMarkupInstance(ULocale locale, String beginMarkup, String endMarkup) {
        return getMarkupInstance((DecimalFormat) NumberFormat.getScientificInstance(locale), beginMarkup, endMarkup);
    }
    public static ScientificNumberFormatter getMarkupInstance(DecimalFormat df, String beginMarkup, String endMarkup) {
        return new ScientificNumberFormatter((DecimalFormat) df.clone(), beginMarkup, endMarkup);
    }

    public String format(Object number) {
        String s = mFormat.format(number);
        DecimalFormatSymbols symbols = mFormat.getDecimalFormatSymbols();
        String e = symbols.getExponentSeparator();
        int at = s.lastIndexOf(e);
        if (at <= 0) return s;   // NaN, infinity, or not a scientific pattern
        int i = at + e.length();
        boolean minus = i < s.length() && s.charAt(i) == symbols.getMinusSign();
        boolean plus = i < s.length() && s.charAt(i) == symbols.getPlusSign();
        if (minus || plus) i++;
        int end = i;
        while (end < s.length() && Character.digit(s.charAt(end), 10) >= 0) end++;
        if (end == i) return s;
        StringBuilder out = new StringBuilder(s.substring(0, at)).append('\u00d7').append(symbols.getDigits()[1]).append(symbols.getDigits()[0]);
        if (mBegin != null) {
            out.append(mBegin).append(s, at + e.length(), end).append(mEnd);
        } else {
            if (minus) out.append('\u207b');
            if (plus) out.append('\u207a');
            for (; i < end; i++) out.append(SUPERSCRIPT_DIGITS.charAt(Character.digit(s.charAt(i), 10)));
        }
        return out.append(s.substring(end)).toString();
    }
}
