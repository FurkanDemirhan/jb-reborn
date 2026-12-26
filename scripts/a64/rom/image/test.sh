export PATH=/sbin:/system/bin
b=/sbin/busybox
$b ifconfig eth0 10.0.2.15 netmask 255.255.255.0 up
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
  logcat -v brief -b main -b system > /data/logcat.txt & L1=$!
  $b touch /dev/go
  Z=$($b sed -n 's/.*androidboot.zsec=\([0-9]*\).*/\1/p' /proc/cmdline)
  $b sleep ${Z:-40}
  $b ps | $b grep -E "zygote|system_server|app_process|com\.|android\." | $b grep -v grep
  kill $L1
  $b grep -q "Displayed com.android.launcher" /data/logcat.txt && H=PASS || H=FAIL
  echo "HOME $H, crashes: $($b grep -c -E 'FATAL EXCEPTION|Fatal signal' /data/logcat.txt)"
  echo "== boot log"; $b grep -E "^[FE]/|a64|preload|Preload|System server|Entered|Exception|died|Boot|START |Displayed" /data/logcat.txt | $b grep -v -E "^E/dalvikvm-heap|Connector\(" | $b head -n 300
  $b grep -A40 -m2 -E "FATAL|Fatal signal|Check failed|JNI DETECTED|Runtime aborting" /data/logcat.txt
fi
echo "== log tail"; logcat -d -v brief -b main -b system | $b tail -n 30
[ $rc = 0 ] || $b dmesg | $b tail -30
echo A64DONE
$b poweroff -f
