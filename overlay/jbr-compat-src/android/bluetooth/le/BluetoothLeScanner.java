/* jbr [compat API 21] PLACEHOLDER: this tree\'s Bluedroid is built without BLE/GATT (BLE_INCLUDED / BTA_GATT_INCLUDED = FALSE, no btif gatt, no GattService), so there is nothing to scan with yet.
 * The scanner object exists (apps assert getBluetoothLeScanner() != null) and reports SCAN_FAILED_FEATURE_UNSUPPORTED until the LE stack is backported (docs/HANDOFF.md backlog "BLE stack").
 * When the stack exists, startScan()/stopScan() must delegate to it on devices that declare android.hardware.bluetooth_le; this class is then the only place to change. */
package android.bluetooth.le;

/**
 * jbr [compat]: LE scanner that always reports "feature unsupported".
 * @hide
 */
public final class BluetoothLeScanner {
    public static final String EXTRA_CALLBACK_TYPE = "android.bluetooth.le.extra.CALLBACK_TYPE";
    public static final String EXTRA_ERROR_CODE = "android.bluetooth.le.extra.ERROR_CODE";
    public static final String EXTRA_LIST_SCAN_RESULT = "android.bluetooth.le.extra.LIST_SCAN_RESULT";

    private static void fail(final ScanCallback cb) {
        if (cb == null) return;
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() { cb.onScanFailed(ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED); } });
    }

    public void flushPendingScanResults(ScanCallback callback) { }
    public void startScan(ScanCallback callback) { fail(callback); }
    public void startScan(java.util.List<ScanFilter> filters, ScanSettings settings, ScanCallback callback) { fail(callback); }
    public int startScan(java.util.List<ScanFilter> filters, ScanSettings settings, android.app.PendingIntent callbackIntent) { return ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED; }
    public void stopScan(ScanCallback callback) { }
    public void stopScan(android.app.PendingIntent callbackIntent) { }
}
