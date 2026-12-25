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
import android.media.MediaMetadata;
import android.media.Rating;
import android.media.VolumeProvider;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * jbr [compat API 21], hand-written: controller of a {@link MediaSession} (see there). A session of this process is used
 * directly, one of another process through the binder of its Token (jbr [AC208]); a dead session reads as null/empty.
 * @hide
 */
public final class MediaController {
    private final Context mContext;
    private final MediaSession.Token mToken;
    private final TransportControls mTransportControls = new TransportControls();
    private final ArrayList<Relay> mRelays = new ArrayList<Relay>();
    private String mPackageName;   // of a listed session, checked by the session service

    public MediaController(Context context, MediaSession.Token token) {
        if (context == null) throw new IllegalArgumentException("context shouldn't be null");
        if (token == null) throw new IllegalArgumentException("token shouldn't be null");
        mContext = context;
        mToken = token;
    }

    MediaController(Context context, MediaSession.Token token, String packageName) {
        this(context, token);
        mPackageName = packageName;
    }

    private MediaSession session() { return MediaSession.lookup(mToken); }

    /** the binder of a session in another process, else null */
    private IBinder remote() {
        IBinder r = mToken.jbrRemote();
        return r instanceof Binder ? null : r;
    }

    private Bundle get(int which) {
        MediaSession s = session();
        if (s != null) return s.jbrGet(which);
        IBinder r = remote();
        if (r == null) return new Bundle();
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(MediaSession.JBR_DESCRIPTOR);
            data.writeInt(which);
            if (r.transact(MediaSession.JBR_GET, data, reply, 0)) {
                reply.readException();
                Bundle b = reply.readBundle();
                if (b != null) {
                    b.setClassLoader(MediaSession.class.getClassLoader());
                    return b;
                }
            }
        } catch (RemoteException e) {
            // the session's app is gone
        } catch (RuntimeException e) {
            Log.w("MediaController", "session not readable: " + e);
        } finally {
            data.recycle();
            reply.recycle();
        }
        return new Bundle();
    }

    private boolean send(int command, Bundle args, ResultReceiver rr) {
        MediaSession s = session();
        if (s != null) { s.jbrCommand(command, args, rr, false); return true; }
        IBinder r = remote();
        if (r == null) return false;
        Parcel data = Parcel.obtain();
        try {
            data.writeInterfaceToken(MediaSession.JBR_DESCRIPTOR);
            data.writeInt(command);
            data.writeBundle(args);
            data.writeInt(rr == null ? 0 : 1);
            if (rr != null) rr.writeToParcel(data, 0);   // typed: an app's subclass name means nothing to the other side
            return r.transact(MediaSession.JBR_DO, data, null, IBinder.FLAG_ONEWAY);
        } catch (RemoteException e) {
            return false;
        } finally {
            data.recycle();
        }
    }

    public TransportControls getTransportControls() { return mTransportControls; }

    public boolean dispatchMediaButtonEvent(KeyEvent keyEvent) {
        if (keyEvent == null) throw new IllegalArgumentException("KeyEvent may not be null");
        if (!isMediaKey(keyEvent.getKeyCode())) return false;
        Bundle args = new Bundle();
        args.putParcelable("v", keyEvent);
        return send(MediaSession.JBR_CMD_MEDIA_KEY, args, null);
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

    public PlaybackState getPlaybackState() { return (PlaybackState) get(MediaSession.GET_STATE).getParcelable("v"); }
    public MediaMetadata getMetadata() { return (MediaMetadata) get(MediaSession.GET_METADATA).getParcelable("v"); }
    public List<MediaSession.QueueItem> getQueue() { return get(MediaSession.GET_QUEUE).getParcelableArrayList("v"); }
    public CharSequence getQueueTitle() { return get(MediaSession.GET_TITLE).getCharSequence("v"); }
    public Bundle getExtras() { return get(MediaSession.GET_EXTRAS).getBundle("v"); }
    public int getRatingType() { return get(MediaSession.GET_RATING).getInt("v", Rating.RATING_NONE); }
    public long getFlags() { return get(MediaSession.GET_FLAGS).getLong("v"); }
    public PendingIntent getSessionActivity() { return (PendingIntent) get(MediaSession.GET_ACTIVITY).getParcelable("v"); }
    public MediaSession.Token getSessionToken() { return mToken; }
    public Bundle getSessionInfo() { Bundle b = get(MediaSession.GET_INFO).getBundle("v"); return b == null ? new Bundle() : new Bundle(b); }
    public String getPackageName() { return mPackageName != null ? mPackageName : get(MediaSession.GET_PACKAGE).getString("v"); }
    /** @hide */
    public String getTag() { return get(MediaSession.GET_TAG).getString("v"); }

    public PlaybackInfo getPlaybackInfo() { return (PlaybackInfo) get(MediaSession.GET_AUDIO).getParcelable("v"); }

    public void setVolumeTo(int value, int flags) { volume(MediaSession.CMD_VOLUME_SET, value, flags); }

    public void adjustVolume(int direction, int flags) { volume(MediaSession.CMD_VOLUME_ADJUST, direction, flags); }

    private void volume(int command, int value, int flags) {
        Bundle args = new Bundle();
        args.putInt("v", value);
        args.putInt("f", flags);
        send(command, args, null);
    }

    public void registerCallback(Callback callback) { registerCallback(callback, null); }

    public void registerCallback(Callback callback, Handler handler) {
        if (callback == null) throw new IllegalArgumentException("callback must not be null");
        if (handler == null) {
            Looper l = Looper.myLooper();
            handler = new Handler(l != null ? l : Looper.getMainLooper());
        }
        MediaSession s = session();
        if (s != null) { s.addControllerCallback(callback, handler); return; }
        IBinder r = remote();
        if (r == null) return;
        Relay relay;
        synchronized (mRelays) {
            for (Relay other : mRelays) if (other.mCallback == callback) return;
            relay = new Relay(callback, handler);
            mRelays.add(relay);
        }
        try {
            r.linkToDeath(relay, 0);
            listen(r, relay, true);
        } catch (RemoteException e) {
            relay.binderDied();
        }
    }

    public void unregisterCallback(Callback callback) {
        if (callback == null) throw new IllegalArgumentException("callback must not be null");
        MediaSession s = session();
        if (s != null) { s.removeControllerCallback(callback); return; }
        Relay relay = null;
        synchronized (mRelays) {
            for (int i = mRelays.size() - 1; i >= 0; i--) if (mRelays.get(i).mCallback == callback) relay = mRelays.remove(i);
        }
        if (relay == null) return;
        relay.mDone = true;
        relay.unlink();
        try {
            listen(remote(), relay, false);
        } catch (RemoteException e) {
            // gone anyway
        }
    }

    private static void listen(IBinder session, IBinder relay, boolean on) throws RemoteException {
        if (session == null) return;
        Parcel data = Parcel.obtain();
        try {
            data.writeInterfaceToken(MediaSession.JBR_DESCRIPTOR);
            data.writeStrongBinder(relay);
            data.writeInt(on ? 1 : 0);
            session.transact(MediaSession.JBR_LISTEN, data, null, IBinder.FLAG_ONEWAY);
        } finally {
            data.recycle();
        }
    }

    public void sendCommand(String command, Bundle args, ResultReceiver cb) {
        if (TextUtils.isEmpty(command)) throw new IllegalArgumentException("command cannot be null or empty");
        Bundle b = new Bundle();
        b.putString("v", command);
        b.putBundle("x", args);
        send(MediaSession.CMD_COMMAND, b, cb);
    }

    static void deliver(Callback cb, int event, Bundle b) {
        switch (event) {
            case MediaSession.EV_DESTROYED: cb.onSessionDestroyed(); break;
            case MediaSession.EV_EVENT: cb.onSessionEvent(b.getString("e"), b.getBundle("v")); break;
            case MediaSession.EV_STATE: cb.onPlaybackStateChanged((PlaybackState) b.getParcelable("v")); break;
            case MediaSession.EV_METADATA: cb.onMetadataChanged((MediaMetadata) b.getParcelable("v")); break;
            case MediaSession.EV_QUEUE: cb.onQueueChanged(b.<MediaSession.QueueItem>getParcelableArrayList("v")); break;
            case MediaSession.EV_TITLE: cb.onQueueTitleChanged(b.getCharSequence("v")); break;
            case MediaSession.EV_EXTRAS: cb.onExtrasChanged(b.getBundle("v")); break;
            case MediaSession.EV_AUDIO: cb.onAudioInfoChanged((PlaybackInfo) b.getParcelable("v")); break;
        }
    }

    /** receives the events of a session in another process, and notices its death */
    private final class Relay extends Binder implements IBinder.DeathRecipient {
        final Callback mCallback;
        private final Handler mHandler;
        volatile boolean mDone;

        Relay(Callback callback, Handler handler) { mCallback = callback; mHandler = handler; }

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code != MediaSession.JBR_EVENT) return super.onTransact(code, data, reply, flags);
            data.enforceInterface(MediaSession.JBR_DESCRIPTOR);
            int event = data.readInt();
            Bundle b = data.readBundle();
            if (b != null) {
                b.setClassLoader(MediaSession.class.getClassLoader());
                b.size();   // unparcel on this thread, see MediaSession
                post(event, b);
            }
            return true;
        }

        public void binderDied() { post(MediaSession.EV_DESTROYED, new Bundle()); }

        private void post(final int event, final Bundle b) {
            mHandler.post(new Runnable() {
                public void run() {
                    if (mDone) return;
                    if (event == MediaSession.EV_DESTROYED) {
                        mDone = true;
                        synchronized (mRelays) { mRelays.remove(Relay.this); }
                        unlink();
                    }
                    deliver(mCallback, event, b);
                }
            });
        }

        void unlink() {
            IBinder r = remote();
            try {
                if (r != null) r.unlinkToDeath(this, 0);
            } catch (java.util.NoSuchElementException e) {
                // never linked, or already dead
            }
        }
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

        private void with(int command, String value, Bundle extras) {
            Bundle b = new Bundle();
            b.putString("v", value);
            b.putBundle("x", extras);
            send(command, b, null);
        }

        private void number(int command, long value) {
            Bundle b = new Bundle();
            b.putLong("v", value);
            send(command, b, null);
        }

        public void prepare() { send(MediaSession.CMD_PREPARE, new Bundle(), null); }
        public void prepareFromMediaId(String mediaId, Bundle extras) {
            if (TextUtils.isEmpty(mediaId)) throw new IllegalArgumentException("You must specify a non-empty String for prepareFromMediaId.");
            with(MediaSession.CMD_PREPARE_ID, mediaId, extras);
        }
        public void prepareFromSearch(String query, Bundle extras) { with(MediaSession.CMD_PREPARE_SEARCH, query == null ? "" : query, extras); }
        public void prepareFromUri(Uri uri, Bundle extras) {
            if (uri == null || Uri.EMPTY.equals(uri)) throw new IllegalArgumentException("You must specify a non-empty Uri for prepareFromUri.");
            uri(MediaSession.CMD_PREPARE_URI, uri, extras);
        }
        public void play() { send(MediaSession.CMD_PLAY, new Bundle(), null); }
        public void playFromMediaId(String mediaId, Bundle extras) {
            if (TextUtils.isEmpty(mediaId)) throw new IllegalArgumentException("You must specify a non-empty String for playFromMediaId.");
            with(MediaSession.CMD_PLAY_ID, mediaId, extras);
        }
        public void playFromSearch(String query, Bundle extras) { with(MediaSession.CMD_PLAY_SEARCH, query == null ? "" : query, extras); }
        public void playFromUri(Uri uri, Bundle extras) {
            if (uri == null || Uri.EMPTY.equals(uri)) throw new IllegalArgumentException("You must specify a non-empty Uri for playFromUri.");
            uri(MediaSession.CMD_PLAY_URI, uri, extras);
        }
        private void uri(int command, Uri uri, Bundle extras) {
            Bundle b = new Bundle();
            b.putParcelable("v", uri);
            b.putBundle("x", extras);
            send(command, b, null);
        }
        public void skipToQueueItem(long id) { number(MediaSession.CMD_QUEUE_ITEM, id); }
        public void pause() { send(MediaSession.CMD_PAUSE, new Bundle(), null); }
        public void stop() { send(MediaSession.CMD_STOP, new Bundle(), null); }
        public void seekTo(long pos) { number(MediaSession.CMD_SEEK, pos); }
        public void fastForward() { send(MediaSession.CMD_FORWARD, new Bundle(), null); }
        public void skipToNext() { send(MediaSession.CMD_NEXT, new Bundle(), null); }
        public void rewind() { send(MediaSession.CMD_REWIND, new Bundle(), null); }
        public void skipToPrevious() { send(MediaSession.CMD_PREVIOUS, new Bundle(), null); }
        public void setRating(Rating rating) {
            Bundle b = new Bundle();
            b.putParcelable("v", rating);
            send(MediaSession.CMD_RATING, b, null);
        }
        public void setPlaybackSpeed(float speed) {
            if (speed == 0.0f) throw new IllegalArgumentException("speed must not be zero");
            Bundle b = new Bundle();
            b.putFloat("v", speed);
            send(MediaSession.CMD_SPEED, b, null);
        }
        public void sendCustomAction(PlaybackState.CustomAction customAction, Bundle args) {
            if (customAction == null) throw new IllegalArgumentException("CustomAction cannot be null.");
            sendCustomAction(customAction.getAction(), args);
        }
        public void sendCustomAction(String action, Bundle args) {
            if (TextUtils.isEmpty(action)) throw new IllegalArgumentException("CustomAction cannot be null.");
            with(MediaSession.CMD_CUSTOM, action, args);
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
