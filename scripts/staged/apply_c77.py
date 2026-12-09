#!/usr/bin/env python3
"""C77 (rung 4 of docs/spikes/C1-camera2-legacy.md): LegacyCameraDevice + PerfMeasurement JNI, CameraMetadata.getKeysStatic stub tolerance,
and real MessageQueue/Looper/HandlerThread.quitSafely() (needed for clean CameraDevice.close() / GLThreadManager.quit()).
Needs C74/C75/C76. Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
import shutil

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FB = R + "/aosp-4.2.2/frameworks/base/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))


os.makedirs(FB + "core/jni/jbr_camera2", exist_ok=True)
for f in ("android_hardware_camera2_legacy_LegacyCameraDevice.cpp",
          "android_hardware_camera2_legacy_PerfMeasurement.cpp"):
    shutil.copyfile(SRC + "/overlay/jbr-camera2-jni/" + f, FB + "core/jni/jbr_camera2/" + f)
    print("copied:", f)

patch(FB + "core/jni/Android.mk", [(
    "\tandroid_hardware_Camera.cpp \\\n\tjbr_camera2/android_hardware_camera2_CameraMetadata.cpp \\\n\tandroid_hardware_SensorManager.cpp \\",
    "\tandroid_hardware_Camera.cpp \\\n\tjbr_camera2/android_hardware_camera2_CameraMetadata.cpp \\\n\tjbr_camera2/android_hardware_camera2_legacy_LegacyCameraDevice.cpp \\\n\tjbr_camera2/android_hardware_camera2_legacy_PerfMeasurement.cpp \\\n\tandroid_hardware_SensorManager.cpp \\",
)], "android_hardware_camera2_legacy_LegacyCameraDevice.cpp")

patch(FB + "core/jni/AndroidRuntime.cpp", [
    (
        "extern int register_android_hardware_Camera(JNIEnv *env);\nextern int register_android_hardware_camera2_CameraMetadata(JNIEnv *env);   // jbr [C75]\nextern int register_android_hardware_SensorManager(JNIEnv *env);",
        "extern int register_android_hardware_Camera(JNIEnv *env);\nextern int register_android_hardware_camera2_CameraMetadata(JNIEnv *env);   // jbr [C75]\nextern int register_android_hardware_camera2_legacy_LegacyCameraDevice(JNIEnv *env);   // jbr [C77]\nextern int register_android_hardware_camera2_legacy_PerfMeasurement(JNIEnv *env);   // jbr [C77]\nextern int register_android_hardware_SensorManager(JNIEnv *env);",
    ),
    (
        "    REG_JNI(register_android_hardware_Camera),\n    REG_JNI(register_android_hardware_camera2_CameraMetadata),   // jbr [C75]\n    REG_JNI(register_android_hardware_SensorManager),",
        "    REG_JNI(register_android_hardware_Camera),\n    REG_JNI(register_android_hardware_camera2_CameraMetadata),   // jbr [C75]\n    REG_JNI(register_android_hardware_camera2_legacy_LegacyCameraDevice),   // jbr [C77]\n    REG_JNI(register_android_hardware_camera2_legacy_PerfMeasurement),   // jbr [C77]\n    REG_JNI(register_android_hardware_SensorManager),",
    ),
], "register_android_hardware_camera2_legacy_LegacyCameraDevice")

patch(FB + "core/java/android/hardware/camera2/CameraMetadata.java", [(
    """                if (instance == null || instance.getProtected(key) != null) {
                    if (shouldKeyBeAdded(key, field, filterTags)) {
                        keyList.add(key);

                        if (VERBOSE) {
                            Log.v(TAG, "getKeysStatic - key was added - " + key);
                        }
                    } else if (VERBOSE) {
                        Log.v(TAG, "getKeysStatic - key was filtered - " + key);
                    }
                }""",
    """                try {
                    if (instance == null || instance.getProtected(key) != null) {
                        if (shouldKeyBeAdded(key, field, filterTags)) {
                            keyList.add(key);

                            if (VERBOSE) {
                                Log.v(TAG, "getKeysStatic - key was added - " + key);
                            }
                        } else if (VERBOSE) {
                            Log.v(TAG, "getKeysStatic - key was filtered - " + key);
                        }
                    }
                } catch (IllegalArgumentException e) {
                    // jbr [C77]: A10 link-only stub keys are absent from 5.1 native tag table
                    continue;
                }""",
)], "jbr [C77]")

patch(FB + "core/java/android/os/MessageQueue.java", [
    (
        """            synchronized (this) {
                if (mQuiting) {
                    return null;
                }

                // Try to retrieve the next message.  Return if found.""",
        """            synchronized (this) {
                // Try to retrieve the next message.  Return if found.""",
    ),
    (
        """                if (msg != null) {
                    if (now < msg.when) {
                        // Next message is not ready.  Set a timeout to wake up when it is ready.
                        nextPollTimeoutMillis = (int) Math.min(msg.when - now, Integer.MAX_VALUE);
                    } else {
                        // Got a message.
                        mBlocked = false;
                        if (prevMsg != null) {
                            prevMsg.next = msg.next;
                        } else {
                            mMessages = msg.next;
                        }
                        msg.next = null;
                        if (false) Log.v("MessageQueue", "Returning message: " + msg);
                        msg.markInUse();
                        return msg;
                    }
                } else {
                    // No more messages.
                    nextPollTimeoutMillis = -1;
                }""",
        """                if (msg != null) {
                    if (now < msg.when) {
                        if (mQuiting) {
                            return null;
                        }
                        // Next message is not ready.  Set a timeout to wake up when it is ready.
                        nextPollTimeoutMillis = (int) Math.min(msg.when - now, Integer.MAX_VALUE);
                    } else {
                        // Got a message.
                        mBlocked = false;
                        if (prevMsg != null) {
                            prevMsg.next = msg.next;
                        } else {
                            mMessages = msg.next;
                        }
                        msg.next = null;
                        if (false) Log.v("MessageQueue", "Returning message: " + msg);
                        msg.markInUse();
                        return msg;
                    }
                } else {
                    if (mQuiting) {
                        return null;
                    }
                    // No more messages.
                    nextPollTimeoutMillis = -1;
                }""",
    ),
    (
        """    final void quit() {
        if (!mQuitAllowed) {
            throw new RuntimeException("Main thread not allowed to quit.");
        }

        synchronized (this) {
            if (mQuiting) {
                return;
            }
            mQuiting = true;
        }
        nativeWake(mPtr);
    }""",
        """    final void quit() {
        quit(false);
    }

    /** jbr [C77]: support Looper.quitSafely() / HandlerThread.quitSafely() (API 18). */
    final void quit(boolean safe) {
        if (!mQuitAllowed) {
            throw new RuntimeException("Main thread not allowed to quit.");
        }

        synchronized (this) {
            if (mQuiting) {
                return;
            }
            mQuiting = true;
            if (safe) {
                removeAllFutureMessagesLocked();
            } else {
                removeAllMessagesLocked();
            }
        }
        nativeWake(mPtr);
    }

    private void removeAllMessagesLocked() {
        Message p = mMessages;
        while (p != null) {
            Message n = p.next;
            p.recycle();
            p = n;
        }
        mMessages = null;
    }

    private void removeAllFutureMessagesLocked() {
        final long now = SystemClock.uptimeMillis();
        Message p = mMessages;
        if (p != null) {
            if (p.when > now) {
                removeAllMessagesLocked();
            } else {
                Message n;
                for (;;) {
                    n = p.next;
                    if (n == null) {
                        return;
                    }
                    if (n.when > now) {
                        break;
                    }
                    p = n;
                }
                p.next = null;
                do {
                    p = n;
                    n = p.next;
                    p.recycle();
                } while (n != null);
            }
        }
    }""",
    ),
], "jbr [C77]")

patch(FB + "core/java/android/os/Looper.java", [(
    """    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public boolean isCurrentThread() { return false; }
    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public void quitSafely() {  }""",
    """    /**
     * jbr [C77]: API 23 helper.
     * @hide
     */
    public boolean isCurrentThread() { return Thread.currentThread() == mThread; }
    /**
     * jbr [C77]: API 18 safe quit (drains pending non-future messages before terminating looper).
     * @hide
     */
    public void quitSafely() { mQueue.quit(true); }""",
)], "jbr [C77]")

patch(FB + "core/java/android/os/HandlerThread.java", [(
    """    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public boolean quitSafely() { return false; }""",
    """    /**
     * jbr [C77]: API 18 safe quit (drains pending non-future messages before terminating looper).
     * @hide
     */
    public boolean quitSafely() {
        Looper looper = getLooper();
        if (looper != null) {
            looper.quitSafely();
            return true;
        }
        return false;
    }""",
)], "jbr [C77]")
