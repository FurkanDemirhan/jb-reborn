# G1 — OpenGL ES 3.x on an OpenGL ES 2.0 GPU (translation layer)

Status: **G1.3 first version written, builds, untested on hardware** (requested 2026-12-03; decision D-018).
- `frameworks/native/opengl/libs/GLES3stub/gles3_emu.cpp` (≈570 lines, dir name kept for history): ~110 exported functions — all ES 3.0 additions in classes A/B/C below, plus the ES 2 entry points whose ES 3 semantics differ (`glTexImage2D` sized formats, `glRenderbufferStorage`, `glGetString/Integerv`, READ/DRAW framebuffer targets). VAOs/samplers/buffer maps/sync objects are emulated with `glGet*` state queries (no wrapping of ES 2 calls needed), extensions (`OES_vertex_array_object`, `OES_texture_3D`, `EXT_instanced_arrays`, `NV_framebuffer_blit`, `EXT_draw_buffers`, `OES_mapbuffer`, occlusion queries, `OES_get_program_binary`) are used when present.
- `libEGL` (`eglApi.cpp`): with **`persist.jbr.gles3=1`** ES 3 contexts are created as ES 2 contexts on the driver and `EGL_OPENGL_ES3_BIT_KHR` is advertised on ES 2 configs (default off = the policy below).
- `GL_VERSION` stays "OpenGL ES 2.0 …" unless **`persist.jbr.gles3.version=3`** (then shaders in `#version 300 es` still need the translator G1.2).
- NOT done: G1.1 (a software ES 2.0 so this can run in the QEMU harness at all), G1.2 (GLSL ES 3.00→1.00 translator), `glBlitFramebuffer` quad fallback, per-app ES3 opt-in, texture arrays, non-square matrices, UBOs/transform feedback (class C).

## Why
Android 4.x-era GPUs (the target Galaxy S3 Mini VE: Vivante-class, and most 2012–2013 SoCs) expose **OpenGL ES 2.0 only**. Apps with
`minSdk` ≥ 18–21 may require ES 3.0 (`<uses-feature android:glEsVersion="0x00030000" android:required="true"/>`, `EGL_CONTEXT_CLIENT_VERSION 3`,
`EGL_OPENGL_ES3_BIT_KHR`, `libGLESv3.so`, `#version 300 es` shaders) – 3D games, JUCE/Qt/Unity/Godot-based apps, many camera/photo editors.
Goal: they run on ES 2.0 hardware, with graceful capability reporting where something truly cannot be emulated. (D-014: compat is the invariant.)

## Architecture (user space only, no kernel change)
1. **EGL layer** (`frameworks/native/opengl/libs/EGL`): accept `EGL_CONTEXT_CLIENT_VERSION=3` / `EGL_CONTEXT_MAJOR_VERSION_KHR=3`; create the *vendor ES 2.0 context*
   underneath and attach an **ES3 emulation state** to it; add `EGL_OPENGL_ES3_BIT_KHR` to `EGL_RENDERABLE_TYPE` of every config that supports ES2.
   Policy: advertise ES3 only to apps that need it (manifest `glEsVersion` ≥ 3.0, checked in `egl_display`/package flag) — an app that has an ES2 fallback
   must keep getting ES2 (a half-emulated ES3 is worse than a native ES2 path).
2. **libGLESv3** (new real implementation, replaces the stub): dispatches ES 2.0 calls straight to the vendor driver and implements the ES 3.0 additions,
   classified by feasibility:
   - *A. direct / cheap mapping*: `glDrawRangeElements`→`glDrawElements`; `glGetInteger64v/glGetIntegeri_v`; `glGetStringi`; `glUniform{1..4}ui[v]`→int uniforms;
     `glUniformMatrix{2x3,3x2,2x4,4x2,3x4,4x3}fv`→padded square matrices; `glVertexAttribI*`→float attribs; `glTexStorage2D`→loop of `glTexImage2D`;
     `glClearBuffer*`→`glClear` + state; `glInvalidate*Framebuffer`→`GL_EXT_discard_framebuffer` or no-op; `glDrawBuffers(1,…)`.
   - *B. extension-backed when the driver has them, otherwise emulated*: VAOs (`GL_OES_vertex_array_object` or state-tracking in the layer), 3D textures/`glTexImage3D`
     (`GL_OES_texture_3D`), map buffer range / `glCopyBufferSubData` (`GL_OES_mapbuffer` or CPU shadow buffer flushed on unmap), `glBlitFramebuffer`
     (`GL_NV_framebuffer_blit`/`ANGLE_framebuffer_blit` or a textured full-screen quad), multisample renderbuffers (`GL_EXT_multisampled_render_to_texture`, else 1x),
     instancing (`GL_EXT_instanced_arrays` / repeated draws), query objects (`GL_EXT_occlusion_query_boolean`), sync objects (`EGL_KHR_fence_sync` / `glFinish`),
     sampler objects (track sampler state, apply at bind), `GL_EXT_texture_storage`, half-float/RG/R formats (luminance/alpha packing).
   - *C. not emulatable (reported as unsupported, `GL_INVALID_OPERATION`, capability queries say so)*: transform feedback, integer textures/framebuffers,
     texture arrays (maybe atlas emulation later), multiple render targets without `GL_EXT_draw_buffers`, UBO-heavy shaders beyond the rewrite below.
3. **Shader translator**: `#version 300 es` → GLSL ES 1.00 (`in/out`→`attribute/varying`, `layout(location=N)`→`glBindAttribLocation`, `texture()`→`texture2D`,
   fragment `out`→`gl_FragColor`, strip `flat/centroid/precision` extras, uniform blocks → individual uniforms, `texelFetch`/`textureLod` where `GL_EXT_shader_texture_lod`).
   Candidate toolchains: glslang → SPIR-V → **SPIRV-Cross** (`--es --version 100`, covers a lot, not integers/bit ops) or an ANGLE-translator based path; evaluate in G1.2.
4. **Capability reporting**: `GL_VERSION` "OpenGL ES 3.0 jbr-emu", `GL_MAX_*` from the ES2 driver clamped to ES3 minimums only where truly satisfied; `GL_EXTENSIONS` honest.

## Steps
- **G1.0** inventory: all ~250 ES 3.0 functions/enums into classes A/B/C above (table in this file, generated from `GLES3/gl3.h`; not in `ref/` yet → fetch Khronos headers).
- **G1.1** test-bed. *The QEMU harness has no GPU and its EGL is the stock software renderer (GLES 1.x only)*, so first provide **a software ES 2.0** for the harness
  (candidates: Mesa `softpipe`/`llvmpipe`-style swrast built for ARMv7 — `external/mesa3d` in the tree is a pruned stub; SwiftShader; or run the translation layer in a host test
  against Mesa/ANGLE on macOS). Decide in this step; log in `docs/BUILD-LOG.md`.
- **G1.2** shader translator spike (feature coverage on real corpus shaders, e.g. fm.helio/JUCE).
- **G1.3** EGL ES3 context + entry points class A, then B; unit tests per entry point against a reference (host Mesa).
- **G1.4** app tests: corpus apps that need ES3 (`fm.helio` today: libjuce_jni needs `libGLESv3.so`), plus small ES3 sample apps added to `corpus/extra.json`.
- **G1.5** performance/footprint pass (docs/08): no extra copies on the hot path, shadow buffers only when needed, lazy init.
Exit criteria: ES3 apps from the corpus start and render correctly on the harness; unsupported features fail loudly and queryably, never silently.

## Risks
Shader translation coverage; performance on Mali-400/Vivante-class GPUs; harness has no hardware GL (G1.1); some apps probe `GL_MAJOR_VERSION` and assume full ES3 —
the "advertise only when required" policy limits the blast radius.

## G1.2 shader translator + ES 2.0 re-exports (2026-12-03, C13)
- `frameworks/native/opengl/libs/GLES3stub/shader_translate.inc`: GLSL ES 3.00 → 1.00 at `glShaderSource` time (only sources starting with
  `#version 300 es`; ES 2 apps are untouched). Rules: `#version 100`; vertex `in`→`attribute`, `out`→`varying`; fragment `in`→`varying`;
  fragment `out` declarations removed and `#define`d to `gl_FragColor` (one output) or `gl_FragData[location]` (+`GL_EXT_draw_buffers`);
  `layout(location=N)` on vertex inputs → `glBindAttribLocation` right before `glLinkProgram` (shader→program tracking in glAttachShader);
  `flat/smooth/centroid` dropped; `texture/textureLod/textureProj/textureGrad` → `texture2D`/`textureCube` (+`LodEXT`/`GradEXT`, sampler type
  from the `uniform samplerXX` declarations); default `precision` for fragment shaders; `round`/`trunc` macros; `1u` literals → `1`.
  Qualifiers are rewritten only at global scope (brace and parenthesis depth 0), so function parameters `in/out` stay intact.
  Not translatable (logged, compiled best-effort, fails like on real ES 2 hardware): integer varyings/outputs, uint, texelFetch,
  textureSize, gl_VertexID/gl_InstanceID, uniform blocks, 3D/array/shadow samplers.
  Host test: `artifacts/scratch/g12/t.cpp` (clang++ on the Mac, includes the .inc with stub GL types).
- **Linker finding:** the 4.2 dynamic linker resolves an app library's undefined symbols only in its *direct* DT_NEEDED libraries, so an
  app linked against `libGLESv3.so` alone would not find `glClear` & co. in libGLESv2 → `gles2_forward.inc` (generated from GLES2/gl2.h,
  128 forwarders; entry points libGLESv3 implements itself are skipped) re-exports every ES 2.0 function.
- Still open: G1.1 software ES 2.0 for the QEMU harness (needed to test any of this live), per-app opt-in UI, quad-blit fallback for
  glBlitFramebuffer, instancing without the extension.

## Update 2026-12-23: per app, own dispatch table, larger translator (AC134)

**Switch.** Off by default. An app gets ES 3.0 only when the master switch is on *and* it is listed:
- `persist.sys.jbr.gles3=1` (or `persist.jbr.gles3=1`); alone this enables nothing any more.
- `persist.sys.jbr.gles3.apps0` … `apps9`: comma-separated process or package names, at most 91 characters each. `*` = every process (tests only).
- Settings > JB-Reborn > Compatibility > OpenGL ES 3.0 writes both and restarts the app. libEGL reads them once per process.
- `ActivityManagerService.jbrGles3Caller()` uses the same rule, so `ConfigurationInfo.reqGlEsVersion` is 3.0 for listed apps.
- `persist.jbr.gles3.version=2` makes a listed app's context report 2.0 again.

**How.** An emulated context has its own `gl_hooks_t` (the driver's ES 2 table with about 35 entries replaced), so calls through libGLESv2, Java `GLES20` and
`eglGetProcAddress` reach the layer too. State is kept per context or share group and freed with the context.

**Works:** GLSL ES 3.00, std140 uniform blocks, `gl_VertexID`/`gl_InstanceID`, `texelFetch`/`textureSize` (sampler2D, level 0), VAOs, buffer mapping and copies,
pixel buffers, instancing, `TexStorage`, R8/RG8, samplers, sync objects, colour blit.

**Fails with a clear error:** non-square and `row_major` matrices, block arrays, `#if` inside a block (Unity style), integer varyings, bit operators, `switch`,
shadow/array/3D samplers, transform feedback, integer textures. MSAA renders single-sampled. Look for `jbr-gles3:` in the shader info log.

**Tests.** `sh tests/gles3-host/run.sh` on the Mac (translator 128, state 69, end to end 19 + 19, list matching 12). On the phone: `tests/gles3-host/gles3check`.
On the phone (r111, GC1000, 2026-12-23): 0 failures. No real ES 3.0 app has been tried on it yet.
