#!/usr/bin/env python3
"""Stands in for an install-time converter (test only): after `adb install`, replace the extracted copies in
/data/app-lib that a 16 KB kernel cannot take with convert-elf.py's output. The APK is not touched.
usage: push-converted.py ADB_SERIAL APK    (file name package_version.apk)"""
import importlib.util, os, subprocess, sys, tempfile, zipfile

spec = importlib.util.spec_from_file_location("convert_elf", os.path.join(os.path.dirname(os.path.abspath(__file__)), "convert-elf.py"))
ce = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ce)

serial, apk = sys.argv[1], sys.argv[2]
adb = lambda *a: subprocess.run(["adb", "-s", serial] + list(a), capture_output=True, timeout=120).stdout.decode().replace("\r", "")
pkg = os.path.basename(apk).rsplit("_", 1)[0]
dirs = adb("shell", "echo /data/app-lib/%s-*" % pkg).split()    # builtin: ls would colour its output
assert dirs and dirs[0].startswith("/data/app-lib/"), "no library directory for %s: %r" % (pkg, dirs)
z = zipfile.ZipFile(apk)
done = 0
with tempfile.TemporaryDirectory() as tmp:
    for n in z.namelist():
        if n.startswith("lib/arm64-v8a/") and n.endswith(".so"):
            b = z.read(n)
            if b[:5] == b"\x7fELF\x02" and ce.problem(b):
                f = os.path.join(tmp, os.path.basename(n))
                open(f, "wb").write(ce.convert(b))
                subprocess.run(["adb", "-s", serial, "push", f, dirs[0] + "/" + os.path.basename(n)], check=True,
                               capture_output=True, timeout=120)
                done += 1
print("%s: %d libraries converted" % (pkg, done))
