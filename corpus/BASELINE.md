# Corpus baseline — stock AOSP 4.2.2 (our build, `jbr_qemu_arm`, QEMU) — 2026-12-02

Run: `python3 scripts/corpus-run.py --tag baseline-4.2.2` → `corpus/run-baseline-4.2.2.json`; screenshots `artifacts/shots/corpus-baseline-4.2.2/`.
Corpus: 84 open-source F-Droid apps (`corpus/corpus.json`), minSdk 14–29, ARMv7-compatible.

| Result | Apps |
|---|---|
| installed | **12 / 84 (14 %)** |
| `INSTALL_FAILED_OLDER_SDK` | 72 |
| installed apps that launched without a crash (`monkey` launch + `logcat *:E`) | 12 / 12 (one has no launcher activity: `com.brentpanther.ethereumwidget`) |

| minSdk | apps | installed |
|---|---|---|
| 14 | 2 | 2 |
| 15 | 2 | 2 |
| 16 | 2 | 2 |
| 17 | 6 | 6 |
| 18 | 6 | 0 |
| 19 | 7 | 0 |
| 20 | 1 | 0 |
| 21 | 8 | 0 |
| 22 | 6 | 0 |
| 23 | 8 | 0 |
| 24 | 8 | 0 |
| 25 | 4 | 0 |
| 26 | 8 | 0 |
| 27 | 4 | 0 |
| 28 | 6 | 0 |
| 29 | 6 | 0 |

Reading: **the `minSdkVersion` gate is the only thing between stock 4.2.2 and 72 apps**; every app whose minSdk ≤ 17 installs and starts. What happens after the gate is lifted (NoSuchMethodError, multi-dex, dex 037+, missing classes) is the next measurement — see docs/HANDOFF queue item 3.
Visual check: `org.secuso.privacyfriendlyruler` renders its Welcome dialog and ruler correctly (screenshot in `artifacts/shots/`). The "non-black %" column is not a quality measure for dense UIs.

## Progress log (same 84-app corpus, QEMU harness)

| run | change | installed | **clean** (installs, launches, no fatal exception) | apps |
|---|---|---|---|---|
| `baseline-4.2.2` | stock 4.2.2 build | 12 | 12 | 84 |
| `ac1` | + AC1 minSdk gate lifted (ro.jbr.compat.maxminsdk) | 17 | 15 | 84 |
| `ac15` | + AC15 JAR signatures: SHA-2 digests, signature-algorithm lookup, authAttrs fix; + AC4 dex header 037/038/039 | 48 | 23 | 84 |
| `ac3a` | + first API backports (Trace, View.isLaidOut…, StandardCharsets, JSONArray(Object)) + verifier ctor rule | 70 | 27 | 84 |
| `ac3b` | + BaseBundle split, Objects, getSystemService(Class) | 70 | 28 | 84 |
| `ac3c` | + isLowRamDevice, Locale.toLanguageTag, Context.getColor/getCodeCacheDir, Resources(theme), View elevation, WebKit pieces… | 70 | 31 | 84 |
| `ac2` | + AC2 multi-dex (<apk>!classesN.dex through Dalvik, dexopt, installd, PMS, DexPathList) | 70 | 31 | 84 |
| `ac2b` | + Unsafe.theUnsafe, TypedArray theme-attr leniency | 70 | 32 | 84 |
| `ac4` | + Dalvik default-method vtable copies (blocked by resolver) | 70 | 32 | 84 |
| `ac4b` | + resolver accepts non-abstract interface methods: **default interface methods work** | 70 | 32 | 84 |
| `ac3d` | + WindowInsets, ViewOverlay, Window bar colours, ImageView tint, LocaleList, Configuration.getLocales, AppOpsManager, DIRECTORY_DOCUMENTS | 70 | 33 | 84 |
| `ac11` | + **AC11 APK Signature Scheme v2 verification** | 84 | 34 | 84 |
| `ac3e` | + Drawable tint/outline APIs, Outline/ViewOutlineProvider, wrapper hashCode statics, MultiDex overload, Activity multi-window | 84 | 34 | 84 |
| `ac3f` | + **VectorDrawable** (API 21) + 18 framework attribute ids (aapt public-padding) | 84 | 34 | 84 |
| `ac3g` | + StateListAnimator, Handler.createAsync, Network/NetworkCapabilities/NetworkCallback, runtime-permission entry points, View tint, theme-attr ColorStateList leniency | 84 | 35 | 84 |
| `ac3h` | + RippleDrawable (static), more API entry points; userdata still 256 MB | 83 | 34 | 84 |
| `ac3i` | + RippleDrawable as LayerDrawable (fixes MaterialButton VerifyError). **Harness artefact:** 13 apps `INSUFFICIENT_STORAGE` (userdata.img was stale = still 256 MB, and `system_server` keeps uninstalled APKs pinned: ~2.4 MB/app until reboot). Among the 71 that installed: 35 clean, nothing newly crashing vs ac3g | 71 | 35 | 84 |
| `ac3j` | + ~2,100 default-behaviour API 18–29 method stubs (`api-stubgen`), PathInterpolator/Size/SizeF; userdata really 512 MB, pristine /data per run (installs back to 84/84) | 84 | 35 | 84 |
| `ac3k` | + stubgen v2 (nested-class fix, hidden-type acceptance, `@hide`) — no app flips: the blockers moved from missing methods to verifier/VM and missing classes | 84 | 35 | 84 |
| `ac3l` | + Dalvik verifier leniency (sub-int types, unresolved catch types, multi-dim `filled-new-array`), static interface methods, `ReflectiveOperationException` | 84 | 37 | 84 |
| `ac3m` | + ~960 class stubs in `framework-compat.jar`, abstract-class/ctor stubs, `Path.op`, JobScheduler/Bluetooth/Telecom services; LibreTube joins the corpus (85 apps) | 85 | 38 | 85 |
| `ac3n` | + ambient-theme drawables, WindowInsets API 29, relocation of webkit/opengl/… to the compat jar, `libGLESv3` loader stub, enum/Build/View fields | 85 | 46 | 85 |
| `ac3o` | + more A10 promoted classes, Java 8 *as boot jar* (never loaded: dexopt SIGSEGV — redesigned in ac3p), field stubs, fake SD | 85 | 51 | 85 |
| `ac3q2` | C10+C11 image (Autofill/camera2, StaticLayout.Builder, StatFs, ?attr tolerance, Settings fallback) + merged Java 8 core; `--fast` run (46 carried from ac3o, 49 tested; ac3q itself was cut at 25/95 by a shutdown) | 95 | 61 | 95 |
| `ac3r` | C12: native ABI shims (33/33 native apps resolvable), invoke-super→default fix, 64K/256K Dalvik stacks, java.time interop, SQLite 3.22, Settings/telecom intent fallback, adaptive-icon, ofArgb | 95 | 71 (61 with the app window in front) | 95 |
| `ac3s` | C13 (`--fast` vs ac3r: 66 carried, 29 tested): action-bar tolerance, own-account visibility, mutable getMatrix, android.icu subset, G1.2 | 95 | 75 (fm.helio counts but exits without a window) | 95 |
| `ac3t` | C14 (`--fast` vs ac3s): state-query stubs with real answers, ProcessBuilder.Redirect | 95 | 75 | 95 |
| `ac3u` | C15 image (public resource ids, Compose text, setFactory2, factory stubs, nio.file, libc batch 2, NMS race); first full 112-app run (FAT32 corpus disk) | 112 | 86 | 112 |
| `ac3v` | C16–C25 (J1d Java 8 concurrency, verifier soft-fail, constructors, 220 promoted A10 classes, audio stack, PackageInstaller, ShortcutManager, AndroidKeyStore + AES-GCM, Dalvik optimizer fix); fast mode vs ac3u (81 carried, 31 tested). Fixed 12 (Organic Maps, Home Assistant, Breezy Weather, LibreTube, Aurora, Fossify ×3, org.tasks, satunes, clauncher, tmtlauncher), 0 regressions; 86 with own window | 112 | 98 | 112 |
| `ac3w` | C26 (attr ids API 22–29, J1e, Toolbar, ImageReader, named groups, OEM code pages); fast vs ac3v (86 carried, 26 tested). Fixed calculatorYou, cofi; 0 regressions; 88 with own window | 112 | 100 | 112 |
| `ac3x` | C27–C29 (in-process media session, Conscrypt names/SNI, Closeable, GCM nonce + AAD, Dalvik `<init>` resolution, AccountManager own authenticator, bind `::`, Theme.getResources, usage-ranked bodies); fast vs ac3w (88 carried, 24 tested); ACRA-caught crashes now count (Amaze). Fixed ttrss, noice, keepnc, wattz, Mastodon, KDE Connect, threads.server; 96 with own window | 112 | 106 | 112 |
| `ac3y` | C30 (J1f Stream.of/sorted/Arrays.stream/setAll, chmod symbolic modes); fast vs ac3x (ac3y: 107/112 clean, 97 with own window) | 112 | 107 | 112 |

Reading: **installs 12 → 84 / 84 (100 %)**, clean 12 → 35 / 84 (42 %). Every app now installs; what is left are runtime gaps (vector drawables, remaining API classes, Java 8 library statics, native linker).
Security checks of the new v2 verifier (`artifacts/logs/B4-v2-negative.log`): untouched APK installs; a flipped byte in an entry → `NO_CERTIFICATES`; in the signing block → `NO_CERTIFICATES`; in the EOCD offset → `INVALID_APK`.
Crash causes per run: `python3 scripts/crash-report.py <tag>` → `corpus/CRASHES-<tag>.md`.

Harness rules learnt (2026-12-03): `build-qemu-images` now deletes the stale `userdata.img` so the 512 MB size takes effect and keeps `userdata.pristine.img`; `corpus-run.py` starts every run from that pristine copy (`cp -c`) and logs `data_free_mb` per app.

2026-12-03: LibreTube (`com.github.libretube` 32.1, minSdk 26 / targetSdk 36, 3 dex, no native libs, official GitHub release; `corpus/extra.json`) joins the corpus from run `ac3m` on (85 apps).


2026-12-03: corpus extended to **112 apps** with 17 well-known modern apps (VLC, Element, Organic Maps, Tusky, KeePassDX, Fossify Gallery/Calendar/Notes, Breezy Weather, Aurora Store, Material Files, Binary Eye, Mastodon, Gotify, Home Assistant, AnkiDroid, Conversations — armeabi-v7a or pure-Java builds from f-droid.org, `corpus/extra.json`). Runs from `ac3u` on use 112.

2026-12-04: **corpus extension staged, not active**: `corpus/extra2.json` = 40 F-Droid apps (minSdk 21–29, ARMv7-compatible, ≤ 25 MB; the most recently updated app per minSdk stratum from the 2026-12-02 index-v1; 221 MB, downloaded sha256-verified to `corpus/staging/` from https://f-droid.org/repo/). Activate between runs with `scripts/corpus-add-extra.py corpus/extra2.json` (the next run is then 152 apps; do a full, non-fast run once).
