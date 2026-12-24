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
    protected java.util.Calendar mCal;    // replaced only by clone()

    /** @hide */
    protected Calendar(java.util.Calendar c) { mCal = c; }

    /** @hide */
    public java.util.Calendar jbrCalendar() { return mCal; }

    public static final class WeekData {
        public final int firstDayOfWeek, minimalDaysInFirstWeek, weekendOnset, weekendOnsetMillis, weekendCease, weekendCeaseMillis;
        public WeekData(int fdow, int mdifw, int weekendOnset, int weekendOnsetMillis, int weekendCease, int weekendCeaseMillis) {
            firstDayOfWeek = fdow; minimalDaysInFirstWeek = mdifw;
            this.weekendOnset = weekendOnset; this.weekendOnsetMillis = weekendOnsetMillis;
            this.weekendCease = weekendCease; this.weekendCeaseMillis = weekendCeaseMillis;
        }
        @Override public int hashCode() { return firstDayOfWeek * 37 + minimalDaysInFirstWeek * 7 + weekendOnset; }
        @Override public boolean equals(Object o) {
            if (!(o instanceof WeekData)) return false;
            WeekData w = (WeekData) o;
            return w.firstDayOfWeek == firstDayOfWeek && w.minimalDaysInFirstWeek == minimalDaysInFirstWeek && w.weekendOnset == weekendOnset
                    && w.weekendOnsetMillis == weekendOnsetMillis && w.weekendCease == weekendCease && w.weekendCeaseMillis == weekendCeaseMillis;
        }
    }
    public WeekData getWeekData() {
        return new WeekData(getFirstDayOfWeek(), getMinimalDaysInFirstWeek(), SATURDAY, 0, SUNDAY, 86400000);
    }
    public Calendar setWeekData(WeekData wdata) {
        setFirstDayOfWeek(wdata.firstDayOfWeek);
        setMinimalDaysInFirstWeek(wdata.minimalDaysInFirstWeek);
        return this;
    }
    public static WeekData getWeekDataForRegion(String region) {
        java.util.Calendar c = java.util.Calendar.getInstance(new Locale("", region));
        return new WeekData(c.getFirstDayOfWeek(), c.getMinimalDaysInFirstWeek(), SATURDAY, 0, SUNDAY, 86400000);
    }
    public static Locale[] getAvailableLocales() { return java.util.Calendar.getAvailableLocales(); }
    public final int getFieldCount() { return IS_LEAP_MONTH + 1; }
    public boolean isEquivalentTo(Calendar other) {
        return getClass() == other.getClass() && isLenient() == other.isLenient() && getFirstDayOfWeek() == other.getFirstDayOfWeek()
                && getMinimalDaysInFirstWeek() == other.getMinimalDaysInFirstWeek() && getTimeZone().equals(other.getTimeZone());
    }
    public android.icu.text.DateFormat getDateTimeFormat(int dateStyle, int timeStyle, Locale loc) {
        android.icu.text.DateFormat f = android.icu.text.DateFormat.getDateTimeInstance(dateStyle, timeStyle, loc);
        f.setCalendar(this);
        return f;
    }
    public android.icu.text.DateFormat getDateTimeFormat(int dateStyle, int timeStyle, ULocale loc) { return getDateTimeFormat(dateStyle, timeStyle, loc.toLocale()); }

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
    public String getDisplayName(Locale loc) { return displayName(loc.toString()); }
    public String getDisplayName(ULocale loc) { return displayName(loc.toString()); }
    private String displayName(String locale) {
        return "gregorian".equals(getType()) ? "Gregorian Calendar"
                : android.icu.impl.IcuNative.displayKeywordValue("@calendar=" + getType(), "calendar", locale);
    }
    @Override public Object clone() {
        try {
            Calendar c = (Calendar) super.clone();
            c.mCal = (java.util.Calendar) mCal.clone();
            return c;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
    @Override public boolean equals(Object o) { return o instanceof Calendar && ((Calendar) o).mCal.equals(mCal); }
    @Override public int hashCode() { return mCal.hashCode(); }
    @Override public String toString() { return "android.icu.util.Calendar[time=" + getTimeInMillis() + "]"; }

    // ---- jbr [compat API 24]: ICU's Gregorian and Julian day arithmetic (Android 10 code) ----
    protected static final int MINIMUM = 0, GREATEST_MINIMUM = 1, LEAST_MAXIMUM = 2, MAXIMUM = 3;
    private static final long ONE_DAY = 86400000L;
    private static final int JAN_1_1_JULIAN_DAY = 1721426, EPOCH_JULIAN_DAY = 2440588;
    protected static final Date MIN_DATE = new Date(-184303902528000000L);
    protected static final Date MAX_DATE = new Date((0x7F000000 - (long) EPOCH_JULIAN_DAY) * ONE_DAY);
    private static final int[][] GREGORIAN_MONTH_COUNT = {    // length, leap length, days before, days before in a leap year
        { 31, 31, 0, 0 }, { 28, 29, 31, 31 }, { 31, 31, 59, 60 }, { 30, 30, 90, 91 }, { 31, 31, 120, 121 }, { 30, 30, 151, 152 },
        { 31, 31, 181, 182 }, { 31, 31, 212, 213 }, { 30, 30, 243, 244 }, { 31, 31, 273, 274 }, { 30, 30, 304, 305 }, { 31, 31, 334, 335 }
    };
    private static final String[] FIELD_NAME = { "ERA", "YEAR", "MONTH", "WEEK_OF_YEAR", "WEEK_OF_MONTH", "DAY_OF_MONTH", "DAY_OF_YEAR",
        "DAY_OF_WEEK", "DAY_OF_WEEK_IN_MONTH", "AM_PM", "HOUR", "HOUR_OF_DAY", "MINUTE", "SECOND", "MILLISECOND", "ZONE_OFFSET",
        "DST_OFFSET", "YEAR_WOY", "DOW_LOCAL", "EXTENDED_YEAR", "JULIAN_DAY", "MILLISECONDS_IN_DAY", "IS_LEAP_MONTH" };
    private int mGregorianYear, mGregorianMonth, mGregorianDayOfMonth, mGregorianDayOfYear;

    protected final void computeGregorianFields(int julianDay) {
        long epochDay = julianDay - JAN_1_1_JULIAN_DAY;
        int[] rem = new int[1];
        int n400 = floorDivide(epochDay, 146097, rem);
        int n100 = floorDivide(rem[0], 36524, rem);
        int n4 = floorDivide(rem[0], 1461, rem);
        int n1 = floorDivide(rem[0], 365, rem);
        int year = 400 * n400 + 100 * n100 + 4 * n4 + n1;
        int dayOfYear = rem[0];
        if (n100 == 4 || n1 == 4) {
            dayOfYear = 365;
        } else {
            ++year;
        }
        boolean isLeap = isGregorianLeapYear(year);
        int correction = 0;
        if (dayOfYear >= (isLeap ? 60 : 59)) correction = isLeap ? 1 : 2;
        int month = (12 * (dayOfYear + correction) + 6) / 367;
        mGregorianYear = year;
        mGregorianMonth = month;
        mGregorianDayOfMonth = dayOfYear - GREGORIAN_MONTH_COUNT[month][isLeap ? 3 : 2] + 1;
        mGregorianDayOfYear = dayOfYear + 1;
    }
    protected final int getGregorianYear() { return mGregorianYear; }
    protected final int getGregorianMonth() { return mGregorianMonth; }
    protected final int getGregorianDayOfYear() { return mGregorianDayOfYear; }
    protected final int getGregorianDayOfMonth() { return mGregorianDayOfMonth; }

    /** The Julian day before the first day of the month. */
    protected int computeGregorianMonthStart(int year, int month) {
        if (month < 0 || month > 11) {
            int[] rem = new int[1];
            year += floorDivide(month, 12, rem);
            month = rem[0];
        }
        int y = year - 1;
        int julianDay = 365 * y + floorDivide(y, 4) - floorDivide(y, 100) + floorDivide(y, 400) + JAN_1_1_JULIAN_DAY - 1;
        if (month != 0) julianDay += GREGORIAN_MONTH_COUNT[month][isGregorianLeapYear(year) ? 3 : 2];
        return julianDay;
    }
    protected int computeJulianDay() {
        return millisToJulianDay(getTimeInMillis() + get(ZONE_OFFSET) + get(DST_OFFSET));
    }
    protected int computeMillisInDay() {
        return ((get(HOUR_OF_DAY) * 60 + get(MINUTE)) * 60 + get(SECOND)) * 1000 + get(MILLISECOND);
    }
    protected String fieldName(int field) { return field >= 0 && field < FIELD_NAME.length ? FIELD_NAME[field] : "Field " + field; }

    protected static final long floorDivide(long numerator, long denominator) {
        return numerator >= 0 ? numerator / denominator : (numerator + 1) / denominator - 1;
    }
    protected static final int floorDivide(int numerator, int denominator) {
        return numerator >= 0 ? numerator / denominator : (numerator + 1) / denominator - 1;
    }
    protected static final int floorDivide(int numerator, int denominator, int[] remainder) {
        if (numerator >= 0) {
            remainder[0] = numerator % denominator;
            return numerator / denominator;
        }
        int quotient = (numerator + 1) / denominator - 1;
        remainder[0] = numerator - quotient * denominator;
        return quotient;
    }
    protected static final int floorDivide(long numerator, int denominator, int[] remainder) {
        if (numerator >= 0) {
            remainder[0] = (int) (numerator % denominator);
            return (int) (numerator / denominator);
        }
        int quotient = (int) ((numerator + 1) / denominator - 1);
        remainder[0] = (int) (numerator - (long) quotient * denominator);
        return quotient;
    }
    protected static final boolean isGregorianLeapYear(int year) { return year % 4 == 0 && (year % 100 != 0 || year % 400 == 0); }
    protected static final int gregorianMonthLength(int y, int m) { return GREGORIAN_MONTH_COUNT[m][isGregorianLeapYear(y) ? 1 : 0]; }
    protected static final int gregorianPreviousMonthLength(int y, int m) { return m > 0 ? gregorianMonthLength(y, m - 1) : 31; }
    protected static final int julianDayToDayOfWeek(int julian) {
        int dayOfWeek = (julian + MONDAY) % 7;
        return dayOfWeek < SUNDAY ? dayOfWeek + 7 : dayOfWeek;
    }
    protected static final long julianDayToMillis(int julian) { return (julian - EPOCH_JULIAN_DAY) * ONE_DAY; }
    protected static final int millisToJulianDay(long millis) { return (int) (EPOCH_JULIAN_DAY + floorDivide(millis, ONE_DAY)); }

    protected int weekNumber(int desiredDay, int dayOfPeriod, int dayOfWeek) {
        int periodStartDayOfWeek = (dayOfWeek - getFirstDayOfWeek() - dayOfPeriod + 1) % 7;
        if (periodStartDayOfWeek < 0) periodStartDayOfWeek += 7;
        int weekNo = (desiredDay + periodStartDayOfWeek - 1) / 7;
        return 7 - periodStartDayOfWeek >= getMinimalDaysInFirstWeek() ? weekNo + 1 : weekNo;
    }
    protected final int weekNumber(int dayOfPeriod, int dayOfWeek) { return weekNumber(dayOfPeriod, dayOfPeriod, dayOfWeek); }

    protected int getLimit(int field, int limitType) {
        return limitType == MINIMUM ? getMinimum(field) : limitType == GREATEST_MINIMUM ? getGreatestMinimum(field)
                : limitType == LEAST_MAXIMUM ? getLeastMaximum(field) : getMaximum(field);
    }
    protected final int internalGet(int field) { return mCal.get(field); }
    protected final int internalGet(int field, int defaultValue) { return mCal.isSet(field) ? mCal.get(field) : defaultValue; }
    protected final long internalGetTimeInMillis() { return mCal.getTimeInMillis(); }
    protected void pinField(int field) {
        int value = get(field), max = getActualMaximum(field), min = getActualMinimum(field);
        if (value > max) set(field, max);
        else if (value < min) set(field, min);
    }

    // jbr [compat API 21-29]: constants, Android 10 values
    protected static final int BASE_FIELD_COUNT = 23;
    protected static final int INTERNALLY_SET = 1;
    protected static final int MAX_FIELD_COUNT = 32;
    protected static final int MAX_JULIAN = +0x7F000000;
    protected static final long MAX_MILLIS = (MAX_JULIAN - EPOCH_JULIAN_DAY) * ONE_DAY;
    protected static final int MINIMUM_USER_STAMP = 2;
    protected static final int MIN_JULIAN = -0x7F000000;
    protected static final long MIN_MILLIS = -184303902528000000L;
    protected static final int ONE_SECOND = 1000;
    protected static final int ONE_MINUTE = 60*ONE_SECOND;
    protected static final int ONE_HOUR = 60*ONE_MINUTE;
    protected static final long ONE_WEEK = 7*ONE_DAY;
    protected static final int RESOLVE_REMAP = 32;
    protected static final int UNSET = 0;
    public static final int WALLTIME_FIRST = 1;
    public static final int WALLTIME_LAST = 0;
    public static final int WALLTIME_NEXT_VALID = 2;
}
