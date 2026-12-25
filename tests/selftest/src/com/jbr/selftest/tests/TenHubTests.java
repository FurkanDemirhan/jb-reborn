package com.jbr.selftest.tests;

import android.content.Context;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.ctx;

/** jbr [AC227]: the pure logic of the JB-Reborn hub, the Ten status bar and the Ten slide lock. */
public class TenHubTests {
    private static Class<?> inApk(String apk, String name) throws Exception {
        return ctx().createPackageContext(apk, Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY)
                .getClassLoader().loadClass(name);
    }

    private static Object call(Class<?> c, String name, Object... args) throws Exception {
        for (Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterTypes().length != args.length) continue;
            m.setAccessible(true);
            return m.invoke(null, args);
        }
        throw new NoSuchMethodException(name);
    }

    private static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    public void testEverySettingHasOnePage() throws Exception {
        Class<?> pages = inApk("com.android.settings", "com.android.settings.JbrPages");
        List<?> all = (List<?>) call(pages, "all");
        Set<String> keys = new HashSet<String>();
        for (Object item : all) {
            String key = (String) field(item, "key");
            assertTrue("listed twice: " + key, keys.add(key));
            assertTrue("unknown page of " + key, (Integer) call(pages, "indexOf", field(item, "page")) >= 0);
        }
        for (Object item : all) {
            Object dep = field(item, "dep");
            if (dep != null) assertTrue("dependency missing: " + dep, keys.contains(dep));
        }
        for (String key : new String[] { "persist.sys.jbr_look", "jbr_qs_tiles", "jbr_lockscreen_notifications",
                "jbr_notification_ranking", "jbr_volume_keys_media", "jbr_rotate_suggest", "icon_blacklist" }) {
            assertTrue("lost: " + key, keys.contains(key));
        }
    }

    public void testStatusBarRules() throws Exception {
        Class<?> r = inApk("com.android.systemui", "com.android.systemui.statusbar.phone.JbrTenRules");
        assertEquals("unset clock is left", 0, call(r, "clock", new Object[] { null }));
        assertEquals("centre", 1, call(r, "clock", "1"));
        assertEquals("right", 2, call(r, "clock", "2"));
        assertEquals("never set, percent switch on", 1, call(r, "battery", null, true));
        assertEquals("style wins over the switch", 0, call(r, "battery", "0", true));
        assertEquals("whole names only", false, call(r, "hidden", "bluetooth,mute", "blue"));
        assertEquals("hidden", true, call(r, "hidden", "bluetooth,wifi", "wifi"));
        assertEquals("24 h", "HH:mm:ss", call(r, "withSeconds", "HH:mm"));
        assertEquals("12 h", "h:mm:ss aa", call(r, "withSeconds", "h:mm aa"));
    }

    private static int decide(float x, float y, float x2, float y2, boolean shortcuts, boolean reader)
            throws Exception {
        Class<?> r = Class.forName("com.android.internal.policy.impl.keyguard.JbrTenUnlockRules");
        return (Integer) call(r, "decide", x, y, x2, y2, 320f, 400f, shortcuts, reader);
    }

    public void testSlideLockRules() throws Exception {
        assertEquals("swipe up unlocks", 1, decide(160, 300, 165, 150, true, false));
        assertEquals("a tap only hints", 4, decide(160, 300, 162, 301, true, false));
        assertEquals("screen reader double tap unlocks", 1, decide(160, 300, 160, 300, true, true));
        assertEquals("screen reader on the camera", 3, decide(290, 330, 290, 330, true, true));
        assertEquals("from the left corner inwards: phone", 2, decide(40, 340, 140, 290, true, false));
        assertEquals("from the right corner inwards: camera", 3, decide(285, 340, 170, 330, true, false));
        assertEquals("straight up from a corner unlocks", 1, decide(40, 340, 45, 200, true, false));
        assertEquals("shortcuts off: no camera", 4, decide(285, 340, 170, 330, false, false));
        assertEquals("a short or sideways move does nothing", 4, decide(160, 300, 250, 290, true, false));
        assertEquals("downwards does nothing", 4, decide(160, 100, 160, 300, true, false));
    }
}
