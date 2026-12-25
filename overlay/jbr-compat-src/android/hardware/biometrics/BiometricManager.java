/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.biometrics;

import android.content.Context;
import android.hardware.fingerprint.IFingerprintService;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;

/** jbr [compat API 29], hand-written: the fingerprint service answers where there is a sensor. */
public class BiometricManager {
    public static final int BIOMETRIC_SUCCESS = 0;
    public static final int BIOMETRIC_ERROR_HW_UNAVAILABLE = 1;
    public static final int BIOMETRIC_ERROR_NONE_ENROLLED = 11;
    public static final int BIOMETRIC_ERROR_NO_HARDWARE = 12;
    private final Context mContext;

    /** @hide */
    public BiometricManager() { this(null); }
    /** @hide */
    public BiometricManager(Context context) { mContext = context; }

    public int canAuthenticate() {
        IBinder b = ServiceManager.getService("fingerprint");
        if (b == null || mContext == null) return BIOMETRIC_ERROR_NO_HARDWARE;
        IFingerprintService service = IFingerprintService.Stub.asInterface(b);
        try {
            if (!service.isHardwareDetected(mContext.getPackageName())) return BIOMETRIC_ERROR_HW_UNAVAILABLE;
            return service.hasEnrolledFingerprints(mContext.getPackageName())
                    ? BIOMETRIC_SUCCESS : BIOMETRIC_ERROR_NONE_ENROLLED;
        } catch (RemoteException e) {
            return BIOMETRIC_ERROR_HW_UNAVAILABLE;
        }
    }
}
