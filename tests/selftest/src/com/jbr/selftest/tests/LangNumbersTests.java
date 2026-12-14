package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the Java 8 members of java.lang.Integer and java.lang.Long
 * added by the compat layer. Every case checks the documented Android 10 /
 * Java 8 behaviour, not the SDK level reported by the ROM.
 */
public class LangNumbersTests {

    public LangNumbersTests() {
    }

    // ---------------------------------------------------------------- Integer

    public void testIntegerHashCodeStatic() {
        assertEquals("Integer.hashCode(0)", 0, Integer.hashCode(0));
        assertEquals("Integer.hashCode(42)", 42, Integer.hashCode(42));
        assertEquals("Integer.hashCode(-1)", -1, Integer.hashCode(-1));
        assertEquals("Integer.hashCode(MAX)", Integer.MAX_VALUE, Integer.hashCode(Integer.MAX_VALUE));
        assertEquals("Integer.hashCode(MIN)", Integer.MIN_VALUE, Integer.hashCode(Integer.MIN_VALUE));
        assertEquals("Integer.hashCode agrees with instance",
                Integer.valueOf(77).hashCode(), Integer.hashCode(77));
    }

    public void testIntegerSum() {
        assertEquals("Integer.sum(1,2)", 3, Integer.sum(1, 2));
        assertEquals("Integer.sum(-5,2)", -3, Integer.sum(-5, 2));
        assertEquals("Integer.sum(0,x)", 7, Integer.sum(0, 7));
        assertEquals("Integer.sum(x,0)", 7, Integer.sum(7, 0));
        assertEquals("Integer.sum commutative", Integer.sum(-5, 9), Integer.sum(9, -5));
    }

    public void testIntegerSumOverflow() {
        assertEquals("Integer.sum(MAX,1) wraps to MIN",
                Integer.MIN_VALUE, Integer.sum(Integer.MAX_VALUE, 1));
        assertEquals("Integer.sum(MIN,-1) wraps to MAX",
                Integer.MAX_VALUE, Integer.sum(Integer.MIN_VALUE, -1));
        assertEquals("Integer.sum(MAX,MAX)", -2, Integer.sum(Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    public void testIntegerMaxMin() {
        assertEquals("Integer.max(3,7)", 7, Integer.max(3, 7));
        assertEquals("Integer.max(7,3)", 7, Integer.max(7, 3));
        assertEquals("Integer.max(4,4)", 4, Integer.max(4, 4));
        assertEquals("Integer.max(MAX,MIN)", Integer.MAX_VALUE, Integer.max(Integer.MAX_VALUE, Integer.MIN_VALUE));
        assertEquals("Integer.min(3,7)", 3, Integer.min(3, 7));
        assertEquals("Integer.min(7,3)", 3, Integer.min(7, 3));
        assertEquals("Integer.min(4,4)", 4, Integer.min(4, 4));
        assertEquals("Integer.min(MAX,MIN)", Integer.MIN_VALUE, Integer.min(Integer.MAX_VALUE, Integer.MIN_VALUE));
    }

    public void testIntegerCompareSigns() {
        assertTrue("Integer.compare(1,2) < 0", Integer.compare(1, 2) < 0);
        assertTrue("Integer.compare(2,1) > 0", Integer.compare(2, 1) > 0);
        assertEquals("Integer.compare(5,5)", 0, Integer.compare(5, 5));
        assertTrue("Integer.compare(MIN,MAX) < 0", Integer.compare(Integer.MIN_VALUE, Integer.MAX_VALUE) < 0);
        assertTrue("Integer.compare(MAX,MIN) > 0", Integer.compare(Integer.MAX_VALUE, Integer.MIN_VALUE) > 0);
    }

    public void testIntegerCompareUnsigned() {
        assertTrue("Integer.compareUnsigned(-1,1) > 0", Integer.compareUnsigned(-1, 1) > 0);
        assertTrue("Integer.compareUnsigned(1,-1) < 0", Integer.compareUnsigned(1, -1) < 0);
        assertEquals("Integer.compareUnsigned(5,5)", 0, Integer.compareUnsigned(5, 5));
        assertTrue("Integer.compareUnsigned(0,MIN) < 0", Integer.compareUnsigned(0, Integer.MIN_VALUE) < 0);
        assertTrue("Integer.compareUnsigned(MIN,-1) < 0", Integer.compareUnsigned(Integer.MIN_VALUE, -1) < 0);
    }

    public void testIntegerDivideUnsigned() {
        assertEquals("Integer.divideUnsigned(4,2)", 2, Integer.divideUnsigned(4, 2));
        assertEquals("Integer.divideUnsigned(0,7)", 0, Integer.divideUnsigned(0, 7));
        assertEquals("Integer.divideUnsigned(-1,2)", Integer.MAX_VALUE, Integer.divideUnsigned(-1, 2));
        assertEquals("Integer.divideUnsigned(-2,2)", Integer.MAX_VALUE, Integer.divideUnsigned(-2, 2));
        assertEquals("Integer.divideUnsigned(-1,1)", -1, Integer.divideUnsigned(-1, 1));
        assertEquals("Integer.divideUnsigned(MIN,2)", 1073741824, Integer.divideUnsigned(Integer.MIN_VALUE, 2));
    }

    public void testIntegerDivideUnsignedByZero() {
        boolean threw = false;
        try {
            Integer.divideUnsigned(1, 0);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Integer.divideUnsigned(x,0) throws ArithmeticException", threw);
    }

    public void testIntegerRemainderUnsigned() {
        assertEquals("Integer.remainderUnsigned(5,3)", 2, Integer.remainderUnsigned(5, 3));
        assertEquals("Integer.remainderUnsigned(-1,2)", 1, Integer.remainderUnsigned(-1, 2));
        assertEquals("Integer.remainderUnsigned(-1,1)", 0, Integer.remainderUnsigned(-1, 1));
        assertEquals("Integer.remainderUnsigned(0,7)", 0, Integer.remainderUnsigned(0, 7));
        assertEquals("Integer.remainderUnsigned(MIN,2)", 0, Integer.remainderUnsigned(Integer.MIN_VALUE, 2));
    }

    public void testIntegerToUnsignedLong() {
        assertEquals("Integer.toUnsignedLong(0)", 0L, Integer.toUnsignedLong(0));
        assertEquals("Integer.toUnsignedLong(1)", 1L, Integer.toUnsignedLong(1));
        assertEquals("Integer.toUnsignedLong(-1)", 4294967295L, Integer.toUnsignedLong(-1));
        assertEquals("Integer.toUnsignedLong(MIN)", 2147483648L, Integer.toUnsignedLong(Integer.MIN_VALUE));
        assertEquals("Integer.toUnsignedLong(MAX)", 2147483647L, Integer.toUnsignedLong(Integer.MAX_VALUE));
    }

    public void testIntegerToUnsignedString() {
        assertEquals("Integer.toUnsignedString(0)", "0", Integer.toUnsignedString(0));
        assertEquals("Integer.toUnsignedString(42)", "42", Integer.toUnsignedString(42));
        assertEquals("Integer.toUnsignedString(-1)", "4294967295", Integer.toUnsignedString(-1));
        assertEquals("Integer.toUnsignedString(MIN)", "2147483648", Integer.toUnsignedString(Integer.MIN_VALUE));
        assertEquals("Integer.toUnsignedString(MAX)", "2147483647", Integer.toUnsignedString(Integer.MAX_VALUE));
    }

    public void testIntegerToUnsignedStringRadix() {
        assertEquals("Integer.toUnsignedString(-1,16)", "ffffffff", Integer.toUnsignedString(-1, 16));
        assertEquals("Integer.toUnsignedString(255,16)", "ff", Integer.toUnsignedString(255, 16));
        assertEquals("Integer.toUnsignedString(-1,2)",
                "11111111111111111111111111111111", Integer.toUnsignedString(-1, 2));
        assertEquals("Integer.toUnsignedString(8,8)", "10", Integer.toUnsignedString(8, 8));
        assertEquals("Integer.toUnsignedString(MIN,16)", "80000000", Integer.toUnsignedString(Integer.MIN_VALUE, 16));
    }

    public void testIntegerParseUnsignedInt() {
        assertEquals("Integer.parseUnsignedInt(0)", 0, Integer.parseUnsignedInt("0"));
        assertEquals("Integer.parseUnsignedInt(42)", 42, Integer.parseUnsignedInt("42"));
        assertEquals("Integer.parseUnsignedInt(MAX)", Integer.MAX_VALUE, Integer.parseUnsignedInt("2147483647"));
        assertEquals("Integer.parseUnsignedInt(2^31)", Integer.MIN_VALUE, Integer.parseUnsignedInt("2147483648"));
        assertEquals("Integer.parseUnsignedInt(2^32-1)", -1, Integer.parseUnsignedInt("4294967295"));
    }

    public void testIntegerParseUnsignedIntRadix() {
        assertEquals("Integer.parseUnsignedInt(ff,16)", 255, Integer.parseUnsignedInt("ff", 16));
        assertEquals("Integer.parseUnsignedInt(ffffffff,16)", -1, Integer.parseUnsignedInt("ffffffff", 16));
        assertEquals("Integer.parseUnsignedInt(80000000,16)",
                Integer.MIN_VALUE, Integer.parseUnsignedInt("80000000", 16));
        assertEquals("Integer.parseUnsignedInt(11111111,2)", 255, Integer.parseUnsignedInt("11111111", 2));
    }

    public void testIntegerParseUnsignedIntRejectsNegative() {
        boolean threw = false;
        try {
            Integer.parseUnsignedInt("-1");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.parseUnsignedInt(-1) throws NumberFormatException", threw);
    }

    public void testIntegerParseUnsignedIntRejectsOverflow() {
        boolean threw = false;
        try {
            Integer.parseUnsignedInt("4294967296");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.parseUnsignedInt(2^32) throws NumberFormatException", threw);
    }

    public void testIntegerParseUnsignedIntRejectsBadInput() {
        boolean threw = false;
        try {
            Integer.parseUnsignedInt("12x");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.parseUnsignedInt(12x) throws NumberFormatException", threw);
        threw = false;
        try {
            Integer.parseUnsignedInt("");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.parseUnsignedInt(empty) throws NumberFormatException", threw);
    }

    public void testIntegerParseUnsignedIntNull() throws Exception {
        boolean threw = false;
        try {
            Integer.class.getMethod("parseUnsignedInt", String.class).invoke(null, (Object) null);   // reflection: D8 backports parseUnsignedInt into the test jar without the null check
        } catch (java.lang.reflect.InvocationTargetException e) {
            threw = e.getCause() instanceof NumberFormatException;
        }
        assertTrue("Integer.parseUnsignedInt(null) throws NumberFormatException", threw);
    }

    public void testIntegerValueOfCacheIdentity() {
        assertSame("Integer.valueOf(1) is cached", Integer.valueOf(1), Integer.valueOf(1));
        assertSame("Integer.valueOf(-128) is cached", Integer.valueOf(-128), Integer.valueOf(-128));
        assertSame("Integer.valueOf(127) is cached", Integer.valueOf(127), Integer.valueOf(127));
    }

    public void testIntegerEqualsAndCompareTo() {
        assertTrue("Integer.equals same value", Integer.valueOf(7).equals(Integer.valueOf(7)));
        assertTrue("Integer.equals different value", !Integer.valueOf(7).equals(Integer.valueOf(8)));
        assertTrue("Integer.compareTo less", Integer.valueOf(1).compareTo(Integer.valueOf(2)) < 0);
        assertEquals("Integer.compareTo equal", 0, Integer.valueOf(3).compareTo(Integer.valueOf(3)));
    }

    public void testIntegerBitCount() {
        assertEquals("Integer.bitCount(0)", 0, Integer.bitCount(0));
        assertEquals("Integer.bitCount(-1)", 32, Integer.bitCount(-1));
        assertEquals("Integer.bitCount(0xF0)", 4, Integer.bitCount(0xF0));
    }

    public void testIntegerRotateAndReverse() {
        assertEquals("Integer.rotateLeft(1,1)", 2, Integer.rotateLeft(1, 1));
        assertEquals("Integer.rotateLeft(MIN,1)", 1, Integer.rotateLeft(Integer.MIN_VALUE, 1));
        assertEquals("Integer.rotateRight(2,1)", 1, Integer.rotateRight(2, 1));
        assertEquals("Integer.rotateRight(1,1)", Integer.MIN_VALUE, Integer.rotateRight(1, 1));
        assertEquals("Integer.reverseBytes(0x11223344)", 0x44332211, Integer.reverseBytes(0x11223344));
        assertEquals("Integer.reverse(1)", Integer.MIN_VALUE, Integer.reverse(1));
        assertEquals("Integer.reverse round trip", 0x12345678, Integer.reverse(Integer.reverse(0x12345678)));
    }

    public void testIntegerLeadingTrailingZeros() {
        assertEquals("Integer.numberOfLeadingZeros(1)", 31, Integer.numberOfLeadingZeros(1));
        assertEquals("Integer.numberOfLeadingZeros(0)", 32, Integer.numberOfLeadingZeros(0));
        assertEquals("Integer.numberOfLeadingZeros(-1)", 0, Integer.numberOfLeadingZeros(-1));
        assertEquals("Integer.numberOfTrailingZeros(8)", 3, Integer.numberOfTrailingZeros(8));
        assertEquals("Integer.numberOfTrailingZeros(0)", 32, Integer.numberOfTrailingZeros(0));
        assertEquals("Integer.numberOfTrailingZeros(-1)", 0, Integer.numberOfTrailingZeros(-1));
    }

    public void testIntegerSignum() {
        assertEquals("Integer.signum(-5)", -1, Integer.signum(-5));
        assertEquals("Integer.signum(0)", 0, Integer.signum(0));
        assertEquals("Integer.signum(5)", 1, Integer.signum(5));
        assertEquals("Integer.signum(MIN)", -1, Integer.signum(Integer.MIN_VALUE));
        assertEquals("Integer.signum(MAX)", 1, Integer.signum(Integer.MAX_VALUE));
    }

    public void testIntegerDecode() {
        assertEquals("Integer.decode(0x1F)", 31, Integer.decode("0x1F").intValue());
        assertEquals("Integer.decode(#1F)", 31, Integer.decode("#1F").intValue());
        assertEquals("Integer.decode(017)", 15, Integer.decode("017").intValue());
        assertEquals("Integer.decode(-0x10)", -16, Integer.decode("-0x10").intValue());
        assertEquals("Integer.decode(+10)", 10, Integer.decode("+10").intValue());
        assertEquals("Integer.decode(10)", 10, Integer.decode("10").intValue());
        boolean threw = false;
        try {
            Integer.decode("");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.decode(empty) throws NumberFormatException", threw);
        threw = false;
        try {
            Integer.decode("0x");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.decode(0x) throws NumberFormatException", threw);
    }

    public void testIntegerParseIntBounds() {
        assertEquals("Integer.parseInt(MAX)", Integer.MAX_VALUE, Integer.parseInt("2147483647"));
        assertEquals("Integer.parseInt(MIN)", Integer.MIN_VALUE, Integer.parseInt("-2147483648"));
        assertEquals("Integer.parseInt(+5)", 5, Integer.parseInt("+5"));
        assertEquals("Integer.parseInt(ff,16)", 255, Integer.parseInt("ff", 16));
        boolean threw = false;
        try {
            Integer.parseInt("2147483648");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Integer.parseInt(MAX+1) throws NumberFormatException", threw);
    }

    // ------------------------------------------------------------------- Long

    public void testLongHashCodeStatic() {
        assertEquals("Long.hashCode(0)", 0, Long.hashCode(0L));
        assertEquals("Long.hashCode(1)", 1, Long.hashCode(1L));
        assertEquals("Long.hashCode agrees with instance",
                Long.valueOf(0x123456789ABCDEFL).hashCode(), Long.hashCode(0x123456789ABCDEFL));
        assertEquals("Long.hashCode agrees for -1",
                Long.valueOf(-1L).hashCode(), Long.hashCode(-1L));
    }

    public void testLongSumMaxMin() {
        assertEquals("Long.sum(1,2)", 3L, Long.sum(1L, 2L));
        assertEquals("Long.sum(MAX,1) wraps to MIN",
                Long.MIN_VALUE, Long.sum(Long.MAX_VALUE, 1L));
        assertEquals("Long.max(3,7)", 7L, Long.max(3L, 7L));
        assertEquals("Long.max(MAX,MIN)", Long.MAX_VALUE, Long.max(Long.MAX_VALUE, Long.MIN_VALUE));
        assertEquals("Long.min(3,7)", 3L, Long.min(3L, 7L));
        assertEquals("Long.min(MAX,MIN)", Long.MIN_VALUE, Long.min(Long.MAX_VALUE, Long.MIN_VALUE));
    }

    public void testLongCompareSigns() {
        assertTrue("Long.compare(1,2) < 0", Long.compare(1L, 2L) < 0);
        assertTrue("Long.compare(2,1) > 0", Long.compare(2L, 1L) > 0);
        assertEquals("Long.compare(5,5)", 0, Long.compare(5L, 5L));
        assertTrue("Long.compare(MIN,MAX) < 0", Long.compare(Long.MIN_VALUE, Long.MAX_VALUE) < 0);
    }

    public void testLongCompareUnsigned() {
        assertTrue("Long.compareUnsigned(-1,1) > 0", Long.compareUnsigned(-1L, 1L) > 0);
        assertTrue("Long.compareUnsigned(1,-1) < 0", Long.compareUnsigned(1L, -1L) < 0);
        assertEquals("Long.compareUnsigned(5,5)", 0, Long.compareUnsigned(5L, 5L));
        assertTrue("Long.compareUnsigned(0,MIN) < 0", Long.compareUnsigned(0L, Long.MIN_VALUE) < 0);
    }

    public void testLongDivideUnsigned() {
        assertEquals("Long.divideUnsigned(4,2)", 2L, Long.divideUnsigned(4L, 2L));
        assertEquals("Long.divideUnsigned(-1,2)", Long.MAX_VALUE, Long.divideUnsigned(-1L, 2L));
        assertEquals("Long.divideUnsigned(MIN,2)",
                4611686018427387904L, Long.divideUnsigned(Long.MIN_VALUE, 2L));
        assertEquals("Long.divideUnsigned(-1,-1)", 1L, Long.divideUnsigned(-1L, -1L));
        assertEquals("Long.divideUnsigned(0,-1)", 0L, Long.divideUnsigned(0L, -1L));
    }

    public void testLongDivideUnsignedByZero() {
        boolean threw = false;
        try {
            Long.divideUnsigned(1L, 0L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Long.divideUnsigned(x,0) throws ArithmeticException", threw);
    }

    public void testLongRemainderUnsigned() {
        assertEquals("Long.remainderUnsigned(5,3)", 2L, Long.remainderUnsigned(5L, 3L));
        assertEquals("Long.remainderUnsigned(-1,2)", 1L, Long.remainderUnsigned(-1L, 2L));
        assertEquals("Long.remainderUnsigned(MIN,2)", 0L, Long.remainderUnsigned(Long.MIN_VALUE, 2L));
        assertEquals("Long.remainderUnsigned(-1,-1)", 0L, Long.remainderUnsigned(-1L, -1L));
    }

    public void testLongToUnsignedString() {
        assertEquals("Long.toUnsignedString(0)", "0", Long.toUnsignedString(0L));
        assertEquals("Long.toUnsignedString(MAX)", "9223372036854775807", Long.toUnsignedString(Long.MAX_VALUE));
        assertEquals("Long.toUnsignedString(MIN)", "9223372036854775808", Long.toUnsignedString(Long.MIN_VALUE));
        assertEquals("Long.toUnsignedString(-1)", "18446744073709551615", Long.toUnsignedString(-1L));
    }

    public void testLongToUnsignedStringRadix() {
        assertEquals("Long.toUnsignedString(-1,16)", "ffffffffffffffff", Long.toUnsignedString(-1L, 16));
        assertEquals("Long.toUnsignedString(MIN,16)", "8000000000000000", Long.toUnsignedString(Long.MIN_VALUE, 16));
        assertEquals("Long.toUnsignedString(255,16)", "ff", Long.toUnsignedString(255L, 16));
        assertEquals("Long.toUnsignedString(16,16)", "10", Long.toUnsignedString(16L, 16));
    }

    public void testLongParseUnsignedLong() {
        assertEquals("Long.parseUnsignedLong(0)", 0L, Long.parseUnsignedLong("0"));
        assertEquals("Long.parseUnsignedLong(MAX)", Long.MAX_VALUE, Long.parseUnsignedLong("9223372036854775807"));
        assertEquals("Long.parseUnsignedLong(2^63)", Long.MIN_VALUE, Long.parseUnsignedLong("9223372036854775808"));
        assertEquals("Long.parseUnsignedLong(2^64-1)", -1L, Long.parseUnsignedLong("18446744073709551615"));
    }

    public void testLongParseUnsignedLongRadix() {
        assertEquals("Long.parseUnsignedLong(ff,16)", 255L, Long.parseUnsignedLong("ff", 16));
        assertEquals("Long.parseUnsignedLong(ffffffffffffffff,16)",
                -1L, Long.parseUnsignedLong("ffffffffffffffff", 16));
        assertEquals("Long.parseUnsignedLong(8000000000000000,16)",
                Long.MIN_VALUE, Long.parseUnsignedLong("8000000000000000", 16));
    }

    public void testLongParseUnsignedLongRejectsNegative() {
        boolean threw = false;
        try {
            Long.parseUnsignedLong("-1");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.parseUnsignedLong(-1) throws NumberFormatException", threw);
    }

    public void testLongParseUnsignedLongRejectsOverflow() {
        boolean threw = false;
        try {
            Long.parseUnsignedLong("18446744073709551616");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.parseUnsignedLong(2^64) throws NumberFormatException", threw);
    }

    public void testLongParseUnsignedLongRejectsBadInput() {
        boolean threw = false;
        try {
            Long.parseUnsignedLong("abc");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.parseUnsignedLong(abc) throws NumberFormatException", threw);
        threw = false;
        try {
            Long.parseUnsignedLong("");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.parseUnsignedLong(empty) throws NumberFormatException", threw);
    }

    public void testLongParseUnsignedLongNull() throws Exception {
        boolean threw = false;
        try {
            Long.class.getMethod("parseUnsignedLong", String.class).invoke(null, (Object) null);   // reflection: D8 backports parseUnsignedLong into the test jar without the null check
        } catch (java.lang.reflect.InvocationTargetException e) {
            threw = e.getCause() instanceof NumberFormatException;
        }
        assertTrue("Long.parseUnsignedLong(null) throws NumberFormatException", threw);
    }

    public void testLongValueOfCacheIdentity() {
        assertSame("Long.valueOf(1) is cached", Long.valueOf(1L), Long.valueOf(1L));
        assertSame("Long.valueOf(-128) is cached", Long.valueOf(-128L), Long.valueOf(-128L));
        assertSame("Long.valueOf(127) is cached", Long.valueOf(127L), Long.valueOf(127L));
    }

    public void testLongBitCount() {
        assertEquals("Long.bitCount(0)", 0, Long.bitCount(0L));
        assertEquals("Long.bitCount(-1)", 64, Long.bitCount(-1L));
        assertEquals("Long.bitCount(0xF)", 4, Long.bitCount(0xFL));
    }

    public void testLongSignum() {
        assertEquals("Long.signum(-5)", -1, Long.signum(-5L));
        assertEquals("Long.signum(0)", 0, Long.signum(0L));
        assertEquals("Long.signum(5)", 1, Long.signum(5L));
        assertEquals("Long.signum(MIN)", -1, Long.signum(Long.MIN_VALUE));
        assertEquals("Long.signum(MAX)", 1, Long.signum(Long.MAX_VALUE));
    }

    public void testLongDecode() {
        assertEquals("Long.decode(0x10)", 16L, Long.decode("0x10").longValue());
        assertEquals("Long.decode(#10)", 16L, Long.decode("#10").longValue());
        assertEquals("Long.decode(010)", 8L, Long.decode("010").longValue());
        assertEquals("Long.decode(-0x10)", -16L, Long.decode("-0x10").longValue());
        assertEquals("Long.decode(10)", 10L, Long.decode("10").longValue());
        boolean threw = false;
        try {
            Long.decode("");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.decode(empty) throws NumberFormatException", threw);
    }

    public void testLongParseLongBounds() {
        assertEquals("Long.parseLong(MAX)", Long.MAX_VALUE, Long.parseLong("9223372036854775807"));
        assertEquals("Long.parseLong(MIN)", Long.MIN_VALUE, Long.parseLong("-9223372036854775808"));
        boolean threw = false;
        try {
            Long.parseLong("9223372036854775808");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.parseLong(MAX+1) throws NumberFormatException", threw);
        threw = false;
        try {
            Long.parseLong("");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Long.parseLong(empty) throws NumberFormatException", threw);
    }

    public void testLongToStringRadix() {
        assertEquals("Long.toString(255,16)", "ff", Long.toString(255L, 16));
        assertEquals("Long.toString(-1,16)", "-1", Long.toString(-1L, 16));
        assertEquals("Long.toString(8,8)", "10", Long.toString(8L, 8));
        assertEquals("Long.toHexString(-1)", "ffffffffffffffff", Long.toHexString(-1L));
        assertEquals("Long.toBinaryString(5)", "101", Long.toBinaryString(5L));
    }
}
