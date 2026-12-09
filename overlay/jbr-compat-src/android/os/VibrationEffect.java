/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.os;

/**
 * jbr [compat API 26], hand-written: a vibration as on/off timings (the 4.2 vibrator has no amplitude control:
 * amplitude 0 segments are pauses, every other amplitude is "on"). Played by Vibrator.vibrate(VibrationEffect).
 */
public class VibrationEffect implements Parcelable {
    public static final int DEFAULT_AMPLITUDE = -1;
    public static final int EFFECT_CLICK = 0, EFFECT_DOUBLE_CLICK = 1, EFFECT_TICK = 2, EFFECT_HEAVY_CLICK = 5;
    private final long[] mPattern;   // off, on, off, on ... (Vibrator.vibrate(long[], int) format)
    private final int mRepeat;

    private VibrationEffect(long[] pattern, int repeat) { mPattern = pattern; mRepeat = repeat; }

    public static VibrationEffect createOneShot(long milliseconds, int amplitude) {
        if (milliseconds <= 0) throw new IllegalArgumentException("Timing must be > 0");
        return new VibrationEffect(new long[] { 0, amplitude == 0 ? 0 : milliseconds }, -1);
    }
    public static VibrationEffect createWaveform(long[] timings, int repeat) { return new VibrationEffect(timings.clone(), repeat); }
    public static VibrationEffect createWaveform(long[] timings, int[] amplitudes, int repeat) {
        // merge consecutive segments of equal on/off state into the off,on,off,on format
        java.util.ArrayList<Long> out = new java.util.ArrayList<Long>(); boolean on = false; long acc = 0;
        for (int i = 0; i < timings.length; i++) {
            boolean segOn = amplitudes[i] != 0;
            if (segOn == on) { acc += timings[i]; } else { out.add(acc); acc = timings[i]; on = segOn; }
        }
        out.add(acc);
        long[] p = new long[out.size()]; for (int i = 0; i < p.length; i++) p[i] = out.get(i);
        return new VibrationEffect(p, repeat >= 0 ? Math.min(repeat, p.length - 1) : -1);
    }
    public static VibrationEffect createPredefined(int effectId) {
        switch (effectId) {
            case EFFECT_DOUBLE_CLICK: return new VibrationEffect(new long[] { 0, 30, 100, 30 }, -1);
            case EFFECT_TICK: return new VibrationEffect(new long[] { 0, 10 }, -1);
            case EFFECT_HEAVY_CLICK: return new VibrationEffect(new long[] { 0, 50 }, -1);
            default: return new VibrationEffect(new long[] { 0, 20 }, -1);
        }
    }

    /** @hide */
    public long[] jbrPattern() { return mPattern; }
    /** @hide */
    public int jbrRepeat() { return mRepeat; }

    public int describeContents() { return 0; }
    public void writeToParcel(Parcel out, int flags) { out.writeLongArray(mPattern); out.writeInt(mRepeat); }
    public static final Parcelable.Creator<VibrationEffect> CREATOR = new Parcelable.Creator<VibrationEffect>() {
        public VibrationEffect createFromParcel(Parcel in) { return new VibrationEffect(in.createLongArray(), in.readInt()); }
        public VibrationEffect[] newArray(int size) { return new VibrationEffect[size]; }
    };
}
