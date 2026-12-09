#!/usr/bin/env python3
"""C54 (device report 2026-12-05 #2).
1. frameworks/base ResourceTypes.cpp: resource configs that use fields 4.2 does not know (bytes past its 36-byte ResTable_config:
   BCP-47 script/variant, screenLayout2 round, colorMode) were matched as if those fields were empty -> LibreTube's "en-Shaw"
   (Shavian) strings won over values/ for en_US: blank text (no glyphs) everywhere. Such configs are now skipped at load, like
   Android 7+ does for unknown non-zero config fields. Cost: 0.
2. frameworks/base ApplicationPackageManager: canRequestPackageInstalls() (API 26) was a stub returning false -> Aurora always asked
   for "Installer permission". Now true when "Unknown sources" is on, or for the bundled F-Droid / Aurora (same signer as
   /system/jbr-apps, as C49; result cached per process).
3. packages/providers/ContactsProvider ContactDirectoryManager.onPackageChanged: a failed getPackageInfo binder call
   (TransactionTooLargeException -> "Package manager has died") crashed android.process.acore; now logged and skipped.
Apply when no build runs; commit on jbr-dev in frameworks/base and packages/providers/ContactsProvider."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def patch(rel, pairs, tag="jbr [C54]"):
    p = A + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:60], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("frameworks/base/libs/androidfw/ResourceTypes.cpp", [(
"""                      type->id, thisConfig.toString().string()));
            t->configs.add(type);""",
"""                      type->id, thisConfig.toString().string()));
            // jbr [C54]: skip configs that set fields this platform does not know (locale script/variant, round, colour mode):
            // matching them as if those fields were empty picks e.g. "en-Shaw" (Shavian) strings for en_US.
            bool jbrUnknownConfig = false;
            {
                const uint8_t* cfg = (const uint8_t*)&type->config;
                const size_t cfgSize = dtohl(type->config.size);
                const size_t hdrRoom = dtohs(type->header.headerSize) - (size_t)(cfg - (const uint8_t*)type);
                for (size_t b = sizeof(ResTable_config); b < cfgSize && b < hdrRoom; b++) {
                    if (cfg[b] != 0) { jbrUnknownConfig = true; break; }
                }
            }
            if (!jbrUnknownConfig) {
                t->configs.add(type);
            }""")])
patch("frameworks/base/core/java/android/app/ApplicationPackageManager.java", [(
"""    private final ContextImpl mContext;""",
"""    private final ContextImpl mContext;

    private static Boolean sJbrTrustedInstaller;   // jbr [C54]

    /** jbr [C54, compat API 26]: unknown sources on, or the bundled F-Droid / Aurora Store (signer checked against /system/jbr-apps). */
    @Override
    public boolean canRequestPackageInstalls() {
        if (android.provider.Settings.Global.getInt(mContext.getContentResolver(),
                android.provider.Settings.Global.INSTALL_NON_MARKET_APPS, 0) > 0) return true;
        synchronized (ApplicationPackageManager.class) {
            if (sJbrTrustedInstaller == null) sJbrTrustedInstaller = jbrIsBundledStore(mContext.getPackageName());
            return sJbrTrustedInstaller;
        }
    }

    private boolean jbrIsBundledStore(String p) {
        String apk = "org.fdroid.fdroid".equals(p) ? "/system/jbr-apps/40-fdroid.apk"
                : "com.aurora.store".equals(p) ? "/system/jbr-apps/50-aurora-store.apk" : null;
        if (apk == null || !new java.io.File(apk).exists()) return false;
        try {
            PackageInfo installed = getPackageInfo(p, PackageManager.GET_SIGNATURES);
            PackageInfo bundled = getPackageArchiveInfo(apk, PackageManager.GET_SIGNATURES);
            return installed != null && bundled != null && installed.signatures != null && bundled.signatures != null
                    && installed.signatures.length > 0 && java.util.Arrays.equals(installed.signatures, bundled.signatures);
        } catch (Exception e) {
            Log.w(TAG, "jbr: bundled-store check failed for " + p, e);
            return false;
        }
    }""")])
patch("packages/providers/ContactsProvider/src/com/android/providers/contacts/ContactDirectoryManager.java", [(
"""        } catch (NameNotFoundException e) {
            // The package got removed
            packageInfo = new PackageInfo();
            packageInfo.packageName = packageName;
        }

        if (mContext.getPackageName().equals(packageInfo.packageName)) {""",
"""        } catch (NameNotFoundException e) {
            // The package got removed
            packageInfo = new PackageInfo();
            packageInfo.packageName = packageName;
        } catch (RuntimeException e) {
            // jbr [C54]: binder failure ("Package manager has died" / TransactionTooLargeException) must not kill acore
            Log.w(TAG, "onPackageChanged: getPackageInfo failed for " + packageName, e);
            return;
        }

        if (mContext.getPackageName().equals(packageInfo.packageName)) {""")])
