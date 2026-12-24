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

package android.hardware.display;

import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Display;
import android.view.Surface;

/**
 * jbr [compat API 19]: a virtual display, here always a screen capture made by MediaProjection.
 * @hide
 */
public final class VirtualDisplay {
    /** jbr: IDisplayManagerCallback event sent to the owner when the system ends its projection. @hide */
    public static final int JBR_EVENT_PROJECTION_STOPPED = 100;

    private final DisplayManagerGlobal mGlobal;
    private final Display mDisplay;
    private final IBinder mKey;
    private final Callback mCallback;
    private final Handler mHandler;
    private Surface mSurface;
    private boolean mReleased;

    VirtualDisplay(DisplayManagerGlobal global, Display display, IBinder key, Surface surface,
            Callback callback, Handler handler) {
        mGlobal = global;
        mDisplay = display;
        mKey = key;
        mSurface = surface;
        mCallback = callback;
        Looper looper = handler != null ? handler.getLooper() : Looper.myLooper();
        mHandler = new Handler(looper != null ? looper : Looper.getMainLooper());
    }

    public Display getDisplay() {
        return mDisplay;
    }

    public Surface getSurface() {
        return mSurface;
    }

    public void setSurface(Surface surface) {
        if (!mReleased && mSurface != surface) {
            mGlobal.setVirtualDisplaySurface(mKey, surface);
            mSurface = surface;
        }
    }

    public void resize(int width, int height, int densityDpi) {
        if (!mReleased) {
            mGlobal.resizeVirtualDisplay(mKey, width, height, densityDpi);
        }
    }

    public void release() {
        if (!mReleased) {
            mGlobal.releaseVirtualDisplay(mKey);
            jbrStopped();
        }
    }

    /** jbr: the display is gone (released, or its projection stopped). @hide */
    public void jbrStopped() {
        synchronized (this) {
            if (mReleased) return;
            mReleased = true;
        }
        mSurface = null;
        if (mCallback != null) {
            mHandler.post(new Runnable() {
                public void run() {
                    mCallback.onStopped();
                }
            });
        }
    }

    @Override
    public String toString() {
        return "VirtualDisplay{display=" + mDisplay + ", surface=" + mSurface + "}";
    }

    public static abstract class Callback {
        public Callback() { }
        public void onPaused() { }
        public void onResumed() { }
        public void onStopped() { }
    }
}
