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

    private BreakIterator(java.text.BreakIterator bi) { mBi = bi; }

    public static BreakIterator getWordInstance() { return new BreakIterator(java.text.BreakIterator.getWordInstance()); }
    public static BreakIterator getWordInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getWordInstance(l)); }
    public static BreakIterator getWordInstance(ULocale l) { return getWordInstance(l.toLocale()); }
    public static BreakIterator getLineInstance() { return new BreakIterator(java.text.BreakIterator.getLineInstance()); }
    public static BreakIterator getLineInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getLineInstance(l)); }
    public static BreakIterator getLineInstance(ULocale l) { return getLineInstance(l.toLocale()); }
    public static BreakIterator getCharacterInstance() { return new BreakIterator(java.text.BreakIterator.getCharacterInstance()); }
    public static BreakIterator getCharacterInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getCharacterInstance(l)); }
    public static BreakIterator getCharacterInstance(ULocale l) { return getCharacterInstance(l.toLocale()); }
    public static BreakIterator getSentenceInstance() { return new BreakIterator(java.text.BreakIterator.getSentenceInstance()); }
    public static BreakIterator getSentenceInstance(Locale l) { return new BreakIterator(java.text.BreakIterator.getSentenceInstance(l)); }
    public static BreakIterator getSentenceInstance(ULocale l) { return getSentenceInstance(l.toLocale()); }
    public static BreakIterator getTitleInstance() { return getWordInstance(); }
    public static BreakIterator getTitleInstance(Locale l) { return getWordInstance(l); }
    public static BreakIterator getTitleInstance(ULocale l) { return getWordInstance(l); }

    public void setText(CharSequence text) { mBi.setText(text.toString()); }
    public void setText(String text) { mBi.setText(text); }
    public void setText(CharacterIterator it) { mBi.setText(it); }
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
    public int getRuleStatus() { return 0; }
    @Override public Object clone() { return new BreakIterator((java.text.BreakIterator) mBi.clone()); }
}
