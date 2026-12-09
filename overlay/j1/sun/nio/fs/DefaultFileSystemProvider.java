/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package sun.nio.fs;

import java.nio.file.spi.FileSystemProvider;

/** jbr [J1c]: FileSystems.getDefault() -> JbrFileSystemProvider (java.io.File based; no libopenjdk on 4.2). */
public class DefaultFileSystemProvider {
    private DefaultFileSystemProvider() { }
    public static FileSystemProvider create() { return new JbrFileSystemProvider(); }
}
