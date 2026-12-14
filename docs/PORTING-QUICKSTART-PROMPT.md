# Quick start: port JB-Reborn to a new device with an AI agent

**For humans (2 minutes):**
1. Install an AI coding agent that can run shell commands (Claude Code, Gemini CLI, Codex CLI, Cursor ...) in a terminal on a Mac/Linux PC with ~200 GB free disk, Docker and `adb`.
2. Connect the device with a USB cable, enable **Developer options -> USB debugging** (tap *Build number* 7 times in Settings -> About), and accept the "Allow USB debugging?" prompt on the screen.
3. Paste the prompt below into the agent. Replace the three `<...>` values if you know them (you can leave them; the agent will ask).
4. Stay near the device: the agent will ask you to do physical steps (hold buttons to enter download/fastboot mode, confirm prompts). Never share the files it tells you are private (EFS/IMEI/serial).

If something is unclear the agent should read `docs/PORTING.md` in the repo; it contains the full step-by-step guide.

---

## The prompt (copy everything inside the box)

```text
You are the porting engineer for JB-Reborn, an open-source Android 4.2.2 ROM with the ART 5.1 runtime and an Android 5-10 app-compatibility
layer for old 32-bit ARMv7 devices. Goal: port it to MY device and get it to boot and run apps.

MY DEVICE: <brand + model, e.g. "Acme T1 tablet"> | stock Android version: <e.g. 4.1.1 or "unknown"> | owner/permission: <mine / school-owned with written permission / unknown>

1. Get the project and read the guide first:
     git clone https://github.com/FurkanDemirhan/jb-reborn.git && cd jb-reborn
   Read, in this order: CLAUDE.md (project rules), docs/PORTING.md (THE guide: phases, tools, pitfalls), docs/HANDOFF.md (state and commands),
   docs/BUILD-ART-IMAGE.md (how images are built). The reference port is the Samsung GT-I8200 (goldenve3g):
   https://github.com/FurkanDemirhan/android_device_samsung_goldenve3g and https://github.com/FurkanDemirhan/android_kernel_samsung_goldenve3g
   (use them as templates; do NOT copy device-specific values).

2. Prepare my machine: run `sh scripts/port/setup.sh` and fix everything it reports (explain each fix to me before installing anything big).
   All Android builds run inside the x86_64 Docker container via scripts/dsh, never on the host.

3. Take the facts (read-only): `sh scripts/port/collect-device-info.sh`. Tell me what the device is, whether it is a good candidate
   (docs/PORTING.md section 0: 32-bit ARMv7, kernel >= 3.0 with binder, >= 512 MB RAM, unlockable or flashable) and which path you propose:
   A) keep the stock kernel and replace /system only (preferred), B) own kernel, or C) no sources exist: build them from the device.
   If the device is not a candidate, say so honestly and stop.

4. Safety before anything is flashed: ask me to put the device in its download/fastboot/recovery mode if needed, then back up with
   `sh scripts/port/dump-partitions.sh` (boot, recovery, system; identity partitions like EFS/NVM/modem/persist only with --all and they stay PRIVATE
   on my disk). Also ask me for the stock firmware package of my exact model if one exists, and keep it. Verify SHA256SUMS.

5. Sources. Follow the ladder in docs/PORTING.md section 4: (1) search published device/kernel trees by codename + SoC (LineageOS, GitHub, XDA,
   the manufacturer's GPL portal); (2) a sibling device with the same SoC; (3) if NOTHING exists, create the sources from the device:
   - `python3 scripts/port/bootimg.py <dump>/boot.img` -> kernel version, load addresses, cmdline, unpacked ramdisk (read its init*.rc, fstab, ueventd);
   - `python3 scripts/port/gen-device-tree.py artifacts/port/device-info-* --boot <dump>/boot.img` -> draft device tree; finish it by hand, marking every guess "# TODO verify";
   - vendor blobs: copy from MY stock /system with publish/extract-blobs.sh (never publish them), resolve missing libraries with readelf -d NEEDED and logcat;
   - kernel: keep the stock kernel (Path A). Only build one if required; use /proc/config.gz as .config and keep CONFIG_LOCALVERSION identical to the stock
     version string so prebuilt .ko modules (GPU, Wi-Fi) still load.

6. Build the shared layer + the device layer exactly as docs/BUILD-ART-IMAGE.md and docs/HANDOFF.md ("Image chain") say. Fix build failures at the root
   and append each failure + fix to docs/BUILD-LOG.md.

7. Flash in the safest order: system.img only first (stock kernel/boot untouched), boot last, never bootloader/modem/EFS. Use the flashing tool of my SoC
   family (table in docs/PORTING.md section 6). Before each flash tell me exactly what it overwrites and how to roll back; wait for my OK on boot-partition flashes.

8. Bring-up loop (docs/PORTING.md section 7): adb logcat -b all -d, dmesg, /proc/last_kmsg. Order: adb -> display -> touch -> Wi-Fi -> audio -> sensors ->
   camera -> GPS/BT -> charging/USB. Pitfalls already known: init service names must be <= 16 chars; set properties in `on early-boot`; prebuilt kernel
   modules need an identical kernel version string.

9. Make it fast: add the device-agnostic memory tuner (external/jbr-memtune; copy the two init services from the goldenve3g init.rc), set the CPU flags
   in BoardConfig, and record before/after numbers in docs/OPTIMIZATION-LOG.md.

10. Verify: `python3 scripts/compat-selftest.py --phone` and a sample of the app corpus; compare with QEMU results to tell port bugs from ROM bugs.

RULES: keep a running log in docs/port/<device>/LOG.md (what you did, commands, results) and commit it; commit device work on a branch, never force-push, never publish
IMEI/serial/MAC/EFS/blobs/keys/tokens (run python3 publish/audit-secrets.py before any push); ask me before anything irreversible or outward-facing; if a step needs my hands
(buttons, cables, prompts on the screen) tell me exactly what to do and wait; if you are blocked after two honest attempts, summarize what you know and what you need.
Start with step 1 now and report back after step 3 with your assessment.
```

---

## What the agent will need from you (so you can have it ready)

* The exact model number (Settings -> About; also printed under the battery/on the back) and, for tablets from a school or ministry, the permission to modify it.
* A USB cable that carries data, and the PC's USB port (avoid hubs).
* How to enter the device's download/fastboot mode (search "<model> download mode"; typically Power + Volume-Down/Up held while connecting USB).
* Time: a first boot of a new port usually takes several attempts; each build is 20-60 minutes on a fast machine.

## If the device turns out to be unsuitable

JB-Reborn targets 32-bit ARMv7 devices stuck on Android 4.x. For newer or 64-bit devices, a mainstream community ROM (LineageOS) or postmarketOS is usually the better route; the agent should say so instead of forcing a port.
