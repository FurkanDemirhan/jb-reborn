package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.graphics.SurfaceTexture;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.view.Surface;
import java.io.File;
import java.nio.ByteBuffer;

/** AC189: a small H.264 video whose decoder asks for other output buffers. The files come from scripts/cycle/media-check.sh. */
public class VideoReconfigTests {
    private static int decode(String path) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        ex.setDataSource(path);
        MediaFormat format = null;
        for (int i = 0; i < ex.getTrackCount() && format == null; i++) {
            MediaFormat f = ex.getTrackFormat(i);
            if (f.getString(MediaFormat.KEY_MIME).startsWith("video/")) {
                ex.selectTrack(i);
                format = f;
            }
        }
        SurfaceTexture texture = new SurfaceTexture(1);
        Surface surface = new Surface(texture);
        MediaCodec codec = MediaCodec.createDecoderByType("video/avc");
        int frames = 0;
        try {
            codec.configure(format, surface, null, 0);
            codec.start();
            ByteBuffer[] in = codec.getInputBuffers();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean fed = false;
            long end = System.currentTimeMillis() + 20000;
            while (System.currentTimeMillis() < end) {
                int i = fed ? -1 : codec.dequeueInputBuffer(10000);
                if (i >= 0) {
                    int n = ex.readSampleData(in[i], 0);
                    fed = n < 0;
                    codec.queueInputBuffer(i, 0, fed ? 0 : n, fed ? 0 : ex.getSampleTime(),
                            fed ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                    if (!fed) ex.advance();
                }
                int o = codec.dequeueOutputBuffer(info, 10000);
                if (o >= 0) {
                    if (info.size > 0) frames++;
                    codec.releaseOutputBuffer(o, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            codec.stop();
        } finally {
            codec.release();
            surface.release();
            ex.release();
        }
        return frames;
    }

    public void testSmallVideosDecodeToASurface() throws Exception {
        String[] names = { "plain_bl.mp4", "frag_bl.mp4", "plain.mp4", "frag.mp4" };
        for (String name : names) {
            String path = "/data/local/tmp/media/" + name;
            if (!new File(path).exists()) continue;
            int frames = decode(path);
            assertTrue(name + " frames: " + frames, frames > 10);
        }
    }
}
