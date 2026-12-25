package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.app.Notification;
import android.content.res.Configuration;
import android.graphics.HardwareRenderer;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.telephony.data.ApnSetting;
import android.util.UtilConfig;
import android.view.KeyEvent;

import java.net.InetAddress;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** jbr [AC190]: second round of docs/api-tracker/behaviour.csv, expectations from the android10 column. */
public class BehaviourApiTests {

    public void testDeadChar() {
        assertEquals("same twice", 7, KeyEvent.getDeadChar(7, 7));
        assertEquals("then space", 0x02cb, KeyEvent.getDeadChar(0x02cb, ' '));
        assertEquals("composes", 0x00e8, KeyEvent.getDeadChar(0x02cb, 'e'));
    }

    public void testWearableExtenderClone() {
        Notification.WearableExtender w = new Notification.WearableExtender().setContentAction(3);
        Notification.WearableExtender c = w.clone();
        assertTrue("a copy", c != w);
        assertEquals("content action", 3, c.getContentAction());
        c.setContentAction(5);
        assertEquals("original kept", 3, w.getContentAction());
    }

    public void testRenderRequest() {
        HardwareRenderer.FrameRenderRequest r = new HardwareRenderer().createRenderRequest();
        assertNotNull("request", r);
        // jbr [AC207]: without a surface Android 10 (DrawFrameTask) reports a lost surface and drops the frame
        assertEquals("sync", HardwareRenderer.SYNC_LOST_SURFACE_REWARD_IF_FOUND | HardwareRenderer.SYNC_FRAME_DROPPED,
                r.setWaitForPresent(true).syncAndDraw());
    }

    public void testUnlistedCodecType() {
        MediaCodecInfo[] all = new MediaCodecList(MediaCodecList.ALL_CODECS).getCodecInfos();
        if (all.length == 0) skip("no codecs");
        final MediaCodecInfo info = all[0];
        assertNotNull("listed type", info.getCapabilitiesForType(info.getSupportedTypes()[0]));
        assertThrows("unlisted type", IllegalArgumentException.class, () -> info.getCapabilitiesForType("Hello World 42"));
    }

    public void testApnProxyHostName() throws Exception {
        InetAddress a = InetAddress.getByAddress("localhost", new byte[] {127, 0, 0, 1});
        ApnSetting s = new ApnSetting.Builder().setApnName("a").setEntryName("e").setApnTypeBitmask(ApnSetting.TYPE_DEFAULT)
                .setProxyAddress(a).setMmsProxyAddress(a).build();
        assertEquals("proxy", "localhost", s.getProxyAddressAsString());
        assertEquals("mms proxy", "localhost", s.getMmsProxyAddressAsString());
    }

    public void testNewConfigurationKeepsFontScale() {
        int old = UtilConfig.sTargetSdk;
        try {
            UtilConfig.sTargetSdk = 29;
            Configuration override = new Configuration();
            assertEquals("unset", 0.0, override.fontScale, 0);
            Configuration base = new Configuration();
            base.fontScale = 1.3f;
            base.updateFrom(override);
            assertEquals("user size kept", 1.3, base.fontScale, 0.001);
            UtilConfig.sTargetSdk = 17;
            assertEquals("old apps", 1.0, new Configuration().fontScale, 0);
        } finally {
            UtilConfig.sTargetSdk = old;
        }
    }

    /** AC179 added the names; the r126 probe still read GMT+00:00 for the default locale, so check that path. */
    public void testUtcDateToString() {
        TimeZone zone = TimeZone.getDefault();
        Locale locale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            assertEquals("Date.toString", "Thu Jan 01 00:00:00 UTC 1970", new Date(0).toString());
        } finally {
            Locale.setDefault(locale);
            TimeZone.setDefault(zone);
        }
    }
}
