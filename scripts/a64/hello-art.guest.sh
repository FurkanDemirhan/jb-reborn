# guest side: build the arm64 boot image with the on-target dex2oat, then Hello World + benchmark under dalvikvm64
export LD_LIBRARY_PATH=/system/lib64
F=/system/framework
export BOOTCLASSPATH=$F/core.jar:$F/jbr-legacy-net.jar:$F/bouncycastle.jar
A=""; for j in core jbr-legacy-net bouncycastle; do A="$A --dex-file=$F/$j.jar --dex-location=$F/$j.jar"; done
t0=$(date +%s)
dex2oat $A --oat-file=$F/arm64/boot.oat --oat-location=$F/arm64/boot.oat --image=$F/arm64/boot.art --base=0x70000000 \
  --instruction-set=arm64 --instruction-set-features=default --runtime-arg -Xms64m --runtime-arg -Xmx512m > /tmp/d2o.log 2>&1
echo "dex2oat rc=$? $(($(date +%s) - t0)) s"; grep -E " [EF] |Check failed|dex2oat took" /tmp/d2o.log | head -20; ls -l $F/arm64
# -Xnorelocate: a non-zygote process may not relocate boot.art and would otherwise run without any image (interpreted)
dalvikvm64 -Xnorelocate -Ximage:$F/boot.art -Xbootclasspath:$BOOTCLASSPATH -Xmx256m -cp /data/local/bench.jar Bench
rc=$?; echo "dalvikvm64 rc=$rc"; [ $rc = 0 ] || FAIL=1
# must be non-empty: the runtime compiled bench.jar
ls -l /data/dalvik-cache/arm64 | grep bench | awk '{print "compiled app oat bytes", $5}'
# ART logs to the kernel logger; the device blocks at the end, hence timeout
[ -z "$FAIL" ] || { timeout 2 cat /dev/log/main > /tmp/log; strings /tmp/log | tail -40; }
