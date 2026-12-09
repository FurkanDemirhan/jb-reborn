/*
 * Copyright 2013 The Android Open Source Project
 * Copyright 2026 JB-Reborn Project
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

package com.android.commands.screenrecord;

import android.graphics.Rect;
import android.hardware.display.DisplayManagerGlobal;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.os.IBinder;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.Surface;
import android.view.SurfaceControl;

import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * jbr [C101]: /system/bin/screenrecord backed by C82/C100 MediaCodec.createInputSurface(),
 * SurfaceControl display mirroring, and C101 MediaMuxer (MPEG4Writer).
 */
public final class ScreenRecord {
    private static final int DEFAULT_BIT_RATE = 4000000;
    private static final int MIN_BIT_RATE = 100000;
    private static final int MAX_BIT_RATE = 100000000;
    private static final int DEFAULT_TIME_LIMIT_SEC = 180;
    private static final int COLOR_FormatSurface = 0x7F000789;
    private static final String MIME_TYPE = "video/avc";

    private static volatile boolean sStopRequested = false;

    private static void usage() {
        System.err.println(
                "Usage: screenrecord [options] <filename>\n\n"
                + "Records the device's display to a .mp4 file.\n\n"
                + "Options:\n"
                + "--size WIDTHxHEIGHT\n"
                + "    Set the video size, e.g. \"480x800\". Default is the device's main display.\n"
                + "--bit-rate RATE\n"
                + "    Set the video bit rate, in bits per second. Default " + DEFAULT_BIT_RATE + ".\n"
                + "--time-limit TIME\n"
                + "    Set the maximum recording time, in seconds. Default / maximum is " + DEFAULT_TIME_LIMIT_SEC + ".\n"
                + "--rotate\n"
                + "    Rotate the output 90 degrees.\n"
                + "--verbose\n"
                + "    Display interesting information on stdout.\n"
                + "--help\n"
                + "    Show this message.\n");
    }

    private static int align16(int v) {
        return Math.max(16, (v + 8) & ~15);
    }

    private static void startStopWatcher() {
        Thread t = new Thread("screenrecord-ctrl") {
            @Override
            public void run() {
                try {
                    while (System.in.read() >= 0) {
                        sStopRequested = true;
                        break;
                    }
                    sStopRequested = true;
                } catch (IOException ignored) {
                    sStopRequested = true;
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    private static int startMuxer(MediaCodec encoder, MediaMuxer muxer, int videoW, int videoH, byte[] csdCache, boolean verbose) {
        MediaFormat outFmt = null;
        try {
            outFmt = encoder.getOutputFormat();
        } catch (IllegalStateException ignored) {
            // 4.2.2 encoders that emit BUFFER_FLAG_CODEC_CONFIG without INFO_OUTPUT_FORMAT_CHANGED lack mOutputFormat natively.
        }
        if (outFmt == null) {
            outFmt = MediaFormat.createVideoFormat(MIME_TYPE, videoW, videoH);
        } else {
            if (!outFmt.containsKey(MediaFormat.KEY_MIME)) outFmt.setString(MediaFormat.KEY_MIME, MIME_TYPE);
            if (!outFmt.containsKey(MediaFormat.KEY_WIDTH)) outFmt.setInteger(MediaFormat.KEY_WIDTH, videoW);
            if (!outFmt.containsKey(MediaFormat.KEY_HEIGHT)) outFmt.setInteger(MediaFormat.KEY_HEIGHT, videoH);
        }
        if (csdCache != null && !outFmt.containsKey("csd-0")) {
            outFmt.setByteBuffer("csd-0", ByteBuffer.wrap(csdCache));
        }
        int trackIndex = muxer.addTrack(outFmt);
        muxer.start();
        if (verbose) {
            System.out.println("Muxer started (" + outFmt + ")");
        }
        return trackIndex;
    }

    public static void main(String[] args) {
        boolean verbose = false;
        boolean rotate = false;
        boolean sizeSpecified = false;
        int reqWidth = 0;
        int reqHeight = 0;
        int bitRate = DEFAULT_BIT_RATE;
        int timeLimitSec = DEFAULT_TIME_LIMIT_SEC;
        String fileName = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--help".equals(arg) || "-h".equals(arg)) {
                usage();
                System.exit(0);
            } else if ("--verbose".equals(arg)) {
                verbose = true;
            } else if ("--rotate".equals(arg)) {
                rotate = true;
            } else if ("--size".equals(arg)) {
                if (i + 1 >= args.length) {
                    System.err.println("Missing value for --size");
                    System.exit(2);
                }
                String[] parts = args[++i].split("x");
                if (parts.length != 2) {
                    System.err.println("Invalid size '" + args[i] + "', must be WIDTHxHEIGHT");
                    System.exit(2);
                }
                try {
                    reqWidth = Integer.parseInt(parts[0]);
                    reqHeight = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    System.err.println("Invalid size '" + args[i] + "'");
                    System.exit(2);
                }
                if (reqWidth <= 0 || reqHeight <= 0) {
                    System.err.println("Invalid size " + reqWidth + "x" + reqHeight);
                    System.exit(2);
                }
                sizeSpecified = true;
            } else if ("--bit-rate".equals(arg)) {
                if (i + 1 >= args.length) {
                    System.err.println("Missing value for --bit-rate");
                    System.exit(2);
                }
                try {
                    bitRate = Integer.parseInt(args[++i]);
                } catch (NumberFormatException e) {
                    System.err.println("Invalid bit-rate '" + args[i] + "'");
                    System.exit(2);
                }
                if (bitRate < MIN_BIT_RATE || bitRate > MAX_BIT_RATE) {
                    System.err.println("Bit rate " + bitRate + "bps outside [" + MIN_BIT_RATE + "," + MAX_BIT_RATE + "]");
                    System.exit(2);
                }
            } else if ("--time-limit".equals(arg)) {
                if (i + 1 >= args.length) {
                    System.err.println("Missing value for --time-limit");
                    System.exit(2);
                }
                try {
                    timeLimitSec = Integer.parseInt(args[++i]);
                } catch (NumberFormatException e) {
                    System.err.println("Invalid time-limit '" + args[i] + "'");
                    System.exit(2);
                }
                if (timeLimitSec <= 0 || timeLimitSec > DEFAULT_TIME_LIMIT_SEC) {
                    System.err.println("Time limit " + timeLimitSec + "s outside [1," + DEFAULT_TIME_LIMIT_SEC + "]");
                    System.exit(2);
                }
            } else if (arg.startsWith("-")) {
                System.err.println("Unknown option: " + arg);
                usage();
                System.exit(2);
            } else {
                if (fileName != null) {
                    System.err.println("Multiple output files specified");
                    System.exit(2);
                }
                fileName = arg;
            }
        }

        if (fileName == null) {
            System.err.println("Must specify output file (see --help).");
            System.exit(2);
        }

        startStopWatcher();

        int exitCode = 0;
        MediaCodec encoder = null;
        MediaMuxer muxer = null;
        Surface inputSurface = null;
        IBinder display = null;

        try {
            DisplayInfo di = DisplayManagerGlobal.getInstance().getDisplayInfo(Display.DEFAULT_DISPLAY);
            if (di == null) {
                throw new RuntimeException("Unable to query default display info");
            }
            int dispW = di.logicalWidth;
            int dispH = di.logicalHeight;
            int videoW = sizeSpecified ? align16(reqWidth) : align16(dispW);
            int videoH = sizeSpecified ? align16(reqHeight) : align16(dispH);
            if (rotate) {
                int tmp = videoW;
                videoW = videoH;
                videoH = tmp;
            }

            if (verbose) {
                System.out.println("Main display is " + dispW + "x" + dispH + " @60.0fps (orientation=" + di.rotation + ")");
                System.out.println("Configuring recorder for " + videoW + "x" + videoH + " " + MIME_TYPE
                        + " at " + (bitRate / 1000000.0f) + "Mbps");
            }

            MediaFormat format = MediaFormat.createVideoFormat(MIME_TYPE, videoW, videoH);
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, COLOR_FormatSurface);
            format.setInteger(MediaFormat.KEY_BIT_RATE, bitRate);
            format.setInteger(MediaFormat.KEY_FRAME_RATE, 30);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
            format.setLong("repeat-previous-frame-after", 100000L);

            encoder = MediaCodec.createEncoderByType(MIME_TYPE);
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            inputSurface = encoder.createInputSurface();
            encoder.start();

            display = SurfaceControl.createDisplay("screenrecord", false);
            Rect layerStackRect = new Rect(0, 0, dispW, dispH);
            // Letterbox/pillarbox aspect-preserving rect inside (videoW, videoH).
            int srcW = rotate ? dispH : dispW;
            int srcH = rotate ? dispW : dispH;
            int outW, outH;
            if (videoH * srcW > videoW * srcH) {
                outW = videoW;
                outH = (srcH * videoW) / srcW;
            } else {
                outW = (srcW * videoH) / srcH;
                outH = videoH;
            }
            int offX = (videoW - outW) / 2;
            int offY = (videoH - outH) / 2;
            Rect displayRect = new Rect(offX, offY, offX + outW, offY + outH);

            SurfaceControl.openTransaction();
            try {
                SurfaceControl.setDisplaySurface(display, inputSurface);
                SurfaceControl.setDisplayProjection(display, rotate ? Surface.ROTATION_90 : Surface.ROTATION_0,
                        layerStackRect, displayRect);
                SurfaceControl.setDisplayLayerStack(display, di.layerStack);
            } finally {
                SurfaceControl.closeTransaction();
            }

            muxer = new MediaMuxer(fileName, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int trackIndex = -1;
            boolean muxerStarted = false;
            boolean eosSent = false;
            long deadlineNs = System.nanoTime() + (long) timeLimitSec * 1000000000L;
            byte[] csdCache = null;

            while (true) {
                if (!eosSent && (sStopRequested || System.nanoTime() >= deadlineNs)) {
                    if (verbose) {
                        System.out.println("Stopping encoder...");
                    }
                    encoder.signalEndOfInputStream();
                    eosSent = true;
                }

                int outIdx = encoder.dequeueOutputBuffer(info, 50000);
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    continue;
                } else if (outIdx == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
                    continue;
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        trackIndex = startMuxer(encoder, muxer, videoW, videoH, csdCache, verbose);
                        muxerStarted = true;
                    }
                } else if (outIdx >= 0) {
                    ByteBuffer encoded = encoder.getOutputBuffer(outIdx);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        if (!muxerStarted && info.size > 0) {
                            csdCache = new byte[info.size];
                            encoded.position(info.offset);
                            encoded.limit(info.offset + info.size);
                            encoded.get(csdCache);
                        }
                        info.size = 0;
                    }

                    if (info.size != 0) {
                        if (!muxerStarted) {
                            trackIndex = startMuxer(encoder, muxer, videoW, videoH, csdCache, verbose);
                            muxerStarted = true;
                        }
                        encoded.position(info.offset);
                        encoded.limit(info.offset + info.size);
                        muxer.writeSampleData(trackIndex, encoded, info);
                    }

                    encoder.releaseOutputBuffer(outIdx, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break;
                    }
                }
            }

            if (verbose) {
                System.out.println("Recording complete: " + fileName);
            }
        } catch (Throwable t) {
            System.err.println("ERROR: " + t);
            t.printStackTrace(System.err);
            exitCode = 1;
        } finally {
            if (display != null) {
                SurfaceControl.destroyDisplay(display);
            }
            if (muxer != null) {
                try { muxer.stop(); } catch (Throwable ignored) { }
                try { muxer.release(); } catch (Throwable ignored) { }
            }
            if (encoder != null) {
                try { encoder.stop(); } catch (Throwable ignored) { }
                try { encoder.release(); } catch (Throwable ignored) { }
            }
            if (inputSurface != null) {
                try { inputSurface.release(); } catch (Throwable ignored) { }
            }
        }

        System.exit(exitCode);
    }
}
