# JB-Reborn generic ARMv7 test product (QEMU harness). Device-agnostic: no vendor code. See docs/05-roadmap.md Phase 3.
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base.mk)

PRODUCT_NAME := jbr_qemu_arm
PRODUCT_DEVICE := qemu_arm
PRODUCT_BRAND := jbr
PRODUCT_MODEL := JBR QEMU ARM

PRODUCT_COPY_FILES += \
    device/jbr/qemu_arm/init.jbrqemu.rc:root/init.jbrqemu.rc \
    device/jbr/qemu_arm/ueventd.jbrqemu.rc:root/ueventd.jbrqemu.rc \
    device/jbr/qemu_arm/vold.fstab:system/etc/vold.fstab \
    device/jbr/qemu_arm/egl.cfg:system/lib/egl/egl.cfg

# Software GL (libGLES_android) needs egl.cfg; SurfaceFlinger needs a density.
PRODUCT_PROPERTY_OVERRIDES += ro.sf.lcd_density=160

# AC1 (docs/04): accept apps whose minSdkVersion is up to 29 although SDK_INT stays 17.
PRODUCT_PROPERTY_OVERRIDES += ro.jbr.compat.maxminsdk=29
# harness only: external storage is a tmpfs on /mnt/sdcard (init.jbrqemu.rc) reported as mounted by MountService
PRODUCT_PROPERTY_OVERRIDES += ro.jbr.fakesd=1

# Dalvik heap for a 1 GB device (docs/08): without these Dalvik defaults to a 16 MB app heap and a full-screen bitmap OOMs.
PRODUCT_PROPERTY_OVERRIDES += \
    dalvik.vm.heapstartsize=8m \
    dalvik.vm.heapgrowthlimit=64m \
    dalvik.vm.heapsize=128m \
    dalvik.vm.heapminfree=2m \
    dalvik.vm.heapmaxfree=8m \
    dalvik.vm.heaptargetutilization=0.75

# jbr [A79]: app compilation inside QEMU (TCG) is far too slow: keep /data apps interpret-only on the emulator (the corpus baseline run-art36 was interpret-only too)
PRODUCT_PROPERTY_OVERRIDES += persist.jbr.aot.maxkb=0

# jbr [BLE test]: virtual Bluetooth over the second UART (tests/ble-virtual). Off by default, so corpus images stay as they are.
ifeq ($(JBR_QEMU_BLE),true)
PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/android.hardware.bluetooth.xml:system/etc/permissions/android.hardware.bluetooth.xml \
    frameworks/native/data/etc/android.hardware.bluetooth_le.xml:system/etc/permissions/android.hardware.bluetooth_le.xml
PRODUCT_PACKAGES += libbt-vendor JbrBleTest
endif

# jbr [AC233]: a fake fingerprint sensor steered by "setprop debug.jbr.fp" (simulator only; off by default, so corpus
# images stay as they are). Never add it to a phone.
ifeq ($(JBR_QEMU_FP),true)
PRODUCT_PACKAGES += fingerprint.jbrqemu
endif

# jbr [AC232]: fake sensor hub and infrared transmitter, silent unless persist.jbr.fakehal=1
PRODUCT_PACKAGES += sensors.jbrqemu consumerir.jbrqemu

# jbr [GVM]: optional host GPU rendering for the harness (off unless androidboot.jbr_gl=host)
PRODUCT_COPY_FILES += \
    device/jbr/qemu_arm/init.jbrgl.host.rc:root/init.jbrgl.host.rc \
    device/jbr/qemu_arm/egl.cfg.host:root/egl.cfg.host
PRODUCT_PACKAGES += libEGL_emulation libGLESv1_CM_emulation libGLESv2_emulation gralloc.hostgl

# jbr [AC234]: a fake NFC chip inside the NFC app (NfcJbrFake, no native code) and a small card/reader test app
# (simulator only; off by default, so corpus images stay as they are). The empty nfc_nci file only says "the chip
# is there" to system_server. Never add it to a phone.
ifeq ($(JBR_QEMU_NFC),true)
PRODUCT_PACKAGES += NfcJbrFake JbrNfcTest
PRODUCT_COPY_FILES += device/jbr/qemu_arm/nfc/nfc_nci.jbrqemu:system/lib/hw/nfc_nci.jbrqemu.so
endif
