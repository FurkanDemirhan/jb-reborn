#!/usr/bin/env python3
"""A55: boot log screen instead of the boot animation (user request 2026-12-08).  The `bootanim` service (started by SurfaceFlinger) draws the last
logcat lines (software, Skia) until service.bootanim.exit=1.  persist.jbr.bootlog=0 restores the stock animation; debug.sf.nobootanimation=1 still
shows nothing.  Applies to a tree: usage a55_bootlog.py [aosp-art|aosp-4.2.2].  Never run during a build.  Idempotent."""
import os, shutil, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
T = os.path.join(R, sys.argv[1] if len(sys.argv) > 1 else "aosp-art")
B = T + "/frameworks/base/cmds/bootanimation/"
shutil.copy(os.path.join(R, "scripts/art/fw/bootlog/BootLog.cpp"), B + "BootLog.cpp")
def rw(p, a, b):
    s = open(p).read()
    if b in s: return
    assert a in s, (p, a)
    open(p, "w").write(s.replace(a, b, 1)); print("patched", p.replace(T, ""))
rw(B + "Android.mk", "\tBootAnimation.cpp\n", "\tBootAnimation.cpp \\\n\tBootLog.cpp\n")
rw(B + "bootanimation_main.cpp", "using namespace android;\n", "using namespace android;\n\nnamespace android { int jbrRunBootLog(); }   // BootLog.cpp\n")
rw(B + "bootanimation_main.cpp", "    if (!noBootAnimation) {\n", '''    char bootlog[PROPERTY_VALUE_MAX];
    property_get("persist.jbr.bootlog", bootlog, "1");        // jbr: logcat on the screen instead of the animation
    if (!noBootAnimation && atoi(bootlog) && jbrRunBootLog() == 0) return 0;   // on any failure fall through to the stock animation
    if (!noBootAnimation) {
''')
rw(T + "/system/core/rootdir/init.rc", "service bootanim /system/bin/bootanimation\n    class main\n    user graphics\n    group graphics\n", "service bootanim /system/bin/bootanimation\n    class main\n    user graphics\n    group graphics log\n")
