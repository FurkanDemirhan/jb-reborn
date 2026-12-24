/* jbr [compat API 24]: ICU version numbers; ICU_VERSION is the system ICU4C's. */
package android.icu.util;

public final class VersionInfo implements Comparable<VersionInfo> {
    public static final VersionInfo UNICODE_1_0 = new VersionInfo(1, 0, 0, 0);
    public static final VersionInfo UNICODE_1_0_1 = new VersionInfo(1, 0, 1, 0);
    public static final VersionInfo UNICODE_1_1_0 = new VersionInfo(1, 1, 0, 0);
    public static final VersionInfo UNICODE_1_1_5 = new VersionInfo(1, 1, 5, 0);
    public static final VersionInfo UNICODE_2_0 = new VersionInfo(2, 0, 0, 0);
    public static final VersionInfo UNICODE_2_1_2 = new VersionInfo(2, 1, 2, 0);
    public static final VersionInfo UNICODE_2_1_5 = new VersionInfo(2, 1, 5, 0);
    public static final VersionInfo UNICODE_2_1_8 = new VersionInfo(2, 1, 8, 0);
    public static final VersionInfo UNICODE_2_1_9 = new VersionInfo(2, 1, 9, 0);
    public static final VersionInfo UNICODE_3_0 = new VersionInfo(3, 0, 0, 0);
    public static final VersionInfo UNICODE_3_0_1 = new VersionInfo(3, 0, 1, 0);
    public static final VersionInfo UNICODE_3_1_0 = new VersionInfo(3, 1, 0, 0);
    public static final VersionInfo UNICODE_3_1_1 = new VersionInfo(3, 1, 1, 0);
    public static final VersionInfo UNICODE_3_2 = new VersionInfo(3, 2, 0, 0);
    public static final VersionInfo UNICODE_4_0 = new VersionInfo(4, 0, 0, 0);
    public static final VersionInfo UNICODE_4_0_1 = new VersionInfo(4, 0, 1, 0);
    public static final VersionInfo UNICODE_4_1 = new VersionInfo(4, 1, 0, 0);
    public static final VersionInfo UNICODE_5_0 = new VersionInfo(5, 0, 0, 0);
    public static final VersionInfo UNICODE_5_1 = new VersionInfo(5, 1, 0, 0);
    public static final VersionInfo UNICODE_5_2 = new VersionInfo(5, 2, 0, 0);
    public static final VersionInfo UNICODE_6_0 = new VersionInfo(6, 0, 0, 0);
    public static final VersionInfo UNICODE_6_1 = new VersionInfo(6, 1, 0, 0);
    public static final VersionInfo UNICODE_6_2 = new VersionInfo(6, 2, 0, 0);
    public static final VersionInfo UNICODE_6_3 = new VersionInfo(6, 3, 0, 0);
    public static final VersionInfo UNICODE_7_0 = new VersionInfo(7, 0, 0, 0);
    public static final VersionInfo UNICODE_8_0 = new VersionInfo(8, 0, 0, 0);
    public static final VersionInfo UNICODE_9_0 = new VersionInfo(9, 0, 0, 0);
    public static final VersionInfo UNICODE_10_0 = new VersionInfo(10, 0, 0, 0);
    public static final VersionInfo UNICODE_11_0 = new VersionInfo(11, 0, 0, 0);
    public static final VersionInfo ICU_VERSION = getInstance(libcore.icu.ICU.getIcuVersion());

    // jbr [compat API 24]: Android 10's values
    public static final VersionInfo UCOL_RUNTIME_VERSION = new VersionInfo(9, 0, 0, 0);
    public static final VersionInfo UCOL_BUILDER_VERSION = new VersionInfo(9, 0, 0, 0);

    private final int mVersion;
    private VersionInfo(int major, int minor, int milli, int micro) { mVersion = major << 24 | minor << 16 | milli << 8 | micro; }

    public static VersionInfo getInstance(int major, int minor, int milli, int micro) {
        if ((major | minor | milli | micro) < 0 || major > 255 || minor > 255 || milli > 255 || micro > 255) {
            throw new IllegalArgumentException("Invalid version number");
        }
        return new VersionInfo(major, minor, milli, micro);
    }
    public static VersionInfo getInstance(int major) { return getInstance(major, 0, 0, 0); }
    public static VersionInfo getInstance(int major, int minor) { return getInstance(major, minor, 0, 0); }
    public static VersionInfo getInstance(int major, int minor, int milli) { return getInstance(major, minor, milli, 0); }
    public static VersionInfo getInstance(String version) {
        String[] p = version.split("\\.", -1);
        if (p.length > 4) throw new IllegalArgumentException("Invalid version number: " + version);
        int[] n = new int[4];
        for (int i = 0; i < p.length; i++) n[i] = Integer.parseInt(p[i]);
        return getInstance(n[0], n[1], n[2], n[3]);
    }
    public int getMajor() { return mVersion >>> 24; }
    public int getMinor() { return mVersion >> 16 & 255; }
    public int getMilli() { return mVersion >> 8 & 255; }
    public int getMicro() { return mVersion & 255; }
    public int compareTo(VersionInfo other) { return (getMajor() - other.getMajor()) != 0 ? getMajor() - other.getMajor() : (mVersion & 0xffffff) - (other.mVersion & 0xffffff); }
    @Override public boolean equals(Object o) { return o instanceof VersionInfo && ((VersionInfo) o).mVersion == mVersion; }
    @Override public int hashCode() { return mVersion; }
    @Override public String toString() { return getMajor() + "." + getMinor() + "." + getMilli() + "." + getMicro(); }
}
