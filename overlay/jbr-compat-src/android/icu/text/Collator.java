/*
 * jbr [compat API 24], hand-written: android.icu.text.Collator; the only implementation is RuleBasedCollator (system ICU4C).
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Comparator;
import java.util.Locale;

public abstract class Collator implements Comparator<Object>, android.icu.util.Freezable<Collator> {
    // ICU values (java.text has PRIMARY 0..IDENTICAL 3)
    public static final int PRIMARY = 0, SECONDARY = 1, TERTIARY = 2, QUATERNARY = 3, IDENTICAL = 15;
    public static final int FULL_DECOMPOSITION = 15, NO_DECOMPOSITION = 16, CANONICAL_DECOMPOSITION = 17;

    private boolean mFrozen;

    Collator() { }

    public static Locale[] getAvailableLocales() { return java.text.Collator.getAvailableLocales(); }
    public static final ULocale[] getAvailableULocales() {
        Locale[] l = getAvailableLocales();
        ULocale[] r = new ULocale[l.length];
        for (int i = 0; i < l.length; i++) r[i] = ULocale.forLocale(l[i]);
        return r;
    }
    public static final String[] getKeywords() { return new String[] { "collation" }; }

    public static Collator getInstance() { return getInstance(Locale.getDefault()); }
    public static Collator getInstance(Locale l) { return new RuleBasedCollator(new libcore.icu.RuleBasedCollatorICU(l)); }
    public static Collator getInstance(ULocale l) { return getInstance(l.toLocale()); }

    public static String getDisplayName(Locale objectLocale, Locale displayLocale) { return objectLocale.getDisplayName(displayLocale); }
    public static String getDisplayName(ULocale objectLocale, ULocale displayLocale) { return getDisplayName(objectLocale.toLocale(), displayLocale.toLocale()); }
    public static String getDisplayName(Locale objectLocale) { return getDisplayName(objectLocale, Locale.getDefault()); }
    public static String getDisplayName(ULocale objectLocale) { return getDisplayName(objectLocale.toLocale()); }

    public abstract int compare(String source, String target);
    public int compare(Object a, Object b) { return compare(((CharSequence) a).toString(), ((CharSequence) b).toString()); }
    public boolean equals(String source, String target) { return compare(source, target) == 0; }

    public abstract CollationKey getCollationKey(String source);
    public abstract void setStrength(int newStrength);
    public abstract int getStrength();
    public abstract void setDecomposition(int decomposition);
    public abstract int getDecomposition();

    void checkThawed() { if (mFrozen) throw new UnsupportedOperationException("Attempt to modify frozen object"); }
    public boolean isFrozen() { return mFrozen; }
    public Collator freeze() { mFrozen = true; return this; }
    public Collator cloneAsThawed() {
        Collator c = (Collator) clone();
        c.mFrozen = false;
        return c;
    }
    // no throws clause: callers of the previous compat class do not catch CloneNotSupportedException
    @Override public Object clone() {
        try {
            return super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    // ---- jbr [compat API 24]: reordering, versions and keyword queries from the system ICU4C ----
    public static interface ReorderCodes {
        int DEFAULT = -1, NONE = android.icu.lang.UScript.UNKNOWN, OTHERS = android.icu.lang.UScript.UNKNOWN,
                SPACE = 0x1000, FIRST = SPACE, PUNCTUATION = 0x1001, SYMBOL = 0x1002, CURRENCY = 0x1003, DIGIT = 0x1004;
    }

    /** Punctuation is the ICU default and nothing here can change it. */
    public int getMaxVariable() { return ReorderCodes.PUNCTUATION; }
    public int[] getReorderCodes() { throw new UnsupportedOperationException("Needs to be implemented by the subclass."); }
    public void setReorderCodes(int... order) { throw new UnsupportedOperationException("Needs to be implemented by the subclass."); }
    public android.icu.util.VersionInfo getVersion() { throw new UnsupportedOperationException("Needs to be implemented by the subclass."); }
    public android.icu.util.VersionInfo getUCAVersion() { throw new UnsupportedOperationException("Needs to be implemented by the subclass."); }
    public int getVariableTop() { throw new UnsupportedOperationException("Needs to be implemented by the subclass."); }
    public UnicodeSet getTailoredSet() { return new UnicodeSet(0, 0x10ffff); }

    public static int[] getEquivalentReorderCodes(int reorderCode) {
        return android.icu.impl.IcuNative.equivalentReorderCodes(reorderCode);
    }
    public static final String[] getKeywordValues(String keyword) {
        if (!"collation".equals(keyword)) throw new IllegalArgumentException("Invalid keyword: " + keyword);
        return android.icu.impl.IcuNative.collationKeywordValues(null, false);
    }
    public static final String[] getKeywordValuesForLocale(String key, ULocale locale, boolean commonlyUsed) {
        if (!"collation".equals(key)) throw new IllegalArgumentException("Invalid keyword: " + key);
        return android.icu.impl.IcuNative.collationKeywordValues(locale.toString(), commonlyUsed);
    }
    public static final ULocale getFunctionalEquivalent(String keyword, ULocale locID, boolean[] isAvailable) {
        return new ULocale(android.icu.impl.IcuNative.collationEquivalent(keyword, locID.toString(), isAvailable));
    }
    public static final ULocale getFunctionalEquivalent(String keyword, ULocale locID) {
        return getFunctionalEquivalent(keyword, locID, null);
    }
}
