/*
 * jbr [compat API 24], hand-written: android.icu.util.Calendar over java.util.GregorianCalendar (field numbers are identical).
 */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class Calendar implements java.io.Serializable, Cloneable, Comparable<Calendar> {
    public static final int ERA = 0, YEAR = 1, MONTH = 2, WEEK_OF_YEAR = 3, WEEK_OF_MONTH = 4, DATE = 5, DAY_OF_MONTH = 5,
            DAY_OF_YEAR = 6, DAY_OF_WEEK = 7, DAY_OF_WEEK_IN_MONTH = 8, AM_PM = 9, HOUR = 10, HOUR_OF_DAY = 11, MINUTE = 12,
            SECOND = 13, MILLISECOND = 14, ZONE_OFFSET = 15, DST_OFFSET = 16, YEAR_WOY = 17, DOW_LOCAL = 18, EXTENDED_YEAR = 19,
            JULIAN_DAY = 20, MILLISECONDS_IN_DAY = 21, IS_LEAP_MONTH = 22;
    public static final int SUNDAY = 1, MONDAY = 2, TUESDAY = 3, WEDNESDAY = 4, THURSDAY = 5, FRIDAY = 6, SATURDAY = 7;
    public static final int JANUARY = 0, FEBRUARY = 1, MARCH = 2, APRIL = 3, MAY = 4, JUNE = 5, JULY = 6, AUGUST = 7,
            SEPTEMBER = 8, OCTOBER = 9, NOVEMBER = 10, DECEMBER = 11, UNDECIMBER = 12;
    public static final int AM = 0, PM = 1;
    public static final int WEEKDAY = 0, WEEKEND = 1, WEEKEND_ONSET = 2, WEEKEND_CEASE = 3;

    /** @hide */
    protected final java.util.Calendar mCal;

    /** @hide */
    protected Calendar(java.util.Calendar c) { mCal = c; }

    public static Calendar getInstance() { return new GregorianCalendar(java.util.Calendar.getInstance()); }
    public static Calendar getInstance(TimeZone zone) { return new GregorianCalendar(java.util.Calendar.getInstance(zone.jbrToJava())); }
    public static Calendar getInstance(Locale locale) { return new GregorianCalendar(java.util.Calendar.getInstance(locale)); }
    public static Calendar getInstance(ULocale locale) { return getInstance(locale.toLocale()); }
    public static Calendar getInstance(TimeZone zone, Locale locale) { return new GregorianCalendar(java.util.Calendar.getInstance(zone.jbrToJava(), locale)); }
    public static Calendar getInstance(TimeZone zone, ULocale locale) { return getInstance(zone, locale.toLocale()); }

    public final int get(int field) { return mCal.get(field); }
    public final void set(int field, int value) { mCal.set(field, value); }
    public final void set(int year, int month, int date) { mCal.set(year, month, date); }
    public final void set(int year, int month, int date, int hour, int minute) { mCal.set(year, month, date, hour, minute); }
    public final void set(int year, int month, int date, int hour, int minute, int second) { mCal.set(year, month, date, hour, minute, second); }
    public void add(int field, int amount) { mCal.add(field, amount); }
    public void roll(int field, int amount) { mCal.roll(field, amount); }
    public void roll(int field, boolean up) { mCal.roll(field, up); }
    public final void clear() { mCal.clear(); }
    public final void clear(int field) { mCal.clear(field); }
    public final boolean isSet(int field) { return mCal.isSet(field); }
    public final Date getTime() { return mCal.getTime(); }
    public final void setTime(Date date) { mCal.setTime(date); }
    public long getTimeInMillis() { return mCal.getTimeInMillis(); }
    public void setTimeInMillis(long millis) { mCal.setTimeInMillis(millis); }
    public TimeZone getTimeZone() { return new TimeZone(mCal.getTimeZone()); }
    public void setTimeZone(TimeZone zone) { mCal.setTimeZone(zone.jbrToJava()); }
    public int getFirstDayOfWeek() { return mCal.getFirstDayOfWeek(); }
    public void setFirstDayOfWeek(int value) { mCal.setFirstDayOfWeek(value); }
    public int getMinimalDaysInFirstWeek() { return mCal.getMinimalDaysInFirstWeek(); }
    public void setMinimalDaysInFirstWeek(int value) { mCal.setMinimalDaysInFirstWeek(value); }
    public boolean isLenient() { return mCal.isLenient(); }
    public void setLenient(boolean lenient) { mCal.setLenient(lenient); }
    public final int getActualMaximum(int field) { return mCal.getActualMaximum(field); }
    public final int getActualMinimum(int field) { return mCal.getActualMinimum(field); }
    public final int getMaximum(int field) { return mCal.getMaximum(field); }
    public final int getMinimum(int field) { return mCal.getMinimum(field); }
    public final int getGreatestMinimum(int field) { return mCal.getGreatestMinimum(field); }
    public final int getLeastMaximum(int field) { return mCal.getLeastMaximum(field); }
    public String getType() { return "gregorian"; }
    public boolean before(Object when) { return when instanceof Calendar && getTimeInMillis() < ((Calendar) when).getTimeInMillis(); }
    public boolean after(Object when) { return when instanceof Calendar && getTimeInMillis() > ((Calendar) when).getTimeInMillis(); }
    public int compareTo(Calendar o) { long a = getTimeInMillis(), b = o.getTimeInMillis(); return a < b ? -1 : a == b ? 0 : 1; }
    public int getDayOfWeekType(int dayOfWeek) { return dayOfWeek == SATURDAY || dayOfWeek == SUNDAY ? WEEKEND : WEEKDAY; }
    /** jbr [compat API 24]: only the gregorian calendar exists on this ROM. */
    public static String[] getKeywordValuesForLocale(String key, ULocale locale, boolean commonlyUsed) {
        return "calendar".equals(key) ? new String[] { "gregorian" } : new String[0];
    }
    /** jbr [compat API 24]: weekend = Saturday/Sunday (ICU's per-locale weekend table is not shipped). */
    public boolean isWeekend() { return getDayOfWeekType(get(DAY_OF_WEEK)) == WEEKEND; }
    public boolean isWeekend(Date date) { Calendar c = (Calendar) clone(); c.setTime(date); return c.isWeekend(); }
    public int fieldDifference(Date when, int field) {
        int n = 0; long t = when.getTime();
        java.util.Calendar c = (java.util.Calendar) mCal.clone();
        if (t >= c.getTimeInMillis()) { while (true) { c.add(field, 1); if (c.getTimeInMillis() > t) break; n++; } }
        else { while (true) { c.add(field, -1); if (c.getTimeInMillis() < t) break; n--; } }
        mCal.add(field, n);
        return n;
    }
    public String getDisplayName(Locale loc) { return "Gregorian Calendar"; }
    public String getDisplayName(ULocale loc) { return "Gregorian Calendar"; }
    @Override public Object clone() { return new GregorianCalendar((java.util.Calendar) mCal.clone()); }
    @Override public boolean equals(Object o) { return o instanceof Calendar && ((Calendar) o).mCal.equals(mCal); }
    @Override public int hashCode() { return mCal.hashCode(); }
    @Override public String toString() { return "android.icu.util.Calendar[time=" + getTimeInMillis() + "]"; }
}
