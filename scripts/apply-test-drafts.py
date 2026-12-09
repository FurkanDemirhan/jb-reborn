#!/usr/bin/env python3
"""apply every finished test-writer job (once) into tests/selftest/src and report the size; then: tests/selftest/build.sh && scripts/compat-selftest.py --phone"""
import importlib.machinery, importlib.util, json, os, subprocess, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
l = importlib.machinery.SourceFileLoader("sub", R + "/scripts/subagent"); m = importlib.util.module_from_spec(importlib.util.spec_from_loader("sub", l)); l.exec_module(m)
n = 0
for j in m.jobs_list(200):
    if j.get("role") != "test-writer" or j.get("status") != "done" or j.get("applied"): continue
    print(subprocess.run([sys.executable, R + "/scripts/subagent", "apply-drafts", j["out"], "--root", "tests/selftest/src"], capture_output=True, text=True).stdout.strip())
    m.job_set(j["id"], applied=True); n += 1
tot = 0; files = 0
for dp, _, fs in os.walk(R + "/tests/selftest/src"):
    for f in fs:
        if f.endswith(".java"): files += 1; tot += sum(1 for _ in open(os.path.join(dp, f), errors="replace"))
print("applied %d job(s); tests/selftest/src: %d files, %d lines" % (n, files, tot))
