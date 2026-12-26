#!/bin/bash
# Host script: mainline Linux 7.4, unpatched (defconfig + kernel74.fragment) -> artifacts/scratch/a64/out/{Image-7.4,kernel74.config}.
# Boot it with KERNEL=Image-7.4 scripts/a64/rom/run-rom.sh (corpus.py takes KERNEL too). Source: kernel/linux-7.4.tar.xz from
# https://cdn.kernel.org/pub/linux/kernel/v7.x/ (sha256 59e4a4492710120c2bbbb4308a230137d40e5c3addfda656ef443153f02c5db6). J=jobs (4).
# PAGE=16k: CONFIG_ARM64_16K_PAGES -> Image-7.4-16k, kernel74-16k.config, build tree /work/p16k74 (docs/spikes/A64-page16k.md).
set -e
case ${PAGE:-4k} in 4k) N=;; 16k) N=-16k;; *) echo "PAGE=4k|16k"; exit 2;; esac
R=$(cd "$(dirname "$0")/../.." && pwd); mkdir -p "$R/artifacts/scratch/a64/out"; J=${J:-4}
exec docker run --rm -i --name jbr-a64-kernel74$N --cpus "$J" --platform linux/arm64 --ulimit core=0 -e J="$J" -e N="$N" \
  -v jbr-a64:/work -v "$R/kernel:/in:ro" -v "$R/scripts/a64:/s:ro" -v "$R/artifacts/scratch/a64/out:/out" debian:trixie-slim bash -es <<'IN'
apt-get update -qq; DEBIAN_FRONTEND=noninteractive apt-get install -y -qq --no-install-recommends gcc libc6-dev make bc xz-utils flex bison libssl-dev libelf-dev clang lld llvm rustc rust-src bindgen >/dev/null
S=/work/k74/linux-7.4
[ -f $S/.ok ] || { rm -rf $S; mkdir -p /work/k74; (cd /in && echo '59e4a4492710120c2bbbb4308a230137d40e5c3addfda656ef443153f02c5db6  linux-7.4.tar.xz' | sha256sum -c -)
  tar -C /work/k74 -xf /in/linux-7.4.tar.xz; touch $S/.ok; }
cd $S; O=/work/k74/out; [ -z "$N" ] || O=/work/p16k74/out; mkdir -p $O; export LLVM=1    # 7.4 has only the Rust binder: clang + rustc 1.85 + bindgen 0.71 (Debian trixie)
clang --version | head -1; rustc --version; bindgen --version
make -s O=$O defconfig
./scripts/kconfig/merge_config.sh -m -O $O $O/.config /s/kernel74.fragment >/dev/null
[ -z "$N" ] || ./scripts/config --file $O/.config -d ARM64_4K_PAGES -e ARM64_16K_PAGES
make -s O=$O olddefconfig
make -s O=$O rustavailable
for o in RUST ANDROID_BINDER_IPC_RUST MEMFD_CREATE PM_WAKELOCKS VIRTIO_BLK VIRTIO_NET VIRTIO_MMIO DEVTMPFS EXT4_FS FB_VIRTUAL FB_DEVICE ARM_GIC_V3 ${N:+ARM64_16K_PAGES}; do
  grep -q "^CONFIG_$o=y" $O/.config || { echo "missing CONFIG_$o"; exit 1; }
done
make -s O=$O -j$J Image
cp $O/arch/arm64/boot/Image /out/Image-7.4$N; cp $O/.config /out/kernel74$N.config; ls -l /out/Image-7.4$N
IN
