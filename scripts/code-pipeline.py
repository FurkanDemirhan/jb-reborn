#!/usr/bin/env python3
"""code-pipeline: apply coding-subagent drafts to both trees, run the precheck (javac+doclava+native bits) and let the build-fixer role repair compile errors (<= N rounds).
  scripts/code-pipeline.py REPORT.json [REPORT.json ...] [--root aosp-4.2.2/frameworks/base] [--mirror aosp-art/frameworks/base] [--rounds 3] [--no-precheck] [--targets "core framework ..."]
Needs: docker/colima, no QEMU running (waits), the subagent config.  Output: status + where the logs are.  The orchestrator commits (git -C <project> commit) and runs the selftest/corpus afterwards."""
import argparse, os, re, subprocess, sys, time
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
S = [sys.executable, os.path.join(R, "scripts/subagent")]
ap = argparse.ArgumentParser(); ap.add_argument("reports", nargs="+"); ap.add_argument("--root", default="aosp-4.2.2/frameworks/base"); ap.add_argument("--mirror", default="aosp-art/frameworks/base")
ap.add_argument("--rounds", type=int, default=3); ap.add_argument("--no-precheck", action="store_true")
ap.add_argument("--targets", default="core out/target/common/docs/api-stubs-timestamp framework framework-compat SystemUI services bootanimation")
a = ap.parse_args()
def run(*c, **k): return subprocess.run(list(c), capture_output=True, text=True, cwd=R, **k)
for rep in a.reports:
    for root in (a.root, a.mirror): print(run(*S, "apply-drafts", rep, "--root", root).stdout.strip())
if a.no_precheck: sys.exit(0)
ERR = re.compile(r"^(?:\./)?(\S+\.(?:java|c|cpp|h)):(\d+): error:|^(\S+\.java):(\d+): error 110|error 110: ")
for rnd in range(1, a.rounds + 2):
    while subprocess.run(["pgrep", "-f", "qemu-system"], capture_output=True).stdout.strip():
        print("waiting for QEMU to finish (docker builds must not overlap QEMU) ..."); time.sleep(60)
    log = "/tmp/pipeline-precheck.log"
    cmd = "cd %s && JBR_SRC=$PWD/aosp-art JBR_OUT=jbr-out-art scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng JBR_JOBS=8 /work/scripts/jbr-make -k %s > %s 2>&1; echo $?" % (R, a.targets, log)
    rc = subprocess.run(["bash", "-c", cmd], capture_output=True, text=True).stdout.strip()
    errs = [l for l in open(log, errors="replace").read().split("\n") if re.search(r"error:|error 110|\*\*\* \[", l) and "WebResourceError" not in l]
    print("precheck round %d: exit %s, %d error line(s)" % (rnd, rc, len(errs)))
    if rc == "0" and not errs: print("PRECHECK OK"); sys.exit(0)
    if rnd > a.rounds: print("still failing after %d fix rounds; see %s" % (a.rounds, log)); sys.exit(2)
    files = []
    for l in errs:
        m = re.match(r"^(?:\./)?(\S+?\.(?:java|c|cpp|h)):\d+", l)
        if m and os.path.isfile(os.path.join(R, "aosp-art", m.group(1))) and m.group(1) not in files: files.append("aosp-art/" + m.group(1))
    if not files: print("no file in the errors; see", log); sys.exit(2)
    open("/tmp/pipeline-errors.txt", "w").write("\n".join(errs[:80]))
    out = os.path.join(R, "docs/subagents/reviews/%s-buildfix-r%d.json" % (time.strftime("%Y%m%d-%H%M%S"), rnd))
    j = run(*S, "run", "16", "--task", "Fix the compiler errors of the supplied precheck log with minimal corrective edits (root aosp-art; file paths in edits are relative to aosp-art, e.g. frameworks/base/core/java/android/os/Parcel.java).",
            "--files", *files[:12], "--log", "/tmp/pipeline-errors.txt", "--effort", "high", "--out", out, "--bg", "--facts", "The files shown are the CURRENT text of the aosp-art tree; edits from the reports %s were applied just before." % ", ".join(os.path.basename(x) for x in a.reports))
    jid = __import__("json").loads(j.stdout.strip().split("\n")[-1])["job_id"]; print("build-fixer job", jid)
    st = run(*S, "wait", jid, "--timeout", "3000").stdout
    if '"status": "done"' not in st: print("build-fixer failed:", st[-300:]); sys.exit(3)
    for root in ("aosp-art", "aosp-4.2.2"): print(run(*S, "apply-drafts", out, "--root", root).stdout.strip())
