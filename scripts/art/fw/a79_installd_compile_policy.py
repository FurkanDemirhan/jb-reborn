#!/usr/bin/env python3
"""A79 (aosp-art): replaces the A45 workaround (interpret-only for ALL /data apks). The compiled-code crash behind A45 is fixed (A78, invoke-super sharpening), so installd compiles /data apks with
`speed` (measured on ChatGPT: cold start to usable UI 24 s -> 12.5 s) unless the apk is larger than persist.jbr.aot.maxkb (default 131072 = 128 MB; huge apps stay interpret-only on the device and are
AOT-compiled on the host with scripts/perf/aot-install.sh).  debug.jbr.dex2oat.filter (A44) still overrides.  dex2oat gets -Xmx384m (A9 box, 1 GB RAM, nothing else runs at install time; on-device `speed` of the 60 MB ChatGPT = 264 s, RSS 250 MB).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
old = '''    if (strncmp(input_file_name, "/data/", 6) == 0) {   /* jbr [A45] all /data apks */
        execl("/system/bin/dex2oat", "dex2oat", zip_arg, zloc, oat_arg, oloc, "--instruction-set=arm", "--compiler-filter=interpret-only", "--runtime-arg", "-Xms64m", "--runtime-arg", "-Xmx128m", "--runtime-arg", "-Xnorelocate", (char*) NULL);
    }'''
new = '''    if (strncmp(input_file_name, "/data/", 6) == 0) {   /* jbr [A79] (was A45: interpret-only for everything) */
        char jbr_max[PROPERTY_VALUE_MAX];
        property_get("persist.jbr.aot.maxkb", jbr_max, "131072");
        const char* jbr_f = "--compiler-filter=speed";
        if (stat(input_file_name, &jbr_st) == 0 && (long) (jbr_st.st_size / 1024) > atol(jbr_max)) {
            jbr_f = "--compiler-filter=interpret-only";
        }
        execl("/system/bin/dex2oat", "dex2oat", zip_arg, zloc, oat_arg, oloc, "--instruction-set=arm", jbr_f, "--runtime-arg", "-Xms64m", "--runtime-arg", "-Xmx384m", "--runtime-arg", "-Xnorelocate", (char*) NULL);
    }'''
if "jbr [A79]" in s: print("already")
else:
    assert old in s
    open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
