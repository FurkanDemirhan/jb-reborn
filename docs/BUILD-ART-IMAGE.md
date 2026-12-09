# Building the ART image (GT-I8200 / goldenve3g) from this repo

**Status: written from the build chains used by the maintainer (scripts/art/*, /tmp/chain-rNN.sh); NOT yet replayed on a clean machine — expect to fix small things, and please open an issue.**
**Overview:** sync AOSP 4.2.2 -> apply our patches -> create the ART tree -> build the ART runtime (host dex2oat, target libart/libjavacore/ICU) -> build the system image (it also compiles the boot image with the freshly built dex2oat) -> flash. Plan a few hours of build time and ~200 GB of disk.

**Troubleshooting:** an empty/0-byte `boot.oat` means dex2oat aborted (see docs/HANDOFF.md, hard-coded vtable lengths); `crtbegin_dynamic.o` missing in the target ART build means the `-v jbr-out-art:/out` volume has no goldenve3g objects yet (build `libc`/`linker` once with `JBR_LUNCH=jbr_goldenve3g-eng scripts/dsh /work/scripts/jbr-make linker libdl`); if the image still contains old files after you changed an installed file set (e.g. CA certificates), delete the stale files from the product out directory and rebuild.

Needs: macOS or Linux with Docker (Colima VM on macOS, ~40 GB RAM, 200 GB disk, case-sensitive volume), `repo`, git, python3, xz, `patch`.

1. **AOSP 4.2.2 + our device tree**
   ```
   mkdir jbr && cd jbr && git clone https://github.com/FurkanDemirhan/jb-reborn.git   # private repo: needs access
   mkdir aosp-4.2.2 && cd aosp-4.2.2
   repo init -u https://android.googlesource.com/platform/manifest -b android-4.2.2_r1.2 --depth=1
   mkdir -p .repo/local_manifests && cp ../jb-reborn/publish/local_manifests/jbr.xml .repo/local_manifests/   # device tree + upstream kernel
   repo sync -c --no-tags --no-clone-bundle
   cd ../jb-reborn && ln -s ../aosp-4.2.2 aosp-4.2.2 && scripts/apply-patches      # our commits (patches/) + overlay/
   ```
2. **Reference trees** (read-only sources of the ART runtime, libcore, Android 10 code): `scripts/sync-ref android-5.1 android-5.1.1_r38 manifests/ref-ladder-projects.txt`, same for `android-7.1` (android-7.1.2_r39) and `scripts/sync-ref android-10 android-10.0.0_r47 manifests/a10-ref-projects.txt`.
3. **ART tree**: `scripts/setup-aosp-art.sh` (copies aosp-4.2.2 to aosp-art and applies `publish/art/aosp-art.diff.xz`, the 5.1 libcore + glue as a diff, 2.4 MB).
4. **Builder image**: `docker build -t jbr-builder -f docker/Dockerfile docker` (Ubuntu 14.04 amd64).
5. **Proprietary vendor files are NOT in this repo**: run `publish/extract-blobs.sh` against your own phone / stock firmware (list: `publish/proprietary-files.txt`) into `vendor/samsung/goldenve3g`.
6. **Java 8 library (J1)**: `tools/j1/build.sh` (needs a JDK17 tarball and R8, see docs/spikes/J1-java8-library.md).
7. **ART runtime** (outputs go to `artifacts/art/arm/`; the libs must also be copied to `aosp-art/libcore/art-prebuilt/` — the image build does NOT refresh that directory):
   ```
   docker run --rm --platform linux/amd64 -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-host-build.sh          # host dex2oat (x86_64)
   docker run --rm --platform linux/amd64 -v jbr-out-art:/out -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-target-build.sh   # libart, libart-compiler, dex2oat (ARM); needs crtbegin_dynamic.o in the out volume
   docker run --rm --platform linux/amd64 -v $PWD:/w -v jbr-out-device:/out:ro -w /w jbr-builder /w/scripts/art/run-libcore-build.sh  # libjavacore
   docker run ... scripts/art/run-icu-build.sh                                                                       # ICU 53 for ART
   ```
8. **System image**: `JBR_JOBS=4 ART_OUT=device-art-rNN scripts/art/build-device-image.sh`, then `scripts/art/inject-libart.sh device-art-rNN device-art-rNN1`, then check that `/framework/arm/boot.oat` in the image is ~50 MB (an EMPTY boot.oat = dex2oat aborted, see HANDOFF "HARD-CODED VTABLE LENGTHS").
9. **Flash** (system partition only; boot.img of r182 works): docs/SHARED-NOTES.md "recovery-adb" method (`adb reboot recovery`, push `simg2img` ARM static + system.img to /tmp, write to `/dev/block/mmcblk0p15`, `adb reboot recovery_done`). Back up EFS/NVM/MODEM first (`docs/DEVICE-BRINGUP-S3MINIVE.md`). You flash at your own risk.
10. Test: QEMU path `scripts/art/qemu-art-cycle.sh`, corpus `scripts/corpus-parallel.sh`, self-tests `scripts/compat-selftest.py` (README + docs/HANDOFF.md).
