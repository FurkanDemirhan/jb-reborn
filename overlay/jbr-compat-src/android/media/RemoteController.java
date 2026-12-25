/*
 * Copyright (C) 2013 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.media;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;

import java.lang.ref.WeakReference;

/**
 * jbr [compat API 19]: shows and controls what other apps are playing (RemoteControlClient), over the 4.2
 * IRemoteControlDisplay interface. Needs notification access, see AudioManager.registerRemoteController().
 * jbr [AC220]: position, seeking and the user rating come as the "jbr." extras RemoteControlClient puts in the metadata.
 * @hide
 */
public final class RemoteController {
    private static final String TAG = "RemoteController";

    public static final int POSITION_SYNCHRONIZATION_NONE = 0;
    public static final int POSITION_SYNCHRONIZATION_CHECK = 1;

    private final Context mContext;
    private final OnClientUpdateListener mListener;
    private final Display mDisplay;

    // written on the handler thread only
    private volatile int mGeneration;
    private volatile Bundle mMetadata = new Bundle();
    private Bitmap mArtwork;
    private volatile int mState;   // jbr [AC220]
    private long mStateTime;

    private final Object mLock = new Object();
    private PendingIntent mClientIntent;
    private AudioManager mRegisteredWith;
    private int mArtworkWidth = -1;
    private int mArtworkHeight = -1;

    public RemoteController(Context context, OnClientUpdateListener updateListener)
            throws IllegalArgumentException {
        this(context, updateListener, null);
    }

    public RemoteController(Context context, OnClientUpdateListener updateListener, Looper looper)
            throws IllegalArgumentException {
        if (context == null) {
            throw new IllegalArgumentException("Invalid null Context");
        }
        if (updateListener == null) {
            throw new IllegalArgumentException("Invalid null OnClientUpdateListener");
        }
        if (looper == null) looper = Looper.myLooper();
        mContext = context;
        mListener = updateListener;
        mDisplay = new Display(this, new Handler(looper != null ? looper : Looper.getMainLooper()));
    }

    /** @hide */
    IRemoteControlDisplay jbrDisplay() {
        return mDisplay;
    }

    /** @hide */
    ComponentName jbrListener() {
        return new ComponentName(mContext, mListener.getClass());
    }

    /** @hide */
    void jbrSetRegistered(AudioManager manager) {
        synchronized (mLock) {
            mRegisteredWith = manager;
            if (manager != null && mArtworkWidth > 0) {
                manager.remoteControlDisplayUsesBitmapSize(mDisplay, mArtworkWidth, mArtworkHeight);
            }
        }
    }

    public boolean setArtworkConfiguration(int width, int height) throws IllegalArgumentException {
        if (width <= 0 || height <= 0) {
            return false;
        }
        synchronized (mLock) {
            mArtworkWidth = width;
            mArtworkHeight = height;
            if (mRegisteredWith != null) {
                mRegisteredWith.remoteControlDisplayUsesBitmapSize(mDisplay, width, height);
            }
        }
        return true;
    }

    public boolean clearArtworkConfiguration() {
        synchronized (mLock) {
            mArtworkWidth = -1;
            mArtworkHeight = -1;
            if (mRegisteredWith != null) {
                mRegisteredWith.remoteControlDisplayUsesBitmapSize(mDisplay, -1, -1);
            }
        }
        return true;
    }

    public boolean sendMediaKeyEvent(KeyEvent keyEvent) throws IllegalArgumentException {
        if (keyEvent == null) {
            return false;
        }
        final PendingIntent target;
        synchronized (mLock) {
            target = mClientIntent;
        }
        if (target == null) return false;
        Intent intent = new Intent(Intent.ACTION_MEDIA_BUTTON);
        intent.putExtra(Intent.EXTRA_KEY_EVENT, keyEvent);
        try {
            target.send(mContext, 0, intent);
            return true;
        } catch (PendingIntent.CanceledException e) {
            Log.w(TAG, "the player is gone", e);
            return false;
        }
    }

    /** jbr [AC220]: false if the player publishes no position or takes no seeking. */
    public boolean seekTo(long timeMs) throws IllegalArgumentException {
        if (timeMs < 0) throw new IllegalArgumentException("illegal negative time value");
        final IRemoteControlClient client = jbrClient("jbr.seek");
        if (client == null) return false;
        try {
            client.seekTo(mGeneration, timeMs);
            return true;
        } catch (RemoteException e) {
            Log.w(TAG, "the player is gone", e);
            return false;
        }
    }

    /** jbr [AC220]: players push their position themselves, so both modes need no work here. */
    public boolean setSynchronizationMode(int sync) throws IllegalArgumentException {
        if (sync != POSITION_SYNCHRONIZATION_NONE && sync != POSITION_SYNCHRONIZATION_CHECK) {
            throw new IllegalArgumentException("Unknown synchronization mode " + sync);
        }
        return true;
    }

    public long getEstimatedMediaPosition() {
        return jbrPosition(mMetadata, mState);
    }

    private IRemoteControlClient jbrClient(String key) {
        final IBinder binder = mMetadata.getBinder(key);
        return binder == null ? null : IRemoteControlClient.Stub.asInterface(binder);
    }

    // -1: unknown
    private static long jbrPosition(Bundle metadata, int state) {
        final long position = metadata.getLong("jbr.position", -1);
        if (position < 0) return -1;
        final boolean moving = state == RemoteControlClient.PLAYSTATE_PLAYING
                || state == RemoteControlClient.PLAYSTATE_FAST_FORWARDING
                || state == RemoteControlClient.PLAYSTATE_REWINDING;
        return RemoteControlClient.jbrPosition(position,
                SystemClock.elapsedRealtime() - metadata.getLong("jbr.position_time"),
                metadata.getFloat("jbr.speed"), moving,
                metadata.getLong(String.valueOf(MediaMetadataRetriever.METADATA_KEY_DURATION), -1));
    }

    private void onState(int state, long stateChangeTimeMs) {
        final long position = jbrPosition(mMetadata, mState);   // where the old state got to
        mState = state;
        mStateTime = stateChangeTimeMs;
        if (position < 0) mListener.onClientPlaybackStateUpdate(state);
        else mListener.onClientPlaybackStateUpdate(state, stateChangeTimeMs, position, mMetadata.getFloat("jbr.speed"));
    }

    /** The metadata last received, to read with getString() / getLong() / getBitmap(). */
    public MetadataEditor editMetadata() {
        return new MetadataEditor(mMetadata, mArtwork);
    }

    /** The current metadata; the user rating can be set if the player takes it. */
    public class MetadataEditor extends MediaMetadataEditor {
        private final Bundle mValues;
        private final Bitmap mBitmap;

        private Rating mRating;   // jbr [AC220]: put by the app, sent by apply()

        MetadataEditor(Bundle values, Bitmap bitmap) {
            mValues = values;
            mBitmap = bitmap;
        }

        @Override
        int[] editableKeys() {
            return mValues.getBinder("jbr.rating") != null ? new int[] { RATING_KEY_BY_USER } : new int[0];
        }

        @Override
        public synchronized MediaMetadataEditor putObject(int key, Object value) throws IllegalArgumentException {
            if (key == RATING_KEY_BY_USER && value instanceof Rating) mRating = (Rating) value;
            return this;
        }

        @Override
        Object editorValue(int key) {
            return key == BITMAP_KEY_ARTWORK ? mBitmap : mValues.get(String.valueOf(key));
        }

        @Override
        public synchronized void apply() {
            final IRemoteControlClient client = jbrClient("jbr.rating");
            if (mRating == null || client == null) return;
            final Bundle value = new Bundle();
            value.putParcelable("v", mRating);
            try {
                client.updateMetadata(mGeneration, RATING_KEY_BY_USER, value);
            } catch (RemoteException e) {
                Log.w(TAG, "the player is gone", e);
            }
            mRating = null;
        }
    }

    public interface OnClientUpdateListener {
        void onClientChange(boolean clearing);
        void onClientPlaybackStateUpdate(int state);
        void onClientPlaybackStateUpdate(int state, long stateChangeTimeMs, long currentPosMs, float speed);
        void onClientTransportControlUpdate(int transportControlFlags);
        void onClientMetadataUpdate(MetadataEditor metadataEditor);
    }

    // called on the handler; updates of an older client are dropped
    private void onClient(int generation, PendingIntent intent, boolean clearing) {
        if (generation == mGeneration && !clearing) return;
        mGeneration = generation;
        synchronized (mLock) {
            mClientIntent = intent;
        }
        mMetadata = new Bundle();
        mArtwork = null;
        mState = 0;
        mListener.onClientChange(clearing);
    }

    private void onMetadata(int generation, Bundle metadata, Bitmap artwork) {
        if (generation != mGeneration) return;
        boolean wanted;
        synchronized (mLock) {
            wanted = mArtworkWidth > 0;
        }
        boolean moved = false;
        if (metadata != null) {
            moved = metadata.getLong("jbr.position_time") != mMetadata.getLong("jbr.position_time");
            mMetadata = metadata;
        }
        if (artwork != null && wanted) mArtwork = artwork;
        if (metadata != null || (artwork != null && wanted)) {
            mListener.onClientMetadataUpdate(editMetadata());
        }
        final long position = moved ? jbrPosition(mMetadata, mState) : -1;   // jbr [AC220]
        if (position >= 0) {
            mListener.onClientPlaybackStateUpdate(mState, mStateTime, position, mMetadata.getFloat("jbr.speed"));
        }
    }

    // the service holds this binder: it must not keep the controller (and its Context) alive
    private static final class Display extends IRemoteControlDisplay.Stub {
        private final WeakReference<RemoteController> mController;
        private final Handler mHandler;

        Display(RemoteController controller, Handler handler) {
            mController = new WeakReference<RemoteController>(controller);
            mHandler = handler;
        }

        public void setCurrentClientId(final int generation, final PendingIntent intent, final boolean clearing) {
            mHandler.post(new Runnable() {
                public void run() {
                    RemoteController controller = mController.get();
                    if (controller != null) controller.onClient(generation, intent, clearing);
                }
            });
        }

        public void setPlaybackState(final int generation, final int state, final long stateChangeTimeMs) {
            mHandler.post(new Runnable() {
                public void run() {
                    RemoteController controller = mController.get();
                    if (controller != null && generation == controller.mGeneration) {
                        controller.onState(state, stateChangeTimeMs);
                    }
                }
            });
        }

        public void setTransportControlFlags(final int generation, final int flags) {
            mHandler.post(new Runnable() {
                public void run() {
                    RemoteController controller = mController.get();
                    if (controller != null && generation == controller.mGeneration) {
                        controller.mListener.onClientTransportControlUpdate(flags);
                    }
                }
            });
        }

        public void setMetadata(int generation, Bundle metadata) {
            postMetadata(generation, metadata, null);
        }

        public void setArtwork(int generation, Bitmap artwork) {
            postMetadata(generation, null, artwork);
        }

        public void setAllMetadata(int generation, Bundle metadata, Bitmap artwork) {
            postMetadata(generation, metadata, artwork);
        }

        private void postMetadata(final int generation, final Bundle metadata, final Bitmap artwork) {
            mHandler.post(new Runnable() {
                public void run() {
                    RemoteController controller = mController.get();
                    if (controller != null) controller.onMetadata(generation, metadata, artwork);
                }
            });
        }
    }
}
