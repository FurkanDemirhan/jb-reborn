package com.jbr.selftest.tests;

import android.media.AudioAttributes;
import android.media.AudioManager;

import static com.jbr.selftest.JbrCheck.assertEquals;

/** jbr [AC208]: where accessibility audio goes. Changes nothing; holds with and without a service that asks. */
public class AccessibilityVolumeTests {

    public void testStreamMapping() throws Exception {
        boolean separate = "1".equals(Class.forName("android.os.SystemProperties")
                .getMethod("get", String.class).invoke(null, "sys.jbr.a11y_volume"));
        AudioAttributes a = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY).build();
        assertEquals("stream of accessibility audio", separate ? 9 : AudioManager.STREAM_MUSIC,
                a.getVolumeControlStream());
    }
}
