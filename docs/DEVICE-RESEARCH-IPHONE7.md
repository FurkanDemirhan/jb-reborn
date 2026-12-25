# iPhone 7 (A10, D10/D101): OrchardLinux, a Gentoo edition, and JB-Reborn

Research only, 2026-12-25, web and GitHub reading. No device, no adb, nothing run from downloads. Marks: **[R]** read in a source (a contributor's device
result is still [R] here), **[G]** guess or inference. Nothing was measured by us.

Link shorthands: `O/x` = https://github.com/OrchardLinux/x

## 0. Verdicts

| Question | Verdict |
|---|---|
| OrchardLinux on iPhone 7 | **Works today as a tethered Wi-Fi pocket computer. Not a phone.** |
| Gentoo edition | **Feasible, no Orchard code change needed for a first install** [R+G] |
| JB-Reborn on A10 | **No** (16 KB pages; 32-bit code only on the fast cores) |
| JB-Reborn on A5/A6 devices | **Partly: a real research port**, much better fit than A10 |
| Apple TV 3 plan | Three statements in `DEVICE-RESEARCH-APPLETV3.md` are outdated (section 7) |

## 1. What OrchardLinux is

- Linux 7.4 plus m1n1, installer and several distributions for Apple A5 to A13 (`O/orchard`, `O/linux`, `O/tools`) [R]. Recipes GPL-2.0-or-later, kernel GPL-2.0 [R].
- Very young and very active: repository created 2026-10-25, 350 stars, 116 forks, 138 open issues, several dev builds a day; mostly one maintainer
  (henrikklee, 1936 commits; next 159) [R].
- Distributions: Omarchy A, Alpine, Debian, Arch Linux ARM, Fedora (`orchard/distributions.toml`) [R]. No Gentoo found [R, searched].
- iPhone 7 is listed "supported / installs" [R] `O/orchard/blob/main/docs/devices/d10.md`, `.../d101.md`.

| Feature | D10 (iPhone9,1, Qualcomm) | D101 (iPhone9,3, Intel) |
|---|---|---|
| Display, touch, buttons, storage, Wi-Fi, charging | works | works |
| GPU desktop (PowerVR Vulkan + Zink) | works | works, stutters (O/orchard#483) |
| Speakers, mic, cameras | work | untested |
| Suspend | works on a RAM boot; black screen after wake reported | works |
| Bluetooth | audio works | pairing failed (#484) |
| Cellular, Touch ID, vibration, USB host | **missing** | **missing** |

All [R] from the two device pages. Other open reports: #910 (touch after a whole-disk install, D10), #923 (`orchard launch` always fails from a Mac, D101),
O/tools#356 (relaunch times out after whole-disk install, D10) [R].

## 2. Start and restart

- **Every cold start needs a computer**: DFU buttons by hand, then `orchard launch` [R] `O/omarchy-a/blob/main/docs/how-it-works.md`. Same with or without iOS.
- **Beside iOS**: power on or restart gives normal iOS, calls included; Linux again needs the computer [R/G].
- **Without iOS** (whole disk): started alone, the phone stops in recovery mode [R] `O/orchard/blob/main/docs/remove-ios.md`. Flat battery far from the computer = no phone.
- **Restart from inside Linux**: on A10 there is no warm restart on main (no EL3/EL2, `docs/bring-up/fast-restart.md`) [R]. A contributor has kexec working on an
  iPhone 7, not merged (O/orchard#1038, 2026-12-24) [R].
- **Start from iOS without a computer**: exists for A5 (Project Cascadia app); contributors report working prototypes on A7 and A9, A8 in progress. **"A10 and later: open"**, blocked by KTRR, Apple's
  kernel memory lock (O/orchard#994, 2026-12-22) [R]. So Dopamine or palera1n on the iPhone 7 do not give an in-app start today.
- **Without a PC**: a Raspberry Pi 4 works as host (`docs/cable-setups.md`, every port reported) [R]; hosts are macOS and Linux x86_64/aarch64 [R]. A Pi with a
  battery as a pocket launcher is [G]. No tiny dongle for A10 found: the Pico entry in Orchard is for 32-bit chips [R]. Android phone as host: experimental,
  O/tools#365, tested with an iPad [R].
- Cables: Apple's USB-C to Lightning fails in every report; USB-A to Lightning into a USB-A port works [R] `docs/cable-setups.md`.

## 3. Calls

- **D101 (Intel XMM7360)**: kernel support merged 2026-12-21, O/linux#510 [R]. The contributor reports LTE data, SMS and call dial/ring/hang-up, later "a voice call
  worked" with their `cellulard` service [R]. The feature page still says missing; the packaged service (`O/packages` cellular-intel, BLTs-Ice/cellular) targets the
  A11 modem XMM7480 [R]. The D101 device tree shows no modem sound link, so **expect no call audio** [G]. Powered modem costs about +42 mA idle [R, contributor].
- **D10 (Qualcomm MDM9645)**: no modem node in `t8010-d10.dts`, no issue or PR found for this chip [R]. Qualcomm modems of neighbouring phones are being worked on
  (iPhone SE O/linux#376, 6s O/orchard#788), which may help later [G].
- Which variant: `orchard` names it from the product (iPhone9,1 = D10, 9,3 = D101). A1778 is normally the Intel one [G, general knowledge].

**Answer for a main phone: keep iOS. Do not use "whole device".**

## 4. iOS versions, limits, data, going back

- Install shrinks APFS and puts Linux beside iOS. Routes for an A10 [R] `routes.toml`, `O/tools/blob/main/docs/resize.md`: Apple's restore ramdisk (iOS 12+, no
  jailbreak; `routes.toml` still calls it experimental, `resize.md` makes it the default on A7 to A10X), palera1n (15+), checkra1n (12 to 14.8.1), Dopamine or
  Amethyst apps (need an Apple ID sign-in). An iPhone 7 ends at iOS 15.8.x, so any phone on iOS 12+ has a route [R/G].
- Passcode: the documented "never set since restore" rule is for A11, not A10 [R]. palera1n on A10 may want the passcode off depending on version (third-party
  summaries only) [R, weak]. The Secure Enclave is not used by Linux (`docs/sep.md`), hence no Touch ID [R].
- **Lost under Linux**: calls, Touch ID, vibration, iOS apps. The Linux partition is **not encrypted** (`O/omarchy-a` README) [R]: anyone with the phone can read it.
- **Risk**: resizing APFS can lose data: "Back up your device first" (`O/resize-apfs`) [R]. checkm8 writes nothing by itself and DFU is in ROM, so a permanent brick
  is unlikely [G].
- **Back to iOS**: beside iOS, `orchard resize` removes the Linux partitions and grows iOS [R]. After whole-disk: restore with Finder or Apple Devices, everything
  erased [R]; Activation Lock then asks for the Apple ID [G].
- Downloads: Omarchy A arm64 root 1.18 GB (release v0.6.3) [R], plus kernel and tools.

## 5. A Gentoo edition

- Contract: a release can be "only its root": `release.toml` with name, version, `architecture`, `[install]` (sizes, `base`) and a block image made by
  `python3 -m orchard.image.root_image ROOT.tar.*` (needs Podman, or root on a native build). The distribution ships no kernel and no `/usr/lib/modules`
  [R] `docs/distribution-contract.md`, `docs/boot-contract.md`.
- Kernel packages exist only for pacman, apk, dpkg, rpm. A root with none of them gets the platform layer's files as they are [R] `install_device.py`
  (`install_kernel`), `boot-contract.md`.
- **Set `install.base = "portage"`**. If omitted it defaults to `pacman` and the install would stop with "The root has no pacman" [R `crates/boards/src/release.rs`,
  `kernel_package.rs`; G for the failure, not run]. An unknown base resolves to no package.
- `orchard install` takes a local or hosted index, so no upstream listing is needed [R]. `O/debian` is the model: 46 files, `build.py` 235 lines [R].
- To do [G]: arm64 stage3 (systemd is the tested path), the user/USB-network/SSH bits the Debian root sets up, packages built on the PC (binhost or cross, since the
  phone runs hot), then two ebuilds: the kernel layer with a postinst running `boot-entries sync`, and Orchard's Mesa (`O/packages` `mesa/arch/PKGBUILD` as recipe).
  Watch for software that assumes 4 KB pages.
- Effort [G]: console boot in one or two evenings; desktop with GPU, kernel updates and ssh, one to two weeks of spare time.
- First step with a stop point: boot the stock Alpine or Omarchy first. If launch is not reliable with the owner's computer and cable, stop there.

## 6. JB-Reborn (AOSP 4.2.2, 32-bit)

### 6.1 On the A10: no

- **Pages**: Orchard builds A9+ with `apple-16k` (`chips/t8010.toml`, page size from XNU) [R]. Nick Chan, author of the mainline A7-A11 work: the A10 family
  "only supports 16KB page size" [R] https://lkml.iu.edu/hypermail/linux/kernel/2409.2/00565.html.
- **32-bit EL0**: exists, but only on the performance cores; the A10 switches between fast and slow cores with frequency [R, same mail; O/orchard#1038 measured
  the switch between 637 and 756 MHz]. Upstream did not want to carry a fix (Marinas, `.../2409.2/00719.html`) [R]. Orchard's 16K config has `COMPAT=y` [R], so a
  program could crash if the CPU drops to a slow core unless the minimum frequency is pinned [G].
- **4.2.2 needs 4 KB**: on 16 KB, only binaries with 16 KB-aligned segments run (arm64 `Kconfig` help) [R]. bionic, linker, Dalvik/ART assume 4096
  (`bionic/libc/kernel/arch-arm/asm/page.h`: `PAGE_SHIFT 12`) [R]. We could rebuild our side, but apps' prebuilt `armeabi-v7a` libraries are 4 KB-aligned: the point
  of the ROM (app compatibility, D-012) is lost [G].
- Proof from others: Project Sandcastle's Android 10 for iPhone 7 is arm64 only, `PAGE_SIZE 16384`, ARMv7-only APKs do not work
  [R] https://github.com/corellium/projectsandcastle.

### 6.2 On A5/A6 devices: partly, and the better target

- Native ARMv7, 4 KB pages, Orchard `apple-armv7` 7.4 kernel; no AArch32 or page-size problem [R/G]. Entry: Pico running checkm8, or kDFU from a jailbroken iOS;
  again tethered [R] `docs/platforms/apple-armv7.md`. No cellular on any [R].

| Device | RAM [G] | State in Orchard [R] |
|---|---|---|
| iPad mini 1 (P105/P107, A5) | 512 MB | best: screen, touch, storage, Wi-Fi, sound, GPU |
| iPad 2 (K93, A5) | 512 MB | GPU, touch, Wi-Fi, sleep work; **no internal storage** (root over USB network) |
| iPhone 5 (N42, A6) | 1 GB | installs, storage read/write, screen; GPU not working, touch/Wi-Fi untested, no suspend |
| iPhone 5 (N41, A6) | 1 GB | many features incl. GPU reported; does **not** install yet (NAND layout) |
| iPod touch 5 (N78, A5) | 512 MB | "known" only |

- What our userspace would need [R unless marked]: `CONFIG_ANDROID_BINDER_IPC` (not set in `orchard_applearmv7_defconfig`), binder protocol 8 (already ported,
  `docs/QEMU-ARM64.md`); no ashmem, logger, alarm or lowmemorykiller in mainline: memfd shim in libcutils, logger driver or logd, timerfd, userspace killer [G];
  `/dev/graphics/fb0` from DRM fbdev emulation with software GL first; configfs adb [G].
- GPU: reverse-engineered `apple-sgx` kernel driver plus a Mesa gallium driver (GLES 1.1/2.0), running Apple's own microkernel firmware taken from the user's IPSW
  [R] https://github.com/rzxvx/Project-Cascadia/blob/main/devices/a5/docs/GPU.md. Building that Mesa against 4.2.2 bionic with gralloc is large and untried [G].
- Effort [G]: weeks to a software-rendered home screen, months with GPU. Start with iPhone 5 (N42, 1 GB); first stop point: our ramdisk reaches an adb shell.

### 6.3 Other projects on the iPhone 7

| Project | State |
|---|---|
| Mainline Linux | DT, display (iBoot framebuffer), buttons since 6.13; USB gadget, PMU, RTC still downstream; GPU, display pipe "TBA" [R] https://github.com/HoolockLinux/docs/blob/main/features/A10.md |
| postmarketOS | device package `linux-apple-iphone7` 5.4.14 [R, search summary] https://pkgs.postmarketos.org/package/master/postmarketos/aarch64/linux-apple-iphone7 ; wiki blocked automated reading |
| Project Sandcastle | first Linux/Android 10 on A10, inactive since 2020 [R, search summary] https://theapplewiki.com/wiki/Project_Sandcastle |

## 7. What changes for the Apple TV 3 plan (nothing edited there)

1. "No SGX543 userspace, software GLES only" is outdated: `apple-sgx` + Mesa exists for SGX543MP2 on A5 iPads [R]. The TV's S5L8947 (single-core A5) is **untried** [R].
2. "Use an Android-common 3.x kernel with A5 code added" should be reconsidered: Orchard and Cascadia already carry A5 on mainline 7.4 / 6.12; adapting our
   userspace (6.2) is probably less work than porting A5 to 3.x [G].
3. Orchard lists the A1469 (`j33i`, chip `s5l8947x`) as "known": firmware recipe pinned, `ibss-m1n1` route with `pico-checkm8` or `kdfu`, **no device tree, never
   booted** [R] `O/orchard/blob/main/devices/j33i/device.toml`. That is the obvious place to add the board. Whether a Pico really is needed for the 8947 conflicts
   with the ElcomSoft note in the old research [G].

## 8. Helping an owner remotely

Realistic for software: everything runs on the owner's computer; logs are in `~/.cache/orchard/logs/` [R, O/tools#356], and ssh to the running system over Wi-Fi
is possible if enabled at install [R]. Button presses and cables are the owner's job. Tell them now: back up; keep iOS; use a USB-A cable; know whether it is D10 or
D101; Linux is unencrypted; after any power-off the phone is an iPhone until they are at the computer again.
