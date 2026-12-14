#!/bin/bash
# cold-start timing on the phone: scripts/perf/coldstart.sh PKG/ACTIVITY [RUNS=3]; prints am start -W TotalTime (ms) per run (needs adb, phone awake)
C=${1:-com.openai.chatgpt/.MainActivity}; N=${2:-3}; P=${C%%/*}
adb shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1
for i in $(seq 1 $N); do
  adb shell "am force-stop $P; sleep 2; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null; true" >/dev/null 2>&1
  adb shell "am start -W -n $C" 2>&1 | tr -d '\r' | grep -E "ThisTime|TotalTime|Status" | tr '\n' ' '; echo
  sleep 12
done
