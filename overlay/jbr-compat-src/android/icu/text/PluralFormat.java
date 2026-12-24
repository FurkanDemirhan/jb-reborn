/* jbr [compat API 24], hand-written: the plural part of MessageFormat on its own. */
package android.icu.text;

import android.icu.util.ULocale;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.util.Locale;

public class PluralFormat extends UFormat {
    private static final long serialVersionUID = 1L;
    private final Locale mLocale;
    private final PluralRules mRules;
    private NumberFormat mNumbers;
    private String mPattern;
    private MessageFormat mMessage;

    private PluralFormat(Locale locale, PluralRules rules, String pattern) {
        mLocale = locale;
        mRules = rules;
        if (pattern != null) applyPattern(pattern);
    }
    public PluralFormat() { this(Locale.getDefault(), PluralRules.forLocale(Locale.getDefault()), null); }
    public PluralFormat(ULocale ulocale) { this(ulocale.toLocale()); }
    public PluralFormat(Locale locale) { this(locale, PluralRules.forLocale(locale), null); }
    public PluralFormat(PluralRules rules) { this(Locale.getDefault(), rules, null); }
    public PluralFormat(ULocale ulocale, PluralRules rules) { this(ulocale.toLocale(), rules, null); }
    public PluralFormat(Locale locale, PluralRules rules) { this(locale, rules, null); }
    public PluralFormat(ULocale ulocale, PluralRules.PluralType type) { this(ulocale.toLocale(), type); }
    public PluralFormat(Locale locale, PluralRules.PluralType type) { this(locale, PluralRules.forLocale(locale, type), null); }
    public PluralFormat(String pattern) { this(Locale.getDefault(), PluralRules.forLocale(Locale.getDefault()), pattern); }
    public PluralFormat(ULocale ulocale, String pattern) { this(ulocale.toLocale(), PluralRules.forLocale(ulocale), pattern); }
    public PluralFormat(PluralRules rules, String pattern) { this(Locale.getDefault(), rules, pattern); }
    public PluralFormat(ULocale ulocale, PluralRules rules, String pattern) { this(ulocale.toLocale(), rules, pattern); }
    public PluralFormat(ULocale ulocale, PluralRules.PluralType type, String pattern) { this(ulocale.toLocale(), PluralRules.forLocale(ulocale, type), pattern); }

    public void applyPattern(String pattern) {
        mMessage = new MessageFormat("{0,plural," + pattern + "}", mLocale);
        mMessage.jbrSetPluralRules(mRules);
        mPattern = pattern;
    }
    public String toPattern() { return mPattern; }
    public void setNumberFormat(NumberFormat format) { mNumbers = format; }
    public final String format(double number) { return format(number, new StringBuffer()).toString(); }
    private StringBuffer format(double number, StringBuffer to) {
        NumberFormat n = mNumbers != null ? mNumbers : NumberFormat.getInstance(mLocale);
        if (mMessage == null) return to.append(n.format(number));
        mMessage.jbrSetPoundFormat(mNumbers);
        return mMessage.format(new Object[] { Double.valueOf(number) }, to, null);
    }
    public StringBuffer format(Object number, StringBuffer toAppendTo, FieldPosition pos) {
        if (!(number instanceof Number)) throw new IllegalArgumentException("'" + number + "' is not a Number");
        return format(((Number) number).doubleValue(), toAppendTo);
    }
    public Number parse(String text, ParsePosition parsePosition) { throw new UnsupportedOperationException(); }
    public Object parseObject(String source, ParsePosition pos) { throw new UnsupportedOperationException(); }
    public boolean equals(PluralFormat rhs) { return rhs != null && rhs.mLocale.equals(mLocale) && String.valueOf(rhs.mPattern).equals(String.valueOf(mPattern)); }
    @Override public boolean equals(Object o) { return o instanceof PluralFormat && equals((PluralFormat) o); }
    @Override public int hashCode() { return mLocale.hashCode() ^ String.valueOf(mPattern).hashCode(); }
}
