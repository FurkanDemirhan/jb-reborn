package com.jbr.selftest.tests;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC184]: tints, progress min, split track and letter spacing really draw. Software canvas only. */
public class TintDrawTests {
    private static final int RED = 0xffff0000, GREEN = 0xff00ff00, BLUE = 0xff0000ff, YELLOW = 0xffffff00;

    private static Context sContext;

    private static Context ctx() throws Exception {
        if (sContext == null) {
            if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static ColorStateList color(int c) { return ColorStateList.valueOf(c); }

    private static void layout(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
    }

    private static Bitmap draw(View v) {
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    private static int pixel(Drawable d, int x, int y) {
        Bitmap b = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(b));
        return b.getPixel(x, y);
    }

    public void testColorDrawableTint() throws Exception {
        ColorDrawable d = new ColorDrawable(RED);
        d.setBounds(0, 0, 20, 20);
        d.setTintList(color(GREEN));
        assertEquals("tinted", GREEN, pixel(d, 5, 5));
        assertEquals("opacity", PixelFormat.TRANSLUCENT, d.getOpacity());
        d.setTintList(null);
        assertEquals("cleared", RED, pixel(d, 5, 5));
    }

    public void testBackgroundTintInSelector() throws Exception {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[0], new ColorDrawable(RED));
        View v = new View(ctx());
        v.setBackground(s);
        layout(v, 20, 20);
        v.setBackgroundTintList(color(GREEN));
        assertEquals("selector of colours", GREEN, draw(v).getPixel(5, 5));
    }

    /** background, secondary (clip) and progress (clip), all red: what a progress drawable looks like. */
    private static LayerDrawable track() {
        LayerDrawable l = new LayerDrawable(new Drawable[] {
                new ColorDrawable(RED),
                new ClipDrawable(new ColorDrawable(RED), Gravity.LEFT, ClipDrawable.HORIZONTAL),
                new ClipDrawable(new ColorDrawable(RED), Gravity.LEFT, ClipDrawable.HORIZONTAL) });
        l.setId(0, android.R.id.background);
        l.setId(1, android.R.id.secondaryProgress);
        l.setId(2, android.R.id.progress);
        return l;
    }

    /** A bar at 25 of 100, secondary 75; the drawable goes in first, 4.2 does not replay the values into it. */
    private static ProgressBar bar(Drawable drawable) throws Exception {
        ProgressBar p = new ProgressBar(ctx(), null, android.R.attr.progressBarStyleHorizontal);
        p.setPadding(0, 0, 0, 0);
        p.setIndeterminate(false);
        if (drawable != null) p.setProgressDrawable(drawable);
        p.setMax(100);
        p.setProgress(25);
        p.setSecondaryProgress(75);
        return p;
    }

    private static void checkBar(ProgressBar p, int progress, int secondary, int background) {
        Bitmap b = draw(p);
        assertEquals("progress", progress, b.getPixel(10, 10));
        assertEquals("secondary", secondary, b.getPixel(60, 10));
        assertEquals("background", background, b.getPixel(90, 10));
    }

    public void testProgressTints() throws Exception {
        ProgressBar p = bar(track());
        layout(p, 100, 20);
        p.setProgressTintList(color(GREEN));
        p.setSecondaryProgressTintList(color(BLUE));
        p.setProgressBackgroundTintList(color(YELLOW));
        checkBar(p, GREEN, BLUE, YELLOW);   // levels and bounds survive mutate()
        p.setProgressTintList(null);
        checkBar(p, RED, BLUE, YELLOW);
    }

    public void testProgressTintBeforeDrawableAndState() throws Exception {
        ProgressBar p = bar(null);
        p.setProgressTintList(new ColorStateList(new int[][] { { -android.R.attr.state_enabled }, {} },
                new int[] { BLUE, GREEN }));
        p.setProgressDrawable(track());
        p.setProgress(0);
        p.setProgress(25);
        layout(p, 100, 20);
        assertEquals("enabled", GREEN, draw(p).getPixel(10, 10));
        p.setEnabled(false);
        assertEquals("disabled", BLUE, draw(p).getPixel(10, 10));
    }

    public void testIndeterminateTint() throws Exception {
        ProgressBar p = bar(null);
        p.setIndeterminateTintList(color(GREEN));
        p.setIndeterminateDrawable(new ColorDrawable(RED));
        p.setIndeterminate(true);
        layout(p, 100, 20);
        assertEquals("indeterminate", GREEN, draw(p).getPixel(10, 10));
    }

    public void testProgressMin() throws Exception {
        LayerDrawable l = track();
        ProgressBar p = bar(l);
        p.setMax(150);
        p.setMin(50);
        assertEquals("progress raised to min", 50, p.getProgress());
        p.setProgress(100);
        assertEquals("half", 5000, l.findDrawableByLayerId(android.R.id.progress).getLevel());
        p.setProgress(0);
        assertEquals("clamped", 50, p.getProgress());
        p.setMin(-50);
        p.setProgress(0);
        assertEquals("negative min", 2500, l.findDrawableByLayerId(android.R.id.progress).getLevel());
        p.setMax(-100);
        assertEquals("max not below min", -50, p.getMax());
    }

    public void testLayerCopyKeepsGravityAndSize() {
        LayerDrawable l = track();
        l.setLayerGravity(0, Gravity.CENTER_VERTICAL);
        l.setLayerHeight(0, 4);
        l.setBounds(0, 0, 20, 20);
        l.mutate();
        assertEquals("gravity", Gravity.CENTER_VERTICAL, l.getLayerGravity(0));
        assertEquals("height", 4, l.getDrawable(0).getBounds().height());
    }

    private static final class Box extends ColorDrawable {
        Box(int c) { super(c); }
        @Override public int getIntrinsicWidth() { return 20; }
        @Override public int getIntrinsicHeight() { return 20; }
    }

    public void testSplitTrack() throws Exception {
        SeekBar s = new SeekBar(ctx());
        s.setPadding(0, 0, 0, 0);
        s.setIndeterminate(false);
        s.setProgressDrawable(track());
        s.setThumb(new Box(0));   // transparent: the gap shows
        s.setThumbOffset(0);
        s.setProgress(50);
        layout(s, 100, 20);
        assertEquals("track under the thumb", RED, draw(s).getPixel(50, 10));
        s.setSplitTrack(true);
        Bitmap b = draw(s);
        assertEquals("gap", 0, b.getPixel(50, 10));
        assertEquals("left of the thumb", RED, b.getPixel(20, 10));
        assertEquals("right of the thumb", RED, b.getPixel(80, 10));
    }

    public void testForegroundTint() throws Exception {
        for (View v : new View[] { new View(ctx()), new FrameLayout(ctx()) }) {
            v.setForegroundTintList(color(GREEN));
            v.setForeground(new ColorDrawable(RED));
            layout(v, 20, 20);
            assertEquals(v.getClass().getSimpleName(), GREEN, draw(v).getPixel(5, 5));
        }
    }

    // ---- letter spacing --------------------------------------------------------------------------------------------

    private static TextPaint paint(float spacing) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(20);
        p.setLetterSpacing(spacing);
        return p;
    }

    /** What 0.5 em at 20px adds to the string: 10px per cluster. */
    private static float added(String s) { return paint(0.5f).measureText(s) - paint(0).measureText(s); }

    public void testMeasureAddsSpacingPerCluster() {
        assertEquals("latin", 30, added("abc"), 0.1);
        assertEquals("surrogate pair", 10, added("\ud835\udc00"), 0.1);
        assertEquals("combining mark", 10, added("x\u0302"), 0.1);
        assertEquals("composed by the shaper", 10, added("e\u0301"), 0.1);
        assertEquals("hebrew (rtl)", 30, added("\u05d0\u05d1\u05d2"), 0.1);
        assertEquals("arabic gets none", 0, added("\u0628\u0628"), 0.1);
    }

    public void testWidthsBreakCursorAndCopies() {
        TextPaint p = paint(0.5f);
        float[] w = new float[3], w0 = new float[3];
        p.getTextWidths("abc", w);
        paint(0).getTextWidths("abc", w0);
        for (int i = 0; i < 3; i++) assertEquals("width " + i, w0[i] + 10, w[i], 0.1);
        float[] measured = new float[1];
        assertEquals("forward", 2, p.breakText("abc", true, w[0] + w[1] + 1, measured));
        assertEquals("measured", w[0] + w[1], measured[0], 0.1);
        assertEquals("backward", 1, p.breakText("abc", false, w[2] + 1, null));
        assertEquals("cursor after a surrogate pair", 2,
                p.getTextRunCursor("\ud835\udc00a", 0, 3, 0, 0, Paint.CURSOR_AFTER));
        float abc = p.measureText("abc"), plain = paint(0).measureText("abc");
        assertEquals("copy", abc, new TextPaint(p).measureText("abc"), 0);
        TextPaint q = paint(0);
        q.set(p);
        assertEquals("set", abc, q.measureText("abc"), 0);
        q.reset();
        q.setFlags(paint(0).getFlags());
        q.setTextSize(20);
        assertEquals("reset", 0f, q.getLetterSpacing(), 0);
        assertEquals("reset width", plain, q.measureText("abc"), 0.1);
        p.setLetterSpacing(0);
        assertEquals("back to zero (cache key)", plain, p.measureText("abc"), 0);
    }

    /** Left and right edge of the ink of "II" drawn at x=20. */
    private static int[] ink(Paint p) {
        Bitmap b = Bitmap.createBitmap(100, 30, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawText("II", 20, 25, p);
        int[] edge = { 100, -1 };
        for (int x = 0; x < 100; x++) {
            for (int y = 0; y < 30; y++) {
                if ((b.getPixel(x, y) >>> 24) > 128) {
                    edge[0] = Math.min(edge[0], x);
                    edge[1] = Math.max(edge[1], x);
                }
            }
        }
        return edge;
    }

    public void testDrawingAndBounds() {
        int[] a = ink(paint(0)), b = ink(paint(0.5f));
        assertEquals("half before the first", a[0] + 5, b[0], 1);
        assertEquals("one and a half before the second", a[1] + 15, b[1], 1);
        Rect r0 = new Rect(), r1 = new Rect();
        paint(0).getTextBounds("II", 0, 2, r0);
        paint(0.5f).getTextBounds("II", 0, 2, r1);
        assertEquals("bounds right", r0.right + 15, r1.right, 1);
    }

    public void testLayoutAndTextView() throws Exception {
        String s = "aaa aaa";
        int width = (int) paint(0).measureText(s) + 2;
        assertEquals("fits", 1,
                new StaticLayout(s, paint(0), width, Layout.Alignment.ALIGN_NORMAL, 1, 0, false).getLineCount());
        assertEquals("wraps", 2,
                new StaticLayout(s, paint(0.5f), width, Layout.Alignment.ALIGN_NORMAL, 1, 0, false).getLineCount());
        TextView t = new TextView(ctx());
        t.setText(s);
        t.measure(0, 0);
        int before = t.getMeasuredWidth();
        t.setLetterSpacing(0.5f);
        t.measure(0, 0);
        assertTrue("TextView grows", t.getMeasuredWidth() > before + 30);
    }
}
