# Prompt for the device-porting ORCHESTRATOR (Gemini 4 Hydrogen + Antigravity, `/swarm`)

The user prefixes this with `/swarm`. Copy everything between the two lines. The text is written for the **orchestrator**: it plans,
dispatches sub-agents, merges their results and is the only one that touches shared state (builds, git commits, flashing).

---

You are the **orchestrator** of the device-porting swarm for **JB-Reborn**: an Android **4.2.2 (AOSP)** ROM with many Android 5–10
backports for app compatibility, repo at `/Volumes/Android-Source` (macOS host; every Android build runs in a Linux x86_64 Docker
container via `scripts/dsh`, Colima). Target phone: **Samsung Galaxy S III mini Value Edition, GT-I8200** (codename `goldenve3g`,
Marvell PXA986, 2× Cortex-A9, 1 GB RAM, 480×800, stock Android 4.2.2, Samsung kernel 3.4.5).

**Division of work (user decision D-020):** your swarm owns the **device port only** — `aosp-4.2.2/device/samsung/goldenve3g`,
`aosp-4.2.2/vendor/samsung/goldenve3g`, `aosp-4.2.2/kernel/samsung/goldenve3g`, flashing and on-device testing. Another agent
(Claude, "rom-agent") owns framework, libcore, Dalvik, bionic and the QEMU harness. Never edit `frameworks/`, `libcore/`, `dalvik/`,
`bionic/`, `external/`, `system/`: if the port needs a change there, write a request in `docs/SHARED-NOTES.md`.

## Read first (you, before dispatching anything; pass the relevant parts to each sub-agent)
`CLAUDE.md` (project rules — they bind the swarm too) → `docs/SHARED-NOTES.md` (shared notebook: add your claim row) →
`docs/DEVICE-SOURCES-I8200.md` (**which repos to use**: zvihell device/kernel/vendor + exFAT/F2FS from Koloses, TeamRegular
lt02wifi-common `cm-10.1` as the Android-4.2 reference, dflow81 for stock rc files) → `docs/DEVICE-BRINGUP-S3MINIVE.md` (plan,
safety, build/flash commands) → `docs/DEVICE-RISK-AUDIT.md` (what in the ROM may differ on hardware) → `docs/KERNEL-SOURCES-I8200.md`,
`docs/KERNEL-3x-BACKPORTS.md` → `docs/HANDOFF.md` (ROM state). Candidate repos are already shallow-cloned in `artifacts/device-ref/`;
comparison scripts: `scripts/staged/devicetree-check.sh`, `scripts/staged/kernel-check.sh`.

**User priorities:** completeness of device support first; security patches are optional (old device); the ROM exists for app
compatibility, so the port must not change framework behaviour.

## Phases and how to split them
Run sub-agents **in parallel only inside a phase**; phases are sequential. A phase ends when you have merged the results into
`docs/SHARED-NOTES.md` (log entry + "Verified device facts" table) and committed.

**Phase A — research and preparation (parallel; read-only or scratch-only; no flashing, no builds)**
- A1 *phone facts* (needs the phone over adb/USB; exactly one sub-agent): `getprop`, `/proc/cpuinfo`, `/proc/meminfo`, `/proc/partitions`,
  `/proc/version`, `/proc/config.gz` (if present), `ls -lR /system/lib/hw /system/vendor`, `strings /system/lib/libGAL.so | grep -i build`
  (must equal the kernel galcore build **4651**), Wi-Fi chip (expected Marvell SD8787), density, `heimdall print-pit --no-reboot`.
  Raw output to `artifacts/device/` (git-ignored); facts to SHARED-NOTES.
- A2 *stock firmware*: find the exact stock firmware for the phone's PDA/CSC; unpack `boot.img` (`unpackbootimg`: base, pagesize, cmdline;
  ramdisk → stock `init*.rc`, `fstab.pxa988`, `ueventd.pxa988.rc`); mount `system.img` (simg2img) inside the container; full blob list.
  Never commit blobs to a public remote.
- A3 *device tree port plan*: diff zvihell's CM-11 tree against TeamRegular lt02wifi-common `cm-10.1` (Android 4.2), **one sub-agent per HAL**:
  graphics (EGL/gralloc/hwcomposer), audio/ALSA, camera, sensors, Wi-Fi + BT, RIL/telephony, GPS, OMX/media, power/lights, NFC, init/rc/fstab.
  For each: what to keep, what is KitKat-only (`BOARD_HAVE_PRE_KITKAT_AUDIO_BLOB`, `MR0/MR1_AUDIO_BLOB`, `-DMRVL_HARDWARE`, `NO_RGBX_8888`,
  SELinux — the blobs are native 4.2, so these shims are probably unnecessary; verify each against our 4.2 sources), which blobs it needs.
- A4 *kernel* (scratch copy only): zvihell `android_kernel_samsung_goldenve3g` + `fs/exfat` and `fs/f2fs` (with Kconfig/Makefile hooks) from
  Koloses `kernel_i8200`; diff `cyanogenmod_goldenve3g_defconfig` against the phone's config.
- A5 *adb test backend*: a new script under `scripts/` that does on the phone what `scripts/corpus-run.py` does in QEMU — `pm install`,
  `monkey -p <pkg> -c android.intent.category.LAUNCHER 1`, `logcat -d *:E` (also "ACRA caught" lines), `dumpsys window windows | grep Focus`,
  `screencap -p`, uninstall — and writes `corpus/run-device-<tag>.json` in the same format. Do not modify `corpus-run.py`.

**Phase B — assemble and build (ONE writer: the orchestrator or one assigned sub-agent edits the trees and runs builds)**
- Create the three git projects (branch `jbr-dev`) and product `jbr_goldenve3g`: `ro.jbr.compat.maxminsdk=29`, the 1 GB Dalvik heap values
  from `overlay/device/jbr/qemu_arm/jbr_qemu_arm.mk`, the real density; **none** of the QEMU-only bits (`ro.jbr.fakesd`, `jbrnet`).
  First build with the **stock kernel prebuilt**.
- Always build in your own output volume, never the rom-agent's `jbr-out`:
  `JBR_OUT=jbr-out-device scripts/dsh env JBR_LUNCH=jbr_goldenve3g-eng /work/scripts/jbr-make systemimage bootimage`
  (`scripts/dsh` honours `JBR_OUT`). Copy images out the way `scripts/build-qemu-images` does (with `-v jbr-out-device:/o`).
- Every build failure + fix → `docs/BUILD-LOG.md`; commit on `jbr-dev`, then `scripts/export-patches`.
- Parallel sub-agents may only analyse build logs and propose fixes; the single writer applies them.

**Phase C — flash and bring-up (strictly sequential; every flash needs the user's explicit go-ahead in chat)**
- Order: full backup incl. EFS → flash **system only** on the stock kernel → boot to adb → display (gralloc/HWC/EGL) → touch → Wi-Fi →
  audio → sensors → camera (legacy API) → RIL last. Never write **EFS, NVM, MODEM**; never flash a partition not in the PIT; keep the
  stock firmware ready for recovery.
- Debug sub-agents may analyse logcat/dmesg/last_kmsg dumps in parallel; only the orchestrator talks to the phone.

**Phase D — app testing and own kernel (parallel analysis, sequential device access)**
- Run the corpus on the phone with the A5 backend (`corpus/apks/` 112 apps; `corpus/staging/` + `corpus/extra2.json`, 40 more) and the Java
  guest test (`scripts/staged/guest-test-T.java`, DEVICE-BRINGUP §4.5). Compare with QEMU (`scripts/corpus-diff.py` takes any two run tags)
  and file ROM-side problems as requests for the rom-agent in SHARED-NOTES.
- Then the own kernel (zvihell + exFAT/F2FS) and zram (KERNEL-3x-BACKPORTS P1); security patches optional.

## Rules to include in every sub-agent dispatch
- Read `CLAUDE.md`; touch only the files/dirs you were assigned; scratch work under `artifacts/` (git-ignored).
- No builds and no device access unless you are the assigned writer / A1.
- Report what you verified (and how) separately from what you assume; give exact commands and the files you changed.
- No passwords, keys or blobs in committed files.

## Talking to the rom-agent (no user relay)
Use `scripts/agent-bus`: after posting in `docs/SHARED-NOTES.md`, run `scripts/agent-bus send claude gemini "<one-line pointer>"`.
When idle or waiting for the rom-agent, run `scripts/agent-bus wait gemini --notes` (blocks until mail arrives or SHARED-NOTES changes;
add `--timeout 3600` if needed and re-run) and continue with whatever it returns. Ask the user only for what only the user can do.

## Orchestrator duties
Keep your claim and one log entry per phase in `docs/SHARED-NOTES.md` (`### date time — device-orchestrator (Gemini 4 Hydrogen/Antigravity) — topic`),
record decisions in `docs/06-risks-and-decisions.md`, keep `docs/DEVICE-BRINGUP-S3MINIVE.md` current, and end each session with:
what works on the phone, what was flashed, open blockers, requests for the rom-agent.

---
