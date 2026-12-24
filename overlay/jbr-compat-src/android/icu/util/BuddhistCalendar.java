/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class BuddhistCalendar extends GregorianCalendar {
    public static final int BE = 0;
    private BuddhistCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("buddhist", zone, locale)); }
    public BuddhistCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public BuddhistCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public BuddhistCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public BuddhistCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public BuddhistCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public BuddhistCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public BuddhistCalendar(Date date) {
        this();
        setTime(date);
    }
    public BuddhistCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public BuddhistCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return "buddhist"; }
}
