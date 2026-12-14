# Night report 2026-12-14 - performance round ("make a modern app run smoothly on a very old device")

Device: GT-I8200Q (dual Cortex-A9, 851 MB usable RAM), app under test: ChatGPT 1.2026.335 (60 MB dex, R8/Kotlin/Compose) + Telegram 13.4.6, Aurora Store, F-Droid.

## Results (numbers: docs/OPTIMIZATION-LOG.md)
| area | before | after |
|---|---|---|
| App code | interpreter only (A45 workaround since 2026-12-07) | **AOT `speed` for every /data app**, ChatGPT cold start to usable UI **~24 s -> ~12.5-14 s** (CPU 31 s -> 16 s) |
| GC (ChatGPT, 60 s cold start) | 22 GCs, 749 ms pause, 11.4 s GC CPU | **10-15 GCs, ~320-440 ms pause, 3.5-6.4 s GC CPU** (heapmaxfree 8m -> 16m via jbr_memtune) |
| Compat | Telegram, ChatGPT crashed or missed APIs | Telegram launches; ~60 API classes/members added in 3 batches (API <= 29) |
| Stability of compiled code | unknown (A45 hid a real compiler bug) | device corpus sample (125 apps, compiled): 116 clean, the 4 fatals all fail in the interpreter baseline too (okhttp5 SDK check, MethodHandles, huge bitmap OOM, XML font) = **0 regressions** |

## The important finding (A78)
ART 5.1's Quick compiler turned `invoke-super A.m()` into a direct call to A.m even when the real super class overrides m (R8 emits references to a higher ancestor). Found by delta-debugging a crash with the new per-method AOT lists (A77, `scripts/perf/bisect.py`): 98K classes -> class `jtm0` -> method `put`. Fix = 6 lines in `compiler_driver-inl.h` (A78). Also: **the ART Makefile has no header dependencies** (touch the .cc files after editing a header).

## What was built / changed (all committed, patches exported)
- ART: A77 (JBR_COMPILE_INCLUDE/EXCLUDE), A78, A79 (installd compile policy: `speed`, <=128 MB apk, -Xmx384m), A80 (dex2oat not an LMK victim), A81 (7 upstream ART fixes applied, 1 rejected after it broke ChatGPT: `scripts/art/upstream-fixes[-disabled]`), C80 (GlobalSign R1 root for microG's Conscrypt).
- `external/jbr-memtune` (device agnostic): Dalvik heap props scaled to RAM at `early-boot`, zram = 3/8 RAM, KSM, Samsung RTCC trigger if present. A new device = 2 init services + 1 package line. NOTE init service names must be <= 16 chars; the property service starts after post-fs-data.
- Tools: `scripts/perf/` (ready.sh, gcstats.sh, aot-install.sh, aot-trial.sh/bisect.py, swap-oat.sh, scrollfps.sh = smoke only because 4.2.2 `input swipe` has no duration), `scripts/art/aot-app.sh`, `scripts/gap-scan-apk.py`, `scripts/recovery/compose-boot.py` (boot flash with the self-built KSM kernel + a new ramdisk).
- Recovery work from the evening: custom recovery v2 works (docs/CUSTOM-RECOVERY.md).
- Agents: 2 research/triage rounds (ART upstream fixes A/B), 3 API-gap implementation batches. Their reports: docs/subagents/reviews/.

## Open items / next
1. Nothing is published: GitHub copy is from 2026-12-09; needs a token. `publish/art/aosp-art.diff.xz` must be regenerated before publishing (command in HANDOFF).
2. camera2 additions of API batch 2 were reverted (doclava error 110/111); redo through `scripts/camera2/build-overlay.py` with @hide members.
3. First launch after a boot-image change compiles the app on the phone (ChatGPT ~4.5 min, Telegram ~19 min, blocks the first launch); a background re-dexopt service would hide that.
4. Not done: sustained-scroll frame pacing measurement, W5/W6 upstream fixes, java.lang.invoke, okhttp5 (SDK_INT policy), XML fonts.
