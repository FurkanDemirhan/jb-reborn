#!/usr/bin/env python3
"""A21 (aosp-art): remove the A16 debug markers (verbose ART options, Log.i/ALOGI probes, atexit hook). Run once the boot path is stable. Idempotent."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
files = ["frameworks/base/core/jni/AndroidRuntime.cpp", "frameworks/base/core/java/com/android/internal/os/ZygoteInit.java",
         "frameworks/base/core/java/android/content/res/Resources.java", "frameworks/base/core/jni/android_util_AssetManager.cpp",
         "frameworks/base/core/jni/android_util_StringBlock.cpp", "frameworks/base/core/jni/android_util_XmlBlock.cpp",
         "frameworks/base/core/jni/android/graphics/Graphics.cpp", "frameworks/base/core/jni/android/graphics/BitmapFactory.cpp"]
for f in files:
    p = T + "/" + f; s = open(p, encoding="utf-8").read(); o = s
    s = s.replace('    opt.optionString = "-verbose:startup,threads";   // jbr [A16] debug\n    mOptions.add(opt);\n', "")
    s = s.replace("            int jbrSz = Debug.getGlobalAllocSize();\n", "")
    lines = [l for l in s.split("\n") if "jbr [A16" not in l and "jbrSz" not in l]
    s = "\n".join(lines)
    if s != o: open(p, "w", encoding="utf-8").write(s); print("stripped", f)
