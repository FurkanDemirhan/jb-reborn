package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/** StrictMath (fdlibm natives) vs Math on ART: finds NaN/garbage results (found: StrictMath.log(0.7275) = NaN, which made Random.nextGaussian NaN). */
public class MathProbeTests {
    private static final double[] XS = {0.1, 0.2062, 0.5, 0.7275636800328681, 0.9, 1.0, 1.5, 2.0, 3.7, 10.0, 123.456, 1e-5, 1e10};
    private static String bad = "";
    private static void chk(String fn, double x, double a, double b) {
        if (Double.isNaN(a) != Double.isNaN(b) || (!Double.isNaN(a) && Math.abs(a - b) > 1e-9 * Math.max(1, Math.abs(b)))) bad += fn + "(" + x + ") strict=" + a + " math=" + b + "; ";
    }
    public void testStrictVsMathUnary() {
        for (double x : XS) {
            chk("log", x, StrictMath.log(x), Math.log(x));
            chk("log10", x, StrictMath.log10(x), Math.log10(x));
            chk("log1p", x, StrictMath.log1p(x), Math.log1p(x));
            chk("exp", x, StrictMath.exp(Math.min(x, 50)), Math.exp(Math.min(x, 50)));
            chk("expm1", x, StrictMath.expm1(Math.min(x, 50)), Math.expm1(Math.min(x, 50)));
            chk("sqrt", x, StrictMath.sqrt(x), Math.sqrt(x));
            chk("cbrt", x, StrictMath.cbrt(x), Math.cbrt(x));
            chk("sin", x, StrictMath.sin(x), Math.sin(x));
            chk("cos", x, StrictMath.cos(x), Math.cos(x));
            chk("tan", x, StrictMath.tan(x), Math.tan(x));
            chk("atan", x, StrictMath.atan(x), Math.atan(x));
            chk("sinh", x, StrictMath.sinh(Math.min(x, 50)), Math.sinh(Math.min(x, 50)));
            chk("cosh", x, StrictMath.cosh(Math.min(x, 50)), Math.cosh(Math.min(x, 50)));
            chk("tanh", x, StrictMath.tanh(x), Math.tanh(x));
            chk("ceil", x, StrictMath.ceil(x), Math.ceil(x));
            chk("floor", x, StrictMath.floor(x), Math.floor(x));
            chk("rint", x, StrictMath.rint(x), Math.rint(x));
            if (x <= 1) { chk("asin", x, StrictMath.asin(x), Math.asin(x)); chk("acos", x, StrictMath.acos(x), Math.acos(x)); }
            chk("pow", x, StrictMath.pow(x, 1.7), Math.pow(x, 1.7));
            chk("atan2", x, StrictMath.atan2(x, 0.3), Math.atan2(x, 0.3));
            chk("hypot", x, StrictMath.hypot(x, 0.3), Math.hypot(x, 0.3));
            chk("IEEEremainder", x, StrictMath.IEEEremainder(x, 0.7), Math.IEEEremainder(x, 0.7));
        }
        if (bad.length() > 0) throw new AssertionError(bad.length() > 1500 ? bad.substring(0, 1500) : bad);
    }
    public void testMathLogKnown() {
        assertEquals("Math.log(e)", 1.0, Math.log(Math.E), 1e-12);
        assertEquals("Math.log(0.5)", -0.6931471805599453, Math.log(0.5), 1e-12);
    }
}
