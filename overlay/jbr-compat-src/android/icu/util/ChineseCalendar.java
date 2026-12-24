/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class ChineseCalendar extends Calendar {
    private ChineseCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("chinese", zone, locale)); }
    public ChineseCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public ChineseCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public ChineseCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public ChineseCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public ChineseCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public ChineseCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    @Override public String getType() { return "chinese"; }

    public ChineseCalendar(Date date) {
        this();
        setTime(date);
    }
    public ChineseCalendar(int year, int month, int isLeapMonth, int date) { this(year, month, isLeapMonth, date, 0, 0, 0); }
    public ChineseCalendar(int year, int month, int isLeapMonth, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        set(YEAR, year);
        set(MONTH, month);
        set(IS_LEAP_MONTH, isLeapMonth);
        set(DATE, date);
        set(HOUR_OF_DAY, hour);
        set(MINUTE, minute);
        set(SECOND, second);
    }
    public ChineseCalendar(int era, int year, int month, int isLeapMonth, int date) { this(era, year, month, isLeapMonth, date, 0, 0, 0); }
    public ChineseCalendar(int era, int year, int month, int isLeapMonth, int date, int hour, int minute, int second) {
        this(year, month, isLeapMonth, date, hour, minute, second);
        set(ERA, era);
    }
}
