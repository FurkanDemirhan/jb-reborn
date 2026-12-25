/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.text;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemProperties;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * jbr [C84]: Emoji 18.0 as sprites. /system/fonts/emoji18.bin (scripts/emoji/pack-sprites.py: every fully-qualified sequence of
 * Unicode Emoji 18.0 -> one 64x64 PNG from Noto Color Emoji) is looked up by the text stack (StaticLayout width + TextLine draw/measure)
 * so ZWJ families, skin tones, flags, keycaps and tag sequences are one coloured glyph with one advance. No asset (or
 * persist.jbr.emoji=0) = unchanged behaviour. Index is parsed lazily on the first text that may contain emoji; sprites are decoded on
 * demand into a 64-entry LRU (about 1 MB at most).
 * @hide
 */
public final class EmojiSprites {
    private static final String TAG = "EmojiSprites";
    private static final String PATH = "/system/fonts/emoji18.bin";
    /** Sprite box height as a multiple of |ascent| (Noto glyphs are ~1.17 em tall, text ascent is ~0.93 em). */
    public static final float SCALE = 1.25f;

    private static volatile boolean sLoaded;
    private static volatile boolean sOk;
    private static HashMap<String, Integer> sIndex;   // UTF-16 sequence -> sprite id
    // jbr [AC217]: first code point -> bit set of the sequence lengths in the index, so that other lengths are not tried
    private static android.util.SparseIntArray sLengths;
    private static int sMaxLen = 1;                   // longest sequence in UTF-16 chars
    private static boolean[] sFirstBmp = new boolean[0x3300];   // possible BMP first chars below U+3300
    private static boolean sFirstSurrogate;
    private static long[] sOffsets;
    private static long sDataStart;
    private static RandomAccessFile sFile;
    private static final LinkedHashMap<Integer, Bitmap> sLru = new LinkedHashMap<Integer, Bitmap>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer, Bitmap> e) { return size() > 64; }
    };

    private EmojiSprites() { }

    /** True once the asset is loaded; loads on first call. */
    public static boolean available() {
        if (sLoaded) return sOk;
        return loadOnce();
    }

    private static synchronized boolean loadOnce() {
        if (!sLoaded) load();
        return sOk;
    }

    private static void load() {
        try {
            if (SystemProperties.getInt("persist.jbr.emoji", 1) != 0) sOk = parse();
        } finally {
            sLoaded = true;
        }
    }

    /**
     * jbr [AC216]: called by the zygote, so that all processes share one copy of the index (about 0.4 MB of heap
     * each otherwise). Opens no file that would be left to the forked processes.
     *
     * @hide
     */
    public static void preload() {
        if (SystemProperties.getInt("persist.jbr.emoji", 1) != 0) parse();
    }

    /** jbr [AC216]: reads the index in front of the sprites as a stream, not through a 4 MB buffer. */
    private static synchronized boolean parse() {
        if (sIndex != null) return true;
        DataInputStream in = null;
        try {
            java.io.File f = new java.io.File(PATH);
            if (!f.exists()) return false;
            in = new DataInputStream(new BufferedInputStream(new FileInputStream(f), 8192));
            byte[] head = new byte[8];
            in.readFully(head);
            if (head[0] != 'J' || head[1] != 'E' || head[2] != 'M' || head[3] != '1') return false;
            int nseq = in.readInt();
            int nsprite = in.readInt();
            long pos = 16;
            HashMap<String, Integer> idx = new HashMap<String, Integer>(nseq * 2);
            int max = 1;
            StringBuilder sb = new StringBuilder(32);
            android.util.SparseIntArray lengths = new android.util.SparseIntArray(2048);
            for (int i = 0; i < nseq; i++) {
                int n = in.readUnsignedByte();
                sb.setLength(0);
                for (int k = 0; k < n; k++) {
                    int cp = (in.readUnsignedByte() << 16) | in.readUnsignedShort();
                    sb.appendCodePoint(cp);
                    if (k == 0) {
                        if (cp >= 0x10000) sFirstSurrogate = true;
                        else if (cp < sFirstBmp.length) sFirstBmp[cp] = true;
                    }
                }
                idx.put(sb.toString(), in.readUnsignedShort());
                if (n > 0) {
                    int first = sb.codePointAt(0);
                    // 32 chars and more would not fit: try every length for such a first code point
                    lengths.put(first, lengths.get(first) | (sb.length() < 32 ? 1 << sb.length() : -1));
                }
                pos += 3 * n + 3;
                if (sb.length() > max) max = sb.length();
            }
            long[] offs = new long[nsprite + 1];
            for (int i = 0; i <= nsprite; i++) offs[i] = in.readInt() & 0xffffffffL;
            sMaxLen = max;
            sOffsets = offs;
            sDataStart = pos + 4L * (nsprite + 1);
            sLengths = lengths;
            sIndex = idx;
            Log.i(TAG, "Emoji sprites loaded: " + nseq + " sequences, " + nsprite + " sprites");
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "emoji asset unusable", t);
            return false;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (java.io.IOException e) {
                    Log.w(TAG, "close", e);
                }
            }
        }
    }

    /** Cheap per-char test used to flag a line "may contain emoji" (ASCII keycap bases are found via U+20E3/U+FE0F instead). */
    public static boolean maybe(char c) {
        if (c < 0x203C) return false;
        if (!available()) return false;
        return maybeLoaded(c);
    }

    private static boolean maybeLoaded(char c) {
        // jbr [AC216]: digits, # and * start keycaps only, which U+FE0F / U+20E3 flag; else every number takes the emoji path
        if (c < 0x80) return false;
        if (c >= 0xD83C && c <= 0xD83E) return true;               // U+1F000..U+1FBFF (SMP emoji, flags)
        if (c == 0xFE0F || c == 0x200D || c == 0x20E3) return true;
        return c < sFirstBmp.length && sFirstBmp[c];
    }

    private static boolean isClusterBodyChar(char c) {
        return c == 0x200D || c == 0xFE0F || c == 0x20E3
                || (c >= 0xD800 && c <= 0xDFFF)
                || maybeLoaded(c);
    }

    private static boolean isKeycapOrSignPrefix(char c, char next) {
        if (c == '#' || c == '*' || (c >= '0' && c <= '9')) {
            return next == 0xFE0F || next == 0x20E3;
        }
        return (c == 0xA9 || c == 0xAE) && next == 0xFE0F;
    }

    /** True if an emoji cluster may start at chs[i] (handles ASCII keycap bases with their context). */
    public static boolean startsAt(char[] chs, int i, int end) {
        char c = chs[i];
        if (c < 0x80) {
            return (c == '#' || c == '*' || (c >= '0' && c <= '9')) && i + 1 < end
                    && (chs[i + 1] == 0xFE0F || chs[i + 1] == 0x20E3) && available();
        }
        if (c == 0xA9 || c == 0xAE) {   // (c) and (r) are emoji only with VS16
            return i + 1 < end && chs[i + 1] == 0xFE0F && available();
        }
        return maybe(c);
    }

    /** @hide */
    public static boolean startsAt(CharSequence cs, int i, int end) {
        char c = cs.charAt(i);
        if (c < 0x80) {
            return (c == '#' || c == '*' || (c >= '0' && c <= '9')) && i + 1 < end
                    && (cs.charAt(i + 1) == 0xFE0F || cs.charAt(i + 1) == 0x20E3) && available();
        }
        if (c == 0xA9 || c == 0xAE) {
            return i + 1 < end && cs.charAt(i + 1) == 0xFE0F && available();
        }
        return maybe(c);
    }

    /** True if any char in [start,end) may belong to an emoji cluster (callers then use clusterEnd). */
    public static boolean mayContain(char[] chs, int start, int end) {
        if (start >= end || !available()) return false;
        for (int i = start; i < end; i++) if (maybeLoaded(chs[i])) return true;
        return false;
    }

    /** @hide */
    public static boolean mayContain(CharSequence cs, int start, int end) {
        if (start >= end || !available()) return false;
        for (int i = start; i < end; i++) if (maybeLoaded(cs.charAt(i))) return true;
        return false;
    }

    /** End (exclusive) of the longest emoji sequence that starts at i, or i if none. */
    public static int clusterEnd(char[] chs, int i, int end) {
        if (i >= end || !startsAt(chs, i, end)) return i;
        int limit = Math.min(end, i + sMaxLen);
        final int lengths = sLengths.get(Character.codePointAt(chs, i, end));
        for (int e = limit; e > i; e--) {
            if (e < end && Character.isLowSurrogate(chs[e])) continue;   // never split a pair
            if (e - i < 32 && (lengths & (1 << (e - i))) == 0) continue;
            if (sIndex.containsKey(new String(chs, i, e - i))) return e;
        }
        return i;
    }

    /** Same for a CharSequence (used by StaticLayout's paragraph array: pass the char[]; this is for Spanned callers). */
    public static int clusterEnd(CharSequence cs, int i, int end) {
        if (i >= end || !startsAt(cs, i, end)) return i;
        char[] tmp = new char[Math.min(end - i, sMaxLen)];
        for (int k = 0; k < tmp.length; k++) tmp[k] = cs.charAt(i + k);
        int e = clusterEnd(tmp, 0, tmp.length);
        return e == 0 ? i : i + e;
    }

    private static long findClusterRange(CharSequence cs, int minStart, int maxEnd, int offset, boolean lookAtOffset) {
        if (!available()) return -1L;
        int targetLo = lookAtOffset ? offset : offset - 1;
        if (targetLo < minStart || targetLo >= maxEnd) return -1L;
        char tc = cs.charAt(targetLo);
        if (!isClusterBodyChar(tc) && !(targetLo + 1 < maxEnd && isKeycapOrSignPrefix(tc, cs.charAt(targetLo + 1)))) {
            return -1L;
        }
        int p = targetLo;
        while (p > minStart && (targetLo - p) < 2048) {
            char prev = cs.charAt(p - 1);
            if (isClusterBodyChar(prev)) {
                p--;
            } else if (isKeycapOrSignPrefix(prev, cs.charAt(p))) {
                p--;
                break;
            } else {
                break;
            }
        }
        int i = p;
        while (i <= targetLo && i < maxEnd) {
            int ee = clusterEnd(cs, i, maxEnd);
            if (ee > i) {
                if (i <= targetLo && targetLo < ee) {
                    return (((long) i) << 32) | (ee & 0xFFFFFFFFL);
                }
                i = ee;
            } else {
                char c = cs.charAt(i);
                if (Character.isHighSurrogate(c) && i + 1 < maxEnd && Character.isLowSurrogate(cs.charAt(i + 1))) {
                    i += 2;
                } else {
                    i++;
                }
            }
        }
        return -1L;
    }

    private static long findClusterRange(char[] chs, int minStart, int maxEnd, int offset, boolean lookAtOffset) {
        if (!available()) return -1L;
        int targetLo = lookAtOffset ? offset : offset - 1;
        if (targetLo < minStart || targetLo >= maxEnd) return -1L;
        char tc = chs[targetLo];
        if (!isClusterBodyChar(tc) && !(targetLo + 1 < maxEnd && isKeycapOrSignPrefix(tc, chs[targetLo + 1]))) {
            return -1L;
        }
        int p = targetLo;
        while (p > minStart && (targetLo - p) < 2048) {
            char prev = chs[p - 1];
            if (isClusterBodyChar(prev)) {
                p--;
            } else if (isKeycapOrSignPrefix(prev, chs[p])) {
                p--;
                break;
            } else {
                break;
            }
        }
        int i = p;
        while (i <= targetLo && i < maxEnd) {
            int ee = clusterEnd(chs, i, maxEnd);
            if (ee > i) {
                if (i <= targetLo && targetLo < ee) {
                    return (((long) i) << 32) | (ee & 0xFFFFFFFFL);
                }
                i = ee;
            } else {
                char c = chs[i];
                if (Character.isHighSurrogate(c) && i + 1 < maxEnd && Character.isLowSurrogate(chs[i + 1])) {
                    i += 2;
                } else {
                    i++;
                }
            }
        }
        return -1L;
    }

    /** jbr [C102]: start of emoji cluster ending at or enclosing `offset`, or -1. @hide */
    public static int offsetBefore(CharSequence cs, int minStart, int maxEnd, int offset) {
        long r = findClusterRange(cs, minStart, maxEnd, offset, false);
        return r < 0 ? -1 : (int) (r >>> 32);
    }

    /** @hide */
    public static int offsetBefore(char[] chs, int minStart, int maxEnd, int offset) {
        long r = findClusterRange(chs, minStart, maxEnd, offset, false);
        return r < 0 ? -1 : (int) (r >>> 32);
    }

    /** jbr [C102]: end of emoji cluster starting at or enclosing `offset`, or -1. @hide */
    public static int offsetAfter(CharSequence cs, int minStart, int maxEnd, int offset) {
        long r = findClusterRange(cs, minStart, maxEnd, offset, true);
        return r < 0 ? -1 : (int) r;
    }

    /** @hide */
    public static int offsetAfter(char[] chs, int minStart, int maxEnd, int offset) {
        long r = findClusterRange(chs, minStart, maxEnd, offset, true);
        return r < 0 ? -1 : (int) r;
    }

    /** jbr [C102]: cluster start if `offset` lies strictly inside an emoji cluster, else -1. @hide */
    public static int clusterStartAt(CharSequence cs, int minStart, int maxEnd, int offset) {
        long r = findClusterRange(cs, minStart, maxEnd, offset, true);
        if (r < 0) return -1;
        int start = (int) (r >>> 32);
        int end = (int) r;
        return (start < offset && offset < end) ? start : -1;
    }

    /** Sprite bitmap for chs[i,e) (a range returned by clusterEnd), or null. */
    public static Bitmap bitmap(char[] chs, int i, int e) {
        if (!available()) return null;
        Integer id = sIndex.get(new String(chs, i, e - i));
        if (id == null) return null;
        synchronized (EmojiSprites.class) {
            Bitmap b = sLru.get(id);
            if (b != null) return b;
            try {
                int n = (int) (sOffsets[id + 1] - sOffsets[id]);
                byte[] data = new byte[n];
                if (sFile == null) sFile = new RandomAccessFile(PATH, "r");   // jbr [AC216]: per process, at first use
                sFile.seek(sDataStart + sOffsets[id]);
                sFile.readFully(data);
                b = BitmapFactory.decodeByteArray(data, 0, n);
                if (b != null) sLru.put(id, b);
                return b;
            } catch (Throwable t) {
                Log.w(TAG, "sprite " + id, t);
                return null;
            }
        }
    }

    private static android.graphics.Paint sPaint;

    /** Paint for drawing sprites (bilinear filtering). */
    public static synchronized android.graphics.Paint paint() {
        if (sPaint == null) sPaint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG | android.graphics.Paint.ANTI_ALIAS_FLAG);
        return sPaint;
    }

    /** Advance of a sprite for a paint whose ascent is `ascent` (negative): square box, SCALE x |ascent|. */
    public static float width(float ascent) {
        return -ascent * SCALE;
    }
}
