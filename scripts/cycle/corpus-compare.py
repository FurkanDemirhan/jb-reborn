#!/usr/bin/env python3
"""usage: corpus-compare.py NN [BASE=93]  -> clean count of corpus/run-artNN.json and regressions/fixes against run-artBASE.json
clean = install OK, launch ok, no fatal, app in the foreground. Known flaky: org.solovyev.android.calculator, org.mattvchandler.a2050, org.afhdownloader (network), app.organicmaps (slow first start)."""
import json, sys
def rows(f):
    x = json.load(open('/Volumes/Android-Source/corpus/run-%s.json' % f)); x = x.get('results', x) if isinstance(x, dict) else x
    return x if isinstance(x, dict) else {a['pkg']: a for a in x}
def ok(a): return a.get('install') in ('OK', True, 'ok') and a.get('launch') in ('ok', 'OK', True) and not a.get('fatal') in (True, 'True') and a.get('foreground', a.get('fg')) in (True, 'True')
n, b = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else '93'
a, c = rows('art' + n), rows('art' + b)
ca = {k for k in a if ok(a[k])}; cb = {k for k in c if ok(c[k])}
print(len(a), 'clean%s' % n, len(ca), 'clean%s' % b, len(cb)); print('REG', sorted(cb - ca)); print('FIX', sorted(ca - cb))
