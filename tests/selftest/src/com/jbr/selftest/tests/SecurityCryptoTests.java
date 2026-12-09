package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class SecurityCryptoTests {

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte b : data) {
            sb.append(Character.forDigit((b >> 4) & 0xf, 16));
            sb.append(Character.forDigit(b & 0xf, 16));
        }
        return sb.toString();
    }

    private static KeyPair rsaKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(1024);
        return generator.generateKeyPair();
    }

    private static SecretKey aesKey(int fill) {
        byte[] bytes = new byte[16];
        Arrays.fill(bytes, (byte) fill);
        return new SecretKeySpec(bytes, "AES");
    }

    private static byte[] iv(int length) {
        byte[] bytes = new byte[length];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) i;
        }
        return bytes;
    }

    public void testMessageDigestSHA256KnownVector() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] out = md.digest("abc".getBytes());
        assertEquals("SHA-256 abc", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hex(out));
    }

    public void testMessageDigestSHA384KnownVector() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-384");
        byte[] out = md.digest("abc".getBytes());
        assertEquals("SHA-384 abc",
                "cb00753f45a35e8bb5a03d699ac65007272c32ab0eded1631a8b605a43ff5bed8086072ba1e7cc2358baeca134c825a7",
                hex(out));
    }

    public void testMessageDigestSHA512KnownVector() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-512");
        byte[] out = md.digest("abc".getBytes());
        assertEquals("SHA-512 abc",
                "ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f",
                hex(out));
    }

    public void testMessageDigestSHA1KnownVector() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] out = md.digest("abc".getBytes());
        assertEquals("SHA-1 abc", "a9993e364706816aba3e25717850c26c9cd0d89d", hex(out));
    }

    public void testMessageDigestMD5KnownVector() throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] out = md.digest("abc".getBytes());
        assertEquals("MD5 abc", "900150983cd24fb0d6963f7d28e17f72", hex(out));
    }

    public void testMessageDigestSHA224IfAvailable() throws Exception {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-224");
            assertEquals("SHA-224 digest length", 28L, (long) md.getDigestLength());
        } catch (java.security.NoSuchAlgorithmException e) {
            skip("SHA-224 not available");
        }
    }

    public void testMessageDigestAlgorithmName() throws Exception {
        assertEquals("MessageDigest.getAlgorithm", "SHA-256", MessageDigest.getInstance("SHA-256").getAlgorithm());
    }

    public void testMessageDigestProvider() throws Exception {
        assertNotNull("MessageDigest.getProvider", MessageDigest.getInstance("SHA-256").getProvider());
    }

    public void testMessageDigestDigestLengths() throws Exception {
        assertEquals("SHA-256 length", 32L, (long) MessageDigest.getInstance("SHA-256").getDigestLength());
        assertEquals("SHA-384 length", 48L, (long) MessageDigest.getInstance("SHA-384").getDigestLength());
        assertEquals("SHA-512 length", 64L, (long) MessageDigest.getInstance("SHA-512").getDigestLength());
    }

    public void testMessageDigestUpdateInParts() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update((byte) 'a');
        md.update((byte) 'b');
        md.update((byte) 'c');
        assertEquals("SHA-256 update in parts", hex(MessageDigest.getInstance("SHA-256").digest("abc".getBytes())),
                hex(md.digest()));
    }

    public void testMessageDigestReset() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update("abc".getBytes());
        md.reset();
        assertEquals("SHA-256 reset", hex(MessageDigest.getInstance("SHA-256").digest("abc".getBytes())),
                hex(md.digest("abc".getBytes())));
    }

    public void testMessageDigestDigestTwice() throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] first = md.digest("abc".getBytes());
        byte[] second = md.digest("abc".getBytes());
        assertTrue("SHA-256 digest resets", Arrays.equals(first, second));
    }

    public void testMessageDigestInvalidAlgorithm() {
        assertThrows("MessageDigest invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> MessageDigest.getInstance("NO-SUCH-DIGEST"));
    }

    public void testMessageDigestToString() throws Exception {
        assertNotNull("MessageDigest.toString", MessageDigest.getInstance("SHA-256").toString());
    }

    public void testSignatureSHA256withRSA() throws Exception {
        assertNotNull("Signature SHA256withRSA", Signature.getInstance("SHA256withRSA"));
    }

    public void testSignatureSHA256WithRSAEncryptionAlias() throws Exception {
        assertNotNull("Signature SHA256WithRSAEncryption alias", Signature.getInstance("SHA256WithRSAEncryption"));
    }

    public void testSignatureRSASHA256Alias() throws Exception {
        assertNotNull("Signature RSA-SHA256 alias", Signature.getInstance("RSA-SHA256"));
    }

    public void testSignatureSHA1withRSA() throws Exception {
        assertNotNull("Signature SHA1withRSA", Signature.getInstance("SHA1withRSA"));
    }

    public void testSignatureSHA384withRSA() throws Exception {
        assertNotNull("Signature SHA384withRSA", Signature.getInstance("SHA384withRSA"));
    }

    public void testSignatureSHA512withRSA() throws Exception {
        assertNotNull("Signature SHA512withRSA", Signature.getInstance("SHA512withRSA"));
    }

    public void testSignatureMD5withRSA() throws Exception {
        assertNotNull("Signature MD5withRSA", Signature.getInstance("MD5withRSA"));
    }

    public void testSignatureSignVerifyRoundTrip() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] data = "hello".getBytes();
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(kp.getPrivate());
        signer.update(data);
        byte[] signature = signer.sign();

        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(kp.getPublic());
        verifier.update(data);
        assertTrue("SHA256withRSA verifies", verifier.verify(signature));
    }

    public void testSignatureVerifyTampered() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] data = "hello".getBytes();
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(kp.getPrivate());
        signer.update(data);
        byte[] signature = signer.sign();
        byte[] tampered = signature.clone();
        tampered[0] ^= 1;

        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(kp.getPublic());
        verifier.update(data);
        assertFalse("SHA256withRSA rejects tampered", verifier.verify(tampered));
    }

    public void testSignatureGetAlgorithm() throws Exception {
        assertNotNull("Signature.getAlgorithm", Signature.getInstance("SHA256withRSA").getAlgorithm());
    }

    public void testSignatureGetProvider() throws Exception {
        assertNotNull("Signature.getProvider", Signature.getInstance("SHA256withRSA").getProvider());
    }

    public void testSignatureInitSignNull() throws Exception {
        Signature signature = Signature.getInstance("SHA256withRSA");
        assertThrows("Signature.initSign null", java.security.InvalidKeyException.class, () -> signature.initSign(null));
    }

    public void testSignatureInvalidAlgorithm() {
        assertThrows("Signature invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> Signature.getInstance("NO-SUCH-SIGNATURE"));
    }

    public void testKeyPairGeneratorRSA() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(1024);
        KeyPair kp = generator.generateKeyPair();
        assertEquals("RSA public algorithm", "RSA", kp.getPublic().getAlgorithm());
        assertEquals("RSA private algorithm", "RSA", kp.getPrivate().getAlgorithm());
    }

    public void testKeyPairGeneratorRSAWithSecureRandom() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(1024, new SecureRandom());
        assertNotNull("RSA KeyPairGenerator with SecureRandom", generator.generateKeyPair().getPublic());
    }

    public void testKeyPairGeneratorECIfAvailable() throws Exception {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(256);
            KeyPair kp = generator.generateKeyPair();
            assertNotNull("EC public key", kp.getPublic());
            assertNotNull("EC private key", kp.getPrivate());
        } catch (Exception e) {
            skip("EC KeyPairGenerator not available: " + e.getClass().getSimpleName());
        }
    }

    public void testKeyPairGeneratorInvalidAlgorithm() {
        assertThrows("KeyPairGenerator invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> KeyPairGenerator.getInstance("NO-SUCH-KEYPAIR"));
    }

    public void testKeyFactoryRSAPublicRoundTrip() throws Exception {
        KeyPair kp = rsaKeyPair();
        java.security.KeyFactory factory = java.security.KeyFactory.getInstance("RSA");
        RSAPublicKey pub = (RSAPublicKey) kp.getPublic();
        PublicKey rebuilt = factory.generatePublic(new RSAPublicKeySpec(pub.getModulus(), pub.getPublicExponent()));
        assertTrue("KeyFactory RSA public roundtrip", Arrays.equals(kp.getPublic().getEncoded(), rebuilt.getEncoded()));
    }

    public void testKeyFactoryRSAAlgorithm() throws Exception {
        assertEquals("KeyFactory algorithm", "RSA", java.security.KeyFactory.getInstance("RSA").getAlgorithm());
    }

    public void testKeyFactoryInvalidEncodedKey() throws Exception {
        java.security.KeyFactory factory = java.security.KeyFactory.getInstance("RSA");
        assertThrows("KeyFactory invalid X509 key", java.security.spec.InvalidKeySpecException.class,
                () -> factory.generatePublic(new X509EncodedKeySpec(new byte[] {1, 2, 3})));
    }

    public void testCipherAESCBCRoundTrip() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        SecretKey key = aesKey(0);
        IvParameterSpec iv = new IvParameterSpec(iv(16));
        cipher.init(Cipher.ENCRYPT_MODE, key, iv);
        byte[] encrypted = cipher.doFinal("hello".getBytes());
        cipher.init(Cipher.DECRYPT_MODE, key, iv);
        assertTrue("AES/CBC roundtrip", Arrays.equals("hello".getBytes(), cipher.doFinal(encrypted)));
    }

    public void testCipherAESGCMRoundTrip() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKey key = aesKey(0);
        IvParameterSpec iv = new IvParameterSpec(iv(12));
        cipher.init(Cipher.ENCRYPT_MODE, key, iv);
        byte[] encrypted = cipher.doFinal("hello".getBytes());
        cipher.init(Cipher.DECRYPT_MODE, key, iv);
        assertTrue("AES/GCM roundtrip", Arrays.equals("hello".getBytes(), cipher.doFinal(encrypted)));
    }

    public void testCipherAESECBRoundTrip() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        SecretKey key = aesKey(0);
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encrypted = cipher.doFinal("hello".getBytes());
        cipher.init(Cipher.DECRYPT_MODE, key);
        assertTrue("AES/ECB roundtrip", Arrays.equals("hello".getBytes(), cipher.doFinal(encrypted)));
    }

    public void testCipherAESWrongKeyCBC() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        IvParameterSpec iv = new IvParameterSpec(iv(16));
        cipher.init(Cipher.ENCRYPT_MODE, aesKey(0), iv);
        byte[] encrypted = cipher.doFinal("hello".getBytes());
        cipher.init(Cipher.DECRYPT_MODE, aesKey(1), iv);
        assertThrows("AES/CBC wrong key", BadPaddingException.class, () -> cipher.doFinal(encrypted));
    }

    public void testCipherAESGCMTampered() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKey key = aesKey(0);
        IvParameterSpec iv = new IvParameterSpec(iv(12));
        cipher.init(Cipher.ENCRYPT_MODE, key, iv);
        byte[] encrypted = cipher.doFinal("hello".getBytes());
        byte[] tampered = encrypted.clone();
        tampered[tampered.length - 1] ^= 1;
        cipher.init(Cipher.DECRYPT_MODE, key, iv);
        assertThrows("AES/GCM tampered", BadPaddingException.class, () -> cipher.doFinal(tampered));
    }

    public void testCipherRSAEncryptDecrypt() throws Exception {
        KeyPair kp = rsaKeyPair();
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, kp.getPublic());
        byte[] encrypted = cipher.doFinal("hello".getBytes());
        cipher.init(Cipher.DECRYPT_MODE, kp.getPrivate());
        assertTrue("RSA encrypt/decrypt", Arrays.equals("hello".getBytes(), cipher.doFinal(encrypted)));
    }

    public void testCipherGetAlgorithm() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        assertTrue("Cipher.getAlgorithm contains AES", cipher.getAlgorithm().contains("AES"));
    }

    public void testCipherGetBlockSizeAES() throws Exception {
        assertEquals("AES block size", 16L, (long) Cipher.getInstance("AES/CBC/PKCS5Padding").getBlockSize());
    }

    public void testCipherGetProvider() throws Exception {
        assertNotNull("Cipher.getProvider", Cipher.getInstance("AES/CBC/PKCS5Padding").getProvider());
    }

    public void testCipherInvalidTransformation() {
        assertThrows("Cipher invalid transformation", java.security.NoSuchAlgorithmException.class,
                () -> Cipher.getInstance("NOPE/NOPE/NOPE"));
    }

    public void testMacHmacSHA1Deterministic() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec("key".getBytes(), "HmacSHA1"));
        byte[] first = mac.doFinal("data".getBytes());
        byte[] second = mac.doFinal("data".getBytes());
        assertTrue("HmacSHA1 deterministic", Arrays.equals(first, second));
    }

    public void testMacHmacSHA256Deterministic() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("key".getBytes(), "HmacSHA256"));
        byte[] first = mac.doFinal("data".getBytes());
        byte[] second = mac.doFinal("data".getBytes());
        assertTrue("HmacSHA256 deterministic", Arrays.equals(first, second));
    }

    public void testMacDifferentData() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("key".getBytes(), "HmacSHA256"));
        byte[] first = mac.doFinal("data".getBytes());
        byte[] second = mac.doFinal("other".getBytes());
        assertFalse("HmacSHA256 different data", Arrays.equals(first, second));
    }

    public void testMacDifferentKey() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("key".getBytes(), "HmacSHA256"));
        byte[] first = mac.doFinal("data".getBytes());
        mac.init(new SecretKeySpec("other".getBytes(), "HmacSHA256"));
        byte[] second = mac.doFinal("data".getBytes());
        assertFalse("HmacSHA256 different key", Arrays.equals(first, second));
    }

    public void testMacLength() throws Exception {
        assertTrue("HmacSHA256 mac length", Mac.getInstance("HmacSHA256").getMacLength() > 0);
    }

    public void testMacInitNullKey() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        assertThrows("Mac.init null", java.security.InvalidKeyException.class, () -> mac.init(null));
    }

    public void testMacInvalidAlgorithm() {
        assertThrows("Mac invalid algorithm", java.security.NoSuchAlgorithmException.class,
                () -> Mac.getInstance("NO-SUCH-MAC"));
    }

    public void testSecureRandomNextBytes() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        assertEquals("SecureRandom nextBytes length", 16L, (long) bytes.length);
    }

    public void testSecureRandomGenerateSeed() {
        SecureRandom random = new SecureRandom();
        assertEquals("SecureRandom generateSeed length", 8L, (long) random.generateSeed(8).length);
    }

    public void testSecureRandomSHA1PRNG() throws Exception {
        assertNotNull("SecureRandom SHA1PRNG", SecureRandom.getInstance("SHA1PRNG"));
    }

    public void testSecureRandomSetSeed() {
        SecureRandom random = new SecureRandom();
        random.setSeed(new byte[] {1, 2, 3});
        byte[] bytes = new byte[8];
        random.nextBytes(bytes);
        assertEquals("SecureRandom after setSeed", 8L, (long) bytes.length);
    }

    public void testSecureRandomNextBytesZeroLength() {
        new SecureRandom().nextBytes(new byte[0]);
    }

    public void testSecureRandomNextBytesNull() {
        SecureRandom random = new SecureRandom();
        assertThrows("SecureRandom nextBytes null", NullPointerException.class, () -> random.nextBytes(null));
    }

    public void testSecureRandomGetAlgorithm() {
        assertNotNull("SecureRandom.getAlgorithm", new SecureRandom().getAlgorithm());
    }

    public void testKeyStorePKCS12Empty() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        assertEquals("PKCS12 empty size", 0L, (long) ks.size());
    }

    public void testKeyStorePKCS12Aliases() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        assertNotNull("PKCS12 aliases", ks.aliases());
        assertFalse("PKCS12 contains absent", ks.containsAlias("absent"));
    }

    public void testKeyStorePKCS12GetCertificateAbsent() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        assertNull("PKCS12 certificate absent", ks.getCertificate("absent"));
    }

    public void testKeyStorePKCS12GetKeyAbsent() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        assertNull("PKCS12 key absent", ks.getKey("absent", null));
    }

    public void testKeyStoreBKSIfAvailable() {
        try {
            KeyStore ks = KeyStore.getInstance("BKS");
            ks.load(null, null);
            assertTrue("BKS size non-negative", ks.size() >= 0);
        } catch (Exception e) {
            skip("BKS not available: " + e.getClass().getSimpleName());
        }
    }

    public void testKeyStoreAndroidCAStoreIfAvailable() {
        try {
            KeyStore ks = KeyStore.getInstance("AndroidCAStore");
            ks.load(null, null);
            assertNotNull("AndroidCAStore aliases", ks.aliases());
        } catch (Exception e) {
            skip("AndroidCAStore not available: " + e.getClass().getSimpleName());
        }
    }

    public void testKeyStoreInvalidType() {
        assertThrows("KeyStore invalid type", java.security.KeyStoreException.class,
                () -> KeyStore.getInstance("NO-SUCH-KEYSTORE"));
    }
}
