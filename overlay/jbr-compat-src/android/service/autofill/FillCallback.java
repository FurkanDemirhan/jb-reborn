/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

/**
 * jbr [compat API 26]: API shape only. No fill request is delivered on this ROM, so the callback
 * is never handed to an app and both methods do nothing.
 * @hide
 */
public final class FillCallback {
    private FillCallback() {
    }

    public void onSuccess(FillResponse response) {
    }

    public void onFailure(CharSequence message) {
    }
}
