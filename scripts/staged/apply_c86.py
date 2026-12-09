#!/usr/bin/env python3
"""C86: store-client SDK_INT spoof default 29 -> 27 (device agent, C80/C85 test 2026-12-06): at 29 F-Droid's IconActivity stays blank white
(it takes API 30-style window-metrics paths: NoSuchFieldException windowConfiguration), at 27 the full UI renders and installs work.
27 still lets the client list apps with minSdk <= 27. Raise it again when the API 28-29 window/display surface is complete.
frameworks/base ActivityThread.java (jbrStoreSdkOverride default)."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/core/java/android/app/ActivityThread.java"
s = open(p).read()
old = 'getInt("persist.jbr.store_sdk_level", 29)'
if old in s:
    s = s.replace(old, 'getInt("persist.jbr.store_sdk_level", 27)')
    open(p, "w").write(s); print("patched: default level 27")
else:
    print("already (or C80 not applied)")
