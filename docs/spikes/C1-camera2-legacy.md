# Spike C1 — camera2 (API 21) LEGACY on top of android.hardware.Camera (2026-12-06)

Goal: CameraX / camera2 apps (`CameraManager`, `CameraDevice`, `CameraCaptureSession`, `ImageReader`) work on the GT-I8200, whose HAL is
camera HAL1 only. Android 5.0/5.1 solved this with the **LEGACY** layer (`android.hardware.camera2.legacy`): camera2 calls are translated to
`android.hardware.Camera` (HAL1) calls in Java. Source: `ref/android-5.1/frameworks/base/core/java/android/hardware/camera2/`.

## Measured scope (trial javac of the whole 5.1 camera2 tree against our framework.jar + compat/promoted overlays)
Only **81 errors, all expected**:
- AIDL/Binder types absent in 4.2.2: `ICameraService`, `ICameraServiceListener`, `ICameraDeviceUser`, `ICameraDeviceCallbacks` (+ small parcelables).
- `android.hardware.Camera` deltas: `openUninitialized()`, `cameraInitUnspecified(int)`, `disableShutterSound()`, `Parameters.copyFrom/same(Parameters)/getParametersCopy`, `CameraInfo`.
- `ImageFormat.YUV_420_888 / RAW_SENSOR / isPublicFormat`, `MessageQueue.isIdling()`, `java.lang.SafeVarargs`.
- `DngCreator` (needs TIFF JNI) → leave out (stub).
So the *Java* part is cheap. The legacy shim (`CameraDeviceUserShim.connectBinderShim`) is plain Java and can be called in-process: **no native camera service needed**.

## Not Java-only (corrects my earlier "Java-only" estimate)
Three native pieces are needed in libandroid_runtime / libmedia_jni:
1. `android_hardware_camera2_CameraMetadata.cpp` — CameraMetadataNative on `system/media/camera` (libcamera_metadata present in 4.2.2). 5.1's file uses the C++ `CameraMetadata` wrapper (frameworks/av, absent) → use the C API.
2. `android_hardware_camera2_legacy_LegacyCameraDevice.cpp` — Surface ops used to push JPEG/YUV frames into app surfaces (`native_window_*`; all present in 4.2.2 `system/window.h`).
3. `android_media_ImageReader.cpp` — 4.2.2 ships `Image.java/ImageReader.java` (hidden) but **no JNI**; needs CpuConsumer (present in libgui, older BufferQueue API than 5.1 → adapt).
Also: framework.jar 65,536-method cap → camera2 goes into `framework-compat` (add `android.hardware.camera2` to `scripts/api-stubgen-classes.relocate`).

## Ladder (each rung = staged patch, device-verified)
| Rung | Patch | Content | Verify |
|------|-------|---------|--------|
| 1 | C74 | Java: import 5.1 camera2 (impl, legacy, marshal, utils, dispatch, params), AIDLs, in-process `CameraManager` (ids from `Camera.getNumberOfCameras`, open via `CameraDeviceUserShim`), Camera/ImageFormat/MessageQueue deltas; DngCreator stub | javac + dex size check |
| 2 | C75 | JNI CameraMetadataNative | `getCameraCharacteristics` on device, HARDWARE_LEVEL_LEGACY |
| 3 | C76 | JNI ImageReader (+ ImageFormat constants) | ImageReader YUV/JPEG round trip test app — **DONE/VERIFIED** (`JbrCpuConsumer` over 4.2.2 `CpuConsumer`, JPEG + YUV_420_888 + RGBA_8888 `lockHardwareCanvas`) |
| 4 | C77 | JNI LegacyCameraDevice | openCamera + preview + JPEG capture + `getKeys()` + `quitSafely()` clean close — **DONE/VERIFIED** on GT-I8200Q (`persist.jbr.camera2=1`, back cam 0 + front cam 1, `EXIT=0`) |
Cost: ~+1.5 MB framework-compat dex (loaded lazily by camera2 users only), +~60 KB native, 0 RAM unless a camera2 app runs.
Risk: HAL1 on this Marvell stack (PXA986 `MRVL_HARDWARE` CameraParameters quirks, C40/C43) decides preview/JPEG quality; the LEGACY path only uses what HAL1 already does for the stock Camera app.

## Fetched reference files (2026-12-06, AOSP android-5.1.1_r38, ~230 KB total, into ref/android-5.1/)
frameworks/av: camera/CameraMetadata.cpp, camera/VendorTagDescriptor.cpp (unused), include/camera/{CameraMetadata,VendorTagDescriptor}.h;
system/media: camera/src/{camera_metadata.c,camera_metadata_tag_info.c}, camera/include/system/{camera_metadata,camera_metadata_tags,camera_vendor_tags}.h,
private/camera/include/camera_metadata_hidden.h.
