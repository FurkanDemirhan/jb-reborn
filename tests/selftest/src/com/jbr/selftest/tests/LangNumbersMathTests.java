package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class LangNumbersMathTests {

    public void testConstants() {
        assertTrue("E is near e", Math.E > 2.718 && Math.E < 2.719);
        assertTrue("PI is near pi", Math.PI > 3.141 && Math.PI < 3.142);
    }

    public void testAbsDoubleSpecialCases() {
        assertEquals("abs(-0.0) is +0.0", 0L, Double.doubleToRawLongBits(Math.abs(-0.0)));
        assertEquals("abs(-inf)", Double.POSITIVE_INFINITY, Math.abs(Double.NEGATIVE_INFINITY), 0.0);
        assertTrue("abs(NaN)", Double.isNaN(Math.abs(Double.NaN)));
        assertEquals("abs(-2.5)", 2.5, Math.abs(-2.5), 0.0);
    }

    public void testAbsFloatSpecialCases() {
        assertEquals("abs(-0.0f) is +0.0f", 0, Float.floatToRawIntBits(Math.abs(-0.0f)));
        assertEquals("abs(-inf) float", Float.POSITIVE_INFINITY, Math.abs(Float.NEGATIVE_INFINITY), 0.0);
        assertTrue("abs(NaN) float", Float.isNaN(Math.abs(Float.NaN)));
        assertEquals("abs(-2.5f)", 2.5, (double) Math.abs(-2.5f), 0.0);
    }

    public void testAbsIntMinValue() {
        assertEquals("abs(Integer.MIN_VALUE) overflows to itself", Integer.MIN_VALUE, Math.abs(Integer.MIN_VALUE));
        assertEquals("abs(-5)", 5, Math.abs(-5));
    }

    public void testAbsLongMinValue() {
        assertEquals("abs(Long.MIN_VALUE) overflows to itself", Long.MIN_VALUE, Math.abs(Long.MIN_VALUE));
        assertEquals("abs(-5L)", 5L, Math.abs(-5L));
    }

    public void testMaxDoubleNaN() {
        assertTrue("max(NaN,1)", Double.isNaN(Math.max(Double.NaN, 1.0)));
        assertTrue("max(1,NaN)", Double.isNaN(Math.max(1.0, Double.NaN)));
    }

    public void testMaxDoubleSignedZero() {
        assertEquals("max(-0.0,+0.0)", 0L, Double.doubleToRawLongBits(Math.max(-0.0, 0.0)));
        assertEquals("max(+0.0,-0.0)", 0L, Double.doubleToRawLongBits(Math.max(0.0, -0.0)));
        assertEquals("max(1,2)", 2.0, Math.max(1.0, 2.0), 0.0);
    }

    public void testMinDoubleSignedZero() {
        assertEquals("min(+0.0,-0.0)", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.min(0.0, -0.0)));
        assertEquals("min(-0.0,+0.0)", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.min(-0.0, 0.0)));
        assertTrue("min(NaN,1)", Double.isNaN(Math.min(Double.NaN, 1.0)));
    }

    public void testMaxMinFloatSignedZero() {
        assertEquals("max(-0.0f,+0.0f)", 0, Float.floatToRawIntBits(Math.max(-0.0f, 0.0f)));
        assertEquals("min(+0.0f,-0.0f)", Float.floatToRawIntBits(-0.0f), Float.floatToRawIntBits(Math.min(0.0f, -0.0f)));
        assertTrue("max(NaN,1) float", Float.isNaN(Math.max(Float.NaN, 1.0f)));
    }

    public void testMaxMinIntLong() {
        assertEquals("max int", 5, Math.max(5, 3));
        assertEquals("min int", 3, Math.min(5, 3));
        assertEquals("max long", 5L, Math.max(5L, 3L));
        assertEquals("min long", 3L, Math.min(5L, 3L));
    }

    public void testRoundDouble() {
        assertEquals("round(2.5)", 3L, Math.round(2.5));
        assertEquals("round(-2.5)", -2L, Math.round(-2.5));
        assertEquals("round(-0.5)", 0L, Math.round(-0.5));
        assertEquals("round(+inf)", Long.MAX_VALUE, Math.round(Double.POSITIVE_INFINITY));
        assertEquals("round(-inf)", Long.MIN_VALUE, Math.round(Double.NEGATIVE_INFINITY));
    }

    public void testRoundFloat() {
        assertEquals("round(2.5f)", 3, Math.round(2.5f));
        assertEquals("round(-2.5f)", -2, Math.round(-2.5f));
        assertEquals("round(+inf) float", Integer.MAX_VALUE, Math.round(Float.POSITIVE_INFINITY));
        assertEquals("round(-inf) float", Integer.MIN_VALUE, Math.round(Float.NEGATIVE_INFINITY));
    }

    public void testRoundNaN() {
        assertEquals("round(double NaN)", 0L, Math.round(Double.NaN));
        assertEquals("round(float NaN)", 0, Math.round(Float.NaN));
    }

    public void testSignumDouble() {
        assertEquals("signum(5)", 1.0, Math.signum(5.0), 0.0);
        assertEquals("signum(-5)", -1.0, Math.signum(-5.0), 0.0);
        assertEquals("signum(-0.0)", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.signum(-0.0)));
        assertTrue("signum(NaN)", Double.isNaN(Math.signum(Double.NaN)));
    }

    public void testSignumFloat() {
        assertEquals("signum(5f)", 1.0, (double) Math.signum(5.0f), 0.0);
        assertEquals("signum(-5f)", -1.0, (double) Math.signum(-5.0f), 0.0);
        assertEquals("signum(-0.0f)", Float.floatToRawIntBits(-0.0f), Float.floatToRawIntBits(Math.signum(-0.0f)));
        assertTrue("signum(NaN) float", Float.isNaN(Math.signum(Float.NaN)));
    }

    public void testToRadiansDegrees() {
        assertEquals("toRadians(180)", Math.PI, Math.toRadians(180.0), 0.0);
        assertEquals("toDegrees(PI)", 180.0, Math.toDegrees(Math.PI), 1e-12);
        assertTrue("toRadians(NaN)", Double.isNaN(Math.toRadians(Double.NaN)));
        assertEquals("toDegrees(+inf)", Double.POSITIVE_INFINITY, Math.toDegrees(Double.POSITIVE_INFINITY), 0.0);
    }

    public void testCopySignDouble() {
        assertEquals("copySign(3,-1)", -3.0, Math.copySign(3.0, -1.0), 0.0);
        assertEquals("copySign(-3,+1)", 3.0, Math.copySign(-3.0, 1.0), 0.0);
        assertEquals("copySign(0,-1) sign", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.copySign(0.0, -1.0)));
    }

    public void testCopySignFloat() {
        assertEquals("copySign(3f,-1f)", -3.0, (double) Math.copySign(3.0f, -1.0f), 0.0);
        assertEquals("copySign(-3f,+1f)", 3.0, (double) Math.copySign(-3.0f, 1.0f), 0.0);
        assertEquals("copySign(0f,-1f) sign", Float.floatToRawIntBits(-0.0f), Float.floatToRawIntBits(Math.copySign(0.0f, -1.0f)));
    }

    public void testGetExponentDouble() {
        assertEquals("getExponent(1)", 0, Math.getExponent(1.0));
        assertEquals("getExponent(2)", 1, Math.getExponent(2.0));
        assertEquals("getExponent(0.5)", -1, Math.getExponent(0.5));
        assertEquals("getExponent(0)", Double.MIN_EXPONENT - 1, Math.getExponent(0.0));
    }

    public void testGetExponentFloat() {
        assertEquals("getExponent(1f)", 0, Math.getExponent(1.0f));
        assertEquals("getExponent(2f)", 1, Math.getExponent(2.0f));
        assertEquals("getExponent(0.5f)", -1, Math.getExponent(0.5f));
        assertEquals("getExponent(0f)", Float.MIN_EXPONENT - 1, Math.getExponent(0.0f));
    }

    public void testNextUpDouble() {
        assertEquals("nextUp(0)", Double.MIN_VALUE, Math.nextUp(0.0), 0.0);
        assertTrue("nextUp(1) > 1", Math.nextUp(1.0) > 1.0);
        assertEquals("nextUp(inf)", Double.POSITIVE_INFINITY, Math.nextUp(Double.POSITIVE_INFINITY), 0.0);
        assertTrue("nextUp(NaN)", Double.isNaN(Math.nextUp(Double.NaN)));
    }

    public void testNextUpFloat() {
        assertEquals("nextUp(0f)", (double) Float.MIN_VALUE, (double) Math.nextUp(0.0f), 0.0);
        assertTrue("nextUp(1f) > 1", Math.nextUp(1.0f) > 1.0f);
        assertEquals("nextUp(inf) float", Float.POSITIVE_INFINITY, Math.nextUp(Float.POSITIVE_INFINITY), 0.0);
        assertTrue("nextUp(NaN) float", Float.isNaN(Math.nextUp(Float.NaN)));
    }

    public void testNextAfterDouble() {
        assertEquals("nextAfter(0,1)", Double.MIN_VALUE, Math.nextAfter(0.0, 1.0), 0.0);
        assertEquals("nextAfter(1,1)", 1.0, Math.nextAfter(1.0, 1.0), 0.0);
        assertEquals("nextAfter(-inf,0)", -Double.MAX_VALUE, Math.nextAfter(Double.NEGATIVE_INFINITY, 0.0), 0.0);
    }

    public void testNextAfterFloat() {
        assertEquals("nextAfter(1f,2)", (double) Math.nextUp(1.0f), (double) Math.nextAfter(1.0f, 2.0), 0.0);
        assertEquals("nextAfter(1f,0)", (double) Math.nextDown(1.0f), (double) Math.nextAfter(1.0f, 0.0), 0.0);
        assertEquals("nextAfter(1f,1)", 1.0, (double) Math.nextAfter(1.0f, 1.0), 0.0);
    }

    public void testNextDownDouble() {
        assertEquals("nextDown(1)", Math.nextAfter(1.0, 0.0), Math.nextDown(1.0), 0.0);
        assertEquals("nextDown(0)", -Double.MIN_VALUE, Math.nextDown(0.0), 0.0);
        assertEquals("nextDown(-inf)", Double.NEGATIVE_INFINITY, Math.nextDown(Double.NEGATIVE_INFINITY), 0.0);
        assertTrue("nextDown(NaN)", Double.isNaN(Math.nextDown(Double.NaN)));
    }

    public void testNextDownFloat() {
        assertEquals("nextDown(1f)", (double) Math.nextAfter(1.0f, 0.0), (double) Math.nextDown(1.0f), 0.0);
        assertEquals("nextDown(0f)", (double) -Float.MIN_VALUE, (double) Math.nextDown(0.0f), 0.0);
        assertTrue("nextDown(NaN) float", Float.isNaN(Math.nextDown(Float.NaN)));
    }

    public void testScalbDouble() {
        assertEquals("scalb(1,3)", 8.0, Math.scalb(1.0, 3), 0.0);
        assertEquals("scalb(0.5,-1)", 0.25, Math.scalb(0.5, -1), 0.0);
        assertTrue("scalb(NaN,3)", Double.isNaN(Math.scalb(Double.NaN, 3)));
        assertEquals("scalb(inf,3)", Double.POSITIVE_INFINITY, Math.scalb(Double.POSITIVE_INFINITY, 3), 0.0);
    }

    public void testScalbFloat() {
        assertEquals("scalb(1f,3)", 8.0, (double) Math.scalb(1.0f, 3), 0.0);
        assertEquals("scalb(0.5f,-1)", 0.25, (double) Math.scalb(0.5f, -1), 0.0);
        assertTrue("scalb(NaNf,3)", Float.isNaN(Math.scalb(Float.NaN, 3)));
        assertEquals("scalb(inff,3)", Float.POSITIVE_INFINITY, Math.scalb(Float.POSITIVE_INFINITY, 3), 0.0);
    }

    public void testUlpDouble() {
        assertEquals("ulp(0)", Double.MIN_VALUE, Math.ulp(0.0), 0.0);
        assertEquals("ulp(1)", Math.nextUp(1.0) - 1.0, Math.ulp(1.0), 0.0);
        assertEquals("ulp(-1) == ulp(1)", Math.ulp(1.0), Math.ulp(-1.0), 0.0);
        assertTrue("ulp(NaN)", Double.isNaN(Math.ulp(Double.NaN)));
        assertEquals("ulp(inf)", Double.POSITIVE_INFINITY, Math.ulp(Double.POSITIVE_INFINITY), 0.0);
    }

    public void testUlpFloat() {
        assertEquals("ulp(0f)", (double) Float.MIN_VALUE, (double) Math.ulp(0.0f), 0.0);
        assertEquals("ulp(1f)", (double) (Math.nextUp(1.0f) - 1.0f), (double) Math.ulp(1.0f), 0.0);
        assertTrue("ulp(NaNf)", Float.isNaN(Math.ulp(Float.NaN)));
        assertEquals("ulp(inff)", Float.POSITIVE_INFINITY, Math.ulp(Float.POSITIVE_INFINITY), 0.0);
    }

    public void testSqrt() {
        assertEquals("sqrt(4)", 2.0, Math.sqrt(4.0), 0.0);
        assertTrue("sqrt(-1)", Double.isNaN(Math.sqrt(-1.0)));
        assertEquals("sqrt(-0.0) sign", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.sqrt(-0.0)));
        assertEquals("sqrt(inf)", Double.POSITIVE_INFINITY, Math.sqrt(Double.POSITIVE_INFINITY), 0.0);
    }

    public void testCbrt() {
        assertEquals("cbrt(27)", 3.0, Math.cbrt(27.0), 1e-12);
        assertEquals("cbrt(-27)", -3.0, Math.cbrt(-27.0), 1e-12);
        assertEquals("cbrt(-0.0) sign", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.cbrt(-0.0)));
        assertTrue("cbrt(NaN)", Double.isNaN(Math.cbrt(Double.NaN)));
    }

    public void testCeilFloor() {
        assertEquals("ceil(1.2)", 2.0, Math.ceil(1.2), 0.0);
        assertEquals("ceil(-0.5) is -0.0", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.ceil(-0.5)));
        assertEquals("floor(1.8)", 1.0, Math.floor(1.8), 0.0);
        assertEquals("floor(-0.0) sign", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.floor(-0.0)));
        assertTrue("ceil(NaN)", Double.isNaN(Math.ceil(Double.NaN)));
    }

    public void testExpLog() {
        assertEquals("exp(0)", 1.0, Math.exp(0.0), 0.0);
        assertEquals("exp(-inf)", 0.0, Math.exp(Double.NEGATIVE_INFINITY), 0.0);
        assertEquals("log(1)", 0.0, Math.log(1.0), 0.0);
        assertEquals("log(0)", Double.NEGATIVE_INFINITY, Math.log(0.0), 0.0);
        assertTrue("log(-1)", Double.isNaN(Math.log(-1.0)));
        assertEquals("log10(1000)", 3.0, Math.log10(1000.0), 1e-12);
    }

    public void testLog1pExpm1() {
        assertEquals("log1p(0)", 0.0, Math.log1p(0.0), 0.0);
        assertEquals("log1p(-1)", Double.NEGATIVE_INFINITY, Math.log1p(-1.0), 0.0);
        assertTrue("log1p(-2)", Double.isNaN(Math.log1p(-2.0)));
        assertEquals("expm1(0)", 0.0, Math.expm1(0.0), 0.0);
        assertEquals("expm1(-inf)", -1.0, Math.expm1(Double.NEGATIVE_INFINITY), 0.0);
    }

    public void testPow() {
        assertEquals("pow(2,10)", 1024.0, Math.pow(2.0, 10.0), 0.0);
        assertEquals("pow(NaN,0)", 1.0, Math.pow(Double.NaN, 0.0), 0.0);
        assertEquals("pow(-0,-3)", Double.NEGATIVE_INFINITY, Math.pow(-0.0, -3.0), 0.0);
        assertTrue("pow(1,inf)", Double.isNaN(Math.pow(1.0, Double.POSITIVE_INFINITY)));
        assertTrue("pow(-2,0.5)", Double.isNaN(Math.pow(-2.0, 0.5)));
    }

    public void testRint() {
        assertEquals("rint(2.5)", 2.0, Math.rint(2.5), 0.0);
        assertEquals("rint(3.5)", 4.0, Math.rint(3.5), 0.0);
        assertEquals("rint(-2.5)", -2.0, Math.rint(-2.5), 0.0);
        assertEquals("rint(-0.0) sign", Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(Math.rint(-0.0)));
        assertTrue("rint(NaN)", Double.isNaN(Math.rint(Double.NaN)));
    }

    public void testHypot() {
        assertEquals("hypot(3,4)", 5.0, Math.hypot(3.0, 4.0), 1e-12);
        assertEquals("hypot(inf,NaN)", Double.POSITIVE_INFINITY, Math.hypot(Double.POSITIVE_INFINITY, Double.NaN), 0.0);
        assertEquals("hypot(0,0)", 0.0, Math.hypot(0.0, 0.0), 0.0);
    }

    public void testIEEEremainder() {
        assertEquals("IEEEremainder(5,2)", 1.0, Math.IEEEremainder(5.0, 2.0), 0.0);
        assertTrue("IEEEremainder(5,0)", Double.isNaN(Math.IEEEremainder(5.0, 0.0)));
        assertTrue("IEEEremainder(inf,2)", Double.isNaN(Math.IEEEremainder(Double.POSITIVE_INFINITY, 2.0)));
        assertEquals("IEEEremainder(5,inf)", 5.0, Math.IEEEremainder(5.0, Double.POSITIVE_INFINITY), 0.0);
    }

    public void testTrigSpecialCases() {
        assertEquals("sin(0)", 0.0, Math.sin(0.0), 0.0);
        assertEquals("cos(0)", 1.0, Math.cos(0.0), 0.0);
        assertEquals("tan(0)", 0.0, Math.tan(0.0), 0.0);
        assertTrue("sin(inf)", Double.isNaN(Math.sin(Double.POSITIVE_INFINITY)));
        assertEquals("asin(1)", Math.PI / 2, Math.asin(1.0), 1e-15);
        assertTrue("acos(2)", Double.isNaN(Math.acos(2.0)));
        assertEquals("atan(inf)", Math.PI / 2, Math.atan(Double.POSITIVE_INFINITY), 1e-15);
    }

    public void testAtan2() {
        assertEquals("atan2(1,0)", Math.PI / 2, Math.atan2(1.0, 0.0), 1e-15);
        assertEquals("atan2(0,-1)", Math.PI, Math.atan2(0.0, -1.0), 1e-15);
        assertEquals("atan2(-0,-1)", -Math.PI, Math.atan2(-0.0, -1.0), 1e-15);
        assertTrue("atan2(NaN,1)", Double.isNaN(Math.atan2(Double.NaN, 1.0)));
    }

    public void testHyperbolicSpecialCases() {
        assertEquals("sinh(0)", 0.0, Math.sinh(0.0), 0.0);
        assertEquals("cosh(0)", 1.0, Math.cosh(0.0), 0.0);
        assertEquals("tanh(0)", 0.0, Math.tanh(0.0), 0.0);
        assertEquals("tanh(inf)", 1.0, Math.tanh(Double.POSITIVE_INFINITY), 0.0);
        assertEquals("cosh(inf)", Double.POSITIVE_INFINITY, Math.cosh(Double.POSITIVE_INFINITY), 0.0);
    }

    public void testRandomRange() {
        for (int i = 0; i < 100; i++) {
            double r = Math.random();
            assertTrue("random in [0,1)", r >= 0.0 && r < 1.0);
        }
    }

    public void testAddExactInt() {
        assertEquals("addExact(1,2)", 3, Math.addExact(1, 2));
        assertEquals("addExact(-1,-2)", -3, Math.addExact(-1, -2));
    }

    public void testAddExactIntOverflow() {
        assertThrows("addExact(MAX,1)", ArithmeticException.class, new Block() {
            public void run() {
                Math.addExact(Integer.MAX_VALUE, 1);
            }
        });
    }

    public void testAddExactLong() {
        assertEquals("addExact(1L,2L)", 3L, Math.addExact(1L, 2L));
        assertEquals("addExact(-1L,-2L)", -3L, Math.addExact(-1L, -2L));
    }

    public void testAddExactLongOverflow() {
        assertThrows("addExact(MAX,1) long", ArithmeticException.class, new Block() {
            public void run() {
                Math.addExact(Long.MAX_VALUE, 1L);
            }
        });
    }

    public void testSubtractExactInt() {
        assertEquals("subtractExact(5,3)", 2, Math.subtractExact(5, 3));
        assertEquals("subtractExact(-5,3)", -8, Math.subtractExact(-5, 3));
    }

    public void testSubtractExactLong() {
        assertEquals("subtractExact(5L,3L)", 2L, Math.subtractExact(5L, 3L));
        assertEquals("subtractExact(-5L,3L)", -8L, Math.subtractExact(-5L, 3L));
    }

    public void testMultiplyExactInt() {
        assertEquals("multiplyExact(6,7)", 42, Math.multiplyExact(6, 7));
        assertEquals("multiplyExact(-6,7)", -42, Math.multiplyExact(-6, 7));
    }

    public void testMultiplyExactIntOverflow() {
        assertThrows("multiplyExact overflow", ArithmeticException.class, new Block() {
            public void run() {
                Math.multiplyExact(100000, 100000);
            }
        });
    }

    public void testMultiplyExactLong() {
        assertEquals("multiplyExact(6L,7L)", 42L, Math.multiplyExact(6L, 7L));
        assertEquals("multiplyExact(-6L,7L)", -42L, Math.multiplyExact(-6L, 7L));
    }

    public void testMultiplyExactLongOverflow() {
        assertThrows("multiplyExact overflow long", ArithmeticException.class, new Block() {
            public void run() {
                Math.multiplyExact(Long.MAX_VALUE, 2L);
            }
        });
    }

    public void testIncrementDecrementExact() {
        assertEquals("incrementExact(1)", 2, Math.incrementExact(1));
        assertEquals("decrementExact(1)", 0, Math.decrementExact(1));
        assertEquals("incrementExact(1L)", 2L, Math.incrementExact(1L));
        assertEquals("decrementExact(1L)", 0L, Math.decrementExact(1L));
    }

    public void testIncrementExactOverflow() {
        assertThrows("incrementExact(MAX)", ArithmeticException.class, new Block() {
            public void run() {
                Math.incrementExact(Integer.MAX_VALUE);
            }
        });
    }

    public void testDecrementExactOverflow() {
        assertThrows("decrementExact(MIN)", ArithmeticException.class, new Block() {
            public void run() {
                Math.decrementExact(Integer.MIN_VALUE);
            }
        });
    }

    public void testNegateExact() {
        assertEquals("negateExact(5)", -5, Math.negateExact(5));
        assertEquals("negateExact(5L)", -5L, Math.negateExact(5L));
    }

    public void testNegateExactOverflow() {
        assertThrows("negateExact(MIN)", ArithmeticException.class, new Block() {
            public void run() {
                Math.negateExact(Integer.MIN_VALUE);
            }
        });
    }

    public void testFloorDivInt() {
        assertEquals("floorDiv(7,3)", 2, Math.floorDiv(7, 3));
        assertEquals("floorDiv(-7,3)", -3, Math.floorDiv(-7, 3));
        assertEquals("floorDiv(7,-3)", -3, Math.floorDiv(7, -3));
        assertEquals("floorDiv(-7,-3)", 2, Math.floorDiv(-7, -3));
    }

    public void testFloorModInt() {
        assertEquals("floorMod(7,3)", 1, Math.floorMod(7, 3));
        assertEquals("floorMod(-7,3)", 2, Math.floorMod(-7, 3));
        assertEquals("floorMod(7,-3)", -2, Math.floorMod(7, -3));
        assertEquals("floorMod(-7,-3)", -1, Math.floorMod(-7, -3));
    }

    public void testFloorDivLong() {
        assertEquals("floorDiv(7L,3L)", 2L, Math.floorDiv(7L, 3L));
        assertEquals("floorDiv(-7L,3L)", -3L, Math.floorDiv(-7L, 3L));
    }

    public void testFloorModLong() {
        assertEquals("floorMod(-7L,3L)", 2L, Math.floorMod(-7L, 3L));
        assertEquals("floorMod(7L,-3L)", -2L, Math.floorMod(7L, -3L));
    }

    public void testFloorDivZero() {
        assertThrows("floorDiv(1,0)", ArithmeticException.class, new Block() {
            public void run() {
                Math.floorDiv(1, 0);
            }
        });
    }

    public void testFloorModZero() {
        assertThrows("floorMod(1,0)", ArithmeticException.class, new Block() {
            public void run() {
                Math.floorMod(1, 0);
            }
        });
    }

    public void testToIntExact() {
        assertEquals("toIntExact(123)", 123, Math.toIntExact(123L));
        assertEquals("toIntExact(MIN)", Integer.MIN_VALUE, Math.toIntExact((long) Integer.MIN_VALUE));
    }

    public void testToIntExactOverflow() {
        assertThrows("toIntExact(MAX+1)", ArithmeticException.class, new Block() {
            public void run() {
                Math.toIntExact((long) Integer.MAX_VALUE + 1L);
            }
        });
    }
}
