/* jbr [C85]: hand-written (replaces the generated stub). Licensed under the Apache License, Version 2.0. */

package android.system;

import java.io.IOException;
import java.net.SocketException;

/** @hide */
public final class ErrnoException extends Exception {
    private final String functionName;
    public final int errno;

    public ErrnoException(String functionName, int errno) {
        this.functionName = functionName;
        this.errno = errno;
    }

    public ErrnoException(String functionName, int errno, Throwable cause) {
        super(cause);
        this.functionName = functionName;
        this.errno = errno;
    }

    @Override public String getMessage() {
        String errnoName = libcore.io.OsConstants.errnoName(errno);
        if (errnoName == null) errnoName = "errno " + errno;
        return functionName + " failed: " + errnoName + " (" + libcore.io.Libcore.os.strerror(errno) + ")";
    }

    public IOException rethrowAsIOException() throws IOException {
        IOException e = new IOException(getMessage());
        e.initCause(this);
        throw e;
    }

    public SocketException rethrowAsSocketException() throws SocketException {
        throw new SocketException(getMessage(), this);
    }
}
