# Device-risk audit: what in the ROM may behave differently on the real GT-I8200 than in QEMU

Written 2026-12-04 by the ROM agent (code checked where marked ✔). QEMU = `vexpress-a9`, `TARGET_ARCH_VARIANT := armv7-a`, software
GL (`libGLES_android`), no RIL/Wi-Fi HAL, 1 GB, density 160, fake sdcard. Device = PXA986, **armv7-a-neon**, Vivante GPU blobs, density ~240.

## Checked at source level (grep/git of our tree on 2026-12-04 — not run on a device or a NEON build), no action expected
- ✔ **Kernel:** our bionic additions only use syscalls from ≤ 2.6.27 (epoll_create1, inotify_init1, timerfd, utimensat, sendfile64,
  mmap2); no getrandom/memfd. Stock 3.4.5 is enough (docs/KERNEL-3x-BACKPORTS.md for optional patches).
- ✔ **Dalvik mterp** was regenerated for all ARM variants incl. `InterpAsm-armv7-a-neon.S` (commit 32a519d, METHOD_SUPER).
- ✔ **No QEMU-only code in the framework/services** beyond stock AOSP (`ro.kernel.qemu`, `qemu.sf.lcd_density` are stock checks).
  QEMU-only behaviour is confined to `overlay/device/jbr/qemu_arm` (`ro.jbr.fakesd=1`, `jbrnet` init service, egl.cfg for software GL).
- ✔ **System image** content ≈ 189 MB (ac3z2, QEMU product) — the community goldenve3g tree gives SYSTEM = 0x5F100000 ≈ 1.49 GiB (verify with the phone's PIT).
- ✔ **RIL** on this phone is Marvell's `libmarvell-ril.so` (community tree) — the AOSP 4.2 `RIL.java` may need a vendor subclass; nothing in our framework changes touched telephony RIL code.

## Risks to test first on the device (highest first)
1. **armv7-a-neon build has never run.** Everything (Dalvik JIT/mterp, Skia, bionic memcpy variants) was only exercised as
   `armv7-a`. Our Dalvik changes touch the JIT front end (invoke-super on interfaces, C25 optimizer, `<init>` resolution C29) and
   the verifier — the generated Thumb-2 code paths are shared, but run the guest test (`scripts/staged/guest-test-T.java`) on the
   device first; if Dalvik misbehaves, retry with `dalvik.vm.execution-mode=int:fast` to separate JIT from interpreter bugs.
2. **Hardware GL (Vivante) instead of software GL.** HWUI ran on Android's *software* GLES in QEMU, so the GL code paths are
   exercised but driver quirks are not: shader precision, max texture size, `GL_OES_EGL_image_external`, EGL configs.
   Our `libGLESv3` (GLES 3→2 forwarding + GLSL ES 3.00→1.00 translation, `frameworks/native`, docs/spikes/G1) must forward to the
   vendor GLES2 through the EGL loader — check `egl.cfg`/`/system/lib/egl/` naming of the MRVL blobs and that apps asking for an
   ES3 context degrade properly. Watch Compose/Flutter/game apps.
3. **Vendor blobs vs our bionic.** Blobs were linked against stock 4.2 bionic. We only *added* symbols (fortify `__*_chk`, API 21
   functions, `__cmsg_nxthdr`, log2, `dl_iterate_phdr`) and changed `pthread_cond` (bit 1 of condattr/value = monotonic clock;
   a zero-initialised cond is unchanged). Risk: a blob that defines one of the new symbols itself (interposition, harmless) or
   that inspects `pthread_cond_t` internals (unlikely). Check `logcat`/linker errors at HAL load.
4. **camera2:** our `CameraManager` (C10) reports **no cameras**, and the C36 camera2 types are link-only. On the phone the legacy
   `android.hardware.Camera` works, but CameraX/camera2 apps will say "no camera". Future work (rom-agent): a camera2 LEGACY
   implementation over Camera1, like Android 5 did — needs the device to test.
5. **Media session → lock screen (C31)** uses `RemoteControlClient` + media-button PendingIntent; untested even in QEMU UI.
6. **Storage:** QEMU fakes a mounted sdcard (`ro.jbr.fakesd`). On the device vold + the real sdcard/emulated storage must work;
   our PackageParser grants implicit storage permissions for targetSdk ≥ 19 apps (AC21) — verify app-specific dirs on the real sdcard.
7. **Networking:** in QEMU ConnectivityService sees *no* network (apps think they are offline; staged fix C29 harness only).
   On the phone Wi-Fi/mobile are real → apps take different (online) code paths that the corpus never exercised.
8. **Density 240 vs 160:** apps load hdpi resources; our framework-res additions (public ids, Material aliases to Holo) have no
   density-specific assets, fine — but check Toolbar/ActionBar heights (`actionBarSize`) and the hand-written Toolbar layout.
9. **Fonts (C37)** are cached in `java.io.tmpdir` (`/data/data/<pkg>/cache` set by ActivityThread) — verify tmpdir is set before
   AndroidX loads fonts.
10. **Memory:** Dalvik stack sizes were raised (64 K default, 256 K main thread, C12) and core.jar grew with the Java 8 library;
   measure PSS/boot time on the phone (docs/08, OPTIMIZATION-LOG) and enable zram (kernel P1).
11. **Telephony/AccountManager:** C29 lets apps manage accounts of their own authenticator without MANAGE_ACCOUNTS — fine on a
   phone, but re-check Google-account-less setups and Samsung blobs that might expect TouchWiz framework classes (camera, RIL).

## Request channel
Problems that need framework/libcore/Dalvik/bionic changes → write them in `docs/SHARED-NOTES.md` (Open questions / Log) for the rom-agent.
