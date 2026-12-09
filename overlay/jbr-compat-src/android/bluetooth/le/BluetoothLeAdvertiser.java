/* Hand-edited copy of the generated stub (overlay/jbr-compat-src wins): advertising reports ADVERTISE_FAILED_FEATURE_UNSUPPORTED. Licensed under the Apache License, Version 2.0. */

package android.bluetooth.le;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public final class BluetoothLeAdvertiser {
    private static void jbrFail(final android.bluetooth.le.AdvertiseCallback cb) {
        if (cb == null) return;
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() { cb.onStartFailure(5 /* ADVERTISE_FAILED_FEATURE_UNSUPPORTED */); } });
    }

    public void startAdvertising(android.bluetooth.le.AdvertiseSettings p0, android.bluetooth.le.AdvertiseData p1, android.bluetooth.le.AdvertiseCallback p2) { jbrFail(p2); }
    public void startAdvertising(android.bluetooth.le.AdvertiseSettings p0, android.bluetooth.le.AdvertiseData p1, android.bluetooth.le.AdvertiseData p2, android.bluetooth.le.AdvertiseCallback p3) { jbrFail(p3); }
    public void startAdvertisingSet(android.bluetooth.le.AdvertisingSetParameters p0, android.bluetooth.le.AdvertiseData p1, android.bluetooth.le.AdvertiseData p2, android.bluetooth.le.PeriodicAdvertisingParameters p3, android.bluetooth.le.AdvertiseData p4, android.bluetooth.le.AdvertisingSetCallback p5) {  }
    public void startAdvertisingSet(android.bluetooth.le.AdvertisingSetParameters p0, android.bluetooth.le.AdvertiseData p1, android.bluetooth.le.AdvertiseData p2, android.bluetooth.le.PeriodicAdvertisingParameters p3, android.bluetooth.le.AdvertiseData p4, android.bluetooth.le.AdvertisingSetCallback p5, android.os.Handler p6) {  }
    public void startAdvertisingSet(android.bluetooth.le.AdvertisingSetParameters p0, android.bluetooth.le.AdvertiseData p1, android.bluetooth.le.AdvertiseData p2, android.bluetooth.le.PeriodicAdvertisingParameters p3, android.bluetooth.le.AdvertiseData p4, int p5, int p6, android.bluetooth.le.AdvertisingSetCallback p7) {  }
    public void startAdvertisingSet(android.bluetooth.le.AdvertisingSetParameters p0, android.bluetooth.le.AdvertiseData p1, android.bluetooth.le.AdvertiseData p2, android.bluetooth.le.PeriodicAdvertisingParameters p3, android.bluetooth.le.AdvertiseData p4, int p5, int p6, android.bluetooth.le.AdvertisingSetCallback p7, android.os.Handler p8) {  }
    public void stopAdvertising(android.bluetooth.le.AdvertiseCallback p0) {  }
    public void stopAdvertisingSet(android.bluetooth.le.AdvertisingSetCallback p0) {  }
}
