/*
 * jbr [compat API 28]: minimal SliceManager stub (no slice host or service on 4.2.2).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * jbr [compat API 28]: minimal SliceManager stub (registered in ContextImpl under SLICE_SERVICE).
 * @hide
 */
public class SliceManager {
    /** @hide */
    public static final String ACTION_REQUEST_SLICE_PERMISSION =
            "com.android.intent.action.REQUEST_SLICE_PERMISSION";
    public static final String CATEGORY_SLICE = "android.app.slice.category.SLICE";
    public static final String SLICE_METADATA_KEY = "android.metadata.SLICE_URI";

    /** @hide */
    public SliceManager() {
    }

    /** @hide */
    public SliceManager(Context context, Handler handler) {
    }

    public Slice bindSlice(Uri uri, Set<SliceSpec> supportedSpecs) {
        return null;
    }

    public Slice bindSlice(Uri uri, List<SliceSpec> supportedSpecs) {
        return null;
    }

    public Slice bindSlice(Intent intent, Set<SliceSpec> supportedSpecs) {
        return null;
    }

    public Slice bindSlice(Intent intent, List<SliceSpec> supportedSpecs) {
        return null;
    }

    public int checkSlicePermission(Uri uri, int pid, int uid) {
        return PackageManager.PERMISSION_DENIED;
    }

    public List<Uri> getPinnedSlices() {
        return Collections.<Uri>emptyList();
    }

    public Set<SliceSpec> getPinnedSpecs(Uri uri) {
        return Collections.<SliceSpec>emptySet();
    }

    public Collection<Uri> getSliceDescendants(Uri uri) {
        return Collections.<Uri>emptyList();
    }

    public void grantSlicePermission(String toPackage, Uri uri) {
    }

    public Uri mapIntentToUri(Intent intent) {
        return null;
    }

    public void pinSlice(Uri uri, Set<SliceSpec> specs) {
    }

    public void pinSlice(Uri uri, List<SliceSpec> specs) {
    }

    public void revokeSlicePermission(String toPackage, Uri uri) {
    }

    public void unpinSlice(Uri uri) {
    }
}
