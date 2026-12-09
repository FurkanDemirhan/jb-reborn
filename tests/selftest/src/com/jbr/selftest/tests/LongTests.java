package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class LongTests {

    public LongTests() {
    }

    public void testConstants() {
        assertEquals("Long.MAX_VALUE", 9223372036854775807L, Long.MAX_VALUE);
        assertEquals("Long.MIN_VALUE", -9223372036854775808L, Long.MIN_VALUE);
        assertEquals("Long.SIZE", 64L, Long.SIZE);
    }

    public void testType() {
        assertEquals("Long.TYPE is long", long.class, Long.TYPE);
    }

    public void testConstructorLong() {
        assertEquals("new Long(42)", 42L, new Long(42L).longValue());
    }

    public void testConstructorString() {
        assertEquals("new Long(\"42\")", 42L, new Long("42").longValue());
    }

    public void testConstructorStringInvalid() {
        try {
            new Long("x");
            fail("new Long(\"x\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testByteValue() {
        assertEquals("Long.byteValue", (byte) 0x34, new Long(0x1234L).byteValue());
    }

    public void testShortValue() {
        assertEquals("Long.shortValue", (short) 0x2345, new Long(0x12345L).shortValue());
    }

    public void testIntValue() {
        assertEquals("Long.intValue", 0x23456789, new Long(0x123456789L).intValue());
    }

    public void testLongValue() {
        assertEquals("Long.longValue", -7L, new Long(-7L).longValue());
    }

    public void testFloatValue() {
        assertEquals("Long.floatValue", 7.0f, new Long(7L).floatValue(), 0.0f);
    }

    public void testDoubleValue() {
        assertEquals("Long.doubleValue", 7.0d, new Long(7L).doubleValue(), 0.0d);
    }

    public void testCompareTo() {
        assertTrue("Long.compareTo less", new Long(1L).compareTo(new Long(2L)) < 0);
        assertEquals("Long.compareTo equal", 0, new Long(2L).compareTo(new Long(2L)));
        assertTrue("Long.compareTo greater", new Long(3L).compareTo(new Long(2L)) > 0);
    }

    public void testCompare() {
        assertTrue("Long.compare(1,2)", Long.compare(1L, 2L) < 0);
        assertEquals("Long.compare(2,2)", 0, Long.compare(2L, 2L));
        assertTrue("Long.compare(3,2)", Long.compare(3L, 2L) > 0);
    }

    public void testEqualsSameValue() {
        assertEquals("Long equals same value", new Long(5L), new Long(5L));
        assertTrue("Long.equals same value", new Long(5L).equals(new Long(5L)));
    }

    public void testEqualsOtherType() {
        assertFalse("Long equals Integer", new Long(5L).equals(new Integer(5)));
    }

    public void testHashCodeInstance() {
        assertEquals("Long.hashCode instance", Long.hashCode(-1L), new Long(-1L).hashCode());
    }

    public void testHashCodeStatic() {
        assertEquals("Long.hashCode(-1)", 0, Long.hashCode(-1L));
        assertEquals("Long.hashCode(0x100000000)", 1, Long.hashCode(0x100000000L));
    }

    public void testToStringInstance() {
        assertEquals("Long.toString instance", "-17", new Long(-17L).toString());
    }

    public void testToStringStatic() {
        assertEquals("Long.toString static", "-17", Long.toString(-17L));
    }

    public void testToStringRadix() {
        assertEquals("Long.toString(255,16)", "ff", Long.toString(255L, 16));
        assertEquals("Long.toString(5,2)", "101", Long.toString(5L, 2));
    }

    public void testToBinaryString() {
        assertEquals("Long.toBinaryString(5)", "101", Long.toBinaryString(5L));
        assertEquals("Long.toBinaryString(-1)", "1111111111111111111111111111111111111111111111111111111111111111", Long.toBinaryString(-1L));
    }

    public void testToHexString() {
        assertEquals("Long.toHexString(255)", "ff", Long.toHexString(255L));
        assertEquals("Long.toHexString(-1)", "ffffffffffffffff", Long.toHexString(-1L));
    }

    public void testToOctalString() {
        assertEquals("Long.toOctalString(8)", "10", Long.toOctalString(8L));
    }

    public void testDecodeDecimal() {
        assertEquals("Long.decode(\"42\")", 42L, Long.decode("42").longValue());
    }

    public void testDecodeHexPrefix() {
        assertEquals("Long.decode(\"0x1f\")", 31L, Long.decode("0x1f").longValue());
    }

    public void testDecodeHash() {
        assertEquals("Long.decode(\"#1f\")", 31L, Long.decode("#1f").longValue());
    }

    public void testDecodeOctal() {
        assertEquals("Long.decode(\"010\")", 8L, Long.decode("010").longValue());
    }

    public void testDecodeNegativeHex() {
        assertEquals("Long.decode(\"-0x10\")", -16L, Long.decode("-0x10").longValue());
    }

    public void testDecodePlus() {
        assertEquals("Long.decode(\"+10\")", 10L, Long.decode("+10").longValue());
    }

    public void testDecodeInvalidEmpty() {
        try {
            Long.decode("");
            fail("Long.decode(\"\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testDecodeInvalidSignOnly() {
        try {
            Long.decode("-");
            fail("Long.decode(\"-\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseLongDecimal() {
        assertEquals("Long.parseLong(\"123\")", 123L, Long.parseLong("123"));
        assertEquals("Long.parseLong(\"-123\")", -123L, Long.parseLong("-123"));
    }

    public void testParseLongRadix() {
        assertEquals("Long.parseLong(\"ff\",16)", 255L, Long.parseLong("ff", 16));
    }

    public void testParseLongPlus() {
        assertEquals("Long.parseLong(\"+7\")", 7L, Long.parseLong("+7"));
    }

    public void testParseLongMin() {
        assertEquals("Long.parseLong min", Long.MIN_VALUE, Long.parseLong("-9223372036854775808"));
    }

    public void testParseLongMax() {
        assertEquals("Long.parseLong max", Long.MAX_VALUE, Long.parseLong("9223372036854775807"));
    }

    public void testParseLongOverflow() {
        try {
            Long.parseLong("9223372036854775808");
            fail("Long.parseLong overflow should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseLongInvalidRadix() {
        try {
            Long.parseLong("10", 1);
            fail("Long.parseLong radix 1 should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseLongNull() {
        try {
            Long.parseLong(null);
            fail("Long.parseLong(null) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseLongEmpty() {
        try {
            Long.parseLong("");
            fail("Long.parseLong(\"\") should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testValueOfLongCacheLow() {
        assertSame("Long.valueOf(-128) cached", Long.valueOf(-128L), Long.valueOf(-128L));
    }

    public void testValueOfLongCacheHigh() {
        assertSame("Long.valueOf(127) cached", Long.valueOf(127L), Long.valueOf(127L));
    }

    public void testValueOfString() {
        assertEquals("Long.valueOf(\"42\")", 42L, Long.valueOf("42").longValue());
    }

    public void testValueOfStringRadix() {
        assertEquals("Long.valueOf(\"10\",16)", 16L, Long.valueOf("10", 16).longValue());
    }

    public void testGetLongNull() {
        assertNull("Long.getLong(null)", Long.getLong(null));
    }

    public void testGetLongEmpty() {
        assertNull("Long.getLong(\"\")", Long.getLong(""));
    }

    public void testGetLongMissing() {
        assertNull("Long.getLong missing", Long.getLong("jbr.selftest.missing"));
    }

    public void testGetLongDefaultLong() {
        assertEquals("Long.getLong missing default", 7L, Long.getLong("jbr.selftest.missing", 7L).longValue());
    }

    public void testGetLongDefaultObject() {
        Long def = Long.valueOf(9L);
        assertSame("Long.getLong missing default object", def, Long.getLong("jbr.selftest.missing", def));
    }

    public void testHighestOneBit() {
        assertEquals("Long.highestOneBit(6)", 4L, Long.highestOneBit(6L));
        assertEquals("Long.highestOneBit(0)", 0L, Long.highestOneBit(0L));
    }

    public void testLowestOneBit() {
        assertEquals("Long.lowestOneBit(6)", 2L, Long.lowestOneBit(6L));
        assertEquals("Long.lowestOneBit(0)", 0L, Long.lowestOneBit(0L));
    }

    public void testNumberOfLeadingZeros() {
        assertEquals("Long.numberOfLeadingZeros(1)", 63, Long.numberOfLeadingZeros(1L));
        assertEquals("Long.numberOfLeadingZeros(-1)", 0, Long.numberOfLeadingZeros(-1L));
        assertEquals("Long.numberOfLeadingZeros(0)", 64, Long.numberOfLeadingZeros(0L));
    }

    public void testNumberOfTrailingZeros() {
        assertEquals("Long.numberOfTrailingZeros(8)", 3, Long.numberOfTrailingZeros(8L));
        assertEquals("Long.numberOfTrailingZeros(-1)", 0, Long.numberOfTrailingZeros(-1L));
        assertEquals("Long.numberOfTrailingZeros(0)", 64, Long.numberOfTrailingZeros(0L));
    }

    public void testBitCount() {
        assertEquals("Long.bitCount(0)", 0, Long.bitCount(0L));
        assertEquals("Long.bitCount(7)", 3, Long.bitCount(7L));
        assertEquals("Long.bitCount(-1)", 64, Long.bitCount(-1L));
    }

    public void testRotateLeft() {
        assertEquals("Long.rotateLeft(1,1)", 2L, Long.rotateLeft(1L, 1));
        assertEquals("Long.rotateLeft(0x8000000000000000,1)", 1L, Long.rotateLeft(0x8000000000000000L, 1));
    }

    public void testRotateLeftWrap() {
        assertEquals("Long.rotateLeft(x,64)", 0x123456789abcdef0L, Long.rotateLeft(0x123456789abcdef0L, 64));
    }

    public void testRotateRight() {
        assertEquals("Long.rotateRight(1,1)", 0x8000000000000000L, Long.rotateRight(1L, 1));
        assertEquals("Long.rotateRight(2,1)", 1L, Long.rotateRight(2L, 1));
    }

    public void testReverse() {
        assertEquals("Long.reverse(1)", 0x8000000000000000L, Long.reverse(1L));
        assertEquals("Long.reverse(0x8000000000000000)", 1L, Long.reverse(0x8000000000000000L));
    }

    public void testReverseBytes() {
        assertEquals("Long.reverseBytes", 0x0807060504030201L, Long.reverseBytes(0x0102030405060708L));
    }

    public void testSignumPositive() {
        assertEquals("Long.signum(5)", 1, Long.signum(5L));
    }

    public void testSignumNegative() {
        assertEquals("Long.signum(-5)", -1, Long.signum(-5L));
    }

    public void testSignumZero() {
        assertEquals("Long.signum(0)", 0, Long.signum(0L));
    }

    public void testSum() {
        assertEquals("Long.sum", 7L, Long.sum(3L, 4L));
    }

    public void testSumOverflow() {
        assertEquals("Long.sum overflow wraps", Long.MIN_VALUE, Long.sum(Long.MAX_VALUE, 1L));
    }

    public void testMax() {
        assertEquals("Long.max", 9L, Long.max(9L, 4L));
        assertEquals("Long.max equal", 4L, Long.max(4L, 4L));
    }

    public void testMin() {
        assertEquals("Long.min", 4L, Long.min(9L, 4L));
        assertEquals("Long.min equal", 4L, Long.min(4L, 4L));
    }

    public void testCompareUnsignedPositive() {
        assertTrue("Long.compareUnsigned(-1,0) > 0", Long.compareUnsigned(-1L, 0L) > 0);
    }

    public void testCompareUnsignedNegative() {
        assertTrue("Long.compareUnsigned(0,-1) < 0", Long.compareUnsigned(0L, -1L) < 0);
    }

    public void testDivideUnsigned() {
        assertEquals("Long.divideUnsigned(-1,2)", Long.MAX_VALUE, Long.divideUnsigned(-1L, 2L));
    }

    public void testRemainderUnsigned() {
        assertEquals("Long.remainderUnsigned(-1,2)", 1L, Long.remainderUnsigned(-1L, 2L));
    }

    public void testToUnsignedString() {
        assertEquals("Long.toUnsignedString(-1)", "18446744073709551615", Long.toUnsignedString(-1L));
    }

    public void testToUnsignedStringRadix() {
        assertEquals("Long.toUnsignedString(-1,16)", "ffffffffffffffff", Long.toUnsignedString(-1L, 16));
    }

    public void testParseUnsignedLongMax() {
        assertEquals("Long.parseUnsignedLong max", -1L, Long.parseUnsignedLong("18446744073709551615"));
    }

    public void testParseUnsignedLongZero() {
        assertEquals("Long.parseUnsignedLong zero", 0L, Long.parseUnsignedLong("0"));
    }

    public void testParseUnsignedLongNegative() {
        try {
            Long.parseUnsignedLong("-1");
            fail("Long.parseUnsignedLong(-1) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseUnsignedLongOverflow() {
        try {
            Long.parseUnsignedLong("18446744073709551616");
            fail("Long.parseUnsignedLong overflow should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseUnsignedLongInvalid() {
        try {
            Long.parseUnsignedLong("xyz");
            fail("Long.parseUnsignedLong(xyz) should throw");
        } catch (NumberFormatException expected) {
        }
    }

    public void testParseUnsignedLongRadix() {
        assertEquals("Long.parseUnsignedLong(ff,16)", 255L, Long.parseUnsignedLong("ff", 16));
    }
}
