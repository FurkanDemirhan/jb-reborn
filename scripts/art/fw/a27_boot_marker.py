#!/usr/bin/env python3
"""A27 (aosp-art): ART's zygote writes /data/dalvik-cache/arm/.booting at every start and PRUNES the whole cache at the next start if it is still there. 5.1's AMS clears it through
installd.markBootComplete(); the 4.2.2 framework never does -> every reboot recompiled every app (ART4 round 4 finding, reproduced in QEMU: 'failed to open oat file ... No such file').
Fix in init.rc: remove the marker when sys.boot_completed=1. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/system/core/rootdir/init.rc"
s = open(p, encoding="utf-8").read()
if "jbr [A27]" in s:
    print("already")
else:
    s = s.rstrip("\n") + "\n\n# jbr [A27]: boot finished -> keep the ART compile cache (see scripts/art/fw/a27_boot_marker.py)\non property:sys.boot_completed=1\n    rm /data/dalvik-cache/arm/.booting\n"
    open(p, "w", encoding="utf-8").write(s); print("patched")
