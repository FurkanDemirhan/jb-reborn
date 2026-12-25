package com.jbr.selftest.tests;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.ContextThemeWrapper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.xmlpull.v1.XmlPullParser;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC217]: Theme.jbrHasAny, which lets views leave out a style resolution, against the resolution itself. */
public class SkipLookupTests {
    private static Context sContext;

    private static Context ctx() throws Exception {
        if (sContext == null) {
            if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static boolean has(Resources.Theme t, AttributeSet set, int[] attrs, int defAttr, int defRes) throws Exception {
        Method m = Resources.Theme.class.getMethod("jbrHasAny", AttributeSet.class, int[].class, int.class, int.class);
        return (Boolean) m.invoke(t, set, attrs, defAttr, defRes);
    }

    private static boolean full(Resources.Theme t, AttributeSet set, int[] attrs, int defAttr, int defRes) {
        TypedArray a = t.obtainStyledAttributes(set, attrs, defAttr, defRes);
        boolean any = a.getIndexCount() != 0;
        a.recycle();
        return any;
    }

    /** Twice, so that the cached answer is checked too. */
    private static void same(String what, Resources.Theme t, int[] attrs, int defAttr, int defRes) throws Exception {
        boolean expected = full(t, null, attrs, defAttr, defRes);
        assertTrue(what + " first", has(t, null, attrs, defAttr, defRes) == expected);
        assertTrue(what + " cached", has(t, null, attrs, defAttr, defRes) == expected);
    }

    private static int[] array(String cls, String name) throws Exception {
        Field f = Class.forName(cls).getDeclaredField(name);
        f.setAccessible(true);
        return (int[]) f.get(null);
    }

    public void testSameAnswerAsTheLookup() throws Exception {
        int[][] arrays = { array("android.view.View", "JBR_VIEW_ATTRS"), array("android.widget.TextView", "JBR_TEXT_ATTRS"),
                array("android.widget.ProgressBar", "JBR_PROGRESS_ATTRS"), array("android.widget.Switch", "JBR_SWITCH_ATTRS"),
                { android.R.attr.textColor }, { android.R.attr.background }, { android.R.attr.textSize } };
        int[] themes = { 0, android.R.style.Theme, android.R.style.Theme_Holo, android.R.style.Theme_Holo_Light_Dialog,
                android.R.style.Theme_DeviceDefault };
        int[] defAttrs = { 0, android.R.attr.textViewStyle, android.R.attr.buttonStyle, android.R.attr.progressBarStyle };
        int[] defRes = { 0, android.R.style.Widget_Holo_Button, android.R.style.TextAppearance_Large };
        for (int theme : themes) {
            Resources.Theme t = ctx().getResources().newTheme();
            if (theme != 0) t.applyStyle(theme, true);
            for (int i = 0; i < arrays.length; i++)
                for (int a : defAttrs)
                    for (int r : defRes) same("theme " + theme + " array " + i + " " + a + " " + r, t, arrays[i], a, r);
        }
    }

    private static final int[] TEXT_COLOR = { android.R.attr.textColorPrimary };

    public void testApplyStyleSetToAndRebaseDropTheAnswer() throws Exception {
        Resources.Theme t = ctx().getResources().newTheme();
        assertFalse("empty theme", has(t, null, TEXT_COLOR, 0, 0));
        t.applyStyle(android.R.style.Theme_Holo, true);
        assertTrue("after applyStyle", has(t, null, TEXT_COLOR, 0, 0));

        Resources.Theme copy = ctx().getResources().newTheme();
        assertFalse("copy before", has(copy, null, TEXT_COLOR, 0, 0));
        copy.setTo(t);
        assertTrue("after setTo", has(copy, null, TEXT_COLOR, 0, 0));

        Resources.Theme.class.getMethod("rebase").invoke(copy);
        same("after rebase", copy, TEXT_COLOR, 0, 0);
    }

    public void testConfigurationChangeDropsTheAnswer() throws Exception {
        Resources res = ctx().getResources();
        Resources.Theme t = res.newTheme();
        has(t, null, TEXT_COLOR, 0, 0);
        Field gen = Resources.Theme.class.getDeclaredField("mJbrSetsGeneration");
        gen.setAccessible(true);
        int before = gen.getInt(t);
        res.updateConfiguration(res.getConfiguration(), res.getDisplayMetrics());
        has(t, null, TEXT_COLOR, 0, 0);
        assertTrue("new generation", before != gen.getInt(t));
    }

    public void testOverlayThemeHasItsOwnAnswer() throws Exception {
        Context plain = new ContextThemeWrapper(ctx(), android.R.style.Theme);
        ContextThemeWrapper overlay = new ContextThemeWrapper(plain, android.R.style.Theme_Holo);
        for (int[] attrs : new int[][] { TEXT_COLOR, array("android.view.View", "JBR_VIEW_ATTRS") }) {
            same("base", plain.getTheme(), attrs, 0, 0);
            same("overlay", overlay.getTheme(), attrs, 0, 0);
        }
    }

    /** Attributes of the XML element itself, with a theme that sets nothing. */
    public void testXmlAttributesAreSeen() throws Exception {
        XmlPullParser p = ctx().getResources().getLayout(android.R.layout.simple_list_item_1);
        while (p.next() != XmlPullParser.START_TAG) { }
        AttributeSet set = (AttributeSet) p;
        Resources.Theme t = ctx().getResources().newTheme();
        assertTrue("fixture has attributes", set.getAttributeCount() > 0 && set.getStyleAttribute() == 0);
        for (int i = 0; i < set.getAttributeCount(); i++) {
            int[] one = { set.getAttributeNameResource(i) };
            if (one[0] != 0) assertTrue("attribute " + i, has(t, set, one, 0, 0));
        }
        assertFalse("absent attribute", has(t, set, TEXT_COLOR, 0, 0));
    }
}
