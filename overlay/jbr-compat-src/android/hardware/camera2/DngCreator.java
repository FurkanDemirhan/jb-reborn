/* Licensed under the Apache License, Version 2.0. */

package android.hardware.camera2;

import android.graphics.Bitmap;
import android.location.Location;
import android.media.Image;
import android.util.Size;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * jbr [compat API 21]: there is no DNG writer on this ROM and no camera here reports the RAW capability, so the
 * constructor fails as Android 10's does for metadata without the RAW tags. Apps only get here after finding RAW support.
 * shortcut: a port to a camera with RAW needs Android 10's libimg_utils writer.
 * @hide
 */
public final class DngCreator implements AutoCloseable {
    public static final int MAX_THUMBNAIL_DIMENSION = 256;

    public DngCreator(CameraCharacteristics characteristics, CaptureResult metadata) {
        if (characteristics == null || metadata == null) throw new IllegalArgumentException("Null argument to DngCreator constructor");
        throw new IllegalArgumentException("Camera metadata has no RAW image tags; DNG is not supported");
    }

    private static IllegalStateException closed() { return new IllegalStateException("DngCreator is not available"); }

    public DngCreator setOrientation(int orientation) { throw closed(); }
    public DngCreator setThumbnail(Bitmap pixels) { throw closed(); }
    public DngCreator setThumbnail(Image pixels) { throw closed(); }
    public DngCreator setLocation(Location location) { throw closed(); }
    public DngCreator setDescription(String description) { throw closed(); }
    public void writeInputStream(OutputStream dngOutput, Size size, InputStream pixels, long offset) throws IOException { throw closed(); }
    public void writeByteBuffer(OutputStream dngOutput, Size size, ByteBuffer pixels, long offset) throws IOException { throw closed(); }
    public void writeImage(OutputStream dngOutput, Image pixels) throws IOException { throw closed(); }
    public void close() { }
}
