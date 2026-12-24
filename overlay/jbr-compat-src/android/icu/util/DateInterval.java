/* jbr [compat API 24]: a from/to pair of epoch milliseconds. */
package android.icu.util;

public final class DateInterval implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final long mFrom, mTo;
    public DateInterval(long from, long to) { mFrom = from; mTo = to; }
    public long getFromDate() { return mFrom; }
    public long getToDate() { return mTo; }
    @Override public boolean equals(Object o) { return o instanceof DateInterval && ((DateInterval) o).mFrom == mFrom && ((DateInterval) o).mTo == mTo; }
    @Override public int hashCode() { return (int) (mFrom + mTo); }
    @Override public String toString() { return mFrom + " " + mTo; }
}
