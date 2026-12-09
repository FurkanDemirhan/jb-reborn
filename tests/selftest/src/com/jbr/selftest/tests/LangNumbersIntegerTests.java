package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the public API of {@link java.lang.Integer}, checked against the
 * documented Android 10 (Java 8) behaviour.
 */
public class LangNumbersIntegerTests {

    /** Runs {@code r} and requires it to throw a NumberFormatException. */
    private static void expectNumberFormatException(String msg, Runnable r) {
        try {
            r.run();
            fail(msg + ": expected NumberFormatException");
        } catch (NumberFormatException expected) {
            // expected
        }
    }

    // ---------------------------------------------------------------- constants

    public void testConstants() {
        assertEquals("MAX_VALUE", 2147483647, Integer.MAX_VALUE);
        assertEquals("MIN_VALUE", -2147483648, Integer.MIN_VALUE);
        assertEquals("SIZE", 32, Integer.SIZE);
        assertEquals("MAX_VALUE + 1 overflows", Integer.MIN_VALUE, Integer.MAX_VALUE + 1);
    }

    public void testTypeConstant() {
        assertSame("Integer.TYPE is int.class", int.class, Integer.TYPE);
        assertEquals("Integer.TYPE name", "int", Integer.TYPE.getName());
        assertTrue("Integer.TYPE isPrimitive", Integer.TYPE.isPrimitive());
    }

    // ------------------------------------------------------------- constructors

    public void testConstructorInt() {
        assertEquals("new Integer(42).intValue", 42, new Integer(42).intValue());
        assertEquals("new Integer(-1).intValue", -1, new Integer(-1).intValue());
        assertEquals("new Integer(MIN_VALUE)", Integer.MIN_VALUE,
                new Integer(Integer.MIN_VALUE).intValue());
    }

    public void testConstructorString() {
        assertEquals("new Integer(\"42\")", 42, new Integer("42").intValue());
        assertEquals("new Integer(\"-42\")", -42, new Integer("-42").intValue());
        assertEquals("new Integer(\"+7\")", 7, new Integer("+7").intValue());
    }

    public void testConstructorStringInvalid() {
        expectNumberFormatException("new Integer(\"x\")", () -> new Integer("x"));
        expectNumberFormatException("new Integer(\"\")", () -> new Integer(""));
        expectNumberFormatException("new Integer(\"0x10\")", () -> new Integer("0x10"));
    }

    // -------------------------------------------------------- Number widenings

    public void testByteAndShortValue() {
        Integer v = new Integer(0x12345678);
        assertEquals("byteValue truncates", (byte) 0x78, v.byteValue());
        assertEquals("shortValue truncates", (short) 0x5678, v.shortValue());
        assertEquals("byteValue of 255", (byte) -1, new Integer(255).byteValue());
    }

    public void testIntAndLongValue() {
        assertEquals("intValue", 7, new Integer(7).intValue());
        assertEquals("longValue", 7L, new Integer(7).longValue());
        assertEquals("longValue of MIN_VALUE", -2147483648L, new Integer(Integer.MIN_VALUE).longValue());
    }

    public void testDoubleAndFloatValue() {
        assertEquals("doubleValue", 12.0, new Integer(12).doubleValue(), 0.0);
        assertEquals("floatValue", -3.0f, new Integer(-3).floatValue(), 0.0f);
        assertEquals("doubleValue of MAX_VALUE", (double) Integer.MAX_VALUE,
                new Integer(Integer.MAX_VALUE).doubleValue(), 0.0);
    }

    // ------------------------------------------------------- equals / hashCode

    public void testEquals() {
        assertTrue("same value equals", new Integer(5).equals(Integer.valueOf(5)));
        assertFalse("different value", new Integer(5).equals(Integer.valueOf(6)));
        assertFalse("not equal to Long", new Integer(5).equals(Long.valueOf(5)));
        assertFalse("not equal to null", new Integer(5).equals(null));
        assertTrue("reflexive", new Integer(9).equals(new Integer(9)));
    }

    public void testHashCode() {
        assertEquals("hashCode is the value", 123, new Integer(123).hashCode());
        assertEquals("hashCode of MIN_VALUE", Integer.MIN_VALUE,
                new Integer(Integer.MIN_VALUE).hashCode());
        assertEquals("equal objects share hashCode",
                Integer.valueOf(77).hashCode(), new Integer(77).hashCode());
    }

    // ------------------------------------------------------ compare / compareTo

    public void testCompare() {
        assertTrue("compare(1,2) < 0", Integer.compare(1, 2) < 0);
        assertTrue("compare(2,1) > 0", Integer.compare(2, 1) > 0);
        assertEquals("compare(3,3)", 0, Integer.compare(3, 3));
        assertTrue("compare handles MIN/MAX", Integer.compare(Integer.MIN_VALUE, Integer.MAX_VALUE) < 0);
    }

    public void testCompareTo() {
        assertTrue("5 vs 6", new Integer(5).compareTo(new Integer(6)) < 0);
        assertTrue("6 vs 5", new Integer(6).compareTo(new Integer(5)) > 0);
        assertEquals("7 vs 7", 0, new Integer(7).compareTo(new Integer(7)));
        assertTrue("MIN vs MAX", Integer.valueOf(Integer.MIN_VALUE)
                .compareTo(Integer.valueOf(Integer.MAX_VALUE)) < 0);
    }

    // ------------------------------------------------------- parseInt / valueOf

    public void testParseInt() {
        assertEquals("parseInt(\"42\")", 42, Integer.parseInt("42"));
        assertEquals("parseInt(\"-42\")", -42, Integer.parseInt("-42"));
        assertEquals("parseInt(\"+42\")", 42, Integer.parseInt("+42"));
        assertEquals("parseInt(\"0\")", 0, Integer.parseInt("0"));
        assertEquals("parseInt(\"-0\")", 0, Integer.parseInt("-0"));
        assertEquals("parseInt(MAX)", Integer.MAX_VALUE, Integer.parseInt("2147483647"));
        assertEquals("parseInt(MIN)", Integer.MIN_VALUE, Integer.parseInt("-2147483648"));
    }

    public void testParseIntRadix() {
        assertEquals("parseInt(ff,16)", 255, Integer.parseInt("ff", 16));
        assertEquals("parseInt(10,2)", 2, Integer.parseInt("10", 2));
        assertEquals("parseInt(z,36)", 35, Integer.parseInt("z", 36));
        assertEquals("parseInt(7fffffff,16)", Integer.MAX_VALUE, Integer.parseInt("7fffffff", 16));
        assertEquals("parseInt(-80000000,16)", Integer.MIN_VALUE, Integer.parseInt("-80000000", 16));
    }

    public void testParseIntOverflow() {
        expectNumberFormatException("parseInt(\"2147483648\")",
                () -> Integer.parseInt("2147483648"));
        expectNumberFormatException("parseInt(\"-2147483649\")",
                () -> Integer.parseInt("-2147483649"));
        expectNumberFormatException("parseInt(\"99999999999999\")",
                () -> Integer.parseInt("99999999999999"));
    }

    public void testParseIntInvalid() {
        expectNumberFormatException("parseInt(null)", () -> Integer.parseInt(null));
        expectNumberFormatException("parseInt(\"\")", () -> Integer.parseInt(""));
        expectNumberFormatException("parseInt(\"-\")", () -> Integer.parseInt("-"));
        expectNumberFormatException("parseInt(\" 1\")", () -> Integer.parseInt(" 1"));
        expectNumberFormatException("parseInt(\"1 \")", () -> Integer.parseInt("1 "));
        expectNumberFormatException("parseInt(\"0x10\",16)", () -> Integer.parseInt("0x10", 16));
    }

    public void testParseIntInvalidRadix() {
        expectNumberFormatException("radix 1", () -> Integer.parseInt("10", 1));
        expectNumberFormatException("radix 0", () -> Integer.parseInt("10", 0));
        expectNumberFormatException("radix 37", () -> Integer.parseInt("10", 37));
    }

    public void testValueOfString() {
        assertEquals("valueOf(\"42\")", Integer.valueOf(42), Integer.valueOf("42"));
        assertEquals("valueOf(\"-42\")", Integer.valueOf(-42), Integer.valueOf("-42"));
        expectNumberFormatException("valueOf(\"x\")", () -> Integer.valueOf("x"));
    }

    public void testValueOfStringRadix() {
        assertEquals("valueOf(10,2)", Integer.valueOf(2), Integer.valueOf("10", 2));
        assertEquals("valueOf(ff,16)", Integer.valueOf(255), Integer.valueOf("ff", 16));
        expectNumberFormatException("valueOf(2,2)", () -> Integer.valueOf("2", 2));
        expectNumberFormatException("valueOf(10,1)", () -> Integer.valueOf("10", 1));
    }

    public void testValueOfIntCache() {
        assertSame("valueOf(127) is cached", Integer.valueOf(127), Integer.valueOf(127));
        assertSame("valueOf(-128) is cached", Integer.valueOf(-128), Integer.valueOf(-128));
        assertSame("valueOf(0) is cached", Integer.valueOf(0), Integer.valueOf(0));
        assertEquals("valueOf(1000) keeps the value", 1000, Integer.valueOf(1000).intValue());
        assertEquals("valueOf(int) == new Integer(int)",
                new Integer(5000), Integer.valueOf(5000));
    }

    // ---------------------------------------------------------------- toString

    public void testToString() {
        assertEquals("toString(42)", "42", Integer.toString(42));
        assertEquals("toString(-42)", "-42", Integer.toString(-42));
        assertEquals("toString(0)", "0", Integer.toString(0));
        assertEquals("toString(MIN_VALUE)", "-2147483648", Integer.toString(Integer.MIN_VALUE));
        assertEquals("instance toString", "7", new Integer(7).toString());
    }

    public void testToStringRadix() {
        assertEquals("toString(255,16)", "ff", Integer.toString(255, 16));
        assertEquals("toString(-255,16)", "-ff", Integer.toString(-255, 16));
        assertEquals("toString(8,2)", "1000", Integer.toString(8, 2));
        assertEquals("toString(0,2)", "0", Integer.toString(0, 2));
        assertEquals("toString(255,8)", "377", Integer.toString(255, 8));
        assertEquals("invalid radix falls back to 10", "100", Integer.toString(100, 37));
        assertEquals("invalid radix 1 falls back to 10", "10", Integer.toString(10, 1));
    }

    public void testToStringRoundTrip() {
        int[] values = {0, 1, -1, 42, -1234567, Integer.MAX_VALUE, Integer.MIN_VALUE};
        for (int v : values) {
            assertEquals("round trip " + v, v, Integer.parseInt(Integer.toString(v)));
            assertEquals("round trip radix 16 " + v, v,
                    Integer.parseInt(Integer.toString(v, 16), 16));
            assertEquals("round trip radix 36 " + v, v,
                    Integer.parseInt(Integer.toString(v, 36), 36));
        }
    }

    // ------------------------------------------------------ binary/hex/octal

    public void testToBinaryString() {
        assertEquals("binary 0", "0", Integer.toBinaryString(0));
        assertEquals("binary 1", "1", Integer.toBinaryString(1));
        assertEquals("binary 5", "101", Integer.toBinaryString(5));
        assertEquals("binary -1 is 32 ones", 32, Integer.toBinaryString(-1).length());
        assertEquals("binary MIN_VALUE length", 32, Integer.toBinaryString(Integer.MIN_VALUE).length());
        assertEquals("binary MIN_VALUE", "10000000000000000000000000000000",
                Integer.toBinaryString(Integer.MIN_VALUE));
    }

    public void testToHexString() {
        assertEquals("hex 0", "0", Integer.toHexString(0));
        assertEquals("hex 255", "ff", Integer.toHexString(255));
        assertEquals("hex -1", "ffffffff", Integer.toHexString(-1));
        assertEquals("hex MIN_VALUE", "80000000", Integer.toHexString(Integer.MIN_VALUE));
        assertEquals("hex MAX_VALUE", "7fffffff", Integer.toHexString(Integer.MAX_VALUE));
    }

    public void testToOctalString() {
        assertEquals("octal 0", "0", Integer.toOctalString(0));
        assertEquals("octal 8", "10", Integer.toOctalString(8));
        assertEquals("octal 255", "377", Integer.toOctalString(255));
        assertEquals("octal -1", "37777777777", Integer.toOctalString(-1));
    }

    // ------------------------------------------------------------ bit twiddling

    public void testHighestOneBit() {
        assertEquals("highestOneBit(0)", 0, Integer.highestOneBit(0));
        assertEquals("highestOneBit(1)", 1, Integer.highestOneBit(1));
        assertEquals("highestOneBit(7)", 4, Integer.highestOneBit(7));
        assertEquals("highestOneBit(-1)", Integer.MIN_VALUE, Integer.highestOneBit(-1));
        assertEquals("highestOneBit(MIN_VALUE)", Integer.MIN_VALUE,
                Integer.highestOneBit(Integer.MIN_VALUE));
        assertEquals("highestOneBit(MAX_VALUE)", 0x40000000,
                Integer.highestOneBit(Integer.MAX_VALUE));
    }

    public void testLowestOneBit() {
        assertEquals("lowestOneBit(0)", 0, Integer.lowestOneBit(0));
        assertEquals("lowestOneBit(12)", 4, Integer.lowestOneBit(12));
        assertEquals("lowestOneBit(-1)", 1, Integer.lowestOneBit(-1));
        assertEquals("lowestOneBit(MIN_VALUE)", Integer.MIN_VALUE,
                Integer.lowestOneBit(Integer.MIN_VALUE));
    }

    public void testNumberOfLeadingZeros() {
        assertEquals("nlz(0)", 32, Integer.numberOfLeadingZeros(0));
        assertEquals("nlz(1)", 31, Integer.numberOfLeadingZeros(1));
        assertEquals("nlz(-1)", 0, Integer.numberOfLeadingZeros(-1));
        assertEquals("nlz(0x0000FFFF)", 16, Integer.numberOfLeadingZeros(0x0000FFFF));
        assertEquals("nlz(MIN_VALUE)", 0, Integer.numberOfLeadingZeros(Integer.MIN_VALUE));
    }

    public void testNumberOfTrailingZeros() {
        assertEquals("ntz(0)", 32, Integer.numberOfTrailingZeros(0));
        assertEquals("ntz(1)", 0, Integer.numberOfTrailingZeros(1));
        assertEquals("ntz(8)", 3, Integer.numberOfTrailingZeros(8));
        assertEquals("ntz(-1)", 0, Integer.numberOfTrailingZeros(-1));
        assertEquals("ntz(MIN_VALUE)", 31, Integer.numberOfTrailingZeros(Integer.MIN_VALUE));
    }

    public void testBitCount() {
        assertEquals("bitCount(0)", 0, Integer.bitCount(0));
        assertEquals("bitCount(255)", 8, Integer.bitCount(255));
        assertEquals("bitCount(-1)", 32, Integer.bitCount(-1));
        assertEquals("bitCount(0x55555555)", 16, Integer.bitCount(0x55555555));
        assertEquals("bitCount(MIN_VALUE)", 1, Integer.bitCount(Integer.MIN_VALUE));
    }

    public void testRotateLeft() {
        assertEquals("rotateLeft(1,1)", 2, Integer.rotateLeft(1, 1));
        assertEquals("rotateLeft(0x80000000,1)", 1, Integer.rotateLeft(0x80000000, 1));
        assertEquals("rotateLeft(5,32)", 5, Integer.rotateLeft(5, 32));
        assertEquals("rotateLeft(5,0)", 5, Integer.rotateLeft(5, 0));
    }

    public void testRotateRight() {
        assertEquals("rotateRight(1,1)", 0x80000000, Integer.rotateRight(1, 1));
        assertEquals("rotateRight(2,1)", 1, Integer.rotateRight(2, 1));
        assertEquals("rotateRight(5,32)", 5, Integer.rotateRight(5, 32));
        assertEquals("rotateRight inverts rotateLeft", 0x12345678,
                Integer.rotateRight(Integer.rotateLeft(0x12345678, 7), 7));
    }

    public void testReverse() {
        assertEquals("reverse(0)", 0, Integer.reverse(0));
        assertEquals("reverse(-1)", -1, Integer.reverse(-1));
        assertEquals("reverse(1)", Integer.MIN_VALUE, Integer.reverse(1));
        assertEquals("reverse(MIN_VALUE)", 1, Integer.reverse(Integer.MIN_VALUE));
        assertEquals("reverse is an involution", 0x12345678,
                Integer.reverse(Integer.reverse(0x12345678)));
    }

    public void testReverseBytes() {
        assertEquals("reverseBytes(0x01020304)", 0x04030201,
                Integer.reverseBytes(0x01020304));
        assertEquals("reverseBytes(0)", 0, Integer.reverseBytes(0));
        assertEquals("reverseBytes(-1)", -1, Integer.reverseBytes(-1));
        assertEquals("reverseBytes is an involution", 0x12345678,
                Integer.reverseBytes(Integer.reverseBytes(0x12345678)));
    }

    public void testSignum() {
        assertEquals("signum(0)", 0, Integer.signum(0));
        assertEquals("signum(5)", 1, Integer.signum(5));
        assertEquals("signum(-5)", -1, Integer.signum(-5));
        assertEquals("signum(MAX_VALUE)", 1, Integer.signum(Integer.MAX_VALUE));
        assertEquals("signum(MIN_VALUE)", -1, Integer.signum(Integer.MIN_VALUE));
    }

    // ------------------------------------------------------------------ decode

    public void testDecode() {
        assertEquals("decode(42)", Integer.valueOf(42), Integer.decode("42"));
        assertEquals("decode(-42)", Integer.valueOf(-42), Integer.decode("-42"));
        assertEquals("decode(+42)", Integer.valueOf(42), Integer.decode("+42"));
        assertEquals("decode(0x1f)", Integer.valueOf(31), Integer.decode("0x1f"));
        assertEquals("decode(0X1F)", Integer.valueOf(31), Integer.decode("0X1F"));
        assertEquals("decode(#1f)", Integer.valueOf(31), Integer.decode("#1f"));
        assertEquals("decode(010)", Integer.valueOf(8), Integer.decode("010"));
        assertEquals("decode(-0x10)", Integer.valueOf(-16), Integer.decode("-0x10"));
        assertEquals("decode(0)", Integer.valueOf(0), Integer.decode("0"));
    }

    public void testDecodeInvalid() {
        assertThrows("decode(null) throws NPE", NullPointerException.class, () -> Integer.decode(null));
        expectNumberFormatException("decode(\"\")", () -> Integer.decode(""));
        expectNumberFormatException("decode(\"-\")", () -> Integer.decode("-"));
        expectNumberFormatException("decode(\"0x\")", () -> Integer.decode("0x"));
        expectNumberFormatException("decode(\"#\")", () -> Integer.decode("#"));
        expectNumberFormatException("decode(\"abc\")", () -> Integer.decode("abc"));
    }

    // ------------------------------------------------------- system properties

    public void testGetInteger() {
        String key = "jbr.selftest.integer.a";
        try {
            System.setProperty(key, "42");
            assertEquals("getInteger reads the property", Integer.valueOf(42), Integer.getInteger(key));
            System.setProperty(key, "0x1f");
            assertEquals("getInteger decodes hex", Integer.valueOf(31), Integer.getInteger(key));
            System.setProperty(key, "not-a-number");
            assertNull("getInteger of garbage", Integer.getInteger(key));
            assertNull("getInteger of missing property",
                    Integer.getInteger("jbr.selftest.integer.missing"));
            assertNull("getInteger(null)", Integer.getInteger(null));
        } finally {
            System.clearProperty(key);
        }
    }

    public void testGetIntegerWithDefault() {
        String key = "jbr.selftest.integer.b";
        try {
            System.setProperty(key, "7");
            assertEquals("getInteger(key, 9) uses the property", 7, Integer.getInteger(key, 9).intValue());
            System.setProperty(key, "garbage");
            assertEquals("getInteger(key, 9) falls back", 9, Integer.getInteger(key, 9).intValue());
            assertEquals("getInteger(missing, 9)", 9,
                    Integer.getInteger("jbr.selftest.integer.missing", 9).intValue());
            assertEquals("getInteger(null, 9)", 9, Integer.getInteger(null, 9).intValue());
            assertEquals("getInteger(\"\", 9)", 9, Integer.getInteger("", 9).intValue());
            assertEquals("object default", Integer.valueOf(11),
                    Integer.getInteger("jbr.selftest.integer.missing", Integer.valueOf(11)));
        } finally {
            System.clearProperty(key);
        }
    }

    // ------------------------------------------------------- Java 8 statics

    public void testJava8HashCode() {
        assertEquals("hashCode(42)", 42, Integer.hashCode(42));
        assertEquals("hashCode(MIN_VALUE)", Integer.MIN_VALUE, Integer.hashCode(Integer.MIN_VALUE));
        assertEquals("hashCode(int) matches instance", new Integer(-7).hashCode(),
                Integer.hashCode(-7));
    }

    public void testJava8Sum() {
        assertEquals("sum(2,3)", 5, Integer.sum(2, 3));
        assertEquals("sum(-2,2)", 0, Integer.sum(-2, 2));
        assertEquals("sum wraps on overflow", Integer.MIN_VALUE, Integer.sum(Integer.MAX_VALUE, 1));
    }

    public void testJava8Max() {
        assertEquals("max(2,3)", 3, Integer.max(2, 3));
        assertEquals("max(3,2)", 3, Integer.max(3, 2));
        assertEquals("max(3,3)", 3, Integer.max(3, 3));
        assertEquals("max(MIN,MAX)", Integer.MAX_VALUE, Integer.max(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals("max(-5,-9)", -5, Integer.max(-5, -9));
    }

    public void testJava8Min() {
        assertEquals("min(2,3)", 2, Integer.min(2, 3));
        assertEquals("min(3,2)", 2, Integer.min(3, 2));
        assertEquals("min(3,3)", 3, Integer.min(3, 3));
        assertEquals("min(MIN,MAX)", Integer.MIN_VALUE, Integer.min(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals("min(-5,-9)", -9, Integer.min(-5, -9));
    }
}
