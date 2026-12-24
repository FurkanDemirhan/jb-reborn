/* jbr [compat API 24]: thrown by ULocale.Builder. */
package android.icu.util;

public class IllformedLocaleException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private int mErrorIndex = -1;
    public IllformedLocaleException() { }
    public IllformedLocaleException(String message) { super(message); }
    public IllformedLocaleException(String message, int errorIndex) {
        super(message + (errorIndex < 0 ? "" : " [at index " + errorIndex + "]"));
        mErrorIndex = errorIndex;
    }
    public int getErrorIndex() { return mErrorIndex; }
}
