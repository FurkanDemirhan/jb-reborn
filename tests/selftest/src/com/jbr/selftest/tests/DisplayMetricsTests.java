package com.jbr.selftest.tests;

import android.util.DisplayMetrics;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class DisplayMetricsTests {

    private static void assertNear(String msg, float expected, float actual) {
        assertTrue(msg + " expected " + expected + " got " + actual,
                Math.abs(expected - actual) < 0.0001f);
    }

    public void testDensityConstants() {
        assertEquals("DENSITY_LOW", 120, DisplayMetrics.DENSITY_LOW);
        assertEquals("DENSITY_MEDIUM", 160, DisplayMetrics.DENSITY_MEDIUM);
        assertEquals("DENSITY_TV", 213, DisplayMetrics.DENSITY_TV);
        assertEquals("DENSITY_HIGH", 240, DisplayMetrics.DENSITY_HIGH);
        assertEquals("DENSITY_XHIGH", 320, DisplayMetrics.DENSITY_XHIGH);
        assertEquals("DENSITY_XXHIGH", 480, DisplayMetrics.DENSITY_XXHIGH);
        assertEquals("DENSITY_DEFAULT is MEDIUM",
                DisplayMetrics.DENSITY_MEDIUM, DisplayMetrics.DENSITY_DEFAULT);
    }

    public void testDeviceDensityStable() {
        // read by reflection: javac inlines the constant of the 4.2 stub jar (0) into the test
        int stable;
        try { stable = DisplayMetrics.class.getField("DENSITY_DEVICE_STABLE").getInt(null); } catch (Exception e) { throw new RuntimeException(e); }
        assertEquals("DENSITY_DEVICE_STABLE equals DENSITY_DEVICE", DisplayMetrics.DENSITY_DEVICE, stable);
    }

    public void testSetToCopiesAllFields() {
        DisplayMetrics src = new DisplayMetrics();
        src.widthPixels = 480;
        src.heightPixels = 800;
        src.density = 1.5f;
        src.densityDpi = 240;
        src.scaledDensity = 1.7f;
        src.xdpi = 200.0f;
        src.ydpi = 201.0f;
        src.noncompatWidthPixels = 400;
        src.noncompatHeightPixels = 700;
        src.noncompatDensity = 1.2f;
        src.noncompatDensityDpi = 200;
        src.noncompatScaledDensity = 1.3f;
        src.noncompatXdpi = 190.0f;
        src.noncompatYdpi = 191.0f;

        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);

        assertEquals("widthPixels", 480, dst.widthPixels);
        assertEquals("heightPixels", 800, dst.heightPixels);
        assertNear("density", 1.5f, dst.density);
        assertEquals("densityDpi", 240, dst.densityDpi);
        assertNear("scaledDensity", 1.7f, dst.scaledDensity);
        assertNear("xdpi", 200.0f, dst.xdpi);
        assertNear("ydpi", 201.0f, dst.ydpi);
        assertEquals("noncompatWidthPixels", 400, dst.noncompatWidthPixels);
        assertEquals("noncompatHeightPixels", 700, dst.noncompatHeightPixels);
        assertNear("noncompatDensity", 1.2f, dst.noncompatDensity);
        assertEquals("noncompatDensityDpi", 200, dst.noncompatDensityDpi);
        assertNear("noncompatScaledDensity", 1.3f, dst.noncompatScaledDensity);
        assertNear("noncompatXdpi", 190.0f, dst.noncompatXdpi);
        assertNear("noncompatYdpi", 191.0f, dst.noncompatYdpi);
        assertTrue("equals after setTo", src.equals(dst));
    }

    public void testSetToDefaults() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        assertEquals("widthPixels", 0, m.widthPixels);
        assertEquals("heightPixels", 0, m.heightPixels);
        assertEquals("densityDpi", DisplayMetrics.DENSITY_DEVICE, m.densityDpi);
        assertNear("density", DisplayMetrics.DENSITY_DEVICE / 160.0f, m.density);
        assertNear("scaledDensity equals density", m.density, m.scaledDensity);
        assertNear("xdpi", (float) DisplayMetrics.DENSITY_DEVICE, m.xdpi);
        assertNear("ydpi", (float) DisplayMetrics.DENSITY_DEVICE, m.ydpi);
        assertEquals("noncompatWidthPixels", 0, m.noncompatWidthPixels);
        assertEquals("noncompatHeightPixels", 0, m.noncompatHeightPixels);
        assertNear("noncompatDensity", m.density, m.noncompatDensity);
        assertEquals("noncompatDensityDpi", m.densityDpi, m.noncompatDensityDpi);
    }

    public void testEqualsSeesScaledDensity() {
        DisplayMetrics a = new DisplayMetrics();
        a.setToDefaults();
        DisplayMetrics b = new DisplayMetrics();
        b.setToDefaults();
        b.scaledDensity = a.scaledDensity + 1.0f;
        assertFalse("equals sees scaledDensity", a.equals(b));
        assertTrue("equalsPhysical ignores scaledDensity", a.equalsPhysical(b));
    }

    public void testEqualsObjectOverload() {
        DisplayMetrics a = new DisplayMetrics();
        a.setToDefaults();
        DisplayMetrics b = new DisplayMetrics();
        b.setToDefaults();
        assertTrue("equals(Object)", a.equals((Object) b));
        assertFalse("equals(Object) with wrong type", a.equals((Object) "x"));
    }

    public void testEqualsNull() {
        assertFalse("equals(null)", new DisplayMetrics().equals(null));
    }

    public void testEqualsPhysicalNull() {
        assertFalse("equalsPhysical(null)", new DisplayMetrics().equalsPhysical(null));
    }

    public void testEqualsPhysicalIgnoresScaledDensityOnly() {
        DisplayMetrics a = new DisplayMetrics();
        a.setToDefaults();
        DisplayMetrics b = new DisplayMetrics();
        b.setToDefaults();
        b.widthPixels = a.widthPixels + 1;
        assertFalse("equalsPhysical sees width", a.equalsPhysical(b));
    }

    public void testHashCode() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 3;
        m.heightPixels = 4;
        m.densityDpi = 5;
        assertEquals("hashCode = w*h*dpi", 3 * 4 * 5, m.hashCode());
    }

    public void testToString() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 10;
        m.heightPixels = 20;
        m.density = 1.0f;
        m.scaledDensity = 1.0f;
        String s = m.toString();
        assertTrue("starts with class name, was " + s, s.startsWith("DisplayMetrics{"));
        assertTrue("contains width, was " + s, s.indexOf("width=10") >= 0);
        assertTrue("contains height, was " + s, s.indexOf("height=20") >= 0);
    }
}
