/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.util;

/** jbr [compat API 24], hand-written: android.icu.util.TimeZone delegating to java.util.TimeZone. */
public class TimeZone implements java.io.Serializable, Cloneable {
    public static final TimeZone GMT_ZONE = new TimeZone(java.util.TimeZone.getTimeZone("GMT"));
    public static final TimeZone UNKNOWN_ZONE = new TimeZone(java.util.TimeZone.getTimeZone("Etc/Unknown"));
    final java.util.TimeZone mZone;
    TimeZone(java.util.TimeZone z) { mZone = z; }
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
    @Override public Object clone() { return new TimeZone((java.util.TimeZone) mZone.clone()); }
}
