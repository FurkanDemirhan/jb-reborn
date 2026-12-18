/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.graphics.drawable;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Handler;
import android.os.Message;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.Log;

import java.io.FileInputStream;
import java.io.InputStream;

/**
 * jbr [compat API 23], hand-written (the generated stub had no data and a null CREATOR): an image source that can be loaded
 * as a Drawable — resource, bitmap, adaptive bitmap, compressed data, content URI or file path — with optional tint.
 */
public final class Icon implements Parcelable {
    private static final String TAG = "Icon";
    public static final int TYPE_BITMAP = 1;
    public static final int TYPE_RESOURCE = 2;
    public static final int TYPE_DATA = 3;
    public static final int TYPE_URI = 4;
    public static final int TYPE_ADAPTIVE_BITMAP = 5;
    public static final int TYPE_URI_ADAPTIVE_BITMAP = 6;
    private static final PorterDuff.Mode DEFAULT_TINT_MODE = PorterDuff.Mode.SRC_IN;

    private final int mType;
    private Bitmap mBitmap;            // BITMAP, ADAPTIVE_BITMAP
    private String mString1;           // RESOURCE: package, URI: uri string
    private int mInt1;                 // RESOURCE: id, DATA: offset
    private int mInt2;                 // DATA: length
    private byte[] mData;              // DATA
    private Resources mObj1;           // RESOURCE: resources of mString1 (lazily resolved)
    private ColorStateList mTintList;
    private PorterDuff.Mode mTintMode = DEFAULT_TINT_MODE;

    private Icon(int type) { mType = type; }

    public static Icon createWithResource(Context context, int resId) {
        if (context == null) throw new IllegalArgumentException("Context must not be null.");
        Icon i = new Icon(TYPE_RESOURCE); i.mInt1 = resId; i.mObj1 = context.getResources(); i.mString1 = context.getPackageName();
        return i;
    }
    public static Icon createWithResource(String resPackage, int resId) {
        if (resPackage == null) throw new IllegalArgumentException("Resource package name must not be null.");
        Icon i = new Icon(TYPE_RESOURCE); i.mInt1 = resId; i.mString1 = resPackage;
        return i;
    }
    public static Icon createWithBitmap(Bitmap bits) {
        if (bits == null) throw new IllegalArgumentException("Bitmap must not be null.");
        Icon i = new Icon(TYPE_BITMAP); i.mBitmap = bits; return i;
    }
    public static Icon createWithAdaptiveBitmap(Bitmap bits) {
        if (bits == null) throw new IllegalArgumentException("Bitmap must not be null.");
        Icon i = new Icon(TYPE_ADAPTIVE_BITMAP); i.mBitmap = bits; return i;
    }
    public static Icon createWithData(byte[] data, int offset, int length) {
        if (data == null) throw new IllegalArgumentException("Data must not be null.");
        Icon i = new Icon(TYPE_DATA); i.mData = data; i.mInt1 = offset; i.mInt2 = length; return i;
    }
    public static Icon createWithContentUri(String uri) {
        if (uri == null) throw new IllegalArgumentException("Uri must not be null.");
        Icon i = new Icon(TYPE_URI); i.mString1 = uri; return i;
    }
    public static Icon createWithContentUri(Uri uri) {
        if (uri == null) throw new IllegalArgumentException("Uri must not be null.");
        return createWithContentUri(uri.toString());
    }
    public static Icon createWithAdaptiveBitmapContentUri(String uri) {
        Icon i = createWithContentUri(uri); return new Icon(TYPE_URI_ADAPTIVE_BITMAP).copyUri(i);
    }
    public static Icon createWithAdaptiveBitmapContentUri(Uri uri) { return createWithAdaptiveBitmapContentUri(uri.toString()); }
    public static Icon createWithFilePath(String path) {
        if (path == null) throw new IllegalArgumentException("Path must not be null.");
        Icon i = new Icon(TYPE_URI); i.mString1 = path; return i;  // raw path as in SDK; getUri() adds the file scheme
    }
    private Icon copyUri(Icon o) { mString1 = o.mString1; return this; }

    public int getType() { return mType; }
    public int getResId() { checkType(TYPE_RESOURCE, "getResId"); return mInt1; }
    public String getResPackage() { checkType(TYPE_RESOURCE, "getResPackage"); return mString1; }
    public Uri getUri() {
        if (mType != TYPE_URI && mType != TYPE_URI_ADAPTIVE_BITMAP) throw new IllegalStateException("called getUri() on " + this);
        Uri uri = Uri.parse(mString1);
        return uri.getScheme() == null ? Uri.fromFile(new java.io.File(mString1)) : uri;
    }
    /** @hide */
    public Bitmap getBitmap() {
        if (mType != TYPE_BITMAP && mType != TYPE_ADAPTIVE_BITMAP) throw new IllegalStateException("called getBitmap() on " + this);
        return mBitmap;
    }
    private void checkType(int t, String m) { if (mType != t) throw new IllegalStateException("called " + m + "() on " + this); }

    public Icon setTint(int tint) { return setTintList(ColorStateList.valueOf(tint)); }
    public Icon setTintList(ColorStateList tintList) { mTintList = tintList; return this; }
    public Icon setTintMode(PorterDuff.Mode mode) { mTintMode = mode; return this; }
    /**
     * @hide
     */
    public Icon setTintBlendMode(android.graphics.BlendMode mode) {
        if (mode == null) {
            mTintMode = DEFAULT_TINT_MODE;
            return this;
        }
        try {
            mTintMode = PorterDuff.Mode.valueOf(mode.name());
        } catch (IllegalArgumentException e) {
            mTintMode = DEFAULT_TINT_MODE;
        }
        return this;
    }
    /** @hide */
    public boolean hasTint() { return mTintList != null || mTintMode != DEFAULT_TINT_MODE; }

    public Drawable loadDrawable(Context context) {
        Drawable d = loadDrawableInner(context);
        if (d != null && mTintList != null) {
            d = d.mutate();
            d.setColorFilter(mTintList.getColorForState(d.getState(), mTintList.getDefaultColor()), mTintMode);
        }
        return d;
    }

    public void loadDrawableAsync(final Context context, final OnDrawableLoadedListener listener, Handler handler) {
        final Handler h = handler != null ? handler : new Handler();
        new Thread("Icon.loadDrawableAsync") {
            @Override public void run() {
                final Drawable d = loadDrawable(context);
                h.post(new Runnable() { public void run() { listener.onDrawableLoaded(d); } });
            }
        }.start();
    }

    public void loadDrawableAsync(Context context, Message andThen) {
        if (andThen.getTarget() == null) throw new IllegalArgumentException("callback message must have a target handler");
        final Message m = andThen;
        final Context c = context;
        new Thread("Icon.loadDrawableAsync") {
            @Override public void run() { m.obj = loadDrawable(c); m.sendToTarget(); }
        }.start();
    }

    private Drawable loadDrawableInner(Context context) {
        try {
            switch (mType) {
                case TYPE_BITMAP:
                case TYPE_ADAPTIVE_BITMAP:
                    return new BitmapDrawable(context.getResources(), mBitmap);
                case TYPE_RESOURCE: {
                    if (mObj1 == null) {
                        if (TextUtils.equals(mString1, context.getPackageName()) || TextUtils.isEmpty(mString1)) {
                            mObj1 = context.getResources();
                        } else {
                            PackageManager pm = context.getPackageManager();
                            mObj1 = pm.getResourcesForApplication(mString1);
                        }
                    }
                    return mObj1.getDrawable(mInt1);
                }
                case TYPE_DATA:
                    return new BitmapDrawable(context.getResources(), BitmapFactory.decodeByteArray(mData, mInt1, mInt2));
                case TYPE_URI:
                case TYPE_URI_ADAPTIVE_BITMAP: {
                    Uri uri = getUri();
                    String scheme = uri.getScheme();
                    InputStream is = "content".equals(scheme) || "android.resource".equals(scheme)
                            ? context.getContentResolver().openInputStream(uri) : new FileInputStream(new java.io.File(uri.getPath()));
                    try {
                        return new BitmapDrawable(context.getResources(), BitmapFactory.decodeStream(is));
                    } finally {
                        is.close();
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to load drawable for " + this, e);
        }
        return null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Icon(typ=");
        switch (mType) {
            case TYPE_BITMAP: sb.append("BITMAP size=").append(mBitmap.getWidth()).append('x').append(mBitmap.getHeight()); break;
            case TYPE_ADAPTIVE_BITMAP: sb.append("BITMAP_MASKABLE size=").append(mBitmap.getWidth()).append('x').append(mBitmap.getHeight()); break;
            case TYPE_RESOURCE: sb.append("RESOURCE pkg=").append(mString1).append(String.format(" id=0x%08x", mInt1)); break;
            case TYPE_DATA: sb.append("DATA len=").append(mInt2); if (mInt1 != 0) sb.append(" off=").append(mInt1); break;
            default: sb.append("URI uri=").append(mString1);
        }
        return sb.append(')').toString();
    }

    public int describeContents() { return (mType == TYPE_BITMAP || mType == TYPE_ADAPTIVE_BITMAP || mType == TYPE_DATA) ? CONTENTS_FILE_DESCRIPTOR : 0; }

    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(mType);
        switch (mType) {
            case TYPE_BITMAP: case TYPE_ADAPTIVE_BITMAP: mBitmap.writeToParcel(dest, flags); break;
            case TYPE_RESOURCE: dest.writeString(mString1); dest.writeInt(mInt1); break;
            case TYPE_DATA: dest.writeInt(mInt2); dest.writeByteArray(mData, mInt1, mInt2); break;
            default: dest.writeString(mString1);
        }
        if (mTintList == null) dest.writeInt(0); else { dest.writeInt(1); mTintList.writeToParcel(dest, flags); }
        dest.writeInt(mTintMode.ordinal());
    }

    public static final Parcelable.Creator<Icon> CREATOR = new Parcelable.Creator<Icon>() {
        public Icon createFromParcel(Parcel in) {
            Icon i = new Icon(in.readInt());
            switch (i.mType) {
                case TYPE_BITMAP: case TYPE_ADAPTIVE_BITMAP: i.mBitmap = Bitmap.CREATOR.createFromParcel(in); break;
                case TYPE_RESOURCE: i.mString1 = in.readString(); i.mInt1 = in.readInt(); break;
                case TYPE_DATA: i.mInt2 = in.readInt(); i.mData = in.createByteArray(); i.mInt1 = 0; break;
                default: i.mString1 = in.readString();
            }
            if (in.readInt() == 1) i.mTintList = ColorStateList.CREATOR.createFromParcel(in);
            i.mTintMode = PorterDuff.Mode.values()[in.readInt()];
            return i;
        }
        public Icon[] newArray(int size) { return new Icon[size]; }
    };

    public interface OnDrawableLoadedListener {
        void onDrawableLoaded(Drawable d);
    }
}
