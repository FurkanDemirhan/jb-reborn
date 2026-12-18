/*
 * jbr [compat API 28]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * jbr [compat API 28]: real value type (type name and revision) of a slice. This ROM has no slice
 * host, so slices are never rendered.
 * @hide
 */
public final class SliceSpec implements Parcelable {
    private final String mType;
    private final int mRevision;

    public SliceSpec(String type, int revision) {
        if (type == null) {
            throw new NullPointerException("type must not be null");
        }
        mType = type;
        mRevision = revision;
    }

    public SliceSpec(Parcel source) {   // public on Android 10 (API parity)
        mType = source.readString();
        mRevision = source.readInt();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mType);
        dest.writeInt(mRevision);
    }

    public static final Parcelable.Creator<SliceSpec> CREATOR = new Parcelable.Creator<SliceSpec>() {
        @Override
        public SliceSpec createFromParcel(Parcel source) {
            return new SliceSpec(source);
        }

        @Override
        public SliceSpec[] newArray(int size) {
            return new SliceSpec[size];
        }
    };

    public String getType() {
        return mType;
    }

    public int getRevision() {
        return mRevision;
    }

    /** Returns true if a renderer for this spec can render the candidate spec. */
    public boolean canRender(SliceSpec candidate) {
        if (!mType.equals(candidate.mType)) {
            return false;
        }
        return mRevision >= candidate.mRevision;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof SliceSpec)) {
            return false;
        }
        SliceSpec other = (SliceSpec) obj;
        return mType.equals(other.mType) && mRevision == other.mRevision;
    }

    @Override
    public int hashCode() {
        return mType.hashCode() * 31 + mRevision;
    }

    @Override
    public String toString() {
        return String.format("SliceSpec{%s,%d}", mType, mRevision);
    }
}
