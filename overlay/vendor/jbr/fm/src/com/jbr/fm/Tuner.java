package com.jbr.fm;

/** The jbr_fm HAL (jni/jbr_fm.h). Call from one thread only. */
final class Tuner {
    static final int ROUTE_OFF = 0;
    static final int ROUTE_HEADSET = 1;
    static final int ROUTE_SPEAKER = 2;
    static final int EVENT_RDS = 1;
    static final int EVENT_STEREO = 2;

    static {
        System.loadLibrary("jbrfm_jni");
    }

    static native int powerUp(int lowKhz, int highKhz, int stepKhz);
    static native void powerDown();
    static native int tune(int khz);
    static native int signal();
    static native int seekSignal();
    static native int setAudio(int route, int volume);
    /** out = { type, stereo, A, B, C, D }; returns 1, 0 (no event) or < 0 (chip gone). */
    static native int readEvent(int[] out);
}
