/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.security.keystore;

import java.security.KeyStore.ProtectionParameter;
import java.util.Date;

/**
 * jbr [compat API 23], hand-written (the generated Builder.build() returned null): protection parameters for keys imported into
 * the "AndroidKeyStore" provider. The software keystore (JbrAndroidKeyStore) records nothing but accepts every setting.
 */
public final class KeyProtection implements ProtectionParameter {
    private final int mPurposes;
    private final String[] mBlockModes, mEncryptionPaddings, mSignaturePaddings, mDigests;
    private final boolean mRandomizedEncryptionRequired, mUserAuthenticationRequired;
    private final int mUserAuthenticationValidityDurationSeconds;
    private final Date mKeyValidityStart, mKeyValidityForOriginationEnd, mKeyValidityForConsumptionEnd;
    private final boolean mInvalidatedByBiometricEnrollment, mUserAuthenticationValidWhileOnBody, mUnlockedDeviceRequired;
    private final boolean mUserPresenceRequired, mUserConfirmationRequired;

    private KeyProtection(Builder b) {
        mInvalidatedByBiometricEnrollment = b.mInvalidatedByBiometricEnrollment;
        mUserAuthenticationValidWhileOnBody = b.mUserAuthenticationValidWhileOnBody; mUnlockedDeviceRequired = b.mUnlockedDeviceRequired;
        mUserPresenceRequired = b.mUserPresenceRequired; mUserConfirmationRequired = b.mUserConfirmationRequired;
        mPurposes = b.mPurposes; mBlockModes = b.mBlockModes; mEncryptionPaddings = b.mEncryptionPaddings; mSignaturePaddings = b.mSignaturePaddings;
        mDigests = b.mDigests; mRandomizedEncryptionRequired = b.mRandomizedEncryptionRequired; mUserAuthenticationRequired = b.mUserAuthenticationRequired;
        mUserAuthenticationValidityDurationSeconds = b.mUserAuthenticationValidityDurationSeconds; mKeyValidityStart = b.mKeyValidityStart;
        mKeyValidityForOriginationEnd = b.mKeyValidityForOriginationEnd; mKeyValidityForConsumptionEnd = b.mKeyValidityForConsumptionEnd;
    }

    public int getPurposes() { return mPurposes; }
    public String[] getBlockModes() { return mBlockModes.clone(); }
    public String[] getEncryptionPaddings() { return mEncryptionPaddings.clone(); }
    public String[] getSignaturePaddings() { return mSignaturePaddings.clone(); }
    public String[] getDigests() { if (mDigests == null) throw new IllegalStateException("Digests not specified"); return mDigests.clone(); }
    public boolean isDigestsSpecified() { return mDigests != null; }
    public boolean isRandomizedEncryptionRequired() { return mRandomizedEncryptionRequired; }
    public boolean isUserAuthenticationRequired() { return mUserAuthenticationRequired; }
    public int getUserAuthenticationValidityDurationSeconds() { return mUserAuthenticationValidityDurationSeconds; }
    public Date getKeyValidityStart() { return mKeyValidityStart; }
    public Date getKeyValidityForOriginationEnd() { return mKeyValidityForOriginationEnd; }
    public Date getKeyValidityForConsumptionEnd() { return mKeyValidityForConsumptionEnd; }
    public boolean isInvalidatedByBiometricEnrollment() { return mInvalidatedByBiometricEnrollment; }
    public boolean isUserAuthenticationValidWhileOnBody() { return mUserAuthenticationValidWhileOnBody; }
    public boolean isUnlockedDeviceRequired() { return mUnlockedDeviceRequired; }
    public boolean isUserPresenceRequired() { return mUserPresenceRequired; }
    public boolean isUserConfirmationRequired() { return mUserConfirmationRequired; }

    public static final class Builder {
        private final int mPurposes;
        private String[] mBlockModes = new String[0], mEncryptionPaddings = new String[0], mSignaturePaddings = new String[0], mDigests;
        private boolean mRandomizedEncryptionRequired = true, mUserAuthenticationRequired;
        private int mUserAuthenticationValidityDurationSeconds = -1;
        private Date mKeyValidityStart, mKeyValidityForOriginationEnd, mKeyValidityForConsumptionEnd;
        private boolean mInvalidatedByBiometricEnrollment = true, mUserAuthenticationValidWhileOnBody, mUnlockedDeviceRequired;
        private boolean mUserPresenceRequired, mUserConfirmationRequired;

        public Builder(int purposes) { mPurposes = purposes; }
        public Builder setKeyValidityStart(Date d) { mKeyValidityStart = d; return this; }
        public Builder setKeyValidityEnd(Date d) { mKeyValidityForOriginationEnd = d; mKeyValidityForConsumptionEnd = d; return this; }
        public Builder setKeyValidityForOriginationEnd(Date d) { mKeyValidityForOriginationEnd = d; return this; }
        public Builder setKeyValidityForConsumptionEnd(Date d) { mKeyValidityForConsumptionEnd = d; return this; }
        public Builder setEncryptionPaddings(String... p) { mEncryptionPaddings = p == null ? new String[0] : p.clone(); return this; }
        public Builder setSignaturePaddings(String... p) { mSignaturePaddings = p == null ? new String[0] : p.clone(); return this; }
        public Builder setDigests(String... d) { mDigests = d == null ? new String[0] : d.clone(); return this; }
        public Builder setBlockModes(String... m) { mBlockModes = m == null ? new String[0] : m.clone(); return this; }
        public Builder setRandomizedEncryptionRequired(boolean r) { mRandomizedEncryptionRequired = r; return this; }
        public Builder setUserAuthenticationRequired(boolean r) { mUserAuthenticationRequired = r; return this; }
        public Builder setUserAuthenticationValidityDurationSeconds(int s) {
            if (s < -1) throw new IllegalArgumentException("seconds must be -1 or larger");   // Android 10
            mUserAuthenticationValidityDurationSeconds = s; return this;
        }
        public Builder setUserAuthenticationParameters(int timeout, int type) { mUserAuthenticationValidityDurationSeconds = timeout; return this; }
        public Builder setUserAuthenticationValidWhileOnBody(boolean b) { mUserAuthenticationValidWhileOnBody = b; return this; }
        public Builder setInvalidatedByBiometricEnrollment(boolean b) { mInvalidatedByBiometricEnrollment = b; return this; }
        public Builder setUnlockedDeviceRequired(boolean b) { mUnlockedDeviceRequired = b; return this; }
        public Builder setUserPresenceRequired(boolean b) { mUserPresenceRequired = b; return this; }
        public Builder setUserConfirmationRequired(boolean b) { mUserConfirmationRequired = b; return this; }
        public Builder setIsStrongBoxBacked(boolean b) { return this; }
        public KeyProtection build() { return new KeyProtection(this); }
    }
}
