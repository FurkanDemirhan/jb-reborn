package com.jbr.selftest.tests;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.os.health.HealthStats;
import android.os.health.SystemHealthManager;
import android.text.style.BulletSpan;
import android.view.KeyEvent;
import android.webkit.WebView;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.channels.AsynchronousFileChannel;
import java.nio.file.StandardOpenOption;
import java.security.Principal;
import java.util.UUID;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC221]: members that were placeholders. */
public class Api4Tests {
    private static Context context() throws Exception {
        if (android.os.Looper.myLooper() == null) android.os.Looper.prepare();
        Class<?> at = Class.forName("android.app.ActivityThread");
        return (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
    }

    public void testDrmWithoutScheme() throws Exception {
        final MediaPlayer mp = new MediaPlayer();
        try {
            assertThrows("prepareDrm", IllegalStateException.class, () -> mp.prepareDrm(UUID.randomUUID()));
            assertThrows("releaseDrm", MediaPlayer.NoDrmSchemeException.class, () -> mp.releaseDrm());
            assertThrows("property", MediaPlayer.NoDrmSchemeException.class, () -> mp.getDrmPropertyString("x"));
            assertThrows("restore", MediaPlayer.NoDrmSchemeException.class, () -> mp.restoreKeys(new byte[1]));
        } finally {
            mp.release();
        }
    }

    public void testAsynchronousChannelFromProvider() throws Exception {
        File f = File.createTempFile("ac221", ".bin", new File("/data/local/tmp"));
        try {
            java.util.Set<StandardOpenOption> options = java.util.EnumSet.of(StandardOpenOption.READ, StandardOpenOption.WRITE);
            AsynchronousFileChannel ch = f.toPath().getFileSystem().provider().newAsynchronousFileChannel(f.toPath(), options, null);
            assertEquals(Integer.valueOf(3), ch.write(ByteBuffer.wrap(new byte[] {1, 2, 3}), 0).get());
            assertEquals("size", 3L, ch.size());
            ch.close();
        } finally {
            f.delete();
        }
    }

    public void testHealthSnapshotIsEmptyNotNull() {
        HealthStats s = new SystemHealthManager().takeMyUidSnapshot();
        assertNotNull("snapshot", s);
        assertEquals("timers", 0, s.getTimerKeyCount());
        assertTrue("no timer", !s.hasTimer(10001));
    }

    public void testNullBindingDefault() throws Exception {
        ServiceConnection c = new ServiceConnection() {
            public void onServiceConnected(ComponentName n, android.os.IBinder s) { }
            public void onServiceDisconnected(ComponentName n) { }
        };
        ServiceConnection.class.getMethod("onNullBinding", android.content.ComponentName.class).invoke(c, (Object) null);
        ServiceConnection.class.getMethod("onBindingDied", android.content.ComponentName.class).invoke(c, (Object) null);
    }

    public void testPrincipalImplies() {
        final Principal p = () -> "a";
        javax.security.auth.Subject s = new javax.security.auth.Subject();
        assertTrue("empty subject", !p.implies(s));
        s.getPrincipals().add(p);
        assertTrue("member", p.implies(s));
    }

    public void testTypefaceFallback() {
        assertNotNull("fallback", new Typeface.Builder("/no/such/font.ttf").setFallback("sans-serif").build());
    }

    public void testNewTargetSizes() throws Exception {
        Context context = context();
        // no app is bound under app_process, so the Android 10 values apply (old-target apps keep 8 and 219)
        assertEquals("margin", 10L, new BulletSpan().getLeadingMargin(true));
        assertEquals("max key", 288L, KeyEvent.getMaxKeyCode());
    }

    public void testSmallAnswers() throws Exception {
        Context context = context();
        WebView.setDataDirectorySuffix("a/b");   // ignored, not thrown
        assertEquals("addAppTask", -1L, context.getSystemService(ActivityManager.class).addAppTask(null, null, null, null));
    }
}
