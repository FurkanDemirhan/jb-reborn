# Inherit from a product makefile to bundle F-Droid, Aurora Store and microG:
#   $(call inherit-product, vendor/jbr/apps/jbr-apps.mk)
# Requires the C44 framework change (signature spoofing for microG + the jbr-apps init service).
PRODUCT_PACKAGES += \
    jbr-apps-install.sh \
    10-microg-gsfproxy.apk \
    20-microg-gmscore.apk \
    30-microg-fakestore.apk \
    40-fdroid.apk \
    50-aurora-store.apk \
    jbr-android7.properties \
    jbr-aurora-prefs.xml

# jbr [C94]: Storage Access Framework (picker + local storage provider)
PRODUCT_PACKAGES += \
    DocumentsUI \
    ExternalStorageProvider
