f2fs for Linux 3.4. Built and tested 2026-12-06 as a module for the GT-I8200 stock kernel (`scripts/kernel/build-f2fs-module.sh`, `artifacts/kernel/f2fs.ko`):
loads, formats, mounts, fsck clean; benchmark vs ext4: no gain, sqlite 1.87x slower -> archived, kept for other devices/VM (flash with bad ext4 latency may differ).
Needs userspace `mkfs.f2fs`/`fsck.f2fs` (external/f2fs-tools 1.4.0, apply_c83). Kconfig: CONFIG_F2FS_FS(=m|y), F2FS_FS_XATTR/POSIX_ACL/SECURITY.
