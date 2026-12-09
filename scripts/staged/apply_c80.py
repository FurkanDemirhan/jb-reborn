#!/usr/bin/env python3
"""C80: API-level spoofing for app-store clients (user ask 2026-12-06: F-Droid reports apps as incompatible).
Store clients filter their catalogue with `Build.VERSION.SDK_INT >= app.minSdk`; with the honest 17 nearly every current app is
hidden/"incompatible" although this ROM installs them (AC1 minSdk ceiling 29). Packages in persist.jbr.store_sdk_packages see
Build.VERSION.SDK_INT = persist.jbr.store_sdk_level (default 29; 0 = off) in THEIR process only (same mechanism as C47).
Defaults: F-Droid (+Basic), Droid-ify, Neo Store, Obtainium, IzzyOnDroid client. Aurora Store is NOT listed: it takes its device
profile from its own spoof config and does not gate on SDK_INT; add it to the property if needed.
Caveat: the store app itself then takes API<=29 code paths (notification channels, scoped storage): watch it in the first tests;
lower persist.jbr.store_sdk_level (e.g. 24) if the store misbehaves. frameworks/base ActivityThread.java."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/core/java/android/app/ActivityThread.java"
s = open(p).read()
if "jbrStoreSdkOverride" in s:
    print("already: ActivityThread.java")
else:
    old = "    private void handleBindApplication(AppBindData data) {\n        jbrSdkOverride(data);   // jbr [C47]: before any app code (providers, Application) runs\n"
    assert s.count(old) == 1
    new = '''    /**
     * jbr [C80]: store clients (persist.jbr.store_sdk_packages) see Build.VERSION.SDK_INT = persist.jbr.store_sdk_level (default 29,
     * 0 = off) in their own process, so their "compatible with this device" filter lists apps up to the ROM's minSdk ceiling.
     */
    private static void jbrStoreSdkOverride(AppBindData data) {
        try {
            String pkg = data.appInfo != null ? data.appInfo.packageName : null;
            if (pkg == null) return;
            int level = android.os.SystemProperties.getInt("persist.jbr.store_sdk_level", 29);
            if (level <= android.os.Build.VERSION.SDK_INT) return;
            String list = android.os.SystemProperties.get("persist.jbr.store_sdk_packages",
                    "org.fdroid.fdroid,org.fdroid.basic,com.looker.droidify,com.machiav3lli.fdroid,dev.imranr.obtainium,"
                    + "dev.imranr.obtainium.fdroid,in.sunilpaulmathew.izzyondroid");
            for (String p : list.split(",")) {
                if (pkg.equals(p.trim())) {
                    java.lang.reflect.Field f = android.os.Build.VERSION.class.getDeclaredField("SDK_INT");
                    f.setAccessible(true);
                    f.setInt(null, level);
                    Slog.i(TAG, "jbr: Build.VERSION.SDK_INT = " + level + " for store client " + pkg);
                    return;
                }
            }
        } catch (Throwable t) {
            Slog.w(TAG, "jbr: store SDK_INT override failed", t);
        }
    }

'''
    s = s.replace(old, new + old + "        jbrStoreSdkOverride(data);   // jbr [C80]\n")
    open(p, "w").write(s)
    print("patched: ActivityThread.java")
