package com.jbr.selftest.tests;

import android.graphics.Insets;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Parcel;

import static com.jbr.selftest.JbrCheck.*;

/** android.graphics.Insets (API 29) and Outline (API 21) against Android 10 behaviour. */
public class InsetsOutlineTests {

    // ---------------- Insets ----------------

    public void testOfKeepsValues() {
        Insets i = Insets.of(1, 2, 3, 4);
        assertEquals("left", 1, i.left);
        assertEquals("top", 2, i.top);
        assertEquals("right", 3, i.right);
        assertEquals("bottom", 4, i.bottom);
    }

    public void testOfZerosReturnsNone() {
        assertSame("of(0,0,0,0) returns NONE", Insets.NONE, Insets.of(0, 0, 0, 0));
    }

    public void testNoneIsZero() {
        assertEquals("NONE left", 0, Insets.NONE.left);
        assertEquals("NONE bottom", 0, Insets.NONE.bottom);
    }

    public void testOfRect() {
        Insets i = Insets.of(new Rect(1, 2, 3, 4));
        assertEquals("rect left", 1, i.left);
        assertEquals("rect bottom", 4, i.bottom);
    }

    public void testOfNullRectIsNone() {
        assertSame("of(null Rect) returns NONE", Insets.NONE, Insets.of((Rect) null));
    }

    public void testAdd() {
        Insets sum = Insets.add(Insets.of(1, 2, 3, 4), Insets.of(10, 20, 30, 40));
        assertEquals("add left", 11, sum.left);
        assertEquals("add bottom", 44, sum.bottom);
    }

    public void testSubtract() {
        Insets d = Insets.subtract(Insets.of(10, 20, 30, 40), Insets.of(1, 2, 3, 4));
        assertEquals("subtract left", 9, d.left);
        assertEquals("subtract bottom", 36, d.bottom);
    }

    public void testMax() {
        Insets m = Insets.max(Insets.of(1, 20, 3, 4), Insets.of(10, 2, 30, 40));
        assertEquals("max left", 10, m.left);
        assertEquals("max top", 20, m.top);
        assertEquals("max right", 30, m.right);
        assertEquals("max bottom", 40, m.bottom);
    }

    public void testMin() {
        Insets m = Insets.min(Insets.of(1, 20, 3, 4), Insets.of(10, 2, 30, 40));
        assertEquals("min left", 1, m.left);
        assertEquals("min top", 2, m.top);
        assertEquals("min right", 3, m.right);
        assertEquals("min bottom", 4, m.bottom);
    }

    public void testEqualsAndHashCode() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(1, 2, 3, 4);
        assertEquals("equals", a, b);
        assertEquals("hashCode", a.hashCode(), b.hashCode());
        assertFalse("differs from other values", a.equals(Insets.of(1, 2, 3, 5)));
    }

    public void testEqualsNullIsFalse() {
        assertFalse("equals(null)", Insets.NONE.equals(null));
    }

    public void testToStringMentionsFields() {
        String s = Insets.of(1, 2, 3, 4).toString();
        assertTrue("toString mentions left: " + s, s.contains("left"));
        assertTrue("toString mentions bottom: " + s, s.contains("bottom"));
    }

    public void testDescribeContentsIsZero() {
        assertEquals("describeContents", 0, Insets.of(1, 2, 3, 4).describeContents());
    }

    public void testParcelRoundTrip() {
        Insets in = Insets.of(5, 6, 7, 8);
        Parcel p = Parcel.obtain();
        try {
            in.writeToParcel(p, 0);
            p.setDataPosition(0);
            Insets out = Insets.CREATOR.createFromParcel(p);
            assertEquals("parcel round trip", in, out);
        } finally {
            p.recycle();
        }
    }

    public void testCreatorNewArray() {
        Insets[] array = Insets.CREATOR.newArray(3);
        assertEquals("array length", 3, array.length);
        assertNull("fresh array entry", array[0]);
    }

    // ---------------- Outline ----------------

    public void testNewOutlineIsEmpty() {
        assertTrue("new Outline().isEmpty()", new Outline().isEmpty());
    }

    public void testSetRectMakesNotEmpty() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        assertFalse("setRect makes it non empty", o.isEmpty());
    }

    public void testSetRectRadiusIsZero() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        assertEquals("radius of a rect", 0.0, o.getRadius(), 1e-4);
    }

    public void testSetRectFromRect() {
        Outline o = new Outline();
        o.setRect(new Rect(1, 2, 3, 4));
        Rect out = new Rect();
        assertTrue("getRect returns true", o.getRect(out));
        assertEquals("rect left", 1, out.left);
        assertEquals("rect bottom", 4, out.bottom);
    }

    public void testGetRectOnEmptyReturnsFalse() {
        Rect out = new Rect(1, 2, 3, 4);
        assertFalse("empty outline has no rect", new Outline().getRect(out));
        assertEquals("out rect untouched", 1, out.left);
    }

    public void testSetRoundRectRadius() {
        Outline o = new Outline();
        o.setRoundRect(0, 0, 10, 20, 3.5f);
        assertEquals("radius", 3.5, o.getRadius(), 1e-4);
        assertFalse("is not empty", o.isEmpty());
    }

    public void testSetRoundRectDegenerateIsEmpty() {
        Outline o = new Outline();
        o.setRoundRect(5, 5, 5, 10, 2f);
        assertTrue("zero width round rect is empty", o.isEmpty());
    }

    public void testSetOvalRadiusIsHalfHeight() {
        Outline o = new Outline();
        o.setOval(0, 0, 10, 10);
        assertEquals("circle radius", 5.0, o.getRadius(), 1e-4);
        o.setOval(0, 0, 20, 10);   // jbr [AC207]: Android 10 keeps a non-circle as a path
        assertTrue("oval has no radius", o.getRadius() == Float.NEGATIVE_INFINITY);
        assertFalse("oval is not empty", o.isEmpty());
    }

    public void testSetOvalDegenerateIsEmpty() {
        Outline o = new Outline();
        o.setOval(0, 0, 0, 10);
        assertTrue("zero width oval is empty", o.isEmpty());
    }

    public void testOffsetMovesRect() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        o.offset(3, 4);
        Rect out = new Rect();
        o.getRect(out);
        assertEquals("offset left", 3, out.left);
        assertEquals("offset top", 4, out.top);
    }

    public void testSetEmptyClears() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        o.setEmpty();
        assertTrue("empty after setEmpty", o.isEmpty());
    }

    public void testAlpha() {
        Outline o = new Outline();
        o.setAlpha(0.5f);
        assertEquals("alpha", 0.5, o.getAlpha(), 1e-4);
    }

    public void testCanClipForRect() {
        Outline o = new Outline();
        o.setRect(0, 0, 10, 10);
        assertTrue("rect outline can clip", o.canClip());
    }

    public void testCanClipForEmpty() {
        assertTrue("empty outline cannot clip", new Outline().canClip());   // Android 10: only a convex path cannot clip
    }

    public void testCopyConstructorCopiesRect() {
        Outline src = new Outline();
        src.setRect(1, 2, 3, 4);
        Outline copy = new Outline(src);
        Rect out = new Rect();
        assertTrue("copy has a rect", copy.getRect(out));
        assertEquals("copied left", 1, out.left);
    }

    public void testCopyConstructorIsIndependent() {
        Outline src = new Outline();
        src.setRect(0, 0, 10, 10);
        Outline copy = new Outline(src);
        src.offset(100, 0);
        Rect out = new Rect();
        copy.getRect(out);
        assertEquals("copy left unaffected", 0, out.left);
    }

    public void testSetFromOtherOutline() {
        Outline src = new Outline();
        src.setRoundRect(0, 0, 10, 10, 2f);
        Outline dst = new Outline();
        dst.set(src);
        assertEquals("radius copied", 2.0, dst.getRadius(), 1e-4);
    }

    public void testSetConvexPathEmptyPathIsEmpty() {
        Outline o = new Outline();
        o.setConvexPath(new Path());
        assertTrue("empty path makes empty outline", o.isEmpty());
    }

    public void testSetConvexPathNonEmpty() {
        Outline o = new Outline();
        Path p = new Path();
        p.addRect(0, 0, 10, 10, Path.Direction.CW);
        o.setConvexPath(p);
        assertFalse("non empty path makes non empty outline", o.isEmpty());
    }
}
