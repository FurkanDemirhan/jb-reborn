/* jbr [compat API 24]: one same-level run of a Bidi. */
package android.icu.text;

public class BidiRun {
    private final int mStart, mLimit;
    private final byte mLevel;
    BidiRun(int start, int limit, byte level) { mStart = start; mLimit = limit; mLevel = level; }
    public int getStart() { return mStart; }
    public int getLimit() { return mLimit; }
    public int getLength() { return mLimit - mStart; }
    public byte getEmbeddingLevel() { return mLevel; }
    public boolean isOddRun() { return (mLevel & 1) != 0; }
    public boolean isEvenRun() { return (mLevel & 1) == 0; }
    public byte getDirection() { return (byte) (mLevel & 1); }
    @Override public String toString() { return "BidiRun " + mStart + " - " + mLimit + " @ " + mLevel; }
}
