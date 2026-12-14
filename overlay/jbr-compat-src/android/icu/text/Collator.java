/*
 * jbr [compat API 24], hand-written: android.icu.text.Collator over java.text.Collator.
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Comparator;
import java.util.Locale;

public class Collator implements Comparator<Object>, Cloneable {
    public static final int PRIMARY = java.text.Collator.PRIMARY, SECONDARY = java.text.Collator.SECONDARY,
            TERTIARY = java.text.Collator.TERTIARY, QUATERNARY = 3, IDENTICAL = 15;   // ICU values; java.text has PRIMARY 0..IDENTICAL 3
    public static final int NO_DECOMPOSITION = java.text.Collator.NO_DECOMPOSITION, CANONICAL_DECOMPOSITION = java.text.Collator.CANONICAL_DECOMPOSITION;

    final java.text.Collator mC;
    private final Locale mLocale;

    /** jbr [compat API 24]: package-private ctor so RuleBasedCollator can subclass. */
    Collator(java.text.Collator c, Locale l) { mC = c; mLocale = l; }

    /** jbr [compat API 24]: java.text's locales. */
    public static Locale[] getAvailableLocales() { return java.text.Collator.getAvailableLocales(); }

    public static Collator getInstance() { return getInstance(Locale.getDefault()); }
    public static Collator getInstance(Locale l) { return new Collator(java.text.Collator.getInstance(l), l); }
    public static Collator getInstance(ULocale l) { return getInstance(l.toLocale()); }

    public int compare(String a, String b) { return mC.compare(a, b); }
    public int compare(Object a, Object b) { return mC.compare((String) a, (String) b); }
    public boolean equals(String a, String b) { return mC.equals(a, b); }
    private int mStrength = TERTIARY;
    public void setStrength(int s) {
        if (s != PRIMARY && s != SECONDARY && s != TERTIARY && s != QUATERNARY && s != IDENTICAL) throw new IllegalArgumentException("Incorrect comparison level.");
        mStrength = s;
        mC.setStrength(s == PRIMARY ? java.text.Collator.PRIMARY : s == SECONDARY ? java.text.Collator.SECONDARY : s == TERTIARY ? java.text.Collator.TERTIARY : java.text.Collator.IDENTICAL);
    }
    public int getStrength() { return mStrength; }
    public void setDecomposition(int d) { mC.setDecomposition(d); }
    public int getDecomposition() { return mC.getDecomposition(); }
    @Override public Object clone() { return new Collator((java.text.Collator) mC.clone(), mLocale); }
}
