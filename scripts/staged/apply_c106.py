#!/usr/bin/env python3
"""C106 (docs/04 AC87, docs/09 #11): Opt-in force-dark compositor pass
(Settings.System jbr_force_dark, default 0).
Adds a SurfaceFlinger binder transaction (code 1014, allowed for AID_SYSTEM,
AID_ROOT, and HARDWARE_TEST) that skips HWC overlays, composes full bounds, and
applies a full-screen GLES1 0.90*(1-dst) invert/dark-tint pass with alpha masked
unchanged in both doComposeSurfaces and captureScreenImplLocked.
Wired via PhoneWindowManager SettingsObserver -> SurfaceFlinger and JB-Reborn > Display.
Apply after C105 when no build runs; commit on jbr-dev in frameworks/native, frameworks/base, packages/apps/Settings."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
FN = R + "/aosp-4.2.2/frameworks/native/"
FB = R + "/aosp-4.2.2/frameworks/base/"
ST = R + "/aosp-4.2.2/packages/apps/Settings/"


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


patch(
    FN + "services/surfaceflinger/SurfaceFlinger.h",
    [
        (
            "    int mDebugDisableHWC;\n"
            "    int mDebugDisableTransformHint;",
            "    int mDebugDisableHWC;\n"
            "    int mDebugDisableTransformHint;\n"
            "    int mJbrForceDark; // jbr [C106]",
        ),
        (
            "    void drawWormhole(const sp<const DisplayDevice>& hw,\n"
            "            const Region& region) const;",
            "    void drawWormhole(const sp<const DisplayDevice>& hw,\n"
            "            const Region& region) const;\n"
            "    void drawJbrForceDarkOverlay(const sp<const DisplayDevice>& hw) const; // jbr [C106]",
        ),
    ],
    "jbr [C106]",
)

patch(
    FN + "services/surfaceflinger/SurfaceFlinger.cpp",
    [
        (
            "        mDebugDisableHWC(0),\n"
            "        mDebugDisableTransformHint(0),",
            "        mDebugDisableHWC(0),\n"
            "        mDebugDisableTransformHint(0),\n"
            "        mJbrForceDark(0),",
        ),
        (
            "                            if (mDebugDisableHWC || mDebugRegion) {\n"
            "                                cur->setSkip(true);\n"
            "                            }",
            "                            if (mDebugDisableHWC || mDebugRegion || mJbrForceDark) {\n"
            "                                cur->setSkip(true);\n"
            "                            }",
        ),
        (
            "    uint32_t flags = hw->getFlags();\n"
            "    if (flags & DisplayDevice::SWAP_RECTANGLE) {",
            "    uint32_t flags = hw->getFlags();\n"
            "    if (mJbrForceDark) {\n"
            "        // jbr [C106]: force-dark invert quad spans the screen, so compose full bounds cleanly\n"
            "        dirtyRegion.set(hw->bounds());\n"
            "        hw->swapRegion = dirtyRegion;\n"
            "    } else if (flags & DisplayDevice::SWAP_RECTANGLE) {",
        ),
        (
            "    // disable scissor at the end of the frame\n"
            "    glDisable(GL_SCISSOR_TEST);\n"
            "}",
            "    if (hasGlesComposition && CC_UNLIKELY(mJbrForceDark)) {\n"
            "        drawJbrForceDarkOverlay(hw);\n"
            "    }\n\n"
            "    // disable scissor at the end of the frame\n"
            "    glDisable(GL_SCISSOR_TEST);\n"
            "}\n\n"
            "void SurfaceFlinger::drawJbrForceDarkOverlay(const sp<const DisplayDevice>& hw) const\n"
            "{\n"
            "    const GLfloat w = hw->getWidth();\n"
            "    const GLfloat h = hw->getHeight();\n"
            "    const GLfloat vertices[4][2] = {\n"
            "            { 0, 0 },\n"
            "            { 0, h },\n"
            "            { w, h },\n"
            "            { w, 0 },\n"
            "    };\n"
            "    glDisable(GL_TEXTURE_EXTERNAL_OES);\n"
            "    glDisable(GL_TEXTURE_2D);\n"
            "    glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_FALSE);\n"
            "    glEnable(GL_BLEND);\n"
            "    glBlendFunc(GL_ONE_MINUS_DST_COLOR, GL_ZERO);\n"
            "    glColor4f(0.90f, 0.90f, 0.90f, 1.0f);\n"
            "    glVertexPointer(2, GL_FLOAT, 0, vertices);\n"
            "    glDrawArrays(GL_TRIANGLE_FAN, 0, 4);\n"
            "    glDisable(GL_BLEND);\n"
            "    glColor4f(1.0f, 1.0f, 1.0f, 1.0f);\n"
            "    glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE);\n"
            "}",
        ),
        (
            "    snprintf(buffer, SIZE, \"  h/w composer %s and %s\\n\",\n"
            "            hwc.initCheck()==NO_ERROR ? \"present\" : \"not present\",\n"
            "                    (mDebugDisableHWC || mDebugRegion) ? \"disabled\" : \"enabled\");",
            "    snprintf(buffer, SIZE, \"  h/w composer %s and %s (jbr_force_dark=%d)\\n\",\n"
            "            hwc.initCheck()==NO_ERROR ? \"present\" : \"not present\",\n"
            "                    (mDebugDisableHWC || mDebugRegion) ? \"disabled\" : \"enabled\",\n"
            "                    mJbrForceDark);",
        ),
        (
            "    if (err == UNKNOWN_TRANSACTION || err == PERMISSION_DENIED) {\n"
            "        CHECK_INTERFACE(ISurfaceComposer, data, reply);\n"
            "        if (CC_UNLIKELY(!PermissionCache::checkCallingPermission(sHardwareTest))) {",
            "    if (err == UNKNOWN_TRANSACTION || err == PERMISSION_DENIED) {\n"
            "        CHECK_INTERFACE(ISurfaceComposer, data, reply);\n"
            "        if (code == 1014) { // jbr [C106]: opt-in force-dark toggle (system_server / root / hardware test)\n"
            "            IPCThreadState* ipc = IPCThreadState::self();\n"
            "            const int uid = ipc->getCallingUid();\n"
            "            if (uid != AID_SYSTEM && uid != 0\n"
            "                    && CC_UNLIKELY(!PermissionCache::checkCallingPermission(sHardwareTest))) {\n"
            "                ALOGE(\"Permission Denial: \"\n"
            "                        \"can't access SurfaceFlinger pid=%d, uid=%d\", ipc->getCallingPid(), uid);\n"
            "                return PERMISSION_DENIED;\n"
            "            }\n"
            "            mJbrForceDark = data.readInt32() ? 1 : 0;\n"
            "            invalidateHwcGeometry();\n"
            "            repaintEverything();\n"
            "            return NO_ERROR;\n"
            "        }\n"
            "        if (CC_UNLIKELY(!PermissionCache::checkCallingPermission(sHardwareTest))) {",
        ),
        (
            "        for (size_t i=0 ; i<count ; ++i) {\n"
            "            const sp<LayerBase>& layer(layers[i]);\n"
            "            const uint32_t z = layer->drawingState().z;\n"
            "            if (z >= minLayerZ && z <= maxLayerZ) {\n"
            "                if (filtering) layer->setFiltering(true);\n"
            "                layer->draw(hw);\n"
            "                if (filtering) layer->setFiltering(false);\n"
            "            }\n"
            "        }",
            "        for (size_t i=0 ; i<count ; ++i) {\n"
            "            const sp<LayerBase>& layer(layers[i]);\n"
            "            const uint32_t z = layer->drawingState().z;\n"
            "            if (z >= minLayerZ && z <= maxLayerZ) {\n"
            "                if (filtering) layer->setFiltering(true);\n"
            "                layer->draw(hw);\n"
            "                if (filtering) layer->setFiltering(false);\n"
            "            }\n"
            "        }\n"
            "        if (CC_UNLIKELY(mJbrForceDark) && minLayerZ == 0 && maxLayerZ >= 0x7fffffffU) {\n"
            "            drawJbrForceDarkOverlay(hw);\n"
            "        }",
        ),
    ],
    "jbr [C106]",
)

patch(
    FB + "policy/src/com/android/internal/policy/impl/PhoneWindowManager.java",
    [
        (
            "import android.os.Looper;\n"
            "import android.os.Message;\n"
            "import android.os.Messenger;",
            "import android.os.Looper;\n"
            "import android.os.Message;\n"
            "import android.os.Messenger;\n"
            "import android.os.Parcel;",
        ),
        (
            "    int mGestureBackMode = 0; // jbr [C105]: guarded by mLock\n\n"
            "    // jbr [C105]: Settings.System key (default 0)\n"
            "    private static final String JBR_GESTURE_BACK = \"jbr_gesture_back\";",
            "    int mGestureBackMode = 0; // jbr [C105]: guarded by mLock\n"
            "    int mForceDarkMode = 0; // jbr [C106]: guarded by mLock\n\n"
            "    // jbr [C105] & [C106]: Settings.System keys (default 0)\n"
            "    private static final String JBR_GESTURE_BACK = \"jbr_gesture_back\";\n"
            "    private static final String JBR_FORCE_DARK = \"jbr_force_dark\";",
        ),
        (
            "    private static final int MSG_ENABLE_GESTURE_BACK = 5;\n"
            "    private static final int MSG_DISABLE_GESTURE_BACK = 6;\n\n"
            "    private class PolicyHandler extends Handler {",
            "    private static final int MSG_ENABLE_GESTURE_BACK = 5;\n"
            "    private static final int MSG_DISABLE_GESTURE_BACK = 6;\n"
            "    private static final int MSG_SYNC_FORCE_DARK = 7;\n\n"
            "    private class PolicyHandler extends Handler {",
        ),
        (
            "                case MSG_DISABLE_GESTURE_BACK:\n"
            "                    disableGestureBack();\n"
            "                    break;\n"
            "            }",
            "                case MSG_DISABLE_GESTURE_BACK:\n"
            "                    disableGestureBack();\n"
            "                    break;\n"
            "                case MSG_SYNC_FORCE_DARK:\n"
            "                    syncForceDark(msg.arg1 != 0);\n"
            "                    break;\n"
            "            }",
        ),
        (
            "            resolver.registerContentObserver(Settings.System.getUriFor(\n"
            "                    JBR_GESTURE_BACK), false, this,\n"
            "                    UserHandle.USER_ALL);\n"
            "            updateSettings();",
            "            resolver.registerContentObserver(Settings.System.getUriFor(\n"
            "                    JBR_GESTURE_BACK), false, this,\n"
            "                    UserHandle.USER_ALL);\n"
            "            resolver.registerContentObserver(Settings.System.getUriFor(\n"
            "                    JBR_FORCE_DARK), false, this,\n"
            "                    UserHandle.USER_ALL);\n"
            "            updateSettings();",
        ),
        (
            "                if (mGestureBackMode != gestureBack) {\n"
            "                    mGestureBackMode = gestureBack;\n"
            "                    mHandler.sendEmptyMessage(gestureBack != 0 ?\n"
            "                            MSG_ENABLE_GESTURE_BACK : MSG_DISABLE_GESTURE_BACK);\n"
            "                }\n"
            "            }",
            "                if (mGestureBackMode != gestureBack) {\n"
            "                    mGestureBackMode = gestureBack;\n"
            "                    mHandler.sendEmptyMessage(gestureBack != 0 ?\n"
            "                            MSG_ENABLE_GESTURE_BACK : MSG_DISABLE_GESTURE_BACK);\n"
            "                }\n"
            "                int forceDark = Settings.System.getIntForUser(resolver,\n"
            "                        JBR_FORCE_DARK, 0, UserHandle.USER_CURRENT);\n"
            "                if (mForceDarkMode != forceDark) {\n"
            "                    mForceDarkMode = forceDark;\n"
            "                    mHandler.obtainMessage(MSG_SYNC_FORCE_DARK,\n"
            "                            forceDark != 0 ? 1 : 0, 0).sendToTarget();\n"
            "                }\n"
            "            }",
        ),
        (
            "        if (mGestureBackInputChannel != null) {\n"
            "            mGestureBackInputChannel.dispose();\n"
            "            mGestureBackInputChannel = null;\n"
            "        }\n"
            "    }",
            "        if (mGestureBackInputChannel != null) {\n"
            "            mGestureBackInputChannel.dispose();\n"
            "            mGestureBackInputChannel = null;\n"
            "        }\n"
            "    }\n\n"
            "    private void syncForceDark(boolean enabled) {\n"
            "        IBinder sf = ServiceManager.getService(\"SurfaceFlinger\");\n"
            "        if (sf == null) {\n"
            "            return;\n"
            "        }\n"
            "        Parcel data = Parcel.obtain();\n"
            "        try {\n"
            "            data.writeInterfaceToken(\"android.ui.ISurfaceComposer\");\n"
            "            data.writeInt(enabled ? 1 : 0);\n"
            "            sf.transact(1014, data, null, 0);\n"
            "        } catch (RemoteException ex) {\n"
            "            Slog.w(TAG, \"syncForceDark failed\", ex);\n"
            "        } finally {\n"
            "            data.recycle();\n"
            "        }\n"
            "    }",
        ),
    ],
    "jbr [C106]",
)

patch(
    ST + "src/com/android/settings/JbrSettings.java",
    [
        (
            "    public static final String KEY_GESTURE_BACK = \"jbr_gesture_back\";\n"
            "    private CheckBoxPreference mGestureBack;",
            "    public static final String KEY_GESTURE_BACK = \"jbr_gesture_back\";\n"
            "    private CheckBoxPreference mGestureBack;\n\n"
            "    /** jbr [C106]: Settings.System key read by PhoneWindowManager -> SurfaceFlinger: 1 = force-dark invert pass. */\n"
            "    public static final String KEY_FORCE_DARK = \"jbr_force_dark\";\n"
            "    private CheckBoxPreference mForceDark;",
        ),
        (
            "        mGestureBack.setOnPreferenceChangeListener(this);\n"
            "        buttons.addPreference(mGestureBack);",
            "        mGestureBack.setOnPreferenceChangeListener(this);\n"
            "        buttons.addPreference(mGestureBack);\n\n"
            "        PreferenceCategory display = new PreferenceCategory(getActivity());   // jbr [C106]\n"
            "        display.setTitle(\"Display\");\n"
            "        screen.addPreference(display);\n"
            "        mForceDark = new CheckBoxPreference(getActivity());\n"
            "        mForceDark.setKey(KEY_FORCE_DARK);\n"
            "        mForceDark.setTitle(\"Force dark theme (invert)\");\n"
            "        mForceDark.setSummary(\"Inverts light screens at the compositor for apps without a dark theme.\");\n"
            "        mForceDark.setPersistent(false);\n"
            "        mForceDark.setOnPreferenceChangeListener(this);\n"
            "        display.addPreference(mForceDark);",
        ),
        (
            "        mGestureBack.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_GESTURE_BACK, 0) == 1);",
            "        mGestureBack.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_GESTURE_BACK, 0) == 1);\n"
            "        mForceDark.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_FORCE_DARK, 0) == 1);",
        ),
        (
            "        if (preference == mGestureBack) {\n"
            "            Settings.System.putInt(cr, KEY_GESTURE_BACK, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }",
            "        if (preference == mGestureBack) {\n"
            "            Settings.System.putInt(cr, KEY_GESTURE_BACK, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }\n"
            "        if (preference == mForceDark) {\n"
            "            Settings.System.putInt(cr, KEY_FORCE_DARK, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }",
        ),
    ],
    "jbr [C106]",
)
