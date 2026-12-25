/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.media;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * jbr [compat API 21], hand-written (the generated stub's Builder.build() returned null): usage / content type / flags of a sound,
 * mapped to the 4.2 stream types for volume and routing.
 */
public final class AudioAttributes implements Parcelable {
    public static final int CONTENT_TYPE_UNKNOWN = 0, CONTENT_TYPE_SPEECH = 1, CONTENT_TYPE_MUSIC = 2, CONTENT_TYPE_MOVIE = 3, CONTENT_TYPE_SONIFICATION = 4;
    public static final int USAGE_UNKNOWN = 0, USAGE_MEDIA = 1, USAGE_VOICE_COMMUNICATION = 2, USAGE_VOICE_COMMUNICATION_SIGNALLING = 3,
            USAGE_ALARM = 4, USAGE_NOTIFICATION = 5, USAGE_NOTIFICATION_RINGTONE = 6, USAGE_NOTIFICATION_COMMUNICATION_REQUEST = 7,
            USAGE_NOTIFICATION_COMMUNICATION_INSTANT = 8, USAGE_NOTIFICATION_COMMUNICATION_DELAYED = 9, USAGE_NOTIFICATION_EVENT = 10,
            USAGE_ASSISTANCE_ACCESSIBILITY = 11, USAGE_ASSISTANCE_NAVIGATION_GUIDANCE = 12, USAGE_ASSISTANCE_SONIFICATION = 13,
            USAGE_GAME = 14, USAGE_ASSISTANT = 16;
    public static final int FLAG_AUDIBILITY_ENFORCED = 0x1, FLAG_HW_AV_SYNC = 0x10, FLAG_LOW_LATENCY = 0x100;
    public static final int ALLOW_CAPTURE_BY_ALL = 1, ALLOW_CAPTURE_BY_SYSTEM = 2, ALLOW_CAPTURE_BY_NONE = 3;

    private static final int FLAG_MUTE_HAPTIC = 0x800;
    private static final int FLAG_SCO = 0x4, FLAG_BEACON = 0x8;
    private static final String[] USAGE_NAMES = { "USAGE_UNKNOWN", "USAGE_MEDIA", "USAGE_VOICE_COMMUNICATION",
            "USAGE_VOICE_COMMUNICATION_SIGNALLING", "USAGE_ALARM", "USAGE_NOTIFICATION", "USAGE_NOTIFICATION_RINGTONE",
            "USAGE_NOTIFICATION_COMMUNICATION_REQUEST", "USAGE_NOTIFICATION_COMMUNICATION_INSTANT",
            "USAGE_NOTIFICATION_COMMUNICATION_DELAYED", "USAGE_NOTIFICATION_EVENT", "USAGE_ASSISTANCE_ACCESSIBILITY",
            "USAGE_ASSISTANCE_NAVIGATION_GUIDANCE", "USAGE_ASSISTANCE_SONIFICATION", "USAGE_GAME", "USAGE_VIRTUAL_SOURCE",
            "USAGE_ASSISTANT" };
    private static final String[] CONTENT_TYPE_NAMES = { "CONTENT_TYPE_UNKNOWN", "CONTENT_TYPE_SPEECH", "CONTENT_TYPE_MUSIC",
            "CONTENT_TYPE_MOVIE", "CONTENT_TYPE_SONIFICATION" };

    private int mUsage = USAGE_UNKNOWN, mContentType = CONTENT_TYPE_UNKNOWN, mFlags, mCapturePolicy = ALLOW_CAPTURE_BY_ALL;
    // Android 10 default is muted; kept apart from mFlags so getFlags() only reports public flags.
    private boolean mHapticMuted = true;
    private AudioAttributes() { }

    public int getUsage() { return mUsage; }
    public int getContentType() { return mContentType; }
    // Android 10 reports only the public flags (AudioAttributes.FLAG_ALL_PUBLIC)
    public int getFlags() { return mFlags & (FLAG_AUDIBILITY_ENFORCED | FLAG_HW_AV_SYNC | FLAG_LOW_LATENCY); }
    public int getAllowedCapturePolicy() { return mCapturePolicy; }
    public boolean areHapticChannelsMuted() { return mHapticMuted; }

    /** Stream type used for volume control of this sound (as AudioAttributes.toLegacyStreamType on API 21+). */
    public int getVolumeControlStream() {
        final int stream = toLegacyStreamType(this);   // jbr [AC204]: DTMF and SCO use the call volume
        return stream == AudioManager.STREAM_DTMF || stream == 6 /* BLUETOOTH_SCO */ ? AudioManager.STREAM_VOICE_CALL : stream;
    }

    /** @hide jbr [AC208]: the TTS stream while it has its own volume (AudioService), else music as before */
    public static int jbrAccessibilityStream() {
        return android.os.SystemProperties.getBoolean("sys.jbr.a11y_volume", false)
                ? 9 /* STREAM_TTS */ : AudioManager.STREAM_MUSIC;
    }

    /** @hide */
    public static int toLegacyStreamType(AudioAttributes aa) {
        if ((aa.mFlags & FLAG_SCO) != 0) return 6;   // jbr [AC204]: STREAM_BLUETOOTH_SCO
        switch (aa.mUsage) {
            case USAGE_VOICE_COMMUNICATION: return AudioManager.STREAM_VOICE_CALL;
            case USAGE_VOICE_COMMUNICATION_SIGNALLING: return AudioManager.STREAM_DTMF;
            case USAGE_ALARM: return AudioManager.STREAM_ALARM;
            case USAGE_NOTIFICATION_RINGTONE: return AudioManager.STREAM_RING;
            case USAGE_NOTIFICATION: case USAGE_NOTIFICATION_COMMUNICATION_REQUEST: case USAGE_NOTIFICATION_COMMUNICATION_INSTANT:
            case USAGE_NOTIFICATION_COMMUNICATION_DELAYED: case USAGE_NOTIFICATION_EVENT: return AudioManager.STREAM_NOTIFICATION;
            case USAGE_ASSISTANCE_SONIFICATION: return AudioManager.STREAM_SYSTEM;
            case USAGE_ASSISTANCE_ACCESSIBILITY: return jbrAccessibilityStream();
            default: return AudioManager.STREAM_MUSIC;
        }
    }

    public static class Builder {
        private final AudioAttributes mA = new AudioAttributes();
        public Builder() { }
        public Builder(AudioAttributes aa) { mA.mUsage = aa.mUsage; mA.mContentType = aa.mContentType; mA.mFlags = aa.mFlags; mA.mCapturePolicy = aa.mCapturePolicy; mA.mHapticMuted = aa.mHapticMuted; }
        public AudioAttributes build() {
            AudioAttributes a = new AudioAttributes();
            a.mUsage = mA.mUsage; a.mContentType = mA.mContentType; a.mFlags = mA.mFlags; a.mCapturePolicy = mA.mCapturePolicy; a.mHapticMuted = mA.mHapticMuted;
            return a;
        }
        // Android 10 setUsage: a value outside the usage constants (0..16) becomes USAGE_UNKNOWN
        public Builder setUsage(int usage) { mA.mUsage = usage >= USAGE_UNKNOWN && usage <= USAGE_ASSISTANT ? usage : USAGE_UNKNOWN; return this; }
        // Android 10: an unknown content type becomes CONTENT_TYPE_UNKNOWN (valid values are 0..4)
        public Builder setContentType(int contentType) { mA.mContentType = contentType >= CONTENT_TYPE_UNKNOWN && contentType <= CONTENT_TYPE_SONIFICATION ? contentType : CONTENT_TYPE_UNKNOWN; return this; }
        public Builder setFlags(int flags) { mA.mFlags |= flags; return this; }
        public Builder setAllowedCapturePolicy(int policy) { mA.mCapturePolicy = policy; return this; }
        public Builder setHapticChannelsMuted(boolean muted) { mA.mHapticMuted = muted; return this; }
        public Builder setLegacyStreamType(int streamType) {
            // Android 10: the accessibility stream was never a playback stream type
            if (streamType == AudioManager.STREAM_ACCESSIBILITY) {
                throw new IllegalArgumentException("STREAM_ACCESSIBILITY is not a legacy stream "
                        + "type that was used for audio playback");
            }
            return setInternalLegacyStreamType(streamType);
        }
        // Android 10 setInternalLegacyStreamType: no check; AudioTrack and Ringtone map their own stream types with it
        Builder setInternalLegacyStreamType(int streamType) {
            switch (streamType) {
                case AudioManager.STREAM_VOICE_CALL: mA.mContentType = CONTENT_TYPE_SPEECH; mA.mUsage = USAGE_VOICE_COMMUNICATION; break;
                // jbr [AC204]: 7 (SYSTEM_ENFORCED), 6 (BLUETOOTH_SCO) and 9 (TTS) as in Android 10
                case 7: mA.mFlags |= FLAG_AUDIBILITY_ENFORCED;   // fall through
                case AudioManager.STREAM_SYSTEM: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_ASSISTANCE_SONIFICATION; break;
                case 6: mA.mContentType = CONTENT_TYPE_SPEECH; mA.mUsage = USAGE_VOICE_COMMUNICATION; mA.mFlags |= FLAG_SCO; break;
                case 9: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_UNKNOWN; mA.mFlags |= FLAG_BEACON; break;
                case AudioManager.STREAM_RING: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_NOTIFICATION_RINGTONE; break;
                case AudioManager.STREAM_ALARM: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_ALARM; break;
                case AudioManager.STREAM_NOTIFICATION: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_NOTIFICATION; break;
                case AudioManager.STREAM_DTMF: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_VOICE_COMMUNICATION_SIGNALLING; break;
                default: mA.mContentType = CONTENT_TYPE_MUSIC; mA.mUsage = USAGE_MEDIA;
            }
            return this;
        }
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof AudioAttributes)) return false;
        AudioAttributes a = (AudioAttributes) o;
        return a.mUsage == mUsage && a.mContentType == mContentType && a.mFlags == mFlags && a.mCapturePolicy == mCapturePolicy;
    }
    @Override public int hashCode() { return ((mUsage * 31 + mContentType) * 31 + mFlags) * 31 + mCapturePolicy; }
    // Same layout as Android 10 toString(); tags are never set here, so they are always empty.
    @Override public String toString() {
        int flags = mFlags | (mHapticMuted ? FLAG_MUTE_HAPTIC : 0);
        return "AudioAttributes: usage=" + (mUsage >= 0 && mUsage < USAGE_NAMES.length ? USAGE_NAMES[mUsage] : "unknown usage " + mUsage)
                + " content=" + (mContentType >= 0 && mContentType < CONTENT_TYPE_NAMES.length ? CONTENT_TYPE_NAMES[mContentType] : "unknown content type " + mContentType)
                + " flags=0x" + Integer.toHexString(flags).toUpperCase() + " tags= bundle=null";
    }

    public int describeContents() { return 0; }
    public void writeToParcel(Parcel dest, int flags) { dest.writeInt(mUsage); dest.writeInt(mContentType); dest.writeInt(mFlags); dest.writeInt(mCapturePolicy); dest.writeInt(mHapticMuted ? 1 : 0); }
    public static final Parcelable.Creator<AudioAttributes> CREATOR = new Parcelable.Creator<AudioAttributes>() {
        public AudioAttributes createFromParcel(Parcel in) {
            AudioAttributes a = new AudioAttributes(); a.mUsage = in.readInt(); a.mContentType = in.readInt(); a.mFlags = in.readInt(); a.mCapturePolicy = in.readInt(); a.mHapticMuted = in.readInt() != 0; return a;
        }
        public AudioAttributes[] newArray(int size) { return new AudioAttributes[size]; }
    };
}
