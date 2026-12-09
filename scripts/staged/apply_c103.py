#!/usr/bin/env python3
"""C103 (docs/04 AC84): Capacitive touchkey / button backlight support in PowerManagerService.
AOSP 4.2.2 dropped button-light control ("Button lights are not currently supported in the new implementation"),
leaving lights.mrvl.so (/sys/class/leds/button-backlight/brightness) unused.
- Wire LightsService.LIGHT_ID_BUTTONS with a 5 s user-activity timeout (USER_ACTIVITY_BUTTON_BRIGHT)
  and WAKE_LOCK_BUTTON_BRIGHT support.
- Clear immediately on sleep, dim, proximity positive, or WindowManager buttonBrightness=0 override.
- Apply HAL updates asynchronously via MSG_UPDATE_BUTTON_LIGHT outside mLock.
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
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


patch(FB + "services/java/com/android/server/power/PowerManagerService.java", [
    (
        "    // Message: Sent to poll whether the boot animation has terminated.\n"
        "    private static final int MSG_CHECK_IF_BOOT_ANIMATION_FINISHED = 4;",
        "    // Message: Sent to poll whether the boot animation has terminated.\n"
        "    private static final int MSG_CHECK_IF_BOOT_ANIMATION_FINISHED = 4;\n"
        "    // Message: Sent to update button backlight outside mLock.\n"
        "    private static final int MSG_UPDATE_BUTTON_LIGHT = 5;",
    ),
    (
        "    // Summarizes the user activity state.\n"
        "    private static final int USER_ACTIVITY_SCREEN_BRIGHT = 1 << 0;\n"
        "    private static final int USER_ACTIVITY_SCREEN_DIM = 1 << 1;\n\n"
        "    // Default and minimum screen off timeout in milliseconds.\n"
        "    private static final int DEFAULT_SCREEN_OFF_TIMEOUT = 15 * 1000;\n"
        "    private static final int MINIMUM_SCREEN_OFF_TIMEOUT = 10 * 1000;",
        "    // Summarizes the user activity state.\n"
        "    private static final int USER_ACTIVITY_SCREEN_BRIGHT = 1 << 0;\n"
        "    private static final int USER_ACTIVITY_SCREEN_DIM = 1 << 1;\n"
        "    private static final int USER_ACTIVITY_BUTTON_BRIGHT = 1 << 2; // jbr [C103]\n\n"
        "    // Default and minimum screen off timeout in milliseconds.\n"
        "    private static final int DEFAULT_SCREEN_OFF_TIMEOUT = 15 * 1000;\n"
        "    private static final int MINIMUM_SCREEN_OFF_TIMEOUT = 10 * 1000;\n\n"
        "    // Button backlight timeout after last user activity in milliseconds.\n"
        "    private static final int BUTTON_ON_DURATION = 5 * 1000; // jbr [C103]",
    ),
    (
        "    private LightsService.Light mAttentionLight;",
        "    private LightsService.Light mAttentionLight;\n"
        "    private LightsService.Light mButtonsLight; // jbr [C103]",
    ),
    (
        "    private int mScreenBrightnessOverrideFromWindowManager = -1;",
        "    private int mScreenBrightnessOverrideFromWindowManager = -1;\n"
        "    private int mButtonBrightnessOverrideFromWindowManager = -1; // jbr [C103]\n"
        "    private int mButtonBrightness = -1; // jbr [C103]",
    ),
    (
        "            mAttentionLight = mLightsService.getLight(LightsService.LIGHT_ID_ATTENTION);",
        "            mAttentionLight = mLightsService.getLight(LightsService.LIGHT_ID_ATTENTION);\n"
        "            mButtonsLight = mLightsService.getLight(LightsService.LIGHT_ID_BUTTONS); // jbr [C103]",
    ),
    (
        "                    if (now < nextTimeout) {\n"
        "                        mUserActivitySummary |= USER_ACTIVITY_SCREEN_BRIGHT;\n"
        "                    } else {",
        "                    if (now < nextTimeout) {\n"
        "                        mUserActivitySummary |= USER_ACTIVITY_SCREEN_BRIGHT;\n"
        "                        final long buttonTimeout = mLastUserActivityTime + BUTTON_ON_DURATION;\n"
        "                        if (now < buttonTimeout) { // jbr [C103]\n"
        "                            mUserActivitySummary |= USER_ACTIVITY_BUTTON_BRIGHT;\n"
        "                            if (buttonTimeout < nextTimeout) {\n"
        "                                nextTimeout = buttonTimeout;\n"
        "                            }\n"
        "                        }\n"
        "                    } else {",
    ),
    (
        "        if ((dirty & (DIRTY_WAKE_LOCKS | DIRTY_USER_ACTIVITY | DIRTY_WAKEFULNESS\n"
        "                | DIRTY_ACTUAL_DISPLAY_POWER_STATE_UPDATED | DIRTY_BOOT_COMPLETED\n"
        "                | DIRTY_SETTINGS | DIRTY_SCREEN_ON_BLOCKER_RELEASED)) != 0) {",
        "        if ((dirty & (DIRTY_WAKE_LOCKS | DIRTY_USER_ACTIVITY | DIRTY_WAKEFULNESS\n"
        "                | DIRTY_ACTUAL_DISPLAY_POWER_STATE_UPDATED | DIRTY_BOOT_COMPLETED\n"
        "                | DIRTY_SETTINGS | DIRTY_SCREEN_ON_BLOCKER_RELEASED\n"
        "                | DIRTY_PROXIMITY_POSITIVE)) != 0) {",
    ),
    (
        "            mDisplayReady = mDisplayPowerController.requestPowerState(mDisplayPowerRequest,\n"
        "                    mRequestWaitForNegativeProximity);\n"
        "            mRequestWaitForNegativeProximity = false;",
        "            mDisplayReady = mDisplayPowerController.requestPowerState(mDisplayPowerRequest,\n"
        "                    mRequestWaitForNegativeProximity);\n"
        "            mRequestWaitForNegativeProximity = false;\n\n"
        "            int newButtonBrightness = 0; // jbr [C103]\n"
        "            if (mWakefulness == WAKEFULNESS_AWAKE\n"
        "                    && newScreenState == DisplayPowerRequest.SCREEN_STATE_BRIGHT\n"
        "                    && !mProximityPositive\n"
        "                    && mButtonBrightnessOverrideFromWindowManager != 0\n"
        "                    && ((mUserActivitySummary & USER_ACTIVITY_BUTTON_BRIGHT) != 0\n"
        "                            || (mWakeLockSummary & WAKE_LOCK_BUTTON_BRIGHT) != 0)) {\n"
        "                newButtonBrightness = isValidBrightness(mButtonBrightnessOverrideFromWindowManager)\n"
        "                        ? mButtonBrightnessOverrideFromWindowManager\n"
        "                        : PowerManager.BRIGHTNESS_ON;\n"
        "            }\n"
        "            if (newButtonBrightness != mButtonBrightness) {\n"
        "                mButtonBrightness = newButtonBrightness;\n"
        "                mHandler.removeMessages(MSG_UPDATE_BUTTON_LIGHT);\n"
        "                Message msg = mHandler.obtainMessage(MSG_UPDATE_BUTTON_LIGHT,\n"
        "                        newButtonBrightness, 0);\n"
        "                msg.setAsynchronous(true);\n"
        "                mHandler.sendMessage(msg);\n"
        "            }",
    ),
    (
        "    public void setButtonBrightnessOverrideFromWindowManager(int brightness) {\n"
        "        // Do nothing.\n"
        "        // Button lights are not currently supported in the new implementation.\n"
        "        mContext.enforceCallingOrSelfPermission(android.Manifest.permission.DEVICE_POWER, null);\n"
        "    }",
        "    public void setButtonBrightnessOverrideFromWindowManager(int brightness) {\n"
        "        mContext.enforceCallingOrSelfPermission(android.Manifest.permission.DEVICE_POWER, null);\n\n"
        "        final long ident = Binder.clearCallingIdentity();\n"
        "        try {\n"
        "            setButtonBrightnessOverrideFromWindowManagerInternal(brightness);\n"
        "        } finally {\n"
        "            Binder.restoreCallingIdentity(ident);\n"
        "        }\n"
        "    }\n\n"
        "    private void setButtonBrightnessOverrideFromWindowManagerInternal(int brightness) {\n"
        "        synchronized (mLock) {\n"
        "            if (mButtonBrightnessOverrideFromWindowManager != brightness) {\n"
        "                mButtonBrightnessOverrideFromWindowManager = brightness;\n"
        "                mDirty |= DIRTY_SETTINGS;\n"
        "                updatePowerStateLocked();\n"
        "            }\n"
        "        }\n"
        "    }\n\n"
        "    private void handleUpdateButtonLight(int brightness) {\n"
        "        final LightsService.Light light;\n"
        "        synchronized (mLock) {\n"
        "            if (!mSystemReady) {\n"
        "                return;\n"
        "            }\n"
        "            light = mButtonsLight;\n"
        "        }\n"
        "        if (light != null) {\n"
        "            if (brightness > 0) {\n"
        "                light.setBrightness(brightness);\n"
        "            } else {\n"
        "                light.turnOff();\n"
        "            }\n"
        "        }\n"
        "    }",
    ),
    (
        "            pw.println(\"  mHoldingWakeLockSuspendBlocker=\" + mHoldingWakeLockSuspendBlocker);",
        "            pw.println(\"  mHoldingWakeLockSuspendBlocker=\" + mHoldingWakeLockSuspendBlocker);\n"
        "            pw.println(\"  mButtonBrightness=\" + mButtonBrightness);",
    ),
    (
        "                case MSG_CHECK_IF_BOOT_ANIMATION_FINISHED:\n"
        "                    checkIfBootAnimationFinished();\n"
        "                    break;\n"
        "            }",
        "                case MSG_CHECK_IF_BOOT_ANIMATION_FINISHED:\n"
        "                    checkIfBootAnimationFinished();\n"
        "                    break;\n"
        "                case MSG_UPDATE_BUTTON_LIGHT:\n"
        "                    handleUpdateButtonLight(msg.arg1);\n"
        "                    break;\n"
        "            }",
    ),
], "jbr [C103]")
