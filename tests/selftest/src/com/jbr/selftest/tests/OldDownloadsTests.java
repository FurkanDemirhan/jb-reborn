package com.jbr.selftest.tests;

import com.android.internal.view.JbrOldDownloads;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC212]: what the automatic clean-up of the Download folder may remove. */
public class OldDownloadsTests {
    private static final long DAY = 86400000L, NOW = 1000 * DAY;

    public OldDownloadsTests() {
    }

    private static boolean old(String name, int age, int days) {
        return JbrOldDownloads.expired(name, NOW - age * DAY, NOW, days);
    }

    public void testSelection() {
        assertTrue("old file", old("setup.apk", 31, 30));
        assertTrue("no extension", old("README", 91, 90));
        assertFalse("used recently", old("setup.apk", 29, 30));
        assertFalse("off", old("setup.apk", 900, 0));
        assertFalse("photo", old("IMG_1.JPG", 900, 30));
        assertFalse("video", old("clip.mp4", 900, 30));
        assertFalse("hidden", old(".nomedia", 900, 30));
        assertFalse("time unknown", JbrOldDownloads.expired("a.zip", 0, NOW, 30));
        assertFalse("time in the future", old("a.zip", -5, 30));
    }
}
