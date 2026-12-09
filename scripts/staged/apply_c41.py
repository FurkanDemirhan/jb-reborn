#!/usr/bin/env python3
"""C41: AOSP 4.2.2 Provision sets only Global.DEVICE_PROVISIONED; SystemUI's quick settings (two-finger pull, grid button) are
gated by Secure.USER_SETUP_COMPLETE (PhoneStatusBar: `if (!mUserSetup) return;`), normally set by Google's SetupWizard -> QS never
opens on AOSP builds. Provision now sets it too. Existing installs: `adb shell settings put secure user_setup_complete 1`
(or wipe data). Apply when no build uses the tree; commit on jbr-dev in packages/apps/Provision."""
import os
p = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/packages/apps/Provision/src/com/android/provision/DefaultActivity.java"
s = open(p).read()
old = "        Settings.Global.putInt(getContentResolver(), Settings.Global.DEVICE_PROVISIONED, 1);\n"
new = old + "        // jbr [C41]: SystemUI quick settings require USER_SETUP_COMPLETE (set by SetupWizard on Google builds)\n        Settings.Secure.putInt(getContentResolver(), Settings.Secure.USER_SETUP_COMPLETE, 1);\n"
if "USER_SETUP_COMPLETE" in s: print("already applied")
else:
    assert old in s; open(p, "w").write(s.replace(old, new, 1)); print("C41 applied")
