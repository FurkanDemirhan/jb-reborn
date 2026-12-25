package com.jbr.nfctest;

import android.nfc.cardemulation.HostApduService;
import android.os.Bundle;
import android.util.Log;

/** Answers every command with its own length and 9000. */
public class CardService extends HostApduService {
    @Override
    public byte[] processCommandApdu(byte[] apdu, Bundle extras) {
        Log.i("JbrNfcTest", "command of " + apdu.length + " bytes");
        return new byte[] { (byte) apdu.length, (byte) 0x90, 0x00 };
    }

    @Override
    public void onDeactivated(int reason) {
        Log.i("JbrNfcTest", "deactivated " + reason);
    }
}
