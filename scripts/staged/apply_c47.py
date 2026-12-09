#!/usr/bin/env python3
"""C47: per-package SDK_INT override. OkHttp 4/5 (AndroidPlatform/PlatformRegistry) does check(SDK_INT >= 21); apps with minSdk >= 21
never run it (R8 folds it away), but microG GmsCore (minSdk 19) does -> "Expected Android API level 21+ but was 17" -> the main gms
process dies before publishing its settings provider (Self-Check/UI crash). For the packages in ro.jbr.sdk21_packages (default: the
microG packages) ActivityThread.handleBindApplication sets Build.VERSION.SDK_INT = 21 in THAT process before any app code runs
(Dalvik allows it through setAccessible; zygote and every other process keep 17). They then take the same API-21 paths that
R8-folded minSdk>=21 apps already take on this ROM. Also: C45 settings summary without the U+22EE glyph (4.2 Roboto lacks it).
Idempotent. Apply when no build uses the tree; commit on jbr-dev in frameworks/base and packages/apps/Settings."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
p = R + "frameworks/base/core/java/android/app/ActivityThread.java"
s = open(p).read()
if "jbr [C47]" in s:
    print("already: ActivityThread")
else:
    helper = """    /**
     * jbr [C47]: packages listed in ro.jbr.sdk21_packages (comma separated; default the microG packages) see
     * Build.VERSION.SDK_INT = 21 in their own process. Needed for libraries that refuse to run below API 21 when the app's
     * minSdk is lower (OkHttp 4/5 in microG GmsCore). Only this process is affected; zygote keeps the real value.
     */
    private static void jbrSdkOverride(AppBindData data) {
        try {
            String pkg = data.appInfo != null ? data.appInfo.packageName : null;
            if (pkg == null || android.os.Build.VERSION.SDK_INT >= 21) return;
            String list = android.os.SystemProperties.get("ro.jbr.sdk21_packages",
                    "com.google.android.gms,com.google.android.gsf,com.android.vending");
            for (String p : list.split(",")) {
                if (pkg.equals(p.trim())) {
                    java.lang.reflect.Field f = android.os.Build.VERSION.class.getDeclaredField("SDK_INT");
                    f.setAccessible(true);
                    f.setInt(null, 21);
                    Slog.i(TAG, "jbr: Build.VERSION.SDK_INT = 21 for " + pkg + " (ro.jbr.sdk21_packages)");
                    return;
                }
            }
        } catch (Throwable t) {
            Slog.w(TAG, "jbr: SDK_INT override failed", t);
        }
    }

    private void handleBindApplication(AppBindData data) {
        jbrSdkOverride(data);   // jbr [C47]: before any app code (providers, Application) runs
"""
    old = "    private void handleBindApplication(AppBindData data) {\n"
    assert old in s
    s = s.replace(old, helper, 1)
    open(p, "w").write(s); print("patched: ActivityThread")
js = R + "packages/apps/Settings/src/com/android/settings/JbrSettings.java"
if os.path.exists(js):
    t = open(js, encoding="utf-8").read()
    n = t.replace("their own menu button (⋮); ", "their own three-dot menu button; ")
    if n != t: open(js, "w", encoding="utf-8").write(n); print("patched: JbrSettings summary")
    else: print("already/absent: JbrSettings summary")
print("C47 applied")
