package com.jbr.selftest.tests;

import android.media.MediaFormat;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC228]: behaviour-check rows that were real differences to Android 10. */
public class Behaviour4Tests {
    public void testUtcName() throws Exception {
        Locale locale = Locale.getDefault();
        TimeZone zone = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            for (Locale l : new Locale[] { Locale.US, Locale.GERMANY, new Locale("tr", "TR") }) {
                Locale.setDefault(l);
                assertEquals("Date.toString " + l, "Thu Jan 01 00:00:00 UTC 1970", new Date(0).toString());
                assertEquals("short name " + l, "UTC", TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT, l));
                SimpleDateFormat f = new SimpleDateFormat("yyyy HH zzz", l);
                assertEquals("parse UTC " + l, 0L, f.parse("1970 00 UTC").getTime());
            }
            assertEquals("long name", "Coordinated Universal Time",
                    TimeZone.getDefault().getDisplayName(false, TimeZone.LONG, Locale.US));
        } finally {
            Locale.setDefault(locale);
            TimeZone.setDefault(zone);
        }
    }

    public void testMediaFormatFeatures() {
        MediaFormat f = MediaFormat.createVideoFormat("video/avc", 16, 16);
        f.setFeatureEnabled("adaptive-playback", false);
        assertTrue("feature listed", f.getFeatures().contains("adaptive-playback"));
        assertEquals("one feature", 1, f.getFeatures().size());
        assertEquals("feature keys are not keys", 3, f.getKeys().size());
        assertTrue("mime key", f.getKeys().contains("mime"));
    }

    public void testValidWhileOnBody() {
        assertTrue("kept", new KeyGenParameterSpec.Builder("a", KeyProperties.PURPOSE_SIGN)
                .setUserAuthenticationValidWhileOnBody(true).build().isUserAuthenticationValidWhileOnBody());
    }
}
