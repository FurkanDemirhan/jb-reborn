package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;
import static com.jbr.selftest.JbrCheck.skip;


import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Security;
import java.security.Signature;
import java.security.SignatureException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CRLException;
import java.security.cert.CertificateExpiredException;
import java.security.cert.CertificateNotYetValidException;
import java.security.cert.X509CRL;
import java.security.cert.X509CRLEntry;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.RSAPublicKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManagerFactory;
import javax.security.auth.x500.X500Principal;

/**
 * Self-tests for java.security, javax.crypto, java.security.cert and javax.net.ssl
 * against Android 10 documented behaviour.
 */
public class SecurityTests {

    // ---------------------------------------------------------------- helpers

    private static KeyPair rsaPair;
    private static KeyPair rsaOtherPair;

    private static synchronized KeyPair rsa() throws Exception {
        if (rsaPair == null) {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(1024);
            rsaPair = g.generateKeyPair();
        }
        return rsaPair;
    }

    private static synchronized KeyPair rsaOther() throws Exception {
        if (rsaOtherPair == null) {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(1024);
            rsaOtherPair = g.generateKeyPair();
        }
        return rsaOtherPair;
    }

    private static byte[] fill(int length, int value) {
        byte[] b = new byte[length];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) value;
        }
        return b;
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xf, 16));
            sb.append(Character.forDigit(b & 0xf, 16));
        }
        return sb.toString();
    }

    private static byte[] utf8(String s) throws Exception {
        return s.getBytes("UTF-8");
    }

    // --------------------------------------------------------- MessageDigest

    public void testMessageDigestSha256Abc() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        assertEquals("SHA-256(abc)", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                toHex(md.digest(utf8("abc"))));
    }

    public void testMessageDigestSha1Abc() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        assertEquals("SHA-1(abc)", "a9993e364706816aba3e25717850c26c9cd0d89d",
                toHex(md.digest(utf8("abc"))));
    }

    public void testMessageDigestSha384Abc() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-384");
        assertEquals("SHA-384(abc)",
                "cb00753f45a35e8bb5a03d699ac65007272c32ab0eded1631a8b605a43ff5bed"
                        + "8086072ba1e7cc2358baeca134c825a7",
                toHex(md.digest(utf8("abc"))));
    }

    public void testMessageDigestSha512Abc() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-512");
        assertEquals("SHA-512(abc)",
                "ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a"
                        + "2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f",
                toHex(md.digest(utf8("abc"))));
    }

    public void testMessageDigestMd5Abc() throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        assertEquals("MD5(abc)", "900150983cd24fb0d6963f7d28e17f72",
                toHex(md.digest(utf8("abc"))));
    }

    public void testMessageDigestEmptySha256() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        assertEquals("SHA-256(empty)",
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                toHex(md.digest()));
    }

    public void testMessageDigestEmptySha1() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        assertEquals("SHA-1(empty)", "da39a3ee5e6b4b0d3255bfef95601890afd80709",
                toHex(md.digest()));
    }

    public void testMessageDigestEmptyMd5() throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        assertEquals("MD5(empty)", "d41d8cd98f00b204e9800998ecf8427e", toHex(md.digest()));
    }

    public void testMessageDigestGetAlgorithm() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        assertEquals("MessageDigest algorithm", "SHA-256", md.getAlgorithm());
        assertNotNull("MessageDigest provider", md.getProvider());
    }

    public void testMessageDigestDigestLength() throws Exception {
        assertTrue("SHA-256 length", MessageDigest.getInstance("SHA-256").getDigestLength() == 32);
        assertTrue("SHA-512 length", MessageDigest.getInstance("SHA-512").getDigestLength() == 64);
        assertTrue("MD5 length", MessageDigest.getInstance("MD5").getDigestLength() == 16);
    }

    public void testMessageDigestReset() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(utf8("garbage"));
        md.reset();
        assertEquals("digest after reset", toHex(MessageDigest.getInstance("SHA-256").digest(utf8("abc"))),
                toHex(md.digest(utf8("abc"))));
    }

    public void testMessageDigestUpdateSingleByte() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        for (byte b : utf8("abc")) {
            md.update(b);
        }
        assertEquals("single byte updates", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                toHex(md.digest()));
    }

    public void testMessageDigestDigestTwiceResets() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        String first = toHex(md.digest(utf8("abc")));
        String second = toHex(md.digest(utf8("abc")));
        assertEquals("digest resets state", first, second);
    }

    public void testMessageDigestDigestIntoBuffer() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] out = new byte[40];
        int n = md.digest(out, 4, 32);
        assertTrue("digest(buffer) length", n == 32);
        assertTrue("digest(buffer) prefix untouched", out[0] == 0 && out[3] == 0);
        assertEquals("digest(buffer) value",
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                toHex(java.util.Arrays.copyOfRange(out, 4, 36)));
    }

    public void testMessageDigestClone() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(utf8("ab"));
        MessageDigest copy;
        try {
            copy = (MessageDigest) md.clone();
        } catch (CloneNotSupportedException e) {
            skip("SHA-256 MessageDigest is not cloneable");
            return;
        }
        md.update(utf8("c"));
        copy.update(utf8("c"));
        assertEquals("clone shares no state", toHex(md.digest()), toHex(copy.digest()));
    }

    public void testMessageDigestIsEqual() {
        assertTrue("isEqual same", MessageDigest.isEqual(new byte[] { 1, 2 }, new byte[] { 1, 2 }));
        assertFalse("isEqual different", MessageDigest.isEqual(new byte[] { 1, 2 }, new byte[] { 1, 3 }));
        assertFalse("isEqual length", MessageDigest.isEqual(new byte[] { 1 }, new byte[] { 1, 2 }));
        assertTrue("isEqual empty", MessageDigest.isEqual(new byte[0], new byte[0]));
    }

    public void testMessageDigestSha256Alias() throws Exception {
        assertEquals("SHA256 alias", toHex(MessageDigest.getInstance("SHA-256").digest(utf8("abc"))),
                toHex(MessageDigest.getInstance("SHA256").digest(utf8("abc"))));
    }

    public void testMessageDigestSha512Alias() throws Exception {
        assertEquals("SHA512 alias", toHex(MessageDigest.getInstance("SHA-512").digest(utf8("abc"))),
                toHex(MessageDigest.getInstance("SHA512").digest(utf8("abc"))));
    }

    public void testMessageDigestSha1Aliases() throws Exception {
        String expected = toHex(MessageDigest.getInstance("SHA-1").digest(utf8("abc")));
        assertEquals("SHA1 alias", expected, toHex(MessageDigest.getInstance("SHA1").digest(utf8("abc"))));
        assertEquals("SHA alias", expected, toHex(MessageDigest.getInstance("SHA").digest(utf8("abc"))));
    }

    public void testMessageDigestUnknownAlgorithmThrows() {
        assertThrows("unknown digest", NoSuchAlgorithmException.class, new Block() {
            public void run() throws Throwable {
                MessageDigest.getInstance("NOT-A-DIGEST");
            }
        });
    }

    // --------------------------------------------------------------- Signature

    private Signature sig(String algorithm) throws Exception {
        Signature s = Signature.getInstance(algorithm);
        assertNotNull("Signature " + algorithm, s);
        return s;
    }

    public void testSignatureSha256WithRsaNames() throws Exception {
        assertNotNull("SHA256withRSA", sig("SHA256withRSA"));
        assertNotNull("SHA256WithRSA", sig("SHA256WithRSA"));
        assertNotNull("RSA-SHA256", sig("RSA-SHA256"));
        assertNotNull("OID 1.2.840.113549.1.1.11", sig("1.2.840.113549.1.1.11"));
    }

    public void testSignatureSha1WithRsaNames() throws Exception {
        assertNotNull("SHA1withRSA", sig("SHA1withRSA"));
        assertNotNull("SHA1WithRSA", sig("SHA1WithRSA"));
        assertNotNull("RSA-SHA1", sig("RSA-SHA1"));
        assertNotNull("OID 1.2.840.113549.1.1.5", sig("1.2.840.113549.1.1.5"));
    }

    public void testSignatureSha384WithRsaNames() throws Exception {
        assertNotNull("SHA384withRSA", sig("SHA384withRSA"));
        assertNotNull("RSA-SHA384", sig("RSA-SHA384"));
    }

    public void testSignatureSha512WithRsaNames() throws Exception {
        assertNotNull("SHA512withRSA", sig("SHA512withRSA"));
        assertNotNull("RSA-SHA512", sig("RSA-SHA512"));
    }

    public void testSignatureSignVerify() throws Exception {
        KeyPair kp = rsa();
        Signature s = sig("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(utf8("hello"));
        byte[] signature = s.sign();
        assertTrue("signature non-empty", signature.length > 0);

        Signature v = sig("SHA256withRSA");
        v.initVerify(kp.getPublic());
        v.update(utf8("hello"));
        assertTrue("signature verifies", v.verify(signature));
    }

    public void testSignatureVerifyTamperedMessage() throws Exception {
        KeyPair kp = rsa();
        Signature s = sig("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(utf8("hello"));
        byte[] signature = s.sign();

        Signature v = sig("SHA256withRSA");
        v.initVerify(kp.getPublic());
        v.update(utf8("hell0"));
        assertFalse("tampered message rejected", v.verify(signature));
    }

    public void testSignatureVerifyWrongKey() throws Exception {
        KeyPair kp = rsa();
        Signature s = sig("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(utf8("hello"));
        byte[] signature = s.sign();

        Signature v = sig("SHA256withRSA");
        v.initVerify(rsaOther().getPublic());
        v.update(utf8("hello"));
        assertFalse("wrong key rejected", v.verify(signature));
    }

    public void testSignatureGetAlgorithm() throws Exception {
        assertTrue("algorithm mentions RSA", sig("SHA256withRSA").getAlgorithm().toUpperCase().contains("RSA"));
        assertNotNull("Signature provider", sig("SHA256withRSA").getProvider());
    }

    public void testSignatureUnknownAlgorithmThrows() {
        assertThrows("unknown signature", NoSuchAlgorithmException.class, new Block() {
            public void run() throws Throwable {
                Signature.getInstance("NOT-A-SIGNATURE");
            }
        });
    }

    // --------------------------------------------------------- KeyPairGenerator

    public void testKeyPairGeneratorRsa() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        assertEquals("KeyPairGenerator algorithm", "RSA", g.getAlgorithm());
        assertNotNull("KeyPairGenerator provider", g.getProvider());
        g.initialize(1024);
        KeyPair kp = g.generateKeyPair();
        assertNotNull("RSA public", kp.getPublic());
        assertNotNull("RSA private", kp.getPrivate());
        assertEquals("public algorithm", "RSA", kp.getPublic().getAlgorithm());
        assertEquals("private algorithm", "RSA", kp.getPrivate().getAlgorithm());
        assertEquals("public format", "X.509", kp.getPublic().getFormat());
        assertEquals("private format", "PKCS#8", kp.getPrivate().getFormat());
    }

    public void testKeyPairGeneratorRsaDistinct() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        KeyPair a = g.generateKeyPair();
        KeyPair b = g.generateKeyPair();
        assertFalse("two RSA keys differ", ((RSAPublicKey) a.getPublic()).getModulus()
                .equals(((RSAPublicKey) b.getPublic()).getModulus()));
    }

    public void testKeyPairGeneratorEcIfPresent() {
        KeyPairGenerator g;
        try {
            g = KeyPairGenerator.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            skip("EC KeyPairGenerator not supported by this runtime");
            return;
        }
        try {
            g.initialize(256);
            KeyPair kp = g.generateKeyPair();
            assertNotNull("EC public", kp.getPublic());
            assertNotNull("EC private", kp.getPrivate());
            assertEquals("EC public algorithm", "EC", kp.getPublic().getAlgorithm());
        } catch (Exception e) {
            skip("EC initialize failed: " + e.getClass().getSimpleName());
        }
    }

    // --------------------------------------------------------------- KeyFactory

    public void testKeyFactoryRsaGeneratePublic() throws Exception {
        RSAPublicKey pub = (RSAPublicKey) rsa().getPublic();
        KeyFactory kf = KeyFactory.getInstance("RSA");
        assertEquals("KeyFactory algorithm", "RSA", kf.getAlgorithm());
        PublicKey rebuilt = kf.generatePublic(new RSAPublicKeySpec(pub.getModulus(), pub.getPublicExponent()));
        assertEquals("rebuilt modulus", pub.getModulus(), ((RSAPublicKey) rebuilt).getModulus());
        assertEquals("rebuilt exponent", pub.getPublicExponent(), ((RSAPublicKey) rebuilt).getPublicExponent());
    }

    public void testKeyFactoryRsaGetKeySpec() throws Exception {
        RSAPublicKey pub = (RSAPublicKey) rsa().getPublic();
        KeyFactory kf = KeyFactory.getInstance("RSA");
        RSAPublicKeySpec spec = kf.getKeySpec(pub, RSAPublicKeySpec.class);
        assertEquals("key spec modulus", pub.getModulus(), spec.getModulus());
        assertEquals("key spec exponent", pub.getPublicExponent(), spec.getPublicExponent());
    }

    public void testKeyFactoryX509RoundTrip() throws Exception {
        PublicKey pub = rsa().getPublic();
        KeyFactory kf = KeyFactory.getInstance("RSA");
        PublicKey decoded = kf.generatePublic(new X509EncodedKeySpec(pub.getEncoded()));
        assertEquals("X509 round trip", toHex(pub.getEncoded()), toHex(decoded.getEncoded()));
    }

    public void testKeyFactoryInvalidSpecThrows() throws Exception {
        final KeyFactory kf = KeyFactory.getInstance("RSA");
        assertThrows("invalid encoded key", InvalidKeySpecException.class, new Block() {
            public void run() throws Throwable {
                kf.generatePublic(new X509EncodedKeySpec(new byte[] { 1, 2, 3 }));
            }
        });
    }

    public void testKeyFactoryUnknownAlgorithmThrows() {
        assertThrows("unknown KeyFactory", NoSuchAlgorithmException.class, new Block() {
            public void run() throws Throwable {
                KeyFactory.getInstance("NOT-A-KEY-FACTORY");
            }
        });
    }

    // ------------------------------------------------------------------ Cipher

    public void testCipherAesEcbKnownVector() throws Exception {
        Cipher c = Cipher.getInstance("AES/ECB/NoPadding");
        assertEquals("AES block size", 16, c.getBlockSize());
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(new byte[16], "AES"));
        byte[] out = c.doFinal(new byte[16]);
        assertEquals("AES-128 zero block", "66e94bd4ef8a2c3b884cfa59ca342b2e", toHex(out));
    }

    public void testCipherAesCbcRoundTrip() throws Exception {
        byte[] key = fill(16, 0x11);
        byte[] iv = fill(16, 0x22);
        byte[] plain = utf8("the quick brown fox");
        Cipher enc = Cipher.getInstance("AES/CBC/PKCS5Padding");
        enc.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        byte[] cipherText = enc.doFinal(plain);
        assertTrue("CBC ciphertext padded", cipherText.length % 16 == 0);

        Cipher dec = Cipher.getInstance("AES/CBC/PKCS5Padding");
        dec.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        assertEquals("CBC round trip", new String(plain, "UTF-8"), new String(dec.doFinal(cipherText), "UTF-8"));
    }

    public void testCipherAesCbcIvChangesCiphertext() throws Exception {
        byte[] key = fill(16, 0x33);
        byte[] plain = fill(16, 0x44);
        Cipher a = Cipher.getInstance("AES/CBC/NoPadding");
        a.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(fill(16, 0)));
        Cipher b = Cipher.getInstance("AES/CBC/NoPadding");
        b.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(fill(16, 1)));
        assertFalse("different IV, different ciphertext", toHex(a.doFinal(plain)).equals(toHex(b.doFinal(plain))));
    }

    public void testCipherDefaultTransform() throws Exception {
        Cipher c = Cipher.getInstance("AES");
        assertEquals("default AES transform name", "AES", c.getAlgorithm());
    }

    public void testCipherAesGcmIfSupported() throws Exception {
        Cipher c;
        try {
            c = Cipher.getInstance("AES/GCM/NoPadding");
        } catch (NoSuchAlgorithmException e) {
            skip("AES/GCM/NoPadding unavailable");
            return;
        }
        SecretKeySpec key = new SecretKeySpec(fill(16, 0x55), "AES");
        byte[] iv = fill(12, 0x66);
        byte[] plain = utf8("gcm payload");
        try {
            c.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(iv));
        } catch (InvalidAlgorithmParameterException e) {
            skip("GCM needs GCMParameterSpec");
            return;
        } catch (InvalidKeyException e) {
            skip("GCM rejects key");
            return;
        }
        byte[] cipherText = c.doFinal(plain);
        Cipher d = Cipher.getInstance("AES/GCM/NoPadding");
        d.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(iv));
        assertEquals("GCM round trip", new String(plain, "UTF-8"), new String(d.doFinal(cipherText), "UTF-8"));
    }

    public void testCipherGetAlgorithm() throws Exception {
        assertEquals("CBC algorithm", "AES/CBC/PKCS5Padding",
                Cipher.getInstance("AES/CBC/PKCS5Padding").getAlgorithm());
    }

    // --------------------------------------------------------------------- Mac

    public void testMacHmacSha256Vector() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        assertEquals("HmacSHA256 length", 32, mac.getMacLength());
        mac.init(new SecretKeySpec(fill(20, 0x0b), "HmacSHA256"));
        assertEquals("HmacSHA256 vector",
                "b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
                toHex(mac.doFinal(utf8("Hi There"))));
    }

    public void testMacHmacSha1Vector() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(fill(20, 0x0b), "HmacSHA1"));
        assertEquals("HmacSHA1 vector", "b617318655057264e28bc0b6fb378c8ef146be00",
                toHex(mac.doFinal(utf8("Hi There"))));
    }

    public void testMacHmacMd5Vector() throws Exception {
        Mac mac = Mac.getInstance("HmacMD5");
        mac.init(new SecretKeySpec(fill(16, 0x0b), "HmacMD5"));
        assertEquals("HmacMD5 vector", "9294727a3638bb1c13f48ef8158bfc9d",
                toHex(mac.doFinal(utf8("Hi There"))));
    }

    public void testMacDoFinalResets() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(fill(20, 0x0b), "HmacSHA256"));
        String first = toHex(mac.doFinal(utf8("Hi There")));
        String second = toHex(mac.doFinal(utf8("Hi There")));
        assertEquals("doFinal resets", first, second);
    }

    public void testMacReset() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(fill(20, 0x0b), "HmacSHA256"));
        mac.update(utf8("garbage"));
        mac.reset();
        assertEquals("reset clears state",
                "b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
                toHex(mac.doFinal(utf8("Hi There"))));
    }

    public void testMacEmptyKeyThrows() throws Exception {
        Mac.getInstance("HmacSHA256");
        assertThrows("empty HMAC key spec", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new SecretKeySpec(new byte[0], "HmacSHA256");
            }
        });
    }

    public void testMacHmacSha512() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(fill(20, 0x0b), "HmacSHA512"));
        assertTrue("HmacSHA512 output", mac.doFinal(utf8("x")).length == 64);
    }

    // ------------------------------------------------------------ SecureRandom

    public void testSecureRandomNextBytes() throws Exception {
        SecureRandom r = new SecureRandom();
        byte[] b = new byte[16];
        r.nextBytes(b);
        assertTrue("nextBytes keeps length", b.length == 16);
        assertTrue("SecureRandom algorithm non-empty", r.getAlgorithm().length() > 0);
    }

    public void testSecureRandomZeroLength() throws Exception {
        new SecureRandom().nextBytes(new byte[0]);
    }

    public void testSecureRandomSha1PrngDeterministic() throws Exception {
        SecureRandom a;
        SecureRandom b;
        try {
            a = SecureRandom.getInstance("SHA1PRNG");
            b = SecureRandom.getInstance("SHA1PRNG");
        } catch (NoSuchAlgorithmException e) {
            skip("SHA1PRNG unavailable");
            return;
        }
        a.setSeed(123L);
        b.setSeed(123L);
        byte[] x = new byte[16];
        byte[] y = new byte[16];
        a.nextBytes(x);
        b.nextBytes(y);
        assertFalse("SHA1PRNG output is not reproducible", java.util.Arrays.equals(x, y));
    }

    public void testSecureRandomGenerateSeed() throws Exception {
        SecureRandom r = new SecureRandom();
        byte[] seed = r.generateSeed(16);
        assertTrue("generateSeed length", seed != null && seed.length == 16);
    }

    public void testSecureRandomNextIntBound() throws Exception {
        SecureRandom r = new SecureRandom();
        for (int i = 0; i < 20; i++) {
            int v = r.nextInt(10);
            assertTrue("nextInt in range", v >= 0 && v < 10);
        }
    }

    public void testSecureRandomNextIntInvalidBoundThrows() throws Exception {
        final SecureRandom r = new SecureRandom();
        assertThrows("nextInt(0)", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                r.nextInt(0);
            }
        });
    }

    // ----------------------------------------------------------------- KeyStore

    public void testKeyStorePkcs12Empty() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        assertEquals("PKCS12 type", "PKCS12", ks.getType());
        ks.load(null, null);
        assertTrue("PKCS12 empty", ks.size() == 0);
        assertFalse("PKCS12 missing alias", ks.containsAlias("nope"));
        Enumeration<String> aliases = ks.aliases();
        assertTrue("PKCS12 no aliases", aliases == null || !aliases.hasMoreElements());
        assertNull("PKCS12 missing key", ks.getKey("nope", "pw".toCharArray()));
    }

    public void testKeyStoreDefaultTypeNonEmpty() {
        String type = KeyStore.getDefaultType();
        assertNotNull("default KeyStore type", type);
        assertTrue("default KeyStore type non-empty", type.length() > 0);
    }

    public void testKeyStorePkcs12SecretKeyRoundTrip() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        SecretKey key = new SecretKeySpec(fill(16, 0x77), "AES");
        KeyStore.PasswordProtection pw = new KeyStore.PasswordProtection("secret".toCharArray());
        try {
            ks.setEntry("alias", new KeyStore.SecretKeyEntry(key), pw);
        } catch (KeyStoreException e) {
            skip("PKCS12 does not accept secret keys: " + e.getMessage());
            return;
        }
        assertTrue("alias stored", ks.containsAlias("alias"));
        Key got = ks.getKey("alias", "secret".toCharArray());
        assertEquals("stored key algorithm", "AES", got.getAlgorithm());
        ks.deleteEntry("alias");
        assertFalse("alias deleted", ks.containsAlias("alias"));
    }

    public void testKeyStoreBksIfPresent() throws Exception {
        KeyStore ks;
        try {
            ks = KeyStore.getInstance("BKS");
        } catch (KeyStoreException e) {
            skip("BKS KeyStore unavailable");
            return;
        }
        ks.load(null, null);
        assertEquals("BKS type", "BKS", ks.getType());
        assertEquals("BKS empty", 0, ks.size());
    }

    public void testKeyStoreAndroidCaStoreType() throws Exception {
        KeyStore ks;
        try {
            ks = KeyStore.getInstance("AndroidCAStore");
        } catch (KeyStoreException e) {
            skip("AndroidCAStore unavailable");
            return;
        }
        assertEquals("AndroidCAStore type", "AndroidCAStore", ks.getType());
    }

    // --------------------------------------------------------------- Provider

    static class TestProvider extends Provider {
        TestProvider(String name) {
            super(name, 1.0, "test provider");
        }
    }

    public void testProviderPutReturnsPrevious() {
        Provider p = new TestProvider("TP");
        assertNull("first put", p.put("a", "1"));
        assertEquals("second put returns old", "1", p.put("a", "2"));
        assertEquals("put stored", "2", p.get("a"));
    }

    public void testProviderPutIfAbsent() {
        Provider p = new TestProvider("TP");
        assertNull("putIfAbsent absent", p.putIfAbsent("k", "v1"));
        assertEquals("putIfAbsent returns existing", "v1", p.putIfAbsent("k", "v2"));
        assertEquals("putIfAbsent keeps first", "v1", p.get("k"));
    }

    public void testProviderReplaceTwoArg() {
        Provider p = new TestProvider("TP");
        p.put("k", "v1");
        assertEquals("replace returns old", "v1", p.replace("k", "v2"));
        assertEquals("replace stored", "v2", p.get("k"));
        assertNull("replace missing", p.replace("missing", "x"));
        assertNull("replace missing not added", p.get("missing"));
    }

    public void testProviderReplaceThreeArg() {
        Provider p = new TestProvider("TP");
        p.put("k", "v1");
        assertTrue("replace matching", p.replace("k", "v1", "v2"));
        assertFalse("replace non-matching", p.replace("k", "v1", "v3"));
        assertEquals("replace result", "v2", p.get("k"));
        assertFalse("replace missing", p.replace("missing", "a", "b"));
    }

    public void testProviderGetOrDefault() {
        Provider p = new TestProvider("TP");
        assertEquals("getOrDefault absent", "d", p.getOrDefault("missing", "d"));
        p.put("k", "v");
        assertEquals("getOrDefault present", "v", p.getOrDefault("k", "d"));
    }

    public void testProviderReservedKeysIgnored() {
        Provider p = new TestProvider("TP");
        assertNull("reserved put", p.put("Provider.custom", "x"));
        assertNull("reserved not stored", p.get("Provider.custom"));
        assertNull("reserved remove", p.remove("Provider.id name"));
        assertEquals("Provider.id name kept", "TP", p.get("Provider.id name"));
    }

    public void testProviderRemove() {
        Provider p = new TestProvider("TP");
        p.put("k", "v");
        assertEquals("remove returns old", "v", p.remove("k"));
        assertNull("remove second time", p.remove("k"));
        assertNull("removed", p.get("k"));
    }

    public void testProviderClearRestoresInfo() {
        Provider p = new TestProvider("TP");
        p.put("k", "v");
        p.clear();
        assertNull("cleared", p.get("k"));
        assertEquals("Provider.id name after clear", "TP", p.get("Provider.id name"));
        assertNotNull("Provider.id className after clear", p.get("Provider.id className"));
    }

    public void testProviderPutAllSkipsReserved() {
        Provider p = new TestProvider("TP");
        Map<String, String> m = new HashMap<String, String>();
        m.put("Provider.x", "y");
        m.put("Foo.Bar", "Baz");
        p.putAll(m);
        assertNull("reserved putAll skipped", p.get("Provider.x"));
        assertEquals("normal putAll stored", "Baz", p.get("Foo.Bar"));
    }

    public void testProviderViewsUnmodifiable() {
        final Provider p = new TestProvider("TP");
        assertThrows("keySet unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                p.keySet().add("x");
            }
        });
        assertThrows("entrySet unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                p.entrySet().clear();
            }
        });
        assertThrows("values unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                p.values().clear();
            }
        });
    }

    public void testProviderGetServiceFromProperty() {
        Provider p = new TestProvider("TP");
        p.put("MessageDigest.SHA-999", "com.example.Foo");
        Provider.Service s = p.getService("MessageDigest", "sha-999");
        assertNotNull("service found case-insensitively", s);
        assertEquals("service type", "MessageDigest", s.getType());
        assertEquals("service algorithm", "SHA-999", s.getAlgorithm());
        assertEquals("service class", "com.example.Foo", s.getClassName());
        assertSame("service provider", p, s.getProvider());
        assertNull("unknown service", p.getService("MessageDigest", "NOPE"));
        assertNull("service attribute", s.getAttribute("KeySize"));
        assertTrue("service toString", s.toString().contains("MessageDigest"));
    }

    public void testProviderServiceAlias() {
        Provider p = new TestProvider("TP");
        p.put("MessageDigest.SHA-999", "com.example.Foo");
        p.put("Alg.Alias.MessageDigest.MYALG", "SHA-999");
        Provider.Service s = p.getService("MessageDigest", "MYALG");
        assertNotNull("alias service", s);
        assertEquals("alias canonical algorithm", "SHA-999", s.getAlgorithm());
    }

    public void testProviderGetServiceNullThrows() {
        final Provider p = new TestProvider("TP");
        assertThrows("getService(null, x)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getService(null, "x");
            }
        });
        assertThrows("getService(x, null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getService("x", null);
            }
        });
    }

    public void testProviderServiceRejectsParameterForDigest() {
        Provider p = new TestProvider("TP");
        p.put("MessageDigest.SHA-999", "com.example.Foo");
        final Provider.Service s = p.getService("MessageDigest", "SHA-999");
        assertThrows("MessageDigest service takes no parameter", java.security.InvalidParameterException.class,
                new Block() {
                    public void run() throws Throwable {
                        s.supportsParameter(new Object());
                    }
                });
    }

    public void testProviderServiceGetAttributeNullThrows() {
        Provider p = new TestProvider("TP");
        p.put("MessageDigest.SHA-999", "com.example.Foo");
        final Provider.Service s = p.getService("MessageDigest", "SHA-999");
        assertThrows("getAttribute(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                s.getAttribute(null);
            }
        });
    }

    // ------------------------------------------------------ MGF1ParameterSpec

    public void testMgf1Sha224NonNull() {
        assertNotNull("MGF1 SHA224", MGF1ParameterSpec.SHA224);
        assertEquals("MGF1 SHA224 digest", "SHA-224", MGF1ParameterSpec.SHA224.getDigestAlgorithm());
    }

    public void testMgf1Constants() {
        assertEquals("MGF1 SHA1", "SHA-1", MGF1ParameterSpec.SHA1.getDigestAlgorithm());
        assertEquals("MGF1 SHA256", "SHA-256", MGF1ParameterSpec.SHA256.getDigestAlgorithm());
        assertEquals("MGF1 SHA384", "SHA-384", MGF1ParameterSpec.SHA384.getDigestAlgorithm());
        assertEquals("MGF1 SHA512", "SHA-512", MGF1ParameterSpec.SHA512.getDigestAlgorithm());
    }

    public void testMgf1Custom() {
        assertEquals("MGF1 custom", "MD5", new MGF1ParameterSpec("MD5").getDigestAlgorithm());
    }

    public void testMgf1NullThrows() {
        assertThrows("MGF1 null digest", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                new MGF1ParameterSpec(null);
            }
        });
    }

    // ---------------------------------------------- X509Certificate / X509CRL

    static class FakeCert extends X509Certificate {
        private final byte[] tbs;
        private final byte[] signature;
        private final String algorithm;
        private final PublicKey publicKey;

        FakeCert(byte[] tbs, byte[] signature, String algorithm, PublicKey publicKey) {
            this.tbs = tbs;
            this.signature = signature;
            this.algorithm = algorithm;
            this.publicKey = publicKey;
        }

        public void checkValidity() throws CertificateExpiredException, CertificateNotYetValidException {
        }

        public void checkValidity(Date date) throws CertificateExpiredException, CertificateNotYetValidException {
        }

        public int getVersion() {
            return 3;
        }

        public BigInteger getSerialNumber() {
            return BigInteger.valueOf(42);
        }

        public java.security.Principal getIssuerDN() {
            return new X500Principal("CN=Test Issuer");
        }

        public java.security.Principal getSubjectDN() {
            return new X500Principal("CN=Test Subject");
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
            return algorithm;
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

        public void verify(PublicKey key) throws java.security.cert.CertificateException,
                NoSuchAlgorithmException, InvalidKeyException, SignatureException {
            Signature s = Signature.getInstance(getSigAlgName());
            s.initVerify(key);
            s.update(getTBSCertificate());
            if (!s.verify(getSignature())) {
                throw new SignatureException("Signature does not match.");
            }
        }

        public void verify(PublicKey key, String sigProvider) throws java.security.cert.CertificateException,
                NoSuchAlgorithmException, InvalidKeyException, SignatureException, java.security.NoSuchProviderException {
            Signature s = Signature.getInstance(getSigAlgName(), sigProvider);
            s.initVerify(key);
            s.update(getTBSCertificate());
            if (!s.verify(getSignature())) {
                throw new SignatureException("Signature does not match.");
            }
        }

        public PublicKey getPublicKey() {
            return publicKey;
        }

        public String toString() {
            return "FakeCert";
        }

        public Set<String> getCriticalExtensionOIDs() {
            return null;
        }

        public byte[] getExtensionValue(String oid) {
            return null;
        }

        public Set<String> getNonCriticalExtensionOIDs() {
            return null;
        }

        public boolean hasUnsupportedCriticalExtension() {
            return false;
        }
    }

    static class FakeCrl extends X509CRL {
        @Override public boolean isRevoked(java.security.cert.Certificate c) { return false; }
        private final byte[] tbs;
        private final byte[] signature;
        private final String algorithm;

        FakeCrl(byte[] tbs, byte[] signature, String algorithm) {
            this.tbs = tbs;
            this.signature = signature;
            this.algorithm = algorithm;
        }

        public byte[] getEncoded() {
            return tbs;
        }

        public void verify(PublicKey key) throws CRLException, NoSuchAlgorithmException,
                InvalidKeyException, java.security.NoSuchProviderException, SignatureException {
            Signature s = Signature.getInstance(getSigAlgName());
            s.initVerify(key);
            s.update(getTBSCertList());
            if (!s.verify(getSignature())) {
                throw new SignatureException("Signature does not match.");
            }
        }

        public void verify(PublicKey key, String sigProvider) throws CRLException, NoSuchAlgorithmException,
                InvalidKeyException, java.security.NoSuchProviderException, SignatureException {
            Signature s = Signature.getInstance(getSigAlgName(), sigProvider);
            s.initVerify(key);
            s.update(getTBSCertList());
            if (!s.verify(getSignature())) {
                throw new SignatureException("Signature does not match.");
            }
        }

        public int getVersion() {
            return 2;
        }

        public java.security.Principal getIssuerDN() {
            return new X500Principal("CN=Test Issuer");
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
            return algorithm;
        }

        public String getSigAlgOID() {
            return "1.2.840.113549.1.1.11";
        }

        public byte[] getSigAlgParams() {
            return null;
        }

        public Set<String> getCriticalExtensionOIDs() {
            return null;
        }

        public byte[] getExtensionValue(String oid) {
            return null;
        }

        public Set<String> getNonCriticalExtensionOIDs() {
            return null;
        }

        public boolean hasUnsupportedCriticalExtension() {
            return false;
        }

        public String toString() {
            return "FakeCrl";
        }
    }

    private static Provider sslProvider() {
        return Security.getProvider("AndroidOpenSSL");
    }

    public void testX509CertificateVerifyAcceptsCorrectKey() throws Exception {
        KeyPair kp = rsa();
        byte[] tbs = utf8("jbr-tbs");
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(tbs);
        FakeCert cert = new FakeCert(tbs, s.sign(), "SHA256withRSA", kp.getPublic());
        Provider p = sslProvider();
        if (p == null) {
            skip("AndroidOpenSSL provider missing");
            return;
        }
        cert.verify(kp.getPublic(), p);
        cert.verify(kp.getPublic());
    }

    public void testX509CertificateVerifyRejectsWrongKey() throws Exception {
        KeyPair kp = rsa();
        byte[] tbs = utf8("jbr-tbs");
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(tbs);
        final FakeCert cert = new FakeCert(tbs, s.sign(), "SHA256withRSA", kp.getPublic());
        final Provider p = sslProvider();
        if (p == null) {
            skip("AndroidOpenSSL provider missing");
            return;
        }
        final PublicKey wrong = rsaOther().getPublic();
        assertThrows("wrong key rejected", SignatureException.class, new Block() {
            public void run() throws Throwable {
                cert.verify(wrong, p);
            }
        });
    }

    public void testX509CertificateBasicAccessors() throws Exception {
        KeyPair kp = rsa();
        FakeCert cert = new FakeCert(new byte[] { 1 }, new byte[] { 2 }, "SHA256withRSA", kp.getPublic());
        assertEquals("cert version", 3, cert.getVersion());
        assertEquals("cert serial", BigInteger.valueOf(42), cert.getSerialNumber());
        assertEquals("cert sig algorithm", "SHA256withRSA", cert.getSigAlgName());
        assertSame("cert public key", kp.getPublic(), cert.getPublicKey());
        assertEquals("cert type", "X.509", cert.getType());
        assertNotNull("cert issuer DN", cert.getIssuerDN());
        assertNotNull("cert subject DN", cert.getSubjectDN());
    }

    public void testX509CrlVerifyAcceptsCorrectKey() throws Exception {
        KeyPair kp = rsa();
        byte[] tbs = utf8("jbr-crl");
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(tbs);
        FakeCrl crl = new FakeCrl(tbs, s.sign(), "SHA256withRSA");
        Provider p = sslProvider();
        if (p == null) {
            skip("AndroidOpenSSL provider missing");
            return;
        }
        crl.verify(kp.getPublic(), p);
    }

    public void testX509CrlVerifyRejectsWrongKey() throws Exception {
        KeyPair kp = rsa();
        byte[] tbs = utf8("jbr-crl");
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(tbs);
        final FakeCrl crl = new FakeCrl(tbs, s.sign(), "SHA256withRSA");
        final Provider p = sslProvider();
        if (p == null) {
            skip("AndroidOpenSSL provider missing");
            return;
        }
        final PublicKey wrong = rsaOther().getPublic();
        assertThrows("CRL wrong key rejected", SignatureException.class, new Block() {
            public void run() throws Throwable {
                crl.verify(wrong, p);
            }
        });
    }

    public void testX509CrlEqualsAndHashCode() throws Exception {
        byte[] tbs = utf8("same-crl");
        FakeCrl a = new FakeCrl(tbs, new byte[] { 1 }, "SHA256withRSA");
        FakeCrl b = new FakeCrl(tbs.clone(), new byte[] { 2 }, "SHA256withRSA");
        FakeCrl c = new FakeCrl(utf8("other-crl"), new byte[] { 1 }, "SHA256withRSA");
        assertTrue("same encoded equals", a.equals(b));
        assertEquals("same encoded hashCode", a.hashCode(), b.hashCode());
        assertFalse("different encoded", a.equals(c));
    }

    public void testX509CrlGetRevokedCertificateNullThrows() {
        final FakeCrl crl = new FakeCrl(new byte[] { 1 }, new byte[] { 2 }, "SHA256withRSA");
        assertThrows("null certificate", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                crl.getRevokedCertificate((X509Certificate) null);
            }
        });
    }

    // ------------------------------------------------------------------- SSL

    public void testSslContextTls() throws Exception {
        SSLContext ctx;
        try {
            ctx = SSLContext.getInstance("TLS");
        } catch (NoSuchAlgorithmException e) {
            skip("TLS SSLContext unavailable");
            return;
        }
        ctx.init(null, null, null);
        assertEquals("SSLContext protocol", "TLS", ctx.getProtocol());
        assertNotNull("SSLContext provider", ctx.getProvider());
        assertNotNull("SSLContext socket factory", ctx.getSocketFactory());
        assertNotNull("SSLContext server socket factory", ctx.getServerSocketFactory());
        assertNotNull("SSLContext client sessions", ctx.getClientSessionContext());
        assertNotNull("SSLContext server sessions", ctx.getServerSessionContext());
    }

    public void testSslContextTls12IfPresent() throws Exception {
        try {
            assertEquals("TLSv1.2 protocol", "TLSv1.2", SSLContext.getInstance("TLSv1.2").getProtocol());
        } catch (NoSuchAlgorithmException e) {
            skip("TLSv1.2 SSLContext unavailable");
        }
    }

    public void testSslContextCreateSslEngine() throws Exception {
        SSLContext ctx;
        try {
            ctx = SSLContext.getInstance("TLS");
        } catch (NoSuchAlgorithmException e) {
            skip("TLS SSLContext unavailable");
            return;
        }
        ctx.init(null, null, null);
        SSLEngine engine = ctx.createSSLEngine();
        assertNotNull("SSLEngine", engine);
        assertFalse("SSLEngine default client mode", engine.getUseClientMode());
        engine.setUseClientMode(true);
        assertTrue("SSLEngine client mode set", engine.getUseClientMode());
    }

    public void testSslContextDefaultParameters() throws Exception {
        SSLContext ctx;
        try {
            ctx = SSLContext.getInstance("TLS");
        } catch (NoSuchAlgorithmException e) {
            skip("TLS SSLContext unavailable");
            return;
        }
        ctx.init(null, null, null);
        SSLParameters params = ctx.getDefaultSSLParameters();
        assertNotNull("default SSLParameters", params);
        assertTrue("default cipher suites", params.getCipherSuites() != null && params.getCipherSuites().length > 0);
        assertTrue("default protocols", params.getProtocols() != null && params.getProtocols().length > 0);
    }

    public void testSslContextSupportedParameters() throws Exception {
        SSLContext ctx;
        try {
            ctx = SSLContext.getInstance("TLS");
        } catch (NoSuchAlgorithmException e) {
            skip("TLS SSLContext unavailable");
            return;
        }
        ctx.init(null, null, null);
        SSLParameters params = ctx.getSupportedSSLParameters();
        assertNotNull("supported SSLParameters", params);
        assertTrue("supported cipher suites", params.getCipherSuites() != null
                && params.getCipherSuites().length > 0);
        assertTrue("supported protocols", params.getProtocols() != null && params.getProtocols().length > 0);
    }

    public void testSslParametersCipherSuites() {
        SSLParameters p = new SSLParameters();
        String[] suites = new String[] { "TLS_RSA_WITH_AES_128_CBC_SHA" };
        p.setCipherSuites(suites);
        assertEquals("cipher suites length", 1, p.getCipherSuites().length);
        assertEquals("cipher suite value", suites[0], p.getCipherSuites()[0]);
    }

    public void testSslParametersProtocols() {
        SSLParameters p = new SSLParameters();
        p.setProtocols(new String[] { "TLSv1" });
        assertEquals("protocols length", 1, p.getProtocols().length);
        assertEquals("protocol value", "TLSv1", p.getProtocols()[0]);
    }

    public void testSslParametersNeedClientAuth() {
        SSLParameters p = new SSLParameters();
        assertFalse("needClientAuth default", p.getNeedClientAuth());
        p.setNeedClientAuth(true);
        assertTrue("needClientAuth set", p.getNeedClientAuth());
        p.setNeedClientAuth(false);
        assertFalse("needClientAuth cleared", p.getNeedClientAuth());
    }

    public void testSslParametersWantClientAuth() {
        SSLParameters p = new SSLParameters();
        assertFalse("wantClientAuth default", p.getWantClientAuth());
        p.setWantClientAuth(true);
        assertTrue("wantClientAuth set", p.getWantClientAuth());
        p.setWantClientAuth(false);
        assertFalse("wantClientAuth cleared", p.getWantClientAuth());
    }

    public void testSslParametersEndpointIdentification() {
        SSLParameters p = new SSLParameters();
        assertNull("endpoint identification default", p.getEndpointIdentificationAlgorithm());
        p.setEndpointIdentificationAlgorithm("HTTPS");
        assertEquals("endpoint identification set", "HTTPS", p.getEndpointIdentificationAlgorithm());
        p.setEndpointIdentificationAlgorithm(null);
        assertNull("endpoint identification cleared", p.getEndpointIdentificationAlgorithm());
    }

    public void testKeyManagerFactoryX509AndPkix() throws Exception {
        KeyManagerFactory x509 = KeyManagerFactory.getInstance("X509");
        assertNotNull("KeyManagerFactory X509", x509);
        assertTrue("X509 algorithm", x509.getAlgorithm().equalsIgnoreCase("X509"));
        KeyManagerFactory pkix = KeyManagerFactory.getInstance("PKIX");
        assertNotNull("KeyManagerFactory PKIX", pkix);
        assertTrue("PKIX resolves", pkix.getAlgorithm().equalsIgnoreCase("PKIX")
                || pkix.getAlgorithm().equalsIgnoreCase("X509"));
        assertNotNull("KeyManagerFactory default algorithm", KeyManagerFactory.getDefaultAlgorithm());
    }

    public void testTrustManagerFactoryX509AndPkix() throws Exception {
        TrustManagerFactory x509 = TrustManagerFactory.getInstance("X509");
        assertNotNull("TrustManagerFactory X509", x509);
        assertTrue("X509 algorithm", x509.getAlgorithm().equalsIgnoreCase("X509"));
        TrustManagerFactory pkix = TrustManagerFactory.getInstance("PKIX");
        assertNotNull("TrustManagerFactory PKIX", pkix);
        assertTrue("PKIX resolves", pkix.getAlgorithm().equalsIgnoreCase("PKIX")
                || pkix.getAlgorithm().equalsIgnoreCase("X509"));
        assertNotNull("TrustManagerFactory default algorithm", TrustManagerFactory.getDefaultAlgorithm());
    }

    public void testTrustManagerFactoryInitWithDefaultStore() throws Exception {
        TrustManagerFactory tmf = TrustManagerFactory.getInstance("X509");
        try {
            tmf.init((KeyStore) null);
        } catch (Exception e) {
            skip("default trust store unavailable: " + e.getClass().getSimpleName());
            return;
        }
        assertNotNull("trust managers", tmf.getTrustManagers());
        assertTrue("at least one trust manager", tmf.getTrustManagers().length > 0);
    }

    public void testKeyManagerFactoryInitWithNullStore() throws Exception {
        KeyManagerFactory kmf = KeyManagerFactory.getInstance("X509");
        try {
            kmf.init(null, null);
        } catch (Exception e) {
            skip("default key store unavailable: " + e.getClass().getSimpleName());
            return;
        }
        assertNotNull("key managers", kmf.getKeyManagers());
    }

    public void testSslContextInitAndSocketFactory() throws Exception {
        SSLContext ctx;
        try {
            ctx = SSLContext.getInstance("TLS");
        } catch (NoSuchAlgorithmException e) {
            skip("TLS SSLContext unavailable");
            return;
        }
        try {
            ctx.init(null, null, null);
        } catch (Exception e) {
            skip("SSLContext init: " + e.getClass().getSimpleName());
            return;
        }
        assertNotNull("initialized socket factory", ctx.getSocketFactory());
    }

    public void testSslContextUnknownProtocolThrows() {
        assertThrows("unknown SSLContext", NoSuchAlgorithmException.class, new Block() {
            public void run() throws Throwable {
                SSLContext.getInstance("NOT-A-PROTOCOL");
            }
        });
    }

    public void testSignatureMd5WithRsaIfPresent() throws Exception {
        try {
            assertNotNull("MD5withRSA", Signature.getInstance("MD5withRSA"));
        } catch (NoSuchAlgorithmException e) {
            skip("MD5withRSA unavailable");
        }
    }

    public void testKeyStoreGetKeyMissingReturnsNull() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        assertNull("missing key", ks.getKey("missing", "pw".toCharArray()));
        assertNull("missing certificate", ks.getCertificate("missing"));
        assertNull("missing chain", ks.getCertificateChain("missing"));
    }

    public void testPrivateKeyInterfaces() throws Exception {
        PrivateKey priv = rsa().getPrivate();
        assertTrue("RSAPrivateKey", priv instanceof RSAPrivateKey);
        assertTrue("modulus positive", ((RSAPrivateKey) priv).getModulus().signum() > 0);
    }

    public void testKeyStoreLoadFromStream() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        assertEquals("loaded empty store", 0, ks.size());
        try {
            ks.load(new ByteArrayInputStream(new byte[0]), new char[0]);
            fail("empty PKCS12 stream should not load silently");
        } catch (java.io.IOException e) {
            // expected: an empty stream is not a valid PKCS12 file
        }
    }
}
