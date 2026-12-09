/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package sun.nio.fs;

import java.nio.file.Path;
import java.nio.file.spi.FileTypeDetector;

/** jbr [J1c]: Files.probeContentType by file name (java.net.URLConnection's MIME table). */
public class DefaultFileTypeDetector {
    private DefaultFileTypeDetector() { }
    public static FileTypeDetector create() {
        return new FileTypeDetector() {
            @Override public String probeContentType(Path path) {
                Path n = path.getFileName();
                return n == null ? null : java.net.URLConnection.guessContentTypeFromName(n.toString());
            }
        };
    }
}
