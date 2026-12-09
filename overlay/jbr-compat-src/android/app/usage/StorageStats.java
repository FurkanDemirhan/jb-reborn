/*
 * jbr [compat API 26], hand-written: sizes measured by StorageStatsManager (apk length, data dir, cache dir).
 */
package android.app.usage;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * Storage statistics for a package or user.
 * @hide
 */
public final class StorageStats implements Parcelable {
    /** @hide */ public long codeBytes;
    /** @hide */ public long dataBytes;
    /** @hide */ public long cacheBytes;

    public long getAppBytes() { return codeBytes; }
    public long getDataBytes() { return dataBytes; }
    public long getCacheBytes() { return cacheBytes; }

    /** @hide */
    public StorageStats() { }

    /** @hide */
    public StorageStats(Parcel in) {
        codeBytes = in.readLong();
        dataBytes = in.readLong();
        cacheBytes = in.readLong();
    }

    public int describeContents() { return 0; }

    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(codeBytes);
        dest.writeLong(dataBytes);
        dest.writeLong(cacheBytes);
    }

    public static final Parcelable.Creator<StorageStats> CREATOR = new Parcelable.Creator<StorageStats>() {
        public StorageStats createFromParcel(Parcel in) { return new StorageStats(in); }
        public StorageStats[] newArray(int size) { return new StorageStats[size]; }
    };
}
