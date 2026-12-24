# Painting, images, fonts, networking and security for a small Rust web engine (ARMv7, Android 4.2.2, GLES 2.0)

Research date: late December 2026. No code was built or run; nothing here is measured on the device. "Background knowledge" marks claims not verified by a source in this round.

## 1. Painting: which options work on GLES 2.0, and how to get smooth scrolling?

### Takeaway
Use Android's own hardware-accelerated Canvas, fed by a Rust display list in batched JNI calls. The Vello GPU paths via wgpu need GLES 3.0+, skia-safe ships no armv7/old-API binaries, and CPU rasterizers are too slow as the main painter on this class of CPU.

### Cited Findings
**Platform floor (affects every component)**
- A Rust compiler-team issue states that std has required Android API 19+ since Rust 1.68; Android 4.2.2 is API 17 — [compiler-team #1061](https://github.com/rust-lang/compiler-team/issues/1061), [Rust blog, NDK r25 update](https://blog.rust-lang.org/2023/01/09/android-ndk-update-r25/)
- Rust's policy is to support the most recent LTS NDK, and "a higher minimum API level may be required if deemed necessary" — [Rust Android platform support](https://doc.rust-lang.org/nightly/rustc/platform-support/android.html)
- NDK r23 was the last to support API 16-18; r24 dropped them, r26 dropped API 19 — [NDK compatibility wiki](https://github.com/android/ndk/wiki/Compatibility)
- A mirrored rust-lang commit moved Android testing to API 21 to match NDK 26 — [commit](https://fuchsia.googlesource.com/third_party/rust/+/8bf9aeaa80fcb9d30fa2dfab85f323d38ea9c6f2)

**Candidates**
- wgpu's GL backend on Linux/Android requires GL ES 3.0+ (best-effort tier); GLES 2.0 is not listed — [wgpu README](https://github.com/gfx-rs/wgpu)
- `vello` (compute) needs compute-capable GPUs and is experimental; `vello_gpu` (formerly vello_hybrid; CPU path processing, GPU compositing) has wgpu and "native WebGL2" backends and needs no compute; `vello_cpu` is the most mature, multithreaded and SIMD. The README mentions neither OpenGL ES, Android nor NEON/armv7 — [vello README](https://github.com/linebender/vello)
- tiny-skia: 20-100% slower than Skia on x86-64 and about 100-300% slower on ARM; NEON listed for AArch64 only; no text; about 200 KiB added; self-described "not a Skia replacement" — [tiny-skia README](https://github.com/linebender/tiny-skia)
- femtovg: README says "OpenGl (ES) 3.0+ backend" yet also ticks an "OpenGl ES2 backend" (internal contradiction); has gradients, clipping, layers, filters, text; MSRV 1.92 — [femtovg README](https://github.com/femtovg/femtovg)
- femtovg 0.4.0 source detects an "OpenGL ES 2." context and sets an ES 2.0 flag — [femtovg opengl.rs (0.4.0)](https://docs.rs/crate/femtovg/0.4.0/source/src/renderer/opengl.rs)
- rust-skia prebuilt Android binaries: aarch64 and x86_64 only (no armv7), API level 26, NDK r27d+ — [rust-skia README](https://github.com/rust-skia/rust-skia)
- Under hardware acceleration, `Canvas.clipPath()` and `clipRegion()` are supported only from API 18 — [Android hardware acceleration](https://developer.android.com/develop/ui/views/graphics/hardware-accel)

### Inferences
| Option | GLES 2.0? | Fit |
|---|---|---|
| Android Canvas over JNI (platform hwui) | Yes (hwui on 4.2 is a GLES 2.0 renderer; background knowledge) | **Recommended.** No rasterizer in the APK, glyph atlas and image textures for free |
| Raw GLES2 via `glow` | Yes (background knowledge: glow is a thin GL binding) | Fallback only for a custom compositor; you must write AA paths, text atlas, clipping |
| femtovg | Probably (source evidence is old) | Best pure-Rust GPU candidate if Canvas is rejected; verify ES2 on current release first |
| tiny-skia / vello_cpu | No GPU needed | Good for host-side pixel tests; possible fallback for odd paths (SVG, rounded clips) |
| vello, vello_gpu (native) | No (wgpu needs ES 3.0) | Reject. vello_gpu's WebGL2 backend targets the browser/wasm (background knowledge) |
| skia-safe | n/a | Reject: would duplicate the Skia already in the OS, and no armv7 binaries |

- Architecture: Rust does parse/style/layout and emits a compact display list (one direct ByteBuffer per frame or per tile); a small Java View replays it onto the hardware Canvas. This avoids one JNI crossing per draw call. Keep the display-list format backend-neutral so a GL backend can replace the Java replayer later.
- Scrolling: never re-run layout or re-record on scroll. Record content in horizontal strips/tiles, keep them as cached display lists or hardware layers, and move them with translation; rasterize ahead in the scroll direction. Arithmetic: a 480x800 ARGB_8888 screen is about 1.5 MB, so a 3-screen layer budget is about 4.6 MB; a 256x256 tile is 256 KB. Stay under the GPU max texture size.
- On API 17, rounded-corner clipping (`border-radius` + `overflow:hidden`) cannot use `clipPath` in hardware; use an offscreen layer with xfermode/BitmapShader, or backport API 18 behaviour in the ROM.
- Rust on API 17 is below upstream's floor. Practical routes: NDK r23 headers/sysroot plus a symbol check of the built .so against the device's bionic, adding shims (or bionic symbols in the ROM) for what is missing, and possibly `-Z build-std`. This must be the first go/no-go spike.

### Gaps
- Whether current Rust std actually links on API 17, and whether the floor has been raised above 19 (no 2025-26 announcement found).
- No benchmark of any candidate on Cortex-A9/A7 + Mali-400 class hardware.
- Whether vello_cpu / tiny-skia use NEON on 32-bit ARM.
- Current femtovg ES 2.0 status; hwui display-list behaviour and texture limits on the target device.

## 2. Text and images: platform Paint/BitmapFactory or Rust crates? Memory?

### Takeaway
Use the platform for text (Paint/Canvas). For images, the better design is memory-safe Rust decoders writing straight into an Android Bitmap, because decoding hostile bytes with a 2013 system's C codecs is the weaker choice.

### Cited Findings
- From Android 3.0 to 7.1, Bitmap pixel data lives on the Dalvik heap (native heap only from 8.0) — [Managing Bitmap Memory](https://developer.android.com/topic/performance/graphics/manage-memory)
- `BitmapFactory.Options.inSampleSize` decodes a subsampled image; a 2048x1536 image at sample size 4 takes about 0.75 MB instead of 12 MB in ARGB_8888 — [Loading Large Bitmaps](https://developer.android.com/topic/performance/graphics/load-bitmap)
- cosmic-text uses HarfRust for shaping and swash for rasterization, with color emoji and bidi; its font fallback uses lists from Chromium/Firefox, and platforms other than Linux/macOS/Windows "may need to implement font fallback"; Android is not mentioned — [cosmic-text README](https://github.com/pop-os/cosmic-text)

### Inferences
- Text via Paint: system fonts, fallback, emoji and glyph caching already resident and shared; no font crate in the APK. Cost: JNI for measurement, so measure in batches and cache word advances per (font, size). Limits: complex-script and web-font behaviour follow a 2013 platform; `Typeface.createFromFile` for web fonts parses untrusted fonts in old FreeType (background knowledge).
- Rust text (cosmic-text / parley + swash) gives identical, host-testable layout and safer web-font parsing, but adds its own font DB and glyph cache in RAM, needs Android fallback work, and on the Canvas path must still be blitted as bitmaps. Not for v1. Put text measurement behind a trait so tests can use a Rust or fake implementation.
- Image candidates (background knowledge, not researched this round): `zune-jpeg` or `jpeg-decoder`, `png`, `image-webp`, `gif`, `resvg` (SVG, builds on tiny-skia). Depend on the individual codec crates, not the `image` umbrella with default features, to keep size down.
- Memory rule: decode directly into a locked Bitmap buffer (NDK `jnigraphics`, `AndroidBitmap_lockPixels`; background knowledge) so there is no second Rust-heap copy. The pixels still count against the Dalvik heap limit on 4.2, so enforce a max decoded size, downscale to display size, evict off-screen images with an LRU, and use RGB_565 for opaque images when quality allows.
- BitmapFactory is the smallest and probably fastest option (platform codecs), and fine for a first prototype with trusted pages; it is a poor choice for hostile web input unless the ROM's codecs are patched and the decoder runs in the isolated process.
- SVG: defer; `resvg` is a sizeable dependency (background knowledge).

### Gaps
- No ARMv7 benchmark found for zune-jpeg or image-webp versus platform libjpeg/libwebp.
- Whether zune-jpeg supports scaled (DCT) decoding; if not, large JPEGs need full decode plus downscale, and libjpeg's inSampleSize wins on memory.
- WebP alpha/lossless/animation support level of 4.2.2's BitmapFactory was not confirmed.
- No size or RAM figures for cosmic-text on Android.

## 3. Networking, TLS and root certificates

### Takeaway
Start with blocking `ureq` on a small thread pool, rustls with the `ring` provider, and a bundled up-to-date root set (or an updated ROM CA store). Move to hyper + single-threaded tokio only if HTTP/2 proves necessary.

### Cited Findings
- ureq is blocking, pure Rust, forbids `unsafe`, keeps optional features off; gzip is on by default, brotli and cookies are opt-in features; default TLS is rustls with aws-lc-rs; default roots are Mozilla's via static `webpki-roots`, with an optional `platform-verifier` — [ureq README](https://github.com/algesten/ureq)
- Graviola supports only aarch64 and x86_64, so it is unusable on ARMv7 — [graviola README](https://docs.rs/crate/graviola/0.3.0/source/README.md)
- aws-lc-rs lists armv7-linux-androideabi with build and test checkmarks; non-FIPS builds need no bindgen — [aws-lc-rs platform support](https://aws.github.io/aws-lc-rs/platform_support.html), [requirements](https://aws.github.io/aws-lc-rs/requirements/index.html)
- rustls documents that `ring` runs on armv7 among other targets (older revision of the docs) — [rustls commit adjusting ring compatibility](https://git.brokenco.de/rust/rustls/commit/ac10422a898335230f64104b169461a50e9d61db)
- rustls prefers AES-GCM for hardware-acceleration reasons and says that without it you "should definitely" prefer ChaCha20-Poly1305; the post-quantum `X25519MLKEM768` exchange comes with the aws-lc-rs provider — [rustls defaults manual](https://docs.rs/rustls/latest/rustls/manual/_05_defaults/index.html)
- rustls-platform-verifier on Android calls the system TrustManager/trust store via JNI and a small Kotlin component; revocation checking needs API 24+; its README recommends it over static webpki-roots for Android clients because the OS store gets live updates — [rustls-platform-verifier](https://github.com/rustls/rustls-platform-verifier)

### Inferences
| Stack | For | Against |
|---|---|---|
| **ureq + threads (recommended start)** | Smallest, no async runtime, easy to audit | HTTP/1.1 only (background knowledge; README silent); one thread per in-flight request |
| hyper + tokio current-thread | HTTP/2, fine-grained streaming | More code: pooling, redirects, decompression, cookies are yours |
| reqwest | All-in-one browser-like client with HTTP/2 (background knowledge) | Pulls hyper, tokio and many dependencies; policy (cache, cookies, CORS) still needs engine control |
| smol | Smaller runtime | hyper/h2 ecosystem is tokio-first (background knowledge) |

- Cap about 6 connections per host and a global pool of 6-8 threads with small stacks; on 2 cores async buys little at this concurrency.
- Provider: `ring` (select it explicitly, since ureq/rustls default to aws-lc-rs). Smaller C build and longer history on armv7; aws-lc-rs works too if post-quantum is wanted, at the price of a bigger CMake/C build and likely API-17 symbol trouble. RustCrypto-based providers are immature/unaudited for this use (background knowledge).
- No AES hardware on Cortex-A7/A9: order ChaCha20-Poly1305 first.
- Roots: the "platform verifier is best" advice assumes a maintained OS store, which is false for a 2013 store (for example, stock Android below 7.1.1 lacks ISRG Root X1; background knowledge). Either (a) update the ROM's system CA store, which helps every app, and then use platform verifier or a Rust loader of that store; or (b) ship webpki-roots and update it with engine releases, accepting that user-installed CAs are ignored. For a ROM-integrated WebView replacement, (a) is preferable because WebView is expected to honour user CAs.
- Cookies: `cookie_store` via ureq's feature, plus own SameSite/third-party policy. Cache: simple disk LRU honouring Cache-Control/ETag (`http-cache-semantics` crate; background knowledge). Compression: gzip + brotli. Enforce limits on decompressed size, header size, redirects and timeouts.
- Note: the engine's own TLS fixes TLS only for pages the engine loads; other apps still use the old platform stack.

### Gaps
- No ARMv7 benchmark comparing ring, aws-lc-rs and RustCrypto handshake/bulk throughput, and no binary-size figures.
- Whether ring or aws-lc-rs build and run correctly against API 17 bionic.
- ureq's HTTP/2 status not stated in the fetched README.

## 4. Security: what must an engine parsing hostile input do?

### Takeaway
Rust removes most memory-safety bugs in the engine's own safe code, not logic bugs (same-origin, CSP, cookies) nor bugs in unsafe/C/JNI code or a JS engine. Plan a two-process design (networking/UI versus an isolated content process), fuzzing from day one, and fail-closed origin checks.

### Cited Findings
- `android:isolatedProcess="true"` runs a service in a special process "isolated from the rest of the system" with no permissions of its own, reachable only through the Service API — [service element](https://developer.android.com/guide/topics/manifest/service-element)
- Chrome on Android uses isolatedProcess as layer one and a Seccomp-BPF system call filter as layer two — [Chrome Android sandbox design](https://chromium.googlesource.com/chromium/src/+/HEAD/docs/security/android-sandbox.md)
- `Process.isIsolated()` has existed since Android 4.1, as a hidden API until Android 9 — [GeckoView isolated process docs](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/project/isolated-process/overview.html)
- The rust-ammonia `content-security-policy` crate parses policies and provides "basically all of the 'hooks' defined in the CSP standard", independent of HTML parser/DOM/network; version 0.9.0, MSRV 1.81 — [rust-content-security-policy](https://github.com/rust-ammonia/rust-content-security-policy)

### Inferences
- Process model: isolated service (available on API 17) does parsing, style, layout, image decoding and any script; the host process does network, cookies, storage and painting. IPC is Binder plus shared memory/pipes, with every message validated by the host. Cost: a second Dalvik process and IPC copies on a 1 GB device; measure it. Because the isolated side cannot create Bitmaps cheaply for the host, decoded pixels must cross via ashmem or be decoded into shared memory, then copied into the host Bitmap.
- Design the boundary (serializable messages, no shared globals) from the first milestone even if the first build is single-process; retrofitting is expensive.
- Seccomp needs a kernel with ARM seccomp filter support (mainline since 3.5 or a backport; background knowledge). Check the device kernel before counting on it; treat as optional hardening.
- A library replacement for WebView loads inside every app's process with that app's permissions, so the isolated content process matters more than for a standalone browser. If the Java API offers JS bridges, expose only `@JavascriptInterface`-annotated methods (API 17 rule; background knowledge).
- Same-origin policy: compute origins with the `url` crate, check in one module in the host process, default deny; CORS, mixed-content blocking, cookie scoping (public suffix list), file:// and content:// isolation, HSTS. CSP: use the crate above rather than writing one.
- Rust hygiene: `#![forbid(unsafe_code)]` in parser/layout crates, confine unsafe to the JNI crate; `panic = "unwind"` with `catch_unwind` at every JNI entry (a panic must not cross into Java); depth limits against stack overflow in DOM/CSS recursion; `cargo audit`/`cargo deny` in CI.
- Fuzzing: `cargo-fuzz` (libFuzzer) targets on the host for HTML, CSS, URL, headers, images, fonts and IPC messages, with a seeded corpus and allocation limits; keep the engine core Android-free so it can be fuzzed and tested on a host (background knowledge). Reuse html5ever/cssparser rather than new parsers.
- JavaScript, if added, is the largest attack surface; keep it off by default until the sandbox exists.

### Gaps
- Which SELinux mode/policy the target ROM applies to isolated_app on 4.2.2, and whether its kernel has seccomp filter support (not checked).
- The Chromium sandbox page text fetched did not give version-by-version limits for old Android.
- No source gathered on the `url` crate's origin semantics or cargo-fuzz on ARM; no audit data on the listed crates.
