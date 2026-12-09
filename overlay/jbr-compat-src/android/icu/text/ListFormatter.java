/*
 * jbr [compat API 24], hand-written: "a, b, and c" for the languages with a known conjunction; others use ", ".
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Collection;
import java.util.Locale;

public final class ListFormatter {
    private final String mAnd; private final boolean mOxford;

    private ListFormatter(Locale l) {
        String lang = l.getLanguage();
        if (lang.equals("en")) { mAnd = "and"; mOxford = !(l.getCountry().equals("GB") || l.getCountry().equals("AU") || l.getCountry().equals("IE")); }
        else {
            mOxford = false;
            if (lang.equals("tr")) mAnd = "ve"; else if (lang.equals("de")) mAnd = "und"; else if (lang.equals("fr")) mAnd = "et";
            else if (lang.equals("es")) mAnd = "y"; else if (lang.equals("it")) mAnd = "e"; else if (lang.equals("pt")) mAnd = "e";
            else if (lang.equals("nl")) mAnd = "en"; else if (lang.equals("ru") || lang.equals("uk")) mAnd = lang.equals("ru") ? "и" : "і";
            else if (lang.equals("pl")) mAnd = "i"; else if (lang.equals("sv")) mAnd = "och"; else if (lang.equals("da") || lang.equals("nb") || lang.equals("no")) mAnd = "og";
            else mAnd = null;
        }
    }

    public static ListFormatter getInstance() { return new ListFormatter(Locale.getDefault()); }
    public static ListFormatter getInstance(Locale l) { return new ListFormatter(l); }
    public static ListFormatter getInstance(ULocale l) { return new ListFormatter(l.toLocale()); }

    public String format(Object... items) {
        int n = items.length;
        if (n == 0) return "";
        if (n == 1) return String.valueOf(items[0]);
        if (mAnd == null) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < n; i++) { if (i > 0) sb.append(", "); sb.append(items[i]); } return sb.toString(); }
        if (n == 2) return items[0] + " " + mAnd + " " + items[1];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n - 1; i++) { if (i > 0) sb.append(", "); sb.append(items[i]); }
        sb.append(mOxford ? ", " : " ").append(mAnd).append(' ').append(items[n - 1]);
        return sb.toString();
    }

    public String format(Collection<?> items) { return format(items.toArray()); }
    public String getPatternForNumItems(int count) { return "{0}"; }
}
