#!/usr/bin/env python3
"""C100 (docs/04 AC81): Fix scrcpy rotation stalls / zombie displays and screen-off on connect.
- frameworks/native: implement ISurfaceComposer/SurfaceComposerClient/SurfaceFlinger::destroyDisplay
  for virtual displays, guard null surface binders in handleTransactionLocked / setDisplayStateLocked,
  and skip HWComposer disconnectDisplay / onHotplugReceived for virtual displays.
- frameworks/base: wire SurfaceControl.destroyDisplay -> Surface.destroyDisplay -> nativeDestroyDisplay,
  shut down JbrSurfaceInput synchronously on MediaCodec stop/release/configure/finalize and recreate
  native MediaCodec on MediaCodec.reset() (Marvell H264 encoder stops outputting if reused via stop->configure),
  and implement IPowerManager.isInteractive() in PowerManagerService.
Apply when no build runs; commit on jbr-dev in frameworks/native and frameworks/base."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
FN = R + "/aosp-4.2.2/frameworks/native/"
FB = R + "/aosp-4.2.2/frameworks/base/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.relpath(path, R))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.relpath(path, R), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.relpath(path, R))


# ---- frameworks/native ----
patch(FN + "include/gui/ISurfaceComposer.h", [
    (
        "    virtual sp<IBinder> createDisplay(const String8& displayName,\n"
        "            bool secure) = 0;",
        "    virtual sp<IBinder> createDisplay(const String8& displayName,\n"
        "            bool secure) = 0;\n\n"
        "    /* destroy a virtual display */\n"
        "    virtual void destroyDisplay(const sp<IBinder>& display) = 0;",
    ),
    (
        "        GET_DISPLAY_INFO,\n"
        "        CONNECT_DISPLAY,\n"
        "    };",
        "        GET_DISPLAY_INFO,\n"
        "        CONNECT_DISPLAY,\n"
        "        DESTROY_DISPLAY,\n"
        "    };",
    ),
], "DESTROY_DISPLAY")

patch(FN + "libs/gui/ISurfaceComposer.cpp", [
    (
        "    virtual sp<IBinder> createDisplay(const String8& displayName, bool secure)\n"
        "    {\n"
        "        Parcel data, reply;\n"
        "        data.writeInterfaceToken(ISurfaceComposer::getInterfaceDescriptor());\n"
        "        data.writeString8(displayName);\n"
        "        data.writeInt32(secure ? 1 : 0);\n"
        "        remote()->transact(BnSurfaceComposer::CREATE_DISPLAY, data, &reply);\n"
        "        return reply.readStrongBinder();\n"
        "    }",
        "    virtual sp<IBinder> createDisplay(const String8& displayName, bool secure)\n"
        "    {\n"
        "        Parcel data, reply;\n"
        "        data.writeInterfaceToken(ISurfaceComposer::getInterfaceDescriptor());\n"
        "        data.writeString8(displayName);\n"
        "        data.writeInt32(secure ? 1 : 0);\n"
        "        remote()->transact(BnSurfaceComposer::CREATE_DISPLAY, data, &reply);\n"
        "        return reply.readStrongBinder();\n"
        "    }\n\n"
        "    virtual void destroyDisplay(const sp<IBinder>& display)\n"
        "    {\n"
        "        Parcel data, reply;\n"
        "        data.writeInterfaceToken(ISurfaceComposer::getInterfaceDescriptor());\n"
        "        data.writeStrongBinder(display);\n"
        "        remote()->transact(BnSurfaceComposer::DESTROY_DISPLAY, data, &reply);\n"
        "    }",
    ),
    (
        "        case CREATE_DISPLAY: {\n"
        "            CHECK_INTERFACE(ISurfaceComposer, data, reply);\n"
        "            String8 displayName = data.readString8();\n"
        "            bool secure = bool(data.readInt32());\n"
        "            sp<IBinder> display(createDisplay(displayName, secure));\n"
        "            reply->writeStrongBinder(display);\n"
        "            return NO_ERROR;\n"
        "        } break;",
        "        case CREATE_DISPLAY: {\n"
        "            CHECK_INTERFACE(ISurfaceComposer, data, reply);\n"
        "            String8 displayName = data.readString8();\n"
        "            bool secure = bool(data.readInt32());\n"
        "            sp<IBinder> display(createDisplay(displayName, secure));\n"
        "            reply->writeStrongBinder(display);\n"
        "            return NO_ERROR;\n"
        "        } break;\n"
        "        case DESTROY_DISPLAY: {\n"
        "            CHECK_INTERFACE(ISurfaceComposer, data, reply);\n"
        "            sp<IBinder> display = data.readStrongBinder();\n"
        "            destroyDisplay(display);\n"
        "            return NO_ERROR;\n"
        "        } break;",
    ),
], "BnSurfaceComposer::DESTROY_DISPLAY")

patch(FN + "include/gui/SurfaceComposerClient.h", [(
    "    //! Create a display\n"
    "    static sp<IBinder> createDisplay(const String8& displayName, bool secure);",
    "    //! Create a display\n"
    "    static sp<IBinder> createDisplay(const String8& displayName, bool secure);\n\n"
    "    //! Destroy a virtual display\n"
    "    static void destroyDisplay(const sp<IBinder>& display);",
)], "destroyDisplay")

patch(FN + "libs/gui/SurfaceComposerClient.cpp", [
    (
        "public:\n"
        "    sp<IBinder> createDisplay(const String8& displayName, bool secure);",
        "public:\n"
        "    sp<IBinder> createDisplay(const String8& displayName, bool secure);\n"
        "    void destroyDisplay(const sp<IBinder>& display);",
    ),
    (
        "sp<IBinder> Composer::createDisplay(const String8& displayName, bool secure) {\n"
        "    return ComposerService::getComposerService()->createDisplay(displayName,\n"
        "            secure);\n"
        "}",
        "sp<IBinder> Composer::createDisplay(const String8& displayName, bool secure) {\n"
        "    return ComposerService::getComposerService()->createDisplay(displayName,\n"
        "            secure);\n"
        "}\n\n"
        "void Composer::destroyDisplay(const sp<IBinder>& display) {\n"
        "    ComposerService::getComposerService()->destroyDisplay(display);\n"
        "}",
    ),
    (
        "sp<IBinder> SurfaceComposerClient::createDisplay(const String8& displayName,\n"
        "        bool secure) {\n"
        "    return Composer::getInstance().createDisplay(displayName, secure);\n"
        "}",
        "sp<IBinder> SurfaceComposerClient::createDisplay(const String8& displayName,\n"
        "        bool secure) {\n"
        "    return Composer::getInstance().createDisplay(displayName, secure);\n"
        "}\n\n"
        "void SurfaceComposerClient::destroyDisplay(const sp<IBinder>& display) {\n"
        "    Composer::getInstance().destroyDisplay(display);\n"
        "}",
    ),
], "Composer::destroyDisplay")

patch(FN + "services/surfaceflinger/SurfaceFlinger.h", [(
    "    virtual sp<IBinder> createDisplay(const String8& displayName, bool secure);",
    "    virtual sp<IBinder> createDisplay(const String8& displayName, bool secure);\n"
    "    virtual void destroyDisplay(const sp<IBinder>& display);",
)], "destroyDisplay")

patch(FN + "services/surfaceflinger/SurfaceFlinger.cpp", [
    (
        "    mCurrentState.displays.add(token, info);\n\n"
        "    return token;\n"
        "}",
        "    mCurrentState.displays.add(token, info);\n\n"
        "    return token;\n"
        "}\n\n"
        "void SurfaceFlinger::destroyDisplay(const sp<IBinder>& display)\n"
        "{\n"
        "    Mutex::Autolock _l(mStateLock);\n"
        "    ssize_t idx = mCurrentState.displays.indexOfKey(display);\n"
        "    if (idx < 0) {\n"
        "        return;\n"
        "    }\n"
        "    const DisplayDeviceState& info(mCurrentState.displays.valueAt(idx));\n"
        "    if (!info.isVirtualDisplay()) {\n"
        "        ALOGE(\"destroyDisplay called for non-virtual display\");\n"
        "        return;\n"
        "    }\n"
        "    mCurrentState.displays.removeItemsAt(idx);\n"
        "    setTransactionFlags(eDisplayTransactionNeeded);\n"
        "}",
    ),
    (
        "                        mDisplays.removeItem(draw.keyAt(i));\n"
        "                        getHwComposer().disconnectDisplay(draw[i].type);\n"
        "                        mEventThread->onHotplugReceived(draw[i].type, false);\n"
        "                    } else {\n"
        "                        ALOGW(\"trying to remove the main display\");\n"
        "                    }\n"
        "                } else {\n"
        "                    // this display is in both lists. see if something changed.\n"
        "                    const DisplayDeviceState& state(curr[j]);\n"
        "                    const wp<IBinder>& display(curr.keyAt(j));\n"
        "                    if (state.surface->asBinder() != draw[i].surface->asBinder()) {",
        "                        mDisplays.removeItem(draw.keyAt(i));\n"
        "                        if (!draw[i].isVirtualDisplay()) {\n"
        "                            getHwComposer().disconnectDisplay(draw[i].type);\n"
        "                            mEventThread->onHotplugReceived(draw[i].type, false);\n"
        "                        }\n"
        "                    } else {\n"
        "                        ALOGW(\"trying to remove the main display\");\n"
        "                    }\n"
        "                } else {\n"
        "                    // this display is in both lists. see if something changed.\n"
        "                    const DisplayDeviceState& state(curr[j]);\n"
        "                    const wp<IBinder>& display(curr.keyAt(j));\n"
        "                    if ((state.surface != NULL ? state.surface->asBinder() : NULL)\n"
        "                            != (draw[i].surface != NULL ? draw[i].surface->asBinder() : NULL)) {",
    ),
    (
        "                        mDisplays.add(display, hw);\n"
        "                        mEventThread->onHotplugReceived(state.type, true);\n"
        "                    }",
        "                        mDisplays.add(display, hw);\n"
        "                        if (!state.isVirtualDisplay()) {\n"
        "                            mEventThread->onHotplugReceived(state.type, true);\n"
        "                        }\n"
        "                    }",
    ),
    (
        "        if (what & DisplayState::eSurfaceChanged) {\n"
        "            if (disp.surface->asBinder() != s.surface->asBinder()) {",
        "        if (what & DisplayState::eSurfaceChanged) {\n"
        "            if ((disp.surface != NULL ? disp.surface->asBinder() : NULL)\n"
        "                    != (s.surface != NULL ? s.surface->asBinder() : NULL)) {",
    ),
], "SurfaceFlinger::destroyDisplay")

# ---- frameworks/base ----
patch(FB + "core/jni/android_view_Surface.cpp", [
    (
        "static jobject nativeCreateDisplay(JNIEnv* env, jclass clazz, jstring nameObj,\n"
        "        jboolean secure) {\n"
        "    ScopedUtfChars name(env, nameObj);\n"
        "    sp<IBinder> token(SurfaceComposerClient::createDisplay(\n"
        "            String8(name.c_str()), bool(secure)));\n"
        "    return javaObjectForIBinder(env, token);\n"
        "}",
        "static jobject nativeCreateDisplay(JNIEnv* env, jclass clazz, jstring nameObj,\n"
        "        jboolean secure) {\n"
        "    ScopedUtfChars name(env, nameObj);\n"
        "    sp<IBinder> token(SurfaceComposerClient::createDisplay(\n"
        "            String8(name.c_str()), bool(secure)));\n"
        "    return javaObjectForIBinder(env, token);\n"
        "}\n\n"
        "static void nativeDestroyDisplay(JNIEnv* env, jclass clazz, jobject tokenObj) {\n"
        "    sp<IBinder> token(ibinderForJavaObject(env, tokenObj));\n"
        "    if (token == NULL) return;\n\n"
        "    SurfaceComposerClient::destroyDisplay(token);\n"
        "}",
    ),
    (
        "    {\"nativeCreateDisplay\", \"(Ljava/lang/String;Z)Landroid/os/IBinder;\",\n"
        "            (void*)nativeCreateDisplay },",
        "    {\"nativeCreateDisplay\", \"(Ljava/lang/String;Z)Landroid/os/IBinder;\",\n"
        "            (void*)nativeCreateDisplay },\n"
        "    {\"nativeDestroyDisplay\", \"(Landroid/os/IBinder;)V\",\n"
        "            (void*)nativeDestroyDisplay },",
    ),
], "nativeDestroyDisplay")

patch(FB + "core/java/android/view/Surface.java", [
    (
        "    private static native IBinder nativeCreateDisplay(String name, boolean secure);",
        "    private static native IBinder nativeCreateDisplay(String name, boolean secure);\n"
        "    private static native void nativeDestroyDisplay(IBinder displayToken);",
    ),
    (
        "    /** @hide */\n"
        "    public static IBinder createDisplay(String name, boolean secure) {\n"
        "        if (name == null) {\n"
        "            throw new IllegalArgumentException(\"name must not be null\");\n"
        "        }\n"
        "        return nativeCreateDisplay(name, secure);\n"
        "    }",
        "    /** @hide */\n"
        "    public static IBinder createDisplay(String name, boolean secure) {\n"
        "        if (name == null) {\n"
        "            throw new IllegalArgumentException(\"name must not be null\");\n"
        "        }\n"
        "        return nativeCreateDisplay(name, secure);\n"
        "    }\n\n"
        "    /** @hide */\n"
        "    public static void destroyDisplay(IBinder displayToken) {\n"
        "        if (displayToken == null) {\n"
        "            throw new IllegalArgumentException(\"displayToken must not be null\");\n"
        "        }\n"
        "        nativeDestroyDisplay(displayToken);\n"
        "    }",
    ),
], "nativeDestroyDisplay")

patch(FB + "core/java/android/view/SurfaceControl.java", [(
    "    public static void destroyDisplay(android.os.IBinder displayToken) { /* 4.2.2 has no explicit destroy: the token's last reference removes the display */ }",
    "    public static void destroyDisplay(android.os.IBinder displayToken) {\n"
    "        if (displayToken != null) android.view.Surface.destroyDisplay(displayToken);\n"
    "    }",
)], "Surface.destroyDisplay")

patch(FB + "media/java/android/media/JbrSurfaceInput.java", [
    (
        "    void quit() {\n"
        "        mQuit = true;\n"
        "        Handler h = mHandler;\n"
        "        if (h != null) h.getLooper().quit();\n"
        "    }",
        "    void quit() {\n"
        "        mQuit = true;\n"
        "        Handler h = mHandler;\n"
        "        if (h != null) {\n"
        "            h.removeCallbacksAndMessages(null);\n"
        "            h.getLooper().quit();\n"
        "        }\n"
        "    }\n\n"
        "    /** jbr [C100]: wait for GL/SurfaceTexture teardown before codec stop/reconfigure. */\n"
        "    void shutdown() {\n"
        "        quit();\n"
        "        if (Thread.currentThread() != mThread) {\n"
        "            try { mThread.join(1500); } catch (InterruptedException e) { }\n"
        "        }\n"
        "    }",
    ),
    (
        "            if (mSurface != null) mSurface.release();\n"
        "            if (mTex != null) mTex.release();",
        "            if (mTex != null) mTex.setOnFrameAvailableListener(null);\n"
        "            if (mSurface != null) { mSurface.release(); mSurface = null; }\n"
        "            if (mTex != null) { mTex.release(); mTex = null; }",
    ),
], "jbr [C100]")

patch(FB + "media/java/android/media/MediaCodec.java", [
    (
        "    @Override\n"
        "    protected void finalize() {\n"
        "        native_finalize();\n"
        "    }",
        "    @Override\n"
        "    protected void finalize() {\n"
        "        jbrReleaseInputSurface();\n"
        "        native_finalize();\n"
        "    }",
    ),
    (
        "    public native final void release();",
        "    public final void release() {\n"
        "        jbrReleaseInputSurface();\n"
        "        native_release();\n"
        "    }\n\n"
        "    private native final void native_release();",
    ),
    (
        "    public void configure(\n"
        "            MediaFormat format,\n"
        "            Surface surface, MediaCrypto crypto, int flags) {\n"
        "        format = jbrPrepareSurfaceInput(format, flags);   // jbr [C82] [C88]: works on a copy",
        "    public void configure(\n"
        "            MediaFormat format,\n"
        "            Surface surface, MediaCrypto crypto, int flags) {\n"
        "        jbrReleaseInputSurface();   // jbr [C100]: discard prior session's input surface on reconfigure\n"
        "        format = jbrPrepareSurfaceInput(format, flags);   // jbr [C82] [C88]: works on a copy",
    ),
    (
        "    public native final void stop();",
        "    public final void stop() {\n"
        "        jbrReleaseInputSurface();\n"
        "        native_stop();\n"
        "    }\n\n"
        "    private native final void native_stop();",
    ),
    (
        "    // jbr [C82] [C88]: encoder + COLOR_FormatSurface -> a colour format the component really supports (the input Surface converts to it).",
        "    private void jbrReleaseInputSurface() {   // jbr [C100]\n"
        "        JbrSurfaceInput in = mJbrIn;\n"
        "        if (in != null) {\n"
        "            mJbrIn = null;\n"
        "            in.shutdown();\n"
        "        }\n"
        "    }\n\n"
        "    // jbr [C82] [C88]: encoder + COLOR_FormatSurface -> a colour format the component really supports (the input Surface converts to it).",
    ),
    (
        "    /**\n"
        "     * jbr [compat stub]: API 18-29 method, default behaviour only.\n"
        "     * @hide\n"
        "     */\n"
        "    public void reset() {  }",
        "    /**\n"
        "     * jbr [C100]: tear down native OMX component + input surface and re-instantiate cleanly so configure() works on the same MediaCodec.\n"
        "     * @hide\n"
        "     */\n"
        "    public void reset() {\n"
        "        jbrReleaseInputSurface();\n"
        "        mJbrSurfaceMode = false;\n"
        "        mJbrCfg = null;\n"
        "        native_release();\n"
        "        if (mJbrName != null) {\n"
        "            native_setup(mJbrName, false, mJbrEnc);\n"
        "        } else if (mJbrType != null) {\n"
        "            native_setup(mJbrType, true, mJbrEnc);\n"
        "        }\n"
        "    }",
    ),
], "jbr [C100]")

patch(FB + "media/jni/android_media_MediaCodec.cpp", [
    (
        "    { \"release\", \"()V\", (void *)android_media_MediaCodec_release },",
        "    { \"native_release\", \"()V\", (void *)android_media_MediaCodec_release },",
    ),
    (
        "    { \"start\", \"()V\", (void *)android_media_MediaCodec_start },\n"
        "    { \"stop\", \"()V\", (void *)android_media_MediaCodec_stop },",
        "    { \"start\", \"()V\", (void *)android_media_MediaCodec_start },\n"
        "    { \"native_stop\", \"()V\", (void *)android_media_MediaCodec_stop },",
    ),
], "native_release")

patch(FB + "core/java/android/os/IPowerManager.aidl", [(
    "    // sets the attention light (used by phone app only)\n"
    "    void setAttentionLight(boolean on, int color);\n"
    "}",
    "    // sets the attention light (used by phone app only)\n"
    "    void setAttentionLight(boolean on, int color);\n\n"
    "    boolean isInteractive();\n"
    "}",
)], "isInteractive")

patch(FB + "services/java/com/android/server/power/PowerManagerService.java", [(
    "    @Override // Binder call\n"
    "    public boolean isScreenOn() {\n"
    "        final long ident = Binder.clearCallingIdentity();\n"
    "        try {\n"
    "            return isScreenOnInternal();\n"
    "        } finally {\n"
    "            Binder.restoreCallingIdentity(ident);\n"
    "        }\n"
    "    }",
    "    @Override // Binder call\n"
    "    public boolean isScreenOn() {\n"
    "        final long ident = Binder.clearCallingIdentity();\n"
    "        try {\n"
    "            return isScreenOnInternal();\n"
    "        } finally {\n"
    "            Binder.restoreCallingIdentity(ident);\n"
    "        }\n"
    "    }\n\n"
    "    @Override // Binder call\n"
    "    public boolean isInteractive() {\n"
    "        return isScreenOn();\n"
    "    }",
)], "isInteractive")
