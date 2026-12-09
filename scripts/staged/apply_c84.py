#!/usr/bin/env python3
"""C84 (docs/spikes/EM1-emoji-18.md, EM2 "emoji sprites"): Emoji 18.0 in the text stack (TextView/EditText/StaticLayout/DynamicLayout).
- NEW android/text/EmojiSprites.java (overlay/jbr-emoji-src): index+sprite reader for /system/fonts/emoji18.bin (all 3,963 fully-qualified
  Emoji 18.0 sequences -> Noto Color Emoji 64px sprites), cluster scanner (ZWJ, skin tones, flags, keycaps, tags), LRU of 64 bitmaps.
- StaticLayout.generate: an emoji cluster is ONE unbreakable unit of width |ascent|*1.25; Layout.measurePara/TextLine.draw/measure
  use the same box via the existing tab/emoji loops (they already draw/measure PUA emoji bitmaps this way).
- Asset: overlay/vendor/jbr/fonts/emoji18.bin -> aosp-4.2.2/vendor/jbr/fonts/ (device tree must install it:
  PRODUCT_COPY_FILES += vendor/jbr/fonts/emoji18.bin:system/fonts/emoji18.bin). No asset or persist.jbr.emoji=0 = unchanged behaviour.
Regenerate the asset: scripts/emoji/build-emoji-assets.py then pack-sprites.py (fonttools, uharfbuzz, pillow).
Not covered yet (E3/E4): cursor/backspace as one cluster, Canvas.drawText from custom views, WebKit WebView text. frameworks/base core/java/android/text."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRCROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
T = R + "/aosp-4.2.2/frameworks/base/core/java/android/text/"


def edit(path, pairs, marker, count=1):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new, *cnt in pairs:
        n = cnt[0] if cnt else 1
        assert s.count(old) == n, (os.path.basename(path), old[:80], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))


shutil.copy(SRCROOT + "/overlay/jbr-emoji-src/EmojiSprites.java", T + "EmojiSprites.java")
os.makedirs(R + "/aosp-4.2.2/vendor/jbr/fonts", exist_ok=True)
shutil.copy(SRCROOT + "/overlay/vendor/jbr/fonts/emoji18.bin", R + "/aosp-4.2.2/vendor/jbr/fonts/emoji18.bin")
shutil.copy(SRCROOT + "/overlay/jbr-settings-src/JbrSettings.java", R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java")
print("copied EmojiSprites.java + emoji18.bin + JbrSettings.java (Developer > Emoji 18.0 test row)")

edit(T + "TextLine.java", [
    # both loops (draw, measure): extra state
    ("                int codept = 0;\n                Bitmap bm = null;\n",
     "                int codept = 0;\n                Bitmap bm = null;\n                int emojiEnd = 0;   // jbr [C84]\n", 2),
    # draw loop detection
    ("                if (mHasTabs && j < runLimit) {\n                    codept = mChars[j];\n",
     "                if (mHasTabs && j < runLimit && EmojiSprites.startsAt(mChars, j, runLimit)) {   // jbr [C84]\n"
     "                    int ee = EmojiSprites.clusterEnd(mChars, j, runLimit);\n"
     "                    if (ee > j) {\n"
     "                        bm = EmojiSprites.bitmap(mChars, j, ee);\n"
     "                        if (bm != null) emojiEnd = ee;\n"
     "                    }\n"
     "                }\n"
     "                if (mHasTabs && j < runLimit && emojiEnd == 0) {\n                    codept = mChars[j];\n"),
    # measure loop detection
    ("                if (mHasTabs && j < runLimit) {\n                    codept = chars[j];\n",
     "                if (mHasTabs && j < runLimit && EmojiSprites.startsAt(chars, j, runLimit)) {   // jbr [C84]\n"
     "                    int ee = EmojiSprites.clusterEnd(chars, j, runLimit);\n"
     "                    if (ee > j) emojiEnd = ee;\n"
     "                }\n"
     "                if (mHasTabs && j < runLimit && emojiEnd == 0) {\n                    codept = chars[j];\n"),
    ("                if (j == runLimit || codept == '\\t' || bm != null) {\n",
     "                if (j == runLimit || codept == '\\t' || bm != null || emojiEnd > 0) {\n", 2),
    # draw: sprite branch
    ("                    } else if (bm != null) {\n                        float bmAscent = ascent(j);\n                        float bitmapHeight = bm.getHeight();\n",
     "                    } else if (emojiEnd > 0) {   // jbr [C84]: Emoji 18.0 sprite, square box SCALE x |ascent|\n"
     "                        float side = EmojiSprites.width(ascent(j));\n"
     "                        if (emojiRect == null) {\n                            emojiRect = new RectF();\n                        }\n"
     "                        emojiRect.set(x + h, y - 0.80f * side, x + h + side, y + 0.20f * side);\n"
     "                        c.drawBitmap(bm, null, emojiRect, EmojiSprites.paint());\n"
     "                        h += side;\n"
     "                        j = emojiEnd - 1;\n"
     "                    } else if (bm != null) {\n                        float bmAscent = ascent(j);\n                        float bitmapHeight = bm.getHeight();\n"),
    # measure: sprite width
    ("                    if (bm != null) {\n                        float bmAscent = ascent(j);\n                        float wid = bm.getWidth() * -bmAscent / bm.getHeight();\n                        h += mDir * wid;\n                        j++;\n                    }\n",
     "                    if (emojiEnd > 0) {   // jbr [C84]\n                        h += mDir * EmojiSprites.width(ascent(j));\n                        j = emojiEnd - 1;\n                    } else if (bm != null) {\n                        float bmAscent = ascent(j);\n                        float wid = bm.getWidth() * -bmAscent / bm.getHeight();\n                        h += mDir * wid;\n                        j++;\n                    }\n"),
], "jbr [C84]")

edit(T + "StaticLayout.java", [
    ("                for (int j = spanStart; j < spanEnd; j++) {\n                    char c = chs[j - paraStart];\n",
     "                int jbrEe;   // jbr [C84]\n                for (int j = spanStart; j < spanEnd; j++) {\n                    char c = chs[j - paraStart];\n"),
    ("                    } else if (c >= CHAR_FIRST_HIGH_SURROGATE && c <= CHAR_LAST_LOW_SURROGATE\n                            && j + 1 < spanEnd) {\n",
     "                    } else if (EmojiSprites.startsAt(chs, j - paraStart, spanEnd - paraStart)\n"
     "                            && (jbrEe = EmojiSprites.clusterEnd(chs, j - paraStart, spanEnd - paraStart)) > j - paraStart) {\n"
     "                        // jbr [C84]: one Emoji 18.0 cluster = one unbreakable sprite\n"
     "                        Paint whichPaint = spanned == null ? paint : mWorkPaint;\n"
     "                        w += EmojiSprites.width(whichPaint.ascent());\n"
     "                        hasTabOrEmoji = true;\n"
     "                        j = jbrEe + paraStart - 1;\n"
     "                    } else if (c >= CHAR_FIRST_HIGH_SURROGATE && c <= CHAR_LAST_LOW_SURROGATE\n                            && j + 1 < spanEnd) {\n"),
], "jbr [C84]")

edit(T + "Layout.java", [
    ("                if (chars[i] == '\\t') {\n                    hasTabs = true;\n",
     "                if (chars[i] == '\\t' || EmojiSprites.maybe(chars[i])) {   // jbr [C84]\n                    hasTabs = true;\n"),
], "jbr [C84]")
