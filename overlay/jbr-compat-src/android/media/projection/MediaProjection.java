/*
 * Copyright (C) 2014 The Android Open Source Project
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

package android.media.projection;

import android.hardware.display.DisplayManagerGlobal;
import android.hardware.display.IDisplayManagerCallback;
import android.hardware.display.VirtualDisplay;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Surface;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * jbr [compat API 21]: a screen capture session the user agreed to. Get one from MediaProjectionManager.
 * @hide
 */
public final class MediaProjection {
    private final DisplayManagerGlobal mGlobal;
    private final IBinder mToken;
    private final HashMap<Callback, Handler> mCallbacks = new HashMap<Callback, Handler>();
    private final ArrayList<VirtualDisplay> mDisplays = new ArrayList<VirtualDisplay>();

    // the service watches this binder: it is also how it notices that the owner died
    private final IDisplayManagerCallback.Stub mClient = new IDisplayManagerCallback.Stub() {
        public void onDisplayEvent(int displayId, int event) {
            if (event == VirtualDisplay.JBR_EVENT_PROJECTION_STOPPED) {
                dispatchStop();
            }
        }
    };

    MediaProjection(DisplayManagerGlobal global, IBinder token) {
        mGlobal = global;
        mToken = token;
    }

    boolean start() {
        return mGlobal.startProjection(mToken, mClient);
    }

    /** flags are ignored: a projection display mirrors the screen unless the app puts its own windows on it. */
    public VirtualDisplay createVirtualDisplay(String name, int width, int height, int dpi, int flags,
            Surface surface, VirtualDisplay.Callback callback, Handler handler) {
        VirtualDisplay display = mGlobal.createVirtualDisplay(mToken, name, width, height, dpi, surface,
                callback, handler);
        if (display != null) {
            synchronized (mCallbacks) {
                mDisplays.add(display);
            }
        }
        return display;
    }

    public void registerCallback(Callback callback, Handler handler) {
        if (callback == null) return;
        Looper looper = handler != null ? handler.getLooper() : Looper.myLooper();
        synchronized (mCallbacks) {
            mCallbacks.put(callback, new Handler(looper != null ? looper : Looper.getMainLooper()));
        }
    }

    public void unregisterCallback(Callback callback) {
        if (callback == null) return;
        synchronized (mCallbacks) {
            mCallbacks.remove(callback);
        }
    }

    public void stop() {
        mGlobal.stopProjection(mToken);
    }

    private void dispatchStop() {
        synchronized (mCallbacks) {
            for (VirtualDisplay display : mDisplays) {
                display.jbrStopped();
            }
            mDisplays.clear();
            for (Map.Entry<Callback, Handler> entry : mCallbacks.entrySet()) {
                final Callback callback = entry.getKey();
                entry.getValue().post(new Runnable() {
                    public void run() {
                        callback.onStop();
                    }
                });
            }
        }
    }

    public static abstract class Callback {
        public Callback() { }
        public void onStop() { }
    }
}
