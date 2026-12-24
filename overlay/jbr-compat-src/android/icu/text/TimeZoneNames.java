/* jbr [compat API 24], hand-written: zone names from libcore.icu.TimeZoneNames (ICU4C); no metazones. */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Locale;

public class TimeZoneNames implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    public enum NameType { LONG_GENERIC, LONG_STANDARD, LONG_DAYLIGHT, SHORT_GENERIC, SHORT_STANDARD, SHORT_DAYLIGHT, EXEMPLAR_LOCATION }

    private final Locale mLocale;
    private TimeZoneNames(Locale locale) { mLocale = locale; }

    public static TimeZoneNames getInstance(ULocale locale) { return new TimeZoneNames(locale.toLocale()); }
    public static TimeZoneNames getInstance(Locale locale) { return new TimeZoneNames(locale); }

    public String getExemplarLocationName(String tzID) { return libcore.icu.TimeZoneNames.getExemplarLocation(mLocale.toString(), tzID); }

    /** Null for the generic types: the system bridge has standard and daylight names only. */
    public String getTimeZoneDisplayName(String tzID, NameType type) {
        if (type == NameType.EXEMPLAR_LOCATION) return getExemplarLocationName(tzID);
        if (type == NameType.LONG_GENERIC || type == NameType.SHORT_GENERIC) return null;
        return libcore.icu.TimeZoneNames.getDisplayName(libcore.icu.TimeZoneNames.getZoneStrings(mLocale), tzID,
                type == NameType.LONG_DAYLIGHT || type == NameType.SHORT_DAYLIGHT,
                type == NameType.SHORT_STANDARD || type == NameType.SHORT_DAYLIGHT ? java.util.TimeZone.SHORT : java.util.TimeZone.LONG);
    }
    public final String getDisplayName(String tzID, NameType type, long date) { return getTimeZoneDisplayName(tzID, type); }
}
