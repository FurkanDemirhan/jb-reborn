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

    private int mUsage = USAGE_UNKNOWN, mContentType = CONTENT_TYPE_UNKNOWN, mFlags, mCapturePolicy = ALLOW_CAPTURE_BY_ALL;
    private AudioAttributes() { }

    public int getUsage() { return mUsage; }
    public int getContentType() { return mContentType; }
    public int getFlags() { return mFlags; }
    public int getAllowedCapturePolicy() { return mCapturePolicy; }
    public boolean areHapticChannelsMuted() { return true; }

    /** Stream type used for volume control of this sound (as AudioAttributes.toLegacyStreamType on API 21+). */
    public int getVolumeControlStream() { return toLegacyStreamType(this); }

    /** @hide */
    public static int toLegacyStreamType(AudioAttributes aa) {
        switch (aa.mUsage) {
            case USAGE_VOICE_COMMUNICATION: return AudioManager.STREAM_VOICE_CALL;
            case USAGE_VOICE_COMMUNICATION_SIGNALLING: return AudioManager.STREAM_DTMF;
            case USAGE_ALARM: return AudioManager.STREAM_ALARM;
            case USAGE_NOTIFICATION_RINGTONE: return AudioManager.STREAM_RING;
            case USAGE_NOTIFICATION: case USAGE_NOTIFICATION_COMMUNICATION_REQUEST: case USAGE_NOTIFICATION_COMMUNICATION_INSTANT:
            case USAGE_NOTIFICATION_COMMUNICATION_DELAYED: case USAGE_NOTIFICATION_EVENT: return AudioManager.STREAM_NOTIFICATION;
            case USAGE_ASSISTANCE_SONIFICATION: return AudioManager.STREAM_SYSTEM;
            default: return AudioManager.STREAM_MUSIC;
        }
    }

    public static class Builder {
        private final AudioAttributes mA = new AudioAttributes();
        public Builder() { }
        public Builder(AudioAttributes aa) { mA.mUsage = aa.mUsage; mA.mContentType = aa.mContentType; mA.mFlags = aa.mFlags; mA.mCapturePolicy = aa.mCapturePolicy; }
        public AudioAttributes build() {
            AudioAttributes a = new AudioAttributes();
            a.mUsage = mA.mUsage; a.mContentType = mA.mContentType; a.mFlags = mA.mFlags; a.mCapturePolicy = mA.mCapturePolicy;
            return a;
        }
        public Builder setUsage(int usage) { mA.mUsage = usage; return this; }
        public Builder setContentType(int contentType) { mA.mContentType = contentType; return this; }
        public Builder setFlags(int flags) { mA.mFlags |= flags; return this; }
        public Builder setAllowedCapturePolicy(int policy) { mA.mCapturePolicy = policy; return this; }
        public Builder setHapticChannelsMuted(boolean muted) { return this; }
        public Builder setLegacyStreamType(int streamType) {
            switch (streamType) {
                case AudioManager.STREAM_VOICE_CALL: mA.mContentType = CONTENT_TYPE_SPEECH; mA.mUsage = USAGE_VOICE_COMMUNICATION; break;
                case AudioManager.STREAM_SYSTEM: mA.mContentType = CONTENT_TYPE_SONIFICATION; mA.mUsage = USAGE_ASSISTANCE_SONIFICATION; break;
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
    @Override public String toString() { return "AudioAttributes: usage=" + mUsage + " content=" + mContentType + " flags=0x" + Integer.toHexString(mFlags); }

    public int describeContents() { return 0; }
    public void writeToParcel(Parcel dest, int flags) { dest.writeInt(mUsage); dest.writeInt(mContentType); dest.writeInt(mFlags); dest.writeInt(mCapturePolicy); }
    public static final Parcelable.Creator<AudioAttributes> CREATOR = new Parcelable.Creator<AudioAttributes>() {
        public AudioAttributes createFromParcel(Parcel in) {
            AudioAttributes a = new AudioAttributes(); a.mUsage = in.readInt(); a.mContentType = in.readInt(); a.mFlags = in.readInt(); a.mCapturePolicy = in.readInt(); return a;
        }
        public AudioAttributes[] newArray(int size) { return new AudioAttributes[size]; }
    };
}
