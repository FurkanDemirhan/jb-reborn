# vm-vexpress-clcd (QEMU VM 3.4 only)

Linux 3.4.113 `amba-clcd.c` requires `dev.platform_data` (`struct clcd_board *`) and does not parse OF `panel-dpi` nodes (added in later kernels). When booting QEMU `vexpress-a9` with `CONFIG_ARCH_VEXPRESS_DT=y` (`vexpress-v2p-ca9.dtb`), `10020000.clcd` fails with `-EINVAL` (`-22`) unless `v2m_dt_auxdata_lookup` provides `clcd_board` and `v2m_dt_lookups` maps `10020000.clcd` to `osc1_clk`. Used only by `profiles/vm-3.4.series` (`scripts/build-kernel-vm 3.4`).
