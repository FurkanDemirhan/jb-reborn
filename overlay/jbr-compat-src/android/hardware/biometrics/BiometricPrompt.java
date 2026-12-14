/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.biometrics;

import android.content.Context;
import android.content.DialogInterface;
import android.os.CancellationSignal;

import java.security.Signature;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;
import javax.crypto.Mac;

/**
 * jbr [compat API 28], hand-written: manages a system-provided biometric dialog. This platform
 * has no biometric hardware, so authentication always ends with
 * {@link #BIOMETRIC_ERROR_HW_NOT_PRESENT} delivered to the callback - it never throws.
 */
public class BiometricPrompt {
    /* Error codes from android.hardware.biometrics.BiometricConstants. */
    public static final int BIOMETRIC_ERROR_HW_UNAVAILABLE = 1;
    public static final int BIOMETRIC_ERROR_UNABLE_TO_PROCESS = 2;
    public static final int BIOMETRIC_ERROR_TIMEOUT = 3;
    public static final int BIOMETRIC_ERROR_NO_SPACE = 4;
    public static final int BIOMETRIC_ERROR_CANCELED = 5;
    public static final int BIOMETRIC_ERROR_LOCKOUT = 7;
    public static final int BIOMETRIC_ERROR_VENDOR = 8;
    public static final int BIOMETRIC_ERROR_LOCKOUT_PERMANENT = 9;
    public static final int BIOMETRIC_ERROR_USER_CANCELED = 10;
    public static final int BIOMETRIC_ERROR_NO_BIOMETRICS = 11;
    public static final int BIOMETRIC_ERROR_HW_NOT_PRESENT = 12;
    public static final int BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL = 14;

    /* Acquisition codes. */
    public static final int BIOMETRIC_ACQUIRED_GOOD = 0;
    public static final int BIOMETRIC_ACQUIRED_PARTIAL = 1;
    public static final int BIOMETRIC_ACQUIRED_INSUFFICIENT = 2;
    public static final int BIOMETRIC_ACQUIRED_IMAGER_DIRTY = 3;
    public static final int BIOMETRIC_ACQUIRED_TOO_SLOW = 4;
    public static final int BIOMETRIC_ACQUIRED_TOO_FAST = 5;

    private final Context mContext;
    private final CharSequence mTitle;
    private final CharSequence mSubtitle;
    private final CharSequence mDescription;
    private final CharSequence mNegativeText;
    private final Executor mNegativeExecutor;
    private final DialogInterface.OnClickListener mNegativeListener;
    private final boolean mConfirmationRequired;
    private final boolean mDeviceCredentialAllowed;

    /** @hide */
    public BiometricPrompt(Context context, CharSequence title, CharSequence subtitle,
            CharSequence description, CharSequence negativeText, Executor negativeExecutor,
            DialogInterface.OnClickListener negativeListener, boolean confirmationRequired,
            boolean deviceCredentialAllowed) {
        mContext = context;
        mTitle = title;
        mSubtitle = subtitle;
        mDescription = description;
        mNegativeText = negativeText;
        mNegativeExecutor = negativeExecutor;
        mNegativeListener = negativeListener;
        mConfirmationRequired = confirmationRequired;
        mDeviceCredentialAllowed = deviceCredentialAllowed;
    }

    /**
     * A builder that collects arguments to be shown on the system-provided biometric dialog.
     */
    public static class Builder {
        private final Context mContext;
        private CharSequence mTitle;
        private CharSequence mSubtitle;
        private CharSequence mDescription;
        private CharSequence mNegativeText;
        private Executor mNegativeExecutor;
        private DialogInterface.OnClickListener mNegativeListener;
        private boolean mConfirmationRequired = true;
        private boolean mDeviceCredentialAllowed = false;

        /** Creates a builder for a biometric dialog. */
        public Builder(Context context) {
            mContext = context;
        }

        /** Required: set the title to display. */
        public Builder setTitle(CharSequence title) {
            mTitle = title;
            return this;
        }

        /** Optional: set the subtitle to display. */
        public Builder setSubtitle(CharSequence subtitle) {
            mSubtitle = subtitle;
            return this;
        }

        /** Optional: set the description to display. */
        public Builder setDescription(CharSequence description) {
            mDescription = description;
            return this;
        }

        /** Required (unless device credential is allowed): set the negative button. */
        public Builder setNegativeButton(CharSequence text, Executor executor,
                DialogInterface.OnClickListener listener) {
            mNegativeText = text;
            mNegativeExecutor = executor;
            mNegativeListener = listener;
            return this;
        }

        /** Optional: hint whether user confirmation is required after authentication. */
        public Builder setConfirmationRequired(boolean requireConfirmation) {
            mConfirmationRequired = requireConfirmation;
            return this;
        }

        /** Optional: fall back to the device PIN/pattern/password. Defaults to false. */
        public Builder setDeviceCredentialAllowed(boolean allowed) {
            mDeviceCredentialAllowed = allowed;
            return this;
        }

        /** Creates a {@link BiometricPrompt}. */
        public BiometricPrompt build() {
            return new BiometricPrompt(mContext, mTitle, mSubtitle, mDescription, mNegativeText,
                    mNegativeExecutor, mNegativeListener, mConfirmationRequired,
                    mDeviceCredentialAllowed);
        }
    }

    /**
     * A wrapper class for the crypto objects supported by BiometricPrompt.
     */
    public static final class CryptoObject {
        private final Object mCrypto;

        public CryptoObject(Signature signature) {
            mCrypto = signature;
        }

        public CryptoObject(Cipher cipher) {
            mCrypto = cipher;
        }

        public CryptoObject(Mac mac) {
            mCrypto = mac;
        }

        /** @return the Signature object or null if this doesn't contain one. */
        public Signature getSignature() {
            return mCrypto instanceof Signature ? (Signature) mCrypto : null;
        }

        /** @return the Cipher object or null if this doesn't contain one. */
        public Cipher getCipher() {
            return mCrypto instanceof Cipher ? (Cipher) mCrypto : null;
        }

        /** @return the Mac object or null if this doesn't contain one. */
        public Mac getMac() {
            return mCrypto instanceof Mac ? (Mac) mCrypto : null;
        }
    }

    /**
     * Container for callback data from {@link #authenticate}.
     */
    public static class AuthenticationResult {
        private final CryptoObject mCryptoObject;

        /** @hide */
        public AuthenticationResult(CryptoObject crypto) {
            mCryptoObject = crypto;
        }

        /** @return the crypto object provided to authenticate(). */
        public CryptoObject getCryptoObject() {
            return mCryptoObject;
        }
    }

    /**
     * Callback structure provided to {@link #authenticate}. Users must provide an
     * implementation of this for listening to authentication events.
     */
    public abstract static class AuthenticationCallback {
        /** Called when an unrecoverable error has been encountered. */
        public void onAuthenticationError(int errorCode, CharSequence errString) { }

        /** Called when a recoverable error has been encountered. */
        public void onAuthenticationHelp(int helpCode, CharSequence helpString) { }

        /** Called when a biometric is recognized. */
        public void onAuthenticationSucceeded(AuthenticationResult result) { }

        /** Called when a biometric is valid but not recognized. */
        public void onAuthenticationFailed() { }

        /** @hide Called when a biometric has been acquired, but not processed yet. */
        public void onAuthenticationAcquired(int acquireInfo) { }
    }

    /**
     * Authenticate without a crypto object. No biometric hardware exists here, so the callback
     * receives {@link #BIOMETRIC_ERROR_HW_NOT_PRESENT}.
     */
    public void authenticate(CancellationSignal cancel, Executor executor,
            AuthenticationCallback callback) {
        authenticateInternal(null, cancel, executor, callback);
    }

    /**
     * Authenticate with a crypto object. No biometric hardware exists here, so the callback
     * receives {@link #BIOMETRIC_ERROR_HW_NOT_PRESENT}.
     */
    public void authenticate(CryptoObject crypto, CancellationSignal cancel, Executor executor,
            AuthenticationCallback callback) {
        authenticateInternal(crypto, cancel, executor, callback);
    }

    private void authenticateInternal(CryptoObject crypto, CancellationSignal cancel,
            Executor executor, AuthenticationCallback callback) {
        if (callback == null) {
            return;
        }
        final int error;
        final CharSequence message;
        if (cancel != null && cancel.isCanceled()) {
            error = BIOMETRIC_ERROR_CANCELED;
            message = "Authentication canceled";
        } else {
            error = BIOMETRIC_ERROR_HW_NOT_PRESENT;
            message = "Biometric hardware not available";
        }
        final AuthenticationCallback cb = callback;
        final int code = error;
        Runnable deliver = new Runnable() {
            public void run() {
                cb.onAuthenticationError(code, message);
            }
        };
        if (executor != null) {
            executor.execute(deliver);
        } else {
            deliver.run();
        }
    }

    /**
     * The negative button listener, invoked when the dialog would be dismissed with the
     * negative button (kept for API parity; this dialog never shows).
     * @hide
     */
    public void onNegativeButtonPressed() {
        if (mNegativeListener != null) {
            Runnable r = new Runnable() {
                public void run() {
                    mNegativeListener.onClick(null, DialogInterface.BUTTON_NEGATIVE);
                }
            };
            if (mNegativeExecutor != null) {
                mNegativeExecutor.execute(r);
            } else {
                r.run();
            }
        }
    }
}
