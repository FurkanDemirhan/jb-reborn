#!/usr/bin/env python3
"""C49 (user request): the bundled F-Droid and Aurora Store are trusted installers -- no "unknown sources" prompt and no install
confirmation screen when THEY start the install (also for updates). Trust = the launching uid (ActivityManager.getLaunchedFromUid,
cannot be faked by the caller) belongs to org.fdroid.fdroid / com.aurora.store AND that app is signed with the same certificate as the
APK bundled in /system/jbr-apps (so a re-signed impostor with the same package name is not trusted). Everything else unchanged.
Apply when no build uses the tree; commit on jbr-dev in packages/apps/PackageInstaller."""
import os
p = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/packages/apps/PackageInstaller/src/com/android/packageinstaller/PackageInstallerActivity.java"
s = open(p).read()
if "jbr [C49]" in s: raise SystemExit("already applied")
def rep(old, new, count=1):
    global s
    assert s.count(old) == count, (old[:60], s.count(old)); s = s.replace(old, new, 1)
rep("""        // Check unknown sources.
        if (!isInstallingUnknownAppsAllowed()) {""",
"""        // jbr [C49]: the bundled F-Droid / Aurora Store install without the unknown-sources prompt and without confirmation
        mJbrTrustedInstaller = jbrIsTrustedInstaller();
        if (mJbrTrustedInstaller) {
            initiateInstall();
            return;
        }

        // Check unknown sources.
        if (!isInstallingUnknownAppsAllowed()) {""")
rep("""            mAppInfo = null;
        }
        startInstallConfirm();
    }
""", """            mAppInfo = null;
        }
        startInstallConfirm();
        if (mJbrTrustedInstaller) {   // jbr [C49]: press "Install" for the trusted store
            mOkCanInstall = true;
            onClick(mOk);
        }
    }

    /** jbr [C49]: is the app that launched this install the bundled F-Droid / Aurora Store (same signer as /system/jbr-apps)? */
    private boolean mJbrTrustedInstaller;

    private boolean jbrIsTrustedInstaller() {
        try {
            int uid = ActivityManagerNative.getDefault().getLaunchedFromUid(getActivityToken());
            String[] pkgs = mPm.getPackagesForUid(uid);
            if (pkgs == null) return false;
            for (String p : pkgs) {
                String apk = "org.fdroid.fdroid".equals(p) ? "/system/jbr-apps/40-fdroid.apk"
                        : "com.aurora.store".equals(p) ? "/system/jbr-apps/50-aurora-store.apk" : null;
                if (apk == null || !new java.io.File(apk).exists()) continue;
                PackageInfo installed = mPm.getPackageInfo(p, PackageManager.GET_SIGNATURES);
                PackageInfo bundled = mPm.getPackageArchiveInfo(apk, PackageManager.GET_SIGNATURES);
                if (installed != null && bundled != null && installed.signatures != null && bundled.signatures != null
                        && installed.signatures.length > 0
                        && java.util.Arrays.equals(installed.signatures, bundled.signatures)) {
                    Log.i(TAG, "jbr: trusted installer " + p);
                    return true;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "jbr: trusted-installer check failed", e);
        }
        return false;
    }
""")
open(p, "w").write(s); print("C49 applied")
