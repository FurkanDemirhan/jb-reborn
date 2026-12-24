package com.jbr.selftest.tests;

import android.app.AppGlobals;
import android.content.pm.IPackageManager;
import android.os.Process;

import com.android.internal.app.JbrAppPerms;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC206]: "only while in use", the usage overview and the storage rule's inputs. Changes nothing on the device. */
public class RuntimePrivacyTests {

    public void testStates() {
        assertTrue("fg", JbrAppPerms.isForegroundState(JbrAppPerms.STATE_FOREGROUND));
        assertTrue("fg forever", JbrAppPerms.isForegroundState(JbrAppPerms.STATE_FOREGROUND_FOREVER));
        assertFalse("granted is not fg", JbrAppPerms.isForegroundState(JbrAppPerms.STATE_GRANTED));
        assertTrue("fg is granted", JbrAppPerms.isGrantedState(JbrAppPerms.STATE_FOREGROUND));
        assertFalse("denied", JbrAppPerms.isGrantedState(JbrAppPerms.STATE_DENIED));
        assertTrue("location", JbrAppPerms.isStateOf(JbrAppPerms.LOCATION, JbrAppPerms.STATE_FOREGROUND));
        assertFalse("camera", JbrAppPerms.isStateOf(JbrAppPerms.CAMERA, JbrAppPerms.STATE_FOREGROUND));
        assertFalse("unmanaged", JbrAppPerms.isStateOf(JbrAppPerms.LOCATION, JbrAppPerms.STATE_UNMANAGED));
    }

    public void testUnmanagedIsNeverBlocked() throws Exception {
        final IPackageManager pm = AppGlobals.getPackageManager();
        assertFalse("own uid", pm.jbrIsBackgroundLocationBlocked(Process.myUid()));
        assertEquals("background permission", "android",
                pm.getPermissionInfo(JbrAppPerms.BACKGROUND_LOCATION, 0).packageName);
    }

    /** As shell or root; an app uid gets SecurityException. */
    public void testUsageAndArguments() throws Exception {
        final IPackageManager pm = AppGlobals.getPackageManager();
        for (String line : pm.jbrGetPermissionUsage()) {
            assertEquals(line, 3, line.split(" ").length);
        }
        assertThrows("while in use is for location only", RuntimeException.class, () -> {
            pm.jbrSetPermissionState("com.android.settings", JbrAppPerms.CAMERA, JbrAppPerms.STATE_FOREGROUND, 0);
            return;
        });
    }
}
