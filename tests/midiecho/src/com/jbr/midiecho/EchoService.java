package com.jbr.midiecho;

import android.media.midi.MidiDeviceService;
import android.media.midi.MidiReceiver;

import java.io.IOException;

public class EchoService extends MidiDeviceService {
    @Override
    public MidiReceiver[] onGetInputPortReceivers() {
        return new MidiReceiver[] { new MidiReceiver() {
            @Override
            public void onSend(byte[] msg, int offset, int count, long timestamp) throws IOException {
                getOutputPortReceivers()[0].send(msg, offset, count, timestamp);
            }
        } };
    }
}
