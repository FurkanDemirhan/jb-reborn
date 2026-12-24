/*
 * jbr [compat API 24], hand-written: android.icu.text.BreakIterator over java.text.BreakIterator.
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.text.CharacterIterator;
import java.text.StringCharacterIterator;
import java.util.Locale;

public class BreakIterator implements Cloneable {
    /** jbr [compat API 24]: java.text's locales (ICU's are java.util.Locale in Android 10 too). */
    public static Locale[] getAvailableLocales() { return java.text.BreakIterator.getAvailableLocales(); }
    public static final int DONE = java.text.BreakIterator.DONE;
    public static final int KIND_CHARACTER = 0, KIND_WORD = 1, KIND_LINE = 2, KIND_SENTENCE = 3, KIND_TITLE = 4;

    private final java.text.BreakIterator mBi;

    private final int mKind;
    private final Locale mLocale;
    private long mStatus;

    private BreakIterator(java.text.BreakIterator bi, int kind, Locale locale) {
        mBi = bi;
        mKind = kind;
        mLocale = locale;
    }

    public static BreakIterator getWordInstance() { return new BreakIterator(java.text.BreakIterator.getWordInstance(), 1, Locale.getDefault()); }
    public static BreakIterator getWordInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getWordInstance(l), 1, l); }
    public static BreakIterator getWordInstance(ULocale l) { return getWordInstance(l.toLocale()); }
    public static BreakIterator getLineInstance() { return new BreakIterator(java.text.BreakIterator.getLineInstance(), 2, Locale.getDefault()); }
    public static BreakIterator getLineInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getLineInstance(l), 2, l); }
    public static BreakIterator getLineInstance(ULocale l) { return getLineInstance(l.toLocale()); }
    public static BreakIterator getCharacterInstance() { return new BreakIterator(java.text.BreakIterator.getCharacterInstance(), 0, Locale.getDefault()); }
    public static BreakIterator getCharacterInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getCharacterInstance(l), 0, l); }
    public static BreakIterator getCharacterInstance(ULocale l) { return getCharacterInstance(l.toLocale()); }
    public static BreakIterator getSentenceInstance() { return new BreakIterator(java.text.BreakIterator.getSentenceInstance(), 3, Locale.getDefault()); }
    public static BreakIterator getSentenceInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getSentenceInstance(l), 3, l); }
    public static BreakIterator getSentenceInstance(ULocale l) { return getSentenceInstance(l.toLocale()); }
    public static BreakIterator getTitleInstance() { return getWordInstance(); }
    public static BreakIterator getTitleInstance(Locale l) { return getWordInstance(l); }
    public static BreakIterator getTitleInstance(ULocale l) { return getWordInstance(l); }

    public void setText(CharSequence text) { mBi.setText(text.toString()); textChanged(); }
    public void setText(String text) { mBi.setText(text); textChanged(); }
    public void setText(CharacterIterator it) { mBi.setText(it); textChanged(); }
    public CharacterIterator getText() { return mBi.getText(); }
    public int first() { return mBi.first(); }
    public int last() { return mBi.last(); }
    public int next() { return mBi.next(); }
    public int next(int n) { return mBi.next(n); }
    public int previous() { return mBi.previous(); }
    public int following(int offset) { return mBi.following(offset); }
    public int preceding(int offset) { return mBi.preceding(offset); }
    public boolean isBoundary(int offset) { return mBi.isBoundary(offset); }
    public int current() { return mBi.current(); }
    // jbr [compat API 24]: rule status from a second ICU4C iterator over the same text (java.text does not expose it)
    public static final int WORD_NONE = 0, WORD_NONE_LIMIT = 100, WORD_NUMBER = 100, WORD_NUMBER_LIMIT = 200, WORD_LETTER = 200,
            WORD_LETTER_LIMIT = 300, WORD_KANA = 300, WORD_KANA_LIMIT = 400, WORD_IDEO = 400, WORD_IDEO_LIMIT = 500;

    public int getRuleStatus() {
        int[] vec = status();
        return vec.length == 0 ? 0 : vec[vec.length - 1];
    }
    public int getRuleStatusVec(int[] fillInArray) {
        int[] vec = status();
        if (fillInArray != null) System.arraycopy(vec, 0, fillInArray, 0, Math.min(vec.length, fillInArray.length));
        return vec.length;
    }
    private int[] status() {
        CharacterIterator it = mBi.getText();
        if (mStatus == 0) {
            int index = it.getIndex();
            int n = it.getEndIndex() - it.getBeginIndex();
            StringBuilder sb = new StringBuilder(n);
            for (char c = it.first(); sb.length() < n; c = it.next()) sb.append(c);
            it.setIndex(index);
            mStatus = android.icu.impl.IcuNative.brkOpen(mKind, mLocale.toString(), sb.toString());
        }
        return android.icu.impl.IcuNative.brkStatus(mStatus, mBi.current() - it.getBeginIndex());
    }
    private void textChanged() {
        if (mStatus != 0) android.icu.impl.IcuNative.brkClose(mStatus);
        mStatus = 0;
    }
    @Override protected void finalize() throws Throwable {
        try {
            textChanged();
        } finally {
            super.finalize();
        }
    }
    @Override public Object clone() { return new BreakIterator((java.text.BreakIterator) mBi.clone(), mKind, mLocale); }
}
