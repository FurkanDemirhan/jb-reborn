package com.jbr.nfctest;

import android.app.Activity;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.os.Bundle;
import android.util.Log;

/** Reader mode for NFC-A while in front; logs what it sees. */
public class ReaderActivity extends Activity implements NfcAdapter.ReaderCallback {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        NfcAdapter adapter = NfcAdapter.getDefaultAdapter(this);
        if (adapter == null) {
            Log.i("JbrNfcTest", "no NFC");
            finish();
            return;
        }
        adapter.enableReaderMode(this, this, NfcAdapter.FLAG_READER_NFC_A, null);
    }

    @Override
    public void onTagDiscovered(Tag tag) {
        Ndef ndef = Ndef.get(tag);
        Log.i("JbrNfcTest", "tag " + tag + (ndef == null ? "" : " " + ndef.getCachedNdefMessage()));
    }
}
