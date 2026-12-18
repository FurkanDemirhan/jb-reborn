package com.jbr.selftest.tests;

import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [C108]: the API-level spoof (Settings > JB-Reborn > Compatibility). Hidden members: reached by reflection. */
public class SdkSpoofTests {
    private static int resolve(int real, int global, int perApp, boolean sys) throws Exception {
        Class<?> v = Class.forName("android.os.Build$VERSION");
        Method m = v.getMethod("jbrResolveSdk", int.class, int.class, int.class, boolean.class);
        return ((Integer) m.invoke(null, real, global, perApp, sys)).intValue();
    }

    public void testNothingSetKeepsTheRealLevel() throws Exception {
        assertEquals("off", 17L, (long) resolve(17, 0, 0, false));
    }

    public void testSystemWideLevelAppliesToNormalAppsOnly() throws Exception {
        assertEquals("normal app", 21L, (long) resolve(17, 21, 0, false));
        assertEquals("system app", 17L, (long) resolve(17, 21, 0, true));
    }

    public void testPerAppLevelWinsOverTheSystemWideOne() throws Exception {
        assertEquals("per app higher", 29L, (long) resolve(17, 21, 29, false));
        assertEquals("per app can pin the real level", 17L, (long) resolve(17, 21, 17, false));
        assertEquals("per app also applies to a system app", 24L, (long) resolve(17, 0, 24, true));
    }

    public void testNothingAboveAndroid10IsEverShown() throws Exception {
        assertEquals("30 ignored", 17L, (long) resolve(17, 30, 0, false));
        assertEquals("per app 99 ignored", 17L, (long) resolve(17, 0, 99, false));
        assertEquals("negative ignored", 17L, (long) resolve(17, -5, -1, false));
    }

    public void testPropertyNameFitsAndIsStable() throws Exception {
        Class<?> v = Class.forName("android.os.Build$VERSION");
        Method m = v.getMethod("jbrSdkPropFor", String.class);
        String a = (String) m.invoke(null, "org.example.app");
        assertEquals("stable", a, (String) m.invoke(null, "org.example.app"));
        assertTrue("prefix", a.startsWith("persist.sys.jbrsdk."));
        assertTrue("property names are at most 31 characters: " + a, a.length() <= 31);
        assertTrue("hex tail", a.substring("persist.sys.jbrsdk.".length()).matches("[0-9a-f]{8}"));
        assertFalse("different packages, different names", a.equals(m.invoke(null, "org.example.other")));
    }

    public void testSdkIntIsReadAtRunTimeNotInlined() throws Exception {
        assertTrue("SDK_INT readable", android.os.Build.VERSION.SDK_INT >= 17);
        assertEquals("SDK_INT_FULL follows", (long) android.os.Build.VERSION.SDK_INT * 100000L, (long) android.os.Build.VERSION.SDK_INT_FULL);
    }
}
