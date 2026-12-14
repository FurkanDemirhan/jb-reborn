package com.jbr.selftest.tests;

import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.RectF;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * Tests for android.graphics.Path (no display needed).
 */
public class GraphicsPathTests {

    private static void assertBounds(String msg, RectF b, float l, float t, float r, float bo) {
        assertBounds(msg, b, l, t, r, bo, 0.51f);
    }

    private static void assertBounds(String msg, RectF b, float l, float t, float r, float bo,
                                     float eps) {
        assertTrue(msg + " left=" + b.left, Math.abs(b.left - l) <= eps);
        assertTrue(msg + " top=" + b.top, Math.abs(b.top - t) <= eps);
        assertTrue(msg + " right=" + b.right, Math.abs(b.right - r) <= eps);
        assertTrue(msg + " bottom=" + b.bottom, Math.abs(b.bottom - bo) <= eps);
    }

    private static RectF boundsOf(Path p) {
        RectF b = new RectF();
        p.computeBounds(b, true);
        return b;
    }

    // ---------------------------------------------------------------- empty / reset

    public void testPathNewIsEmpty() {
        Path p = new Path();
        assertTrue("new Path().isEmpty()", p.isEmpty());
    }

    public void testPathNewBoundsAreZero() {
        Path p = new Path();
        assertBounds("empty path bounds", boundsOf(p), 0f, 0f, 0f, 0f);
    }

    public void testPathLineToNotEmpty() {
        Path p = new Path();
        p.moveTo(0f, 0f);
        p.lineTo(10f, 10f);
        assertFalse("path after lineTo isEmpty", p.isEmpty());
    }

    public void testPathResetMakesEmpty() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.reset();
        assertTrue("reset() -> isEmpty", p.isEmpty());
        assertBounds("reset() bounds", boundsOf(p), 0f, 0f, 0f, 0f);
    }

    public void testPathRewindMakesEmpty() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.rewind();
        assertTrue("rewind() -> isEmpty", p.isEmpty());
    }

    public void testPathResetKeepsFillType() {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.reset();
        assertEquals("reset keeps fill type", Path.FillType.EVEN_ODD, p.getFillType());
    }

    public void testPathRewindKeepsFillType() {
        Path p = new Path();
        p.setFillType(Path.FillType.INVERSE_WINDING);
        p.addCircle(5f, 5f, 3f, Path.Direction.CW);
        p.rewind();
        assertEquals("rewind keeps fill type", Path.FillType.INVERSE_WINDING, p.getFillType());
    }

    public void testPathIncReserveDoesNotChangeBounds() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.incReserve(100);
        assertBounds("incReserve keeps bounds", boundsOf(p), 0f, 0f, 10f, 10f);
    }

    // ---------------------------------------------------------------- fill type

    public void testPathDefaultFillTypeIsWinding() {
        assertEquals("default fill type", Path.FillType.WINDING, new Path().getFillType());
    }

    public void testPathSetFillTypeRoundTrip() {
        Path p = new Path();
        for (Path.FillType ft : Path.FillType.values()) {
            p.setFillType(ft);
            assertEquals("fill type round trip " + ft, ft, p.getFillType());
        }
    }

    public void testPathIsInverseFillTypeFalseForWinding() {
        Path p = new Path();
        p.setFillType(Path.FillType.WINDING);
        assertFalse("WINDING is not inverse", p.isInverseFillType());
    }

    public void testPathIsInverseFillTypeFalseForEvenOdd() {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        assertFalse("EVEN_ODD is not inverse", p.isInverseFillType());
    }

    public void testPathIsInverseFillTypeTrueForInverseWinding() {
        Path p = new Path();
        p.setFillType(Path.FillType.INVERSE_WINDING);
        assertTrue("INVERSE_WINDING is inverse", p.isInverseFillType());
    }

    public void testPathIsInverseFillTypeTrueForInverseEvenOdd() {
        Path p = new Path();
        p.setFillType(Path.FillType.INVERSE_EVEN_ODD);
        assertTrue("INVERSE_EVEN_ODD is inverse", p.isInverseFillType());
    }

    public void testPathToggleInverseFillType() {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        p.toggleInverseFillType();
        assertEquals("toggle EVEN_ODD -> INVERSE_EVEN_ODD", Path.FillType.INVERSE_EVEN_ODD,
                p.getFillType());
        p.toggleInverseFillType();
        assertEquals("toggle back", Path.FillType.EVEN_ODD, p.getFillType());
    }

    public void testPathToggleInverseFillTypeOnWinding() {
        Path p = new Path();
        p.setFillType(Path.FillType.WINDING);
        p.toggleInverseFillType();
        assertEquals("toggle WINDING -> INVERSE_WINDING", Path.FillType.INVERSE_WINDING,
                p.getFillType());
    }

    // ---------------------------------------------------------------- copy / set

    public void testPathCopyConstructorCopiesBounds() {
        Path src = new Path();
        src.addRect(1f, 2f, 11f, 12f, Path.Direction.CW);
        Path copy = new Path(src);
        assertBounds("copy ctor bounds", boundsOf(copy), 1f, 2f, 11f, 12f);
    }

    public void testPathCopyConstructorFromEmpty() {
        Path copy = new Path(new Path());
        assertTrue("copy of empty is empty", copy.isEmpty());
    }

    public void testPathCopyConstructorFromNull() {
        Path copy = new Path(null);
        assertTrue("copy of null is empty", copy.isEmpty());
    }

    public void testPathCopyIsIndependent() {
        Path src = new Path();
        src.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Path copy = new Path(src);
        src.addRect(20f, 20f, 30f, 30f, Path.Direction.CW);
        assertBounds("copy unaffected by src change", boundsOf(copy), 0f, 0f, 10f, 10f);
    }

    public void testPathSetCopiesContents() {
        Path src = new Path();
        src.addRect(3f, 4f, 13f, 14f, Path.Direction.CW);
        Path dst = new Path();
        dst.set(src);
        assertBounds("set() copies bounds", boundsOf(dst), 3f, 4f, 13f, 14f);
    }

    public void testPathSetSelfIsNoOp() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.set(p);
        assertBounds("set(self) unchanged", boundsOf(p), 0f, 0f, 10f, 10f);
    }

    // ---------------------------------------------------------------- rects / isRect

    public void testPathAddRectFloatBounds() {
        Path p = new Path();
        p.addRect(1f, 2f, 11f, 22f, Path.Direction.CW);
        assertBounds("addRect(float) bounds", boundsOf(p), 1f, 2f, 11f, 22f);
    }

    public void testPathAddRectRectFBounds() {
        Path p = new Path();
        p.addRect(new RectF(1f, 2f, 11f, 22f), Path.Direction.CCW);
        assertBounds("addRect(RectF) bounds", boundsOf(p), 1f, 2f, 11f, 22f);
    }

    public void testPathAddRectDirectionDoesNotChangeBounds() {
        Path cw = new Path();
        Path ccw = new Path();
        cw.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        ccw.addRect(0f, 0f, 10f, 10f, Path.Direction.CCW);
        assertBounds("CW bounds", boundsOf(cw), 0f, 0f, 10f, 10f);
        assertBounds("CCW bounds", boundsOf(ccw), 0f, 0f, 10f, 10f);
    }

    public void testPathAddRectNullThrows() {
        assertThrows("addRect(null, dir) throws NPE", NullPointerException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable {
                        new Path().addRect((RectF) null, Path.Direction.CW);
                    }
                });
    }

    public void testPathIsRectTrueForRect() {
        Path p = new Path();
        p.addRect(2f, 3f, 12f, 13f, Path.Direction.CW);
        RectF r = new RectF();
        assertTrue("isRect after addRect", p.isRect(r));
        assertBounds("isRect fills rect", r, 2f, 3f, 12f, 13f);
    }

    public void testPathIsRectFalseForCircle() {
        Path p = new Path();
        p.addCircle(5f, 5f, 3f, Path.Direction.CW);
        assertFalse("isRect after addCircle", p.isRect(new RectF()));
    }

    public void testPathIsRectFalseForEmpty() {
        assertFalse("isRect on empty", new Path().isRect(new RectF()));
    }

    public void testPathIsRectNullRect() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        assertTrue("isRect(null) returns true for rect", p.isRect(null));
    }

    // ---------------------------------------------------------------- ovals / circles / round rects

    public void testPathAddOvalBounds() {
        Path p = new Path();
        p.addOval(new RectF(0f, 0f, 10f, 20f), Path.Direction.CW);
        assertBounds("addOval bounds", boundsOf(p), 0f, 0f, 10f, 20f);
    }

    public void testPathAddOvalNullThrows() {
        assertThrows("addOval(null, dir) throws NPE", NullPointerException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable {
                        new Path().addOval((RectF) null, Path.Direction.CW);
                    }
                });
    }

    public void testPathAddCircleBounds() {
        Path p = new Path();
        p.addCircle(5f, 7f, 3f, Path.Direction.CW);
        assertBounds("addCircle bounds", boundsOf(p), 2f, 4f, 8f, 10f);
    }

    public void testPathAddCircleZeroRadius() {
        Path p = new Path();
        p.addCircle(5f, 5f, 0f, Path.Direction.CW);
        assertTrue("addCircle with radius 0 adds nothing (SkPath::addCircle ignores r <= 0)", p.isEmpty());
    }

    public void testPathAddRoundRectBounds() {
        Path p = new Path();
        p.addRoundRect(new RectF(0f, 0f, 20f, 10f), 3f, 2f, Path.Direction.CW);
        assertBounds("addRoundRect(rx,ry) bounds", boundsOf(p), 0f, 0f, 20f, 10f);
    }

    public void testPathAddRoundRectRadiiBounds() {
        Path p = new Path();
        float[] radii = {1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f};
        p.addRoundRect(new RectF(0f, 0f, 20f, 10f), radii, Path.Direction.CW);
        assertBounds("addRoundRect(radii) bounds", boundsOf(p), 0f, 0f, 20f, 10f);
    }

    public void testPathAddRoundRectNullThrows() {
        assertThrows("addRoundRect(null, rx, ry, dir) throws NPE", NullPointerException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable {
                        new Path().addRoundRect(null, 1f, 1f, Path.Direction.CW);
                    }
                });
    }

    public void testPathAddRoundRectShortRadiiThrows() {
        assertThrows("addRoundRect radii < 8 throws", ArrayIndexOutOfBoundsException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable {
                        new Path().addRoundRect(new RectF(0f, 0f, 10f, 10f), new float[] {1f, 1f},
                                Path.Direction.CW);
                    }
                });
    }

    // ---------------------------------------------------------------- arcs

    public void testPathAddArcBoundsWithinOval() {
        Path p = new Path();
        p.addArc(new RectF(0f, 0f, 10f, 10f), 0f, 90f);
        RectF b = boundsOf(p);
        assertFalse("addArc produces points", p.isEmpty());
        assertTrue("addArc bounds inside oval left=" + b.left, b.left >= -0.5f);
        assertTrue("addArc bounds inside oval right=" + b.right, b.right <= 10.5f);
        assertTrue("addArc bounds inside oval top=" + b.top, b.top >= -0.5f);
        assertTrue("addArc bounds inside oval bottom=" + b.bottom, b.bottom <= 10.5f);
    }

    public void testPathAddArcNullThrows() {
        assertThrows("addArc(null, ...) throws NPE", NullPointerException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable {
                        new Path().addArc(null, 0f, 90f);
                    }
                });
    }

    public void testPathArcToNotEmpty() {
        Path p = new Path();
        p.arcTo(new RectF(0f, 0f, 10f, 10f), 0f, 90f);
        assertFalse("arcTo produces a path", p.isEmpty());
    }

    public void testPathArcToForceMoveTo() {
        Path p = new Path();
        p.moveTo(100f, 100f);
        p.arcTo(new RectF(0f, 0f, 10f, 10f), 0f, 90f, true);
        RectF b = boundsOf(p);
        assertTrue("arcTo(forceMoveTo) starts a new contour, left=" + b.left, b.left < 100f);
    }

    // ---------------------------------------------------------------- lines / curves

    public void testPathLineToBounds() {
        Path p = new Path();
        p.moveTo(2f, 3f);
        p.lineTo(10f, 20f);
        assertBounds("lineTo bounds", boundsOf(p), 2f, 3f, 10f, 20f);
    }

    public void testPathRLineToIsRelative() {
        Path p = new Path();
        p.moveTo(5f, 5f);
        p.rLineTo(5f, 5f);
        assertBounds("rLineTo bounds", boundsOf(p), 5f, 5f, 10f, 10f);
    }

    public void testPathRMoveToIsRelative() {
        Path p = new Path();
        p.moveTo(10f, 10f);
        p.rMoveTo(5f, 5f);
        p.lineTo(20f, 20f);
        // Skia keeps every moveTo point in the bounds: (10,10) stays, rMoveTo(5,5) lands on (15,15)
        assertBounds("rMoveTo bounds", boundsOf(p), 10f, 10f, 20f, 20f);
        android.graphics.PathMeasure pm = new android.graphics.PathMeasure(p, false);
        assertTrue("rMoveTo is relative: the line starts at (15,15), length ~7.07, got " + pm.getLength(), Math.abs(pm.getLength() - 7.07f) < 0.1f);
    }

    public void testPathLineToWithoutMoveStartsAtOrigin() {
        Path p = new Path();
        p.lineTo(10f, 10f);
        assertBounds("lineTo without moveTo bounds", boundsOf(p), 0f, 0f, 10f, 10f);
    }

    public void testPathQuadToBounds() {
        Path p = new Path();
        p.moveTo(0f, 0f);
        p.quadTo(5f, 10f, 10f, 0f);
        RectF b = boundsOf(p);
        assertTrue("quadTo left=" + b.left, Math.abs(b.left) <= 0.5f);
        assertTrue("quadTo right=" + b.right, Math.abs(b.right - 10f) <= 0.5f);
        assertTrue("quadTo bottom=" + b.bottom, b.bottom <= 10.5f);
    }

    public void testPathRQuadToBounds() {
        Path p = new Path();
        p.moveTo(10f, 10f);
        p.rQuadTo(5f, 5f, 10f, 0f);
        RectF b = boundsOf(p);
        assertTrue("rQuadTo left=" + b.left, Math.abs(b.left - 10f) <= 0.5f);
        assertTrue("rQuadTo right=" + b.right, Math.abs(b.right - 20f) <= 0.5f);
    }

    public void testPathCubicToBounds() {
        Path p = new Path();
        p.moveTo(0f, 0f);
        p.cubicTo(3f, 10f, 7f, 10f, 10f, 0f);
        RectF b = boundsOf(p);
        assertTrue("cubicTo left=" + b.left, Math.abs(b.left) <= 0.5f);
        assertTrue("cubicTo right=" + b.right, Math.abs(b.right - 10f) <= 0.5f);
    }

    public void testPathRCubicToBounds() {
        Path p = new Path();
        p.moveTo(10f, 10f);
        p.rCubicTo(3f, 3f, 7f, 3f, 10f, 0f);
        RectF b = boundsOf(p);
        assertTrue("rCubicTo left=" + b.left, Math.abs(b.left - 10f) <= 0.5f);
        assertTrue("rCubicTo right=" + b.right, Math.abs(b.right - 20f) <= 0.5f);
    }

    public void testPathCloseKeepsBounds() {
        Path p = new Path();
        p.moveTo(0f, 0f);
        p.lineTo(10f, 0f);
        p.lineTo(10f, 10f);
        p.close();
        assertBounds("close keeps bounds", boundsOf(p), 0f, 0f, 10f, 10f);
    }

    public void testPathSetLastPoint() {
        Path p = new Path();
        p.moveTo(0f, 0f);
        p.lineTo(10f, 10f);
        p.setLastPoint(20f, 20f);
        assertBounds("setLastPoint bounds", boundsOf(p), 0f, 0f, 20f, 20f);
    }

    // ---------------------------------------------------------------- computeBounds

    public void testPathComputeBoundsExactFlagIgnored() {
        Path p = new Path();
        p.addRect(1f, 2f, 11f, 22f, Path.Direction.CW);
        RectF b1 = new RectF();
        RectF b2 = new RectF();
        p.computeBounds(b1, true);
        p.computeBounds(b2, false);
        assertBounds("computeBounds(exact=true)", b1, 1f, 2f, 11f, 22f);
        assertBounds("computeBounds(exact=false)", b2, 1f, 2f, 11f, 22f);
    }

    public void testPathComputeBoundsAccumulates() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.addRect(20f, 20f, 30f, 30f, Path.Direction.CW);
        assertBounds("union of contours bounds", boundsOf(p), 0f, 0f, 30f, 30f);
    }

    // ---------------------------------------------------------------- offset / transform

    public void testPathOffsetInPlace() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.offset(5f, 7f);
        assertBounds("offset in place", boundsOf(p), 5f, 7f, 15f, 17f);
    }

    public void testPathOffsetToDst() {
        Path src = new Path();
        src.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Path dst = new Path();
        src.offset(5f, 5f, dst);
        assertBounds("offset keeps src", boundsOf(src), 0f, 0f, 10f, 10f);
        assertBounds("offset writes dst", boundsOf(dst), 5f, 5f, 15f, 15f);
    }

    public void testPathTransformTranslate() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Matrix m = new Matrix();
        m.setTranslate(3f, 4f);
        p.transform(m);
        assertBounds("transform translate", boundsOf(p), 3f, 4f, 13f, 14f);
    }

    public void testPathTransformScale() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Matrix m = new Matrix();
        m.setScale(2f, 3f);
        p.transform(m);
        assertBounds("transform scale", boundsOf(p), 0f, 0f, 20f, 30f);
    }

    public void testPathTransformToDst() {
        Path src = new Path();
        src.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Path dst = new Path();
        Matrix m = new Matrix();
        m.setTranslate(1f, 2f);
        src.transform(m, dst);
        assertBounds("transform keeps src", boundsOf(src), 0f, 0f, 10f, 10f);
        assertBounds("transform writes dst", boundsOf(dst), 1f, 2f, 11f, 12f);
    }

    // ---------------------------------------------------------------- addPath

    public void testPathAddPath() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Path other = new Path();
        other.addRect(20f, 20f, 30f, 30f, Path.Direction.CW);
        p.addPath(other);
        assertBounds("addPath bounds", boundsOf(p), 0f, 0f, 30f, 30f);
    }

    public void testPathAddPathWithOffset() {
        Path p = new Path();
        Path other = new Path();
        other.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p.addPath(other, 5f, 5f);
        assertBounds("addPath(src, dx, dy) bounds", boundsOf(p), 5f, 5f, 15f, 15f);
    }

    public void testPathAddPathWithMatrix() {
        Path p = new Path();
        Path other = new Path();
        other.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        Matrix m = new Matrix();
        m.setTranslate(2f, 3f);
        p.addPath(other, m);
        assertBounds("addPath(src, matrix) bounds", boundsOf(p), 2f, 3f, 12f, 13f);
    }

    // ---------------------------------------------------------------- op

    public void testPathOpUnionBounds() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(5f, 5f, 15f, 15f, Path.Direction.CW);
        assertTrue("op(UNION) returns true", p1.op(p2, Path.Op.UNION));
        assertBounds("op union bounds", boundsOf(p1), 0f, 0f, 15f, 15f, 1.5f);
    }

    public void testPathOpIntersectBounds() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(5f, 5f, 15f, 15f, Path.Direction.CW);
        assertTrue("op(INTERSECT) returns true", p1.op(p2, Path.Op.INTERSECT));
        assertBounds("op intersect bounds", boundsOf(p1), 5f, 5f, 10f, 10f, 1.5f);
    }

    public void testPathOpDifferenceBounds() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(5f, 5f, 15f, 15f, Path.Direction.CW);
        assertTrue("op(DIFFERENCE) returns true", p1.op(p2, Path.Op.DIFFERENCE));
        assertBounds("op difference bounds", boundsOf(p1), 0f, 0f, 10f, 10f, 1.5f);
    }

    public void testPathOpReverseDifferenceBounds() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(5f, 5f, 15f, 15f, Path.Direction.CW);
        assertTrue("op(REVERSE_DIFFERENCE) returns true", p1.op(p2, Path.Op.REVERSE_DIFFERENCE));
        assertBounds("op reverse difference bounds", boundsOf(p1), 5f, 5f, 15f, 15f, 1.5f);
    }

    public void testPathOpXorBounds() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(5f, 5f, 15f, 15f, Path.Direction.CW);
        assertTrue("op(XOR) returns true", p1.op(p2, Path.Op.XOR));
        assertBounds("op xor bounds", boundsOf(p1), 0f, 0f, 15f, 15f, 1.5f);
    }

    public void testPathOpIntersectDisjointIsEmpty() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(20f, 20f, 30f, 30f, Path.Direction.CW);
        assertTrue("op(INTERSECT) disjoint returns true", p1.op(p2, Path.Op.INTERSECT));
        assertTrue("op intersect disjoint -> empty", p1.isEmpty());
    }

    public void testPathOpIntersectWithEmptyIsEmpty() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        assertTrue("op(INTERSECT) with empty returns true", p1.op(p2, Path.Op.INTERSECT));
        assertTrue("op intersect empty -> empty", p1.isEmpty());
    }

    public void testPathOpNullReturnsFalse() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        assertFalse("op(null, op) returns false", p.op((Path) null, Path.Op.UNION));
    }

    public void testPathOpNullOpReturnsFalse() {
        Path p1 = new Path();
        Path p2 = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        assertFalse("op(path, null) returns false", p1.op(p2, null));
    }

    public void testPathOpStaticForm() {
        Path p1 = new Path();
        Path p2 = new Path();
        Path out = new Path();
        p1.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        p2.addRect(5f, 5f, 15f, 15f, Path.Direction.CW);
        assertTrue("op(path1, path2, op) returns true", out.op(p1, p2, Path.Op.UNION));
        assertBounds("static op union bounds", boundsOf(out), 0f, 0f, 15f, 15f, 1.5f);
    }

    public void testPathOpSelfUnion() {
        Path p = new Path();
        p.addRect(0f, 0f, 10f, 10f, Path.Direction.CW);
        assertTrue("op(self, UNION) returns true", p.op(p, Path.Op.UNION));
        assertBounds("op self union bounds", boundsOf(p), 0f, 0f, 10f, 10f, 1.5f);
    }

    public void testPathOpEnumValues() {
        Path.Op[] values = Path.Op.values();
        assertEquals("Path.Op has 5 values", 5, values.length);
        assertNotNull("Path.Op.UNION", Path.Op.valueOf("UNION"));
        assertEquals("Path.Op.INTERSECT ordinal", 1, Path.Op.INTERSECT.ordinal());
    }
}
