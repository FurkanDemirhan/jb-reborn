#!/usr/bin/env python3
"""C78: opt-in "ADB over network" switch (Settings > JB-Reborn > Developer). Wireless ADB for 4.2.2 = the stock adbd TCP mode
(service.adb.tcp.port), which only AID_SHELL may set, so the app sets persist.sys.jbr_adb_tcp (system-writable) and the DEVICE
init.rc maps it (see docs/SHARED-NOTES, device-agent task) . The switch refuses to do anything unless ro.adb.secure=1: with the
current eng defaults (ro.adb.secure=0) a TCP adbd would be an unauthenticated (root, jbr_adbd) shell for the whole network.
packages/apps/Settings JbrSettings.java (copied from overlay/jbr-settings-src)."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
dst = R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java"
shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../overlay/jbr-settings-src/JbrSettings.java"), dst)
print("copied JbrSettings.java (C45+C50+C69+C73+C78)")
