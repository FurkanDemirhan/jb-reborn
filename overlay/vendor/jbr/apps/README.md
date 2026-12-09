# vendor/jbr/apps — bundled F-Droid, Aurora Store, microG

- `apps.lock`: pinned versions, URLs and sha256 (official repos: https://f-droid.org/repo, https://microg.org/fdroid/repo).
  GmsCore 0.3.18 (minSdk 19), GsfProxy v0.1.0, FakeStore 0.3.18, F-Droid 2.0.3 (minSdk 24), Aurora Store 4.8.4 (minSdk 23) —
  all install on JB-Reborn because `ro.jbr.compat.maxminsdk=29`.
- `./fetch-apks.sh` downloads + verifies them into `apk/` (git-ignored, ≈132 MB). Then `scripts/apply-overlay` copies them to
  `aosp-4.2.2/vendor/jbr/apps`.
- Products opt in with `$(call inherit-product, vendor/jbr/apps/jbr-apps.mk)` (the device product; not the QEMU corpus product).
- Why not /system/app: on 4.2 system apps get no native-library extraction, and these APKs each ship their own `libc++_shared.so`
  → they are installed once as normal apps after the first boot (`jbr-apps-install.sh`, init service `jbr-apps`), so they keep their
  own libs and can update themselves.
- microG needs signature spoofing (framework change C44: permission `android.permission.FAKE_PACKAGE_SIGNATURE`, dangerous):
  after first boot open microG Settings → Self-Check and grant what it asks.

## Aurora Store device profile "Android 7 (API 24)" (2026-12-08, user idea)
Aurora tells Google Play which device it is; its built-in profiles start at Android 10 (API 29) and without one it reports this phone as SDK 17 (Play then offers almost nothing, e.g. WhatsApp "no compatible build").
`profiles/jbr-android7.properties` is a custom profile for the real hardware class (GT-I8200Q: armeabi-v7a, 480x800/240 dpi, GLES 2.0, Android 7.0 / SDK 24, features = what the ROM declares). With API 24 Play serves the newest
version that still supports Android 7: lighter and less dependent on API 26-29 than the "latest" build an API 29 profile gets. The profile is copied by `jbr-apps-install.sh` into `/data/data/com.aurora.store/files/SpoofConfigs/`;
it is **pre-selected** on the first boot after Aurora is installed: the script writes `com.aurora.store_preferences.xml` (`DEVICE_SPOOF_ENABLED=true` + `DEVICE_SPOOF_PROPERTIES` = the profile as a JSON map incl. `CONFIG_NAME`, format taken from a real selection on the phone) only if Aurora has no preferences yet. If Aurora has run already, log out/in after choosing the profile in Settings -> Spoof manager. Nothing is shown in the Spoof manager list for files in `SpoofConfigs/` (Aurora lists only built-in profiles), the preseeded preference is what activates it. Never raise this above 24-29: `ro.jbr.compat.maxminsdk` stays 29.
