/* Licensed under the Apache License, Version 2.0. */

package android.accessibilityservice;

import android.os.Handler;
import android.os.Looper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * jbr [compat API 26] [AC197]: hand-written; the button lives in SystemUI.
 * @hide
 */
public final class AccessibilityButtonController {
    private final LinkedHashMap<AccessibilityButtonCallback, Handler> mCallbacks =
            new LinkedHashMap<AccessibilityButtonCallback, Handler>();
    private volatile boolean mAvailable;

    public boolean isAccessibilityButtonAvailable() { return mAvailable; }

    public void registerAccessibilityButtonCallback(AccessibilityButtonCallback callback) {
        registerAccessibilityButtonCallback(callback, new Handler(Looper.getMainLooper()));
    }

    public void registerAccessibilityButtonCallback(AccessibilityButtonCallback callback, Handler handler) {
        if (callback == null || handler == null) return;
        synchronized (mCallbacks) {
            mCallbacks.put(callback, handler);
        }
    }

    public void unregisterAccessibilityButtonCallback(AccessibilityButtonCallback callback) {
        synchronized (mCallbacks) {
            mCallbacks.remove(callback);
        }
    }

    /** 0 unavailable, 1 available, 2 clicked. */
    void jbrEvent(final int what) {
        if (what != 2) mAvailable = what == 1;
        synchronized (mCallbacks) {
            for (Map.Entry<AccessibilityButtonCallback, Handler> entry : mCallbacks.entrySet()) {
                final AccessibilityButtonCallback callback = entry.getKey();
                entry.getValue().post(new Runnable() {
                    public void run() {
                        if (what == 2) callback.onClicked(AccessibilityButtonController.this);
                        else callback.onAvailabilityChanged(AccessibilityButtonController.this, what == 1);
                    }
                });
            }
        }
    }

    /**
     * jbr [compat API 26]. @hide
     */
    public static abstract class AccessibilityButtonCallback {
        public AccessibilityButtonCallback() { }
        public void onAvailabilityChanged(AccessibilityButtonController controller, boolean available) { }
        public void onClicked(AccessibilityButtonController controller) { }
    }
}
