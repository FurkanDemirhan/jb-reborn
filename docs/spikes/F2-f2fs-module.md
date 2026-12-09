# Spike F2 — f2fs on /data WITHOUT moving to another kernel (2026-12-06; user: "can we backport it to this kernel without moving to another kernel")

**Answer: yes — as a loadable module for the existing stock zImage.** Evidence (all measured today):
- Stock kernel: `Linux 3.4.5-2848715 ... SMP PREEMPT`, **CONFIG_MODULES=y, no MODVERSIONS** (stock modules galcore/sd8xxx/... carry `vermagic=3.4.5-2848715 SMP preempt mod_unload ARMv7` and no CRCs), so a module only has to match the vermagic string and find its symbols.
- Donor: `artifacts/device-ref/koloses` (Koloses/kernel_i8200, Linux 3.4.5 for the same phone) has `fs/f2fs`. `scripts/kernel/build-f2fs-module.sh` (in the builder, gcc 4.6 `arm-eabi`) builds it with the golden_rev02 defconfig + `CONFIG_F2FS_FS=m` + `LOCALVERSION=-2848715`: **`artifacts/kernel/f2fs.ko`, 260 KB stripped, `vermagic=3.4.5-2848715 SMP preempt mod_unload ARMv7` = byte-identical to the stock modules'.**
- Symbols: all **253 undefined symbols of f2fs.ko are exported by the running stock kernel** (checked against `/proc/kallsyms` `__ksymtab_*` entries: 0 missing). The kernel has no lockdep / spinlock debugging / memcg (their symbols are absent), matching the defconfig, so struct layouts agree.
- Userspace: f2fs-tools **1.4.0** (AOSP android-5.1.1_r38; matches the early on-disk format this 3.4 f2fs speaks) → C83 adds target `mkfs.f2fs` / `fsck.f2fs`.
Not yet proven: that the module *loads and mounts* on the phone (struct-layout risk is low but real). Hence the ladder below.

## Ladder (device agent runs it; every step is reversible until F-4)
| Step | Action | Risk | Undo |
|------|--------|------|------|
| F-1 | `adb push artifacts/kernel/f2fs.ko /data/local/tmp/; adb shell insmod /data/local/tmp/f2fs.ko; cat /proc/filesystems` (expect `f2fs`), `dmesg | tail` | oops/reboot at worst | `rmmod f2fs` / reboot |
| F-2 | After C83 build: `mkfs.f2fs /dev/block/mmcblk0p14` on **/cache** (disposable), mount, write/read/fsck, unmount | none for data | re-mkfs ext4 |
| F-3 | Benchmark ext4 vs f2fs on /cache (dd seq, 4 KB random, sqlite inserts/s); log in docs/OPTIMIZATION-LOG.md. If no clear win, STOP (f2fs gains on this eMMC may be small) | – | – |
| F-4 | /data conversion: init loads `f2fs.ko` (in boot ramdisk, before mount of /data), fstab `f2fs`, first-boot format. **Wipes user data; needs the user's explicit go + a backup**, and a fallback path (recovery must carry f2fs.ko too) | high | restore ext4 + backup |
Module in the ramdisk must be rebuilt only if the stock zImage changes (it is a prebuilt blob: it will not).
