#!/usr/bin/env python3
"""C63 (user reports via device agent).
1. Power menu "Reboot" (user request: missing in stock 4.2 AOSP). frameworks/base policy GlobalActions + framework string
   global_action_reboot ("Reboot"; English only, shortcut). Clean reboot via PowerManager.reboot(null) (ShutdownThread).
   Shown always (user decision, D-023); no other change to the menu.
2. Off-mode charging: Samsung's bootloader passes "lpcharge=1" (not androidboot.mode=charger) when a powered-off phone is plugged in;
   4.2 init booted full Android, where the board skips touchscreen/touchkey probing -> dead touch until reboot. system/core init now
   maps lpcharge=1 to ro.boot.mode=charger, so init runs only the "charger" trigger (class charger). The device rc must provide
   `service charger /charger` with `class charger` (device agent).
Apply when no build runs; commit on jbr-dev in frameworks/base and system/core."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def patch(rel, pairs, tag="jbr [C63]"):
    p = A + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:70], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("frameworks/base/core/res/res/values/strings.xml", [(
"""    <string name="global_action_power_off">Power off</string>""",
"""    <string name="global_action_power_off">Power off</string>
    <!-- jbr [C63]: power menu reboot item -->
    <string name="global_action_reboot">Reboot</string>""")])
patch("frameworks/base/core/res/res/values/symbols.xml", [(
"""  <java-symbol type="string" name="global_action_power_off" />""",
"""  <java-symbol type="string" name="global_action_power_off" />
  <java-symbol type="string" name="global_action_reboot" /><!-- jbr [C63] -->""")])
patch("frameworks/base/policy/src/com/android/internal/policy/impl/GlobalActions.java", [(
"""        // next: airplane mode
        mItems.add(mAirplaneModeOn);""",
"""        // jbr [C63]: reboot
        mItems.add(
            new SinglePressAction(
                    com.android.internal.R.drawable.ic_lock_power_off,
                    R.string.global_action_reboot) {

                public void onPress() {
                    new Thread("jbr-reboot") {
                        @Override public void run() {
                            ((android.os.PowerManager) mContext.getSystemService(Context.POWER_SERVICE)).reboot(null);
                        }
                    }.start();
                }

                public boolean showDuringKeyguard() {
                    return true;
                }

                public boolean showBeforeProvisioning() {
                    return true;
                }
            });

        // next: airplane mode
        mItems.add(mAirplaneModeOn);""")])
patch("system/core/init/init.c", [(
"""    if (!strcmp(name,"qemu")) {
        strlcpy(qemu, value, sizeof(qemu));
    } else if""",
"""    if (!strcmp(name,"qemu")) {
        strlcpy(qemu, value, sizeof(qemu));
    } else if (!strcmp(name, "lpcharge") && !strcmp(value, "1")) {
        /* jbr [C63]: Samsung bootloader's off-mode charging flag -> AOSP charger mode */
        property_set("ro.boot.mode", "charger");
    } else if""")])
