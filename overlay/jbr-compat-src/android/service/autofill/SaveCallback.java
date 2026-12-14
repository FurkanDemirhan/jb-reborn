/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.content.IntentSender;

/**
 * jbr [compat API 26]: API shape only. No save request is delivered on this ROM, so the callback
 * is never handed to an app and all methods do nothing.
 * @hide
 */
public final class SaveCallback {
    private SaveCallback() {
    }

    public void onSuccess() {
    }

    public void onSuccess(IntentSender intentSender) {
    }

    public void onFailure(CharSequence message) {
    }
}
