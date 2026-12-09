#!/usr/bin/env python3
"""A63 (aosp-art/libcore): small fixes found by the self-test suite 2026-12-09 for files that exist only in the aosp-art libcore (the ART-era luni/libart tree is not under git):
DirectByteBuffer hasArray()=false/array() throws (direct buffers expose no array), Signature.getProvider after getInstance, Locale no-NO-NY -> nn-NO, PriorityQueue(Comparator),
SSLParameters endpoint identification getter/setter, reflect.Parameter.toString for varargs/array types.  The change set is scripts/art/fw/a63/selftest-fixes.diff (unified diff, -p1 from the
aosp-art root); this script applies it when it is not applied yet (idempotent: a reverse dry run succeeding means it is already there)."""
import os, subprocess
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
d = os.path.join(os.path.dirname(os.path.abspath(__file__)), "a63", "selftest-fixes.diff")
if subprocess.run(["patch", "-p1", "-R", "--dry-run", "-s", "-d", T, "-i", d], capture_output=True).returncode == 0: print("already applied")
else:
    r = subprocess.run(["patch", "-p1", "-s", "-d", T, "-i", d], capture_output=True, text=True); print("applied" if r.returncode == 0 else "FAILED: " + r.stdout + r.stderr)
