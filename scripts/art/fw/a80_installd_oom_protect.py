#!/usr/bin/env python3
"""A80 (aosp-art, device agnostic): the dex2oat child of installd must not be killed by the low-memory killer while compiling a big app (first boot after a flash: 'background dex2oat failed status=0x0009' = SIGKILL for
the 60 MB ChatGPT, adj 0 is killable below the foreground minfree). jbr_drop_privs() runs as root before dropping to the app uid, so lower oom_adj there (negative = never selected by lmk).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
old = "static void jbr_drop_privs(uid_t uid)\n{\n"
new = ("static void jbr_drop_privs(uid_t uid)\n{\n"
       "    {   /* jbr [A80]: compile must not be a low-memory-killer victim */\n"
       "        int jfd = open(\"/proc/self/oom_adj\", O_WRONLY);\n"
       "        if (jfd >= 0) {\n            if (write(jfd, \"-8\", 2) < 0) { /* best effort */ }\n            close(jfd);\n        }\n    }\n")
if "jbr [A80]" in s: print("already")
else:
    assert old in s
    open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
