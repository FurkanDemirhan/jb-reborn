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
 * jbr [compat API 21], hand-written (the generated stub kept no state and its Token/QueueItem CREATORs were null): a
 * media session. It stores state, hands it to MediaControllers built from its Token, and runs
 * transport controls / media buttons on the session callback's Handler. That is what MediaSessionCompat (AndroidX media)
 * needs on its API 21+ path, which R8 makes unconditional for minSdk >= 21 apps (noice, AntennaPod, NewPipe, VLC ...).
 * jbr [AC208]: a controller in another process talks to the Token's binder (holding the token is the permission, as on
 * Android 10); active sessions are listed by JbrMediaSessionService, which also gives media keys to the playing one.
 * An active session with a media-button PendingIntent also drives a RemoteControlClient (4.2 lock-screen controls, C31).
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

    // jbr [AC208]: controller <-> session across processes, on the same binder as the seek bar above
    /** @hide */ public static final String JBR_DESCRIPTOR = "android.media.session.jbr";
    static final int JBR_GET = IBinder.FIRST_CALL_TRANSACTION + 4;       // int which -> Bundle {"v"}
    /** @hide int command, Bundle args, int hasReceiver, [ResultReceiver]; one-way */
    public static final int JBR_DO = IBinder.FIRST_CALL_TRANSACTION + 5;
    static final int JBR_LISTEN = IBinder.FIRST_CALL_TRANSACTION + 6;    // binder of the controller callback, int on
    static final int JBR_EVENT = IBinder.FIRST_CALL_TRANSACTION + 7;     // to the controller: int event, Bundle

    static final int GET_STATE = 1, GET_METADATA = 2, GET_QUEUE = 3, GET_TITLE = 4, GET_EXTRAS = 5, GET_RATING = 6,
            GET_FLAGS = 7, GET_ACTIVITY = 8, GET_INFO = 9, GET_PACKAGE = 10, GET_TAG = 11, GET_AUDIO = 12;
    static final int EV_DESTROYED = 1, EV_EVENT = 2, EV_STATE = 3, EV_METADATA = 4, EV_QUEUE = 5, EV_TITLE = 6,
            EV_EXTRAS = 7, EV_AUDIO = 8;
    static final int CMD_COMMAND = 1, CMD_PREPARE = 2, CMD_PREPARE_ID = 3, CMD_PREPARE_SEARCH = 4, CMD_PREPARE_URI = 5,
            CMD_PLAY = 6, CMD_PLAY_ID = 7, CMD_PLAY_SEARCH = 8, CMD_PLAY_URI = 9, CMD_QUEUE_ITEM = 10, CMD_PAUSE = 11,
            CMD_STOP = 12, CMD_SEEK = 13, CMD_FORWARD = 14, CMD_NEXT = 15, CMD_REWIND = 16, CMD_PREVIOUS = 17,
            CMD_RATING = 18, CMD_SPEED = 19, CMD_CUSTOM = 20, CMD_VOLUME_SET = 22, CMD_VOLUME_ADJUST = 23;
    /** @hide */ public static final int JBR_CMD_MEDIA_KEY = 21;
    private static final int MAX_LISTENERS = 32, MAX_ART = 320, MAX_QUEUE_BYTES = 256 * 1024;

    private final ArrayList<Listener> mListeners = new ArrayList<Listener>();   // controllers in other processes
    private final Object mReportLock = new Object();
    private int mReported;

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
                if (s.mToken.mId == token.mId && s.mToken.mRemote == token.mRemote) return s.mReleased ? null : s;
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
            if (callback == null) {
                mCallbackHandler = null;
            } else {
                if (handler == null) {
                    Looper l = Looper.myLooper();
                    handler = new Handler(l != null ? l : Looper.getMainLooper());
                }
                mCallbackHandler = handler;
                callback.mSession = this;
            }
        }
        jbrReport();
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
        jbrReport();
        jbrUpdateRcc();
    }

    public boolean isActive() { synchronized (mLock) { return mActive; } }

    public void sendSessionEvent(String event, Bundle extras) {
        if (TextUtils.isEmpty(event)) throw new IllegalArgumentException("event cannot be null or empty");
        Bundle b = new Bundle();
        b.putString("e", event);
        b.putBundle("v", extras);
        emit(EV_EVENT, b);
    }

    public void release() {
        synchronized (mLock) {
            if (mReleased) return;
            mReleased = true;
            mActive = false;
            mCallback = null;
        }
        emit(EV_DESTROYED, new Bundle());
        synchronized (mLock) { mControllerCbs.clear(); }
        for (Listener l : listeners()) jbrListen(l.binder, false);
        jbrReport();
        jbrUpdateRcc();
        jbrPushState();
        synchronized (mLock) { mWatchers.clear(); }
    }

    public Token getSessionToken() { return mToken; }
    public MediaController getController() { return mController; }

    public void setPlaybackState(PlaybackState state) {
        synchronized (mLock) { mPlaybackState = state; }
        jbrReport();
        jbrUpdateRcc();
        jbrPushState();
        Bundle b = new Bundle();
        b.putParcelable("v", state);
        emit(EV_STATE, b);
    }

    public void setMetadata(MediaMetadata metadata) {
        synchronized (mLock) { mMetadata = metadata; }
        jbrUpdateRcc();
        jbrPushState();
        Bundle b = new Bundle();
        b.putParcelable("v", metadata);
        emit(EV_METADATA, b);
    }

    public void setQueue(List<QueueItem> queue) {
        ArrayList<QueueItem> q = queue == null ? null : new ArrayList<QueueItem>(queue);
        synchronized (mLock) { mQueue = q; }
        Bundle b = new Bundle();
        b.putParcelableArrayList("v", q);
        emit(EV_QUEUE, b);
    }

    public void setQueueTitle(CharSequence title) {
        synchronized (mLock) { mQueueTitle = title; }
        Bundle b = new Bundle();
        b.putCharSequence("v", title);
        emit(EV_TITLE, b);
    }

    public void setRatingType(int type) { synchronized (mLock) { mRatingType = type; } }

    public void setExtras(Bundle extras) {
        synchronized (mLock) { mExtras = extras; }
        Bundle b = new Bundle();
        b.putBundle("v", extras);
        emit(EV_EXTRAS, b);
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
                // jbr [AC220]: a session with a rating type takes ratings from a RemoteController
                if (ratingType() != Rating.RATING_NONE) {
                    ed.addEditableKey(android.media.MediaMetadataEditor.RATING_KEY_BY_USER);
                    final Rating rating = md.getRating(MediaMetadata.METADATA_KEY_USER_RATING);
                    if (rating != null) ed.putObject(android.media.MediaMetadataEditor.RATING_KEY_BY_USER, rating);
                    mRcc.setMetadataUpdateListener(new android.media.RemoteControlClient.OnMetadataUpdateListener() {
                        public void onMetadataUpdate(int key, final Object value) {
                            dispatch(new CallbackCall() {
                                public void run(Callback cb) { cb.onSetRating((Rating) value); }
                            });
                        }
                    });
                }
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
            if (code == JBR_GET || code == JBR_DO || code == JBR_LISTEN) {   // jbr [AC208]
                data.enforceInterface(JBR_DESCRIPTOR);
                MediaSession s = mSession.get();
                if (code == JBR_GET) {
                    int which = data.readInt();
                    Bundle b = s == null || s.released() ? new Bundle() : shrink(s.jbrGet(which));
                    reply.writeNoException();
                    reply.writeBundle(b);
                } else if (code == JBR_DO) {
                    int command = data.readInt();
                    Bundle args = data.readBundle();
                    ResultReceiver rr = data.readInt() != 0 ? ResultReceiver.CREATOR.createFromParcel(data) : null;
                    if (args != null) {
                        args.setClassLoader(MediaSession.class.getClassLoader());
                        args.size();   // unparcel on this thread: a bad parcel fails here, not on the app's callback thread
                    }
                    if (s != null && !s.released()) s.jbrCommand(command, args == null ? new Bundle() : args, rr, true);
                } else {
                    IBinder listener = data.readStrongBinder();
                    boolean on = data.readInt() != 0;
                    if (s != null && listener != null) s.jbrListen(listener, on);
                }
                return true;
            }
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

    // ---- jbr [AC208]: session list, events and commands across processes ----------------------------------------------
    static boolean isPlaying(PlaybackState st) {
        if (st == null) return false;
        switch (st.getState()) {
            case PlaybackState.STATE_PLAYING: case PlaybackState.STATE_BUFFERING: case PlaybackState.STATE_CONNECTING:
            case PlaybackState.STATE_FAST_FORWARDING: case PlaybackState.STATE_REWINDING:
            case PlaybackState.STATE_SKIPPING_TO_NEXT: case PlaybackState.STATE_SKIPPING_TO_PREVIOUS:
            case PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM: return true;
        }
        return false;
    }

    /** tells the system service, only when what it needs to know changes (not on every position update) */
    private void jbrReport() {
        synchronized (mReportLock) {
            int state;
            synchronized (mLock) {
                state = mReleased || !mActive ? 0 : MediaSessionManager.STATE_ACTIVE
                        | (isPlaying(mPlaybackState) ? MediaSessionManager.STATE_PLAYING : 0)
                        | (mCallback != null ? MediaSessionManager.STATE_KEYS : 0);
            }
            if (state == mReported) return;
            mReported = state;
            MediaSessionManager.publish(mToken, mContext.getPackageName(), state);
        }
    }

    boolean released() { synchronized (mLock) { return mReleased; } }

    /** one item of the session, under "v" */
    Bundle jbrGet(int which) {
        Bundle b = new Bundle();
        switch (which) {
            case GET_STATE: b.putParcelable("v", playbackState()); break;
            case GET_METADATA: b.putParcelable("v", metadata()); break;
            case GET_QUEUE: {
                List<QueueItem> q = queue();
                b.putParcelableArrayList("v", q == null ? null : new ArrayList<QueueItem>(q));
                break;
            }
            case GET_TITLE: b.putCharSequence("v", queueTitle()); break;
            case GET_EXTRAS: b.putBundle("v", extras()); break;
            case GET_RATING: b.putInt("v", ratingType()); break;
            case GET_FLAGS: b.putLong("v", flags()); break;
            case GET_ACTIVITY: b.putParcelable("v", sessionActivity()); break;
            case GET_INFO: b.putBundle("v", mSessionInfo); break;
            case GET_PACKAGE: b.putString("v", mContext.getPackageName()); break;
            case GET_TAG: b.putString("v", mTag); break;
            case GET_AUDIO: b.putParcelable("v", playbackInfo()); break;
        }
        return b;
    }

    /** a command of a controller; {@code args} may come from another process, a wrong entry reads as null / 0 */
    void jbrCommand(final int command, final Bundle args, final ResultReceiver rr, boolean remote) {
        Object value = args.get("v");   // checked here: a cast failing on the callback thread would kill the app
        if ((command == CMD_PREPARE_URI || command == CMD_PLAY_URI) && !(value instanceof Uri)) return;
        if (command == CMD_RATING && value != null && !(value instanceof Rating)) return;
        if (command == JBR_CMD_MEDIA_KEY && !(value instanceof KeyEvent)) return;
        if (command == CMD_VOLUME_SET || command == CMD_VOLUME_ADJUST) {
            Runnable r = new Runnable() {
                public void run() { jbrVolume(command == CMD_VOLUME_SET, args.getInt("v"), args.getInt("f")); }
            };
            Handler h;
            synchronized (mLock) { h = mCallbackHandler; }
            if (remote) (h != null ? h : new Handler(Looper.getMainLooper())).post(r); else r.run();
            return;
        }
        dispatch(new CallbackCall() {
            public void run(Callback c) {
                switch (command) {
                    case CMD_COMMAND: c.onCommand(args.getString("v"), args.getBundle("x"), rr); break;
                    case CMD_PREPARE: c.onPrepare(); break;
                    case CMD_PREPARE_ID: c.onPrepareFromMediaId(args.getString("v"), args.getBundle("x")); break;
                    case CMD_PREPARE_SEARCH: c.onPrepareFromSearch(args.getString("v"), args.getBundle("x")); break;
                    case CMD_PREPARE_URI: c.onPrepareFromUri((Uri) args.getParcelable("v"), args.getBundle("x")); break;
                    case CMD_PLAY: c.onPlay(); break;
                    case CMD_PLAY_ID: c.onPlayFromMediaId(args.getString("v"), args.getBundle("x")); break;
                    case CMD_PLAY_SEARCH: c.onPlayFromSearch(args.getString("v"), args.getBundle("x")); break;
                    case CMD_PLAY_URI: c.onPlayFromUri((Uri) args.getParcelable("v"), args.getBundle("x")); break;
                    case CMD_QUEUE_ITEM: c.onSkipToQueueItem(args.getLong("v")); break;
                    case CMD_PAUSE: c.onPause(); break;
                    case CMD_STOP: c.onStop(); break;
                    case CMD_SEEK: c.onSeekTo(args.getLong("v")); break;
                    case CMD_FORWARD: c.onFastForward(); break;
                    case CMD_NEXT: c.onSkipToNext(); break;
                    case CMD_REWIND: c.onRewind(); break;
                    case CMD_PREVIOUS: c.onSkipToPrevious(); break;
                    case CMD_RATING: c.onSetRating((Rating) args.getParcelable("v")); break;
                    case CMD_SPEED: c.onSetPlaybackSpeed(args.getFloat("v")); break;
                    case CMD_CUSTOM: c.onCustomAction(args.getString("v"), args.getBundle("x")); break;
                    case JBR_CMD_MEDIA_KEY: {
                        Intent i = new Intent(Intent.ACTION_MEDIA_BUTTON);
                        i.putExtra(Intent.EXTRA_KEY_EVENT, args.getParcelable("v"));
                        c.onMediaButtonEvent(i);
                        break;
                    }
                }
            }
        });
    }

    private void jbrVolume(boolean set, int value, int flags) {
        VolumeProvider vp = volumeProvider();
        if (vp != null) {
            if (set) vp.onSetVolumeTo(value); else vp.onAdjustVolume(value);
        } else {
            AudioManager am = (AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE);
            if (set) am.setStreamVolume(AudioManager.STREAM_MUSIC, value, flags);
            else am.adjustStreamVolume(AudioManager.STREAM_MUSIC, value, flags);
        }
        notifyAudioInfo();
    }

    private final class Listener implements IBinder.DeathRecipient {
        final IBinder binder;
        Listener(IBinder binder) { this.binder = binder; }
        public void binderDied() { jbrListen(binder, false); }
    }

    private ArrayList<Listener> listeners() { synchronized (mLock) { return new ArrayList<Listener>(mListeners); } }

    void jbrListen(IBinder binder, boolean on) {
        synchronized (mLock) {
            for (int i = mListeners.size() - 1; i >= 0; i--) {
                Listener l = mListeners.get(i);
                if (l.binder == binder) { l.binder.unlinkToDeath(l, 0); mListeners.remove(i); }
            }
            if (!on || mReleased || mListeners.size() >= MAX_LISTENERS) return;
            Listener l = new Listener(binder);
            try {
                binder.linkToDeath(l, 0);
                mListeners.add(l);
            } catch (RemoteException e) {
                // already dead
            }
        }
    }

    /** to the controller callbacks of this process and of other processes */
    private void emit(final int event, final Bundle b) {
        for (final ControllerCb c : cbs()) c.post(new Runnable() { public void run() { MediaController.deliver(c.cb, event, b); } });
        ArrayList<Listener> remote = listeners();
        if (remote.isEmpty()) return;
        Bundle small = shrink(b);
        for (Listener l : remote) {
            Parcel data = Parcel.obtain();
            try {
                data.writeInterfaceToken(JBR_DESCRIPTOR);
                data.writeInt(event);
                data.writeBundle(small);
                l.binder.transact(JBR_EVENT, data, null, IBinder.FLAG_ONEWAY);
            } catch (RemoteException e) {
                if (!l.binder.isBinderAlive()) jbrListen(l.binder, false);
            } catch (RuntimeException e) {
                android.util.Log.w("MediaSession", "event " + event + " not sent: " + e);
            } finally {
                data.recycle();
            }
        }
    }

    /** a binder transaction holds 1 MB: artwork at most 320 px, a long queue cut at the end */
    private static Bundle shrink(Bundle b) {
        Object v = b.get("v");
        if (v instanceof MediaMetadata) {
            MediaMetadata md = (MediaMetadata) v;
            MediaMetadata.Builder builder = null;
            String[] keys = { MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_ALBUM_ART,
                    MediaMetadata.METADATA_KEY_DISPLAY_ICON };
            for (String key : keys) {
                android.graphics.Bitmap bm = md.getBitmap(key);
                if (bm == null || (bm.getWidth() <= MAX_ART && bm.getHeight() <= MAX_ART)) continue;
                float scale = (float) MAX_ART / Math.max(bm.getWidth(), bm.getHeight());
                if (builder == null) builder = new MediaMetadata.Builder(md);
                builder.putBitmap(key, android.graphics.Bitmap.createScaledBitmap(bm,
                        Math.max(1, (int) (bm.getWidth() * scale)), Math.max(1, (int) (bm.getHeight() * scale)), true));
            }
            if (builder == null) return b;
            Bundle out = new Bundle(b);
            out.putParcelable("v", builder.build());
            return out;
        }
        if (v instanceof ArrayList) {
            ArrayList<?> all = (ArrayList<?>) v;
            Parcel p = Parcel.obtain();
            int n = 0;
            while (n < all.size() && p.dataSize() < MAX_QUEUE_BYTES) p.writeValue(all.get(n++));
            p.recycle();
            if (n == all.size()) return b;
            Bundle out = new Bundle(b);
            ArrayList<QueueItem> cut = new ArrayList<QueueItem>();
            for (int i = 0; i < n; i++) cut.add((QueueItem) all.get(i));
            out.putParcelableArrayList("v", cut);
            return out;
        }
        return b;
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
        Bundle b = new Bundle();
        b.putParcelable("v", playbackInfo());
        emit(EV_AUDIO, b);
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
