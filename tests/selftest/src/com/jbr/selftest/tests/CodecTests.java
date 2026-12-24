package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.graphics.SurfaceTexture;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.view.Surface;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;

/**
 * AC191: the VP9 and HEVC decoders and the Opus encoder. The files come from mkmedia.py
 * (artifacts/stage-sVID-tests): adb push OUT/media/. /data/local/tmp/media/
 */
public class CodecTests {
    private static final String DIR = "/data/local/tmp/media/";
    private static final String[] GOOD = { "vp9.webm", "vp9.mp4", "hevc.mp4", "hevc.mkv", "hevc_frag.mp4" };

    /** Decodes the video track; with no surface each picture is appended as "WxH crc32" (visible part). */
    private static List<String> decode(String path, Surface surface) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        List<String> pictures = new ArrayList<String>();
        try {
            ex.setDataSource(path);
            MediaFormat format = null;
            for (int i = 0; i < ex.getTrackCount() && format == null; i++) {
                MediaFormat f = ex.getTrackFormat(i);
                if (f.getString(MediaFormat.KEY_MIME).startsWith("video/")) {
                    ex.selectTrack(i);
                    format = f;
                }
            }
            if (format == null) return pictures;
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format, surface, null, 0);
            codec.start();
            ByteBuffer[] in = codec.getInputBuffers();
            ByteBuffer[] out = codec.getOutputBuffers();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            MediaFormat output = null;
            boolean fed = false;
            long end = System.currentTimeMillis() + 30000;
            while (System.currentTimeMillis() < end) {
                int i = fed ? -1 : codec.dequeueInputBuffer(10000);
                if (i >= 0) {
                    in[i].clear();
                    int n = ex.readSampleData(in[i], 0);
                    fed = n < 0;
                    codec.queueInputBuffer(i, 0, fed ? 0 : n, fed ? 0 : ex.getSampleTime(),
                            fed ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                    if (!fed) ex.advance();
                }
                int o = codec.dequeueOutputBuffer(info, 10000);
                if (o == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
                    out = codec.getOutputBuffers();
                } else if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    output = codec.getOutputFormat();
                } else if (o >= 0) {
                    if (info.size > 0) pictures.add(surface != null ? "" : picture(out[o], info, output));
                    codec.releaseOutputBuffer(o, surface != null);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            codec.stop();
        } finally {
            if (codec != null) codec.release();
            ex.release();
        }
        return pictures;
    }

    private static String picture(ByteBuffer buffer, MediaCodec.BufferInfo info, MediaFormat f) {
        int stride = f.getInteger("stride");
        int slice = f.getInteger("slice-height");
        int w = f.containsKey("crop-right") ? f.getInteger("crop-right") - f.getInteger("crop-left") + 1
                : f.getInteger(MediaFormat.KEY_WIDTH);
        int h = f.containsKey("crop-bottom") ? f.getInteger("crop-bottom") - f.getInteger("crop-top") + 1
                : f.getInteger(MediaFormat.KEY_HEIGHT);
        byte[] data = new byte[info.size];
        ByteBuffer source = buffer.duplicate();
        source.limit(info.offset + info.size);
        source.position(info.offset);
        source.get(data);
        CRC32 crc = new CRC32();
        for (int y = 0; y < h; y++) crc.update(data, y * stride, w);
        for (int plane = 0; plane < 2; plane++) {
            int start = stride * slice + plane * (stride / 2) * (slice / 2);
            for (int y = 0; y < (h + 1) / 2; y++) crc.update(data, start + y * (stride / 2), (w + 1) / 2);
        }
        return String.format("%dx%d %08x", w, h, crc.getValue());
    }

    private static boolean missing(String name) {
        return !new File(DIR + name).exists();
    }

    public void testVp9AndHevcPicturesEqualFfmpeg() throws Exception {
        for (String name : GOOD) {
            if (missing(name) || missing(name + ".crc")) continue;
            List<String> expected = new ArrayList<String>();
            BufferedReader r = new BufferedReader(new FileReader(DIR + name + ".crc"));
            for (String line = r.readLine(); line != null; line = r.readLine()) expected.add(line);
            r.close();
            assertEquals(name, expected.toString(), decode(DIR + name, null).toString());
        }
    }

    public void testVp9AndHevcDecodeToASurface() throws Exception {
        for (String name : GOOD) {
            if (missing(name)) continue;
            SurfaceTexture texture = new SurfaceTexture(1);
            Surface surface = new Surface(texture);
            try {
                int frames = decode(DIR + name, surface).size();
                assertTrue(name + " frames: " + frames, frames > 25);
            } finally {
                surface.release();
                texture.release();
            }
        }
    }

    /** Refused and damaged files may fail in any way, but the media server must live. */
    public void testBadVideosDoNotBreakTheDecoders() throws Exception {
        String[] bad = { "vp9_444.webm", "vp9_huge.webm", "hevc_10bit.mp4", "hevc_huge.mp4", "vp9_cut.webm",
                "vp9_flip.webm", "vp9_cut.mp4", "vp9_flip.mp4", "hevc_cut.mp4", "hevc_flip.mp4", "hevc_cut.mkv",
                "hevc_flip.mkv", "hevc_badcsd.mp4" };
        for (String name : bad) {
            if (missing(name)) continue;
            try {
                decode(DIR + name, null);
            } catch (Exception expected) {
                // setDataSource, configure or dequeue may throw
            }
        }
        for (String name : GOOD) {
            if (!missing(name)) assertEquals(name + " afterwards", 30, decode(DIR + name, null).size());
        }
    }

    public void testOpusEncoderAndBack() throws Exception {
        List<byte[]> packets = new ArrayList<byte[]>();
        byte[] csd = null;
        MediaCodec encoder = MediaCodec.createEncoderByType("audio/opus");
        try {
            MediaFormat format = MediaFormat.createAudioFormat("audio/opus", 48000, 1);
            format.setInteger(MediaFormat.KEY_BIT_RATE, 64000);
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            encoder.start();
            ByteBuffer[] in = encoder.getInputBuffers();
            ByteBuffer[] out = encoder.getOutputBuffers();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int sent = 0;
            boolean fed = false;
            long end = System.currentTimeMillis() + 20000;
            while (System.currentTimeMillis() < end) {
                int i = fed ? -1 : encoder.dequeueInputBuffer(10000);
                if (i >= 0) {
                    in[i].clear();
                    int samples = Math.min(1000, 48000 - sent);
                    ByteBuffer pcm = in[i].order(ByteOrder.nativeOrder());
                    for (int k = 0; k < samples; k++) {
                        pcm.putShort((short) (8000 * Math.sin(2 * Math.PI * 440 * (sent + k) / 48000)));
                    }
                    long time = sent * 1000000L / 48000;
                    sent += samples;
                    fed = sent == 48000;
                    encoder.queueInputBuffer(i, 0, samples * 2, time, fed ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                }
                int o = encoder.dequeueOutputBuffer(info, 10000);
                if (o == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
                    out = encoder.getOutputBuffers();
                } else if (o >= 0) {
                    byte[] data = new byte[info.size];
                    ByteBuffer source = out[o].duplicate();
                    source.limit(info.offset + info.size);
                    source.position(info.offset);
                    source.get(data);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) csd = data;
                    else if (info.size > 0) packets.add(data);
                    encoder.releaseOutputBuffer(o, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            encoder.stop();
        } finally {
            encoder.release();
        }
        assertEquals("config", "OpusHead", new String(csd, 0, 8, "US-ASCII"));
        assertTrue("packets: " + packets.size(), packets.size() >= 50 && packets.size() <= 51);

        MediaCodec decoder = MediaCodec.createDecoderByType("audio/opus");
        int bytes = 0;
        try {
            MediaFormat format = MediaFormat.createAudioFormat("audio/opus", 48000, 1);
            format.setByteBuffer("csd-0", ByteBuffer.wrap(csd));
            decoder.configure(format, null, null, 0);
            decoder.start();
            ByteBuffer[] in = decoder.getInputBuffers();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int next = 0;
            long end = System.currentTimeMillis() + 20000;
            while (System.currentTimeMillis() < end) {
                int i = next > packets.size() ? -1 : decoder.dequeueInputBuffer(10000);
                if (i >= 0) {
                    in[i].clear();
                    boolean last = next == packets.size();
                    int n = last ? 0 : packets.get(next).length;
                    if (!last) in[i].put(packets.get(next));
                    decoder.queueInputBuffer(i, 0, n, next * 20000L, last ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                    next++;
                }
                int o = decoder.dequeueOutputBuffer(info, 10000);
                if (o >= 0) {
                    bytes += info.size;
                    decoder.releaseOutputBuffer(o, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            decoder.stop();
        } finally {
            decoder.release();
        }
        assertTrue("decoded bytes: " + bytes, bytes >= 48000 * 2 && bytes < 50000 * 2);
    }

    /** Players must keep the hardware's H.264 for what a software decoder is too slow for. */
    public void testSoftwareVideoPromisesLess() {
        for (int i = 0; i < android.media.MediaCodecList.getCodecCount(); i++) {
            android.media.MediaCodecInfo c = android.media.MediaCodecList.getCodecInfoAt(i);
            if (!c.getName().equals("OMX.google.vp9.decoder")) continue;
            android.media.MediaCodecInfo.VideoCapabilities v =
                    c.getCapabilitiesForType("video/x-vnd.on2.vp9").getVideoCapabilities();
            assertTrue("480p", v.areSizeAndRateSupported(854, 480, 30));
            assertFalse("480p60", v.areSizeAndRateSupported(854, 480, 60));
            assertFalse("720p", v.isSizeSupported(1280, 720));
            return;
        }
        fail("no VP9 decoder");
    }
}
