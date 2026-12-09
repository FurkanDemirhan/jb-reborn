#!/usr/bin/env python3
"""A03 (ART framework port, tree aosp-art/): Zygote moves from dalvik.system.Zygote (VM-internal native) to com.android.internal.os.Zygote (framework Java + JNI) in 5.0.
- core/java/com/android/internal/os/Zygote.java: Android 5.1 file (ZygoteHooks.preFork/postForkChild come from the 5.1 core / ART).
- core/jni/com_android_internal_os_Zygote.cpp: Android 5.1 file, minus processgroup (cgroups per uid, 5.0 kernel feature) and native bridge (no x86 emulation here);
  registered from AndroidRuntime.cpp, added to core/jni/Android.mk.
- ZygoteConnection/ZygoteInit/WrapperInit: use the new class (same package), forkAndSpecialize gets the three extra 5.x arguments as null, the debug-only fork mode is disabled.
Idempotent. JBR_ART = tree root."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
REF = SRC + "/ref/android-5.1/frameworks/base/core/"
FB = T + "/frameworks/base/core/"

def rw(path, pairs, marker=None):
    s = open(path, encoding="utf-8").read()
    if marker and marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) >= 1, (os.path.basename(path), old[:70])
        s = s.replace(old, new)
    open(path, "w", encoding="utf-8").write(s); print("patched:", os.path.basename(path))

# Java
dst = FB + "java/com/android/internal/os/Zygote.java"
if not os.path.exists(dst):
    open(dst, "w").write(open(REF + "java/com/android/internal/os/Zygote.java").read()); print("copied: Zygote.java (5.1)")
for f in ("ZygoteConnection", "ZygoteInit", "WrapperInit"):
    p = FB + "java/com/android/internal/os/%s.java" % f
    s = open(p, encoding="utf-8").read()
    if "import dalvik.system.Zygote;" in s:
        s = s.replace("import dalvik.system.Zygote;\n", ""); open(p, "w", encoding="utf-8").write(s); print("patched: %s.java (import)" % f)
rw(FB + "java/com/android/internal/os/ZygoteConnection.java", [(
    """                    parsedArgs.debugFlags, rlimits, parsedArgs.mountExternal, parsedArgs.seInfo,
                    parsedArgs.niceName);""",
    """                    parsedArgs.debugFlags, rlimits, parsedArgs.mountExternal, parsedArgs.seInfo,
                    parsedArgs.niceName, null, null, null);   // jbr [A03]: fdsToClose, instructionSet, appDataDir (5.x args)""")], "jbr [A03]")
rw(FB + "java/com/android/internal/os/ZygoteInit.java", [(
    "            pid = Zygote.fork();\n",
    "            pid = jbrForkUnsupported();   // jbr [A03]: the debug-only fork mode needs dalvik.system.Zygote.fork()\n"),
    ("    private static void runForkMode() throws MethodAndArgsCaller {",
     "    private static int jbrForkUnsupported() {\n        throw new UnsupportedOperationException(\"zygote fork mode is not supported on ART\");\n    }\n\n    private static void runForkMode() throws MethodAndArgsCaller {")], "jbrForkUnsupported")

# JNI
cpp = FB + "jni/com_android_internal_os_Zygote.cpp"
if not os.path.exists(cpp):
    s = open(REF + "jni/com_android_internal_os_Zygote.cpp").read()
    s = s.replace("#include <processgroup/processgroup.h>\n", "")
    s = s.replace("#include <sys/capability.h>", "#include <linux/capability.h>   // jbr [A03]: 4.2.2 bionic has no sys/capability.h")
    s = s.replace('#include "nativebridge/native_bridge.h"\n', "")
    a = s.index("    bool use_native_bridge = !is_system_server"); b = s.index("    if (!MountEmulatedStorage(")
    s = s[:a] + "    bool use_native_bridge = false;   // jbr [A03]: no native bridge\n    (void) dataDir;\n\n" + s[b:]
    a = s.index("    if (!is_system_server) {\n        int rc = createProcessGroup"); b = s.index("    SetGids(env, javaGids);")
    s = s[:a] + s[b:]
    a = s.index("    if (use_native_bridge) {\n      ScopedUtfChars isa_string(env, instructionSet);\n      ScopedUtfChars data_dir"); b = s.index("    int rc = setresgid(gid, gid, gid);")
    s = s[:a] + s[b:]
    s = "#define __STDC_CONSTANT_MACROS   // jbr [A03]: UINT64_C / PRIu64 in C++ with 4.2.2 bionic\n#define __STDC_FORMAT_MACROS\n" + s
    open(cpp, "w").write(s); print("copied: com_android_internal_os_Zygote.cpp (5.1, no processgroup/nativebridge)")
mk = FB + "jni/Android.mk"
rw(mk, [("\tcom_android_internal_os_ZygoteInit.cpp \\\n", "\tcom_android_internal_os_ZygoteInit.cpp \\\n\tcom_android_internal_os_Zygote.cpp \\\n")], "com_android_internal_os_Zygote.cpp")
ar = FB + "jni/AndroidRuntime.cpp"
rw(ar, [("extern int register_com_android_internal_os_ZygoteInit(JNIEnv* env);",
         "extern int register_com_android_internal_os_ZygoteInit(JNIEnv* env);\nextern int register_com_android_internal_os_Zygote(JNIEnv* env);   // jbr [A03]"),
        ("    REG_JNI(register_com_android_internal_os_ZygoteInit),",
         "    REG_JNI(register_com_android_internal_os_ZygoteInit),\n    REG_JNI(register_com_android_internal_os_Zygote),   // jbr [A03]")], "register_com_android_internal_os_Zygote(JNIEnv* env);   // jbr [A03]")

# services / policy: same move; SystemServer's safe-mode hint to dalvik.system.Zygote is a Dalvik-only static
for f, extra in (("services/java/com/android/server/am/ActivityManagerService.java", [("Zygote.systemInSafeMode == true", "false")]), ("services/java/com/android/server/SystemServer.java",
        [("            Zygote.systemInSafeMode = true;\n", "            // jbr [A03]: Zygote.systemInSafeMode was a Dalvik-only flag\n")])):
    p = T + "/frameworks/base/" + f
    s2 = open(p, encoding="utf-8").read()
    t = s2.replace("import dalvik.system.Zygote;", "import com.android.internal.os.Zygote;")
    for a, b in extra: t = t.replace(a, b)
    if t != s2: open(p, "w", encoding="utf-8").write(t); print("patched:", f)
