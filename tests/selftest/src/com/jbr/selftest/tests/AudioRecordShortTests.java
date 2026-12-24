package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

/** AC193: read(short[]) aborted the whole app on ART. Nothing that is recorded is kept or looked at. */
public class AudioRecordShortTests {
    public void testReadShorts() {
        AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.MIC, 8000, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, 16000);
        try {
            if (mic.getState() != AudioRecord.STATE_INITIALIZED) return;   // emulator without a microphone
            mic.startRecording();
            assertEquals(400, mic.read(new short[900], 100, 400));
            assertEquals(400, mic.read(new byte[900], 100, 400));
        } finally {
            mic.release();
        }
    }
}
