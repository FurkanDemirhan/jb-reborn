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
import android.media.MediaDescription;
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
import android.os.Process;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.text.TextUtils;
import android.view.KeyEvent;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * jbr [compat API 21], hand-written (the generated stub kept no state and its Token/QueueItem CREATORs were null): an
 * IN-PROCESS media session. It stores state, hands it to MediaControllers built from its Token in the same process, and runs
 * transport controls / media buttons on the session callback's Handler. That is what MediaSessionCompat (AndroidX media)
 * needs on its API 21+ path, which R8 makes unconditional for minSdk >= 21 apps (noice, AntennaPod, NewPipe, VLC ...).
 * shortcut: no system-wide session service — other processes do not see the session, a Token parcelled to another process
 * resolves to "no session" (a media notification's seek bar talks to the token's binder, jbr [AC192]); hardware media buttons reach the app through its own MediaButtonReceiver as on
 * 4.2. An active session with a media-button PendingIntent also drives a RemoteControlClient (4.2 lock-screen controls, C31).
 * @hide
 */
public final class MediaSession {
    public static final int FLAG_HANDLES_MEDIA_BUTTONS = 1 << 0;
    public static final int FLAG_HANDLES_TRANSPORT_CONTROLS = 1 << 1;
    /** @hide */
    public static final int FLAG_EXCLUSIVE_GLOBAL_PRIORITY = 1 << 16;

    // jbr [AC192]: the seek bar of a media notification (SystemUI) talks to the session through its token. Every call in
    // both directions is one-way, so neither side can block the other.
    /** @hide */ public static final int JBR_WATCH = IBinder.FIRST_CALL_TRANSACTION;          // binder of the watcher
    /** @hide */ public static final int JBR_UNWATCH = IBinder.FIRST_CALL_TRANSACTION + 1;    // binder of the watcher
    /** @hide */ public static final int JBR_SEEK = IBinder.FIRST_CALL_TRANSACTION + 2;       // long position
    /** @hide to the watcher: long duration, long position now, float speed (0 = standing), int seekable */
    public static final int JBR_STATE = IBinder.FIRST_CALL_TRANSACTION + 3;

    private static final ArrayList<WeakReference<MediaSession>> sSessions = new ArrayList<WeakReference<MediaSession>>();
    private static int sNextId = 1;

    final Object mLock = new Object();
    final Context mContext;
    final String mTag;
    final Bundle mSessionInfo;
    private final Token mToken;
    private final MediaController mController;
    private final ArrayList<ControllerCb> mControllerCbs = new ArrayList<ControllerCb>();

    private Callback mCallback;
    private Handler mCallbackHandler;
    private boolean mActive, mReleased;
    private int mFlags, mRatingType;
    private PendingIntent mMediaButtonReceiver, mSessionActivity;
    private MediaMetadata mMetadata;
    private PlaybackState mPlaybackState;
    private List<QueueItem> mQueue;
    private CharSequence mQueueTitle;
    private Bundle mExtras;
    private AudioAttributes mAudioAttributes;
    private VolumeProvider mVolumeProvider;
    private final ArrayList<IBinder> mWatchers = new ArrayList<IBinder>();   // jbr [AC192]

    public MediaSession(Context context, String tag) {
        this(context, tag, null);
    }

    public MediaSession(Context context, String tag, Bundle sessionInfo) {
        if (context == null) throw new IllegalArgumentException("context cannot be null.");
        if (TextUtils.isEmpty(tag)) throw new IllegalArgumentException("tag cannot be null or empty");
        mContext = context;
        mTag = tag;
        mSessionInfo = sessionInfo;
        synchronized (sSessions) {
            mToken = new Token(Process.myPid(), sNextId++, new Remote(this));
            sSessions.add(new WeakReference<MediaSession>(this));
        }
        mController = new MediaController(context, mToken);
    }

    /** the live session of {@code token} in this process, else null */
    static MediaSession lookup(Token token) {
        if (token == null || token.mPid != Process.myPid()) return null;
        synchronized (sSessions) {
            for (int i = sSessions.size() - 1; i >= 0; i--) {
                MediaSession s = sSessions.get(i).get();
                if (s == null) { sSessions.remove(i); continue; }
                if (s.mToken.mId == token.mId) return s.mReleased ? null : s;
            }
        }
        return null;
    }

    /** active sessions of this process (MediaSessionManager.getActiveSessions) */
    static List<MediaSession> activeSessions() {
        ArrayList<MediaSession> out = new ArrayList<MediaSession>();
        synchronized (sSessions) {
            for (int i = sSessions.size() - 1; i >= 0; i--) {
                MediaSession s = sSessions.get(i).get();
                if (s == null) { sSessions.remove(i); continue; }
                if (s.mActive && !s.mReleased) out.add(s);
            }
        }
        return out;
    }

    // ---- session side -------------------------------------------------------------------------------------------------
    public void setCallback(Callback callback) { setCallback(callback, null); }

    public void setCallback(Callback callback, Handler handler) {
        synchronized (mLock) {
            mCallback = callback;
            if (callback == null) { mCallbackHandler = null; return; }
            if (handler == null) {
                Looper l = Looper.myLooper();
                handler = new Handler(l != null ? l : Looper.getMainLooper());
            }
            mCallbackHandler = handler;
            callback.mSession = this;
        }
    }

    public void setSessionActivity(PendingIntent pi) { synchronized (mLock) { mSessionActivity = pi; } }
    public void setMediaButtonReceiver(PendingIntent mbr) { synchronized (mLock) { mMediaButtonReceiver = mbr; } jbrUpdateRcc(); }
    public void setFlags(int flags) { synchronized (mLock) { mFlags = flags; } }

    public void setPlaybackToLocal(AudioAttributes attributes) {
        if (attributes == null) throw new IllegalArgumentException("Attributes cannot be null for local playback.");
        synchronized (mLock) { mAudioAttributes = attributes; mVolumeProvider = null; }
        notifyAudioInfo();
    }

    public void setPlaybackToRemote(VolumeProvider volumeProvider) {
        if (volumeProvider == null) throw new IllegalArgumentException("volumeProvider may not be null!");
        synchronized (mLock) { mVolumeProvider = volumeProvider; }
        notifyAudioInfo();
    }

    public void setActive(boolean active) {
        synchronized (mLock) {
            if (mActive == active) return;
            mActive = active;
        }
        MediaSessionManager.notifyActiveSessionsChanged();
        jbrUpdateRcc();
    }

    public boolean isActive() { synchronized (mLock) { return mActive; } }

    public void sendSessionEvent(final String event, final Bundle extras) {
        if (TextUtils.isEmpty(event)) throw new IllegalArgumentException("event cannot be null or empty");
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onSessionEvent(event, extras); } });
    }

    public void release() {
        synchronized (mLock) {
            if (mReleased) return;
            mReleased = true;
            mActive = false;
            mCallback = null;
        }
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onSessionDestroyed(); } });
        synchronized (mLock) { mControllerCbs.clear(); }
        MediaSessionManager.notifyActiveSessionsChanged();
        jbrUpdateRcc();
        jbrPushState();
        synchronized (mLock) { mWatchers.clear(); }
    }

    public Token getSessionToken() { return mToken; }
    public MediaController getController() { return mController; }

    public void setPlaybackState(final PlaybackState state) {
        synchronized (mLock) { mPlaybackState = state; }
        jbrUpdateRcc();
        jbrPushState();
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onPlaybackStateChanged(state); } });
    }

    public void setMetadata(MediaMetadata metadata) {
        final MediaMetadata m = metadata;
        synchronized (mLock) { mMetadata = m; }
        jbrUpdateRcc();
        jbrPushState();
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onMetadataChanged(m); } });
    }

    public void setQueue(List<QueueItem> queue) {
        final List<QueueItem> q = queue == null ? null : new ArrayList<QueueItem>(queue);
        synchronized (mLock) { mQueue = q; }
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onQueueChanged(q); } });
    }

    public void setQueueTitle(final CharSequence title) {
        synchronized (mLock) { mQueueTitle = title; }
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onQueueTitleChanged(title); } });
    }

    public void setRatingType(int type) { synchronized (mLock) { mRatingType = type; } }

    public void setExtras(final Bundle extras) {
        synchronized (mLock) { mExtras = extras; }
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onExtrasChanged(extras); } });
    }

    public MediaSessionManager.RemoteUserInfo getCurrentControllerInfo() {
        return new MediaSessionManager.RemoteUserInfo(mContext.getPackageName(), Process.myPid(), Process.myUid());
    }

    // ---- jbr [compat]: 4.2 lock screen / media keys through RemoteControlClient ------------------------------------------
    // An active session with a media-button PendingIntent registers it as the media button receiver and drives a
    // RemoteControlClient with its metadata/state, so the 4.2 lock screen shows transport controls; their key events reach
    // the app's MediaButtonReceiver -> MediaSessionCompat -> MediaController.dispatchMediaButtonEvent -> this session.
    private android.media.RemoteControlClient mRcc;
    private PendingIntent mRccIntent;

    private void jbrUpdateRcc() {
        final PendingIntent pi;
        final boolean on;
        final PlaybackState st;
        final MediaMetadata md;
        synchronized (mLock) { pi = mMediaButtonReceiver; on = mActive && !mReleased && pi != null; st = mPlaybackState; md = mMetadata; }
        try {
            AudioManager am = (AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE);
            if (mRcc != null && (!on || mRccIntent != pi)) {
                am.unregisterRemoteControlClient(mRcc);
                am.unregisterMediaButtonEventReceiver(mRccIntent);
                mRcc = null;
                mRccIntent = null;
            }
            if (!on) return;
            if (mRcc == null) {
                am.registerMediaButtonEventReceiver(pi);
                mRcc = new android.media.RemoteControlClient(pi, Looper.getMainLooper());
                mRccIntent = pi;
                am.registerRemoteControlClient(mRcc);
            }
            if (st != null) {
                long position = positionNow(st);
                mRcc.setPlaybackState(rccState(st.getState()), position, st.getPlaybackSpeed());
                mRcc.setPlaybackPositionUpdateListener((st.getActions() & PlaybackState.ACTION_SEEK_TO) == 0 ? null
                        : new android.media.RemoteControlClient.OnPlaybackPositionUpdateListener() {
                    public void onPlaybackPositionUpdate(final long newPosition) {
                        dispatch(new CallbackCall() { public void run(Callback cb) { cb.onSeekTo(newPosition); } });
                    }
                });
                mRcc.setTransportControlFlags(rccFlags(st.getActions()));
            }
            if (md != null) {
                android.media.RemoteControlClient.MetadataEditor ed = mRcc.editMetadata(true);
                putText(ed, android.media.MediaMetadataRetriever.METADATA_KEY_TITLE, md.getText(MediaMetadata.METADATA_KEY_TITLE));
                putText(ed, android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST, md.getText(MediaMetadata.METADATA_KEY_ARTIST));
                putText(ed, android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM, md.getText(MediaMetadata.METADATA_KEY_ALBUM));
                putText(ed, android.media.MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST, md.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
                if (md.containsKey(MediaMetadata.METADATA_KEY_DURATION)) {
                    ed.putLong(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION, md.getLong(MediaMetadata.METADATA_KEY_DURATION));
                }
                android.graphics.Bitmap art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
                if (art != null) ed.putBitmap(android.media.RemoteControlClient.MetadataEditor.BITMAP_KEY_ARTWORK, art);
                ed.apply();
            }
        } catch (RuntimeException e) {
            android.util.Log.w("MediaSession", "RemoteControlClient bridge: " + e);   // lock-screen controls are best effort
        }
    }

    // jbr: the position is extrapolated to now, state pushes also run for metadata changes
    private static long positionNow(PlaybackState st) {
        long position = st.getPosition();
        if (position >= 0 && st.getState() == PlaybackState.STATE_PLAYING && st.getLastPositionUpdateTime() > 0) {
            position += (long) ((android.os.SystemClock.elapsedRealtime() - st.getLastPositionUpdateTime())
                    * st.getPlaybackSpeed());
        }
        return position;
    }

    // ---- jbr [AC192]: seek bar of the media notification -------------------------------------------------------------
    /** Weak: SystemUI and listeners keep the binder longer than the app keeps the session. */
    private static final class Remote extends Binder {
        private final WeakReference<MediaSession> mSession;

        Remote(MediaSession session) { mSession = new WeakReference<MediaSession>(session); }

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code != JBR_WATCH && code != JBR_UNWATCH && code != JBR_SEEK) {
                return super.onTransact(code, data, reply, flags);
            }
            MediaSession s = mSession.get();
            if (code == JBR_SEEK) {
                final long position = data.readLong();
                if (s != null) s.jbrSeek(position);
            } else {
                IBinder watcher = data.readStrongBinder();
                if (s != null && watcher != null) s.jbrWatch(watcher, code == JBR_WATCH);
            }
            return true;
        }
    }

    private void jbrSeek(final long position) {
        final PlaybackState st = playbackState();
        if (st == null || (st.getActions() & PlaybackState.ACTION_SEEK_TO) == 0 || position < 0) return;
        dispatch(new CallbackCall() { public void run(Callback cb) { cb.onSeekTo(position); } });
    }

    private void jbrWatch(IBinder watcher, boolean on) {
        synchronized (mLock) {
            mWatchers.remove(watcher);
            if (!on || mReleased) return;
            if (mWatchers.size() >= 4) mWatchers.remove(0);
            mWatchers.add(watcher);
        }
        jbrPushState();
    }

    private void jbrPushState() {
        final ArrayList<IBinder> watchers;
        final PlaybackState st;
        final MediaMetadata md;
        final boolean released;
        synchronized (mLock) {
            if (mWatchers.isEmpty()) return;
            watchers = new ArrayList<IBinder>(mWatchers);
            st = mPlaybackState;
            md = mMetadata;
            released = mReleased;
        }
        final long duration = md == null ? 0 : md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        final boolean seekable = !released && st != null && duration > 0
                && (st.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
        for (IBinder watcher : watchers) {
            Parcel data = Parcel.obtain();
            try {
                data.writeLong(duration);
                data.writeLong(st == null ? 0 : positionNow(st));
                data.writeFloat(st != null && st.getState() == PlaybackState.STATE_PLAYING ? st.getPlaybackSpeed() : 0);
                data.writeInt(seekable ? 1 : 0);
                watcher.transact(JBR_STATE, data, null, IBinder.FLAG_ONEWAY);
            } catch (RemoteException e) {
                synchronized (mLock) { mWatchers.remove(watcher); }
            } finally {
                data.recycle();
            }
        }
    }

    private static void putText(android.media.RemoteControlClient.MetadataEditor ed, int key, CharSequence v) {
        if (v != null) ed.putString(key, v.toString());
    }

    private static int rccState(int s) {
        switch (s) {
            case PlaybackState.STATE_STOPPED: return android.media.RemoteControlClient.PLAYSTATE_STOPPED;
            case PlaybackState.STATE_PAUSED: return android.media.RemoteControlClient.PLAYSTATE_PAUSED;
            case PlaybackState.STATE_PLAYING: return android.media.RemoteControlClient.PLAYSTATE_PLAYING;
            case PlaybackState.STATE_FAST_FORWARDING: return android.media.RemoteControlClient.PLAYSTATE_FAST_FORWARDING;
            case PlaybackState.STATE_REWINDING: return android.media.RemoteControlClient.PLAYSTATE_REWINDING;
            case PlaybackState.STATE_BUFFERING:
            case PlaybackState.STATE_CONNECTING: return android.media.RemoteControlClient.PLAYSTATE_BUFFERING;
            case PlaybackState.STATE_ERROR: return android.media.RemoteControlClient.PLAYSTATE_ERROR;
            case PlaybackState.STATE_SKIPPING_TO_PREVIOUS: return android.media.RemoteControlClient.PLAYSTATE_SKIPPING_BACKWARDS;
            case PlaybackState.STATE_SKIPPING_TO_NEXT:
            case PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM: return android.media.RemoteControlClient.PLAYSTATE_SKIPPING_FORWARDS;
            default: return android.media.RemoteControlClient.PLAYSTATE_NONE;
        }
    }

    private static int rccFlags(long a) {
        int f = 0;
        if ((a & PlaybackState.ACTION_STOP) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_STOP;
        if ((a & PlaybackState.ACTION_PAUSE) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_PAUSE;
        if ((a & PlaybackState.ACTION_PLAY) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_PLAY;
        if ((a & PlaybackState.ACTION_PLAY_PAUSE) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_PLAY_PAUSE;
        if ((a & PlaybackState.ACTION_REWIND) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_REWIND;
        if ((a & PlaybackState.ACTION_FAST_FORWARD) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_FAST_FORWARD;
        if ((a & PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_PREVIOUS;
        if ((a & PlaybackState.ACTION_SKIP_TO_NEXT) != 0) f |= android.media.RemoteControlClient.FLAG_KEY_MEDIA_NEXT;
        return f;
    }

    // ---- state for MediaController ---------------------------------------------------------------------------------------
    PlaybackState playbackState() { synchronized (mLock) { return mPlaybackState; } }
    MediaMetadata metadata() { synchronized (mLock) { return mMetadata; } }
    List<QueueItem> queue() { synchronized (mLock) { return mQueue; } }
    CharSequence queueTitle() { synchronized (mLock) { return mQueueTitle; } }
    Bundle extras() { synchronized (mLock) { return mExtras; } }
    int ratingType() { synchronized (mLock) { return mRatingType; } }
    long flags() { synchronized (mLock) { return mFlags; } }
    PendingIntent sessionActivity() { synchronized (mLock) { return mSessionActivity; } }
    PendingIntent mediaButtonReceiver() { synchronized (mLock) { return mMediaButtonReceiver; } }
    VolumeProvider volumeProvider() { synchronized (mLock) { return mVolumeProvider; } }

    MediaController.PlaybackInfo playbackInfo() {
        VolumeProvider vp;
        AudioAttributes aa;
        synchronized (mLock) { vp = mVolumeProvider; aa = mAudioAttributes; }
        if (vp != null) {
            return new MediaController.PlaybackInfo(MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE, aa,
                    vp.getVolumeControl(), vp.getMaxVolume(), vp.getCurrentVolume());
        }
        AudioManager am = (AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE);
        int stream = AudioManager.STREAM_MUSIC;
        return new MediaController.PlaybackInfo(MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL, aa,
                VolumeProvider.VOLUME_CONTROL_ABSOLUTE, am.getStreamMaxVolume(stream), am.getStreamVolume(stream));
    }

    void addControllerCallback(MediaController.Callback cb, Handler h) {
        synchronized (mLock) {
            for (ControllerCb c : mControllerCbs) if (c.cb == cb) return;
            mControllerCbs.add(new ControllerCb(cb, h));
        }
    }

    void removeControllerCallback(MediaController.Callback cb) {
        synchronized (mLock) {
            for (int i = mControllerCbs.size() - 1; i >= 0; i--) if (mControllerCbs.get(i).cb == cb) mControllerCbs.remove(i);
        }
    }

    private ArrayList<ControllerCb> cbs() { synchronized (mLock) { return new ArrayList<ControllerCb>(mControllerCbs); } }

    void notifyAudioInfo() {
        final MediaController.PlaybackInfo info = playbackInfo();
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { c.cb.onAudioInfoChanged(info); } });
    }

    /** runs {@code r} with the session callback on its handler (transport controls, commands, media buttons) */
    void dispatch(final CallbackCall r) {
        final Callback cb;
        final Handler h;
        synchronized (mLock) { cb = mCallback; h = mCallbackHandler; }
        if (cb == null || h == null) return;
        h.post(new Runnable() { public void run() { r.run(cb); } });
    }

    interface CallbackCall { void run(Callback cb); }

    private static final class ControllerCb {
        final MediaController.Callback cb;
        final Handler handler;
        ControllerCb(MediaController.Callback cb, Handler handler) { this.cb = cb; this.handler = handler; }
        void post(Runnable r) { handler.post(r); }
    }

    // ---- nested API types ------------------------------------------------------------------------------------------------
    public static abstract class Callback {
        MediaSession mSession;

        public Callback() { }

        public void onCommand(String command, Bundle args, ResultReceiver cb) { }

        /** A10 default: KEYCODE_MEDIA_* buttons become transport calls (honouring the playback state's actions). */
        public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
            if (mediaButtonIntent == null || !Intent.ACTION_MEDIA_BUTTON.equals(mediaButtonIntent.getAction())) return false;
            KeyEvent ke = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
            if (ke == null || ke.getAction() != KeyEvent.ACTION_DOWN) return false;
            PlaybackState state = mSession != null ? mSession.playbackState() : null;
            long actions = state == null ? 0 : state.getActions();
            boolean playing = state != null && state.getState() == PlaybackState.STATE_PLAYING;
            switch (ke.getKeyCode()) {
                case KeyEvent.KEYCODE_MEDIA_PLAY: if ((actions & PlaybackState.ACTION_PLAY) != 0) { onPlay(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_PAUSE: if ((actions & PlaybackState.ACTION_PAUSE) != 0) { onPause(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_NEXT: if ((actions & PlaybackState.ACTION_SKIP_TO_NEXT) != 0) { onSkipToNext(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_PREVIOUS: if ((actions & PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0) { onSkipToPrevious(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_STOP: if ((actions & PlaybackState.ACTION_STOP) != 0) { onStop(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: if ((actions & PlaybackState.ACTION_FAST_FORWARD) != 0) { onFastForward(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_REWIND: if ((actions & PlaybackState.ACTION_REWIND) != 0) { onRewind(); return true; } break;
                case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                case KeyEvent.KEYCODE_HEADSETHOOK:
                    if (playing && (actions & (PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE)) != 0) { onPause(); return true; }
                    if (!playing && (actions & (PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PLAY_PAUSE)) != 0) { onPlay(); return true; }
                    break;
            }
            return false;
        }

        public void onPrepare() { }
        public void onPrepareFromMediaId(String mediaId, Bundle extras) { }
        public void onPrepareFromSearch(String query, Bundle extras) { }
        public void onPrepareFromUri(Uri uri, Bundle extras) { }
        public void onPlay() { }
        public void onPlayFromSearch(String query, Bundle extras) { }
        public void onPlayFromMediaId(String mediaId, Bundle extras) { }
        public void onPlayFromUri(Uri uri, Bundle extras) { }
        public void onSkipToQueueItem(long id) { }
        public void onPause() { }
        public void onSkipToNext() { }
        public void onSkipToPrevious() { }
        public void onFastForward() { }
        public void onRewind() { }
        public void onStop() { }
        public void onSeekTo(long pos) { }
        public void onSetRating(Rating rating) { }
        public void onSetPlaybackSpeed(float speed) { }
        public void onCustomAction(String action, Bundle extras) { }
    }

    public static final class Token implements Parcelable {
        final int mPid, mId;
        private final IBinder mRemote;   // jbr [AC192]

        Token(int pid, int id, IBinder remote) { mPid = pid; mId = id; mRemote = remote; }

        /** @hide jbr [AC192]: see MediaSession.JBR_WATCH */
        public IBinder jbrRemote() { return mRemote; }

        public int describeContents() { return 0; }

        public void writeToParcel(Parcel dest, int flags) { dest.writeInt(mPid); dest.writeInt(mId); dest.writeStrongBinder(mRemote); }

        @Override public int hashCode() { return 31 * mPid + mId; }

        @Override public boolean equals(Object obj) {
            return obj instanceof Token && ((Token) obj).mPid == mPid && ((Token) obj).mId == mId;
        }

        public static final Parcelable.Creator<Token> CREATOR = new Parcelable.Creator<Token>() {
            public Token createFromParcel(Parcel in) { return new Token(in.readInt(), in.readInt(), in.readStrongBinder()); }
            public Token[] newArray(int size) { return new Token[size]; }
        };
    }

    public static final class QueueItem implements Parcelable {
        public static final int UNKNOWN_ID = -1;
        private final MediaDescription mDescription;
        private final long mId;

        public QueueItem(MediaDescription description, long id) {
            if (description == null) throw new IllegalArgumentException("Description cannot be null.");
            if (id == UNKNOWN_ID) throw new IllegalArgumentException("Id cannot be QueueItem.UNKNOWN_ID");
            mDescription = description;
            mId = id;
        }

        private QueueItem(Parcel in) {
            mDescription = MediaDescription.CREATOR.createFromParcel(in);
            mId = in.readLong();
        }

        public MediaDescription getDescription() { return mDescription; }
        public long getQueueId() { return mId; }

        public void writeToParcel(Parcel dest, int flags) { mDescription.writeToParcel(dest, flags); dest.writeLong(mId); }
        public int describeContents() { return 0; }

        @Override public String toString() { return "MediaSession.QueueItem {Description=" + mDescription + ", Id=" + mId + " }"; }

        @Override public boolean equals(Object o) {
            if (!(o instanceof QueueItem)) return false;
            QueueItem item = (QueueItem) o;
            return mId == item.mId && (mDescription == null ? item.mDescription == null : mDescription.equals(item.mDescription));
        }

        @Override public int hashCode() { return (int) (mId ^ (mId >>> 32)); }

        public static final Parcelable.Creator<QueueItem> CREATOR = new Parcelable.Creator<QueueItem>() {
            public QueueItem createFromParcel(Parcel p) { return new QueueItem(p); }
            public QueueItem[] newArray(int size) { return new QueueItem[size]; }
        };
    }
}
