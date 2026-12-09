/* jbr [C85]: hand-written (replaces the generated stub). Licensed under the Apache License, Version 2.0. */

package android.system;

/** @hide */
public final class StructTimespec implements Comparable<StructTimespec> {
    public final long tv_sec;
    public final long tv_nsec;

    public StructTimespec(long tv_sec, long tv_nsec) {
        this.tv_sec = tv_sec;
        this.tv_nsec = tv_nsec;
    }

    public int compareTo(StructTimespec o) {
        if (tv_sec != o.tv_sec) return tv_sec < o.tv_sec ? -1 : 1;
        return tv_nsec < o.tv_nsec ? -1 : (tv_nsec == o.tv_nsec ? 0 : 1);
    }

    @Override public boolean equals(Object o) {
        return o instanceof StructTimespec && compareTo((StructTimespec) o) == 0;
    }

    @Override public int hashCode() {
        return (int) (tv_sec ^ (tv_sec >>> 32)) * 31 + (int) (tv_nsec ^ (tv_nsec >>> 32));
    }
}
