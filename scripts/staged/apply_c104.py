#!/usr/bin/env python3
"""C104 (docs/04 AC85, PW1 P0): Switch cpu0 scaling_governor from boot-default
userspace@1248 MHz to dynamic scaling (interactive, with ondemand fallback) and
set 312000..1248000 kHz bounds in device/samsung/goldenve3g/rootdir/init.pxa988.rc.
Apply when no build runs; commit on jbr-dev in device/samsung/goldenve3g."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
TARGET = R + "/aosp-4.2.2/device/samsung/goldenve3g/rootdir/init.pxa988.rc"
MARKER = "jbr [C104]"

OLD = (
    "    chown system system /sys/power/sysoff\n"
    "    chmod 0660 /sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq"
)
NEW = (
    "    chown system system /sys/power/sysoff\n"
    "    chmod 0660 /sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq\n"
    "\n"
    "    # jbr [C104] (PW1 P0): avoid kernel boot default userspace@1248MHz\n"
    "    write /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor ondemand\n"
    "    write /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor interactive\n"
    "    write /sys/devices/system/cpu/cpu0/cpufreq/scaling_min_freq 312000\n"
    "    write /sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq 1248000"
)


def main():
    s = open(TARGET).read()
    if MARKER in s:
        print("already:", os.path.relpath(TARGET, R))
        return
    assert s.count(OLD) == 1, (os.path.relpath(TARGET, R), s.count(OLD))
    s = s.replace(OLD, NEW)
    open(TARGET, "w").write(s)
    print("patched:", os.path.relpath(TARGET, R))


if __name__ == "__main__":
    main()
