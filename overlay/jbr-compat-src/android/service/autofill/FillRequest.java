/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 26]: value holder of a fill request. No request is ever delivered on this ROM.
 * @hide
 */
public final class FillRequest implements Parcelable {
    public static final int FLAG_MANUAL_REQUEST = 0x1;
    public static final int FLAG_COMPATIBILITY_MODE_REQUEST = 0x2;
    public static final int INVALID_REQUEST_ID = Integer.MIN_VALUE;

    private final int mId;
    private final List<FillContext> mContexts;
    private final Bundle mClientState;
    private final int mFlags;

    public FillRequest(int id, List<FillContext> contexts, Bundle clientState, int flags) {
        mId = id;
        mContexts = contexts == null ? Collections.<FillContext>emptyList()
                : Collections.unmodifiableList(contexts);
        mClientState = clientState;
        mFlags = flags;
    }

    public int getId() {
        return mId;
    }

    public List<FillContext> getFillContexts() {
        return mContexts;
    }

    public Bundle getClientState() {
        return mClientState;
    }

    public int getFlags() {
        return mFlags;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeInt(mId);
        parcel.writeList(mContexts);
        parcel.writeBundle(mClientState);
        parcel.writeInt(mFlags);
    }

    public static final Parcelable.Creator<FillRequest> CREATOR =
            new Parcelable.Creator<FillRequest>() {
        public FillRequest createFromParcel(Parcel parcel) {
            final int id = parcel.readInt();
            final List<FillContext> contexts =
                    parcel.readArrayList(FillContext.class.getClassLoader());
            return new FillRequest(id, contexts, parcel.readBundle(), parcel.readInt());
        }

        public FillRequest[] newArray(int size) {
            return new FillRequest[size];
        }
    };
}
