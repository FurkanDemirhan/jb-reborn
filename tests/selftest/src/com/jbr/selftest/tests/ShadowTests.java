package com.jbr.selftest.tests;

import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC185]: outlines, drawing order by Z, touch order and state list animators. Pixels are not tested. */
public class ShadowTests {
    private static Context sSystem;

    /** A context whose app targets the given API level. */
    private static Context ctx(final int target) throws Exception {
        if (sSystem == null) {
            if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sSystem = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        final ApplicationInfo info = new ApplicationInfo(sSystem.getApplicationInfo());
        info.targetSdkVersion = target;
        return new ContextWrapper(sSystem) {
            @Override public ApplicationInfo getApplicationInfo() { return info; }
        };
    }

    private static Outline outlineOf(View view) {
        Outline o = new Outline();
        o.setAlpha(1f);
        view.getOutlineProvider().getOutline(view, o);
        return o;
    }

    private static View sized(Drawable background) throws Exception {
        View v = new View(ctx(29));
        v.setBackground(background);
        v.layout(0, 0, 100, 50);
        if (background != null) background.setBounds(0, 0, 100, 50);
        return v;
    }

    private static void check(String what, Drawable d, float alpha, float radius) throws Exception {
        Outline o = outlineOf(sized(d));
        Rect r = new Rect();
        assertTrue(what + " has a rect", o.getRect(r));
        assertEquals(what + " rect", new Rect(0, 0, 100, 50), r);
        assertEquals(what + " alpha", alpha, o.getAlpha(), 0.01);
        assertEquals(what + " radius", radius, o.getRadius(), 0.01);
    }

    private static GradientDrawable shape(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    public void testBackgroundOutlines() throws Exception {
        check("color", new ColorDrawable(0xffff0000), 1f, 0);
        check("transparent color", new ColorDrawable(0), 0f, 0);
        check("no background", null, 0f, 0);
        check("rounded", shape(0xff00ff00, 8), 1f, 8);
        check("radius clamped", shape(0xff00ff00, 90), 1f, 25);
        check("half transparent", shape(0x8000ff00, 0), 0.5f, 0);
        check("layers", new LayerDrawable(new Drawable[] { shape(0xff000000, 4) }), 1f, 4);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[0], shape(0xff000000, 6));
        states.setState(new int[0]);
        check("state list", states, 1f, 6);
    }

    public void testInsetAndPathOutlines() throws Exception {
        Rect r = new Rect();
        assertTrue("inset", outlineOf(sized(new InsetDrawable(shape(0xff000000, 2), 5))).getRect(r));
        assertEquals("inset rect", new Rect(5, 5, 95, 45), r);
        Path path = new Path();
        path.addRect(1, 2, 31, 22, Path.Direction.CW);
        Outline o = new Outline();
        o.setConvexPath(path);
        assertFalse("path: no rect", o.getRect(r));
        assertFalse("path cannot clip", o.canClip());
        assertTrue("path: bounds cast the shadow", o.jbrShadowBounds(r));
        assertEquals("path bounds", new Rect(1, 2, 31, 22), r);
        o.setRect(0, 0, 4, 4);
        assertTrue("rect again", o.getRect(r) && o.canClip());
    }

    public void testPaddedBounds() throws Exception {
        View v = sized(null);
        v.setPadding(1, 2, 3, 4);
        v.setOutlineProvider(ViewOutlineProvider.PADDED_BOUNDS);
        Rect r = new Rect();
        assertTrue("padded", outlineOf(v).getRect(r));
        assertEquals("padded rect", new Rect(1, 2, 97, 46), r);
    }

    private static final class Group extends FrameLayout {
        final List<Integer> drawn = new ArrayList<Integer>();
        final List<Integer> touched = new ArrayList<Integer>();

        Group(Context c) {
            super(c);
            for (int i = 0; i < 3; i++) {
                final int id = i;
                View v = new View(c);
                v.setOnTouchListener(new OnTouchListener() {
                    @Override public boolean onTouch(View view, MotionEvent e) {
                        touched.add(id);
                        return false;   // every child under the finger gets a turn
                    }
                });
                addView(v);
            }
            measure(MeasureSpec.makeMeasureSpec(100, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(100, MeasureSpec.EXACTLY));
            layout(0, 0, 100, 100);
        }

        @Override protected boolean drawChild(Canvas canvas, View child, long time) {
            drawn.add(indexOfChild(child));
            return false;
        }

        String draw() {
            drawn.clear();
            dispatchDraw(new Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)));
            return drawn.toString();
        }

        String touch() {
            touched.clear();
            MotionEvent e = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 50, 50, 0);
            dispatchTouchEvent(e);
            e.recycle();
            return touched.toString();
        }
    }

    public void testZOrder() throws Exception {
        Group g = new Group(ctx(29));
        assertEquals("flat draw", "[0, 1, 2]", g.draw());
        assertEquals("flat touch", "[2, 1, 0]", g.touch());
        g.getChildAt(0).setElevation(4);
        assertEquals("elevated draws last", "[1, 2, 0]", g.draw());
        assertEquals("elevated is touched first", "[0, 2, 1]", g.touch());
        g.getChildAt(2).setTranslationZ(-1);
        assertEquals("negative draws first", "[2, 1, 0]", g.draw());
        g.getChildAt(1).setZ(4);
        assertEquals("equal Z keeps child order", "[2, 0, 1]", g.draw());
        assertEquals("twice", "[2, 0, 1]", g.draw());
        for (int i = 0; i < 3; i++) g.getChildAt(i).setZ(0);
        assertEquals("flat again", "[0, 1, 2]", g.draw());
    }

    public void testOldTargetKeepsOrder() throws Exception {
        Group g = new Group(ctx(20));
        g.getChildAt(0).setElevation(4);
        assertEquals("stored", 4f, g.getChildAt(0).getElevation(), 0);
        assertEquals("draw", "[0, 1, 2]", g.draw());
        assertEquals("touch", "[2, 1, 0]", g.touch());
    }

    public void testStateListAnimator() throws Exception {
        View v = new View(ctx(29));
        StateListAnimator a = new StateListAnimator();
        a.addState(new int[] { android.R.attr.state_pressed }, ObjectAnimator.ofFloat(null, "translationZ", 6f));
        a.addState(new int[0], ObjectAnimator.ofFloat(null, "translationZ", 0f));
        v.setStateListAnimator(a);
        for (int round = 0; round < 2; round++) {
            v.setPressed(true);
            v.jumpDrawablesToCurrentState();
            assertEquals("pressed " + round, 6f, v.getTranslationZ(), 0.01);
            v.setPressed(false);
            v.jumpDrawablesToCurrentState();
            assertEquals("released " + round, 0f, v.getTranslationZ(), 0.01);
        }
        assertTrue("clone is a new object", a.clone() != a);
    }
}
