/*
 * jbr [compat API 24], hand-written: android.icu.util.Currency over java.util.Currency.
 */
package android.icu.util;

import java.util.Locale;

public class Currency extends MeasureUnit {
    private static final long serialVersionUID = 1L;
    public static final int SYMBOL_NAME = 0, LONG_NAME = 1, PLURAL_LONG_NAME = 2;
    private final java.util.Currency mC;
    /** jbr [compat API 24]: only STANDARD digits and rounding are applied on this ROM. */
    public enum CurrencyUsage { STANDARD, CASH }
    private Currency(java.util.Currency c) { super("currency", c.getCurrencyCode()); mC = c; }
    public static Currency getInstance(String code) { return new Currency(java.util.Currency.getInstance(code)); }
    public static Currency getInstance(Locale l) { return new Currency(java.util.Currency.getInstance(l)); }
    public static Currency getInstance(ULocale l) { return getInstance(l.toLocale()); }
    public String getCurrencyCode() { return mC.getCurrencyCode(); }
    public static Currency fromJavaCurrency(java.util.Currency currency) { return currency == null ? null : new Currency(currency); }
    public java.util.Currency toJavaCurrency() { return mC; }
    public static java.util.Set<Currency> getAvailableCurrencies() {
        java.util.Set<Currency> s = new java.util.HashSet<Currency>();
        for (java.util.Currency c : java.util.Currency.getAvailableCurrencies()) s.add(new Currency(c));
        return s;
    }
    /** The currency in use now; the system ICU bridge has no history, so the date is not consulted. Null when the region has none. */
    public static String[] getAvailableCurrencyCodes(ULocale loc, java.util.Date d) { return getAvailableCurrencyCodes(loc.toLocale(), d); }
    public static String[] getAvailableCurrencyCodes(Locale loc, java.util.Date d) {
        String code = loc.getCountry().length() == 0 ? null : libcore.icu.ICU.getCurrencyCode(loc.getCountry());
        return code == null || code.equals("XXX") || code.equals("None") ? null : new String[] { code };
    }
    public static Locale[] getAvailableLocales() { return java.util.Locale.getAvailableLocales(); }
    public static ULocale[] getAvailableULocales() { return ULocale.getAvailableLocales(); }
    public static final String[] getKeywordValuesForLocale(String key, ULocale locale, boolean commonlyUsed) {
        if (!"currency".equals(key)) return new String[0];
        if (commonlyUsed) {
            String[] codes = getAvailableCurrencyCodes(locale, new java.util.Date());
            return codes == null ? new String[0] : codes;
        }
        return libcore.icu.ICU.getAvailableCurrencyCodes();
    }
    public String getSubtype() { return mC.getCurrencyCode(); }
    private static final java.util.HashMap<String, Integer> NUMERIC_CODES = new java.util.HashMap<String, Integer>();
    static {
        String[] codes = {
            "AED784", "AFN971", "ALL008", "AMD051", "ANG532", "AOA973", "ARS032", "AUD036", "AWG533", "AZN944",
            "BAM977", "BBD052", "BDT050", "BGN975", "BHD048", "BIF108", "BMD060", "BND096", "BOB068", "BRL986",
            "BSD044", "BTN064", "BWP072", "BYR974", "BZD084", "CAD124", "CDF976", "CHF756", "CLP152", "CNY156",
            "COP170", "CRC188", "CUP192", "CVE132", "CZK203", "DJF262", "DKK208", "DOP214", "DZD012", "EGP818",
            "ERN232", "ETB230", "EUR978", "FJD242", "FKP238", "GBP826", "GEL981", "GHS936", "GIP292", "GMD270",
            "GNF324", "GTQ320", "GYD328", "HKD344", "HNL340", "HRK191", "HTG332", "HUF348", "IDR360", "ILS376",
            "INR356", "IQD368", "IRR364", "ISK352", "JMD388", "JOD400", "JPY392", "KES404", "KGS417", "KHR116",
            "KMF174", "KPW408", "KRW410", "KWD414", "KYD136", "KZT398", "LAK418", "LBP422", "LKR144", "LRD430",
            "LSL426", "LTL440", "LVL428", "LYD434", "MAD504", "MDL498", "MGA969", "MKD807", "MMK104", "MNT496",
            "MOP446", "MRO478", "MUR480", "MVR462", "MWK454", "MXN484", "MYR458", "MZN943", "NAD516", "NGN566",
            "NIO558", "NOK578", "NPR524", "NZD554", "OMR512", "PAB590", "PEN604", "PGK598", "PHP608", "PKR586",
            "PLN985", "PYG600", "QAR634", "RON946", "RSD941", "RUB643", "RWF646", "SAR682", "SBD090", "SCR690",
            "SDG938", "SEK752", "SGD702", "SHP654", "SLL694", "SOS706", "SRD968", "SSP728", "STD678", "SYP760",
            "SZL748", "THB764", "TJS972", "TMT934", "TND788", "TOP776", "TRY949", "TTD780", "TWD901", "TZS834",
            "UAH980", "UGX800", "USD840", "UYU858", "UZS860", "VEF937", "VND704", "VUV548", "WST882", "XAF950",
            "XAG961", "XAU959", "XCD951", "XDR960", "XOF952", "XPF953", "XPT962", "YER886", "ZAR710", "ZMW967",
            "ZWL932", "XXX999"
        };
        for (int i = 0; i < codes.length; i++) {
            String s = codes[i];
            NUMERIC_CODES.put(s.substring(0, 3), Integer.valueOf(Integer.parseInt(s.substring(3))));
        }
    }
    public int getNumericCode() { Integer n = NUMERIC_CODES.get(mC.getCurrencyCode()); return n == null ? 0 : n.intValue(); }
    public String getSymbol() { return mC.getSymbol(); }
    public String getSymbol(Locale l) { return mC.getSymbol(l); }
    public String getSymbol(ULocale l) { return mC.getSymbol(l.toLocale()); }
    public String getName(Locale l, int nameStyle, boolean[] isChoiceFormat) { return nameStyle == SYMBOL_NAME ? mC.getSymbol(l) : mC.getDisplayName(l); }
    public String getName(ULocale l, int nameStyle, boolean[] isChoiceFormat) { return getName(l.toLocale(), nameStyle, isChoiceFormat); }
    public String getDisplayName() { return mC.getDisplayName(); }
    public String getDisplayName(Locale l) { return mC.getDisplayName(l); }
    public String getDisplayName(ULocale l) { return mC.getDisplayName(l.toLocale()); }
    public int getDefaultFractionDigits() { return mC.getDefaultFractionDigits(); }
    public double getRoundingIncrement() { return 0.0; }
    @Override public String toString() { return mC.getCurrencyCode(); }
    @Override public boolean equals(Object o) { return o instanceof Currency && ((Currency) o).mC.equals(mC); }
    @Override public int hashCode() { return mC.hashCode(); }
}
