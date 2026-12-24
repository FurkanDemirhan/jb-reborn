/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class CopticCalendar extends Calendar {
    public static final int TOUT = 0, BABA = 1, HATOR = 2, KIAHK = 3, TOBA = 4, AMSHIR = 5, BARAMHAT = 6, BARAMOUDA = 7, BASHANS = 8, PAONA = 9, EPEP = 10, MESRA = 11, NASIE = 12;
    private CopticCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("coptic", zone, locale)); }
    public CopticCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public CopticCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public CopticCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public CopticCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public CopticCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public CopticCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public CopticCalendar(Date date) {
        this();
        setTime(date);
    }
    public CopticCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public CopticCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return "coptic"; }
}
