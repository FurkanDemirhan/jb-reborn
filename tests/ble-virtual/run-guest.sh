#!/bin/sh
# run-guest.sh PYTHON le|nole [server args]: boot artifacts/qemu_ble against the virtual controller and run JbrBleTest (~18 min).
# PYTHON = a venv with requirements.txt. Logs: /tmp/ble-guest.log (phone side), /tmp/ble-server.log (controller side)
# nole with --save/--baseline: give both runs userdata with `settings put secure bluetooth_name X` set, or system_server
# enables Bluetooth once at boot to fetch the name, so the number of start-ups depends on timing.
cd "$(dirname "$0")/../.." || exit 1
PY=$1 MODE=$2; shift 2
[ "$MODE" = nole ] && X='--es mode gate' || X=
cp artifacts/qemu_ble/userdata.raw.img artifacts/qemu_ble/userdata.pristine.img 2>/dev/null
$PY tests/ble-virtual/virtual_bt.py --mode $MODE "$@" > /tmp/ble-server.log 2>&1 & B=$!
sleep 4
QEMU_IMAGES=$PWD/artifacts/qemu_ble QEMU_EXTRA="-serial mon:stdio -serial tcp:127.0.0.1:9544" python3 scripts/qemu-session.py --wait 420 --settle 110 --log /tmp/ble-guest.log \
  --cmd 'getprop sys.boot_completed; ls -l /dev/ttyAMA1; pm list features | grep blue' \
  --cmd "logcat -c; logcat -v time -f /data/local/tmp/ble.txt -s JbrBle:* AndroidRuntime:E DEBUG:* bt_vendor_qemu:* BluetoothAdapterState:* BtGatt.GattService:* & am start -n com.jbr.bletest/.BleTestActivity $X" --cmd 'echo waiting' --cmd 'echo waiting' \
--cmd 'cat /data/local/tmp/ble.txt' >/dev/null 2>&1
kill -INT $B; wait $B 2>/dev/null
mv -f artifacts/qemu_ble/userdata.pristine.img artifacts/qemu_ble/userdata.raw.img
grep -a "JbrBle\|FATAL\|signal\|DEBUG  " /tmp/ble-guest.log | tail -60; echo ---; tail -40 /tmp/ble-server.log
