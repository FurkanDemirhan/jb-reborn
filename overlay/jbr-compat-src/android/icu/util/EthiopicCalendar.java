/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class EthiopicCalendar extends Calendar {
    public static final int MESKEREM = 0, TEKEMT = 1, HEDAR = 2, TAHSAS = 3, TER = 4, YEKATIT = 5, MEGABIT = 6, MIAZIA = 7, GENBOT = 8, SENE = 9, HAMLE = 10, NEHASSE = 11, PAGUMEN = 12;
    private EthiopicCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("ethiopic", zone, locale)); }
    public EthiopicCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public EthiopicCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public EthiopicCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public EthiopicCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public EthiopicCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public EthiopicCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public EthiopicCalendar(Date date) {
        this();
        setTime(date);
    }
    public EthiopicCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public EthiopicCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return ((JbrIcuCalendar) mCal).type(); }
    public void setAmeteAlemEra(boolean onOff) { ((JbrIcuCalendar) mCal).setType(onOff ? "ethiopic-amete-alem" : "ethiopic"); }
    public boolean isAmeteAlemEra() { return "ethiopic-amete-alem".equals(getType()); }
}
