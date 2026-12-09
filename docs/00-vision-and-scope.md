# 00 — Vision and scope

## Vision

Give old hardware (stuck on Android 4.2.2) a second life: a ROM that **looks and feels
exactly like 4.2.2**, stays as light as 4.2.2, but **runs today's apps** and has the
**practically useful features and fixes of newer Android**.

## What "all Android 10 features" means here

User direction (2026-12-02): **maximum compatibility, no matter how complex — including an ART port**;
almost every Android 10 feature is wanted (gesture navigation too, as opt-in). Some items stay hardware/kernel-bound
(Treble/HIDL, Vulkan, 64-bit userland, …). So the **triage rubric orders the work; it no longer refuses it**.
Features are ranked on:

| Axis | Question |
|------|----------|
| **App value** | Does it make real apps install/launch/work that otherwise would not? (highest weight) |
| **User value** | Does a user notice and want it (security, storage access, fonts, time zones, …)? |
| **Weight** | RAM / `/system` size / boot-time / CPU cost, especially on 1 GB RAM Cortex-A9 devices. |
| **Port cost** | How invasive is the port into 4.2.2 (S/M/L/XL)? |
| **UI invariance** | Can it be done without changing look & feel? |

Tiers: **A** = must (app compat + security), **B** = should (valuable, moderate cost),
**C** = could (nice, only if cheap), **X** = won't do (documented with reason).
Concrete list lives in [04](04-backport-and-app-compat.md).

## Priority order (user decision 2026-12-02)

1. **App compatibility** — every app that runs on Android 10, whatever its `minSdk` (API 17 → 29). Complexity is accepted.
   *(Interpretation to confirm: third-party apps of every API level; optionally also Android 10's own AOSP apps.)*
2. **Default look & feel unchanged** — new UI behaviour (gesture navigation, dark theme, …) is **opt-in, default off**.
3. **Footprint** — the budgets below are targets; the ART/libcore/API-29 work will exceed some of them. Exceptions are
   logged with measured cost instead of blocking the work. Idle RAM on a 1 GB device matters most.

## Goals

- **G1** Reproducible build of AOSP 4.2.2 on an M1 Mac using Docker + Rosetta (no QEMU for the build).
- **G2** x86_64-only host build of 4.2.2 (no 32-bit host binaries anywhere in the build).
- **G3** A device-agnostic image that boots (in a test harness) and passes a smoke suite.
- **G4** Run **all apps that run on Android 10, across minSdk 17–29**, measured on a fixed APK corpus (targets set in Phase 4).
- **G5** Security hygiene backports (TLS, CA roots, tzdata, selected library CVEs).
- **G6** Holo UI unchanged; light footprint (budgets below).
- **G7** Then: bring up the Galaxy S3 Mini VE (GT-I8200).
- **G8** Heavy memory/CPU engineering for a 1 GB RAM dual-core device, with compatibility as the invariant → [08](08-performance-and-memory.md).

## Non-goals

- A new *default* theme/launcher/Material look (gesture navigation, dark theme etc. are **opt-in**, default off).
- Treble/HIDL/Mainline, scoped-storage *enforcement*, SELinux enforcing (APIs present where apps need them; enforcement not required; revisit per device kernel).
- Supporting 64-bit-only apps (hardware is ARMv7).
- Google apps (microG *enablement* is in scope, Tier B).

## Footprint budgets (targets, confirmed 2026-12-02 but ranked below compatibility; baseline measured in Phase 3)

Measured against an unmodified AOSP 4.2.2 build of the same target:

| Metric | Budget |
|--------|--------|
| `/system` image size | baseline **+ ≤ 80 MB** |
| Idle RAM after boot (PSS, no user apps) | baseline **+ ≤ 10 %** |
| Cold boot time to launcher | baseline **+ ≤ 15 %** |
| New always-running services | **0** unless justified in the decision log |
| Added system apps | **0** unless required (e.g. DocumentsUI as a *replacement*, not an addition) |

## Success criteria for "ROM v1" (before any device work)

1. `lunch aosp_arm-userdebug` (or chosen target) builds from clean, in the container, on this Mac, reproducibly.
2. Boots in the test harness, passes smoke tests (boot, launcher, Settings, Browser, install APK, reboot).
3. Corpus (apps of API 17–29) install+launch and "no crash in 60 s" rates reach the target fixed at the Phase 4 baseline (aim: Android-10-like behaviour).
4. Footprint budgets above are met.
5. All our changes exist as an ordered patch series in `patches/`.
