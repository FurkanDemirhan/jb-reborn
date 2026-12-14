/*
 * jbr [compat API 24], hand-written: this ROM ships only the latn (Western digits) numbering system.
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Locale;

public class NumberingSystem {
    public static final NumberingSystem LATIN = new NumberingSystem();

    public NumberingSystem() { }

    public static NumberingSystem getInstance(int radix, boolean isAlgorithmic, String desc) { return LATIN; }
    public static NumberingSystem getInstance(Locale inLocale) { return LATIN; }
    public static NumberingSystem getInstance(ULocale locale) { return LATIN; }
    public static NumberingSystem getInstance() { return LATIN; }
    public static NumberingSystem getInstanceByName(String name) { return "latn".equals(name) ? LATIN : null; }
    public static String[] getAvailableNames() { return new String[] { "latn" }; }
    public static boolean isValidDigitString(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) < '0' || str.charAt(i) > '9') return false;
        }
        return true;
    }
    public int getRadix() { return 10; }
    public String getDescription() { return "0123456789"; }
    public String getName() { return "latn"; }
    public boolean isAlgorithmic() { return false; }
}
