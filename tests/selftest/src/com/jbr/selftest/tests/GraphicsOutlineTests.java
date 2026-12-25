package com.jbr.selftest.tests;

import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Rect;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class GraphicsOutlineTests {

    private static Path nonEmptyPath() {
        Path path = new Path();
        path.moveTo(0, 0);
        path.lineTo(10, 10);
        return path;
    }

    // --- construction and defaults ---

    public void testNewOutlineIsEmpty() {
        Outline outline = new Outline();
        assertTrue("new Outline is empty", outline.isEmpty());
    }

    public void testNewOutlineHasZeroAlpha() {
        Outline outline = new Outline();
        assertEquals("new Outline alpha", 0.0f, outline.getAlpha(), 0.0f);
    }

    public void testNewOutlineHasZeroRadius() {
        Outline outline = new Outline();
        assertEquals("new Outline radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // Android 10 RADIUS_UNDEFINED
    }

    public void testNewOutlineCannotClip() {
        Outline outline = new Outline();
        assertTrue("new Outline canClip", outline.canClip());   // Android 10: only a convex path cannot clip
    }

    public void testNewOutlineGetRectReturnsFalse() {
        Outline outline = new Outline();
        assertFalse("new Outline getRect", outline.getRect(new Rect()));
    }

    // --- copy constructor ---

    public void testCopyConstructorCopiesBounds() {
        Outline source = new Outline();
        source.setRect(1, 2, 30, 40);
        Outline copy = new Outline(source);
        Rect rect = new Rect();
        assertTrue("copy has rect", copy.getRect(rect));
        assertEquals("copy left", 1, rect.left);
        assertEquals("copy top", 2, rect.top);
        assertEquals("copy right", 30, rect.right);
        assertEquals("copy bottom", 40, rect.bottom);
    }

    public void testCopyConstructorCopiesRadius() {
        Outline source = new Outline();
        source.setRoundRect(0, 0, 20, 20, 7.5f);
        Outline copy = new Outline(source);
        assertEquals("copy radius", 7.5f, copy.getRadius(), 0.0f);
    }

    public void testCopyConstructorCopiesAlpha() {
        Outline source = new Outline();
        source.setAlpha(0.25f);
        Outline copy = new Outline(source);
        assertEquals("copy alpha", 0.25f, copy.getAlpha(), 0.0f);
    }

    public void testCopyConstructorCopiesEmptyState() {
        Outline source = new Outline();
        source.setEmpty();
        Outline copy = new Outline(source);
        assertTrue("copy of empty is empty", copy.isEmpty());
        assertTrue("copy of empty cannot clip", copy.canClip());   // Android 10: only a convex path cannot clip
    }

    public void testCopyConstructorDeepCopiesRect() {
        Outline source = new Outline();
        source.setRect(1, 2, 3, 4);
        Outline copy = new Outline(source);
        source.offset(10, 10);
        Rect rect = new Rect();
        assertTrue("copy still has rect", copy.getRect(rect));
        assertEquals("copy left unchanged", 1, rect.left);
        assertEquals("copy top unchanged", 2, rect.top);
    }

    // --- set(Outline) ---

    public void testSetCopiesBounds() {
        Outline source = new Outline();
        source.setRect(5, 6, 70, 80);
        Outline target = new Outline();
        target.set(source);
        Rect rect = new Rect();
        assertTrue("target has rect", target.getRect(rect));
        assertEquals("target left", 5, rect.left);
        assertEquals("target top", 6, rect.top);
        assertEquals("target right", 70, rect.right);
        assertEquals("target bottom", 80, rect.bottom);
    }

    public void testSetCopiesRadius() {
        Outline source = new Outline();
        source.setRoundRect(0, 0, 10, 10, 3.5f);
        Outline target = new Outline();
        target.set(source);
        assertEquals("target radius", 3.5f, target.getRadius(), 0.0f);
    }

    public void testSetCopiesAlpha() {
        Outline source = new Outline();
        source.setAlpha(0.75f);
        Outline target = new Outline();
        target.set(source);
        assertEquals("target alpha", 0.75f, target.getAlpha(), 0.0f);
    }

    public void testSetCopiesEmptyState() {
        Outline target = new Outline();
        target.setRect(0, 0, 10, 10);
        target.set(new Outline());
        assertTrue("target becomes empty", target.isEmpty());
        assertTrue("target cannot clip", target.canClip());   // Android 10: only a convex path cannot clip
        assertFalse("target getRect", target.getRect(new Rect()));
    }

    public void testSetDeepCopiesRect() {
        Outline source = new Outline();
        source.setRect(1, 2, 3, 4);
        Outline target = new Outline();
        target.set(source);
        source.offset(20, 20);
        Rect rect = new Rect();
        assertTrue("target has rect", target.getRect(rect));
        assertEquals("target left unchanged", 1, rect.left);
        assertEquals("target top unchanged", 2, rect.top);
    }

    // --- alpha ---

    public void testSetAlphaAndGetAlpha() {
        Outline outline = new Outline();
        outline.setAlpha(0.5f);
        assertEquals("alpha round trip", 0.5f, outline.getAlpha(), 0.0f);
    }

    public void testSetAlphaZero() {
        Outline outline = new Outline();
        outline.setAlpha(1.0f);
        outline.setAlpha(0.0f);
        assertEquals("alpha zero", 0.0f, outline.getAlpha(), 0.0f);
    }

    public void testSetAlphaOne() {
        Outline outline = new Outline();
        outline.setAlpha(1.0f);
        assertEquals("alpha one", 1.0f, outline.getAlpha(), 0.0f);
    }

    public void testSetAlphaDoesNotAffectEmptiness() {
        Outline outline = new Outline();
        outline.setAlpha(1.0f);
        assertTrue("alpha does not make outline non-empty", outline.isEmpty());
    }

    // --- setRect ---

    public void testSetRectMakesOutlineNonEmpty() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        assertFalse("rect outline is not empty", outline.isEmpty());
    }

    public void testSetRectStoresBounds() {
        Outline outline = new Outline();
        outline.setRect(2, 3, 12, 13);
        Rect rect = new Rect();
        assertTrue("rect outline has rect", outline.getRect(rect));
        assertEquals("rect left", 2, rect.left);
        assertEquals("rect top", 3, rect.top);
        assertEquals("rect right", 12, rect.right);
        assertEquals("rect bottom", 13, rect.bottom);
    }

    public void testSetRectSetsRadiusToZero() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 4.0f);
        outline.setRect(0, 0, 10, 10);
       assertEquals("rect radius", 0.0f, outline.getRadius(), 0.0f);
    }

    public void testSetRectRectOverload() {
        Outline outline = new Outline();
        outline.setRect(new Rect(1, 2, 11, 12));
        Rect rect = new Rect();
        assertTrue("rect overload has rect", outline.getRect(rect));
        assertEquals("rect overload left", 1, rect.left);
        assertEquals("rect overload bottom", 12, rect.bottom);
    }

    public void testSetRectCanClip() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        assertTrue("rect outline can clip", outline.canClip());
    }

    public void testSetRectZeroWidthSetsEmpty() {
        Outline outline = new Outline();
        outline.setRect(5, 0, 5, 10);
        assertTrue("zero width rect is empty", outline.isEmpty());
    }

    public void testSetRectZeroHeightSetsEmpty() {
        Outline outline = new Outline();
        outline.setRect(0, 5, 10, 5);
        assertTrue("zero height rect is empty", outline.isEmpty());
    }

    public void testSetRectNegativeWidthSetsEmpty() {
        Outline outline = new Outline();
        outline.setRect(10, 0, 5, 10);
        assertTrue("negative width rect is empty", outline.isEmpty());
    }

    public void testSetRectNegativeHeightSetsEmpty() {
        Outline outline = new Outline();
        outline.setRect(0, 10, 10, 5);
        assertTrue("negative height rect is empty", outline.isEmpty());
    }

    public void testSetRectInvalidClearsRadius() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 4.0f);
        outline.setRect(0, 0, 0, 10);
        assertTrue("invalid rect is empty", outline.isEmpty());
        assertEquals("invalid rect clears radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // Android 10 RADIUS_UNDEFINED
    }

    // --- getRect ---

    public void testGetRectCopiesBounds() {
        Outline outline = new Outline();
        outline.setRect(7, 8, 17, 18);
        Rect rect = new Rect();
        assertTrue("getRect succeeds", outline.getRect(rect));
        assertEquals("getRect left", 7, rect.left);
        assertEquals("getRect top", 8, rect.top);
        assertEquals("getRect right", 17, rect.right);
        assertEquals("getRect bottom", 18, rect.bottom);
    }

    public void testGetRectReturnsFalseWhenEmpty() {
        Outline outline = new Outline();
        outline.setEmpty();
        assertFalse("empty outline getRect", outline.getRect(new Rect()));
    }

    public void testGetRectOutRectDoesNotAlias() {
        Outline outline = new Outline();
        outline.setRect(1, 2, 3, 4);
        Rect first = new Rect();
        outline.getRect(first);
        first.left = 99;
        Rect second = new Rect();
        outline.getRect(second);
        assertEquals("outRect is a copy", 1, second.left);
    }

    public void testGetRectAfterSetOval() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 20, 10);
        assertFalse("jbr [AC207] a non-circle oval is a path", outline.getRect(new Rect()));
    }

    // --- offset ---

    public void testOffsetMovesRect() {
        Outline outline = new Outline();
        outline.setRect(1, 2, 3, 4);
        outline.offset(10, 20);
        Rect rect = new Rect();
        outline.getRect(rect);
        assertEquals("offset left", 11, rect.left);
        assertEquals("offset top", 22, rect.top);
        assertEquals("offset right", 13, rect.right);
        assertEquals("offset bottom", 24, rect.bottom);
    }

    public void testOffsetKeepsSize() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 20);
        outline.offset(5, 5);
        Rect rect = new Rect();
        outline.getRect(rect);
        assertEquals("offset width", 10, rect.width());
        assertEquals("offset height", 20, rect.height());
    }

    public void testOffsetNegative() {
        Outline outline = new Outline();
        outline.setRect(10, 10, 20, 20);
        outline.offset(-5, -7);
        Rect rect = new Rect();
        outline.getRect(rect);
        assertEquals("negative offset left", 5, rect.left);
        assertEquals("negative offset top", 3, rect.top);
    }

    public void testOffsetOnEmptyIsNoOp() {
        Outline outline = new Outline();
        outline.offset(10, 10);
        assertTrue("offset on empty keeps empty", outline.isEmpty());
        assertFalse("offset on empty getRect", outline.getRect(new Rect()));
    }

    // --- setRoundRect ---

    public void testSetRoundRectMakesNonEmpty() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 2.0f);
        assertFalse("round rect is not empty", outline.isEmpty());
    }

    public void testSetRoundRectStoresBounds() {
        Outline outline = new Outline();
        outline.setRoundRect(1, 2, 11, 12, 3.0f);
        Rect rect = new Rect();
        assertTrue("round rect has rect", outline.getRect(rect));
        assertEquals("round rect left", 1, rect.left);
        assertEquals("round rect top", 2, rect.top);
        assertEquals("round rect right", 11, rect.right);
        assertEquals("round rect bottom", 12, rect.bottom);
    }

    public void testSetRoundRectStoresRadius() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 4.5f);
        assertEquals("round rect radius", 4.5f, outline.getRadius(), 0.0f);
    }

    public void testSetRoundRectRectOverload() {
        Outline outline = new Outline();
        outline.setRoundRect(new Rect(3, 4, 13, 14), 6.0f);
        Rect rect = new Rect();
        assertTrue("round rect overload has rect", outline.getRect(rect));
        assertEquals("round rect overload left", 3, rect.left);
        assertEquals("round rect overload radius", 6.0f, outline.getRadius(), 0.0f);
    }

    public void testSetRoundRectZeroRadius() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 0.0f);
        assertEquals("zero radius", 0.0f, outline.getRadius(), 0.0f);
        assertTrue("zero radius can clip", outline.canClip());
    }

    public void testSetRoundRectInvalidSetsEmpty() {
        Outline outline = new Outline();
        outline.setRoundRect(10, 0, 0, 10, 2.0f);
        assertTrue("invalid round rect is empty", outline.isEmpty());
    }

    public void testSetRoundRectInvalidClearsRadius() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 2.0f);
        outline.setRoundRect(0, 0, 0, 10, 2.0f);
        assertEquals("invalid round rect radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // Android 10 RADIUS_UNDEFINED
    }

    public void testSetRoundRectCanClip() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 2.0f);
        assertTrue("round rect can clip", outline.canClip());
    }

    // --- setOval ---

    public void testSetOvalMakesNonEmpty() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 10, 10);
        assertFalse("oval is not empty", outline.isEmpty());
    }

    public void testSetOvalStoresBounds() {
        Outline outline = new Outline();
        outline.setOval(2, 3, 12, 13);   // jbr [AC207]: only a circle is a round rect
        Rect rect = new Rect();
        assertTrue("oval has rect", outline.getRect(rect));
        assertEquals("oval left", 2, rect.left);
        assertEquals("oval top", 3, rect.top);
        assertEquals("oval right", 12, rect.right);
        assertEquals("oval bottom", 13, rect.bottom);
    }

    public void testSetOvalRadiusIsHalfHeight() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 10, 10);
        assertEquals("circle radius", 5.0f, outline.getRadius(), 0.0f);
        outline.setOval(0, 0, 20, 10);
        assertEquals("oval radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // jbr [AC207]
    }

    public void testSetOvalRadiusOddHeight() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 5, 5);
        assertEquals("odd circle radius", 2.5f, outline.getRadius(), 0.0f);
    }

    public void testSetOvalRectOverload() {
        Outline outline = new Outline();
        outline.setOval(new Rect(0, 2, 4, 6));
        Rect rect = new Rect();
        assertTrue("oval overload has rect", outline.getRect(rect));
        assertEquals("oval overload top", 2, rect.top);
        assertEquals("oval overload bottom", 6, rect.bottom);
        assertEquals("oval overload radius", 2.0f, outline.getRadius(), 0.0f);
    }

    public void testSetOvalZeroWidthSetsEmpty() {
        Outline outline = new Outline();
        outline.setOval(5, 0, 5, 10);
        assertTrue("zero width oval is empty", outline.isEmpty());
    }

    public void testSetOvalZeroHeightSetsEmpty() {
        Outline outline = new Outline();
        outline.setOval(0, 5, 10, 5);
        assertTrue("zero height oval is empty", outline.isEmpty());
    }

    public void testSetOvalInvalidClearsRadius() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 10, 10);
        outline.setOval(10, 0, 0, 10);
        assertTrue("invalid oval is empty", outline.isEmpty());
        assertEquals("invalid oval clears radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // Android 10 RADIUS_UNDEFINED
    }

    public void testSetOvalCanClip() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 10, 10);
        assertTrue("oval can clip", outline.canClip());
    }

    // --- setEmpty ---

    public void testSetEmptyAfterRect() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        outline.setEmpty();
        assertTrue("setEmpty makes empty", outline.isEmpty());
    }

    public void testSetEmptyClearsRadius() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 10, 4.0f);
        outline.setEmpty();
        assertEquals("setEmpty clears radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // Android 10 RADIUS_UNDEFINED
    }

    public void testSetEmptyMakesGetRectFalse() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        outline.setEmpty();
        assertFalse("setEmpty getRect", outline.getRect(new Rect()));
    }

    public void testSetEmptyMakesCanClipFalse() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        outline.setEmpty();
        assertTrue("setEmpty canClip", outline.canClip());   // Android 10: only a convex path cannot clip
    }

    // --- setConvexPath ---

    public void testSetConvexPathEmptyPathSetsEmpty() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        outline.setConvexPath(new Path());
        assertTrue("empty convex path is empty", outline.isEmpty());
    }

    public void testSetConvexPathNonEmptyPathIsNotEmpty() {
        Outline outline = new Outline();
        outline.setConvexPath(nonEmptyPath());
        assertFalse("non-empty convex path is not empty", outline.isEmpty());
    }

    public void testSetConvexPathNonEmptyPathHasNoRect() {
        Outline outline = new Outline();
        outline.setConvexPath(nonEmptyPath());
        assertFalse("convex path has no rect", outline.getRect(new Rect()));
    }

    // --- state transitions ---

    public void testSetRectAfterOvalResetsRadius() {
        Outline outline = new Outline();
        outline.setOval(0, 0, 10, 20);
        outline.setRect(0, 0, 10, 20);
        assertEquals("rect after oval radius", 0.0f, outline.getRadius(), 0.0f);
    }

    public void testSetOvalAfterRoundRectUpdatesRadius() {
        Outline outline = new Outline();
        outline.setRoundRect(0, 0, 10, 20, 1.0f);
        outline.setOval(0, 0, 10, 20);
        assertEquals("oval after round rect radius", Float.NEGATIVE_INFINITY, outline.getRadius(), 0.0f);   // jbr [AC207]
    }

    public void testSetRoundRectAfterRectUpdatesRadius() {
        Outline outline = new Outline();
        outline.setRect(0, 0, 10, 10);
        outline.setRoundRect(0, 0, 10, 10, 3.0f);
        assertEquals("round rect after rect radius", 3.0f, outline.getRadius(), 0.0f);
    }
}
