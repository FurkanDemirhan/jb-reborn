#!/bin/sh
# Inside the container: initramfs from the built system -> $O/initrd-rom.gz
set -e
ulimit -c 0
O=${OUT_DIR:-/work/rom-out}; P=$O/target/product/qemu_arm64; W=/w/scripts/a64/rom/image
T=$(mktemp -d /tmp/rom.XXXXXX); chmod 755 $T; mkdir -p $T/sbin $T/proc $T/sys $T/dev $T/data $T/etc $T/system $T/storage/sdcard0 $T/mnt/asec $T/mnt/obb; ln -s storage/sdcard0 $T/sdcard
cp -a $P/system/bin $P/system/lib $T/system/
ln -s lib $T/system/lib64
mkdir -p $T/system/etc $T/system/lib/egl; cp /aosp/device/jbr/qemu_arm/egl.cfg $T/system/lib/egl/
cp $P/root/init $T/init; ln -s ../init $T/sbin/ueventd
cp /w/artifacts/scratch/a64/dl/busybox/busybox $T/sbin/busybox; ln -s busybox $T/sbin/sh
cp $W/init.rc $W/test.sh $T/
cp /aosp/system/core/rootdir/ueventd.rc $T/
printf 'ro.sf.lcd_density=160\ndebug.sf.nobootanimation=1\nro.secure=0\nro.debuggable=1\nservice.adb.tcp.port=5555\n' > $T/default.prop
[ -z "$CHECKJNI" ] || echo 'dalvik.vm.checkjni=true' >> $T/default.prop
cp $P/root/sbin/adbd $T/sbin/; ln -s ../../sbin/busybox $T/system/bin/sh
printf 'graphics:x:1003:1003::/:/sbin/busybox\n' > $T/etc/passwd; echo 'graphics:x:1003:' > $T/etc/group
# ART (scripts/a64/build-art.sh): the ROM build's own liblog/libcutils/libz/libexpat (if built) win over the ones next to ART
mv $T/system/lib/libmedia_jni_stub.so $T/system/lib/libmedia_jni.so   # over the real one, if that was ever built
ln -s libmedia_jni.so $T/system/lib/libaudioeffect_jni.so
# the SD card: a RAM directory anyone may write (no vold, no sdcard daemon)
chmod 0777 $T/storage/sdcard0; ln -s ../storage/sdcard0 $T/mnt/sdcard
# toolbox applets (ls, ps, getprop, df ...), as the build system would link them
for t in $(sed -n 's/^TOOL(\(.*\))$/\1/p' $P/obj/EXECUTABLES/toolbox_intermediates/tools.h); do [ -e $T/system/bin/$t ] || ln -s toolbox $T/system/bin/$t; done
A=/work/out; S=/o/target/product/qemu_arm/system
for l in libart libart-compiler libjavacore libicuuc-jbr libicui18n-jbr libnativehelper libc++ libcrypto libexpat; do [ -f $T/system/lib/$l.so ] || cp $A/lib/$l.so $T/system/lib/; done
cp $A/bin/dex2oat $T/system/bin/; cp $A/bin/dalvikvm64 $T/system/bin/dalvikvm
F=$T/system/framework; mkdir -p $F/arm64 $T/system/usr/icu $T/system/usr/share/zoneinfo $T/data/dalvik-cache/arm64
cp $S/usr/icu/icudt*.dat $T/system/usr/icu/; cp $S/usr/share/zoneinfo/* $T/system/usr/share/zoneinfo/
# converted jars (scripts/a64/rom/java.sh): with them the whole boot class path and the framework start, else only the three libcore jars
JARS=/w/artifacts/scratch/a64/m4/jars
if [ -f $JARS/framework.jar ]; then
  BL=$(sed -n 's/^ *export BOOTCLASSPATH //p' /aosp/system/core/rootdir/init.rc | head -1 | tr : ' ')
  cp $S/framework/*.jar $S/framework/framework-res.apk $F/; cp $JARS/*.jar $F/
  # ART renames core.jar in BOOTCLASSPATH to core-libart.jar (parsed_options.cc). Without this name a zygote that finds no boot.art
  # cannot compile one and dies with "Failed to return pre-allocated NoClassDefFoundError".
  ln -s core.jar $F/core-libart.jar
  BCP=""; for j in $BL; do BCP=$BCP${BCP:+:}$j; done
  # ponytail: all of /system except the 32-bit libraries and most apps
  cp -a $S/etc/. $T/system/etc/; cp -a $S/fonts $T/system/; cp -a $S/usr/. $T/system/usr/
  mkdir -p $T/system/app; for a in SettingsProvider SystemUI Launcher2 Settings DefaultContainerService FusedLocation InputDevices \
    ContactsProvider MediaProvider CalendarProvider DownloadProvider UserDictionaryProvider TelephonyProvider ApplicationsProvider \
    KeyChain CertInstaller PackageInstaller Contacts Calendar DeskClock Calculator HTMLViewer; do cp $S/app/$a.apk $T/system/app/; done
  sed 's/^ro.product.cpu.abi=.*/ro.product.cpu.abi=arm64-v8a/; /^ro.product.cpu.abi2=/d; s/^dalvik.vm.heapsize=.*/dalvik.vm.heapsize=256m/' $S/build.prop > $T/system/build.prop
  # what this image does not have: bluetooth (qemu), netd, vold, audioflinger (hand-native.py stubs it out), conscrypt, keyguard
  printf 'ro.kernel.qemu=1\nsystem_init.startnetd=0\nro.lockscreen.disable.default=true\npersist.sys.jbr.tls=legacy\n' >> $T/system/build.prop
  cp $W/zygote.sh $T/; cat $W/framework.rc >> $T/init.rc
  # the command line tools (pm, am, input ...) and, for adb shell and adb install, the class path in init's environment
  # (no shebang line in them, and busybox looks for /bin/sh then)
  for c in pm am input settings monkey svc; do (echo '#!/system/bin/sh'; cat $S/bin/$c) > $T/system/bin/$c; done; mkdir -p $T/cache
  printf 'on init\n    export BOOTCLASSPATH %s\n' "$BCP" >> $T/init.rc
  echo 'dalvik.vm.extra-opts=-Xnorelocate' >> $T/default.prop
else
  BCP=""; for j in core jbr-legacy-net bouncycastle; do cp $S/framework/$j.jar $F/; BCP=$BCP${BCP:+:}/system/framework/$j.jar; done
fi
echo "export BOOTCLASSPATH=$BCP" > $T/bcp.sh
mkdir $T.java; javac -nowarn -source 1.7 -target 1.7 -bootclasspath /o/target/common/obj/JAVA_LIBRARIES/core_intermediates/classes.jar -d $T.java $W/../java/Hello.java
/o/host/linux-x86/bin/dx --dex --output=$T/hello.jar $T.java
cp $W/art.sh $T/
chmod 755 $T/init $T/sbin/busybox $T/system/bin/*
(cd $T && find . | cpio -o -H newc -R 0:0 2>/dev/null | gzip -1) > $O/initrd-rom.gz
ls -l $O/initrd-rom.gz
