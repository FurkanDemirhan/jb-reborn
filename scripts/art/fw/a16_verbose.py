#!/usr/bin/env python3
"""A16 (aosp-art): debug aid, ART -verbose:startup,threads,jni via env-free option (remove once the zygote boots). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/core/jni/AndroidRuntime.cpp"
s = open(p, encoding="utf-8").read()
a = '    opt.optionString = "-Xnorelocate";   // jbr [A04]'
if "jbr [A16]" in s:
    print("already")
else:
    s = s.replace(a, '    opt.optionString = "-verbose:startup,threads";   // jbr [A16] debug\n    mOptions.add(opt);\n' + a, 1)
    open(p, "w", encoding="utf-8").write(s); print("patched")
s = open(p, encoding="utf-8").read()
if "jbr [A16b]" not in s:
    s = s.replace("#if 0\n            if (env->ExceptionCheck())\n                threadExitUncaughtException(env);\n#endif",
                  "if (env->ExceptionCheck()) { ALOGE(\"jbr [A16b] uncaught exception from main\"); env->ExceptionDescribe(); }", 1)
    open(p, "w", encoding="utf-8").write(s); print("patched b")
zp = T + "/frameworks/base/core/java/com/android/internal/os/ZygoteInit.java"
s = open(zp, encoding="utf-8").read()
if "jbr [A16c]" not in s:
    s = s.replace("            registerZygoteSocket();\n            EventLog.writeEvent(LOG_BOOT_PROGRESS_PRELOAD_START,",
      "            Log.i(TAG, \"jbr [A16c] main 1\");\n            registerZygoteSocket();\n            Log.i(TAG, \"jbr [A16c] socket ok\");\n            EventLog.writeEvent(LOG_BOOT_PROGRESS_PRELOAD_START,", 1)
    s = s.replace("            preload();\n            EventLog.writeEvent(LOG_BOOT_PROGRESS_PRELOAD_END,",
      "            Log.i(TAG, \"jbr [A16c] eventlog ok\");\n            preload();\n            EventLog.writeEvent(LOG_BOOT_PROGRESS_PRELOAD_END,", 1)
    open(zp, "w", encoding="utf-8").write(s); print("patched c")
s = open(p, encoding="utf-8").read()
if "jbr [A16d]" not in s:
    s = s.replace("            env->CallStaticVoidMethod(startClass, startMeth, strArray);\n",
      "            atexit([]() { ALOGE(\"jbr [A16d] atexit\"); });\n            ALOGE(\"jbr [A16d] calling main\");\n            env->CallStaticVoidMethod(startClass, startMeth, strArray);\n            ALOGE(\"jbr [A16d] main returned\");\n", 1)
    open(p, "w", encoding="utf-8").write(s); print("patched d")
s = open(zp, encoding="utf-8").read()
if "jbr [A16e]" not in s:
    s = s.replace('            if (false) {\n                Log.v(TAG, "Preloading resource #" + Integer.toHexString(id));\n            }',
                  '            Log.i(TAG, "jbr [A16e] preload res #" + Integer.toHexString(id));', 1)
    s = s.replace('            mResources.startPreloading();\n            if (PRELOAD_RESOURCES) {',
                  '            Log.i(TAG, "jbr [A16e] got system resources");\n            mResources.startPreloading();\n            if (PRELOAD_RESOURCES) {', 1)
    open(zp, "w", encoding="utf-8").write(s); print("patched e")
s = open(zp, encoding="utf-8").read()
if "jbr [A16f]" not in s:
    s = s.replace("                int N = preloadDrawables(runtime, ar);\n                ar.recycle();",
                  "                Log.i(TAG, \"jbr [A16f] typed array ok len=\" + ar.length());\n                int N = preloadDrawables(runtime, ar);\n                ar.recycle();", 1)
    s = s.replace("                long startTime = SystemClock.uptimeMillis();\n                TypedArray ar = mResources.obtainTypedArray(\n                        com.android.internal.R.array.preloaded_drawables);",
                  "                long startTime = SystemClock.uptimeMillis();\n                Log.i(TAG, \"jbr [A16f] before obtainTypedArray\");\n                TypedArray ar = mResources.obtainTypedArray(\n                        com.android.internal.R.array.preloaded_drawables);", 1)
    open(zp, "w", encoding="utf-8").write(s); print("patched f")
s = open(zp, encoding="utf-8").read()
if "jbr [A16g]" not in s:
    blk = '            Log.i(TAG, "jbr [A16g] drawable loop " + i);\n            int jbrSz = Debug.getGlobalAllocSize();\n            Log.i(TAG, "jbr [A16g] allocsize " + jbrSz);\n'
    k = s.index("private static int preloadDrawables"); h = "for (int i=0; i<N; i++) {\n"; m = s.index(h, k) + len(h)
    open(zp, "w", encoding="utf-8").write(s[:m] + blk + s[m:]); print("patched g")
ap = T + "/frameworks/base/core/jni/android_util_AssetManager.cpp"
s = open(ap, encoding="utf-8").read()
if "jbr [A16h]" not in s:
    s = s.replace("    jbyte* b = env->GetByteArrayElements(bArray, NULL);\n    ssize_t res = a->read(b+off, len);\n    env->ReleaseByteArrayElements(bArray, b, 0);\n",
      "    jbyte* b = env->GetByteArrayElements(bArray, NULL);\n    ALOGI(\"jbr [A16h] readAsset a=%p b=%p off=%d len=%d bLen=%d\", a, b, off, len, bLen);\n    ssize_t res = a->read(b+off, len);\n    ALOGI(\"jbr [A16h] read res=%d b=%p\", (int)res, b);\n    env->ReleaseByteArrayElements(bArray, b, 0);\n", 1)
    open(ap, "w", encoding="utf-8").write(s); print("patched h")

s = open(zp, encoding="utf-8").read()
if "jbr [A16i]" not in s:
    k = s.index("private static int preloadDrawables"); a = "            if (id != 0) {\n                if (mResources.getDrawable(id) == null) {"; i = s.index(a, k)
    open(zp, "w", encoding="utf-8").write(s[:i] + '            Log.i(TAG, "jbr [A16i] drawable id #" + Integer.toHexString(id));\n' + s[i:]); print("patched i")
bp = T + "/frameworks/base/core/jni/android/graphics/BitmapFactory.cpp"
s = open(bp, encoding="utf-8").read()
if "jbr [A16j]" not in s:
    s = s.replace("    jbyte* array = env->GetByteArrayElements(chunkObject, 0);\n    if (array != NULL) {\n        size_t chunkSize = env->GetArrayLength(chunkObject);\n",
      "    jbyte* array = env->GetByteArrayElements(chunkObject, 0);\n    if (array != NULL) {\n        size_t chunkSize = env->GetArrayLength(chunkObject);\n        ALOGI(\"jbr [A16j] scaleNinePatch array=%p size=%d scale=%f\", array, (int)chunkSize, (double)scale);\n", 1)
    s = s.replace("        env->ReleaseByteArrayElements(chunkObject, array, 0);\n    }\n    return chunkObject;",
      "        ALOGI(\"jbr [A16j] scaleNinePatch release array=%p\", array);\n        env->ReleaseByteArrayElements(chunkObject, array, 0);\n    }\n    return chunkObject;", 1)
    open(bp, "w", encoding="utf-8").write(s); print("patched j")
def logpatch(path, old, new):
    q = T + "/" + path
    t = open(q, encoding="utf-8").read()
    if new in t: return
    assert old in t, (path, old)
    open(q, "w", encoding="utf-8").write(t.replace(old, new, 1)); print("patched", path)
J = "frameworks/base/core/jni/"
logpatch(J + "android_util_StringBlock.cpp", "    jbyte* b = env->GetByteArrayElements(bArray, NULL);\n    ResStringPool* osb = new ResStringPool(b+off, len, true);\n    env->ReleaseByteArrayElements(bArray, b, 0);",
  "    jbyte* b = env->GetByteArrayElements(bArray, NULL);\n    ALOGI(\"jbr [A16m] StringBlock.create b=%p off=%d len=%d bLen=%d\", b, off, len, bLen);\n    ResStringPool* osb = new ResStringPool(b+off, len, true);\n    ALOGI(\"jbr [A16m] StringBlock pool done\");\n    env->ReleaseByteArrayElements(bArray, b, 0);")
logpatch(J + "android_util_XmlBlock.cpp", "    jbyte* b = env->GetByteArrayElements(bArray, NULL);\n    ResXMLTree* osb = new ResXMLTree(b+off, len, true);\n    env->ReleaseByteArrayElements(bArray, b, 0);",
  "    jbyte* b = env->GetByteArrayElements(bArray, NULL);\n    ALOGI(\"jbr [A16m] XmlBlock.create b=%p off=%d len=%d bLen=%d\", b, off, len, bLen);\n    ResXMLTree* osb = new ResXMLTree(b+off, len, true);\n    ALOGI(\"jbr [A16m] XmlBlock tree done\");\n    env->ReleaseByteArrayElements(bArray, b, 0);")
logpatch(J + "android/graphics/Graphics.cpp", "        fPtr = env->GetByteArrayElements(array, NULL);\n    }\n}\n\nAutoJavaByteArray::~AutoJavaByteArray() {\n    if (fPtr) {\n",
  "        fPtr = env->GetByteArrayElements(array, NULL);\n        ALOGI(\"jbr [A16m] AutoJavaByteArray get %p len=%d\", fPtr, fLen);\n    }\n}\n\nAutoJavaByteArray::~AutoJavaByteArray() {\n    if (fPtr) {\n        ALOGI(\"jbr [A16m] AutoJavaByteArray release %p\", fPtr);\n")
logpatch("frameworks/base/core/java/android/content/res/Resources.java",
  "                if (DEBUG_LOAD) Log.v(TAG, \"Loading drawable for cookie \"\n                        + value.assetCookie + \": \" + file);\n",
  "                if (DEBUG_LOAD) Log.v(TAG, \"Loading drawable for cookie \"\n                        + value.assetCookie + \": \" + file);\n                Log.i(TAG, \"jbr [A16n] drawable file \" + file + \" cookie \" + value.assetCookie);\n")
logpatch("frameworks/base/core/java/android/content/res/Resources.java",
  "                        dr = Drawable.createFromXml(this, rp);\n                        rp.close();",
  "                        Log.i(TAG, \"jbr [A16n] xml parser ok\");\n                        dr = Drawable.createFromXml(this, rp);\n                        Log.i(TAG, \"jbr [A16n] createFromXml ok\");\n                        rp.close();")
logpatch("frameworks/base/core/java/android/content/res/Resources.java",
  "        //                System.out.println(\"Opened file \" + file + \": \" + is);\n                        dr = Drawable.createFromResourceStream(this, value, is,",
  "        //                System.out.println(\"Opened file \" + file + \": \" + is);\n                        Log.i(TAG, \"jbr [A16n] stream opened\");\n                        dr = Drawable.createFromResourceStream(this, value, is,")
