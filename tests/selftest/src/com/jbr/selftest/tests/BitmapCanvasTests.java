package com.jbr.selftest.tests;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;

import java.io.ByteArrayOutputStream;

import static com.jbr.selftest.JbrCheck.*;

/** android.graphics.Bitmap and Canvas without a display, using ARGB_8888 bitmaps. */
public class BitmapCanvasTests {

    private static Bitmap argb(int w, int h) {
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    }

    // ---------------- Bitmap ----------------

    public void testCreateBitmapWidth() {
        assertEquals("Bitmap width", 10, argb(10, 20).getWidth());
    }

    public void testCreateBitmapHeight() {
        assertEquals("Bitmap height", 20, argb(10, 20).getHeight());
    }

    public void testCreateBitmapConfig() {
        assertEquals("Bitmap config", Bitmap.Config.ARGB_8888,
                argb(4, 4).getConfig());
    }

    public void testCreateBitmapIsMutable() {
        assertTrue("createBitmap result is mutable", argb(4, 4).isMutable());
    }

    public void testCreateBitmapHasAlpha() {
        assertTrue("ARGB_8888 has alpha", argb(4, 4).hasAlpha());
    }

    public void testCreateBitmapByteCount() {
        assertEquals("byte count of 10x10 ARGB_8888", 400, argb(10, 10).getByteCount());
    }

    public void testCreateBitmapIsNotRecycled() {
        assertFalse("fresh bitmap is not recycled", argb(2, 2).isRecycled());
    }

    public void testCreateBitmapZeroWidthThrows() {
        assertThrows("width 0 throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Bitmap.createBitmap(0, 5, Bitmap.Config.ARGB_8888);
                    }
                });
    }

    public void testCreateBitmapNegativeHeightThrows() {
        assertThrows("height -1 throws IllegalArgumentException",
                IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        Bitmap.createBitmap(5, -1, Bitmap.Config.ARGB_8888);
                    }
                });
    }

    public void testDefaultPixelIsTransparent() {
        assertEquals("untouched pixel", 0, argb(4, 4).getPixel(0, 0));
    }

    public void testSetAndGetPixel() {
        Bitmap bm = argb(4, 4);
        bm.setPixel(1, 2, 0xFF336699);
        assertEquals("pixel round trip", 0xFF336699, bm.getPixel(1, 2));
    }

    public void testEraseColorFillsAllPixels() {
        Bitmap bm = argb(4, 4);
        bm.eraseColor(Color.RED);
        assertEquals("corner pixel", Color.RED, bm.getPixel(0, 0));
        assertEquals("far pixel", Color.RED, bm.getPixel(3, 3));
    }

    public void testCopyPreservesPixels() {
        Bitmap src = argb(4, 4);
        src.setPixel(2, 2, 0xFF00FF00);
        Bitmap copy = src.copy(Bitmap.Config.ARGB_8888, true);
        assertEquals("copied pixel", 0xFF00FF00, copy.getPixel(2, 2));
        assertEquals("copied width", 4, copy.getWidth());
    }

    public void testCopyIsIndependent() {
        Bitmap src = argb(4, 4);
        Bitmap copy = src.copy(Bitmap.Config.ARGB_8888, true);
        src.setPixel(0, 0, Color.RED);
        assertEquals("copy unaffected by src", 0, copy.getPixel(0, 0));
    }

    public void testCreateScaledBitmapDimensions() {
        Bitmap scaled = Bitmap.createScaledBitmap(argb(4, 4), 8, 12, false);
        assertEquals("scaled width", 8, scaled.getWidth());
        assertEquals("scaled height", 12, scaled.getHeight());
    }

    public void testCreateBitmapFromColors() {
        int[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.WHITE};
        Bitmap bm = Bitmap.createBitmap(colors, 2, 2, Bitmap.Config.ARGB_8888);
        assertEquals("row 0 col 0", Color.RED, bm.getPixel(0, 0));
        assertEquals("row 0 col 1", Color.GREEN, bm.getPixel(1, 0));
        assertEquals("row 1 col 0", Color.BLUE, bm.getPixel(0, 1));
        assertEquals("row 1 col 1", Color.WHITE, bm.getPixel(1, 1));
    }

    public void testGetPixelsRoundTrip() {
        Bitmap bm = argb(2, 2);
        bm.setPixel(0, 0, Color.RED);
        bm.setPixel(1, 1, Color.BLUE);
        int[] pixels = new int[4];
        bm.getPixels(pixels, 0, 2, 0, 0, 2, 2);
        assertEquals("pixel 0", Color.RED, pixels[0]);
        assertEquals("pixel 3", Color.BLUE, pixels[3]);
    }

    public void testSetPixels() {
        Bitmap bm = argb(2, 2);
        bm.setPixels(new int[] {Color.RED, 0, 0, Color.BLUE}, 0, 2, 0, 0, 2, 2);
        assertEquals("pixel 0", Color.RED, bm.getPixel(0, 0));
        assertEquals("pixel 3", Color.BLUE, bm.getPixel(1, 1));
    }

    public void testSameAsForCopy() {
        Bitmap src = argb(2, 2);
        src.setPixel(0, 0, Color.CYAN);
        Bitmap copy = src.copy(Bitmap.Config.ARGB_8888, false);
        assertTrue("copy is sameAs src", src.sameAs(copy));
    }

    public void testSameAsDetectsDifference() {
        Bitmap a = argb(2, 2);
        Bitmap b = argb(2, 2);
        b.setPixel(0, 0, Color.RED);
        assertFalse("different bitmaps are not sameAs", a.sameAs(b));
    }

    public void testRecycleSetsRecycled() {
        Bitmap bm = argb(2, 2);
        bm.recycle();
        assertTrue("isRecycled after recycle", bm.isRecycled());
    }

    public void testCompressPngDecodesBack() {
        Bitmap src = argb(4, 4);
        src.setPixel(1, 1, 0xFFFF0000);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue("compress PNG", src.compress(Bitmap.CompressFormat.PNG, 100, out));
        byte[] bytes = out.toByteArray();
        Bitmap back = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        assertNotNull("decoded PNG is not null", back);
        assertEquals("decoded width", 4, back.getWidth());
        assertEquals("decoded height", 4, back.getHeight());
        assertEquals("decoded pixel", 0xFFFF0000, back.getPixel(1, 1));
    }

    public void testCompressJpegDecodesDimensions() {
        Bitmap src = argb(8, 6);
        src.eraseColor(Color.BLUE);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue("compress JPEG", src.compress(Bitmap.CompressFormat.JPEG, 100, out));
        byte[] bytes = out.toByteArray();
        Bitmap back = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        assertNotNull("decoded JPEG is not null", back);
        assertEquals("decoded width", 8, back.getWidth());
        assertEquals("decoded height", 6, back.getHeight());
    }

    // ---------------- Canvas ----------------

    public void testCanvasSizeFollowsBitmap() {
        Canvas c = new Canvas(argb(10, 20));
        assertEquals("canvas width", 10, c.getWidth());
        assertEquals("canvas height", 20, c.getHeight());
    }

    public void testCanvasClipBoundsIsBitmapBounds() {
        Canvas c = new Canvas(argb(10, 20));
        Rect clip = new Rect();
        assertTrue("getClipBounds returns true", c.getClipBounds(clip));
        assertEquals("clip right", 10, clip.right);
        assertEquals("clip bottom", 20, clip.bottom);
    }

    public void testDrawColorFillsBitmap() {
        Bitmap bm = argb(4, 4);
        new Canvas(bm).drawColor(Color.RED);
        assertEquals("pixel after drawColor", Color.RED, bm.getPixel(0, 0));
        assertEquals("far pixel after drawColor", Color.RED, bm.getPixel(3, 3));
    }

    public void testDrawRect() {
        Bitmap bm = argb(10, 10);
        Canvas c = new Canvas(bm);
        Paint p = new Paint();
        p.setColor(Color.RED);
        c.drawRect(2, 2, 8, 8, p);
        assertEquals("inside pixel", Color.RED, bm.getPixel(5, 5));
        assertEquals("outside pixel", 0, bm.getPixel(0, 0));
    }

    public void testDrawRectHonoursColor() {
        Bitmap bm = argb(10, 10);
        Canvas c = new Canvas(bm);
        Paint p = new Paint();
        p.setColor(Color.GREEN);
        c.drawRect(0, 0, 10, 10, p);
        assertEquals("green pixel", Color.GREEN, bm.getPixel(4, 4));
    }

    public void testClipRectLimitsDrawing() {
        Bitmap bm = argb(10, 10);
        Canvas c = new Canvas(bm);
        c.clipRect(0, 0, 5, 5);
        c.drawColor(Color.RED);
        assertEquals("inside clip", Color.RED, bm.getPixel(4, 4));
        assertEquals("outside clip", 0, bm.getPixel(6, 6));
    }

    public void testTranslateMovesDrawing() {
        Bitmap bm = argb(10, 10);
        Canvas c = new Canvas(bm);
        Paint p = new Paint();
        p.setColor(Color.RED);
        c.translate(5, 5);
        c.drawRect(0, 0, 2, 2, p);
        assertEquals("translated pixel", Color.RED, bm.getPixel(5, 5));
        assertEquals("untranslated pixel", 0, bm.getPixel(0, 0));
    }

    public void testSaveRestoreCount() {
        Canvas c = new Canvas(argb(4, 4));
        int count = c.getSaveCount();
        int save = c.save();
        assertEquals("save increments count", count + 1, c.getSaveCount());
        c.restoreToCount(save);
        assertEquals("restoreToCount restores", count, c.getSaveCount());
    }

    public void testRestoreUndoesTranslate() {
        Bitmap bm = argb(10, 10);
        Canvas c = new Canvas(bm);
        Paint p = new Paint();
        p.setColor(Color.RED);
        c.save();
        c.translate(5, 5);
        c.restore();
        c.drawRect(0, 0, 2, 2, p);
        assertEquals("drawn at origin after restore", Color.RED, bm.getPixel(0, 0));
    }

    public void testDrawBitmap() {
        Bitmap src = argb(2, 2);
        src.setPixel(0, 0, Color.GREEN);
        Bitmap dst = argb(4, 4);
        Canvas c = new Canvas(dst);
        c.drawBitmap(src, null, new Rect(0, 0, 2, 2), null);
        assertEquals("drawn bitmap pixel", Color.GREEN, dst.getPixel(0, 0));
    }

    public void testDrawLine() {
        Bitmap bm = argb(10, 10);
        Canvas c = new Canvas(bm);
        Paint p = new Paint();
        p.setColor(Color.RED);
        p.setStrokeWidth(3f);
        c.drawLine(0, 5, 10, 5, p);
        assertEquals("pixel on the line", Color.RED, bm.getPixel(5, 5));
        assertEquals("pixel off the line", 0, bm.getPixel(5, 0));
    }

    public void testDrawCircle() {
        Bitmap bm = argb(20, 20);
        Canvas c = new Canvas(bm);
        Paint p = new Paint();
        p.setColor(Color.RED);
        p.setAntiAlias(false);
        c.drawCircle(10, 10, 5, p);
        assertEquals("centre pixel", Color.RED, bm.getPixel(10, 10));
        assertEquals("corner pixel", 0, bm.getPixel(0, 0));
    }
}
