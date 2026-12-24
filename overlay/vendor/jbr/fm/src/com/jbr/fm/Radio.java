package com.jbr.fm;

import java.util.Arrays;

/** Chip-independent parts: bands, station picking and RDS decoding. Plain Java (tests/RadioTest). */
final class Radio {
    /** { low, high, step } in kHz. US channels sit on odd tenths. */
    static final int[][] BANDS = {
        { 87500, 108000, 100 },    // Europe
        { 87900, 107900, 200 },    // US
        { 76000, 90000, 100 },     // Japan
    };

    /** The channel after khz in direction dir (+1 or -1), wrapping at the band edges. */
    static int next(int khz, int dir, int[] band) {
        int f = khz + dir * band[2];
        return f > band[1] ? band[0] : f < band[0] ? band[1] : f;
    }

    interface Meter {
        /** Tunes to khz and returns the signal strength, or < 0 to give up. */
        int signal(int khz);
    }

    /** The next station from start in direction dir, or start if there is none. */
    static int seek(int start, int dir, int[] band, int threshold, Meter meter) {
        int previous = meter.signal(start);
        for (int f = next(start, dir, band); f != start; f = next(f, dir, band)) {
            int s = meter.signal(f);
            if (s < 0) {
                break;
            }
            // only a rising signal, so the edge of the station we leave does not count
            if (s >= threshold && s > previous) {
                for (int g = next(f, dir, band); ; g = next(g, dir, band)) {
                    int t = meter.signal(g);
                    if (t <= s) {
                        return f;
                    }
                    f = g;
                    s = t;
                }
            }
            previous = s;
        }
        return start;
    }

    /** The strongest local peaks at or above threshold, returned in frequency order. */
    static int[] pick(int[] khz, int[] signal, int threshold, int max) {
        int[] found = new int[khz.length];    // channel indices, strongest first
        int n = 0;
        for (int i = 0; i < khz.length; i++) {
            // a strong station also shows on its neighbours
            if (signal[i] < threshold || i > 0 && signal[i - 1] >= signal[i]
                    || i + 1 < khz.length && signal[i + 1] > signal[i]) {
                continue;
            }
            int j = n++;
            while (j > 0 && signal[found[j - 1]] < signal[i]) {
                found[j] = found[j - 1];
                j--;
            }
            found[j] = i;
        }
        int[] out = new int[Math.min(n, max)];
        for (int i = 0; i < out.length; i++) {
            out[i] = khz[found[i]];
        }
        Arrays.sort(out);
        return out;
    }

    /** RDS station name (group 0) and radio text (group 2). */
    static final class Rds {
        private final char[] mName = new char[8];
        private final char[] mText = new char[64];
        private int mPi;
        private int mNameParts;
        private int mTextFlag;
        private String mStation = "";
        private String mRadioText = "";

        Rds() {
            clear();
        }

        String name() {
            return mStation;
        }

        String text() {
            return mRadioText;
        }

        void clear() {
            Arrays.fill(mName, ' ');
            Arrays.fill(mText, ' ');
            mPi = 0;
            mNameParts = 0;
            mTextFlag = -1;
            mStation = "";
            mRadioText = "";
        }

        void add(int a, int b, int c, int d) {
            if (a == 0) {
                return;
            }
            if (a != mPi) {
                clear();
                mPi = a;
            }
            int type = b >> 12;
            boolean versionB = (b & 0x800) != 0;
            if (type == 0) {
                int part = b & 3;
                put(mName, part * 2, d >> 8);
                put(mName, part * 2 + 1, d);
                mNameParts |= 1 << part;
                if (mNameParts == 0xf) {    // show only a complete name
                    mStation = new String(mName).trim();
                }
            } else if (type == 2) {
                int flag = (b >> 4) & 1;
                if (flag != mTextFlag) {    // a new message starts
                    Arrays.fill(mText, ' ');
                    mTextFlag = flag;
                }
                int part = b & 0xf;
                if (versionB) {
                    put(mText, part * 2, d >> 8);
                    put(mText, part * 2 + 1, d);
                } else {
                    put(mText, part * 4, c >> 8);
                    put(mText, part * 4 + 1, c);
                    put(mText, part * 4 + 2, d >> 8);
                    put(mText, part * 4 + 3, d);
                }
                String s = new String(mText);
                int end = s.indexOf('\r');
                mRadioText = (end < 0 ? s : s.substring(0, end)).trim();
            }
        }

        // shortcut: bytes above 0x7e read as Latin-1, not the RDS character table; map it if names look wrong
        private static void put(char[] to, int at, int value) {
            int ch = value & 0xff;
            to[at] = ch == '\r' || ch >= 0x20 && ch != 0x7f ? (char) ch : ' ';
        }
    }
}
