#!/usr/bin/env python3
"""Merge artifacts/stage-sNAME... in order into aosp-art, aosp-4.2.2 and overlay/. usage: merge-stages.py [-n] NAME...
Three-way (git merge-file) against each stage's .orig/, for both trees, so moved bases and files that differ between the trees are fine.
Nothing is written if any file conflicts."""
import os, shutil, subprocess, sys, tempfile
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))) + '/'
dry = '-n' in sys.argv; names = [a for a in sys.argv[1:] if a != '-n']
new = {}; bad = 0
def rd(p):
    if p in new: return new[p]
    return open(p, 'rb').read() if os.path.exists(p) else None
def merge(cur, base, mine):
    with tempfile.TemporaryDirectory() as d:
        for n, b in (('c', cur), ('b', base), ('m', mine)): open(d + '/' + n, 'wb').write(b)
        r = subprocess.run(['git', 'merge-file', '-p', 'c', 'b', 'm'], cwd=d, capture_output=True)
        return r.stdout, r.returncode
for n in names:
    S = R + 'artifacts/stage-s' + n + '/'
    for d, ds, fs in os.walk(S):
        if '.orig' in ds: ds.remove('.orig')
        for f in fs:
            rel = os.path.relpath(os.path.join(d, f), S); top = rel.split('/')[0]
            if '/' not in rel or top not in ('frameworks', 'packages', 'overlay', 'external', 'system', 'hardware', 'libcore', 'device', 'build', 'development'): continue
            mine = rd(S + rel); base = rd(S + '.orig/' + rel)
            for dst in ([R + rel] if top == 'overlay' else [R + 'aosp-art/' + rel, R + 'aosp-4.2.2/' + rel]):
                cur = rd(dst)
                if cur is None and base is not None: print('not in this tree:', dst[len(R):]); continue
                if cur is None or cur == base or base is None: out, c = mine, 0
                elif cur == mine: continue
                else: out, c = merge(cur, base, mine)
                if c and all(l in cur.split(b'\n') for l in set(mine.split(b'\n')) - set(base.split(b'\n'))):
                    print('already merged by hand:', dst[len(R):]); continue
                if c: bad += 1; print('CONFLICT', n, dst[len(R):], c)
                if base is None and cur is not None and cur != mine: print('replaced, no base:', dst[len(R):])
                new[dst] = out
if bad: sys.exit('%d conflicts, nothing written' % bad)
for p, b in ({} if dry else new).items():
    os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'wb').write(b)
print(len(new), 'files', '(dry)' if dry else 'written')
