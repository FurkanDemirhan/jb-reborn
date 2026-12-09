# WB3 — Android 10's WebView, made lightweight (2026-12-06; user decision: "modify A10's WebView to be heavily lightweight and optimized")

What "A10's WebView" is: AOSP 10 ships **Chromium 74 (74.0.3729.186) as a prebuilt APK** (`external/chromium-webview/prebuilt/arm/webview.apk`, built by Google, not from AOSP sources) plus the open-source glue `frameworks/webview/chromium` (WebViewChromium*, ~100 files) and the framework side (`WebViewFactory`, `WebViewUpdateService`, `WebViewDelegate`, plat_support lib). It is the lightest *modern* WebView we can legally ship from AOSP; modifying the prebuilt means (a) configuration/flags, (b) repackaging (strip), (c) our own framework-side policy; rebuilding Chromium 74 from source (≈30 GB sync + a 18.04 container + hours) is optional stage 3.

## Honest limits
- Chromium 74 (April 2019): ES2018 + modern CSS (flex/grid, custom properties, fetch/Promise/async) but **no optional chaining / nullish coalescing (Chrome 80), no `Array.at` (92), no `:is()` (88), no container queries (105)**: many 2024+ sites still break. Far better than the 2011 JavaScriptCore of 4.2.2 WebKit, not "modern-modern". Cromite (current Chromium) stays the long-term target, behind the same infrastructure (stage 2/3).
- Needs ART first (Chromium dex vs Dalvik LinearAlloc) and the 5.0+ pluggable-provider framework (below).

## Stages
| Stage | Content | Gate |
|-------|---------|------|
| W0 (after ART R5/R6) | Backport `WebViewFactory` provider loading (A10 `frameworks/base/core/java/android/webkit/*`, `services/.../webkit/WebViewUpdateService`), `frameworks/webview/chromium` glue + `plat_support` (hwui GL functor path), zygote RELRO sharing; install the A10 Chromium 74 APK as `com.android.webview` | an app's WebView renders `about:blank` and a simple page; WebKit remains the fallback when the provider is absent |
| W1 | **Lite configuration** (no code change to Chromium): command-line file applied by our WebViewFactory/`AwBrowserProcess` hook: `--enable-low-end-device-mode` (Chromium's own memory-saver: smaller caches/tiles, discardable purge), single-process/in-process renderer (no sandboxed process: saves ≈30-50 MB), `--disable-gpu-rasterization --disable-zero-copy` as measured, `--js-flags=--max-lazy --optimize-for-size --max-semi-space-size=1 --lite-mode`, `--disable-features=...` (autofill, sync, safe-browsing, spellcheck, media session), `--renderer-process-limit=1`, tiny disk/HTTP cache, cookies/DOM storage kept | idle + one page PSS vs W0 baseline (target: -25-40 %), logged in OPTIMIZATION-LOG with the C79 memory overlay |
| W2 | **Repackage the APK**: drop unused locales (`assets/*.pak` keep en + device locales ≈ -40 MB on disk), strip unused architectures, zipalign; keep signature policy (our key, matching the provider whitelist) | APK size, install time |
| W3 | (optional) rebuild Chromium (74, or Cromite when the min-SDK/ART work allows) from source with the memory GN args from WB2 | binary size + PSS |
Default policy (D-012): WebKit stays the system WebView until W1 proves the footprint; the Chromium WebView is opt-in per device via a Settings > JB-Reborn switch, same as every other new behaviour.

## Download notes (rule 8; not started)
`frameworks/webview` (≈ 10 MB) and the `external/chromium-webview` prebuilt arm APK (≈ 50 MB) from AOSP android-10.0.0_r47 are fetched when W0 starts (after ART R5).
