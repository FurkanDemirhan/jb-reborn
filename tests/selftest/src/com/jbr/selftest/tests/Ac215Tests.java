package com.jbr.selftest.tests;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC215]: the minSdk level rule, the crash dialog offer and Unsafe with a value that is no address. */
public class Ac215Tests {
    private static final Class<Integer> I = Integer.TYPE;

    private static Class<?> version() throws Exception {
        return Class.forName("android.os.Build$VERSION");
    }

    private static long resolve(int global, int perApp, boolean sys, int floor) throws Exception {
        Method m = version().getMethod("jbrResolveSdk", I, I, I, Boolean.TYPE, I);
        return ((Integer) m.invoke(null, 17, global, perApp, sys, floor)).intValue();
    }

    private static long offer(int seen, int minSdk, String crash, boolean atStart) throws Exception {
        Method m = version().getMethod("jbrOfferSdk", I, I, String.class, Boolean.TYPE);
        return ((Integer) m.invoke(null, seen, minSdk, crash, atStart)).intValue();
    }

    public void testMinSdkRule() throws Exception {
        assertEquals("policy off / old app", 17L, resolve(0, 0, false, 0));
        assertEquals("minSdk below the real level", 17L, resolve(0, 0, false, 14));
        assertEquals("minSdk 26", 26L, resolve(0, 0, false, 26));
        assertEquals("limited to Android 10", 29L, resolve(0, 0, false, 33));
        assertEquals("system app", 17L, resolve(0, 0, true, 26));
        assertEquals("per-app value wins, even lower", 19L, resolve(0, 19, false, 26));
        assertEquals("system-wide value below minSdk", 26L, resolve(21, 0, false, 26));
        assertEquals("system-wide value above minSdk", 28L, resolve(28, 0, false, 21));
    }

    public void testOfferedLevel() throws Exception {
        assertEquals("okhttp", 26L, offer(17, 26, "IllegalStateException: Expected Android API level 21+ but was 17", false));
        assertEquals("libGDX, low minSdk", 19L, offer(17, 14, "libGDX requires Android API Level 19 or later.", false));
        assertEquals("crash at start", 24L, offer(17, 24, "java.lang.NullPointerException", true));
        assertEquals("later crash", 0L, offer(17, 24, "java.lang.NullPointerException", false));
        assertEquals("nothing higher to offer", 0L, offer(17, 14, "java.lang.NullPointerException", true));
        assertEquals("already seen", 0L, offer(24, 24, null, true));
        assertEquals("needs more than Android 10", 0L, offer(17, 21, "requires API level 31", true));
    }

    public void testMicroGKeepsItsOwnRule() throws Exception {
        Method m = version().getMethod("jbrKeepsSdk", String.class);
        assertTrue("microG", (Boolean) m.invoke(null, "com.google.android.gms"));
        assertFalse("ordinary app", (Boolean) m.invoke(null, "org.example.app"));
    }

    /** Hidden-API bypass libraries glue two references into one long and read "the number of methods" there. */
    public void testUnsafeReadOfNoAddressAnswersZero() throws Exception {
        Class<?> u = Class.forName("sun.misc.Unsafe");
        Field f = u.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Object unsafe = f.get(null);
        Method getInt = u.getMethod("getInt", Long.TYPE);
        assertEquals("low word 0", 0L, ((Integer) getInt.invoke(unsafe, 0x6012345600000000L)).longValue());
        Method alloc = u.getMethod("allocateMemory", Long.TYPE);
        long block = ((Long) alloc.invoke(unsafe, 8L)).longValue();
        u.getMethod("putInt", Long.TYPE, I).invoke(unsafe, block, 1234);
        assertEquals("a real address still reads", 1234L, ((Integer) getInt.invoke(unsafe, block)).longValue());
        u.getMethod("freeMemory", Long.TYPE).invoke(unsafe, block);
    }
}
