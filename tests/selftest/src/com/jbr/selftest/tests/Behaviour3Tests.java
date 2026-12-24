package com.jbr.selftest.tests;

import android.app.Notification;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.ColorStateListDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.p2p.WifiP2pConfig;
import android.os.Bundle;
import android.os.Parcelable;
import android.view.accessibility.AccessibilityNodeInfo;

import java.io.ByteArrayInputStream;
import java.util.Calendar;
import java.util.zip.Deflater;
import java.util.zip.ZipInputStream;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC204]: differences to Android 10 found by the sharper behaviour check. */
public class Behaviour3Tests {
    private static final int[] PRESSED = { android.R.attr.state_pressed };

    private static ColorStateList stateful() {
        return new ColorStateList(new int[][] { PRESSED, {} }, new int[] { 0xffff0000, 0xff00ff00 });
    }

    public void testNotification() {
        assertEquals("usage", AudioAttributes.USAGE_NOTIFICATION, new Notification().audioAttributes.getUsage());
        android.content.Context c = null;
        try {
            c = (android.content.Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
        } catch (Exception ignored) { }
        if (c == null) return;   // the builder needs a context
        assertEquals("opaque", 0xff000007, new Notification.Builder(c).setColor(7).build().color);
        assertEquals("default", 0, new Notification.Builder(c).setColor(0).build().color);
        AudioAttributes a = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
        assertEquals("sound", AudioAttributes.USAGE_ALARM, new Notification.Builder(c).setSound(null, a).build().audioAttributes.getUsage());
    }

    public void testGraphicsDefaults() {
        assertTrue("premultiplied", new BitmapFactory.Options().inPremultiplied);
        Outline o = new Outline();
        o.setOval(new Rect(1, 2, 30, 40));
        assertTrue("oval radius", o.getRadius() < 0);
        assertFalse("oval rect", o.getRect(new Rect()));
        o.setOval(new Rect(0, 0, 10, 10));
        assertEquals("circle radius", 5.0, o.getRadius(), 0.001);

        Path p = new Path();
        p.moveTo(1, 2);
        assertTrue("point", p.isConvex());
        Path square = new Path();
        square.addRect(0, 0, 10, 10, Path.Direction.CW);
        assertTrue("rect", square.isConvex());
        Path bow = new Path();
        bow.moveTo(0, 0); bow.lineTo(10, 10); bow.lineTo(10, 0); bow.lineTo(0, 10); bow.close();
        assertFalse("bow tie", bow.isConvex());

        PathMeasure m = new PathMeasure();
        m.setPath(new Path(), true);
        assertFalse("empty path", m.isClosed());
        m.setPath(square, false);
        assertTrue("square", m.isClosed());
    }

    public void testDrawables() {
        BitmapDrawable empty = new BitmapDrawable();
        assertEquals("width", -1, empty.getIntrinsicWidth());
        assertEquals("height", -1, empty.getIntrinsicHeight());
        assertTrue("filter", empty.isFilterBitmap());

        ColorDrawable color = new ColorDrawable(7);
        color.setTintList(stateful());
        assertTrue("tint stateful", color.isStateful());

        GradientDrawable g = new GradientDrawable();
        g.setStroke(2, stateful());
        assertTrue("stroke stateful", g.isStateful());
        assertTrue("stroke follows", g.setState(PRESSED));
        g.setStroke(2, 0xff0000ff);
        assertFalse("plain stroke", g.isStateful());

        LayerDrawable l = new LayerDrawable(new Drawable[] { new ColorDrawable(1), new ColorDrawable(2) });
        l.setLayerSize(1, 8, 9);
        assertEquals("layer width", 8, l.getIntrinsicWidth());
        assertEquals("layer height", 9, l.getIntrinsicHeight());
        l.setPaddingRelative(1, 2, 3, 4);
        assertEquals("start", 1, l.getStartPadding());
        assertEquals("top", 2, l.getTopPadding());
        Rect r = new Rect();
        l.getPadding(r);
        assertEquals("padding", new Rect(1, 2, 3, 4), r);

        ColorStateListDrawable c = new ColorStateListDrawable(ColorStateList.valueOf(0xff000000));
        c.setColorFilter(7, android.graphics.PorterDuff.Mode.SRC_IN);
        assertEquals("filtered", android.graphics.PixelFormat.TRANSLUCENT, c.getOpacity());
    }

    public void testStreamTypes() {
        AudioAttributes a = new AudioAttributes.Builder().setLegacyStreamType(7 /* SYSTEM_ENFORCED */).build();
        assertEquals("content", AudioAttributes.CONTENT_TYPE_SONIFICATION, a.getContentType());
        assertEquals("flags", AudioAttributes.FLAG_AUDIBILITY_ENFORCED, a.getFlags());
        assertEquals("usage", AudioAttributes.USAGE_ASSISTANCE_SONIFICATION, a.getUsage());
        assertEquals("volume", AudioManager.STREAM_SYSTEM, a.getVolumeControlStream());
        AudioAttributes sco = new AudioAttributes.Builder().setLegacyStreamType(6).build();
        assertEquals("sco content", AudioAttributes.CONTENT_TYPE_SPEECH, sco.getContentType());
        assertEquals("sco volume", AudioManager.STREAM_VOICE_CALL, sco.getVolumeControlStream());
    }

    public void testWifiDefaults() {
        WifiConfiguration c = new WifiConfiguration();
        assertNotNull("group management", c.allowedGroupManagementCiphers);
        assertNotNull("suite b", c.allowedSuiteBCiphers);
        assertEquals("roaming", 0, c.roamingConsortiumIds.length);
        assertEquals("p2p address", "", new WifiP2pConfig().deviceAddress);
    }

    public void testBundleWithNullElements() {
        Bundle b = new Bundle();
        b.putParcelableArray("a", new Parcelable[2]);
        assertFalse("no fds", b.hasFileDescriptors());
    }

    public void testAccessibilityActions() {
        AccessibilityNodeInfo n = AccessibilityNodeInfo.obtain();
        n.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS);
        assertEquals("bits", AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, n.getActions());
        n.addAction(AccessibilityNodeInfo.ACTION_CLICK);
        assertEquals("list", 2, n.getActionList().size());
        assertTrue("click listed", n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK));
        n.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
        n.removeAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS);
        assertEquals("removed", 0, n.getActionList().size());
        n.recycle();
    }

    public void testCalendarBuilderWithoutFields() {
        assertEquals("year", 1970, new Calendar.Builder().build().get(Calendar.YEAR));
    }

    public void testZip() throws Exception {
        assertNull("empty", new ZipInputStream(new ByteArrayInputStream(new byte[0])).getNextEntry());
        assertNull("cut off", new ZipInputStream(new ByteArrayInputStream(new byte[] { 'P', 'K', 3, 4, 0 })).getNextEntry());
        Deflater d = new Deflater();
        d.setDictionary(new byte[] { 7, 7 });
        assertEquals("read", 0, d.getBytesRead());
        assertEquals("total in", 0, d.getTotalIn());
        d.end();
    }
}
