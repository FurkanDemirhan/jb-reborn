package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the Java 8 members of java.lang.Math, java.lang.Short,
 * java.lang.Byte and java.lang.Boolean, plus the Character.UnicodeBlock
 * lookup that the compat area relies on.
 */
public class LangNumbersTests2 {

    public LangNumbersTests2() {
    }

    // ------------------------------------------------------------------- Math

    public void testMathAddExactInt() {
        assertEquals("Math.addExact(1,2)", 3, Math.addExact(1, 2));
        assertEquals("Math.addExact(-1,1)", 0, Math.addExact(-1, 1));
        assertEquals("Math.addExact(MAX,0)", Integer.MAX_VALUE, Math.addExact(Integer.MAX_VALUE, 0));
        assertEquals("Math.addExact(MIN,0)", Integer.MIN_VALUE, Math.addExact(Integer.MIN_VALUE, 0));
    }

    public void testMathAddExactIntOverflow() {
        boolean threw = false;
        try {
            Math.addExact(Integer.MAX_VALUE, 1);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.addExact(MAX,1) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.addExact(Integer.MIN_VALUE, -1);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.addExact(MIN,-1) throws ArithmeticException", threw);
    }

    public void testMathAddExactLong() {
        assertEquals("Math.addExact(1L,2L)", 3L, Math.addExact(1L, 2L));
        assertEquals("Math.addExact(MAX,0)", Long.MAX_VALUE, Math.addExact(Long.MAX_VALUE, 0L));
        boolean threw = false;
        try {
            Math.addExact(Long.MAX_VALUE, 1L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.addExact(MAX,1) long throws ArithmeticException", threw);
    }

    public void testMathSubtractExact() {
        assertEquals("Math.subtractExact(5,3)", 2, Math.subtractExact(5, 3));
        assertEquals("Math.subtractExact(5L,3L)", 2L, Math.subtractExact(5L, 3L));
        assertEquals("Math.subtractExact(MIN,MIN)", 0, Math.subtractExact(Integer.MIN_VALUE, Integer.MIN_VALUE));
    }

    public void testMathSubtractExactOverflow() {
        boolean threw = false;
        try {
            Math.subtractExact(Integer.MAX_VALUE, -1);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.subtractExact(MAX,-1) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.subtractExact(Integer.MIN_VALUE, 1);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.subtractExact(MIN,1) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.subtractExact(Long.MIN_VALUE, 1L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.subtractExact(MIN,1) long throws ArithmeticException", threw);
    }

    public void testMathMultiplyExactInt() {
        assertEquals("Math.multiplyExact(2,3)", 6, Math.multiplyExact(2, 3));
        assertEquals("Math.multiplyExact(-2,3)", -6, Math.multiplyExact(-2, 3));
        assertEquals("Math.multiplyExact(MAX,1)", Integer.MAX_VALUE, Math.multiplyExact(Integer.MAX_VALUE, 1));
        assertEquals("Math.multiplyExact(MAX,0)", 0, Math.multiplyExact(Integer.MAX_VALUE, 0));
        assertEquals("Math.multiplyExact(MIN,1)", Integer.MIN_VALUE, Math.multiplyExact(Integer.MIN_VALUE, 1));
    }

    public void testMathMultiplyExactIntOverflow() {
        boolean threw = false;
        try {
            Math.multiplyExact(Integer.MAX_VALUE, 2);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.multiplyExact(MAX,2) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.multiplyExact(46341, 46341);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.multiplyExact(46341,46341) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.multiplyExact(Integer.MIN_VALUE, -1);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.multiplyExact(MIN,-1) throws ArithmeticException", threw);
    }

    public void testMathMultiplyExactLong() {
        assertEquals("Math.multiplyExact(3L,4L)", 12L, Math.multiplyExact(3L, 4L));
        assertEquals("Math.multiplyExact(MAX,1)", Long.MAX_VALUE, Math.multiplyExact(Long.MAX_VALUE, 1L));
        assertEquals("Math.multiplyExact(MIN,1)", Long.MIN_VALUE, Math.multiplyExact(Long.MIN_VALUE, 1L));
        assertEquals("Math.multiplyExact(1000000000L,1000000000L)",
                1000000000000000000L, Math.multiplyExact(1000000000L, 1000000000L));
    }

    public void testMathMultiplyExactLongOverflow() {
        boolean threw = false;
        try {
            Math.multiplyExact(Long.MAX_VALUE, 2L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.multiplyExact(MAX,2) long throws ArithmeticException", threw);
        threw = false;
        try {
            Math.multiplyExact(Long.MIN_VALUE, -1L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.multiplyExact(MIN,-1) long throws ArithmeticException", threw);
    }

    public void testMathNegateExact() {
        assertEquals("Math.negateExact(5)", -5, Math.negateExact(5));
        assertEquals("Math.negateExact(0)", 0, Math.negateExact(0));
        assertEquals("Math.negateExact(5L)", -5L, Math.negateExact(5L));
        boolean threw = false;
        try {
            Math.negateExact(Integer.MIN_VALUE);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.negateExact(MIN) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.negateExact(Long.MIN_VALUE);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.negateExact(MIN) long throws ArithmeticException", threw);
    }

    public void testMathIncrementDecrementExact() {
        assertEquals("Math.incrementExact(1)", 2, Math.incrementExact(1));
        assertEquals("Math.decrementExact(1)", 0, Math.decrementExact(1));
        assertEquals("Math.incrementExact(1L)", 2L, Math.incrementExact(1L));
        assertEquals("Math.decrementExact(1L)", 0L, Math.decrementExact(1L));
        boolean threw = false;
        try {
            Math.incrementExact(Integer.MAX_VALUE);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.incrementExact(MAX) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.decrementExact(Integer.MIN_VALUE);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.decrementExact(MIN) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.incrementExact(Long.MAX_VALUE);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.incrementExact(MAX) long throws ArithmeticException", threw);
    }

    public void testMathToIntExact() {
        assertEquals("Math.toIntExact(5)", 5, Math.toIntExact(5L));
        assertEquals("Math.toIntExact(MAX)", Integer.MAX_VALUE, Math.toIntExact((long) Integer.MAX_VALUE));
        assertEquals("Math.toIntExact(MIN)", Integer.MIN_VALUE, Math.toIntExact((long) Integer.MIN_VALUE));
    }

    public void testMathToIntExactOverflow() {
        boolean threw = false;
        try {
            Math.toIntExact(Integer.MAX_VALUE + 1L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.toIntExact(MAX+1) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.toIntExact(Integer.MIN_VALUE - 1L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.toIntExact(MIN-1) throws ArithmeticException", threw);
    }

    public void testMathFloorDivInt() {
        assertEquals("Math.floorDiv(7,3)", 2, Math.floorDiv(7, 3));
        assertEquals("Math.floorDiv(-7,3)", -3, Math.floorDiv(-7, 3));
        assertEquals("Math.floorDiv(7,-3)", -3, Math.floorDiv(7, -3));
        assertEquals("Math.floorDiv(-7,-3)", 2, Math.floorDiv(-7, -3));
        assertEquals("Math.floorDiv(6,3)", 2, Math.floorDiv(6, 3));
        assertEquals("Math.floorDiv(0,5)", 0, Math.floorDiv(0, 5));
    }

    public void testMathFloorDivLong() {
        assertEquals("Math.floorDiv(7L,3L)", 2L, Math.floorDiv(7L, 3L));
        assertEquals("Math.floorDiv(-7L,3L)", -3L, Math.floorDiv(-7L, 3L));
        assertEquals("Math.floorDiv(7L,-3L)", -3L, Math.floorDiv(7L, -3L));
        assertEquals("Math.floorDiv(-7L,-3L)", 2L, Math.floorDiv(-7L, -3L));
        assertEquals("Math.floorDiv(0L,5L)", 0L, Math.floorDiv(0L, 5L));
    }

    public void testMathFloorModInt() {
        assertEquals("Math.floorMod(7,3)", 1, Math.floorMod(7, 3));
        assertEquals("Math.floorMod(-7,3)", 2, Math.floorMod(-7, 3));
        assertEquals("Math.floorMod(7,-3)", -2, Math.floorMod(7, -3));
        assertEquals("Math.floorMod(-7,-3)", -1, Math.floorMod(-7, -3));
        assertEquals("Math.floorMod(6,3)", 0, Math.floorMod(6, 3));
    }

    public void testMathFloorModLong() {
        assertEquals("Math.floorMod(7L,3L)", 1L, Math.floorMod(7L, 3L));
        assertEquals("Math.floorMod(-7L,3L)", 2L, Math.floorMod(-7L, 3L));
        assertEquals("Math.floorMod(7L,-3L)", -2L, Math.floorMod(7L, -3L));
        assertEquals("Math.floorMod(-7L,-3L)", -1L, Math.floorMod(-7L, -3L));
        assertEquals("Math.floorMod(6L,3L)", 0L, Math.floorMod(6L, 3L));
    }

    public void testMathFloorDivOverflowMin() {
        assertEquals("Math.floorDiv(MIN,-1) overflows to MIN",
                Integer.MIN_VALUE, Math.floorDiv(Integer.MIN_VALUE, -1));
        assertEquals("Math.floorDiv(MIN,-1) long overflows to MIN",
                Long.MIN_VALUE, Math.floorDiv(Long.MIN_VALUE, -1L));
    }

    public void testMathFloorDivByZero() {
        boolean threw = false;
        try {
            Math.floorDiv(1, 0);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.floorDiv(1,0) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.floorMod(1, 0);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.floorMod(1,0) throws ArithmeticException", threw);
        threw = false;
        try {
            Math.floorDiv(1L, 0L);
        } catch (ArithmeticException expected) {
            threw = true;
        }
        assertTrue("Math.floorDiv(1L,0L) throws ArithmeticException", threw);
    }

    public void testMathNextDownDouble() {
        assertTrue("Math.nextDown(1.0) < 1.0", Math.nextDown(1.0) < 1.0);
        assertTrue("Math.nextUp(nextDown(1.0)) == 1.0", Math.nextUp(Math.nextDown(1.0)) == 1.0);
        assertTrue("Math.nextDown(+inf) == MAX_VALUE",
                Math.nextDown(Double.POSITIVE_INFINITY) == Double.MAX_VALUE);
        assertTrue("Math.nextDown(-inf) == -inf",
                Math.nextDown(Double.NEGATIVE_INFINITY) == Double.NEGATIVE_INFINITY);
        assertTrue("Math.nextDown(0.0) == -MIN_VALUE", Math.nextDown(0.0) == -Double.MIN_VALUE);
        assertTrue("Math.nextDown(NaN) is NaN", Double.isNaN(Math.nextDown(Double.NaN)));
    }

    public void testMathNextDownFloat() {
        assertTrue("Math.nextDown(1.0f) < 1.0f", Math.nextDown(1.0f) < 1.0f);
        assertTrue("Math.nextDown(+inf) == MAX_VALUE float",
                Math.nextDown(Float.POSITIVE_INFINITY) == Float.MAX_VALUE);
        assertTrue("Math.nextDown(0.0f) == -MIN_VALUE float", Math.nextDown(0.0f) == -Float.MIN_VALUE);
        assertTrue("Math.nextDown(NaN) is NaN float", Float.isNaN(Math.nextDown(Float.NaN)));
    }

    public void testMathNextUp() {
        assertTrue("Math.nextUp(1.0) > 1.0", Math.nextUp(1.0) > 1.0);
        assertTrue("Math.nextUp(0.0) == MIN_VALUE", Math.nextUp(0.0) == Double.MIN_VALUE);
        assertTrue("Math.nextUp(-inf) == -MAX_VALUE",
                Math.nextUp(Double.NEGATIVE_INFINITY) == -Double.MAX_VALUE);
        assertTrue("Math.nextUp(NaN) is NaN", Double.isNaN(Math.nextUp(Double.NaN)));
    }

    public void testMathScalb() {
        assertTrue("Math.scalb(1.0,3) == 8.0", Math.scalb(1.0, 3) == 8.0);
        assertTrue("Math.scalb(1.0,-1) == 0.5", Math.scalb(1.0, -1) == 0.5);
        assertTrue("Math.scalb(3.0,0) == 3.0", Math.scalb(3.0, 0) == 3.0);
        assertTrue("Math.scalb(0.0,5) == 0.0", Math.scalb(0.0, 5) == 0.0);
        assertTrue("Math.scalb(NaN,5) is NaN", Double.isNaN(Math.scalb(Double.NaN, 5)));
        assertTrue("Math.scalb(1.0f,2) == 4.0f", Math.scalb(1.0f, 2) == 4.0f);
    }

    public void testMathUlp() {
        assertTrue("Math.ulp(1.0) > 0", Math.ulp(1.0) > 0);
        assertTrue("Math.ulp(-1.0) == Math.ulp(1.0)", Math.ulp(-1.0) == Math.ulp(1.0));
        assertTrue("Math.ulp(0.0) == MIN_VALUE", Math.ulp(0.0) == Double.MIN_VALUE);
        assertTrue("Math.ulp(+inf) == +inf", Math.ulp(Double.POSITIVE_INFINITY) == Double.POSITIVE_INFINITY);
        assertTrue("Math.ulp(1.0) == nextUp(1.0)-1.0", Math.ulp(1.0) == Math.nextUp(1.0) - 1.0);
    }

    public void testMathGetExponent() {
        assertEquals("Math.getExponent(1.0)", 0, Math.getExponent(1.0));
        assertEquals("Math.getExponent(2.0)", 1, Math.getExponent(2.0));
        assertEquals("Math.getExponent(0.5)", -1, Math.getExponent(0.5));
        assertEquals("Math.getExponent(1024.0)", 10, Math.getExponent(1024.0));
        assertEquals("Math.getExponent(1.0f)", 0, Math.getExponent(1.0f));
        assertEquals("Math.getExponent(8.0f)", 3, Math.getExponent(8.0f));
    }

    public void testMathCopySign() {
        assertTrue("Math.copySign(3.0,-1.0) == -3.0", Math.copySign(3.0, -1.0) == -3.0);
        assertTrue("Math.copySign(-3.0,1.0) == 3.0", Math.copySign(-3.0, 1.0) == 3.0);
        assertTrue("Math.copySign(3.0,-0.0) == -3.0", Math.copySign(3.0, -0.0) == -3.0);
        assertTrue("Math.copySign(3.0f,-1.0f) == -3.0f", Math.copySign(3.0f, -1.0f) == -3.0f);
    }

    public void testMathAbsEdge() {
        assertEquals("Math.abs(MIN)", Integer.MIN_VALUE, Math.abs(Integer.MIN_VALUE));
        assertEquals("Math.abs(-5)", 5, Math.abs(-5));
        assertEquals("Math.abs(MIN) long", Long.MIN_VALUE, Math.abs(Long.MIN_VALUE));
        assertEquals("Math.abs(-0.0) bits", 0L, Double.doubleToRawLongBits(Math.abs(-0.0)));
        assertTrue("Math.abs(-inf) == +inf", Math.abs(Double.NEGATIVE_INFINITY) == Double.POSITIVE_INFINITY);
    }

    public void testMathSignum() {
        assertTrue("Math.signum(-3.0) == -1.0", Math.signum(-3.0) == -1.0);
        assertTrue("Math.signum(3.0) == 1.0", Math.signum(3.0) == 1.0);
        assertEquals("Math.signum(0.0) bits", 0L, Double.doubleToRawLongBits(Math.signum(0.0)));
        assertEquals("Math.signum(-0.0) bits", 0x8000000000000000L,
                Double.doubleToRawLongBits(Math.signum(-0.0)));
        assertTrue("Math.signum(NaN) is NaN", Double.isNaN(Math.signum(Double.NaN)));
        assertTrue("Math.signum(-2.0f) == -1.0f", Math.signum(-2.0f) == -1.0f);
    }

    public void testMathRound() {
        assertEquals("Math.round(2.5)", 3L, Math.round(2.5));
        assertEquals("Math.round(-2.5)", -2L, Math.round(-2.5));
        assertEquals("Math.round(2.4)", 2L, Math.round(2.4));
        assertEquals("Math.round(NaN)", 0L, Math.round(Double.NaN));
        assertEquals("Math.round(1.5f)", 2, Math.round(1.5f));
        assertEquals("Math.round(-1.5f)", -1, Math.round(-1.5f));
    }

    public void testMathRadiansDegrees() {
        assertTrue("Math.toRadians(180) ~ PI", Math.abs(Math.toRadians(180.0) - Math.PI) < 1e-12);
        assertTrue("Math.toDegrees(PI) ~ 180", Math.abs(Math.toDegrees(Math.PI) - 180.0) < 1e-12);
        assertTrue("degrees round trip 90",
                Math.abs(Math.toDegrees(Math.toRadians(90.0)) - 90.0) < 1e-12);
        assertTrue("Math.toRadians(0) == 0", Math.toRadians(0.0) == 0.0);
    }

    public void testMathSqrtPow() {
        assertTrue("Math.sqrt(4) == 2", Math.sqrt(4.0) == 2.0);
        assertTrue("Math.sqrt(-1) is NaN", Double.isNaN(Math.sqrt(-1.0)));
        assertTrue("Math.pow(2,10) == 1024", Math.pow(2.0, 10.0) == 1024.0);
        assertTrue("Math.pow(x,0) == 1", Math.pow(123.0, 0.0) == 1.0);
    }

    public void testMathMaxMinDoubleSignedZero() {
        assertEquals("Math.max(+0.0,-0.0) bits", 0L,
                Double.doubleToRawLongBits(Math.max(0.0, -0.0)));
        assertEquals("Math.max(-0.0,+0.0) bits", 0L,
                Double.doubleToRawLongBits(Math.max(-0.0, 0.0)));
        assertEquals("Math.min(+0.0,-0.0) bits", 0x8000000000000000L,
                Double.doubleToRawLongBits(Math.min(0.0, -0.0)));
        assertEquals("Math.min(-0.0,+0.0) bits", 0x8000000000000000L,
                Double.doubleToRawLongBits(Math.min(-0.0, 0.0)));
    }

    public void testMathMaxMinFloatSignedZero() {
        assertEquals("Math.max(+0.0f,-0.0f) bits", 0,
                Float.floatToRawIntBits(Math.max(0.0f, -0.0f)));
        assertEquals("Math.min(+0.0f,-0.0f) bits", 0x80000000,
                Float.floatToRawIntBits(Math.min(0.0f, -0.0f)));
    }

    public void testMathMaxMinNaN() {
        assertTrue("Math.max(NaN,1) is NaN", Double.isNaN(Math.max(Double.NaN, 1.0)));
        assertTrue("Math.max(1,NaN) is NaN", Double.isNaN(Math.max(1.0, Double.NaN)));
        assertTrue("Math.min(NaN,1) is NaN", Double.isNaN(Math.min(Double.NaN, 1.0)));
        assertTrue("Math.max(NaN,1) float is NaN", Float.isNaN(Math.max(Float.NaN, 1.0f)));
        assertTrue("Math.max(1.5,2.5) == 2.5", Math.max(1.5, 2.5) == 2.5);
        assertTrue("Math.min(1.5,2.5) == 1.5", Math.min(1.5, 2.5) == 1.5);
    }

    // ------------------------------------------------------------------ Short

    public void testShortHashCode() {
        assertEquals("Short.hashCode(0)", 0, Short.hashCode((short) 0));
        assertEquals("Short.hashCode(42)", 42, Short.hashCode((short) 42));
        assertEquals("Short.hashCode(-1)", -1, Short.hashCode((short) -1));
        assertEquals("Short.hashCode(MIN)", Short.MIN_VALUE, Short.hashCode(Short.MIN_VALUE));
        assertEquals("Short.hashCode agrees with instance",
                Short.valueOf((short) 7).hashCode(), Short.hashCode((short) 7));
    }

    public void testShortToUnsigned() {
        assertEquals("Short.toUnsignedInt(-1)", 65535, Short.toUnsignedInt((short) -1));
        assertEquals("Short.toUnsignedInt(MIN)", 32768, Short.toUnsignedInt(Short.MIN_VALUE));
        assertEquals("Short.toUnsignedInt(MAX)", 32767, Short.toUnsignedInt(Short.MAX_VALUE));
        assertEquals("Short.toUnsignedInt(0)", 0, Short.toUnsignedInt((short) 0));
        assertEquals("Short.toUnsignedLong(-1)", 65535L, Short.toUnsignedLong((short) -1));
        assertEquals("Short.toUnsignedLong(MIN)", 32768L, Short.toUnsignedLong(Short.MIN_VALUE));
    }

    public void testShortCompareSigns() {
        assertTrue("Short.compare(-1,0) < 0", Short.compare((short) -1, (short) 0) < 0);
        assertTrue("Short.compare(0,-1) > 0", Short.compare((short) 0, (short) -1) > 0);
        assertEquals("Short.compare(5,5)", 0, Short.compare((short) 5, (short) 5));
        assertTrue("Short.compare(MIN,MAX) < 0", Short.compare(Short.MIN_VALUE, Short.MAX_VALUE) < 0);
    }

    public void testShortReverseBytes() {
        assertEquals("Short.reverseBytes(0x1234)", (short) 0x3412, Short.reverseBytes((short) 0x1234));
        assertEquals("Short.reverseBytes(0)", (short) 0, Short.reverseBytes((short) 0));
        assertEquals("Short.reverseBytes twice", (short) 0x1234,
                Short.reverseBytes(Short.reverseBytes((short) 0x1234)));
    }

    public void testShortValueOfCache() {
        assertSame("Short.valueOf(1) is cached", Short.valueOf((short) 1), Short.valueOf((short) 1));
        assertSame("Short.valueOf(-128) is cached",
                Short.valueOf((short) -128), Short.valueOf((short) -128));
        assertSame("Short.valueOf(127) is cached",
                Short.valueOf((short) 127), Short.valueOf((short) 127));
    }

    public void testShortParseShort() {
        assertEquals("Short.parseShort(32767)", Short.MAX_VALUE, Short.parseShort("32767"));
        assertEquals("Short.parseShort(-32768)", Short.MIN_VALUE, Short.parseShort("-32768"));
        assertEquals("Short.parseShort(0)", (short) 0, Short.parseShort("0"));
    }

    public void testShortParseShortOverflow() {
        boolean threw = false;
        try {
            Short.parseShort("32768");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Short.parseShort(32768) throws NumberFormatException", threw);
        threw = false;
        try {
            Short.parseShort("-32769");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Short.parseShort(-32769) throws NumberFormatException", threw);
        threw = false;
        try {
            Short.parseShort("8000", 16);
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Short.parseShort(8000,16) throws NumberFormatException", threw);
        assertEquals("Short.parseShort(7fff,16)", Short.MAX_VALUE, Short.parseShort("7fff", 16));
        assertEquals("Short.parseShort(-8000,16)", Short.MIN_VALUE, Short.parseShort("-8000", 16));
    }

    public void testShortDecode() {
        assertEquals("Short.decode(0x7fff)", Short.MAX_VALUE, Short.decode("0x7fff").shortValue());
        assertEquals("Short.decode(-0x8000)", Short.MIN_VALUE, Short.decode("-0x8000").shortValue());
        assertEquals("Short.decode(10)", (short) 10, Short.decode("10").shortValue());
        boolean threw = false;
        try {
            Short.decode("0x8000");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Short.decode(0x8000) throws NumberFormatException", threw);
    }

    public void testShortToString() {
        assertEquals("Short.toString(5)", "5", Short.toString((short) 5));
        assertEquals("Short.toString(-5)", "-5", Short.toString((short) -5));
        assertEquals("Short.valueOf(5).toString()", "5", Short.valueOf((short) 5).toString());
    }

    // ------------------------------------------------------------------- Byte

    public void testByteHashCode() {
        assertEquals("Byte.hashCode(0)", 0, Byte.hashCode((byte) 0));
        assertEquals("Byte.hashCode(42)", 42, Byte.hashCode((byte) 42));
        assertEquals("Byte.hashCode(-1)", -1, Byte.hashCode((byte) -1));
        assertEquals("Byte.hashCode(MIN)", Byte.MIN_VALUE, Byte.hashCode(Byte.MIN_VALUE));
        assertEquals("Byte.hashCode agrees with instance",
                Byte.valueOf((byte) 7).hashCode(), Byte.hashCode((byte) 7));
    }

    public void testByteToUnsigned() {
        assertEquals("Byte.toUnsignedInt(-1)", 255, Byte.toUnsignedInt((byte) -1));
        assertEquals("Byte.toUnsignedInt(MIN)", 128, Byte.toUnsignedInt(Byte.MIN_VALUE));
        assertEquals("Byte.toUnsignedInt(MAX)", 127, Byte.toUnsignedInt(Byte.MAX_VALUE));
        assertEquals("Byte.toUnsignedInt(0)", 0, Byte.toUnsignedInt((byte) 0));
        assertEquals("Byte.toUnsignedLong(-1)", 255L, Byte.toUnsignedLong((byte) -1));
        assertEquals("Byte.toUnsignedLong(MIN)", 128L, Byte.toUnsignedLong(Byte.MIN_VALUE));
    }

    public void testByteCompareSigns() {
        assertTrue("Byte.compare(-1,0) < 0", Byte.compare((byte) -1, (byte) 0) < 0);
        assertTrue("Byte.compare(0,-1) > 0", Byte.compare((byte) 0, (byte) -1) > 0);
        assertEquals("Byte.compare(5,5)", 0, Byte.compare((byte) 5, (byte) 5));
        assertTrue("Byte.compare(MIN,MAX) < 0", Byte.compare(Byte.MIN_VALUE, Byte.MAX_VALUE) < 0);
    }

    public void testByteParseByte() {
        assertEquals("Byte.parseByte(127)", Byte.MAX_VALUE, Byte.parseByte("127"));
        assertEquals("Byte.parseByte(-128)", Byte.MIN_VALUE, Byte.parseByte("-128"));
        assertEquals("Byte.parseByte(0)", (byte) 0, Byte.parseByte("0"));
        assertEquals("Byte.parseByte(7f,16)", Byte.MAX_VALUE, Byte.parseByte("7f", 16));
    }

    public void testByteParseByteOverflow() {
        boolean threw = false;
        try {
            Byte.parseByte("128");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Byte.parseByte(128) throws NumberFormatException", threw);
        threw = false;
        try {
            Byte.parseByte("-129");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Byte.parseByte(-129) throws NumberFormatException", threw);
        threw = false;
        try {
            Byte.parseByte("80", 16);
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Byte.parseByte(80,16) throws NumberFormatException", threw);
    }

    public void testByteDecode() {
        assertEquals("Byte.decode(0x7f)", Byte.MAX_VALUE, Byte.decode("0x7f").byteValue());
        assertEquals("Byte.decode(-0x80)", Byte.MIN_VALUE, Byte.decode("-0x80").byteValue());
        assertEquals("Byte.decode(10)", (byte) 10, Byte.decode("10").byteValue());
        boolean threw = false;
        try {
            Byte.decode("0x80");
        } catch (NumberFormatException expected) {
            threw = true;
        }
        assertTrue("Byte.decode(0x80) throws NumberFormatException", threw);
    }

    public void testByteValueOfCache() {
        assertSame("Byte.valueOf(1) is cached", Byte.valueOf((byte) 1), Byte.valueOf((byte) 1));
        assertSame("Byte.valueOf(-128) is cached", Byte.valueOf((byte) -128), Byte.valueOf((byte) -128));
        assertSame("Byte.valueOf(127) is cached", Byte.valueOf((byte) 127), Byte.valueOf((byte) 127));
    }

    public void testByteToString() {
        assertEquals("Byte.toString(5)", "5", Byte.toString((byte) 5));
        assertEquals("Byte.toString(-1)", "-1", Byte.toString((byte) -1));
        assertEquals("Byte.valueOf(5).toString()", "5", Byte.valueOf((byte) 5).toString());
    }

    // ---------------------------------------------------------------- Boolean

    public void testBooleanHashCode() {
        assertEquals("Boolean.hashCode(true)", 1231, Boolean.hashCode(true));
        assertEquals("Boolean.hashCode(false)", 1237, Boolean.hashCode(false));
        assertEquals("Boolean.TRUE.hashCode()", 1231, Boolean.TRUE.hashCode());
        assertEquals("Boolean.FALSE.hashCode()", 1237, Boolean.FALSE.hashCode());
    }

    public void testBooleanLogicalAnd() {
        assertTrue("Boolean.logicalAnd(true,true)", Boolean.logicalAnd(true, true));
        assertTrue("Boolean.logicalAnd(true,false) is false", !Boolean.logicalAnd(true, false));
        assertTrue("Boolean.logicalAnd(false,true) is false", !Boolean.logicalAnd(false, true));
        assertTrue("Boolean.logicalAnd(false,false) is false", !Boolean.logicalAnd(false, false));
    }

    public void testBooleanLogicalOr() {
        assertTrue("Boolean.logicalOr(true,true)", Boolean.logicalOr(true, true));
        assertTrue("Boolean.logicalOr(true,false)", Boolean.logicalOr(true, false));
        assertTrue("Boolean.logicalOr(false,true)", Boolean.logicalOr(false, true));
        assertTrue("Boolean.logicalOr(false,false) is false", !Boolean.logicalOr(false, false));
    }

    public void testBooleanLogicalXor() {
        assertTrue("Boolean.logicalXor(true,false)", Boolean.logicalXor(true, false));
        assertTrue("Boolean.logicalXor(false,true)", Boolean.logicalXor(false, true));
        assertTrue("Boolean.logicalXor(true,true) is false", !Boolean.logicalXor(true, true));
        assertTrue("Boolean.logicalXor(false,false) is false", !Boolean.logicalXor(false, false));
    }

    public void testBooleanParseBoolean() {
        assertTrue("Boolean.parseBoolean(true)", Boolean.parseBoolean("true"));
        assertTrue("Boolean.parseBoolean(TRUE)", Boolean.parseBoolean("TRUE"));
        assertTrue("Boolean.parseBoolean(TrUe)", Boolean.parseBoolean("TrUe"));
        assertTrue("Boolean.parseBoolean(false) is false", !Boolean.parseBoolean("false"));
        assertTrue("Boolean.parseBoolean(tru) is false", !Boolean.parseBoolean("tru"));
        assertTrue("Boolean.parseBoolean(empty) is false", !Boolean.parseBoolean(""));
        assertTrue("Boolean.parseBoolean(null) is false", !Boolean.parseBoolean(null));
    }

    public void testBooleanValueOfIdentity() {
        assertSame("Boolean.valueOf(true) is TRUE", Boolean.TRUE, Boolean.valueOf(true));
        assertSame("Boolean.valueOf(false) is FALSE", Boolean.FALSE, Boolean.valueOf(false));
        assertSame("Boolean.valueOf(\"true\") is TRUE", Boolean.TRUE, Boolean.valueOf("true"));
        assertSame("Boolean.valueOf(\"yes\") is FALSE", Boolean.FALSE, Boolean.valueOf("yes"));
    }

    public void testBooleanCompare() {
        assertTrue("Boolean.compare(true,false) > 0", Boolean.compare(true, false) > 0);
        assertTrue("Boolean.compare(false,true) < 0", Boolean.compare(false, true) < 0);
        assertEquals("Boolean.compare(true,true)", 0, Boolean.compare(true, true));
        assertEquals("Boolean.compare(false,false)", 0, Boolean.compare(false, false));
    }

    public void testBooleanToString() {
        assertEquals("Boolean.toString(true)", "true", Boolean.toString(true));
        assertEquals("Boolean.toString(false)", "false", Boolean.toString(false));
        assertEquals("Boolean.TRUE.toString()", "true", Boolean.TRUE.toString());
    }

    public void testBooleanGetBoolean() {
        assertTrue("Boolean.getBoolean(unset) is false",
                !Boolean.getBoolean("jbr.selftest.unset.property"));
        assertTrue("Boolean.getBoolean(null) is false", !Boolean.getBoolean(null));
        assertTrue("Boolean.getBoolean(empty) is false", !Boolean.getBoolean(""));
    }

    // -------------------------------------------------------------- Character

    public void testCharacterUnicodeBlockAscii() {
        assertSame("UnicodeBlock.of('A')", Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.of('A'));
        assertSame("UnicodeBlock.of('0')", Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.of('0'));
        assertSame("UnicodeBlock.of(' ')", Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.of(' '));
        assertSame("UnicodeBlock.of(0x7f)", Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.of('\u007f'));
    }

    public void testCharacterUnicodeBlockOthers() {
        assertSame("UnicodeBlock.of(omega)", Character.UnicodeBlock.GREEK,
                Character.UnicodeBlock.of('\u03A9'));
        assertSame("UnicodeBlock.of(4E00)", Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
                Character.UnicodeBlock.of('\u4E00'));
        assertSame("UnicodeBlock.of(0410)", Character.UnicodeBlock.CYRILLIC,
                Character.UnicodeBlock.of('\u0410'));
    }
}
