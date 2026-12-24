/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.app.assist.AssistStructure;
import android.os.Parcel;
import android.os.Parcelable;
import android.view.autofill.AutofillId;

/**
 * jbr [compat API 26]: value holder of one request context. Never created on this ROM.
 * @hide
 */
public final class FillContext implements Parcelable {
    private final int mRequestId;
    private final AssistStructure mStructure;
    private final AutofillId mFocusedId;

    public FillContext(int requestId, AssistStructure structure, AutofillId focusedId) {
        mRequestId = requestId;
        mStructure = structure;
        mFocusedId = focusedId;
    }

    public int getRequestId() {
        return mRequestId;
    }

    public AssistStructure getStructure() {
        return mStructure;
    }

    public AutofillId getFocusedId() {
        return mFocusedId;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeInt(mRequestId);
        parcel.writeParcelable(mStructure, flags);
        parcel.writeParcelable(mFocusedId, flags);
    }

    public static final Parcelable.Creator<FillContext> CREATOR =
            new Parcelable.Creator<FillContext>() {
        public FillContext createFromParcel(Parcel parcel) {
            final ClassLoader loader = FillContext.class.getClassLoader();
            return new FillContext(parcel.readInt(),
                    (AssistStructure) parcel.readParcelable(loader),
                    (AutofillId) parcel.readParcelable(loader));
        }

        public FillContext[] newArray(int size) {
            return new FillContext[size];
        }
    };
}
