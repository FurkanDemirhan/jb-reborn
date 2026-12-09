package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class MathTests {

    public MathTests() {
    }

    public void testConstants() {
        assertTrue("Math.E approximate", Math.abs(Math.E - 2.718281828459045) < 1e-15);
        assertTrue("Math.PI approximate", Math.abs(Math.PI - 3.141592653589793) < 1e-15);
    }

    public void testAbsDouble() {
        assertEquals("Math.abs(-3.5)", 3.5d, Math.abs(-3.5d), 0.0d);
    }

    public void testAbsDoubleNegativeZero() {
        assertEquals("Math.abs(-0.0) bits", 0L, Double.doubleToRawLongBits(Math.abs(-0.0d)));
    }

    public void testAbsDoubleNaN() {
        assertTrue("Math.abs(NaN) is NaN", Double.isNaN(Math.abs(Double.NaN)));
    }

    public void testAbsFloat() {
        assertEquals("Math.abs(-3.5f)", 3.5f, Math.abs(-3.5f), 0.0f);
    }

    public void testAbsFloatNegativeZero() {
        assertEquals("Math.abs(-0.0f) bits", 0, Float.floatToRawIntBits(Math.abs(-0.0f)));
    }

    public void testAbsInt() {
        assertEquals("Math.abs(-5)", 5, Math.abs(-5));
    }

    public void testAbsIntMin() {
        assertEquals("Math.abs(Integer.MIN_VALUE)", Integer.MIN_VALUE, Math.abs(Integer.MIN_VALUE));
    }

    public void testAbsLong() {
        assertEquals("Math.abs(-5L)", 5L, Math.abs(-5L));
    }

    public void testAbsLongMin() {
        assertEquals("Math.abs(Long.MIN_VALUE)", Long.MIN_VALUE, Math.abs(Long.MIN_VALUE));
    }

    public void testMaxInt() {
        assertEquals("Math.max int", 9, Math.max(9, 4));
    }

    public void testMinInt() {
        assertEquals("Math.min int", 4, Math.min(9, 4));
    }

    public void testMaxLong() {
        assertEquals("Math.max long", 9L, Math.max(9L, 4L));
    }

    public void testMinLong() {
        assertEquals("Math.min long", 4L, Math.min(9L, 4L));
    }

    public void testMaxDoubleNaN() {
        assertTrue("Math.max(NaN,1) is NaN", Double.isNaN(Math.max(Double.NaN, 1.0d)));
        assertTrue("Math.max(1,NaN) is NaN", Double.isNaN(Math.max(1.0d, Double.NaN)));
    }

    public void testMinDoubleNaN() {
        assertTrue("Math.min(NaN,1) is NaN", Double.isNaN(Math.min(Double.NaN, 1.0d)));
    }

    public void testMaxDoubleSignedZero() {
        assertEquals("Math.max(+0,-0) is +0", 0L, Double.doubleToRawLongBits(Math.max(0.0d, -0.0d)));
        assertEquals("Math.max(-0,+0) is +0", 0L, Double.doubleToRawLongBits(Math.max(-0.0d, 0.0d)));
    }

    public void testMinDoubleSignedZero() {
        assertEquals("Math.min(+0,-0) is -0", 0x8000000000000000L, Double.doubleToRawLongBits(Math.min(0.0d, -0.0d)));
        assertEquals("Math.min(-0,+0) is -0", 0x8000000000000000L, Double.doubleToRawLongBits(Math.min(-0.0d, 0.0d)));
    }

    public void testMaxFloatSignedZero() {
        assertEquals("Math.max(+0f,-0f) is +0", 0, Float.floatToRawIntBits(Math.max(0.0f, -0.0f)));
    }

    public void testMinFloatSignedZero() {
        assertEquals("Math.min(+0f,-0f) is -0", 0x80000000, Float.floatToRawIntBits(Math.min(0.0f, -0.0f)));
    }

    public void testRoundDouble() {
        assertEquals("Math.round(2.5)", 3L, Math.round(2.5d));
        assertEquals("Math.round(2.4)", 2L, Math.round(2.4d));
    }

    public void testRoundDoubleNegative() {
        assertEquals("Math.round(-2.5)", -2L, Math.round(-2.5d));
        assertEquals("Math.round(-2.6)", -3L, Math.round(-2.6d));
    }

    public void testRoundDoubleSpecial() {
        assertEquals("Math.round(NaN)", 0L, Math.round(Double.NaN));
        assertEquals("Math.round(+inf)", Long.MAX_VALUE, Math.round(Double.POSITIVE_INFINITY));
        assertEquals("Math.round(-inf)", Long.MIN_VALUE, Math.round(Double.NEGATIVE_INFINITY));
    }

    public void testRoundFloat() {
        assertEquals("Math.round(2.5f)", 3, Math.round(2.5f));
        assertEquals("Math.round(-2.5f)", -2, Math.round(-2.5f));
    }

    public void testRoundFloatSpecial() {
        assertEquals("Math.round(Float.NaN)", 0, Math.round(Float.NaN));
        assertEquals("Math.round(+inf f)", Integer.MAX_VALUE, Math.round(Float.POSITIVE_INFINITY));
        assertEquals("Math.round(-inf f)", Integer.MIN_VALUE, Math.round(Float.NEGATIVE_INFINITY));
    }

    public void testSignumDouble() {
        assertEquals("Math.signum(5)", 1.0d, Math.signum(5.0d), 0.0d);
        assertEquals("Math.signum(-5)", -1.0d, Math.signum(-5.0d), 0.0d);
    }

    public void testSignumDoubleZero() {
        assertEquals("Math.signum(+0) is +0", 0L, Double.doubleToRawLongBits(Math.signum(0.0d)));
        assertEquals("Math.signum(-0) is -0", 0x8000000000000000L, Double.doubleToRawLongBits(Math.signum(-0.0d)));
    }

    public void testSignumDoubleNaN() {
        assertTrue("Math.signum(NaN)", Double.isNaN(Math.signum(Double.NaN)));
    }

    public void testSignumFloat() {
        assertEquals("Math.signum(5f)", 1.0f, Math.signum(5.0f), 0.0f);
        assertEquals("Math.signum(-5f)", -1.0f, Math.signum(-5.0f), 0.0f);
    }

    public void testToRadians() {
        assertEquals("Math.toRadians(180)", Math.PI, Math.toRadians(180.0d), 0.0d);
    }

    public void testToDegrees() {
        assertEquals("Math.toDegrees(PI)", 180.0d, Math.toDegrees(Math.PI), 1e-12d);
    }

    public void testRadiansDegreesRoundTrip() {
        assertEquals("radians/degrees round trip", 45.0d, Math.toDegrees(Math.toRadians(45.0d)), 1e-12d);
    }

    public void testUlpDoubleZero() {
        assertEquals("Math.ulp(0)", Double.MIN_VALUE, Math.ulp(0.0d), 0.0d);
        assertEquals("Math.ulp(-0)", Double.MIN_VALUE, Math.ulp(-0.0d), 0.0d);
    }

    public void testUlpDoubleSymmetry() {
        assertEquals("Math.ulp symmetric", Math.ulp(1.0d), Math.ulp(-1.0d), 0.0d);
        assertTrue("Math.ulp(1) positive", Math.ulp(1.0d) > 0.0d);
    }

    public void testUlpDoubleInfinity() {
        assertEquals("Math.ulp(+inf)", Double.POSITIVE_INFINITY, Math.ulp(Double.POSITIVE_INFINITY), 0.0d);
    }

    public void testUlpFloatZero() {
        assertEquals("Math.ulp(0f)", Float.MIN_VALUE, Math.ulp(0.0f), 0.0f);
    }

    public void testUlpFloatNaN() {
        assertTrue("Math.ulp(NaN f)", Float.isNaN(Math.ulp(Float.NaN)));
    }

    public void testCopySignDouble() {
        assertEquals("Math.copySign(3,-0)", -3.0d, Math.copySign(3.0d, -0.0d), 0.0d);
        assertEquals("Math.copySign(-3,2)", 3.0d, Math.copySign(-3.0d, 2.0d), 0.0d);
    }

    public void testCopySignFloat() {
        assertEquals("Math.copySign(3f,-0f)", -3.0f, Math.copySign(3.0f, -0.0f), 0.0f);
        assertEquals("Math.copySign(-3f,2f)", 3.0f, Math.copySign(-3.0f, 2.0f), 0.0f);
    }

    public void testGetExponentDouble() {
        assertEquals("Math.getExponent(1)", 0, Math.getExponent(1.0d));
        assertEquals("Math.getExponent(2)", 1, Math.getExponent(2.0d));
        assertEquals("Math.getExponent(0.5)", -1, Math.getExponent(0.5d));
    }

    public void testGetExponentDoubleZero() {
        assertEquals("Math.getExponent(0)", -1023, Math.getExponent(0.0d));
    }

    public void testGetExponentDoubleNaN() {
        assertEquals("Math.getExponent(NaN)", 1024, Math.getExponent(Double.NaN));
    }

    public void testGetExponentFloat() {
        assertEquals("Math.getExponent(1f)", 0, Math.getExponent(1.0f));
        assertEquals("Math.getExponent(2f)", 1, Math.getExponent(2.0f));
        assertEquals("Math.getExponent(0.5f)", -1, Math.getExponent(0.5f));
    }

    public void testGetExponentFloatZero() {
        assertEquals("Math.getExponent(0f)", -127, Math.getExponent(0.0f));
    }

    public void testNextAfterDoubleUp() {
        assertTrue("Math.nextAfter(1,2) > 1", Math.nextAfter(1.0d, 2.0d) > 1.0d);
    }

    public void testNextAfterDoubleDown() {
        assertTrue("Math.nextAfter(1,0) < 1", Math.nextAfter(1.0d, 0.0d) < 1.0d);
    }

    public void testNextAfterDoubleSame() {
        assertEquals("Math.nextAfter(0,0)", 0.0d, Math.nextAfter(0.0d, 0.0d), 0.0d);
    }

    public void testNextAfterFloatNaN() {
        assertTrue("Math.nextAfter(NaN f)", Float.isNaN(Math.nextAfter(Float.NaN, 1.0d)));
    }

    public void testNextUpDouble() {
        assertEquals("Math.nextUp(0)", Double.MIN_VALUE, Math.nextUp(0.0d), 0.0d);
        assertTrue("Math.nextUp(1) > 1", Math.nextUp(1.0d) > 1.0d);
    }

    public void testNextUpDoubleInfinity() {
        assertEquals("Math.nextUp(+inf)", Double.POSITIVE_INFINITY, Math.nextUp(Double.POSITIVE_INFINITY), 0.0d);
    }

    public void testNextUpFloat() {
        assertEquals("Math.nextUp(0f)", Float.MIN_VALUE, Math.nextUp(0.0f), 0.0f);
        assertTrue("Math.nextUp(1f) > 1", Math.nextUp(1.0f) > 1.0f);
    }

    public void testNextDownDouble() {
        assertEquals("Math.nextDown(0)", -Double.MIN_VALUE, Math.nextDown(0.0d), 0.0d);
        assertTrue("Math.nextDown(1) < 1", Math.nextDown(1.0d) < 1.0d);
    }

    public void testNextDownDoubleNegativeInfinity() {
        assertEquals("Math.nextDown(-inf)", Double.NEGATIVE_INFINITY, Math.nextDown(Double.NEGATIVE_INFINITY), 0.0d);
    }

    public void testNextDownFloat() {
        assertEquals("Math.nextDown(0f)", -Float.MIN_VALUE, Math.nextDown(0.0f), 0.0f);
        assertTrue("Math.nextDown(1f) < 1", Math.nextDown(1.0f) < 1.0f);
    }

    public void testScalbDouble() {
        assertEquals("Math.scalb(1,3)", 8.0d, Math.scalb(1.0d, 3), 0.0d);
        assertEquals("Math.scalb(8,-3)", 1.0d, Math.scalb(8.0d, -3), 0.0d);
    }

    public void testScalbDoubleSpecial() {
        assertEquals("Math.scalb(0,5)", 0.0d, Math.scalb(0.0d, 5), 0.0d);
        assertTrue("Math.scalb(NaN,5)", Double.isNaN(Math.scalb(Double.NaN, 5)));
    }

    public void testScalbFloat() {
        assertEquals("Math.scalb(1f,3)", 8.0f, Math.scalb(1.0f, 3), 0.0f);
        assertEquals("Math.scalb(8f,-3)", 1.0f, Math.scalb(8.0f, -3), 0.0f);
    }

    public void testRandomRange() {
        double value = Math.random();
        assertTrue("Math.random in [0,1)", value >= 0.0d && value < 1.0d);
    }

    public void testAddExactInt() {
        assertEquals("Math.addExact(1,2)", 3, Math.addExact(1, 2));
    }

    public void testAddExactIntOverflow() {
        try {
            Math.addExact(Integer.MAX_VALUE, 1);
            fail("Math.addExact int overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testAddExactLong() {
        assertEquals("Math.addExact(1L,2L)", 3L, Math.addExact(1L, 2L));
    }

    public void testAddExactLongOverflow() {
        try {
            Math.addExact(Long.MAX_VALUE, 1L);
            fail("Math.addExact long overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testSubtractExactInt() {
        assertEquals("Math.subtractExact(5,3)", 2, Math.subtractExact(5, 3));
    }

    public void testSubtractExactIntOverflow() {
        try {
            Math.subtractExact(Integer.MIN_VALUE, 1);
            fail("Math.subtractExact int overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testSubtractExactLong() {
        assertEquals("Math.subtractExact(5L,3L)", 2L, Math.subtractExact(5L, 3L));
    }

    public void testSubtractExactLongOverflow() {
        try {
            Math.subtractExact(Long.MIN_VALUE, 1L);
            fail("Math.subtractExact long overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testMultiplyExactInt() {
        assertEquals("Math.multiplyExact(3,4)", 12, Math.multiplyExact(3, 4));
    }

    public void testMultiplyExactIntOverflow() {
        try {
            Math.multiplyExact(0x10000, 0x10000);
            fail("Math.multiplyExact int overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testMultiplyExactLong() {
        assertEquals("Math.multiplyExact(3L,4L)", 12L, Math.multiplyExact(3L, 4L));
    }

    public void testMultiplyExactLongOverflow() {
        try {
            Math.multiplyExact(Long.MAX_VALUE, 2L);
            fail("Math.multiplyExact long overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testIncrementExactInt() {
        assertEquals("Math.incrementExact(1)", 2, Math.incrementExact(1));
    }

    public void testIncrementExactIntOverflow() {
        try {
            Math.incrementExact(Integer.MAX_VALUE);
            fail("Math.incrementExact int overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testIncrementExactLong() {
        assertEquals("Math.incrementExact(1L)", 2L, Math.incrementExact(1L));
    }

    public void testIncrementExactLongOverflow() {
        try {
            Math.incrementExact(Long.MAX_VALUE);
            fail("Math.incrementExact long overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testDecrementExactInt() {
        assertEquals("Math.decrementExact(1)", 0, Math.decrementExact(1));
    }

    public void testDecrementExactIntOverflow() {
        try {
            Math.decrementExact(Integer.MIN_VALUE);
            fail("Math.decrementExact int overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testDecrementExactLong() {
        assertEquals("Math.decrementExact(1L)", 0L, Math.decrementExact(1L));
    }

    public void testDecrementExactLongOverflow() {
        try {
            Math.decrementExact(Long.MIN_VALUE);
            fail("Math.decrementExact long overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testNegateExactInt() {
        assertEquals("Math.negateExact(5)", -5, Math.negateExact(5));
    }

    public void testNegateExactIntOverflow() {
        try {
            Math.negateExact(Integer.MIN_VALUE);
            fail("Math.negateExact int overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testNegateExactLong() {
        assertEquals("Math.negateExact(5L)", -5L, Math.negateExact(5L));
    }

    public void testNegateExactLongOverflow() {
        try {
            Math.negateExact(Long.MIN_VALUE);
            fail("Math.negateExact long overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testFloorDivInt() {
        assertEquals("Math.floorDiv(7,3)", 2, Math.floorDiv(7, 3));
        assertEquals("Math.floorDiv(-7,3)", -3, Math.floorDiv(-7, 3));
        assertEquals("Math.floorDiv(7,-3)", -3, Math.floorDiv(7, -3));
        assertEquals("Math.floorDiv(-7,-3)", 2, Math.floorDiv(-7, -3));
    }

    public void testFloorDivIntByZero() {
        try {
            Math.floorDiv(5, 0);
            fail("Math.floorDiv by zero should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testFloorDivLong() {
        assertEquals("Math.floorDiv(7L,3L)", 2L, Math.floorDiv(7L, 3L));
        assertEquals("Math.floorDiv(-7L,3L)", -3L, Math.floorDiv(-7L, 3L));
    }

    public void testFloorModInt() {
        assertEquals("Math.floorMod(7,3)", 1, Math.floorMod(7, 3));
        assertEquals("Math.floorMod(-7,3)", 2, Math.floorMod(-7, 3));
        assertEquals("Math.floorMod(7,-3)", -2, Math.floorMod(7, -3));
        assertEquals("Math.floorMod(-7,-3)", -1, Math.floorMod(-7, -3));
    }

    public void testFloorModIntByZero() {
        try {
            Math.floorMod(5, 0);
            fail("Math.floorMod by zero should throw");
        } catch (ArithmeticException expected) {
        }
    }

    public void testFloorModLong() {
        assertEquals("Math.floorMod(7L,3L)", 1L, Math.floorMod(7L, 3L));
        assertEquals("Math.floorMod(-7L,3L)", 2L, Math.floorMod(-7L, 3L));
    }

    public void testToIntExact() {
        assertEquals("Math.toIntExact(123)", 123, Math.toIntExact(123L));
    }

    public void testToIntExactOverflow() {
        try {
            Math.toIntExact(2147483648L);
            fail("Math.toIntExact overflow should throw");
        } catch (ArithmeticException expected) {
        }
    }
}
