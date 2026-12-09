package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class IntegerTests {

    public IntegerTests() {
    }

    public void testConstants() {
        assertEquals("Integer.MAX_VALUE", 2147483647, Integer.MAX_VALUE);
        assertEquals("Integer.MIN_VALUE", -2147483648, Integer.MIN_VALUE);
        assertEquals("Integer.SIZE", 32, Integer.SIZE);
    }

    public void testType() {
        assertEquals("Integer.TYPE is int", int.class, Integer.TYPE);
    }

    public void testConstructorInt() {
        Integer value = new Integer(42);
        assertEquals("new Integer(42).intValue", 42, value.intValue());
    }

    public void testConstructorString() {
        Integer value = new Integer("42");
        assertEquals("new Integer(\"42\")", 42, value.intValue());
    }

    public void testConstructorStringInvalid() {
        try {
            new Integer("x");
            fail("new Integer(\"x\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testByteValue() {
        assertEquals("new Integer(0x1234).byteValue", (byte) 0x34, new Integer(0x1234).byteValue());
    }

    public void testShortValue() {
        assertEquals("new Integer(0x12345).shortValue", (short) 0x2345, new Integer(0x12345).shortValue());
    }

    public void testIntValue() {
        assertEquals("new Integer(-7).intValue", -7, new Integer(-7).intValue());
    }

    public void testLongValue() {
        assertEquals("new Integer(-7).longValue", -7L, new Integer(-7).longValue());
    }

    public void testFloatValue() {
        assertEquals("new Integer(7).floatValue", 7.0f, new Integer(7).floatValue(), 0.0f);
    }

    public void testDoubleValue() {
        assertEquals("new Integer(7).doubleValue", 7.0d, new Integer(7).doubleValue(), 0.0d);
    }

    public void testCompareTo() {
        assertTrue("compareTo less", new Integer(1).compareTo(new Integer(2)) < 0);
        assertEquals("compareTo equal", 0, new Integer(2).compareTo(new Integer(2)));
        assertTrue("compareTo greater", new Integer(3).compareTo(new Integer(2)) > 0);
    }

    public void testCompare() {
        assertTrue("compare(1,2)", Integer.compare(1, 2) < 0);
        assertEquals("compare(2,2)", 0, Integer.compare(2, 2));
        assertTrue("compare(3,2)", Integer.compare(3, 2) > 0);
    }

    public void testEqualsSameValue() {
        assertEquals("Integer equals same value", new Integer(5), new Integer(5));
        assertTrue("Integer.equals same value", new Integer(5).equals(new Integer(5)));
    }

    public void testEqualsOtherType() {
        assertFalse("Integer equals Long", new Integer(5).equals(new Long(5)));
    }

    public void testHashCodeInstance() {
        assertEquals("Integer.hashCode instance", 12345, new Integer(12345).hashCode());
    }

    public void testHashCodeStatic() {
        assertEquals("Integer.hashCode static", -9, Integer.hashCode(-9));
    }

    public void testToStringInstance() {
        assertEquals("Integer.toString instance", "-17", new Integer(-17).toString());
    }

    public void testToStringStatic() {
        assertEquals("Integer.toString static", "-17", Integer.toString(-17));
    }

    public void testToStringRadix() {
        assertEquals("Integer.toString(255,16)", "ff", Integer.toString(255, 16));
        assertEquals("Integer.toString(5,2)", "101", Integer.toString(5, 2));
    }

    public void testToBinaryString() {
        assertEquals("Integer.toBinaryString(5)", "101", Integer.toBinaryString(5));
        assertEquals("Integer.toBinaryString(-1)", "11111111111111111111111111111111", Integer.toBinaryString(-1));
    }

    public void testToHexString() {
        assertEquals("Integer.toHexString(255)", "ff", Integer.toHexString(255));
        assertEquals("Integer.toHexString(-1)", "ffffffff", Integer.toHexString(-1));
    }

    public void testToOctalString() {
        assertEquals("Integer.toOctalString(8)", "10", Integer.toOctalString(8));
    }

    public void testDecodeDecimal() {
        assertEquals("decode(\"42\")", 42, Integer.decode("42").intValue());
    }

    public void testDecodeHexPrefix() {
        assertEquals("decode(\"0x1f\")", 31, Integer.decode("0x1f").intValue());
    }

    public void testDecodeHash() {
        assertEquals("decode(\"#1f\")", 31, Integer.decode("#1f").intValue());
    }

    public void testDecodeOctal() {
        assertEquals("decode(\"010\")", 8, Integer.decode("010").intValue());
    }

    public void testDecodeNegativeHex() {
        assertEquals("decode(\"-0x10\")", -16, Integer.decode("-0x10").intValue());
    }

    public void testDecodePlus() {
        assertEquals("decode(\"+10\")", 10, Integer.decode("+10").intValue());
    }

    public void testDecodeZero() {
        assertEquals("decode(\"0\")", 0, Integer.decode("0").intValue());
    }

    public void testDecodeInvalidEmpty() {
        try {
            Integer.decode("");
            fail("decode(\"\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testDecodeInvalidSignOnly() {
        try {
            Integer.decode("-");
            fail("decode(\"-\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseIntDecimal() {
        assertEquals("parseInt(\"123\")", 123, Integer.parseInt("123"));
        assertEquals("parseInt(\"-123\")", -123, Integer.parseInt("-123"));
    }

    public void testParseIntRadix() {
        assertEquals("parseInt(\"ff\",16)", 255, Integer.parseInt("ff", 16));
    }

    public void testParseIntPlus() {
        assertEquals("parseInt(\"+7\")", 7, Integer.parseInt("+7"));
    }

    public void testParseIntMin() {
        assertEquals("parseInt min", Integer.MIN_VALUE, Integer.parseInt("-2147483648"));
    }

    public void testParseIntMax() {
        assertEquals("parseInt max", Integer.MAX_VALUE, Integer.parseInt("2147483647"));
    }

    public void testParseIntOverflow() {
        try {
            Integer.parseInt("2147483648");
            fail("parseInt overflow should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseIntInvalidRadix() {
        try {
            Integer.parseInt("10", 1);
            fail("parseInt radix 1 should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseIntNull() {
        try {
            Integer.parseInt(null);
            fail("parseInt(null) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseIntEmpty() {
        try {
            Integer.parseInt("");
            fail("parseInt(\"\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseIntSignOnly() {
        try {
            Integer.parseInt("-");
            fail("parseInt(\"-\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testValueOfIntCacheLow() {
        assertSame("valueOf(-128) cached", Integer.valueOf(-128), Integer.valueOf(-128));
    }

    public void testValueOfIntCacheHigh() {
        assertSame("valueOf(127) cached", Integer.valueOf(127), Integer.valueOf(127));
    }

    public void testValueOfString() {
        assertEquals("valueOf(\"42\")", 42, Integer.valueOf("42").intValue());
    }

    public void testValueOfStringRadix() {
        assertEquals("valueOf(\"10\",16)", 16, Integer.valueOf("10", 16).intValue());
    }

    public void testGetIntegerNull() {
        assertNull("getInteger(null)", Integer.getInteger(null));
    }

    public void testGetIntegerEmpty() {
        assertNull("getInteger(\"\")", Integer.getInteger(""));
    }

    public void testGetIntegerMissing() {
        assertNull("getInteger missing", Integer.getInteger("jbr.selftest.missing"));
    }

    public void testGetIntegerDefaultInt() {
        assertEquals("getInteger missing default", 7, Integer.getInteger("jbr.selftest.missing", 7).intValue());
    }

    public void testGetIntegerDefaultObject() {
        Integer def = Integer.valueOf(9);
        assertSame("getInteger missing default object", def, Integer.getInteger("jbr.selftest.missing", def));
    }

    public void testHighestOneBit() {
        assertEquals("highestOneBit(6)", 4, Integer.highestOneBit(6));
        assertEquals("highestOneBit(1)", 1, Integer.highestOneBit(1));
    }

    public void testHighestOneBitZero() {
        assertEquals("highestOneBit(0)", 0, Integer.highestOneBit(0));
    }

    public void testLowestOneBit() {
        assertEquals("lowestOneBit(6)", 2, Integer.lowestOneBit(6));
        assertEquals("lowestOneBit(8)", 8, Integer.lowestOneBit(8));
    }

    public void testLowestOneBitZero() {
        assertEquals("lowestOneBit(0)", 0, Integer.lowestOneBit(0));
    }

    public void testNumberOfLeadingZeros() {
        assertEquals("leadingZeros(1)", 31, Integer.numberOfLeadingZeros(1));
        assertEquals("leadingZeros(-1)", 0, Integer.numberOfLeadingZeros(-1));
    }

    public void testNumberOfLeadingZerosZero() {
        assertEquals("leadingZeros(0)", 32, Integer.numberOfLeadingZeros(0));
    }

    public void testNumberOfTrailingZeros() {
        assertEquals("trailingZeros(8)", 3, Integer.numberOfTrailingZeros(8));
        assertEquals("trailingZeros(-1)", 0, Integer.numberOfTrailingZeros(-1));
    }

    public void testNumberOfTrailingZerosZero() {
        assertEquals("trailingZeros(0)", 32, Integer.numberOfTrailingZeros(0));
    }

    public void testBitCount() {
        assertEquals("bitCount(0)", 0, Integer.bitCount(0));
        assertEquals("bitCount(7)", 3, Integer.bitCount(7));
    }

    public void testBitCountNegative() {
        assertEquals("bitCount(-1)", 32, Integer.bitCount(-1));
    }

    public void testRotateLeft() {
        assertEquals("rotateLeft(1,1)", 2, Integer.rotateLeft(1, 1));
        assertEquals("rotateLeft(0x80000000,1)", 1, Integer.rotateLeft(0x80000000, 1));
    }

    public void testRotateLeftWrap() {
        assertEquals("rotateLeft(x,32)", 0x12345678, Integer.rotateLeft(0x12345678, 32));
    }

    public void testRotateRight() {
        assertEquals("rotateRight(1,1)", 0x80000000, Integer.rotateRight(1, 1));
        assertEquals("rotateRight(2,1)", 1, Integer.rotateRight(2, 1));
    }

    public void testReverse() {
        assertEquals("reverse(1)", 0x80000000, Integer.reverse(1));
        assertEquals("reverse(0x80000000)", 1, Integer.reverse(0x80000000));
    }

    public void testReverseBytes() {
        assertEquals("reverseBytes", 0x04030201, Integer.reverseBytes(0x01020304));
    }

    public void testSignumPositive() {
        assertEquals("signum(5)", 1, Integer.signum(5));
    }

    public void testSignumNegative() {
        assertEquals("signum(-5)", -1, Integer.signum(-5));
    }

    public void testSignumZero() {
        assertEquals("signum(0)", 0, Integer.signum(0));
    }

    public void testSum() {
        assertEquals("Integer.sum", 7, Integer.sum(3, 4));
    }

    public void testSumOverflow() {
        assertEquals("Integer.sum overflow wraps", Integer.MIN_VALUE, Integer.sum(Integer.MAX_VALUE, 1));
    }

    public void testMax() {
        assertEquals("Integer.max", 9, Integer.max(9, 4));
        assertEquals("Integer.max equal", 4, Integer.max(4, 4));
    }

    public void testMin() {
        assertEquals("Integer.min", 4, Integer.min(9, 4));
        assertEquals("Integer.min equal", 4, Integer.min(4, 4));
    }

    public void testCompareUnsignedPositive() {
        assertTrue("compareUnsigned(-1,0) > 0", Integer.compareUnsigned(-1, 0) > 0);
    }

    public void testCompareUnsignedNegative() {
        assertTrue("compareUnsigned(0,-1) < 0", Integer.compareUnsigned(0, -1) < 0);
    }

    public void testCompareUnsignedEqual() {
        assertEquals("compareUnsigned equal", 0, Integer.compareUnsigned(-1, -1));
    }

    public void testDivideUnsigned() {
        assertEquals("divideUnsigned(-1,2)", Integer.MAX_VALUE, Integer.divideUnsigned(-1, 2));
    }

    public void testRemainderUnsigned() {
        assertEquals("remainderUnsigned(-1,2)", 1, Integer.remainderUnsigned(-1, 2));
    }

    public void testToUnsignedLong() {
        assertEquals("toUnsignedLong(-1)", 4294967295L, Integer.toUnsignedLong(-1));
    }

    public void testToUnsignedString() {
        assertEquals("toUnsignedString(-1)", "4294967295", Integer.toUnsignedString(-1));
    }

    public void testToUnsignedStringRadix() {
        assertEquals("toUnsignedString(-1,16)", "ffffffff", Integer.toUnsignedString(-1, 16));
    }

    public void testParseUnsignedIntMax() {
        assertEquals("parseUnsignedInt max", -1, Integer.parseUnsignedInt("4294967295"));
    }

    public void testParseUnsignedIntZero() {
        assertEquals("parseUnsignedInt zero", 0, Integer.parseUnsignedInt("0"));
    }

    public void testParseUnsignedIntNegative() {
        try {
            Integer.parseUnsignedInt("-1");
            fail("parseUnsignedInt(-1) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseUnsignedIntOverflow() {
        try {
            Integer.parseUnsignedInt("4294967296");
            fail("parseUnsignedInt overflow should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseUnsignedIntInvalid() {
        try {
            Integer.parseUnsignedInt("abc");
            fail("parseUnsignedInt(abc) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseUnsignedIntRadix() {
        assertEquals("parseUnsignedInt(ff,16)", 255, Integer.parseUnsignedInt("ff", 16));
    }
}
