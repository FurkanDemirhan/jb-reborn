#!/bin/bash
# GC statistics of one app over a fresh cold start + idle period: gcstats.sh PKG/ACTIVITY [SECONDS=60]
# prints: gc count, total pause ms, max pause ms, summed concurrent GC time (s), final heap
C=${1:-com.openai.chatgpt/.MainActivity}; T=${2:-60}; P=${C%%/*}
adb shell "am force-stop $P; sleep 2" >/dev/null 2>&1; adb logcat -c
adb shell "am start -n $C" >/dev/null 2>&1; sleep $T
PID=$(adb shell pidof $P | tr -d '\r' | cut -d' ' -f1)
adb logcat -d -v time | grep -E "I/art +\( *$PID\).*GC" | python3 -c "
import re,sys
n=0; pa=0.0; mx=0.0; tot=0.0; last=''
for l in sys.stdin:
    m=re.search(r'paused ([0-9.]+)(ms|s)(?: \+ ([0-9.]+)(ms|s))?.*total ([0-9.]+)(ms|s)', l)
    if not m: continue
    def ms(v,u): return float(v)*(1000 if u=='s' else 1)
    p=ms(m.group(1),m.group(2)); n+=1; pa+=p; mx=max(mx,p); tot+=ms(m.group(5),m.group(6)); last=re.search(r'(\d+MB/\d+MB)', l).group(1) if re.search(r'(\d+MB/\d+MB)', l) else last
print('GCs=%d  pause_total=%.0f ms  pause_max=%.0f ms  gc_time_total=%.1f s  heap_end=%s' % (n, pa, mx, tot/1000, last))
"
