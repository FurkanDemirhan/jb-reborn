# JB-Reborn (working codename) — Android 4.2.2 with modern app compatibility

> Status (2026-12-02): **Phase 0–2 done, Phase 3 mostly done.** AOSP 4.2.2 builds a full `system.img` on this Mac in a Rosetta container with an x86_64-only host (`scripts/dsh /work/scripts/jbr-make`) and **boots to the Holo home screen** on a QEMU Cortex-A9 harness (see `docs/img/boot-home-4.2.2-qemu.png`). Next: smoke suite + reproducibility, then Phase 4+. Reference trees synced: Android 10 / 5.1 / 7.1 (shallow, ~8 GB).

A custom ROM based on **AOSP Android 4.2.2 (Jelly Bean MR1)** that keeps the
original Holo look, feel and light footprint, while backporting the
as much of **Android 10** as is feasible (including an **ART** port) and — above all — making **every app that runs on Android 10 (API 17–29) run**.

The first goal is a **device-agnostic ROM** built on an Apple Silicon Mac.
Device bring-up (Samsung Galaxy S3 Mini Value Edition, GT-I8200) comes after
the ROM works. See [docs/07-device-notes.md](docs/07-device-notes.md).

## Hard constraints

| # | Constraint |
|---|-----------|
| C1 | Base is AOSP 4.2.2. Android 10 is **reference only** (never built, never merged wholesale). |
| C2 | UI/UX/graphics stay the same (Holo). No re-theming, no new chrome. |
| C3 | Stay light: RAM, boot time and `/system` size are budgeted (see vision doc). |
| C4 | Build runs in Docker on macOS (M1 Max) via **Rosetta 2, not QEMU**. |
| C5 | Android 10 reference is **shallow** (depth 1, only the projects we need). |
| C6 | Everything lives on this case-sensitive APFS volume (`/Volumes/Android-Source`). |
| C7 | Priority: **app compatibility** (ART port allowed, any complexity) > **default Holo look** (new UI such as gesture nav is opt-in) > **footprint**. |

## Documents (read in this order)

0. **[docs/HANDOFF.md](docs/HANDOFF.md) — start here: state, commands, next tasks**
1. [docs/00-vision-and-scope.md](docs/00-vision-and-scope.md) — goals, non-goals, success metrics
2. [docs/01-build-environment.md](docs/01-build-environment.md) — Colima + Rosetta + container, Phase-0 spikes
3. [docs/02-host-64bit-port.md](docs/02-host-64bit-port.md) — making 4.2.2 build with an x86_64-only host (the core technical risk)
4. [docs/03-source-strategy.md](docs/03-source-strategy.md) — what we clone, how shallow, disk budget, patch workflow
5. [docs/04-backport-and-app-compat.md](docs/04-backport-and-app-compat.md) — feature triage and how apps will actually run
6. [docs/05-roadmap.md](docs/05-roadmap.md) — phases, exit criteria
7. [docs/06-risks-and-decisions.md](docs/06-risks-and-decisions.md) — risk register, decision log, open questions
8. [docs/07-device-notes.md](docs/07-device-notes.md) — S3 Mini VE facts (deferred work)
9. [docs/08-performance-and-memory.md](docs/08-performance-and-memory.md) — 1 GB RAM engineering, optimisation rules
10. [docs/BUILD-LOG.md](docs/BUILD-LOG.md) — build failures and fixes; [docs/OPTIMIZATION-LOG.md](docs/OPTIMIZATION-LOG.md) — optimisation results

## Directory layout (target)

```
/Volumes/Android-Source
├── README.md, CLAUDE.md
├── docs/                 plans and logs (this folder)
├── docker/               Dockerfile + compose/run helpers
├── scripts/              host-side helper scripts (dsh, sync, audit, export-patches)
├── manifests/            repo local_manifests (A10 trimmed project list, etc.)
├── patches/              exported patch series per project (the source of truth for OUR changes)
├── overlay/              files that belong to no AOSP git project (device/jbr/…), applied by scripts/apply-overlay
├── corpus/               test APK corpus + gap-analysis output
├── artifacts/            built images (system.img, boot.img, ...) copied out of the container
├── aosp-4.2.2/           the real tree we build (created in Phase 1)
└── ref/android-10/       shallow, read-only reference tree (created in Phase 1)
```

`out/` and `ccache` are intentionally **not** here by default; they live in
Docker named volumes (fast ext4 inside the VM). Decision D-004.

## Host facts (measured 2026-12-02)

macOS 27.2.1, Apple M1 Max, 10 cores, 64 GB RAM, ~504 GB free on the volume,
Rosetta installed, Homebrew present, Docker/Colima **not** installed,
Xcode installed.
