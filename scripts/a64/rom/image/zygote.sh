# init service "zygote" (init made its socket): waits for test.sh's go (boot image compiled), then becomes app_process.
. /art.sh
while [ ! -f /data/go ]; do /sbin/busybox sleep 1; done
exec /system/bin/app_process -Xzygote /system/bin --zygote --start-system-server
