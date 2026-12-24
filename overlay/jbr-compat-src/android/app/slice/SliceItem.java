/*
 * jbr [compat API 28]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.app.PendingIntent;
import android.app.RemoteInput;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.Pair;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 28]: API shape only. Slices never reach an app on this ROM, so no SliceItem is
 * ever created; the getters report nothing.
 * @hide
 */
public final class SliceItem implements Parcelable {
    public static final String FORMAT_SLICE = "slice";
    public static final String FORMAT_TEXT = "text";
    public static final String FORMAT_IMAGE = "image";
    public static final String FORMAT_ACTION = "action";
    public static final String FORMAT_INT = "int";
    public static final String FORMAT_LONG = "long";
    public static final String FORMAT_REMOTE_INPUT = "input";
    public static final String FORMAT_BUNDLE = "bundle";

    private final Object mObj;
    private final String mFormat;
    private final String mSubType;
    private final List<String> mHints;

    SliceItem(Object obj, String format, String subType, List<String> hints) {
        mObj = obj;
        mFormat = format;
        mSubType = subType;
        mHints = hints == null ? new ArrayList<String>() : new ArrayList<String>(hints);
    }

    private static SliceItem readFromParcel(Parcel in) {
        List<String> hints = new ArrayList<String>();
        in.readStringList(hints);
        String format = in.readString();
        String subType = in.readString();
        Object obj = in.readInt() != 0 ? readObj(format, in) : null;
        return new SliceItem(obj, format, subType, hints);
    }

    private static Object readObj(String format, Parcel in) {
        if (FORMAT_SLICE.equals(format)) return Slice.CREATOR.createFromParcel(in);
        if (FORMAT_TEXT.equals(format)) return TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(in);
        if (FORMAT_IMAGE.equals(format)) return Icon.CREATOR.createFromParcel(in);
        if (FORMAT_INT.equals(format)) return in.readInt();
        if (FORMAT_LONG.equals(format)) return in.readLong();
        if (FORMAT_REMOTE_INPUT.equals(format)) return RemoteInput.CREATOR.createFromParcel(in);
        if (FORMAT_BUNDLE.equals(format)) return in.readBundle();
        if (FORMAT_ACTION.equals(format)) {
            return new Pair<PendingIntent, Slice>(PendingIntent.CREATOR.createFromParcel(in),
                    Slice.CREATOR.createFromParcel(in));
        }
        throw new RuntimeException("Unsupported type " + format);
    }

    /** Always null on this ROM. */
    public String getFormat() {
        return mFormat;
    }

    public String getSubType() {
        return mSubType;
    }

    public List<String> getHints() {
        return Collections.unmodifiableList(mHints);
    }

    public boolean hasHint(String hint) {
        return mHints.contains(hint);
    }

    @SuppressWarnings("unchecked")
    public PendingIntent getAction() {
        return mObj == null ? null : ((Pair<PendingIntent, Slice>) mObj).first;
    }

    public Bundle getBundle() {
        return (Bundle) mObj;
    }

    public Icon getIcon() {
        return (Icon) mObj;
    }

    public int getInt() {
        return (Integer) mObj;
    }

    public long getLong() {
        return (Long) mObj;
    }

    public RemoteInput getRemoteInput() {
        return (RemoteInput) mObj;
    }

    @SuppressWarnings("unchecked")
    public Slice getSlice() {
        if (FORMAT_ACTION.equals(mFormat)) {
            return mObj == null ? null : ((Pair<PendingIntent, Slice>) mObj).second;
        }
        return (Slice) mObj;
    }

    public CharSequence getText() {
        return (CharSequence) mObj;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void writeToParcel(Parcel out, int flags) {
        out.writeStringList(mHints);
        out.writeString(mFormat);
        out.writeString(mSubType);
        out.writeInt(mObj != null ? 1 : 0);
        if (mObj == null) return;
        if (FORMAT_TEXT.equals(mFormat)) {
            TextUtils.writeToParcel((CharSequence) mObj, out, flags);
        } else if (FORMAT_INT.equals(mFormat)) {
            out.writeInt((Integer) mObj);
        } else if (FORMAT_LONG.equals(mFormat)) {
            out.writeLong((Long) mObj);
        } else if (FORMAT_BUNDLE.equals(mFormat)) {
            out.writeBundle((Bundle) mObj);
        } else if (FORMAT_ACTION.equals(mFormat)) {
            Pair<PendingIntent, Slice> action = (Pair<PendingIntent, Slice>) mObj;
            action.first.writeToParcel(out, flags);
            action.second.writeToParcel(out, flags);
        } else {
            ((Parcelable) mObj).writeToParcel(out, flags);
        }
    }

    public static final Parcelable.Creator<SliceItem> CREATOR =
            new Parcelable.Creator<SliceItem>() {
        @Override
        public SliceItem createFromParcel(Parcel in) {
            return readFromParcel(in);
        }

        @Override
        public SliceItem[] newArray(int size) {
            return new SliceItem[size];
        }
    };
}
