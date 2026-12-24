/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class HebrewCalendar extends Calendar {
    public static final int TISHRI = 0, HESHVAN = 1, KISLEV = 2, TEVET = 3, SHEVAT = 4, ADAR_1 = 5, ADAR = 6, NISAN = 7, IYAR = 8, SIVAN = 9, TAMUZ = 10, AV = 11, ELUL = 12;
    private HebrewCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("hebrew", zone, locale)); }
    public HebrewCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public HebrewCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public HebrewCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public HebrewCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public HebrewCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public HebrewCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public HebrewCalendar(Date date) {
        this();
        setTime(date);
    }
    public HebrewCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public HebrewCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return "hebrew"; }
}
