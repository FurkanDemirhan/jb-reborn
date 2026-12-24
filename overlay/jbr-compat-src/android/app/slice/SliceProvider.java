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
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * jbr [compat API 28]: minimal SliceProvider base class.
 * @hide
 */
public abstract class SliceProvider extends ContentProvider {
    public static final String SLICE_TYPE = "vnd.android.slice";

    private final String[] mAutoGrantPermissions;

    public SliceProvider(String... autoGrantPermissions) {
        mAutoGrantPermissions = autoGrantPermissions;
    }

    public SliceProvider() {
        mAutoGrantPermissions = new String[0];
    }

    /**
     * Serves {@link SliceManager#bindSlice} and {@link SliceManager#mapIntentToUri}.
     * There is no SliceManagerService to record user grants, so only this app, the system and
     * holders of an auto-grant permission get a slice.
     */
    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        boolean bind = "bind_slice".equals(method);
        boolean bindIntent = "map_slice".equals(method);
        boolean mapOnly = "map_only".equals(method);
        if (extras == null || (!bind && !bindIntent && !mapOnly)) {
            return super.call(method, arg, extras);
        }
        Uri uri;
        if (bind) {
            uri = extras.getParcelable("slice_uri");
        } else {
            Intent intent = extras.getParcelable("slice_intent");
            if (intent == null) return null;
            uri = onMapIntentToUri(intent);
        }
        Bundle result = new Bundle();
        if (mapOnly) {
            result.putParcelable("slice", uri);
            return result;
        }
        Slice slice = null;
        if (uri != null && mayBind()) {
            ArrayList<SliceSpec> specs = extras.getParcelableArrayList("supported_specs");
            Set<SliceSpec> supported = new HashSet<SliceSpec>();
            if (specs != null) supported.addAll(specs);
            slice = onBindSlice(uri, supported);
        }
        result.putParcelable("slice", slice);
        return result;
    }

    private boolean mayBind() {
        int uid = Binder.getCallingUid();
        if (uid == Process.myUid() || uid == Process.SYSTEM_UID) return true;
        if (mAutoGrantPermissions == null) return false;
        for (int i = 0; i < mAutoGrantPermissions.length; i++) {
            if (getContext().checkPermission(mAutoGrantPermissions[i], Binder.getCallingPid(), uid)
                    == PackageManager.PERMISSION_GRANTED) {
                return true;
            }
        }
        return false;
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
        return onBindSlice(sliceUri, new ArrayList<SliceSpec>(supportedSpecs));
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
