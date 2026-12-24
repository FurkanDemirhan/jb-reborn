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
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;

import java.lang.ref.WeakReference;

/**
 * jbr [compat API 19]: shows and controls what other apps are playing (RemoteControlClient), over the 4.2
 * IRemoteControlDisplay interface. Needs notification access, see AudioManager.registerRemoteController().
 * That interface carries no playback position, so there is no scrubbing.
 * @hide
 */
public final class RemoteController {
    private static final String TAG = "RemoteController";

    public static final int POSITION_SYNCHRONIZATION_NONE = 0;
    public static final int POSITION_SYNCHRONIZATION_CHECK = 1;

    private final Context mContext;
    private final OnClientUpdateListener mListener;
    private final Display mDisplay;

    // handler thread only
    private int mGeneration;
    private Bundle mMetadata = new Bundle();
    private Bitmap mArtwork;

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

    public boolean seekTo(long timeMs) throws IllegalArgumentException {
        return false;   // 4.2 players cannot be asked to seek
    }

    public boolean setSynchronizationMode(int sync) throws IllegalArgumentException {
        return sync == POSITION_SYNCHRONIZATION_NONE;
    }

    public long getEstimatedMediaPosition() {
        return -1;   // unknown: 4.2 players publish no position
    }

    /** The metadata last received, to read with getString() / getLong() / getBitmap(). */
    public MetadataEditor editMetadata() {
        return new MetadataEditor(mMetadata, mArtwork);
    }

    /** Read access to the current metadata. Editing (ratings) is not supported by 4.2 players. */
    public class MetadataEditor extends MediaMetadataEditor {
        private final Bundle mValues;
        private final Bitmap mBitmap;

        MetadataEditor(Bundle values, Bitmap bitmap) {
            mValues = values;
            mBitmap = bitmap;
        }

        @Override
        Object editorValue(int key) {
            return key == BITMAP_KEY_ARTWORK ? mBitmap : mValues.get(String.valueOf(key));
        }

        @Override
        public void apply() {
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
        mListener.onClientChange(clearing);
    }

    private void onMetadata(int generation, Bundle metadata, Bitmap artwork) {
        if (generation != mGeneration) return;
        boolean wanted;
        synchronized (mLock) {
            wanted = mArtworkWidth > 0;
        }
        if (metadata != null) mMetadata = metadata;
        if (artwork != null && wanted) mArtwork = artwork;
        if (metadata != null || (artwork != null && wanted)) {
            mListener.onClientMetadataUpdate(editMetadata());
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

        public void setPlaybackState(final int generation, final int state, long stateChangeTimeMs) {
            mHandler.post(new Runnable() {
                public void run() {
                    RemoteController controller = mController.get();
                    if (controller != null && generation == controller.mGeneration) {
                        controller.mListener.onClientPlaybackStateUpdate(state);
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
