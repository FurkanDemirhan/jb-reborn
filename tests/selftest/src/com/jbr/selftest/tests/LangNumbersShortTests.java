package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Android 10 behaviour of java.lang.Short, including the Java 8 statics the ROM backports
 * (hashCode(short), toUnsignedInt, toUnsignedLong).
 */
public class LangNumbersShortTests {

    // --- constants ---

    public void testMaxValue() {
        assertEquals("Short.MAX_VALUE", 32767L, (long) Short.MAX_VALUE);
    }

    public void testMinValue() {
        assertEquals("Short.MIN_VALUE", -32768L, (long) Short.MIN_VALUE);
    }

    public void testSize() {
        assertEquals("Short.SIZE", 16L, (long) Short.SIZE);
    }

    public void testType() {
        assertSame("Short.TYPE is short.class", short.class, Short.TYPE);
        assertEquals("Short.TYPE name", "short", Short.TYPE.getName());
    }

    public void testConstantsWrapAround() {
        assertEquals("MAX_VALUE + 1 wraps", (long) Short.MIN_VALUE, (long) (short) (Short.MAX_VALUE + 1));
        assertEquals("MIN_VALUE - 1 wraps", (long) Short.MAX_VALUE, (long) (short) (Short.MIN_VALUE - 1));
    }

    // --- constructors ---

    public void testConstructorFromShort() {
        Short s = new Short((short) 4321);
        assertEquals("new Short(short).shortValue", 4321L, (long) s.shortValue());
    }

    public void testConstructorFromString() {
        assertEquals("new Short(\"-32768\")", -32768L, (long) new Short("-32768").shortValue());
        assertEquals("new Short(\"0\")", 0L, (long) new Short("0").shortValue());
    }

    public void testConstructorFromStringInvalid() {
        assertThrows("new Short(\"abc\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                new Short("abc");
            }
        });
    }

    public void testConstructorFromStringOutOfRange() {
        assertThrows("new Short(\"32768\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                new Short("32768");
            }
        });
    }

    // --- Number conversions ---

    public void testByteValueTruncates() {
        assertEquals("byteValue of 300", 44L, (long) new Short((short) 300).byteValue());
        assertEquals("byteValue of -1", -1L, (long) new Short((short) -1).byteValue());
    }

    public void testShortValue() {
        assertEquals("shortValue", -1234L, (long) new Short((short) -1234).shortValue());
    }

    public void testIntValue() {
        assertEquals("intValue", -1234L, (long) new Short((short) -1234).intValue());
    }

    public void testLongValue() {
        assertEquals("longValue", 32767L, new Short(Short.MAX_VALUE).longValue());
    }

    public void testFloatValue() {
        assertTrue("floatValue is exact", new Short((short) -1234).floatValue() == -1234.0f);
    }

    public void testDoubleValue() {
        assertTrue("doubleValue is exact", new Short((short) -1234).doubleValue() == -1234.0);
    }

    public void testNumberPolymorphism() {
        Number n = Short.valueOf((short) -7);
        assertEquals("Number.intValue", -7L, (long) n.intValue());
        assertEquals("Number.longValue", -7L, n.longValue());
        assertEquals("Number.shortValue", -7L, (long) n.shortValue());
        assertEquals("Number.byteValue", -7L, (long) n.byteValue());
        assertTrue("Number.floatValue", n.floatValue() == -7.0f);
        assertTrue("Number.doubleValue", n.doubleValue() == -7.0);
    }

    // --- comparison ---

    public void testCompareToLess() {
        assertTrue("compareTo less", Short.valueOf((short) 3).compareTo(Short.valueOf((short) 7)) < 0);
    }

    public void testCompareToEqual() {
        assertEquals("compareTo equal", 0L, (long) Short.valueOf((short) 7).compareTo(Short.valueOf((short) 7)));
    }

    public void testCompareToGreater() {
        assertTrue("compareTo greater", Short.valueOf((short) -3).compareTo(Short.valueOf((short) -7)) > 0);
    }

    public void testCompareStatic() {
        assertTrue("compare(1,2) < 0", Short.compare((short) 1, (short) 2) < 0);
        assertTrue("compare(2,1) > 0", Short.compare((short) 2, (short) 1) > 0);
        assertEquals("compare(2,2)", 0L, (long) Short.compare((short) 2, (short) 2));
    }

    public void testCompareSignSymmetry() {
        short[][] pairs = {{0, 1}, {-1, 1}, {Short.MIN_VALUE, Short.MAX_VALUE}, {-5, -6}};
        for (int i = 0; i < pairs.length; i++) {
            short a = pairs[i][0];
            short b = pairs[i][1];
            assertEquals("compare symmetry " + a + "," + b,
                    (long) Integer.signum(Short.compare(a, b)),
                    (long) -Integer.signum(Short.compare(b, a)));
        }
    }

    public void testCompareToConsistentWithEquals() {
        Short a = Short.valueOf((short) 123);
        Short b = Short.valueOf((short) 123);
        assertTrue("equals implies compareTo == 0", a.equals(b) && a.compareTo(b) == 0);
    }

    public void testComparableInterface() {
        Comparable<Short> c = Short.valueOf((short) 5);
        assertTrue("Comparable<Short>.compareTo", c.compareTo(Short.valueOf((short) 9)) < 0);
    }

    // --- equals / hashCode ---

    public void testEqualsSameValue() {
        assertTrue("equals same value", new Short((short) 5).equals(new Short((short) 5)));
    }

    public void testEqualsDifferentValue() {
        assertFalse("equals different value", new Short((short) 5).equals(new Short((short) 6)));
    }

    public void testEqualsNullOrOtherType() {
        Short s = Short.valueOf((short) 1);
        assertFalse("equals(null)", s.equals(null));
        assertFalse("equals(Integer)", s.equals((Object) Integer.valueOf(1)));
    }

    public void testEqualsReflexive() {
        Short s = Short.valueOf((short) -3);
        assertTrue("equals reflexive", s.equals(s));
    }

    public void testHashCodeInstance() {
        assertEquals("hashCode of -5", -5L, (long) new Short((short) -5).hashCode());
        assertEquals("hashCode of MAX_VALUE", 32767L, (long) Short.valueOf(Short.MAX_VALUE).hashCode());
    }

    public void testHashCodeStatic() {
        assertEquals("Short.hashCode(0)", 0L, (long) Short.hashCode((short) 0));
        assertEquals("Short.hashCode(5)", 5L, (long) Short.hashCode((short) 5));
        assertEquals("Short.hashCode(-1)", -1L, (long) Short.hashCode((short) -1));
        assertEquals("Short.hashCode(MIN_VALUE)", -32768L, (long) Short.hashCode(Short.MIN_VALUE));
    }

    public void testHashCodeStaticCompatibleWithInstance() {
        short[] values = {Short.MIN_VALUE, -128, -1, 0, 1, 127, Short.MAX_VALUE};
        for (int i = 0; i < values.length; i++) {
            assertEquals("static hashCode compatible " + values[i],
                    (long) Short.valueOf(values[i]).hashCode(), (long) Short.hashCode(values[i]));
        }
    }

    public void testHashCodeContractForEqualObjects() {
        Short a = new Short((short) 777);
        Short b = Short.valueOf("777");
        assertTrue("equal objects", a.equals(b));
        assertEquals("equal objects share hashCode", (long) a.hashCode(), (long) b.hashCode());
    }

    // --- parseShort ---

    public void testParseShortDecimal() {
        assertEquals("parseShort(\"12345\")", 12345L, (long) Short.parseShort("12345"));
    }

    public void testParseShortNegative() {
        assertEquals("parseShort(\"-32768\")", -32768L, (long) Short.parseShort("-32768"));
    }

    public void testParseShortPlusSign() {
        assertEquals("parseShort(\"+42\")", 42L, (long) Short.parseShort("+42"));
    }

    public void testParseShortRadix16() {
        assertEquals("parseShort(\"7fff\",16)", 32767L, (long) Short.parseShort("7fff", 16));
        assertEquals("parseShort(\"-8000\",16)", -32768L, (long) Short.parseShort("-8000", 16));
    }

    public void testParseShortRadix2() {
        assertEquals("parseShort(\"1010\",2)", 10L, (long) Short.parseShort("1010", 2));
    }

    public void testParseShortAllRadicesRoundTrip() {
        for (int radix = Character.MIN_RADIX; radix <= Character.MAX_RADIX; radix++) {
            String positive = Integer.toString(1234, radix);
            assertEquals("round trip radix " + radix, 1234L, (long) Short.parseShort(positive, radix));
            String negative = Integer.toString(-1234, radix);
            assertEquals("negative round trip radix " + radix, -1234L, (long) Short.parseShort(negative, radix));
        }
    }

    public void testParseShortOutOfRange() {
        assertThrows("parseShort(\"32768\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.parseShort("32768");
            }
        });
    }

    public void testParseShortNegativeOutOfRange() {
        assertThrows("parseShort(\"-32769\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.parseShort("-32769");
            }
        });
    }

    public void testParseShortInvalidString() {
        assertThrows("parseShort(\"abc\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.parseShort("abc");
            }
        });
    }

    public void testParseShortEmpty() {
        assertThrows("parseShort(\"\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.parseShort("");
            }
        });
    }

    public void testParseShortInvalidRadix() {
        assertThrows("parseShort(\"1\", 1)", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.parseShort("1", 1);
            }
        });
        assertThrows("parseShort(\"1\", 37)", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.parseShort("1", 37);
            }
        });
    }

    // --- decode ---

    public void testDecodeDecimal() {
        assertEquals("decode(\"12345\")", Short.valueOf((short) 12345), Short.decode("12345"));
    }

    public void testDecodeHexPrefix() {
        assertEquals("decode(\"0x7fff\")", Short.valueOf((short) 32767), Short.decode("0x7fff"));
    }

    public void testDecodeHashPrefix() {
        assertEquals("decode(\"#10\")", Short.valueOf((short) 16), Short.decode("#10"));
    }

    public void testDecodeOctal() {
        assertEquals("decode(\"0777\")", Short.valueOf((short) 511), Short.decode("0777"));
    }

    public void testDecodeNegativeHex() {
        assertEquals("decode(\"-0x10\")", Short.valueOf((short) -16), Short.decode("-0x10"));
    }

    public void testDecodeOutOfRange() {
        assertThrows("decode(\"32768\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.decode("32768");
            }
        });
    }

    public void testDecodeInvalid() {
        assertThrows("decode(\"0xGG\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.decode("0xGG");
            }
        });
    }

    // --- toString ---

    public void testToStringInstance() {
        assertEquals("toString instance", "123", new Short((short) 123).toString());
        assertEquals("toString MIN_VALUE", "-32768", Short.valueOf(Short.MIN_VALUE).toString());
    }

    public void testToStringStatic() {
        assertEquals("toString(short) zero", "0", Short.toString((short) 0));
        assertEquals("toString(short) negative", "-1", Short.toString((short) -1));
        assertEquals("toString(short) max", "32767", Short.toString(Short.MAX_VALUE));
    }

    public void testToStringRoundTrip() {
        short[] values = {Short.MIN_VALUE, -1000, -1, 0, 1, 1000, Short.MAX_VALUE};
        for (int i = 0; i < values.length; i++) {
            assertEquals("toString/parseShort round trip " + values[i],
                    (long) values[i], (long) Short.parseShort(Short.toString(values[i])));
        }
    }

    // --- valueOf ---

    public void testValueOfShortCacheBoundaries() {
        assertSame("valueOf(-128) cached", Short.valueOf((short) -128), Short.valueOf((short) -128));
        assertSame("valueOf(0) cached", Short.valueOf((short) 0), Short.valueOf((short) 0));
        assertSame("valueOf(127) cached", Short.valueOf((short) 127), Short.valueOf((short) 127));
    }

    public void testValueOfShortNotCached() throws Exception {
        // reflection: D8 folds direct Short.valueOf(constant) calls of this test jar into one shared instance
        java.lang.reflect.Method vo = Short.class.getMethod("valueOf", short.class);
        assertFalse("valueOf(128) not cached", vo.invoke(null, (short) 128) == vo.invoke(null, (short) 128));
        assertFalse("valueOf(-129) not cached", vo.invoke(null, (short) -129) == vo.invoke(null, (short) -129));
        assertEquals("valueOf(128) equal value", new Short((short) 128), Short.valueOf((short) 128));
    }

    public void testValueOfString() {
        assertEquals("valueOf(\"42\")", 42L, (long) Short.valueOf("42").shortValue());
        assertEquals("valueOf(\"-32768\")", -32768L, (long) Short.valueOf("-32768").shortValue());
    }

    public void testValueOfStringRadix() {
        assertEquals("valueOf(\"ff\",16)", 255L, (long) Short.valueOf("ff", 16).shortValue());
        assertEquals("valueOf(\"-8000\",16)", -32768L, (long) Short.valueOf("-8000", 16).shortValue());
    }

    public void testValueOfStringInvalid() {
        assertThrows("valueOf(\"abc\")", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                Short.valueOf("abc");
            }
        });
    }

    // --- reverseBytes ---

    public void testReverseBytesKnown() {
        assertEquals("reverseBytes(0x1234)", (long) (short) 0x3412, (long) Short.reverseBytes((short) 0x1234));
        assertEquals("reverseBytes(0x0102)", (long) (short) 0x0201, (long) Short.reverseBytes((short) 0x0102));
    }

    public void testReverseBytesInvolution() {
        short[] values = {0, 1, -1, 0x1234, Short.MIN_VALUE, Short.MAX_VALUE};
        for (int i = 0; i < values.length; i++) {
            assertEquals("reverseBytes twice " + values[i],
                    (long) values[i], (long) Short.reverseBytes(Short.reverseBytes(values[i])));
        }
    }

    public void testReverseBytesZeroAndMin() {
        assertEquals("reverseBytes(0)", 0L, (long) Short.reverseBytes((short) 0));
        assertEquals("reverseBytes(MIN_VALUE)", 128L, (long) Short.reverseBytes(Short.MIN_VALUE));
    }

    // --- unsigned (Java 8) ---

    public void testToUnsignedInt() {
        assertEquals("toUnsignedInt(-1)", 65535L, (long) Short.toUnsignedInt((short) -1));
        assertEquals("toUnsignedInt(MIN_VALUE)", 32768L, (long) Short.toUnsignedInt(Short.MIN_VALUE));
        assertEquals("toUnsignedInt(MAX_VALUE)", 32767L, (long) Short.toUnsignedInt(Short.MAX_VALUE));
        assertEquals("toUnsignedInt(0)", 0L, (long) Short.toUnsignedInt((short) 0));
    }

    public void testToUnsignedLong() {
        assertEquals("toUnsignedLong(-1)", 65535L, Short.toUnsignedLong((short) -1));
        assertEquals("toUnsignedLong(MIN_VALUE)", 32768L, Short.toUnsignedLong(Short.MIN_VALUE));
        assertEquals("toUnsignedLong(MAX_VALUE)", 32767L, Short.toUnsignedLong(Short.MAX_VALUE));
        assertEquals("toUnsignedLong(0)", 0L, Short.toUnsignedLong((short) 0));
    }

    public void testToUnsignedRoundTrip() {
        short[] values = {Short.MIN_VALUE, -1, 0, 1, Short.MAX_VALUE};
        for (int i = 0; i < values.length; i++) {
            assertEquals("unsigned int round trip " + values[i],
                    (long) values[i], (long) (short) Short.toUnsignedInt(values[i]));
            assertEquals("unsigned long round trip " + values[i],
                    (long) values[i], (long) (short) Short.toUnsignedLong(values[i]));
        }
    }
}
