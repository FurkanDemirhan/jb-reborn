# Spike WB1 — GrapheneOS Vanadium / Cromite as WebView + browser on 4.2.2 (2026-12-06; user recommendation)

User proposal: GrapheneOS WebView+Browser (Vanadium), or Cromite as the browser with GrapheneOS's WebView; privacy-first, no telemetry.

## Findings (honest feasibility)
- **Vanadium** is built for current GrapheneOS only: its release notes target API 35 (Android 15), 64-bit-only builds, and it depends on hardening in other GrapheneOS repositories. It cannot be installed or run on a 32-bit ARMv7, API-17 device: no.
- **Cromite** is a Chromium fork (Bromite successor) that ships both a browser and an (optional) WebView. I could not confirm its current minSdk/ABI list from the web search (needs a look at its GitHub release page); modern Chromium itself uses minSdk >= 24-29, so a current build will not install or run without a very large compat layer. Older Chromium (~M70-M100, minSdk 21) is the only candidate range, and it is stale security-wise.
- **Platform gap regardless of vendor:** 4.2.2's WebView is hard-wired to the built-in WebKit (`WebViewFactory` -> `WebViewClassic`). A Chromium WebView needs the Android 5.0 pluggable provider (WebViewFactory loading the provider APK, relro sharing in zygote, `WebViewDelegate`, `android.webkit.*` provider interfaces ~ 60 hidden APIs), then Chromium itself (≈100-200 MB RAM per WebView process, 60-100 MB APK) on a 512 MB phone.

## Recommendation
1. **Browser first, WebView later.** A Chromium-based *browser* APK (separate process, no framework hooks) needs only API compat; try an old Cromite/Bromite build (minSdk ≤ 21) as a standalone package: measure RAM and speed before anything else. Cheap spike: install the APK on the device through the existing store flow.
2. **WebView provider backport (5.0 `WebViewFactory`) only if the browser spike shows Chromium is usable on this CPU/RAM**; keep WebKit WebView as the default (D-012: footprint last, but a 100 MB WebView would hurt every app).
3. Keep telemetry removed: whatever we ship is Cromite (or an equally de-Googled build), never stock Chrome/Google WebView.
Needs from user: OK to run the Cromite/Bromite browser spike (APK download, a few tens of MB, recorded in docs).

---
## Update 2026-12-06 (user decisions) — WB2
User: Cromite's minimum Android is 10; add **Cromite to the ROM sources, not as an APK**, to be built with **memory-optimising compiler/GN flags** (old devices have little RAM, modern pages use a lot). And "a lightweight fix to the WebView problem is up to you".

**Blocker found before any build (must be said plainly):** Chromium's Java side is a ~10-30 MB dex. **Dalvik (4.2.2) has a small LinearAlloc budget per process (≈16 MB, shared by all loaded classes)**: a Chromium WebView/browser cannot be loaded on Dalvik at all. It needs **ART** (D-006/D-010 "ART/libcore ladder", Phase 5, not started). So the order is forced: ART ladder → pluggable WebView provider (5.0 `WebViewFactory`) → Cromite WebView/browser. Everything below is preparation that does not depend on ART.

Preparation we can do now (nothing is downloaded beyond small text repos until you say go for the big sync):
1. Cromite = a *patch set* on top of a Chromium checkout (github.com/uazo/cromite). Add it as `ref/cromite` (shallow, ~100-300 MB) and pin the Chromium version it targets; the Chromium source itself (≈30 GB sync + ≈50-80 GB build output; disk free: 355 GB) is synced later, into its own container (Ubuntu 22.04: Chromium needs a newer toolchain than our 14.04 AOSP builder).
2. Memory-oriented GN args to evaluate (all measured before kept): `is_official_build=true` + `is_cfi=false`, `symbol_level=0`, `-Os`/`-Oz` for non-hot code (`optimize_for_size`), `enable_nacl=false`, `use_thin_lto=true`, `v8_enable_pointer_compression=false` (32-bit already), `v8_use_snapshot` kept, V8 flags `--max-lazy`/`--optimize-for-size`/low `--max-semi-space-size`, **WebView single-process mode** (no sandboxed renderer: saves ~30-50 MB), `renderer_process_limit=1`, discardable-memory purging, GPU raster off / software compositor on this PowerVR-less GC1000 path, `enable_reporting`/safe-browsing/telemetry modules compiled out (Cromite already does most).
3. minSdk: Cromite targets 29; with ART + our API 21-29 compat surface the Java side may run unmodified, the native side must be built against the API level our bionic provides (needs the AC19 bionic backports as symbols are found).

**Lightweight WebView fix (my pick, since Chromium is gated on ART):**
- Keep the built-in WebKit WebView as default; its failures on modern sites come from the old JavaScriptCore (no ES2015 syntax), which no polyfill can fix; do **not** pretend otherwise.
- Cheap mitigations that do work now (no new engine, ~0 RAM): (a) keep the WebView API surface complete so apps do not crash (done via stubgen, AC3); (b) opt-in "ES5 polyfill + mobile UA" injection for in-app WebViews (Promise/fetch/URL/Object.assign/Array.includes/etc. via `shouldInterceptRequest`/`onPageStarted`; helps ES5-syntax sites, ~60 KB asset); (c) a documented fallback: apps that open a WebView for login/OAuth can be redirected to an external browser intent (later: the Cromite browser). I will stage (b) only if you want it; (a)/(c) cost nothing.
- Real fix = ART + Cromite WebView (WB2 plan above).
