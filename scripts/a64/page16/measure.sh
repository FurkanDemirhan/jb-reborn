#!/bin/sh
# Host script: page size and memory of a running ROM VM (run-rom.sh with SECONDS_Z=150). usage: measure.sh PORT
s=127.0.0.1:$1; n=0
while [ $n -lt 90 ]; do adb connect $s >/dev/null 2>&1; [ "$(adb -s $s shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 2; n=$((n+1)); done
sleep 40
adb -s $s shell 'b=/sbin/busybox; $b uname -r; $b grep -m1 KernelPageSize /proc/self/smaps; $b grep -E "MemTotal|MemFree|MemAvailable" /proc/meminfo
for n in zygote system_server com.android.systemui com.android.launcher surfaceflinger; do p=$($b ps | $b grep " $n\$\|/$n\$\|{.*} $n" | $b grep -v grep | $b head -n1 | $b awk "{print \$1}")
[ -n "$p" ] || p=$($b pidof $n | $b awk "{print \$1}"); [ -n "$p" ] && echo "PSS $n $($b awk "/^Pss:/{s+=\$2} END{print s}" /proc/$p/smaps) kB"; done' | tr -d '\r'
adb disconnect $s >/dev/null 2>&1
