export PATH=/sbin:/system/bin
b=/sbin/busybox
$b sleep 4
echo "M2 prop ro.hardware=$($b cat /proc/cmdline | $b grep -o 'androidboot.hardware=[a-z]*') init.svc: $($b ps | $b grep -c -E 'servicemanager|surfaceflinger')"
$b ls -l /dev/binder /dev/graphics/fb0 /dev/__properties__ /dev/log
$b ps
# SurfaceFlinger wants uid graphics (1003) from a client without the permission service
$b su graphics -s /sbin/sh -c /system/bin/wintest
rc=$?; echo "M2 wintest rc=$rc"
for l in main system; do echo "== log $l"; $b timeout 2 $b cat /dev/log/$l | $b strings | $b tail -40; done
[ $rc = 0 ] || $b dmesg | $b tail -30
echo A64DONE
$b poweroff -f
