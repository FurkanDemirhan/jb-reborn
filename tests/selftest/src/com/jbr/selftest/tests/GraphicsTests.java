package com.jbr.selftest.tests;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.os.Parcel;

import java.io.ByteArrayOutputStream;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Deterministic checks of android.graphics value types, paths, matrices and
 * off-screen bitmap drawing against the documented Android 10 behaviour.
 * Everything here runs without a display or a Context.
 */
public class GraphicsTests {

    private static final float EPS = 0.0001f;

    // ---------------------------------------------------------------- helpers

    private static void assertNear(String msg, float expected, float actual, float eps) {
        assertTrue(msg + " expected=" + expected + " actual=" + actual,
                Math.abs(expected - actual) <= eps);
    }

    private static Path rectPath(float l, float t, float r, float b) {
        Path p = new Path();
        p.addRect(l, t, r, b, Path.Direction.CW);
        return p;
    }

    private static RectF bounds(Path p) {
        RectF r = new RectF();
        p.computeBounds(r, true);
        return r;
    }

    private static Bitmap newBitmap(int w, int h) {
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    }

    // ------------------------------------------------------------------ Color

    public void testColorConstantsPacked() {
        assertEquals("BLACK", 0xFF000000, Color.BLACK);
        assertEquals("WHITE", 0xFFFFFFFF, Color.WHITE);
        assertEquals("RED", 0xFFFF0000, Color.RED);
        assertEquals("GREEN", 0xFF00FF00, Color.GREEN);
        assertEquals("TRANSPARENT", 0, Color.TRANSPARENT);
    }

    public void testColorComponentExtraction() {
        int c = 0x80402010;
        assertEquals("alpha", 0x80, Color.alpha(c));
        assertEquals("red", 0x40, Color.red(c));
        assertEquals("green", 0x20, Color.green(c));
        assertEquals("blue", 0x10, Color.blue(c));
    }

    public void testColorRgbOpaque() {
        assertEquals("rgb is opaque", 0xFF102030, Color.rgb(0x10, 0x20, 0x30));
        assertEquals("rgb white", Color.WHITE, Color.rgb(255, 255, 255));
    }

    public void testColorArgb() {
        assertEquals("argb", 0x80102030, Color.argb(0x80, 0x10, 0x20, 0x30));
        assertEquals("argb transparent", 0, Color.argb(0, 0, 0, 0));
    }

    public void testColorParseHex() {
        assertEquals("#RRGGBB gets opaque alpha", Color.RED, Color.parseColor("#FF0000"));
        assertEquals("#AARRGGBB keeps alpha", 0x80FF0000, Color.parseColor("#80FF0000"));
        assertEquals("lower case hex", 0xFF00FF00, Color.parseColor("#00ff00"));
    }

    public void testColorParseNames() {
        assertEquals("red", Color.RED, Color.parseColor("red"));
        assertEquals("case insensitive", Color.RED, Color.parseColor("Red"));
        assertEquals("darkgray", Color.DKGRAY, Color.parseColor("darkgray"));
        assertEquals("magenta", Color.MAGENTA, Color.parseColor("magenta"));
    }

    public void testColorParseInvalid() {
        assertThrows("unknown name", IllegalArgumentException.class, new Block() {
            public void run() {
                Color.parseColor("not-a-color");
            }
        });
        assertThrows("bad hex length", IllegalArgumentException.class, new Block() {
            public void run() {
                Color.parseColor("#12345");
            }
        });
    }

    public void testColorRgbToHsv() {
        float[] hsv = new float[3];
        Color.RGBToHSV(255, 0, 0, hsv);
        assertNear("hue of red", 0f, hsv[0], 0.5f);
        assertNear("saturation of red", 1f, hsv[1], EPS);
        assertNear("value of red", 1f, hsv[2], EPS);
    }

    public void testColorHsvToColor() {
        assertEquals("hsv(0,1,1) is red", Color.RED, Color.HSVToColor(new float[] { 0f, 1f, 1f }));
        int c = Color.HSVToColor(new float[] { 120f, 1f, 1f });
        assertEquals("green component", 255, Color.green(c));
        assertEquals("red component", 0, Color.red(c));
        assertEquals("blue component", 0, Color.blue(c));
    }

    public void testColorHsvAlphaPreserved() {
        int c = Color.HSVToColor(0x80, new float[] { 0f, 1f, 1f });
        assertEquals("alpha passes through", 0x80, Color.alpha(c));
        assertEquals("rgb still red", Color.RED, c | 0xFF000000);
    }

    public void testColorHsvTooShortThrows() {
        assertThrows("short hsv array", RuntimeException.class, new Block() {
            public void run() {
                Color.HSVToColor(new float[2]);
            }
        });
        assertThrows("short hsv array in RGBToHSV", RuntimeException.class, new Block() {
            public void run() {
                Color.RGBToHSV(1, 2, 3, new float[2]);
            }
        });
    }

    public void testColorValueOfIntComponents() {
        Color c = Color.valueOf(0xFF336699);
        assertNear("red", 0x33 / 255f, c.red(), EPS);
        assertNear("green", 0x66 / 255f, c.green(), EPS);
        assertNear("blue", 0x99 / 255f, c.blue(), EPS);
        assertNear("alpha", 1f, c.alpha(), EPS);
        assertEquals("toArgb round trip", 0xFF336699, c.toArgb());
    }

    public void testColorValueOfIntRoundTrip() {
        int[] values = { 0, 0x80402010, Color.WHITE, Color.BLACK };
        for (int i = 0; i < values.length; i++) {
            assertEquals("round trip " + i, values[i], Color.valueOf(values[i]).toArgb());
        }
    }

    public void testColorValueOfFloatsOutOfRange() {   // Android 10 saturates, it does not throw
        assertEquals("red above one", 1f, Color.valueOf(1.5f, 0f, 0f, 0f).red(), 0f);
        assertEquals("alpha below zero", 0f, Color.valueOf(0f, 0f, 0f, -0.1f).alpha(), 0f);
    }

    public void testColorValueOfFloats() {
        Color c = Color.valueOf(1f, 0f, 0f, 1f);
        assertEquals("opaque red", Color.RED, c.toArgb());
        assertEquals("component count", 4, c.getComponentCount());
        assertNear("component 0", 1f, c.getComponent(0), EPS);
        assertNear("component 1", 0f, c.getComponent(1), EPS);
        assertNear("component 3", 1f, c.getComponent(3), EPS);
    }

    public void testColorValueOfThreeFloats() {
        Color c = Color.valueOf(1f, 0f, 0f);
        assertNotNull("valueOf(r,g,b) returns a Color", c);
        assertEquals("opaque red", Color.RED, c.toArgb());
    }

    public void testColorGetComponents() {
        Color c = Color.valueOf(0x80402010);
        float[] components = c.getComponents();
        assertEquals("array length", 4, components.length);
        assertNear("red", 0x40 / 255f, components[0], EPS);
        float[] out = new float[4];
        assertSame("fills the caller array", out, c.getComponents(out));
        assertNear("alpha", 0x80 / 255f, out[3], EPS);
    }

    public void testColorPackAndToArgb() {
        long packed = Color.pack(Color.RED);
        assertTrue("packed color is sRGB", Color.isSrgb(packed));
        assertEquals("toArgb(pack)", Color.RED, Color.toArgb(packed));
        assertEquals("valueOf(pack)", Color.RED, Color.valueOf(packed).toArgb());
        assertNear("red(long)", 1f, Color.red(packed), EPS);
        assertNear("alpha(long)", 1f, Color.alpha(packed), EPS);
    }

    public void testColorLuminance() {
        assertNear("black", 0f, Color.luminance(Color.BLACK), EPS);
        assertNear("white", 1f, Color.luminance(Color.WHITE), 0.0005f);
        assertNear("red", 0.2126f, Color.luminance(Color.RED), 0.0005f);
        assertNear("green", 0.7152f, Color.luminance(Color.GREEN), 0.0005f);
    }

    public void testColorArgbFloatRounding() {
        assertEquals("opaque", 0xFF000000, Color.argb(1f, 0f, 0f, 0f));
        assertEquals("half alpha rounds to 128", 0x80000000, Color.argb(0.5f, 0f, 0f, 0f));
        assertEquals("rgb floats", 0xFFFF0000, Color.rgb(1f, 0f, 0f));
    }

    // ------------------------------------------------------------------- Path

    public void testPathStartsEmpty() {
        Path p = new Path();
        assertTrue("new path is empty", p.isEmpty());
    }

    public void testPathLineMakesNotEmpty() {
        Path p = new Path();
        p.moveTo(0, 0);
        p.lineTo(10, 10);
        assertFalse("after lineTo", p.isEmpty());
    }

    public void testPathResetEmpties() {
        Path p = rectPath(0, 0, 10, 10);
        p.reset();
        assertTrue("reset clears geometry", p.isEmpty());
    }

    public void testPathRewindKeepsFillType() {
        Path p = rectPath(0, 0, 10, 10);
        p.setFillType(Path.FillType.EVEN_ODD);
        p.rewind();
        assertTrue("rewind clears geometry", p.isEmpty());
        assertEquals("fill type survives rewind", Path.FillType.EVEN_ODD, p.getFillType());
    }

    public void testPathFillType() {
        Path p = new Path();
        assertEquals("default fill type", Path.FillType.WINDING, p.getFillType());
        assertFalse("winding is not inverse", p.isInverseFillType());
        p.setFillType(Path.FillType.INVERSE_EVEN_ODD);
        assertTrue("inverse even odd", p.isInverseFillType());
        p.toggleInverseFillType();
        assertEquals("toggle clears inverse bit", Path.FillType.EVEN_ODD, p.getFillType());
    }

    public void testPathComputeBoundsLine() {
        Path p = new Path();
        p.moveTo(10, 20);
        p.lineTo(30, 40);
        RectF b = bounds(p);
        assertNear("left", 10f, b.left, 0.01f);
        assertNear("top", 20f, b.top, 0.01f);
        assertNear("right", 30f, b.right, 0.01f);
        assertNear("bottom", 40f, b.bottom, 0.01f);
    }

    public void testPathComputeBoundsEmpty() {
        RectF b = new RectF(5, 5, 5, 5);
        new Path().computeBounds(b, true);
        assertTrue("empty path has empty bounds", b.isEmpty());
    }

    public void testPathAddRectAndIsRect() {
        Path p = rectPath(0, 0, 10, 20);
        RectF r = new RectF();
        assertTrue("path is a rect", p.isRect(r));
        assertNear("left", 0f, r.left, 0.01f);
        assertNear("right", 10f, r.right, 0.01f);
        assertNear("bottom", 20f, r.bottom, 0.01f);
    }

    public void testPathAddOvalOverloadsAgree() {
        Path oval = new Path();
        oval.addOval(new RectF(0, 0, 10, 20), Path.Direction.CW);
        Path floats = new Path();
        floats.addOval(0, 0, 10, 20, Path.Direction.CW);
        RectF a = bounds(oval);
        RectF b = bounds(floats);
        assertNear("left", a.left, b.left, 0.01f);
        assertNear("top", a.top, b.top, 0.01f);
        assertNear("right", a.right, b.right, 0.01f);
        assertNear("bottom", a.bottom, b.bottom, 0.01f);
        assertNear("oval right is 10", 10f, a.right, 0.01f);
    }

    public void testPathAddCircleBounds() {
        Path p = new Path();
        p.addCircle(5, 5, 3, Path.Direction.CW);
        RectF b = bounds(p);
        assertNear("left", 2f, b.left, 0.01f);
        assertNear("top", 2f, b.top, 0.01f);
        assertNear("right", 8f, b.right, 0.01f);
        assertNear("bottom", 8f, b.bottom, 0.01f);
    }

    public void testPathAddArcSixFloatsMatchesRectF() {
        Path a = new Path();
        a.addArc(new RectF(0, 0, 10, 10), 0f, 90f);
        Path b = new Path();
        b.addArc(0, 0, 10, 10, 0f, 90f);
        RectF ra = bounds(a);
        RectF rb = bounds(b);
        assertNear("left", ra.left, rb.left, 0.01f);
        assertNear("top", ra.top, rb.top, 0.01f);
        assertNear("right", ra.right, rb.right, 0.01f);
        assertNear("bottom", ra.bottom, rb.bottom, 0.01f);
        assertFalse("arc is not empty", a.isEmpty());
    }

    public void testPathArcToForceMoveTo() {
        RectF oval = new RectF(0, 0, 10, 10);
        Path connect = new Path();
        connect.moveTo(100, 100);
        connect.arcTo(oval, 0f, 90f, false);
        Path move = new Path();
        move.moveTo(100, 100);
        move.arcTo(oval, 0f, 90f, true);
        // bounds keep both moveTo points either way; the difference is the connecting line segment
        float lc = new android.graphics.PathMeasure(connect, false).getLength();
        float lm = new android.graphics.PathMeasure(move, false).getLength();
        assertTrue("connect adds a line from (100,100) to the arc start, length=" + lc, lc > 100f);
        assertTrue("forceMoveTo starts a new contour, length=" + lm, lm < 20f);
    }

    public void testPathArcToRectFOverload() {
        Path p = new Path();
        p.arcTo(new RectF(0, 0, 10, 10), 0f, 180f);
        RectF b = bounds(p);
        assertTrue("arc has width, right=" + b.right, b.right <= 10.01f && b.right > 0f);
        assertTrue("arc has height, bottom=" + b.bottom, b.bottom <= 10.01f && b.bottom > 0f);
    }

    public void testPathAddRoundRectOverloadsAgree() {
        Path a = new Path();
        a.addRoundRect(new RectF(0, 0, 10, 10), 2f, 3f, Path.Direction.CW);
        Path b = new Path();
        b.addRoundRect(0, 0, 10, 10, 2f, 3f, Path.Direction.CW);
        RectF ra = bounds(a);
        RectF rb = bounds(b);
        assertNear("left", ra.left, rb.left, 0.01f);
        assertNear("right", ra.right, rb.right, 0.01f);
        assertNear("bottom", ra.bottom, rb.bottom, 0.01f);
        assertEquals("round rect is not empty", false, a.isEmpty());
    }

    public void testPathAddRoundRectRadiiTooShort() {
        assertThrows("radii needs 8 values", ArrayIndexOutOfBoundsException.class, new Block() {
            public void run() {
                new Path().addRoundRect(new RectF(0, 0, 10, 10), new float[4], Path.Direction.CW);
            }
        });
    }

    public void testPathNullArgumentsThrow() {
        assertThrows("addRect null", NullPointerException.class, new Block() {
            public void run() {
                new Path().addRect((RectF) null, Path.Direction.CW);
            }
        });
        assertThrows("addArc null", NullPointerException.class, new Block() {
            public void run() {
                new Path().addArc((RectF) null, 0f, 90f);
            }
        });
    }

    public void testPathOffset() {
        Path p = rectPath(0, 0, 10, 10);
        p.offset(5, 5);
        RectF b = bounds(p);
        assertNear("left", 5f, b.left, 0.01f);
        assertNear("top", 5f, b.top, 0.01f);
        assertNear("right", 15f, b.right, 0.01f);
        assertNear("bottom", 15f, b.bottom, 0.01f);
    }

    public void testPathOffsetIntoDestination() {
        Path src = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        src.offset(1, 2, dst);
        RectF b = bounds(dst);
        assertNear("dst left", 1f, b.left, 0.01f);
        assertNear("dst top", 2f, b.top, 0.01f);
        assertNear("dst right", 11f, b.right, 0.01f);
        assertNear("dst bottom", 12f, b.bottom, 0.01f);
    }

    public void testPathTransform() {
        Path p = rectPath(0, 0, 10, 10);
        Matrix m = new Matrix();
        m.setTranslate(5, 7);
        p.transform(m);
        RectF b = bounds(p);
        assertNear("left", 5f, b.left, 0.01f);
        assertNear("top", 7f, b.top, 0.01f);
        assertNear("right", 15f, b.right, 0.01f);
        assertNear("bottom", 17f, b.bottom, 0.01f);
    }

    public void testPathTransformIntoDestinationKeepsSource() {
        Path src = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        Matrix m = new Matrix();
        m.setTranslate(5, 7);
        src.transform(m, dst);
        RectF srcBounds = bounds(src);
        RectF dstBounds = bounds(dst);
        assertNear("source left unchanged", 0f, srcBounds.left, 0.01f);
        assertNear("dst left", 5f, dstBounds.left, 0.01f);
        assertNear("dst top", 7f, dstBounds.top, 0.01f);
    }

    public void testPathSetCopiesGeometry() {
        Path src = rectPath(0, 0, 10, 10);
        Path copy = new Path(src);
        RectF b = bounds(copy);
        assertNear("copy right", 10f, b.right, 0.01f);
        copy.lineTo(50, 50);
        assertNear("original untouched", 10f, bounds(src).right, 0.01f);
    }

    public void testPathOpIntersect() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(5, 5, 15, 15);
        assertTrue("op returns success", a.op(b, Path.Op.INTERSECT));
        RectF r = bounds(a);
        assertNear("left", 5f, r.left, 1f);
        assertNear("top", 5f, r.top, 1f);
        assertNear("right", 10f, r.right, 1f);
        assertNear("bottom", 10f, r.bottom, 1f);
    }

    public void testPathOpUnion() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(5, 5, 15, 15);
        assertTrue("op returns success", a.op(b, Path.Op.UNION));
        RectF r = bounds(a);
        assertNear("left", 0f, r.left, 1f);
        assertNear("right", 15f, r.right, 1f);
        assertNear("bottom", 15f, r.bottom, 1f);
    }

    public void testPathOpIntersectDisjointIsEmpty() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(100, 100, 110, 110);
        assertTrue("op returns success", a.op(b, Path.Op.INTERSECT));
        assertTrue("intersection is empty", a.isEmpty());
    }

    public void testPathApproximateEmptyPath() {
        float[] result = new Path().approximate(1f);
        assertNotNull("approximate never returns null", result);
        assertEquals("Android 10 returns two points (fraction, x, y) for an empty path", 6, result.length);
    }

    // ----------------------------------------------------------------- Matrix

    public void testMatrixIdentityMapPoints() {
        Matrix m = new Matrix();
        float[] pts = { 3f, 4f };
        m.mapPoints(pts);
        assertNear("x unchanged", 3f, pts[0], EPS);
        assertNear("y unchanged", 4f, pts[1], EPS);
    }

    public void testMatrixSetTranslate() {
        Matrix m = new Matrix();
        m.setTranslate(10f, -5f);
        float[] pts = { 1f, 2f, 3f, 4f };
        m.mapPoints(pts);
        assertNear("p0 x", 11f, pts[0], EPS);
        assertNear("p0 y", -3f, pts[1], EPS);
        assertNear("p1 x", 13f, pts[2], EPS);
        assertNear("p1 y", -1f, pts[3], EPS);
    }

    public void testMatrixSetScale() {
        Matrix m = new Matrix();
        m.setScale(2f, 3f);
        float[] pts = { 1f, 1f };
        m.mapPoints(pts);
        assertNear("x scaled", 2f, pts[0], EPS);
        assertNear("y scaled", 3f, pts[1], EPS);
    }

    public void testMatrixMapPointsDstSrc() {
        Matrix m = new Matrix();
        m.setScale(2f, 2f);
        float[] dst = new float[2];
        float[] src = { 2f, 3f };
        m.mapPoints(dst, src);
        assertNear("dst x", 4f, dst[0], EPS);
        assertNear("dst y", 6f, dst[1], EPS);
        assertNear("src untouched", 2f, src[0], EPS);
    }

    public void testMatrixPostTranslateOrder() {
        Matrix m = new Matrix();
        m.setScale(2f, 2f);
        m.postTranslate(10f, 0f);
        float[] pts = { 1f, 1f };
        m.mapPoints(pts);
        assertNear("postTranslate is applied after scale: x", 12f, pts[0], EPS);
        assertNear("y", 2f, pts[1], EPS);
    }

    public void testMatrixPostConcatOrder() {
        Matrix m = new Matrix();
        m.setTranslate(10f, 0f);
        Matrix scale = new Matrix();
        scale.setScale(2f, 2f);
        m.postConcat(scale);
        float[] pts = { 0f, 0f };
        m.mapPoints(pts);
        assertNear("postConcat applies the argument first: x", 20f, pts[0], EPS);
        assertNear("y", 0f, pts[1], EPS);
    }

    public void testMatrixPreConcatOrder() {
        Matrix m = new Matrix();
        m.setTranslate(10f, 0f);
        Matrix scale = new Matrix();
        scale.setScale(2f, 2f);
        m.preConcat(scale);
        float[] pts = { 0f, 0f };
        m.mapPoints(pts);
        assertNear("preConcat applies the argument last: x", 10f, pts[0], EPS);
    }

    public void testMatrixInvert() {
        Matrix m = new Matrix();
        m.setScale(2f, 4f);
        Matrix inv = new Matrix();
        assertTrue("scaled matrix is invertible", m.invert(inv));
        float[] pts = { 4f, 8f };
        inv.mapPoints(pts);
        assertNear("inverse x", 2f, pts[0], EPS);
        assertNear("inverse y", 2f, pts[1], EPS);
    }

    public void testMatrixInvertSingularFails() {
        Matrix m = new Matrix();
        m.setScale(0f, 0f);
        assertFalse("singular matrix cannot be inverted", m.invert(new Matrix()));
    }

    public void testMatrixMapRect() {
        Matrix m = new Matrix();
        m.setScale(2f, 2f);
        RectF r = new RectF(1f, 2f, 3f, 4f);
        assertTrue("mapRect succeeds", m.mapRect(r));
        assertNear("left", 2f, r.left, EPS);
        assertNear("top", 4f, r.top, EPS);
        assertNear("right", 6f, r.right, EPS);
        assertNear("bottom", 8f, r.bottom, EPS);
    }

    public void testMatrixSetRectToRectFill() {
        Matrix m = new Matrix();
        RectF src = new RectF(0f, 0f, 10f, 10f);
        RectF dst = new RectF(0f, 0f, 20f, 5f);
        assertTrue("setRectToRect succeeds",
                m.setRectToRect(src, dst, Matrix.ScaleToFit.FILL));
        float[] pts = { 0f, 0f, 10f, 10f };
        m.mapPoints(pts);
        assertNear("origin x", 0f, pts[0], EPS);
        assertNear("origin y", 0f, pts[1], EPS);
        assertNear("corner x", 20f, pts[2], EPS);
        assertNear("corner y", 5f, pts[3], EPS);
    }

    public void testMatrixSetRotate90() {
        Matrix m = new Matrix();
        m.setRotate(90f);
        float[] pts = { 1f, 0f };
        m.mapPoints(pts);
        assertNear("rotated x", 0f, pts[0], 0.001f);
        assertNear("rotated y", 1f, pts[1], 0.001f);
    }

    public void testMatrixMapRadius() {
        Matrix m = new Matrix();
        m.setScale(2f, 2f);
        assertNear("radius scales by 2", 4f, m.mapRadius(2f), EPS);
    }

    public void testMatrixSetGetValues() {
        float[] values = { 2f, 0f, 0f, 0f, 2f, 0f, 0f, 0f, 1f };
        Matrix m = new Matrix();
        m.setValues(values);
        float[] out = new float[9];
        m.getValues(out);
        for (int i = 0; i < values.length; i++) {
            assertNear("value " + i, values[i], out[i], EPS);
        }
        float[] pts = { 1f, 1f };
        m.mapPoints(pts);
        assertNear("mapped x", 2f, pts[0], EPS);
    }

    // ------------------------------------------------------------------- Rect

    public void testRectDefaultIsEmpty() {
        Rect r = new Rect();
        assertEquals("left", 0, r.left);
        assertEquals("top", 0, r.top);
        assertEquals("right", 0, r.right);
        assertEquals("bottom", 0, r.bottom);
        assertTrue("default rect is empty", r.isEmpty());
    }

    public void testRectSetAndSize() {
        Rect r = new Rect();
        r.set(1, 2, 7, 6);
        assertEquals("left", 1, r.left);
        assertEquals("top", 2, r.top);
        assertEquals("right", 7, r.right);
        assertEquals("bottom", 6, r.bottom);
        assertEquals("width", 6, r.width());
        assertEquals("height", 4, r.height());
    }

    public void testRectInvertedIsEmpty() {
        Rect r = new Rect(10, 10, 5, 5);
        assertTrue("inverted rect is empty", r.isEmpty());
    }

    public void testRectContainsIsHalfOpen() {
        Rect r = new Rect(0, 0, 10, 10);
        assertTrue("top-left inside", r.contains(0, 0));
        assertTrue("interior", r.contains(9, 9));
        assertFalse("right edge exclusive", r.contains(10, 5));
        assertFalse("bottom edge exclusive", r.contains(5, 10));
    }

    public void testRectContainsRect() {
        Rect r = new Rect(0, 0, 10, 10);
        assertTrue("contains inner", r.contains(new Rect(2, 2, 8, 8)));
        assertFalse("does not contain overlapping", r.contains(new Rect(2, 2, 12, 8)));
    }

    public void testRectIntersect() {
        Rect r = new Rect(0, 0, 10, 10);
        assertTrue("intersects", r.intersect(new Rect(5, 5, 15, 15)));
        assertEquals("intersection result", new Rect(5, 5, 10, 10), r);
    }

    public void testRectIntersectDisjointKeepsRect() {
        Rect r = new Rect(0, 0, 10, 10);
        assertFalse("no intersection", r.intersect(new Rect(20, 20, 30, 30)));
        assertEquals("rect unchanged", new Rect(0, 0, 10, 10), r);
    }

    public void testRectUnion() {
        Rect r = new Rect(0, 0, 5, 5);
        r.union(new Rect(10, 10, 20, 20));
        assertEquals("union bounds", new Rect(0, 0, 20, 20), r);
    }

    public void testRectOffset() {
        Rect r = new Rect(1, 2, 3, 4);
        r.offset(10, 20);
        assertEquals("offset rect", new Rect(11, 22, 13, 24), r);
    }

    public void testRectInset() {
        Rect r = new Rect(10, 10, 20, 20);
        r.inset(2, 3);
        assertEquals("inset rect", new Rect(12, 13, 18, 17), r);
    }

    public void testRectCenter() {
        Rect r = new Rect(0, 0, 10, 20);
        assertEquals("centerX", 5, r.centerX());
        assertEquals("centerY", 10, r.centerY());
    }

    public void testRectSort() {
        Rect r = new Rect(10, 10, 0, 0);
        r.sort();
        assertEquals("sorted rect", new Rect(0, 0, 10, 10), r);
    }

    public void testRectSetEmpty() {
        Rect r = new Rect(1, 2, 3, 4);
        r.setEmpty();
        assertTrue("empty after setEmpty", r.isEmpty());
        assertEquals("right is zero", 0, r.right);
    }

    public void testRectEqualsAndHashCode() {
        Rect a = new Rect(1, 2, 3, 4);
        Rect b = new Rect(1, 2, 3, 4);
        assertEquals("equal rects", a, b);
        assertTrue("equal hash codes", a.hashCode() == b.hashCode());
        assertFalse("different rects", a.equals(new Rect(1, 2, 3, 5)));
    }

    // ------------------------------------------------------------------ RectF

    public void testRectFSizeAndCenter() {
        RectF r = new RectF(0f, 0f, 10f, 20f);
        assertNear("width", 10f, r.width(), EPS);
        assertNear("height", 20f, r.height(), EPS);
        assertNear("centerX", 5f, r.centerX(), EPS);
        assertNear("centerY", 10f, r.centerY(), EPS);
    }

    public void testRectFEmptyWhenInverted() {
        assertTrue("inverted RectF is empty", new RectF(10f, 10f, 0f, 0f).isEmpty());
        assertFalse("normal RectF is not empty", new RectF(0f, 0f, 10f, 10f).isEmpty());
    }

    public void testRectFRound() {
        RectF r = new RectF(1.4f, 2.6f, 3.4f, 4.6f);
        Rect out = new Rect();
        r.round(out);
        assertEquals("rounded rect", new Rect(1, 3, 3, 5), out);
    }

    public void testRectFIntersect() {
        RectF r = new RectF(0f, 0f, 10f, 10f);
        assertTrue("intersects", r.intersect(new RectF(5f, 5f, 15f, 15f)));
        assertEquals("intersection result", new RectF(5f, 5f, 10f, 10f), r);
    }

    public void testRectFIntersectDisjointKeepsRect() {
        RectF r = new RectF(0f, 0f, 10f, 10f);
        assertFalse("no intersection", r.intersect(new RectF(20f, 20f, 30f, 30f)));
        assertEquals("rect unchanged", new RectF(0f, 0f, 10f, 10f), r);
    }

    public void testRectFUnion() {
        RectF r = new RectF(0f, 0f, 5f, 5f);
        r.union(new RectF(10f, 10f, 20f, 20f));
        assertEquals("union bounds", new RectF(0f, 0f, 20f, 20f), r);
    }

    public void testRectFOffset() {
        RectF r = new RectF(1f, 2f, 3f, 4f);
        r.offset(10f, 20f);
        assertEquals("offset rect", new RectF(11f, 22f, 13f, 24f), r);
    }

    public void testRectFInset() {
        RectF r = new RectF(10f, 10f, 20f, 20f);
        r.inset(2f, 3f);
        assertEquals("inset rect", new RectF(12f, 13f, 18f, 17f), r);
    }

    public void testRectFContainsIsHalfOpen() {
        RectF r = new RectF(0f, 0f, 10f, 10f);
        assertTrue("interior", r.contains(5f, 5f));
        assertTrue("left edge", r.contains(0f, 5f));
        assertFalse("right edge exclusive", r.contains(10f, 5f));
    }

    public void testRectFFromRect() {
        RectF r = new RectF(new Rect(1, 2, 3, 4));
        assertNear("left", 1f, r.left, EPS);
        assertNear("top", 2f, r.top, EPS);
        assertNear("right", 3f, r.right, EPS);
        assertNear("bottom", 4f, r.bottom, EPS);
    }

    public void testRectFSort() {
        RectF r = new RectF(10f, 10f, 0f, 0f);
        r.sort();
        assertEquals("sorted rect", new RectF(0f, 0f, 10f, 10f), r);
    }

    public void testRectFIntersectsStatic() {
        assertTrue("overlapping",
                RectF.intersects(new RectF(0f, 0f, 10f, 10f), new RectF(5f, 5f, 15f, 15f)));
        assertFalse("disjoint",
                RectF.intersects(new RectF(0f, 0f, 10f, 10f), new RectF(20f, 20f, 30f, 30f)));
    }

    // ----------------------------------------------------------------- Region

    public void testRegionContains() {
        Region r = new Region(0, 0, 10, 10);
        assertTrue("inside", r.contains(5, 5));
        assertFalse("outside", r.contains(15, 5));
    }

    public void testRegionGetBounds() {
        Region r = new Region(1, 2, 8, 9);
        Rect b = new Rect();
        assertTrue("has bounds", r.getBounds(b));
        assertEquals("bounds", new Rect(1, 2, 8, 9), b);
    }

    public void testRegionEmpty() {
        Region r = new Region();
        assertTrue("new region is empty", r.isEmpty());
        r.set(new Rect(0, 0, 10, 10));
        assertFalse("region with rect is not empty", r.isEmpty());
        r.setEmpty();
        assertTrue("empty after setEmpty", r.isEmpty());
    }

    public void testRegionOpIntersect() {
        Region a = new Region(0, 0, 10, 10);
        Region b = new Region(5, 5, 15, 15);
        assertTrue("op succeeds", a.op(b, Region.Op.INTERSECT));
        Rect out = new Rect();
        a.getBounds(out);
        assertEquals("intersection bounds", new Rect(5, 5, 10, 10), out);
    }

    public void testRegionOpUnion() {
        Region a = new Region(0, 0, 5, 5);
        a.op(new Region(10, 10, 20, 20), Region.Op.UNION);
        Rect out = new Rect();
        a.getBounds(out);
        assertEquals("union bounds", new Rect(0, 0, 20, 20), out);
    }

    public void testRegionOpDifference() {
        Region a = new Region(0, 0, 10, 10);
        a.op(new Region(5, 0, 10, 10), Region.Op.DIFFERENCE);
        Rect out = new Rect();
        a.getBounds(out);
        assertEquals("difference bounds", new Rect(0, 0, 5, 10), out);
    }

    // ------------------------------------------------------------------ Paint

    public void testPaintDefaults() {
        Paint p = new Paint();
        assertEquals("style", Paint.Style.FILL, p.getStyle());
        assertEquals("cap", Paint.Cap.BUTT, p.getStrokeCap());
        assertEquals("join", Paint.Join.MITER, p.getStrokeJoin());
        assertEquals("text align", Paint.Align.LEFT, p.getTextAlign());
    }

    public void testPaintTextSizeRoundTrip() {
        Paint p = new Paint();
        p.setTextSize(12.5f);
        assertNear("text size", 12.5f, p.getTextSize(), EPS);
    }

    public void testPaintColorRoundTrip() {
        Paint p = new Paint();
        p.setColor(0xFF123456);
        assertEquals("color", 0xFF123456, p.getColor());
        assertEquals("alpha helper", 255, p.getAlpha());
    }

    public void testPaintSetArgb() {
        Paint p = new Paint();
        p.setARGB(0x80, 1, 2, 3);
        assertEquals("argb color", 0x80010203, p.getColor());
    }

    public void testPaintSetAlphaKeepsRgb() {
        Paint p = new Paint();
        p.setColor(0xFF123456);
        p.setAlpha(0x40);
        assertEquals("only alpha changed", 0x40123456, p.getColor());
    }

    public void testPaintStrokeSettingsRoundTrip() {
        Paint p = new Paint();
        p.setStrokeWidth(7.5f);
        assertNear("stroke width", 7.5f, p.getStrokeWidth(), EPS);
        p.setStrokeCap(Paint.Cap.ROUND);
        assertEquals("cap", Paint.Cap.ROUND, p.getStrokeCap());
        p.setStrokeJoin(Paint.Join.BEVEL);
        assertEquals("join", Paint.Join.BEVEL, p.getStrokeJoin());
        p.setStyle(Paint.Style.STROKE);
        assertEquals("style", Paint.Style.STROKE, p.getStyle());
    }

    public void testPaintAntiAliasFlag() {
        Paint p = new Paint();
        p.setAntiAlias(true);
        assertTrue("antialias set", p.isAntiAlias());
        p.setAntiAlias(false);
        assertFalse("antialias cleared", p.isAntiAlias());
    }

    public void testPaintFilterAndDitherFlags() {
        Paint p = new Paint();
        p.setFilterBitmap(true);
        assertTrue("filter bitmap set", p.isFilterBitmap());
        p.setDither(true);
        assertTrue("dither set", p.isDither());
        p.setFilterBitmap(false);
        assertFalse("filter bitmap cleared", p.isFilterBitmap());
    }

    public void testPaintTextFlags() {
        Paint p = new Paint();
        p.setUnderlineText(true);
        assertTrue("underline", p.isUnderlineText());
        p.setStrikeThruText(true);
        assertTrue("strike thru", p.isStrikeThruText());
        p.setFakeBoldText(true);
        assertTrue("fake bold", p.isFakeBoldText());
        p.setSubpixelText(true);
        assertTrue("subpixel", p.isSubpixelText());
    }

    public void testPaintLetterAndWordSpacing() {
        Paint p = new Paint();
        assertNear("default letter spacing", 0f, p.getLetterSpacing(), EPS);
        p.setLetterSpacing(0.25f);
        assertNear("letter spacing", 0.25f, p.getLetterSpacing(), EPS);
        p.setWordSpacing(3.5f);
        assertNear("word spacing", 3.5f, p.getWordSpacing(), EPS);
    }

    public void testPaintFontFeatureSettings() {
        Paint p = new Paint();
        assertNull("default font feature settings", p.getFontFeatureSettings());
        p.setFontFeatureSettings("smcp");
        assertEquals("font feature settings", "smcp", p.getFontFeatureSettings());
    }

    public void testPaintElegantTextHeight() {
        Paint p = new Paint();
        assertFalse("default elegant height", p.isElegantTextHeight());
        p.setElegantTextHeight(true);
        assertTrue("elegant height set", p.isElegantTextHeight());
    }

    public void testPaintShadowLayerLongColor() {
        Paint p = new Paint();
        p.setShadowLayer(2f, 1f, 2f, Color.pack(Color.RED));
        assertNear("radius", 2f, p.getShadowLayerRadius(), EPS);
        assertNear("dx", 1f, p.getShadowLayerDx(), EPS);
        assertNear("dy", 2f, p.getShadowLayerDy(), EPS);
        assertEquals("color", Color.RED, p.getShadowLayerColor());
    }

    public void testPaintTextLocale() {
        Paint p = new Paint();
        assertNotNull("default locale is never null", p.getTextLocale());
        p.setTextLocale(Locale.US);
        assertEquals("locale", Locale.US, p.getTextLocale());
    }

    public void testPaintTextLocaleNullThrows() {
        assertThrows("null locale", IllegalArgumentException.class, new Block() {
            public void run() {
                new Paint().setTextLocale(null);
            }
        });
    }

    public void testPaintMeasureText() {
        Paint p = new Paint();
        p.setTextSize(20f);
        assertTrue("non-empty text has width", p.measureText("abc") > 0f);
        assertNear("empty text has zero width", 0f, p.measureText(""), EPS);
        assertTrue("single glyph narrower than three",
                p.measureText("a") < p.measureText("abc"));
    }

    public void testPaintMeasureTextNullThrows() {
        assertThrows("null text", IllegalArgumentException.class, new Block() {
            public void run() {
                new Paint().measureText((String) null);
            }
        });
    }

    public void testPaintBreakText() {
        Paint p = new Paint();
        p.setTextSize(20f);
        float total = p.measureText("abcdef");
        float[] measured = new float[1];
        assertEquals("all chars fit", 6, p.breakText("abcdef", true, total * 2f, measured));
        int half = p.breakText("abcdef", true, total * 0.5f, null);
        assertTrue("some but not all chars fit, got " + half, half >= 1 && half < 6);
    }

    public void testPaintGetTextWidths() {
        Paint p = new Paint();
        p.setTextSize(20f);
        float[] widths = new float[3];
        assertEquals("count", 3, p.getTextWidths("abc", widths));
        float sum = widths[0] + widths[1] + widths[2];
        assertNear("sum of advances equals measureText", p.measureText("abc"), sum, 0.5f);
        float[] charWidths = new float[3];
        assertEquals("char[] count", 3, p.getTextWidths("abc".toCharArray(), 0, 3, charWidths));
    }

    public void testPaintGetTextBounds() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Rect r = new Rect();
        p.getTextBounds("A", 0, 1, r);
        assertFalse("text has bounds", r.isEmpty());
        assertTrue("bounds have width", r.width() > 0);
        assertTrue("bounds have height", r.height() > 0);
    }

    public void testPaintFontMetrics() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Paint.FontMetrics fm = p.getFontMetrics();
        assertTrue("ascent is negative, was " + fm.ascent, fm.ascent < 0f);
        assertTrue("descent is positive, was " + fm.descent, fm.descent > 0f);
        Paint.FontMetricsInt fmi = p.getFontMetricsInt();
        assertTrue("int ascent is negative", fmi.ascent < 0);
        assertTrue("int descent is positive", fmi.descent > 0);
    }

    public void testPaintGetTextPath() {
        Paint p = new Paint();
        p.setTextSize(20f);
        Path path = new Path();
        p.getTextPath("A", 0, 1, 0f, 0f, path);
        assertFalse("text outline is not empty", path.isEmpty());
    }

    public void testPaintGetFillPath() {
        Paint p = new Paint();
        Path src = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        assertTrue("filled path", p.getFillPath(src, dst));
        RectF b = bounds(dst);
        assertNear("left", 0f, b.left, 1f);
        assertNear("right", 10f, b.right, 1f);
        assertNear("bottom", 10f, b.bottom, 1f);
    }

    public void testPaintHasGlyph() {
        Paint p = new Paint();
        p.setTextSize(20f);
        assertTrue("latin 'a' is available", p.hasGlyph("a"));
        assertFalse("empty string has no glyph", p.hasGlyph(""));
    }

    public void testPaintSetCopiesLetterSpacing() {
        Paint src = new Paint();
        src.setLetterSpacing(0.3f);
        Paint dst = new Paint();
        dst.set(src);
        assertNear("letter spacing copied by set()", 0.3f, dst.getLetterSpacing(), EPS);
    }

    public void testPaintCopyConstructorCopiesLetterSpacing() {
        Paint src = new Paint();
        src.setLetterSpacing(0.4f);
        Paint copy = new Paint(src);
        assertNear("letter spacing copied by constructor", 0.4f, copy.getLetterSpacing(), EPS);
    }

    public void testPaintResetRestoresDefaults() {
        Paint p = new Paint();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5f);
        p.setAntiAlias(true);
        p.reset();
        assertEquals("style", Paint.Style.FILL, p.getStyle());
        assertNear("stroke width", 0f, p.getStrokeWidth(), EPS);
        assertFalse("antialias", p.isAntiAlias());
    }

    public void testPaintColorFilterRoundTrip() {
        Paint p = new Paint();
        assertNull("no filter by default", p.getColorFilter());
        ColorFilter filter = new ColorMatrixColorFilter(new float[20]);
        assertSame("set returns the filter", filter, p.setColorFilter(filter));
        assertSame("get returns the filter", filter, p.getColorFilter());
        assertNull("null clears the filter", p.setColorFilter(null));
    }

    // ----------------------------------------------------------- Bitmap/Canvas

    public void testBitmapCreate() {
        Bitmap b = newBitmap(10, 20);
        assertEquals("width", 10, b.getWidth());
        assertEquals("height", 20, b.getHeight());
        assertEquals("config", Bitmap.Config.ARGB_8888, b.getConfig());
        assertTrue("ARGB_8888 has alpha", b.hasAlpha());
        assertTrue("row bytes positive", b.getRowBytes() > 0);
    }

    public void testBitmapCreateInvalidSize() {
        assertThrows("zero width", IllegalArgumentException.class, new Block() {
            public void run() {
                Bitmap.createBitmap(0, 10, Bitmap.Config.ARGB_8888);
            }
        });
    }

    public void testBitmapSetGetPixel() {
        Bitmap b = newBitmap(10, 10);
        b.setPixel(1, 2, Color.RED);
        assertEquals("pixel round trip", Color.RED, b.getPixel(1, 2));
        assertEquals("neighbour untouched", 0, b.getPixel(2, 2));
    }

    public void testBitmapEraseColor() {
        Bitmap b = newBitmap(4, 4);
        b.eraseColor(Color.MAGENTA);
        assertEquals("erased corner", Color.MAGENTA, b.getPixel(0, 0));
        assertEquals("erased corner 2", Color.MAGENTA, b.getPixel(3, 3));
    }

    public void testBitmapGetPixels() {
        Bitmap b = newBitmap(2, 2);
        b.setPixel(0, 0, Color.RED);
        b.setPixel(1, 0, Color.GREEN);
        int[] pixels = new int[4];
        b.getPixels(pixels, 0, 2, 0, 0, 2, 2);
        assertEquals("first pixel", Color.RED, pixels[0]);
        assertEquals("second pixel", Color.GREEN, pixels[1]);
    }

    public void testBitmapCopyIsIndependent() {
        Bitmap b = newBitmap(4, 4);
        b.setPixel(0, 0, Color.RED);
        Bitmap copy = b.copy(Bitmap.Config.ARGB_8888, true);
        assertNotNull("copy created", copy);
        assertEquals("copy has the pixel", Color.RED, copy.getPixel(0, 0));
        copy.setPixel(0, 0, Color.BLUE);
        assertEquals("original unchanged", Color.RED, b.getPixel(0, 0));
    }

    public void testBitmapSameAs() {
        Bitmap a = newBitmap(4, 4);
        a.setPixel(1, 1, Color.RED);
        Bitmap b = a.copy(Bitmap.Config.ARGB_8888, true);
        assertTrue("identical content", a.sameAs(b));
        b.setPixel(1, 1, Color.BLUE);
        assertFalse("different content", a.sameAs(b));
    }

    public void testBitmapCreateScaled() {
        Bitmap b = newBitmap(4, 4);
        Bitmap scaled = Bitmap.createScaledBitmap(b, 8, 8, true);
        assertEquals("scaled width", 8, scaled.getWidth());
        assertEquals("scaled height", 8, scaled.getHeight());
    }

    public void testBitmapCompressPngRoundTrip() {
        Bitmap b = newBitmap(4, 4);
        b.setPixel(1, 1, Color.RED);
        b.setPixel(2, 2, Color.GREEN);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue("compress png", b.compress(Bitmap.CompressFormat.PNG, 100, out));
        byte[] png = out.toByteArray();
        assertTrue("png bytes produced", png.length > 0);
        Bitmap back = BitmapFactory.decodeByteArray(png, 0, png.length);
        assertNotNull("png decoded", back);
        assertEquals("width", 4, back.getWidth());
        assertEquals("height", 4, back.getHeight());
        assertEquals("red pixel survives png", Color.RED, back.getPixel(1, 1));
        assertEquals("green pixel survives png", Color.GREEN, back.getPixel(2, 2));
    }

    public void testBitmapCompressJpegRoundTrip() {
        Bitmap b = newBitmap(8, 8);
        b.eraseColor(Color.RED);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue("compress jpeg", b.compress(Bitmap.CompressFormat.JPEG, 90, out));
        byte[] jpeg = out.toByteArray();
        assertTrue("jpeg bytes produced", jpeg.length > 0);
        Bitmap back = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
        assertNotNull("jpeg decoded", back);
        assertEquals("width", 8, back.getWidth());
        assertEquals("height", 8, back.getHeight());
        int pixel = back.getPixel(4, 4);
        assertTrue("jpeg keeps the red dominant", Color.red(pixel) > 200);
    }

    public void testCanvasDrawColor() {
        Bitmap b = newBitmap(10, 10);
        Canvas c = new Canvas(b);
        assertEquals("canvas width", 10, c.getWidth());
        c.drawColor(Color.GREEN);
        assertEquals("corner", Color.GREEN, b.getPixel(0, 0));
        assertEquals("opposite corner", Color.GREEN, b.getPixel(9, 9));
    }

    public void testCanvasDrawRect() {
        Bitmap b = newBitmap(10, 10);
        Canvas c = new Canvas(b);
        c.drawColor(Color.GREEN);
        Paint paint = new Paint();
        paint.setColor(Color.RED);
        c.drawRect(2, 2, 8, 8, paint);
        assertEquals("inside the rect", Color.RED, b.getPixel(5, 5));
        assertEquals("outside the rect", Color.GREEN, b.getPixel(1, 1));
    }

    public void testCanvasDrawCircle() {
        Bitmap b = newBitmap(10, 10);
        Canvas c = new Canvas(b);
        c.drawColor(Color.GREEN);
        Paint paint = new Paint();
        paint.setColor(Color.RED);
        c.drawCircle(5, 5, 3, paint);
        assertEquals("circle center", Color.RED, b.getPixel(5, 5));
        assertEquals("far corner untouched", Color.GREEN, b.getPixel(0, 0));
    }

    public void testCanvasTranslateSaveRestore() {
        Bitmap b = newBitmap(10, 10);
        Canvas c = new Canvas(b);
        c.drawColor(Color.GREEN);
        Paint paint = new Paint();
        paint.setColor(Color.RED);
        c.save();
        c.translate(5, 0);
        c.drawRect(0, 0, 5, 5, paint);
        c.restore();
        assertEquals("translated rect drawn", Color.RED, b.getPixel(6, 0));
        assertEquals("untranslated corner untouched", Color.GREEN, b.getPixel(1, 1));
    }

    public void testCanvasDrawBitmap() {
        Bitmap src = newBitmap(4, 4);
        src.eraseColor(Color.RED);
        Bitmap dst = newBitmap(10, 10);
        Canvas c = new Canvas(dst);
        c.drawColor(Color.GREEN);
        c.drawBitmap(src, 0f, 0f, null);
        assertEquals("bitmap drawn", Color.RED, dst.getPixel(2, 2));
        assertEquals("outside bitmap", Color.GREEN, dst.getPixel(8, 8));
    }

    // ----------------------------------------------------------------- Insets

    public void testInsetsOfFields() {
        Insets i = Insets.of(1, 2, 3, 4);
        assertEquals("left", 1, i.left);
        assertEquals("top", 2, i.top);
        assertEquals("right", 3, i.right);
        assertEquals("bottom", 4, i.bottom);
    }

    public void testInsetsZeroIsNoneSingleton() {
        assertSame("zero insets is NONE", Insets.NONE, Insets.of(0, 0, 0, 0));
    }

    public void testInsetsOfRect() {
        Insets i = Insets.of(new Rect(1, 2, 3, 4));
        assertEquals("from rect", Insets.of(1, 2, 3, 4), i);
    }

    public void testInsetsOfNullRect() {
        assertSame("null rect is NONE", Insets.NONE, Insets.of((Rect) null));
    }

    public void testInsetsAdd() {
        assertEquals("add",
                Insets.of(11, 22, 33, 44),
                Insets.add(Insets.of(1, 2, 3, 4), Insets.of(10, 20, 30, 40)));
    }

    public void testInsetsSubtract() {
        assertEquals("subtract",
                Insets.of(-9, -18, -27, -36),
                Insets.subtract(Insets.of(1, 2, 3, 4), Insets.of(10, 20, 30, 40)));
    }

    public void testInsetsMax() {
        assertEquals("max",
                Insets.of(10, 2, 30, 4),
                Insets.max(Insets.of(1, 2, 3, 4), Insets.of(10, 0, 30, 0)));
    }

    public void testInsetsMin() {
        assertEquals("min",
                Insets.of(1, 0, 3, 0),
                Insets.min(Insets.of(1, 2, 3, 4), Insets.of(10, 0, 30, 0)));
    }

    public void testInsetsParcelRoundTrip() {
        Insets original = Insets.of(1, 2, 3, 4);
        Parcel p = Parcel.obtain();
        try {
            original.writeToParcel(p, 0);
            p.setDataPosition(0);
            Insets back = Insets.CREATOR.createFromParcel(p);
            assertEquals("round trip", original, back);
        } finally {
            p.recycle();
        }
    }

    public void testInsetsCreatorNewArray() {
        Insets[] array = Insets.CREATOR.newArray(3);
        assertEquals("array length", 3, array.length);
        assertNull("elements start null", array[0]);
    }

    public void testInsetsEqualsAndHashCode() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(1, 2, 3, 4);
        assertEquals("equal insets", a, b);
        assertTrue("equal hash codes", a.hashCode() == b.hashCode());
        assertFalse("different insets", a.equals(Insets.of(1, 2, 3, 5)));
    }

    public void testInsetsToString() {
        String s = Insets.of(1, 2, 3, 4).toString();
        assertTrue("mentions left, was " + s, s.contains("left=1"));
        assertTrue("mentions bottom, was " + s, s.contains("bottom=4"));
    }

    // ---------------------------------------------------------------- Outline

    public void testOutlineStartsEmpty() {
        Outline o = new Outline();
        assertTrue("new outline is empty", o.isEmpty());
        assertTrue("empty outline cannot clip", o.canClip());   // Android 10: only a convex path cannot clip
    }

    public void testOutlineSetRect() {
        Outline o = new Outline();
        o.setRect(1, 2, 11, 22);
        assertFalse("not empty", o.isEmpty());
        assertTrue("rect outline can clip", o.canClip());
        Rect r = new Rect();
        assertTrue("has rect", o.getRect(r));
        assertEquals("rect", new Rect(1, 2, 11, 22), r);
        assertNear("radius of a plain rect", 0f, o.getRadius(), EPS);
    }

    public void testOutlineSetRoundRect() {
        Outline o = new Outline();
        o.setRoundRect(0, 0, 10, 10, 3f);
        assertNear("radius", 3f, o.getRadius(), EPS);
        Rect r = new Rect();
        assertTrue("has rect", o.getRect(r));
        assertEquals("rect", new Rect(0, 0, 10, 10), r);
    }

    public void testOutlineInvalidRectIsEmpty() {
        Outline o = new Outline();
        o.setRect(10, 10, 0, 0);
        assertTrue("inverted rect yields empty outline", o.isEmpty());
        assertTrue("no clip for empty outline", o.canClip());   // Android 10: only a convex path cannot clip
    }

    public void testOutlineOffset() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        o.offset(5, -5);
        Rect r = new Rect();
        o.getRect(r);
        assertEquals("offset rect", new Rect(5, -5, 15, 5), r);
    }

    public void testOutlineSetOvalRadius() {
        Outline o = new Outline();
        o.setOval(0, 0, 10, 10);
        assertNear("circle radius is half the height", 5f, o.getRadius(), EPS);
        o.setOval(0, 0, 20, 10);   // jbr [AC207]: Android 10 keeps a non-circle as a path
        assertTrue("oval has no radius", o.getRadius() == Float.NEGATIVE_INFINITY);
        assertFalse("oval has no rect", o.getRect(new Rect()));
    }

    public void testOutlineAlpha() {
        Outline o = new Outline();
        o.setAlpha(0.5f);
        assertNear("alpha", 0.5f, o.getAlpha(), EPS);
    }

    public void testOutlineCopyIsIndependent() {
        Outline src = new Outline();
        src.setRect(0, 0, 10, 10);
        Outline copy = new Outline(src);
        copy.offset(100, 0);
        Rect srcRect = new Rect();
        Rect copyRect = new Rect();
        src.getRect(srcRect);
        copy.getRect(copyRect);
        assertEquals("source unchanged", new Rect(0, 0, 10, 10), srcRect);
        assertEquals("copy moved", new Rect(100, 0, 110, 10), copyRect);
    }

    public void testOutlineSetEmptyClears() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        o.setEmpty();
        assertTrue("empty", o.isEmpty());
        assertTrue("no clip", o.canClip());   // Android 10: only a convex path cannot clip
        assertFalse("no rect", o.getRect(new Rect()));
    }
}
