/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.fingerprint;

/** jbr [compat API 23], hand-written: no fingerprint hardware on this platform (getSystemService returns null). */
public class FingerprintManager {
    public static final int FINGERPRINT_ERROR_HW_UNAVAILABLE = 1;
    public static final int FINGERPRINT_ERROR_HW_NOT_PRESENT = 12;
    /** @hide */
    public FingerprintManager() { }
    public boolean isHardwareDetected() { return false; }
    public boolean hasEnrolledFingerprints() { return false; }
}
