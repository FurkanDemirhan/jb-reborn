/* jbr [compat API 24], hand-written: android.icu RuleBasedCollator over libcore.icu.RuleBasedCollatorICU (ICU4C ucol). */
package android.icu.text;

import java.text.CharacterIterator;
import libcore.icu.RuleBasedCollatorICU;

public class RuleBasedCollator extends Collator {
    // UColAttribute / UColAttributeValue
    private static final int FRENCH = 0, ALTERNATE = 1, CASE_FIRST = 2, CASE_LEVEL = 3, NUMERIC = 7;
    private static final int DEFAULT = -1, OFF = 16, ON = 17, SHIFTED = 20, NON_IGNORABLE = 21, LOWER_FIRST = 24, UPPER_FIRST = 25;

    private RuleBasedCollatorICU mIcu;

    public RuleBasedCollator(String rules) throws Exception { mIcu = new RuleBasedCollatorICU(rules); }
    RuleBasedCollator(RuleBasedCollatorICU icu) { mIcu = icu; }

    public String getRules() { return mIcu.getRules(); }
    public int compare(String a, String b) { return mIcu.compare(a, b); }
    public CollationKey getCollationKey(String source) {
        return source == null ? null : new CollationKey(source, mIcu.getCollationKey(source).toByteArray());
    }

    public void setStrength(int s) {
        if (s != PRIMARY && s != SECONDARY && s != TERTIARY && s != QUATERNARY && s != IDENTICAL) throw new IllegalArgumentException("Incorrect comparison level.");
        checkThawed();
        mIcu.setStrength(s);
    }
    public int getStrength() { return mIcu.getStrength(); }
    /** Also takes java.text's 0/1, which this class accepted before. */
    public void setDecomposition(int d) {
        checkThawed();
        if (d == NO_DECOMPOSITION || d == java.text.Collator.NO_DECOMPOSITION) mIcu.setDecomposition(OFF);
        else if (d == CANONICAL_DECOMPOSITION || d == java.text.Collator.CANONICAL_DECOMPOSITION) mIcu.setDecomposition(ON);
        else throw new IllegalArgumentException("Bad mode: " + d);
    }
    public int getDecomposition() { return mIcu.getDecomposition(); }

    private void set(int attribute, int value) { checkThawed(); mIcu.setAttribute(attribute, value); }
    private boolean is(int attribute, int value) { return mIcu.getAttribute(attribute) == value; }

    public void setStrengthDefault() { set(5, DEFAULT); }
    public void setDecompositionDefault() { set(4, DEFAULT); }
    public void setFrenchCollation(boolean flag) { set(FRENCH, flag ? ON : OFF); }
    public void setFrenchCollationDefault() { set(FRENCH, DEFAULT); }
    public boolean isFrenchCollation() { return is(FRENCH, ON); }
    public void setAlternateHandlingShifted(boolean shifted) { set(ALTERNATE, shifted ? SHIFTED : NON_IGNORABLE); }
    public void setAlternateHandlingDefault() { set(ALTERNATE, DEFAULT); }
    public boolean isAlternateHandlingShifted() { return is(ALTERNATE, SHIFTED); }
    public void setUpperCaseFirst(boolean upperfirst) { set(CASE_FIRST, upperfirst ? UPPER_FIRST : OFF); }
    public void setLowerCaseFirst(boolean lowerfirst) { set(CASE_FIRST, lowerfirst ? LOWER_FIRST : OFF); }
    public void setCaseFirstDefault() { set(CASE_FIRST, DEFAULT); }
    public boolean isUpperCaseFirst() { return is(CASE_FIRST, UPPER_FIRST); }
    public boolean isLowerCaseFirst() { return is(CASE_FIRST, LOWER_FIRST); }
    public void setCaseLevel(boolean flag) { set(CASE_LEVEL, flag ? ON : OFF); }
    public void setCaseLevelDefault() { set(CASE_LEVEL, DEFAULT); }
    public boolean isCaseLevel() { return is(CASE_LEVEL, ON); }
    public void setNumericCollation(boolean flag) { set(NUMERIC, flag ? ON : OFF); }
    public void setNumericCollationDefault() { set(NUMERIC, DEFAULT); }
    public boolean getNumericCollation() { return is(NUMERIC, ON); }

    public CollationElementIterator getCollationElementIterator(String source) {
        return new CollationElementIterator(mIcu.getCollationElementIterator(source));
    }
    public CollationElementIterator getCollationElementIterator(CharacterIterator source) {
        return new CollationElementIterator(mIcu.getCollationElementIterator(source));
    }
    public CollationElementIterator getCollationElementIterator(UCharacterIterator source) {
        return getCollationElementIterator(source.getText());
    }

    public RuleBasedCollator cloneAsThawed() { return (RuleBasedCollator) super.cloneAsThawed(); }
    @Override public Object clone() {
        RuleBasedCollator copy = (RuleBasedCollator) super.clone();
        copy.mIcu = (RuleBasedCollatorICU) mIcu.clone();
        return copy;
    }
    @Override public boolean equals(Object o) {
        return o instanceof RuleBasedCollator && ((RuleBasedCollator) o).getStrength() == getStrength()
                && ((RuleBasedCollator) o).getDecomposition() == getDecomposition() && ((RuleBasedCollator) o).getRules().equals(getRules());
    }
    @Override public int hashCode() { return getRules().hashCode(); }

    // ---- jbr [compat API 24]: what the UCollator itself can answer ----
    /** The UCollator of the libcore peer. */
    long jbrAddress() {
        try {
            java.lang.reflect.Field f = RuleBasedCollatorICU.class.getDeclaredField("address");
            f.setAccessible(true);
            return f.getLong(mIcu);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
    private static android.icu.util.VersionInfo version(int v) {
        return android.icu.util.VersionInfo.getInstance(v >>> 24, v >> 16 & 255, v >> 8 & 255, v & 255);
    }
    @Override public android.icu.util.VersionInfo getVersion() { return version(android.icu.impl.IcuNative.collatorVersion(jbrAddress(), false)); }
    @Override public android.icu.util.VersionInfo getUCAVersion() { return version(android.icu.impl.IcuNative.collatorVersion(jbrAddress(), true)); }
    @Override public int getVariableTop() { return android.icu.impl.IcuNative.collatorVariableTop(jbrAddress()); }
    @Override public int[] getReorderCodes() { return android.icu.impl.IcuNative.collatorReorderCodes(jbrAddress()); }
    @Override public void setReorderCodes(int... order) {
        checkThawed();
        android.icu.impl.IcuNative.collatorSetReorderCodes(jbrAddress(), order);
    }
    @Override public UnicodeSet getTailoredSet() { return new UnicodeSet(android.icu.impl.IcuNative.collatorTailoredSet(jbrAddress())); }
    public void getContractionsAndExpansions(UnicodeSet contractions, UnicodeSet expansions, boolean addPrefixes) throws Exception {
        String[] sets = android.icu.impl.IcuNative.collatorContractions(jbrAddress(), addPrefixes);
        if (contractions != null) contractions.clear().addAll(new UnicodeSet(sets[0]));
        if (expansions != null) expansions.clear().addAll(new UnicodeSet(sets[1]));
    }
}
