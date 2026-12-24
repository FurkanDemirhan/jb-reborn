package com.jbr.fm;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.AudioSystem;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;

/**
 * Plays the radio in the foreground. The chip is used only from the worker thread.
 * The public fields are written there and read by the activity.
 */
public class FmService extends Service {
    static final String ACTION_STOP = "com.jbr.fm.STOP";
    static final int PRESETS = 6;
    private static final int POLL_MS = 200;
    private static final int SETTLE_MS = 60;    // before the signal reading is valid

    volatile boolean playing;
    volatile boolean speaker;
    volatile boolean busy;          // seek or scan
    volatile boolean stereo;
    volatile int frequency;
    volatile int signal;
    volatile int region;
    volatile int sleepMinutes;
    volatile String station = "";
    volatile String radioText = "";
    volatile int message;           // a string id to show once, or 0
    private volatile int mRequest;  // a newer user command cancels seek and scan

    private final IBinder mBinder = new LocalBinder();
    private final Handler mMain = new Handler();
    private Handler mWorker;
    private Runnable mListener;
    private SharedPreferences mPrefs;
    private AudioManager mAudio;
    private PowerManager.WakeLock mWakeLock;
    private final Radio.Rds mRds = new Radio.Rds();
    private final int[] mEvent = new int[6];
    private boolean mPaused;        // a call or an alarm has the audio
    private boolean mDucked;
    private int mMediaForceUse;
    private int mPolls;

    class LocalBinder extends Binder {
        FmService get() {
            return FmService.this;
        }
    }

    @Override
    public void onCreate() {
        HandlerThread thread = new HandlerThread("fm");
        thread.start();
        mWorker = new Handler(thread.getLooper());
        mPrefs = getSharedPreferences("fm", MODE_PRIVATE);
        mAudio = (AudioManager) getSystemService(AUDIO_SERVICE);
        mWakeLock = ((PowerManager) getSystemService(POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "JbrFm");
        region = mPrefs.getInt("region", 0);
        frequency = mPrefs.getInt("freq" + region, Radio.BANDS[region][0]);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stop();
        } else {
            play();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        // still playing only if the system kills the service
        command(new Runnable() {
            public void run() {
                powerOff();
                mWorker.getLooper().quit();
            }
        });
    }

    void setListener(Runnable listener) {
        mListener = listener;
    }

    private void changed() {
        mMain.post(new Runnable() {
            public void run() {
                if (mListener != null) mListener.run();
            }
        });
    }

    private void command(Runnable r) {
        mRequest++;
        mWorker.post(r);
    }

    void play() {
        command(new Runnable() {
            public void run() {
                powerOn();
            }
        });
    }

    void stop() {
        command(new Runnable() {
            public void run() {
                powerOff();
                stopSelf();
            }
        });
    }

    void tune(final int khz) {
        command(new Runnable() {
            public void run() {
                setFrequency(khz);
            }
        });
    }

    void seek(final int dir) {
        command(new Runnable() {
            public void run() {
                if (!playing) return;
                int[] band = Radio.BANDS[region];
                Radio.Meter meter = meter(mRequest);
                busy = true;
                applyAudio();
                int found = Radio.seek(frequency, dir, band, Tuner.seekSignal(), meter);
                busy = false;
                setFrequency(found);
                applyAudio();
            }
        });
    }

    void scan() {
        command(new Runnable() {
            public void run() {
                if (!playing) return;
                int[] band = Radio.BANDS[region];
                int[] khz = new int[(band[1] - band[0]) / band[2] + 1];
                int[] level = new int[khz.length];
                Radio.Meter meter = meter(mRequest);
                boolean done = true;
                int target = frequency;     // the meter changes it
                busy = true;
                applyAudio();
                for (int i = 0; i < khz.length && done; i++) {
                    khz[i] = band[0] + i * band[2];
                    level[i] = meter.signal(khz[i]);
                    done = level[i] >= 0;
                }
                busy = false;
                if (done) {
                    int[] found = Radio.pick(khz, level, Tuner.seekSignal(), PRESETS);
                    if (found.length == 0) {
                        message = R.string.no_stations;
                    } else {
                        for (int i = 0; i < PRESETS; i++) {
                            savePreset(i, i < found.length ? found[i] : 0);
                        }
                        target = found[0];
                    }
                }
                setFrequency(target);
                applyAudio();
            }
        });
    }

    private Radio.Meter meter(final int request) {
        return new Radio.Meter() {
            public int signal(int khz) {
                if (request != mRequest || Tuner.tune(khz) < 0) return -1;
                SystemClock.sleep(SETTLE_MS);
                frequency = khz;
                int s = Tuner.signal();
                changed();
                return s;
            }
        };
    }

    void setSpeaker(final boolean on) {
        command(new Runnable() {
            public void run() {
                speaker = on;
                if (playing && !on && !mAudio.isWiredHeadsetOn()) {
                    message = R.string.need_headset;
                    powerOff();
                    stopSelf();
                } else {
                    applyAudio();
                    changed();
                }
            }
        });
    }

    void setRegion(final int index) {
        command(new Runnable() {
            public void run() {
                if (index == region) return;
                region = index;
                mPrefs.edit().putInt("region", index).apply();
                frequency = mPrefs.getInt("freq" + index, Radio.BANDS[index][0]);
                if (playing) reinit();
                changed();
            }
        });
    }

    void setSleep(final int minutes) {
        command(new Runnable() {
            public void run() {
                mWorker.removeCallbacks(mSleep);
                sleepMinutes = playing ? minutes : 0;
                if (sleepMinutes > 0) mWorker.postDelayed(mSleep, minutes * 60000L);
            }
        });
    }

    int preset(int i) {
        return mPrefs.getInt("preset" + region + "_" + i, 0);
    }

    void savePreset(int i, int khz) {
        mPrefs.edit().putInt("preset" + region + "_" + i, khz).apply();
        changed();
    }

    // Everything below runs on the worker thread.

    private void powerOn() {
        if (playing) return;
        if (!speaker && !mAudio.isWiredHeadsetOn()) {
            fail(R.string.need_headset);
            return;
        }
        if (mAudio.requestAudioFocus(mFocus, AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            fail(R.string.busy_audio);
            return;
        }
        int[] band = Radio.BANDS[region];
        if (Tuner.powerUp(band[0], band[1], band[2]) < 0 || Tuner.tune(frequency) < 0) {
            Tuner.powerDown();
            mAudio.abandonAudioFocus(mFocus);
            fail(R.string.no_radio);
            return;
        }
        // FM cannot play over Bluetooth, and the HAL must be given the wired output
        mMediaForceUse = AudioSystem.getForceUse(AudioSystem.FOR_MEDIA);
        AudioSystem.setForceUse(AudioSystem.FOR_MEDIA, AudioSystem.FORCE_NO_BT_A2DP);
        playing = true;
        mPaused = mDucked = false;
        clearStation();
        IntentFilter filter = new IntentFilter(Intent.ACTION_HEADSET_PLUG);
        filter.addAction("android.media.VOLUME_CHANGED_ACTION");
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        registerReceiver(mReceiver, filter);
        // shortcut: stays awake while playing; check on the phone whether FM survives suspend
        mWakeLock.acquire();
        applyAudio();
        foreground();
        mWorker.postDelayed(mPoll, POLL_MS);
        changed();
    }

    private void fail(int text) {
        message = text;
        changed();
        stopSelf();
    }

    private void powerOff() {
        if (!playing) return;
        playing = false;
        mWorker.removeCallbacks(mPoll);
        mWorker.removeCallbacks(mSleep);
        sleepMinutes = 0;
        unregisterReceiver(mReceiver);
        Tuner.setAudio(Tuner.ROUTE_OFF, 0);
        Tuner.powerDown();
        AudioSystem.setForceUse(AudioSystem.FOR_MEDIA, mMediaForceUse);
        mAudio.abandonAudioFocus(mFocus);
        mWakeLock.release();
        stopForeground(true);
        clearStation();
        changed();
    }

    private void clearStation() {
        mRds.clear();
        station = radioText = "";
        stereo = false;
        signal = 0;
    }

    private void setFrequency(int khz) {
        frequency = khz;
        mPrefs.edit().putInt("freq" + region, khz).apply();
        clearStation();
        if (playing) {
            if (Tuner.tune(khz) < 0) {
                lost();
                return;
            }
            foreground();
        }
        changed();
    }

    private void lost() {
        message = R.string.no_radio;
        powerOff();
        stopSelf();
    }

    /** Also after Bluetooth goes on or off: it resets the shared chip. */
    private void reinit() {
        int[] band = Radio.BANDS[region];
        Tuner.setAudio(Tuner.ROUTE_OFF, 0);
        if (Tuner.powerUp(band[0], band[1], band[2]) < 0) {
            lost();
            return;
        }
        setFrequency(frequency);
        applyAudio();
    }

    private void applyAudio() {
        if (!playing) return;
        int volume = 255 * mAudio.getStreamVolume(AudioManager.STREAM_MUSIC)
                / mAudio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (mDucked) volume /= 4;
        if (busy) volume = 0;
        Tuner.setAudio(mPaused ? Tuner.ROUTE_OFF
                : speaker ? Tuner.ROUTE_SPEAKER : Tuner.ROUTE_HEADSET, volume);
    }

    private void foreground() {
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, FmActivity.class), 0);
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, FmService.class).setAction(ACTION_STOP), 0);
        String title = FmActivity.format(frequency);
        startForeground(1, new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.stat_sys_headset)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(station.length() > 0 ? title + "  " + station : title)
                .setContentIntent(open)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel,
                        getString(R.string.stop), stop)
                .setOngoing(true)
                .build());
    }

    private final Runnable mSleep = new Runnable() {
        public void run() {
            powerOff();
            stopSelf();
        }
    };

    /** Reads RDS and stereo events (they queue up in the driver) and the signal level. */
    private final Runnable mPoll = new Runnable() {
        public void run() {
            boolean update = false;
            int ret = 0;
            for (int i = 0; i < 64 && (ret = Tuner.readEvent(mEvent)) > 0; i++) {
                if (mEvent[0] == Tuner.EVENT_RDS) {
                    mRds.add(mEvent[2], mEvent[3], mEvent[4], mEvent[5]);
                } else {
                    stereo = mEvent[1] != 0;
                    update = true;
                }
            }
            if (ret < 0) {
                lost();
                return;
            }
            if (mPolls++ % 10 == 0) {
                signal = Math.max(0, Tuner.signal());
                update = true;
            }
            boolean newName = !mRds.name().equals(station);
            update |= newName || !mRds.text().equals(radioText);
            station = mRds.name();
            radioText = mRds.text();
            if (newName) foreground();
            if (update) changed();
            mWorker.postDelayed(this, POLL_MS);
        }
    };

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, final Intent intent) {
            // on the main thread, so that pulling the headset also cancels a scan
            if (Intent.ACTION_HEADSET_PLUG.equals(intent.getAction())
                    && !speaker && intent.getIntExtra("state", 0) == 0) {
                stop();
                return;
            }
            mWorker.post(new Runnable() {
                public void run() {
                    if (!playing) return;
                    if (!BluetoothAdapter.ACTION_STATE_CHANGED.equals(intent.getAction())) {
                        applyAudio();    // volume keys; the volume also differs per device
                        return;
                    }
                    int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0);
                    if (state == BluetoothAdapter.STATE_ON
                            || state == BluetoothAdapter.STATE_OFF) {
                        reinit();
                    }
                }
            });
        }
    };

    private final AudioManager.OnAudioFocusChangeListener mFocus =
            new AudioManager.OnAudioFocusChangeListener() {
        public void onAudioFocusChange(final int change) {
            if (change == AudioManager.AUDIOFOCUS_LOSS) {    // another player
                stop();
                return;
            }
            command(new Runnable() {
                public void run() {
                    mPaused = change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;
                    mDucked = change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK;
                    applyAudio();
                }
            });
        }
    };
}
