/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.media.session;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.Rating;
import android.media.VolumeProvider;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.ResultReceiver;
import android.text.TextUtils;
import android.view.KeyEvent;

import java.util.List;

/**
 * jbr [compat API 21], hand-written: controller for an IN-PROCESS {@link MediaSession} (see there). A token from another
 * process resolves to no session: getters return null/empty and commands are dropped, like a controller of a dead session.
 * @hide
 */
public final class MediaController {
    private final Context mContext;
    private final MediaSession.Token mToken;
    private final TransportControls mTransportControls = new TransportControls();

    public MediaController(Context context, MediaSession.Token token) {
        if (context == null) throw new IllegalArgumentException("context shouldn't be null");
        if (token == null) throw new IllegalArgumentException("token shouldn't be null");
        mContext = context;
        mToken = token;
    }

    private MediaSession session() { return MediaSession.lookup(mToken); }

    public TransportControls getTransportControls() { return mTransportControls; }

    public boolean dispatchMediaButtonEvent(KeyEvent keyEvent) {
        if (keyEvent == null) throw new IllegalArgumentException("KeyEvent may not be null");
        if (!isMediaKey(keyEvent.getKeyCode())) return false;
        MediaSession s = session();
        if (s == null) return false;
        final Intent i = new Intent(Intent.ACTION_MEDIA_BUTTON);
        i.putExtra(Intent.EXTRA_KEY_EVENT, keyEvent);
        s.dispatch(new MediaSession.CallbackCall() { public void run(MediaSession.Callback cb) { cb.onMediaButtonEvent(i); } });
        return true;
    }

    private static boolean isMediaKey(int k) {
        switch (k) {
            case KeyEvent.KEYCODE_MEDIA_PLAY: case KeyEvent.KEYCODE_MEDIA_PAUSE: case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MUTE: case KeyEvent.KEYCODE_HEADSETHOOK: case KeyEvent.KEYCODE_MEDIA_STOP:
            case KeyEvent.KEYCODE_MEDIA_NEXT: case KeyEvent.KEYCODE_MEDIA_PREVIOUS: case KeyEvent.KEYCODE_MEDIA_REWIND:
            case KeyEvent.KEYCODE_MEDIA_RECORD: case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: return true;
        }
        return false;
    }

    public PlaybackState getPlaybackState() { MediaSession s = session(); return s == null ? null : s.playbackState(); }
    public MediaMetadata getMetadata() { MediaSession s = session(); return s == null ? null : s.metadata(); }
    public List<MediaSession.QueueItem> getQueue() { MediaSession s = session(); return s == null ? null : s.queue(); }
    public CharSequence getQueueTitle() { MediaSession s = session(); return s == null ? null : s.queueTitle(); }
    public Bundle getExtras() { MediaSession s = session(); return s == null ? null : s.extras(); }
    public int getRatingType() { MediaSession s = session(); return s == null ? Rating.RATING_NONE : s.ratingType(); }
    public long getFlags() { MediaSession s = session(); return s == null ? 0 : s.flags(); }
    public PendingIntent getSessionActivity() { MediaSession s = session(); return s == null ? null : s.sessionActivity(); }
    public MediaSession.Token getSessionToken() { return mToken; }
    public Bundle getSessionInfo() { MediaSession s = session(); return s == null || s.mSessionInfo == null ? new Bundle() : new Bundle(s.mSessionInfo); }
    public String getPackageName() { MediaSession s = session(); return s == null ? null : s.mContext.getPackageName(); }
    /** @hide */
    public String getTag() { MediaSession s = session(); return s == null ? null : s.mTag; }

    public PlaybackInfo getPlaybackInfo() { MediaSession s = session(); return s == null ? null : s.playbackInfo(); }

    public void setVolumeTo(int value, int flags) {
        MediaSession s = session();
        if (s == null) return;
        VolumeProvider vp = s.volumeProvider();
        if (vp != null) { vp.onSetVolumeTo(value); s.notifyAudioInfo(); return; }
        ((AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE)).setStreamVolume(AudioManager.STREAM_MUSIC, value, flags);
        s.notifyAudioInfo();
    }

    public void adjustVolume(int direction, int flags) {
        MediaSession s = session();
        if (s == null) return;
        VolumeProvider vp = s.volumeProvider();
        if (vp != null) { vp.onAdjustVolume(direction); s.notifyAudioInfo(); return; }
        ((AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE)).adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, flags);
        s.notifyAudioInfo();
    }

    public void registerCallback(Callback callback) { registerCallback(callback, null); }

    public void registerCallback(Callback callback, Handler handler) {
        if (callback == null) throw new IllegalArgumentException("callback must not be null");
        if (handler == null) {
            Looper l = Looper.myLooper();
            handler = new Handler(l != null ? l : Looper.getMainLooper());
        }
        MediaSession s = session();
        if (s != null) s.addControllerCallback(callback, handler);
    }

    public void unregisterCallback(Callback callback) {
        if (callback == null) throw new IllegalArgumentException("callback must not be null");
        MediaSession s = session();
        if (s != null) s.removeControllerCallback(callback);
    }

    public void sendCommand(final String command, final Bundle args, final ResultReceiver cb) {
        if (TextUtils.isEmpty(command)) throw new IllegalArgumentException("command cannot be null or empty");
        call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onCommand(command, args, cb); } });
    }

    private void call(MediaSession.CallbackCall r) {
        MediaSession s = session();
        if (s != null) s.dispatch(r);
    }

    public static abstract class Callback {
        public Callback() { }
        public void onSessionDestroyed() { }
        public void onSessionEvent(String event, Bundle extras) { }
        public void onPlaybackStateChanged(PlaybackState state) { }
        public void onMetadataChanged(MediaMetadata metadata) { }
        public void onQueueChanged(List<MediaSession.QueueItem> queue) { }
        public void onQueueTitleChanged(CharSequence title) { }
        public void onExtrasChanged(Bundle extras) { }
        public void onAudioInfoChanged(PlaybackInfo info) { }
    }

    public final class TransportControls {
        TransportControls() { }

        public void prepare() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPrepare(); } }); }
        public void prepareFromMediaId(final String mediaId, final Bundle extras) {
            if (TextUtils.isEmpty(mediaId)) throw new IllegalArgumentException("You must specify a non-empty String for prepareFromMediaId.");
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPrepareFromMediaId(mediaId, extras); } });
        }
        public void prepareFromSearch(final String query, final Bundle extras) {
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPrepareFromSearch(query == null ? "" : query, extras); } });
        }
        public void prepareFromUri(final Uri uri, final Bundle extras) {
            if (uri == null || Uri.EMPTY.equals(uri)) throw new IllegalArgumentException("You must specify a non-empty Uri for prepareFromUri.");
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPrepareFromUri(uri, extras); } });
        }
        public void play() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPlay(); } }); }
        public void playFromMediaId(final String mediaId, final Bundle extras) {
            if (TextUtils.isEmpty(mediaId)) throw new IllegalArgumentException("You must specify a non-empty String for playFromMediaId.");
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPlayFromMediaId(mediaId, extras); } });
        }
        public void playFromSearch(final String query, final Bundle extras) {
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPlayFromSearch(query == null ? "" : query, extras); } });
        }
        public void playFromUri(final Uri uri, final Bundle extras) {
            if (uri == null || Uri.EMPTY.equals(uri)) throw new IllegalArgumentException("You must specify a non-empty Uri for playFromUri.");
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPlayFromUri(uri, extras); } });
        }
        public void skipToQueueItem(final long id) { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onSkipToQueueItem(id); } }); }
        public void pause() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onPause(); } }); }
        public void stop() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onStop(); } }); }
        public void seekTo(final long pos) { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onSeekTo(pos); } }); }
        public void fastForward() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onFastForward(); } }); }
        public void skipToNext() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onSkipToNext(); } }); }
        public void rewind() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onRewind(); } }); }
        public void skipToPrevious() { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onSkipToPrevious(); } }); }
        public void setRating(final Rating rating) { call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onSetRating(rating); } }); }
        public void setPlaybackSpeed(final float speed) {
            if (speed == 0.0f) throw new IllegalArgumentException("speed must not be zero");
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onSetPlaybackSpeed(speed); } });
        }
        public void sendCustomAction(PlaybackState.CustomAction customAction, Bundle args) {
            if (customAction == null) throw new IllegalArgumentException("CustomAction cannot be null.");
            sendCustomAction(customAction.getAction(), args);
        }
        public void sendCustomAction(final String action, final Bundle args) {
            if (TextUtils.isEmpty(action)) throw new IllegalArgumentException("CustomAction cannot be null.");
            call(new MediaSession.CallbackCall() { public void run(MediaSession.Callback c) { c.onCustomAction(action, args); } });
        }
    }

    public static final class PlaybackInfo implements Parcelable {
        public static final int PLAYBACK_TYPE_LOCAL = 1;
        public static final int PLAYBACK_TYPE_REMOTE = 2;
        private final int mVolumeType, mVolumeControl, mMaxVolume, mCurrentVolume;
        private final AudioAttributes mAudioAttrs;

        /** @hide */
        public PlaybackInfo(int type, AudioAttributes attrs, int control, int max, int current) {
            mVolumeType = type; mAudioAttrs = attrs; mVolumeControl = control; mMaxVolume = max; mCurrentVolume = current;
        }

        public int getPlaybackType() { return mVolumeType; }
        public AudioAttributes getAudioAttributes() { return mAudioAttrs; }
        public int getVolumeControl() { return mVolumeControl; }
        public int getMaxVolume() { return mMaxVolume; }
        public int getCurrentVolume() { return mCurrentVolume; }

        public int describeContents() { return 0; }

        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mVolumeType); dest.writeInt(mVolumeControl); dest.writeInt(mMaxVolume); dest.writeInt(mCurrentVolume);
            dest.writeParcelable(mAudioAttrs, flags);
        }

        public static final Parcelable.Creator<PlaybackInfo> CREATOR = new Parcelable.Creator<PlaybackInfo>() {
            public PlaybackInfo createFromParcel(Parcel in) {
                int type = in.readInt(), control = in.readInt(), max = in.readInt(), cur = in.readInt();
                AudioAttributes aa = in.readParcelable(AudioAttributes.class.getClassLoader());
                return new PlaybackInfo(type, aa, control, max, cur);
            }
            public PlaybackInfo[] newArray(int size) { return new PlaybackInfo[size]; }
        };
    }
}
