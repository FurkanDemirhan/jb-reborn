/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.fingerprint;

import android.os.CancellationSignal;
import android.os.Handler;

import java.security.Signature;

import javax.crypto.Cipher;
import javax.crypto.Mac;

/**
 * jbr [compat API 23], hand-written: no fingerprint hardware on this platform
 * (getSystemService returns null). The public API surface of Android 10 is provided so that
 * apps which reference FingerprintManager and its inner classes link and then fail
 * gracefully instead of dying with NoClassDefFoundError.
 *
 * @deprecated See {@link android.hardware.biometrics.BiometricPrompt}.
 */
public class FingerprintManager {
    /* Error codes from android.hardware.biometrics.BiometricFingerprintConstants. */
    public static final int FINGERPRINT_ERROR_HW_UNAVAILABLE = 1;
    public static final int FINGERPRINT_ERROR_UNABLE_TO_PROCESS = 2;
    public static final int FINGERPRINT_ERROR_TIMEOUT = 3;
    public static final int FINGERPRINT_ERROR_NO_SPACE = 4;
    public static final int FINGERPRINT_ERROR_CANCELED = 5;
    public static final int FINGERPRINT_ERROR_UNABLE_TO_REMOVE = 6;
    public static final int FINGERPRINT_ERROR_LOCKOUT = 7;
    public static final int FINGERPRINT_ERROR_VENDOR = 8;
    public static final int FINGERPRINT_ERROR_LOCKOUT_PERMANENT = 9;
    public static final int FINGERPRINT_ERROR_USER_CANCELED = 10;
    public static final int FINGERPRINT_ERROR_NO_FINGERPRINTS = 11;
    public static final int FINGERPRINT_ERROR_HW_NOT_PRESENT = 12;
    public static final int FINGERPRINT_ERROR_NEGATIVE_BUTTON = 13;
    public static final int FINGERPRINT_ERROR_VENDOR_BASE = 1000;

    /* Acquisition codes. */
    public static final int FINGERPRINT_ACQUIRED_GOOD = 0;
    public static final int FINGERPRINT_ACQUIRED_PARTIAL = 1;
    public static final int FINGERPRINT_ACQUIRED_INSUFFICIENT = 2;
    public static final int FINGERPRINT_ACQUIRED_IMAGER_DIRTY = 3;
    public static final int FINGERPRINT_ACQUIRED_TOO_SLOW = 4;
    public static final int FINGERPRINT_ACQUIRED_TOO_FAST = 5;
    public static final int FINGERPRINT_ACQUIRED_VENDOR = 6;
    public static final int FINGERPRINT_ACQUIRED_VENDOR_BASE = 1000;

    /** @hide */
    public FingerprintManager() { }

    /**
     * Wrapper for the crypto objects supported by FingerprintManager.
     * @deprecated See {@link android.hardware.biometrics.BiometricPrompt.CryptoObject}
     */
    public static final class CryptoObject {
        private final Signature mSignature;
        private final Cipher mCipher;
        private final Mac mMac;

        public CryptoObject(Signature signature) {
            mSignature = signature;
            mCipher = null;
            mMac = null;
        }

        public CryptoObject(Cipher cipher) {
            mSignature = null;
            mCipher = cipher;
            mMac = null;
        }

        public CryptoObject(Mac mac) {
            mSignature = null;
            mCipher = null;
            mMac = mac;
        }

        /** @return the Signature object or null if this doesn't contain one. */
        public Signature getSignature() { return mSignature; }

        /** @return the Cipher object or null if this doesn't contain one. */
        public Cipher getCipher() { return mCipher; }

        /** @return the Mac object or null if this doesn't contain one. */
        public Mac getMac() { return mMac; }
    }

    /**
     * Container for callback data from
     * {@link #authenticate(CryptoObject, CancellationSignal, int, AuthenticationCallback, Handler)}.
     * @deprecated See {@link android.hardware.biometrics.BiometricPrompt.AuthenticationResult}
     */
    public static class AuthenticationResult {
        private final CryptoObject mCryptoObject;

        /** @hide */
        public AuthenticationResult(CryptoObject crypto) {
            mCryptoObject = crypto;
        }

        /** @return the crypto object provided to authenticate(). */
        public CryptoObject getCryptoObject() { return mCryptoObject; }
    }

    /**
     * Callback structure provided to
     * {@link #authenticate(CryptoObject, CancellationSignal, int, AuthenticationCallback, Handler)}.
     * @deprecated See {@link android.hardware.biometrics.BiometricPrompt.AuthenticationCallback}
     */
    public static abstract class AuthenticationCallback {
        /** Called when an unrecoverable error has been encountered and the operation is complete. */
        public void onAuthenticationError(int errorCode, CharSequence errString) { }

        /** Called when a recoverable error has been encountered. */
        public void onAuthenticationHelp(int helpCode, CharSequence helpString) { }

        /** Called when a fingerprint is recognized. */
        public void onAuthenticationSucceeded(AuthenticationResult result) { }

        /** Called when a fingerprint is valid but not recognized. */
        public void onAuthenticationFailed() { }

        /** @hide Called when a fingerprint image has been acquired. */
        public void onAuthenticationAcquired(int acquireInfo) { }
    }

    /**
     * Determine if there is at least one fingerprint enrolled.
     * @return always false: this platform has no fingerprint hardware.
     */
    public boolean hasEnrolledFingerprints() { return false; }

    /**
     * Determine if fingerprint hardware is present and functional.
     * @return always false: this platform has no fingerprint hardware.
     */
    public boolean isHardwareDetected() { return false; }

    /**
     * Request authentication of a crypto object. There is no fingerprint hardware on this
     * platform, so the callback is always notified with
     * {@link #FINGERPRINT_ERROR_HW_UNAVAILABLE} (or {@link #FINGERPRINT_ERROR_CANCELED} if the
     * cancellation signal was already canceled). Never throws for the missing hardware.
     *
     * @param crypto object associated with the call, or null
     * @param cancel an object that can be used to cancel authentication, or null
     * @param flags optional flags; should be 0
     * @param callback an object to receive authentication events
     * @param handler an optional handler to handle callback events (inline when null)
     * @deprecated See {@link android.hardware.biometrics.BiometricPrompt}
     */
    public void authenticate(CryptoObject crypto, CancellationSignal cancel, int flags,
            AuthenticationCallback callback, Handler handler) {
        if (callback == null) {
            return;
        }
        final int error;
        final String message;
        if (cancel != null && cancel.isCanceled()) {
            error = FINGERPRINT_ERROR_CANCELED;
            message = "Authentication canceled";
        } else {
            error = FINGERPRINT_ERROR_HW_UNAVAILABLE;
            message = "Fingerprint hardware not available";
        }
        final AuthenticationCallback cb = callback;
        final int code = error;
        final CharSequence text = message;
        Runnable deliver = new Runnable() {
            public void run() {
                cb.onAuthenticationError(code, text);
            }
        };
        if (handler != null) {
            handler.post(deliver);
        } else {
            deliver.run();
        }
    }
}
