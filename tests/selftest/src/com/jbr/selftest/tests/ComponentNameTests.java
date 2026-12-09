package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ComponentName;
import android.os.Parcel;

public class ComponentNameTests {

    private static final String PKG = "com.example";
    private static final String CLS = "com.example.Main";

    public void testPackageAndClass() {
        ComponentName name = new ComponentName(PKG, CLS);
        assertEquals("package", PKG, name.getPackageName());
        assertEquals("class", CLS, name.getClassName());
    }

    public void testShortClassName() {
        assertEquals("short class", ".Main", new ComponentName(PKG, CLS).getShortClassName());
    }

    public void testShortClassNameWithoutPackagePrefix() {
        assertEquals("class without prefix", "other.Main", new ComponentName(PKG, "other.Main").getShortClassName());
    }

    public void testFlattenToString() {
        assertEquals("flatten", "com.example/com.example.Main", new ComponentName(PKG, CLS).flattenToString());
    }

    public void testFlattenToShortString() {
        assertEquals("flatten short", "com.example/.Main", new ComponentName(PKG, CLS).flattenToShortString());
    }

    public void testUnflattenFull() {
        ComponentName name = ComponentName.unflattenFromString("com.example/com.example.Main");
        assertNotNull("unflatten full", name);
        assertEquals("package", PKG, name.getPackageName());
        assertEquals("class", CLS, name.getClassName());
    }

    public void testUnflattenShort() {
        ComponentName name = ComponentName.unflattenFromString("com.example/.Main");
        assertNotNull("unflatten short", name);
        assertEquals("package", PKG, name.getPackageName());
        assertEquals("expanded class", CLS, name.getClassName());
    }

    public void testUnflattenNoSlash() {
        assertNull("no slash gives null", ComponentName.unflattenFromString("com.example"));
    }

    public void testUnflattenEmptyClass() {
        assertNull("empty class gives null", ComponentName.unflattenFromString("com.example/"));
    }

    public void testEquals() {
        assertEquals("equal component names", new ComponentName(PKG, CLS), new ComponentName(PKG, CLS));
    }

    public void testNotEquals() {
        assertFalse("different class", new ComponentName(PKG, CLS).equals(new ComponentName(PKG, "com.example.Other")));
    }

    public void testHashCode() {
        assertEquals("hash code", new ComponentName(PKG, CLS).hashCode(), new ComponentName(PKG, CLS).hashCode());
    }

    public void testCompareToPackage() {
        assertTrue("package order",
                new ComponentName("com.a", "com.a.Main").compareTo(new ComponentName("com.b", "com.b.Main")) < 0);
    }

    public void testCompareToClass() {
        assertTrue("class order",
                new ComponentName(PKG, "com.example.A").compareTo(new ComponentName(PKG, "com.example.B")) < 0);
    }

    public void testParcelRoundTrip() {
        ComponentName name = new ComponentName(PKG, CLS);
        Parcel parcel = Parcel.obtain();
        try {
            name.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            ComponentName copy = ComponentName.CREATOR.createFromParcel(parcel);
            assertEquals("parcel round trip", name, copy);
        } finally {
            parcel.recycle();
        }
    }
}
