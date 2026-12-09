#!/usr/bin/env python3
"""C68: Bluetooth toggle dead after one failed turn-on (user physical test via device agent, 2026-12-06 04:42).
Cold turn-on with Wi-Fi off: the Marvell SD8787 power-up (mmc detect ~2 s + mbt8xxx insmod) plus HCI start takes longer than
AdapterState's 8 s ENABLE_TIMEOUT. Java gives up ("Error enabling Bluetooth", STATE_OFF) but the native Bluedroid stack stays in
BTIF_CORE_STATE_ENABLING, so every later enable returns BT_STATUS_DONE ("not disabled") and the switch flips straight back off,
until com.android.bluetooth is killed (device agent's manual workaround).
packages/apps/Bluetooth AdapterState:
  1. ENABLE_TIMEOUT_DELAY 8 s -> 20 s (slow SDIO cold power-up; only changes how long a real failure takes to show).
  2. On ENABLE_TIMEOUT, after STATE_OFF is broadcast (BluetoothManagerService unbinds), the Bluetooth process exits so the next
     turn-on starts a fresh native stack. Capped at 3 consecutive timeouts (property bluetooth.jbr_enable_fail, reset when the
     adapter reaches ON) so a dead chip can never cause a restart loop.
Apply when no build runs; commit on jbr-dev in packages/apps/Bluetooth."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
p = A + "packages/apps/Bluetooth/src/com/android/bluetooth/btservice/AdapterState.java"
s = open(p).read()
if "jbr [C68]" in s:
    print("already: AdapterState.java")
else:
    pairs = [
        ("""    private static final int ENABLE_TIMEOUT_DELAY = 8000;""",
         """    private static final int ENABLE_TIMEOUT_DELAY = 20000;   // jbr [C68]: SD8787 cold power-up exceeds AOSP's 8 s
    private static final String JBR_FAIL_PROP = "bluetooth.jbr_enable_fail";   // jbr [C68]
    private static final int JBR_MAX_RESTARTS = 3;"""),
        ("""            infoLog("Entering On State");
            mAdapterService.autoConnect();""",
         """            infoLog("Entering On State");
            android.os.SystemProperties.set(JBR_FAIL_PROP, "0");   // jbr [C68]
            mAdapterService.autoConnect();"""),
        ("""                case ENABLE_TIMEOUT:
                    if (DBG) Log.d(TAG,"CURRENT_STATE=PENDING, MESSAGE = ENABLE_TIMEOUT, isTurningOn=" + isTurningOn + ", isTurningOff=" + isTurningOff);
                    errorLog("Error enabling Bluetooth");
                    mPendingCommandState.setTurningOn(false);
                    transitionTo(mOffState);
                    notifyAdapterStateChange(BluetoothAdapter.STATE_OFF);
                    break;""",
         """                case ENABLE_TIMEOUT:
                    if (DBG) Log.d(TAG,"CURRENT_STATE=PENDING, MESSAGE = ENABLE_TIMEOUT, isTurningOn=" + isTurningOn + ", isTurningOff=" + isTurningOff);
                    errorLog("Error enabling Bluetooth");
                    mPendingCommandState.setTurningOn(false);
                    transitionTo(mOffState);
                    notifyAdapterStateChange(BluetoothAdapter.STATE_OFF);
                    jbrRestartAfterEnableTimeout();   // jbr [C68]
                    break;"""),
        ("""    private void notifyAdapterStateChange(int newState) {""",
         """    // jbr [C68]: the native stack is still stuck in BTIF_CORE_STATE_ENABLING; a fresh process resets it.
    // Exit after the STATE_OFF broadcast has been handled (BluetoothManagerService unbinds, so it does not auto-restart us).
    private void jbrRestartAfterEnableTimeout() {
        int fails = android.os.SystemProperties.getInt(JBR_FAIL_PROP, 0) + 1;
        android.os.SystemProperties.set(JBR_FAIL_PROP, Integer.toString(fails));
        if (fails > JBR_MAX_RESTARTS) {
            errorLog("Bluetooth enable timed out " + fails + " times in a row; not restarting the stack again");
            return;
        }
        errorLog("Restarting the Bluetooth process to reset the native stack (timeout " + fails + "/" + JBR_MAX_RESTARTS + ")");
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                android.os.Process.killProcess(android.os.Process.myPid());
            }
        }, 2000);
    }

    private void notifyAdapterStateChange(int newState) {"""),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, (old[:60], s.count(old))
        s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: AdapterState.java")
