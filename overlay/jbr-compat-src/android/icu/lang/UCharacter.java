/*
 * jbr [compat API 24], hand-written: the common android.icu.lang.UCharacter queries over java.lang.Character.
 */
package android.icu.lang;

import android.icu.util.ULocale;
import java.util.Locale;

public final class UCharacter {
    public static final int MIN_VALUE = 0, MAX_VALUE = 0x10ffff, MIN_SUPPLEMENTARY_CODE_POINT = 0x10000, MAX_CODE_POINT = 0x10ffff;
    private UCharacter() { }
    public static boolean isLetter(int cp) { return Character.isLetter(cp); }
    public static boolean isDigit(int cp) { return Character.isDigit(cp); }
    public static boolean isLetterOrDigit(int cp) { return Character.isLetterOrDigit(cp); }
    public static boolean isWhitespace(int cp) { return Character.isWhitespace(cp); }
    public static boolean isSpaceChar(int cp) { return Character.isSpaceChar(cp); }
    public static boolean isUpperCase(int cp) { return Character.isUpperCase(cp); }
    public static boolean isLowerCase(int cp) { return Character.isLowerCase(cp); }
    public static boolean isTitleCase(int cp) { return Character.isTitleCase(cp); }
    public static boolean isISOControl(int cp) { return Character.isISOControl(cp); }
    public static boolean isDefined(int cp) { return Character.isDefined(cp); }
    public static boolean isSupplementaryCodePoint(int cp) { return Character.isSupplementaryCodePoint(cp); }
    public static boolean isValidCodePoint(int cp) { return Character.isValidCodePoint(cp); }
    public static int getType(int cp) { return Character.getType(cp); }
    public static int getNumericValue(int cp) { return Character.getNumericValue(cp); }
    public static int digit(int cp, int radix) { return Character.digit(cp, radix); }
    public static int digit(int cp) { return Character.digit(cp, 10); }
    public static int forDigit(int digit, int radix) { return Character.forDigit(digit, radix); }
    public static int toLowerCase(int cp) { return Character.toLowerCase(cp); }
    public static int toUpperCase(int cp) { return Character.toUpperCase(cp); }
    public static int toTitleCase(int cp) { return Character.toTitleCase(cp); }
    public static String toLowerCase(String s) { return s.toLowerCase(Locale.ROOT); }
    public static String toUpperCase(String s) { return s.toUpperCase(Locale.ROOT); }
    public static String toLowerCase(Locale l, String s) { return s.toLowerCase(l); }
    public static String toUpperCase(Locale l, String s) { return s.toUpperCase(l); }
    public static String toLowerCase(ULocale l, String s) { return s.toLowerCase(l.toLocale()); }
    public static String toUpperCase(ULocale l, String s) { return s.toUpperCase(l.toLocale()); }
    public static String toString(int cp) { return new String(Character.toChars(cp)); }
    public static int charCount(int cp) { return Character.charCount(cp); }
    public static int codePointAt(CharSequence s, int i) { return Character.codePointAt(s, i); }
    public static int codePointAt(char[] a, int i) { return Character.codePointAt(a, i); }
    public static int toCodePoint(char hi, char lo) { return Character.toCodePoint(hi, lo); }
    public static char[] toChars(int cp) { return Character.toChars(cp); }
    public static boolean isHighSurrogate(char c) { return Character.isHighSurrogate(c); }
    public static boolean isLowSurrogate(char c) { return Character.isLowSurrogate(c); }
    public static boolean isMirrored(int cp) { return Character.isMirrored(cp); }
    public static byte getDirectionality(int cp) { return Character.getDirectionality(cp); }
    /** jbr [compat API 24]: simple case folding approximated as lower(upper(c)); defaultMapping/options ignored (no Turkic folding). */
    public static int foldCase(int cp, boolean defaultMapping) { return Character.toLowerCase(Character.toUpperCase(cp)); }
    public static int foldCase(int cp, int options) { return Character.toLowerCase(Character.toUpperCase(cp)); }
    public static String foldCase(String s, boolean defaultMapping) { return s.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT); }
    public static String foldCase(String s, int options) { return s.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT); }
    /** jbr [compat API 24]: only the ICU properties java.lang.Character can answer (UProperty ids: ALPHABETIC 0, HEX_DIGIT 13, LOWERCASE 22, UPPERCASE 30, WHITE_SPACE 31); others are false. */
    public static boolean hasBinaryProperty(int cp, int property) {
        switch (property) {
            case 0: return Character.isLetter(cp);
            case 13: return Character.digit(cp, 16) >= 0;
            case 22: return Character.isLowerCase(cp);
            case 30: return Character.isUpperCase(cp);
            case 31: return Character.isWhitespace(cp) || Character.isSpaceChar(cp);
            default: return false;
        }
    }
}
