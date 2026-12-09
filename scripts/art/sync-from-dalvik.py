#!/usr/bin/env python3
"""Bring Gemini's new commits (jbr-dev in aosp-4.2.2) into the ART tree aosp-art/ without touching the ART port edits.
For every project whose HEAD differs: git format-patch <art HEAD>..<dalvik HEAD>, then `git apply --3way` onto aosp-art's working tree (dirty is fine).
Rejects are left as *.rej / conflict markers and listed; then re-run the overlay (scripts/apply-overlay with JBR_SRC=aosp-art).
usage: scripts/art/sync-from-dalvik.py [--dry]"""
import os, subprocess, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../.."))
A, B = R + "/aosp-4.2.2/", R + "/aosp-art/"
dry = "--dry" in sys.argv
projects = open(A + ".repo/project.list").read().split() + ["device/samsung/goldenve3g", "vendor/samsung/goldenve3g"]
def git(d, *a): return subprocess.run(["git", "-C", d] + list(a), capture_output=True, text=True)
bad = []
for p in projects:
    if not os.path.exists(A + p + "/.git") or not os.path.isdir(B + p): continue
    ha, hb = git(A + p, "rev-parse", "HEAD").stdout.strip(), git(B + p, "rev-parse", "HEAD").stdout.strip()
    if ha == hb: continue
    if git(A + p, "cat-file", "-t", hb).stdout.strip() != "commit":
        print("SKIP (art HEAD unknown in dalvik repo):", p); bad.append(p); continue
    patch = git(A + p, "diff", "--binary", hb, ha).stdout
    n = git(A + p, "rev-list", "--count", hb + "..HEAD").stdout.strip()
    print("%s: %s commits" % (p, n))
    if dry: continue
    r = subprocess.run(["git", "-C", B + p, "apply", "--3way", "--whitespace=nowarn", "-"], input=patch, capture_output=True, text=True)
    if r.returncode: print("  CONFLICT/REJECT:", r.stderr.strip()[:400]); bad.append(p)
    else: print("  applied")
print("problems:", bad or "none")
