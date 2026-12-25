package com.jbr.selftest.tests;

import android.content.pm.IPackageManager;
import android.hardware.fingerprint.IFingerprintService;
import android.hardware.fingerprint.IFingerprintServiceReceiver;
import android.os.Binder;
import android.os.IBinder;
import android.os.ServiceManager;

import com.android.internal.widget.JbrFingerprintRules;
import com.jbr.selftest.JbrCheck;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * jbr [AC233]: fingerprint. The rules run everywhere; "Without" needs an image without a fingerprint HAL (phone, default
 * simulator), "Guarded" one with it (JBR_QEMU_FP=true). Run as shell, not root.
 */
public class FingerprintTests {
    public void testKeyguardNeedsACredential() {
        long day = 24 * 60 * 60 * 1000L;
        assertFalse("after boot or lock now", JbrFingerprintRules.keyguardAllowed(day, -1, false, false));
        assertTrue("after the PIN", JbrFingerprintRules.keyguardAllowed(day, 0, false, false));
        assertTrue("before 72 h", JbrFingerprintRules.keyguardAllowed(3 * day - 1, 0, false, false));
        assertFalse("after 72 h", JbrFingerprintRules.keyguardAllowed(3 * day, 0, false, false));
        assertFalse("lockout", JbrFingerprintRules.keyguardAllowed(day, 0, true, false));
        assertFalse("admin", JbrFingerprintRules.keyguardAllowed(day, 0, false, true));
        assertFalse("time before the unlock", JbrFingerprintRules.keyguardAllowed(1, 2, false, false));
    }

    public void testFiveWrongFingersLockOutForThirtySeconds() {
        JbrFingerprintRules rules = new JbrFingerprintRules();
        for (int i = 1; i < 5; i++) assertFalse("try " + i, rules.fail(1000));
        assertFalse("four tries", rules.isLockedOut(1000));
        assertTrue("fifth", rules.fail(1000));
        assertTrue("during", rules.isLockedOut(30999));
        assertFalse("over", rules.isLockedOut(31000));
        assertFalse("counts from zero again", rules.fail(31000));
        rules.reset();
    }

    public void testWithoutASensorNothingExists() throws Exception {
        if (ServiceManager.getService("fingerprint") != null) JbrCheck.skip("this image has a sensor");
        IPackageManager packages = IPackageManager.Stub.asInterface(ServiceManager.getService("package"));
        assertFalse("feature", packages.hasSystemFeature("android.hardware.fingerprint"));
        assertEquals("canAuthenticate", 12, new android.hardware.biometrics.BiometricManager().canAuthenticate());
        assertFalse("detected", new android.hardware.fingerprint.FingerprintManager().isHardwareDetected());
    }

    public void testGuardedAgainstEveryoneButTheSystem() throws Exception {
        IBinder binder = ServiceManager.getService("fingerprint");
        if (binder == null) JbrCheck.skip("no sensor");
        if (android.os.Process.myUid() == 0 || android.os.Process.myUid() == 1000) JbrCheck.skip("running as system");
        assertTrue("feature", IPackageManager.Stub.asInterface(ServiceManager.getService("package"))
                .hasSystemFeature("android.hardware.fingerprint"));
        final IFingerprintService service = IFingerprintService.Stub.asInterface(binder);
        final IBinder token = new Binder();
        final IFingerprintServiceReceiver receiver = new IFingerprintServiceReceiver.Stub() {
            public void onEnrollResult(int remaining) { }
            public void onAcquired(int acquired) { }
            public void onAuthenticationSucceeded(int userId) { }
            public void onAuthenticationFailed() { }
            public void onError(int error) { }
        };
        guarded("enroll", new JbrCheck.Block() {
            public void run() throws Throwable { service.enroll(token, receiver, 0); }
        });
        guarded("ids", new JbrCheck.Block() {
            public void run() throws Throwable { service.getFingerIds(0); }
        });
        guarded("name", new JbrCheck.Block() {
            public void run() throws Throwable { service.getFingerName(0, 1); }
        });
        guarded("rename", new JbrCheck.Block() {
            public void run() throws Throwable { service.rename(0, 1, "x"); }
        });
        guarded("remove", new JbrCheck.Block() {
            public void run() throws Throwable { service.remove(0, 1); }
        });
        guarded("keyguard", new JbrCheck.Block() {
            public void run() throws Throwable { service.keyguardAuthenticate(token, receiver, 0); }
        });
        guarded("credential", new JbrCheck.Block() {
            public void run() throws Throwable { service.keyguardCredentialEntered(0); }
        });
        guarded("require", new JbrCheck.Block() {
            public void run() throws Throwable { service.keyguardRequireCredential(); }
        });
        guarded("removed", new JbrCheck.Block() {
            public void run() throws Throwable { service.credentialRemoved(0); }
        });
        guarded("another package", new JbrCheck.Block() {
            public void run() throws Throwable { service.hasEnrolledFingerprints("com.android.settings"); }
        });
    }

    private static void guarded(String what, JbrCheck.Block call) {
        assertThrows(what, SecurityException.class, call);
    }
}
