package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.util.DisplayMetrics;

/**
 * Self-tests for the public API of {@link android.util.DisplayMetrics}.
 * These run without a Context, so only the value-object behaviour is checked.
 */
public class UtilAndroidDisplayMetricsTests {

    private static DisplayMetrics base() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 480;
        m.heightPixels = 800;
        m.density = 1.5f;
        m.densityDpi = 240;
        m.scaledDensity = 1.8f;
        m.xdpi = 240.5f;
        m.ydpi = 241.5f;
        m.noncompatWidthPixels = 481;
        m.noncompatHeightPixels = 801;
        m.noncompatDensity = 1.6f;
        m.noncompatDensityDpi = 241;
        m.noncompatScaledDensity = 1.9f;
        m.noncompatXdpi = 242.5f;
        m.noncompatYdpi = 243.5f;
        return m;
    }

    // ------------------------------------------------------------------
    // Public constants
    // ------------------------------------------------------------------

    public void testDensityLowConstant() {
        assertTrue("DENSITY_LOW must be 120", DisplayMetrics.DENSITY_LOW == 120);
    }

    public void testDensityMediumConstant() {
        assertTrue("DENSITY_MEDIUM must be 160", DisplayMetrics.DENSITY_MEDIUM == 160);
    }

    public void testDensityTvConstant() {
        assertTrue("DENSITY_TV must be 213", DisplayMetrics.DENSITY_TV == 213);
    }

    public void testDensityHighConstant() {
        assertTrue("DENSITY_HIGH must be 240", DisplayMetrics.DENSITY_HIGH == 240);
    }

    public void testDensityXhighConstant() {
        assertTrue("DENSITY_XHIGH must be 320", DisplayMetrics.DENSITY_XHIGH == 320);
    }

    public void testDensityXxhighConstant() {
        assertTrue("DENSITY_XXHIGH must be 480", DisplayMetrics.DENSITY_XXHIGH == 480);
    }

    public void testDensityDefaultIsMedium() {
        assertTrue("DENSITY_DEFAULT must equal DENSITY_MEDIUM",
                DisplayMetrics.DENSITY_DEFAULT == DisplayMetrics.DENSITY_MEDIUM);
    }

    public void testDeviceDensityIsPositive() {
        assertTrue("DENSITY_DEVICE must be positive",
                DisplayMetrics.DENSITY_DEVICE > 0);
    }

    // ------------------------------------------------------------------
    // Fields and constructor
    // ------------------------------------------------------------------

    public void testNewMetricsHasZeroPrimitiveFields() {
        DisplayMetrics m = new DisplayMetrics();
        assertTrue("widthPixels default", m.widthPixels == 0);
        assertTrue("heightPixels default", m.heightPixels == 0);
        assertTrue("density default", m.density == 0.0f);
        assertTrue("densityDpi default", m.densityDpi == 0);
        assertTrue("scaledDensity default", m.scaledDensity == 0.0f);
        assertTrue("xdpi default", m.xdpi == 0.0f);
        assertTrue("ydpi default", m.ydpi == 0.0f);
    }

    public void testNewMetricsHasZeroNoncompatFields() {
        DisplayMetrics m = new DisplayMetrics();
        assertTrue("noncompatWidthPixels default", m.noncompatWidthPixels == 0);
        assertTrue("noncompatHeightPixels default", m.noncompatHeightPixels == 0);
        assertTrue("noncompatDensity default", m.noncompatDensity == 0.0f);
        assertTrue("noncompatDensityDpi default", m.noncompatDensityDpi == 0);
        assertTrue("noncompatScaledDensity default", m.noncompatScaledDensity == 0.0f);
        assertTrue("noncompatXdpi default", m.noncompatXdpi == 0.0f);
        assertTrue("noncompatYdpi default", m.noncompatYdpi == 0.0f);
    }

    public void testFieldsArePubliclyMutable() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 11;
        m.heightPixels = 22;
        m.density = 1.25f;
        m.densityDpi = 200;
        m.scaledDensity = 1.5f;
        m.xdpi = 100.5f;
        m.ydpi = 101.5f;
        assertTrue("widthPixels mutable", m.widthPixels == 11);
        assertTrue("heightPixels mutable", m.heightPixels == 22);
        assertTrue("density mutable", m.density == 1.25f);
        assertTrue("densityDpi mutable", m.densityDpi == 200);
        assertTrue("scaledDensity mutable", m.scaledDensity == 1.5f);
        assertTrue("xdpi mutable", m.xdpi == 100.5f);
        assertTrue("ydpi mutable", m.ydpi == 101.5f);
    }

    public void testNoncompatFieldsArePubliclyMutable() {
        DisplayMetrics m = new DisplayMetrics();
        m.noncompatWidthPixels = 31;
        m.noncompatHeightPixels = 32;
        m.noncompatDensity = 1.75f;
        m.noncompatDensityDpi = 280;
        m.noncompatScaledDensity = 1.85f;
        m.noncompatXdpi = 281.5f;
        m.noncompatYdpi = 282.5f;
        assertTrue("noncompatWidthPixels mutable", m.noncompatWidthPixels == 31);
        assertTrue("noncompatHeightPixels mutable", m.noncompatHeightPixels == 32);
        assertTrue("noncompatDensity mutable", m.noncompatDensity == 1.75f);
        assertTrue("noncompatDensityDpi mutable", m.noncompatDensityDpi == 280);
        assertTrue("noncompatScaledDensity mutable", m.noncompatScaledDensity == 1.85f);
        assertTrue("noncompatXdpi mutable", m.noncompatXdpi == 281.5f);
        assertTrue("noncompatYdpi mutable", m.noncompatYdpi == 282.5f);
    }

    public void testWidthAndHeightAreIndependent() {
        DisplayMetrics m = new DisplayMetrics();
        m.widthPixels = 100;
        m.heightPixels = 200;
        m.widthPixels = 300;
        assertTrue("widthPixels changed", m.widthPixels == 300);
        assertTrue("heightPixels unchanged", m.heightPixels == 200);
    }

    public void testDensityAndDensityDpiAreIndependent() {
        DisplayMetrics m = new DisplayMetrics();
        m.density = 1.5f;
        m.densityDpi = 240;
        m.density = 2.0f;
        assertTrue("density changed", m.density == 2.0f);
        assertTrue("densityDpi unchanged", m.densityDpi == 240);
    }

    public void testScaledDensityIsIndependent() {
        DisplayMetrics m = new DisplayMetrics();
        m.density = 1.0f;
        m.scaledDensity = 1.2f;
        m.density = 1.5f;
        assertTrue("density changed", m.density == 1.5f);
        assertTrue("scaledDensity unchanged", m.scaledDensity == 1.2f);
    }

    public void testXdpiAndYdpiAreIndependent() {
        DisplayMetrics m = new DisplayMetrics();
        m.xdpi = 160.0f;
        m.ydpi = 170.0f;
        m.xdpi = 180.0f;
        assertTrue("xdpi changed", m.xdpi == 180.0f);
        assertTrue("ydpi unchanged", m.ydpi == 170.0f);
    }

    // ------------------------------------------------------------------
    // setTo(DisplayMetrics)
    // ------------------------------------------------------------------

    public void testSetToCopiesWidthAndHeight() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("widthPixels copied", dst.widthPixels == src.widthPixels);
        assertTrue("heightPixels copied", dst.heightPixels == src.heightPixels);
    }

    public void testSetToCopiesDensityAndDensityDpi() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("density copied", dst.density == src.density);
        assertTrue("densityDpi copied", dst.densityDpi == src.densityDpi);
    }

    public void testSetToCopiesScaledDensity() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("scaledDensity copied", dst.scaledDensity == src.scaledDensity);
    }

    public void testSetToCopiesXdpiAndYdpi() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("xdpi copied", dst.xdpi == src.xdpi);
        assertTrue("ydpi copied", dst.ydpi == src.ydpi);
    }

    public void testSetToCopiesNoncompatWidthAndHeight() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("noncompatWidthPixels copied",
                dst.noncompatWidthPixels == src.noncompatWidthPixels);
        assertTrue("noncompatHeightPixels copied",
                dst.noncompatHeightPixels == src.noncompatHeightPixels);
    }

    public void testSetToCopiesNoncompatDensityAndDpi() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("noncompatDensity copied",
                dst.noncompatDensity == src.noncompatDensity);
        assertTrue("noncompatDensityDpi copied",
                dst.noncompatDensityDpi == src.noncompatDensityDpi);
    }

    public void testSetToCopiesNoncompatScaledDensity() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("noncompatScaledDensity copied",
                dst.noncompatScaledDensity == src.noncompatScaledDensity);
    }

    public void testSetToCopiesNoncompatXdpiAndYdpi() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("noncompatXdpi copied", dst.noncompatXdpi == src.noncompatXdpi);
        assertTrue("noncompatYdpi copied", dst.noncompatYdpi == src.noncompatYdpi);
    }

    public void testSetToDoesNotModifySource() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("source unchanged", src.equals(base()));
    }

    public void testSetToSelfIsNoOp() {
        DisplayMetrics m = base();
        m.setTo(m);
        assertTrue("self setTo preserves value", m.equals(base()));
    }

    public void testSetToOverwritesExistingValues() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.widthPixels = 1;
        dst.heightPixels = 2;
        dst.density = 9.0f;
        dst.densityDpi = 999;
        dst.scaledDensity = 8.0f;
        dst.xdpi = 7.0f;
        dst.ydpi = 6.0f;
        dst.noncompatWidthPixels = 5;
        dst.noncompatHeightPixels = 4;
        dst.noncompatDensity = 3.0f;
        dst.noncompatDensityDpi = 2;
        dst.noncompatScaledDensity = 1.0f;
        dst.noncompatXdpi = 0.5f;
        dst.noncompatYdpi = 0.25f;
        dst.setTo(src);
        assertTrue("setTo overwrites all fields", dst.equals(src));
    }

    public void testSetToMakesEqualsTrue() {
        DisplayMetrics src = base();
        DisplayMetrics dst = new DisplayMetrics();
        dst.setTo(src);
        assertTrue("setTo result equals source", src.equals(dst));
    }

    public void testSetToFromDefaultsEqualsDefaults() {
        DisplayMetrics defaults = new DisplayMetrics();
        defaults.setToDefaults();
        DisplayMetrics copy = new DisplayMetrics();
        copy.setTo(defaults);
        assertTrue("setTo(defaults) equals defaults", copy.equals(defaults));
    }

    // ------------------------------------------------------------------
    // setToDefaults()
    // ------------------------------------------------------------------

    public void testSetToDefaultsZeroesSize() {
        DisplayMetrics m = base();
        m.setToDefaults();
        assertTrue("widthPixels reset", m.widthPixels == 0);
        assertTrue("heightPixels reset", m.heightPixels == 0);
    }

    public void testSetToDefaultsSetsDensityDpiToDeviceDensity() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        assertTrue("densityDpi is DENSITY_DEVICE",
                m.densityDpi == DisplayMetrics.DENSITY_DEVICE);
    }

    public void testSetToDefaultsSetsDensityFromDeviceDensity() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        float expected = DisplayMetrics.DENSITY_DEVICE
                / (float) DisplayMetrics.DENSITY_DEFAULT;
        assertTrue("density is DENSITY_DEVICE / DENSITY_DEFAULT",
                Math.abs(m.density - expected) < 0.0001f);
    }

    public void testSetToDefaultsSetsScaledDensityEqualDensity() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        assertTrue("scaledDensity equals density", m.scaledDensity == m.density);
    }

    public void testSetToDefaultsSetsXdpiAndYdpi() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        assertTrue("xdpi is DENSITY_DEVICE", m.xdpi == (float) DisplayMetrics.DENSITY_DEVICE);
        assertTrue("ydpi is DENSITY_DEVICE", m.ydpi == (float) DisplayMetrics.DENSITY_DEVICE);
    }

    public void testSetToDefaultsMirrorsNoncompatFields() {
        DisplayMetrics m = new DisplayMetrics();
        m.setToDefaults();
        assertTrue("noncompatWidthPixels mirrors widthPixels",
                m.noncompatWidthPixels == m.widthPixels);
        assertTrue("noncompatHeightPixels mirrors heightPixels",
                m.noncompatHeightPixels == m.heightPixels);
        assertTrue("noncompatDensity mirrors density",
                m.noncompatDensity == m.density);
        assertTrue("noncompatDensityDpi mirrors densityDpi",
                m.noncompatDensityDpi == m.densityDpi);
        assertTrue("noncompatScaledDensity mirrors scaledDensity",
                m.noncompatScaledDensity == m.scaledDensity);
        assertTrue("noncompatXdpi mirrors xdpi", m.noncompatXdpi == m.xdpi);
        assertTrue("noncompatYdpi mirrors ydpi", m.noncompatYdpi == m.ydpi);
    }

    public void testSetToDefaultsResetsCustomValues() {
        DisplayMetrics m = base();
        m.setToDefaults();
        assertTrue("widthPixels reset from custom", m.widthPixels == 0);
        assertTrue("heightPixels reset from custom", m.heightPixels == 0);
        assertTrue("densityDpi reset from custom",
                m.densityDpi == DisplayMetrics.DENSITY_DEVICE);
    }

    public void testSetToDefaultsIsIdempotent() {
        DisplayMetrics first = new DisplayMetrics();
        first.setToDefaults();
        DisplayMetrics second = new DisplayMetrics();
        second.setToDefaults();
        assertTrue("setToDefaults is deterministic", first.equals(second));
    }

    // ------------------------------------------------------------------
    // equals(Object)
    // ------------------------------------------------------------------

    public void testEqualsObjectNullIsFalse() {
        assertFalse("equals(null) must be false", base().equals((Object) null));
    }

    public void testEqualsObjectNonMetricsIsFalse() {
        assertFalse("equals(String) must be false", base().equals((Object) "not metrics"));
    }

    public void testEqualsObjectSameInstanceTrue() {
        DisplayMetrics m = base();
        assertTrue("same instance equals itself", m.equals((Object) m));
    }

    public void testEqualsObjectEqualMetricsTrue() {
        assertTrue("equal metrics compare equal", base().equals((Object) base()));
    }

    public void testEqualsObjectDetectsWidthDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.widthPixels++;
        assertFalse("equals(Object) must detect widthPixels", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsHeightDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.heightPixels++;
        assertFalse("equals(Object) must detect heightPixels", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsDensityDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.density += 0.1f;
        assertFalse("equals(Object) must detect density", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsDensityDpiDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.densityDpi++;
        assertFalse("equals(Object) must detect densityDpi", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsScaledDensityDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.scaledDensity += 0.1f;
        assertFalse("equals(Object) must detect scaledDensity", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsXdpiDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.xdpi += 0.1f;
        assertFalse("equals(Object) must detect xdpi", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsYdpiDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.ydpi += 0.1f;
        assertFalse("equals(Object) must detect ydpi", a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatWidthDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatWidthPixels++;
        assertFalse("equals(Object) must detect noncompatWidthPixels",
                a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatHeightDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatHeightPixels++;
        assertFalse("equals(Object) must detect noncompatHeightPixels",
                a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatDensityDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatDensity += 0.1f;
        assertFalse("equals(Object) must detect noncompatDensity",
                a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatDensityDpiDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatDensityDpi++;
        assertFalse("equals(Object) must detect noncompatDensityDpi",
                a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatScaledDensityDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatScaledDensity += 0.1f;
        assertFalse("equals(Object) must detect noncompatScaledDensity",
                a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatXdpiDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatXdpi += 0.1f;
        assertFalse("equals(Object) must detect noncompatXdpi",
                a.equals((Object) b));
    }

    public void testEqualsObjectDetectsNoncompatYdpiDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatYdpi += 0.1f;
        assertFalse("equals(Object) must detect noncompatYdpi",
                a.equals((Object) b));
    }

    public void testEqualsObjectIsSymmetric() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        assertTrue("a equals b", a.equals((Object) b));
        assertTrue("b equals a", b.equals((Object) a));
    }

    // ------------------------------------------------------------------
    // equals(DisplayMetrics)
    // ------------------------------------------------------------------

    public void testEqualsMetricsSameInstanceTrue() {
        DisplayMetrics m = base();
        assertTrue("same instance equals itself", m.equals(m));
    }

    public void testEqualsMetricsEqualTrue() {
        assertTrue("equal metrics compare equal", base().equals(base()));
    }

    public void testEqualsMetricsDetectsScaledDensityDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.scaledDensity += 0.1f;
        assertFalse("equals(DisplayMetrics) must detect scaledDensity", a.equals(b));
    }

    public void testEqualsMetricsDetectsNoncompatScaledDensityDifference() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatScaledDensity += 0.1f;
        assertFalse("equals(DisplayMetrics) must detect noncompatScaledDensity",
                a.equals(b));
    }

    public void testEqualsMetricsAgreesWithEqualsObject() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        assertTrue("equals(Object) agrees with equals(DisplayMetrics)",
                a.equals((Object) b) == a.equals(b));
    }

    // ------------------------------------------------------------------
    // hashCode()
    // ------------------------------------------------------------------

    public void testHashCodeUsesWidthHeightDensityDpi() {
        DisplayMetrics m = base();
        long expected = (long) 480 * 800 * 240;
        assertEquals("hashCode is widthPixels * heightPixels * densityDpi",
                expected, (long) m.hashCode());
    }

    public void testHashCodeEqualObjectsAgree() {
        assertEquals("equal objects must have equal hashCode",
                (long) base().hashCode(), (long) base().hashCode());
    }

    public void testHashCodeIgnoresDensity() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.density = 9.5f;
        assertEquals("hashCode ignores density", (long) a.hashCode(), (long) b.hashCode());
    }

    public void testHashCodeIgnoresScaledDensity() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.scaledDensity = 9.5f;
        assertEquals("hashCode ignores scaledDensity", (long) a.hashCode(),
                (long) b.hashCode());
    }

    public void testHashCodeIgnoresXdpiAndYdpi() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.xdpi = 9.5f;
        b.ydpi = 9.5f;
        assertEquals("hashCode ignores xdpi/ydpi", (long) a.hashCode(),
                (long) b.hashCode());
    }

    public void testHashCodeIgnoresNoncompatFields() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.noncompatWidthPixels = 1;
        b.noncompatHeightPixels = 2;
        b.noncompatDensity = 3.5f;
        b.noncompatDensityDpi = 4;
        b.noncompatScaledDensity = 5.5f;
        b.noncompatXdpi = 6.5f;
        b.noncompatYdpi = 7.5f;
        assertEquals("hashCode ignores noncompat fields", (long) a.hashCode(),
                (long) b.hashCode());
    }

    public void testHashCodeChangesWithWidth() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.widthPixels++;
        assertTrue("hashCode should change with widthPixels",
                a.hashCode() != b.hashCode());
    }

    public void testHashCodeChangesWithHeight() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.heightPixels++;
        assertTrue("hashCode should change with heightPixels",
                a.hashCode() != b.hashCode());
    }

    public void testHashCodeChangesWithDensityDpi() {
        DisplayMetrics a = base();
        DisplayMetrics b = base();
        b.densityDpi++;
        assertTrue("hashCode should change with densityDpi",
                a.hashCode() != b.hashCode());
    }

    public void testHashCodeZeroWhenWidthIsZero() {
        DisplayMetrics m = base();
        m.widthPixels = 0;
        assertTrue("hashCode is zero when widthPixels is zero", m.hashCode() == 0);
    }

    // ------------------------------------------------------------------
    // toString()
    // ------------------------------------------------------------------

    public void testToStringStartsWithClassName() {
        assertTrue("toString starts with DisplayMetrics{",
                base().toString().startsWith("DisplayMetrics{"));
    }

    public void testToStringContainsAllReportedFields() {
        String s = base().toString();
        assertTrue("toString contains density", s.contains("density=1.5"));
        assertTrue("toString contains width", s.contains("width=480"));
        assertTrue("toString contains height", s.contains("height=800"));
        assertTrue("toString contains scaledDensity", s.contains("scaledDensity=1.8"));
        assertTrue("toString contains xdpi", s.contains("xdpi=240.5"));
        assertTrue("toString contains ydpi", s.contains("ydpi=241.5"));
    }

    public void testToStringEndsWithBrace() {
        assertTrue("toString ends with }", base().toString().endsWith("}"));
    }

    public void testToStringDoesNotContainNoncompatFields() {
        assertFalse("toString must not mention noncompat fields",
                base().toString().contains("noncompat"));
    }

    public void testToStringExactForSimpleMetrics() {
        DisplayMetrics m = new DisplayMetrics();
        m.density = 1.0f;
        m.widthPixels = 2;
        m.heightPixels = 3;
        m.scaledDensity = 1.0f;
        m.xdpi = 4.0f;
        m.ydpi = 5.0f;
        assertEquals("toString exact",
                "DisplayMetrics{density=1.0, width=2, height=3, scaledDensity=1.0, xdpi=4.0, ydpi=5.0}",
                m.toString());
    }

    public void testToStringReflectsMutation() {
        DisplayMetrics m = new DisplayMetrics();
        String before = m.toString();
        m.widthPixels = 77;
        String after = m.toString();
        assertFalse("toString must change after mutation", before.equals(after));
        assertTrue("toString reflects new width", after.contains("width=77"));
    }
}
