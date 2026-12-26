#!/usr/bin/env python3
"""Boot a 32-bit image directory and run shell commands. usage: scripts/a64/tests/run32.py DIR 7|8 [cmd...]
7 = the harness kernel (scripts/qemu-run, protocol 7), 8 = the arm64 kernel (scripts/qemu64-run). KERNEL32=dir overrides the
harness kernel (QEMU_KERNEL). Without commands: binder_test, then three benchmark runs. Log: DIR/run.log."""
import os, sys
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
sys.path.insert(0, R + "/scripts")
import qemu_lib
d, proto = os.path.abspath(sys.argv[1]), sys.argv[2]
os.environ["QEMU_IMAGES"] = d
if proto == "8":
    os.environ["QEMU_RUN"] = R + "/scripts/qemu64-run"
elif os.environ.get("KERNEL32"):
    os.environ["QEMU_KERNEL"] = os.environ["KERNEL32"]
q = qemu_lib.Qemu()
try:
    if not q.wait_for(r"(?m)^1\s*$", timeout=1500, poll="getprop sys.boot_completed"):
        print(q.text[-6000:]); sys.exit("boot failed")
    print("booted after %d s" % (__import__("time").time() - q.t0))
    cmds = sys.argv[3:] or ["sleep 60", "su 0 binder_test", "su 0 binder_test bench", "su 0 binder_test bench", "su 0 binder_test bench",
                           "ps servicemanager", "service list | grep -c android", "logcat -d | grep -c -E 'FATAL|Fatal signal'",
                           "logcat -d | grep -i -E 'binder.*(fail|error)|BR_FAILED|Unknown|BAD COMMAND' | head -20"]
    for c in cmds:
        print("$ " + c)
        out = q.send(c, 5) if c == "su" else q.sh(c, 900)   # no end marker after su: it would run when su exits
        print("\n".join(l for l in out.split("\n")[1:] if "@@" not in l))
        sys.stdout.flush()
finally:
    q.stop(d + "/run.log")
