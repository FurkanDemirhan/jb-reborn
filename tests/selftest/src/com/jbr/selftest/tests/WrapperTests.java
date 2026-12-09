package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class WrapperTests {

    public WrapperTests() {
    }

    public void testShortConstants() {
        assertEquals("Short.MAX_VALUE", 32767, Short.MAX_VALUE);
        assertEquals("Short.MIN_VALUE", -32768, Short.MIN_VALUE);
        assertEquals("Short.SIZE", 16, Short.SIZE);
        assertEquals("Short.TYPE", short.class, Short.TYPE);
    }

    public void testShortConstructor() {
        assertEquals("new Short(\"42\")", (short) 42, new Short("42").shortValue());
        assertEquals("new Short(7)", (short) 7, new Short((short) 7).shortValue());
    }

    public void testShortCompare() {
        assertTrue("Short.compare(-1,0)", Short.compare((short) -1, (short) 0) < 0);
        assertEquals("Short.compare equal", 0, Short.compare((short) 2, (short) 2));
        assertTrue("Short.compare(1,0)", Short.compare((short) 1, (short) 0) > 0);
    }

    public void testShortDecode() {
        assertEquals("Short.decode(0x10)", (short) 16, Short.decode("0x10").shortValue());
        assertEquals("Short.decode(010)", (short) 8, Short.decode("010").shortValue());
    }

    public void testShortDecodeOutOfRange() {
        try {
            Short.decode("32768");
            fail("Short.decode(32768) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testShortParse() {
        assertEquals("Short.parseShort(32767)", (short) 32767, Short.parseShort("32767"));
        assertEquals("Short.parseShort(-32768)", (short) -32768, Short.parseShort("-32768"));
    }

    public void testShortParseOutOfRange() {
        try {
            Short.parseShort("32768");
            fail("Short.parseShort(32768) should throw");
        } catch (NumberFormatException expected) {
        }
        try {
            Short.parseShort("-32769");
            fail("Short.parseShort(-32769) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testShortValueOfCache() {
        assertSame("Short.valueOf(0) cached", Short.valueOf((short) 0), Short.valueOf((short) 0));
        assertSame("Short.valueOf(127) cached", Short.valueOf((short) 127), Short.valueOf((short) 127));
        assertSame("Short.valueOf(-128) cached", Short.valueOf((short) -128), Short.valueOf((short) -128));
    }

    public void testShortValueOfString() {
        assertEquals("Short.valueOf(\"10\")", (short) 10, Short.valueOf("10").shortValue());
        assertEquals("Short.valueOf(\"10\",16)", (short) 16, Short.valueOf("10", 16).shortValue());
    }

    public void testShortReverseBytes() {
        assertEquals("Short.reverseBytes(0x1234)", (short) 0x3412, Short.reverseBytes((short) 0x1234));
    }

    public void testShortToUnsignedInt() {
        assertEquals("Short.toUnsignedInt(-1)", 65535, Short.toUnsignedInt((short) -1));
    }

    public void testShortToUnsignedLong() {
        assertEquals("Short.toUnsignedLong(-1)", 65535L, Short.toUnsignedLong((short) -1));
    }

    public void testShortHashCodeStatic() {
        assertEquals("Short.hashCode(-1)", -1, Short.hashCode((short) -1));
        assertEquals("Short.hashCode(7)", 7, Short.hashCode((short) 7));
    }

    public void testShortToString() {
        assertEquals("Short.toString(-1)", "-1", Short.toString((short) -1));
    }

    public void testShortEquals() {
        assertEquals("Short equals", new Short((short) 5), new Short((short) 5));
        assertFalse("Short equals Byte", new Short((short) 5).equals(new Byte((byte) 5)));
    }

    public void testByteConstants() {
        assertEquals("Byte.MAX_VALUE", 127, Byte.MAX_VALUE);
        assertEquals("Byte.MIN_VALUE", -128, Byte.MIN_VALUE);
        assertEquals("Byte.SIZE", 8, Byte.SIZE);
        assertEquals("Byte.TYPE", byte.class, Byte.TYPE);
    }

    public void testByteConstructor() {
        assertEquals("new Byte(\"42\")", (byte) 42, new Byte("42").byteValue());
        assertEquals("new Byte(7)", (byte) 7, new Byte((byte) 7).byteValue());
    }

    public void testByteCompare() {
        assertTrue("Byte.compare(-1,0)", Byte.compare((byte) -1, (byte) 0) < 0);
        assertEquals("Byte.compare equal", 0, Byte.compare((byte) 2, (byte) 2));
        assertTrue("Byte.compare(1,0)", Byte.compare((byte) 1, (byte) 0) > 0);
    }

    public void testByteDecode() {
        assertEquals("Byte.decode(0x7f)", (byte) 127, Byte.decode("0x7f").byteValue());
        assertEquals("Byte.decode(010)", (byte) 8, Byte.decode("010").byteValue());
    }

    public void testByteDecodeOutOfRange() {
        try {
            Byte.decode("128");
            fail("Byte.decode(128) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testByteParse() {
        assertEquals("Byte.parseByte(127)", (byte) 127, Byte.parseByte("127"));
        assertEquals("Byte.parseByte(-128)", (byte) -128, Byte.parseByte("-128"));
    }

    public void testByteParseOutOfRange() {
        try {
            Byte.parseByte("128");
            fail("Byte.parseByte(128) should throw");
        } catch (NumberFormatException expected) {
        }
        try {
            Byte.parseByte("-129");
            fail("Byte.parseByte(-129) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testByteValueOfCache() {
        assertSame("Byte.valueOf(-128) cached", Byte.valueOf((byte) -128), Byte.valueOf((byte) -128));
        assertSame("Byte.valueOf(0) cached", Byte.valueOf((byte) 0), Byte.valueOf((byte) 0));
        assertSame("Byte.valueOf(127) cached", Byte.valueOf((byte) 127), Byte.valueOf((byte) 127));
    }

    public void testByteValueOfString() {
        assertEquals("Byte.valueOf(\"10\")", (byte) 10, Byte.valueOf("10").byteValue());
        assertEquals("Byte.valueOf(\"10\",16)", (byte) 16, Byte.valueOf("10", 16).byteValue());
    }

    public void testByteToUnsignedInt() {
        assertEquals("Byte.toUnsignedInt(-1)", 255, Byte.toUnsignedInt((byte) -1));
    }

    public void testByteToUnsignedLong() {
        assertEquals("Byte.toUnsignedLong(-1)", 255L, Byte.toUnsignedLong((byte) -1));
    }

    public void testByteHashCodeStatic() {
        assertEquals("Byte.hashCode(-1)", -1, Byte.hashCode((byte) -1));
        assertEquals("Byte.hashCode(7)", 7, Byte.hashCode((byte) 7));
    }

    public void testByteToString() {
        assertEquals("Byte.toString(-1)", "-1", Byte.toString((byte) -1));
    }

    public void testBooleanConstants() {
        assertEquals("Boolean.TYPE", boolean.class, Boolean.TYPE);
        assertTrue("Boolean.TRUE", Boolean.TRUE.booleanValue());
        assertFalse("Boolean.FALSE", Boolean.FALSE.booleanValue());
    }

    public void testBooleanParse() {
        assertTrue("parseBoolean(TrUe)", Boolean.parseBoolean("TrUe"));
        assertFalse("parseBoolean(false)", Boolean.parseBoolean("false"));
        assertFalse("parseBoolean(null)", Boolean.parseBoolean(null));
        assertFalse("parseBoolean(other)", Boolean.parseBoolean("yes"));
    }

    public void testBooleanValueOfIdentity() {
        assertSame("Boolean.valueOf(true)", Boolean.TRUE, Boolean.valueOf(true));
        assertSame("Boolean.valueOf(false)", Boolean.FALSE, Boolean.valueOf(false));
    }

    public void testBooleanValueOfString() {
        assertSame("Boolean.valueOf(\"true\")", Boolean.TRUE, Boolean.valueOf("true"));
        assertSame("Boolean.valueOf(\"x\")", Boolean.FALSE, Boolean.valueOf("x"));
    }

    public void testBooleanCompare() {
        assertEquals("Boolean.compare(true,false)", 1, Boolean.compare(true, false));
        assertEquals("Boolean.compare(false,true)", -1, Boolean.compare(false, true));
        assertEquals("Boolean.compare(true,true)", 0, Boolean.compare(true, true));
    }

    public void testBooleanHashCodeInstance() {
        assertEquals("Boolean.TRUE.hashCode", 1231, Boolean.TRUE.hashCode());
        assertEquals("Boolean.FALSE.hashCode", 1237, Boolean.FALSE.hashCode());
    }

    public void testBooleanHashCodeStatic() {
        assertEquals("Boolean.hashCode(true)", 1231, Boolean.hashCode(true));
        assertEquals("Boolean.hashCode(false)", 1237, Boolean.hashCode(false));
    }

    public void testBooleanLogicalAnd() {
        assertTrue("logicalAnd(true,true)", Boolean.logicalAnd(true, true));
        assertFalse("logicalAnd(true,false)", Boolean.logicalAnd(true, false));
    }

    public void testBooleanLogicalOr() {
        assertTrue("logicalOr(false,true)", Boolean.logicalOr(false, true));
        assertFalse("logicalOr(false,false)", Boolean.logicalOr(false, false));
    }

    public void testBooleanLogicalXor() {
        assertTrue("logicalXor(true,false)", Boolean.logicalXor(true, false));
        assertFalse("logicalXor(true,true)", Boolean.logicalXor(true, true));
    }

    public void testBooleanToString() {
        assertEquals("Boolean.toString(true)", "true", Boolean.toString(true));
        assertEquals("Boolean.toString(false)", "false", Boolean.toString(false));
    }

    public void testBooleanGetBooleanMissing() {
        assertFalse("Boolean.getBoolean missing", Boolean.getBoolean("jbr.selftest.missing"));
        assertFalse("Boolean.getBoolean null", Boolean.getBoolean(null));
    }
}
