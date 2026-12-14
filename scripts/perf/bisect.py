#!/usr/bin/env python3
"""Delta-debug the compiled-code crash: bisect.py PREFIX_FILE_OUT  atoms...   Shrinks a list of include prefixes to a minimal crashing subset
(each trial = host AOT compile + push + start on the phone, scripts/perf/aot-trial.sh).  Atoms that crash alone are expanded by one more character and bisected again."""
import subprocess, sys, string, os
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../.."))
ALPHA = string.ascii_lowercase + string.digits
def crash(atoms):
    open(R + "/artifacts/aot/inc.txt", "w").write("\n".join(atoms) + "\n")
    out = subprocess.run([R + "/scripts/perf/aot-trial.sh", "artifacts/aot/inc.txt", "-", "balanced"], capture_output=True, text=True).stdout.strip()
    print("  trial %-60s -> %s" % (",".join(atoms)[:60], out), flush=True)
    return out == "CRASH"
def minimize(atoms):
    # classic ddmin-lite: halve while one half crashes alone
    while len(atoms) > 1:
        h = len(atoms) // 2; a, b = atoms[:h], atoms[h:]
        if crash(a): atoms = a
        elif crash(b): atoms = b
        else: break          # needs both halves (interaction)
    return atoms
def expand(prefix, depth):
    res = []
    cand = [prefix + c for c in ALPHA]
    atoms = minimize(cand)
    for a in atoms:
        if len(a) >= depth: res.append(a)
        elif crash([a]): res += expand(a, depth)
    return res
if __name__ == "__main__":
    depth = int(sys.argv[2]); found = []
    for p in sys.argv[3:]:
        found += expand(p, depth)
    print("CULPRIT PREFIXES:", found)
    open(sys.argv[1], "w").write("\n".join(found) + "\n")
