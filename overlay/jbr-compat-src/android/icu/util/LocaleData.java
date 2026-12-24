/* jbr [compat API 24]: the parts of ICU LocaleData that need no locale resource tables. */
package android.icu.util;

public final class LocaleData {
    public static final class MeasurementSystem {
        public static final MeasurementSystem SI = new MeasurementSystem("SI");
        public static final MeasurementSystem US = new MeasurementSystem("US");
        public static final MeasurementSystem UK = new MeasurementSystem("UK");
        private final String mName;
        private MeasurementSystem(String name) { mName = name; }
        @Override public String toString() { return mName; }
    }

    public static final class PaperSize {
        private final int mHeight, mWidth;
        private PaperSize(int height, int width) { mHeight = height; mWidth = width; }
        public int getHeight() { return mHeight; }
        public int getWidth() { return mWidth; }
    }

    private final String mLocale;
    private boolean mNoSubstitute;

    private LocaleData(ULocale locale) { mLocale = locale.toString(); }

    public static LocaleData getInstance(ULocale locale) { return new LocaleData(locale); }
    public static LocaleData getInstance() { return new LocaleData(ULocale.getDefault()); }

    // jbr [compat API 24]: quotation marks from the system ICU4C locale data
    public static final int QUOTATION_START = 0, QUOTATION_END = 1, ALT_QUOTATION_START = 2, ALT_QUOTATION_END = 3;

    public String getDelimiter(int type) {
        if (type < QUOTATION_START || type > ALT_QUOTATION_END) throw new IllegalArgumentException(Integer.toString(type));
        return android.icu.impl.IcuNative.delimiter(mLocale, type, mNoSubstitute);
    }
    public boolean getNoSubstitute() { return mNoSubstitute; }
    public void setNoSubstitute(boolean setting) { mNoSubstitute = setting; }

    private static String region(ULocale locale) {
        String c = locale.getCountry();
        return c.length() > 0 ? c : new ULocale(libcore.icu.ICU.addLikelySubtags(locale.getBaseName())).getCountry();
    }

    /** CLDR supplemental measurementData. */
    public static MeasurementSystem getMeasurementSystem(ULocale locale) {
        String c = region(locale);
        return c.equals("US") || c.equals("LR") || c.equals("MM") ? MeasurementSystem.US
                : c.equals("GB") ? MeasurementSystem.UK : MeasurementSystem.SI;
    }

    /** CLDR supplemental paperSize, millimetres. */
    public static PaperSize getPaperSize(ULocale locale) {
        boolean letter = " US BZ CA CL CO CR GT MX NI PA PH PR SV VE ".contains(" " + region(locale) + " ");
        return letter ? new PaperSize(279, 216) : new PaperSize(297, 210);
    }

    public static VersionInfo getCLDRVersion() { return VersionInfo.getInstance(libcore.icu.ICU.getCldrVersion()); }
}
