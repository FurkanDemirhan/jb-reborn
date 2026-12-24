/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class TaiwanCalendar extends GregorianCalendar {
    public static final int BEFORE_MINGUO = 0, MINGUO = 1;
    private TaiwanCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("roc", zone, locale)); }
    public TaiwanCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public TaiwanCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public TaiwanCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public TaiwanCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public TaiwanCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public TaiwanCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public TaiwanCalendar(Date date) {
        this();
        setTime(date);
    }
    public TaiwanCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public TaiwanCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return "roc"; }
}
