/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.systemui;

import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * jbr [C90]: flashlight for the Quick Settings tile. Camera HAL1 has no torch-only mode, so the torch is "camera open + flash mode torch +
 * preview running into a throw-away SurfaceTexture" (the usual 4.x flashlight recipe). Limits: the camera is busy while the torch is on
 * (the Camera app then reports "camera in use"); an automatic switch-off after 15 minutes protects the LED and the battery.
 */
public final class JbrTorch {
    private static final String TAG = "JbrTorch";
    private static final long AUTO_OFF_MS = 15 * 60 * 1000;

    public interface Listener { void onTorchChanged(boolean on); }

    private static final Handler sHandler = new Handler(Looper.getMainLooper());
    private static final ArrayList<Listener> sListeners = new ArrayList<Listener>();
    private static Camera sCamera;
    private static SurfaceTexture sTexture;
    private static final Runnable sAutoOff = new Runnable() { public void run() { set(false); } };

    private JbrTorch() { }

    public static synchronized boolean isOn() { return sCamera != null; }

    public static synchronized void addListener(Listener l) { sListeners.add(l); }

    /** @return true when the torch is in the requested state afterwards */
    public static synchronized boolean set(boolean on) {
        if (on == (sCamera != null)) return true;
        if (on) {
            Camera c = null;
            try {
                c = Camera.open();
                Camera.Parameters p = c.getParameters();
                List<String> modes = p.getSupportedFlashModes();
                if (modes == null || !modes.contains(Camera.Parameters.FLASH_MODE_TORCH)) {
                    Log.w(TAG, "no torch flash mode");
                    c.release();
                    return false;
                }
                p.setFlashMode(Camera.Parameters.FLASH_MODE_TORCH);
                c.setParameters(p);
                sTexture = new SurfaceTexture(0);
                c.setPreviewTexture(sTexture);
                c.startPreview();
                sCamera = c;
            } catch (Exception e) {
                Log.w(TAG, "torch on failed (camera busy?)", e);
                if (c != null) try { c.release(); } catch (Exception ignored) { }
                sTexture = null;
                return false;
            }
            sHandler.removeCallbacks(sAutoOff);
            sHandler.postDelayed(sAutoOff, AUTO_OFF_MS);
        } else {
            sHandler.removeCallbacks(sAutoOff);
            try { sCamera.stopPreview(); } catch (Exception ignored) { }
            try { sCamera.release(); } catch (Exception ignored) { }
            sCamera = null;
            if (sTexture != null) { sTexture.release(); sTexture = null; }
        }
        final boolean state = on;
        for (final Listener l : new ArrayList<Listener>(sListeners)) {
            sHandler.post(new Runnable() { public void run() { l.onTorchChanged(state); } });
        }
        return true;
    }
}
