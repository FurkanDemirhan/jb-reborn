/* jbr [compat API 24]: mutable text for Transliterator. */
package android.icu.text;

public interface Replaceable {
    int length();
    char charAt(int offset);
    int char32At(int offset);
    void getChars(int srcStart, int srcLimit, char[] dst, int dstStart);
    void replace(int start, int limit, String text);
    void replace(int start, int limit, char[] chars, int charsStart, int charsLen);
    void copy(int start, int limit, int dest);
    boolean hasMetaData();
}
