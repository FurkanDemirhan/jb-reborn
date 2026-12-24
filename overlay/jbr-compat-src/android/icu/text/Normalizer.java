/* jbr [compat API 24], hand-written: canonical comparison over java.text.Normalizer. */
package android.icu.text;

public final class Normalizer {
    public static final class QuickCheckResult {
        private QuickCheckResult() { }
    }
    public static final QuickCheckResult NO = new QuickCheckResult(), YES = new QuickCheckResult(), MAYBE = new QuickCheckResult();
    public static final int COMPARE_CODE_POINT_ORDER = 0x8000, COMPARE_IGNORE_CASE = 0x10000;

    private Normalizer() { }

    private static String canonical(String s, int options) {
        String d = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
        if ((options & COMPARE_IGNORE_CASE) == 0) return d;
        return java.text.Normalizer.normalize(d.toUpperCase(java.util.Locale.ROOT).toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD);
    }
    public static int compare(String s1, String s2, int options) {
        String a = canonical(s1, options), b = canonical(s2, options);
        if ((options & COMPARE_CODE_POINT_ORDER) != 0) {
            int i = 0;
            while (i < a.length() && i < b.length()) {
                int x = a.codePointAt(i), y = b.codePointAt(i);
                if (x != y) return x - y;
                i += Character.charCount(x);
            }
            return a.length() - b.length();
        }
        return a.compareTo(b);
    }
    public static int compare(char[] s1, char[] s2, int options) { return compare(new String(s1), new String(s2), options); }
    public static int compare(char[] s1, int s1Start, int s1Limit, char[] s2, int s2Start, int s2Limit, int options) {
        return compare(new String(s1, s1Start, s1Limit - s1Start), new String(s2, s2Start, s2Limit - s2Start), options);
    }
    public static int compare(int char32a, int char32b, int options) {
        return compare(new String(Character.toChars(char32a)), new String(Character.toChars(char32b)), options);
    }
    public static int compare(int char32a, String str2, int options) { return compare(new String(Character.toChars(char32a)), str2, options); }
}
