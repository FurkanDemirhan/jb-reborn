/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.app.job;

import android.content.ComponentName;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;

/**
 * Container of data passed to the JobScheduler describing a job (jbr [compat API 21], hand-written).
 * Constraints other than timing are recorded but not enforced by this platform's scheduler.
 * @hide
 */
public class JobInfo implements Parcelable {
    public static final int NETWORK_TYPE_NONE = 0;
    public static final int NETWORK_TYPE_ANY = 1;
    public static final int NETWORK_TYPE_UNMETERED = 2;
    public static final int NETWORK_TYPE_NOT_ROAMING = 3;
    public static final int NETWORK_TYPE_CELLULAR = 4;
    public static final int NETWORK_TYPE_METERED = 4;
    public static final int NETWORK_BYTES_UNKNOWN = -1;
    public static final int BACKOFF_POLICY_LINEAR = 0;
    public static final int BACKOFF_POLICY_EXPONENTIAL = 1;
    public static final long DEFAULT_INITIAL_BACKOFF_MILLIS = 30000L;
    public static final long MAX_BACKOFF_DELAY_MILLIS = 5 * 60 * 60 * 1000L;
    public static final long MIN_PERIOD_MILLIS = 15 * 60 * 1000L;
    public static final long MIN_FLEX_MILLIS = 5 * 60 * 1000L;

    private final int jobId;
    private final PersistableBundle extras;
    private final Bundle transientExtras;
    private final ComponentName service;
    private final boolean requireCharging;
    private final boolean requireDeviceIdle;
    private final boolean requireBatteryNotLow;
    private final boolean requireStorageNotLow;
    private final int networkType;
    private final long minLatencyMillis;
    private final long maxExecutionDelayMillis;
    private final boolean isPeriodic;
    private final boolean isPersisted;
    private final long intervalMillis;
    private final long flexMillis;
    private final long initialBackoffMillis;
    private final int backoffPolicy;
    private final boolean importantWhileForeground;
    private final boolean prefetch;
    private final android.net.NetworkRequest requiredNetwork;
    private final android.content.ClipData clipData;
    private final int clipGrantFlags;

    private JobInfo(Builder b) {
        jobId = b.mJobId; extras = b.mExtras; transientExtras = b.mTransientExtras; service = b.mService;
        requireCharging = b.mRequiresCharging; requireDeviceIdle = b.mRequiresDeviceIdle;
        requireBatteryNotLow = b.mRequiresBatteryNotLow; requireStorageNotLow = b.mRequiresStorageNotLow;
        networkType = b.mNetworkType; minLatencyMillis = b.mMinLatencyMillis; maxExecutionDelayMillis = b.mMaxExecutionDelayMillis;
        isPeriodic = b.mIsPeriodic; isPersisted = b.mIsPersisted; intervalMillis = b.mIntervalMillis; flexMillis = b.mFlexMillis;
        initialBackoffMillis = b.mInitialBackoffMillis; backoffPolicy = b.mBackoffPolicy;
        importantWhileForeground = b.mImportantWhileForeground; prefetch = b.mIsPrefetch;
        requiredNetwork = b.mRequiredNetwork; clipData = b.mClipData; clipGrantFlags = b.mClipGrantFlags;
    }

    public int getId() { return jobId; }
    public PersistableBundle getExtras() { return extras; }
    public Bundle getTransientExtras() { return transientExtras; }
    public ComponentName getService() { return service; }
    public boolean isRequireCharging() { return requireCharging; }
    public boolean isRequireDeviceIdle() { return requireDeviceIdle; }
    public boolean isRequireBatteryNotLow() { return requireBatteryNotLow; }
    public boolean isRequireStorageNotLow() { return requireStorageNotLow; }
    public int getNetworkType() { return networkType; }
    public long getMinLatencyMillis() { return minLatencyMillis; }
    public long getMaxExecutionDelayMillis() { return maxExecutionDelayMillis; }
    public boolean isPeriodic() { return isPeriodic; }
    public boolean isPersisted() { return isPersisted; }
    public long getIntervalMillis() { return intervalMillis; }   // raw value as Android 10; the 15 min floor is applied in Builder.setPeriodic
    public long getFlexMillis() { return flexMillis; }
    public long getInitialBackoffMillis() { return initialBackoffMillis; }
    public int getBackoffPolicy() { return backoffPolicy; }
    public boolean isImportantWhileForeground() { return importantWhileForeground; }
    public boolean isPrefetch() { return prefetch; }
    public long getEstimatedNetworkDownloadBytes() { return NETWORK_BYTES_UNKNOWN; }
    public long getEstimatedNetworkUploadBytes() { return NETWORK_BYTES_UNKNOWN; }
    public static final long getMinPeriodMillis() { return MIN_PERIOD_MILLIS; }
    public static final long getMinFlexMillis() { return MIN_FLEX_MILLIS; }
    public android.net.NetworkRequest getRequiredNetwork() { return requiredNetwork; }
    public android.content.ClipData getClipData() { return clipData; }
    public int getClipGrantFlags() { return clipGrantFlags; }

    @Override
    public String toString() {
        return "(job:" + jobId + "/" + service.flattenToShortString() + ")";
    }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeInt(jobId);
        out.writeParcelable(service, flags);
        out.writeLong(minLatencyMillis);
        out.writeLong(maxExecutionDelayMillis);
        out.writeInt(isPeriodic ? 1 : 0);
        out.writeLong(intervalMillis);
        out.writeLong(flexMillis);
        out.writeInt(networkType);
        out.writeInt(isPersisted ? 1 : 0);
        out.writeLong(initialBackoffMillis);
        out.writeInt(backoffPolicy);
        // jbr [AC214]: the rest of the job, for JbrJobScheduler's file (transient extras and clip are not kept)
        out.writeInt((requireCharging ? 1 : 0) | (requireDeviceIdle ? 2 : 0) | (requireBatteryNotLow ? 4 : 0)
                | (requireStorageNotLow ? 8 : 0) | (importantWhileForeground ? 16 : 0) | (prefetch ? 32 : 0));
        out.writeParcelable(extras, 0);
        out.writeTypedArray(mJbrTriggerUris, 0);
        out.writeLong(mJbrTriggerUpdateDelay);
        out.writeLong(mJbrTriggerMaxDelay);
    }

    public static final Parcelable.Creator<JobInfo> CREATOR = new Parcelable.Creator<JobInfo>() {
        @Override
        public JobInfo createFromParcel(Parcel in) {
            Builder b = new Builder(in.readInt(), (ComponentName) in.readParcelable(null));
            b.mMinLatencyMillis = in.readLong();
            b.mMaxExecutionDelayMillis = in.readLong();
            b.mIsPeriodic = in.readInt() == 1;
            b.mIntervalMillis = in.readLong();
            b.mFlexMillis = in.readLong();
            b.mNetworkType = in.readInt();
            b.mIsPersisted = in.readInt() == 1;
            b.mInitialBackoffMillis = in.readLong();
            b.mBackoffPolicy = in.readInt();
            final int bits = in.readInt();
            b.mRequiresCharging = (bits & 1) != 0;
            b.mRequiresDeviceIdle = (bits & 2) != 0;
            b.mRequiresBatteryNotLow = (bits & 4) != 0;
            b.mRequiresStorageNotLow = (bits & 8) != 0;
            b.mImportantWhileForeground = (bits & 16) != 0;
            b.mIsPrefetch = (bits & 32) != 0;
            final PersistableBundle extras = (PersistableBundle) in.readParcelable(null);
            if (extras != null) b.mExtras = extras;
            final TriggerContentUri[] uris = in.createTypedArray(TriggerContentUri.CREATOR);
            final JobInfo job = b.build();
            job.mJbrTriggerUris = uris;
            job.mJbrTriggerUpdateDelay = in.readLong();
            job.mJbrTriggerMaxDelay = in.readLong();
            return job;
        }

        @Override
        public JobInfo[] newArray(int size) { return new JobInfo[size]; }
    };

    /** jbr [compat API 24]: content-URI trigger (accepted; this platform's scheduler is time-based and does not observe URIs). */
    public static final class TriggerContentUri implements Parcelable {
        public static final int FLAG_NOTIFY_FOR_DESCENDANTS = 1 << 0;
        private final android.net.Uri mUri;
        private final int mFlags;
        public TriggerContentUri(android.net.Uri uri, int flags) { mUri = uri; mFlags = flags; }
        public android.net.Uri getUri() { return mUri; }
        public int getFlags() { return mFlags; }
        @Override public boolean equals(Object o) { return o instanceof TriggerContentUri && ((TriggerContentUri) o).mUri.equals(mUri) && ((TriggerContentUri) o).mFlags == mFlags; }
        @Override public int hashCode() { return mUri.hashCode() ^ mFlags; }
        public int describeContents() { return 0; }
        public void writeToParcel(Parcel out, int flags) { out.writeParcelable(mUri, flags); out.writeInt(mFlags); }
        public static final Parcelable.Creator<TriggerContentUri> CREATOR = new Parcelable.Creator<TriggerContentUri>() {
            public TriggerContentUri createFromParcel(Parcel in) { return new TriggerContentUri((android.net.Uri) in.readParcelable(null), in.readInt()); }
            public TriggerContentUri[] newArray(int size) { return new TriggerContentUri[size]; }
        };
    }

    private TriggerContentUri[] mJbrTriggerUris;
    private long mJbrTriggerUpdateDelay = -1, mJbrTriggerMaxDelay = -1;
    public TriggerContentUri[] getTriggerContentUris() { return mJbrTriggerUris; }
    public long getTriggerContentUpdateDelay() { return mJbrTriggerUpdateDelay; }
    public long getTriggerContentMaxDelay() { return mJbrTriggerMaxDelay; }

    public static final class Builder {
        private java.util.ArrayList<TriggerContentUri> mJbrUris;
        private long mJbrUpdateDelay = -1, mJbrMaxDelay = -1;
        public Builder addTriggerContentUri(TriggerContentUri uri) {
            if (mJbrUris == null) mJbrUris = new java.util.ArrayList<TriggerContentUri>();
            mJbrUris.add(uri); return this;
        }
        public Builder setTriggerContentUpdateDelay(long durationMs) { mJbrUpdateDelay = durationMs; return this; }
        public Builder setTriggerContentMaxDelay(long durationMs) { mJbrMaxDelay = durationMs; return this; }

        private final int mJobId;
        private final ComponentName mService;
        private PersistableBundle mExtras = PersistableBundle.EMPTY;
        private Bundle mTransientExtras = Bundle.EMPTY;
        private int mNetworkType = NETWORK_TYPE_NONE;
        private boolean mRequiresCharging, mRequiresDeviceIdle, mRequiresBatteryNotLow, mRequiresStorageNotLow;
        private long mMinLatencyMillis, mMaxExecutionDelayMillis;
        private boolean mIsPeriodic, mIsPersisted, mImportantWhileForeground, mIsPrefetch;
        private long mIntervalMillis, mFlexMillis;
        private long mInitialBackoffMillis = DEFAULT_INITIAL_BACKOFF_MILLIS;
        private int mBackoffPolicy = BACKOFF_POLICY_EXPONENTIAL;
        private android.net.NetworkRequest mRequiredNetwork;
        private android.content.ClipData mClipData;
        private int mClipGrantFlags;

        public Builder(int jobId, ComponentName jobService) {
            mJobId = jobId;
            mService = jobService;
        }

        public Builder setExtras(PersistableBundle extras) { mExtras = extras; return this; }
        public Builder setTransientExtras(Bundle extras) { mTransientExtras = extras; return this; }
        public Builder setRequiredNetworkType(int networkType) { mNetworkType = networkType; return this; }
        /** jbr [compat API 24]: null requires no network; any other NetworkRequest maps to NETWORK_TYPE_ANY (shortcut: no transport matching). */
        public Builder setRequiredNetwork(android.net.NetworkRequest networkRequest) {
            mRequiredNetwork = networkRequest;
            mNetworkType = networkRequest == null ? NETWORK_TYPE_NONE : NETWORK_TYPE_ANY; return this;
        }
        public Builder setClipData(android.content.ClipData clip, int grantFlags) {
            mClipData = clip; mClipGrantFlags = grantFlags; return this;
        }
        public Builder setRequiresCharging(boolean b) { mRequiresCharging = b; return this; }
        public Builder setRequiresDeviceIdle(boolean b) { mRequiresDeviceIdle = b; return this; }
        public Builder setRequiresBatteryNotLow(boolean b) { mRequiresBatteryNotLow = b; return this; }
        public Builder setRequiresStorageNotLow(boolean b) { mRequiresStorageNotLow = b; return this; }
        public Builder setPeriodic(long intervalMillis) { return setPeriodic(intervalMillis, intervalMillis); }
        public Builder setPeriodic(long intervalMillis, long flexMillis) {
            mIsPeriodic = true; mIntervalMillis = Math.max(intervalMillis, MIN_PERIOD_MILLIS); mFlexMillis = flexMillis; return this;
        }
        public Builder setMinimumLatency(long minLatencyMillis) { mMinLatencyMillis = minLatencyMillis; return this; }
        public Builder setOverrideDeadline(long maxExecutionDelayMillis) { mMaxExecutionDelayMillis = maxExecutionDelayMillis; return this; }
        public Builder setBackoffCriteria(long initialBackoffMillis, int backoffPolicy) {
            mInitialBackoffMillis = initialBackoffMillis; mBackoffPolicy = backoffPolicy; return this;
        }
        public Builder setImportantWhileForeground(boolean b) { mImportantWhileForeground = b; return this; }
        public Builder setPrefetch(boolean b) { mIsPrefetch = b; return this; }
        public Builder setPersisted(boolean b) { mIsPersisted = b; return this; }
        public Builder setEstimatedNetworkBytes(long downloadBytes, long uploadBytes) { return this; }

        public JobInfo build() {
            if (mService == null) throw new IllegalArgumentException("A job service component is required");
            if (mIsPeriodic && (mMaxExecutionDelayMillis != 0L || mMinLatencyMillis != 0L)) {
                throw new IllegalArgumentException("Can't call setMinimumLatency() or setOverrideDeadline() on a periodic job.");
            }
            JobInfo jbrJob = new JobInfo(this);
            if (mJbrUris != null) jbrJob.mJbrTriggerUris = mJbrUris.toArray(new TriggerContentUri[mJbrUris.size()]);
            jbrJob.mJbrTriggerUpdateDelay = mJbrUpdateDelay; jbrJob.mJbrTriggerMaxDelay = mJbrMaxDelay;
            return jbrJob;
        }
    }
}
