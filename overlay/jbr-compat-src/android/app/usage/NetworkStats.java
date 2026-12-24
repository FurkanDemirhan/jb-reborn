/* jbr hand-written override of a generated class. Licensed under the Apache License, Version 2.0. */

package android.app.usage;

import android.net.NetworkStatsHistory;

/**
 * jbr [compat API 23]: the buckets of one {@link NetworkStatsManager} query. Everything is fetched by the query (the
 * service session is already closed); close() only drops it.
 * @hide
 */
public final class NetworkStats implements java.lang.AutoCloseable {
    private android.net.NetworkStats mSummary;
    private int[] mUids;
    private NetworkStatsHistory[] mHistories;
    private final long mStart;
    private final long mEnd;
    private int mTag;
    private int mState;
    private int mUidIndex;
    private int mIndex;

    NetworkStats(android.net.NetworkStats summary, long start, long end) {
        mSummary = summary;
        mStart = start;
        mEnd = end;
    }

    NetworkStats(int[] uids, NetworkStatsHistory[] histories, int tag, int state, long start, long end) {
        mUids = uids;
        mHistories = histories;
        mTag = tag;
        mState = state;
        mStart = start;
        mEnd = end;
    }

    public void close() {
        mSummary = null;
        mHistories = null;
    }

    public boolean getNextBucket(android.app.usage.NetworkStats.Bucket out) {
        if (out == null || !hasNextBucket()) return false;
        if (mSummary != null) {
            final android.net.NetworkStats.Entry e = mSummary.getValues(mIndex++, null);
            out.set(e.uid, e.tag, e.set == android.net.NetworkStats.SET_FOREGROUND ? Bucket.STATE_FOREGROUND
                    : Bucket.STATE_DEFAULT, mStart, mEnd);
            out.counters(e.rxBytes, e.rxPackets, e.txBytes, e.txPackets);
        } else {
            final NetworkStatsHistory history = mHistories[mUidIndex];
            final NetworkStatsHistory.Entry e = history.getValues(mIndex++, null);
            out.set(mUids[mUidIndex], mTag, mState, e.bucketStart, e.bucketStart + e.bucketDuration);
            out.counters(e.rxBytes, e.rxPackets, e.txBytes, e.txPackets);
        }
        return true;
    }

    public boolean hasNextBucket() {
        if (mSummary != null) return mIndex < mSummary.size();
        if (mHistories == null) return false;
        // as Android 10: only history buckets that lie completely inside the asked range
        for (; mUidIndex < mHistories.length; mUidIndex++, mIndex = 0) {
            final NetworkStatsHistory history = mHistories[mUidIndex];
            for (; mIndex < history.size(); mIndex++) {
                final long start = history.getValues(mIndex, null).bucketStart;
                if (start >= mStart && start + history.getBucketDuration() <= mEnd) return true;
            }
        }
        return false;
    }

    static Bucket total(android.net.NetworkStats stats, long start, long end) {
        final android.net.NetworkStats.Entry e = stats.getTotal((android.net.NetworkStats.Entry) null);
        final Bucket bucket = new Bucket();
        bucket.set(Bucket.UID_ALL, Bucket.TAG_NONE, Bucket.STATE_ALL, start, end);
        bucket.counters(e.rxBytes, e.rxPackets, e.txBytes, e.txPackets);
        return bucket;
    }

    /**
     * jbr [compat API 23]: one row of a query. @hide
     */
    public static class Bucket {
        public static final int DEFAULT_NETWORK_ALL = -1;
        public static final int DEFAULT_NETWORK_NO = 1;
        public static final int DEFAULT_NETWORK_YES = 2;
        public static final int METERED_ALL = -1;
        public static final int METERED_NO = 1;
        public static final int METERED_YES = 2;
        public static final int ROAMING_ALL = -1;
        public static final int ROAMING_NO = 1;
        public static final int ROAMING_YES = 2;
        public static final int STATE_ALL = -1;
        public static final int STATE_DEFAULT = 1;
        public static final int STATE_FOREGROUND = 2;
        public static final int TAG_NONE = 0;
        public static final int UID_ALL = -1;
        public static final int UID_REMOVED = -4;
        public static final int UID_TETHERING = -5;
        private int mUid;
        private int mTag;
        private int mState;
        private long mStart;
        private long mEnd;
        private long mRxBytes;
        private long mRxPackets;
        private long mTxBytes;
        private long mTxPackets;

        public Bucket() { }

        private void set(int uid, int tag, int state, long start, long end) {
            mUid = uid;
            mTag = tag;
            mState = state;
            mStart = start;
            mEnd = end;
        }

        private void counters(long rxBytes, long rxPackets, long txBytes, long txPackets) {
            mRxBytes = rxBytes;
            mRxPackets = rxPackets;
            mTxBytes = txBytes;
            mTxPackets = txPackets;
        }

        public int getDefaultNetworkStatus() { return DEFAULT_NETWORK_ALL; }
        public long getEndTimeStamp() { return mEnd; }
        public int getMetered() { return METERED_ALL; }
        public int getRoaming() { return ROAMING_ALL; }
        public long getRxBytes() { return mRxBytes; }
        public long getRxPackets() { return mRxPackets; }
        public long getStartTimeStamp() { return mStart; }
        public int getState() { return mState; }
        public int getTag() { return mTag; }
        public long getTxBytes() { return mTxBytes; }
        public long getTxPackets() { return mTxPackets; }
        public int getUid() { return mUid; }
    }
}
