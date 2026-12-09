package com.jbr.selftest.tests;

import android.graphics.Bitmap;
import android.graphics.NinePatch;
import android.graphics.Paint;

import java.util.Arrays;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

/**
 * Tests for the public API of {@link android.graphics.NinePatch} that can run
 * without a display, a Context or a real nine-patch resource.
 */
public class GraphicsNinePatchTests {

    private static Bitmap bitmap() {
        return Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888);
    }

    private static byte[] chunkWithFirstByte(int value) {
        byte[] chunk = new byte[256];
        chunk[0] = (byte) value;
        return chunk;
    }

    private static NinePatch patch() {
        return new NinePatch(bitmap(), chunkWithFirstByte(1), "src");
    }

    // ------------------------------------------------------------------
    // isNinePatchChunk(byte[])
    // ------------------------------------------------------------------

    public void testIsNinePatchChunkNull() {
        assertFalse("NinePatch.isNinePatchChunk(null)", NinePatch.isNinePatchChunk(null));
    }

    public void testIsNinePatchChunkEmpty() {
        assertFalse("NinePatch.isNinePatchChunk(empty)", NinePatch.isNinePatchChunk(new byte[0]));
    }

    public void testIsNinePatchChunkShortArray() {
        assertFalse("NinePatch.isNinePatchChunk(1 byte)", NinePatch.isNinePatchChunk(new byte[1]));
    }

    public void testIsNinePatchChunkShortArrayWithFirstByteOne() {
        byte[] chunk = new byte[16];
        chunk[0] = 1;
        assertFalse("NinePatch.isNinePatchChunk(16 bytes, first=1)",
                NinePatch.isNinePatchChunk(chunk));
    }

    public void testIsNinePatchChunkAllZero() {
        assertFalse("NinePatch.isNinePatchChunk(all zero)",
                NinePatch.isNinePatchChunk(new byte[256]));
    }

    public void testIsNinePatchChunkFirstByteOne() {
        assertTrue("NinePatch.isNinePatchChunk(first byte 1)",
                NinePatch.isNinePatchChunk(chunkWithFirstByte(1)));
    }

    public void testIsNinePatchChunkFirstByteTwo() {
        assertTrue("NinePatch.isNinePatchChunk(first byte 2)",
                NinePatch.isNinePatchChunk(chunkWithFirstByte(2)));
    }

    public void testIsNinePatchChunkFirstByteNegative() {
        assertTrue("NinePatch.isNinePatchChunk(first byte -1)",
                NinePatch.isNinePatchChunk(chunkWithFirstByte(-1)));
    }

    public void testIsNinePatchChunkFirstByteMax() {
        assertTrue("NinePatch.isNinePatchChunk(first byte 127)",
                NinePatch.isNinePatchChunk(chunkWithFirstByte(127)));
    }

    public void testIsNinePatchChunkFirstByteHighBit() {
        assertTrue("NinePatch.isNinePatchChunk(first byte 0x80)",
                NinePatch.isNinePatchChunk(chunkWithFirstByte(0x80)));
    }

    public void testIsNinePatchChunkFirstByteZeroWithRestNonZero() {
        byte[] chunk = new byte[256];
        Arrays.fill(chunk, (byte) 0xff);
        chunk[0] = 0;
        assertFalse("NinePatch.isNinePatchChunk(first byte 0, rest 0xff)",
                NinePatch.isNinePatchChunk(chunk));
    }

    public void testIsNinePatchChunkIgnoresRest() {
        byte[] first = chunkWithFirstByte(1);
        byte[] second = chunkWithFirstByte(1);
        Arrays.fill(second, 1, second.length, (byte) 0xff);
        assertEquals("NinePatch.isNinePatchChunk depends only on byte 0",
                NinePatch.isNinePatchChunk(first), NinePatch.isNinePatchChunk(second));
    }

    public void testIsNinePatchChunkLargeArray() {
        assertTrue("NinePatch.isNinePatchChunk(1024 bytes)",
                NinePatch.isNinePatchChunk(chunkWithFirstByte(1)));
    }

    public void testIsNinePatchChunkRepeated() {
        byte[] chunk = chunkWithFirstByte(1);
        boolean first = NinePatch.isNinePatchChunk(chunk);
        boolean second = NinePatch.isNinePatchChunk(chunk);
        assertEquals("NinePatch.isNinePatchChunk is repeatable", first, second);
    }

    public void testIsNinePatchChunkDoesNotModifyTrueChunk() {
        byte[] chunk = chunkWithFirstByte(1);
        byte[] copy = chunk.clone();
        NinePatch.isNinePatchChunk(chunk);
        assertTrue("NinePatch.isNinePatchChunk leaves a true chunk unchanged",
                Arrays.equals(copy, chunk));
    }

    public void testIsNinePatchChunkDoesNotModifyFalseChunk() {
        byte[] chunk = new byte[256];
        byte[] copy = chunk.clone();
        NinePatch.isNinePatchChunk(chunk);
        assertTrue("NinePatch.isNinePatchChunk leaves a false chunk unchanged",
                Arrays.equals(copy, chunk));
    }

    // ------------------------------------------------------------------
    // NinePatch(Bitmap, byte[], String) with a rejected chunk
    // ------------------------------------------------------------------

    public void testConstructorRejectsEmptyChunk() {
        assertThrows("NinePatch rejects an empty chunk", RuntimeException.class,
                () -> new NinePatch(bitmap(), new byte[0], "src"));
    }

    public void testConstructorRejectsOneByteChunk() {
        assertThrows("NinePatch rejects a 1-byte chunk", RuntimeException.class,
                () -> new NinePatch(bitmap(), new byte[1], "src"));
    }

    public void testConstructorRejectsFourByteChunk() {
        assertThrows("NinePatch rejects a 4-byte chunk", RuntimeException.class,
                () -> new NinePatch(bitmap(), new byte[4], "src"));
    }

    public void testConstructorRejectsEightByteChunk() {
        assertThrows("NinePatch rejects an 8-byte chunk", RuntimeException.class,
                () -> new NinePatch(bitmap(), new byte[8], "src"));
    }

    public void testConstructorRejectsTwelveByteChunk() {
        assertThrows("NinePatch rejects a 12-byte chunk", RuntimeException.class,
                () -> new NinePatch(bitmap(), new byte[12], "src"));
    }

    public void testConstructorRejectsSixteenByteChunk() {
        assertThrows("NinePatch rejects a 16-byte chunk", RuntimeException.class,
                () -> new NinePatch(bitmap(), new byte[16], "src"));
    }

    public void testConstructorRejectsShortChunkWithFirstByteOne() {
        byte[] chunk = new byte[16];
        chunk[0] = 1;
        assertThrows("NinePatch rejects a short chunk even when byte 0 is 1",
                RuntimeException.class, () -> new NinePatch(bitmap(), chunk, "src"));
    }

    public void testConstructorDoesNotModifyRejectedChunk() {
        byte[] chunk = new byte[8];
        byte[] copy = chunk.clone();
        try {
            new NinePatch(bitmap(), chunk, "src");
            fail("NinePatch accepted an 8-byte chunk");
        } catch (RuntimeException expected) {
            // expected
        }
        assertTrue("NinePatch leaves a rejected chunk unchanged", Arrays.equals(copy, chunk));
    }

    // ------------------------------------------------------------------
    // Getters, paint and copy constructor
    // ------------------------------------------------------------------

    public void testGetWidth() {
        Bitmap bm = bitmap();
        NinePatch np = new NinePatch(bm, chunkWithFirstByte(1), "src");
        assertEquals("NinePatch.getWidth", bm.getWidth(), np.getWidth());
    }

    public void testGetHeight() {
        Bitmap bm = bitmap();
        NinePatch np = new NinePatch(bm, chunkWithFirstByte(1), "src");
        assertEquals("NinePatch.getHeight", bm.getHeight(), np.getHeight());
    }

    public void testGetHeightDifferentBitmap() {
        Bitmap bm = Bitmap.createBitmap(7, 5, Bitmap.Config.ARGB_8888);
        NinePatch np = new NinePatch(bm, chunkWithFirstByte(1), "src");
        assertEquals("NinePatch.getHeight follows the bitmap", 5, np.getHeight());
    }

    public void testHasAlpha() {
        Bitmap bm = bitmap();
        NinePatch np = new NinePatch(bm, chunkWithFirstByte(1), "src");
        assertEquals("NinePatch.hasAlpha", bm.hasAlpha(), np.hasAlpha());
    }

    public void testGetDensity() {
        Bitmap bm = bitmap();
        NinePatch np = new NinePatch(bm, chunkWithFirstByte(1), "src");
        assertEquals("NinePatch.getDensity", bm.getDensity(), np.getDensity());
    }

    public void testGetBitmap() {
        Bitmap bm = bitmap();
        NinePatch np = new NinePatch(bm, chunkWithFirstByte(1), "src");
        assertSame("NinePatch.getBitmap", bm, np.getBitmap());
    }

    public void testGetName() {
        NinePatch np = new NinePatch(bitmap(), chunkWithFirstByte(1), "source-name");
        assertEquals("NinePatch.getName", "source-name", np.getName());
    }

    public void testGetNameNull() {
        NinePatch np = new NinePatch(bitmap(), chunkWithFirstByte(1), null);
        assertNull("NinePatch.getName with null source", np.getName());
    }

    public void testGetPaintInitiallyNull() {
        NinePatch np = patch();
        assertNull("NinePatch.getPaint is null initially", np.getPaint());
    }

    public void testSetPaint() {
        NinePatch np = patch();
        Paint paint = new Paint();
        np.setPaint(paint);
        assertSame("NinePatch.setPaint/getPaint", paint, np.getPaint());
    }

    public void testSetPaintReplacesPrevious() {
        NinePatch np = patch();
        Paint first = new Paint();
        Paint second = new Paint();
        np.setPaint(first);
        np.setPaint(second);
        assertSame("NinePatch.setPaint replaces the previous paint", second, np.getPaint());
    }

    public void testSetPaintNull() {
        NinePatch np = patch();
        np.setPaint(new Paint());
        np.setPaint(null);
        assertNull("NinePatch.setPaint(null)", np.getPaint());
    }

    public void testCopyConstructorCopiesName() {
        NinePatch original = new NinePatch(bitmap(), chunkWithFirstByte(1), "copy-name");
        NinePatch copy = new NinePatch(original);
        assertEquals("NinePatch copy getName", "copy-name", copy.getName());
    }

    public void testCopyConstructorSharesBitmap() {
        NinePatch original = patch();
        NinePatch copy = new NinePatch(original);
        assertSame("NinePatch copy shares the bitmap", original.getBitmap(), copy.getBitmap());
    }

    public void testCopyConstructorOfPatchWithoutPaintHasNullPaint() {
        NinePatch original = patch();
        NinePatch copy = new NinePatch(original);
        assertNull("NinePatch copy of a paint-less patch", copy.getPaint());
    }

    public void testCopyConstructorCopiesPaint() {
        NinePatch original = patch();
        Paint paint = new Paint();
        original.setPaint(paint);
        NinePatch copy = new NinePatch(original);
        assertNotNull("NinePatch copy has a paint", copy.getPaint());
        assertTrue("NinePatch copy does not share the Paint instance",
                copy.getPaint() != original.getPaint());
    }

    public void testCopyConstructorCopiesPaintColor() {
        NinePatch original = patch();
        Paint paint = new Paint();
        paint.setColor(0xFF112233);
        original.setPaint(paint);
        NinePatch copy = new NinePatch(original);
        assertEquals("NinePatch copy paint color", 0xFF112233, copy.getPaint().getColor());
    }

    public void testCopyConstructorPaintIsIndependent() {
        NinePatch original = patch();
        Paint paint = new Paint();
        paint.setColor(0xFF112233);
        original.setPaint(paint);
        NinePatch copy = new NinePatch(original);
        copy.getPaint().setColor(0xFF445566);
        assertEquals("NinePatch copy paint is independent",
                0xFF112233, original.getPaint().getColor());
    }
}
