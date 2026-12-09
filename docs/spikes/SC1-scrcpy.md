# Spike SC1 — real scrcpy on 4.2.2 (2026-12-06; user decision: "direct scrcpy support")

Server under test: `/opt/homebrew/share/scrcpy/scrcpy-server` = scrcpy **5.0.1** (734 KB jar, dex 035, Kotlin resources). Source read from github.com/Genymobile/scrcpy tag v5.0.1.
Finding: **the unmodified server starts on Dalvik/4.2.2** (`CLASSPATH=... app_process / com.genymobile.scrcpy.Server 5.0.1 ...`, prints `Device: samsung GT-I8200Q (Android 4.2.2)`), then stops at the first missing hidden API.

## Requirement list (from the server source) vs 4.2.2
| Need | 4.2.2 | Action |
|------|-------|--------|
| `ActivityThread.sCurrentActivityThread` field (Workarounds) | missing (only `sThreadLocal`) — **first crash seen on device** | **C81** (staged) |
| `SurfaceControl.createDisplay/setDisplaySurface/setDisplayProjection/setDisplayLayerStack/open+closeTransaction/getBuiltInDisplay(int)` | present (4.2 API; scrcpy picks `getBuiltInDisplay` for SDK<29) | none |
| Display info via `DisplayManagerGlobal.getDisplayInfo`, `DisplayInfo.logicalWidth/...` | present | none (verify) |
| Input injection `InputManager.injectInputEvent(ev, mode)`; clipboard via IClipboard; rotation via IWindowManager | present, SDK-gated fallbacks in scrcpy | verify |
| **`MediaCodec.createInputSurface()` + `COLOR_FormatSurface`** (SurfaceEncoder.java:127-128) | **missing (API 18)** | **C82 (main work)** |
| `MediaCodec.createEncoderByType("video/avc")`, dequeueOutputBuffer loop | present | uses soft/HW encoder |
| `adb reverse` | missing in adbd; scrcpy falls back (`--force-adb-forward`, tunnel_forward) | none |
| audio capture (needs API 30 `AudioRecord` REMOTE_SUBMIX tricks) | n/a | `--no-audio` |

## C82 design: `MediaCodec.createInputSurface()` without porting 4.3's GraphicBufferSource
Port of the 4.3 OMX path (GraphicBufferSource, IOMX::createInputSurface, ACodec changes, BufferQueue consumer changes) is ~2000 lines across libstagefright/libgui/OMX and must work with the Marvell encoder's metadata/phys-address rules (C65/C66). Cheaper, robust alternative:
- **Emulated input surface** inside `android.media.MediaCodec`: for an ENCODE codec configured with `COLOR_FormatSurface`, `configure()` swaps in a color format the real encoder supports (I420/NV12 from `MediaCodecInfo`), and `createInputSurface()` returns a Surface backed by a native `BufferQueue` + `CpuConsumer` (same native building block as C76 ImageReader).
- A feeder thread locks each frame (RGBA_8888 from the SurfaceControl display mirror), converts to the encoder's YUV layout (NEON-friendly C loop), and `queueInputBuffer`s it with the frame timestamp; it re-sends the last frame every ≤500 ms (scrcpy's `KEY_REPEAT_PREVIOUS_FRAME_AFTER`, because SurfaceControl produces frames only on change).
- Cost: RGBA→YUV for 480x800@15 fps ≈ 6 Mpx/s ≈ <10% of one A9 core; 0 when unused. Works with `OMX.google.h264.encoder` and (if its input accepts byte buffers) the Marvell HW encoder.
Order: C76 (CpuConsumer-based ImageReader JNI) first, C82 reuses it.

## Next steps
1. C81 (staged) → Gemini builds framework, runs the command below, reports the next failure (expected: createInputSurface).
2. C82 after C76.
3. Test with the real host client: `scrcpy --no-audio --no-control -m 480 --video-bit-rate 2M` (then control).

Test command (device agent): `adb push /opt/homebrew/share/scrcpy/scrcpy-server /data/local/tmp/scrcpy-server.jar; adb shell "CLASSPATH=/data/local/tmp/scrcpy-server.jar app_process / com.genymobile.scrcpy.Server 5.0.1 scid=1a2b3c4d log_level=debug tunnel_forward=true audio=false control=false max_size=480"`

## Rotation fix (C100, 2026-12-06)
- Observed failure on `scrcpy` 5.0.1 rotation (`user_rotation 0 -> 1`): portrait `288x480` streamed cleanly, then on rotation `SurfaceControl.destroyDisplay` was a no-op (leaving the abandoned virtual `DisplayDevice` in SurfaceFlinger), `MediaCodec.reset()` was an empty stub so `MediaCodec.createInputSurface()` returned the dead `288x480` `JbrSurfaceInput` surface (`SurfaceTexture has been abandoned!`), and `OMX.MARVELL.VIDEO.H264ENCODER` produced 0 output frames when reused via `stop()->configure(480x288)->start()` (`T2_REUSE out=0` vs `T3_FRESH out=3` in `ScProbe`). Additionally `scrcpy-server` checked `IPowerManager.isInteractive()`, caught `NoSuchMethodException`, assumed screen-off, and injected `KEYCODE_POWER` on launch.
- C100 fixes `SurfaceFlinger::destroyDisplay` + null surface guards (`frameworks/native`), wires `SurfaceControl.destroyDisplay` (lives in `framework-compat.jar`), adds synchronous `JbrSurfaceInput.shutdown()` + `MediaCodec.reset()` (`native_release()` + `native_setup()`), and implements `IPowerManager.isInteractive()`.
- Verified on `GT-I8200Q` across `0 -> 1 -> 0` (`scrcpy -m 480 --no-window --no-audio --record=... --time-limit=15`): `17` portrait (`288x480`) + `65` landscape (`480x288`) + `91` portrait (`288x480`) decoded frames, `NO_ZERO_MEAN` across all 347 showinfo records, `Displays (2 entries)` throughout session and `Displays (1 entries)` after exit (`artifacts/shots/c100-v-{p1,land,p2}.png`).
