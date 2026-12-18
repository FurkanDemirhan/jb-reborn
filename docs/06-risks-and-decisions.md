# 06 — Risks, decisions, open questions

## Decision log

| ID | Date | Decision | Alternatives | Status |
|----|------|----------|--------------|--------|
| D-001 | 2026-12-02 | **Colima (VZ + Rosetta)** as the Docker runtime | Docker Desktop (needs sudo/privileged helper), OrbStack | **confirmed working (S0.1)** |
| D-002 | 2026-12-02 | Container base **Ubuntu 14.04 amd64**, **64-bit-only** packages (no multilib) | Ubuntu 12.04 (older images/manifest problems), 16.04 | **confirmed (S0.3)** |
| D-003 | 2026-12-02 | Base tree **AOSP `android-4.2.2_r1.2`**, depth 1 | CM/LineageOS 10.1 as base (more fixes, but device-oriented patches) | **agreed (user)** |
| D-004 | 2026-12-02 | `out/` and ccache in **Docker named volumes**; sources on the APFS volume | everything on the APFS volume | **confirmed (S0.4: bind mount 15-60x slower)** |
| D-005 | 2026-12-02 | ARM cross-compiler: **keep the in-tree GCC 4.6 for the legacy tree** (already a 64-bit host binary); **GCC 4.8/4.9 needed for ART/libc++ components** (spike A1) | NDK r8e/r9d, build GCC ourselves | **confirmed (audit)** |
| D-006 | 2026-12-02 (revised same day) | **Two tracks:** interim Dalvik compat (minSdk override, TLS/certs/tz) **and** target track = **ART port + framework API 18→29 surface**, staged (see 04). `SDK_INT` raised only when a level is complete; no early spoof | Dalvik-only; spoof `SDK_INT` | **agreed (user: max compat, ART in scope)** |
| D-007 | 2026-12-02 | `WITH_DEXPREOPT := false` for now | correct 32-bit-layout dexopt | proposed |
| D-008 | 2026-12-02 | A10 reference = **trimmed project list**, depth 1, read-only | full shallow A10 manifest | proposed |
| D-009 | 2026-12-02 | Device work deferred to Phase 7; tree stays generic | – | agreed (user) |
| D-010 | 2026-12-02 | ART ladder: 4.2.2 Dalvik → 5.1 ART → 7.1 → 10-level coverage; generations confirmed by spikes A1–A4 | jump straight to 10; port only one generation | proposed |
| D-011 | 2026-12-02 | Gesture navigation, dark theme and similar UI features are ported but **opt-in, default off** | on by default | agreed (user wants them) |
| D-012 | 2026-12-02 | Priority: app compat > default Holo look > footprint | footprint first | agreed (user) |
| D-013 | 2026-12-02 | QEMU emulation is an accepted **last resort**; cloud x86 is ruled out | – | agreed (user) |
| D-014 | 2026-12-02 | Compat target = **third-party apps of every `minSdk` 17–29** (corpus). Android 10's own AOSP apps are not a target | – | **agreed (user)** |
| D-015 | 2026-12-02 | Old device kernel is patched, not replaced: features newer userland needs are an ordered **patch series** in `patches/kernel/` | newer kernel port | **agreed (user)** |
| D-016 | 2026-12-02 | **Heavy memory/CPU optimisation while writing code**, compat as the invariant, measure-first (see 08) | optimise later | **agreed (user)** |
| D-017 | 2026-12-02 | Extra shallow reference trees `ref/android-5.1`, `ref/android-7.1` (art, libcore, bionic, build, …) approved | – | **agreed (user)** |
| D-018 | 2026-12-03 | **OpenGL ES 3.x → ES 2.0 translation layer** (EGL ES3 contexts, ES 3.0 entry points, GLSL ES 3.00→1.00 shader translation, honest capability reporting); ES3 advertised only to apps that require it. Design: [G1](spikes/G1-gles3-on-gles2.md) | none: 4.x GPUs are ES 2.0 only | agreed (user request) |
| D-020 | 2026-12-06 | **Device-independent kernel patch library `kernel-patches/`** (features per kernel line + Kconfig fragments + profiles + `ks` tool); device-specific kernel work stays in device trees; QEMU test kernels from profiles incl. Linux 3.4.113 (phone's series) | keep patches only in each device kernel tree | **agreed (user request)** |

## Risk register

| ID | Risk | Likelihood | Impact | Mitigation |
|----|------|-----------|--------|-----------|
| R1 | Rosetta can't run something critical (old JDK, old toolchain pieces, vsyscall-style old-binary quirks) | M | H | spikes S0.x first; fallback qemu-user for stragglers; OrbStack; then full QEMU emulation as last resort (no cloud) |
| R2 | 64-bit host port is bigger than expected (V8, RenderScript/llvm, WebKit generators, dalvik host tools) | H | H | disable non-essential host-built features (snapshots, preopt), exclude emulator/qemu, aim for `system.img` not feature-completeness first |
| R3 | Replacement ARM toolchain produces subtly different code/ABI vs. AOSP's | M | M | same GCC generation; compare `readelf -A`; run bionic tests on image |
| R4 | No good way to boot/test ARMv7 on M1 | M | M | x86 target in QEMU for framework work (Phase 3 spike); device later |
| R5 | App-compat ceiling is lower than hoped (minSdk ≥ 24, dex 037, WebView, GMS) | H | H | corpus-driven measurement early; communicate honest numbers; ART port now in scope (D-006); residual ceiling = 64-bit-only libs, GMS, WebView |
| R6 | "Light" budget violated by TLS/Conscrypt/SAF/fonts | M | M | per-patch weight measurement; prefer data refreshes; budgets in 00 |
| R7 | Disk/VM limits (VM image fills, virtiofs slowness) | L | M | named volumes, ccache cap, `docker system df` checks |
| R8 | Device closed-source (Marvell SoC, GPU blobs, RIL) blocks bring-up | H | H | defer; Phase 7 begins with feasibility study; ROM stays device-agnostic so it remains valuable for other devices |
| R9 | Sudo password shared in plain text in chat | – | L | not needed for this plan; user should rotate it |
| R10 | Upstream hosting changes (old tags/mirrors disappear) | L | M | keep `.repo` mirror of the 4.2.2 manifest projects once synced; record exact SHAs in `manifests/` |
| R11 | Newer ART/bionic/libcore need kernel features (seccomp-BPF, newer binder/ashmem, cgroups, …) the old device kernel lacks; vendor blobs (Marvell/Vivante/RIL) are built against the old bionic/libstdc++ ABI | H | H | spike A2 early; ABI-compat shims for blobs (A4); kernel feature gaps are closed with a kernel patch series (D-015); if a rung still cannot be supported, ship the highest runtime generation the kernel can |
| R12 | Footprint outgrows the budgets with ART + API 29 + WebView on 1 GB RAM | H | M | D-012 priority; measure each rung; `quicken`/`interpret-only` filters; log exceptions |
| R13 | Scale: effectively "Lollipop→Android 10 inside Jelly Bean"; calendar time may be years | H | H | ladder with a bootable, useful image at every rung; strict scope per rung |

## Answered by the user (2026-12-02)

Base = AOSP 4.2.2 (D-003). QEMU acceptable as last resort, cloud x86 not affordable (D-013). Apps = third-party, every
minSdk 17–29 (D-014). Footprint budgets accepted but below compatibility (D-012). ART port in scope (D-006). Gesture
navigation etc. wanted, opt-in (D-011). SoC is Marvell. Old kernel gets a patch series (D-015). Heavy optimisation (D-016).
Extra reference trees approved (D-017).

## Open questions

_(none right now)_


- **D-019 (2026-12-04, user):** start real-device work (Galaxy S III mini VE, GT-I8200, Marvell PXA986) now, in parallel with the QEMU compat work, possibly by another agent. Lowest-risk path first: our `/system` on the stock Samsung 4.2.2 kernel + blobs. Plan: `docs/DEVICE-BRINGUP-S3MINIVE.md`; agents coordinate in `docs/SHARED-NOTES.md`.
- **D-020 (2026-12-04, user):** division of work — device porting (device/vendor/kernel trees, flashing, on-device testing) by Gemini 4 Hydrogen + Antigravity; ROM internals and the QEMU harness by Claude. Coordination only through `docs/SHARED-NOTES.md`; separate build volumes.
- **D-021 (2026-12-04, user):** for the device, completeness of kernel/device/vendor sources beats security (old device). Chosen: zvihell goldenve3g device+kernel+vendor (+exFAT/F2FS from Koloses), TeamRegular lt02wifi-common cm-10.1 as the 4.2 reference (docs/DEVICE-SOURCES-I8200.md).
- **D-022 (2026-12-04, device-orchestrator):** Target hardware verified as **GT-I8200Q** (`goldenvess3g`, non-NFC, TUR `I8200QJVUAOI1`). Omit NFC (`nfc.PXA986.so`, `android.hardware.nfc.xml`) from `jbr_goldenve3g`; rewrite `fstab.pxa988` to AOSP 4.2.2 fstab v1 + `/etc/vold.fstab`; drop CM-11/KitKat shims (`BOARD_HAVE_PRE_KITKAT_AUDIO_BLOB`, `MR0/MR1_AUDIO_BLOB`, SELinux, `BOARD_WPA_SUPPLICANT_PRIVATE_LIB := lib_driver_cmd_mrvl`); supplement `v_zvihell` with missing blobs from the unpacked stock `I8200QJVUAOI1` `system.img`.
- **D-023 (2026-12-04, device-orchestrator):** Implement a clean-room Marvell SD8787 `libbt-vendor.so` (`device/samsung/goldenve3g/libbt/bt_vendor_mrvl.c`) instead of pulling Samsung's `bplus.default.so` (which links TouchWiz/EDM symbols such as `libedmnativehelper.so` and `c_isBTOutgoingCallEnabled`). Power control `dlopen`s `/system/lib/libMarvellWireless.so` (`bluetooth_enable`, `bluetooth_disable`, `bt_fm_force_poweroff`) to avoid `vendor/` `BUILD_PREBUILT` coupling, waits for `/dev/mbtchar0` (`ueventd`/`mbtchar_chmod`), releases with `MBTCHAR_IOCTL_RELEASE` (`_IO('M', 1)`), and sends the stock `0xFC1D`/`0xFC28`/`0xFC07` SCO HCI sequence. Include `e2fsck` in `goldenve3g.mk` `PRODUCT_PACKAGES` so `fs_mgr_mount_all` with `wait,check` sets `ro.crypto.state=unencrypted` and triggers `late_start` (`service sdcard`).
- **D-024 (2026-12-04, device-orchestrator):** Tune ERM vibrator patterns in `device/samsung/goldenve3g/overlay/frameworks/base/core/res/res/values/config.xml` (`config_keyboardTapVibePattern` = 60ms) rather than modifying `LatinIME`, and route Camera HAL ION buffer support through a ROM-side `MemoryHeapBase::mapion` (`#ifdef MRVL_HARDWARE`) change in `frameworks/native/libs/binder` (owned by `rom-agent` per D-020) rather than binary-patching prebuilt `camera.mrvl.so`.
- **D-025 (2026-12-04, device-orchestrator):** Force WebKit `TransferQueue` to use `CpuUpload` (`DEFAULT_UPLOAD_TYPE = CpuUpload` + ignoring `GpuUpload` in `setTextureUploadType`, guarded by `#ifdef MRVL_HARDWARE`) in `external/webkit` (`rom-agent` per D-020), matching stock Samsung `libwebcore.so`, because Vivante GC1000 (`libGLESv2_MRVL.so`/`gralloc.mrvl.so`) corrupts `256x256` tiles via `blitTileFromQueue()`'s FBO `glCopyTexSubImage2D` from SW-locked `GL_TEXTURE_2D` `SurfaceTexture`.
- **D-022 (2026-12-04, user):** ship F-Droid, Aurora Store and microG with the device ROM to ease on-device testing. Installed as user apps on first boot (4.2 system apps get no native-lib extraction; bundled libc++_shared.so versions would clash). microG signature spoofing via the standard opt-in `FAKE_PACKAGE_SIGNATURE` permission (dangerous). QEMU corpus product does not bundle them.

- **D-023 (2026-12-05):** Power menu gets a "Reboot" item (C63), shown always, by user request (report: "Reboot is missing"). Exception to the opt-in rule for new UI (D-012) because the user asked for it as a fix; it changes no app-visible behaviour.

- **D-026 (2026-12-14, performance round, user goal "make a modern app run smoothly on a very old device", everything allowed):** (1) **/data apps are AOT-compiled with `speed` again** (A79, reverses the A45 interpret-only workaround) because the root cause of the compiled-code crash was found and fixed (A78: ART 5.1 invoke-super sharpening; see BUILD-LOG 2026-12-13 night). Limit persist.jbr.aot.maxkb=131072 KB per apk, larger apks stay interpret-only on the device and can be compiled on a host (`scripts/perf/aot-install.sh`). Cost: oat 3-5x the dex (ChatGPT 300 MB, Telegram 94 MB), install-time compile minutes (ChatGPT 4.4 min on the phone, Telegram ~19 min), RAM: file-backed pages only; benefit: ChatGPT cold start 24 s -> 12.5 s. (2) **Dalvik heap + zram + KSM tuning is derived from MemTotal at boot** (`external/jbr-memtune`, device agnostic; a device opts in with the two init services `jbr_heaptune` (early-boot) / `jbr_memtune` and the package; `persist.jbr.memtune=0` disables the heap part). (3) Upstream ART fixes after 5.1.1_r38 are taken individually after triage (scripts/art/upstream-fixes, A81); changes of the oat format (W5) or boot-image content (W6) are NOT taken. (4) Real-world apps installed through Aurora Store (user approved anonymous login) are the compat test bed; `scripts/gap-scan-apk.py` lists missing API<=29 members, they are implemented by Haiku agents and reviewed here.
- **D-027 (2026-12-14, Haiku subagent, user request "apps reference platform theme attrs API 18-29"):** make the most used theme-level platform attrs resolvable on 4.2 framework-res: 33 attrs (ids identical to Android 10) explicit in public.xml, defined in attrs.xml, defaults only in Theme (dark) and Theme.Light (light): Holo look unchanged because no 4.2 framework code reads them (ShareActionProvider reads actionModeShareDrawable, already set). Selection by corpus ranking (`scripts/arsc-platform-attrs.py`), not the 40-60 target: only 11 theme-level missing attrs are in the top 60. View-only style keys and transition attrs are left padded (see result doc). Static checks only, build pending.
- **D-028 (2026-12-16, behaviour testing, goal "fix the misbehaving ones"):** `scripts/api-diff.py` "lenient" results (Android 10 throws IAE/ISE/NPE on bad input, we accept it; ~113 members) are **deliberately not fixed**: many compat stubs return placeholder values that a strict check would reject, so adding validation could crash apps that work today (rule 3: compatibility first). Also rejected: span type ids 27/28 without a `TextUtils` reader, `BulletSpan` radius 4 (changes 4.2.2 look), eager `Bundle.deepCopy` unparcel. Not fixable here: font metrics, CPU count, statsd, tzdata/ICU data differences.
