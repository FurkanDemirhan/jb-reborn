#!/usr/bin/env python3
"""tz-refresh: regenerate bionic/libc/zoneinfo/{zoneinfo.dat,zoneinfo.idx,zoneinfo.version} from the current IANA tzdata.
Same steps as bionic/libc/tools/zoneinfo/generate (python2 + ftp), but offline-friendly: download https://data.iana.org/time-zones/tzdata-latest.tar.gz,
compile with the host `zic -b fat` (4.2.2 libcore reads the 32-bit TZif data only), pack with bionic's ZoneCompactor in the builder container.
usage: scripts/tz-refresh.py [--apply]"""
import os, re, shutil, subprocess, sys, tarfile, urllib.request
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W = os.path.join(R, "artifacts/scratch/tz"); shutil.rmtree(W, ignore_errors=True); os.makedirs(W)
BION = os.path.join(R, "aosp-4.2.2/bionic/libc")
tgz = os.path.join(W, "tzdata.tar.gz"); urllib.request.urlretrieve("https://data.iana.org/time-zones/tzdata-latest.tar.gz", tgz)
os.makedirs(os.path.join(W, "extracted")); tarfile.open(tgz).extractall(os.path.join(W, "extracted"))
version = open(os.path.join(W, "extracted/version")).read().strip() if os.path.exists(os.path.join(W, "extracted/version")) else "unknown"
print("tzdata version:", version)
regions = ["africa", "antarctica", "asia", "australasia", "backward", "etcetera", "europe", "northamerica", "southamerica"]
os.makedirs(os.path.join(W, "data"))
for r in [x for x in regions if x != "backward"] + ["backward"]:    # backward last: it holds Zone entries (PST8PDT, EST5EDT, ...) and links to the other zones
    subprocess.check_call(["zic", "-b", "fat", "-d", os.path.join(W, "data"), os.path.join(W, "extracted", r)])
links, zones = [], []
for r in regions:
    for line in open(os.path.join(W, "extracted", r), errors="replace"):
        f = line.split()
        if not f: continue
        if f[0] == "Link": links.append("%s %s %s\n" % (f[0], f[1], f[2])); zones.append(f[2])
        elif f[0] == "Zone": zones.append(f[1])
zones = sorted(set(zones))
missing = [z for z in zones if not os.path.exists(os.path.join(W, "data", z))]
print("zones: %d, links: %d, zones without a compiled file: %d %s" % (len(zones), len(links), len(missing), missing[:5]))
zones = [z for z in zones if z not in missing]
open(os.path.join(W, "setup"), "w").write("".join(links) + "".join(z + "\n" for z in zones))
shutil.copyfile(os.path.join(BION, "tools/zoneinfo/ZoneCompactor.java"), os.path.join(W, "ZoneCompactor.java"))
shutil.copyfile(os.path.join(BION, "tools/zoneinfo/ZoneInfo.java"), os.path.join(W, "ZoneInfo.java"))
subprocess.check_call(["docker", "run", "--rm", "--platform", "linux/amd64", "-v", W + ":/w", "jbr-builder", "sh", "-c",
                       "cd /w && javac -d . ZoneCompactor.java ZoneInfo.java 2>&1 | tail -3 && java ZoneCompactor setup data && ls -l zoneinfo.dat zoneinfo.idx"])
print("old: dat %d idx %d | new: dat %d idx %d" % (os.path.getsize(os.path.join(BION, "zoneinfo/zoneinfo.dat")), os.path.getsize(os.path.join(BION, "zoneinfo/zoneinfo.idx")),
      os.path.getsize(os.path.join(W, "zoneinfo.dat")), os.path.getsize(os.path.join(W, "zoneinfo.idx"))))
if "--apply" in sys.argv:
    for f in ("zoneinfo.dat", "zoneinfo.idx"): shutil.copyfile(os.path.join(W, f), os.path.join(BION, "zoneinfo", f))
    open(os.path.join(BION, "zoneinfo/zoneinfo.version"), "w").write(version + "\n"); print("applied tzdata", version)
