/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.camera2;

/** jbr [compat API 21], hand-written. */
public class CameraAccessException extends android.util.AndroidException {
    public static final int CAMERA_DISABLED = 1;
    public static final int CAMERA_DISCONNECTED = 2;
    public static final int CAMERA_ERROR = 3;
    public static final int CAMERA_IN_USE = 4;
    public static final int MAX_CAMERAS_IN_USE = 5;
    private final int mReason;
    public CameraAccessException(int problem) { super("camera access problem " + problem); mReason = problem; }
    public CameraAccessException(int problem, String message) { super(message); mReason = problem; }
    public CameraAccessException(int problem, String message, Throwable cause) { super(message, cause); mReason = problem; }
    public CameraAccessException(int problem, Throwable cause) { super(String.valueOf(cause), cause); mReason = problem; }
    public final int getReason() { return mReason; }
}
