/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.os.RemoteException;

/**
 * jbr [compat API 26]: answer of AutofillService.onFillRequest.
 * @hide
 */
public final class FillCallback {
    private final IFillCallback mCallback;
    private final int mRequestId;
    private boolean mCalled;

    FillCallback(IFillCallback callback, int requestId) {
        mCallback = callback;
        mRequestId = requestId;
    }

    public void onSuccess(FillResponse response) {
        called();
        if (response != null) {
            response.setRequestId(mRequestId);
        }
        try {
            mCallback.onSuccess(response);
        } catch (RemoteException e) {
            // the system is gone
        }
    }

    public void onFailure(CharSequence message) {
        called();
        try {
            mCallback.onFailure(mRequestId);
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
