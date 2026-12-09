package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.security.MessageDigest;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.MGF1ParameterSpec;
import java.util.HashMap;
import java.util.Map;

/**
 * Tests the public API of {@link MGF1ParameterSpec} against its Android 10
 * behaviour: five predefined constants, an unvalidated digest-name
 * constructor that only rejects null, and no value equality.
 */
public class SecurityMGF1ParameterSpecTests {

    public void testSha1ConstantDigest() {
        assertNotNull("MGF1ParameterSpec.SHA1", MGF1ParameterSpec.SHA1);
        assertEquals("SHA1 digest algorithm", "SHA-1", MGF1ParameterSpec.SHA1.getDigestAlgorithm());
    }

    public void testSha224ConstantDigest() {
        assertNotNull("MGF1ParameterSpec.SHA224", MGF1ParameterSpec.SHA224);
        assertEquals("SHA224 digest algorithm", "SHA-224", MGF1ParameterSpec.SHA224.getDigestAlgorithm());
    }

    public void testSha256ConstantDigest() {
        assertNotNull("MGF1ParameterSpec.SHA256", MGF1ParameterSpec.SHA256);
        assertEquals("SHA256 digest algorithm", "SHA-256", MGF1ParameterSpec.SHA256.getDigestAlgorithm());
    }

    public void testSha384ConstantDigest() {
        assertNotNull("MGF1ParameterSpec.SHA384", MGF1ParameterSpec.SHA384);
        assertEquals("SHA384 digest algorithm", "SHA-384", MGF1ParameterSpec.SHA384.getDigestAlgorithm());
    }

    public void testSha512ConstantDigest() {
        assertNotNull("MGF1ParameterSpec.SHA512", MGF1ParameterSpec.SHA512);
        assertEquals("SHA512 digest algorithm", "SHA-512", MGF1ParameterSpec.SHA512.getDigestAlgorithm());
    }

    public void testPredefinedConstantsAreNotNull() {
        MGF1ParameterSpec[] specs = {
                MGF1ParameterSpec.SHA1, MGF1ParameterSpec.SHA224,
                MGF1ParameterSpec.SHA256, MGF1ParameterSpec.SHA384,
                MGF1ParameterSpec.SHA512 };
        for (int i = 0; i < specs.length; i++) {
            assertNotNull("predefined MGF1 spec " + i + " must not be null", specs[i]);
        }
    }

    public void testPredefinedConstantsAreDistinctInstances() {
        MGF1ParameterSpec[] specs = {
                MGF1ParameterSpec.SHA1, MGF1ParameterSpec.SHA224,
                MGF1ParameterSpec.SHA256, MGF1ParameterSpec.SHA384,
                MGF1ParameterSpec.SHA512 };
        for (int i = 0; i < specs.length; i++) {
            for (int j = i + 1; j < specs.length; j++) {
                assertTrue("predefined specs " + i + " and " + j + " must be distinct",
                        specs[i] != specs[j]);
            }
        }
    }

    public void testPredefinedConstantsImplementAlgorithmParameterSpec() {
        MGF1ParameterSpec[] specs = {
                MGF1ParameterSpec.SHA1, MGF1ParameterSpec.SHA224,
                MGF1ParameterSpec.SHA256, MGF1ParameterSpec.SHA384,
                MGF1ParameterSpec.SHA512 };
        for (MGF1ParameterSpec spec : specs) {
            assertTrue(spec.getDigestAlgorithm() + " must be an AlgorithmParameterSpec",
                    spec instanceof AlgorithmParameterSpec);
        }
    }

    public void testPredefinedConstantsArePublicStaticFinal() throws Exception {
        String[] names = { "SHA1", "SHA224", "SHA256", "SHA384", "SHA512" };
        for (String name : names) {
            Field field = MGF1ParameterSpec.class.getField(name);
            int modifiers = field.getModifiers();
            assertTrue(name + " must be public", Modifier.isPublic(modifiers));
            assertTrue(name + " must be static", Modifier.isStatic(modifiers));
            assertTrue(name + " must be final", Modifier.isFinal(modifiers));
        }
    }

    public void testPredefinedConstantNamesMapToExpectedDigests() throws Exception {
        Map<String, String> expected = new HashMap<String, String>();
        expected.put("SHA1", "SHA-1");
        expected.put("SHA224", "SHA-224");
        expected.put("SHA256", "SHA-256");
        expected.put("SHA384", "SHA-384");
        expected.put("SHA512", "SHA-512");

        Map<String, String> actual = new HashMap<String, String>();
        for (Field field : MGF1ParameterSpec.class.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (Modifier.isPublic(modifiers) && Modifier.isStatic(modifiers)
                    && field.getType() == MGF1ParameterSpec.class) {
                MGF1ParameterSpec spec = (MGF1ParameterSpec) field.get(null);
                actual.put(field.getName(), spec.getDigestAlgorithm());
            }
        }

        assertEquals("number of predefined MGF1 specs", (long) expected.size(), (long) actual.size());
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            assertEquals("digest of " + entry.getKey(), entry.getValue(), actual.get(entry.getKey()));
        }
    }

    public void testPredefinedConstantsUseIdentityEquality() {
        MGF1ParameterSpec[] specs = {
                MGF1ParameterSpec.SHA1, MGF1ParameterSpec.SHA224,
                MGF1ParameterSpec.SHA256, MGF1ParameterSpec.SHA384,
                MGF1ParameterSpec.SHA512 };
        for (MGF1ParameterSpec spec : specs) {
            MGF1ParameterSpec copy = new MGF1ParameterSpec(spec.getDigestAlgorithm());
            assertFalse(spec.getDigestAlgorithm() + " must not be value-equal to a copy",
                    spec.equals(copy));
            assertFalse("copy of " + spec.getDigestAlgorithm() + " must not be value-equal",
                    copy.equals(spec));
        }
    }

    public void testPredefinedConstantsDigestIsStableAcrossCalls() {
        MGF1ParameterSpec[] specs = {
                MGF1ParameterSpec.SHA1, MGF1ParameterSpec.SHA224,
                MGF1ParameterSpec.SHA256, MGF1ParameterSpec.SHA384,
                MGF1ParameterSpec.SHA512 };
        for (MGF1ParameterSpec spec : specs) {
            String first = spec.getDigestAlgorithm();
            String second = spec.getDigestAlgorithm();
            assertEquals("repeated getDigestAlgorithm for " + first, first, second);
        }
    }

    public void testPredefinedConstantsUnaffectedByCustomSpecs() {
        String sha1 = MGF1ParameterSpec.SHA1.getDigestAlgorithm();
        String sha256 = MGF1ParameterSpec.SHA256.getDigestAlgorithm();
        new MGF1ParameterSpec("MD5");
        new MGF1ParameterSpec("");
        new MGF1ParameterSpec("SHA-1");
        assertEquals("SHA1 after creating custom specs", sha1, MGF1ParameterSpec.SHA1.getDigestAlgorithm());
        assertEquals("SHA256 after creating custom specs", sha256, MGF1ParameterSpec.SHA256.getDigestAlgorithm());
    }

    public void testPredefinedConstantsStableAcrossThreads() throws Exception {
        final MGF1ParameterSpec[] specs = {
                MGF1ParameterSpec.SHA1, MGF1ParameterSpec.SHA256,
                MGF1ParameterSpec.SHA384, MGF1ParameterSpec.SHA512 };
        final String[] results = new String[specs.length];
        Thread[] threads = new Thread[specs.length];
        for (int i = 0; i < specs.length; i++) {
            final int index = i;
            threads[i] = new Thread(new Runnable() {
                public void run() {
                    results[index] = specs[index].getDigestAlgorithm();
                }
            });
        }
        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join(5000);
        }
        for (int i = 0; i < threads.length; i++) {
            assertFalse("thread " + i + " must finish", threads[i].isAlive());
            assertEquals("thread " + i + " digest", specs[i].getDigestAlgorithm(), results[i]);
        }
    }

    public void testConstructorStoresDigestName() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("SHA-256");
        assertEquals("constructor digest name", "SHA-256", spec.getDigestAlgorithm());
    }

    public void testConstructorAcceptsArbitraryDigestName() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("MD5");
        assertEquals("arbitrary digest name", "MD5", spec.getDigestAlgorithm());
    }

    public void testConstructorPreservesCase() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("sha-256");
        assertEquals("case must be preserved", "sha-256", spec.getDigestAlgorithm());
    }

    public void testConstructorPreservesWhitespace() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("  SHA-256\t");
        assertEquals("whitespace must be preserved", "  SHA-256\t", spec.getDigestAlgorithm());
    }

    public void testConstructorAcceptsEmptyName() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("");
        assertEquals("empty digest name", "", spec.getDigestAlgorithm());
    }

    public void testConstructorAcceptsLongName() {
        StringBuilder builder = new StringBuilder(4096);
        for (int i = 0; i < 4096; i++) {
            builder.append('A');
        }
        String longName = builder.toString();
        MGF1ParameterSpec spec = new MGF1ParameterSpec(longName);
        assertEquals("long digest name length", (long) longName.length(),
                (long) spec.getDigestAlgorithm().length());
        assertEquals("long digest name", longName, spec.getDigestAlgorithm());
    }

    public void testConstructorAcceptsUnicodeName() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("SHA-\u00e9\u4e2d");
        assertEquals("unicode digest name", "SHA-\u00e9\u4e2d", spec.getDigestAlgorithm());
    }

    public void testConstructorRejectsNull() {
        assertThrows("MGF1ParameterSpec(null) must throw NullPointerException",
                NullPointerException.class, new Block() {
                    public void run() throws Throwable {
                        new MGF1ParameterSpec(null);
                    }
                });
    }

    public void testConstructorDoesNotValidateDigestName() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("not-a-real-digest");
        assertEquals("constructor must not validate the name",
                "not-a-real-digest", spec.getDigestAlgorithm());
    }

    public void testEqualNamesCreateDistinctInstances() {
        MGF1ParameterSpec first = new MGF1ParameterSpec("SHA-512");
        MGF1ParameterSpec second = new MGF1ParameterSpec("SHA-512");
        assertTrue("two specs with the same name must be distinct objects", first != second);
        assertEquals("two specs with the same name share the digest name",
                first.getDigestAlgorithm(), second.getDigestAlgorithm());
        assertFalse("two specs with the same name must not be value-equal", first.equals(second));
    }

    public void testCustomSpecWithConstantNameIsNotTheConstant() {
        MGF1ParameterSpec custom = new MGF1ParameterSpec("SHA-1");
        assertTrue("custom SHA-1 spec must not be MGF1ParameterSpec.SHA1",
                custom != MGF1ParameterSpec.SHA1);
        assertEquals("custom SHA-1 digest name", MGF1ParameterSpec.SHA1.getDigestAlgorithm(),
                custom.getDigestAlgorithm());
    }

    public void testGetDigestAlgorithmStableAcrossCalls() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("SHA-384");
        assertEquals("repeated getDigestAlgorithm", spec.getDigestAlgorithm(), spec.getDigestAlgorithm());
    }

    public void testCustomSpecImplementsAlgorithmParameterSpec() {
        MGF1ParameterSpec spec = new MGF1ParameterSpec("SHA-1");
        assertTrue("custom MGF1 spec must be an AlgorithmParameterSpec",
                spec instanceof AlgorithmParameterSpec);
    }

    public void testSha1NameUsableWithMessageDigest() throws Exception {
        assertDigestLength(MGF1ParameterSpec.SHA1.getDigestAlgorithm(), 20);
    }

    public void testSha256NameUsableWithMessageDigest() throws Exception {
        assertDigestLength(MGF1ParameterSpec.SHA256.getDigestAlgorithm(), 32);
    }

    public void testSha384NameUsableWithMessageDigest() throws Exception {
        assertDigestLength(MGF1ParameterSpec.SHA384.getDigestAlgorithm(), 48);
    }

    public void testSha512NameUsableWithMessageDigest() throws Exception {
        assertDigestLength(MGF1ParameterSpec.SHA512.getDigestAlgorithm(), 64);
    }

    public void testDigestNamesAreCaseSensitive() {
        MGF1ParameterSpec lower = new MGF1ParameterSpec("sha-1");
        assertFalse("sha-1 must not equal the SHA-1 constant name",
                MGF1ParameterSpec.SHA1.getDigestAlgorithm().equals(lower.getDigestAlgorithm()));
    }

    private static void assertDigestLength(String algorithm, int expectedLength) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algorithm);
        int actualLength = digest.digest(new byte[0]).length;
        assertEquals("digest length for " + algorithm, (long) expectedLength, (long) actualLength);
    }
}
