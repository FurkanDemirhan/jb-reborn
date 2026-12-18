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

    private SliceItem() {
    }

    /** Always null on this ROM. */
    public String getFormat() {
        return null;
    }

    /** Always null on this ROM. */
    public String getSubType() {
        return null;
    }

    /** Always empty on this ROM. */
    public List<String> getHints() {
        return Collections.emptyList();
    }

    public boolean hasHint(String hint) {
        return false;
    }

    public PendingIntent getAction() {
        return null;
    }

    public Bundle getBundle() {
        return null;
    }

    public Icon getIcon() {
        return null;
    }

    public int getInt() {
        return 0;
    }

    public long getLong() {
        return 0L;
    }

    public RemoteInput getRemoteInput() {
        return null;
    }

    public Slice getSlice() {
        return null;
    }

    public CharSequence getText() {
        return null;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
    }

    public static final Parcelable.Creator<SliceItem> CREATOR =
            new Parcelable.Creator<SliceItem>() {
        @Override
        public SliceItem createFromParcel(Parcel in) {
            return new SliceItem();
        }

        @Override
        public SliceItem[] newArray(int size) {
            return new SliceItem[size];
        }
    };
}
