# Inherit from a product makefile to bundle F-Droid, Aurora Store and microG:
#   $(call inherit-product, vendor/jbr/apps/jbr-apps.mk)
# Requires the C44 framework change (signature spoofing for microG + the jbr-apps init service).
PRODUCT_PACKAGES += \
    jbr-apps-install.sh \
    GsfProxy.apk \
    GmsCore.apk \
    FakeStore.apk \
    FDroid.apk \
    AuroraStore.apk \
    jbr-android7.properties \
    jbr-aurora-prefs.xml \
    jbr-fdroid-repos.json

# jbr: native libraries of the apps above, one folder per APK (PackageManagerService.jbrBundledLibDir)
PRODUCT_COPY_FILES += $(foreach so,$(wildcard vendor/jbr/apps/apk/lib/*/*.so),$(so):system/app-lib/$(patsubst vendor/jbr/apps/apk/lib/%,%,$(so)))

# jbr [C94]: Storage Access Framework (picker + local storage provider)
PRODUCT_PACKAGES += \
    DocumentsUI \
    ExternalStorageProvider

# jbr [AC143]: call recorder as a system app; off until the user turns it on (vendor/jbr/bcr/fetch.sh first)
PRODUCT_PACKAGES += \
    BCR \
    libandroidx.graphics.path
