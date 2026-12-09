#!/usr/bin/env python3
"""A11 (ART framework port, tree aosp-art/): the Doclava-generated API stubs (android_stubs_current, used by every LOCAL_SDK_VERSION app) fail to compile from the 5.1 core
(sun.reflect.CallerSensitive on java.lang.Class, name clashes in String/Enum). The app-visible API is still the 4.2.2+compat one, so the stubs jar of the Dalvik build
(artifacts/art/android_stubs_current.jar, copied from jbr-out-device) replaces the compile step: a later rule in libcore/art-native.mk overrides the recipe of classes.jar."""
import os, shutil
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
shutil.copy(SRC + "/artifacts/art/android_stubs_current.jar", T + "/libcore/art-prebuilt/android_stubs_current.jar")
p = T + "/libcore/art-native.mk"
s = open(p).read()
if "android_stubs_current" not in s:
    s += """
# jbr [A11]: prebuilt API stubs (see scripts/art/fw/a11_stubs.py)
jbr_stubs_dir := $(call intermediates-dir-for,JAVA_LIBRARIES,android_stubs_current,,COMMON)
$(jbr_stubs_dir)/classes.jar: $(LOCAL_PATH)/art-prebuilt/android_stubs_current.jar
	@echo "prebuilt stubs: android_stubs_current"
	$(hide) mkdir -p $(dir $@) && cp $< $@
"""
    open(p, "w").write(s)
    print("patched: art-native.mk")
else:
    print("already")
