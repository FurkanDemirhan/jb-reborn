#!/bin/bash
# time until a UI text is visible after a cold start: scripts/perf/ready.sh PKG/ACTIVITY 'regex' [RUNS=2]  (polls uiautomator dump)
C=$1; RE=$2; N=${3:-2}; P=${C%%/*}
adb shell "settings put global stay_on_while_plugged_in 3; settings put secure lockscreen.disabled 1; input keyevent KEYCODE_WAKEUP; input keyevent 82" >/dev/null 2>&1
for i in $(seq 1 $N); do
  adb shell "am force-stop $P" >/dev/null 2>&1; sleep 3
  S=$(python3 -c 'import time;print(time.time())')
  adb shell "am start -n $C" >/dev/null 2>&1
  while :; do
    T=$(python3 -c 'import time;print(time.time())')
    adb shell "rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; grep -c -E '$RE' /sdcard/ui.xml" 2>/dev/null | tr -d '\r' | grep -qv '^0$' && break
    python3 -c "import sys;sys.exit(0 if $T-$S<240 else 1)" || { echo "run $i: TIMEOUT >240s"; continue 2; }
  done
  E=$(python3 -c 'import time;print(time.time())'); CPU=$(adb shell "cat /proc/\$(pidof $P | cut -d' ' -f1)/stat" 2>/dev/null | tr -d '\r' | awk '{printf "%.1f", ($14+$15)/100}'); python3 -c "print('run $i: ready after %.1f s, cpu(user+sys) %s s' % ($E-$S, '$CPU'))"
  sleep 5
done
