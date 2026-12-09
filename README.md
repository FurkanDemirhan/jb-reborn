# JB-Reborn — Android 4.2.2 with the ART runtime and Android 5–10 app compatibility

A custom ROM for the **Samsung Galaxy S3 Mini Value Edition (GT-I8200 / `goldenve3g`, Marvell PXA988, 1 GB RAM)** built from **AOSP 4.2.2 (Jelly Bean MR1)**.
It keeps the original **Holo** look and small footprint, but runs the **ART 5.1** runtime and carries a large compatibility layer so that **third-party apps written for Android 5–10 (minSdk 17–29) run**:
a Java 8 library (java.time, streams, `java.nio.file`, …), Android 5–10 framework APIs, native-library shims for modern NDK apps, a refreshed CA store and time-zone database, and many bug fixes.

`Build.VERSION.SDK_INT` stays **17** by design. Nothing newer than Android 10 is targeted.

## Status (2026-12-09)
* Latest image: **r27** (r26 + refreshed CA certificates). It boots on the phone and in QEMU.
* App corpus (375 open-source apps, run in QEMU): **~315 launch cleanly** (install + start + no crash + window in front); most of the rest need a real GPU (the emulator only has GLES 1), Bluetooth LE, or API 30+.
* Self-test suite (`tests/selftest`, ~80K lines, runs on the ROM itself): ~7,700 checks pass; known failures are tracked in `docs/HANDOFF.md`.
* **Known open bugs:** `StrictMath.*` natives return wrong values (`Math.*` is fine); a native crash in `OffsetDateTime`/`LocalDateTime.toInstant` after other java.time code ran; BLE stack missing; `android.icu` is only partly implemented.
* **Experimental. Flashing can brick your phone. You do it at your own risk.** Back up EFS/NVM/modem first.

## What is in this repository (and what is not)
This repo is the **umbrella**: it does not contain the AOSP source. Our changes are kept as patches and re-applied to a fresh `repo sync`.

| Path | What |
|---|---|
| `patches/<project>/*.patch` | our commits for each AOSP project (git-am format) — the source of truth |
| `overlay/` | files that belong to no AOSP git project |
| `kernel-patches/` | device-independent kernel patch library (kernel itself: upstream `zvihell/android_kernel_samsung_goldenve3g`) |
| `publish/` | manifests (`local_manifests/jbr.xml`, `manifests/default.xml`), `art/aosp-art.diff.xz` (the ART 5.1 tree as a diff), blob-extraction helper, secrets audit |
| `scripts/` | build/test tooling: `dsh` (container shell), `apply-patches`, `setup-aosp-art.sh`, `art/*` (ART build + image), `corpus-*`, `compat-selftest.py`, `subagent` (AI reviewer tooling) |
| `tests/selftest/` | on-device self-test suite |
| `corpus/` | the app test corpus lists and results |
| `docs/` | design, decisions, logs; **start with [docs/HANDOFF.md](docs/HANDOFF.md)** |

Not hosted: AOSP sources, reference trees, **Samsung proprietary blobs and flashable images** (extract the blobs from your own phone with `publish/extract-blobs.sh`), app APKs.
Related repo: device tree [`android_device_samsung_goldenve3g`](https://github.com/FurkanDemirhan/android_device_samsung_goldenve3g). Release assets (patch bundle, manifests, ART tree diff): see the *Releases* page.

## Build it yourself
1. Read **[docs/BUILD-ART-IMAGE.md](docs/BUILD-ART-IMAGE.md)** (step by step: `repo sync` → `scripts/apply-patches` → `scripts/setup-aosp-art.sh` → ART runtime build → system image → flash).
2. Requirements: Docker (on macOS via Colima + Rosetta; see [docs/01-build-environment.md](docs/01-build-environment.md)), ~200 GB disk (case-sensitive filesystem), 32+ GB RAM recommended, an x86_64 container (the 4.2.2 host tools are 32-bit-era; we ported them to x86_64).
3. All builds run **inside the container** (`scripts/dsh`). Never build on the host.
4. The recipe has been run step by step by the maintainer but **not yet replayed end-to-end on a clean machine** — please open an issue if a step fails.

## Testing
* QEMU (no phone needed): `scripts/art/qemu-art-cycle.sh`, app corpus `scripts/corpus-parallel.sh 4 TAG artifacts/qemu_art`, self-tests `scripts/compat-selftest.py --qemu`.
* Phone: `scripts/compat-selftest.py --phone` (adb), flashing method in `docs/SHARED-NOTES.md` ("recovery-adb").

## Contributing
Issues and PRs are welcome. Rules that keep the project coherent (`CLAUDE.md`): changes are commits on branch `jbr-dev` of the touched AOSP project exported with `scripts/export-patches`; every backport gets a row in `docs/04-backport-and-app-compat.md` with its RAM/size/boot cost; build failures go in `docs/BUILD-LOG.md`; priority is **app compatibility > Holo look > footprint**; nothing above Android 10; no secrets, IMEI/serials, blobs or keys in commits.

## License / notices
* Our code (scripts, tests, tools): **Apache-2.0** ([LICENSE](LICENSE)). Documentation: **CC BY 4.0** ([docs/LICENSE](docs/LICENSE)). Kernel patches: **GPL-2.0** ([kernel-patches/LICENSE](kernel-patches/LICENSE)).
* `patches/` and `overlay/`: derived from AOSP and other upstream projects; each file keeps its original license (mostly Apache-2.0), see [NOTICE](NOTICE).
* Android is a trademark of Google; this project is not affiliated with Google or Samsung. No Samsung proprietary files are included.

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

## Hard constraints (summary)
Base is AOSP 4.2.2 (Android 10 is reference only); Holo UI unchanged; footprint budgeted (1 GB RAM device); builds in Docker; priority app compatibility > Holo look > footprint (details: [docs/00-vision-and-scope.md](docs/00-vision-and-scope.md), [docs/06-risks-and-decisions.md](docs/06-risks-and-decisions.md)).
