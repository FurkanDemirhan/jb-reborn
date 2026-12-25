# Research: Apple TV 3rd generation (J33AP / J33iAP) as a JB-Reborn target

> **2026-12-25: partly outdated.** OrchardLinux now has a kernel for A5 devices and an SGX543MP2 driver with Mesa on A5 iPads (the Apple TV 3 itself is only listed as known, never booted there). Read `docs/DEVICE-RESEARCH-IPHONE7.md` (Apple TV part) before any further work; new first candidate for the kernel is their `armv7` branch.

Written 2026-12-17 by the rom-agent (Claude) from web research only. **Nothing here was verified on a unit.** Every row has a confidence;
the porting agent must verify on the real box and fix this file. Prompt for the porting swarm: `docs/prompts/GEMINI-APPLETV3-PROMPT.md`.

## 0. UPDATE 2026-12-17 (later): the owner has an **A1469 (AppleTV3,2, J33iAP)** and found **Project Cascadia**
https://github.com/rzxvx/Project-Cascadia : mainline **Linux 6.12 running on Apple A5** (iPad mini 1 / iPad 2; GPL-2.0; 1,001 commits, active, newest
release 2026-12-06). It is **not** an Apple TV port (no mention of AppleTV3,x / S5L8947) but it is the SoC platform work this port needs. From its README
(read through a web summary, partly truncated: **read the repo yourself**): custom interrupt-controller driver ("AIC1"), AIC timer, PL310 L2, both cores, device tree
generated from Apple's ADT, framebuffer console via `simplefb`, USB gadget (ACM/ECM, ssh over 10.55.0.2), USB host, **Wi-Fi BCM4334 over HSIC/EHCI**, Bluetooth (UART),
a **GPU path (GLES 2.0 / GL 2.1 via Mesa)**, NAND read/write (only checked with iOS 8.4.1 layout), touch, sensors. Boot chain: pwned DFU (checkm8 via Pico/Arduino, or
**kDFU from a jailbroken iOS/tvOS device with kloader: no extra hardware**) -> patched iBSS -> patched iBEC -> staging loader -> `zImage-dtb` at `0x80008000`, firmware
from a user-supplied IPSW (no Apple files shipped), rootfs Alpine. The A1469 has the same BCM4334 combo chip as the iPad mini 1 (AnandTech), which is a good sign.
Layout: `devices/a5/{patches,config,scripts,dts,rootfs,initramfs,tools,mesa,pongo,docs}`; build with `./cascadia a5 doctor|kernel|rootfs|build|firmware|flash`.
**New verdict: the Linux-on-A5 gate is largely already passed by someone else.** The remaining work: (1) a new board profile for J33iAP/S5L8947 (DTS, HDMI instead
of an LCD, Ethernet LAN9730, IR, no touch/battery), (2) the cheapest route to pwned DFU for the A1469, (3) **running Android 4.2.2 userspace on a 6.12 kernel**.
The Android-on-6.12 problem (binder protocol version, ashmem and logger removed from mainline, alarm driver, ...) is listed in the prompt; expect a ROM-side shim or a small out-of-tree driver for each.

## 1. Verdict in one paragraph (written before Cascadia was found; read section 0 first)
A port is **plausible but a long research project, not a normal ROM port**. The good news: the box has a bootrom exploit (checkm8, no
signing barrier, nothing permanent is written when booting tethered), a 32-bit ARM Cortex-A9 (our ROM is 32-bit ARMv7), 512 MB RAM (our ROM
runs on 851 MB; needs the memtune work), HDMI, Ethernet, Wi-Fi/BT. The hard parts: **no Linux or Android port for Apple A5 is known**
(all public Linux-on-Apple work is A7+ and M1, or the A4-era iDroid/openiBoot Android 2.3 for iPhone 2G/3G/4), the **GPU is a PowerVR SGX543
with no open driver** (software rendering only), storage is Apple raw NAND behind a proprietary controller (boot from RAM/network/USB
instead), and there are **no known UART pads or datasheets** (debug via screen and USB gadget).

## 2. The two hardware revisions (ask the owner which one; model number is printed under the box)
| | AppleTV3,1 | AppleTV3,2 |
|---|---|---|
| Model / board | A1427, J33AP (2012) | A1469, J33iAP (2013 "Rev A") |
| SoC | Apple A5 "S5L8942"-class, single core active (second core disabled) | Apple A5 **S5L8947** (single-core die, smaller, 32 nm) |
| Wi-Fi/BT | Broadcom BCM4330 (same as iPad 3) | Broadcom BCM4334 combo (per AnandTech; verify) |
| checkm8 | needs an **Arduino + USB host shield (or Raspberry Pi Pico)**; Blackb0x marks the Arduino step "3,1 only" | no external microcontroller needed (ElcomSoft); ipwndfu lists S5L8947 as supported |
| Confidence | medium-high | medium (sources disagree on the chip naming) |

Common: RAM **512 MB** (Hynix stacked LPDDR2; Wikipedia says 2x256 MB; confidence high), storage **8 GB Toshiba NAND** (raw NAND + Apple
controller; exact interface unverified), Ethernet **SMSC LAN9730** (USB-attached, standard Linux `smsc95xx` family), HDMI 1080p out,
optical audio, IR receiver (Apple Remote protocol), **micro-USB service port** (restore/DFU; whether it can be an OTG host is unknown), AC power.
CPU clock about 1 GHz (verify). GPU PowerVR SGX543 (single core variant, verify).

## 3. How the boot chain can be used
- Enter **DFU** with the Apple remote (ElcomSoft: Play+Menu until the LED flashes fast; cfw.guide: hold Menu+Down until the LED flashes, release,
  then Menu+Play/Pause), micro-USB to the host. Serial number "n/a" = DFU.
- **checkm8** gives *pwned DFU*: unsigned code runs at bootrom level, signature checks can be disabled. Tools: `ipwndfu` (S5L8947 listed),
  `checkm8-a5` (Arduino), `gaster`/`checkra1n` (needed on Apple-Silicon Macs where ipwndfu/Fugu do not work), `iBoot32Patcher`, `xpwntool`,
  `libbootkit`, Blackb0x (Kodi jailbreak, shows the pieces: tvOS 8.4.x untethered, tvOS 7.x tethered). **Unverified: booting a custom kernel/ramdisk;
  boot-args; the patch set.** The first milestone is to reproduce a tethered boot of a patched iBoot and then hand over to our own kernel.
- A **tethered** boot (host sends iBSS/iBEC + kernel + ramdisk over USB every time) writes nothing to NAND: lowest risk, and the correct
  first design. The remote-only DFU and the bootrom stay intact, so a bad kernel cannot brick it. Writing NAND/NOR is out of scope until the user agrees.
- iBoot initialises the display and passes a framebuffer (Apple "video" boot-args); Linux `simplefb` / `apple,simple-framebuffer` can use it,
  which avoids writing an HDMI driver for milestone 1 (the same trick mainline uses for later Apple SoCs). Unverified for A5.

## 4. What Linux/Android need from the SoC (all unverified, mine from public iBoot/openiBoot knowledge)
Interrupt controller (VIC-style, not the later Apple AIC), timer, UART, clock/power, GPIO/I2C/SPI, USB (Synopsys-style OTG: gadget for adb over micro-USB,
host for the internal Ethernet chip), SDIO for Broadcom Wi-Fi, display scan-out, NAND controller (skip), IR receiver. The A4/A5 were Samsung-designed
SoCs, so blocks may resemble Samsung S5PV210/Exynos IP and reuse mainline drivers, **but this is a guess**. Best data sources: a decrypted iBoot and
its DeviceTree from the user's own Apple TV firmware (IPSW keys are public on theapplewiki), openiBoot (A4-era drivers), theiphonewiki S5L8942 page.

## 5. Android-side consequences for JB-Reborn
- Kernel: Android 4.2.2 userspace needs binder, ashmem, logger, alarm/wakelocks-style interfaces: use the Android-common 3.x kernel line with the
  A5 platform code added (see `docs/KERNEL-3x-BACKPORTS.md`), not a mainline-only kernel.
- Graphics: no SGX543 userspace for Android -> software GLES (pixelflinger) with **720p or lower** output on one ~1 GHz core. Expect slow animations: set
  `ro.sf.lcd_density` for 720p TV, disable heavy effects, test 1080p only after 720p works. `openpvrsgx` is a stretch goal, not a plan.
- Memory: 512 MB total. Use `external/jbr-memtune`, smaller heap values than the 1 GB phone profile, zram if the kernel allows, no system image bigger than needed. Root filesystem can be a RAM disk or NFS.
- Input: the UI is touch/phone Holo, the box has an IR remote (and Bluetooth). Map remote keys to DPAD/ENTER/BACK/HOME, plus USB/BT keyboard-mouse; Wi-Fi/BT firmware blobs must be taken from the user's own firmware image and never committed.
- Storage for /data: NFS/iSCSI/RAM first; internal NAND needs a driver and Apple's FTL (very hard): out of scope for the first phases.
- Apps: this is not Android TV (4.2.2 has no leanback): apps that need a touch screen will be hard to use. Goal for the device is "boots, runs a launcher, runs a selection of apps with remote/keyboard/mouse".

## 6. Risks
1. The whole port may stall at "kernel boots to a visible console" (no public A5 Linux). Make that the explicit go/no-go gate.
2. A1427 needs soldering an Arduino USB host shield (user hands needed).
3. ECID, serial, MAC, SHSH blobs/APTickets, IPSW decryption keys for private use: identity data, keep out of git and out of any GitHub push.
4. Software rendering at TV resolutions may be too slow to be pleasant.
5. Apple firmware (iBoot, device tree, Wi-Fi firmware) is Apple's: use only copies extracted from the owner's own device/IPSW, never published.

## 7. Sources (all read 2026-12-17; web search only, no unit)
- iFixit teardown: Apple TV 3rd generation (A5 single core, BCM4330, LAN9730, Toshiba 8 GB NAND) https://www.ifixit.com/Teardown/Apple+TV+3rd+Generation+Teardown/8293
- MacRumors / AnandTech on the 2013 revision (die-shrunk single-core A5; BCM4334): https://www.macrumors.com/2013/03/10/tweaked-apple-tv-contains-die-shrunk-a5-chip-not-a5x/ and https://www.anandtech.com/show/6709 and https://anandtech.com/print/6834/apple-tv-2013-a1469-short-review-analysis-of-a-new-a5
- Softpedia/MacRumors RAM: https://www.macrumors.com/2012/03/18/teardown-of-new-apple-tv-reveals-same-8-gb-flash-storage-bump-to-512-mb-ram
- Apple A5 (Wikipedia): https://en.wikipedia.org/wiki/Apple_A5
- checkm8 on Apple TV 3, DFU and extraction (ElcomSoft): https://blog.elcomsoft.com/2022/10/how-to-put-apple-tv-3-2012-2013-apple-tv-hd-2015-and-apple-tv-4k-2017-into-dfu/ and https://blog.elcomsoft.com/2022/12/ios-forensic-toolkit-8-apple-tv-3-4-and-4k-checkm8-extraction-cheat-sheet/
- checkm8-a5 (Arduino) https://github.com/synackuk/checkm8-a5 , guide https://ios.cfw.guide/using-checkm8-a5 , Blackb0x https://github.com/on7line/blackb0x , ipwndfu https://github.com/axi0mX/ipwndfu , the Apple Wiki https://theapplewiki.com/wiki/Checkm8_Exploit (the wiki returns 403 to scripted fetches: open it in a browser)
- **Project Cascadia (Linux 6.12 on Apple A5, iPad mini 1 / iPad 2):** https://github.com/rzxvx/Project-Cascadia
- Linux on later Apple SoCs (not A5): https://hackaday.com/2022/06/12/boot-mainline-linux-on-apple-a7-a8-and-a8x-devices , https://phoronix.com/news/Linux-6.13-Better-Apple-Pre-M1
- iDroid/openiBoot (Android 2.3 on iPhone 2G/3G/4, discontinued): https://theapplewiki.com/wiki/OpeniBoot and https://theapplewiki.com/wiki/IDroid
- PowerVR SGX open-source status: https://www.github.com/openpvrsgx-devgroup/linux_openpvrsgx
