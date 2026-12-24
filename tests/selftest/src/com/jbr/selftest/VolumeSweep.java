package com.jbr.selftest;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioSystem;
import android.media.AudioTrack;
import android.media.MediaRecorder;

/**
 * Loudness of every music volume step, heard by the phone's own microphone. Only levels are computed, no sound is kept.
 * usage: adb shell CLASSPATH=/data/local/tmp/jbrselftest.jar app_process /system/bin com.jbr.selftest.VolumeSweep
 */
public class VolumeSweep {
    private static final int RATE = 44100;
    private static final double HZ = 1000;

    /** Level of the 1 kHz part only (Goertzel), so that room noise hardly counts. */
    private static double level(short[] s, int n) {
        double k = 2 * Math.cos(2 * Math.PI * HZ / RATE), a = 0, b = 0;
        for (int i = 0; i < n; i++) {
            double c = s[i] + k * a - b;
            b = a;
            a = c;
        }
        return 20 * Math.log10(Math.sqrt(Math.max(1e-9, a * a + b * b - k * a * b)) / n * 2 / 32768 + 1e-9);
    }

    private static int read(AudioRecord mic, short[] out) {
        byte[] b = new byte[out.length * 2];
        int n = Math.max(0, mic.read(b, 0, b.length)) / 2;
        java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(out, 0, n);
        return n;
    }

    public static void main(String[] args) throws Exception {
        int stream = AudioManager.STREAM_MUSIC;
        int device = AudioSystem.getDevicesForStream(stream);
        int before = AudioSystem.getStreamVolumeIndex(stream, device);
        short[] tone = new short[RATE];
        for (int i = 0; i < tone.length; i++) tone[i] = (short) (8000 * Math.sin(2 * Math.PI * HZ * i / RATE));
        AudioTrack track = new AudioTrack(stream, RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                tone.length * 2, AudioTrack.MODE_STATIC);
        track.write(tone, 0, tone.length);
        track.setLoopPoints(0, tone.length, -1);
        AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, RATE);
        short[] in = new short[RATE / 5];
        System.out.println("device 0x" + Integer.toHexString(device) + ", step before " + before);
        try {
            mic.startRecording();
            track.play();
            for (int step = 0; step <= 15; step++) {
                AudioSystem.setStreamVolumeIndex(stream, step, device);
                for (int skip = 0; skip < 3; skip++) read(mic, in);
                int n = read(mic, in);
                System.out.println("step " + step + "  " + Math.round(level(in, n)) + " dB");
            }
        } finally {
            AudioSystem.setStreamVolumeIndex(stream, before, device);
            track.release();
            mic.release();
        }
        System.exit(0);
    }
}
