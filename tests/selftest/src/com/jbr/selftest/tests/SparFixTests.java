package com.jbr.selftest.tests;

import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.*;

/** Data saver's unrestricted apps (API 24) and the "send text messages" switch (API 23): the pure rules. */
public class SparFixTests {
    private static final int REJECT = 1;   // NetworkPolicyManager.POLICY_REJECT_METERED_BACKGROUND
    private static final int ALLOW = 4;    // NetworkPolicyManager.POLICY_ALLOW_METERED_BACKGROUND

    private static boolean rejects(int policy, boolean foreground, boolean saver) throws Exception {
        Method m = Class.forName("android.net.NetworkPolicyManager")
                .getDeclaredMethod("jbrRejectsMetered", int.class, boolean.class, boolean.class);
        return (Boolean) m.invoke(null, policy, foreground, saver);
    }

    private static int status(int policy, boolean saver) throws Exception {
        Method m = Class.forName("android.net.NetworkPolicyManager")
                .getDeclaredMethod("jbrRestrictStatus", int.class, boolean.class);
        return (Integer) m.invoke(null, policy, saver);
    }

    public void testDataSaverLeavesAllowedAppsAlone() throws Exception {
        assertTrue("saver blocks the background", rejects(0, false, true));
        assertFalse("allowed app", rejects(ALLOW, false, true));
        assertFalse("foreground is never blocked", rejects(0, true, true));
        assertFalse("saver off", rejects(0, false, false));
        assertTrue("restricted app, saver off", rejects(REJECT, false, false));
        assertTrue("restricting wins over allowing", rejects(REJECT | ALLOW, false, true));
    }

    public void testRestrictBackgroundStatus() throws Exception {
        assertEquals("disabled", 1, status(0, false));
        assertEquals("whitelisted", 2, status(ALLOW, true));
        assertEquals("enabled", 3, status(0, true));
        assertEquals("restricted app", 3, status(REJECT, false));
    }

    public void testSendSwitchIsSeparateFromRead() throws Exception {
        Method m = Class.forName("com.android.internal.app.JbrAppPerms")
                .getMethod("contains", String.class, String.class, String.class);
        assertTrue("send off", (Boolean) m.invoke(null, "a.b/sms_send", "a.b", "sms_send"));
        assertFalse("read still on", (Boolean) m.invoke(null, "a.b/sms_send", "a.b", "sms"));
        assertFalse("read off does not stop sending", (Boolean) m.invoke(null, "a.b/sms", "a.b", "sms_send"));
    }
}
