package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class LangNumbersLongTests {

    public void testConstants() {
        assertEquals("MAX_VALUE", 0x7FFFFFFFFFFFFFFFL, Long.MAX_VALUE);
        assertEquals("MIN_VALUE", 0x8000000000000000L, Long.MIN_VALUE);
    }

    public void testTypeAndSize() {
        assertEquals("SIZE", 64, Long.SIZE);
        assertEquals("TYPE", long.class, Long.TYPE);
    }

    public void testConstructorFromLong() {
        assertEquals("new Long(42).longValue", 42L, new Long(42L).longValue());
        assertEquals("new Long(-1).longValue", -1L, new Long(-1L).longValue());
    }

    public void testConstructorFromString() {
        assertEquals("new Long(\"-123\")", -123L, new Long("-123").longValue());
        assertEquals("new Long(\"+7\")", 7L, new Long("+7").longValue());
    }

    public void testConstructorFromStringThrows() {
        assertThrows("new Long(\"abc\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable { new Long("abc"); }
        });
    }

    public void testValueOfCachesGuaranteedRange() {
        assertSame("valueOf(0)", Long.valueOf(0L), Long.valueOf(0L));
        assertSame("valueOf(-128)", Long.valueOf(-128L), Long.valueOf(-128L));
        assertSame("valueOf(127)", Long.valueOf(127L), Long.valueOf(127L));
    }

    public void testValueOfOutsideCacheEquals() {
        assertEquals("valueOf(1000)", Long.valueOf(1000L), new Long(1000L));
        assertEquals("valueOf(MAX)", Long.MAX_VALUE, Long.valueOf(Long.MAX_VALUE).longValue());
    }

    public void testValueOfString() {
        assertEquals("valueOf(\"123\")", 123L, Long.valueOf("123").longValue());
        assertEquals("valueOf(MIN)", Long.MIN_VALUE, Long.valueOf("-9223372036854775808").longValue());
    }

    public void testValueOfStringRadix() {
        assertEquals("valueOf(\"ff\",16)", 255L, Long.valueOf("ff", 16).longValue());
        assertEquals("valueOf(\"-10\",16)", -16L, Long.valueOf("-10", 16).longValue());
    }

    public void testEquals() {
        assertTrue("equal values", Long.valueOf(5L).equals(Long.valueOf(5L)));
        Long x = Long.valueOf(5L);
        assertTrue("same object", x.equals(x));
    }

    public void testEqualsRejectsOtherTypes() {
        assertFalse("Integer", Long.valueOf(5L).equals(Integer.valueOf(5)));
        assertFalse("null", Long.valueOf(5L).equals(null));
        assertFalse("String", Long.valueOf(5L).equals("5"));
    }

    public void testHashCodeMatchesStatic() {
        long[] values = {0L, 1L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 0x123456789ABCDEFL};
        for (long v : values) {
            assertEquals("Long.hashCode(" + v + ")", Long.valueOf(v).hashCode(), Long.hashCode(v));
        }
    }

    public void testHashCodeKnownValues() {
        assertEquals("hashCode(-1)", 0, Long.hashCode(-1L));
        assertEquals("hashCode(0x0000000100000002)", 3, Long.hashCode(0x0000000100000002L));
    }

    public void testCompareTo() {
        assertTrue("1<2", Long.valueOf(1L).compareTo(Long.valueOf(2L)) < 0);
        assertEquals("2==2", 0, Long.valueOf(2L).compareTo(Long.valueOf(2L)));
        assertTrue("3>2", Long.valueOf(3L).compareTo(Long.valueOf(2L)) > 0);
    }

    public void testCompareToNullThrows() {
        assertThrows("compareTo(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable { Long.valueOf(1L).compareTo(null); }
        });
    }

    public void testCompare() {
        assertTrue("compare(1,2)", Long.compare(1L, 2L) < 0);
        assertEquals("compare(2,2)", 0, Long.compare(2L, 2L));
        assertTrue("compare(3,2)", Long.compare(3L, 2L) > 0);
        assertTrue("compare(MIN,MAX)", Long.compare(Long.MIN_VALUE, Long.MAX_VALUE) < 0);
        assertTrue("compare(MAX,MIN)", Long.compare(Long.MAX_VALUE, Long.MIN_VALUE) > 0);
    }

    public void testCompareUnsigned() {
        assertTrue("0 < -1 unsigned", Long.compareUnsigned(0L, -1L) < 0);
        assertTrue("-1 > 0 unsigned", Long.compareUnsigned(-1L, 0L) > 0);
        assertTrue("MIN > 0 unsigned", Long.compareUnsigned(Long.MIN_VALUE, 0L) > 0);
        assertTrue("-1 > MIN unsigned", Long.compareUnsigned(-1L, Long.MIN_VALUE) > 0);
        assertEquals("equal", 0, Long.compareUnsigned(42L, 42L));
    }

    public void testCompareUnsignedSymmetry() {
        long[][] pairs = {{0L, -1L}, {Long.MIN_VALUE, Long.MAX_VALUE}, {-2L, 2L}};
        for (long[] p : pairs) {
            int ab = Long.compareUnsigned(p[0], p[1]);
            int ba = Long.compareUnsigned(p[1], p[0]);
            assertEquals("antisymmetric", -Integer.signum(ab), Integer.signum(ba));
        }
    }

    public void testDivideUnsignedBasic() {
        assertEquals("10/3", 3L, Long.divideUnsigned(10L, 3L));
        assertEquals("0/1", 0L, Long.divideUnsigned(0L, 1L));
        assertEquals("MAX/1", Long.MAX_VALUE, Long.divideUnsigned(Long.MAX_VALUE, 1L));
    }

    public void testDivideUnsignedNegativeDividend() {
        assertEquals("-1/2", Long.MAX_VALUE, Long.divideUnsigned(-1L, 2L));
        assertEquals("-2/2", Long.MAX_VALUE, Long.divideUnsigned(-2L, 2L));
        assertEquals("MIN/2", 4611686018427387904L, Long.divideUnsigned(Long.MIN_VALUE, 2L));
        assertEquals("-1/1", -1L, Long.divideUnsigned(-1L, 1L));
    }

    public void testDivideUnsignedNegativeDivisor() {
        assertEquals("-1/-1", 1L, Long.divideUnsigned(-1L, -1L));
        assertEquals("MIN/-1", 0L, Long.divideUnsigned(Long.MIN_VALUE, -1L));
        assertEquals("0/-1", 0L, Long.divideUnsigned(0L, -1L));
        assertEquals("-1/MIN", 1L, Long.divideUnsigned(-1L, Long.MIN_VALUE));
    }

    public void testDivideUnsignedByZeroThrows() {
        assertThrows("divideUnsigned(1,0)", ArithmeticException.class, new Block() {
            public void run() throws Throwable { Long.divideUnsigned(1L, 0L); }
        });
    }

    public void testRemainderUnsignedBasic() {
        assertEquals("10%3", 1L, Long.remainderUnsigned(10L, 3L));
        assertEquals("0%5", 0L, Long.remainderUnsigned(0L, 5L));
        assertEquals("MAX%2", 1L, Long.remainderUnsigned(Long.MAX_VALUE, 2L));
    }

    public void testRemainderUnsignedNegative() {
        assertEquals("-1%2", 1L, Long.remainderUnsigned(-1L, 2L));
        assertEquals("-2%2", 0L, Long.remainderUnsigned(-2L, 2L));
        assertEquals("MIN%2", 0L, Long.remainderUnsigned(Long.MIN_VALUE, 2L));
        assertEquals("-1%-1", 0L, Long.remainderUnsigned(-1L, -1L));
        assertEquals("MIN%-1", Long.MIN_VALUE, Long.remainderUnsigned(Long.MIN_VALUE, -1L));
    }

    public void testRemainderUnsignedByZeroThrows() {
        assertThrows("remainderUnsigned(1,0)", ArithmeticException.class, new Block() {
            public void run() throws Throwable { Long.remainderUnsigned(1L, 0L); }
        });
    }

    public void testToUnsignedStringDecimal() {
        assertEquals("0", "0", Long.toUnsignedString(0L));
        assertEquals("42", "42", Long.toUnsignedString(42L));
        assertEquals("-1", "18446744073709551615", Long.toUnsignedString(-1L));
        assertEquals("MIN", "9223372036854775808", Long.toUnsignedString(Long.MIN_VALUE));
        assertEquals("MAX", "9223372036854775807", Long.toUnsignedString(Long.MAX_VALUE));
    }

    public void testToUnsignedStringRadix() {
        assertEquals("-1 hex", "ffffffffffffffff", Long.toUnsignedString(-1L, 16));
        assertEquals("MIN hex", "8000000000000000", Long.toUnsignedString(Long.MIN_VALUE, 16));
        assertEquals("255 hex", "ff", Long.toUnsignedString(255L, 16));
        assertTrue("binary all ones", Long.toUnsignedString(-1L, 2).matches("1{64}"));
    }

    public void testToUnsignedStringZero() {
        assertEquals("0 hex", "0", Long.toUnsignedString(0L, 16));
        assertEquals("0 binary", "0", Long.toUnsignedString(0L, 2));
    }

    public void testParseUnsignedLongDecimal() {
        assertEquals("0", 0L, Long.parseUnsignedLong("0"));
        assertEquals("42", 42L, Long.parseUnsignedLong("42"));
        assertEquals("MAX", Long.MAX_VALUE, Long.parseUnsignedLong("9223372036854775807"));
    }

    public void testParseUnsignedLongExtremes() {
        assertEquals("-1", -1L, Long.parseUnsignedLong("18446744073709551615"));
        assertEquals("MIN", Long.MIN_VALUE, Long.parseUnsignedLong("9223372036854775808"));
    }

    public void testParseUnsignedLongRadix() {
        assertEquals("ff", 255L, Long.parseUnsignedLong("ff", 16));
        assertEquals("max hex", -1L, Long.parseUnsignedLong("ffffffffffffffff", 16));
        assertEquals("MIN hex", Long.MIN_VALUE, Long.parseUnsignedLong("8000000000000000", 16));
    }

    public void testParseUnsignedLongPlusSign() {
        assertEquals("+42", 42L, Long.parseUnsignedLong("+42"));
        assertEquals("+0", 0L, Long.parseUnsignedLong("+0"));
    }

    public void testParseUnsignedLongRoundTrip() {
        long[] values = {0L, 1L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 42L, -42L, Long.MIN_VALUE + 1};
        for (long v : values) {
            assertEquals("round trip " + v, v, Long.parseUnsignedLong(Long.toUnsignedString(v)));
        }
    }

    public void testParseUnsignedLongRejectsNull() {
        assertThrows("parseUnsignedLong(null)", NumberFormatException.class, new Block() {
            public void run() throws Throwable { callRuntime("parseUnsignedLong", new Class<?>[]{String.class}, (Object) null); }
        });
        assertThrows("parseUnsignedLong(null,10)", NumberFormatException.class, new Block() {
            public void run() throws Throwable { callRuntime("parseUnsignedLong", new Class<?>[]{String.class, int.class}, null, 10); }
        });
    }

    public void testParseUnsignedLongRejectsEmpty() {
        assertThrows("empty", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong(""); }
        });
    }

    public void testParseUnsignedLongRejectsMinus() {
        assertThrows("-1", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong("-1"); }
        });
        assertThrows("-0", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong("-0"); }
        });
    }

    public void testParseUnsignedLongRejectsTooLarge() {
        assertThrows("2^64", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong("18446744073709551616"); }
        });
        assertThrows("many digits", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong("9999999999999999999999999999999999999999"); }
        });
    }

    public void testParseUnsignedLongRejectsInvalidRadix() {
        assertThrows("radix 1", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong("10", 1); }
        });
        assertThrows("radix 37", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseUnsignedLong("10", 37); }
        });
    }

    public void testParseLongBasic() {
        assertEquals("0", 0L, Long.parseLong("0"));
        assertEquals("123", 123L, Long.parseLong("123"));
        assertEquals("-123", -123L, Long.parseLong("-123"));
    }

    public void testParseLongSigns() {
        assertEquals("-0", 0L, Long.parseLong("-0"));
        assertEquals("+0", 0L, Long.parseLong("+0"));
        assertEquals("+42", 42L, Long.parseLong("+42"));
    }

    public void testParseLongRadix() {
        assertEquals("ff", 255L, Long.parseLong("ff", 16));
        assertEquals("-ff", -255L, Long.parseLong("-ff", 16));
        assertEquals("0", 0L, Long.parseLong("0", 10));
    }

    public void testParseLongExtremes() {
        assertEquals("MAX", Long.MAX_VALUE, Long.parseLong("9223372036854775807"));
        assertEquals("MIN", Long.MIN_VALUE, Long.parseLong("-9223372036854775808"));
    }

    public void testParseLongOverflowThrows() {
        assertThrows("MAX+1", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong("9223372036854775808"); }
        });
        assertThrows("MIN-1", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong("-9223372036854775809"); }
        });
    }

    public void testParseLongInvalidThrows() {
        assertThrows("abc", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong("abc"); }
        });
        assertThrows("12x", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong("12x"); }
        });
        assertThrows("empty", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong(""); }
        });
    }

    public void testParseLongNullThrows() {
        assertThrows("null", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong(null); }
        });
    }

    public void testParseLongInvalidRadixThrows() {
        assertThrows("radix 1", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong("10", 1); }
        });
        assertThrows("radix 37", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.parseLong("10", 37); }
        });
    }

    public void testToStringDecimal() {
        assertEquals("0", "0", Long.toString(0L));
        assertEquals("-1", "-1", Long.toString(-1L));
        assertEquals("MIN", "-9223372036854775808", Long.toString(Long.MIN_VALUE));
        assertEquals("MAX", "9223372036854775807", Long.toString(Long.MAX_VALUE));
    }

    public void testToStringRadix() {
        assertEquals("255 hex", "ff", Long.toString(255L, 16));
        assertEquals("-255 hex", "-ff", Long.toString(-255L, 16));
        assertEquals("8 octal", "10", Long.toString(8L, 8));
        assertEquals("0 binary", "0", Long.toString(0L, 2));
    }

    public void testToStringInvalidRadixFallsBackToTen() {
        assertEquals("radix 1", "123", Long.toString(123L, 1));
        assertEquals("radix 37", "255", Long.toString(255L, 37));
    }

    public void testToHexString() {
        assertEquals("0", "0", Long.toHexString(0L));
        assertEquals("255", "ff", Long.toHexString(255L));
        assertEquals("-1", "ffffffffffffffff", Long.toHexString(-1L));
        assertEquals("MIN", "8000000000000000", Long.toHexString(Long.MIN_VALUE));
    }

    public void testToBinaryString() {
        assertEquals("0", "0", Long.toBinaryString(0L));
        assertEquals("1", "1", Long.toBinaryString(1L));
        assertTrue("-1 all ones", Long.toBinaryString(-1L).matches("1{64}"));
        String min = Long.toBinaryString(Long.MIN_VALUE);
        assertEquals("MIN length", 64, min.length());
        assertEquals("MIN first", '1', min.charAt(0));
        assertTrue("MIN rest", min.substring(1).matches("0{63}"));
    }

    public void testToOctalString() {
        assertEquals("0", "0", Long.toOctalString(0L));
        assertEquals("8", "10", Long.toOctalString(8L));
        assertEquals("64", "100", Long.toOctalString(64L));
        String max = Long.toOctalString(-1L);
        assertEquals("length", 22, max.length());
        assertEquals("first", '1', max.charAt(0));
        assertTrue("rest", max.substring(1).matches("7{21}"));
    }

    public void testDecodeDecimal() {
        assertEquals("123", 123L, Long.decode("123").longValue());
        assertEquals("-123", -123L, Long.decode("-123").longValue());
        assertEquals("+123", 123L, Long.decode("+123").longValue());
        assertEquals("0", 0L, Long.decode("0").longValue());
    }

    public void testDecodeHex() {
        assertEquals("0x1f", 31L, Long.decode("0x1f").longValue());
        assertEquals("#1f", 31L, Long.decode("#1f").longValue());
        assertEquals("-0x10", -16L, Long.decode("-0x10").longValue());
        assertEquals("0XFF", 255L, Long.decode("0XFF").longValue());
    }

    public void testDecodeOctal() {
        assertEquals("010", 8L, Long.decode("010").longValue());
        assertEquals("-010", -8L, Long.decode("-010").longValue());
    }

    public void testDecodeInvalidThrows() {
        assertThrows("empty", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.decode(""); }
        });
        assertThrows("-", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.decode("-"); }
        });
        assertThrows("0x", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.decode("0x"); }
        });
        assertThrows("abc", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.decode("abc"); }
        });
        assertThrows("0xGG", NumberFormatException.class, new Block() {
            public void run() throws Throwable { Long.decode("0xGG"); }
        });
    }

    public void testHighestOneBit() {
        assertEquals("0", 0L, Long.highestOneBit(0L));
        assertEquals("1", 1L, Long.highestOneBit(1L));
        assertEquals("12", 8L, Long.highestOneBit(12L));
        assertEquals("-1", Long.MIN_VALUE, Long.highestOneBit(-1L));
        assertEquals("MIN", Long.MIN_VALUE, Long.highestOneBit(Long.MIN_VALUE));
        assertEquals("MAX", 1L << 62, Long.highestOneBit(Long.MAX_VALUE));
    }

    public void testLowestOneBit() {
        assertEquals("0", 0L, Long.lowestOneBit(0L));
        assertEquals("1", 1L, Long.lowestOneBit(1L));
        assertEquals("12", 4L, Long.lowestOneBit(12L));
        assertEquals("MIN", Long.MIN_VALUE, Long.lowestOneBit(Long.MIN_VALUE));
        assertEquals("-1", 1L, Long.lowestOneBit(-1L));
    }

    public void testNumberOfLeadingZeros() {
        assertEquals("0", 64, Long.numberOfLeadingZeros(0L));
        assertEquals("1", 63, Long.numberOfLeadingZeros(1L));
        assertEquals("-1", 0, Long.numberOfLeadingZeros(-1L));
        assertEquals("MIN", 0, Long.numberOfLeadingZeros(Long.MIN_VALUE));
        assertEquals("MAX", 1, Long.numberOfLeadingZeros(Long.MAX_VALUE));
        assertEquals("low 32 bits", 32, Long.numberOfLeadingZeros(0x00000000FFFFFFFFL));
    }

    public void testNumberOfTrailingZeros() {
        assertEquals("0", 64, Long.numberOfTrailingZeros(0L));
        assertEquals("1", 0, Long.numberOfTrailingZeros(1L));
        assertEquals("2", 1, Long.numberOfTrailingZeros(2L));
        assertEquals("MIN", 63, Long.numberOfTrailingZeros(Long.MIN_VALUE));
        assertEquals("-1", 0, Long.numberOfTrailingZeros(-1L));
        assertEquals("high 32 bits", 32, Long.numberOfTrailingZeros(0xFFFFFFFF00000000L));
    }

    public void testBitCount() {
        assertEquals("0", 0, Long.bitCount(0L));
        assertEquals("1", 1, Long.bitCount(1L));
        assertEquals("-1", 64, Long.bitCount(-1L));
        assertEquals("MIN", 1, Long.bitCount(Long.MIN_VALUE));
        assertEquals("MAX", 63, Long.bitCount(Long.MAX_VALUE));
        assertEquals("0x55..", 32, Long.bitCount(0x5555555555555555L));
        assertEquals("0xAA..", 32, Long.bitCount(0xAAAAAAAAAAAAAAAAL));
    }

    public void testRotateLeft() {
        assertEquals("1,1", 2L, Long.rotateLeft(1L, 1));
        assertEquals("1,64", 1L, Long.rotateLeft(1L, 64));
        assertEquals("MIN,1", 1L, Long.rotateLeft(Long.MIN_VALUE, 1));
        assertEquals("-1,13", -1L, Long.rotateLeft(-1L, 13));
        assertEquals("0,5", 0L, Long.rotateLeft(0L, 5));
    }

    public void testRotateRight() {
        assertEquals("2,1", 1L, Long.rotateRight(2L, 1));
        assertEquals("1,64", 1L, Long.rotateRight(1L, 64));
        assertEquals("1,1", Long.MIN_VALUE, Long.rotateRight(1L, 1));
        assertEquals("-1,13", -1L, Long.rotateRight(-1L, 13));
    }

    public void testReverse() {
        assertEquals("0", 0L, Long.reverse(0L));
        assertEquals("1", Long.MIN_VALUE, Long.reverse(1L));
        assertEquals("MIN", 1L, Long.reverse(Long.MIN_VALUE));
        assertEquals("-1", -1L, Long.reverse(-1L));
        long x = 0x0123456789ABCDEFL;
        assertEquals("round trip", x, Long.reverse(Long.reverse(x)));
    }

    public void testReverseBytes() {
        assertEquals("0", 0L, Long.reverseBytes(0L));
        assertEquals("0x0102030405060708", 0x0807060504030201L, Long.reverseBytes(0x0102030405060708L));
        assertEquals("-1", -1L, Long.reverseBytes(-1L));
        long x = 0x0123456789ABCDEFL;
        assertEquals("round trip", x, Long.reverseBytes(Long.reverseBytes(x)));
    }

    public void testSignum() {
        assertEquals("-5", -1, Long.signum(-5L));
        assertEquals("0", 0, Long.signum(0L));
        assertEquals("5", 1, Long.signum(5L));
        assertEquals("MIN", -1, Long.signum(Long.MIN_VALUE));
        assertEquals("MAX", 1, Long.signum(Long.MAX_VALUE));
    }


    public void testFloatingValues() {
        assertEquals("doubleValue", 42.0, Long.valueOf(42L).doubleValue(), 0.0);
        assertEquals("floatValue", 42.0f, Long.valueOf(42L).floatValue(), 0.0);
        assertEquals("negative double", -1.0, Long.valueOf(-1L).doubleValue(), 0.0);
        assertEquals("longValue", 42L, Long.valueOf(42L).longValue());
    }

    public void testSum() {
        assertEquals("sum(1,2)", 3L, Long.sum(1L, 2L));
        assertEquals("sum(-1,1)", 0L, Long.sum(-1L, 1L));
        assertEquals("sum(0,0)", 0L, Long.sum(0L, 0L));
    }

    public void testSumOverflowWraps() {
        assertEquals("MAX+1", Long.MIN_VALUE, Long.sum(Long.MAX_VALUE, 1L));
        assertEquals("MIN-1", Long.MAX_VALUE, Long.sum(Long.MIN_VALUE, -1L));
    }

    public void testMax() {
        assertEquals("max(1,2)", 2L, Long.max(1L, 2L));
        assertEquals("max(-1,0)", 0L, Long.max(-1L, 0L));
        assertEquals("max(5,5)", 5L, Long.max(5L, 5L));
        assertEquals("max(MIN,MAX)", Long.MAX_VALUE, Long.max(Long.MIN_VALUE, Long.MAX_VALUE));
    }

    public void testMin() {
        assertEquals("min(1,2)", 1L, Long.min(1L, 2L));
        assertEquals("min(-1,0)", -1L, Long.min(-1L, 0L));
        assertEquals("min(5,5)", 5L, Long.min(5L, 5L));
        assertEquals("min(MIN,MAX)", Long.MIN_VALUE, Long.min(Long.MIN_VALUE, Long.MAX_VALUE));
    }

    public void testGetLongNullAndEmpty() {
        assertNull("null", Long.getLong(null));
        assertNull("empty", Long.getLong(""));
    }

    public void testGetLongMissing() {
        assertNull("missing", Long.getLong("jbr.selftest.long.missing"));
    }

    public void testGetLongPropertyValue() {
        String key = "jbr.selftest.long.value";
        try {
            System.setProperty(key, "123");
            assertEquals("decimal", Long.valueOf(123L), Long.getLong(key));
            assertEquals("decimal default", Long.valueOf(123L), Long.getLong(key, 7L));
            assertEquals("decimal object default", Long.valueOf(123L), Long.getLong(key, Long.valueOf(7L)));
            System.setProperty(key, "0x10");
            assertEquals("hex decode", Long.valueOf(16L), Long.getLong(key));
        } finally {
            System.clearProperty(key);
        }
    }

    public void testGetLongInvalidProperty() {
        String key = "jbr.selftest.long.invalid";
        try {
            System.setProperty(key, "abc");
            assertNull("invalid", Long.getLong(key));
            assertEquals("invalid default", Long.valueOf(7L), Long.getLong(key, 7L));
            assertEquals("invalid object default", Long.valueOf(7L), Long.getLong(key, Long.valueOf(7L)));
        } finally {
            System.clearProperty(key);
        }
    }

    public void testGetLongDefaults() {
        assertEquals("null default", Long.valueOf(5L), Long.getLong(null, 5L));
        assertEquals("missing default", Long.valueOf(5L), Long.getLong("jbr.selftest.long.missing", 5L));
        assertNull("null object default", Long.getLong(null, (Long) null));
    }

    /** Calls Long.name through reflection: D8 would otherwise backport parseUnsigned* into the test jar (without the null check of the real method). */
    private static Object callRuntime(String name, Class<?>[] types, Object... args) throws Throwable {
        try {
            return Long.class.getMethod(name, types).invoke(null, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
