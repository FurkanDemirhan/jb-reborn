package com.jbr.selftest.tests;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.pdf.PdfDocument;
import android.print.PageRange;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.*;

/** Ripple highlight (API 21) and the WebView print helpers. */
public class VisFixTests {
    private static final int[] PRESSED = { android.R.attr.state_enabled, android.R.attr.state_pressed };
    private static final int[] IDLE = { android.R.attr.state_enabled };
    private static final int[] DISABLED = { android.R.attr.state_pressed };
    private static final ColorStateList RED = ColorStateList.valueOf(Color.RED);

    private static Bitmap draw(Drawable d) {
        Bitmap b = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, 100, 100);
        d.draw(new Canvas(b));
        return b;
    }

    private static RippleDrawable pressed(RippleDrawable d) {
        d.setState(PRESSED);
        return d;
    }

    public void testRippleHighlightsOnlyWhilePressed() {
        RippleDrawable d = new RippleDrawable(RED, new ColorDrawable(Color.BLACK), null);
        assertEquals("idle", Color.BLACK, draw(d).getPixel(50, 50));
        d.setState(PRESSED);
        assertTrue("pressed", Color.red(draw(d).getPixel(50, 50)) > 60);
        d.setState(IDLE);
        d.jumpToCurrentState();
        assertEquals("released", Color.BLACK, draw(d).getPixel(50, 50));
        d.setState(DISABLED);
        assertEquals("disabled", Color.BLACK, draw(d).getPixel(50, 50));
    }

    public void testRippleMaskShapes() {
        GradientDrawable oval = new GradientDrawable();
        oval.setShape(GradientDrawable.OVAL);
        oval.setColor(Color.WHITE);
        Bitmap b = draw(pressed(new RippleDrawable(RED, null, oval)));
        assertEquals("corner", 0, b.getPixel(1, 1));
        assertTrue("centre is red", Color.red(b.getPixel(50, 50)) > 200 && Color.green(b.getPixel(50, 50)) < 20);
        b = draw(pressed(new RippleDrawable(RED, null, new ColorDrawable(Color.WHITE))));
        assertTrue("colour mask covers the corner", Color.alpha(b.getPixel(1, 1)) > 0);
    }

    public void testRippleUnboundedRadius() {
        RippleDrawable d = new RippleDrawable(RED, null, null);
        d.setRadius(20);
        Bitmap b = draw(pressed(d));
        assertTrue("centre", Color.alpha(b.getPixel(50, 50)) > 0);
        assertEquals("outside the radius", 0, b.getPixel(50, 5));
    }

    public void testRippleStateIsSharedAndSurvivesMutate() {
        RippleDrawable d = new RippleDrawable(RED, null, null);
        d.setRadius(20);
        RippleDrawable copy = (RippleDrawable) d.getConstantState().newDrawable();
        assertEquals("radius", 20, copy.getRadius());
        assertTrue("colour", Color.alpha(draw(pressed(copy)).getPixel(50, 50)) > 0);
        RippleDrawable own = (RippleDrawable) copy.mutate();
        own.setRadius(5);
        assertEquals("mutated radius is private", 20, d.getRadius());
        Rect padding = new Rect(1, 1, 1, 1);
        own.getPadding(padding);
        assertEquals("padding", new Rect(), padding);
    }

    private static Object call(String method, Class<?>[] types, Object... args) throws Exception {
        Method m = Class.forName("android.webkit.JbrWebViewPrintAdapter").getDeclaredMethod(method, types);
        m.setAccessible(true);
        return m.invoke(null, args);
    }

    public void testPrintPageCount() throws Exception {
        Class<?>[] t = { int.class, int.class };
        assertEquals("short page", 1, ((Integer) call("pageCount", t, 10, 800)).intValue());
        assertEquals("exact", 2, ((Integer) call("pageCount", t, 1600, 800)).intValue());
        assertEquals("rest", 3, ((Integer) call("pageCount", t, 1601, 800)).intValue());
    }

    public void testPrintRequestedRanges() throws Exception {
        Class<?>[] t = { PageRange[].class, int.class };
        PageRange[] r = (PageRange[]) call("clip", t, new PageRange[] { PageRange.ALL_PAGES }, 3);
        assertEquals("all", new PageRange(0, 2), r[0]);
        r = (PageRange[]) call("clip", t, new PageRange[] { new PageRange(1, 1), new PageRange(5, 9) }, 3);
        assertEquals("ranges inside", 1, r.length);
        assertEquals("kept", new PageRange(1, 1), r[0]);
    }

    public void testPdfPagesFinishedAtOnceAreWritten() throws Exception {
        PdfDocument doc = new PdfDocument();
        Method now = PdfDocument.class.getMethod("jbrFinishPageNow", PdfDocument.Page.class);
        for (int i = 0; i < 2; i++) {
            PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(100, 100, i).create());
            page.getCanvas().drawCircle(50, 50, 20, new Paint());
            now.invoke(doc, page);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        doc.writeTo(out);
        doc.close();
        assertTrue("two pages", out.toString("ISO-8859-1").contains("/Count 2"));
    }

    /** The first tick can come in the millisecond of apply(): the fade then stopped at its start. */
    public void testVolumeShaperAlwaysRuns() throws Exception {
        if (android.os.Looper.getMainLooper() == null) {    // app_process has none, the shaper ticks on it
            final java.util.concurrent.CountDownLatch ready = new java.util.concurrent.CountDownLatch(1);
            Thread main = new Thread("main looper for tests") {
                public void run() {
                    android.os.Looper.prepareMainLooper();
                    ready.countDown();
                    android.os.Looper.loop();
                }
            };
            main.setDaemon(true);
            main.start();
            ready.await();
        }
        final java.util.concurrent.CountDownLatch runs = new java.util.concurrent.CountDownLatch(1);
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
            public void run() { runs.countDown(); }
        });
        // in a full run another test may have prepared a main looper that nobody loops
        if (!runs.await(2, java.util.concurrent.TimeUnit.SECONDS)) skip("the main looper does not run here");
        for (int i = 0; i < 40; i++) {
            final float[] last = { -1 };
            android.media.VolumeShaper shaper = new android.media.VolumeShaper(
                    new android.media.VolumeShaper.Configuration.Builder().setDuration(40)
                            .setCurve(new float[] { 0, 1 }, new float[] { 1, 0 })
                            .setInterpolatorType(android.media.VolumeShaper.Configuration.INTERPOLATOR_TYPE_LINEAR).build(),
                    new android.media.VolumeShaper.Sink() {
                        public void setShapedVolume(float volume) { last[0] = volume; }
                    });
            shaper.apply(android.media.VolumeShaper.Operation.PLAY);
            for (int t = 0; t < 100 && shaper.getVolume() > 0; t++) Thread.sleep(20);
            assertEquals("run " + i, 0f, shaper.getVolume());
        }
    }
}
