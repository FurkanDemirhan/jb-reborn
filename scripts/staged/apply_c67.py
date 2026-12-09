#!/usr/bin/env python3
"""C67: Wi-Fi hotspot (SoftAP) on the GT-I8200 (Marvell SD8787, sd8xxx driver). Hardware priority (user, 2026-12-06).
WifiStateMachine runs `softap fwreload wlan0 AP`; AOSP netd calls wifi_change_fw_path() with the board's AP firmware path,
which this board does not have (sd8787_uapsta.bin is one AP+STA image, WIFI_DRIVER_FW_PATH_* unset) -> ENOENT -> hotspot
stuck in SoftApStartingState. Stock Samsung netd skips the reload ("Softap fwReload - skip", read from stock /system/bin/netd);
we do the same under MRVL_HARDWARE. Apply when no build runs; commit on jbr-dev in system/netd."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
p = A + "system/netd/SoftapController.cpp"; s = open(p).read()
if "jbr [C67]" in s: print("already: system/netd/SoftapController.cpp")
else:
    old = """    iface = argv[2];

    if (strcmp(argv[3], "AP") == 0) {"""
    new = """    iface = argv[2];

#ifdef MRVL_HARDWARE
    // jbr [C67]: SD8787 runs one AP+STA firmware (sd8787_uapsta.bin); stock Samsung netd skips the reload too
    ALOGD("Softap fwReload - skip");
    return 0;
#endif

    if (strcmp(argv[3], "AP") == 0) {"""
    assert s.count(old) == 1; open(p, "w").write(s.replace(old, new)); print("patched: system/netd/SoftapController.cpp")
