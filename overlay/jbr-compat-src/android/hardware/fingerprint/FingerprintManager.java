/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.fingerprint;

import android.content.Context;
import android.os.Binder;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;

import java.security.Signature;

import javax.crypto.Cipher;
import javax.crypto.Mac;

/**
 * jbr [compat API 23], hand-written. With a fingerprint HAL the calls go to the fingerprint service; without one
 * (getSystemService returns null for targets 26+) the public API surface of Android 10 is still there, so that apps which
 * reference it link and then fail gracefully.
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

    private final Context mContext;
    private final IFingerprintService mService;   // null without a sensor

    /** @hide */
    public FingerprintManager() { this(null, null); }

    /** @hide */
    public FingerprintManager(Context context, IFingerprintService service) {
        mContext = context;
        mService = service;
    }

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
     * @return false without a sensor or without an enrolled finger.
     */
    public boolean hasEnrolledFingerprints() {
        if (mService == null) return false;
        try {
            return mService.hasEnrolledFingerprints(mContext.getPackageName());
        } catch (RemoteException e) {
            return false;
        }
    }

    /**
     * Determine if fingerprint hardware is present and functional.
     * @return false without a sensor.
     */
    public boolean isHardwareDetected() {
        if (mService == null) return false;
        try {
            return mService.isHardwareDetected(mContext.getPackageName());
        } catch (RemoteException e) {
            return false;
        }
    }

    /**
     * Request authentication of a crypto object. Without a sensor the callback is notified with
     * {@link #FINGERPRINT_ERROR_HW_UNAVAILABLE} (or {@link #FINGERPRINT_ERROR_CANCELED} if the
     * cancellation signal was already canceled). Never throws for the missing hardware.
     * The crypto object comes back as it went in: no key of this platform is bound to a finger.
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
        if (mService != null && (cancel == null || !cancel.isCanceled())) {
            authenticateWithSensor(crypto, cancel, callback,
                    handler != null ? handler : new Handler(Looper.getMainLooper()));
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

    private void authenticateWithSensor(final CryptoObject crypto, CancellationSignal cancel,
            final AuthenticationCallback callback, final Handler handler) {
        final IBinder token = new Binder();
        IFingerprintServiceReceiver receiver = new IFingerprintServiceReceiver.Stub() {
            public void onEnrollResult(int remaining) { }

            public void onAcquired(final int acquired) {
                handler.post(new Runnable() {
                    public void run() {
                        callback.onAuthenticationAcquired(acquired);
                        String help = jbrHelpText(acquired);
                        if (help != null) callback.onAuthenticationHelp(acquired, help);
                    }
                });
            }

            public void onAuthenticationSucceeded(int userId) {
                handler.post(new Runnable() {
                    public void run() {
                        callback.onAuthenticationSucceeded(new AuthenticationResult(crypto));
                    }
                });
            }

            public void onAuthenticationFailed() {
                handler.post(new Runnable() {
                    public void run() {
                        callback.onAuthenticationFailed();
                    }
                });
            }

            public void onError(final int error) {
                handler.post(new Runnable() {
                    public void run() {
                        callback.onAuthenticationError(error, jbrErrorText(error));
                    }
                });
            }
        };
        try {
            mService.authenticate(token, receiver, mContext.getPackageName());
        } catch (RemoteException e) {
            try {
                receiver.onError(FINGERPRINT_ERROR_HW_UNAVAILABLE);
            } catch (RemoteException ignored) {
                // a local call
            }
            return;
        }
        if (cancel != null) {
            cancel.setOnCancelListener(new CancellationSignal.OnCancelListener() {
                public void onCancel() {
                    try {
                        mService.cancel(token);
                    } catch (RemoteException ignored) {
                        // the service is gone, and with it the operation
                    }
                }
            });
        }
    }

    // shortcut: English only, like the rest of this file; move to framework resources before a real sensor ships.

    /** @hide the text of an acquisition code, or null if the user has nothing to do */
    public static String jbrHelpText(int acquired) {
        switch (acquired) {
            case FINGERPRINT_ACQUIRED_PARTIAL: return "Press the sensor again";
            case FINGERPRINT_ACQUIRED_INSUFFICIENT: return "Could not read the fingerprint. Try again";
            case FINGERPRINT_ACQUIRED_IMAGER_DIRTY: return "Clean the sensor and try again";
            case FINGERPRINT_ACQUIRED_TOO_SLOW: return "Move your finger faster";
            case FINGERPRINT_ACQUIRED_TOO_FAST: return "Move your finger slower";
            default: return null;
        }
    }

    /** @hide */
    public static String jbrErrorText(int error) {
        switch (error) {
            case FINGERPRINT_ERROR_TIMEOUT: return "Fingerprint timed out";
            case FINGERPRINT_ERROR_NO_SPACE: return "No more fingerprints can be added";
            case FINGERPRINT_ERROR_CANCELED: return "Fingerprint operation canceled";
            case FINGERPRINT_ERROR_LOCKOUT: return "Too many attempts. Try again later";
            case FINGERPRINT_ERROR_NO_FINGERPRINTS: return "No fingerprints enrolled";
            case FINGERPRINT_ERROR_UNABLE_TO_PROCESS: return "Fingerprint could not be processed";
            default: return "Fingerprint hardware not available";
        }
    }
}
