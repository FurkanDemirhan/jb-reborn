#!/usr/bin/env python3
"""A44 (aosp-art): installd reads the system property debug.jbr.dex2oat.filter (any compiler filter dex2oat knows: interpret-only, space, balanced, speed, everything) and uses it for /data apks
when set; used to bisect compiled-code bugs (small apps crash after their background compile, interpreted launch is fine: corpus art7/art8, traces trace2/trace3). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
if "jbr [A44]" in s:
    print("already")
else:
    old = "    struct stat jbr_st;   /* jbr [A24] */\n"
    assert old in s
    new = ('    char jbr_filter[PROPERTY_VALUE_MAX];   /* jbr [A44] */\n    property_get("debug.jbr.dex2oat.filter", jbr_filter, "");\n'
           '    if (jbr_filter[0] != 0 && strncmp(input_file_name, "/data/", 6) == 0) {\n'
           '        char fl[PROPERTY_VALUE_MAX + 24]; snprintf(fl, sizeof(fl), "--compiler-filter=%s", jbr_filter);\n'
           '        execl("/system/bin/dex2oat", "dex2oat", zip_arg, zloc, oat_arg, oloc, "--instruction-set=arm", fl, "--runtime-arg", "-Xms64m", "--runtime-arg", "-Xmx128m", "--runtime-arg", "-Xnorelocate", (char*) NULL);\n'
           '    }\n')
    open(p, "w", encoding="utf-8").write(s.replace(old, new + old, 1)); print("patched")
