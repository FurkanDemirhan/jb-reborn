package com.jbr.selftest.tests;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.LocaleList;
import android.os.Parcel;

import java.lang.reflect.Method;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.skip;

/** jbr [AC195]: which language an app gets, and how the list travels with a Configuration. */
public class LocaleListTests {
    private static final Locale TR = new Locale("tr", "TR");
    private static final Locale DE = new Locale("de", "DE");
    private static final Locale FR = new Locale("fr", "FR");

    private static Method hidden(String name, Class<?>... types) {
        try {
            return LocaleList.class.getMethod(name, types);
        } catch (NoSuchMethodException e) {
            skip("no LocaleList." + name);
            return null;
        }
    }

    private static Locale choose(String prefs, String... supported) throws Exception {
        return (Locale) hidden("chooseForResources", LocaleList.class, String[].class)
                .invoke(null, LocaleList.forLanguageTags(prefs), supported);
    }

    public void testChooseNextLanguageTheAppHas() throws Exception {
        assertEquals(TR, choose("tr-TR,de-DE", "", "tr_TR", "de_DE"));
        assertEquals(DE, choose("tr-TR,de-DE", "", "de_DE", "fr_FR"));
        assertEquals(new Locale("de"), choose("tr-TR,de", "", "de"));
        assertEquals("other country of the same language", FR, choose("tr-TR,fr-CA", "", "fr_FR"));
        assertEquals("default resources are English", new Locale("en", "GB"), choose("tr-TR,en-GB,de-DE", "", "de_DE"));
        assertEquals("nothing matches", TR, choose("tr-TR,de-DE", "", "ja_JP"));
        assertEquals("untranslated app", TR, choose("tr-TR,de-DE", ""));
        assertEquals("one language is never changed", TR, choose("tr-TR", "", "de_DE"));
        assertEquals("Simplified is not Traditional", DE, choose("zh-TW,de-DE", "", "zh_CN", "de_DE"));
    }

    public void testParseTagsDropsBadEntries() throws Exception {
        Method parse = hidden("parseTags", String.class);
        assertEquals(new LocaleList(TR, DE), parse.invoke(null, "tr-TR,,de-DE,tr-TR,!!"));
        assertEquals(LocaleList.getEmptyLocaleList(), parse.invoke(null, (Object) null));
    }

    public void testDefaultListFollowsSystemList() throws Exception {
        Method set = hidden("setSystemList", LocaleList.class);
        Locale before = Locale.getDefault();
        LocaleList old = LocaleList.getDefault();
        try {
            Locale.setDefault(TR);
            set.invoke(null, new LocaleList(TR, DE));
            assertEquals(new LocaleList(TR, DE), LocaleList.getDefault());
            assertEquals(new LocaleList(TR, DE), LocaleList.getAdjustedDefault());
            Locale.setDefault(FR);
            assertEquals("the app's own default goes first", new LocaleList(FR, TR, DE), LocaleList.getDefault());
            set.invoke(null, new LocaleList(TR));
            Locale.setDefault(TR);
            assertEquals(new LocaleList(TR), LocaleList.getDefault());
        } finally {
            Locale.setDefault(before);
            set.invoke(null, old);
        }
    }

    private static Configuration config(Locale... list) {
        Configuration c = new Configuration();
        c.setLocales(new LocaleList(list));
        return c;
    }

    public void testConfigurationCarriesList() {
        Parcel p = Parcel.obtain();
        config(TR, DE).writeToParcel(p, 0);
        p.setDataPosition(0);
        assertEquals(new LocaleList(TR, DE), Configuration.CREATOR.createFromParcel(p).getLocales());
        p.recycle();
    }

    public void testChangedListIsALocaleChange() {
        hidden("parseTags", String.class); // the ROM has the list support
        Configuration current = config(TR, DE);
        Configuration next = config(TR, FR);
        assertTrue("diff", (current.diff(next) & ActivityInfo.CONFIG_LOCALE) != 0);
        assertTrue("updateFrom", (current.updateFrom(next) & ActivityInfo.CONFIG_LOCALE) != 0);
        assertEquals(new LocaleList(TR, FR), current.getLocales());

        Configuration plain = new Configuration(); // no locale: the list stays
        plain.fontScale = 2;
        current.updateFrom(plain);
        assertEquals(new LocaleList(TR, FR), current.getLocales());

        current.updateFrom(config(TR));
        assertEquals("removed", new LocaleList(TR), current.getLocales());

        current = config(TR, DE);
        Configuration forced = new Configuration(current);
        forced.locale = FR; // an app's own language switch
        current.updateFrom(forced);
        assertEquals(new LocaleList(FR), current.getLocales());

        assertEquals("one language: no change", 0, config(TR).diff(config(TR)));
    }
}
