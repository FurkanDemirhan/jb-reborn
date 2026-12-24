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
public class NumberFormat extends UFormat {
    private static final long serialVersionUID = 1L;
    public static final int NUMBERSTYLE = 0, CURRENCYSTYLE = 1, PERCENTSTYLE = 2, INTEGERSTYLE = 4;
    java.text.NumberFormat mFmt;
    private DisplayContext mContext = DisplayContext.CAPITALIZATION_NONE;
    NumberFormat(java.text.NumberFormat f) { mFmt = f; }

    /** Like Android 10, decimal formats are android.icu.text.DecimalFormat instances (apps cast them). */
    static NumberFormat wrap(java.text.NumberFormat f) {
        return f instanceof java.text.DecimalFormat ? new DecimalFormat((java.text.DecimalFormat) f) : new NumberFormat(f);
    }

    public static class Field extends java.text.Format.Field {
        private static final long serialVersionUID = 1L;
        private static final java.util.ArrayList<Field> ALL = new java.util.ArrayList<Field>();
        private final transient java.text.NumberFormat.Field mJava;

        protected Field(String fieldName) {
            super(fieldName);
            mJava = null;
        }
        private Field(String fieldName, java.text.NumberFormat.Field java) {
            super(fieldName);
            mJava = java;
            ALL.add(this);
        }
        public static final Field SIGN = new Field("sign", java.text.NumberFormat.Field.SIGN);
        public static final Field INTEGER = new Field("integer", java.text.NumberFormat.Field.INTEGER);
        public static final Field FRACTION = new Field("fraction", java.text.NumberFormat.Field.FRACTION);
        public static final Field EXPONENT = new Field("exponent", java.text.NumberFormat.Field.EXPONENT);
        public static final Field EXPONENT_SIGN = new Field("exponent sign", java.text.NumberFormat.Field.EXPONENT_SIGN);
        public static final Field EXPONENT_SYMBOL = new Field("exponent symbol", java.text.NumberFormat.Field.EXPONENT_SYMBOL);
        public static final Field DECIMAL_SEPARATOR = new Field("decimal separator", java.text.NumberFormat.Field.DECIMAL_SEPARATOR);
        public static final Field GROUPING_SEPARATOR = new Field("grouping separator", java.text.NumberFormat.Field.GROUPING_SEPARATOR);
        public static final Field PERCENT = new Field("percent", java.text.NumberFormat.Field.PERCENT);
        public static final Field PERMILLE = new Field("permille", java.text.NumberFormat.Field.PERMILLE);
        public static final Field CURRENCY = new Field("currency", java.text.NumberFormat.Field.CURRENCY);

        @Override protected Object readResolve() throws java.io.InvalidObjectException {
            for (Field f : ALL) if (f.getName().equals(getName())) return f;
            throw new java.io.InvalidObjectException("unknown attribute name");
        }
    }

    public static NumberFormat getInstance() { return wrap(java.text.NumberFormat.getInstance()); }
    public static NumberFormat getInstance(Locale l) { return wrap(java.text.NumberFormat.getInstance(l)); }
    public static NumberFormat getInstance(ULocale l) { return getInstance(l.toLocale()); }
    public static NumberFormat getNumberInstance() { return getInstance(); }
    public static NumberFormat getNumberInstance(Locale l) { return getInstance(l); }
    public static NumberFormat getIntegerInstance() { return wrap(java.text.NumberFormat.getIntegerInstance()); }
    public static NumberFormat getIntegerInstance(Locale l) { return wrap(java.text.NumberFormat.getIntegerInstance(l)); }
    public static NumberFormat getPercentInstance() { return wrap(java.text.NumberFormat.getPercentInstance()); }
    public static NumberFormat getPercentInstance(Locale l) { return wrap(java.text.NumberFormat.getPercentInstance(l)); }
    public static NumberFormat getCurrencyInstance() { return wrap(java.text.NumberFormat.getCurrencyInstance()); }
    public static NumberFormat getCurrencyInstance(Locale l) { return wrap(java.text.NumberFormat.getCurrencyInstance(l)); }

    // through format(Object, ...) so that subclasses (CompactDecimalFormat) are honoured
    public final String format(double n) { return format(Double.valueOf(n), new StringBuffer(), new FieldPosition(0)).toString(); }
    public final String format(long n) { return format(Long.valueOf(n), new StringBuffer(), new FieldPosition(0)).toString(); }
    @Override public StringBuffer format(Object o, StringBuffer to, FieldPosition pos) { return jbrFormat(mFmt, o, to, pos); }

    final StringBuffer jbrFormat(java.text.NumberFormat fmt, Object o, StringBuffer to, FieldPosition pos) {
        if (o instanceof android.icu.math.BigDecimal) o = ((android.icu.math.BigDecimal) o).toBigDecimal();   // jbr: no double detour
        int start = to.length();
        java.text.Format.Field wanted = pos.getFieldAttribute();
        if (wanted instanceof Field && ((Field) wanted).mJava != null) {
            FieldPosition p = new FieldPosition(((Field) wanted).mJava);
            fmt.format(o, to, p);
            pos.setBeginIndex(p.getBeginIndex());
            pos.setEndIndex(p.getEndIndex());
        } else {
            fmt.format(o, to, pos);
        }
        DisplayContext.capitalize(mContext, to, start);
        return to;
    }
    @Override public Object parseObject(String s, ParsePosition pos) {
        int start = pos.getIndex();
        Object n = mFmt.parseObject(s, pos);
        if (n != null && mParseStrict && !isStrict(s.substring(start, pos.getIndex()))) {
            pos.setIndex(start);
            pos.setErrorIndex(start);
            return null;
        }
        return n;
    }

    // jbr [compat API 24]: strict parsing = no leading space, grouping separators only where formatting would put them
    private boolean mParseStrict;
    public boolean isParseStrict() { return mParseStrict; }
    public void setParseStrict(boolean value) { mParseStrict = value; }
    /** The second group from the right, 0 when it is the same as the first. */
    int jbrSecondaryGrouping() { return 0; }

    private boolean isStrict(String text) {
        if (text.length() == 0 || Character.isWhitespace(text.charAt(0))) return false;
        if (!(mFmt instanceof java.text.DecimalFormat)) return true;
        java.text.DecimalFormat f = (java.text.DecimalFormat) mFmt;
        char group = f.getDecimalFormatSymbols().getGroupingSeparator();
        int primary = f.getGroupingSize();
        int secondary = jbrSecondaryGrouping() > 0 ? jbrSecondaryGrouping() : primary;
        int i = 0;
        while (i < text.length() && !Character.isDigit(text.charAt(i))) i++;
        int end = i;
        while (end < text.length() && (Character.isDigit(text.charAt(end)) || text.charAt(end) == group)) end++;
        String integer = text.substring(i, end);
        if (integer.indexOf(group) < 0) return true;
        if (!f.isGroupingUsed() || primary <= 0) return false;
        String[] parts = integer.split(java.util.regex.Pattern.quote(String.valueOf(group)), -1);
        for (int p = 0; p < parts.length; p++) {
            int length = parts[p].length();
            if (p == 0 ? length < 1 || length > secondary || parts[p].charAt(0) == '0'
                    : length != (p == parts.length - 1 ? primary : secondary)) {
                return false;
            }
        }
        return true;
    }
    public Number parse(String s) throws java.text.ParseException { return (Number) parseObject(s); }
    public Number parse(String s, ParsePosition pos) { return (Number) parseObject(s, pos); }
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

    public static NumberFormat getScientificInstance() { return getScientificInstance(Locale.getDefault()); }
    public static NumberFormat getScientificInstance(ULocale l) { return getScientificInstance(l.toLocale()); }
    public static NumberFormat getScientificInstance(Locale l) {
        return new DecimalFormat(new java.text.DecimalFormat("0.######E0", new java.text.DecimalFormatSymbols(l)));
    }
    public static Locale[] getAvailableLocales() { return java.text.NumberFormat.getAvailableLocales(); }

    protected static String getPattern(ULocale forLocale, int choice) {
        NumberFormat f = choice == CURRENCYSTYLE ? getCurrencyInstance(forLocale.toLocale()) : choice == PERCENTSTYLE ? getPercentInstance(forLocale.toLocale())
                : choice == INTEGERSTYLE ? getIntegerInstance(forLocale.toLocale()) : getInstance(forLocale.toLocale());
        return ((DecimalFormat) f).toPattern();
    }

    public void setContext(DisplayContext context) { if (context.type() == DisplayContext.Type.CAPITALIZATION) mContext = context; }
    public DisplayContext getContext(DisplayContext.Type type) {
        return type == DisplayContext.Type.CAPITALIZATION ? mContext : DisplayContext.CAPITALIZATION_NONE;   // as Android 10
    }
    public Currency getCurrency() { return Currency.fromJavaCurrency(mFmt.getCurrency()); }
    public android.icu.util.CurrencyAmount parseCurrency(CharSequence text, ParsePosition pos) {
        java.util.Currency c = mFmt.getCurrency();
        Object n = parseObject(text.toString(), pos);
        return n == null || c == null ? null : new android.icu.util.CurrencyAmount((Number) n, Currency.fromJavaCurrency(c));
    }
    public int getMaximumIntegerDigits() { return mFmt.getMaximumIntegerDigits(); }
    public int getMinimumIntegerDigits() { return mFmt.getMinimumIntegerDigits(); }
    public int getRoundingMode() { return mFmt.getRoundingMode().ordinal(); }
    public boolean isParseIntegerOnly() { return mFmt.isParseIntegerOnly(); }
    @Override public Object clone() {
        NumberFormat copy = (NumberFormat) super.clone();
        copy.mFmt = (java.text.NumberFormat) mFmt.clone();
        return copy;
    }
    @Override public boolean equals(Object o) { return o instanceof NumberFormat && o.getClass() == getClass() && ((NumberFormat) o).mFmt.equals(mFmt); }
    @Override public int hashCode() { return mFmt.hashCode(); }

    // jbr [compat API 21-29]: constants, Android 10 values
    public static final int ACCOUNTINGCURRENCYSTYLE = 7;
    public static final int CASHCURRENCYSTYLE = 8;
    public static final int FRACTION_FIELD = 1;
    public static final int INTEGER_FIELD = 0;
    public static final int ISOCURRENCYSTYLE = 5;
    public static final int PLURALCURRENCYSTYLE = 6;
    public static final int SCIENTIFICSTYLE = 3;
    public static final int STANDARDCURRENCYSTYLE = 9;
}
