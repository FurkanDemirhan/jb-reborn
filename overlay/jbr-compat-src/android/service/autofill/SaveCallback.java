/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.content.IntentSender;
import android.os.RemoteException;

/**
 * jbr [compat API 26]: answer of AutofillService.onSaveRequest.
 * @hide
 */
public final class SaveCallback {
    private final ISaveCallback mCallback;
    private boolean mCalled;

    SaveCallback(ISaveCallback callback) {
        mCallback = callback;
    }

    public void onSuccess() {
        onSuccess(null);
    }

    public void onSuccess(IntentSender intentSender) {
        called();
        try {
            mCallback.onSuccess(intentSender);
        } catch (RemoteException e) {
            // the system is gone
        }
    }

    public void onFailure(CharSequence message) {
        called();
        try {
            mCallback.onFailure();
        } catch (RemoteException e) {
            // the system is gone
        }
    }

    private void called() {
        if (mCalled) {
            throw new IllegalStateException("Already called");
        }
        mCalled = true;
    }
}
