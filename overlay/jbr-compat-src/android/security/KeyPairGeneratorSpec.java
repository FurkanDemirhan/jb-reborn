/* jbr [compat API 18], hand-written (the generated stub's Builder.build() returned null, so matrix-android-sdk / im.vector.app died with "build(...) must not be null").
 * Parameters for RSA/EC keys in the "AndroidKeyStore" provider; JbrAndroidKeyStore.PairGen converts it to a KeyGenParameterSpec. */
package android.security;

import java.math.BigInteger;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Date;
import javax.security.auth.x500.X500Principal;

public final class KeyPairGeneratorSpec implements AlgorithmParameterSpec {
    private final android.content.Context mContext;
    private final String mKeystoreAlias, mKeyType;
    private final int mKeySize;
    private final AlgorithmParameterSpec mSpec;
    private final X500Principal mSubjectDN;
    private final BigInteger mSerialNumber;
    private final Date mStartDate, mEndDate;
    private final boolean mEncryptionRequired;

    private KeyPairGeneratorSpec(Builder b) {
        mContext = b.mContext; mKeystoreAlias = b.mAlias; mKeyType = b.mKeyType; mKeySize = b.mKeySize; mSpec = b.mSpec;
        mSubjectDN = b.mSubject; mSerialNumber = b.mSerial; mStartDate = b.mStart; mEndDate = b.mEnd; mEncryptionRequired = b.mEncryptionRequired;
    }

    public android.content.Context getContext() { return mContext; }
    public String getKeystoreAlias() { return mKeystoreAlias; }
    public String getKeyType() { return mKeyType; }
    public int getKeySize() { return mKeySize; }
    public AlgorithmParameterSpec getAlgorithmParameterSpec() { return mSpec; }
    public X500Principal getSubjectDN() { return mSubjectDN; }
    public BigInteger getSerialNumber() { return mSerialNumber; }
    public Date getStartDate() { return mStartDate; }
    public Date getEndDate() { return mEndDate; }
    public boolean isEncryptionRequired() { return mEncryptionRequired; }

    public static final class Builder {
        private final android.content.Context mContext;
        private String mAlias, mKeyType; private int mKeySize = -1; private AlgorithmParameterSpec mSpec;
        private X500Principal mSubject; private BigInteger mSerial; private Date mStart, mEnd; private boolean mEncryptionRequired;

        public Builder(android.content.Context context) {
            if (context == null) throw new NullPointerException("context == null");
            mContext = context;
        }
        public Builder setAlias(String alias) { if (alias == null) throw new NullPointerException("alias == null"); mAlias = alias; return this; }
        public Builder setKeyType(String keyType) throws java.security.NoSuchAlgorithmException {
            if (keyType == null) throw new NullPointerException("keyType == null");
            if (!"RSA".equalsIgnoreCase(keyType) && !"EC".equalsIgnoreCase(keyType)) throw new java.security.NoSuchAlgorithmException("Unsupported key type: " + keyType);
            mKeyType = keyType; return this;
        }
        public Builder setKeySize(int keySize) { if (keySize < 0) throw new IllegalArgumentException("keySize < 0"); mKeySize = keySize; return this; }
        public Builder setAlgorithmParameterSpec(AlgorithmParameterSpec spec) { if (spec == null) throw new NullPointerException("spec == null"); mSpec = spec; return this; }
        public Builder setSubject(X500Principal subject) { if (subject == null) throw new NullPointerException("subject == null"); mSubject = subject; return this; }
        public Builder setSerialNumber(BigInteger serial) { if (serial == null) throw new NullPointerException("serial == null"); mSerial = serial; return this; }
        public Builder setStartDate(Date startDate) { if (startDate == null) throw new NullPointerException("startDate == null"); mStart = startDate; return this; }
        public Builder setEndDate(Date endDate) { if (endDate == null) throw new NullPointerException("endDate == null"); mEnd = endDate; return this; }
        public Builder setEncryptionRequired() { mEncryptionRequired = true; return this; }
        public KeyPairGeneratorSpec build() {
            if (mAlias == null) throw new IllegalArgumentException("alias == null");
            return new KeyPairGeneratorSpec(this);
        }
    }
}
