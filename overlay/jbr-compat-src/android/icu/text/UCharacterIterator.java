/* jbr [compat API 24], hand-written: code point iteration over a String snapshot of the source. */
package android.icu.text;

import java.text.CharacterIterator;
import java.text.StringCharacterIterator;

public abstract class UCharacterIterator implements Cloneable {
    public static final int DONE = -1;

    protected UCharacterIterator() { }

    public static final UCharacterIterator getInstance(String source) { return new OfString(source); }
    public static final UCharacterIterator getInstance(char[] source) { return new OfString(new String(source)); }
    public static final UCharacterIterator getInstance(char[] source, int start, int limit) { return new OfString(new String(source, start, limit - start)); }
    public static final UCharacterIterator getInstance(StringBuffer source) { return new OfString(source.toString()); }
    public static final UCharacterIterator getInstance(Replaceable source) {
        char[] c = new char[source.length()];
        source.getChars(0, c.length, c, 0);
        return new OfString(new String(c));
    }
    public static final UCharacterIterator getInstance(CharacterIterator source) {
        CharacterIterator it = (CharacterIterator) source.clone();
        StringBuilder sb = new StringBuilder();
        for (char c = it.first(); c != CharacterIterator.DONE; c = it.next()) sb.append(c);
        return new OfString(sb.toString());
    }

    public abstract int current();
    public abstract int getLength();
    public abstract int getIndex();
    public abstract int next();
    public abstract int previous();
    public abstract void setIndex(int index);
    public abstract int getText(char[] fillIn, int offset);
    public final int getText(char[] fillIn) { return getText(fillIn, 0); }
    public String getText() {
        char[] text = new char[getLength()];
        getText(text);
        return new String(text);
    }

    public int currentCodePoint() {
        int ch = current();
        if (ch != DONE && Character.isHighSurrogate((char) ch)) {
            next();
            int low = current();
            previous();
            if (low != DONE && Character.isLowSurrogate((char) low)) return Character.toCodePoint((char) ch, (char) low);
        }
        return ch;
    }
    public int nextCodePoint() {
        int hi = next();
        if (hi != DONE && Character.isHighSurrogate((char) hi)) {
            int low = next();
            if (low != DONE && Character.isLowSurrogate((char) low)) return Character.toCodePoint((char) hi, (char) low);
            if (low != DONE) previous();
        }
        return hi;
    }
    public int previousCodePoint() {
        int low = previous();
        if (low != DONE && Character.isLowSurrogate((char) low)) {
            int hi = previous();
            if (hi != DONE && Character.isHighSurrogate((char) hi)) return Character.toCodePoint((char) hi, (char) low);
            if (hi != DONE) next();
        }
        return low;
    }
    public void setToLimit() { setIndex(getLength()); }
    public void setToStart() { setIndex(0); }
    public int moveIndex(int delta) {
        int x = Math.max(0, Math.min(getIndex() + delta, getLength()));
        setIndex(x);
        return x;
    }
    public int moveCodePointIndex(int delta) {
        for (; delta > 0 && nextCodePoint() != DONE; delta--) { }
        for (; delta < 0 && previousCodePoint() != DONE; delta++) { }
        if (delta != 0) throw new IndexOutOfBoundsException();
        return getIndex();
    }
    public CharacterIterator getCharacterIterator() {
        CharacterIterator it = new StringCharacterIterator(getText());
        it.setIndex(getIndex());
        return it;
    }
    @Override public Object clone() throws CloneNotSupportedException { return super.clone(); }

    private static final class OfString extends UCharacterIterator {
        private final String mText;
        private int mIndex;
        OfString(String text) { mText = text; }
        public int current() { return mIndex < mText.length() ? mText.charAt(mIndex) : DONE; }
        public int getLength() { return mText.length(); }
        public int getIndex() { return mIndex; }
        public int next() { return mIndex < mText.length() ? mText.charAt(mIndex++) : DONE; }
        public int previous() { return mIndex > 0 ? mText.charAt(--mIndex) : DONE; }
        public void setIndex(int index) {
            if (index < 0 || index > mText.length()) throw new IndexOutOfBoundsException();
            mIndex = index;
        }
        public int getText(char[] fillIn, int offset) {
            mText.getChars(0, mText.length(), fillIn, offset);
            return mText.length();
        }
    }
}
