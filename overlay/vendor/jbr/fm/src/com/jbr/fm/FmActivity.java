package com.jbr.fm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.IBinder;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class FmActivity extends Activity implements View.OnClickListener, View.OnLongClickListener {
    private static final int[] PRESET_IDS = {
        R.id.preset0, R.id.preset1, R.id.preset2, R.id.preset3, R.id.preset4, R.id.preset5,
    };
    private static final int[] SLEEP_MINUTES = { 0, 15, 30, 60, 90 };

    private FmService mService;

    static String format(int khz) {
        return String.format(Locale.US, "%.1f MHz", khz / 1000f);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        for (int id : new int[] { R.id.seek_down, R.id.step_down, R.id.step_up, R.id.seek_up,
                R.id.power, R.id.speaker }) {
            findViewById(id).setOnClickListener(this);
        }
        for (int id : PRESET_IDS) {
            findViewById(id).setOnClickListener(this);
            findViewById(id).setOnLongClickListener(this);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        bindService(new Intent(this, FmService.class), mConnection, BIND_AUTO_CREATE);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mService != null) mService.setListener(null);
        unbindService(mConnection);
        mService = null;
    }

    private final ServiceConnection mConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder binder) {
            mService = ((FmService.LocalBinder) binder).get();
            mService.setListener(new Runnable() {
                public void run() {
                    refresh();
                }
            });
            refresh();
        }

        public void onServiceDisconnected(ComponentName name) {
            mService = null;
        }
    };

    private void refresh() {
        FmService s = mService;
        if (s == null) return;
        text(R.id.frequency, format(s.frequency));
        text(R.id.station, s.station);
        text(R.id.radio_text, s.radioText);
        text(R.id.status, !s.playing ? getString(R.string.off)
                : s.busy ? getString(R.string.searching)
                : getString(R.string.signal, s.signal)
                        + (s.stereo ? "  " + getString(R.string.stereo) : ""));
        text(R.id.power, getString(s.playing ? R.string.stop : R.string.play));
        ((CompoundButton) findViewById(R.id.speaker)).setChecked(s.speaker);
        for (int i = 0; i < PRESET_IDS.length; i++) {
            int khz = s.preset(i);
            text(PRESET_IDS[i], khz == 0 ? "-" : String.format(Locale.US, "%.1f", khz / 1000f));
        }
        for (int id : new int[] { R.id.seek_down, R.id.seek_up }) {
            ((Button) findViewById(id)).setEnabled(s.playing);
        }
        if (s.message != 0) {
            Toast.makeText(this, s.message, Toast.LENGTH_LONG).show();
            s.message = 0;
        }
    }

    private void text(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }

    public void onClick(View v) {
        FmService s = mService;
        if (s == null) return;
        int[] band = Radio.BANDS[s.region];
        switch (v.getId()) {
            case R.id.power:
                if (s.playing) {
                    s.stop();
                } else {
                    startService(new Intent(this, FmService.class));
                }
                break;
            case R.id.speaker:
                s.setSpeaker(((CompoundButton) v).isChecked());
                break;
            case R.id.seek_down:
                s.seek(-1);
                break;
            case R.id.seek_up:
                s.seek(1);
                break;
            case R.id.step_down:
                s.tune(Radio.next(s.frequency, -1, band));
                break;
            case R.id.step_up:
                s.tune(Radio.next(s.frequency, 1, band));
                break;
            default:
                int khz = s.preset(preset(v));
                if (khz != 0) s.tune(khz);
        }
    }

    /** Long press saves the current station. */
    public boolean onLongClick(View v) {
        if (mService == null) return false;
        mService.savePreset(preset(v), mService.frequency);
        return true;
    }

    private static int preset(View v) {
        int i = 0;
        while (PRESET_IDS[i] != v.getId()) i++;
        return i;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        final FmService s = mService;
        if (s == null) return false;
        switch (item.getItemId()) {
            case R.id.scan:
                s.scan();
                return true;
            case R.id.region:
                choose(R.string.region, R.array.regions, s.region,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                s.setRegion(which);
                                dialog.dismiss();
                            }
                        });
                return true;
            case R.id.sleep:
                int checked = 0;
                for (int i = 0; i < SLEEP_MINUTES.length; i++) {
                    if (SLEEP_MINUTES[i] == s.sleepMinutes) checked = i;
                }
                choose(R.string.sleep, R.array.sleep_times, checked,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                s.setSleep(SLEEP_MINUTES[which]);
                                dialog.dismiss();
                            }
                        });
                return true;
        }
        return false;
    }

    private void choose(int title, int items, int checked, DialogInterface.OnClickListener l) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(items, checked, l)
                .show();
    }
}
