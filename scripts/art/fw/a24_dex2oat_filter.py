#!/usr/bin/env python3
"""A24 (aosp-art): installd compiles big apks with --compiler-filter=interpret-only (verify only). Full 'speed' compile of a 6+ MB apk (MicroG, LibreTube) took >60 s and
~250 MB RSS on the phone, blocking PackageManager long enough for the Watchdog to kill system_server (ART4 test 2026-12-07). Apks <= 3 MB keep the default filter. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
if "jbr [A24]" in s:
    print("already")
else:
    old = '    execl("/system/bin/dex2oat", "dex2oat", zip_arg, zloc, oat_arg, oloc, "--instruction-set=arm",'
    new = ('    struct stat jbr_st;   /* jbr [A24] */\n    if (stat(input_file_name, &jbr_st) == 0 && jbr_st.st_size > 3 * 1024 * 1024) {\n'
           '        execl("/system/bin/dex2oat", "dex2oat", zip_arg, zloc, oat_arg, oloc, "--instruction-set=arm", "--compiler-filter=interpret-only", "--runtime-arg", "-Xms64m", "--runtime-arg", "-Xmx128m", "--runtime-arg", "-Xnorelocate", (char*) NULL);\n    }\n' + old)
    assert old in s
    open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
