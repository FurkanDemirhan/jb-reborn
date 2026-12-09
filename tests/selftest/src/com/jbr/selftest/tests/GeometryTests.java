package com.jbr.selftest.tests;

import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;

import static com.jbr.selftest.JbrCheck.*;

/** android.graphics Rect, RectF, Region and Matrix against Android 10 behaviour. */
public class GeometryTests {

    // ---------------- Rect ----------------

    public void testRectWidthAndHeight() {
        Rect r = new Rect(1, 2, 4, 8);
        assertEquals("Rect.width", 3, r.width());
        assertEquals("Rect.height", 6, r.height());
    }

    public void testRectCenter() {
        Rect r = new Rect(0, 0, 10, 20);
        assertEquals("centerX", 5, r.centerX());
        assertEquals("centerY", 10, r.centerY());
    }

    public void testRectExactCenter() {
        Rect r = new Rect(0, 0, 11, 21);
        assertEquals("centerX rounds down", 5, r.centerX());
        assertEquals("centerY rounds down", 10, r.centerY());
    }

    public void testRectCopyConstructorIsIndependent() {
        Rect a = new Rect(1, 2, 3, 4);
        Rect b = new Rect(a);
        a.set(9, 9, 9, 9);
        assertEquals("copy keeps left", 1, b.left);
        assertEquals("copy keeps bottom", 4, b.bottom);
    }

    public void testRectOffset() {
        Rect r = new Rect(0, 0, 10, 10);
        r.offset(5, -5);
        assertEquals("left after offset", 5, r.left);
        assertEquals("top after offset", -5, r.top);
        assertEquals("right keeps width", 15, r.right);
    }

    public void testRectOffsetTo() {
        Rect src = new Rect(0, 0, 10, 10);
        Rect dst = new Rect();
        src.offsetTo(3, 4); dst.set(src);
        assertEquals("dst left", 3, dst.left);
        assertEquals("dst top", 4, dst.top);
        assertEquals("src moved", 3, src.left);
    }

    public void testRectInset() {
        Rect r = new Rect(0, 0, 10, 10);
        r.inset(2, 3);
        assertEquals("left", 2, r.left);
        assertEquals("top", 3, r.top);
        assertEquals("right", 8, r.right);
        assertEquals("bottom", 7, r.bottom);
    }

    public void testRectUnion() {
        Rect r = new Rect(0, 0, 5, 5);
        r.union(3, 3, 10, 10);
        assertEquals("union left", 0, r.left);
        assertEquals("union right", 10, r.right);
        assertEquals("union bottom", 10, r.bottom);
    }

    public void testRectUnionWithEmptyIsNoOp() {
        Rect r = new Rect(1, 2, 3, 4);
        r.union(5, 5, 5, 5);
        assertEquals("right unchanged", 3, r.right);
        assertEquals("left unchanged", 1, r.left);
    }

    public void testRectIntersect() {
        Rect r = new Rect(0, 0, 10, 10);
        assertTrue("intersect overlapping", r.intersect(5, 5, 15, 15));
        assertEquals("left", 5, r.left);
        assertEquals("right", 10, r.right);
        assertEquals("bottom", 10, r.bottom);
    }

    public void testRectIntersectDisjointKeepsRect() {
        Rect r = new Rect(0, 0, 10, 10);
        assertFalse("intersect disjoint returns false", r.intersect(20, 20, 30, 30));
        assertEquals("left unchanged", 0, r.left);
        assertEquals("right unchanged", 10, r.right);
    }

    public void testRectContainsPoint() {
        Rect r = new Rect(0, 0, 10, 10);
        assertTrue("contains(5,5)", r.contains(5, 5));
        assertFalse("contains(10,5) is outside", r.contains(10, 5));
        assertFalse("contains(-1,5) is outside", r.contains(-1, 5));
    }

    public void testRectContainsRect() {
        Rect outer = new Rect(0, 0, 10, 10);
        assertTrue("contains inner", outer.contains(new Rect(2, 2, 8, 8)));
        assertFalse("does not contain bigger", outer.contains(new Rect(2, 2, 12, 8)));
    }

    public void testRectEqualsAndHashCode() {
        Rect a = new Rect(1, 2, 3, 4);
        Rect b = new Rect(1, 2, 3, 4);
        assertEquals("equals", a, b);
        assertEquals("hashCode", a.hashCode(), b.hashCode());
        assertFalse("different rect is not equal", a.equals(new Rect(1, 2, 3, 5)));
    }

    public void testRectIsEmpty() {
        assertTrue("empty rect", new Rect(5, 5, 5, 5).isEmpty());
        assertFalse("non empty", new Rect(0, 0, 1, 1).isEmpty());
    }

    public void testRectSort() {
        Rect r = new Rect(10, 20, 0, 5);
        r.sort();
        assertEquals("sorted left", 0, r.left);
        assertEquals("sorted top", 5, r.top);
        assertEquals("sorted right", 10, r.right);
        assertEquals("sorted bottom", 20, r.bottom);
    }

    public void testRectSetIntersect() {
        Rect r = new Rect();
        assertTrue("setIntersect returns true", r.setIntersect(new Rect(0, 0, 10, 10),
                new Rect(5, 5, 15, 15)));
        assertEquals("left", 5, r.left);
        assertEquals("right", 10, r.right);
    }

    public void testRectToStringMentionsValues() {
        String s = new Rect(1, 2, 3, 4).toString();
        assertTrue("toString non empty: " + s, s.length() > 0);
        assertTrue("toString mentions 4: " + s, s.contains("4"));
    }

    // ---------------- RectF ----------------

    public void testRectFWidthHeight() {
        RectF r = new RectF(1f, 2f, 4f, 8f);
        assertEquals("RectF.width", 3.0, r.width(), 1e-4);
        assertEquals("RectF.height", 6.0, r.height(), 1e-4);
    }

    public void testRectFCenter() {
        RectF r = new RectF(0f, 0f, 10f, 20f);
        assertEquals("centerX", 5.0, r.centerX(), 1e-4);
        assertEquals("centerY", 10.0, r.centerY(), 1e-4);
    }

    public void testRectFSet() {
        RectF r = new RectF();
        r.set(1f, 2f, 3f, 4f);
        assertEquals("left", 1.0, r.left, 1e-4);
        assertEquals("bottom", 4.0, r.bottom, 1e-4);
    }

    public void testRectFSetFromRect() {
        RectF r = new RectF();
        r.set(new Rect(1, 2, 3, 4));
        assertEquals("right", 3.0, r.right, 1e-4);
    }

    public void testRectFOffset() {
        RectF r = new RectF(0f, 0f, 10f, 10f);
        r.offset(2f, 3f);
        assertEquals("left", 2.0, r.left, 1e-4);
        assertEquals("bottom", 13.0, r.bottom, 1e-4);
    }

    public void testRectFInset() {
        RectF r = new RectF(0f, 0f, 10f, 10f);
        r.inset(1f, 2f);
        assertEquals("left", 1.0, r.left, 1e-4);
        assertEquals("top", 2.0, r.top, 1e-4);
        assertEquals("right", 9.0, r.right, 1e-4);
    }

    public void testRectFIntersectsStatic() {
        assertTrue("intersects overlapping",
                RectF.intersects(new RectF(0, 0, 10, 10), new RectF(5, 5, 15, 15)));
        assertFalse("disjoint",
                RectF.intersects(new RectF(0, 0, 1, 1), new RectF(5, 5, 6, 6)));
    }

    public void testRectFIntersectMethod() {
        RectF r = new RectF(0, 0, 10, 10);
        assertTrue("intersect returns true", r.intersect(new RectF(5, 5, 15, 15)));
        assertEquals("left", 5.0, r.left, 1e-4);
        assertEquals("right", 10.0, r.right, 1e-4);
    }

    public void testRectFIntersectMethodDisjoint() {
        RectF r = new RectF(0, 0, 10, 10);
        assertFalse("intersect disjoint returns false", r.intersect(new RectF(20, 20, 30, 30)));
        assertEquals("left unchanged", 0.0, r.left, 1e-4);
    }

    public void testRectFContains() {
        RectF r = new RectF(0, 0, 10, 10);
        assertTrue("contains(5,5)", r.contains(5, 5));
        assertFalse("contains(10,5) is outside", r.contains(10, 5));
    }

    public void testRectFUnion() {
        RectF r = new RectF(0, 0, 5, 5);
        r.union(new RectF(3, 3, 10, 10));
        assertEquals("union right", 10.0, r.right, 1e-4);
        assertEquals("union bottom", 10.0, r.bottom, 1e-4);
    }

    public void testRectFRound() {
        RectF r = new RectF(0.4f, 0.6f, 2.6f, 3.4f);
        Rect out = new Rect();
        r.round(out);
        assertEquals("round left", 0, out.left);
        assertEquals("round top", 1, out.top);
        assertEquals("round right", 3, out.right);
        assertEquals("round bottom", 3, out.bottom);
    }

    public void testRectFRoundOut() {
        RectF r = new RectF(0.4f, 0.6f, 2.4f, 3.4f);
        Rect out = new Rect();
        r.roundOut(out);
        assertEquals("roundOut left", 0, out.left);
        assertEquals("roundOut top", 0, out.top);
        assertEquals("roundOut right", 3, out.right);
        assertEquals("roundOut bottom", 4, out.bottom);
    }

    public void testRectFIsEmpty() {
        assertTrue("empty RectF", new RectF(1, 1, 1, 5).isEmpty());
        assertFalse("non empty RectF", new RectF(0, 0, 1, 1).isEmpty());
    }

    public void testRectFEquals() {
        assertEquals("RectF equals", new RectF(1, 2, 3, 4), new RectF(1, 2, 3, 4));
        assertFalse("RectF not equals", new RectF(1, 2, 3, 4).equals(new RectF(1, 2, 3, 5)));
    }

    // ---------------- Region ----------------

    public void testRegionDefaultIsEmpty() {
        assertTrue("new Region().isEmpty()", new Region().isEmpty());
    }

    public void testRegionContains() {
        Region r = new Region(0, 0, 10, 10);
        assertTrue("contains(5,5)", r.contains(5, 5));
        assertFalse("contains(15,5)", r.contains(15, 5));
    }

    public void testRegionGetBounds() {
        Region r = new Region(1, 2, 11, 12);
        Rect b = new Rect();
        assertTrue("getBounds returns true", r.getBounds(b));
        assertEquals("bounds left", 1, b.left);
        assertEquals("bounds bottom", 12, b.bottom);
    }

    public void testRegionIntersectOp() {
        Region r = new Region(0, 0, 10, 10);
        r.op(new Region(5, 5, 15, 15), Region.Op.INTERSECT);
        Rect b = new Rect();
        r.getBounds(b);
        assertEquals("intersect left", 5, b.left);
        assertEquals("intersect right", 10, b.right);
    }

    public void testRegionUnionOpBounds() {
        Region r = new Region(0, 0, 10, 10);
        r.op(new Region(20, 0, 30, 10), Region.Op.UNION);
        Rect b = new Rect();
        r.getBounds(b);
        assertEquals("union left", 0, b.left);
        assertEquals("union right", 30, b.right);
    }

    public void testRegionDifferenceOp() {
        Region r = new Region(0, 0, 10, 10);
        r.op(new Region(5, 0, 15, 10), Region.Op.DIFFERENCE);
        assertTrue("keeps left part", r.contains(2, 5));
        assertFalse("drops right part", r.contains(7, 5));
    }

    public void testRegionXorOp() {
        Region r = new Region(0, 0, 10, 10);
        r.op(new Region(5, 0, 15, 10), Region.Op.XOR);
        assertTrue("left only", r.contains(2, 5));
        assertFalse("overlap removed", r.contains(7, 5));
        assertTrue("right only", r.contains(12, 5));
    }

    public void testRegionSetRect() {
        Region r = new Region();
        assertTrue("setRect returns true", r.set(3, 4, 8, 9));
        assertTrue("contains after set", r.contains(5, 5));
    }

    public void testRegionSetEmpty() {
        Region r = new Region(0, 0, 10, 10);
        r.setEmpty();
        assertTrue("empty after setEmpty", r.isEmpty());
    }

    public void testRegionEquals() {
        assertEquals("regions equal", new Region(0, 0, 5, 5), new Region(0, 0, 5, 5));
        assertFalse("regions differ", new Region(0, 0, 5, 5).equals(new Region(0, 0, 5, 6)));
    }

    public void testRegionUnionMethod() {
        Region r = new Region(0, 0, 5, 5);
        r.union(new Rect(3, 3, 9, 9));
        assertTrue("contains union point", r.contains(8, 8));
    }

    // ---------------- Matrix ----------------

    public void testIdentityMatrixMapsPoint() {
        Matrix m = new Matrix();
        float[] pt = {1, 2};
        m.mapPoints(pt);
        assertEquals("identity x", 1.0, pt[0], 1e-4);
        assertEquals("identity y", 2.0, pt[1], 1e-4);
    }

    public void testSetTranslateMapsPoint() {
        Matrix m = new Matrix();
        m.setTranslate(10, 20);
        float[] pt = {0, 0};
        m.mapPoints(pt);
        assertEquals("x after translate", 10.0, pt[0], 1e-4);
        assertEquals("y after translate", 20.0, pt[1], 1e-4);
    }

    public void testSetScaleMapsPoint() {
        Matrix m = new Matrix();
        m.setScale(2, 3);
        float[] pt = {4, 5};
        m.mapPoints(pt);
        assertEquals("scaled x", 8.0, pt[0], 1e-4);
        assertEquals("scaled y", 15.0, pt[1], 1e-4);
    }

    public void testMapPointsMultiplePairs() {
        Matrix m = new Matrix();
        m.setTranslate(1, 1);
        float[] pt = {0, 0, 10, 10};
        m.mapPoints(pt);
        assertEquals("first x", 1.0, pt[0], 1e-4);
        assertEquals("second x", 11.0, pt[2], 1e-4);
        assertEquals("second y", 11.0, pt[3], 1e-4);
    }

    public void testInvertReturnsTrueForTranslation() {
        Matrix m = new Matrix();
        m.setTranslate(5, 7);
        Matrix inv = new Matrix();
        assertTrue("translation is invertible", m.invert(inv));
    }

    public void testInvertedMatrixMapsBack() {
        Matrix m = new Matrix();
        m.setTranslate(5, 7);
        Matrix inv = new Matrix();
        m.invert(inv);
        float[] pt = {5, 7};
        inv.mapPoints(pt);
        assertEquals("inverse x", 0.0, pt[0], 1e-4);
        assertEquals("inverse y", 0.0, pt[1], 1e-4);
    }

    public void testInvertReturnsFalseForSingular() {
        Matrix m = new Matrix();
        m.setScale(0, 0);
        assertFalse("zero scale is not invertible", m.invert(new Matrix()));
    }

    public void testSetRectToRectFill() {
        Matrix m = new Matrix();
        assertTrue("setRectToRect returns true", m.setRectToRect(
                new RectF(0, 0, 10, 10), new RectF(0, 0, 20, 40),
                Matrix.ScaleToFit.FILL));
        float[] pt = {10, 10};
        m.mapPoints(pt);
        assertEquals("mapped x", 20.0, pt[0], 1e-3);
        assertEquals("mapped y", 40.0, pt[1], 1e-3);
    }

    public void testSetRectToRectCenterKeepsCenter() {
        Matrix m = new Matrix();
        m.setRectToRect(new RectF(0, 0, 10, 10), new RectF(0, 0, 20, 40),
                Matrix.ScaleToFit.CENTER);
        float[] pt = {5, 5};
        m.mapPoints(pt);
        assertEquals("center x preserved", 10.0, pt[0], 1e-3);
        assertEquals("center y preserved", 20.0, pt[1], 1e-3);
    }

    public void testPostTranslateAfterTranslate() {
        Matrix m = new Matrix();
        m.setTranslate(10, 0);
        m.postTranslate(5, 0);
        float[] pt = {0, 0};
        m.mapPoints(pt);
        assertEquals("postTranslate applies in device space", 15.0, pt[0], 1e-4);
    }

    public void testPostScaleAfterTranslate() {
        Matrix m = new Matrix();
        m.setTranslate(10, 0);
        m.postScale(2, 2);
        float[] pt = {0, 0};
        m.mapPoints(pt);
        assertEquals("postScale scales the translation", 20.0, pt[0], 1e-4);
    }

    public void testPreScaleBeforeTranslate() {
        Matrix m = new Matrix();
        m.setTranslate(10, 0);
        m.preScale(2, 2);
        float[] pt = {0, 0};
        m.mapPoints(pt);
        assertEquals("preScale happens before the translation", 10.0, pt[0], 1e-4);
    }

    public void testMapRectTranslate() {
        Matrix m = new Matrix();
        m.setTranslate(5, 5);
        RectF r = new RectF(0, 0, 10, 10);
        m.mapRect(r);
        assertEquals("mapped left", 5.0, r.left, 1e-4);
        assertEquals("mapped right", 15.0, r.right, 1e-4);
        assertEquals("mapped bottom", 15.0, r.bottom, 1e-4);
    }

    public void testMapRectIsSortedAfterNegativeScale() {
        Matrix m = new Matrix();
        m.setScale(-1, -1);
        RectF r = new RectF(0, 0, 10, 10);
        m.mapRect(r);
        assertEquals("left after mirror", -10.0, r.left, 1e-4);
        assertEquals("right after mirror", 0.0, r.right, 1e-4);
    }

    public void testPostConcatEqualsTwoTranslations() {
        Matrix first = new Matrix();
        first.setTranslate(3, 4);
        Matrix second = new Matrix();
        second.setTranslate(10, 20);
        first.postConcat(second);
        float[] pt = {0, 0};
        first.mapPoints(pt);
        assertEquals("concat x", 13.0, pt[0], 1e-4);
        assertEquals("concat y", 24.0, pt[1], 1e-4);
    }

    public void testResetRestoresIdentity() {
        Matrix m = new Matrix();
        m.setTranslate(5, 5);
        m.reset();
        float[] pt = {7, 8};
        m.mapPoints(pt);
        assertEquals("x after reset", 7.0, pt[0], 1e-4);
        assertEquals("y after reset", 8.0, pt[1], 1e-4);
    }

    public void testIsIdentityAfterReset() {
        Matrix m = new Matrix();
        m.setTranslate(5, 5);
        assertFalse("translated matrix is not identity", m.isIdentity());
        m.reset();
        assertTrue("reset matrix is identity", m.isIdentity());
    }

    public void testEqualsAfterSet() {
        Matrix a = new Matrix();
        a.setTranslate(1, 2);
        Matrix b = new Matrix();
        b.setTranslate(1, 2);
        assertEquals("equal matrices", a, b);
    }
}
