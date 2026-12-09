#!/usr/bin/env python3
"""C102 (docs/04 AC83, docs/spikes/EM1-emoji-18.md E3/E4): Emoji 18.0 cluster cursor/backspace & Canvas.drawText.
- core/java/android/text/EmojiSprites.java: cluster range scanner (ZWJ, skin-tone, flag pairs, keycaps, copyright/registered)
  and zero-alloc startsAt/mayContain(CharSequence).
- TextUtils.getOffsetBefore/After, TextLine.getOffsetBeforeAfter, Layout.getOffsetAtStartOf,
  BaseInputConnection.deleteSurroundingText(1, 0): cursor movement, tap hit-test, HW DEL/FORWARD_DEL, and IME backspace
  step across/delete entire emoji clusters atomically.
- Paint.measureText/getTextWidths & Canvas.drawText (char[]/String/CharSequence): render & measure color EmojiSprites
  inline in custom View.onDraw paths (respecting LEFT/CENTER/RIGHT Paint.Align and alpha); WebKit WebView continues to use
  its C++ FontAndroid/Skia path directly.
Needs C84. Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
import shutil

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FB = R + "/aosp-4.2.2/frameworks/base/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.relpath(path, R))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.relpath(path, R), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.relpath(path, R))


# 1. EmojiSprites.java
es_dst = FB + "core/java/android/text/EmojiSprites.java"
os.makedirs(os.path.dirname(es_dst), exist_ok=True)
shutil.copyfile(SRC + "/overlay/jbr-emoji-src/EmojiSprites.java", es_dst)
print("copied: EmojiSprites.java")

# 2. TextUtils.java
patch(FB + "core/java/android/text/TextUtils.java", [
    (
        """    public static int getOffsetBefore(CharSequence text, int offset) {
        if (offset == 0)
            return 0;
        if (offset == 1)
            return 0;

        char c = text.charAt(offset - 1);

        if (c >= '\\uDC00' && c <= '\\uDFFF') {
            char c1 = text.charAt(offset - 2);

            if (c1 >= '\\uD800' && c1 <= '\\uDBFF')
                offset -= 2;
            else
                offset -= 1;
        } else {
            offset -= 1;
        }

        if (text instanceof Spanned) {""",
        """    public static int getOffsetBefore(CharSequence text, int offset) {
        if (offset == 0)
            return 0;
        if (offset == 1)
            return 0;

        int ec = EmojiSprites.offsetBefore(text, 0, text.length(), offset); // jbr [C102]
        if (ec >= 0) {
            offset = ec;
        } else {
            char c = text.charAt(offset - 1);

            if (c >= '\\uDC00' && c <= '\\uDFFF') {
                char c1 = text.charAt(offset - 2);

                if (c1 >= '\\uD800' && c1 <= '\\uDBFF')
                    offset -= 2;
                else
                    offset -= 1;
            } else {
                offset -= 1;
            }
        }

        if (text instanceof Spanned) {""",
    ),
    (
        """    public static int getOffsetAfter(CharSequence text, int offset) {
        int len = text.length();

        if (offset == len)
            return len;
        if (offset == len - 1)
            return len;

        char c = text.charAt(offset);

        if (c >= '\\uD800' && c <= '\\uDBFF') {
            char c1 = text.charAt(offset + 1);

            if (c1 >= '\\uDC00' && c1 <= '\\uDFFF')
                offset += 2;
            else
                offset += 1;
        } else {
            offset += 1;
        }

        if (text instanceof Spanned) {""",
        """    public static int getOffsetAfter(CharSequence text, int offset) {
        int len = text.length();

        if (offset == len)
            return len;
        if (offset == len - 1)
            return len;

        int ec = EmojiSprites.offsetAfter(text, 0, len, offset); // jbr [C102]
        if (ec >= 0) {
            offset = ec;
        } else {
            char c = text.charAt(offset);

            if (c >= '\\uD800' && c <= '\\uDBFF') {
                char c1 = text.charAt(offset + 1);

                if (c1 >= '\\uDC00' && c1 <= '\\uDFFF')
                    offset += 2;
                else
                    offset += 1;
            } else {
                offset += 1;
            }
        }

        if (text instanceof Spanned) {""",
    ),
], "jbr [C102]")

# 3. TextLine.java
patch(FB + "core/java/android/text/TextLine.java", [(
    """        int flags = runIsRtl ? Paint.DIRECTION_RTL : Paint.DIRECTION_LTR;
        int cursorOpt = after ? Paint.CURSOR_AFTER : Paint.CURSOR_BEFORE;
        if (mCharsValid) {
            return wp.getTextRunCursor(mChars, spanStart, spanLimit - spanStart,
                    flags, offset, cursorOpt);
        } else {
            return wp.getTextRunCursor(mText, mStart + spanStart,
                    mStart + spanLimit, flags, mStart + offset, cursorOpt) - mStart;
        }""",
    """        int flags = runIsRtl ? Paint.DIRECTION_RTL : Paint.DIRECTION_LTR;
        int cursorOpt = after ? Paint.CURSOR_AFTER : Paint.CURSOR_BEFORE;
        if (mCharsValid) {
            int ec = after // jbr [C102]
                    ? EmojiSprites.offsetAfter(mChars, spanStart, spanLimit, offset)
                    : EmojiSprites.offsetBefore(mChars, spanStart, spanLimit, offset);
            if (ec >= 0) {
                return ec;
            }
            return wp.getTextRunCursor(mChars, spanStart, spanLimit - spanStart,
                    flags, offset, cursorOpt);
        } else {
            int ec = after // jbr [C102]
                    ? EmojiSprites.offsetAfter(mText, mStart + spanStart, mStart + spanLimit, mStart + offset)
                    : EmojiSprites.offsetBefore(mText, mStart + spanStart, mStart + spanLimit, mStart + offset);
            if (ec >= 0) {
                return ec - mStart;
            }
            return wp.getTextRunCursor(mText, mStart + spanStart,
                    mStart + spanLimit, flags, mStart + offset, cursorOpt) - mStart;
        }""",
)], "jbr [C102]")

# 4. Layout.java
patch(FB + "core/java/android/text/Layout.java", [(
    """        CharSequence text = mText;
        char c = text.charAt(offset);

        if (c >= '\\uDC00' && c <= '\\uDFFF') {""",
    """        CharSequence text = mText;
        int ec = EmojiSprites.clusterStartAt(text, 0, text.length(), offset); // jbr [C102]
        if (ec >= 0) {
            offset = ec;
        }
        char c = text.charAt(offset);

        if (c >= '\\uDC00' && c <= '\\uDFFF') {""",
)], "jbr [C102]")

# 5. BaseInputConnection.java
patch(FB + "core/java/android/view/inputmethod/BaseInputConnection.java", [
    (
        "import android.text.Editable;\nimport android.text.NoCopySpan;",
        "import android.text.Editable;\nimport android.text.EmojiSprites;\nimport android.text.NoCopySpan;",
    ),
    (
        """        if (beforeLength > 0) {
            int start = a - beforeLength;
            if (start < 0) start = 0;""",
        """        if (beforeLength > 0) {
            int start = a - beforeLength;
            if (beforeLength == 1 && afterLength == 0 && a > 0 && EmojiSprites.available()) {
                int ec = EmojiSprites.offsetBefore(content, 0, content.length(), a); // jbr [C102]
                if (ec >= 0 && ec < start) {
                    start = ec;
                }
            }
            if (start < 0) start = 0;""",
    ),
], "jbr [C102]")

# 6. Paint.java
patch(FB + "graphics/java/android/graphics/Paint.java", [
    (
        "import android.text.GraphicsOperations;",
        "import android.text.EmojiSprites;\nimport android.text.GraphicsOperations;",
    ),
    (
        """        if (!mHasCompatScaling) {
            return native_measureText(text, index, count);
        }

        final float oldSize = getTextSize();
        setTextSize(oldSize*mCompatScaling);
        float w = native_measureText(text, index, count);
        setTextSize(oldSize);
        return w*mInvCompatScaling;
    }

    private native float native_measureText(char[] text, int index, int count);""",
        """        if (!mHasCompatScaling) {
            if (EmojiSprites.mayContain(text, index, index + count)) {
                return measureTextWithEmoji(text, index, index + count); // jbr [C102]
            }
            return native_measureText(text, index, count);
        }

        final float oldSize = getTextSize();
        setTextSize(oldSize*mCompatScaling);
        float w = EmojiSprites.mayContain(text, index, index + count)
                ? measureTextWithEmoji(text, index, index + count)
                : native_measureText(text, index, count);
        setTextSize(oldSize);
        return w*mInvCompatScaling;
    }

    private float measureTextWithEmoji(char[] text, int start, int end) {
        float total = 0f;
        float spriteW = -1f;
        int segStart = start;
        for (int j = start; j < end; j++) {
            if (EmojiSprites.startsAt(text, j, end)) {
                int ee = EmojiSprites.clusterEnd(text, j, end);
                if (ee > j) {
                    if (segStart < j) {
                        total += native_measureText(text, segStart, j - segStart);
                    }
                    if (spriteW < 0f) spriteW = EmojiSprites.width(ascent());
                    total += spriteW;
                    segStart = ee;
                    j = ee - 1;
                }
            }
        }
        if (segStart < end) {
            total += native_measureText(text, segStart, end - segStart);
        }
        return total;
    }

    private native float native_measureText(char[] text, int index, int count);""",
    ),
    (
        """        if (text.length() == 0 || start == end) {
            return 0f;
        }
        if (!mHasCompatScaling) {
            return native_measureText(text, start, end);
        }""",
        """        if (text.length() == 0 || start == end) {
            return 0f;
        }
        if (EmojiSprites.mayContain(text, start, end)) { // jbr [C102]
            int len = end - start;
            char[] buf = TemporaryBuffer.obtain(len);
            text.getChars(start, end, buf, 0);
            float w = measureText(buf, 0, len);
            TemporaryBuffer.recycle(buf);
            return w;
        }
        if (!mHasCompatScaling) {
            return native_measureText(text, start, end);
        }""",
    ),
    (
        """        if (text.length() == 0) {
            return 0f;
        }

        if (!mHasCompatScaling) return native_measureText(text);""",
        """        if (text.length() == 0) {
            return 0f;
        }

        if (EmojiSprites.mayContain(text, 0, text.length())) { // jbr [C102]
            return measureText(text, 0, text.length());
        }

        if (!mHasCompatScaling) return native_measureText(text);""",
    ),
    (
        """        if (!mHasCompatScaling) {
            return native_getTextWidths(mNativePaint, text, index, count, widths);
        }

        final float oldSize = getTextSize();
        setTextSize(oldSize*mCompatScaling);
        int res = native_getTextWidths(mNativePaint, text, index, count, widths);
        setTextSize(oldSize);
        for (int i=0; i<res; i++) {
            widths[i] *= mInvCompatScaling;
        }
        return res;
    }""",
        """        if (!mHasCompatScaling) {
            if (EmojiSprites.mayContain(text, index, index + count)) {
                return getTextWidthsWithEmoji(text, index, index + count, widths); // jbr [C102]
            }
            return native_getTextWidths(mNativePaint, text, index, count, widths);
        }

        final float oldSize = getTextSize();
        setTextSize(oldSize*mCompatScaling);
        int res = EmojiSprites.mayContain(text, index, index + count)
                ? getTextWidthsWithEmoji(text, index, index + count, widths)
                : native_getTextWidths(mNativePaint, text, index, count, widths);
        setTextSize(oldSize);
        for (int i=0; i<res; i++) {
            widths[i] *= mInvCompatScaling;
        }
        return res;
    }

    private int getTextWidthsWithEmoji(char[] text, int start, int end, float[] widths) {
        float spriteW = -1f;
        int segStart = start;
        for (int j = start; j < end; j++) {
            if (EmojiSprites.startsAt(text, j, end)) {
                int ee = EmojiSprites.clusterEnd(text, j, end);
                if (ee > j) {
                    if (segStart < j) {
                        int segLen = j - segStart;
                        float[] tmp = new float[segLen];
                        native_getTextWidths(mNativePaint, text, segStart, segLen, tmp);
                        System.arraycopy(tmp, 0, widths, segStart - start, segLen);
                    }
                    if (spriteW < 0f) spriteW = EmojiSprites.width(ascent());
                    widths[j - start] = spriteW;
                    for (int k = j + 1; k < ee; k++) {
                        widths[k - start] = 0f;
                    }
                    segStart = ee;
                    j = ee - 1;
                }
            }
        }
        if (segStart < end) {
            int segLen = end - segStart;
            float[] tmp = new float[segLen];
            native_getTextWidths(mNativePaint, text, segStart, segLen, tmp);
            System.arraycopy(tmp, 0, widths, segStart - start, segLen);
        }
        return end - start;
    }""",
    ),
    (
        """        if (text.length() == 0 || start == end) {
            return 0;
        }
        if (!mHasCompatScaling) {
            return native_getTextWidths(mNativePaint, text, start, end, widths);
        }""",
        """        if (text.length() == 0 || start == end) {
            return 0;
        }
        if (EmojiSprites.mayContain(text, start, end)) { // jbr [C102]
            int len = end - start;
            char[] buf = TemporaryBuffer.obtain(len);
            text.getChars(start, end, buf, 0);
            int res = getTextWidths(buf, 0, len, widths);
            TemporaryBuffer.recycle(buf);
            return res;
        }
        if (!mHasCompatScaling) {
            return native_getTextWidths(mNativePaint, text, start, end, widths);
        }""",
    ),
], "jbr [C102]")

# 7. Canvas.java
patch(FB + "graphics/java/android/graphics/Canvas.java", [
    (
        "import android.text.GraphicsOperations;",
        "import android.text.EmojiSprites;\nimport android.text.GraphicsOperations;",
    ),
    (
        """    public void drawText(char[] text, int index, int count, float x, float y, Paint paint) {
        if ((index | count | (index + count) |
            (text.length - index - count)) < 0) {
            throw new IndexOutOfBoundsException();
        }
        native_drawText(mNativeCanvas, text, index, count, x, y, paint.mBidiFlags,
                paint.mNativePaint);
    }""",
        """    public void drawText(char[] text, int index, int count, float x, float y, Paint paint) {
        if ((index | count | (index + count) |
            (text.length - index - count)) < 0) {
            throw new IndexOutOfBoundsException();
        }
        if (EmojiSprites.mayContain(text, index, index + count)) { // jbr [C102]
            drawTextWithEmoji(text, index, count, x, y, paint);
            return;
        }
        native_drawText(mNativeCanvas, text, index, count, x, y, paint.mBidiFlags,
                paint.mNativePaint);
    }

    private void drawTextWithEmoji(char[] text, int index, int count,
            float x, float y, Paint paint) {
        int end = index + count;
        Paint.Align origAlign = paint.getTextAlign();
        float curX = x;
        if (origAlign != Paint.Align.LEFT) {
            float totalW = paint.measureText(text, index, count);
            curX = (origAlign == Paint.Align.CENTER) ? x - totalW * 0.5f : x - totalW;
            paint.setTextAlign(Paint.Align.LEFT);
        }
        float side = -1f;
        RectF dst = null;
        Paint spritePaint = null;
        int segStart = index;
        try {
            for (int j = index; j < end; j++) {
                if (EmojiSprites.startsAt(text, j, end)) {
                    int ee = EmojiSprites.clusterEnd(text, j, end);
                    if (ee > j) {
                        Bitmap bm = EmojiSprites.bitmap(text, j, ee);
                        if (bm != null) {
                            if (segStart < j) {
                                int segLen = j - segStart;
                                native_drawText(mNativeCanvas, text, segStart, segLen,
                                        curX, y, paint.mBidiFlags, paint.mNativePaint);
                                curX += paint.measureText(text, segStart, segLen);
                            }
                            if (side < 0f) {
                                side = EmojiSprites.width(paint.ascent());
                                dst = new RectF();
                                spritePaint = EmojiSprites.paint();
                                int alpha = paint.getAlpha();
                                if (alpha != 255) {
                                    spritePaint = new Paint(spritePaint);
                                    spritePaint.setAlpha(alpha);
                                }
                            }
                            dst.set(curX, y - 0.80f * side, curX + side, y + 0.20f * side);
                            drawBitmap(bm, null, dst, spritePaint);
                            curX += side;
                            segStart = ee;
                            j = ee - 1;
                        }
                    }
                }
            }
            if (segStart < end) {
                native_drawText(mNativeCanvas, text, segStart, end - segStart,
                        curX, y, paint.mBidiFlags, paint.mNativePaint);
            }
        } finally {
            if (origAlign != Paint.Align.LEFT) {
                paint.setTextAlign(origAlign);
            }
        }
    }""",
    ),
    (
        """    public void drawText(String text, float x, float y, Paint paint) {
        native_drawText(mNativeCanvas, text, 0, text.length(), x, y, paint.mBidiFlags,
                paint.mNativePaint);
    }""",
        """    public void drawText(String text, float x, float y, Paint paint) {
        if (EmojiSprites.mayContain(text, 0, text.length())) { // jbr [C102]
            int len = text.length();
            char[] buf = TemporaryBuffer.obtain(len);
            text.getChars(0, len, buf, 0);
            drawTextWithEmoji(buf, 0, len, x, y, paint);
            TemporaryBuffer.recycle(buf);
            return;
        }
        native_drawText(mNativeCanvas, text, 0, text.length(), x, y, paint.mBidiFlags,
                paint.mNativePaint);
    }""",
    ),
    (
        """    public void drawText(String text, int start, int end, float x, float y, Paint paint) {
        if ((start | end | (end - start) | (text.length() - end)) < 0) {
            throw new IndexOutOfBoundsException();
        }
        native_drawText(mNativeCanvas, text, start, end, x, y, paint.mBidiFlags,
                paint.mNativePaint);
    }""",
        """    public void drawText(String text, int start, int end, float x, float y, Paint paint) {
        if ((start | end | (end - start) | (text.length() - end)) < 0) {
            throw new IndexOutOfBoundsException();
        }
        if (EmojiSprites.mayContain(text, start, end)) { // jbr [C102]
            int len = end - start;
            char[] buf = TemporaryBuffer.obtain(len);
            text.getChars(start, end, buf, 0);
            drawTextWithEmoji(buf, 0, len, x, y, paint);
            TemporaryBuffer.recycle(buf);
            return;
        }
        native_drawText(mNativeCanvas, text, start, end, x, y, paint.mBidiFlags,
                paint.mNativePaint);
    }""",
    ),
    (
        """        if (text instanceof String || text instanceof SpannedString ||
            text instanceof SpannableString) {
            native_drawText(mNativeCanvas, text.toString(), start, end, x, y,
                            paint.mBidiFlags, paint.mNativePaint);
        } else if (text instanceof GraphicsOperations) {
            ((GraphicsOperations) text).drawText(this, start, end, x, y,
                                                     paint);
        } else {
            char[] buf = TemporaryBuffer.obtain(end - start);
            TextUtils.getChars(text, start, end, buf, 0);
            native_drawText(mNativeCanvas, buf, 0, end - start, x, y,
                    paint.mBidiFlags, paint.mNativePaint);
            TemporaryBuffer.recycle(buf);
        }""",
        """        if (text instanceof String || text instanceof SpannedString ||
            text instanceof SpannableString) {
            drawText(text.toString(), start, end, x, y, paint);
        } else if (text instanceof GraphicsOperations) {
            ((GraphicsOperations) text).drawText(this, start, end, x, y,
                                                     paint);
        } else {
            char[] buf = TemporaryBuffer.obtain(end - start);
            TextUtils.getChars(text, start, end, buf, 0);
            drawText(buf, 0, end - start, x, y, paint);
            TemporaryBuffer.recycle(buf);
        }""",
    ),
], "jbr [C102]")
