/*
 * jbr [compat API 24], hand-written: android.icu Bidi. The level resolution is java.text.Bidi (ICU4C ubidi), one paragraph
 * at a time; runs, maps and reordering are computed here from the levels. Inverse, context and custom-classifier modes use ubidi directly.
 */
package android.icu.text;

public class Bidi {
    public static final byte LEVEL_DEFAULT_LTR = 0x7e, LEVEL_DEFAULT_RTL = 0x7f, MAX_EXPLICIT_LEVEL = 125, LEVEL_OVERRIDE = (byte) 0x80;
    public static final byte LTR = 0, RTL = 1, MIXED = 2, NEUTRAL = 3;
    public static final int DIRECTION_LEFT_TO_RIGHT = 0, DIRECTION_RIGHT_TO_LEFT = 1,
            DIRECTION_DEFAULT_LEFT_TO_RIGHT = 0x7e, DIRECTION_DEFAULT_RIGHT_TO_LEFT = 0x7f, MAP_NOWHERE = -1;
    public static final short KEEP_BASE_COMBINING = 1, DO_MIRRORING = 2, INSERT_LRM_FOR_NUMERIC = 4, REMOVE_BIDI_CONTROLS = 8, OUTPUT_REVERSE = 16;

    private char[] mText = new char[0];
    private byte[] mLevels = new byte[0];
    private byte mBaseLevel;
    private int[] mParagraphLimits = { 0 };
    private byte[] mParagraphLevels = { 0 };
    private boolean mParagraphsLtr;

    public Bidi() { }
    public Bidi(int maxLength, int maxRunCount) {
        if (maxLength < 0 || maxRunCount < 0) throw new IllegalArgumentException();
    }
    public Bidi(String paragraph, int flags) {
        setPara(paragraph, (byte) flags, null);
    }
    public Bidi(java.text.AttributedCharacterIterator paragraph) { setPara(paragraph); }
    public Bidi(char[] text, int textStart, byte[] embeddings, int embStart, int paragraphLength, int flags) {
        char[] c = new char[paragraphLength];
        System.arraycopy(text, textStart, c, 0, paragraphLength);
        byte[] e = null;
        if (embeddings != null) {
            e = new byte[paragraphLength];
            System.arraycopy(embeddings, embStart, e, 0, paragraphLength);
        }
        setPara(c, (byte) flags, e);
    }

    public void setPara(String text, byte paraLevel, byte[] embeddingLevels) { setPara(text.toCharArray(), paraLevel, embeddingLevels); }

    public void setPara(char[] chars, byte paraLevel, byte[] embeddingLevels) {
        int length = chars.length;
        mText = chars.clone();
        mLevels = new byte[length];
        int[] limits = new int[length + 1];
        byte[] paraLevels = new byte[length + 1];
        int count = 0, start = 0;
        for (int i = 0; i < length; i++) {
            boolean end = Character.getDirectionality(chars[i]) == Character.DIRECTIONALITY_PARAGRAPH_SEPARATOR
                    && !(chars[i] == '\r' && i + 1 < length && chars[i + 1] == '\n');
            if (!end && i + 1 < length) continue;
            int n = i + 1 - start;
            byte[] embeddings = null;
            if (embeddingLevels != null) {
                embeddings = new byte[n];
                for (int j = 0; j < n; j++) {
                    int v = embeddingLevels[start + j];
                    embeddings[j] = (byte) (v < 0 ? -(v & 0x7f) : v);
                }
            }
            int flags = paraLevel == LEVEL_DEFAULT_LTR ? java.text.Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT
                    : paraLevel == LEVEL_DEFAULT_RTL ? java.text.Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT : paraLevel & 1;
            if (mMode != REORDER_DEFAULT || mClassifier != null || mPrologue != null || mEpilogue != null) {
                byte[] raw = embeddingLevels == null ? null : java.util.Arrays.copyOfRange(embeddingLevels, start, start + n);
                paraLevels[count] = icuLevels(start, n, paraLevel, raw);
            } else {
                java.text.Bidi b = new java.text.Bidi(chars, start, embeddings, 0, n, flags);
                for (int j = 0; j < n; j++) mLevels[start + j] = (byte) b.getLevelAt(j);
                paraLevels[count] = (byte) b.getBaseLevel();
            }
            limits[count++] = i + 1;
            start = i + 1;
        }
        if (count == 0) {
            paraLevels[0] = (byte) (paraLevel == LEVEL_DEFAULT_RTL ? 1 : paraLevel == LEVEL_DEFAULT_LTR ? 0 : paraLevel & 1);
            count = 1;
        }
        mParagraphLimits = java.util.Arrays.copyOf(limits, count);
        mParagraphLevels = java.util.Arrays.copyOf(paraLevels, count);
        mBaseLevel = paraLevels[0];
        orderSeparators();
    }

    public void setPara(java.text.AttributedCharacterIterator paragraph) {
        StringBuilder sb = new StringBuilder();
        for (char c = paragraph.first(); c != java.text.CharacterIterator.DONE; c = paragraph.next()) sb.append(c);
        byte paraLevel = LEVEL_DEFAULT_LTR;
        byte[] embeddings = null;
        paragraph.first();
        Object direction = paragraph.getAttribute(java.awt.font.TextAttribute.RUN_DIRECTION);
        if (direction != null) paraLevel = direction.equals(java.awt.font.TextAttribute.RUN_DIRECTION_LTR) ? LTR : RTL;
        int begin = paragraph.getBeginIndex();
        for (int i = 0; i < sb.length(); i++) {
            paragraph.setIndex(begin + i);
            Object e = paragraph.getAttribute(java.awt.font.TextAttribute.BIDI_EMBEDDING);
            if (e instanceof Integer && ((Integer) e).intValue() != 0) {
                if (embeddings == null) embeddings = new byte[sb.length()];
                int v = ((Integer) e).intValue();
                embeddings[i] = (byte) (v < 0 ? (-v) | 0x80 : v);
            }
        }
        setPara(sb.toString(), paraLevel, embeddings);
    }

    private void orderSeparators() {
        if (!mParagraphsLtr) return;
        for (int i = 0; i < mText.length; i++) {
            if (Character.getDirectionality(mText[i]) == Character.DIRECTIONALITY_PARAGRAPH_SEPARATOR) mLevels[i] = 0;
        }
    }
    public void orderParagraphsLTR(boolean ordarParaLTR) { mParagraphsLtr = ordarParaLTR; }
    public boolean isOrderParagraphsLTR() { return mParagraphsLtr; }

    /** The line [start, limit) with trailing whitespace back at the paragraph level (rule L1). */
    public Bidi setLine(int start, int limit) {
        if (start < 0 || limit > mText.length || start >= limit) throw new IllegalArgumentException("Invalid line " + start + ".." + limit);
        Bidi line = new Bidi();
        line.mText = java.util.Arrays.copyOfRange(mText, start, limit);
        line.mLevels = java.util.Arrays.copyOfRange(mLevels, start, limit);
        line.mBaseLevel = getParagraph(start).getEmbeddingLevel();
        line.mParagraphsLtr = mParagraphsLtr;
        line.mParagraphLimits = new int[] { limit - start };
        line.mParagraphLevels = new byte[] { line.mBaseLevel };
        for (int i = line.mText.length - 1; i >= 0; i--) {
            byte d = Character.getDirectionality(line.mText[i]);
            if (d != Character.DIRECTIONALITY_WHITESPACE && d != Character.DIRECTIONALITY_BOUNDARY_NEUTRAL
                    && !isControl(line.mText[i])) break;
            line.mLevels[i] = line.mBaseLevel;
        }
        line.orderSeparators();
        return line;
    }
    public Bidi createLineBidi(int lineStart, int lineLimit) { return setLine(lineStart, lineLimit); }

    public int getLength() { return mText.length; }
    public int getProcessedLength() { return mText.length; }
    public int getResultLength() { return mText.length; }
    public char[] getText() { return mText.clone(); }
    public String getTextAsString() { return new String(mText); }
    public byte getParaLevel() { return mBaseLevel; }
    public int getBaseLevel() { return mBaseLevel; }
    public boolean baseIsLeftToRight() { return (mBaseLevel & 1) == 0; }

    public byte getDirection() {
        if (mText.length == 0) return (byte) (mBaseLevel & 1);
        int parity = mLevels[0] & 1;
        for (byte l : mLevels) if ((l & 1) != parity) return MIXED;
        return (byte) parity;
    }
    public boolean isLeftToRight() { return getDirection() == LTR; }
    public boolean isRightToLeft() { return getDirection() == RTL; }
    public boolean isMixed() { return getDirection() == MIXED; }

    private void checkIndex(int i, int length) {
        if (i < 0 || i >= length) throw new IllegalArgumentException("Value " + i + " is out of range 0 to " + length);
    }
    public byte getLevelAt(int charIndex) {
        checkIndex(charIndex, mText.length);
        return mLevels[charIndex];
    }
    public byte[] getLevels() { return mLevels.clone(); }

    public int countParagraphs() { return mParagraphLimits.length; }
    public BidiRun getParagraphByIndex(int paraIndex) {
        checkIndex(paraIndex, mParagraphLimits.length);
        return new BidiRun(paraIndex == 0 ? 0 : mParagraphLimits[paraIndex - 1], mParagraphLimits[paraIndex], mParagraphLevels[paraIndex]);
    }
    public int getParagraphIndex(int charIndex) {
        checkIndex(charIndex, mText.length);
        int p = 0;
        while (charIndex >= mParagraphLimits[p]) p++;
        return p;
    }
    public BidiRun getParagraph(int charIndex) { return getParagraphByIndex(getParagraphIndex(charIndex)); }

    public BidiRun getLogicalRun(int logicalPosition) {
        checkIndex(logicalPosition, mText.length);
        int start = logicalPosition, limit = logicalPosition + 1;
        while (start > 0 && mLevels[start - 1] == mLevels[logicalPosition]) start--;
        while (limit < mLevels.length && mLevels[limit] == mLevels[logicalPosition]) limit++;
        return new BidiRun(start, limit, mLevels[logicalPosition]);
    }
    /** Run boundaries in logical order: run i is [r[i], r[i + 1]). */
    private int[] runs() {
        int[] r = new int[mLevels.length + 2];
        int n = 0;
        for (int i = 1; i < mLevels.length; i++) if (mLevels[i] != mLevels[i - 1]) r[++n] = i;
        r[++n] = mLevels.length;
        return java.util.Arrays.copyOf(r, n + 1);
    }
    public int countRuns() { return runs().length - 1; }
    public int getRunCount() { return countRuns(); }
    public int getRunStart(int run) { int[] r = runs(); checkIndex(run, r.length - 1); return r[run]; }
    public int getRunLimit(int run) { int[] r = runs(); checkIndex(run, r.length - 1); return r[run + 1]; }
    public int getRunLevel(int run) { int start = getRunStart(run); return mText.length == 0 ? mBaseLevel : mLevels[start]; }
    public BidiRun getVisualRun(int runIndex) {
        int[] r = runs();
        checkIndex(runIndex, r.length - 1);
        byte[] levels = new byte[r.length - 1];
        for (int i = 0; i < levels.length; i++) levels[i] = mText.length == 0 ? mBaseLevel : mLevels[r[i]];
        int run = reorderVisual(levels)[runIndex];
        return new BidiRun(r[run], r[run + 1], levels[run]);
    }

    public int getVisualIndex(int logicalIndex) {
        checkIndex(logicalIndex, mText.length);
        return reorderLogical(mLevels)[logicalIndex];
    }
    public int getLogicalIndex(int visualIndex) {
        checkIndex(visualIndex, mText.length);
        return reorderVisual(mLevels)[visualIndex];
    }
    public int[] getLogicalMap() { return reorderLogical(mLevels); }
    public int[] getVisualMap() { return reorderVisual(mLevels); }

    /** map[visual] = logical (rule L2). */
    public static int[] reorderVisual(byte[] levels) {
        if (levels == null || levels.length == 0) return null;
        int[] map = new int[levels.length];
        byte[] l = levels.clone();
        int max = 0, minOdd = 127;
        for (int i = 0; i < l.length; i++) {
            map[i] = i;
            l[i] &= 0x7f;
            max = Math.max(max, l[i]);
            if ((l[i] & 1) != 0) minOdd = Math.min(minOdd, l[i]);
        }
        for (int level = max; level >= minOdd; level--) {
            for (int i = 0; i < l.length; ) {
                if (l[i] < level) { i++; continue; }
                int j = i;
                while (j < l.length && l[j] >= level) j++;
                for (int a = i, b = j - 1; a < b; a++, b--) {
                    int m = map[a]; map[a] = map[b]; map[b] = m;
                    byte v = l[a]; l[a] = l[b]; l[b] = v;
                }
                i = j;
            }
        }
        return map;
    }
    /** map[logical] = visual. */
    public static int[] reorderLogical(byte[] levels) {
        int[] visual = reorderVisual(levels);
        return visual == null ? null : invertMap(visual);
    }
    public static int[] invertMap(int[] srcMap) {
        if (srcMap == null) return null;
        int max = -1, count = 0;
        for (int v : srcMap) {
            max = Math.max(max, v);
            if (v >= 0) count++;
        }
        int[] dest = new int[max + 1];
        if (count < dest.length) java.util.Arrays.fill(dest, MAP_NOWHERE);
        for (int i = 0; i < srcMap.length; i++) if (srcMap[i] >= 0) dest[srcMap[i]] = i;
        return dest;
    }
    public static void reorderVisually(byte[] levels, int levelStart, Object[] objects, int objectStart, int count) {
        if (count == 0) return;
        byte[] l = new byte[count];
        System.arraycopy(levels, levelStart, l, 0, count);
        int[] map = reorderVisual(l);
        Object[] copy = new Object[count];
        System.arraycopy(objects, objectStart, copy, 0, count);
        for (int i = 0; i < count; i++) objects[objectStart + i] = copy[map[i]];
    }

    private static boolean isControl(char c) {
        return c == 0x200e || c == 0x200f || c >= 0x202a && c <= 0x202e || c >= 0x2066 && c <= 0x2069;
    }

    private static void appendRun(StringBuilder out, String s, boolean reverse, int options) {
        int i = 0, from = out.length();
        while (i < s.length()) {
            int end = i + Character.charCount(s.codePointAt(i));
            if (reverse && (options & KEEP_BASE_COMBINING) != 0) {
                while (end < s.length()) {
                    int type = Character.getType(s.codePointAt(end));
                    if (type != Character.NON_SPACING_MARK && type != Character.ENCLOSING_MARK && type != Character.COMBINING_SPACING_MARK) break;
                    end += Character.charCount(s.codePointAt(end));
                }
            }
            int c = s.codePointAt(i);
            if ((options & REMOVE_BIDI_CONTROLS) == 0 || !isControl((char) c)) {
                String piece = (reverse && (options & DO_MIRRORING) != 0
                        ? new String(Character.toChars(android.icu.lang.UCharacter.getMirror(c))) + s.substring(i + Character.charCount(c), end)
                        : s.substring(i, end));
                if (reverse) out.insert(from, piece); else out.append(piece);
            }
            i = end;
        }
    }

    public String writeReordered(int options) {
        StringBuilder out = new StringBuilder(mText.length);
        for (int i = 0, n = mText.length == 0 ? 0 : countRuns(); i < n; i++) {
            BidiRun run = getVisualRun(i);
            appendRun(out, new String(mText, run.getStart(), run.getLength()), run.isOddRun(), options);
        }
        return (options & OUTPUT_REVERSE) != 0 ? writeReverse(out.toString(), 0) : out.toString();
    }

    public static String writeReverse(String src, int options) {
        StringBuilder out = new StringBuilder(src.length());
        appendRun(out, src, true, options);
        return out.toString();
    }

    public static boolean requiresBidi(char[] text, int start, int limit) { return java.text.Bidi.requiresBidi(text, start, limit); }

    public static byte getBaseDirection(CharSequence paragraph) {
        if (paragraph == null) return NEUTRAL;
        for (int i = 0; i < paragraph.length(); ) {
            int c = Character.codePointAt(paragraph, i);
            byte d = Character.getDirectionality(c);
            if (d == Character.DIRECTIONALITY_LEFT_TO_RIGHT) return LTR;
            if (d == Character.DIRECTIONALITY_RIGHT_TO_LEFT || d == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) return RTL;
            i += Character.charCount(c);
        }
        return NEUTRAL;
    }

    // ---- jbr [compat API 24]: modes java.text.Bidi does not have ----
    public static final short REORDER_DEFAULT = 0, REORDER_NUMBERS_SPECIAL = 1, REORDER_GROUP_NUMBERS_WITH_R = 2, REORDER_RUNS_ONLY = 3,
            REORDER_INVERSE_NUMBERS_AS_L = 4, REORDER_INVERSE_LIKE_DIRECT = 5, REORDER_INVERSE_FOR_NUMBERS_SPECIAL = 6;
    public static final int OPTION_DEFAULT = 0, OPTION_INSERT_MARKS = 1, OPTION_REMOVE_CONTROLS = 2, OPTION_STREAMING = 4;
    public static final int CLASS_DEFAULT = 23;    // UCharacterDirection.CHAR_DIRECTION_COUNT
    private static final int ICU4C_CLASSES = 19;    // the system ICU predates the isolate classes

    private int mMode;
    private String mPrologue, mEpilogue;
    private BidiClassifier mClassifier;

    public boolean isInverse() { return mMode == REORDER_INVERSE_NUMBERS_AS_L; }
    public void setInverse(boolean isInverse) { mMode = isInverse ? REORDER_INVERSE_NUMBERS_AS_L : REORDER_DEFAULT; }
    public int getReorderingMode() { return mMode; }
    public void setReorderingMode(int reorderingMode) {
        if (reorderingMode >= REORDER_DEFAULT && reorderingMode <= REORDER_INVERSE_FOR_NUMBERS_SPECIAL) mMode = reorderingMode;
    }
    public int getReorderingOptions() { return OPTION_DEFAULT; }
    public void setContext(String prologue, String epilogue) {
        mPrologue = prologue == null || prologue.length() == 0 ? null : prologue;
        mEpilogue = epilogue == null || epilogue.length() == 0 ? null : epilogue;
    }
    public BidiClassifier getCustomClassifier() { return mClassifier; }
    public void setCustomClassifier(BidiClassifier classifier) { mClassifier = classifier; }
    public int getCustomizedClass(int c) {
        int dir = mClassifier == null ? CLASS_DEFAULT : mClassifier.classify(c);
        if (dir == CLASS_DEFAULT) dir = android.icu.lang.UCharacter.getDirection(c);
        return dir >= CLASS_DEFAULT ? 10 : dir;    // 10: other neutral
    }

    /** Fills mLevels for one paragraph and returns its level. */
    private byte icuLevels(int start, int n, byte paraLevel, byte[] embeddings) {
        String text = new String(mText, start, n);
        int[] classes = null;
        if (mClassifier != null) {
            java.util.TreeMap<Integer, Integer> map = new java.util.TreeMap<Integer, Integer>();
            for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
                int c = text.codePointAt(i);
                int dir = mClassifier.classify(c);
                if (dir >= 0 && dir < ICU4C_CLASSES) map.put(c, dir);
            }
            classes = new int[map.size() * 2];
            int k = 0;
            for (java.util.Map.Entry<Integer, Integer> e : map.entrySet()) {
                classes[k++] = e.getKey();
                classes[k++] = e.getValue();
            }
        }
        // ICU4C's "default direction" levels are 0xfe/0xff where the Java ones are 0x7e/0x7f
        int level = paraLevel == LEVEL_DEFAULT_LTR ? 0xfe : paraLevel == LEVEL_DEFAULT_RTL ? 0xff : paraLevel;
        byte[] levels = android.icu.impl.IcuNative.bidiLevels(text, level, embeddings, mMode, false,
                start == 0 ? mPrologue : null, start + n == mText.length ? mEpilogue : null, classes);
        System.arraycopy(levels, 0, mLevels, start, n);
        return levels[n];
    }
}
