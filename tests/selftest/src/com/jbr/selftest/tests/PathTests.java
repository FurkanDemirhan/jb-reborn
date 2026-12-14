package com.jbr.selftest.tests;

import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.RectF;

import static com.jbr.selftest.JbrCheck.*;

/** android.graphics.Path against Android 10 behaviour, verified through bounds and emptiness. */
public class PathTests {

    private static Path rectPath(float l, float t, float r, float b) {
        Path p = new Path();
        p.addRect(new RectF(l, t, r, b), Path.Direction.CW);
        return p;
    }

    private static RectF bounds(Path p) {
        RectF b = new RectF();
        p.computeBounds(b, true);
        return b;
    }

    private static void assertNear(String msg, float expected, float actual, float eps) {
        assertTrue(msg + ": expected " + expected + " but was " + actual,
                Math.abs(expected - actual) <= eps);
    }

    // ---------------- basic state ----------------

    public void testNewPathIsEmpty() {
        assertTrue("new Path().isEmpty()", new Path().isEmpty());
    }

    public void testMoveToMakesPathNotEmpty() {
        Path p = new Path();
        p.moveTo(1, 2);
        assertFalse("path after moveTo is not empty", p.isEmpty());
    }

    public void testLineToWithoutMoveStartsAtOrigin() {
        Path p = new Path();
        p.lineTo(10, 20);
        RectF b = bounds(p);
        assertNear("left", 0f, b.left, 0.01f);
        assertNear("right", 10f, b.right, 0.01f);
        assertNear("bottom", 20f, b.bottom, 0.01f);
    }

    public void testComputeBoundsOfEmptyPathIsZero() {
        RectF b = bounds(new Path());
        assertEquals("empty bounds left", 0f, b.left, 1e-4);
        assertEquals("empty bounds top", 0f, b.top, 1e-4);
        assertEquals("empty bounds right", 0f, b.right, 1e-4);
        assertEquals("empty bounds bottom", 0f, b.bottom, 1e-4);
    }

    public void testResetClearsGeometry() {
        Path p = rectPath(0, 0, 10, 10);
        p.reset();
        assertTrue("path empty after reset", p.isEmpty());
    }

    public void testResetKeepsFillType() {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        p.addRect(new RectF(0, 0, 10, 10), Path.Direction.CW);
        p.reset();
        assertEquals("fill type survives reset", Path.FillType.EVEN_ODD,
                p.getFillType());
    }

    public void testRewindClearsGeometry() {
        Path p = rectPath(0, 0, 10, 10);
        p.rewind();
        assertTrue("path empty after rewind", p.isEmpty());
    }

    public void testDefaultFillTypeIsWinding() {
        assertEquals("default fill type", Path.FillType.WINDING,
                new Path().getFillType());
    }

    public void testSetFillType() {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        assertEquals("fill type after set", Path.FillType.EVEN_ODD, p.getFillType());
    }

    public void testEvenOddIsNotInverse() {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        assertFalse("EVEN_ODD is not inverse", p.isInverseFillType());
    }

    public void testInverseWindingIsInverse() {
        Path p = new Path();
        p.setFillType(Path.FillType.INVERSE_WINDING);
        assertTrue("INVERSE_WINDING is inverse", p.isInverseFillType());
    }

    public void testToggleInverseFillType() {
        Path p = new Path();
        assertFalse("winding is not inverse", p.isInverseFillType());
        p.toggleInverseFillType();
        assertTrue("inverse after toggle", p.isInverseFillType());
        assertEquals("fill type after toggle", Path.FillType.INVERSE_WINDING,
                p.getFillType());
        p.toggleInverseFillType();
        assertFalse("not inverse after second toggle", p.isInverseFillType());
    }

    // ---------------- shapes ----------------

    public void testAddRectBoundsAndIsRect() {
        Path p = new Path();
        RectF r = new RectF(1, 2, 30, 40);
        p.addRect(r, Path.Direction.CW);
        RectF b = new RectF();
        assertTrue("path added from a rect is a rect", p.isRect(b));
        assertEquals("isRect left", 1f, b.left, 1e-4);
        assertEquals("isRect right", 30f, b.right, 1e-4);
    }

    public void testAddRectSixFloats() {
        Path p = new Path();
        p.addRect(1, 2, 3, 4, Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("left", 1f, b.left, 1e-4);
        assertEquals("top", 2f, b.top, 1e-4);
        assertEquals("right", 3f, b.right, 1e-4);
        assertEquals("bottom", 4f, b.bottom, 1e-4);
    }

    public void testAddRectNullThrows() {
        assertThrows("addRect(null) throws NullPointerException",
                NullPointerException.class, new Block() {
                    public void run() throws Throwable {
                        new Path().addRect((RectF) null, Path.Direction.CW);
                    }
                });
    }

    public void testAddOvalBounds() {
        Path p = new Path();
        p.addOval(new RectF(0, 0, 20, 10), Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("oval left", 0f, b.left, 0.01f);
        assertEquals("oval right", 20f, b.right, 0.01f);
        assertEquals("oval bottom", 10f, b.bottom, 0.01f);
    }

    public void testAddOvalSixFloats() {
        Path p = new Path();
        p.addOval(0, 0, 8, 8, Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("oval right", 8f, b.right, 0.01f);
    }

    public void testAddOvalNullThrows() {
        assertThrows("addOval(null) throws NullPointerException",
                NullPointerException.class, new Block() {
                    public void run() throws Throwable {
                        new Path().addOval((RectF) null, Path.Direction.CW);
                    }
                });
    }

    public void testAddCircleBounds() {
        Path p = new Path();
        p.addCircle(5, 5, 2, Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("circle left", 3f, b.left, 0.01f);
        assertEquals("circle top", 3f, b.top, 0.01f);
        assertEquals("circle right", 7f, b.right, 0.01f);
        assertEquals("circle bottom", 7f, b.bottom, 0.01f);
    }

    public void testAddRoundRectBounds() {
        Path p = new Path();
        p.addRoundRect(new RectF(0, 0, 40, 20), 4, 4, Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("round rect right", 40f, b.right, 0.5f);
        assertEquals("round rect bottom", 20f, b.bottom, 0.5f);
    }

    public void testAddRoundRectRadiiArray() {
        Path p = new Path();
        p.addRoundRect(new RectF(0, 0, 40, 20), new float[] {2, 2, 2, 2, 2, 2, 2, 2},
                Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("round rect right", 40f, b.right, 0.5f);
    }

    public void testAddRoundRectSixFloats() {
        Path p = new Path();
        p.addRoundRect(0, 0, 30, 30, 5, 5, Path.Direction.CW);
        RectF b = bounds(p);
        assertEquals("right", 30f, b.right, 0.5f);
    }

    public void testAddArcStaysInsideOval() {
        Path p = new Path();
        RectF oval = new RectF(0, 0, 100, 100);
        p.addArc(oval, 0, 90);
        assertFalse("arc path is not empty", p.isEmpty());
        RectF b = bounds(p);
        assertTrue("arc bounds " + b + " inside oval", oval.contains(b));
    }

    public void testAddArcSixFloats() {
        Path p = new Path();
        p.addArc(0, 0, 100, 100, 0, 90);
        assertFalse("addArc(6 floats) is not empty", p.isEmpty());
    }

    public void testAddArcNullOvalThrows() {
        assertThrows("addArc(null) throws NullPointerException",
                NullPointerException.class, new Block() {
                    public void run() throws Throwable {
                        new Path().addArc((RectF) null, 0, 90);
                    }
                });
    }

    public void testArcToStaysInsideOval() {
        Path p = new Path();
        RectF oval = new RectF(0, 0, 100, 100);
        p.arcTo(oval, 0, 90, true);
        RectF b = bounds(p);
        assertTrue("arcTo bounds " + b + " inside oval", oval.contains(b));
    }

    public void testArcToWithoutForceMoveTo() {
        Path p = new Path();
        p.moveTo(200, 200);
        p.arcTo(new RectF(0, 0, 100, 100), 0, 90);
        RectF b = bounds(p);
        assertTrue("arcTo connects from the previous point", b.right > 199 || b.bottom > 199
                || b.width() > 100);
    }

    public void testArcToSixFloats() {
        Path p = new Path();
        p.arcTo(0, 0, 50, 50, 0, 180, true);
        assertFalse("arcTo(6 floats) is not empty", p.isEmpty());
    }

    // ---------------- composition ----------------

    public void testAddPathCopiesSource() {
        Path src = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        dst.addPath(src);
        src.reset();
        assertFalse("dst keeps the copied geometry", dst.isEmpty());
        assertEquals("dst right", 10f, bounds(dst).right, 1e-4);
    }

    public void testAddPathWithOffset() {
        Path src = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        dst.addPath(src, 5, 5);
        RectF b = bounds(dst);
        assertEquals("offset left", 5f, b.left, 0.01f);
        assertEquals("offset bottom", 15f, b.bottom, 0.01f);
    }

    public void testAddPathWithMatrix() {
        Path src = rectPath(0, 0, 10, 10);
        Matrix m = new Matrix();
        m.setTranslate(7, 0);
        Path dst = new Path();
        dst.addPath(src, m);
        assertEquals("translated right", 17f, bounds(dst).right, 0.01f);
    }

    public void testSetCopiesPath() {
        Path src = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        dst.set(src);
        assertEquals("copied right", 10f, bounds(dst).right, 1e-4);
    }

    public void testCopyConstructorCopiesBounds() {
        Path src = rectPath(0, 0, 10, 10);
        Path copy = new Path(src);
        assertEquals("copy right", 10f, bounds(copy).right, 1e-4);
    }

    public void testCopyConstructorIsIndependent() {
        Path src = rectPath(0, 0, 10, 10);
        Path copy = new Path(src);
        src.reset();
        assertFalse("copy unaffected by src reset", copy.isEmpty());
    }

    public void testOffsetInPlace() {
        Path p = rectPath(0, 0, 10, 10);
        p.offset(3, 4);
        RectF b = bounds(p);
        assertEquals("left", 3f, b.left, 0.01f);
        assertEquals("top", 4f, b.top, 0.01f);
    }

    public void testOffsetIntoDstLeavesSource() {
        Path p = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        p.offset(5, 0, dst);
        assertEquals("src unchanged", 0f, bounds(p).left, 0.01f);
        assertEquals("dst offset", 5f, bounds(dst).left, 0.01f);
    }

    public void testTransformInPlace() {
        Path p = rectPath(0, 0, 10, 10);
        Matrix m = new Matrix();
        m.setTranslate(10, 20);
        p.transform(m);
        RectF b = bounds(p);
        assertEquals("transformed left", 10f, b.left, 0.01f);
        assertEquals("transformed top", 20f, b.top, 0.01f);
    }

    public void testTransformIntoDstLeavesSource() {
        Path p = rectPath(0, 0, 10, 10);
        Path dst = new Path();
        Matrix m = new Matrix();
        m.setTranslate(1, 2);
        p.transform(m, dst);
        assertEquals("src unchanged", 0f, bounds(p).left, 0.01f);
        assertEquals("dst left", 1f, bounds(dst).left, 0.01f);
        assertEquals("dst top", 2f, bounds(dst).top, 0.01f);
    }

    public void testTransformScaleDoublesBounds() {
        Path p = rectPath(0, 0, 10, 10);
        Matrix m = new Matrix();
        m.setScale(2, 2);
        p.transform(m);
        assertEquals("scaled right", 20f, bounds(p).right, 0.01f);
    }

    // ---------------- boolean ops ----------------

    public void testOpUnionBounds() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(20, 0, 30, 10);
        Path out = new Path();
        assertTrue("op returned true", out.op(a, b, Path.Op.UNION));
        RectF bounds = bounds(out);
        assertNear("union left", 0f, bounds.left, 2f);
        assertNear("union right", 30f, bounds.right, 2f);
    }

    public void testOpIntersectDisjointRectsIsEmpty() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(20, 20, 30, 30);
        Path out = new Path();
        out.op(a, b, Path.Op.INTERSECT);
        assertTrue("intersection of disjoint paths is empty", out.isEmpty());
    }

    public void testOpIntersectOverlapping() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(5, 5, 15, 15);
        Path out = new Path();
        out.op(a, b, Path.Op.INTERSECT);
        RectF bounds = bounds(out);
        assertNear("intersect left", 5f, bounds.left, 2f);
        assertNear("intersect right", 10f, bounds.right, 2f);
        assertNear("intersect bottom", 10f, bounds.bottom, 2f);
    }

    public void testOpDifferenceRemovesSecondRect() {
        Path a = rectPath(0, 0, 10, 10);
        Path b = rectPath(5, 0, 15, 10);
        Path out = new Path();
        out.op(a, b, Path.Op.DIFFERENCE);
        RectF bounds = bounds(out);
        assertNear("difference right", 5f, bounds.right, 2f);
        assertNear("difference left", 0f, bounds.left, 2f);
    }

    public void testOpOnSelfMutatesPath() {
        Path p = rectPath(0, 0, 10, 10);
        Path other = rectPath(100, 100, 110, 110);
        p.op(other, Path.Op.UNION);
        RectF b = bounds(p);
        assertNear("union with far rect extends right", 110f, b.right, 2f);
    }

    // ---------------- other members ----------------

    public void testApproximateReturnsTriples() {
        Path p = new Path();
        p.moveTo(0, 0);
        p.lineTo(10, 0);
        float[] a = p.approximate(1f);
        assertEquals("approximate length is a multiple of 3", 0, a.length % 3);
        assertTrue("approximate has at least two points, was " + a.length, a.length >= 6);
    }

    public void testApproximateStartsWithPathStart() {
        Path p = new Path();
        p.moveTo(3, 4);
        p.lineTo(13, 4);
        float[] a = p.approximate(1f);
        assertNear("first fraction", 0f, a[0], 1e-6f);
        assertNear("first point x", 3f, a[1], 0.5f);
        assertNear("first point y", 4f, a[2], 0.5f);
    }

    public void testIncReserveDoesNotChangePath() {
        Path p = new Path();
        p.incReserve(100);
        assertTrue("incReserve keeps path empty", p.isEmpty());
    }

    public void testSetLastPoint() {
        Path p = new Path();
        p.moveTo(0, 0);
        p.lineTo(10, 10);
        p.setLastPoint(20, 5);
        RectF b = bounds(p);
        assertEquals("last point x", 20f, b.right, 0.01f);
    }

    public void testCloseDoesNotChangeBounds() {
        Path p = new Path();
        p.moveTo(0, 0);
        p.lineTo(10, 0);
        p.lineTo(10, 10);
        p.close();
        RectF b = bounds(p);
        assertEquals("closed path right", 10f, b.right, 0.01f);
        assertEquals("closed path bottom", 10f, b.bottom, 0.01f);
    }
}
