#!/usr/bin/env python3
"""C55 (device report 2026-12-05 #3). frameworks/base only.
1. Aurora (and F-Droid) on SDK < 26 do not call canRequestPackageInstalls(); they read Settings.Secure/Global
   "install_non_market_apps". For the bundled stores (signer checked, C54 helper) that setting now reads "1" inside their own
   process only -> no "Installer permission" prompt; every other app / the system sees the real value.
2. ScaleGestureDetector(Context, OnScaleGestureListener, Handler) (API 19) -- LibreTube player NoSuchMethodError. Handler ignored
   (4.2 detector has no quick-scale double-tap).
Requires C54. Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
J = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/core/java/android/"
def patch(rel, pairs, tag="jbr [C55]"):
    p = J + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:60], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("app/ApplicationPackageManager.java", [(
"""        synchronized (ApplicationPackageManager.class) {
            if (sJbrTrustedInstaller == null) sJbrTrustedInstaller = jbrIsBundledStore(mContext.getPackageName());
            return sJbrTrustedInstaller;
        }
    }
""",
"""        synchronized (ApplicationPackageManager.class) {
            if (sJbrTrustedInstaller == null) sJbrTrustedInstaller = jbrIsBundledStore(mContext.getPackageName());
            return sJbrTrustedInstaller;
        }
    }

    /** jbr [C55]: is this process the bundled F-Droid / Aurora Store? Cached; never reads Settings (Settings.Global calls this). @hide */
    public static boolean jbrCurrentAppIsBundledStore() {
        android.app.Application app = ActivityThread.currentApplication();
        if (app == null) return false;
        String p = app.getPackageName();
        if (!"org.fdroid.fdroid".equals(p) && !"com.aurora.store".equals(p)) return false;
        PackageManager pm = app.getPackageManager();
        if (!(pm instanceof ApplicationPackageManager)) return false;
        synchronized (ApplicationPackageManager.class) {
            if (sJbrTrustedInstaller == null) sJbrTrustedInstaller = ((ApplicationPackageManager) pm).jbrIsBundledStore(p);
            return sJbrTrustedInstaller;
        }
    }
""")])
patch("app/ActivityThread.java", [(
"""    public static Application currentApplication() {""",
"""    /** jbr [C55]: public entry for Settings.Global (ApplicationPackageManager is package-private). @hide */
    public static boolean jbrCurrentAppIsBundledStore() {
        return ApplicationPackageManager.jbrCurrentAppIsBundledStore();
    }

    public static Application currentApplication() {""")])
patch("provider/Settings.java", [(
"""        public static String getStringForUser(ContentResolver resolver, String name,
                int userHandle) {
            return sNameValueCache.getStringForUser(resolver, name, userHandle);
        }

        /**
         * Store a name/value pair into the database.
         * @param resolver to access the database with""",
"""        public static String getStringForUser(ContentResolver resolver, String name,
                int userHandle) {
            // jbr [C55]: the bundled stores see "unknown sources" as allowed (pre-26 apps read this instead of canRequestPackageInstalls)
            if (INSTALL_NON_MARKET_APPS.equals(name) && android.app.ActivityThread.jbrCurrentAppIsBundledStore()) {
                return "1";
            }
            return sNameValueCache.getStringForUser(resolver, name, userHandle);
        }

        /**
         * Store a name/value pair into the database.
         * @param resolver to access the database with""")])
patch("view/ScaleGestureDetector.java", [(
"""    public ScaleGestureDetector(Context context, OnScaleGestureListener listener) {""",
"""    /** jbr [C55] (compat API 19): the handler is only used for quick-scale on Android 4.4+, which this detector has not. */
    public ScaleGestureDetector(Context context, OnScaleGestureListener listener, android.os.Handler handler) {
        this(context, listener);
    }

    public ScaleGestureDetector(Context context, OnScaleGestureListener listener) {""")])
