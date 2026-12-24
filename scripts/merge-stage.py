#!/usr/bin/env python3
"""usage: merge-stage.py [-n] NAME...   Copy artifacts/stage-sNAME/ over aosp-art, aosp-4.2.2 and the copies in overlay/ (-n: only show).
A file that differs between the two trees is based on aosp-art: its change is applied to aosp-4.2.2 with patch; stops if that does not fit."""
import os, shutil, subprocess, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
dry = '-n' in sys.argv; todo = []; patches = []
for name in [a for a in sys.argv[1:] if a != '-n']:
    base = os.path.join(R, 'artifacts/stage-s' + name); assert os.path.isdir(base), base
    for d, _, fs in os.walk(base):
        for f in fs:
            rel = os.path.relpath(os.path.join(d, f), base)
            if '/' not in rel: continue    # notes beside the tree
            a, b = (os.path.join(R, t, rel) for t in ('aosp-art', 'aosp-4.2.2'))
            same = os.path.exists(a) == os.path.exists(b) and (not os.path.exists(a) or open(a, 'rb').read() == open(b, 'rb').read())
            art = rel.startswith('libcore/')   # only the aosp-art libcore (ART, 5.1) is built; the other one is the old Dalvik library
            if not same and not art:
                assert os.path.exists(a) and os.path.exists(b), 'only in one tree: ' + rel
                diff = subprocess.run(['diff', '-u', a, os.path.join(base, rel)], capture_output=True).stdout
                cmd = ['patch', '-s', '-F0', '--no-backup-if-mismatch', b]
                if subprocess.run(cmd + ['--dry-run'], input=diff).returncode: sys.exit('change does not fit aosp-4.2.2: ' + rel)
                patches.append((cmd, diff))
            dst = ([a, b] if same and not art else [a]) + [p for p in (os.path.join(R, 'overlay', rel),) if os.path.exists(p)]
            todo.append((os.path.join(base, rel), dst)); print(('would copy ' if dry else 'copy ') + rel)
for cmd, diff in [] if dry else patches: subprocess.run(cmd, input=diff, check=True)
for src, dst in todo:
    for p in [] if dry else dst: os.makedirs(os.path.dirname(p), exist_ok=True); shutil.copyfile(src, p)
print(len(todo), 'files', '(dry)' if dry else 'copied', len(patches), 'patched in aosp-4.2.2')
