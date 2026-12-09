#!/usr/bin/env python3
"""C105 (docs/04 AC86, docs/09 #12): Opt-in edge-swipe back gesture (Settings.System
jbr_gesture_back, default 0).
When enabled, registers a passive InputEventReceiver on monitorInput("JbrEdgeBack")
that detects inward single-finger horizontal swipes (>40dp, <=800ms) starting within
12dp of the left or right display edge and injects KEYCODE_BACK via InputManager.
Zero monitor channel or touch overhead when disabled (0).
Apply when no build runs; commit on jbr-dev in frameworks/base and packages/apps/Settings."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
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
    FB + "policy/src/com/android/internal/policy/impl/PhoneWindowManager.java",
    [
        (
            "import android.graphics.PixelFormat;\n"
            "import android.graphics.Rect;\n"
            "import android.media.AudioManager;",
            "import android.graphics.PixelFormat;\n"
            "import android.graphics.Rect;\n"
            "import android.hardware.input.InputManager;\n"
            "import android.media.AudioManager;",
        ),
        (
            "    int mPointerLocationMode = 0; // guarded by mLock",
            "    int mPointerLocationMode = 0; // guarded by mLock\n"
            "    int mGestureBackMode = 0; // jbr [C105]: guarded by mLock\n\n"
            "    // jbr [C105]: Settings.System key (default 0)\n"
            "    private static final String JBR_GESTURE_BACK = \"jbr_gesture_back\";",
        ),
        (
            "    // Pointer location view state, only modified on the mHandler Looper.\n"
            "    PointerLocationInputEventReceiver mPointerLocationInputEventReceiver;\n"
            "    PointerLocationView mPointerLocationView;\n"
            "    InputChannel mPointerLocationInputChannel;",
            "    // Pointer location view state, only modified on the mHandler Looper.\n"
            "    PointerLocationInputEventReceiver mPointerLocationInputEventReceiver;\n"
            "    PointerLocationView mPointerLocationView;\n"
            "    InputChannel mPointerLocationInputChannel;\n\n"
            "    // jbr [C105]: Edge-swipe back gesture monitor, only active when jbr_gesture_back != 0.\n"
            "    private final class JbrGestureBackInputEventReceiver extends InputEventReceiver {\n"
            "        private static final float EDGE_DP = 12.0f;\n"
            "        private static final float SWIPE_DP = 40.0f;\n"
            "        private static final long MAX_SWIPE_MS = 800L;\n\n"
            "        private boolean mTracking;\n"
            "        private boolean mFromLeft;\n"
            "        private int mActivePointerId = -1;\n"
            "        private float mDownX;\n"
            "        private float mDownY;\n"
            "        private long mDownTime;\n\n"
            "        public JbrGestureBackInputEventReceiver(InputChannel inputChannel, Looper looper) {\n"
            "            super(inputChannel, looper);\n"
            "        }\n\n"
            "        @Override\n"
            "        public void onInputEvent(InputEvent event) {\n"
            "            try {\n"
            "                if (event instanceof MotionEvent\n"
            "                        && (event.getSource() & InputDevice.SOURCE_CLASS_POINTER) != 0) {\n"
            "                    handleMotion((MotionEvent) event);\n"
            "                }\n"
            "            } finally {\n"
            "                // Passive monitor: never swallow events from apps or scrcpy.\n"
            "                finishInputEvent(event, false);\n"
            "            }\n"
            "        }\n\n"
            "        private void handleMotion(MotionEvent ev) {\n"
            "            final int action = ev.getActionMasked();\n"
            "            final float density = mContext.getResources().getDisplayMetrics().density;\n"
            "            final int width = mContext.getResources().getDisplayMetrics().widthPixels;\n"
            "            if (action == MotionEvent.ACTION_DOWN) {\n"
            "                final float x = ev.getRawX();\n"
            "                final float edgePx = EDGE_DP * density;\n"
            "                mTracking = ev.getPointerCount() == 1 && width > 0\n"
            "                        && (x <= edgePx || x >= width - edgePx);\n"
            "                if (mTracking) {\n"
            "                    mFromLeft = x <= edgePx;\n"
            "                    mActivePointerId = ev.getPointerId(0);\n"
            "                    mDownX = x;\n"
            "                    mDownY = ev.getRawY();\n"
            "                    mDownTime = ev.getEventTime();\n"
            "                }\n"
            "                return;\n"
            "            }\n"
            "            if (!mTracking) {\n"
            "                return;\n"
            "            }\n"
            "            if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_CANCEL) {\n"
            "                mTracking = false;\n"
            "                return;\n"
            "            }\n"
            "            if (ev.findPointerIndex(mActivePointerId) < 0) {\n"
            "                mTracking = false;\n"
            "                return;\n"
            "            }\n"
            "            final long dt = ev.getEventTime() - mDownTime;\n"
            "            final float dx = mFromLeft ? (ev.getRawX() - mDownX) : (mDownX - ev.getRawX());\n"
            "            final float dy = Math.abs(ev.getRawY() - mDownY);\n"
            "            if (dt > MAX_SWIPE_MS || dy > Math.max(SWIPE_DP * density, Math.abs(dx) * 0.8f)) {\n"
            "                mTracking = false;\n"
            "                return;\n"
            "            }\n"
            "            if (action == MotionEvent.ACTION_UP) {\n"
            "                mTracking = false;\n"
            "                if (dx >= SWIPE_DP * density && dx > dy * 1.5f) {\n"
            "                    injectBackKey();\n"
            "                }\n"
            "            }\n"
            "        }\n\n"
            "        private void injectBackKey() {\n"
            "            final long now = SystemClock.uptimeMillis();\n"
            "            final InputManager im = InputManager.getInstance();\n"
            "            final int flags = KeyEvent.FLAG_FROM_SYSTEM | KeyEvent.FLAG_VIRTUAL_HARD_KEY;\n"
            "            im.injectInputEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK,\n"
            "                    0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags, InputDevice.SOURCE_KEYBOARD),\n"
            "                    InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);\n"
            "            im.injectInputEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK,\n"
            "                    0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags, InputDevice.SOURCE_KEYBOARD),\n"
            "                    InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);\n"
            "        }\n"
            "    }\n\n"
            "    JbrGestureBackInputEventReceiver mGestureBackInputEventReceiver;\n"
            "    InputChannel mGestureBackInputChannel;",
        ),
        (
            "    private static final int MSG_DISPATCH_MEDIA_KEY_WITH_WAKE_LOCK = 3;\n"
            "    private static final int MSG_DISPATCH_MEDIA_KEY_REPEAT_WITH_WAKE_LOCK = 4;\n\n"
            "    private class PolicyHandler extends Handler {\n"
            "        @Override\n"
            "        public void handleMessage(Message msg) {\n"
            "            switch (msg.what) {\n"
            "                case MSG_ENABLE_POINTER_LOCATION:\n"
            "                    enablePointerLocation();\n"
            "                    break;\n"
            "                case MSG_DISABLE_POINTER_LOCATION:\n"
            "                    disablePointerLocation();\n"
            "                    break;\n"
            "                case MSG_DISPATCH_MEDIA_KEY_WITH_WAKE_LOCK:\n"
            "                    dispatchMediaKeyWithWakeLock((KeyEvent)msg.obj);\n"
            "                    break;\n"
            "                case MSG_DISPATCH_MEDIA_KEY_REPEAT_WITH_WAKE_LOCK:\n"
            "                    dispatchMediaKeyRepeatWithWakeLock((KeyEvent)msg.obj);\n"
            "                    break;\n"
            "            }\n"
            "        }\n"
            "    }",
            "    private static final int MSG_DISPATCH_MEDIA_KEY_WITH_WAKE_LOCK = 3;\n"
            "    private static final int MSG_DISPATCH_MEDIA_KEY_REPEAT_WITH_WAKE_LOCK = 4;\n"
            "    private static final int MSG_ENABLE_GESTURE_BACK = 5;\n"
            "    private static final int MSG_DISABLE_GESTURE_BACK = 6;\n\n"
            "    private class PolicyHandler extends Handler {\n"
            "        @Override\n"
            "        public void handleMessage(Message msg) {\n"
            "            switch (msg.what) {\n"
            "                case MSG_ENABLE_POINTER_LOCATION:\n"
            "                    enablePointerLocation();\n"
            "                    break;\n"
            "                case MSG_DISABLE_POINTER_LOCATION:\n"
            "                    disablePointerLocation();\n"
            "                    break;\n"
            "                case MSG_DISPATCH_MEDIA_KEY_WITH_WAKE_LOCK:\n"
            "                    dispatchMediaKeyWithWakeLock((KeyEvent)msg.obj);\n"
            "                    break;\n"
            "                case MSG_DISPATCH_MEDIA_KEY_REPEAT_WITH_WAKE_LOCK:\n"
            "                    dispatchMediaKeyRepeatWithWakeLock((KeyEvent)msg.obj);\n"
            "                    break;\n"
            "                case MSG_ENABLE_GESTURE_BACK:\n"
            "                    enableGestureBack();\n"
            "                    break;\n"
            "                case MSG_DISABLE_GESTURE_BACK:\n"
            "                    disableGestureBack();\n"
            "                    break;\n"
            "            }\n"
            "        }\n"
            "    }",
        ),
        (
            "            resolver.registerContentObserver(Settings.System.getUriFor(\n"
            "                    \"fancy_rotation_anim\"), false, this,\n"
            "                    UserHandle.USER_ALL);\n"
            "            updateSettings();",
            "            resolver.registerContentObserver(Settings.System.getUriFor(\n"
            "                    \"fancy_rotation_anim\"), false, this,\n"
            "                    UserHandle.USER_ALL);\n"
            "            resolver.registerContentObserver(Settings.System.getUriFor(\n"
            "                    JBR_GESTURE_BACK), false, this,\n"
            "                    UserHandle.USER_ALL);\n"
            "            updateSettings();",
        ),
        (
            "            if (mSystemReady) {\n"
            "                int pointerLocation = Settings.System.getIntForUser(resolver,\n"
            "                        Settings.System.POINTER_LOCATION, 0, UserHandle.USER_CURRENT);\n"
            "                if (mPointerLocationMode != pointerLocation) {\n"
            "                    mPointerLocationMode = pointerLocation;\n"
            "                    mHandler.sendEmptyMessage(pointerLocation != 0 ?\n"
            "                            MSG_ENABLE_POINTER_LOCATION : MSG_DISABLE_POINTER_LOCATION);\n"
            "                }\n"
            "            }",
            "            if (mSystemReady) {\n"
            "                int pointerLocation = Settings.System.getIntForUser(resolver,\n"
            "                        Settings.System.POINTER_LOCATION, 0, UserHandle.USER_CURRENT);\n"
            "                if (mPointerLocationMode != pointerLocation) {\n"
            "                    mPointerLocationMode = pointerLocation;\n"
            "                    mHandler.sendEmptyMessage(pointerLocation != 0 ?\n"
            "                            MSG_ENABLE_POINTER_LOCATION : MSG_DISABLE_POINTER_LOCATION);\n"
            "                }\n"
            "                int gestureBack = Settings.System.getIntForUser(resolver,\n"
            "                        JBR_GESTURE_BACK, 0, UserHandle.USER_CURRENT);\n"
            "                if (mGestureBackMode != gestureBack) {\n"
            "                    mGestureBackMode = gestureBack;\n"
            "                    mHandler.sendEmptyMessage(gestureBack != 0 ?\n"
            "                            MSG_ENABLE_GESTURE_BACK : MSG_DISABLE_GESTURE_BACK);\n"
            "                }\n"
            "            }",
        ),
        (
            "        if (mPointerLocationView != null) {\n"
            "            WindowManager wm = (WindowManager)\n"
            "                    mContext.getSystemService(Context.WINDOW_SERVICE);\n"
            "            wm.removeView(mPointerLocationView);\n"
            "            mPointerLocationView = null;\n"
            "        }\n"
            "    }",
            "        if (mPointerLocationView != null) {\n"
            "            WindowManager wm = (WindowManager)\n"
            "                    mContext.getSystemService(Context.WINDOW_SERVICE);\n"
            "            wm.removeView(mPointerLocationView);\n"
            "            mPointerLocationView = null;\n"
            "        }\n"
            "    }\n\n"
            "    private void enableGestureBack() {\n"
            "        if (mGestureBackInputEventReceiver == null) {\n"
            "            mGestureBackInputChannel = mWindowManagerFuncs.monitorInput(\"JbrEdgeBack\");\n"
            "            mGestureBackInputEventReceiver = new JbrGestureBackInputEventReceiver(\n"
            "                    mGestureBackInputChannel, Looper.myLooper());\n"
            "        }\n"
            "    }\n\n"
            "    private void disableGestureBack() {\n"
            "        if (mGestureBackInputEventReceiver != null) {\n"
            "            mGestureBackInputEventReceiver.dispose();\n"
            "            mGestureBackInputEventReceiver = null;\n"
            "        }\n"
            "        if (mGestureBackInputChannel != null) {\n"
            "            mGestureBackInputChannel.dispose();\n"
            "            mGestureBackInputChannel = null;\n"
            "        }\n"
            "    }",
        ),
    ],
    "jbr [C105]",
)

patch(
    ST + "src/com/android/settings/JbrSettings.java",
    [
        (
            "    /** Settings.System key, also read by PhoneWindowManager and ViewConfiguration. */\n"
            "    public static final String KEY_MENU_KEY_RECENTS = \"jbr_menu_key_recents\";\n\n"
            "    private CheckBoxPreference mMenuRecents;",
            "    /** Settings.System key, also read by PhoneWindowManager and ViewConfiguration. */\n"
            "    public static final String KEY_MENU_KEY_RECENTS = \"jbr_menu_key_recents\";\n\n"
            "    private CheckBoxPreference mMenuRecents;\n\n"
            "    /** jbr [C105]: Settings.System key read by PhoneWindowManager: 1 = 12dp edge-swipe injects KEYCODE_BACK. */\n"
            "    public static final String KEY_GESTURE_BACK = \"jbr_gesture_back\";\n"
            "    private CheckBoxPreference mGestureBack;",
        ),
        (
            "        mMenuRecents.setPersistent(false);\n"
            "        mMenuRecents.setOnPreferenceChangeListener(this);\n"
            "        buttons.addPreference(mMenuRecents);",
            "        mMenuRecents.setPersistent(false);\n"
            "        mMenuRecents.setOnPreferenceChangeListener(this);\n"
            "        buttons.addPreference(mMenuRecents);\n\n"
            "        mGestureBack = new CheckBoxPreference(getActivity());\n"
            "        mGestureBack.setKey(KEY_GESTURE_BACK);\n"
            "        mGestureBack.setTitle(\"Edge-swipe back gesture\");\n"
            "        mGestureBack.setSummary(\"Swipe inward from the left or right screen edge (12 dp) to press Back.\");\n"
            "        mGestureBack.setPersistent(false);\n"
            "        mGestureBack.setOnPreferenceChangeListener(this);\n"
            "        buttons.addPreference(mGestureBack);",
        ),
        (
            "        mMenuRecents.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_MENU_KEY_RECENTS, 0) == 1);",
            "        mMenuRecents.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_MENU_KEY_RECENTS, 0) == 1);\n"
            "        mGestureBack.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_GESTURE_BACK, 0) == 1);",
        ),
        (
            "        if (preference == mMenuRecents) {\n"
            "            Settings.System.putInt(cr, KEY_MENU_KEY_RECENTS, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }",
            "        if (preference == mMenuRecents) {\n"
            "            Settings.System.putInt(cr, KEY_MENU_KEY_RECENTS, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }\n"
            "        if (preference == mGestureBack) {\n"
            "            Settings.System.putInt(cr, KEY_GESTURE_BACK, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }",
        ),
    ],
    "jbr [C105]",
)
