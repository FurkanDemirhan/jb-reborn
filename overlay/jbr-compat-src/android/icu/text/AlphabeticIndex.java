/* jbr [compat API 24], hand-written: android.icu AlphabeticIndex over libcore.icu.AlphabeticIndex (ICU4C). */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public final class AlphabeticIndex<V> implements Iterable<AlphabeticIndex.Bucket<V>> {
    public static class Record<V> {
        private final CharSequence mName;
        private final V mData;
        private Record(CharSequence name, V data) { mName = name; mData = data; }
        public CharSequence getName() { return mName; }
        public V getData() { return mData; }
        @Override public String toString() { return mName + "=" + mData; }
    }

    public static class Bucket<V> implements Iterable<Record<V>> {
        // jbr [compat API 24]: which of ICU's four bucket kinds this is
        public enum LabelType { NORMAL, UNDERFLOW, INFLOW, OVERFLOW }
        private final String mLabel;
        private final LabelType mType;
        public LabelType getLabelType() { return mType; }
        private final List<Record<V>> mRecords = new ArrayList<Record<V>>();
        private Bucket(String label, LabelType type) {
            mLabel = label;
            mType = type;
        }
        public String getLabel() { return mLabel; }
        public int size() { return mRecords.size(); }
        public Iterator<Record<V>> iterator() { return mRecords.iterator(); }
        @Override public String toString() { return mLabel; }
    }

    public static final class ImmutableIndex<V> implements Iterable<Bucket<V>> {
        private final libcore.icu.AlphabeticIndex.ImmutableIndex mIcu;
        private final String mUnderflow, mInflow, mOverflow;
        private ImmutableIndex(libcore.icu.AlphabeticIndex.ImmutableIndex icu, String underflow, String inflow, String overflow) {
            mIcu = icu;
            mUnderflow = underflow;
            mInflow = inflow;
            mOverflow = overflow;
        }
        public int getBucketCount() { return mIcu.getBucketCount(); }
        public int getBucketIndex(CharSequence name) { return mIcu.getBucketIndex(name.toString()); }
        public Bucket<V> getBucket(int index) {
            return index < 0 || index >= getBucketCount() ? null
                    : AlphabeticIndex.<V>bucket(mIcu.getBucketLabel(index), index, getBucketCount(), mUnderflow, mInflow, mOverflow);
        }
        public Iterator<Bucket<V>> iterator() {
            List<Bucket<V>> l = new ArrayList<Bucket<V>>();
            for (int i = 0; i < getBucketCount(); i++) l.add(getBucket(i));
            return Collections.unmodifiableList(l).iterator();
        }
    }

    private final libcore.icu.AlphabeticIndex mIcu;
    private final List<Record<V>> mRecords = new ArrayList<Record<V>>();

    public AlphabeticIndex(Locale locale) {
        mIcu = new libcore.icu.AlphabeticIndex(locale);
        mLocale = locale;
    }
    public AlphabeticIndex(ULocale locale) { this(locale.toLocale()); }

    public AlphabeticIndex<V> addLabels(Locale... additionalLocales) {
        for (Locale l : additionalLocales) mIcu.addLabels(l);
        return this;
    }
    public AlphabeticIndex<V> addLabels(ULocale... additionalLocales) {
        for (ULocale l : additionalLocales) mIcu.addLabels(l.toLocale());
        return this;
    }
    public AlphabeticIndex<V> setMaxLabelCount(int maxLabelCount) { mIcu.setMaxLabelCount(maxLabelCount); return this; }
    public int getMaxLabelCount() { return mIcu.getMaxLabelCount(); }
    public int getBucketCount() { return mIcu.getBucketCount(); }
    public int getBucketIndex(CharSequence name) { return mIcu.getBucketIndex(name.toString()); }
    public ImmutableIndex<V> buildImmutableIndex() { return new ImmutableIndex<V>(mIcu.getImmutableIndex(), mUnderflow, mInflow, mOverflow); }

    public AlphabeticIndex<V> addRecord(CharSequence name, V data) { mRecords.add(new Record<V>(name, data)); return this; }
    public AlphabeticIndex<V> clearRecords() { mRecords.clear(); return this; }
    public int getRecordCount() { return mRecords.size(); }
    public Iterator<Bucket<V>> iterator() {
        List<Bucket<V>> buckets = new ArrayList<Bucket<V>>();
        for (int i = 0; i < getBucketCount(); i++) {
            buckets.add(AlphabeticIndex.<V>bucket(mIcu.getBucketLabel(i), i, getBucketCount(), mUnderflow, mInflow, mOverflow));
        }
        List<Record<V>> sorted = new ArrayList<Record<V>>(mRecords);
        final Collator collator = Collator.getInstance();
        Collections.sort(sorted, new java.util.Comparator<Record<V>>() {
            public int compare(Record<V> a, Record<V> b) { return collator.compare(a.mName.toString(), b.mName.toString()); }
        });
        for (Record<V> r : sorted) buckets.get(getBucketIndex(r.mName)).mRecords.add(r);
        return Collections.unmodifiableList(buckets).iterator();
    }

    // ---- jbr [compat API 24]: the system index reports "" for the three special buckets; ICU's label is an ellipsis ----
    private final Locale mLocale;
    private String mUnderflow = "\u2026", mInflow = "\u2026", mOverflow = "\u2026";

    private static <V> Bucket<V> bucket(String label, int index, int count, String underflow, String inflow, String overflow) {
        if (label.length() != 0) return new Bucket<V>(label, Bucket.LabelType.NORMAL);
        return index == 0 ? new Bucket<V>(underflow, Bucket.LabelType.UNDERFLOW)
                : index == count - 1 ? new Bucket<V>(overflow, Bucket.LabelType.OVERFLOW) : new Bucket<V>(inflow, Bucket.LabelType.INFLOW);
    }

    public String getUnderflowLabel() { return mUnderflow; }
    public String getInflowLabel() { return mInflow; }
    public String getOverflowLabel() { return mOverflow; }
    public AlphabeticIndex<V> setUnderflowLabel(String underflowLabel) {
        mUnderflow = underflowLabel;
        return this;
    }
    public AlphabeticIndex<V> setInflowLabel(String inflowLabel) {
        mInflow = inflowLabel;
        return this;
    }
    public AlphabeticIndex<V> setOverflowLabel(String overflowLabel) {
        mOverflow = overflowLabel;
        return this;
    }
    public List<String> getBucketLabels() {
        List<String> labels = new ArrayList<String>();
        for (int i = 0, n = getBucketCount(); i < n; i++) {
            labels.add(AlphabeticIndex.<V>bucket(mIcu.getBucketLabel(i), i, n, mUnderflow, mInflow, mOverflow).getLabel());
        }
        return labels;
    }
    /** A collator for the index locale; changing it does not change the index. */
    public RuleBasedCollator getCollator() { return (RuleBasedCollator) Collator.getInstance(mLocale); }
}
