/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.FieldPosition;
import java.text.ParsePosition;

/**
 * jbr [compat API 24], hand-written: android.icu DecimalFormat over java.text.DecimalFormat.
 * Significant digits, rounding increment, scientific notation and padding are applied here; java.text does the rest.
 */
public class DecimalFormat extends NumberFormat {
    private static final long serialVersionUID = 1L;
    public static final int PAD_BEFORE_PREFIX = 0, PAD_AFTER_PREFIX = 1, PAD_BEFORE_SUFFIX = 2, PAD_AFTER_SUFFIX = 3;

    private boolean mSignificant, mScientific, mExponentSign, mPointRequired;
    private int mMinSignificant = 1, mMaxSignificant = 6, mWidth, mPadPosition;
    private byte mMinExponent = 1;
    private char mPad = ' ', mPlus = '+';
    private BigDecimal mIncrement;
    private MathContext mMathContext;

    public DecimalFormat() { super(new java.text.DecimalFormat()); }
    public DecimalFormat(String pattern) {
        super(new java.text.DecimalFormat(pattern));
        mSecondary = secondaryOf(pattern);
    }
    public DecimalFormat(String pattern, DecimalFormatSymbols symbols) {
        super(new java.text.DecimalFormat(pattern, symbols.mSyms));
        mPlus = symbols.getPlusSign();
        mSecondary = secondaryOf(pattern);
        monetaryGrouping(symbols);
    }
    DecimalFormat(java.text.DecimalFormat f) { super(f); }
    private java.text.DecimalFormat df() { return (java.text.DecimalFormat) mFmt; }

    @Override public StringBuffer format(Object o, StringBuffer to, FieldPosition pos) {
        if (mSecondary <= 0 || !df().isGroupingUsed() || df().getGroupingSize() <= 0) return formatUngrouped(o, to, pos);
        // jbr [compat API 24]: java.text has one grouping size, so group by hand (Indian style 12,34,567)
        int start = to.length();
        df().setGroupingUsed(false);
        try {
            formatUngrouped(o, to, pos);
        } finally {
            df().setGroupingUsed(true);
        }
        int i = start;
        while (i < to.length() && !Character.isDigit(to.charAt(i))) i++;
        int end = i;
        while (end < to.length() && Character.isDigit(to.charAt(end))) end++;
        char group = df().getDecimalFormatSymbols().getGroupingSeparator();
        int added = 0;
        for (int at = end - df().getGroupingSize(); at > i; at -= mSecondary) {
            to.insert(at, group);
            added++;
        }
        if (pos.getEndIndex() >= end) pos.setEndIndex(pos.getEndIndex() + added);
        return to;
    }

    private StringBuffer formatUngrouped(Object o, StringBuffer to, FieldPosition pos) {
        if (o instanceof android.icu.math.BigDecimal) o = ((android.icu.math.BigDecimal) o).toBigDecimal();
        if (!(mSignificant || mScientific || mIncrement != null || mMathContext != null || mWidth > 0 || mExponentSign) || !(o instanceof Number)) {
            return super.format(o, to, pos);
        }
        double d = ((Number) o).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) return super.format(o, to, pos);
        java.text.DecimalFormat f = (java.text.DecimalFormat) df().clone();
        BigDecimal v = o instanceof BigDecimal ? (BigDecimal) o
                : o instanceof java.math.BigInteger ? new BigDecimal((java.math.BigInteger) o)
                : o instanceof Double || o instanceof Float ? BigDecimal.valueOf(d) : BigDecimal.valueOf(((Number) o).longValue());
        v = v.multiply(BigDecimal.valueOf(f.getMultiplier()));
        java.math.RoundingMode mode = f.getRoundingMode();
        if (mMathContext != null) v = v.round(mMathContext);
        if (mIncrement != null) {
            v = v.divide(mIncrement, 0, mode).multiply(mIncrement);
            int scale = Math.max(0, mIncrement.stripTrailingZeros().scale());
            f.setMaximumFractionDigits(Math.max(f.getMaximumFractionDigits(), scale));
            f.setMinimumFractionDigits(Math.max(f.getMinimumFractionDigits(), scale));
        }
        if (mSignificant) v = v.round(new MathContext(mMaxSignificant, mode));
        if (mScientific) {
            f.applyPattern(scientificPattern(f));
            f.setPositivePrefix(df().getPositivePrefix());
            f.setNegativePrefix(df().getNegativePrefix());
            f.setPositiveSuffix(df().getPositiveSuffix());
            f.setNegativeSuffix(df().getNegativeSuffix());
            f.setRoundingMode(mode);
        } else if (mSignificant) {
            int integerDigits = v.signum() == 0 ? 1 : v.precision() - v.scale();
            int min = Math.max(0, mMinSignificant - integerDigits);
            f.setMaximumFractionDigits(Math.max(min, v.stripTrailingZeros().scale()));
            f.setMinimumFractionDigits(min);
        }
        f.setMultiplier(1);
        int start = to.length();
        jbrFormat(f, v, to, pos);
        if (mExponentSign) {
            String e = f.getDecimalFormatSymbols().getExponentSeparator();
            int i = to.indexOf(e, start);
            if (i >= 0 && i + e.length() < to.length() && Character.isDigit(to.charAt(i + e.length()))) to.insert(i + e.length(), mPlus);
        }
        int fill = mWidth - (to.length() - start);
        if (fill > 0) {
            int at = mPadPosition == PAD_BEFORE_PREFIX ? start
                    : mPadPosition == PAD_AFTER_PREFIX ? start + (v.signum() < 0 ? f.getNegativePrefix() : f.getPositivePrefix()).length()
                    : mPadPosition == PAD_BEFORE_SUFFIX ? to.length() - (v.signum() < 0 ? f.getNegativeSuffix() : f.getPositiveSuffix()).length()
                    : to.length();
            while (fill-- > 0) to.insert(at, mPad);
        }
        return to;
    }

    private String scientificPattern(java.text.DecimalFormat f) {
        int min = mSignificant ? mMinSignificant - 1 : f.getMinimumFractionDigits();
        int max = mSignificant ? mMaxSignificant - 1 : f.getMaximumFractionDigits();
        StringBuilder p = new StringBuilder("0.");
        for (int i = 0; i < Math.min(max, 30); i++) p.append(i < min ? '0' : '#');
        p.append('E');
        for (int i = 0; i < mMinExponent; i++) p.append('0');
        return p.toString();
    }

    @Override public Object parseObject(String s, ParsePosition pos) {
        int start = pos.getIndex();
        Object n = super.parseObject(s, pos);
        if (n != null && mPointRequired) {
            boolean wanted = df().toPattern().indexOf('.') >= 0;
            boolean found = s.substring(start, pos.getIndex()).indexOf(df().getDecimalFormatSymbols().getDecimalSeparator()) >= 0;
            if (wanted != found) {
                pos.setErrorIndex(start);
                pos.setIndex(start);
                return null;
            }
        }
        return n;
    }

    public void applyPattern(String pattern) {
        df().applyPattern(pattern);
        mSecondary = secondaryOf(pattern);
    }
    public void applyLocalizedPattern(String pattern) { df().applyLocalizedPattern(pattern); }
    public String toPattern() { return df().toPattern(); }
    public String toLocalizedPattern() { return df().toLocalizedPattern(); }
    public void setPositivePrefix(String s) { df().setPositivePrefix(s); }
    public void setNegativePrefix(String s) { df().setNegativePrefix(s); }
    public void setPositiveSuffix(String s) { df().setPositiveSuffix(s); }
    public void setNegativeSuffix(String s) { df().setNegativeSuffix(s); }
    public String getPositivePrefix() { return df().getPositivePrefix(); }
    public String getNegativePrefix() { return df().getNegativePrefix(); }
    public String getPositiveSuffix() { return df().getPositiveSuffix(); }
    public String getNegativeSuffix() { return df().getNegativeSuffix(); }
    public void setDecimalSeparatorAlwaysShown(boolean b) { df().setDecimalSeparatorAlwaysShown(b); }
    public boolean isDecimalSeparatorAlwaysShown() { return df().isDecimalSeparatorAlwaysShown(); }
    public void setMultiplier(int m) { df().setMultiplier(m); }
    public int getMultiplier() { return df().getMultiplier(); }
    public void setGroupingSize(int n) { df().setGroupingSize(n); }
    public int getGroupingSize() { return df().getGroupingSize(); }
    public void setParseBigDecimal(boolean b) { df().setParseBigDecimal(b); }
    public boolean isParseBigDecimal() { return df().isParseBigDecimal(); }
    public void setCurrency(android.icu.util.Currency currency) { df().setCurrency(currency.toJavaCurrency()); }
    public void setDecimalFormatSymbols(DecimalFormatSymbols s) {
        df().setDecimalFormatSymbols(s.mSyms);
        mPlus = s.getPlusSign();
        monetaryGrouping(s);
    }
    public DecimalFormatSymbols getDecimalFormatSymbols() {
        DecimalFormatSymbols s = new DecimalFormatSymbols(df().getDecimalFormatSymbols());
        s.setPlusSign(mPlus);
        return s;
    }

    public boolean areSignificantDigitsUsed() { return mSignificant; }
    public void setSignificantDigitsUsed(boolean useSignificantDigits) { mSignificant = useSignificantDigits; }
    public int getMinimumSignificantDigits() { return mMinSignificant; }
    public int getMaximumSignificantDigits() { return mMaxSignificant; }
    public void setMinimumSignificantDigits(int min) {
        mMinSignificant = Math.max(1, min);
        mMaxSignificant = Math.max(mMaxSignificant, mMinSignificant);
        mSignificant = true;
    }
    public void setMaximumSignificantDigits(int max) {
        mMaxSignificant = Math.max(1, max);
        mMinSignificant = Math.min(mMinSignificant, mMaxSignificant);
        mSignificant = true;
    }

    public boolean isScientificNotation() { return mScientific || df().toPattern().indexOf('E') >= 0; }
    public void setScientificNotation(boolean useScientificNotation) {
        mScientific = useScientificNotation;
        if (!useScientificNotation && df().toPattern().indexOf('E') >= 0) df().applyPattern("#0.###");
    }
    public byte getMinimumExponentDigits() { return mMinExponent; }
    public void setMinimumExponentDigits(byte minExpDig) {
        if (minExpDig < 1) throw new IllegalArgumentException("Exponent digits must be >= 1");
        mMinExponent = minExpDig;
    }
    public boolean isExponentSignAlwaysShown() { return mExponentSign; }
    public void setExponentSignAlwaysShown(boolean expSignAlways) { mExponentSign = expSignAlways; }

    public BigDecimal getRoundingIncrement() { return mIncrement; }
    public void setRoundingIncrement(BigDecimal increment) { mIncrement = increment == null || increment.signum() <= 0 ? null : increment; }
    public void setRoundingIncrement(double increment) { setRoundingIncrement(increment > 0 ? BigDecimal.valueOf(increment) : null); }
    public MathContext getMathContext() { return mMathContext != null ? mMathContext : new MathContext(0, df().getRoundingMode()); }
    public void setMathContext(MathContext mathContext) {
        df().setRoundingMode(mathContext.getRoundingMode());
        mMathContext = mathContext.getPrecision() == 0 ? null : mathContext;
    }

    public int getFormatWidth() { return mWidth; }
    public void setFormatWidth(int width) { mWidth = width; }
    public char getPadCharacter() { return mPad; }
    public void setPadCharacter(char padChar) { mPad = padChar; }
    public int getPadPosition() { return mPadPosition; }
    public void setPadPosition(int padPos) {
        if (padPos < PAD_BEFORE_PREFIX || padPos > PAD_AFTER_SUFFIX) throw new IllegalArgumentException("Illegal pad position");
        mPadPosition = padPos;
    }

    public boolean isDecimalPatternMatchRequired() { return mPointRequired; }
    public void setDecimalPatternMatchRequired(boolean value) { mPointRequired = value; }

    // ---- jbr [compat API 24] ----
    private int mSecondary;

    private static int secondaryOf(String pattern) {
        int stop = 0;
        boolean quoted = false;
        while (stop < pattern.length()) {
            char c = pattern.charAt(stop);
            if (c == '\'') quoted = !quoted;
            else if (!quoted && (c == ';' || c == '.' || c == 'E')) break;
            stop++;
        }
        int last = pattern.lastIndexOf(',', stop - 1);
        int previous = last > 0 ? pattern.lastIndexOf(',', last - 1) : -1;
        return previous < 0 ? 0 : last - previous - 1;
    }

    private void monetaryGrouping(DecimalFormatSymbols s) {
        if (s.mMonetaryGrouping != null && df().toPattern().indexOf('\u00a4') >= 0) {
            java.text.DecimalFormatSymbols j = df().getDecimalFormatSymbols();
            j.setGroupingSeparator(s.mMonetaryGrouping.charAt(0));
            df().setDecimalFormatSymbols(j);
        }
    }

    @Override int jbrSecondaryGrouping() { return mSecondary; }
    public int getSecondaryGroupingSize() { return mSecondary; }
    public void setSecondaryGroupingSize(int width) { mSecondary = Math.max(0, width); }

    public android.icu.util.Currency.CurrencyUsage getCurrencyUsage() { return android.icu.util.Currency.CurrencyUsage.STANDARD; }

    private int mMathForm = android.icu.math.MathContext.SCIENTIFIC;
    public android.icu.math.MathContext getMathContextICU() {
        MathContext mc = getMathContext();
        return new android.icu.math.MathContext(mc.getPrecision(), mMathForm, false, mc.getRoundingMode().ordinal());
    }
    public void setMathContextICU(android.icu.math.MathContext mathContextICU) {
        mMathForm = mathContextICU.getForm();
        setMathContext(new MathContext(mathContextICU.getDigits(), mathContextICU.getLostDigits()
                ? java.math.RoundingMode.UNNECESSARY : java.math.RoundingMode.valueOf(mathContextICU.getRoundingMode())));
    }
    /** As Android 10: fixed, and the setter does nothing. */
    public int getParseMaxDigits() { return 1000; }
    public void setParseMaxDigits(int maxDigits) { }
}
