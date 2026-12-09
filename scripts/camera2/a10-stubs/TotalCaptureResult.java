/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.hardware.camera2;

/** jbr [compat API 21], C36 (link-only). @hide */
public final class TotalCaptureResult extends CaptureResult {
    private TotalCaptureResult() { }
    public java.util.List<CaptureResult> getPartialResults() { return java.util.Collections.emptyList(); }
}
