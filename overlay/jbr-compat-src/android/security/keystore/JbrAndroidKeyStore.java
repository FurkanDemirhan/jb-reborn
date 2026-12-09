/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.security.keystore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.math.BigInteger;
import java.security.InvalidAlgorithmParameterException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyPairGeneratorSpi;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.KeyStoreSpi;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.SecureRandom;
import java.security.Security;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.KeyGeneratorSpi;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.security.auth.x500.X500Principal;

/**
 * jbr [compat API 18/23]: a SOFTWARE "AndroidKeyStore" JCA provider (4.2 has none). KeyStore / KeyGenerator (AES, HMAC) /
 * KeyPairGenerator (RSA, EC) with KeyGenParameterSpec, so AndroidX Security (EncryptedSharedPreferences / MasterKey), Tink and
 * apps that keep their own keys work. Keys are plain SecretKeySpec / PKCS#8 private keys usable with the platform's Cipher/Signature
 * providers; they are stored in the app's private files dir (no hardware backing, no user-authentication binding: documented
 * trade-off, docs/04 AC25). Installed by ActivityThread at bindApplication.
 * @hide
 */
public final class JbrAndroidKeyStore {
    public static final String NAME = "AndroidKeyStore";
    private JbrAndroidKeyStore() { }

    /** Registers the provider once per process (last position, so it never shadows the default algorithm providers). */
    public static synchronized void install() {
        if (Security.getProvider(NAME) == null) Security.addProvider(new JbrProvider());
    }

    public static final class JbrProvider extends Provider {
        public JbrProvider() {
            super(NAME, 1.0, "jbr software Android KeyStore");
            put("KeyStore." + NAME, KeyStoreImpl.class.getName());
            for (String a : new String[] { "AES", "HmacSHA1", "HmacSHA224", "HmacSHA256", "HmacSHA384", "HmacSHA512" }) {
                put("KeyGenerator." + a, SecretKeyGen.class.getName() + "$" + a.replace("Hmac", "H"));
            }
            put("KeyPairGenerator.RSA", PairGen.RSA.class.getName());
            put("KeyPairGenerator.EC", PairGen.EC.class.getName());
        }
    }

    // ---------------------------------------------------------------- storage
    static final class Entry implements Serializable {
        private static final long serialVersionUID = 1L;
        String algorithm;          // AES, HmacSHA256, RSA, EC
        byte[] secret;             // secret keys (RAW)
        byte[] privatePkcs8;       // key pairs
        byte[][] certs;            // X.509 DER chain (self-signed leaf)
        long created;
    }

    private static Map<String, Entry> sEntries;

    private static File storeFile() {
        android.app.Application app = android.app.ActivityThread.currentApplication();
        File dir = app != null ? app.getFilesDir() : new File(System.getProperty("java.io.tmpdir", "/data/local/tmp"));
        return new File(dir, ".jbr_android_keystore");
    }

    @SuppressWarnings("unchecked")
    static synchronized Map<String, Entry> entries() {
        if (sEntries == null) {
            sEntries = new HashMap<String, Entry>();
            File f = storeFile();
            if (f.exists()) {
                try {
                    ObjectInputStream in = new ObjectInputStream(new FileInputStream(f));
                    try { sEntries.putAll((Map<String, Entry>) in.readObject()); } finally { in.close(); }
                } catch (Exception e) {
                    android.util.Log.w("AndroidKeyStore", "cannot read " + f, e);
                }
            }
        }
        return sEntries;
    }

    static synchronized void save() {
        File f = storeFile(), tmp = new File(f.getPath() + ".tmp");
        try {
            ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(tmp));
            try { out.writeObject(new HashMap<String, Entry>(entries())); } finally { out.close(); }
            if (!tmp.renameTo(f)) throw new IOException("rename failed");
        } catch (IOException e) {
            android.util.Log.w("AndroidKeyStore", "cannot write " + f, e);
        }
    }

    static synchronized void put(String alias, Entry e) { e.created = System.currentTimeMillis(); entries().put(alias, e); save(); }

    // ---------------------------------------------------------------- KeyStore
    public static final class KeyStoreImpl extends KeyStoreSpi {
        @Override public Key engineGetKey(String alias, char[] password) {
            Entry e = entries().get(alias);
            if (e == null) return null;
            if (e.secret != null) return new SecretKeySpec(e.secret, e.algorithm);
            try {
                return KeyFactory.getInstance(e.algorithm).generatePrivate(new PKCS8EncodedKeySpec(e.privatePkcs8));
            } catch (Exception ex) {
                throw new IllegalStateException("cannot decode key " + alias, ex);
            }
        }
        @Override public Certificate[] engineGetCertificateChain(String alias) {
            Entry e = entries().get(alias);
            if (e == null || e.certs == null) return null;
            try {
                CertificateFactory cf = CertificateFactory.getInstance("X.509");
                Certificate[] c = new Certificate[e.certs.length];
                for (int i = 0; i < c.length; i++) c[i] = cf.generateCertificate(new java.io.ByteArrayInputStream(e.certs[i]));
                return c;
            } catch (Exception ex) {
                return null;
            }
        }
        @Override public Certificate engineGetCertificate(String alias) { Certificate[] c = engineGetCertificateChain(alias); return c == null ? null : c[0]; }
        @Override public Date engineGetCreationDate(String alias) { Entry e = entries().get(alias); return e == null ? null : new Date(e.created); }
        @Override public void engineSetKeyEntry(String alias, Key key, char[] password, Certificate[] chain) throws KeyStoreException {
            Entry e = new Entry(); e.algorithm = key.getAlgorithm();
            if (key instanceof SecretKey) e.secret = key.getEncoded();
            else if (key instanceof PrivateKey) {
                e.privatePkcs8 = key.getEncoded();
                if (chain == null || chain.length == 0) throw new KeyStoreException("private key needs a certificate chain");
            } else throw new KeyStoreException("unsupported key " + key);
            e.certs = encode(chain);
            put(alias, e);
        }
        @Override public void engineSetKeyEntry(String alias, byte[] key, Certificate[] chain) throws KeyStoreException {
            throw new KeyStoreException("encoded keys are not supported");
        }
        @Override public void engineSetCertificateEntry(String alias, Certificate cert) throws KeyStoreException {
            Entry e = new Entry(); e.algorithm = cert.getPublicKey().getAlgorithm(); e.certs = encode(new Certificate[] { cert }); put(alias, e);
        }
        @Override public void engineSetEntry(String alias, KeyStore.Entry entry, KeyStore.ProtectionParameter param) throws KeyStoreException {
            if (entry instanceof KeyStore.SecretKeyEntry) engineSetKeyEntry(alias, ((KeyStore.SecretKeyEntry) entry).getSecretKey(), null, null);
            else if (entry instanceof KeyStore.PrivateKeyEntry) engineSetKeyEntry(alias, ((KeyStore.PrivateKeyEntry) entry).getPrivateKey(), null, ((KeyStore.PrivateKeyEntry) entry).getCertificateChain());
            else if (entry instanceof KeyStore.TrustedCertificateEntry) engineSetCertificateEntry(alias, ((KeyStore.TrustedCertificateEntry) entry).getTrustedCertificate());
            else throw new KeyStoreException("unsupported entry " + entry);
        }
        @Override public void engineDeleteEntry(String alias) { synchronized (JbrAndroidKeyStore.class) { if (entries().remove(alias) != null) save(); } }
        @Override public Enumeration<String> engineAliases() { synchronized (JbrAndroidKeyStore.class) { return Collections.enumeration(new java.util.ArrayList<String>(entries().keySet())); } }
        @Override public boolean engineContainsAlias(String alias) { return entries().containsKey(alias); }
        @Override public int engineSize() { return entries().size(); }
        @Override public boolean engineIsKeyEntry(String alias) { Entry e = entries().get(alias); return e != null && (e.secret != null || e.privatePkcs8 != null); }
        @Override public boolean engineIsCertificateEntry(String alias) { Entry e = entries().get(alias); return e != null && e.secret == null && e.privatePkcs8 == null && e.certs != null; }
        @Override public String engineGetCertificateAlias(Certificate cert) {
            try {
                byte[] der = cert.getEncoded();
                for (Map.Entry<String, Entry> me : entries().entrySet()) if (me.getValue().certs != null && java.util.Arrays.equals(me.getValue().certs[0], der)) return me.getKey();
            } catch (Exception ignored) { }
            return null;
        }
        @Override public void engineStore(OutputStream stream, char[] password) { save(); }
        @Override public void engineLoad(InputStream stream, char[] password) { entries(); }
        @Override public void engineLoad(KeyStore.LoadStoreParameter param) { entries(); }

        private static byte[][] encode(Certificate[] chain) throws KeyStoreException {
            if (chain == null) return null;
            try {
                byte[][] r = new byte[chain.length][];
                for (int i = 0; i < r.length; i++) r[i] = chain[i].getEncoded();
                return r;
            } catch (Exception e) {
                throw new KeyStoreException(e);
            }
        }
    }

    // ---------------------------------------------------------------- KeyGenerator
    public abstract static class SecretKeyGen extends KeyGeneratorSpi {
        private final String mAlgorithm; private final int mDefaultBits;
        private KeyGenParameterSpec mSpec; private SecureRandom mRandom = new SecureRandom();
        SecretKeyGen(String algorithm, int defaultBits) { mAlgorithm = algorithm; mDefaultBits = defaultBits; }
        @Override protected void engineInit(SecureRandom random) { throw new UnsupportedOperationException("Cannot initialize without a KeyGenParameterSpec"); }
        @Override protected void engineInit(int keysize, SecureRandom random) { throw new UnsupportedOperationException("Cannot initialize without a KeyGenParameterSpec"); }
        @Override protected void engineInit(AlgorithmParameterSpec params, SecureRandom random) throws InvalidAlgorithmParameterException {
            if (!(params instanceof KeyGenParameterSpec)) throw new InvalidAlgorithmParameterException("Unsupported params: " + params);
            mSpec = (KeyGenParameterSpec) params; if (random != null) mRandom = random;
        }
        @Override protected SecretKey engineGenerateKey() {
            if (mSpec == null) throw new IllegalStateException("Not initialized");
            int bits = mSpec.getKeySize() > 0 ? mSpec.getKeySize() : mDefaultBits;
            byte[] k = new byte[(bits + 7) / 8]; mRandom.nextBytes(k);
            Entry e = new Entry(); e.algorithm = mAlgorithm; e.secret = k;
            put(mSpec.getKeystoreAlias(), e);
            return new SecretKeySpec(k, mAlgorithm);
        }
        public static final class AES extends SecretKeyGen { public AES() { super("AES", 128); } }
        public static final class HSHA1 extends SecretKeyGen { public HSHA1() { super("HmacSHA1", 160); } }
        public static final class HSHA224 extends SecretKeyGen { public HSHA224() { super("HmacSHA224", 224); } }
        public static final class HSHA256 extends SecretKeyGen { public HSHA256() { super("HmacSHA256", 256); } }
        public static final class HSHA384 extends SecretKeyGen { public HSHA384() { super("HmacSHA384", 384); } }
        public static final class HSHA512 extends SecretKeyGen { public HSHA512() { super("HmacSHA512", 512); } }
    }

    // ---------------------------------------------------------------- KeyPairGenerator
    public abstract static class PairGen extends KeyPairGeneratorSpi {
        private final String mAlgorithm; private final int mDefaultBits;
        private KeyGenParameterSpec mSpec; private SecureRandom mRandom = new SecureRandom();
        PairGen(String algorithm, int defaultBits) { mAlgorithm = algorithm; mDefaultBits = defaultBits; }
        @Override public void initialize(int keysize, SecureRandom random) { throw new IllegalArgumentException("use initialize(KeyGenParameterSpec)"); }
        @Override public void initialize(AlgorithmParameterSpec params, SecureRandom random) throws InvalidAlgorithmParameterException {
            if (params instanceof android.security.KeyPairGeneratorSpec) params = fromLegacy((android.security.KeyPairGeneratorSpec) params);   // jbr: API 18 spec
            if (!(params instanceof KeyGenParameterSpec)) throw new InvalidAlgorithmParameterException("Unsupported params: " + params);
            mSpec = (KeyGenParameterSpec) params; if (random != null) mRandom = random;
        }
        private static KeyGenParameterSpec fromLegacy(android.security.KeyPairGeneratorSpec l) {
            KeyGenParameterSpec.Builder b = new KeyGenParameterSpec.Builder(l.getKeystoreAlias(), 15);   // ENCRYPT|DECRYPT|SIGN|VERIFY
            if (l.getKeySize() > 0) b.setKeySize(l.getKeySize());
            if (l.getAlgorithmParameterSpec() != null) b.setAlgorithmParameterSpec(l.getAlgorithmParameterSpec());
            if (l.getSubjectDN() != null) b.setCertificateSubject(l.getSubjectDN());
            if (l.getSerialNumber() != null) b.setCertificateSerialNumber(l.getSerialNumber());
            if (l.getStartDate() != null) b.setCertificateNotBefore(l.getStartDate());
            if (l.getEndDate() != null) b.setCertificateNotAfter(l.getEndDate());
            return b.build();
        }
        @Override public KeyPair generateKeyPair() {
            if (mSpec == null) throw new IllegalStateException("Not initialized");
            try {
                KeyPairGenerator g = null;
                for (Provider p : Security.getProviders()) {   // any provider but ourselves
                    if (NAME.equals(p.getName())) continue;
                    try { g = KeyPairGenerator.getInstance(mAlgorithm, p); break; } catch (Exception ignored) { }
                }
                if (g == null) throw new IllegalStateException("no " + mAlgorithm + " generator");
                if (mSpec.getAlgorithmParameterSpec() != null) g.initialize(mSpec.getAlgorithmParameterSpec(), mRandom);
                else g.initialize(mSpec.getKeySize() > 0 ? mSpec.getKeySize() : mDefaultBits, mRandom);
                KeyPair kp = g.generateKeyPair();
                X509Certificate cert = selfSigned(kp, mSpec);
                Entry e = new Entry(); e.algorithm = mAlgorithm; e.privatePkcs8 = kp.getPrivate().getEncoded(); e.certs = new byte[][] { cert.getEncoded() };
                put(mSpec.getKeystoreAlias(), e);
                return kp;
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("key pair generation failed", e);
            }
        }

        @SuppressWarnings("deprecation")
        private static X509Certificate selfSigned(KeyPair kp, KeyGenParameterSpec spec) throws Exception {
            com.android.org.bouncycastle.x509.X509V3CertificateGenerator g = new com.android.org.bouncycastle.x509.X509V3CertificateGenerator();
            X500Principal subject = spec.getCertificateSubject() != null ? spec.getCertificateSubject() : new X500Principal("CN=fake");
            g.setSerialNumber(spec.getCertificateSerialNumber() != null ? spec.getCertificateSerialNumber() : BigInteger.ONE);
            g.setSubjectDN(subject); g.setIssuerDN(subject);
            g.setNotBefore(spec.getCertificateNotBefore() != null ? spec.getCertificateNotBefore() : new Date(0));
            g.setNotAfter(spec.getCertificateNotAfter() != null ? spec.getCertificateNotAfter() : new Date(2461449600000L));   // 2048-01-01
            g.setPublicKey(kp.getPublic());
            g.setSignatureAlgorithm("EC".equals(kp.getPublic().getAlgorithm()) ? "SHA256withECDSA" : "SHA256withRSA");
            return g.generate(kp.getPrivate());
        }
        public static final class RSA extends PairGen { public RSA() { super("RSA", 2048); } }
        public static final class EC extends PairGen { public EC() { super("EC", 256); } }
    }
}
