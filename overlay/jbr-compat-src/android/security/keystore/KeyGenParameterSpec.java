/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.security.keystore;

import java.math.BigInteger;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Date;
import javax.security.auth.x500.X500Principal;

/**
 * jbr [compat API 23], hand-written (the generated Builder.build() returned null): parameters for keys generated in the
 * "AndroidKeyStore" provider (JbrAndroidKeyStore: software keystore, keys in an app-private file).
 */
public final class KeyGenParameterSpec implements AlgorithmParameterSpec {
    private final String mKeystoreAlias;
    private final int mPurposes, mKeySize;
    private final AlgorithmParameterSpec mSpec;
    private final X500Principal mCertificateSubject;
    private final BigInteger mCertificateSerialNumber;
    private final Date mCertificateNotBefore, mCertificateNotAfter, mKeyValidityStart, mKeyValidityForOriginationEnd, mKeyValidityForConsumptionEnd;
    private final String[] mDigests, mEncryptionPaddings, mSignaturePaddings, mBlockModes;
    private final boolean mRandomizedEncryptionRequired, mUserAuthenticationRequired, mInvalidatedByBiometricEnrollment, mIsStrongBoxBacked,
            mUnlockedDeviceRequired, mUserPresenceRequired, mUserConfirmationRequired;
    private final boolean mValidWhileOnBody;   // jbr [AC228]: stored and reported, as KeyProtection; not enforced
    private final int mUserAuthenticationValidityDurationSeconds;
    private final byte[] mAttestationChallenge;

    private KeyGenParameterSpec(Builder b) {
        mValidWhileOnBody = b.mValidWhileOnBody;
        mKeystoreAlias = b.mKeystoreAlias; mPurposes = b.mPurposes; mKeySize = b.mKeySize; mSpec = b.mSpec;
        // Android 10 defaults, used when the builder value is unset or null
        mCertificateSubject = b.mCertificateSubject != null ? b.mCertificateSubject : new X500Principal("CN=fake");
        mCertificateSerialNumber = b.mCertificateSerialNumber != null ? b.mCertificateSerialNumber : BigInteger.ONE;
        mCertificateNotBefore = b.mCertificateNotBefore != null ? b.mCertificateNotBefore : new Date(0L);
        mCertificateNotAfter = b.mCertificateNotAfter != null ? b.mCertificateNotAfter : new Date(2461449600000L);
        mKeyValidityStart = b.mKeyValidityStart; mKeyValidityForOriginationEnd = b.mKeyValidityForOriginationEnd; mKeyValidityForConsumptionEnd = b.mKeyValidityForConsumptionEnd;
        mDigests = b.mDigests; mEncryptionPaddings = b.mEncryptionPaddings; mSignaturePaddings = b.mSignaturePaddings; mBlockModes = b.mBlockModes;
        mRandomizedEncryptionRequired = b.mRandomizedEncryptionRequired; mUserAuthenticationRequired = b.mUserAuthenticationRequired;
        mInvalidatedByBiometricEnrollment = b.mInvalidatedByBiometricEnrollment; mIsStrongBoxBacked = b.mIsStrongBoxBacked;
        mUnlockedDeviceRequired = b.mUnlockedDeviceRequired; mUserPresenceRequired = b.mUserPresenceRequired; mUserConfirmationRequired = b.mUserConfirmationRequired;
        mUserAuthenticationValidityDurationSeconds = b.mUserAuthenticationValidityDurationSeconds; mAttestationChallenge = b.mAttestationChallenge;
    }

    public String getKeystoreAlias() { return mKeystoreAlias; }
    public int getPurposes() { return mPurposes; }
    public int getKeySize() { return mKeySize; }
    public AlgorithmParameterSpec getAlgorithmParameterSpec() { return mSpec; }
    public X500Principal getCertificateSubject() { return mCertificateSubject; }
    public BigInteger getCertificateSerialNumber() { return mCertificateSerialNumber; }
    public Date getCertificateNotBefore() { return mCertificateNotBefore; }
    public Date getCertificateNotAfter() { return mCertificateNotAfter; }
    public Date getKeyValidityStart() { return mKeyValidityStart; }
    public Date getKeyValidityForOriginationEnd() { return mKeyValidityForOriginationEnd; }
    public Date getKeyValidityForConsumptionEnd() { return mKeyValidityForConsumptionEnd; }
    public String[] getDigests() { if (mDigests == null) throw new IllegalStateException("Digests not specified"); return mDigests.clone(); }
    public boolean isDigestsSpecified() { return mDigests != null; }
    public String[] getEncryptionPaddings() { return mEncryptionPaddings.clone(); }
    public String[] getSignaturePaddings() { return mSignaturePaddings.clone(); }
    public String[] getBlockModes() { return mBlockModes.clone(); }
    public boolean isRandomizedEncryptionRequired() { return mRandomizedEncryptionRequired; }
    public boolean isUserAuthenticationRequired() { return mUserAuthenticationRequired; }
    public int getUserAuthenticationValidityDurationSeconds() { return mUserAuthenticationValidityDurationSeconds; }
    public boolean isInvalidatedByBiometricEnrollment() { return mInvalidatedByBiometricEnrollment; }
    public boolean isStrongBoxBacked() { return mIsStrongBoxBacked; }
    public boolean isUnlockedDeviceRequired() { return mUnlockedDeviceRequired; }
    public boolean isUserPresenceRequired() { return mUserPresenceRequired; }
    public boolean isUserConfirmationRequired() { return mUserConfirmationRequired; }
    public boolean isUserAuthenticationValidWhileOnBody() { return mValidWhileOnBody; }
    public byte[] getAttestationChallenge() { return mAttestationChallenge == null ? null : mAttestationChallenge.clone(); }

    public static final class Builder {
        private final String mKeystoreAlias;
        private final int mPurposes;
        private int mKeySize = -1;
        private AlgorithmParameterSpec mSpec;
        private X500Principal mCertificateSubject;
        private BigInteger mCertificateSerialNumber;
        private Date mCertificateNotBefore, mCertificateNotAfter, mKeyValidityStart, mKeyValidityForOriginationEnd, mKeyValidityForConsumptionEnd;
        private String[] mDigests, mEncryptionPaddings = new String[0], mSignaturePaddings = new String[0], mBlockModes = new String[0];
        private boolean mRandomizedEncryptionRequired = true, mUserAuthenticationRequired, mInvalidatedByBiometricEnrollment = true, mIsStrongBoxBacked,
                mUnlockedDeviceRequired, mUserPresenceRequired, mUserConfirmationRequired, mValidWhileOnBody;
        private int mUserAuthenticationValidityDurationSeconds = -1;
        private byte[] mAttestationChallenge;

        public Builder(String keystoreAlias, int purposes) {
            if (keystoreAlias == null) throw new NullPointerException("keystoreAlias == null");
            if (keystoreAlias.length() == 0) throw new IllegalArgumentException("keystoreAlias must not be empty");
            mKeystoreAlias = keystoreAlias; mPurposes = purposes;
        }
        public Builder setKeySize(int keySize) { if (keySize < 0) throw new IllegalArgumentException("keySize < 0"); mKeySize = keySize; return this; }
        public Builder setAlgorithmParameterSpec(AlgorithmParameterSpec spec) { mSpec = spec; return this; }
        public Builder setCertificateSubject(X500Principal subject) { mCertificateSubject = subject; return this; }
        public Builder setCertificateSerialNumber(BigInteger serialNumber) { mCertificateSerialNumber = serialNumber; return this; }
        public Builder setCertificateNotBefore(Date date) { mCertificateNotBefore = date; return this; }
        public Builder setCertificateNotAfter(Date date) { mCertificateNotAfter = date; return this; }
        public Builder setKeyValidityStart(Date startDate) { mKeyValidityStart = startDate; return this; }
        public Builder setKeyValidityEnd(Date endDate) { mKeyValidityForOriginationEnd = endDate; mKeyValidityForConsumptionEnd = endDate; return this; }
        public Builder setKeyValidityForOriginationEnd(Date endDate) { mKeyValidityForOriginationEnd = endDate; return this; }
        public Builder setKeyValidityForConsumptionEnd(Date endDate) { mKeyValidityForConsumptionEnd = endDate; return this; }
        public Builder setDigests(String... digests) { mDigests = digests == null ? new String[0] : digests.clone(); return this; }
        public Builder setEncryptionPaddings(String... paddings) { mEncryptionPaddings = paddings == null ? new String[0] : paddings.clone(); return this; }
        public Builder setSignaturePaddings(String... paddings) { mSignaturePaddings = paddings == null ? new String[0] : paddings.clone(); return this; }
        public Builder setBlockModes(String... blockModes) { mBlockModes = blockModes == null ? new String[0] : blockModes.clone(); return this; }
        public Builder setRandomizedEncryptionRequired(boolean required) { mRandomizedEncryptionRequired = required; return this; }
        public Builder setUserAuthenticationRequired(boolean required) { mUserAuthenticationRequired = required; return this; }
        public Builder setUserAuthenticationValidityDurationSeconds(int seconds) {
            if (seconds < -1) throw new IllegalArgumentException("seconds must be -1 or larger");   // Android 10
            mUserAuthenticationValidityDurationSeconds = seconds; return this;
        }
        public Builder setUserAuthenticationParameters(int timeout, int type) { mUserAuthenticationValidityDurationSeconds = timeout; return this; }
        public Builder setUserAuthenticationValidWhileOnBody(boolean remainsValid) { mValidWhileOnBody = remainsValid; return this; }
        public Builder setInvalidatedByBiometricEnrollment(boolean invalidate) { mInvalidatedByBiometricEnrollment = invalidate; return this; }
        public Builder setAttestationChallenge(byte[] challenge) { mAttestationChallenge = challenge; return this; }
        public Builder setIsStrongBoxBacked(boolean backed) { mIsStrongBoxBacked = backed; return this; }
        public Builder setUnlockedDeviceRequired(boolean required) { mUnlockedDeviceRequired = required; return this; }
        public Builder setUserPresenceRequired(boolean required) { mUserPresenceRequired = required; return this; }
        public Builder setUserConfirmationRequired(boolean required) { mUserConfirmationRequired = required; return this; }
        public KeyGenParameterSpec build() { return new KeyGenParameterSpec(this); }
    }
}
