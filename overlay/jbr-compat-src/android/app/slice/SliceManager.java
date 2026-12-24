/*
 * jbr [compat API 28]: minimal SliceManager stub (no slice host or service on 4.2.2).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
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
        mContext = null;
    }

    /** @hide */
    public SliceManager(Context context, Handler handler) {
        mContext = context;
    }
    private final Context mContext;

    public Slice bindSlice(Uri uri, Set<SliceSpec> supportedSpecs) {
        if (uri == null) return null;
        Bundle extras = new Bundle();
        extras.putParcelable("slice_uri", uri);
        extras.putParcelableArrayList("supported_specs", list(supportedSpecs));
        return (Slice) callProvider(uri, "bind_slice", extras);
    }

    public Slice bindSlice(Uri uri, List<SliceSpec> supportedSpecs) {
        return bindSlice(uri, set(supportedSpecs));
    }

    public Slice bindSlice(Intent intent, Set<SliceSpec> supportedSpecs) {
        if (intent == null || mContext == null) return null;
        Uri staticUri = resolveStatic(intent);
        if (staticUri != null) return bindSlice(staticUri, supportedSpecs);
        Uri provider = providerUri(intent);
        if (provider == null) return null;
        Bundle extras = new Bundle();
        extras.putParcelable("slice_intent", intent);
        extras.putParcelableArrayList("supported_specs", list(supportedSpecs));
        return (Slice) callProvider(provider, "map_slice", extras);
    }

    public Slice bindSlice(Intent intent, List<SliceSpec> supportedSpecs) {
        return bindSlice(intent, set(supportedSpecs));
    }

    private static Set<SliceSpec> set(List<SliceSpec> specs) {
        return specs == null ? null : new HashSet<SliceSpec>(specs);
    }

    private static ArrayList<SliceSpec> list(Set<SliceSpec> specs) {
        return specs == null ? new ArrayList<SliceSpec>() : new ArrayList<SliceSpec>(specs);
    }

    private Object callProvider(Uri uri, String method, Bundle extras) {
        if (mContext == null) return null;
        ContentProviderClient provider =
                mContext.getContentResolver().acquireUnstableContentProviderClient(uri);
        if (provider == null) {
            return null;
        }
        try {
            Bundle result = provider.call(method, null, extras);
            return result == null ? null : result.getParcelable("slice");
        } catch (RemoteException e) {
            return null;
        } catch (RuntimeException e) {
            return null;
        } finally {
            provider.release();
        }
    }

    private Uri resolveStatic(Intent intent) {
        Uri data = intent.getData();
        if (data != null && SliceProvider.SLICE_TYPE.equals(
                mContext.getContentResolver().getType(data))) {
            return data;
        }
        ResolveInfo info = mContext.getPackageManager()
                .resolveActivity(intent, PackageManager.GET_META_DATA);
        if (info != null && info.activityInfo != null && info.activityInfo.metaData != null) {
            String uri = info.activityInfo.metaData.getString(SLICE_METADATA_KEY);
            if (uri != null) return Uri.parse(uri);
        }
        return null;
    }

    private Uri providerUri(Intent intent) {
        Intent query = new Intent(intent);
        if (!query.hasCategory(CATEGORY_SLICE)) query.addCategory(CATEGORY_SLICE);
        List<ResolveInfo> providers =
                mContext.getPackageManager().queryIntentContentProviders(query, 0);
        if (providers == null || providers.isEmpty() || providers.get(0).providerInfo == null) {
            return null;
        }
        return new Uri.Builder().scheme(ContentResolver.SCHEME_CONTENT)
                .authority(providers.get(0).providerInfo.authority).build();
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
        if (intent == null || mContext == null) return null;
        Uri staticUri = resolveStatic(intent);
        if (staticUri != null) return staticUri;
        Uri provider = providerUri(intent);
        if (provider == null) return null;
        Bundle extras = new Bundle();
        extras.putParcelable("slice_intent", intent);
        return (Uri) callProvider(provider, "map_only", extras);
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
