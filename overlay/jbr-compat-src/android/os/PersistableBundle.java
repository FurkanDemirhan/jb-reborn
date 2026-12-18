/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.os;

import java.util.Collections;
import java.util.HashMap;

/**
 * A mapping from String values to various types that can be saved to persistent storage (jbr [compat API 21],
 * hand-written on top of this platform's BaseBundle; contents are not restricted to persistable types).
 * @hide
 */
public final class PersistableBundle extends BaseBundle implements Cloneable, Parcelable {
    public static final PersistableBundle EMPTY;

    static {
        EMPTY = new PersistableBundle();
        EMPTY.mMap = Collections.unmodifiableMap(new HashMap<String, Object>());
    }

    public PersistableBundle() {
        super();
    }

    public PersistableBundle(int capacity) {
        super(capacity);
    }

    public PersistableBundle(PersistableBundle b) {
        super();
        b.unparcel();
        mMap.putAll(b.mMap);
    }

    @Override
    public Object clone() {
        return new PersistableBundle(this);
    }

    public PersistableBundle deepCopy() {
        PersistableBundle copy = new PersistableBundle(this);
        for (String key : copy.mMap.keySet()) {
            Object v = copy.mMap.get(key);
            if (v instanceof PersistableBundle) copy.mMap.put(key, ((PersistableBundle) v).deepCopy());
        }
        return copy;
    }

    public void putPersistableBundle(String key, PersistableBundle value) {
        unparcel();
        mMap.put(key, value);
    }

    public PersistableBundle getPersistableBundle(String key) {
        unparcel();
        Object o = mMap.get(key);
        return o instanceof PersistableBundle ? (PersistableBundle) o : null;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public synchronized String toString() {
        if (mParcelledData != null) {
            return "PersistableBundle[mParcelledData.dataSize=" + mParcelledData.dataSize() + "]";
        }
        return "PersistableBundle[" + mMap.toString() + "]";
    }

    public static final Parcelable.Creator<PersistableBundle> CREATOR = new Parcelable.Creator<PersistableBundle>() {
        @Override
        public PersistableBundle createFromParcel(Parcel in) {
            PersistableBundle p = new PersistableBundle();
            Bundle b = in.readBundle();
            if (b != null) {
                b.unparcel();
                p.mMap.putAll(b.mMap);
            }
            return p;
        }

        @Override
        public PersistableBundle[] newArray(int size) {
            return new PersistableBundle[size];
        }
    };
}
