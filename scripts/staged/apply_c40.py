#!/usr/bin/env python3
"""C40 (device request from the Gemini device-orchestrator, 2026-12-04): Marvell PXA986 blob ABI on GT-I8200.
1. CameraParameters: the 25 constants camera.mrvl.so imports (list read from the blob's dynamic symbols) -> libcamera_client.
   Unconditional (extra exported strings; no behaviour change elsewhere). ImageFormat.I420 (0x12) / UYVY (0x16), @hide.
2. HWComposer: hwc_layer_1_t gets `int32_t alpha` after `blending` and SurfaceFlinger fills it (plane alpha), ONLY under
   MRVL_HARDWARE (set by the device BoardConfig: COMMON_GLOBAL_CFLAGS += -DMRVL_HARDWARE) -> QEMU/other builds unchanged.
   Ported from zvihell's CM-11 patches (hardware_libhardware e36f0ea1 + frameworks_native ab834556), adapted to 4.2.2
   (LayerBase::setGeometry; the 4.4 extra function pointers occupy the same reserved_proc slots -> not needed; the 4.4
   FB-close/vsync changes are not taken).
3. GPS: GpsSvInfo gets `int unknown_samsung_field` at offset +20 (24 bytes, GpsSvStatus 788 — layout disassembled from
   libagps_hal.so mrvlGpsHsmUpdateSvStatus by the device-orchestrator), under MRVL_HARDWARE.
Idempotent. Apply only when NO build uses this tree (rom-agent and device builds share aosp-4.2.2/)."""
import os
T = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def edit(rel, old, new, marker):
    p = T + rel; s = open(p).read()
    if marker in s: print("already:", rel); return
    assert old in s, (rel, old[:60]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)
CP = [("PIXEL_FORMAT_YUV420P_I420", "yuv420p-i420"), ("PIXEL_FORMAT_YUV422I_UYVY", "yuv422i-uyvy"), ("PIXEL_FORMAT_YUV422P", "yuv422p"),
      ("KEY_CONTRAST", "contrast"), ("KEY_MIN_CONTRAST", "min-contrast"), ("KEY_MAX_CONTRAST", "max-contrast"),
      ("KEY_SATURATION", "saturation"), ("KEY_MIN_SATURATION", "min-saturation"), ("KEY_MAX_SATURATION", "max-saturation"),
      ("KEY_SUPPORTED_BURST_CAPTURE_MODES", "burst-capture-values"), ("KEY_MAX_BURST_CAPTURE_NUM", "max-burst-capture-num"),
      ("BURST_CAPTURE_MODE_OFF", "off"), ("BURST_CAPTURE_MODE_FAST", "fast"), ("BURST_CAPTURE_MODE_INFINITE", "infinite"),
      ("KEY_SUPPORTED_HDR_MODES", "hdr-mode-values"), ("HDR_MODE_OFF", "off"), ("HDR_MODE_ON", "on"),
      ("ISO_MODE_AUTO", "auto"), ("ISO_MODE_50", "ISO50"), ("ISO_MODE_100", "ISO100"), ("ISO_MODE_200", "ISO200"),
      ("ISO_MODE_400", "ISO400"), ("ISO_MODE_800", "ISO800"), ("ISO_MODE_1600", "ISO1600"), ("ISO_MODE_3200", "ISO3200")]
assert len(CP) == 25
edit("frameworks/av/include/camera/CameraParameters.h", "    static const char PIXEL_FORMAT_YUV422SP[];",
     "    static const char PIXEL_FORMAT_YUV422SP[];\n    // jbr [device C40]: Marvell camera HAL (camera.mrvl.so) imports these\n" +
     "".join("    static const char %s[];\n" % n for n, _ in CP), "jbr [device C40]")
edit("frameworks/av/camera/CameraParameters.cpp", 'const char CameraParameters::PIXEL_FORMAT_YUV422SP[] = "yuv422sp";',
     'const char CameraParameters::PIXEL_FORMAT_YUV422SP[] = "yuv422sp";\n// jbr [device C40]: Marvell camera HAL (camera.mrvl.so) imports these\n' +
     "".join('const char CameraParameters::%s[] = "%s";\n' % (n, v) for n, v in CP), "jbr [device C40]")
edit("frameworks/base/graphics/java/android/graphics/ImageFormat.java", "    public static final int YUY2 = 0x14;",
     "    public static final int YUY2 = 0x14;\n\n    /** jbr [device C40]: Marvell camera formats (I420 planar, UYVY packed). @hide */\n    public static final int I420 = 0x12;\n    /** @hide */\n    public static final int UYVY = 0x16;", "jbr [device C40]")
edit("frameworks/base/graphics/java/android/graphics/ImageFormat.java", "            case YUY2:\n                return 16;",
     "            case YUY2:\n                return 16;\n            case I420:   // jbr [device C40]\n                return 12;\n            case UYVY:\n                return 16;", "case I420:   // jbr [device C40]")
edit("hardware/libhardware/include/hardware/hwcomposer.h", "            int32_t blending;\n",
     "            int32_t blending;\n\n#ifdef MRVL_HARDWARE\n            /* jbr [device C40]: Marvell HWC (hwcomposer.mrvl.so) layout: plane alpha right after blending */\n            int32_t alpha;\n#endif\n", "jbr [device C40]")
SF = "frameworks/native/services/surfaceflinger/"
edit(SF + "DisplayHardware/HWComposer.h", "        virtual void setBlending(uint32_t blending) = 0;\n",
     "        virtual void setBlending(uint32_t blending) = 0;\n#ifdef MRVL_HARDWARE\n        virtual void setAlpha(uint32_t alpha) = 0;   // jbr [device C40]\n#endif\n", "jbr [device C40]")
edit(SF + "DisplayHardware/HWComposer.cpp", "    virtual void setBlending(uint32_t blending) {\n        getLayer()->blending = blending;\n    }\n",
     "    virtual void setBlending(uint32_t blending) {\n        getLayer()->blending = blending;\n    }\n#ifdef MRVL_HARDWARE\n    virtual void setAlpha(uint32_t alpha) {   // jbr [device C40]\n        getLayer()->alpha = alpha;\n    }\n#endif\n", "jbr [device C40]")
edit(SF + "LayerBase.cpp", "                HWC_BLENDING_COVERAGE);\n    }\n",
     "                HWC_BLENDING_COVERAGE);\n    }\n#ifdef MRVL_HARDWARE\n    layer.setAlpha(drawingState().alpha);   // jbr [device C40]: Marvell HWC plane alpha (0..255)\n#endif\n", "jbr [device C40]")
edit("hardware/libhardware/include/hardware/gps.h", "    /** Azimuth of SV in degrees. */\n    float   azimuth;\n} GpsSvInfo;",
     "    /** Azimuth of SV in degrees. */\n    float   azimuth;\n#ifdef MRVL_HARDWARE\n    /** jbr [device C40]: Samsung/Marvell libagps_hal.so layout (24 bytes; GpsSvStatus 788), written as 0 by the HAL */\n    int     unknown_samsung_field;\n#endif\n} GpsSvInfo;", "jbr [device C40]")
print("C40 applied")
