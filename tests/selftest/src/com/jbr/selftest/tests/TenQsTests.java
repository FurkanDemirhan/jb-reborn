package com.jbr.selftest.tests;

import android.content.Context;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.ctx;

/** jbr [AC225]: the order logic of the Ten Quick Settings (SystemUI's JbrTenTiles), loaded from SystemUI's APK. */
public class TenQsTests {
    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Class<?> c = ctx().createPackageContext("com.android.systemui",
                Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY)
                .getClassLoader().loadClass("com.android.systemui.statusbar.phone.JbrTenTiles");
        Method m = c.getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m.invoke(null, args);
    }

    private static List<String> list(String... ids) {
        return new ArrayList<String>(Arrays.asList(ids));
    }

    private static final List<String> KNOWN = list("wifi", "bluetooth", "dnd", "airplane", "location", "darktheme");

    private Object active(String stored, List<String> custom) throws Exception {
        return call("active", new Class<?>[] { String.class, List.class, List.class }, stored, custom, KNOWN);
    }

    private Object store(String stored, List<String> active) throws Exception {
        return call("store", new Class<?>[] { String.class, List.class, List.class }, stored, active, KNOWN);
    }

    private boolean place(List<String> active, String id, int index) throws Exception {
        return (Boolean) call("place", new Class<?>[] { List.class, String.class, int.class }, active, id, index);
    }

    public void testReadingTheOldStore() throws Exception {
        assertEquals("no list: defaults this phone has, then apps' tiles",
                list("wifi", "bluetooth", "dnd", "airplane", "location", "darktheme", "custom(a/b)"),
                active(null, list("custom(a/b)")));
        assertEquals("Holo list: footer tiles and unknown ids are not tiles", list("bluetooth", "wifi"),
                active("user, bluetooth,settings,nosuch,wifi,wifi", list()));
        assertEquals("an app's tile keeps its place, an unlisted one comes last, a removed one goes",
                list("wifi", "custom(a/b)", "dnd", "custom(c/d)"),
                active("wifi,custom(a/b),custom(gone/x),dnd", list("custom(a/b)", "custom(c/d)")));
    }

    public void testStoreKeepsHolosTiles() throws Exception {
        assertEquals("first save keeps Holo's footer tiles", "user,brightness,settings,dnd,wifi",
                store("", list("dnd", "wifi")));
        assertEquals("hidden ids stay in place", "user,dnd,settings,wifi,airplane",
                store("user,wifi,settings,dnd", list("dnd", "wifi", "airplane")));
        assertEquals("a removed tile leaves", "time,wifi", store("time,wifi,dnd", list("wifi")));
        assertEquals("third party components: active first, uninstalled kept", "a/b,gone/x",
                call("storeCustom", new Class<?>[] { String.class, List.class, List.class },
                        "c/d,gone/x", list("wifi", "custom(a/b)"), list("custom(a/b)", "custom(c/d)")));
    }

    public void testAddMoveRemove() throws Exception {
        List<String> a = list("wifi", "bluetooth", "dnd");
        assertTrue("move", place(a, "dnd", 0));
        assertEquals("moved", list("dnd", "wifi", "bluetooth"), a);
        assertTrue("add past the end", place(a, "airplane", 99));
        assertEquals("added", list("dnd", "wifi", "bluetooth", "airplane"), a);
        assertTrue("same place is no change", !place(a, "wifi", 1));
        assertTrue("remove", place(a, "wifi", -1));
        assertTrue("remove twice", !place(a, "wifi", -1));
        List<String> one = list("wifi");
        assertTrue("the last tile stays", !place(one, "wifi", -1));
        assertEquals("still there", list("wifi"), one);
    }

    /** Which icon pictures fill the circle: (rounded) squares yes, circles and small or oblong shapes no. */
    public void testSquareIconDetection() throws Exception {
        Method m = Class.forName("android.content.res.JbrTenStyle")
                .getMethod("opaqueSquare", int[].class, int.class, int.class);
        assertNotNull("square with margins", m.invoke(null, picture(4, 4, 44, 44, false), 48, 48));
        assertTrue("circle", m.invoke(null, picture(0, 0, 48, 48, true), 48, 48) == null);
        assertTrue("oblong", m.invoke(null, picture(0, 10, 48, 38, false), 48, 48) == null);
        assertTrue("small", m.invoke(null, picture(20, 20, 28, 28, false), 48, 48) == null);
        assertTrue("empty", m.invoke(null, new int[48 * 48], 48, 48) == null);
    }

    private static int[] picture(int left, int top, int right, int bottom, boolean round) {
        int[] p = new int[48 * 48];
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                double dx = x + 0.5 - 24, dy = y + 0.5 - 24;
                if (!round || dx * dx + dy * dy <= 24 * 24) p[y * 48 + x] = 0xff336699;
            }
        }
        return p;
    }

    public void testPageSplit() throws Exception {
        Class<?>[] two = { int.class, int.class };
        assertEquals("empty", Integer.valueOf(1), call("pages", two, 0, 9));
        assertEquals("full page", Integer.valueOf(1), call("pages", two, 9, 9));
        assertEquals("one more", Integer.valueOf(2), call("pages", two, 10, 9));
        assertEquals("no room", Integer.valueOf(1), call("pages", two, 10, 0));
    }
}
