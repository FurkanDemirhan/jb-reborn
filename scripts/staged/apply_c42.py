#!/usr/bin/env python3
"""C42 (device findings 2026-12-04): (1) Camera: CameraSettings.buildExposureCompensation indexed the 7-entry EV icon array with
3+i; the Marvell/Samsung HAL reports EV -4..+4 -> ArrayIndexOutOfBounds -> clamp to the array (edge icons for |EV|>3).
(2) fs_mgr: the forked e2fsck child did not exit when execlp failed and continued mounting in the child (EBUSY in the parent,
ro.crypto.state never set, late_start never started) -> _exit(-1). Apply when no build uses the tree; commit on jbr-dev in
packages/apps/Camera and system/core."""
import os
T = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def edit(rel, old, new, marker):
    p = T + rel; s = open(p).read()
    if marker in s: print("already:", rel); return
    assert old in s, (rel, old[:60]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)
edit("packages/apps/Camera/src/com/android/camera/CameraSettings.java",
     "            icons[maxValue - i] = iconIds.getResourceId(3 + i, 0);",
     "            // jbr [C42]: HALs may report |EV| > 3 (Marvell: -4..+4); the icon array covers -3..+3 -> clamp\n"
     "            icons[maxValue - i] = iconIds.getResourceId(Math.max(0, Math.min(iconIds.length() - 1, 3 + i)), 0);", "jbr [C42]")
edit("system/core/fs_mgr/fs_mgr.c",
     '            ERROR("Cannot run fs_mgr binary %s\\n", E2FSCK_BIN);\n',
     '            ERROR("Cannot run fs_mgr binary %s\\n", E2FSCK_BIN);\n            _exit(-1);   /* jbr [C42]: never return into fs_mgr_mount_all() in the child */\n', "jbr [C42]")
print("C42 applied")
