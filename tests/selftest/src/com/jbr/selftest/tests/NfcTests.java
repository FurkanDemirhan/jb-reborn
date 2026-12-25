package com.jbr.selftest.tests;

import android.content.ComponentName;
import android.content.pm.IPackageManager;
import android.nfc.INfcAdapter;
import android.nfc.INfcCardEmulation;
import android.nfc.NfcAdapter;
import android.nfc.cardemulation.AidGroup;
import android.os.IBinder;
import android.os.ServiceManager;

import com.jbr.selftest.JbrCheck;

import java.util.Arrays;

import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * jbr [AC234]: NFC. "Without" needs an image without the chip (phone, default simulator), "Guarded" one with the fake
 * chip (JBR_QEMU_NFC=true). Run as shell, not root.
 */
public class NfcTests {
    private static boolean feature(String name) throws Exception {
        return IPackageManager.Stub.asInterface(ServiceManager.getService("package")).hasSystemFeature(name);
    }

    public void testBadAidsNeverMakeAGroup() {
        new AidGroup(Arrays.asList("A000000004"), "other");   // 5 bytes: the shortest allowed
        for (final String bad : new String[] { "A0000000", "A0000000041", "G000000004101" }) {
            assertThrows(bad, IllegalArgumentException.class, new JbrCheck.Block() {
                public void run() throws Throwable { new AidGroup(Arrays.asList(bad), "other"); }
            });
        }
    }

    public void testWithoutAChipNothingExists() throws Exception {
        if (ServiceManager.getService("nfc") != null) JbrCheck.skip("this image has NFC");
        assertFalse("nfc", feature("android.hardware.nfc"));
        assertFalse("hce", feature("android.hardware.nfc.hce"));
        assertThrows("no adapter", UnsupportedOperationException.class, new JbrCheck.Block() {
            public void run() throws Throwable { NfcAdapter.getDefaultAdapter(); }
        });
    }

    public void testGuardedAgainstOtherApps() throws Exception {
        IBinder binder = ServiceManager.getService("nfc");
        if (binder == null) JbrCheck.skip("no NFC");
        if (android.os.Process.myUid() == 0) JbrCheck.skip("running as root");
        assertTrue("nfc", feature("android.hardware.nfc"));
        assertTrue("hce", feature("android.hardware.nfc.hce"));
        final INfcCardEmulation cards = INfcAdapter.Stub.asInterface(binder).getNfcCardEmulationInterface();
        final ComponentName other = new ComponentName("com.jbr.nfctest", "com.jbr.nfctest.CardService");
        assertThrows("another app's AIDs", SecurityException.class, new JbrCheck.Block() {
            public void run() throws Throwable {
                cards.registerAidGroupForService(0, other,
                        new AidGroup(Arrays.asList("F0010203040506"), "payment"));
            }
        });
    }
}
