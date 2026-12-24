package com.jbr.selftest.tests;

import android.app.AppGlobals;
import android.content.pm.IPackageManager;

import com.android.internal.app.JbrAppPerms;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC200]: runtime permissions, the parts without UI. Changes nothing on the device. */
public class RuntimePermissionTests {

    public void testGroups() {
        assertEquals("storage", "storage", JbrAppPerms.runtimeGroup("android.permission.WRITE_EXTERNAL_STORAGE"));
        assertEquals("contacts", "contacts", JbrAppPerms.runtimeGroup("android.permission.READ_CONTACTS"));
        assertEquals("camera", "camera", JbrAppPerms.runtimeGroup("android.permission.CAMERA"));
        assertEquals("voicemail", "phone",
                JbrAppPerms.runtimeGroup("com.android.voicemail.permission.ADD_VOICEMAIL"));
        assertNull("normal", JbrAppPerms.runtimeGroup("android.permission.INTERNET"));
        assertNull("own accounts", JbrAppPerms.runtimeGroup("android.permission.GET_ACCOUNTS"));
        assertNull("foreign prefix", JbrAppPerms.runtimeGroup("com.example.permission.CAMERA"));
        assertNull("short", JbrAppPerms.runtimeGroup("CAMERA"));
        assertNull("null", JbrAppPerms.runtimeGroup(null));
        for (String group : JbrAppPerms.RUNTIME_GROUPS) assertTrue(group, JbrAppPerms.isRuntimeGroup(group));
        assertFalse("sms_send is no runtime group", JbrAppPerms.isRuntimeGroup(JbrAppPerms.SMS_SEND));
    }

    public void testSystemAppsAreNotManaged() throws Exception {
        final IPackageManager pm = AppGlobals.getPackageManager();
        assertEquals("state", JbrAppPerms.STATE_UNMANAGED,
                pm.jbrGetPermissionState("com.android.settings", JbrAppPerms.CAMERA, 0));
        assertFalse("rationale",
                JbrAppPerms.shouldShowRationale("com.android.settings", "android.permission.CAMERA"));
    }

    /** As shell or root; an app uid gets SecurityException for all of these. */
    public void testBadArguments() {
        final IPackageManager pm = AppGlobals.getPackageManager();
        assertThrows("group", RuntimeException.class,
                () -> set(pm, "com.android.settings", "nothing", JbrAppPerms.STATE_GRANTED));
        assertThrows("state", RuntimeException.class,
                () -> set(pm, "com.android.settings", JbrAppPerms.CAMERA, 7));
        assertThrows("package", RuntimeException.class,
                () -> set(pm, "no.such.package", JbrAppPerms.CAMERA, JbrAppPerms.STATE_GRANTED));
    }

    private static void set(IPackageManager pm, String pkg, String group, int state) throws Exception {
        pm.jbrSetPermissionState(pkg, group, state, 0);
    }
}
