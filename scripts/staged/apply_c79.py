#!/usr/bin/env python3
"""C79: opt-in memory overlay for development (user ask 2026-12-06: "Memory Overlay for the later stages of development, and to learn
when we should start memory optimizations"). SystemUI service JbrMemOverlay (overlay/jbr-systemui-src) added to SystemUIService's list;
switch in Settings > JB-Reborn > Developer > "Memory overlay" (Settings.System jbr_mem_overlay, default off, no reboot needed).
Shows free/available RAM, swap, LMK threshold, lowest avail in 5 min, low-memory count, top-3 PSS; logs 10 s CSV to
/data/data/com.android.systemui/files/jbr-mem.csv. Packages: frameworks/base/packages/SystemUI, packages/apps/Settings (copy of JbrSettings)."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
HERE = os.path.dirname(os.path.abspath(__file__))
SU = R + "/aosp-4.2.2/frameworks/base/packages/SystemUI/src/com/android/systemui/"
shutil.copy(HERE + "/../../overlay/jbr-systemui-src/JbrMemOverlay.java", SU + "JbrMemOverlay.java")
p = SU + "SystemUIService.java"
s = open(p).read()
if "JbrMemOverlay" in s:
    print("already: SystemUIService.java")
else:
    old = "            com.android.systemui.media.RingtonePlayer.class,\n"
    assert s.count(old) == 1
    s = s.replace(old, old + "            com.android.systemui.JbrMemOverlay.class,   // jbr [C79]\n")
    open(p, "w").write(s)
    print("patched: SystemUIService.java")
shutil.copy(HERE + "/../../overlay/jbr-settings-src/JbrSettings.java",
            R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java")
print("copied JbrSettings.java (+C79)")
