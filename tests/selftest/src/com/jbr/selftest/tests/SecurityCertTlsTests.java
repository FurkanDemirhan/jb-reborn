package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.Principal;
import java.security.Provider;
import java.security.PublicKey;
import java.security.Security;
import java.security.Signature;
import java.security.cert.CertificateException;
import java.security.cert.CRLException;
import java.security.cert.X509CRL;
import java.security.cert.X509CRLEntry;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.Set;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.security.auth.x500.X500Principal;

public class SecurityCertTlsTests {

    private static KeyPair rsaKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(1024);
        return generator.generateKeyPair();
    }

    private static KeyStore emptyKeyStore() throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        return ks;
    }

    private static Provider opensslProvider() {
        Provider provider = Security.getProvider("AndroidOpenSSL");
        if (provider == null) {
            skip("AndroidOpenSSL provider not available");
        }
        return provider;
    }

    private static byte[] sign(KeyPair kp, byte[] data) throws Exception {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(kp.getPrivate());
        signature.update(data);
        return signature.sign();
    }

    public void testSSLContextTLS() throws Exception {
        SSLContext context = SSLContext.getInstance("TLS");
        assertNotNull("SSLContext TLS", context);
        assertEquals("SSLContext TLS protocol", "TLS", context.getProtocol());
        assertNotNull("SSLContext TLS provider", context.getProvider());
    }

    public void testSSLContextInitAndFactories() throws Exception {
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, null, null);
        assertNotNull("SSLContext socket factory", context.getSocketFactory());
        assertNotNull("SSLContext server socket factory", context.getServerSocketFactory());
    }

    public void testSSLContextCreateSSLEngine() throws Exception {
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, null, null);
        assertNotNull("SSLContext SSLEngine", context.createSSLEngine());
        assertNotNull("SSLContext SSLEngine SSLParameters", context.createSSLEngine().getSSLParameters());
    }

    public void testSSLContextTLSv12IfAvailable() throws Exception {
        try {
            SSLContext context = SSLContext.getInstance("TLSv1.2");
            assertEquals("TLSv1.2 protocol", "TLSv1.2", context.getProtocol());
        } catch (java.security.NoSuchAlgorithmException e) {
            skip("TLSv1.2 not available");
        }
    }

    public void testSSLContextDefault() throws Exception {
        assertNotNull("SSLContext.getDefault", SSLContext.getDefault());
    }

    public void testSSLContextInvalidAlgorithm() {
        assertThrows("SSLContext invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> SSLContext.getInstance("NO-SUCH-TLS"));
    }

    public void testKeyManagerFactoryPKIX() throws Exception {
        KeyManagerFactory factory = KeyManagerFactory.getInstance("PKIX");
        assertNotNull("KeyManagerFactory PKIX", factory);
        assertNotNull("KeyManagerFactory PKIX algorithm", factory.getAlgorithm());
    }

    public void testKeyManagerFactoryX509() throws Exception {
        KeyManagerFactory factory = KeyManagerFactory.getInstance("X509");
        assertNotNull("KeyManagerFactory X509", factory);
        assertNotNull("KeyManagerFactory X509 algorithm", factory.getAlgorithm());
    }

    public void testTrustManagerFactoryPKIXInit() throws Exception {
        TrustManagerFactory factory = TrustManagerFactory.getInstance("PKIX");
        factory.init(emptyKeyStore());
        TrustManager[] managers = factory.getTrustManagers();
        assertNotNull("TrustManagerFactory PKIX managers", managers);
        assertTrue("TrustManagerFactory PKIX manager count", managers.length > 0);
    }

    public void testTrustManagerFactoryX509Init() throws Exception {
        TrustManagerFactory factory = TrustManagerFactory.getInstance("X509");
        factory.init(emptyKeyStore());
        TrustManager[] managers = factory.getTrustManagers();
        assertNotNull("TrustManagerFactory X509 managers", managers);
        assertTrue("TrustManagerFactory X509 manager count", managers.length > 0);
    }

    public void testKeyManagerFactoryInvalidAlgorithm() {
        assertThrows("KeyManagerFactory invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> KeyManagerFactory.getInstance("NO-SUCH-KMF"));
    }

    public void testTrustManagerFactoryInvalidAlgorithm() {
        assertThrows("TrustManagerFactory invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> TrustManagerFactory.getInstance("NO-SUCH-TMF"));
    }

    public void testX509CertificateVerifyCorrectKey() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] tbs = "tbs".getBytes();
        byte[] signature = sign(kp, tbs);
        FakeCert cert = new FakeCert(tbs, signature, "SHA256withRSA");
        Provider provider = opensslProvider();
        if (provider == null) {
            return;
        }
        cert.verify(kp.getPublic(), provider);
    }

    public void testX509CertificateVerifyRejectsWrongKey() throws Exception {
        KeyPair kp = rsaKeyPair();
        KeyPair wrong = rsaKeyPair();
        byte[] tbs = "tbs".getBytes();
        FakeCert cert = new FakeCert(tbs, sign(kp, tbs), "SHA256withRSA");
        Provider provider = opensslProvider();
        if (provider == null) {
            return;
        }
        assertThrows("X509Certificate.verify rejects wrong key", java.security.SignatureException.class,
                () -> cert.verify(wrong.getPublic(), provider));
    }

    public void testX509CertificateVerifyRejectsTamperedSignature() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] tbs = "tbs".getBytes();
        byte[] signature = sign(kp, tbs);
        signature[0] ^= 1;
        FakeCert cert = new FakeCert(tbs, signature, "SHA256withRSA");
        Provider provider = opensslProvider();
        if (provider == null) {
            return;
        }
        assertThrows("X509Certificate.verify rejects tampered signature", java.security.SignatureException.class,
                () -> cert.verify(kp.getPublic(), provider));
    }

    public void testX509CRLVerifyCorrectKey() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] tbs = "crl".getBytes();
        FakeCRL crl = new FakeCRL(tbs, sign(kp, tbs), "SHA256withRSA");
        Provider provider = opensslProvider();
        if (provider == null) {
            return;
        }
        crl.verify(kp.getPublic(), provider);
    }

    public void testX509CRLVerifyRejectsWrongKey() throws Exception {
        KeyPair kp = rsaKeyPair();
        KeyPair wrong = rsaKeyPair();
        byte[] tbs = "crl".getBytes();
        FakeCRL crl = new FakeCRL(tbs, sign(kp, tbs), "SHA256withRSA");
        Provider provider = opensslProvider();
        if (provider == null) {
            return;
        }
        assertThrows("X509CRL.verify rejects wrong key", java.security.SignatureException.class,
                () -> crl.verify(wrong.getPublic(), provider));
    }

    public void testX509CRLVerifyRejectsTamperedSignature() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] tbs = "crl".getBytes();
        byte[] signature = sign(kp, tbs);
        signature[0] ^= 1;
        FakeCRL crl = new FakeCRL(tbs, signature, "SHA256withRSA");
        Provider provider = opensslProvider();
        if (provider == null) {
            return;
        }
        assertThrows("X509CRL.verify rejects tampered signature", java.security.SignatureException.class,
                () -> crl.verify(kp.getPublic(), provider));
    }

    public void testX509CRLEqualsSameEncoded() {
        FakeCRL first = new FakeCRL(new byte[] {1, 2}, new byte[] {3}, "SHA256withRSA");
        FakeCRL second = new FakeCRL(new byte[] {1, 2}, new byte[] {4}, "SHA256withRSA");
        assertTrue("X509CRL.equals same encoded", first.equals(second));
    }

    public void testX509CRLEqualsDifferentEncoded() {
        FakeCRL first = new FakeCRL(new byte[] {1, 2}, new byte[] {3}, "SHA256withRSA");
        FakeCRL second = new FakeCRL(new byte[] {9}, new byte[] {3}, "SHA256withRSA");
        assertFalse("X509CRL.equals different encoded", first.equals(second));
    }

    public void testX509CRLHashCodeSameEncoded() {
        FakeCRL first = new FakeCRL(new byte[] {1, 2}, new byte[] {3}, "SHA256withRSA");
        FakeCRL second = new FakeCRL(new byte[] {1, 2}, new byte[] {4}, "SHA256withRSA");
        assertEquals("X509CRL.hashCode same encoded", first.hashCode(), second.hashCode());
    }

    public void testX509CRLGetRevokedCertificateCertificateNull() {
        FakeCRL crl = new FakeCRL(new byte[] {1}, new byte[] {2}, "SHA256withRSA");
        assertThrows("X509CRL.getRevokedCertificate cert null", NullPointerException.class,
                () -> crl.getRevokedCertificate((X509Certificate) null));
    }

    public void testX509CRLGetRevokedCertificateCertificateAbsent() {
        FakeCRL crl = new FakeCRL(new byte[] {1}, new byte[] {2}, "SHA256withRSA");
        FakeCert cert = new FakeCert(new byte[] {1}, new byte[] {2}, "SHA256withRSA");
        assertNull("X509CRL.getRevokedCertificate absent", crl.getRevokedCertificate(cert));
    }

    private static final class FakeCert extends X509Certificate {
        private final byte[] tbs;
        private final byte[] signature;
        private final String sigAlg;

        FakeCert(byte[] tbs, byte[] signature, String sigAlg) {
            this.tbs = tbs;
            this.signature = signature;
            this.sigAlg = sigAlg;
        }

        public void checkValidity() {
        }

        public void checkValidity(Date date) {
        }

        public int getVersion() {
            return 3;
        }

        public BigInteger getSerialNumber() {
            return BigInteger.ONE;
        }

        public Principal getIssuerDN() {
            return new X500Principal("CN=Test");
        }

        public Principal getSubjectDN() {
            return new X500Principal("CN=Test");
        }

        public Date getNotBefore() {
            return new Date(0);
        }

        public Date getNotAfter() {
            return new Date(Long.MAX_VALUE);
        }

        public byte[] getTBSCertificate() {
            return tbs;
        }

        public byte[] getSignature() {
            return signature;
        }

        public String getSigAlgName() {
            return sigAlg;
        }

        public String getSigAlgOID() {
            return "1.2.840.113549.1.1.11";
        }

        public byte[] getSigAlgParams() {
            return null;
        }

        public boolean[] getIssuerUniqueID() {
            return null;
        }

        public boolean[] getSubjectUniqueID() {
            return null;
        }

        public boolean[] getKeyUsage() {
            return null;
        }

        public int getBasicConstraints() {
            return -1;
        }

        public byte[] getEncoded() {
            return tbs;
        }

        public PublicKey getPublicKey() {
            return null;
        }

        public void verify(PublicKey key) throws CertificateException, java.security.NoSuchAlgorithmException,
                java.security.InvalidKeyException, java.security.NoSuchProviderException,
                java.security.SignatureException {
            throw new UnsupportedOperationException();
        }

        public void verify(PublicKey key, String sigProvider) throws CertificateException,
                java.security.NoSuchAlgorithmException, java.security.InvalidKeyException,
                java.security.NoSuchProviderException, java.security.SignatureException {
            throw new UnsupportedOperationException();
        }

        public String toString() {
            return "FakeCert";
        }

        public boolean hasUnsupportedCriticalExtension() {
            return false;
        }

        public Set<String> getCriticalExtensionOIDs() {
            return null;
        }

        public Set<String> getNonCriticalExtensionOIDs() {
            return null;
        }

        public byte[] getExtensionValue(String oid) {
            return null;
        }
    }

    private static final class FakeCRL extends X509CRL {
        private final byte[] tbs;
        private final byte[] signature;
        private final String sigAlg;

        @Override public boolean isRevoked(java.security.cert.Certificate c) { return false; }
        @Override public String toString() { return "FakeCRL"; }

        FakeCRL(byte[] tbs, byte[] signature, String sigAlg) {
            this.tbs = tbs;
            this.signature = signature;
            this.sigAlg = sigAlg;
        }

        public byte[] getEncoded() {
            return tbs;
        }

        public void verify(PublicKey key) throws CRLException, java.security.NoSuchAlgorithmException,
                java.security.InvalidKeyException, java.security.NoSuchProviderException,
                java.security.SignatureException {
            throw new UnsupportedOperationException();
        }

        public void verify(PublicKey key, String sigProvider) throws CRLException,
                java.security.NoSuchAlgorithmException, java.security.InvalidKeyException,
                java.security.NoSuchProviderException, java.security.SignatureException {
            throw new UnsupportedOperationException();
        }

        public int getVersion() {
            return 2;
        }

        public Principal getIssuerDN() {
            return new X500Principal("CN=Test");
        }

        public Date getThisUpdate() {
            return new Date(0);
        }

        public Date getNextUpdate() {
            return null;
        }

        public X509CRLEntry getRevokedCertificate(BigInteger serialNumber) {
            return null;
        }

        public Set<? extends X509CRLEntry> getRevokedCertificates() {
            return null;
        }

        public byte[] getTBSCertList() {
            return tbs;
        }

        public byte[] getSignature() {
            return signature;
        }

        public String getSigAlgName() {
            return sigAlg;
        }

        public String getSigAlgOID() {
            return "1.2.840.113549.1.1.11";
        }

        public byte[] getSigAlgParams() {
            return null;
        }

        public boolean hasUnsupportedCriticalExtension() {
            return false;
        }

        public Set<String> getCriticalExtensionOIDs() {
            return null;
        }

        public Set<String> getNonCriticalExtensionOIDs() {
            return null;
        }

        public byte[] getExtensionValue(String oid) {
            return null;
        }
    }
}
