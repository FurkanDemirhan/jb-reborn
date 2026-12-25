#!/usr/bin/env python3
"""The places of the whole boot class path a type change cannot do (javac errors after A64.java's rewrite).
usage: hand-all.py COPY   (run by convert.sh with HAND=; a fix already there is skipped)"""
import re, sys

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
s = open(B + RS + "ScriptC.java").read()
s = re.sub(r"\n    /\*\* @hide \*/\n    protected ScriptC\(long id, RenderScript rs\) \{\n        super\(\(int\) id, rs\);\n    \}\n", "", s)
open(B + RS + "ScriptC.java", "w").write(s)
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
