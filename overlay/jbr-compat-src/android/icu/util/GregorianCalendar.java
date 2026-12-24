/*
 * jbr [compat API 24], hand-written: see Calendar.
 */
package android.icu.util;

public class GregorianCalendar extends Calendar {
    public static final int BC = 0, AD = 1;

    GregorianCalendar(java.util.Calendar c) { super(c); }
    public GregorianCalendar() { super(new java.util.GregorianCalendar()); }
    public GregorianCalendar(TimeZone zone) { super(new java.util.GregorianCalendar(zone.jbrToJava())); }
    public GregorianCalendar(int year, int month, int date) { super(new java.util.GregorianCalendar(year, month, date)); }
    public GregorianCalendar(int year, int month, int date, int hour, int minute) { super(new java.util.GregorianCalendar(year, month, date, hour, minute)); }
    public GregorianCalendar(int year, int month, int date, int hour, int minute, int second) { super(new java.util.GregorianCalendar(year, month, date, hour, minute, second)); }
    public boolean isLeapYear(int year) { return gregorian().isLeapYear(year); }
    public void setGregorianChange(java.util.Date date) { gregorian().setGregorianChange(date); }
    public final java.util.Date getGregorianChange() { return gregorian().getGregorianChange(); }
    /** The Buddhist and Taiwan subclasses count in Gregorian years but are not java.util.GregorianCalendar. */
    private java.util.GregorianCalendar gregorian() {
        return mCal instanceof java.util.GregorianCalendar ? (java.util.GregorianCalendar) mCal : new java.util.GregorianCalendar();
    }
}
