#!/usr/bin/env python3
"""C81 (scrcpy step 1, docs/spikes/SC1-scrcpy.md): scrcpy's server (v5.0.1, runs as-is on Dalvik: dex 035) dies first in
Workarounds.<clinit>: NoSuchFieldException ActivityThread.sCurrentActivityThread (field exists since 5.0; 4.2.2 only has the
sThreadLocal). Adds `static volatile ActivityThread sCurrentActivityThread` and makes currentActivityThread() prefer it, so a
shell-process ActivityThread created by reflection (scrcpy, other app_process tools) is found. Zero effect for normal apps
(field stays null). frameworks/base core/java/android/app/ActivityThread.java."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/core/java/android/app/ActivityThread.java"
s = open(p).read()
if "sCurrentActivityThread" in s:
    print("already: ActivityThread.java")
else:
    pairs = [
        ("    static final ThreadLocal<ActivityThread> sThreadLocal = new ThreadLocal<ActivityThread>();\n",
         "    static final ThreadLocal<ActivityThread> sThreadLocal = new ThreadLocal<ActivityThread>();\n"
         "    /** jbr [C81]: API 21 name; set by reflection from app_process tools (scrcpy). Null in normal processes. */\n"
         "    private static volatile ActivityThread sCurrentActivityThread;\n"),
        ("    public static ActivityThread currentActivityThread() {\n        return sThreadLocal.get();\n",
         "    public static ActivityThread currentActivityThread() {\n"
         "        ActivityThread t = sCurrentActivityThread;   // jbr [C81]\n"
         "        return t != null ? t : sThreadLocal.get();\n"),
    ]
    for o, n in pairs:
        assert s.count(o) == 1, o
        s = s.replace(o, n)
    open(p, "w").write(s)
    print("patched: ActivityThread.java")
