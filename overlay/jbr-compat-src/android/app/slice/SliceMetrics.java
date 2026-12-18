/*
 * jbr [compat API 28]: minimal SliceMetrics stub (no metrics logger on 4.2.2).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.content.Context;
import android.net.Uri;

/**
 * jbr [compat API 28]: minimal SliceMetrics no-op stub.
 * @hide
 */
public class SliceMetrics {
    public SliceMetrics(Context context, Uri uri) {
    }

    public void logVisible() {
    }

    public void logHidden() {
    }

    public void logTouch(int actionType, Uri subSlice) {
    }
}
