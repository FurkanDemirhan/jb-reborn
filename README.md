# JB-Reborn — Android 4.2.2 with the ART runtime and Android 5–10 app compatibility

A custom ROM for the **Samsung Galaxy S3 Mini Value Edition (GT-I8200 / `goldenve3g`, Marvell PXA988, 1 GB RAM)** built from **AOSP 4.2.2 (Jelly Bean MR1)**.
It keeps the original **Holo** look (an Android 10 style look is optional) and small footprint, but runs the **ART 5.1** runtime and carries a large compatibility layer so that **third-party apps written for Android 5–10 (minSdk 17–29) run**:
a Java 8 library (java.time, streams, `java.nio.file`, …), Android 5–10 framework APIs, native-library shims for modern NDK apps, a refreshed CA store and time-zone database, and many bug fixes.

`Build.VERSION.SDK_INT` stays **17** by design. Nothing newer than Android 10 is targeted.

## Why this project exists
Phones like the Galaxy S3 Mini VE (2013, dual-core Cortex-A9, 1 GB RAM) still work: the screen, radio, battery and sensors are fine. What killed them is **software**: the vendor stopped at Android 4.2.2, and today most apps need Android 5+ (many need 8+), a newer TLS stack, current root certificates and a runtime that can execute modern code. Newer community ROMs rarely exist for such hardware (no kernel/GPU support, not enough RAM for a stock modern Android), so the phone ends up in a drawer.

JB-Reborn takes the opposite route to a "port": keep the **original, known-good base** (AOSP 4.2.2, the vendor kernel and GPU stack, the Holo UI, a small footprint) and **bring the modern world to it** — the ART 5.1 runtime with its optimizing compiler, a Java 8 library, Android 5-10 framework APIs, native-library shims and refreshed certificates/time zones.

**Why it matters**
* **Less e-waste, longer hardware life.** A usable second life for a device that would otherwise be thrown away; the same recipe applies to other old devices (the memory tuner, ART fixes and compat layer are device agnostic; only a small device tree is per-device).
* **Modern open-source apps on old phones.** F-Droid-style apps, messengers, a browser and even large apps run (the corpus has 375 apps, ~318 launch cleanly in the emulator), instead of "this app requires Android 5.0".
* **Security basics for old devices.** Current CA roots, TLS 1.3, time-zone data, and kernel security fixes can be backported without waiting for a vendor that no longer exists.
* **Access and affordability.** Cheap or hand-me-down hardware stays useful for students, schools and low-income users; no Google account or services are needed.
* **Privacy and independence.** The whole system is open source and inspectable, with no vendor telemetry, and it does not depend on a company's support window.
* **Compatibility as a method, not a hack.** Every change is a small patch with a reason, a cost (RAM/size/boot time) and a test; there is an on-device self-test suite (~10,000 checks) and an app corpus, and everything can be reproduced **in QEMU without a phone**. That makes the work reviewable and reusable.
* **Upstream-quality findings.** Along the way we found and fixed real ART 5.1 bugs (default-method dispatch, interface initialization, a wrongly sharpened `invoke-super`, ...) that affect modern R8-compiled apps and are documented so others can reuse them.
* **Preservation and learning.** It shows how far an old Android can be modernized with a small team, documents the pitfalls (build logs, decisions, performance numbers), and keeps a piece of mobile history running.

**What it is not:** it is not a modern Android (`SDK_INT` stays 17, apps that need a real GPU, Bluetooth LE or API 30+ features do not all work), and it is experimental — see the status below.

## Status (2026-12-25)
* **New: a second look, "Ten"**, beside Holo: Android 10 design in light and dark for the notification shade, Quick Settings with an edit page, volume panel, status bar, lock screen (swipe up), recents, home screen, Settings and system widgets, plus a settings hub for all ROM options. Holo stays the default and unchanged; in two measured runs each, Ten was as light as Holo (memory, start, scrolling). Switch: Settings > JB-Reborn > Look.

  ![Holo, then Ten light (home, notification shade, Settings) and Ten dark, photographed on the GT-I8200](docs/img/look-ten.jpg)
* Latest image: **r149** (phone: Samsung GT-I8200). Since r140: 24.4 -> 17.7 s start, 56 MB of camera memory shared with apps (test kernel), captions in `VideoView`, notification ranking (opt-in), more small Android 5-10 gaps closed. New since r102: TLS 1.3 (Conscrypt + BoringSSL) for apps, PDF rendering, autofill, notification channels, reply suggestions, media seek bar, VP9 / HEVC / Opus codecs, ordered language list, smart text selection, colour correction and greyscale, print services, runtime permissions as on Android 6 (opt-in), Smart Lock with a trusted Bluetooth device (opt-in), an own recovery and an installer. **Settings > JB-Reborn > Compatibility** chooses the API level apps see, off by default (`SDK_INT` stays 17). Also new: media sessions between apps, animated transitions between activities, gesture navigation and Quick Settings editing (opt-in), animated WebP, chat notifications with pictures, HEIF photos, hardened media parsers (223 of 1,158 damaged samples made the old ones fail, none the new ones), files and location better protected by the permissions.
* Fixed in r132: apps crashing on the first start after an update ("Messaging has stopped").
* App corpus (375 open-source apps, last full run in QEMU with an older image): **319 launch cleanly** (install + start + no crash + window in front). Of the 55 that do not, 21 run fine on the real phone (the emulator only has GLES 1), 3 need `java.lang.invoke` (not available on ART 5.1), 2 test the API level themselves (see the new setting), the rest are service-like apps, apps needing a real GPU / Bluetooth LE / API 30+, or network-only apps.
* Self-test suite (`tests/selftest`, ~80K lines, runs on the ROM itself): **10,772 checks pass, none fails** (r149); one crash of the test program itself in r138 has not come back and is not explained.
* **Known open gaps:** no BLE GATT / HID stack, `android.icu` only partly implemented, MediaBrowser binder protocol, no `java.lang.invoke`, no GPU acceleration for GLES 2 apps (software rendering).

### How much of Android 10 is there? (measured, not claimed)

![API and behaviour tracker](docs/img/api-tracker.svg)

*The picture is generated from the tracker data (`scripts/refresh-readme-tracker.sh`, then `publish/update-github.sh`); hover a bar segment on GitHub for the exact count.*
Numbers come from `scripts/api-tracker.py` (member lists of the Android 10 public API vs the built jars; full tables in `docs/api-tracker/SUMMARY.md`) and `scripts/api-diff.py` (the same call run on real Android 10 in the emulator and on the phone, results compared; details in `docs/api-tracker/BEHAVIOUR.md`).

| What | Result |
|---|---|
| Android 10 public API members with real code (methods, constructors, fields) | **99.2 %** of 54,270 (99.6 % of the 43,458 in scope for this phone; 99.7 % of those that corpus apps call; compile-checked, not all device-tested) |
| ... still a placeholder (compiles, returns a default value) | 0.5 % overall (0.4 % in scope, each with a written reason); judged from the compiled bytecode and a member-by-member check against the Android 10 source |
| Missing members | 0.4 % overall (0.1 % in scope); almost all are in areas this phone has no hardware or service for |
| Behaviour compared with real Android 10 (14,848 members called with the same arguments on both systems) | **12,140 give the same result**, 376 differ, 170 are lenient (we accept input that Android 10 rejects, on purpose), 139 differ only in how an object prints, 1,226 could not be tested, 793 ran without a comparable result, 4 timed out |
| Public API methods/constructors whose exact parameter list is missing | 4 in 4 classes (down from 199 on 2026-12-17) |
| What the 376 differences are | 355 are text formats, locale data, device settings or artefacts of the test; 11 are kept for old apps; about 10 are open; list in `docs/api-tracker/BEHAVIOUR.md` |

* **Experimental. Flashing can brick your phone. You do it at your own risk.** Back up EFS/NVM/modem first.

### Features of Android 4.3 - 10 (not just APIs)

![Feature tracker](docs/img/feature-tracker.svg)

386 user, system and developer features, each checked against this ROM: list in `docs/feature-tracker/features.csv`, summary and what to do next in `docs/feature-tracker/SUMMARY.md` (statuses come from the source and docs, not from testing each one on a device).

## What is in this repository (and what is not)
This repo is the **umbrella**: it does not contain the AOSP source. Our changes are kept as patches and re-applied to a fresh `repo sync`.

| Path | What |
|---|---|
| `patches/<project>/*.patch` | our commits for each AOSP project (git-am format) — the source of truth |
| `overlay/` | files that belong to no AOSP git project |
| `kernel-patches/` | device-independent kernel patch library (kernel itself: our fork [`FurkanDemirhan/android_kernel_samsung_goldenve3g`](https://github.com/FurkanDemirhan/android_kernel_samsung_goldenve3g), upstream source + `jbr_goldenve3g_defconfig`) |
| `publish/` | manifests (`local_manifests/jbr.xml`, `manifests/default.xml`), `art/aosp-art.diff.xz` (the ART 5.1 tree as a diff), blob-extraction helper, secrets audit |
| `scripts/` | build/test tooling: `dsh` (container shell), `apply-patches`, `setup-aosp-art.sh`, `art/*` (ART build + image), `corpus-*`, `compat-selftest.py`, `subagent` (AI reviewer tooling) |
| `tests/selftest/` | on-device self-test suite |
| `corpus/` | the app test corpus lists and results |
| `docs/` | design, decisions, logs; **start with [docs/HANDOFF.md](docs/HANDOFF.md)** |

Not hosted: AOSP sources, reference trees, **Samsung proprietary blobs and flashable images** (extract the blobs from your own phone with `publish/extract-blobs.sh`), app APKs.
Related repo: device tree [`android_device_samsung_goldenve3g`](https://github.com/FurkanDemirhan/android_device_samsung_goldenve3g). Release assets (patch bundle, manifests, ART tree diff): see the *Releases* page.

## Port it to your own device
JB-Reborn is meant to travel: only a small device layer is per-device. **[docs/PORTING.md](docs/PORTING.md)** is the step-by-step guide (is the device a candidate, backup, finding or *creating* sources for obscure devices, build, flash, bring-up, tuning), and
**[docs/PORTING-QUICKSTART-PROMPT.md](docs/PORTING-QUICKSTART-PROMPT.md)** is a prompt you can paste into an AI coding agent (Claude Code, Gemini CLI, ...) to run the whole process with you.
Helper scripts (read-only unless stated): `scripts/port/setup.sh` (checks your PC), `collect-device-info.sh` (fact sheet over adb, redacts serials/IMEI), `dump-partitions.sh` (backup, needs root/recovery),
`bootimg.py` (inspect/unpack boot.img, prints BoardConfig lines), `gen-device-tree.py` (draft device tree from the fact sheet).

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
Base is AOSP 4.2.2 (Android 10 is reference only); Holo UI unchanged by default (look "Ten" is opt-in); footprint budgeted (1 GB RAM device); builds in Docker; priority app compatibility > Holo look > footprint (details: [docs/00-vision-and-scope.md](docs/00-vision-and-scope.md), [docs/06-risks-and-decisions.md](docs/06-risks-and-decisions.md)).
