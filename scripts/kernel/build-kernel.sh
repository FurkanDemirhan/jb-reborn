#!/bin/sh
# usage (in container): build.sh <srcdir-ro> <outdir>
# BUILD-LOG method: copy to container /tmp, drop committed build leftovers, build in tree, copy results out
# (sed -i fails on the bind mount, so nothing is built there)
export ARCH=arm CROSS_COMPILE=/tc/bin/arm-eabi- KBUILD_BUILD_USER=jbr KBUILD_BUILD_HOST=jbr
mkdir -p /tmp/ksrc $2
cd $1 && tar --exclude=./.git -cf - . | tar -xf - -C /tmp/ksrc
cd /tmp/ksrc || exit 1
rm -rf /tmp/ksrc/include/config /tmp/ksrc/.config
cp /cfg .config
./scripts/config --set-str LOCALVERSION "${LV:--jbr1}" --disable LOCALVERSION_AUTO
[ "$MV" = 1 ] && ./scripts/config --enable MODVERSIONS
yes "" | make oldconfig >/dev/null
make -k -j3 zImage modules 2>&1
rc=$?
echo "make rc=$rc"
find . -name '*.o' | sort > $2/objects.txt
cp .config Module.symvers include/generated/utsrelease.h $2/
make savedefconfig >/dev/null && cp defconfig $2/
[ $rc = 0 ] && cp arch/arm/boot/zImage vmlinux System.map $2/
mkdir -p $2/ko && find . -name "*.ko" -exec cp {} $2/ko/ \;
exit $rc
