#!/bin/bash
# NOTE: Android 4.2.2 `input swipe` has no duration argument, so the drag is instantaneous: the numbers below only describe the fling animation, not a sustained scroll. Treat as a smoke check only.
C=${1:-com.aurora.store/.ComposeActivity}; N=${2:-3}; P=${C%%/*}
adb shell "input keyevent KEYCODE_WAKEUP; input keyevent 82; input keyevent KEYCODE_HOME; am force-stop $P; am start -n $C" >/dev/null 2>&1; sleep 15
W=$(adb shell "dumpsys SurfaceFlinger --list" 2>/dev/null | tr -d '\r' | grep -F "$P" | head -1); [ -z "$W" ] && { echo "window of $P not found"; exit 1; }
for r in $(seq 1 $N); do
  adb shell "dumpsys SurfaceFlinger --latency '$W'" >/dev/null 2>&1
  (adb shell "input swipe 240 720 240 140 3000" >/dev/null 2>&1 &)
  sleep 2.6
  adb shell "dumpsys SurfaceFlinger --latency '$W'" 2>/dev/null | tr -d '\r' | python3 -c "
import sys
L=[l.split() for l in sys.stdin if len(l.split())==3]
t=[int(l[1]) for l in L if l[1].isdigit() and 0<int(l[1])<9e18]
if len(t)<5: print('  drag %d: no frame data (%d)'%($r,len(t))); sys.exit()
d=sorted((b-a)/1e6 for a,b in zip(t,t[1:]) if b>a)
span=(t[-1]-t[0])/1e9
print('  drag $r: frames=%d span=%.2fs fps=%.1f median=%.1fms p95=%.1fms janky(>33ms)=%.0f%%' % (len(t),span,len(t)/span,d[len(d)//2],d[int(len(d)*0.95)],100.0*sum(1 for x in d if x>33.4)/len(d)))
"
  sleep 2
  adb shell "input swipe 240 140 240 720 400" >/dev/null 2>&1
done
