# Borrow the crates, then prove footprint

**Build the engine from upstream crates (html5ever, Stylo, Taffy, Parley, rustls, QuickJS-NG), fork only Blitz's glue, paint through Android's own Canvas, and compile with the current stable toolchain.** Rust itself looks less risky than its version floor suggests: official support starts at Android API 21 and Android 4.2.2 is API 17, but this ROM already backports the missing system functions, and **nine Rust libraries from real apps, built with rustc 1.89 to 1.100, import nothing strong that the ROM's libraries lack**. None has been loaded and tested for this report. The thing being replaced is not Chromium either: **this ROM's WebView is the old WebKit** ([backport list, AC9](../docs/04-backport-and-app-compat.md)) with a JavaScript JIT, so the bar is a small 2012 engine. The open questions are memory, size and script speed, because no source measured any of these crates on 32-bit ARM. Keep the new engine opt-in with stock WebKit as the fallback, as the [existing plan](../docs/BROWSER-PLAN.md) already says.

## The baseline is 2012 WebKit, not Chromium

Stock WebKit links V8 statically ([WebKit Android.mk](../aosp-4.2.2/external/webkit/Android.mk), [V8 version 3.9.24](../aosp-4.2.2/external/v8/src/version.cc)), and the whole built [`libwebcore.so`](../artifacts/syslibs/libwebcore.so) is **7.2 MB**. Stylo alone added 4.6 to 5.7 MB of code to 64-bit Firefox in 2017 ([bug 1328497](https://bugzilla.mozilla.org/show_bug.cgi?id=1328497)), so do not expect the Rust engine to be smaller on disk. Its case rests on modern web standards, current TLS and memory safety, at a RAM cost nobody knows yet.

**Replacing WebView is a large Java job, and the Browser will not follow by itself.** The [provider plug point](../aosp-4.2.2/frameworks/base/core/java/android/webkit/WebViewFactory.java) is hard-coded, so switching it needs a framework patch. Behind it sit about 128 provider methods plus roughly 170 public methods on settings, cookie and storage classes (approximate counts). The provider is chosen once per process. The stock Browser references the private `WebViewClassic` class in 10 source files and casts to it, for example in [Controller.java](../aosp-4.2.2/packages/apps/Browser/src/com/android/browser/Controller.java), so another provider would throw a class-cast error there. This contradicts the existing plan's "gets the engine for free" line: budget for Browser changes or a new small browser app.

Two cheaper moves deserve a decision first. Updating the ROM's TLS and root certificates, still open in the backport list, fixes connections for every app. Shipping Android 10's Chromium WebView, the route AC9 records, gives real web compatibility at a much higher footprint. An own engine wins only if neither staying on WebKit nor paying for Chromium is acceptable.

## Use these crates, and fork only the glue

| Job | Use | Rejected, and why |
|---|---|---|
| HTML to DOM | [html5ever](https://lib.rs/crates/html5ever) | [tl](https://lib.rs/crates/tl): not spec-compliant |
| CSS parse, selectors, cascade | [cssparser](https://docs.rs/crate/cssparser/latest), [Stylo](https://lib.rs/crates/stylo) | [simplecss](https://docs.rs/crate/simplecss/latest): skips media queries |
| Block, flex, grid, float layout | [Taffy](https://lib.rs/crates/taffy) | none comparable found |
| DOM storage | generational arena, as [Blitz does](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/document.rs) | reference-counted node graphs |
| Line breaking, bidi, shaping | [Parley](https://github.com/linebender/parley) with [HarfRust](https://github.com/harfbuzz/harfrust) | [rustybuzz](https://github.com/harfbuzz/rustybuzz): archived |
| Painting | own display list replayed on Android's hardware Canvas | wgpu/Vello, skia-safe (below) |
| Images | [zune-jpeg](https://docs.rs/crate/zune-jpeg/latest), [png](https://docs.rs/crate/png/latest), [image-webp](https://docs.rs/crate/image-webp/latest) | the `image` umbrella crate with defaults (size) |
| HTTP and TLS | [ureq](https://github.com/algesten/ureq), rustls with `ring` | hyper plus tokio until HTTP/2 is shown to matter |
| Content Security Policy | [content-security-policy](https://github.com/rust-ammonia/rust-content-security-policy) | writing one |
| JavaScript | QuickJS-NG through [rquickjs](https://docs.rs/crate/rquickjs/latest) | V8, JSC, Boa, Hermes, Duktape (below) |
| Java bridge and build | [jni](https://docs.rs/jni/latest/jni/) 0.22, [cargo-ndk](https://github.com/bbqsrc/cargo-ndk) | hand-written mangled exports |

### Stylo and Blitz carry the layout work

Stylo is Firefox's style engine, and Firefox still supports 32-bit ARM Android ([Mozilla](https://blog.mozilla.org/futurereleases/2025/09/15/raising-the-minimum-android-version-for-firefox/)). On two cores its default thread formula yields one thread and creates no pool ([source](https://raw.githubusercontent.com/servo/stylo/main/style/global_style_data.rs)). It is MPL-2.0, so changes to its own files must be published, and it moves fast: three breaking releases shipped in the five weeks to December 14 ([lib.rs](https://lib.rs/crates/stylo)). Pin versions. Writing your own cascade saves code size and costs you variables, `calc()`, media queries and invalidation, so do that only if measurement shows Stylo does not fit.

[Blitz](https://github.com/DioxusLabs/blitz) already joins these crates in about 35,000 lines ([blitz-dom](https://lib.rs/crates/blitz-dom)) and has damage-based incremental updates ([source](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/resolve.rs)). It calls itself beta, has no JavaScript, and most recent commits come from one maintainer ([commits](https://api.github.com/repos/DioxusLabs/blitz/commits?per_page=20)). `position: sticky` and `overflow: auto` are unfinished ([CSS status](https://blitz.is/status/css)), and tables are faked with grid, sizing columns from `col` elements or the first row only ([table.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/layout/table.rs)). Fork that glue, keep the heavy crates as pinned dependencies, and plan to own it.

Do not take [Servo](https://servo.org/blog/2026/04/13/servo-0.1.0-release/) instead. It has real tables and JavaScript, but its Android build sets a minimum of API 29 ([config](https://raw.githubusercontent.com/servo/servo/main/support/android/apk/gradle/libs.versions.toml)), its layout depends on its script crate and therefore on SpiderMonkey ([Cargo.toml](https://raw.githubusercontent.com/servo/servo/main/components/layout/Cargo.toml)), and its latest release ships no ARMv7 binary ([assets](https://api.github.com/repos/servo/servo/releases/latest)).

### QuickJS is small, and probably much slower than stock

QuickJS-NG's shell is about 1.2 MB on arm64 and scores near-complete on newer language features, against 28 MB for Boa, 57% coverage for Hermes and almost none for Duktape ([JavaScript zoo](https://zoo.js.org/engines.json), read through a summarising fetcher). V8's Rust binding excludes 32-bit ([docs.rs](https://docs.rs/crate/v8/latest)). The weakness is speed: with no JIT, it trails modern JIT engines by tens of times on compute benchmarks in the same data. **No one has compared it with V8 3.9 on ARMv7**, so test that, because heavy script could run far worse than today. Binding to the ROM's V8 is no escape, since a 2012 engine predates modern JavaScript.

rquickjs ships no Android ARMv7 bindings and needs `bindgen` ([docs.rs](https://docs.rs/crate/rquickjs/latest)). QuickJS-NG has had recent memory-safety fixes ([releases](https://github.com/quickjs-ng/quickjs/releases), [advisory](https://security.gentoo.org/glsa/202608-19)), so hostile scripts need a sandbox. Keep DOM nodes in the Rust arena, give scripts id-based wrappers, and let the engine's garbage collector see every stored callback through its trace hook ([Trace](https://docs.rs/rquickjs/latest/rquickjs/class/trait.Trace.html)); callbacks pinned as permanent roots leak whole pages. Apps also need the Java bridge and a working `evaluateJavascript`, which today always returns `null` ([WebView.java](../aosp-4.2.2/frameworks/base/core/java/android/webkit/WebView.java)).

### Paint and measure text with Android

wgpu's GL backend needs OpenGL ES 3.0 ([README](https://github.com/gfx-rs/wgpu)), the device has ES 2.0, rust-skia publishes no ARMv7 build ([README](https://github.com/rust-skia/rust-skia)), and tiny-skia is two to four times slower than Skia on ARM ([README](https://github.com/linebender/tiny-skia)). So Rust should emit a compact display list in batches and a small Java view should replay it. Hardware Canvas lacks `clipPath` until API 18 ([docs](https://developer.android.com/develop/ui/views/graphics/hardware-accel)), which affects rounded clipping. The research notes differ here: one favours this Canvas replay, another points out that a platform build can also draw its own GLES 2.0 through the [`Functor`](../aosp-4.2.2/frameworks/native/include/utils/Functor.h) hook that stock WebKit uses. Canvas needs far less code. Try the hook only if scrolling misses the frame budget.

Text is the other open choice. Parley gives shaping and bidi that match across devices but brings its own font and glyph memory. Android's `Paint` uses fonts already loaded but behaves like 2013. Start with `Paint`, which the existing plan also chose, keep measurement behind a trait, and switch to Parley if complex scripts or web fonts fail. Blitz is built on Parley, so this is extra surgery on the fork; price it during the first Blitz build.

For images, prefer Rust decoders over 2013 C codecs for hostile input. zune-jpeg decodes directly at reduced size, though its page lists SIMD for x86 only; image-webp decodes at roughly 70 to 100% of libwebp speed ([page](https://docs.rs/crate/image-webp/latest)). Decode straight into the Bitmap, at display size. On Android 4.2 bitmap pixels count against the Java heap ([docs](https://developer.android.com/topic/performance/graphics/manage-memory)), so cap and evict.

### Split the process that parses from the one with permissions

ureq is blocking, pure Rust and small, but defaults to aws-lc-rs, so select `ring` explicitly ([README](https://github.com/algesten/ureq)). Put ChaCha20 first on a chip without AES hardware ([rustls](https://docs.rs/rustls/latest/rustls/manual/_05_defaults/index.html)). Update the ROM's CA store and verify against it through [rustls-platform-verifier](https://github.com/rustls/rustls-platform-verifier), which needs a Java component and checks revocation only from API 24. Parsing, layout, decoding and script belong in an [isolated service](https://developer.android.com/guide/topics/manifest/service-element) with no permissions; network, cookies and origin checks stay outside it. A library WebView gets no such isolation unless you build it, so design the message boundary at the start.

## Build with current Rust, then optimise

Use stable Rust for `thumbv7neon-linux-androideabi` with an LTS NDK's API 21 compiler wrapper and the prebuilt standard library: **no old-toolchain pin and no `build-std`**. Upstream raised the floor to 21 in Rust 1.82 ([PR 120593](https://github.com/rust-lang/rust/pull/120593)) and then deleted the old-Android workarounds ([PR 128416](https://github.com/rust-lang/rust/pull/128416)), so this works only because of the ROM's backports. It also gets no upstream testing. Build in the x86_64 container, vendor dependencies and build `--frozen` ([cargo vendor](https://doc.rust-lang.org/cargo/commands/cargo-vendor.html)), and install the result as a prebuilt library plus a Java jar, since the 4.2.2 build system has no Rust support. The standard library falls back to `/dev/urandom` when the kernel lacks `getrandom` ([source](https://doc.rust-lang.org/src/std/sys/random/linux.rs.html)). Do not enable the `getrandom` crate's `linux_getrandom` backend, which needs kernel 3.17 ([crate](https://github.com/rust-random/getrandom)).

| Order | Setting or method | What is known |
|---|---|---|
| 1 | `lto="fat"`, `codegen-units=1` | LTO often gains 10 to 20% speed ([perf book](https://nnethercote.github.io/perf-book/build-configuration.html)) |
| 2 | One `cdylib`, narrow exports, stripped symbols | keep an unstripped copy |
| 3 | `opt-level="s"` overall, `3` for hot crates; compare `"z"` | `s` can beat `z` on size ([min-sized-rust](https://github.com/johnthagen/min-sized-rust)) |
| 4 | `thumbv7neon` target | Thumb-2 with NEON on ([spec](https://doc.rust-lang.org/stable/nightly-rustc/src/rustc_target/spec/targets/thumbv7neon_linux_androideabi.rs.html)); the ROM already builds for NEON ([bring-up notes](../docs/DEVICE-BRINGUP-S3MINIVE.md)) |
| 5 | Packed relocations (`android` format, not RELR) | the patched [linker](../aosp-4.2.2/bionic/linker/linker.cpp) accepts them |
| 6 | Profile-guided optimisation | 10% or more ([perf book](https://nnethercote.github.io/perf-book/build-configuration.html)); collect profiles on ARM ([how](https://doc.rust-lang.org/rustc/profile-guided-optimization.html)) |
| 7 | Nightly `build-std` size options | only if size still misses target |

Use `panic="unwind"` and catch panics at every Java entry point and worker thread; since Rust 1.81 an uncaught panic crossing into C aborts the process ([release notes](https://blog.rust-lang.org/2024/09/05/Rust-1.81.0/)). Catching does not help with segfaults or stack overflow in unsafe or C code. If the engine gets its own process, `abort` and restart becomes reasonable.

**Memory gains will come from engine data, not from a different allocator.** Keep bionic's dlmalloc, as the [project rules](../docs/08-performance-and-memory.md) require, and use short-lived arenas for layout data. Share one font cache across documents; Servo saved about 40 MB on one page that way ([servo#32205](https://github.com/servo/servo/pull/32205)). Give decoded images and tiles a byte budget (a 480x800 full-colour screen is about 1.5 MB), and drop caches when Android calls `onTrimMemory`.

**Speed will come from doing less.** Relayout only damaged subtrees, and scroll by moving cached tiles, never by laying out again. Keep style single-threaded: old desktop tests found parallel styling between 5% slower and 5% faster on some real pages ([bug 1331578](https://bugzilla.mozilla.org/show_bug.cgi?id=1331578)). Do not plan on hand-written Rust NEON: 32-bit ARM intrinsics are still nightly-only with an open soundness problem ([rust#111800](https://github.com/rust-lang/rust/issues/111800)). Rely on compiler vectorisation and existing native code, and write kernels only where a profile demands them.

Measure with `dumpsys meminfo` and `smaps` on a fixed page set, plus per-subsystem byte counters inside the engine. Official simpleperf assumes Android 5 or later for the binary ([README](https://android.googlesource.com/platform/system/extras/+/main/simpleperf/doc/README.md)), so profiling on this device needs its own check. QEMU timings are good only for before-and-after comparisons, and every optimisation needs an entry in the [optimisation log](../docs/OPTIMIZATION-LOG.md).

## Pass five gates before writing the engine

| Gate | Test on the GT-I8200 | Stop or change course if |
|---|---|---|
| 1. Rust runs | from a Java app, a `std` library that starts threads, catches a panic, completes a TLS handshake with `ring` and calls `signal` | symbols cannot be supplied by the ROM or a shim |
| 2. Footprint | Blitz on 5 to 10 saved pages: library size, private memory, style and layout time, against stock WebView | it exceeds the plan's 120 MB per page or is far worse than stock |
| 3. Paint | replay a long article on Canvas and scroll it | frames regularly exceed 16 ms |
| 4. JavaScript | rquickjs builds, passes a test262 subset, runs three target sites, against stock V8 | target sites become unusable |
| 5. Embedding | a second `WebViewProvider` loads, scrolls, follows links and returns a script result in a test app | required behaviour depends on private `WebViewClassic` calls |

The 16 ms, three-site and five-to-ten-page thresholds are my proposals; the owner should set them. The brief gives a 1 GHz processor while the [device notes](../docs/07-device-notes.md) say about 1.2 GHz, so record the measured clock with results.

### Gate 1 should pass, with one catch

The research notes disagreed about the toolchain. Some gave the floor as API 19, which was true from Rust 1.68 ([Rust blog](https://blog.rust-lang.org/2023/01/09/android-ndk-update-r25/)) until 1.82; the merged pull requests above settle it at 21. Others expected an old NDK, stubs and nightly `build-std`, the route people use on unmodified old Android ([forum](https://users.rust-lang.org/t/target-older-android-ndk-with-armv7-linux-androideabi/134791)). On this ROM the evidence favours the plain stable build. I compared nine Rust libraries from eight corpus apps with all of the ROM's [December 8 QEMU libraries](../artifacts/syslibs) taken together, using [`native-gap.py`](../scripts/native-gap.py)'s parser, and found no missing strong symbol. This checks symbol names only, not loading or behaviour. Mozilla also shipped Rust on Android 4.1 to 4.3 until Rust 1.68 ([bug 1820295](https://bugzilla.mozilla.org/show_bug.cgi?id=1820295)), though with older toolchains. Gate 1 settles it.

The catch is `signal`. The ROM's `libc.so` does not export it, current `std` calls it directly in some code paths, and none of those nine libraries happens to import it. The ROM supplies it from a shim, `libjbrdlext.so`, which is recorded as [done in QEMU with the device test pending](../docs/04-backport-and-app-compat.md) (AC91). Two limits apply. The shim belongs to the ART build ([script](../scripts/art/fw/a47_libc_compat.py)), so the Dalvik build has no such export. And it resolves only inside zygote-started app processes, so a gate 1 test run as a plain `adb shell` binary would mislead. Run it from an app on the phone's current ART image, and run `native-gap.py` on the built library, because each new crate can import more.

## Conclusion

The crate choice is the easy part, because a maintained crate exists for almost every stage. The hard parts are the ones no crate covers: a table algorithm, DOM bindings, the WebView API surface and a browser app that stays out of WebKit's internals. JavaScript decides the outcome. Without it the result is a good document viewer; with an interpreter it may run scripts slower than the engine it replaces.

The existing Goose plan needs four edits for Rust: swap its language spike for gate 1, replace hand-written parsers and layout with the crates above, replace mbedTLS with rustls, and correct the assumption that the Browser switches engines for free. Keep its opt-in rule and separate repository. Give one subagent gate 1 alone; parallel module work makes sense only after gates 1 to 3 pass.
