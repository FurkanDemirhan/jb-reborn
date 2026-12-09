#!/usr/bin/env python3
"""A17 (aosp-art): libnativehelper's gCachedFields (FileDescriptor class/ctor/field) is only set by JNI_OnLoad, which nothing calls in the
framework process (on Dalvik it was initialised differently); jniCreateFileDescriptor then used a NULL class and the zygote died silently
in registerZygoteSocket. Init lazily from the env passed in. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libnativehelper/JNIHelp.cpp"
s = open(p, encoding="utf-8").read()
if "jbr [A17]" in s:
    print("already")
else:
    s = s.replace("jint JNI_OnLoad(JavaVM* vm, void*) {\n    JNIEnv* env;\n    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {\n        ALOGE(\"JavaVM::GetEnv() failed\");\n        abort();\n    }\n",
      "static void jbrInitFields(JNIEnv* env) {   // jbr [A17]\n    if (gCachedFields.fileDescriptorClass != NULL) return;\n", 1)
    s = s.replace("            env->GetFieldID(gCachedFields.fileDescriptorClass, \"descriptor\", \"I\");\n    if (gCachedFields.descriptorField == NULL) {\n        abort();\n    }\n\n    return JNI_VERSION_1_6;\n}\n",
      "            env->GetFieldID(gCachedFields.fileDescriptorClass, \"descriptor\", \"I\");\n    if (gCachedFields.descriptorField == NULL) {\n        abort();\n    }\n}\n\njint JNI_OnLoad(JavaVM* vm, void*) {\n    JNIEnv* env;\n    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {\n        ALOGE(\"JavaVM::GetEnv() failed\");\n        abort();\n    }\n    jbrInitFields(env);\n    return JNI_VERSION_1_6;\n}\n", 1)
    for fn in ("jobject jniCreateFileDescriptor(C_JNIEnv* env, int fd) {\n    JNIEnv* e = reinterpret_cast<JNIEnv*>(env);\n",
               "int jniGetFDFromFileDescriptor(C_JNIEnv* env, jobject fileDescriptor) {\n    JNIEnv* e = reinterpret_cast<JNIEnv*>(env);\n",
               "void jniSetFileDescriptorOfFD(C_JNIEnv* env, jobject fileDescriptor, int value) {\n    JNIEnv* e = reinterpret_cast<JNIEnv*>(env);\n"):
        assert fn in s, fn
        s = s.replace(fn, fn + "    jbrInitFields(e);\n", 1)
    open(p, "w", encoding="utf-8").write(s); print("patched")
