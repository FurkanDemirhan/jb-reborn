export PATH=/sbin:/system/bin
b=/sbin/busybox
$b sleep 4
echo "M2 prop ro.hardware=$($b cat /proc/cmdline | $b grep -o 'androidboot.hardware=[a-z]*') init.svc: $($b ps | $b grep -c -E 'servicemanager|surfaceflinger')"
$b ls -l /dev/binder /dev/graphics/fb0 /dev/__properties__ /dev/log
$b ps
# SurfaceFlinger wants uid graphics (1003) from a client without the permission service
$b su graphics -s /sbin/sh -c /system/bin/wintest
rc=$?; echo "M2 wintest rc=$rc"
if [ -f /art.sh ]; then
  . /art.sh
  if boot_image; then
    dalvikvm -Xnorelocate -Ximage:/system/framework/boot.art -cp /hello.jar Hello || rc=1
  else rc=1; fi
  echo "M3 rc=$rc"
fi
# M4: only with the framework in the image (image.sh); SECONDS_Z = how long zygote and system_server may run
if [ -f /zygote.sh ]; then
  $b cat /dev/log/main > /data/main.log & L1=$!
  $b cat /dev/log/system > /data/system.log & L2=$!
  $b touch /data/go
  $b sleep ${SECONDS_Z:-40}
  $b ps | $b grep -E "zygote|system_server|app_process|com\.|android\." | $b grep -v grep
  kill $L1 $L2
  for l in main system; do echo "== boot log $l"; $b strings /data/$l.log | $b grep -v "^ *at " | $b grep -B1 -A2 -E "preload|System server|Entered|FATAL|Exception|Error|error|died|avc|WindowManager|ActivityManager|PackageManager|Boot" | $b tail -n 120; done
  $b strings /data/main.log | $b grep -A25 -m3 -E "FATAL|Fatal signal|Check failed|JNI DETECTED"
fi
for l in main system; do echo "== log $l"; $b timeout 2 $b cat /dev/log/$l | $b strings | $b tail -40; done
[ $rc = 0 ] || $b dmesg | $b tail -30
echo A64DONE
$b poweroff -f
