/*
 * jbr [compat API 28]: minimal SliceProvider stub so manifest-declared SliceProviders load without NoClassDefFoundError.
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.app.PendingIntent;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * jbr [compat API 28]: minimal SliceProvider base class.
 * @hide
 */
public abstract class SliceProvider extends ContentProvider {
    public static final String SLICE_TYPE = "vnd.android.slice";

    public SliceProvider(String... autoGrantPermissions) {
    }

    public SliceProvider() {
    }

    @Override
    public void attachInfo(Context context, ProviderInfo info) {
        super.attachInfo(context, info);
    }

    @Override
    public final int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public final String getType(Uri uri) {
        return SLICE_TYPE;
    }

    @Override
    public final Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public final Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public final int update(Uri uri, ContentValues values, String selection,
            String[] selectionArgs) {
        return 0;
    }

    public Slice onBindSlice(Uri sliceUri, Set<SliceSpec> supportedSpecs) {
        return null;
    }

    public Slice onBindSlice(Uri sliceUri, List<SliceSpec> supportedSpecs) {
        return null;
    }

    public PendingIntent onCreatePermissionRequest(Uri sliceUri) {
        return null;
    }

    public Collection<Uri> onGetSliceDescendants(Uri uri) {
        return Collections.<Uri>emptyList();
    }

    public Uri onMapIntentToUri(Intent intent) {
        return null;
    }

    public void onSlicePinned(Uri sliceUri) {
    }

    public void onSliceUnpinned(Uri sliceUri) {
    }
}
