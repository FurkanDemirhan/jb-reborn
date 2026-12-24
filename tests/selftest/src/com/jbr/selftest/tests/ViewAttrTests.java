package com.jbr.selftest.tests;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC182]: XML attributes added after API 17 reach the view setters, from a hand-built binary XML. */
public class ViewAttrTests {
    private static final int BOOL = 0x12, INT = 0x10, COLOR = 0x1c, DIMENSION = 0x05, FLOAT = 0x04, STRING = 0x03;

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

    // ---- minimal binary XML: one element with android: attributes given as {id, type, value}, sorted by id ----------

    private static final class Out extends ByteArrayOutputStream {
        Out u16(int v) { write(v); write(v >> 8); return this; }
        Out u32(int v) { return u16(v).u16(v >> 16); }
        Out chunk(int type, int headerSize, Out body) {
            u16(type).u16(headerSize).u32(8 + body.size());
            write(body.toByteArray(), 0, body.size());
            return this;
        }
    }

    private static int dim(int px) { return px << 8; }   // TypedValue complex, unit px

    private static AttributeSet xml(Object[]... attrs) throws Exception {
        List<String> strings = new ArrayList<String>();
        for (int i = 0; i < attrs.length; i++) {
            if (i > 0) assertTrue("test attrs sorted", (Integer) attrs[i - 1][0] < (Integer) attrs[i][0]);
            strings.add("a" + i);   // the parser matches by resource id, not by name
        }
        int ns = strings.size();
        strings.add("http://schemas.android.com/apk/res/android");
        int element = strings.size();
        strings.add("View");
        Out elementBody = new Out();
        elementBody.u32(1).u32(-1).u32(-1).u32(element).u16(20).u16(20).u16(attrs.length).u16(0).u16(0).u16(0);
        for (int i = 0; i < attrs.length; i++) {
            int type = (Integer) attrs[i][1];
            int raw = -1, data;
            if (type == STRING) {
                raw = data = strings.size();
                strings.add((String) attrs[i][2]);
            } else if (type == FLOAT) {
                data = Float.floatToIntBits((Float) attrs[i][2]);
            } else {
                data = (Integer) attrs[i][2];
            }
            elementBody.u32(ns).u32(i).u32(raw).u16(8).u16(type << 8).u32(data);
        }

        Out offsets = new Out(), chars = new Out();
        for (String s : strings) {
            offsets.u32(chars.size());
            chars.u16(s.length());
            for (char c : s.toCharArray()) chars.u16(c);
            chars.u16(0);
        }
        while (chars.size() % 4 != 0) chars.write(0);
        Out pool = new Out();
        pool.u32(strings.size()).u32(0).u32(0).u32(28 + offsets.size()).u32(0);
        pool.write(offsets.toByteArray());
        pool.write(chars.toByteArray());

        Out map = new Out();
        for (Object[] a : attrs) map.u32((Integer) a[0]);
        Out end = new Out();
        end.u32(1).u32(-1).u32(-1).u32(element);

        Out body = new Out().chunk(0x0001, 28, pool).chunk(0x0180, 8, map).chunk(0x0102, 16, elementBody)
                .chunk(0x0103, 16, end);
        byte[] bytes = new Out().chunk(0x0003, 8, body).toByteArray();

        Class<?> block = Class.forName("android.content.res.XmlBlock");
        Constructor<?> c = block.getDeclaredConstructor(byte[].class);
        c.setAccessible(true);
        Method m = block.getDeclaredMethod("newParser");
        m.setAccessible(true);
        org.xmlpull.v1.XmlPullParser parser = (org.xmlpull.v1.XmlPullParser) m.invoke(c.newInstance(bytes));
        while (parser.next() != org.xmlpull.v1.XmlPullParser.START_TAG) { }
        return (AttributeSet) parser;
    }

    private static Object[] a(int id, int type, Object value) { return new Object[] { id, type, value }; }

    private static AttributeSet viewXml() throws Exception {
        return xml(a(0x01010400, STRING, "hero"), a(0x01010440, DIMENSION, dim(7)), a(0x0101046b, COLOR, 0xff112233),
                a(0x01010534, STRING, "tip"), a(0x0101053d, DIMENSION, dim(11)), a(0x0101053e, DIMENSION, dim(13)));
    }

    // ---- tests -----------------------------------------------------------------------------------------------------

    public void testAttributeIdArraysAreSorted() throws Exception {
        String[] names = { "android.view.View#JBR_VIEW_ATTRS",
                "android.widget.TextView#JBR_TEXT_ATTRS", "android.widget.ProgressBar#JBR_PROGRESS_ATTRS",
                "android.widget.AbsSeekBar#JBR_SEEK_ATTRS", "android.widget.Switch#JBR_SWITCH_ATTRS",
                "android.widget.Toolbar#JBR_TOOLBAR_ATTRS", "android.widget.CompoundButton#JBR_BUTTON_ATTRS",
                "android.widget.CheckedTextView#JBR_CHECK_ATTRS" };
        for (String name : names) {
            Field f = Class.forName(name.substring(0, name.indexOf('#'))).getDeclaredField(name.substring(name.indexOf('#') + 1));
            f.setAccessible(true);
            int[] ids = (int[]) f.get(null);
            for (int i = 1; i < ids.length; i++) assertTrue(name + " sorted at " + i, ids[i - 1] < ids[i]);
        }
    }

    public void testViewAttributesReachSetters() throws Exception {
        View v = new View(ctx(29), viewXml());
        assertEquals("transitionName", "hero", v.getTransitionName());
        assertEquals("elevation", 7f, v.getElevation(), 0);
        assertNotNull("backgroundTint", v.getBackgroundTintList());
        assertEquals("tooltip", "tip", String.valueOf(v.getTooltipText()));
        assertEquals("paddingHorizontal left", 11, v.getPaddingLeft());
        assertEquals("paddingHorizontal right", 11, v.getPaddingRight());
        assertEquals("paddingVertical", 13, v.getPaddingTop());
    }

    public void testOldTargetIgnoresThem() throws Exception {
        View v = new View(ctx(17), viewXml());
        assertNull("transitionName", v.getTransitionName());
        assertEquals("elevation", 0f, v.getElevation(), 0);
        assertNull("backgroundTint", v.getBackgroundTintList());
        assertEquals("padding", 0, v.getPaddingLeft());
    }

    public void testMargins() throws Exception {
        ViewGroup.MarginLayoutParams p = new ViewGroup.MarginLayoutParams(ctx(29),
                xml(a(0x010100f4, INT, -2), a(0x010100f5, INT, -2),
                        a(0x0101053b, DIMENSION, dim(5)), a(0x0101053c, DIMENSION, dim(9))));
        assertEquals("left", 5, p.leftMargin);
        assertEquals("right", 5, p.rightMargin);
        assertEquals("top", 9, p.topMargin);
        assertEquals("bottom", 9, p.bottomMargin);
    }

    public void testTextViewAttributes() throws Exception {
        TextView t = new TextView(ctx(29), xml(a(0x010104b6, FLOAT, 0.25f), a(0x0101057d, DIMENSION, dim(100)),
                a(0x0101057f, DIMENSION, dim(60))));
        assertEquals("letterSpacing", 0.25f, t.getLetterSpacing(), 0);
        assertEquals("lineHeight", 60, t.getLineHeight());
        assertEquals("firstBaselineToTopHeight pads the top", 100 + t.getPaint().getFontMetricsInt().top, t.getPaddingTop());
    }

    public void testImageViewTint() throws Exception {
        ImageView i = new ImageView(ctx(29), xml(a(0x01010121, COLOR, 0xff00ff00), a(0x010103fb, INT, 5)));
        ColorStateList tint = i.getImageTintList();
        assertNotNull("tint list", tint);
        assertEquals("color", 0xff00ff00, tint.getDefaultColor());
        assertEquals("mode", "SRC_IN", String.valueOf(i.getImageTintMode()));
    }

    public void testUnspecifiedSpecCarriesTheSizeForNewTargets() throws Exception {
        ctx(29);
        Field f = View.class.getDeclaredField("sUseZeroUnspecifiedMeasureSpec");
        f.setAccessible(true);
        new View(ctx(29));   // lets the process-wide flag be set before it is overridden here
        boolean old = f.getBoolean(null);
        try {
            int parent = View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.UNSPECIFIED);
            for (boolean zero : new boolean[] { false, true }) {
                f.setBoolean(null, zero);
                int child = ViewGroup.getChildMeasureSpec(parent, 20, ViewGroup.LayoutParams.WRAP_CONTENT);
                assertEquals("getChildMeasureSpec", zero ? 0 : 280, View.MeasureSpec.getSize(child));
                final int[] seen = new int[1];
                ScrollView scroll = new ScrollView(ctx(29));
                scroll.addView(new View(ctx(29)) {
                    @Override protected void onMeasure(int w, int h) {
                        seen[0] = View.MeasureSpec.getSize(h);
                        super.onMeasure(w, h);
                    }
                });
                scroll.measure(View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY));
                assertEquals("ScrollView child", zero ? 0 : 400, seen[0]);
            }
        } finally {
            f.setBoolean(null, old);
        }
    }

    public void testHardwareServicesAnswerNotAvailable() throws Exception {
        Context c = ctx(29);
        Object ir = c.getSystemService("consumer_ir");
        assertNotNull("consumer_ir", ir);
        assertEquals("hasIrEmitter", Boolean.FALSE, ir.getClass().getMethod("hasIrEmitter").invoke(ir));
        for (String name : new String[] { "ipsec", "companiondevice", "systemhealth", "hardware_properties" }) {
            assertNotNull(name, c.getSystemService(name));
        }
    }

    /** Target 17 skips the new lookup entirely, so it is the "before" of this build. */
    public void testTimingOfTextViewsWithoutNewAttributes() throws Exception {
        Context before = ctx(17), after = ctx(29);
        AttributeSet set = xml(a(0x010100f4, INT, -2), a(0x010100f5, INT, -2), a(0x0101014f, STRING, "x"));
        time(before, set);   // warm up
        time(after, set);
        long b = Long.MAX_VALUE, n = Long.MAX_VALUE;
        for (int round = 0; round < 5; round++) {
            b = Math.min(b, time(before, set));
            n = Math.min(n, time(after, set));
        }
        System.out.println("ViewAttrTests: 1000 TextViews, target 17: " + b / 1000000 + " ms, target 29: " + n / 1000000 + " ms");
        assertTrue("new lookup too slow: " + b + " -> " + n + " ns", n < b * 13 / 10 + 20000000L);
    }

    private static long time(Context c, AttributeSet set) {
        long start = System.nanoTime();
        for (int i = 0; i < 1000; i++) new TextView(c, set);
        return System.nanoTime() - start;
    }
}
