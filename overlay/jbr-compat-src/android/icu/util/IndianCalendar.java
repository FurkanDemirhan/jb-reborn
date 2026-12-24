/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class IndianCalendar extends Calendar {
    public static final int CHAITRA = 0, VAISAKHA = 1, JYAISTHA = 2, ASADHA = 3, SRAVANA = 4, BHADRA = 5, ASVINA = 6, KARTIKA = 7, AGRAHAYANA = 8, PAUSA = 9, MAGHA = 10, PHALGUNA = 11;
    public static final int IE = 0;
    private IndianCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("indian", zone, locale)); }
    public IndianCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public IndianCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public IndianCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public IndianCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public IndianCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public IndianCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public IndianCalendar(Date date) {
        this();
        setTime(date);
    }
    public IndianCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public IndianCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return "indian"; }
}
