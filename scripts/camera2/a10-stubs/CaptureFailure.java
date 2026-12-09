/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.hardware.camera2;

/** jbr [compat API 21], C36 (link-only). @hide */
public class CaptureFailure {
    public static final int REASON_ERROR = 0;
    public static final int REASON_FLUSHED = 1;
    /** @hide */ protected CaptureFailure() { }
    public CaptureRequest getRequest() { return null; }
    public long getFrameNumber() { return 0; }
    public int getReason() { return REASON_ERROR; }
    public boolean wasImageCaptured() { return false; }
    public int getSequenceId() { return 0; }
}
