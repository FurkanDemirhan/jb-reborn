#!/usr/bin/env python3
"""C44: microG support + bundled-apps installer (user request 2026-12-04: F-Droid + Aurora Store + microG in the ROM).
(1) Signature spoofing as in microG's patches for older Android: permission android.permission.FAKE_PACKAGE_SIGNATURE
    (protectionLevel dangerous) and PackageManagerService.generatePackageInfo() returns the signature from the app's
    <meta-data android:name="fake-signature"> when the app requested AND was granted that permission and GET_SIGNATURES is set.
(2) init service `jbr-apps` (system/core/rootdir/init.rc): runs /system/etc/jbr-apps-install.sh once boot completed (only does
    something on products that inherit vendor/jbr/apps/jbr-apps.mk; elsewhere the script is absent and sh exits).
Apply when no build uses the tree; commit on jbr-dev in frameworks/base and system/core."""
import os
T = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
M = "jbr [C44]"
def edit(rel, old, new, marker):
    p = T + rel; s = open(p).read()
    if marker in s: print("already:", rel); return
    assert old in s, (rel, old[:70]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)
edit("frameworks/base/services/java/com/android/server/pm/PackageManagerService.java",
"""            pi.applicationInfo.enabled =
                    pi.applicationInfo.enabledSetting == COMPONENT_ENABLED_STATE_DEFAULT
                    || pi.applicationInfo.enabledSetting == COMPONENT_ENABLED_STATE_ENABLED;
        }
        return pi;
    }""",
"""            pi.applicationInfo.enabled =
                    pi.applicationInfo.enabledSetting == COMPONENT_ENABLED_STATE_DEFAULT
                    || pi.applicationInfo.enabledSetting == COMPONENT_ENABLED_STATE_ENABLED;
            // """ + M + """: signature spoofing for microG (GmsCore/GsfProxy/FakeStore pose as Google's packages): only for apps that
            // requested AND were granted FAKE_PACKAGE_SIGNATURE and declare <meta-data android:name="fake-signature">
            if ((flags & PackageManager.GET_SIGNATURES) != 0 && p.requestedPermissions != null
                    && p.requestedPermissions.contains("android.permission.FAKE_PACKAGE_SIGNATURE")
                    && gp.grantedPermissions.contains("android.permission.FAKE_PACKAGE_SIGNATURE")
                    && p.mAppMetaData != null && p.mAppMetaData.get("fake-signature") instanceof String) {
                pi.signatures = new Signature[] { new Signature((String) p.mAppMetaData.get("fake-signature")) };
            }
        }
        return pi;
    }""", M)
edit("frameworks/base/core/res/AndroidManifest.xml",
"""    <permission android:name="android.permission.ACCESS_ALL_EXTERNAL_STORAGE\"""",
"""    <!-- """ + M + """: microG signature spoofing (see PackageManagerService.generatePackageInfo) -->
    <permission android:name="android.permission.FAKE_PACKAGE_SIGNATURE"
        android:permissionGroup="android.permission-group.DEVELOPMENT_TOOLS"
        android:protectionLevel="dangerous"
        android:label="@string/permlab_fakePackageSignature"
        android:description="@string/permdesc_fakePackageSignature" />

    <permission android:name="android.permission.ACCESS_ALL_EXTERNAL_STORAGE\"""", M)
edit("frameworks/base/core/res/res/values/strings.xml", "</resources>",
"""    <!-- """ + M + """: microG signature spoofing permission -->
    <string name="permlab_fakePackageSignature">mimic package signature</string>
    <string name="permdesc_fakePackageSignature">Allows the app to pretend to be a different app. Malicious apps might be able to use this to access private application data. Legitimate uses include an emulator pretending to be what it emulates (e.g. microG posing as Google Play services).</string>
</resources>""", M)
edit("system/core/rootdir/init.rc", "service bootanim /system/bin/bootanimation",
"""# """ + M + """: install the bundled apps (/system/jbr-apps, vendor/jbr/apps) once the first boot completed
service jbr-apps /system/bin/sh /system/etc/jbr-apps-install.sh
    class main
    user root
    oneshot
    disabled

on property:sys.boot_completed=1
    start jbr-apps

service bootanim /system/bin/bootanimation""", M)
print("C44 applied")
