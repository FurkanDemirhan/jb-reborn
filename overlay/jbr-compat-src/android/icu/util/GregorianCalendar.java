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
    public boolean isLeapYear(int year) { return ((java.util.GregorianCalendar) mCal).isLeapYear(year); }
    public void setGregorianChange(java.util.Date date) { ((java.util.GregorianCalendar) mCal).setGregorianChange(date); }
    public final java.util.Date getGregorianChange() { return ((java.util.GregorianCalendar) mCal).getGregorianChange(); }
}
