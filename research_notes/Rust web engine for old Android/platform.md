# Rust as a system library on Android 4.2.2 (API 17), ARMv7: toolchain and integration (researched 2026-12-22)

Note on local evidence: paths below are files in this repository, read but not modified. No Rust code was built or run.

## Toolchain floor: what Rust and the NDK require, what breaks below, and whether the ROM shims cover it

### Takeaway
The official floor is API 21 (Rust 1.82+, NDK r26+), so API 17 is unsupported upstream. On this ROM, which already backports the needed bionic symbols, building `thumbv7neon-linux-androideabi` against API 21 with prebuilt std looks viable with no toolchain pin and no `-Zbuild-std`, though this has not been run.

### Cited Findings
- `armv7-linux-androideabi`, `thumbv7neon-linux-androideabi` and `arm-linux-androideabi` are all Tier 2 without host tools, with full `std`. Tier 2 means "guaranteed to build", not tested. — [Platform support](https://doc.rust-lang.org/rustc/platform-support.html)
- Policy: Rust supports the most recent LTS NDK, and by default all API levels that NDK supports, possibly a higher minimum. The page states no number. — [Android targets](https://doc.rust-lang.org/nightly/rustc/platform-support/android.html)
- Rust 1.68 (2023) moved NDK r17 to r25 and raised the minimum API from 15 to 19. — [Rust blog](https://blog.rust-lang.org/2023/01/09/android-ndk-update-r25/)
- PR 120593 (merged 2024-07-26, milestone 1.82.0) moved CI to NDK r26b and API 21, the new minimum. — [PR 120593](https://github.com/rust-lang/rust/pull/120593)
- PR 128416 then removed std's pre-21 workarounds: `log2f32/64` wrappers, the Android `signal` shim, and the whole `sys/pal/unix/android.rs`. `signal` now resolves straight to `libc::signal`. — [PR 128416](https://github.com/rust-lang/rust/pull/128416/files)
- Current LTS NDK is r30 (30.0.16248370); r31 is beta. — [NDK downloads](https://developer.android.com/ndk/downloads)
- Last NDK supporting API 16-18 is r23; API 19 is r25. — [NDK Compatibility](https://github.com/android/ndk/wiki/Compatibility)
- Reported real-world failure at API 18: `undefined reference to 'dl_iterate_phdr'` (std backtrace). The poster's fix: `-Zbuild-std` with NDK r23c and API-18 clang, immediate-abort panics, and a C shim re-exporting header-inline functions such as `signal` and `mkfifo`. Another participant says these targets are unsupported and that libstd hacks would need reverting. — [users.rust-lang.org thread](https://users.rust-lang.org/t/target-older-android-ndk-with-armv7-linux-androideabi/134791)
- `-Zbuild-std` requires nightly cargo and rustc plus the `rust-src` component. — [Cargo unstable features](https://doc.rust-lang.org/nightly/cargo/reference/unstable.html)
- std randomness: weak `getrandom` symbol, else raw syscall; on `ENOSYS`/`EPERM` it falls back to `/dev/urandom`. The libc symbol appeared at API 28. — [std random/linux.rs](https://doc.rust-lang.org/src/std/sys/random/linux.rs.html)
- The `getrandom` crate's opt-in `linux_getrandom` backend requires kernel 3.17 (so do not enable it on a 3.4 kernel); the default Android backend has a fallback. — [getrandom crate](https://github.com/rust-random/getrandom)

#### Stock 4.2.2 bionic (upstream base commit 5115d43 in `/Volumes/Android-Source/aosp-4.2.2/bionic`, checked with `git grep`)
- No out-of-line `signal` (header `static inline`; only `bsd_signal` is exported), `sigemptyset`, `sigaddset` (also inline). No `log2`/`log2f`, `epoll_create1`, `accept4`, `futimens`, `getauxval`, `preadv`, `pthread_condattr_setclock`, `__register_atfork`.
- Present: `posix_memalign`, `dl_unwind_find_exidx`, `dl_iterate_phdr` (in libdl/linker sources; the ROM had to add it for ARM, see AC19), `openat`, `unlinkat`, `fdopendir`, `pipe2`, `sendfile`, `strerror_r`, `pthread_atfork`, `pthread_setname_np`.

#### ROM shims
- AC19: `jbr_fortify.c`, `jbr_compat_api21.c`, libm `log2*`, ARM `dl_iterate_phdr`; 33/33 native corpus apps. AC91: API 18-29 symbols (`signal`, `*_l`, `getifaddrs`, pthread barriers, `iconv`, `posix_spawn`, ...) in `libjbrdlext.so`, resolved through zygote-preloaded libs; status "done (QEMU), device test pending". AC92: linker reads `DT_GNU_HASH`. — `/Volumes/Android-Source/docs/04-backport-and-app-compat.md`
- `signal` is defined in `/Volumes/Android-Source/scripts/art/libc-compat/src/libc_sys.c:108`; `accept4`, `preadv`, `getrandom` also have definitions in that directory's sources.

#### Measured: real Rust-built armeabi-v7a libraries from local corpus APKs versus the ROM's libs
Method: parsed `.so` undefined symbols and compared with exports of `libc/libm/libdl/libstdc++/liblog/libz/libjbrdlext` in `/Volumes/Android-Source/artifacts/syslibs/` (dated Dec 8).
- Libraries built with rustc 1.89 to 1.100.0 (2026-11-09), in `/Volumes/Android-Source/corpus/staging/` (AnkiDroid `librsdroid.so`, Element `libmatrix_sdk_crypto_ffi.so`, Gem Wallet `libgemstone.so`, internetradio `libfcast_sender_sdk.so`, udpbus `libudphub.so`), all target API 21 per their ELF note; the only unresolved libc-family symbol seen was `getrandom`, imported **weak**.
- None of the parsed libs had a `PT_TLS` segment (std uses `pthread_key_*`); the five API-21 ones carry both SysV and GNU hash tables.
- Tasks.org `libetebase_jni.so` (rustc 1.95.0) carries an **API 16** ELF note, i.e. a current std linked against an old sysroot. It imports `log2`, which stock 4.2.2 lacks.
- Amaze `librootoperations.so` (rustc 1.98.1, API 23; `/Volumes/Android-Source/artifacts/scratch/probe/apk/amaze.apk`) has GNU hash only, which the stock 4.2.2 linker cannot load (ROM fixes this, AC92).

### Inferences
- Recommended path: rustup stable, `thumbv7neon-linux-androideabi` (Cortex-A9 has NEON; `armv7-linux-androideabi` does not assume it), NDK r30 or r27 LTS with the API-21 clang wrapper. ROM backports replace every older-toolchain workaround.
- NDK r30's floor being 21 is inferred from the Compatibility table and the r26 floor; the r30 changelog says nothing about it.
- `libjbrdlext`-only symbols (including `signal`) resolve only in zygote-forked app processes. A standalone native daemon or test binary would need them linked in explicitly. A system WebView runs in app processes, so this is fine.
- Run `scripts/native-gap.py` on the first built `.so`; it is the cheapest proof. New crates (async runtimes, sandboxing) can import further symbols.
- Without the ROM backports (stock 4.2.2): pin Rust 1.67.x (last with API < 19) or use `-Zbuild-std` + NDK r23 + shims. Both make a large modern dependency tree hard, since many crates need much newer compilers.
- Kernel 3.4 lacks `getrandom` (3.17) and other newer syscalls; std probes and falls back for randomness. Other syscalls used by third-party crates (`io_uring`, `memfd_create`, `userfaultfd`) must be checked per crate.

### Gaps
- Not built or executed: nothing confirms a Rust std cdylib loads and runs on this ROM/device.
- The ROM lib snapshot (`libjbrdlext.so`, 5 KB, Dec 8) appears older than AC91, so the current shim binary was not checked.
- No stock 4.2.2 `libc.so` symbol table was parsed; the stock list comes from source grep and may miss macro/assembly definitions.
- No source found stating kernel 3.4 compatibility for current Rust std.

## JNI from Rust, building the .so, panics across FFI, containerised cargo, offline builds

### Takeaway
Standard and low risk: `cdylib` + the `jni` crate (0.22) with `RegisterNatives`, `panic=unwind` with catches at every entry point, `cargo vendor` + `--frozen` inside the x86_64 Linux container.

### Cited Findings
- `jni` 0.22: `EnvUnowned::with_env` wraps the closure in `catch_unwind`; an error policy such as `ThrowRuntimeExAndDefault` turns errors/panics into Java `RuntimeException`; natives can be registered at runtime with `Env::register_native_methods` and the `native_method` macro, avoiding mangled exports. — [docs.rs/jni](https://docs.rs/jni/latest/jni/)
- The `native_method!` `raw` option removes the panic guard; `JNI_OnLoad` needs its own `catch_unwind`. — [jni native_method docs](https://docs.rs/crate/jni/latest/source/docs/macros/native_method.md) (the `JNI_OnLoad` point came from a third-party summary; verify)
- Since Rust 1.81, `extern "C"` (and other non-unwind ABIs) abort on an uncaught unwind. — [Rust 1.81](https://blog.rust-lang.org/2024/09/05/Rust-1.81.0/)
- `cargo-ndk` compiles Rust projects against the NDK, handling linker setup. — [cargo-ndk](https://github.com/bbqsrc/cargo-ndk)
- `cargo vendor` copies all crates.io and git dependencies into `vendor/` and prints the `[source]` replacement config; `--offline` blocks network; `--frozen` = `--locked --offline`. — [cargo vendor](https://doc.rust-lang.org/cargo/commands/cargo-vendor.html)

### Inferences
- `panic=abort` would kill the host app on any engine bug; keep `panic=unwind` for the in-process WebView. Unwinding on ARM32 needs `dl_unwind_find_exidx`, which stock 4.2.2 has. Unwind tables cost some size.
- `catch_unwind` does not contain segfaults or stack overflow in `unsafe` code or C dependencies; a crash still takes the host app (no multiprocess isolation on 4.2.2 WebView unless built).
- Container: the Linux x86_64 host toolchain is Tier 1, so install rustup + the Android target + NDK into the image and pin with `rust-toolchain.toml`; commit `Cargo.lock` and vendor. C/C++ dependencies (a JS engine) also need the NDK clang via `CC_*`/`AR_*`.
- Simplest system integration: build the `.so` with cargo outside the AOSP build and install it as a prebuilt into `/system/lib` with a Java jar in `/system/framework`. 4.2.2's build system has no Rust support.

### Gaps
- JNI version / Android API requirements of `jni` 0.22 not stated on the docs page; a search summary says JNI 1.4+ but it was not verified at the source.
- Binary size and per-process RSS of a Rust engine on this device: no data.
- Whether Rosetta causes rustc problems in this particular container: not tested.

## The 4.2.2 WebViewProvider / WebViewFactory plug point

### Takeaway
A clean plug point exists but is large: about 128 provider methods plus 10 factory methods, plus implementations of roughly 170+ public methods across the abstract helper classes. The factory is hard-coded, so it needs a framework patch.

### Cited Findings
All from `/Volumes/Android-Source/aosp-art/frameworks/base/core/java/android/webkit/` (same interface counts in `aosp-4.2.2`). Counts are regex counts, so treat them as approximate.
- `WebViewFactory.getProvider()` returns a per-process singleton; default `android.webkit.WebViewClassic$Factory` loaded by reflection. The only alternative is `webview.use_chromium` on debuggable builds, which loads `/system/framework/webviewchromium.jar` via `PathClassLoader`. Final fallback: `new WebViewClassic.Factory()`.
- `WebViewProvider`: 87 methods; nested `ViewDelegate`: 35 (layout, draw, touch, keys, focus, accessibility, input connection); `ScrollDelegate`: 6. Total 128.
- `WebViewFactoryProvider`: 7 (`getStatics`, `createWebView`, geolocation, cookies, icon DB, storage, view DB) + `Statics`: 3 (`findAddress`, `setPlatformNotificationsEnabled`, `getDefaultUserAgent`).
- Public methods on the classes the factory/provider must return: `WebSettings` 112, `CookieManager` 20, `WebStorage` 11, `WebIconDatabase` 9, `WebViewDatabase` 9, `GeolocationPermissions` 7, `WebHistoryItem` 5, `WebBackForwardList` 4.
- `WebView.PrivateAccess` (about 21 methods) is handed to the provider so it can call `super.*` and protected View methods.
- `WebView.java` in the ART tree has 29 `jbr [compat stub]` API 18-29 methods that do nothing and do not reach the provider (e.g. `postVisualStateCallback`, `postWebMessage`); `evaluateJavascript` is `loadUrl("javascript:"+script)` and returns `null`.
- GL drawing path used by the classic WebView: `HardwareCanvas.callDrawGLFunction(functor)` (`WebViewClassic.java:4250`) and `ViewRootImpl.attachFunctor` (`:7973`); native `Functor` is `/Volumes/Android-Source/aosp-art/frameworks/native/include/utils/Functor.h`.
- The stock Browser app (`aosp-art/packages/apps/Browser`) references `WebViewClassic` directly in 10 source files.

### Inferences
- Minimum useful provider: load/navigation, client callbacks, settings (most setters can just store values), `addJavascriptInterface`, cookies, draw, touch, scroll, IME. Zoom picker, find dialog, plugins, snapshots and saved-state can be stubs at first. Apps will notice missing JS bridge, cookies and callbacks first.
- A Java shim must hold the whole surface and forward to Rust over JNI; Rust cannot implement Java interfaces itself. Callbacks into `WebViewClient`/`WebChromeClient` must run on the UI thread.
- GLES2 rendering can plug into the functor path (a small C++ `Functor` subclass calling Rust), which only works because this is a platform build with access to private headers. Software canvas fallback (draw to Bitmap) is still needed.
- The 29 stubs and `evaluateJavascript` are where a new engine can improve compatibility, by extending the provider interface.
- A system-property switch in `WebViewFactory` (keep Classic as default) is the low-risk rollout and matches the project's "new behaviour is opt-in" rule. A replaced Browser app should not use `WebViewClassic` internals.

### Gaps
- How many of these methods real corpus apps call was not measured (the repo's API tracker could rank them).
- Third-party apps that reflect into `WebViewClassic` internals were not surveyed.

## Precedents: Rust on Android 4.x, Servo on Android

### Takeaway
Rust has shipped on Android 4.x (Mozilla's GeckoView Lite kept API 16 until the Rust 1.68 upgrade in 2023). Servo is no usable precedent for old Android: its minimum is API 29.

### Cited Findings
- Mozilla bug 1820295: Rust 1.68 drops Android 4.3 and below; GeckoView Lite's minimum was API 16 while full GeckoView/Fenix already required 21; Mozilla raised to 21, landing in Firefox 119. — [Bugzilla 1820295](https://bugzilla.mozilla.org/show_bug.cgi?id=1820295)
- Firefox 144 raises the minimum to Android 8.0. — [Mozilla blog](https://blog.mozilla.org/futurereleases/2025/09/15/raising-the-minimum-android-version-for-firefox/)
- Servo's Android build sets `android-sdk-min = "29"`. — [servo libs.versions.toml](https://raw.githubusercontent.com/servo/servo/main/support/android/apk/gradle/libs.versions.toml)
- Local: an API-16-targeted library built with rustc 1.95.0 ships in Tasks.org (`/Volumes/Android-Source/corpus/staging/org.tasks_151410.apk`, `libetebase_jni.so`). See the first section.

### Inferences
- Porting Servo itself to API 17 means lowering 12 API levels across Rust, SpiderMonkey (C++) and its graphics stack; using individual Servo crates is a different and probably smaller problem (not assessed here).
- Fennec shows Rust components on Android 4.x were production-proven, but with the older toolchains of that period.

### Gaps
- Why Servo chose 29 (hard API dependency or convenience) was not found. Its GLES version needs on a GLES 2.0 GPU were out of scope here and should be checked by the rendering researcher.
- No source found on Rust running on Android 4.2 specifically in 2025-2026, nor on libsignal's historical API 19 builds.
