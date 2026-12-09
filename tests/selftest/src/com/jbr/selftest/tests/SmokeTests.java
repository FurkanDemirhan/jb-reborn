package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/** harness smoke test: if these fail the harness or the runtime is broken, not the compat layer */
public class SmokeTests {
    public void testArithmetic() { assertEquals("1+1", 2, 1 + 1); }
    public void testStrings() { assertEquals("concat", "ab", "a" + "b"); }
    public void testThrows() { assertThrows("npe", NullPointerException.class, new Block() { public void run() { Object o = null; o.hashCode(); } }); }
    public void testSdkIsSeventeen() { assertEquals("SDK_INT stays 17 by policy", 17, android.os.Build.VERSION.SDK_INT); }
}
