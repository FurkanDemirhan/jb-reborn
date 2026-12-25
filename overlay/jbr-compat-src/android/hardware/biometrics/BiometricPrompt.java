/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.biometrics;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.hardware.fingerprint.FingerprintManager;
import android.hardware.fingerprint.IFingerprintService;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ServiceManager;
import android.view.WindowManager;

import java.security.Signature;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;
import javax.crypto.Mac;

/**
 * jbr [compat API 28], hand-written: manages a system-provided biometric dialog. With a fingerprint
 * sensor the dialog below asks the fingerprint service; without one authentication always ends with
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

    /** Authenticate without a crypto object. */
    public void authenticate(CancellationSignal cancel, Executor executor,
            AuthenticationCallback callback) {
        authenticateInternal(null, cancel, executor, callback);
    }

    /**
     * Authenticate with a crypto object. It comes back as it went in: no key of this platform is bound
     * to a biometric.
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
        IBinder sensor = ServiceManager.getService("fingerprint");
        if (sensor != null && (cancel == null || !cancel.isCanceled())) {
            showDialog(new FingerprintManager(mContext, IFingerprintService.Stub.asInterface(sensor)), crypto, cancel,
                    executor, callback);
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

    private static void run(Executor executor, Runnable runnable) {
        if (executor != null) {
            executor.execute(runnable);
        } else {
            runnable.run();
        }
    }

    /**
     * The dialog, in the theme of the app's activity, on the main thread. The only thing that reports a success is the
     * fingerprint service.
     */
    private void showDialog(final FingerprintManager manager, final CryptoObject crypto, final CancellationSignal cancel,
            final Executor executor, final AuthenticationCallback callback) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            private final CancellationSignal mSensor = new CancellationSignal();
            private AlertDialog mDialog;
            private boolean mDone;

            /** Ends the operation once, on the main thread; false if it has ended before. */
            private boolean finish() {
                if (mDone) return false;
                mDone = true;
                mSensor.cancel();
                try {
                    mDialog.dismiss();
                } catch (IllegalArgumentException e) {
                    // the activity took its window with it
                }
                return true;
            }

            private void fail(final int code, final CharSequence text) {
                if (!finish()) return;
                BiometricPrompt.run(executor, new Runnable() {
                    public void run() {
                        callback.onAuthenticationError(code, text);
                    }
                });
            }

            @Override
            public void run() {
                final Handler handler = new Handler();
                if (!manager.hasEnrolledFingerprints()) {
                    BiometricPrompt.run(executor, new Runnable() {
                        public void run() {
                            callback.onAuthenticationError(BIOMETRIC_ERROR_NO_BIOMETRICS, "No fingerprints enrolled");
                        }
                    });
                    return;
                }
                AlertDialog.Builder builder = new AlertDialog.Builder(mContext)
                        .setTitle(mTitle)
                        .setMessage(text("Touch the fingerprint sensor"))
                        // shortcut: no "use PIN" for setDeviceCredentialAllowed; the button cancels then
                        .setNegativeButton(mNegativeText != null ? mNegativeText : mContext.getText(
                                android.R.string.cancel), new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                if (mNegativeText == null) {
                                    fail(BIOMETRIC_ERROR_USER_CANCELED, "Authentication canceled");
                                } else if (finish()) {
                                    onNegativeButtonPressed();
                                }
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            public void onCancel(DialogInterface dialog) {
                                fail(BIOMETRIC_ERROR_USER_CANCELED, "Authentication canceled");
                            }
                        });
                mDialog = builder.create();
                mDialog.setCanceledOnTouchOutside(false);
                try {
                    mDialog.show();
                } catch (WindowManager.BadTokenException e) {   // not an activity, or one that is gone
                    fail(BIOMETRIC_ERROR_HW_UNAVAILABLE, "Cannot show the fingerprint dialog");
                    return;
                }
                if (cancel != null) {
                    cancel.setOnCancelListener(new CancellationSignal.OnCancelListener() {
                        public void onCancel() {
                            handler.post(new Runnable() {
                                public void run() {
                                    fail(BIOMETRIC_ERROR_CANCELED, "Authentication canceled");
                                }
                            });
                        }
                    });
                }
                manager.authenticate(null, mSensor, 0, new FingerprintManager.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationError(int code, CharSequence message) {
                        fail(code, message);
                    }

                    @Override
                    public void onAuthenticationHelp(final int code, final CharSequence message) {
                        if (mDone) return;
                        mDialog.setMessage(text(message));
                        BiometricPrompt.run(executor, new Runnable() {
                            public void run() {
                                callback.onAuthenticationHelp(code, message);
                            }
                        });
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        if (mDone) return;
                        mDialog.setMessage(text("Not recognized"));
                        BiometricPrompt.run(executor, new Runnable() {
                            public void run() {
                                callback.onAuthenticationFailed();
                            }
                        });
                    }

                    @Override
                    public void onAuthenticationSucceeded(FingerprintManager.AuthenticationResult result) {
                        if (!finish()) return;
                        BiometricPrompt.run(executor, new Runnable() {
                            public void run() {
                                callback.onAuthenticationSucceeded(new AuthenticationResult(crypto));
                            }
                        });
                    }
                }, handler);
            }

            /** Subtitle and description of the app above the state line. */
            private CharSequence text(CharSequence state) {
                StringBuilder text = new StringBuilder();
                if (mSubtitle != null) text.append(mSubtitle).append('\n');
                if (mDescription != null) text.append(mDescription).append('\n');
                if (text.length() > 0) text.append('\n');
                return text.append(state).toString();
            }
        });
    }

    /**
     * The negative button listener, invoked when the dialog is dismissed with the negative button.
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
