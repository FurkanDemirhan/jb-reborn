package com.jbr.featurecheck;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaMetadata;
import android.media.MediaMuxer;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class CheckActivity extends Activity {
    private static final String TAG = "JbrCheck";
    private static final int W = 240, H = 400;
    private final Handler mHandler = new Handler();
    private ImageReader mReader;
    private MediaProjection mProjection;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        View view = new View(this);
        view.setBackgroundColor(Color.RED);
        setContentView(view);
        String what = getIntent().getStringExtra("do");
        if ("capture".equals(what)) {
            startActivityForResult(((MediaProjectionManager) getSystemService("media_projection"))
                    .createScreenCaptureIntent(), 1);
        } else if ("speed".equals(what)) {
            speed(getIntent().getStringExtra("file"), 1f);
        } else if ("encode".equals(what)) {
            new Thread() {
                public void run() {
                    encode();
                }
            }.start();
        } else if ("notify".equals(what)) {    // turn the screen off within 10 s
            mHandler.postDelayed(new Runnable() {
                public void run() {
                    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1,
                            new Notification.Builder(CheckActivity.this).setSmallIcon(android.R.drawable.stat_notify_chat)
                                    .setContentTitle("JBR test").setDefaults(Notification.DEFAULT_SOUND).getNotification());
                    Log.i(TAG, "notify: posted");
                }
            }, 10000);
        } else if ("music".equals(what)) {
            music();
        } else if ("pin".equals(what)) {
            mHandler.postDelayed(new Runnable() {
                public void run() {
                    startLockTask();
                    Log.i(TAG, "pin: startLockTask called");
                }
            }, 1000);
        }
    }

    // a player without sound: position 60 s of 180 s, logs what the lock screen asks for
    private void music() {
        ((AudioManager) getSystemService(AUDIO_SERVICE)).requestAudioFocus(null, AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN);
        final MediaSession session = new MediaSession(this, TAG);
        session.setCallback(new MediaSession.Callback() {
            @Override
            public void onSeekTo(long position) {
                Log.i(TAG, "music: seekTo " + position);
                play(session, position);
            }
        });
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "JBR test")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 180000).build());
        session.setMediaButtonReceiver(PendingIntent.getBroadcast(this, 0,
                new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(getPackageName()), 0));    // no receiver, no lock screen controls
        session.setActive(true);
        play(session, 60000);
    }

    private static void play(MediaSession session, long position) {
        session.setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, position, 1f)
                .setActions(PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_PLAY_PAUSE).build());
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        Log.i(TAG, "capture: result " + result + " data " + (data != null));
        if (result != RESULT_OK) return;
        mProjection = ((MediaProjectionManager) getSystemService("media_projection")).getMediaProjection(result, data);
        mReader = ImageReader.newInstance(W, H, PixelFormat.RGBA_8888, 2);
        mProjection.createVirtualDisplay("check", W, H, 160, 0, mReader.getSurface(), null, null);
        report("capture: normal window (want red)", 3000);
        mHandler.postDelayed(new Runnable() {
            public void run() {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
        }, 4000);
        report("capture: secure window (want no red)", 8000);
        mHandler.postDelayed(new Runnable() {
            public void run() {
                mProjection.stop();
                Log.i(TAG, "capture: stopped");
            }
        }, 9000);
    }

    private void report(final String label, long delay) {
        mHandler.postDelayed(new Runnable() {
            public void run() {
                Image image = mReader.acquireLatestImage();
                if (image == null) {
                    Log.i(TAG, label + ": no image");
                    return;
                }
                Image.Plane plane = image.getPlanes()[0];
                ByteBuffer pixels = plane.getBuffer();
                int at = H / 2 * plane.getRowStride() + W / 2 * plane.getPixelStride();
                Log.i(TAG, label + ": centre rgb " + (pixels.get(at) & 255) + "," + (pixels.get(at + 1) & 255) + ","
                        + (pixels.get(at + 2) & 255));
                image.close();
            }
        }, delay);
    }

    private void speed(final String file, final float speed) {
        try {
            final MediaPlayer player = new MediaPlayer();
            player.setDataSource(file);
            player.prepare();
            if (speed != 1f) player.setPlaybackParams(new PlaybackParams().setSpeed(speed).setPitch(1f));
            player.start();
            mHandler.postDelayed(new Runnable() {
                public void run() {
                    final int from = player.getCurrentPosition();
                    final long at = SystemClock.elapsedRealtime();
                    mHandler.postDelayed(new Runnable() {
                        public void run() {
                            float got = (player.getCurrentPosition() - from) / (float) (SystemClock.elapsedRealtime() - at);
                            Log.i(TAG, "speed: asked " + speed + " measured " + got);
                            player.release();
                            if (speed == 1f) speed(file, 1.5f);
                            else if (speed == 1.5f) speed(file, 0.5f);
                        }
                    }, 10000);
                }
            }, 1500);
        } catch (Exception e) {
            Log.e(TAG, "speed: failed", e);
        }
    }

    /** 5 s of a 440 Hz tone through the AAC encoder into tone.m4a, the way recorder apps do it (API 18). */
    private void encode() {
        final int rate = 44100;
        String path = getFilesDir() + "/tone.m4a";
        try {
            MediaFormat format = MediaFormat.createAudioFormat("audio/mp4a-latm", rate, 1);
            format.setInteger(MediaFormat.KEY_AAC_PROFILE, 2);
            format.setInteger(MediaFormat.KEY_BIT_RATE, 64000);
            MediaCodec codec = MediaCodec.createEncoderByType("audio/mp4a-latm");
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            codec.start();
            MediaMuxer muxer = new MediaMuxer(path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int track = -1, formats = 0, at = 0;
            boolean fed = false;
            while (true) {
                int in = fed ? -1 : codec.dequeueInputBuffer(10000);
                if (in >= 0) {
                    ByteBuffer buffer = codec.getInputBuffers()[in];
                    buffer.clear();
                    buffer.order(ByteOrder.nativeOrder());
                    long time = at * 1000000L / rate;
                    int size = 0;
                    for (; size + 2 <= buffer.capacity() && at < 5 * rate; at++, size += 2) {
                        buffer.putShort((short) (12000 * Math.sin(2 * Math.PI * 440 * at / rate)));
                    }
                    fed = at >= 5 * rate;
                    codec.queueInputBuffer(in, 0, size, time, fed ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                }
                int out = codec.dequeueOutputBuffer(info, 10000);
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    formats++;
                    track = muxer.addTrack(codec.getOutputFormat());
                    muxer.start();
                } else if (out >= 0) {
                    if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                        muxer.writeSampleData(track, codec.getOutputBuffers()[out], info);
                    }
                    codec.releaseOutputBuffer(out, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            muxer.stop();
            muxer.release();
            codec.stop();
            codec.release();
            Log.i(TAG, "encode: format events " + formats + " (want 1), wrote " + path);
        } catch (Exception e) {
            Log.e(TAG, "encode: failed", e);
        }
    }
}
