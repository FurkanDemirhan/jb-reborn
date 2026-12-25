#!/usr/bin/env python3
"""units.json (all target units) -> units-boot.json + files-boot.txt: what a software-rendering test image needs.
usage (in a container, cwd = tree with out/): boot-set.py WORK"""
import json, os, re, sys

work = sys.argv[1]
u = json.load(open(work + "/units.json"))
# replaced as a whole (bionic, dalvik VM), blocked by V8 (webkit), or developer tools and tests
SKIP = re.compile(r"^(libLLVM|libmcld|libbcc|libbcinfo|libwebcore|libchromium_net|libv8|libc(_|$)|libm$|libdl$|linker$|libstdc\+\+|libstlport|"
                  r"libgabi|libdvm|libdex$|dexopt|dexdump|dalvikvm|libdw$|libdwfl|libebl|libelf$|liboprofile|oprofile|opcontrol|perf$|"
                  r"netperf|netserver|tcpdump|strace|pngtest|skia_test|libctest|libgtest)|_test$")
json.dump({"cc": [x for x in u["cc"] if not SKIP.search(x["module"])], "java": u["java"]}, open(work + "/units-boot.json", "w"))
# Java on the boot class path and the system server (one javac run; apps have no pointer natives)
BOOT = ("core ext framework telephony-common mms-common android.policy services jbr-legacy-net framework-compat javax.obex "
        "com.android.vcard android-common guava jsr305 apache-xml").split()
files = dict.fromkeys(f for m in BOOT for f in u["java"].get("JAVA_LIBRARIES/" + m, []) if os.path.exists(f))
files = [f for f in files if not (f.startswith("libcore/") and "/android/util/Mutable" in f)]     # also in frameworks
open(work + "/files-boot.txt", "w").write("\n".join(files) + "\n")
print(len(u["cc"]), "native units,", len(files), "boot java files")
