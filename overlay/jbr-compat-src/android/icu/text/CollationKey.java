/* jbr [compat API 24], hand-written: a collation sort key (bytes from ICU4C). */
package android.icu.text;

public final class CollationKey implements Comparable<CollationKey> {
    private final String mSource;
    private final byte[] mKey;

    public CollationKey(String source, byte[] key) { mSource = source; mKey = key; }
    public String getSourceString() { return mSource; }
    public byte[] toByteArray() { return mKey.clone(); }
    public int compareTo(CollationKey target) {
        for (int i = 0; i < mKey.length && i < target.mKey.length; i++) {
            int d = (mKey[i] & 0xff) - (target.mKey[i] & 0xff);
            if (d != 0) return d < 0 ? -1 : 1;
        }
        return mKey.length < target.mKey.length ? -1 : mKey.length > target.mKey.length ? 1 : 0;
    }
    public boolean equals(CollationKey target) { return target != null && compareTo(target) == 0; }
    @Override public boolean equals(Object o) { return o instanceof CollationKey && equals((CollationKey) o); }
    @Override public int hashCode() { return java.util.Arrays.hashCode(mKey); }

    // jbr [compat API 24]: level separator 01, merge separator 02, terminating 00, as ICU sort keys
    public static final class BoundMode {
        public static final int LOWER = 0, UPPER = 1, UPPER_LONG = 2;
        private BoundMode() { }
    }

    public CollationKey getBound(int boundType, int noOfLevels) {
        int offset = 0, strength = Collator.PRIMARY;
        if (noOfLevels > Collator.PRIMARY) {
            while (offset < mKey.length && mKey[offset] != 0) {
                if (mKey[offset++] == 1) {
                    strength++;
                    noOfLevels--;
                    if (noOfLevels == Collator.PRIMARY || offset == mKey.length || mKey[offset] == 0) {
                        offset--;
                        break;
                    }
                }
            }
        }
        if (noOfLevels > 0) {
            throw new IllegalArgumentException("Source collation key has only " + strength
                    + " strength level. Call getBound() again  with noOfLevels < " + strength);
        }
        if (boundType < BoundMode.LOWER || boundType > BoundMode.UPPER_LONG) throw new IllegalArgumentException("Illegal boundType argument");
        byte[] r = java.util.Arrays.copyOf(mKey, offset);
        r = java.util.Arrays.copyOf(r, offset + boundType + 1);
        if (boundType == BoundMode.UPPER) r[offset] = 2;
        if (boundType == BoundMode.UPPER_LONG) r[offset] = r[offset + 1] = (byte) 0xff;
        return new CollationKey(null, r);
    }

    public CollationKey merge(CollationKey source) {
        if (source == null || source.mKey.length == 0) throw new IllegalArgumentException("CollationKey argument can not be null or of 0 length");
        byte[] a = mKey, b = source.mKey;
        byte[] r = new byte[a.length + b.length + 2];
        int n = 0, i = 0, j = 0;
        while (true) {
            while ((a[i] & 0xff) >= 2) r[n++] = a[i++];
            r[n++] = 2;
            while ((b[j] & 0xff) >= 2) r[n++] = b[j++];
            if (a[i] != 1 || b[j] != 1) break;
            i++;
            j++;
            r[n++] = 1;
        }
        // one key is finished; the other may have levels left
        if (a.length - i > 1) {
            System.arraycopy(a, i, r, n, a.length - i - 1);
            n += a.length - i - 1;
        } else if (b.length - j > 1) {
            System.arraycopy(b, j, r, n, b.length - j - 1);
            n += b.length - j - 1;
        }
        return new CollationKey(null, java.util.Arrays.copyOf(r, n + 1));
    }
}
