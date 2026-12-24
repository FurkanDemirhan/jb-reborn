/*
 * Copyright (C) 2012 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */


package android.media;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * For supplying media data to the framework. Implement this if your app has
 * special requirements for the way media data is obtained.
 *
 * <p class="note">Methods of this interface may be called on multiple different
 * threads. There will be a thread synchronization point between each call to ensure that
 * modifications to the state of your MediaDataSource are visible to future calls. This means
 * you don't need to do your own synchronization unless you're modifying the
 * MediaDataSource from another thread while it's being used by the framework.</p>
 */
/** @hide */
public abstract class MediaDataSource implements Closeable {
    /**
     * Called to request data from the given position.
     *
     * Implementations should fill {@code buffer} with up to {@code size}
     * bytes of data, and return the number of valid bytes in the buffer.
     *
     * Return {@code 0} if size is zero (thus no bytes are read).
     *
     * Return {@code -1} to indicate that end of stream is reached.
     *
     * @param position the position in the data source to read from.
     * @param buffer the buffer to read the data into.
     * @param offset the offset within buffer to read the data into.
     * @param size the number of bytes to read.
     * @throws IOException on fatal errors.
     * @return the number of bytes read, or -1 if end of stream is reached.
     */
    public abstract int readAt(long position, byte[] buffer, int offset, int size)
            throws IOException;

    /**
     * Called to get the size of the data source.
     *
     * @throws IOException on fatal errors
     * @return the size of data source in bytes, or -1 if the size is unknown.
     */
    public abstract long getSize() throws IOException;

    /**
     * jbr [compat API 23]: the 4.2.2 media server cannot call back into the app, so the source is copied once into an
     * temporary file that is removed once the player has opened it. shortcut: everything is read before playback starts and sources over 256 MB are
     * refused; streaming needs a native IDataSource bridge.
     * @hide
     */
    static FileInputStream jbrSpool(MediaDataSource source) throws IOException {
        if (source == null) {
            throw new IllegalArgumentException("dataSource is null");
        }
        final File file = File.createTempFile("mds", null);
        boolean done = false;
        try {
            FileOutputStream out = new FileOutputStream(file);
            try {
                byte[] buffer = new byte[65536];
                long size = source.getSize();
                long position = 0;
                int empty = 0;
                while (size < 0 || position < size) {
                    int n = source.readAt(position, buffer, 0,
                            size < 0 ? buffer.length : (int) Math.min(buffer.length, size - position));
                    if (n < 0 || (n == 0 && ++empty > 100)) {
                        break;
                    }
                    out.write(buffer, 0, n);
                    position += n;
                    if (position > 256L << 20) {
                        throw new IOException("MediaDataSource is too large to copy");
                    }
                }
            } finally {
                out.close();
            }
            // deleted on close(), not now: mediaserver's fstat of an already unlinked file fails with ENOENT on this phone
            FileInputStream in = new FileInputStream(file) {
                @Override
                public void close() throws IOException {
                    try { super.close(); } finally { file.delete(); }
                }
            };
            done = true;
            return in;
        } finally {
            if (!done) file.delete();
        }
    }
}
