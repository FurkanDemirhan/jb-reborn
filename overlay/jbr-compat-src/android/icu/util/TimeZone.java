/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.util;

/** jbr [compat API 24], hand-written: android.icu.util.TimeZone delegating to java.util.TimeZone. */
public class TimeZone implements java.io.Serializable, Freezable<TimeZone> {
    public static final TimeZone GMT_ZONE = new TimeZone(java.util.TimeZone.getTimeZone("GMT"));
    public static final TimeZone UNKNOWN_ZONE = new TimeZone(java.util.TimeZone.getTimeZone("Etc/Unknown"));
    final java.util.TimeZone mZone;
    private transient boolean mFrozen;
    TimeZone(java.util.TimeZone z) { mZone = z; }
    /** @hide */
    public static TimeZone jbrWrap(java.util.TimeZone z) { return new TimeZone(z); }
    public static TimeZone getTimeZone(String id) { return new TimeZone(java.util.TimeZone.getTimeZone(id)); }
    public static TimeZone getDefault() { return new TimeZone(java.util.TimeZone.getDefault()); }
    public String getID() { return mZone.getID(); }
    public int getOffset(long date) { return mZone.getOffset(date); }
    public int getRawOffset() { return mZone.getRawOffset(); }
    public boolean inDaylightTime(java.util.Date d) { return mZone.inDaylightTime(d); }
    public String getDisplayName() { return mZone.getDisplayName(); }
    /** jbr [compat API 24]: the java.util zone ids. */
    public static String[] getAvailableIDs() { return java.util.TimeZone.getAvailableIDs(); }
    /** jbr [compat API 24]: no alias canonicalisation; returns id when java.util knows it, else null. */
    public static String getCanonicalID(String id) { return java.util.TimeZone.getTimeZone(id).getID().equals(id) ? id : null; }
    /** @hide */
    public java.util.TimeZone jbrToJava() { return mZone; }
    @Override public Object clone() { return mFrozen ? this : cloneAsThawed(); }
    public TimeZone cloneAsThawed() { return new TimeZone((java.util.TimeZone) mZone.clone()); }
    public TimeZone freeze() { mFrozen = true; return this; }
    public boolean isFrozen() { return mFrozen; }
    public static TimeZone getFrozenTimeZone(String id) { return getTimeZone(id).freeze(); }
    private void checkThawed() { if (mFrozen) throw new UnsupportedOperationException("Attempt to modify a frozen TimeZone instance."); }
    public void setID(String id) {
        if (id == null) throw new NullPointerException();
        checkThawed();
        mZone.setID(id);
    }
    public void setRawOffset(int offsetMillis) { checkThawed(); mZone.setRawOffset(offsetMillis); }
    public boolean useDaylightTime() { return mZone.useDaylightTime(); }
    public boolean observesDaylightTime() { return mZone.useDaylightTime() || mZone.inDaylightTime(new java.util.Date()); }
    public int getDSTSavings() { return mZone.getDSTSavings(); }
    public boolean hasSameRules(TimeZone other) { return other != null && mZone.hasSameRules(other.mZone); }
    public static String getTZDataVersion() { return libcore.util.ZoneInfoDB.getInstance().getVersion(); }
    @Override public boolean equals(Object o) { return o == this || o instanceof TimeZone && ((TimeZone) o).mZone.equals(mZone); }
    @Override public int hashCode() { return mZone.getID().hashCode(); }

    // ---- jbr [compat API 24]: zone equivalents and regions from the system ICU4C ----
    public enum SystemTimeZoneType { ANY, CANONICAL, CANONICAL_LOCATION }

    public static int countEquivalentIDs(String id) { return android.icu.impl.IcuNative.zoneEquivalentCount(id); }
    public static String getEquivalentID(String id, int index) { return android.icu.impl.IcuNative.zoneEquivalentId(id, index); }
    public static String getRegion(String id) {
        String region = android.icu.impl.IcuNative.zoneRegion(id);
        if (region == null) throw new IllegalArgumentException("Unknown system zone id: " + id);
        return region;
    }

    // jbr [compat API 21-29]: constants, Android 10 values
    public static final int GENERIC_LOCATION = 7;
    public static final int LONG = 1;
    public static final int LONG_GENERIC = 3;
    public static final int LONG_GMT = 5;
    public static final int SHORT = 0;
    public static final int SHORT_COMMONLY_USED = 6;
    public static final int SHORT_GENERIC = 2;
    public static final int SHORT_GMT = 4;
    public static final int TIMEZONE_ICU = 0;
    public static final int TIMEZONE_JDK = 1;
    public static final String UNKNOWN_ZONE_ID = "Etc/Unknown";
}
