package com.jbr.selftest;

import android.hardware.input.InputManager;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;

/** Finger with timing, which "input" of 4.2 lacks. usage: app_process /system/bin com.jbr.selftest.Touch x1 y1 x2 y2 milliseconds */
public class Touch {
    private static void send(long down, int action, float x, float y) {
        MotionEvent e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0);
        e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        InputManager.getInstance().injectInputEvent(e, InputManager.INJECT_INPUT_EVENT_MODE_WAIT_FOR_FINISH);
    }

    public static void main(String[] a) throws Exception {
        float x1 = Float.parseFloat(a[0]), y1 = Float.parseFloat(a[1]), x2 = Float.parseFloat(a[2]), y2 = Float.parseFloat(a[3]);
        int steps = Math.max(1, Integer.parseInt(a[4]) / 20);
        long down = SystemClock.uptimeMillis();
        send(down, MotionEvent.ACTION_DOWN, x1, y1);
        for (int i = 1; i <= steps; i++) {
            Thread.sleep(20);
            send(down, MotionEvent.ACTION_MOVE, x1 + (x2 - x1) * i / steps, y1 + (y2 - y1) * i / steps);
        }
        send(down, MotionEvent.ACTION_UP, x2, y2);
        System.exit(0);
    }
}
