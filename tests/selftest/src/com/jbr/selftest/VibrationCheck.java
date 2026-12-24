package com.jbr.selftest;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import java.io.FileOutputStream;
import java.io.RandomAccessFile;

/**
 * Does the motor really move? Compares rest and vibration with the motion sensor and the microphone. Only levels are computed.
 * usage (root): adb shell CLASSPATH=/data/local/tmp/jbrselftest.jar app_process /system/bin com.jbr.selftest.VibrationCheck
 */
public class VibrationCheck {
    private static final int RATE = 8000;

    private static double shake() throws Exception {
        long end = System.currentTimeMillis() + 900;
        double[] sum = new double[3], sq = new double[3];
        int n = 0;
        while (System.currentTimeMillis() < end) {
            RandomAccessFile f = new RandomAccessFile("/sys/class/sensors/accelerometer_sensor/raw_data", "r");
            String[] v = f.readLine().trim().split("[, ]+");
            f.close();
            for (int i = 0; i < 3; i++) {
                double x = Double.parseDouble(v[i]);
                sum[i] += x;
                sq[i] += x * x;
            }
            n++;
            Thread.sleep(3);
        }
        double var = 0;
        for (int i = 0; i < 3; i++) var += sq[i] / n - sum[i] / n * (sum[i] / n);
        return Math.sqrt(Math.max(0, var));
    }

    /** Loudness of the band where small motors run (120-280 Hz). */
    private static double hum(short[] s, int n) {
        double power = 0;
        for (int hz = 120; hz <= 280; hz += 2) {
            double k = 2 * Math.cos(2 * Math.PI * hz / RATE), a = 0, b = 0;
            for (int i = 0; i < n; i++) {
                double c = s[i] + k * a - b;
                b = a;
                a = c;
            }
            power += (a * a + b * b - k * a * b) / n / n;
        }
        return 10 * Math.log10(power + 1e-3);
    }

    private static void motor(int ms) throws Exception {
        FileOutputStream f = new FileOutputStream("/sys/class/timed_output/vibrator/enable");
        f.write(Integer.toString(ms).getBytes());
        f.close();
    }

    private static int read(AudioRecord mic, short[] out) {
        byte[] b = new byte[out.length * 2];
        int n = Math.max(0, mic.read(b, 0, b.length)) / 2;
        java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(out, 0, n);
        return n;
    }

    public static void main(String[] args) throws Exception {
        AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, RATE * 4);
        short[] in = new short[RATE];
        try {
            mic.startRecording();
            read(mic, in);
            for (int round = 0; round < 3; round++) {
                for (int on = 0; on < 2; on++) {
                    motor(on * 1500);
                    Thread.sleep(200);
                    double shake = shake();
                    read(mic, in);
                    System.out.println((on == 1 ? "motor on   " : "at rest    ") + "shake " + Math.round(shake * 10) / 10.0
                            + "  hum " + Math.round(hum(in, in.length)) + " dB");
                    motor(0);
                    Thread.sleep(400);
                }
            }
        } finally {
            motor(0);
            mic.release();
        }
        System.exit(0);
    }
}
