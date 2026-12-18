# API Compat Decisions Needed (from 2026-12-15 apiscan)

Items flagged `"decision needed"` in [apiscan/README.md](file:///Volumes/Android-Source/docs/subagents/reviews/apiscan/README.md) plus `r-attr-public`. None of these are missing-method crashers by themselves (primitive/String constants are inlined by `javac` into APKs built against Android 5–10); the real issue in each case is **semantic or bitmask divergence** between Android 4.2.2 internals and Android 10.

---

## Summary Table

| # | Item | Current 4.2.2 Value | Android 10 Value | Recommendation | Needs rebuild? |
|---|---|---|---|---|---|
| 1 | `ApplicationInfo` `FLAG_EXTRACT_NATIVE_LIBS` / `FLAG_HARDWARE_ACCELERATED` | bits 28 (`FLAG_CANT_SAVE_STATE`), 29 (`FLAG_FORWARD_LOCK`) | `FLAG_EXTRACT_NATIVE_LIBS = 1<<28`, `FLAG_HARDWARE_ACCELERATED = 1<<29` | **HOLD / Keep separate** unless retired (`BackupManagerService` reads bit 29) | framework + services |
| 2 | `PermissionInfo.PROTECTION_MASK_FLAGS` | `0xf0` | `0xfff0` (deprecated) | **KEEP `0xf0`** (`PackageParser` rejects non-signature flags; widening risks install failures) | framework |
| 3 | `View.DRAG_FLAG_GLOBAL` (+ `DragState`) | `1` | `256` (`1` = `DRAG_FLAG_GLOBAL_URI_READ`) | **RECOMMEND YES**: update `DRAG_FLAG_GLOBAL = 256` and accept `(256 \| 1)` in `DragState` | framework + services |
| 4 | `WindowManager.LayoutParams` `FLAG_TRANSLUCENT_STATUS` / `NAVIGATION` | `0x04000000` (`FLAG_SLIPPERY`), `0x08000000` (`FLAG_NEEDS_MENU_KEY`) | `FLAG_TRANSLUCENT_STATUS = 0x04000000`, `NAVIGATION = 0x08000000` | **DO NOT add constants** as-is; optionally guard translucent apps against `FLAG_SLIPPERY` in `InputWindow`/`WindowManagerService` | framework + inputflinger (`services/input`) |
| 5 | `r-attr-public` (`android.R.attr` 82 attrs + 11 private -> public IDs) | 11 attrs in private padding (`switchStyle`, `numberPickerStyle`, etc.) | A10 public IDs (`0x010103cd..0x01010606`, `switchStyle = 0x0101043f`) + `layout_marginHorizontal/Vertical` | **RECOMMEND APPLY** when ready for full clean `framework-res` + APK rebuild (staged in [r-attr-public](file:///Volumes/Android-Source/artifacts/gemini-staging/r-attr-public/README.md)) | full clean `framework-res` + all system APKs |
| 6 | `AudioManager.STREAM_ACCESSIBILITY` (`10`) | `AUDIO_STREAM_CNT = 10` (indices `0..9`; `ensureValidStreamType` throws on `>= 10`) | `10` | **KEEP OUT / SKIP** (or remap to `STREAM_MUSIC` only if an app crashes on `setStreamVolume(10, ...)`) | framework |
| 7 | `ExifInterface` post-JB `TAG_*` keys | `jhead` native parser supports 22 JB tags only; unknown keys return `null` | ~100+ `TAG_*` keys | **KEEP OUT / SKIP** unless corpus app needs a specific tag; adding constants alone returns `null` for EXIF fields | framework (and/or pure-Java parser) |
| 8 | `Notification.Builder` standard `EXTRA_*` keys | Never written to `n.extras` (only `jbr.category`) | Populated in `n.extras` (`EXTRA_TITLE`, `EXTRA_TEXT`, etc.) | **DONE (staged)** in `notif-extras-active-fragment-callbacks/` for `r87` | framework (`r87`) |

---

## Details, Risks & Exact Code Citations

### 1. `ApplicationInfo`: `FLAG_EXTRACT_NATIVE_LIBS` & `FLAG_HARDWARE_ACCELERATED` (bits 28–29)
- **Where**: [ApplicationInfo.java:325,338](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/content/pm/ApplicationInfo.java#L325-L338), [PackageParser.java:992,1897-1901](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/content/pm/PackageParser.java#L992), [BackupManagerService.java:2675](file:///Volumes/Android-Source/aosp-art/frameworks/base/services/java/com/android/server/BackupManagerService.java#L2675).
- **Conflict**:
  - Bit 28 (`1<<28 = 0x10000000`): 4.2.2 `FLAG_CANT_SAVE_STATE` vs A10 `FLAG_EXTRACT_NATIVE_LIBS`. (`PackageParser.java:1897` sits inside `if (false)`, so `FLAG_CANT_SAVE_STATE` is dead in parsing, though still read at lines 2264/2597/2864.)
  - Bit 29 (`1<<29 = 0x20000000`): 4.2.2 `FLAG_FORWARD_LOCK` vs A10 `FLAG_HARDWARE_ACCELERATED`. `PackageParser.java:992` sets bit 29 on forward-locked packages, and `BackupManagerService.java:2675` skips backup whenever `(app.flags & FLAG_FORWARD_LOCK) == 0` is false.
- **Risk if added blindly**: Any code checking `(ai.flags & FLAG_HARDWARE_ACCELERATED)` collides with forward-lock semantics; conversely, if anything later sets `FLAG_HARDWARE_ACCELERATED` on `ai.flags`, ADB/app backup silently disables for that app.
- **Recommendation**: **Hold**. Keep them out unless an app queries `ApplicationInfo.FLAG_EXTRACT_NATIVE_LIBS` / `FLAG_HARDWARE_ACCELERATED` via reflection or checks `flags` at runtime. (Even if exposed later, `FLAG_CANT_SAVE_STATE` / `FLAG_FORWARD_LOCK` should first be retired or moved to `jbr` internal bits.)

### 2. `PermissionInfo.PROTECTION_MASK_FLAGS` (`0xf0` -> `0xfff0`)
- **Where**: [PermissionInfo.java:79](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/content/pm/PermissionInfo.java#L79), [PackageParser.java:1601-1611](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/content/pm/PackageParser.java#L1601-L1611).
- **Conflict**: 4.2.2 defines `PROTECTION_MASK_FLAGS = 0xf0` (only `system = 0x10`, `development = 0x20`). A10 uses `0xfff0`.
- **Risk if widened**: At `PackageParser.java:1603`, any custom `<permission>` with flag bits `>= 0x100` (instant, runtime_only, installer, etc.) and a non-`signature` base fails parsing with `INSTALL_PARSE_FAILED_MANIFEST_MALFORMED` if `PROTECTION_MASK_FLAGS` is widened without updating `PackageParser` / `attrs_manifest.xml` rules. Conversely, A10 apps calling `PermissionInfo` compile with `0xfff0` inlined.
- **Recommendation**: **Keep `0xf0`** (`gap-g05` notes widening requires auditing manifest permission parsing; zero gain for app compat to widen alone).

### 3. `View.DRAG_FLAG_GLOBAL` (`1` vs `256`)
- **Where**: [View.java:3098](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/view/View.java#L3098), [DragState.java:213,314](file:///Volumes/Android-Source/aosp-art/frameworks/base/services/java/com/android/server/wm/DragState.java#L213).
- **Conflict**: 4.2.2 uses `DRAG_FLAG_GLOBAL = 1`. A10 uses `DRAG_FLAG_GLOBAL = 256` (`1<<8`), while bit `1` in A10 is `DRAG_FLAG_GLOBAL_URI_READ`.
- **Impact today**: An A10-compiled app calling `startDragAndDrop(..., View.DRAG_FLAG_GLOBAL)` passes literal `256`. `DragState.java:213,314` tests `(mFlags & View.DRAG_FLAG_GLOBAL) == 0` (bit 0 = `1`), so A10 cross-app drags silently fall back to local-only (`!global`).
- **Risk if changed**: Setting `DRAG_FLAG_GLOBAL = 256` alone would break any 4.2.2-compiled system/legacy APK passing `1` if `DragState` stops matching `1`.
- **Recommendation**: **Approve change**: set `View.DRAG_FLAG_GLOBAL = 256` (and add `DRAG_FLAG_GLOBAL_URI_READ = 1`, `WRITE = 2`, `PERSISTABLE = 64`, `PREFIX = 128`), **and** in `DragState.java:213,314` check `(mFlags & (View.DRAG_FLAG_GLOBAL | 1)) == 0`. That handles A10 apps passing `256` *and* keeps legacy 4.2.2 callers passing `1` working.

### 4. `WindowManager.LayoutParams`: `FLAG_TRANSLUCENT_STATUS` (`0x04000000`) & `FLAG_TRANSLUCENT_NAVIGATION` (`0x08000000`)
- **Where**: [WindowManager.java:779,792](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/view/WindowManager.java#L779-L792), [Window.java:757](file:///Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/view/Window.java#L757), [InputWindow.h:64-65](file:///Volumes/Android-Source/aosp-art/frameworks/base/services/input/InputWindow.h#L64-L65), [InputDispatcher.cpp:4401-4402](file:///Volumes/Android-Source/aosp-art/frameworks/base/services/input/InputDispatcher.cpp#L4401-L4402).
- **Conflict**:
  - `0x04000000` (`1<<26`): A10 `FLAG_TRANSLUCENT_STATUS` == 4.2.2 `FLAG_SLIPPERY` (causes touches to slip out of foreground window in `InputDispatcher.cpp:4402`!).
  - `0x08000000` (`1<<27`): A10 `FLAG_TRANSLUCENT_NAVIGATION` == 4.2.2 `FLAG_NEEDS_MENU_KEY` (`Window.java:757` + `InputWindow.h:65`).
- **Risk**: Because modern apps inline `0x04000000` / `0x08000000` from SDK 19+, apps calling `window.addFlags(FLAG_TRANSLUCENT_STATUS)` already trigger `FLAG_SLIPPERY`! Simply adding the constants doesn't fix that collision unless `FLAG_SLIPPERY` / `FLAG_NEEDS_MENU_KEY` are shifted or gated (`@jbr` compat flag stripping or native `InputWindow` bit remapping).
- **Recommendation**: **Do not add constants alone**. If corpus apps misbehave on touch inside edge-to-edge / translucent-status-bar activities, decide separately whether to strip/remap bits `0x04000000` & `0x08000000` in `PhoneWindow` / `WindowManagerService`.

### 5. `r-attr-public` (`android.R.attr` 82 public IDs + `layout_marginHorizontal/Vertical`)
- **Where**: Staged in [artifacts/gemini-staging/r-attr-public/](file:///Volumes/Android-Source/artifacts/gemini-staging/r-attr-public/README.md) (`public.xml`, `attrs.xml`, `ViewGroup.java`).
- **What changes**: Moves 11 existing private 4.2 attrs (`switchStyle = 0x0101043f`, `numberPickerStyle`, `preferenceFragmentStyle`, `actionModeFindDrawable`, `actionModeWebSearchDrawable`, `stackViewStyle`, `timePickerStyle`, `bitmap`, `hotSpotX`, `hotSpotY`, `selectionDividerHeight`) from JBR's private padding block to Android 10 public IDs, plus adds 71 new public `attr` IDs (`layout_marginHorizontal/Vertical` wired in `ViewGroup.MarginLayoutParams`).
- **Risk**: Shifts the resource IDs of those 11 existing private attrs. Requires a **full clean `framework-res` + all system APKs rebuild** (not an incremental `framework`-only make). Any third-party APK reading `android.R.attr` via `Resources` or style overrides (`switchStyle`, etc.) benefits; no prebuilt `/system` binary APKs should hold stale 4.2 private `com.android.internal.R.attr` IDs unless an OEM prebuilt binary APK in `vendor/` references one of those 11 internal IDs.
- **Recommendation**: **Approve for a clean full image build** (after `art86` / `p86b` / `r87` settle).

### 6. `AudioManager.STREAM_ACCESSIBILITY` (`10`)
- **Where**: [audio.h:50](file:///Volumes/Android-Source/aosp-art/system/core/include/system/audio.h#L50), [AudioService.java:2441-2445](file:///Volumes/Android-Source/aosp-art/frameworks/base/media/java/android/media/AudioService.java#L2441-L2445).
- **Conflict**: Native `AUDIO_STREAM_CNT = 10` (`0..9`, TTS = `9`). `AudioService.ensureValidStreamType` throws `IllegalArgumentException("Bad stream type 10")` when `streamType >= mStreamStates.length`.
- **Recommendation**: **Keep out / Skip** unless an app crashes on `STREAM_ACCESSIBILITY`, in which case add `STREAM_ACCESSIBILITY = 10` + alias `10 -> STREAM_MUSIC` in `AudioService` (never enlarge `AUDIO_STREAM_CNT` without matching HAL/AudioFlinger).

### 7. `ExifInterface` new `TAG_*` keys
- **Where**: [ExifInterface.java](file:///Volumes/Android-Source/aosp-art/frameworks/base/media/java/android/media/ExifInterface.java).
- **Conflict**: 4.2.2 uses native `jhead` which only emits 22 fixed tag strings; adding Android 7–10 `TAG_*` constants without replacing `jhead` (or importing `androidx`/pure-Java parser logic) leaves `getAttribute(newTag)` returning `null`.
- **Recommendation**: **Keep out / Skip** (most apps use `androidx.exifinterface.media.ExifInterface`, which bundles its own pure-Java parser).

### 8. `Notification.Builder` standard `EXTRA_*` keys
- **Status**: **Implemented & staged** in [notif-extras-active-fragment-callbacks/](file:///Volumes/Android-Source/artifacts/gemini-staging/notif-extras-active-fragment-callbacks/README.md) for `r87`.

## Decision D-029 (open, 2026-12-17): apps that check `Build.VERSION.SDK_INT` themselves
Found by running the 36 emulator-failing corpus apps on the phone (r100): 21 run clean (the emulator lacks GLES 2), 8 are not-foreground without errors, 3 need `java.lang.invoke` (no `invoke-polymorphic` in ART 5.1: out of scope), and **2 refuse to start because of their own API check**: `com.leestarb.fourthtools` ("Expected Android API level 21+ but was 17") and `io.github.necrashter.natural_revenge` (libGDX: "requires Android API Level 19 or later"). `SDK_INT` stays 17 by decision (D-012 line), so every app/library (libGDX games are common) that tests `SDK_INT >= 19/21` itself fails the same way, even though the compat layer implements most of API 18-29.
Options: (a) leave it (2 of 375 apps, safe); (b) per-package `SDK_INT` override = the app's `minSdkVersion` (opt-in via a property list, e.g. `persist.jbr.sdklie=pkg1,pkg2`), so only apps that need it see a higher number; (c) global SDK_INT bump (rejected earlier: changes framework code paths for every app). Recommendation: (b) as an opt-in list, measured with the corpus first. Needs the owner's OK because it touches the "SDK_INT stays 17" rule.
