package com.jbr.selftest;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import java.nio.ByteBuffer;

/** Decoding speed without display. usage: app_process /system/bin com.jbr.selftest.VideoBench FILE... */
public class VideoBench {
    public static void main(String[] files) {
        for (String path : files) {
            try {
                MediaExtractor ex = new MediaExtractor();
                ex.setDataSource(path);
                MediaFormat f = ex.getTrackFormat(0);
                ex.selectTrack(0);
                MediaCodec codec = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));
                codec.configure(f, null, null, 0);
                codec.start();
                ByteBuffer[] in = codec.getInputBuffers();
                MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
                boolean fed = false;
                int frames = 0;
                long start = System.nanoTime(), limit = start + 60000000000L;
                while (System.nanoTime() < limit) {
                    int i = fed ? -1 : codec.dequeueInputBuffer(0);
                    if (i >= 0) {
                        int n = ex.readSampleData(in[i], 0);
                        fed = n < 0;
                        codec.queueInputBuffer(i, 0, fed ? 0 : n, fed ? 0 : ex.getSampleTime(), fed ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                        ex.advance();
                    }
                    int o = codec.dequeueOutputBuffer(info, 5000);
                    if (o >= 0) {
                        if (info.size > 0) frames++;
                        codec.releaseOutputBuffer(o, false);
                        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                    }
                }
                double s = (System.nanoTime() - start) / 1e9;
                System.out.println(path + ": " + frames + " frames, " + Math.round(frames / s) + " per second");
                codec.release();
                ex.release();
            } catch (Throwable t) {
                System.out.println(path + ": " + t);
            }
        }
        System.exit(0);
    }
}
