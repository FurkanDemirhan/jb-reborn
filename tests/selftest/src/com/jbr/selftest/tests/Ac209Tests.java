package com.jbr.selftest.tests;

import android.graphics.drawable.AnimatedStateListDrawable;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC209]: state transitions of AnimatedStateListDrawable. Which drawable is shown, not how it looks. */
public class Ac209Tests {
    private static final int OFF = 101;
    private static final int ON = 102;
    private static final int[] CHECKED = { android.R.attr.state_checked };

    private static AnimationDrawable frames(int a, int b) {
        AnimationDrawable d = new AnimationDrawable();
        d.addFrame(new ColorDrawable(a), 50);
        d.addFrame(new ColorDrawable(b), 50);
        d.setOneShot(true);
        return d;
    }

    private static int color(Drawable d) {
        Drawable c = d.getCurrent();
        while (c.getCurrent() != c) c = c.getCurrent();
        return ((ColorDrawable) c).getColor();
    }

    private static AnimatedStateListDrawable checkbox(boolean reversible) {
        AnimatedStateListDrawable d = new AnimatedStateListDrawable();
        d.addState(CHECKED, new ColorDrawable(0xff00ff00), ON);
        d.addState(new int[0], new ColorDrawable(0xffff0000), OFF);
        d.addTransition(OFF, ON, frames(0xff000001, 0xff000002), reversible);
        return d;
    }

    private static void prepare() {
        if (android.os.Looper.myLooper() == null) android.os.Looper.prepare();   // ValueAnimator
    }

    private static android.content.Context context() throws Exception {
        prepare();
        Class<?> at = Class.forName("android.app.ActivityThread");
        return (android.content.Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
    }

    public void testTransitionPlayedAndJump() {
        prepare();
        AnimatedStateListDrawable d = checkbox(false);
        d.setState(new int[0]);
        assertEquals("unchecked", 0xffff0000, color(d));
        assertTrue("changed", d.setState(CHECKED));
        assertTrue("shows the transition", d.getCurrent() instanceof AnimationDrawable);
        d.jumpToCurrentState();
        assertEquals("after jump", 0xff00ff00, color(d));
        d.setState(new int[0]);   // no ON -> OFF transition: immediate
        assertEquals("back", 0xffff0000, color(d));
    }

    public void testReversibleAndInterrupted() {
        prepare();
        AnimatedStateListDrawable d = checkbox(true);
        d.setState(new int[0]);
        d.setState(CHECKED);
        d.setState(new int[0]);   // toggled back before the first frame
        assertTrue("still in the transition", d.getCurrent() instanceof AnimationDrawable);
        d.jumpToCurrentState();
        assertEquals("ends unchecked", 0xffff0000, color(d));
    }

    public void testConstantStateAndMutate() {
        prepare();
        Drawable copy = checkbox(true).getConstantState().newDrawable().mutate();
        assertTrue("copy keeps the class", copy instanceof AnimatedStateListDrawable);
        copy.setState(new int[0]);
        copy.jumpToCurrentState();
        copy.setState(CHECKED);
        assertTrue("copy keeps the transitions", copy.getCurrent() instanceof AnimationDrawable);
    }

    public void testUnfinishedStartOptionsStillValid() {
        // a null activity must not throw and gives options without an animation
        assertNotNull("options", android.app.ActivityOptions.makeSceneTransitionAnimation(null, null, null).toBundle());
    }

    public void testUsageReportTravelsInTheBundle() {
        android.app.ActivityOptions options = android.app.ActivityOptions.makeBasic();
        assertFalse("none by default", options.toBundle().containsKey("android:activity.usageTimeReport"));
    }

    public void testClosedUrlClassLoaderFindsNothing() throws Exception {
        java.io.File jar = java.io.File.createTempFile("ac209", ".jar", new java.io.File("/data/local/tmp"));
        java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(jar));
        out.putNextEntry(new java.util.zip.ZipEntry("ac209.txt"));
        out.write(1);
        out.close();
        java.net.URLClassLoader loader = new java.net.URLClassLoader(new java.net.URL[] { jar.toURI().toURL() });
        assertNotNull("before close", loader.findResource("ac209.txt"));
        loader.close();
        assertNull("after close", loader.findResource("ac209.txt"));
        loader.close();   // twice is fine
        jar.delete();
    }

    public void testTouchDelegateInfo() throws Exception {
        android.graphics.Rect bounds = new android.graphics.Rect(1, 2, 30, 40);
        android.view.TouchDelegate delegate = new android.view.TouchDelegate(bounds, new android.view.View(context()));
        assertEquals("regions", 1, delegate.getTouchDelegateInfo().getRegionCount());
        assertEquals("region", bounds, delegate.getTouchDelegateInfo().getRegionAt(0).getBounds());
    }
}
