package com.jbr.selftest.tests;

import com.android.internal.view.JbrGestureNav;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC212]: gesture decision and the exclusion limit, at hdpi (density 1.5). */
public class GestureNavTests {

    public GestureNavTests() {
    }

    private static int up(float dx, float up, long ms, boolean inBar) {
        return JbrGestureNav.bottomRelease(dx, up, ms, inBar, 1.5f);
    }

    public void testBottomSwipes() {
        assertEquals("swipe up", JbrGestureNav.HOME, up(0, 200, 200, true));
        assertEquals("short swipe up", JbrGestureNav.NONE, up(0, 40, 200, true));
        assertEquals("along the bar", JbrGestureNav.PREVIOUS, up(200, 5, 200, true));
        assertEquals("along, other way", JbrGestureNav.PREVIOUS, up(-200, 5, 200, true));
        assertEquals("slow drag along", JbrGestureNav.NONE, up(200, 5, 900, true));
        assertEquals("along above the bar", JbrGestureNav.NONE, up(200, 5, 200, false));
    }

    public void testExclusionLimit() {
        // limit 300: the lower rect uses 200 of it, the upper one keeps its lowest 100
        int[] r = { 0, 0, 40, 200, 0, 400, 40, 600 };
        assertTrue("lower rect", JbrGestureNav.excluded(r, 10, 500, 0, 36, 300));
        assertTrue("upper rect, counted part", JbrGestureNav.excluded(r, 10, 150, 0, 36, 300));
        assertFalse("upper rect, over the limit", JbrGestureNav.excluded(r, 10, 50, 0, 36, 300));
        assertFalse("between the rects", JbrGestureNav.excluded(r, 10, 300, 0, 36, 300));
        assertFalse("away from the edge",
                JbrGestureNav.excluded(new int[] { 100, 0, 200, 800 }, 10, 500, 0, 36, 300));
    }
}
