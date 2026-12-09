/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.media;

import android.os.Handler;

/**
 * jbr [compat API 26], hand-written (the generated Builder.build() returned null): an audio focus request, served by
 * AudioManager.requestAudioFocus(AudioFocusRequest) through the 4.2 listener/stream API.
 */
public final class AudioFocusRequest {
    private final int mFocusGain;
    private final AudioManager.OnAudioFocusChangeListener mListener;
    private final Handler mHandler;
    private final AudioAttributes mAttributes;
    private final boolean mPauseWhenDucked, mDelayedFocusGain, mAcceptsDelayedFocus;

    private AudioFocusRequest(Builder b) {
        mFocusGain = b.mFocusGain; mListener = b.mListener; mHandler = b.mHandler; mAttributes = b.mAttributes;
        mPauseWhenDucked = b.mPauseWhenDucked; mDelayedFocusGain = b.mDelayedFocusGain; mAcceptsDelayedFocus = b.mAcceptsDelayedFocus;
    }

    public int getFocusGain() { return mFocusGain; }
    public AudioAttributes getAudioAttributes() { return mAttributes; }
    public boolean willPauseWhenDucked() { return mPauseWhenDucked; }
    public boolean acceptsDelayedFocusGain() { return mAcceptsDelayedFocus; }
    /** @hide */
    public AudioManager.OnAudioFocusChangeListener getOnAudioFocusChangeListener() { return mListener; }
    /** @hide */
    public Handler getOnAudioFocusChangeListenerHandler() { return mHandler; }

    public static final class Builder {
        private int mFocusGain;
        private AudioManager.OnAudioFocusChangeListener mListener;
        private Handler mHandler;
        private AudioAttributes mAttributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build();
        private boolean mPauseWhenDucked, mDelayedFocusGain, mAcceptsDelayedFocus;

        public Builder(int focusGain) { setFocusGain(focusGain); }
        public Builder(AudioFocusRequest r) {
            mFocusGain = r.mFocusGain; mListener = r.mListener; mHandler = r.mHandler; mAttributes = r.mAttributes;
            mPauseWhenDucked = r.mPauseWhenDucked; mAcceptsDelayedFocus = r.mAcceptsDelayedFocus;
        }
        public Builder setFocusGain(int focusGain) {
            if (focusGain < AudioManager.AUDIOFOCUS_GAIN || focusGain > 4) throw new IllegalArgumentException("Illegal audio focus gain type " + focusGain);
            mFocusGain = focusGain; return this;
        }
        public Builder setOnAudioFocusChangeListener(AudioManager.OnAudioFocusChangeListener l) {
            if (l == null) throw new NullPointerException("Illegal null focus listener");
            mListener = l; mHandler = null; return this;
        }
        public Builder setOnAudioFocusChangeListener(AudioManager.OnAudioFocusChangeListener l, Handler handler) {
            if (l == null || handler == null) throw new NullPointerException("Illegal null focus listener or handler");
            mListener = l; mHandler = handler; return this;
        }
        public Builder setAudioAttributes(AudioAttributes attributes) {
            if (attributes == null) throw new NullPointerException("Illegal null AudioAttributes");
            mAttributes = attributes; return this;
        }
        public Builder setWillPauseWhenDucked(boolean pause) { mPauseWhenDucked = pause; return this; }
        public Builder setAcceptsDelayedFocusGain(boolean accept) { mAcceptsDelayedFocus = accept; return this; }
        public Builder setForceDucking(boolean force) { return this; }
        public AudioFocusRequest build() {
            if (mAcceptsDelayedFocus && mListener == null) throw new IllegalStateException("Can't use delayed focus gain without a listener");
            return new AudioFocusRequest(this);
        }
    }
}
