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

    /** drejo: 3 KB icon font res/RV.ttf (media3 PlayerView) failed in Resources.getFont: does Typeface.createFromFile accept it? */
    public void testIconFontLoads() throws Exception {
        File f = new File("/mnt/corpus/RV.ttf");
        if (!f.exists()) return;
        android.graphics.Typeface tf;
        try { tf = android.graphics.Typeface.createFromFile(f); }
        catch (RuntimeException e) { throw new AssertionError("createFromFile threw " + e); }
        assertTrue("typeface not null", tf != null);
        // androidx TypefaceCompatBaseImpl: temp file ".font<pid>-<tid>" in the cache dir, loaded with createFromFile(String)
        File t = new File("/data/local/tmp/.font1234-5");
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        java.io.FileOutputStream out = new java.io.FileOutputStream(t);
        byte[] b = new byte[4096]; int n; while ((n = in.read(b)) > 0) out.write(b, 0, n); in.close(); out.close();
        try {
            android.graphics.Typeface t2 = android.graphics.Typeface.createFromFile(t.getPath());
            assertTrue("typeface2 not null", t2 != null);
            android.graphics.Typeface t3 = android.graphics.Typeface.create(t2, android.graphics.Typeface.NORMAL);
            assertTrue("typeface3 not null", t3 != null);
        } finally { t.delete(); }
    }

    /** drejo: the real font resource of the app (0x7f090000, res/RV.ttf) through Resources.openRawResource + getValue. */
    public void testDrejoFontResource() throws Exception {
        File f = new File("/mnt/corpus/drejo.apk");
        if (!f.exists()) return;
        android.content.res.AssetManager am = android.content.res.AssetManager.class.newInstance();
        Method add = android.content.res.AssetManager.class.getMethod("addAssetPath", String.class);
        int cookie = (Integer) add.invoke(am, f.getPath());
        assertTrue("cookie", cookie != 0);
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        dm.setToDefaults();
        android.content.res.Resources r = new android.content.res.Resources(am, dm, new android.content.res.Configuration());
        android.util.TypedValue v = new android.util.TypedValue();
        r.getValue(0x7f090000, v, true);
        assertEquals("value string", "res/RV.ttf", String.valueOf(v.string));
        java.io.InputStream in = r.openRawResource(0x7f090000);
        int n = 0; byte[] b = new byte[4096]; for (int k; (k = in.read(b)) > 0; ) n += k; in.close();
        assertEquals("bytes", 3316, n);
        android.graphics.Typeface tf = (android.graphics.Typeface) r.getClass().getMethod("getFont", int.class).invoke(r, 0x7f090000);   // not in the stub jar
        assertTrue("getFont", tf != null);
    }
}
