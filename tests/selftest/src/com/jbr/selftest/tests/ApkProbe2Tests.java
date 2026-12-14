package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** The Compose path that fails in 15 corpus apps (AndroidUiDispatcher.Companion.getMain -> CoroutineContext.plus -> fold -> minusKey(null)); own class so nothing initializes MonotonicFrameClock first. */
public class ApkProbe2Tests {
    public void testComposeAndroidUiDispatcherMain() throws Exception {
        File f = new File("/mnt/corpus/dockeep.apk");
        if (!f.exists()) return;
        ClassLoader cl = new dalvik.system.DexClassLoader(f.getPath(), "/data/local/tmp", null, ApkProbe2Tests.class.getClassLoader());
        if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();
        Class<?> disp = Class.forName("androidx.compose.ui.platform.AndroidUiDispatcher", true, cl);
        Object comp = disp.getField("Companion").get(null);
        Object ctx;
        try {
            ctx = comp.getClass().getMethod("getMain").invoke(comp);
        } catch (java.lang.reflect.InvocationTargetException e) {
            StringBuilder sb = new StringBuilder("getMain threw " + e.getCause());
            for (StackTraceElement el : e.getCause().getStackTrace()) { sb.append(" | ").append(el); if (sb.length() > 900) break; }
            throw new AssertionError(sb.toString());
        }
        assertTrue("getMain returned a context", ctx != null);
    }
}
