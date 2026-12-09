/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.view.autofill;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Rect;
import android.view.View;

/**
 * jbr [compat API 26], hand-written. There is no autofill service on this platform, so the manager exists
 * (apps call getSystemService(AutofillManager.class) unconditionally) but always reports "disabled / unsupported".
 */
public final class AutofillManager {
    public static final int FLAG_ADD_CLIENT_ENABLED = 0x1;
    public static final String EXTRA_ASSIST_STRUCTURE = "android.view.autofill.extra.ASSIST_STRUCTURE";
    public static final String EXTRA_AUTHENTICATION_RESULT = "android.view.autofill.extra.AUTHENTICATION_RESULT";
    public static final String EXTRA_CLIENT_STATE = "android.view.autofill.extra.CLIENT_STATE";

    private final Context mContext;
    /** @hide */
    public AutofillManager(Context context) { mContext = context; }

    public void requestAutofill(View view) { }
    public void requestAutofill(View view, int virtualId, Rect absBounds) { }
    public void notifyViewEntered(View view) { }
    public void notifyViewEntered(View view, int virtualId, Rect absBounds) { }
    public void notifyViewExited(View view) { }
    public void notifyViewExited(View view, int virtualId) { }
    public void notifyViewVisibilityChanged(View view, boolean isVisible) { }
    public void notifyViewVisibilityChanged(View view, int virtualId, boolean isVisible) { }
    public void notifyValueChanged(View view) { }
    public void notifyValueChanged(View view, int virtualId, AutofillValue value) { }
    public void commit() { }
    public void cancel() { }
    public void disableAutofillServices() { }
    public boolean hasEnabledAutofillServices() { return false; }
    public boolean isAutofillSupported() { return false; }
    public boolean isEnabled() { return false; }
    public ComponentName getAutofillServiceComponentName() { return null; }
    public CharSequence getUserDataId() { return null; }
    public void registerCallback(AutofillCallback callback) { }
    public void unregisterCallback(AutofillCallback callback) { }

    /** Callback for autofill related events. */
    public abstract static class AutofillCallback {
        public static final int EVENT_INPUT_SHOWN = 1;
        public static final int EVENT_INPUT_HIDDEN = 2;
        public static final int EVENT_INPUT_UNAVAILABLE = 3;
        public void onAutofillEvent(View view, int event) { }
        public void onAutofillEvent(View view, int virtualId, int event) { }
    }
}
