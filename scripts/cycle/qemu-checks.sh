#!/bin/sh
# usage: qemu-checks.sh NN   (after qemu-corpus.sh NN finished: no phone needed)
# Rebuilds the selftest jar against the NN jars and runs the compat selftest in QEMU (needs no other QEMU running). Result: artifacts/selftest/run-qNN.txt, totals in /tmp/stqNN.done
N=$1; cd /Volumes/Android-Source || exit 1
while [ ! -e /tmp/c$N.done ] && [ ! -e /tmp/q$N.bad ]; do sleep 60; done
[ -e /tmp/q$N.bad ] && { echo "corpus failed"; exit 1; }
sh scripts/refresh-fwclasses.sh > /tmp/refresh-q$N.log 2>&1 && tests/selftest/build.sh > /tmp/selftest-build-q$N.log 2>&1 || { echo "selftest build failed"; exit 1; }
python3 scripts/compat-selftest.py --qemu --tag q$N > /tmp/stq$N.out 2>&1
python3 - $N <<'P' | tee /tmp/stq$N.done
import re, sys
n = sys.argv[1]
t = open('/Volumes/Android-Source/artifacts/selftest/run-q%s.txt' % n).read()
p = f = e = 0
for m in re.finditer(r'JBRTEST CLASS \S+ pass=(\d+) fail=(\d+) error=(\d+)', t): p += int(m.group(1)); f += int(m.group(2)); e += int(m.group(3))
print('selftest QEMU q%s: pass' % n, p, 'fail', f, 'error', e, 'crash', t.count('JBRTEST CRASH'))
for l in t.splitlines():
    if l.startswith('JBRTEST FAIL') or l.startswith('JBRTEST ERROR'): print(l[:200])
P
