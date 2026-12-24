/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.view.autofill;

import android.os.Parcel;
import android.os.Parcelable;

/** jbr [compat API 26], hand-written: opaque id of a view for autofill. */
public final class AutofillId implements Parcelable {
    private final int mViewId;
    private final int mVirtualId;

    /** @hide */
    public AutofillId(int id) { this(id, -1); }
    /** @hide */
    public AutofillId(int id, int virtualId) { mViewId = id; mVirtualId = virtualId; }
    /** @hide */
    public AutofillId(AutofillId parent, int virtualId) { this(parent.mViewId, virtualId); }

    /** @hide */
    public int getViewId() { return mViewId; }
    /** @hide */
    public boolean isVirtual() { return mVirtualId != -1; }
    /** @hide */
    public int getVirtualChildIntId() { return mVirtualId; }

    @Override public int hashCode() { return 31 * (31 + mViewId) + mVirtualId; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutofillId)) return false;
        AutofillId a = (AutofillId) o;
        return mViewId == a.mViewId && mVirtualId == a.mVirtualId;
    }
    @Override public String toString() { return mVirtualId == -1 ? "" + mViewId : mViewId + ":" + mVirtualId; }

    public int describeContents() { return 0; }
    public void writeToParcel(Parcel p, int flags) { p.writeInt(mViewId); p.writeInt(mVirtualId); }
    public static final Parcelable.Creator<AutofillId> CREATOR = new Parcelable.Creator<AutofillId>() {
        public AutofillId createFromParcel(Parcel p) { return new AutofillId(p.readInt(), p.readInt()); }
        public AutofillId[] newArray(int size) { return new AutofillId[size]; }
    };
}
