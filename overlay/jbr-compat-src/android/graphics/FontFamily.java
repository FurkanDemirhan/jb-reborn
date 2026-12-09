/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.graphics;

import android.content.res.AssetManager;
import android.graphics.fonts.FontVariationAxis;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/**
 * jbr [compat, hidden API 26]: font family builder used by AndroidX (TypefaceCompatApi26Impl/28Impl, ResourcesCompat.getFont,
 * i.e. every res/font font of a minSdk >= 26 app) through reflection. 4.2 has no font families: each added font becomes a
 * Typeface of its own (APK/asset fonts and buffers are written once to the app's cache dir and loaded with
 * Typeface.createFromFile); Typeface.createFromFamiliesWithDefault picks the closest weight/italic. C37.
 * shortcut: no variation axes, no ttc index > 0, no fallback chain beyond the system default.
 * @hide
 */
public class FontFamily {
    private static final String TAG = "FontFamily";
    final ArrayList<Typeface> mFonts = new ArrayList<Typeface>();
    final ArrayList<int[]> mStyles = new ArrayList<int[]>();   // {weight, italic}

    public FontFamily() {
    }

    public FontFamily(String langs, int variant) {
    }

    public FontFamily(String[] langs, int variant) {
    }

    public boolean addFontFromAssetManager(AssetManager mgr, String path, int cookie, boolean isAsset, int ttcIndex,
            int weight, int isItalic, FontVariationAxis[] axes) {
        InputStream in = null;
        try {
            in = isAsset ? mgr.open(path) : mgr.openNonAsset(cookie, path);
            return add(in, path, weight, isItalic);
        } catch (IOException e) {
            Log.w(TAG, "font " + path + ": " + e);
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    public boolean addFontFromBuffer(ByteBuffer font, int ttcIndex, FontVariationAxis[] axes, int weight, int italic) {
        if (font == null) return false;
        ByteBuffer b = font.duplicate();
        b.rewind();
        byte[] data = new byte[b.remaining()];
        b.get(data);
        return addBytes(data, "buffer", weight, italic);
    }

    public boolean freeze() {
        return !mFonts.isEmpty();
    }

    public void abortCreation() {
        mFonts.clear();
        mStyles.clear();
    }

    private boolean add(InputStream in, String name, int weight, int italic) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        for (int r; (r = in.read(buf)) > 0; ) bos.write(buf, 0, r);
        return addBytes(bos.toByteArray(), name, weight, italic);
    }

    private boolean addBytes(byte[] data, String name, int weight, int italic) {
        try {
            File dir = new File(System.getProperty("java.io.tmpdir", "/data/local/tmp"), "jbr-fonts");
            if (!dir.isDirectory() && !dir.mkdirs()) return false;
            // content-addressed: the same font is written once per app and never changes under a live Typeface
            File f = new File(dir, Integer.toHexString(java.util.Arrays.hashCode(data)) + "-" + data.length + ".ttf");
            if (!f.exists() || f.length() != data.length) {
                File tmp = new File(dir, f.getName() + ".tmp");
                FileOutputStream out = new FileOutputStream(tmp);
                try { out.write(data); } finally { out.close(); }
                if (!tmp.renameTo(f)) return false;
            }
            Typeface t = Typeface.createFromFile(f);
            if (t == null) return false;
            mFonts.add(t);
            mStyles.add(new int[] { weight, italic });
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "font " + name + ": " + e);   // native "font not found" etc.
            return false;
        } catch (IOException e) {
            Log.w(TAG, "font " + name + ": " + e);
            return false;
        }
    }

    /** closest font to (weight, italic); weight/italic -1 = "resolve from the font" -> first font */
    Typeface jbrBest(int weight, int italic) {
        Typeface best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int i = 0; i < mFonts.size(); i++) {
            int[] st = mStyles.get(i);
            int w = st[0] <= 0 ? 400 : st[0];
            int score = (weight < 0 ? 0 : Math.abs(w - weight)) + (italic < 0 || (st[1] == 1) == (italic == 1) ? 0 : 1000);
            if (score < bestScore) { bestScore = score; best = mFonts.get(i); }
        }
        return best;
    }
}
