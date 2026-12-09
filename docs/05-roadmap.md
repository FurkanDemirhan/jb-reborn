# 05 — Roadmap

Effort is relative (S ≈ days, M ≈ 1–2 weeks, L ≈ several weeks, XL ≈ months), not a promise. Phases 2 and 4 hold most of the uncertainty.

| Phase | Name | Effort | Exit criteria |
|-------|------|--------|---------------|
| **0** | Host toolchain & spikes ✅ | S | Colima+Rosetta works; spikes S0.1–S0.7 recorded with results; D-004/D-005 settled |
| **1** | Builder image & sources ✅ | S–M | `docker/Dockerfile` builds; `aosp-4.2.2/` and trimmed `ref/android-10/` synced and sized; disk numbers recorded; `scripts/dsh` works |
| **2** | 64-bit host port → baseline build ✅ (system.img, 2026-12-02) | L (risk: high) | rungs R1–R5 of [02](02-host-64bit-port.md) green; `system.img` produced; zero 32-bit host binaries (audit script clean or each exception justified); patches exported & re-applicable on a fresh sync |
| **3** | Boot & test harness 🟡 (boots to Home, baseline recorded; smoke suite + reproducibility pending) | M | an image boots in some emulation (see below); smoke suite automated; **footprint baseline frozen** (size/RAM/boot) |
| **4** | Interim compat + corpus 🟡 (corpus, gap-scan, corpus-run tooling done; baseline run in progress) | M–L | corpus (API 17–29) + gap-scan; AC1 (minSdk), AC5/AC6 (certs/TLS/tz) done on Dalvik; baseline pass-rates recorded |
| **5** | **ART / runtime port** (ladder) | XL (risk: very high) | spikes A1–A4 done, generation ladder chosen; each rung boots in the harness with no corpus regression; native multi-dex works; then dex 037–039 + Java 8+ library coverage |
| **6** | Framework API 18→29 surface + features | XL (ongoing) | AC3 backlog worked down level by level; `SDK_INT` raised only when a level is complete; SAF, security lib refresh, **GLES 3→2 translation layer (G1, D-018)**, microG hook, WebView, opt-in gesture nav/dark theme |
| **7** | Device bring-up: Galaxy S3 Mini VE (Marvell SoC) | XL (risk: very high) | see [07](07-device-notes.md); kernel (+ patch series, D-015) + vendor blobs + HALs; the kernel-feature check (spike A2) starts **earlier**, during Phase 4–5 |

## Phase 3 detail: how do we run it without a device?

Apple M1 cannot execute 32-bit ARM natively, so *any* test of an ARMv7 image needs emulation (this is test-time only,
unrelated to the "no QEMU for building" goal). Options to evaluate in Phase 3 (spike P3.1):

1. **x86 generic target** (`aosp_x86`) built from the same tree, booted in QEMU x86_64 (TCG on M1) with AOSP's
   prebuilt goldfish/x86 kernel from `prebuilts/qemu-kernel` or Android-x86's 4.2 kernel — exercises *framework* work
   (all our Java/Dalvik/libcore changes) even though the real device is ARM. Needs the host 64-bit port to cover the x86 target too.
2. **ARM goldfish image in QEMU (TCG ARMv7)** — closest to the final device; kernel/board support is the hard part.
3. **Real device** — the ultimate test, but Phase 7.

Recommended start: option 1, add 2 if cheap. Native-code ARM-only paths (NEON etc.) are verified on the device later.

## First two weeks (concrete)

1. Get go-ahead → `brew install colima docker …`; run S0.1–S0.7; write results into `docs/BUILD-LOG.md`.
2. Write `docker/Dockerfile`, build image, run `scripts/dsh`.
3. `repo sync` 4.2.2 (depth 1); measure size; sync A10 trimmed list; measure.
4. Run `scripts/audit-prebuilts`; produce the "32-bit things we must replace" list; pick toolchain (H5) and JDK (H6).
5. Reach rung R2 (host tools build as 64-bit).

## Dependencies / order rules

- Phase 2 gates everything. No backport work before a baseline build exists.
- Tier A compat items (Phase 4) before Tier B/C features.
- Device work (Phase 7) starts only with: ROM v1 success criteria met (see [00](00-vision-and-scope.md)).
