#!/bin/sh
# usage: selftest.sh NN   (waits for /tmp/flash.out to say flashed-and-booted, then runs the phone selftest)
N=$1; cd /Volumes/Android-Source || exit 1
. /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
while ! grep -q flashed-and-booted /tmp/flash.out 2>/dev/null; do sleep 20; done
idle=0
while [ $idle -lt 3 ]; do
  n=$(adb shell 'ps | grep dex2oat | grep -v grep | wc -l' 2>/dev/null | tr -d '\r ')
  if [ "$n" = "0" ]; then idle=$((idle+1)); else idle=0; fi
  sleep 60
done
python3 scripts/compat-selftest.py --phone --tag r$N > /tmp/st$N.out 2>&1
python3 - $N <<'P' | tee /tmp/st$N.done
import re, sys
n = sys.argv[1]
t = open('/Volumes/Android-Source/artifacts/selftest/run-r%s.txt' % n).read()
p = f = e = 0
for m in re.finditer(r'JBRTEST CLASS \S+ pass=(\d+) fail=(\d+) error=(\d+)', t): p += int(m.group(1)); f += int(m.group(2)); e += int(m.group(3))
print('selftest r%s: pass' % n, p, 'fail', f, 'error', e, 'crash', t.count('JBRTEST CRASH'))
for l in t.splitlines():
    if l.startswith('JBRTEST FAIL') or l.startswith('JBRTEST ERROR'): print(l[:200])
P
