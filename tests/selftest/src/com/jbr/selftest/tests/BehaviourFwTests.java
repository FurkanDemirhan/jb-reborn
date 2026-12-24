package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.app.DownloadManager;
import android.app.Notification;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.ColorFilter;
import android.graphics.Movie;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.LevelListDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.text.format.Formatter;
import android.util.LongSparseArray;
import android.util.Patterns;
import android.util.SparseArray;
import android.util.UtilConfig;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;

import java.io.FileDescriptor;
import java.io.InputStream;
import java.util.Calendar;
import java.util.GregorianCalendar;

/** Public 4.2 methods that must behave like Android 10 (docs/api-tracker/behaviour.csv, android.* rows). */
public class BehaviourFwTests {

    private static void checkAlphaAndFilter(Drawable d) {
        ColorFilter cf = new PorterDuffColorFilter(0xff00ff00, PorterDuff.Mode.SRC_ATOP);
        String n = d.getClass().getSimpleName();
        d.setAlpha(77);
        // a colour's own alpha is multiplied in: 255 * 77 >> 8 = 76, also on Android 10
        assertEquals(n + " getAlpha", d instanceof ColorDrawable ? 76 : 77, d.getAlpha());
        d.setColorFilter(cf);
        assertSame(n + " getColorFilter", cf, d.getColorFilter());
    }

    public void testDrawableGetters() {
        Bitmap b = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        checkAlphaAndFilter(new BitmapDrawable(b));
        checkAlphaAndFilter(new GradientDrawable());
        checkAlphaAndFilter(new ShapeDrawable());
        checkAlphaAndFilter(new LayerDrawable(new Drawable[] { new BitmapDrawable(b) }));
        checkAlphaAndFilter(new LevelListDrawable());
        checkAlphaAndFilter(new ColorDrawable(0xff000000));
    }

    public void testGradientOpacityAndAnimationDefault() {
        GradientDrawable g = new GradientDrawable();
        assertEquals("unfilled", PixelFormat.TRANSLUCENT, g.getOpacity());
        g.setColor(0xff112233);
        assertEquals("solid rect", PixelFormat.OPAQUE, g.getOpacity());
        g.setCornerRadius(3f);
        assertEquals("rounded", PixelFormat.TRANSLUCENT, g.getOpacity());
        assertFalse("AnimationDrawable loops by default", new AnimationDrawable().isOneShot());
    }

    public void testBadInputsReturnNull() throws Exception {
        assertNull("invalid fd", BitmapFactory.decodeFileDescriptor(new FileDescriptor()));
        assertNull("region null stream", BitmapRegionDecoder.newInstance((InputStream) null, false));
        assertNull("movie null stream", Movie.decodeStream(null));
        assertNotNull("clone without actions", new Notification().clone());
    }

    public void testText() {
        assertEquals("elapsed", "00:00", DateUtils.formatElapsedTime(0));
        assertEquals("elapsed", "01:05", DateUtils.formatElapsedTime(65));
        Calendar c = new GregorianCalendar(2000, 0, 2, 8, 0, 0);
        assertEquals("H", "08", DateFormat.format("HH", c).toString());
    }

    public void testFileSize() throws Exception {
        assertEquals("zero", "0 B", Formatter.formatFileSize(RoundSDevice.ctx(), 0));
        assertEquals("SI", "1.50 kB", Formatter.formatFileSize(RoundSDevice.ctx(), 1500));
    }

    public void testLayoutDirectionAndMeasureSpec() {
        Configuration cfg = new Configuration();
        cfg.screenLayout = 0;
        assertEquals("config", View.LAYOUT_DIRECTION_LTR, cfg.getLayoutDirection());
        assertEquals("margins", View.LAYOUT_DIRECTION_LTR,
                new ViewGroup.MarginLayoutParams(1, 1).getLayoutDirection());
        assertEquals("strict spec", View.MeasureSpec.EXACTLY | 7,
                View.MeasureSpec.makeMeasureSpec(7, View.MeasureSpec.EXACTLY));
        assertEquals("masked", 7, View.MeasureSpec.makeMeasureSpec(7, 7));
    }

    public void testIntent() throws Exception {
        assertEquals("empty", "", new Intent().toUri(0));
        Intent i = new Intent("a.b").setIdentifier("x y");
        assertEquals("uri", "x y", Intent.parseUri(i.toUri(0), 0).getIdentifier());
        assertFalse("identity", i.filterEquals(new Intent("a.b")));
        assertEquals("parcel", "x y", ((Intent) roundtrip(i)).getIdentifier());
    }

    private static Parcelable roundtrip(Parcelable in) {
        Parcel p = Parcel.obtain();
        p.writeParcelable(in, 0);
        p.setDataPosition(0);
        Parcelable out = p.readParcelable(BehaviourFwTests.class.getClassLoader());
        p.recycle();
        return out;
    }

    public void testParcelsKeepFields() {
        Location l = new Location("x");
        l.setVerticalAccuracyMeters(3f);
        Location out = (Location) roundtrip(l);
        assertTrue("vertical accuracy kept", out.hasVerticalAccuracy() && out.getVerticalAccuracyMeters() == 3f);
        l.reset();
        assertFalse("reset", l.hasVerticalAccuracy());
    }

    public void testToStrings() {
        SparseArray<String> a = new SparseArray<String>();
        a.put(1, "one");
        assertEquals("SparseArray", "{1=one}", a.toString());
        assertEquals("LongSparseArray", "{}", new LongSparseArray<String>().toString());
        Bundle b = new Bundle();
        b.putByteArray("k", new byte[] { 1, 2 });
        assertEquals("Bundle", "Bundle[{k=[1, 2]}]", b.toString());
        assertEquals("unknown event", "", AccessibilityEvent.eventTypeToString(0));
        assertEquals("two events", "[TYPE_VIEW_CLICKED, TYPE_VIEW_LONG_CLICKED]",
                AccessibilityEvent.eventTypeToString(3));
    }

    public void testOldTargetKeeps42() {
        int old = UtilConfig.sTargetSdk;
        UtilConfig.sTargetSdk = 17;
        try {
            assertTrue("one-shot", new AnimationDrawable().isOneShot());
            assertEquals("loose spec", 14, View.MeasureSpec.makeMeasureSpec(7, 7));
            assertEquals("elapsed", "0:00", DateUtils.formatElapsedTime(0));
        } finally {
            UtilConfig.sTargetSdk = old;
        }
    }

    public void testPatterns() {
        assertTrue("new TLD", Patterns.WEB_URL.matcher("https://example.app/x").matches());
        assertTrue("3-char phone", Patterns.PHONE.matcher("123").matches());
        assertFalse("autolink skips unknown TLDs", Patterns.AUTOLINK_WEB_URL.matcher("readme.zzqq").matches());
        assertTrue("domain", Patterns.DOMAIN_NAME.matcher("example.dev").matches());
    }

    public void testDownloadDestination() {
        DownloadManager.Request r = new DownloadManager.Request(Uri.parse("http://example.com/a"));
        try {
            r.setDestinationInExternalFilesDir(RoundSDevice.ctx(), null, "a");
        } catch (IllegalStateException expected) {
            // no external files dir for this uid: Android 10 throws the same, not an NPE
        } catch (Exception e) {
            if (e instanceof NullPointerException) fail("NPE: " + e);
        }
    }
}
