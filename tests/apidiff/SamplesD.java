import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;

/** jbr [AC221]: ready receivers for the classes apps use that had none (or were built differently on the two systems).
 *  Nothing here sends, plays, writes or registers anything. */
class SamplesD {
    static <T> void generic(List<? extends Number> a, T[] b) { }

    static Class<?> cls(String n) throws Exception { return Class.forName(n); }

    static Object create(String cn, Class<?>[] p, Object... a) throws Exception { return cls(cn).getConstructor(p).newInstance(a); }

    static Object call(String cn, String name, Class<?>[] p, Object... a) throws Exception { return cls(cn).getMethod(name, p).invoke(null, a); }

    static Object bitmap() throws Exception {
        Class<?> config = cls("android.graphics.Bitmap$Config");
        Object b = call("android.graphics.Bitmap", "createBitmap", new Class<?>[] {int.class, int.class, config},
                4, 4, config.getField("ARGB_8888").get(null));
        b.getClass().getMethod("eraseColor", int.class).invoke(b, 0xff336699);
        return b;
    }

    static Object textPaint() throws Exception { return create("android.text.TextPaint", new Class<?>[0]); }

    static Object params() throws Exception {
        Class<?> paint = cls("android.text.TextPaint");
        Object b = create("android.text.PrecomputedText$Params$Builder", new Class<?>[] {paint}, textPaint());
        return b.getClass().getMethod("build").invoke(b);
    }

    /** one fixed archive in the temp folder, gone when the probe exits */
    static Object zip() throws Exception {
        java.io.File f = new java.io.File("/data/local/tmp", "apidiff-probe.zip");   // the folder the probe itself lives under
        if (!f.exists()) {
            java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(f));
            java.util.zip.ZipEntry e = new java.util.zip.ZipEntry("a.txt");
            e.setTime(1500000000000L);
            out.putNextEntry(e);
            out.write('a');
            out.close();
            f.deleteOnExit();
        }
        return new java.util.zip.ZipFile(f);
    }

    static Object sample(Class<?> t) throws Exception {
        String n = t.getName();
        switch (n) {
            case "java.lang.Number": return Integer.valueOf(300);
            case "java.lang.Enum": return TimeUnit.SECONDS;
            case "java.lang.reflect.ParameterizedType":
            case "java.lang.reflect.WildcardType":
            case "java.lang.reflect.GenericArrayType": {
                java.lang.reflect.Type[] p = SamplesD.class.getDeclaredMethod("generic", List.class, Object[].class).getGenericParameterTypes();
                if (n.endsWith("GenericArrayType")) return p[1];
                return n.endsWith("WildcardType") ? ((java.lang.reflect.ParameterizedType) p[0]).getActualTypeArguments()[0] : p[0];
            }
            case "java.lang.reflect.TypeVariable": return List.class.getTypeParameters()[0];
            case "java.lang.reflect.AccessibleObject": return String.class.getMethod("length");
            case "java.lang.ref.Reference": return new java.lang.ref.WeakReference<String>("a");
            case "java.lang.Appendable": return new StringBuilder("ab");
            case "java.util.Enumeration": return Collections.enumeration(Arrays.asList("b", "a"));
            case "java.util.regex.MatchResult": {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("(o)").matcher("foo");
                m.find();
                return m.toMatchResult();
            }
            case "java.util.concurrent.Future": {
                FutureTask<String> f = new FutureTask<String>(new Runnable() { public void run() { } }, "a");
                f.run();
                return f;
            }
            case "java.util.concurrent.ExecutorService": return Executors.newSingleThreadExecutor();
            case "java.util.concurrent.locks.Lock": return new ReentrantLock();
            case "java.util.concurrent.locks.Condition": return new ReentrantLock().newCondition();
            case "java.util.concurrent.locks.ReadWriteLock": return new ReentrantReadWriteLock();

            case "android.graphics.Bitmap": return bitmap();
            case "android.graphics.Paint": return create(n, new Class<?>[0]);
            case "android.text.TextPaint": return textPaint();
            case "android.graphics.Typeface": return t.getField("DEFAULT").get(null);
            case "android.view.MotionEvent":
                return call(n, "obtain", new Class<?>[] {long.class, long.class, int.class, float.class, float.class, int.class},
                        1000L, 1000L, 0, 10f, 20f, 0);
            case "android.view.KeyEvent":
            case "android.view.InputEvent":
                return create("android.view.KeyEvent", new Class<?>[] {int.class, int.class}, 0, 29);
            case "android.graphics.drawable.Drawable$ConstantState": {
                Object d = create("android.graphics.drawable.ColorDrawable", new Class<?>[] {int.class}, 7);
                return d.getClass().getMethod("getConstantState").invoke(d);
            }
            case "android.graphics.ColorSpace$Rgb$TransferParameters":
                return create(n, new Class<?>[] {double.class, double.class, double.class, double.class, double.class},
                        1 / 1.055, 0.055 / 1.055, 1 / 12.92, 0.04045, 2.4);
            case "android.text.method.KeyListener": return call("android.text.method.DigitsKeyListener", "getInstance", new Class<?>[0]);
            case "android.text.method.TransformationMethod":
                return call("android.text.method.SingleLineTransformationMethod", "getInstance", new Class<?>[0]);
            case "android.text.PrecomputedText$Params": return params();
            case "android.text.PrecomputedText":
                return call(n, "create", new Class<?>[] {CharSequence.class, cls("android.text.PrecomputedText$Params")}, "Hello World 42", params());
            case "android.util.Property": return cls("android.view.View").getField("ALPHA").get(null);
            case "android.animation.AnimatorSet$Builder": {
                Object set = create("android.animation.AnimatorSet", new Class<?>[0]);
                Object value = call("android.animation.ValueAnimator", "ofInt", new Class<?>[] {int[].class}, new int[] {0, 1});
                return set.getClass().getMethod("play", cls("android.animation.Animator")).invoke(set, value);
            }
            case "android.content.ClipData$Item": return create(n, new Class<?>[] {CharSequence.class}, "probe text");
            case "android.app.ActivityOptions": return call(n, "makeBasic", new Class<?>[0]);
            case "android.net.NetworkRequest": {
                Object b = create("android.net.NetworkRequest$Builder", new Class<?>[0]);
                return b.getClass().getMethod("build").invoke(b);
            }
            case "android.net.wifi.WifiInfo": {
                java.lang.reflect.Constructor<?> c = t.getDeclaredConstructor();
                c.setAccessible(true);
                return c.newInstance();
            }
            case "android.content.pm.PackageInstaller$SessionParams": return create(n, new Class<?>[] {int.class}, 1);
            case "android.security.keystore.KeyGenParameterSpec$Builder":
                return create(n, new Class<?>[] {String.class, int.class}, "probe", 3);
            case "android.view.accessibility.AccessibilityNodeInfo$CollectionInfo":
                return call(n, "obtain", new Class<?>[] {int.class, int.class, boolean.class}, 3, 2, false);
            case "android.content.pm.ShortcutInfo": {
                if (Probe.context == null) return null;
                Object b = create("android.content.pm.ShortcutInfo$Builder", new Class<?>[] {cls("android.content.Context"), String.class},
                        Probe.context, "probe");
                b.getClass().getMethod("setShortLabel", CharSequence.class).invoke(b, "Probe");
                b.getClass().getMethod("setIntent", cls("android.content.Intent")).invoke(b, SamplesB.intent());
                return b.getClass().getMethod("build").invoke(b);
            }
            case "android.app.Notification$BubbleMetadata": {
                if (Probe.context == null) return null;
                Object b = create("android.app.Notification$BubbleMetadata$Builder", new Class<?>[0]);
                b.getClass().getMethod("setIntent", cls("android.app.PendingIntent")).invoke(b, SamplesB.broadcast());
                b.getClass().getMethod("setIcon", cls("android.graphics.drawable.Icon")).invoke(b, SamplesB.icon());
                return b.getClass().getMethod("build").invoke(b);
            }
            case "java.util.concurrent.ScheduledExecutorService": return Executors.newSingleThreadScheduledExecutor();
            case "java.util.concurrent.locks.ReentrantReadWriteLock$ReadLock": return new ReentrantReadWriteLock().readLock();
            case "java.util.concurrent.locks.ReentrantReadWriteLock$WriteLock": return new ReentrantReadWriteLock().writeLock();
            case "java.util.concurrent.BlockingQueue":
            case "java.util.concurrent.BlockingDeque": return new LinkedBlockingDeque<String>(Arrays.asList("b", "a"));
            case "java.util.zip.Checksum": return new java.util.zip.CRC32();
            case "java.util.zip.ZipFile": return zip();
            case "java.util.ResourceBundle":
                return new ListResourceBundle() { protected Object[][] getContents() { return new Object[][] {{"b", "x"}, {"a", new String[] {"y"}}}; } };
            case "java.text.Format": return java.text.NumberFormat.getInstance(Locale.US);
            case "android.text.TextDirectionHeuristic": return cls("android.text.TextDirectionHeuristics").getField("LTR").get(null);
            case "android.text.style.MetricAffectingSpan": return create("android.text.style.AbsoluteSizeSpan", new Class<?>[] {int.class}, 12);
            case "android.text.style.AlignmentSpan": {
                Class<?> a = cls("android.text.Layout$Alignment");
                return create("android.text.style.AlignmentSpan$Standard", new Class<?>[] {a}, a.getField("ALIGN_NORMAL").get(null));
            }
            case "android.graphics.BitmapRegionDecoder": {
                Class<?> format = cls("android.graphics.Bitmap$CompressFormat");
                java.io.ByteArrayOutputStream png = new java.io.ByteArrayOutputStream();
                Object b = bitmap();
                b.getClass().getMethod("compress", format, int.class, java.io.OutputStream.class)
                        .invoke(b, format.getField("PNG").get(null), 100, png);
                return call(n, "newInstance", new Class<?>[] {byte[].class, int.class, int.class, boolean.class},
                        png.toByteArray(), 0, png.size(), false);
            }
            case "android.graphics.Movie": {   // a 1x1 GIF
                byte[] gif = {'G','I','F','8','9','a', 1,0, 1,0, (byte) 0x80,0,0, 0,0,0, -1,-1,-1, 0x2c, 0,0,0,0, 1,0, 1,0, 0, 2,2,0x44,1,0, 0x3b};
                return call(n, "decodeByteArray", new Class<?>[] {byte[].class, int.class, int.class}, gif, 0, gif.length);
            }
            case "android.widget.TabHost$TabSpec": {
                if (Probe.context == null) return null;
                Object host = create("android.widget.TabHost", new Class<?>[] {cls("android.content.Context")}, Probe.context);
                return host.getClass().getMethod("newTabSpec", String.class).invoke(host, "probe");
            }
            default: return null;
        }
    }
}
