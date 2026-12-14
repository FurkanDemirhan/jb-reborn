package com.jbr.selftest;

import android.os.LocaleList;
import java.util.Locale;

/** prints the locale values apps (Wikipedia: AppLanguageState) read: `app_process /system/bin com.jbr.selftest.LocaleProbe` */
public class LocaleProbe {
    public static void main(String[] args) throws Exception {
        System.out.println("Locale.getDefault()=" + Locale.getDefault() + " tag=" + Locale.getDefault().toLanguageTag() + " lang=" + Locale.getDefault().getLanguage());
        try {
            LocaleList d = LocaleList.getDefault();
            System.out.println("LocaleList.getDefault size=" + d.size() + " tags=" + d.toLanguageTags() + " str=" + d);
            for (int i = 0; i < d.size(); i++) System.out.println("  [" + i + "] " + d.get(i) + " tag=" + d.get(i).toLanguageTag());
        } catch (Throwable t) { System.out.println("LocaleList.getDefault failed: " + t); }
        try {
            android.content.res.Configuration c = new android.content.res.Configuration();
            c.setToDefaults();
            LocaleList l = c.getLocales();
            System.out.println("Configuration.getLocales() = " + (l == null ? "NULL" : l.size() + " " + l.toLanguageTags()));
            System.out.println("Configuration.locale = " + c.locale);
        } catch (Throwable t) { System.out.println("Configuration.getLocales failed: " + t); }
        try {
            System.out.println("Locale.forLanguageTag(\"de-AT\")=" + Locale.forLanguageTag("de-AT") + " getISOLanguages=" + Locale.getISOLanguages().length + " getAvailableLocales=" + Locale.getAvailableLocales().length);
            System.out.println("getDisplayLanguage(en)=" + new Locale("de").getDisplayLanguage(Locale.ENGLISH) + " getDisplayName=" + new Locale("fr", "CA").getDisplayName(Locale.GERMAN));
            System.out.println("getUnicodeLocaleType=" + Locale.forLanguageTag("en-u-ca-gregory").getUnicodeLocaleType("ca") + " script=" + Locale.forLanguageTag("zh-Hant-TW").getScript());
        } catch (Throwable t) { System.out.println("locale misc failed: " + t); }
    }
}
