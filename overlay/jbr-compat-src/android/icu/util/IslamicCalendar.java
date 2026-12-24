/* jbr [compat API 24], hand-written: computed by ICU4C ucal, see JbrIcuCalendar. */
package android.icu.util;

import java.util.Date;
import java.util.Locale;

public class IslamicCalendar extends Calendar {
    public static final int MUHARRAM = 0, SAFAR = 1, RABI_1 = 2, RABI_2 = 3, JUMADA_1 = 4, JUMADA_2 = 5, RAJAB = 6, SHABAN = 7, RAMADAN = 8, SHAWWAL = 9, DHU_AL_QIDAH = 10, DHU_AL_HIJJAH = 11;
    private IslamicCalendar(java.util.TimeZone zone, Locale locale) { super(new JbrIcuCalendar("islamic-civil", zone, locale)); }
    public IslamicCalendar() { this(java.util.TimeZone.getDefault(), Locale.getDefault()); }
    public IslamicCalendar(TimeZone zone) { this(zone.jbrToJava(), Locale.getDefault()); }
    public IslamicCalendar(Locale aLocale) { this(java.util.TimeZone.getDefault(), aLocale); }
    public IslamicCalendar(ULocale locale) { this(java.util.TimeZone.getDefault(), locale.toLocale()); }
    public IslamicCalendar(TimeZone zone, Locale aLocale) { this(zone.jbrToJava(), aLocale); }
    public IslamicCalendar(TimeZone zone, ULocale locale) { this(zone.jbrToJava(), locale.toLocale()); }
    public IslamicCalendar(Date date) {
        this();
        setTime(date);
    }
    public IslamicCalendar(int year, int month, int date) {
        this();
        mCal.clear();
        mCal.set(year, month, date);
    }
    public IslamicCalendar(int year, int month, int date, int hour, int minute, int second) {
        this();
        mCal.clear();
        mCal.set(year, month, date, hour, minute, second);
    }
    @Override public String getType() { return ((JbrIcuCalendar) mCal).type(); }

    public enum CalculationType {
        ISLAMIC("islamic"), ISLAMIC_CIVIL("islamic-civil"), ISLAMIC_UMALQURA("islamic-umalqura"), ISLAMIC_TBLA("islamic-tbla");

        private final String mType;
        private CalculationType(String type) { mType = type; }
    }

    /** The system ICU4C has no Umm al-Qura or tabular (Thursday epoch) tables. */
    public void setCalculationType(CalculationType type) {
        if (type == CalculationType.ISLAMIC_UMALQURA || type == CalculationType.ISLAMIC_TBLA) {
            throw new UnsupportedOperationException(type.mType + " is not in this ICU");
        }
        ((JbrIcuCalendar) mCal).setType(type.mType);
    }
    public CalculationType getCalculationType() {
        return getType().equals("islamic") ? CalculationType.ISLAMIC : CalculationType.ISLAMIC_CIVIL;
    }
    public void setCivil(boolean beCivil) { setCalculationType(beCivil ? CalculationType.ISLAMIC_CIVIL : CalculationType.ISLAMIC); }
    public boolean isCivil() { return getCalculationType() == CalculationType.ISLAMIC_CIVIL; }
}
