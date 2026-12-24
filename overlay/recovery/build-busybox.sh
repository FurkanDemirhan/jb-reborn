# runs INSIDE jbr-builder: /src = aosp-4.2.2 (read-only), /out = result. Static busybox 1.36.1 (GPL-2.0) from external/busybox + our extra applets.
set -e
mkdir -p /tmp/a/external; cd /tmp/a
tar -C /src/external --exclude='sed??????' --exclude='*.o' --exclude='busybox_unstripped*' -cf - busybox | tar -C external -xf -
ln -s /src/prebuilts prebuilts
make -C external/busybox mrproper >/dev/null 2>&1 || true
for o in FEATURE_READLINK_FOLLOW FEATURE_LS_SORTFILES FEATURE_LS_TIMESTAMPS FEATURE_MOUNT_FLAGS FEATURE_MOUNT_FSTAB FEATURE_UNZIP_CDF FEATURE_FIND_TYPE STAT FEATURE_STAT_FORMAT FEATURE_STAT_FILESYSTEM ASH SHELL_ASH FEATURE_SH_MATH REBOOT; do echo "CONFIG_$o=y"; done >> external/busybox/config-jbr
# /sbin/sh must exist: the in-tree config builds only "ash"
printf "CONFIG_SH_IS_ASH=y\n# CONFIG_SH_IS_NONE is not set\n" >> external/busybox/config-jbr
sed -i "s/-j4/-j3/" external/busybox/Makefile.jbr
make -f external/busybox/Makefile.jbr > /out/busybox-build.log 2>&1 || { tail -30 /out/busybox-build.log; exit 1; }
cp external/busybox/busybox /out/busybox
cp external/busybox/.config /out/busybox.config
(cd external/busybox && HOSTCC=gcc sh applets/busybox.mkll include/autoconf.h include/applets.h) | sed "s|.*/||" > /out/busybox.applets
