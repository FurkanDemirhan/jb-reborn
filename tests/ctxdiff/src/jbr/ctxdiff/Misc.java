package jbr.ctxdiff;

import android.content.Context;
import android.os.Environment;
import android.os.LocaleList;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.Locale;
import java.util.ServiceLoader;

final class Misc {
    @interface Hidden { }
    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME) public @interface Tag { String value() default "d"; int[] n() default { 1, 2 }; }
    @Tag("x") static class Gen<T extends Number> implements Comparable<Gen<T>> {
        @Tag public java.util.Map<String, java.util.List<T>> field;
        public <E> E m(@Tag("p") E e) { return e; }
        public int compareTo(Gen<T> o) { return 0; }
    }
    interface Def { default String d() { return "default"; } }

    static void loader(final Main c) throws Throwable {
        final ClassLoader cl = c.getClassLoader();
        L.t("loader.class", new L.C() { public Object get() { return L.cls(cl) + " same=" + (cl == Main.class.getClassLoader()) + " ctx=" + (Thread.currentThread().getContextClassLoader() == cl) + " parent=" + L.cls(cl.getParent()); } });
        L.t("system loader loads app class", new L.C() { public Object get() throws Exception { return ClassLoader.getSystemClassLoader().loadClass("jbr.ctxdiff.P").getSimpleName(); } });
        L.t("Class.forName(app)", new L.C() { public Object get() throws Exception { return Class.forName("jbr.ctxdiff.P").getSimpleName(); } });
        L.t("Class.forName(missing)", new L.C() { public Object get() throws Exception { return Class.forName("jbr.ctxdiff.Nope"); } });
        L.t("getPackage", new L.C() { public Object get() { return Main.class.getPackage().getName(); } });
        L.t("getResource(java_res)", new L.C() { public Object get() throws Exception { URL u = cl.getResource("java_res.txt"); return u == null ? "null" : u.getProtocol() + " " + Ctx.line(u.openStream()); } });
        L.t("getResource(manifest)", new L.C() { public Object get() { return cl.getResource("AndroidManifest.xml") != null; } });
        L.t("Class.getResourceAsStream", new L.C() { public Object get() throws Exception { return Ctx.line(Main.class.getResourceAsStream("/java_res.txt")); } });
        L.t("getResources(services)", new L.C() { public Object get() throws Exception { return java.util.Collections.list(cl.getResources("META-INF/services/jbr.ctxdiff.Api")).size(); } });
        L.t("ServiceLoader", new L.C() { public Object get() { StringBuilder b = new StringBuilder(); for (Api a : ServiceLoader.load(Api.class, cl)) b.append(a.n()); return b; } });
        L.t("ServiceLoader(context loader)", new L.C() { public Object get() { StringBuilder b = new StringBuilder(); for (Api a : ServiceLoader.load(Api.class)) b.append(a.n()); return b; } });
        L.t("DexClassLoader(own apk)", new L.C() { public Object get() throws Exception { return new dalvik.system.DexClassLoader(c.getApplicationInfo().sourceDir, c.getCodeCacheDir().getPath(), null, cl.getParent()).loadClass("jbr.ctxdiff.P").getSimpleName(); } });
        L.t("PathClassLoader(own apk)", new L.C() { public Object get() throws Exception { return new dalvik.system.PathClassLoader(c.getApplicationInfo().sourceDir, cl.getParent()).loadClass("jbr.ctxdiff.P") != P.class; } });
        L.t("findLibrary(missing)", new L.C() { public Object get() { return ((dalvik.system.BaseDexClassLoader) cl).findLibrary("nope"); } });
        L.v("System.loadLibrary(missing)", new L.V() { public void run() { System.loadLibrary("nope"); } });
        L.t("mapLibraryName", new L.C() { public Object get() { return System.mapLibraryName("a"); } });
        L.t("annotation", new L.C() { public Object get() throws Exception { Tag t = Gen.class.getAnnotation(Tag.class); Tag f = Gen.class.getField("field").getAnnotation(Tag.class); return t.value() + " " + f.value() + " " + java.util.Arrays.toString(f.n()) + " param=" + ((Tag) Gen.class.getMethod("m", Object.class).getParameterAnnotations()[0][0]).value(); } });
        L.t("generics", new L.C() { public Object get() throws Exception { return Gen.class.getField("field").getGenericType() + " | " + Gen.class.getGenericInterfaces()[0] + " | " + Gen.class.getTypeParameters()[0].getBounds()[0]; } });
        L.t("names", new L.C() { public Object get() { Object o = new Object() { }; return o.getClass().getSimpleName().length() + " " + o.getClass().isAnonymousClass() + " " + o.getClass().getEnclosingClass().getSimpleName() + " " + Gen.class.getCanonicalName() + " " + Gen.class.getSimpleName() + " " + Gen.class.getEnclosingClass().getSimpleName() + " " + Gen.class.getDeclaringClass().getSimpleName(); } });
        L.t("modifiers", new L.C() { public Object get() { return Gen.class.getModifiers() + " " + Def.class.getModifiers() + " " + Tag.class.getModifiers(); } });
        L.t("proxy default", new L.C() { public Object get() { Def d = (Def) java.lang.reflect.Proxy.newProxyInstance(cl, new Class[] { Def.class }, new java.lang.reflect.InvocationHandler() { public Object invoke(Object p, java.lang.reflect.Method m, Object[] a) { return "proxied " + m.getName(); } }); return d.d(); } });
        L.t("activity declared onCreate", new L.C() { public Object get() throws Exception { return android.app.Activity.class.getDeclaredMethod("onCreate", android.os.Bundle.class).getName() + " " + java.lang.reflect.Modifier.toString(Main.class.getDeclaredMethod("onCreate", android.os.Bundle.class).getModifiers()); } });
        L.t("framework field access", new L.C() { public Object get() throws Exception { return android.view.View.class.getDeclaredField("mContext").getType().getSimpleName(); } });
        L.t("enum valueOf", new L.C() { public Object get() { return java.util.concurrent.TimeUnit.valueOf("DAYS") + " " + android.graphics.Bitmap.Config.valueOf("HARDWARE"); } });
    }

    static void files(final Main c) throws Throwable {
        final StorageManager sm = (StorageManager) c.getSystemService(Context.STORAGE_SERVICE);
        L.t("getStorageVolumes", new L.C() { public Object get() { java.util.List<StorageVolume> l = sm.getStorageVolumes(); int p = 0; for (StorageVolume v : l) if (v.isPrimary()) p++; return (l.size() >= 1) + " primary=" + p; } });
        L.t("primaryVolume", new L.C() { public Object get() { StorageVolume v = sm.getPrimaryStorageVolume(); return v.getState() + " primary=" + v.isPrimary() + " emulated=" + v.isEmulated() + " removable=" + v.isRemovable() + " desc=" + (v.getDescription(c) != null) + " uuid=" + v.getUuid(); } });
        L.t("getStorageVolume(externalFilesDir)", new L.C() { public Object get() { StorageVolume v = sm.getStorageVolume(c.getExternalFilesDir(null)); return v == null ? "null" : v.isPrimary(); } });
        L.t("getStorageVolume(filesDir)", new L.C() { public Object get() { return sm.getStorageVolume(c.getFilesDir()); } });
        L.t("getUuidForPath", new L.C() { public Object get() throws Exception { java.util.UUID u = sm.getUuidForPath(c.getFilesDir()); return u.equals(StorageManager.UUID_DEFAULT) + " alloc>0=" + (sm.getAllocatableBytes(u) > 0) + " quota>=0=" + (sm.getCacheQuotaBytes(u) >= 0) + " cache>=0=" + (sm.getCacheSizeBytes(u) >= 0); } });
        L.t("isCacheBehavior", new L.C() { public Object get() throws Exception { File d = new File(c.getCacheDir(), "grp"); d.mkdirs(); sm.setCacheBehaviorGroup(d, true); return sm.isCacheBehaviorGroup(d); } });
        L.t("Environment.state", new L.C() { public Object get() { return Environment.getExternalStorageState() + " " + Environment.getExternalStorageState(c.getExternalFilesDir(null)) + " emulated=" + Environment.isExternalStorageEmulated() + " removable=" + Environment.isExternalStorageRemovable() + " legacy=" + Environment.isExternalStorageLegacy(); } });
        L.t("Environment.dirs", new L.C() { public Object get() { return Environment.getExternalStorageDirectory() + " " + Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS) + " " + Environment.getDataDirectory() + " " + Environment.getDownloadCacheDirectory() + " " + Environment.getRootDirectory(); } });
        L.t("StatFs", new L.C() { public Object get() { StatFs s = new StatFs(c.getFilesDir().getPath()); return (s.getAvailableBytes() > 0) + " " + (s.getTotalBytes() > 0) + " " + (s.getBlockSizeLong() > 0); } });
        L.t("File.getUsableSpace>0", new L.C() { public Object get() { return c.getFilesDir().getUsableSpace() > 0; } });
        L.t("write sd root", new L.C() { public Object get() { return new File(Environment.getExternalStorageDirectory(), "ctxdiff_probe").canWrite(); } });
        L.t("canonical filesDir", new L.C() { public Object get() throws Exception { return c.getFilesDir().getCanonicalPath().equals(c.getFilesDir().getAbsolutePath()); } });
        L.t("File ops", new L.C() { public Object get() throws Exception { File a = new File(c.getFilesDir(), "a"), b = new File(c.getFilesDir(), "b"); FileOutputStream o = new FileOutputStream(a); o.write(1); o.close(); b.createNewFile(); boolean r = a.renameTo(b); boolean exec = b.setExecutable(true); java.nio.file.Files.copy(b.toPath(), a.toPath()); return r + " " + exec + " " + a.length() + " " + b.setLastModified(1000000) + " " + b.lastModified(); } });
        L.t("Os.stat/fsync", new L.C() { public Object get() throws Exception { android.system.StructStat s = android.system.Os.stat(c.getFilesDir().getPath()); return android.system.OsConstants.S_ISDIR(s.st_mode) + " uid=" + (s.st_uid == android.os.Process.myUid()); } });
        L.t("Os.link", new L.C() { public Object get() throws Exception { File a = new File(c.getFilesDir(), "b"), l = new File(c.getFilesDir(), "lnk"); l.delete(); try { android.system.Os.link(a.getPath(), l.getPath()); return "linked"; } catch (android.system.ErrnoException e) { return "errno " + e.errno; } } });
        L.t("Os.symlink/readlink", new L.C() { public Object get() throws Exception { File l = new File(c.getFilesDir(), "sym"); l.delete(); android.system.Os.symlink("b", l.getPath()); return android.system.Os.readlink(l.getPath()) + " " + java.nio.file.Files.isSymbolicLink(l.toPath()); } });
        L.t("tmpdir", new L.C() { public Object get() throws Exception { File t = File.createTempFile("abc", null); t.delete(); return System.getProperty("java.io.tmpdir") + " " + t.getParent(); } });
        L.t("user.home/dir", new L.C() { public Object get() { return System.getProperty("user.home") + " " + System.getProperty("user.dir") + " " + System.getProperty("os.name") + " " + System.getProperty("java.vm.name") + " " + System.getProperty("http.agent", "").startsWith("Dalvik/"); } });
        L.t("System.getenv(EXTERNAL_STORAGE)!=null", new L.C() { public Object get() { return System.getenv("EXTERNAL_STORAGE") != null; } });
        L.t("SharedMemory", new L.C() { public Object get() throws Exception { android.os.SharedMemory m = android.os.SharedMemory.create("a", 4096); java.nio.ByteBuffer b = m.mapReadWrite(); b.put((byte) 5); int n = m.getSize(); android.os.SharedMemory.unmap(b); m.close(); return n; } });
        L.t("MemoryFile", new L.C() { public Object get() throws Exception { android.os.MemoryFile m = new android.os.MemoryFile("a", 4096); m.writeBytes(new byte[] { 1 }, 0, 0, 1); int n = m.length(); m.close(); return n; } });
        L.t("/proc/self/maps readable", new L.C() { public Object get() throws Exception { return Ctx.line(new java.io.FileInputStream("/proc/self/maps")) != null; } });
        L.t("/proc/meminfo readable", new L.C() { public Object get() throws Exception { return Ctx.line(new java.io.FileInputStream("/proc/meminfo")).startsWith("MemTotal"); } });
    }

    static void locale(final Main c) throws Throwable {
        L.t("Locale.default", new L.C() { public Object get() { return Locale.getDefault().toLanguageTag().length() > 1; } });
        L.t("LocaleList.default", new L.C() { public Object get() { return (LocaleList.getDefault().size() > 0) + " " + LocaleList.getDefault().get(0).equals(Locale.getDefault()) + " " + LocaleList.getAdjustedDefault().size() + ">0"; } });
        L.t("config.locales==default", new L.C() { public Object get() { return c.getResources().getConfiguration().getLocales().equals(LocaleList.getDefault()); } });
        L.t("context fr,de", new L.C() { public Object get() {
            android.content.res.Configuration x = new android.content.res.Configuration(); x.setLocales(LocaleList.forLanguageTags("de-DE,fr-FR")); Context q = c.createConfigurationContext(x);
            return q.getString(R.string.app_name) + " " + q.getResources().getConfiguration().getLocales().toLanguageTags() + " " + q.getResources().getConfiguration().locale; } });
        L.t("setLocale(rtl).layoutDirection", new L.C() { public Object get() { android.content.res.Configuration x = new android.content.res.Configuration(); x.setLocale(new Locale("ar")); Context q = c.createConfigurationContext(x); return q.getResources().getConfiguration().getLayoutDirection() + " " + q.getResources().getConfiguration().screenLayout; } });
        L.t("LocaleList.setDefault visible to config", new L.C() { public Object get() { LocaleList old = LocaleList.getDefault(); LocaleList.setDefault(LocaleList.forLanguageTags("it-IT,es-ES")); String r = Locale.getDefault() + " " + LocaleList.getDefault().toLanguageTags(); LocaleList.setDefault(old); return r; } });
        L.t("Locale.setDefault->LocaleList", new L.C() { public Object get() { Locale old = Locale.getDefault(); Locale.setDefault(Locale.ITALY); String r = LocaleList.getDefault().get(0).toString(); Locale.setDefault(old); return r; } });
    }

    static void system(final Main c) throws Throwable {
        final android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        L.t("memoryClass>=64", new L.C() { public Object get() { return (am.getMemoryClass() >= 64) + " " + (am.getLargeMemoryClass() >= am.getMemoryClass()) + " lowRam=" + am.isLowRamDevice(); } });
        L.t("getRunningAppProcesses", new L.C() { public Object get() { for (android.app.ActivityManager.RunningAppProcessInfo p : am.getRunningAppProcesses()) if (p.pid == android.os.Process.myPid()) return p.processName + " imp=" + p.importance + " pkgs=" + java.util.Arrays.toString(p.pkgList); return "absent"; } });
        L.t("getMyMemoryState", new L.C() { public Object get() { android.app.ActivityManager.RunningAppProcessInfo p = new android.app.ActivityManager.RunningAppProcessInfo(); android.app.ActivityManager.getMyMemoryState(p); return p.importance; } });
        L.t("getAppTasks", new L.C() { public Object get() throws Exception { java.util.List<android.app.ActivityManager.AppTask> l = am.getAppTasks(); android.app.ActivityManager.RecentTaskInfo t = l.get(0).getTaskInfo(); return l.size() + " top=" + L.s(t.topActivity, 0) + " n=" + t.numActivities + " base=" + L.s(android.app.ActivityManager.RecentTaskInfo.class.getField("baseActivity").get(t), 0); } });
        L.t("getRunningTasks", new L.C() { public Object get() { return L.s(am.getRunningTasks(1).get(0).topActivity, 0); } });
        L.t("getRunningServices!=null", new L.C() { public Object get() { return am.getRunningServices(100) != null; } });
        L.t("getProcessMemoryInfo>0", new L.C() { public Object get() { return am.getProcessMemoryInfo(new int[] { android.os.Process.myPid() })[0].getTotalPss() > 0; } });
        L.t("memoryStat", new L.C() { public Object get() { return android.os.Debug.getRuntimeStat("art.gc.gc-count") != null; } });
        L.t("Process.is64Bit/cpuTime", new L.C() { public Object get() { return (android.os.Process.getElapsedCpuTime() > 0) + " " + (android.os.Process.getStartElapsedRealtime() > 0) + " " + android.os.Process.isApplicationUid(android.os.Process.myUid()); } });
        L.t("Application.getProcessName", new L.C() { public Object get() { return android.app.Application.getProcessName(); } });
        L.t("Build.SUPPORTED_ABIS>0", new L.C() { public Object get() { return android.os.Build.SUPPORTED_ABIS.length > 0 && android.os.Build.CPU_ABI.length() > 0; } });
        L.t("Settings.Global.animator", new L.C() { public Object get() throws Exception { return android.provider.Settings.Global.getFloat(c.getContentResolver(), "animator_duration_scale", 1f) >= 0; } });
        L.t("Settings.Secure.get(missing)", new L.C() { public Object get() { return android.provider.Settings.Secure.getString(c.getContentResolver(), "no_such_key"); } });
        L.t("Settings.System.getInt(missing)", new L.C() { public Object get() throws Exception { return android.provider.Settings.System.getInt(c.getContentResolver(), "no_such_key"); } });
        L.v("Settings.System.put(no permission)", new L.V() { public void run() { android.provider.Settings.System.putInt(c.getContentResolver(), "no_such_key", 1); } });
        L.t("Settings.canDrawOverlays", new L.C() { public Object get() { return android.provider.Settings.canDrawOverlays(c) + " " + android.provider.Settings.System.canWrite(c); } });
        L.t("PowerManager", new L.C() { public Object get() { android.os.PowerManager p = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE); android.os.PowerManager.WakeLock w = p.newWakeLock(1, "ctxdiff:x"); w.acquire(1000); boolean h = w.isHeld(); w.release(); return p.isInteractive() + " " + p.isPowerSaveMode() + " " + p.isDeviceIdleMode() + " ign=" + p.isIgnoringBatteryOptimizations(c.getPackageName()) + " held=" + h + " thermal=" + p.getCurrentThermalStatus(); } });
        L.t("WakeLock over-release", new L.C() { public Object get() { android.os.PowerManager p = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE); android.os.PowerManager.WakeLock w = p.newWakeLock(1, "ctxdiff:y"); w.release(); return "ok"; } });
        L.t("AppOps", new L.C() { public Object get() { android.app.AppOpsManager o = (android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE); return o.checkOpNoThrow("android:fine_location", android.os.Process.myUid(), c.getPackageName()) + " " + o.unsafeCheckOpNoThrow("android:picture_in_picture", android.os.Process.myUid(), c.getPackageName()); } });
        L.v("AppOps.checkPackage(wrong)", new L.V() { public void run() { ((android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE)).checkPackage(android.os.Process.myUid(), "android"); } });
        L.t("Connectivity", new L.C() { public Object get() { android.net.ConnectivityManager m = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE); android.net.Network n = m.getActiveNetwork(); return "net=" + (n != null) + " caps=" + (n != null && m.getNetworkCapabilities(n) != null) + " link=" + (n != null && m.getLinkProperties(n) != null) + " info=" + (m.getActiveNetworkInfo() != null) + " bg=" + m.getRestrictBackgroundStatus() + " metered=" + m.isActiveNetworkMetered() + " bound=" + m.getBoundNetworkForProcess(); } });
        L.t("registerDefaultNetworkCallback", new L.C() { public Object get() throws Exception {
            android.net.ConnectivityManager m = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (m.getActiveNetwork() == null) return "no network";
            final java.util.concurrent.CountDownLatch l = new java.util.concurrent.CountDownLatch(2);
            android.net.ConnectivityManager.NetworkCallback cb = new android.net.ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(android.net.Network n) { l.countDown(); }
                @Override public void onCapabilitiesChanged(android.net.Network n, android.net.NetworkCapabilities x) { l.countDown(); } };
            m.registerDefaultNetworkCallback(cb); boolean ok = l.await(3, java.util.concurrent.TimeUnit.SECONDS); m.unregisterNetworkCallback(cb); return ok; } });
        L.t("Cleartext policy", new L.C() { public Object get() { return android.security.NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(); } });
        L.t("Clipboard own", new L.C() { public Object get() throws Throwable { return L.onMain(new L.C() { public Object get() { android.content.ClipboardManager m = (android.content.ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE); return m.hasPrimaryClip() || !m.hasPrimaryClip(); } }); } });
        L.m("InputMethodManager", new L.C() { public Object get() { android.view.inputmethod.InputMethodManager m = (android.view.inputmethod.InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE); return m.getEnabledInputMethodList().size() > 0; } });
        L.t("Display", new L.C() { public Object get() { android.view.Display d = ((android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay(); android.graphics.Point p = new android.graphics.Point(); d.getRealSize(p); android.util.DisplayMetrics m = new android.util.DisplayMetrics(); d.getRealMetrics(m); return (p.x == m.widthPixels) + " refresh>0=" + (d.getRefreshRate() > 0) + " modes>0=" + (d.getSupportedModes().length > 0) + " cutout=" + d.getCutout() + " state=" + d.getState() + " hdr=" + (d.getHdrCapabilities() != null); } });
        L.m("Choreographer", new L.C() { public Object get() { android.view.Choreographer.getInstance().postFrameCallback(new android.view.Choreographer.FrameCallback() { public void doFrame(long t) { } }); return "ok"; } });
        L.t("StrictMode builders", new L.C() { public Object get() { android.os.StrictMode.ThreadPolicy old = android.os.StrictMode.allowThreadDiskReads(); android.os.StrictMode.setVmPolicy(new android.os.StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build()); android.os.StrictMode.setThreadPolicy(old); android.os.StrictMode.setVmPolicy(android.os.StrictMode.VmPolicy.LAX); return "ok"; } });
        L.t("Trace", new L.C() { public Object get() { android.os.Trace.beginSection("x"); android.os.Trace.endSection(); android.os.Trace.beginAsyncSection("y", 1); android.os.Trace.endAsyncSection("y", 1); return android.os.Trace.isEnabled(); } });
        L.v("shortcut manager", new L.V() { public void run() { android.content.pm.ShortcutManager s = c.getSystemService(android.content.pm.ShortcutManager.class); s.getDynamicShortcuts(); s.getMaxShortcutCountPerActivity(); s.removeAllDynamicShortcuts(); s.reportShortcutUsed("x"); } });
        L.t("UserManager", new L.C() { public Object get() { android.os.UserManager u = c.getSystemService(android.os.UserManager.class); return u.isUserUnlocked() + " " + u.isSystemUser() + " " + u.getUserProfiles().size() + " demo=" + u.isDemoUser() + " restr=" + u.hasUserRestriction("x"); } });
        L.t("BatteryManager.capacity>0", new L.C() { public Object get() { android.os.BatteryManager b = c.getSystemService(android.os.BatteryManager.class); return (b.getIntProperty(4) > 0) + " " + b.isCharging(); } });
        L.t("KeyguardManager", new L.C() { public Object get() { android.app.KeyguardManager k = c.getSystemService(android.app.KeyguardManager.class); return k.isKeyguardLocked() + " " + k.isDeviceLocked() + " " + k.isDeviceSecure(); } });
        L.t("UiModeManager", new L.C() { public Object get() { android.app.UiModeManager u = c.getSystemService(android.app.UiModeManager.class); return u.getCurrentModeType() + " " + u.getNightMode(); } });
    }
}
