package com.jbr.bletest;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.os.Bundle;
import android.os.ParcelUuid;
import android.os.SystemClock;
import android.util.Log;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Uses the public LE API the way apps do, against the virtual peripheral of tests/ble-virtual/virtual_bt.py.
 *   am start -n com.jbr.bletest/.BleTestActivity [--es mode gate]        logcat -s JbrBle
 * One "PASS name" / "FAIL name: detail" line per check, then "DONE pass=N fail=N".
 */
public class BleTestActivity extends Activity {
    private static final String TAG = "JbrBle";
    private static final String PEER = "JbrBlePeer";
    private static final int T = 60;    // seconds; TCG is slow
    private static final UUID SERVICE = uuid16(0xFFF0), READ = uuid16(0xFFF1), WRITE = uuid16(0xFFF2),
            NOTIFY = uuid16(0xFFF3), CCCD = uuid16(0x2902),
            SERVICE128 = UUID.fromString("6a627200-3b1a-4e0e-9f2e-0123456789ab"),
            READ128 = UUID.fromString("6a627201-3b1a-4e0e-9f2e-0123456789ab");

    private final LinkedBlockingQueue<String> mEvents = new LinkedBlockingQueue<String>();
    private BluetoothAdapter mAdapter;
    private int mPass, mFail;

    private static UUID uuid16(int u) {
        return UUID.fromString(String.format("%08x-0000-1000-8000-00805f9b34fb", u));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        final boolean gate = "gate".equals(getIntent().getStringExtra("mode"));
        new Thread() {
            public void run() {
                try {
                    if (gate) testGate();
                    else testLe();
                } catch (Throwable t) {
                    Log.e(TAG, "FAIL test run: " + t, t);
                    mFail++;
                }
                Log.i(TAG, "DONE pass=" + mPass + " fail=" + mFail);
            }
        }.start();
    }

    private boolean check(String name, boolean ok, Object detail) {
        if (ok) {
            mPass++;
            Log.i(TAG, "PASS " + name);
        } else {
            mFail++;
            Log.i(TAG, "FAIL " + name + ": " + detail);
        }
        return ok;
    }

    /** Next event starting with prefix (others are dropped), or null. */
    private String await(String prefix, int seconds) throws InterruptedException {
        long end = SystemClock.elapsedRealtime() + seconds * 1000L;
        for (;;) {
            String e = mEvents.poll(Math.max(0, end - SystemClock.elapsedRealtime()), TimeUnit.MILLISECONDS);
            if (e == null || e.startsWith(prefix)) return e;
        }
    }

    private boolean setBluetooth(boolean on) throws InterruptedException {
        int want = on ? BluetoothAdapter.STATE_ON : BluetoothAdapter.STATE_OFF;
        if (on) mAdapter.enable();
        else mAdapter.disable();
        for (int i = 0; i < 180 && mAdapter.getState() != want; i++) Thread.sleep(1000);
        return mAdapter.getState() == want;
    }

    private final ScanCallback mScan = new ScanCallback() {
        @Override
        public void onScanResult(int type, ScanResult r) {
            mEvents.add("scan " + r.getDevice().getAddress() + " " + r.getScanRecord().getDeviceName() + " "
                    + r.getScanRecord().getServiceUuids());
        }

        @Override
        public void onScanFailed(int error) {
            mEvents.add("scanfail " + error);
        }
    };

    /** startScan() with a service filter; returns the peer. */
    private BluetoothDevice scan(String name) throws InterruptedException {
        BluetoothLeScanner scanner = mAdapter.getBluetoothLeScanner();
        mEvents.clear();
        ScanFilter filter = new ScanFilter.Builder().setServiceUuid(new ParcelUuid(SERVICE)).build();
        scanner.startScan(Collections.singletonList(filter), new ScanSettings.Builder().build(), mScan);
        String e = await("scan", T);
        scanner.stopScan(mScan);
        boolean ok = e != null && e.startsWith("scan ") && e.contains(PEER) && e.contains(SERVICE.toString());
        return check(name, ok, e) ? mAdapter.getRemoteDevice(e.split(" ")[1]) : null;
    }

    private void testLeScan() throws InterruptedException {
        BluetoothAdapter.LeScanCallback cb = new BluetoothAdapter.LeScanCallback() {
            public void onLeScan(BluetoothDevice device, int rssi, byte[] record) {
                mEvents.add("lescan " + device.getAddress() + " " + device.getName() + " " + record.length);
            }
        };
        mEvents.clear();
        boolean started = mAdapter.startLeScan(new UUID[] { SERVICE }, cb);
        String e = started ? await("lescan", T) : null;
        mAdapter.stopLeScan(cb);
        check("startLeScan with a service UUID finds the peer", e != null, "started=" + started);
    }

    private final BluetoothGattCallback mGattCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
            mEvents.add("conn " + state + " status=" + status);
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt g, int status) {
            mEvents.add("disc " + status);
        }

        @Override
        public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, int status) {
            mEvents.add("read " + status + " " + text(c.getValue()));
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int status) {
            mEvents.add("write " + status);
        }

        @Override
        public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int status) {
            mEvents.add("dwrite " + status);
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            mEvents.add("notify " + text(c.getValue()));
        }
    };

    private static String text(byte[] value) {
        return value == null ? "null" : new String(value);
    }

    private boolean connected(String name) throws InterruptedException {
        String e = await("conn", T);
        return check(name, e != null && e.startsWith("conn " + BluetoothProfile.STATE_CONNECTED + " "), e);
    }

    private void disconnect(BluetoothGatt gatt, String name) throws InterruptedException {
        mEvents.clear();
        gatt.disconnect();
        String e = await("conn", T);
        check(name, e != null && e.startsWith("conn " + BluetoothProfile.STATE_DISCONNECTED + " "), e);
    }

    private boolean discover(BluetoothGatt gatt, String name) throws InterruptedException {
        mEvents.clear();
        String e = gatt.discoverServices() ? await("disc", T) : null;
        return check(name, "disc 0".equals(e), e);
    }

    private BluetoothGattCharacteristic characteristic(BluetoothGatt gatt, UUID service, UUID uuid) {
        BluetoothGattService s = gatt.getService(service);
        return s == null ? null : s.getCharacteristic(uuid);
    }

    private void read(BluetoothGatt gatt, UUID service, UUID uuid, String expected, String name)
            throws InterruptedException {
        BluetoothGattCharacteristic c = characteristic(gatt, service, uuid);
        mEvents.clear();
        String e = c != null && gatt.readCharacteristic(c) ? await("read", T) : null;
        check(name, ("read 0 " + expected).equals(e), e);
    }

    private void write(BluetoothGatt gatt, int type, String value, String name) throws InterruptedException {
        BluetoothGattCharacteristic c = characteristic(gatt, SERVICE, WRITE);
        mEvents.clear();
        String e = null;
        if (c != null) {
            c.setWriteType(type);
            c.setValue(value.getBytes());
            if (gatt.writeCharacteristic(c)) e = await("write", T);
        }
        check(name, "write 0".equals(e), e);
        Thread.sleep(1000);    // a command has no response: let it arrive
        read(gatt, SERVICE, WRITE, value, name + " (value read back)");
    }

    private void notifications(BluetoothGatt gatt) throws InterruptedException {
        BluetoothGattCharacteristic c = characteristic(gatt, SERVICE, NOTIFY);
        BluetoothGattDescriptor d = c == null ? null : c.getDescriptor(CCCD);
        if (!check("notify characteristic has a CCCD", d != null, c)) return;
        mEvents.clear();
        d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        boolean ok = gatt.setCharacteristicNotification(c, true) && gatt.writeDescriptor(d);
        String e = ok ? await("dwrite", T) : null;
        check("write CCCD", "dwrite 0".equals(e), e);
        String got = "";
        for (int i = 0; i < 3; i++) got += await("notify", 20) + ";";
        check("three notifications", "notify n0;notify n1;notify n2;".equals(got), got);
    }

    private void testLe() throws InterruptedException {
        mAdapter = BluetoothAdapter.getDefaultAdapter();
        check("FEATURE_BLUETOOTH_LE declared",
                getPackageManager().hasSystemFeature("android.hardware.bluetooth_le"), "no feature XML");
        if (!check("Bluetooth on", setBluetooth(true), mAdapter.getState())) return;
        Thread.sleep(5000);
        BluetoothDevice device = scan("startScan with a filter finds name and service");
        if (device == null) return;
        testLeScan();

        BluetoothGatt gatt = device.connectGatt(this, false, mGattCallback);
        if (!check("connectGatt returns an object", gatt != null, null)) return;
        if (connected("connect")) {
            if (discover(gatt, "discoverServices")) {
                check("16-bit and 128-bit services listed",
                        gatt.getService(SERVICE) != null && gatt.getService(SERVICE128) != null, gatt.getServices());
                read(gatt, SERVICE, READ, "jbr-read", "read");
                read(gatt, SERVICE128, READ128, "jbr-128", "read in the 128-bit service");
                write(gatt, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT, "jbr-write", "write with response");
                write(gatt, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE, "jbr-cmd", "write without response");
                notifications(gatt);
            }
            disconnect(gatt, "disconnect");
            // L2CAP keeps an idle ACL link for some seconds: wait, so that connect() is a real background (white list) connect
            Thread.sleep(12000);
            mEvents.clear();
            check("connect() again", gatt.connect(), null);
            if (connected("reconnect (background connection)")) {
                if (discover(gatt, "discoverServices after reconnect")) {
                    read(gatt, SERVICE, READ, "jbr-read", "read after reconnect");
                }
                disconnect(gatt, "disconnect after reconnect");
            }
        }
        gatt.close();

        check("Bluetooth off", setBluetooth(false), mAdapter.getState());
        check("startLeScan is false while off", !mAdapter.startLeScan(new BluetoothAdapter.LeScanCallback() {
            public void onLeScan(BluetoothDevice d, int rssi, byte[] record) { }
        }), null);
        Thread.sleep(3000);
        if (!check("Bluetooth on again", setBluetooth(true), mAdapter.getState())) return;
        Thread.sleep(5000);
        // scan first: a random address is only known as LE from a scan of this stack start (limitation of this port)
        device = scan("scan after off/on");
        if (device != null) {
            gatt = device.connectGatt(this, false, mGattCallback);
            if (check("connectGatt after off/on", gatt != null, null) && connected("connect after off/on")) {
                if (discover(gatt, "discoverServices after off/on")) {
                    read(gatt, SERVICE, READ, "jbr-read", "read after off/on");
                }
                disconnect(gatt, "disconnect after off/on");
            }
            if (gatt != null) gatt.close();
        }
        // state that survives off/on adds up (4.2.2's GATT client table has 4 slots): a few more rounds
        for (int i = 0; i < 4; i++) {
            if (!setBluetooth(false) || !setBluetooth(true)) break;
        }
        Thread.sleep(5000);
        scan("scan after five off/on rounds");
        check("Bluetooth off at the end", setBluetooth(false), mAdapter.getState());
    }

    /** Controller without LE (virtual_bt.py --mode nole) on an image that declares LE: the stack must stay silent. */
    private void testGate() throws InterruptedException {
        mAdapter = BluetoothAdapter.getDefaultAdapter();
        if (!check("gate: Bluetooth on", setBluetooth(true), mAdapter.getState())) return;
        Thread.sleep(15000);    // let the start-up end (virtual_bt.py closes its window after 8 s of silence)
        BluetoothLeScanner scanner = mAdapter.getBluetoothLeScanner();
        mEvents.clear();
        scanner.startScan(mScan);
        String e = await("scan", 15);
        check("gate: LE scan gives no result", e == null || e.startsWith("scanfail"), e);
        scanner.stopScan(mScan);
        check("gate: classic discovery starts", mAdapter.startDiscovery(), null);
        Thread.sleep(15000);
        mAdapter.cancelDiscovery();
        check("gate: Bluetooth off", setBluetooth(false), mAdapter.getState());
    }
}
