#!/bin/sh
# Refuses to go on unless exactly one adb device is attached and it is the GT-I8200 (goldenve3g). Source it: `. scripts/cycle/require-s3.sh`
n=$(adb devices | awk '$2=="device" && $1!~/^emulator/' | wc -l | tr -d ' ')
[ "$n" = "1" ] || { echo "REFUSED: need exactly one adb device, found $n"; exit 3; }
d=$(adb shell getprop ro.product.device 2>/dev/null | tr -d '\r')
case "$d" in *golden*|*i8200*|*I8200*) ;; *) echo "REFUSED: attached device is not the GT-I8200 (ro.product.device='$d')"; exit 3;; esac
