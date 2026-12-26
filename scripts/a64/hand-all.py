#!/usr/bin/env python3
"""The places of the whole boot class path a type change cannot do (javac errors after A64.java's rewrite).
usage: hand-all.py COPY   (run by convert.sh with HAND=; a fix already there is skipped)"""
import os, re, sys

B = sys.argv[1] + "/frameworks/base/"


def edit(path, *pairs):
    s = open(B + path).read()
    for old, new in pairs:
        if old in s:
            s = s.replace(old, new)
        else:
            assert new in s, (path, old)
    open(B + path, "w").write(s)


edit("core/java/android/database/CursorWindow.java",   # window -> pid map keyed by the native pointer
     ("import android.util.SparseIntArray;", "import android.util.LongSparseArray;\nimport android.util.SparseIntArray;"),
     ("SparseIntArray sWindowToPidMap = new SparseIntArray()", "LongSparseArray<Integer> sWindowToPidMap = new LongSparseArray<Integer>()"),
     ("Integer.toHexString(mWindowPtr)", "Long.toHexString(mWindowPtr)"))
edit("core/java/android/database/sqlite/SQLiteConnection.java",
     ("Integer.toHexString(mConnectionPtr)", "Long.toHexString(mConnectionPtr)"),
     ("Integer.toHexString(statement.mStatementPtr)", "Long.toHexString(statement.mStatementPtr)"))
edit("voip/java/android/net/rtp/AudioGroup.java",
     ("Map<AudioStream, Integer> mStreams", "Map<AudioStream, Long> mStreams"),
     ("new HashMap<AudioStream, Integer>()", "new HashMap<AudioStream, Long>()"),
     ("Integer id = mStreams.remove(stream)", "Long id = mStreams.remove(stream)"))
# RenderScript is left out of this image (32-bit bitcode): its ids stay in int[], narrowed only so that it compiles
RS = "graphics/java/android/renderscript/"
for name in "Allocation Element ProgramVertex Mesh ProgramFragment ProgramFragmentFixedFunction ProgramVertexFixedFunction ScriptGroup".split():
    p = B + RS + name + ".java"
    s = open(p).read()
    s = re.sub(r"(\b(?:i|ids|tmp|vtx|idx|kernels|src|dstk|dstf|types)\[[\w+]+\] = )((?:[\w.\[\]]+\.getID\(mRS\))|allocID);",
               r"\1(int) \2;", s)
    open(p, "w").write(s)
# a key's hashCode() mixes in its native pointer
p = sys.argv[1] + "/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/OpenSSLKey.java"
s = open(p).read()
open(p, "w").write(s.replace("hash = hash * 17 + ctx;", "hash = (int) (hash * 17 + ctx);"))
# binder hands the two Parcel pointers to Java as arguments (no field or table the converter could start from)
def fix(path, *pairs):
    p = sys.argv[1] + "/" + path
    s = open(p).read()
    for old, new in pairs:
        assert old in s or new in s, (path, old)
        s = s.replace(old, new)
    open(p, "w").write(s)


fix("frameworks/base/core/java/android/os/Binder.java",
    ("boolean execTransact(int code, int dataObj, int replyObj,", "boolean execTransact(int code, long dataObj, long replyObj,"))
fix("frameworks/base/core/jni/android_util_Binder.cpp",
    ('"execTransact", "(IIII)Z"', '"execTransact", "(IJJI)Z"'),
    ("code, (int32_t)&data, (int32_t)reply, flags)", "code, reinterpret_cast<jlong>(&data), reinterpret_cast<jlong>(reply), flags)"))
# handles read into a jint/int local before the cast (matches before and after cxx.py has renamed the getter)
for path, name in (("core/jni/android_os_MessageQueue", "intPtr"), ("core/jni/android_view_InputChannel", "intPtr"),
                   ("services/jni/com_android_server_input_InputApplicationHandle", "ptr"),
                   ("services/jni/com_android_server_input_InputWindowHandle", "ptr")):
    p = sys.argv[1] + "/frameworks/base/%s.cpp" % path
    s = open(p).read()
    s, _ = re.subn(r"\bj?int %s = env->Get" % name, "jlong %s = env->Get" % name, s)
    assert "jlong %s = env->Get" % name in s, path
    open(p, "w").write(s)
# a constructor looked up through GET_METHOD_ID (cxx.py only follows the plain "x = env->GetMethodID" form)
p = sys.argv[1] + "/frameworks/base/core/jni/android_view_KeyCharacterMap.cpp"
s = open(p).read()
s = s.replace('"<init>", "(I)V"', '"<init>", "(J)V"').replace("reinterpret_cast<jint>(map));", "jbr_jlong(map));")
assert '"<init>", "(J)V"' in s and "jbr_jlong(map));" in s
open(p, "w").write(s)
# Movie's constructor: the id is looked up through a class name the converter cannot resolve
p = sys.argv[1] + "/frameworks/base/core/jni/android/graphics/Movie.cpp"
s = open(p).read()
s = s.replace('"<init>", "(I)V"', '"<init>", "(J)V"').replace("static_cast<jint>(reinterpret_cast<uintptr_t>(moov)));", "jbr_jlong(moov));")
assert '"<init>", "(J)V"' in s and "jbr_jlong(moov));" in s
open(p, "w").write(s)


def sub(path, pattern, new, count):
    """regex edit that must match count times on a fresh copy"""
    p = sys.argv[1] + "/frameworks/base/" + path
    s = open(p).read()
    s, n = re.subn(pattern, new, s)
    assert n == count, (path, pattern, n, count)
    open(p, "w").write(s)


# public signatures the converter widened by type flow (apicheck.py fails on any other): back to int
sub("graphics/java/android/graphics/SurfaceTexture.java", r"public SurfaceTexture\(long texName", "public SurfaceTexture(int texName", 2)
sub("opengl/java/android/opengl/EGL14.java", r"long (display_id\b|buffer,)", r"int \1", 2)
sub("graphics/java/android/renderscript/ScriptC.java", r"protected ScriptC\(long id, RenderScript rs\) \{\n        super\(id, rs\);",
    "protected ScriptC(int id, RenderScript rs) {\n        super(id, rs);", 1)
sub("graphics/java/android/renderscript/FieldPacker.java", r"public void addI32\(long v\) \{",
    "/** @hide */\n    public void addI32(long v) {\n        addI32((int) v);\n    }\n\n    public void addI32(int v) {", 1)
sub("core/java/android/os/Parcel.java", r"(\n    /\*\*(?:(?!\*/).)*?\*/)?(\s*static protected final Parcel obtain\()long ",
    r"\n    /** @hide */\n    static protected final Parcel obtain(int obj) {\n        return obtain((long) obj);\n    }\n\1\2long ", 1)
# NativeActivity: two natives whose C++ definition does not match their Java signature, so the converter skipped them
sub("core/jni/android_app_NativeActivity.cpp", r"(on(?:SurfaceRedrawNeeded|SurfaceDestroyed)_native\(JNIEnv\* env, jobject clazz, )jint handle", r"\1jlong handle", 2)
# Camera looks its fields up through a table the converter does not follow
sub("core/java/android/hardware/Camera.java", r"private int mNativeContext;", "private long mNativeContext;", 1)
CAM = "core/jni/android_hardware_Camera.cpp"
sub(CAM, r'("mNativeContext",\s*|ANDROID_VIEW_SURFACE_JNI_ID, |ANDROID_GRAPHICS_SURFACETEXTURE_JNI_ID, )"I"', r'\1"J"', 3)
sub(CAM, r"GetIntField\(\s*(\w+), fields\.(context|surface|surfaceTexture)\b", r"GetLongField(\1, fields.\2", 5)
sub(CAM, r"SetIntField\(thiz, fields\.context, (\(int\)context\.get\(\)|0)\)",
    lambda m: "SetLongField(thiz, fields.context, %s)" % ("0" if m.group(1) == "0" else "(jlong) (uintptr_t) context.get()"), 2)
# TextureView reaches handle fields through its own GET_INT/SET_INT macros
TV = "core/jni/android_view_TextureView.cpp"
sub(TV, r"SET_INT\((\w+), gTextureViewClassInfo\.nativeWindow, jint\(window\.get\(\)\)\)",
    r"env->SetLongField(\1, gTextureViewClassInfo.nativeWindow, (jlong) (uintptr_t) window.get())", 1)
sub(TV, r"SET_INT\((\w+), gTextureViewClassInfo\.nativeWindow, 0\)", r"env->SetLongField(\1, gTextureViewClassInfo.nativeWindow, 0)", 1)
sub(TV, r"GET_INT\((\w+), (gTextureViewClassInfo\.nativeWindow|gCanvasClassInfo\.nativeCanvas)\)", r"env->GetLongField(\1, \2)", 3)
sub("core/jni/android_os_MemoryFile.cpp", r"jint result = \(jint\)mmap\(", "jlong result = (jlong) (uintptr_t) mmap(", 1)
# EGL14 wrappers: EGLObjectHandle already holds a long (our API 26 getNativeHandle()), the JNI and the subclasses did not
for name in ("Context", "Display", "Surface", "Config"):
    sub("opengl/java/android/opengl/EGL%s.java" % name, r"private EGL%s\(int handle\)" % name, "private EGL%s(long handle)" % name, 1)
    s = open(B + "opengl/java/android/opengl/EGL%s.java" % name).read()
    open(B + "opengl/java/android/opengl/EGL%s.java" % name, "w").write(
        s.replace("getHandle() == that.getHandle()", "getNativeHandle() == that.getNativeHandle()"))
EGL = "core/jni/android_opengl_EGL14.cpp"
sub(EGL, r'"getHandle", "\(\)I"', '"getNativeHandle", "()J"', 4)
sub(EGL, r'"<init>", "\(I\)V"', '"<init>", "(J)V"', 4)
sub(EGL, r"\(jint\)(EGL_NO_\w+|handle)\b", r"(jlong) (uintptr_t) \1", 4)
sub(EGL, r"\(_env->CallIntMethod\(obj, mid\)\)", "(_env->CallLongMethod(obj, mid))", 1)
# no netd in this image: create() would wait for its socket for ever (property off by default: unchanged behaviour)
sub("services/java/com/android/server/NetworkManagementService.java", r"connectedSignal\.await\(\);",
    'if (!"0".equals(android.os.SystemProperties.get("system_init.startnetd"))) connectedSignal.await();', 1)
# RenderScript (left out): a texture name read back as long, the public SurfaceTexture(int) stays
sub("graphics/java/android/renderscript/Allocation.java", r"new SurfaceTexture\(id\);", "new SurfaceTexture((int) id);", 1)
# our EGL15 backport builds the two wrappers that were int in 4.2.2
EGL15 = "core/jni/android_opengl_EGL15.cpp"
sub(EGL15, r'(egl(display|surface)Constructor = _env->GetMethodID\(egl\2Class, "<init>", )"\(I\)V"', r'\1"(J)V"', 2)
sub(EGL15, r"static_cast<jint>\(reinterpret_cast<uintptr_t>\(handle\)\)\);", "static_cast<jlong>(reinterpret_cast<uintptr_t>(handle)));", 1)
# no battery in the VM: level 0 and unplugged would request a shutdown as soon as the system is up
sub("services/java/com/android/server/BatteryService.java", r"if \(mBatteryLevel == 0 && !isPoweredLocked\(",
    'if (mBatteryLevel == 0 && !"1".equals(android.os.SystemProperties.get("ro.kernel.qemu")) && !isPoweredLocked(', 1)
# bouncycastle's digests call the legacy NativeCrypto. The build renames the package (jarjar) after javac, which this chain
# does not, so the one file is written into the copy already renamed and added to the "after" compile.
BC = "external/bouncycastle/bcprov/src/main/java/org/bouncycastle/crypto/digests/OpenSSLDigest.java"
s = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../aosp-art", BC)).read()
s = re.sub(r"\borg\.bouncycastle\b", "com.android.org.bouncycastle", s)
s, n = re.subn(r"\bint (evp_md\b|ctx;|getCtx\(|EVP_MD =)", r"long \1", s)
assert n >= 8, n
os.makedirs(os.path.dirname(sys.argv[1] + "/" + BC), exist_ok=True)
open(sys.argv[1] + "/" + BC, "w").write(s)
files = sys.argv[1] + "/../files-boot.txt"
s = open(files).read()
if BC not in s:
    open(files, "a").write(BC + "\n")
# NativeCrypto's callers got jlong, the three helpers they go through still took int (an implicit narrowing nothing warns about)
NC = "libcore/luni/src/main.4.2.2/native/org_apache_harmony_xnet_provider_jsse_NativeCrypto.cpp"
fix(NC, *[("static %s* to_%s(JNIEnv* env, int " % (t, t), "static %s* to_%s(JNIEnv* env, jlong " % (t, t)) for t in ("SSL_CTX", "SSL", "SSL_SESSION")])
# found by truncation.py (-Wconversion): the shared RSA helper behind the four converted RSA natives still took int
fix(NC, ("jbyteArray toJavaBytes, jint pkeyRef, jint padding) {\n    EVP_PKEY", "jbyteArray toJavaBytes, jlong pkeyRef, jint padding) {\n    EVP_PKEY"))
# no netd in the VM: NsdService.create waits for its mdns socket for ever
sub("services/java/com/android/server/NsdService.java", r"service\.mNativeDaemonConnected\.await\(\);",
    'if (!"1".equals(android.os.SystemProperties.get("ro.kernel.qemu"))) service.mNativeDaemonConnected.await();', 1)
# no vold: MountService's callers (SystemServer's ASEC wait, SystemUI's USB question) would wait for it for ever. The service
# stays: Environment asks it for the storage state.
sub("services/java/com/android/server/MountService.java", r"private void waitForLatch\(CountDownLatch latch\) \{\n",
    'private void waitForLatch(CountDownLatch latch) {\n        if ("1".equals(android.os.SystemProperties.get("ro.kernel.qemu"))) return;\n', 1)
# ... and no vold ever reports the card: say "mounted" at once (image.sh makes the directory), or getExternalFilesDir is null in every app
sub("services/java/com/android/server/MountService.java", r"if \(volume\.isEmulated\(\)\) \{(?=\s+updatePublicVolumeState\(volume, Environment\.MEDIA_MOUNTED\);)",
    'if (volume.isEmulated() || "1".equals(android.os.SystemProperties.get("ro.kernel.qemu"))) {', 1)
# every app initialises RenderScript's disk cache at start, and RenderScript (32-bit bitcode) is not in this image
sub("core/java/android/app/ActivityThread.java", r"RenderScript\.setupDiskCache\(cacheDir\);",
    'if (!"1".equals(SystemProperties.get("ro.kernel.qemu"))) RenderScript.setupDiskCache(cacheDir);', 1)
