# arm64 test target (Apple HVF). Same product as jbr_qemu_arm, other architecture.
$(call inherit-product, device/jbr/qemu_arm/jbr_qemu_arm.mk)
PRODUCT_NAME := jbr_qemu_arm64
PRODUCT_DEVICE := qemu_arm64
