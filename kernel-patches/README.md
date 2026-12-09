# kernel-patches — device-independent kernel patch library (JB-Reborn)

Purpose (user request 2026-12-06): keep the kernel changes that ART / the ROM / app compatibility need **out of any device tree**, so any
phone/tablet/VM can take exactly the features that fit its kernel version. Device-specific work (board files, GPU/modem drivers, defconfigs)
stays in the device kernel trees (`aosp-4.2.2/kernel/<vendor>/<device>`, device agent). Nothing here knows about a device.

```
kernel-patches/
  features/<feature>/
      META                 name / category / summary / status / requires / kernels / upstream commits
      README.md            what it is, who needs it, how it was tested
      <kver>/NNNN-*.patch  patches per kernel line (3.4, 3.10, 3.18, ...): `-p1`, ordered, one commit each, "Origin:" header
  config/<name>.config     Kconfig fragments (merge_config.sh format), device-neutral
  profiles/<name>.series   an ordered list of features (+ fragments) for a purpose: e.g. art-3.4, vm-3.4, vm-3.18
  tools/ks                 list / check / apply / config
```
Use:
```
kernel-patches/tools/ks list                              # features, kernels they cover, status
kernel-patches/tools/ks check  /path/to/linux-tree [--profile art-3.4]   # dry-run every patch against YOUR tree: what fits, what conflicts
kernel-patches/tools/ks apply  /path/to/linux-tree --profile art-3.4     # apply (skips features that do not fit, reports why)
kernel-patches/tools/ks config /path/to/linux-tree --profile vm-3.4 > frag.config   # merged Kconfig fragment for the profile
```
Rules: one feature = one directory; a patch carries an `Origin:` line (upstream commit / donor tree) and is tagged with the kernel line it was
made for; `ks check` is the arbiter of "fits" (`patch --dry-run -p1`, plus the feature's `requires`). New devices only add a profile.
Related docs: `docs/KERNEL-3x-BACKPORTS.md` (priorities P0-P2, original analysis), `docs/KERNEL-SOURCES-I8200.md` (phone kernels), decision D-015.

## VM kernels (QEMU testing)
`scripts/build-kernel` builds the existing harness kernel (Linux **3.18.140**, vexpress-a9). `scripts/build-kernel-vm 3.4` builds **Linux 3.4.113** (same
series as the phone's 3.4.5) with `config/vm-android.config` + the profile `vm-3.4`; use it to test kernel patches and ART behaviour on 3.4 without touching the phone.
