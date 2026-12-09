#!/usr/bin/env python3
"""Turn the rom-bug verdicts of a test-triager report into code-drafter (role 11) jobs.  Usage: triage-to-drafts.py REPORT.json IDX[,IDX...] [--dry]
One job per verdict index (verdicts sharing the same rom_fix.file may be listed together as IDX+IDX).  The job gets the implementation file(s), the failing test file(s) as
context and the triage text; its edits are applied afterwards with `scripts/subagent apply-drafts REPORT --root aosp-art` (or --root overlay for overlay/ files)."""
import json, os, re, subprocess, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
rep = json.load(open(sys.argv[1])); dry = "--dry" in sys.argv
groups = [[int(i) for i in g.split("+")] for g in sys.argv[2].split(",")]
def resolve(f):
    for c in (f, "aosp-art/" + f):
        if os.path.isfile(os.path.join(R, c)): return c
    return None
for g in groups:
    vs = [rep["verdicts"][i] for i in g]
    files = []
    for v in vs:
        raw = (v.get("rom_fix") or {}).get("file") or ""
        for part in re.split(r"\s+and\s+|,\s*|\s+\(", raw):
            part = part.strip(" )")
            r = resolve(part) if part.endswith(".java") else None
            if not r and part.endswith(".java") and "/" not in part and files: r = resolve(os.path.join(os.path.dirname(files[-1]), part))   # "A.java and B.java" in one directory
            if not r and part.endswith(".java"):   # last resort: unique file of that name below aosp-art/libcore
                hit = subprocess.run(["find", "aosp-art/libcore/luni/src/main/java", "aosp-art/libcore/libart/src/main/java", "-name", os.path.basename(part)], cwd=R, capture_output=True, text=True).stdout.split()
                r = hit[0] if len(hit) == 1 else None
            if r and r not in files: files.append(r)
    if not files: print("no file for", g); continue
    tests = sorted({t.split(".")[0] for v in vs for t in v["tests"]})
    tfiles = ["tests/selftest/src/com/jbr/selftest/tests/%s.java" % t for t in tests if os.path.isfile(os.path.join(R, "tests/selftest/src/com/jbr/selftest/tests/%s.java" % t))]
    root = "aosp-art" if all(f.startswith("aosp-art/") for f in files) else None
    if root is None:
        root = "."   # edit paths are then relative to the repo root
    txt = "\n".join("- tests %s: %s\n  evidence: %s\n  fix idea (%s): %s" % (", ".join(v["tests"]), v["why"], v.get("evidence", ""), (v.get("rom_fix") or {}).get("risk"), (v.get("rom_fix") or {}).get("sketch")) for v in vs)
    task = ("Fix this ROM bug (a self-test of Android 10 behaviour fails). Edit ONLY the supplied implementation file(s) %s; the test file(s) %s are given as context and must not be changed. "
            "Make the smallest correct change, keep javac 7 dialect (CODING.md), no Java 8 API calls in libcore luni code. Verify the claim against the source first: if the implementation already behaves as Android 10 and the TEST is wrong, answer status 'no-change' with the reason.\n%s"
            % (", ".join(files), ", ".join(tfiles), txt))
    out = "docs/subagents/reviews/20261209-fix-%s.json" % "-".join(str(i) for i in g)
    cmd = ["python3", "scripts/subagent", "run", "11", "--bg", "--effort", "low", "--task", task, "--out", out,
           "--facts", "Edit paths are relative to the repository root /Volumes/Android-Source (e.g. aosp-art/libcore/luni/src/main/java/java/util/Collections.java). Edits are exact-match find/replace, find must occur exactly once. libcore compile sees only Java 6/7 APIs plus compile-only Java 8 stubs; no lambdas."]
    cmd += ["--files"] + files + tfiles
    print(g, files, "->", out)
    if not dry: print(subprocess.run(cmd, cwd=R, capture_output=True, text=True).stdout.strip())
