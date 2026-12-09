#!/usr/bin/env python3
"""A45 (aosp-art): interpret-only (verify-only) for ALL /data apks, not just >3 MB. Compiled (Quick) code of small apps crashes (ContextThemeWrapper.getSystemService NPE, mBase null;
interpret-only runs clean on the same 5 apps: traces trace-interpret-only vs trace-balanced, 2026-12-07). Workaround until the compiled-code bug is root-caused; system apks keep the default filter.
Override per boot with debug.jbr.dex2oat.filter (A44). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
old = 'if (strncmp(input_file_name, "/data/", 6) == 0 && stat(input_file_name, &jbr_st) == 0 && jbr_st.st_size > 3 * 1024 * 1024) {   /* jbr [A26] */'
new = 'if (strncmp(input_file_name, "/data/", 6) == 0) {   /* jbr [A45] all /data apks */'
if "jbr [A45]" in s: print("already")
else:
    assert old in s
    open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
