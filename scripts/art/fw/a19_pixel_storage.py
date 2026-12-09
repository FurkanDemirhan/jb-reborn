#!/usr/bin/env python3
"""A19 (aosp-art): Bitmap pixel storage on ART. 4.2.2 GraphicsJNI::allocateJavaPixelRef used libnativehelper's jniGetNonMovableArrayElements (a Dalvik hack that passes the
magic isCopy value 0xd5aab57f; ART treats it as a real pointer -> the zygote died in the first PNG decode, fault address 0xd5aab57f). Use the 5.x approach: a non-movable byte[]
from VMRuntime.newNonMovableArray + VMRuntime.addressOf. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/core/jni/android/graphics/Graphics.cpp"
s = open(p, encoding="utf-8").read()
if "jbr [A19]" in s:
    print("already")
else:
    old = """    size_t size = size64.get32();
    jbyteArray arrayObj = env->NewByteArray(size);
    if (arrayObj) {
        // TODO: make this work without jniGetNonMovableArrayElements
        jbyte* addr = jniGetNonMovableArrayElements(&env->functions, arrayObj);
        if (addr) {"""
    new = """    size_t size = size64.get32();
    // jbr [A19]: non-movable pixel array via VMRuntime (ART has no jniGetNonMovableArrayElements)
    static jobject sRuntime; static jclass sByteClass; static jmethodID sNewNonMovable, sAddressOf;
    if (!sRuntime) {
        jclass vmc = env->FindClass("dalvik/system/VMRuntime");
        jmethodID gm = env->GetStaticMethodID(vmc, "getRuntime", "()Ldalvik/system/VMRuntime;");
        jobject rt = env->CallStaticObjectMethod(vmc, gm);
        jclass bc = env->FindClass("java/lang/Byte");
        jobject bt = env->GetStaticObjectField(bc, env->GetStaticFieldID(bc, "TYPE", "Ljava/lang/Class;"));
        sNewNonMovable = env->GetMethodID(vmc, "newNonMovableArray", "(Ljava/lang/Class;I)Ljava/lang/Object;");
        sAddressOf = env->GetMethodID(vmc, "addressOf", "(Ljava/lang/Object;)J");
        sByteClass = (jclass) env->NewGlobalRef(bt);
        sRuntime = env->NewGlobalRef(rt);
    }
    jbyteArray arrayObj = (jbyteArray) env->CallObjectMethod(sRuntime, sNewNonMovable, sByteClass, (jint) size);
    if (env->ExceptionCheck()) { return NULL; }
    if (arrayObj) {
        jbyte* addr = (jbyte*) (intptr_t) env->CallLongMethod(sRuntime, sAddressOf, arrayObj);
        if (env->ExceptionCheck()) { return NULL; }
        if (addr) {"""
    assert old in s
    open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
