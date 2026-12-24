/* jbr [compat API 24]: unchecked wrapper for IOException. */
package android.icu.util;

public class ICUUncheckedIOException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public ICUUncheckedIOException() { }
    public ICUUncheckedIOException(String message) { super(message); }
    public ICUUncheckedIOException(Throwable cause) { super(cause); }
    public ICUUncheckedIOException(String message, Throwable cause) { super(message, cause); }
}
