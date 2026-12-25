package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Probes with REAL app classes: needs the apk on the test disk (SELFTEST_EXTRA=corpus/apks/x.apk scripts/compat-selftest.py --qemu --classes ApkProbeTests); skips when the apk is absent. */
public class ApkProbeTests {
    private static ClassLoader loader(String name) {
        File f = new File("/mnt/corpus/" + name);
        if (!f.exists()) return null;
        return new dalvik.system.DexClassLoader(f.getPath(), "/data/local/tmp", null, ApkProbeTests.class.getClassLoader());
    }

    public void testComposeMonotonicFrameClockKey() throws Exception {
        ClassLoader cl = loader("dockeep.apk");
        if (cl == null) return;
        Class<?> mfc = Class.forName("androidx.compose.runtime.MonotonicFrameClock", false, cl);
        StringBuilder sb = new StringBuilder();
        for (Field f : mfc.getDeclaredFields()) sb.append(f.getName()).append(' ');
        Field kf = mfc.getDeclaredField("Key");
        Object key;
        try { key = kf.get(null); } catch (Throwable t) { key = "threw " + t + " cause " + t.getCause(); }
        sb.append("| Field.get(Key)=").append(key);
        Class<?> di = Class.forName("androidx.compose.runtime.MonotonicFrameClock$DefaultImpls", true, cl);
        Method gk = null;
        for (Method m : di.getDeclaredMethods()) if (m.getName().equals("getKey")) gk = m;
        Object k2;
        try { k2 = gk == null ? "no getKey" : gk.invoke(null, new Object[]{null}); }
        catch (java.lang.reflect.InvocationTargetException e) { k2 = "threw " + e.getCause(); }
        sb.append(" | DefaultImpls.getKey(null)=").append(k2);
        assertTrue("MonotonicFrameClock.Key must not be null: " + sb, key != null && k2 != null && !String.valueOf(key).startsWith("threw") && !String.valueOf(k2).startsWith("threw"));
    }

    public void testComposeAndroidUiFrameClockKeyFirstAccess() throws Exception {
        ClassLoader cl = loader("dockeep.apk");
        if (cl == null) return;
        if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();   // one thread runs all tests
        Class<?> c = Class.forName("androidx.compose.ui.platform.AndroidUiFrameClock", false, cl);
        Object inst = c.getConstructors()[0].newInstance(android.view.Choreographer.getInstance());
        Object key = c.getMethod("getKey").invoke(inst);
        Class<?> elem = Class.forName("kotlin.coroutines.CoroutineContext$Element", false, cl);
        Object viaIface = elem.getMethod("getKey").invoke(inst);
        Class<?> mfc = Class.forName("androidx.compose.runtime.MonotonicFrameClock", false, cl);
        Object viaMfc = mfc.getMethod("getKey").invoke(inst);
        assertTrue("getKey: class=" + key + " viaElementInterface=" + viaIface + " viaMonotonicFrameClock=" + viaMfc, key != null && viaIface != null && viaMfc != null);
    }
}
