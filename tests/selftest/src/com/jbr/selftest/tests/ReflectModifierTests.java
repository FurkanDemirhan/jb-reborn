package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.lang.reflect.Modifier;

public class ReflectModifierTests {
    public ReflectModifierTests() {}

    public void testPublicBit() {
        assertTrue("Modifier.isPublic(PUBLIC)", Modifier.isPublic(Modifier.PUBLIC));
        assertFalse("Modifier.isPublic(0)", Modifier.isPublic(0));
        assertFalse("Modifier.isPublic(PRIVATE)", Modifier.isPublic(Modifier.PRIVATE));
    }

    public void testPrivateBit() {
        assertTrue("Modifier.isPrivate(PRIVATE)", Modifier.isPrivate(Modifier.PRIVATE));
        assertFalse("Modifier.isPrivate(0)", Modifier.isPrivate(0));
        assertFalse("Modifier.isPrivate(PUBLIC)", Modifier.isPrivate(Modifier.PUBLIC));
    }

    public void testProtectedBit() {
        assertTrue("Modifier.isProtected(PROTECTED)", Modifier.isProtected(Modifier.PROTECTED));
        assertFalse("Modifier.isProtected(0)", Modifier.isProtected(0));
        assertFalse("Modifier.isProtected(PUBLIC)", Modifier.isProtected(Modifier.PUBLIC));
    }

    public void testStaticBit() {
        assertTrue("Modifier.isStatic(STATIC)", Modifier.isStatic(Modifier.STATIC));
        assertFalse("Modifier.isStatic(0)", Modifier.isStatic(0));
        assertFalse("Modifier.isStatic(FINAL)", Modifier.isStatic(Modifier.FINAL));
    }

    public void testFinalBit() {
        assertTrue("Modifier.isFinal(FINAL)", Modifier.isFinal(Modifier.FINAL));
        assertFalse("Modifier.isFinal(0)", Modifier.isFinal(0));
        assertFalse("Modifier.isFinal(STATIC)", Modifier.isFinal(Modifier.STATIC));
    }

    public void testSynchronizedBit() {
        assertTrue("Modifier.isSynchronized(SYNCHRONIZED)", Modifier.isSynchronized(Modifier.SYNCHRONIZED));
        assertFalse("Modifier.isSynchronized(0)", Modifier.isSynchronized(0));
    }

    public void testVolatileBit() {
        assertTrue("Modifier.isVolatile(VOLATILE)", Modifier.isVolatile(Modifier.VOLATILE));
        assertFalse("Modifier.isVolatile(0)", Modifier.isVolatile(0));
    }

    public void testTransientBit() {
        assertTrue("Modifier.isTransient(TRANSIENT)", Modifier.isTransient(Modifier.TRANSIENT));
        assertFalse("Modifier.isTransient(0)", Modifier.isTransient(0));
    }

    public void testNativeBit() {
        assertTrue("Modifier.isNative(NATIVE)", Modifier.isNative(Modifier.NATIVE));
        assertFalse("Modifier.isNative(0)", Modifier.isNative(0));
    }

    public void testInterfaceBit() {
        assertTrue("Modifier.isInterface(INTERFACE)", Modifier.isInterface(Modifier.INTERFACE));
        assertFalse("Modifier.isInterface(0)", Modifier.isInterface(0));
    }

    public void testAbstractBit() {
        assertTrue("Modifier.isAbstract(ABSTRACT)", Modifier.isAbstract(Modifier.ABSTRACT));
        assertFalse("Modifier.isAbstract(0)", Modifier.isAbstract(0));
    }

    public void testStrictBit() {
        assertTrue("Modifier.isStrict(STRICT)", Modifier.isStrict(Modifier.STRICT));
        assertFalse("Modifier.isStrict(0)", Modifier.isStrict(0));
    }

    public void testNoBits() {
        assertFalse("isPublic(0)", Modifier.isPublic(0));
        assertFalse("isPrivate(0)", Modifier.isPrivate(0));
        assertFalse("isProtected(0)", Modifier.isProtected(0));
        assertFalse("isStatic(0)", Modifier.isStatic(0));
        assertFalse("isFinal(0)", Modifier.isFinal(0));
        assertFalse("isInterface(0)", Modifier.isInterface(0));
    }

    public void testCombinedBits() {
        int m = Modifier.PUBLIC | Modifier.STATIC | Modifier.FINAL;
        assertTrue("combined public", Modifier.isPublic(m));
        assertTrue("combined static", Modifier.isStatic(m));
        assertTrue("combined final", Modifier.isFinal(m));
        assertFalse("combined private", Modifier.isPrivate(m));
    }

    public void testUnknownBitIgnored() {
        assertEquals("unknown modifier bit is ignored", "", Modifier.toString(1 << 20));
    }

    public void testToStringPublic() {
        assertEquals("Modifier.toString(PUBLIC)", "public", Modifier.toString(Modifier.PUBLIC));
    }

    public void testToStringPrivate() {
        assertEquals("Modifier.toString(PRIVATE)", "private", Modifier.toString(Modifier.PRIVATE));
    }

    public void testToStringProtected() {
        assertEquals("Modifier.toString(PROTECTED)", "protected", Modifier.toString(Modifier.PROTECTED));
    }

    public void testToStringStatic() {
        assertEquals("Modifier.toString(STATIC)", "static", Modifier.toString(Modifier.STATIC));
    }

    public void testToStringFinal() {
        assertEquals("Modifier.toString(FINAL)", "final", Modifier.toString(Modifier.FINAL));
    }

    public void testToStringSynchronized() {
        assertEquals("Modifier.toString(SYNCHRONIZED)", "synchronized", Modifier.toString(Modifier.SYNCHRONIZED));
    }

    public void testToStringVolatile() {
        assertEquals("Modifier.toString(VOLATILE)", "volatile", Modifier.toString(Modifier.VOLATILE));
    }

    public void testToStringTransient() {
        assertEquals("Modifier.toString(TRANSIENT)", "transient", Modifier.toString(Modifier.TRANSIENT));
    }

    public void testToStringNative() {
        assertEquals("Modifier.toString(NATIVE)", "native", Modifier.toString(Modifier.NATIVE));
    }

    public void testToStringInterface() {
        assertEquals("Modifier.toString(INTERFACE)", "interface", Modifier.toString(Modifier.INTERFACE));
    }

    public void testToStringAbstract() {
        assertEquals("Modifier.toString(ABSTRACT)", "abstract", Modifier.toString(Modifier.ABSTRACT));
    }

    public void testToStringStrict() {
        assertEquals("Modifier.toString(STRICT)", "strictfp", Modifier.toString(Modifier.STRICT));
    }

    public void testToStringZero() {
        assertEquals("Modifier.toString(0)", "", Modifier.toString(0));
    }

    public void testToStringCombinationContains() {
        String s = Modifier.toString(Modifier.PUBLIC | Modifier.STATIC | Modifier.FINAL);
        assertTrue("contains public", s.contains("public"));
        assertTrue("contains static", s.contains("static"));
        assertTrue("contains final", s.contains("final"));
    }

    public void testIsPublicWithCombination() {
        assertTrue("public|private is public", Modifier.isPublic(Modifier.PUBLIC | Modifier.PRIVATE));
    }

    public void testIsStaticWithCombination() {
        assertTrue("static|final is static", Modifier.isStatic(Modifier.STATIC | Modifier.FINAL));
    }

    public void testStringClassModifiers() {
        int m = String.class.getModifiers();
        assertTrue("String is public", Modifier.isPublic(m));
        assertTrue("String is final", Modifier.isFinal(m));
    }

    public void testRunnableInterfaceModifiers() {
        int m = Runnable.class.getModifiers();
        assertTrue("Runnable is interface", Modifier.isInterface(m));
        assertTrue("Runnable is abstract", Modifier.isAbstract(m));
    }

    public void testObjectToStringMethodModifiers() throws Exception {
        int m = Object.class.getMethod("toString").getModifiers();
        assertTrue("Object.toString is public", Modifier.isPublic(m));
        assertFalse("Object.toString is not static", Modifier.isStatic(m));
    }

    public void testIntegerMaxValueFieldModifiers() throws Exception {
        int m = Integer.class.getField("MAX_VALUE").getModifiers();
        assertTrue("MAX_VALUE is public", Modifier.isPublic(m));
        assertTrue("MAX_VALUE is static", Modifier.isStatic(m));
        assertTrue("MAX_VALUE is final", Modifier.isFinal(m));
    }

    public void testObjectConstructorModifiers() throws Exception {
        int m = Object.class.getConstructor().getModifiers();
        assertTrue("Object() is public", Modifier.isPublic(m));
    }
}
