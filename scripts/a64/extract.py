#!/usr/bin/env python3
"""make -n showcommands log -> units.json: every target C/C++/asm compile command and Java source list.

Make the log (read-only tree, writes only /tmp/out in the container):
  docker run ... -v aosp-art:/work/src:ro jbr-builder bash -c 'cd /work/src; export OUT_DIR=/tmp/out; . /work/scripts/jbr-env;
    . build/envsetup.sh; lunch jbr_qemu_arm-eng; make -n -k systemimage showcommands > /work/a64/dryrun.log'
usage: extract.py dryrun.log units.json
"""
import json, re, shlex, sys

cc, java = {}, {}
for line in open(sys.argv[1], errors="replace"):
    if ("arm-linux-androideabi-g" in line or "/bin/clang" in line) and " -c " in line and "/target/product/" in line:
        w = shlex.split(line)
        start = next(i for i, x in enumerate(w) if re.search(r"arm-linux-androideabi-g|/bin/clang", x))
        w = w[start:]
        obj = w[w.index("-o") + 1]
        m = re.search(r"/obj/(\w+)/(.+?)_intermediates/", obj)
        if m and not m.group(2).endswith(".bc"):      # RenderScript bitcode is not native code
            cc[obj] = {"kind": m.group(1), "module": m.group(2), "src": w[-1].replace("/tmp/out/", "out/"),
                       "args": [a.replace("/tmp/out/", "out/") for a in w]}
    elif line.startswith("echo -n '") and "java-source-list" in line:
        files, _, dest = line[len("echo -n '"):].rpartition("' >> ")
        m = re.search(r"out/target/.*/obj/(\w+)/(.+?)_intermediates/", dest)
        if m:
            java.setdefault(m.group(1) + "/" + m.group(2), []).extend(f.replace("/tmp/out/", "out/") for f in files.split())
json.dump({"cc": list(cc.values()), "java": java}, open(sys.argv[2], "w"))
print(len(cc), "native units,", len(java), "java modules,", sum(map(len, java.values())), "java files")
