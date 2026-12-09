/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.systemui;

import android.app.ActivityManager;
import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Debug;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.List;

/**
 * jbr [C79]: opt-in memory overlay for development (Settings > JB-Reborn > Developer > Memory overlay, Settings.System
 * jbr_mem_overlay). A small always-on-top box in the top-right corner: RAM free / available (free+buffers+cached), swap, the
 * low-memory-killer threshold, the lowest "available" seen in the last 5 minutes, how often the system reported low memory, and
 * the three largest processes by PSS. Every 10 s one line is appended to files/jbr-mem.csv (SystemUI data dir, 512 KB cap, one
 * .1 backup) so a long run can be plotted afterwards ("when do we start memory work": when avail5m keeps dropping below thr).
 * Costs nothing when off (one ContentObserver); on: a /proc/meminfo read per 2 s and a PSS sweep per 20 s.
 * shortcut: English-only text, fixed corner, no touch handling.
 */
public class JbrMemOverlay extends SystemUI {
    private static final String TAG = "JbrMemOverlay";
    private static final String KEY = "jbr_mem_overlay";
    private static final int MSG_TICK = 1;
    private static final long TICK_MS = 2000;
    private static final int PSS_EVERY = 10;      // ticks (20 s)
    private static final int CSV_EVERY = 5;       // ticks (10 s)
    private static final int WINDOW = 150;        // ticks in 5 minutes
    private static final long CSV_CAP = 512 * 1024;

    private final Handler mHandler = new Handler() {
        @Override public void handleMessage(Message msg) {
            if (msg.what == MSG_TICK && mView != null) {
                tick();
                sendEmptyMessageDelayed(MSG_TICK, TICK_MS);
            }
        }
    };

    private WindowManager mWm;
    private ActivityManager mAm;
    private TextView mView;
    private int mTicks;
    private int mLowMemHits;
    private boolean mWasLow;
    private final long[] mAvailRing = new long[WINDOW];
    private int mRingN;
    private String mTop = "";
    private File mCsv;

    @Override
    public void start() {
        mWm = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
        mAm = (ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE);
        mCsv = new File(mContext.getFilesDir(), "jbr-mem.csv");
        mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY), false,
                new ContentObserver(mHandler) {
                    @Override public void onChange(boolean selfChange) { apply(); }
                });
        apply();
    }

    private void apply() {
        boolean on = Settings.System.getInt(mContext.getContentResolver(), KEY, 0) == 1;
        if (on && mView == null) {
            mView = new TextView(mContext);
            mView.setTypeface(Typeface.MONOSPACE);
            mView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
            mView.setTextColor(Color.WHITE);
            mView.setBackgroundColor(0x99000000);
            mView.setPadding(6, 3, 6, 3);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.RIGHT;
            lp.y = (int) (25 * mContext.getResources().getDisplayMetrics().density);
            lp.setTitle("JbrMemOverlay");
            mWm.addView(mView, lp);
            mTicks = 0; mRingN = 0; mLowMemHits = 0; mTop = "";
            mHandler.sendEmptyMessage(MSG_TICK);
        } else if (!on && mView != null) {
            mHandler.removeMessages(MSG_TICK);
            try { mWm.removeView(mView); } catch (RuntimeException e) { Log.w(TAG, "removeView", e); }
            mView = null;
        }
    }

    private static long kb(String line) {
        int i = line.indexOf(':');
        String s = line.substring(i + 1).trim();
        int sp = s.indexOf(' ');
        if (sp > 0) s = s.substring(0, sp);
        try { return Long.parseLong(s); } catch (NumberFormatException e) { return 0; }
    }

    private void tick() {
        long total = 0, free = 0, buffers = 0, cached = 0, swapT = 0, swapF = 0;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader("/proc/meminfo"), 1024);
            String l;
            while ((l = r.readLine()) != null) {
                if (l.startsWith("MemTotal:")) total = kb(l);
                else if (l.startsWith("MemFree:")) free = kb(l);
                else if (l.startsWith("Buffers:")) buffers = kb(l);
                else if (l.startsWith("Cached:")) cached = kb(l);
                else if (l.startsWith("SwapTotal:")) swapT = kb(l);
                else if (l.startsWith("SwapFree:")) swapF = kb(l);
            }
        } catch (Exception e) {
            Log.w(TAG, "meminfo", e);
        } finally {
            try { if (r != null) r.close(); } catch (Exception e) { }
        }
        long avail = free + buffers + cached;
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        mAm.getMemoryInfo(mi);
        long thr = mi.threshold / 1024;
        if (mi.lowMemory && !mWasLow) mLowMemHits++;
        mWasLow = mi.lowMemory;

        mAvailRing[mTicks % WINDOW] = avail;
        if (mRingN < WINDOW) mRingN++;
        long min5 = Long.MAX_VALUE;
        for (int i = 0; i < mRingN; i++) if (mAvailRing[i] < min5) min5 = mAvailRing[i];

        if (mTicks % PSS_EVERY == 0) mTop = topProcesses();
        if (mTicks % CSV_EVERY == 0) csv(total, free, avail, swapT - swapF, thr, mi.lowMemory);
        mTicks++;

        mView.setText("RAM " + (total >> 10) + "M  free " + (free >> 10) + "M  avail " + (avail >> 10) + "M\n"
                + "cache " + (cached >> 10) + "M  swap " + ((swapT - swapF) >> 10) + "/" + (swapT >> 10) + "M\n"
                + "thr " + (thr >> 10) + "M  min5m " + (min5 >> 10) + "M  low x" + mLowMemHits
                + (mi.lowMemory ? "  LOW!" : "") + (mTop.length() > 0 ? "\n" + mTop : ""));
    }

    /** Three largest processes by PSS, "name 123M" per line. */
    private String topProcesses() {
        try {
            List<ActivityManager.RunningAppProcessInfo> procs = mAm.getRunningAppProcesses();
            if (procs == null || procs.isEmpty()) return "";
            int[] pids = new int[procs.size()];
            for (int i = 0; i < pids.length; i++) pids[i] = procs.get(i).pid;
            Debug.MemoryInfo[] mem = mAm.getProcessMemoryInfo(pids);
            int[] best = {-1, -1, -1};
            for (int i = 0; i < mem.length; i++) {
                int pss = mem[i].getTotalPss();
                for (int b = 0; b < 3; b++) {
                    if (best[b] < 0 || pss > mem[best[b]].getTotalPss()) {
                        for (int c = 2; c > b; c--) best[c] = best[c - 1];
                        best[b] = i;
                        break;
                    }
                }
            }
            StringBuilder sb = new StringBuilder();
            for (int b = 0; b < 3; b++) {
                if (best[b] < 0) break;
                String n = procs.get(best[b]).processName;
                if (n.length() > 22) n = n.substring(n.length() - 22);
                if (sb.length() > 0) sb.append('\n');
                sb.append(n).append(' ').append(mem[best[b]].getTotalPss() >> 10).append('M');
            }
            return sb.toString();
        } catch (Exception e) {
            Log.w(TAG, "top", e);
            return "";
        }
    }

    private void csv(long total, long free, long avail, long swapUsed, long thr, boolean low) {
        try {
            if (mCsv.length() > CSV_CAP) mCsv.renameTo(new File(mCsv.getPath() + ".1"));
            boolean fresh = !mCsv.exists();
            FileWriter w = new FileWriter(mCsv, true);
            try {
                if (fresh) w.write("uptime_s,total_kb,free_kb,avail_kb,swap_used_kb,thr_kb,low\n");
                w.write((SystemClock.elapsedRealtime() / 1000) + "," + total + "," + free + "," + avail + ","
                        + swapUsed + "," + thr + "," + (low ? 1 : 0) + "\n");
            } finally {
                w.close();
            }
        } catch (Exception e) {
            Log.w(TAG, "csv", e);
        }
    }
}
