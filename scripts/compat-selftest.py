#!/usr/bin/env python3
"""compat-selftest: run tests/selftest (thousands of small checks of the compat layer against Android 10 semantics) on the ROM itself.
  scripts/compat-selftest.py --qemu  [--classes A,B] [-v] [--tag NAME]    boot artifacts/qemu_art (needs no other QEMU running), run under app_process
  scripts/compat-selftest.py --phone [--classes A,B] [-v] [--tag NAME]    adb push + app_process on the connected phone
Build first:  scripts/refresh-fwclasses.sh && tests/selftest/build.sh      Results: artifacts/selftest/run-<tag>.txt  (+ summary on stdout; JBRTEST FAIL/ERROR lines are the findings)"""
import argparse, os, re, subprocess, sys, time
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ap = argparse.ArgumentParser(); g = ap.add_mutually_exclusive_group(required=True); g.add_argument("--qemu", action="store_true"); g.add_argument("--phone", action="store_true")
ap.add_argument("--classes", default=""); ap.add_argument("-v", action="store_true"); ap.add_argument("--tag", default=time.strftime("%Y%m%d-%H%M%S")); ap.add_argument("--timeout", type=int, default=900)
ap.add_argument("--rt", default="", help="extra runtime options, e.g. -Xint")
a = ap.parse_args()
JAR = os.path.join(R, "artifacts/selftest/jbrselftest.jar")
if not os.path.exists(JAR): sys.exit("build first: scripts/refresh-fwclasses.sh && tests/selftest/build.sh")
args = ("-v " if a.v else "") + " ".join(c for c in a.classes.split(",") if c)
out = ""
if a.phone:
    subprocess.run(["adb", "push", JAR, "/data/local/tmp/jbrselftest.jar"], check=True, capture_output=True)
    # same chunking + crash-resume as the QEMU path
    names = [c for c in a.classes.split(",") if c] or sorted(f[:-5] for f in os.listdir(os.path.join(R, "tests/selftest/src/com/jbr/selftest/tests")) if f.endswith("Tests.java"))
    skips = []
    for c0 in range(0, len(names), 20):
        todo = names[c0:c0 + 20]
        for rnd in range(40):
            cmd = "CLASSPATH=/data/local/tmp/jbrselftest.jar app_process %s /system/bin com.jbr.selftest.Main -v %s %s; echo SELFTEST_EXIT=$?" % (a.rt, " ".join("-skip=" + x for x in skips), " ".join(todo))
            # a hung test must not lose the output: keep what arrived, then skip it like a crash
            try: out_i = subprocess.run(["adb", "shell", cmd], capture_output=True, text=True, timeout=a.timeout).stdout.replace("\r", "")
            except subprocess.TimeoutExpired as e: out_i = (e.stdout or b"").decode(errors="replace").replace("\r", "") + "\nJBRTEST TIMEOUT after %ds\n" % a.timeout
            out += out_i + "\n"
            if re.search(r"SELFTEST_EXIT=0\b", out_i) or not todo: break
            done = set(re.findall(r"JBRTEST CLASS (\w+) pass=", out_i))
            runs = re.findall(r"JBRTEST RUN (\w+)\.(\w+)", out_i); res = set(re.findall(r"JBRTEST (?:PASS|FAIL|ERROR|SKIP) (\w+\.\w+)", out_i))
            last = [r for r in runs if "%s.%s" % r not in res]
            if not last: break
            skips.append("%s#%s" % last[-1]); out += "JBRTEST CRASH %s.%s: %s, test skipped\n" % (last[-1] + ("hung" if "JBRTEST TIMEOUT" in out_i else "native crash",))
            todo = [c for c in todo if c not in done]
    if not a.v: out = "\n".join(l for l in out.split("\n") if not l.startswith("JBRTEST PASS") and not l.startswith("JBRTEST RUN"))
else:
    disk = os.path.join(R, "artifacts/selftest/disk.img")
    import shutil   # SELFTEST_EXTRA=path1,path2: extra files (apks) put on the test disk next to the jar (/mnt/corpus/<basename>)
    for i, x in enumerate(filter(None, os.environ.get("SELFTEST_EXTRA", "").split(","))): shutil.copy(x, os.path.join(R, "artifacts/selftest/extra_%d" % i))
    subprocess.run(["docker", "run", "--rm", "--platform", "linux/amd64", "-v", R + "/artifacts/selftest:/o", "alpine", "sh", "-c",
                    "apk add -q dosfstools mtools sfdisk >/dev/null; rm -f /o/disk.img; truncate -s 40M /o/disk.img; echo 'start=2048, type=c' | sfdisk -q /o/disk.img; "
                    "mkfs.vfat -F 32 -n SELFTEST --offset 2048 /o/disk.img >/dev/null; mcopy -i /o/disk.img@@1M /o/jbrselftest.jar ::/" + "".join("; mcopy -i /o/disk.img@@1M /o/extra_%d ::/%s" % (i, os.path.basename(x)) for i, x in enumerate(filter(None, os.environ.get("SELFTEST_EXTRA", "").split(","))))], check=True, capture_output=True)
    os.environ["QEMU_IMAGES"] = os.path.join(R, "artifacts/qemu_art")
    os.environ["QEMU_DRIVES"] = "-drive file=%s,format=raw,if=none,id=corp,readonly=on -device virtio-blk-device,drive=corp" % disk
    sys.path.insert(0, os.path.join(R, "scripts")); import qemu_lib
    q = qemu_lib.Qemu()
    try:
        assert q.wait_for(r"(?m)^1\s*$", timeout=900, poll="getprop sys.boot_completed"), "boot failed"
        time.sleep(20)
        assert "jbrselftest.jar" in q.send("ls /mnt/corpus", 4), "test disk not mounted"
        # crash-resume: a native crash (exit != 0, last "JBRTEST RUN" line without a result) skips that test and continues with the classes not finished yet
        names = [c for c in a.classes.split(",") if c] or sorted(f[:-5] for f in os.listdir(os.path.join(R, "tests/selftest/src/com/jbr/selftest/tests")) if f.endswith("Tests.java"))
        skips, crashed = [], []
        # the serial console limits the length of a command line: run the classes in chunks of 20 names, resuming after native crashes inside a chunk
        for c0 in range(0, len(names), 20):
            todo = names[c0:c0 + 20]
            for rnd in range(40):
                out_i = q.run("CLASSPATH=/mnt/corpus/jbrselftest.jar app_process %s /system/bin com.jbr.selftest.Main -v %s %s; echo SELFTEST_EXIT=$?" % (a.rt, " ".join("-skip=" + x for x in skips), " ".join(todo)), r"SELFTEST_EXIT=\d+", a.timeout)
                out += out_i + "\n"
                if re.search(r"SELFTEST_EXIT=0\b", out_i) or not todo: break
                done = set(re.findall(r"JBRTEST CLASS (\w+) pass=", out_i))
                runs = re.findall(r"JBRTEST RUN (\w+)\.(\w+)", out_i); res = set(re.findall(r"JBRTEST (?:PASS|FAIL|ERROR|SKIP) (\w+\.\w+)", out_i))
                last = [r for r in runs if "%s.%s" % r not in res]
                if not last: break
                skips.append("%s#%s" % last[-1]); crashed.append("%s.%s" % last[-1]); out += "JBRTEST CRASH %s.%s: native crash, test skipped\n" % last[-1]
                todo = [c for c in todo if c not in done]
        if not a.v: out = "\n".join(l for l in out.split("\n") if not l.startswith("JBRTEST PASS") and not l.startswith("JBRTEST RUN"))
        if re.search(r"SELFTEST_EXIT=(?!0)\d+", out_i):   # crashed: keep the system log and tombstone head
            out += "\n=== LOGCAT ===\n" + q.send("logcat -d -v threadtime DEBUG:V libc:V art:F AndroidRuntime:V *:S", 25)
    finally:
        q.stop(os.path.join(R, "artifacts/selftest/serial-%s.log" % a.tag))
lines = [l for l in out.split("\n") if "JBRTEST" in l or "Exception" in l[:80] or "SELFTEST_EXIT" in l]
open(os.path.join(R, "artifacts/selftest/run-%s.txt" % a.tag), "w").write(out)
summ = [l for l in lines if "JBRTEST SUMMARY" in l]
bad = [l for l in lines if re.search(r"JBRTEST (FAIL|ERROR|CRASH)", l)]
print("\n".join(bad[:60])); print(summ[-1] if summ else "NO SUMMARY (crash?): " + "\n".join(lines[-10:]) if lines else "NO OUTPUT\n" + out[-600:])
print("full output: artifacts/selftest/run-%s.txt" % a.tag)
