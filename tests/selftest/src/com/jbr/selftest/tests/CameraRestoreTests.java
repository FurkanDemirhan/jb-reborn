package com.jbr.selftest.tests;

import android.graphics.Camera;

import static com.jbr.selftest.JbrCheck.*;

/** AC236: a crash here ends the whole test program, which the runner reports. */
public class CameraRestoreTests {
    public void testRestoreWithoutSave() throws Exception {
        for (int i = 0; i < 200; i++) {
            Camera c = new Camera();
            c.restore();
            c.save(); c.translate(1, 2, 3); c.restore();
            c.restore();
            c.rotateX(10);
        }
        System.gc(); System.runFinalization();
        Camera c = new Camera();
        c.setLocation(0, 0, -8);
        assertTrue("location", Math.abs(c.getLocationZ() + 8f) < 0.001f);
    }
}
