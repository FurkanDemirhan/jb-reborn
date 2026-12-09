#!/usr/bin/env python3
"""A06 (ART framework port, tree aosp-art/): the build's `core` module becomes the Android 5.1 libcore.
- libcore/{dalvik,dom,json,luni,support,xml,libart,dex}/src/main: the 4.2.2 tree is renamed aside (src/main.4.2.2, not matched by the build's find) and the 5.1 tree is copied in;
  luni's URL.java uses the legacy libcore.net.http handlers and security.properties is the 4.2.2 provider list (legacy jsse/cert providers), see A05.
- libcore/JavaLibrary.mk: core_src_files += libart dex; the J1 D8 merge (Java 8 library) is dropped for now (default methods need the 7.1 runtime step, D-010);
  new module jbr-legacy-net (libcore/jbr-legacy-net, exported by a05_legacy_net.sh).
- libcore/Android.mk: NativeCode.mk (4.2.2 libjavacore) replaced by art-native.mk = prebuilt ART/ICU/libjavacore/libjbrnet/dex2oat from artifacts/art/arm (copied to libcore/art-prebuilt).
- system/core/rootdir/init.rc: BOOTCLASSPATH gets jbr-legacy-net.jar after core.jar.
Idempotent. JBR_ART = tree root."""
import os, shutil

T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
L5 = SRC + "/ref/android-5.1/libcore/"
OLD = SRC + "/aosp-4.2.2/libcore/luni/src/main/java/java/security/security.properties"
LC = T + "/libcore/"

if not os.path.exists(LC + ".jbr-a06"):
    for d in ("dalvik", "dom", "json", "luni", "support", "xml", "libart", "dex"):
        if not os.path.isdir(L5 + d + "/src/main"):
            continue
        dst = LC + d + "/src/main"
        if os.path.isdir(dst):
            os.rename(dst, dst + ".4.2.2")
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copytree(L5 + d + "/src/main", dst)
    u = LC + "luni/src/main/java/java/net/URL.java"
    s = open(u).read().replace("com.android.okhttp.Http", "libcore.net.http.Http")
    open(u, "w").write(s)
    shutil.copy(OLD, LC + "luni/src/main/java/java/security/security.properties")
    open(LC + ".jbr-a06", "w").write("5.1 trees in place\n")
    print("replaced libcore main trees with 5.1 (old ones kept as src/main.4.2.2)")
else:
    print("already: 5.1 trees")

jl = LC + "JavaLibrary.mk"
s = open(jl).read()
if "jbr [A06]" not in s:
    s = s.replace("core_src_files := $(call all-main-java-files-under,dalvik dom json luni support xml)",
                  "core_src_files := $(call all-main-java-files-under,dalvik dom json luni support xml libart dex)   # jbr [A06]: 5.1 libcore")
    a = s.index("# jbr [J1]: the Java 8 library")
    b = s.index("# Make the core-tests library.")
    s = s[:a] + """# jbr [A06]: the J1 Java 8 library merge is dropped on ART 5.1 (default methods need the 7.1 runtime step, D-010); legacy 4.2.2 TLS/HTTP stack:
include $(CLEAR_VARS)
LOCAL_SRC_FILES := $(call all-java-files-under,jbr-legacy-net/src/main/java)
LOCAL_NO_STANDARD_LIBRARIES := true
LOCAL_JAVA_LIBRARIES := core bouncycastle
LOCAL_JAVACFLAGS := $(local_javac_flags)
LOCAL_DX_FLAGS := --core-library
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE := jbr-legacy-net
include $(BUILD_JAVA_LIBRARY)

""" + s[b:]
    open(jl, "w").write(s)
    print("patched: JavaLibrary.mk")
else:
    print("already: JavaLibrary.mk")

am = LC + "Android.mk"
s = open(am).read()
if "art-native.mk" not in s:
    s = s.replace("include $(LOCAL_PATH)/NativeCode.mk", "include $(LOCAL_PATH)/art-native.mk   # jbr [A06]: prebuilt 5.1 natives + ART")
    open(am, "w").write(s)
    print("patched: libcore/Android.mk")

pre = LC + "art-prebuilt/"
os.makedirs(pre, exist_ok=True)
A = SRC + "/artifacts/art/"
files = {"libart.so": A + "arm/libart.so", "libart-compiler.so": A + "arm/libart-compiler.so", "libjavacore.so": A + "arm/libjavacore.so",
         "libjbrnet.so": A + "arm/libjbrnet.so", "libicuuc-jbr.so": A + "arm/libicuuc-jbr.so", "libicui18n-jbr.so": A + "arm/libicui18n-jbr.so",
         "icudt53l.dat": A + "arm/icudt53l.dat", "dex2oat": A + "arm/dex2oat"}
for n, p in files.items():
    if os.path.exists(p):
        shutil.copy(p, pre + n)
    else:
        print("MISSING prebuilt:", p)
open(LC + "art-native.mk", "w").write("""# jbr [A06]: ART 5.1 + libcore natives as prebuilts (built by scripts/art/*.sh from ref/android-5.1)
define jbr-art-prebuilt-lib
include $$(CLEAR_VARS)
LOCAL_MODULE := $(1)
LOCAL_MODULE_CLASS := SHARED_LIBRARIES
LOCAL_MODULE_SUFFIX := .so
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := art-prebuilt/$(1).so
include $$(BUILD_PREBUILT)
endef
$(foreach l,libart libart-compiler libjavacore libjbrnet libicuuc-jbr libicui18n-jbr,$(eval $(call jbr-art-prebuilt-lib,$(l))))

include $(CLEAR_VARS)
LOCAL_MODULE := dex2oat
LOCAL_MODULE_CLASS := EXECUTABLES
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := art-prebuilt/dex2oat
include $(BUILD_PREBUILT)

include $(CLEAR_VARS)
LOCAL_MODULE := icudt53l.dat
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_PATH := $(TARGET_OUT)/usr/icu
LOCAL_SRC_FILES := art-prebuilt/icudt53l.dat
include $(BUILD_PREBUILT)
""")
print("wrote art-native.mk + art-prebuilt/")

rc = T + "/system/core/rootdir/init.rc"
s = open(rc).read()
if "jbr-legacy-net" not in s:
    s = s.replace("/system/framework/core.jar:", "/system/framework/core.jar:/system/framework/jbr-legacy-net.jar:", 1)
    open(rc, "w").write(s)
    print("patched: init.rc BOOTCLASSPATH")
