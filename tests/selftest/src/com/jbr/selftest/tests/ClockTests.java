package com.jbr.selftest.tests;

import android.os.SystemClock;

import static com.jbr.selftest.JbrCheck.assertTrue;

public class ClockTests {
    // libcore built without HAVE_POSIX_CLOCKS returned the wall clock here
    public void testNanoTimeIsTheUptimeClock() {
        long before = SystemClock.uptimeMillis();
        long nano = System.nanoTime() / 1000000;
        long after = SystemClock.uptimeMillis();
        assertTrue("nanoTime " + nano + " ms, uptime " + before + ".." + after, nano >= before - 1 && nano <= after + 1);
    }
}
