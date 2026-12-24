# GT-I8200Q (`goldenve3g`) Hardware Support & Bring-Up Checklist

- **Model / Marketing Name:** Samsung Galaxy S III Mini Value Edition (`GT-I8200Q`, Turkey SKU; `ro.product.device=goldenvess3g` / `goldenve3g`)
- **Stock Baseline:** `I8200QJVUAOI1` / `I8200QTURAOI1` / `I8200QJVUAOI2`, kernel `3.4.5-2848715 #2 SMP PREEMPT Wed Sep 16 13:40:02 KST 2015` (stock prebuilt `zImage`)
- **ROM Baseline:** JB-Reborn (`aosp-4.2.2`, branch `jbr-dev`) through **`C108` (`AC89`)** + **`PW1-P0/P1`** + **`LOCK1`** verified

> **Legend:** `[x]` Verified working | `[~]` Partially working / software verified (physical/field test pending) | `[ ]` Not working or unimplemented | `[—]` Not present in `GT-I8200Q` hardware variant

---

## 1. Full Hardware Inventory (`GT-I8200Q` Specs vs On-Silicon Verification)

| Subsystem | Published Spec (`GT-I8200Q`) | Actual Chipset / Node Observed on Device | Status |
|---|---|---|---|
| **SoC / CPU** | Marvell PXA986 (Dual-core 1.2 GHz Cortex-A9) | Marvell PXA986/PXA988 (`ro.hardware=pxa988`, `312/624/1066/1248 MHz`, `interactive`, `cpuidle C1/C2/D1P/D1`) | `[x]` Verified (`C104` `interactive`: `95.5% @ 312 MHz` idle, `28.0 °C`) |
| **GPU** | Vivante GC1000 | `galcore` (`156/312/416/624 MHz`, `ondemand`, GLESv2 `4.6.9:4651`) | `[x]` Verified |
| **VPU (HW Video)** | 720p30 encode/decode | `pxa-coda7542` (`IRQ 57`, `devfreq-vpu` `156–416 MHz`) | `[x]` Verified (`C65`, `C66`, `C100`, `C101`) |
| **Crypto / IOMMU** | Hardware crypto + ION | `/dev/geu` (`IRQ 72`), `/dev/ion` | `[x]` Verified |
| **Memory (RAM)** | 1 GB LPDDR2 | ~800+ MB usable (`devfreq-ddr` `156–533 MHz`) | `[x]` Verified |
| **Internal Storage** | 8 GB eMMC | `mmcblk0` `SEM08G` (`15,269,888` sectors) | `[x]` Verified |
| **External Storage** | Dedicated microSDHC slot (up to 32 GB) | `mmc1` (`sdhci`, `/storage/sdcard1` in `vold.fstab`, `vfat`/`fuse`) | `[~]` Driver/config ok; card insert untested |
| **Display Panel** | 4.0" Super AMOLED `480×800` (~233 ppi) | `s6e63m0` / `INH_feb61a` MIPI panel (`/sys/class/backlight/panel`, `mdnie`) | `[x]` Verified |
| **Touchscreen** | Capacitive multitouch | Atmel `MXT224S` (`1-004a`, `IRQ 254`, FW `0x11`) | `[x]` Verified (`C98` Compose touch) |
| **Capacitive Keys & LEDs** | Back + Menu touchkeys with backlight | Coreriver `TC360` (`4-0020`, `IRQ 250`) + `/sys/class/leds/button-backlight/brightness` | `[x]` Keys + **button backlight (`C103`)** verified |
| **Physical Keys** | Home, Power, Vol Up/Down | `gpio-keys` + `pxa27x-keypad` + `88pm822-onkey` | `[x]` Verified (`C63` reboot menu) |
| **PMIC / Fuelgauge** | 1500 mAh Li-Ion removable battery | Marvell `88PM822` (`2-0030`, `sec-fuelgauge`, `standby mem`) | `[x]` Verified (`PW1` profiled) |
| **Battery Charger & MUIC** | Micro-USB 2.0 charging & accessory switch | Richtek `RT9455` (`6-0022`) + Silicon Mitus `SM5502` (`7-0025`) | `[x]` Charging & `/charger` off-mode work (`C63`) |
| **USB Gadget (MTP / ADB / Tethering)** | Micro-USB 2.0 (`mtp`, `adb`, `rndis`) | `mv_udc` (`IRQ 76`), `android_usb` | `[~]` `mtp,adb` works; `f_rndis` works on Linux/Win (no `f_ecm` for macOS) |
| **USB OTG Host** | USB Host feature declared (`android.hardware.usb.host.xml`) | `mv_udc` / `SM5502` (`android.hardware.usb.host.xml`) | `[ ]` Not physically tested (needs OTG adapter + USB drive/HID) |
| **Rear Camera** | 5 MP (`2560×1920`), AF, 720p30, LED flash | `samsung_mainsensor` (`s5k4ecgx`, `0-0056`, `/dev/video0`) + `RT8547` flash | `[x]` Verified in `Camera1`, `Camera2` `LEGACY` (`C74`–`C77`), & Torch (`C90`) |
| **Front Camera** | 0.3 MP VGA (`640×480`) | `sr030pc30` (`0-0030`, `/dev/video1`) | `[x]` Verified in `Camera1` & `Camera2` `LEGACY` (`C77`) |
| **Audio Codec & Jacks** | 3.5 mm jack, earpiece, speaker, mic, BT SCO | Marvell `88PM805` (`2-0038`, `emei-dkb-hifi`), `audio.primary.mrvl.so` | `[~]` Speaker + 3.5 mm media/ring work; earpiece/mics/SCO untested |
| **Wi-Fi** | 802.11 a/b/g/n dual-band, Wi-Fi Direct, Hotspot | Marvell `SD8787` (`mmc2`, `mlan`/`sd8xxx`, `wlan0`, `p2p0`) | `[~]` STA + **sleep PM (`C108`: `0` `mmc2` wakeups)** work; SoftAP/P2P start (`C71`), external client pending |
| **Bluetooth** | BT 3.0 / 4.0 LE (spec varies; hardware `SD8787`) | Marvell `SD8787` `mbt8xxx` (`bte_main_enable` fixed in `C70` + `C68`) | `[~]` Toggle/discovery/Wi-Fi coex pass (`11/11`); pairing/A2DP/OPP untested |
| **GPS / GLONASS** | GPS + A-GPS + GLONASS | `SiRF` (`/dev/ttyS2`, `/proc/driver/sirf`, `gps.conf`, `gps.default.so`) | `[~]` Software/driver open (`SatStat` + `Organic Maps`); outdoor cold fix pending |
| **Cellular Modem (GSM / 3G HSPA)** | GSM / UMTS / HSPA+ (no LTE), Mini-SIM | `Marvell Ril 1.0`, `I8200QJVUAOI2`, carrier scan `28603` | `[~]` Baseband & scan ok; untested with active SIM (data/voice/SMS) |
| **Accelerometer & Gyroscope** | 3-axis Accel + Gyroscope | InvenSense `MPU-6500` (`5-0062`, `mpu6500_input`) | `[x]` Verified active in `SensorService` (`SatStat`) |
| **Compass (Magnetometer)** | 3-axis Magnetometer | Alps `HSCDTD` (`5-000c`, `hscd_i2c`) | `[~]` Sensor active in `SensorService`; outdoor heading accuracy untested |
| **Proximity Sensor** | IR Proximity (screen off in calls) | SHARP `GP2A` (`5-0044`, `IRQ 252`, `maxRange=5.0 cm`) | `[~]` Sensor listed & reports; in-call `PROXIMITY_SCREEN_OFF_WAKE_LOCK` test pending |
| **Ambient Light Sensor (ALS)** | *Not fitted on GT-I8200Q* | `mLightSensor=null` in `dumpsys power` (`mUseSoftwareAutoBrightnessConfig=false`) | `[—]` Absent in hardware |
| **NFC** | *Absent on `GT-I8200Q` (only `GT-I8200N` has NFC)* | Kernel registers unused `/dev/pn547` (`9-002b`, `IRQ 251`), no `nfc*.so` or permission XML | `[—]` Absent in `GT-I8200Q` hardware SKU |
| **Vibrator Motor** | Haptic / call vibration | `android-vibrator` (`gpio-96` `MOT_EN`) | `[ ]` **Broken physically** (GPIO toggles; zero motion; worked on stock) |
| **FM Radio** | Stereo FM radio with RDS (headset antenna) | `/dev/radio0`, `mrvl8xxx_fm.0`, `audio_path.fm.mrvl.so` | `[ ]` **No AOSP app/HAL** (stock `HybridRadio.apk` needs TouchWiz frameworks) |

---

## 2. Detailed Verification Status & Open Checks

### Verified Working `[x]`
- **Boot, Panel, GPU & Touch (`C63`, `C72`, `C98`, `C99`, `C103`):** Boots stock `zImage`; Vivante GC1000 GLESv2 (`C72` `StrictModeFlash` fixed); `MXT224S` touch + Compose `Path.op` touch (`C98`); lockscreen clock fit (`C99`); `TC360` touchkeys + **`button-backlight` (`C103`, `AC84`: lights for 5 s on wake/tap, clears on timeout/dim/sleep/proximity/`buttonBrightness=0`)**.
- **Off-mode Charging (`/charger`, `C63`):** `lpcharge=1` -> `ro.boot.mode=charger`, displays charging animation cleanly, Power key boots Android.
- **Cameras (`Camera1` + `Camera2` `LEGACY` `C74`–`C77`, Torch `C90`):** Both back `s5k4ecgx` (`5 MP` + `RT8547` flash/torch) and front `sr030pc30` (`VGA`) work in stock `Camera`, `JbrTorch` Quick Settings tile, and `Camera2` `LEGACY` (`YUV_420_888` + `JPEG` + `lockHardwareCanvas` verified live via `Cam2Probe`).
- **HW Video, `scrcpy`, `MediaMuxer` & `screenrecord` (`C65`, `C66`, `C81`–`C89`, `C100`, `C101`):** `CODA7542` 720p decode/encode; real `scrcpy` including `0 -> 1 -> 0` rotation (`C100`, `destroyDisplay` + `MediaCodec.reset()` + `isInteractive()`); Stagefright `MPEG4Writer` `MediaMuxer` + `/system/bin/screenrecord` (`C101`, `SIGINT` clean `moov`).
- **Backports & UX (`C73`, `C78`–`C80`, `C84`–`C86`, `C91`–`C96`, `C102`, `C105`–`C107`, `LOCK1`):** Expandable volume panel (`C73`), wireless/modern ADB (`C78` + `AC64`), RAM overlay (`C79`), Store `SDK_INT=27` (`C86`), Storage Access Framework + document tree picker (`C92`–`C95`), DND / interruption filter (`C91`), Battery Saver + QS tile (`C96`), full Emoji 18.0 E1–E4 (`C84` + `C102`), opt-in 12 dp edge-swipe back gesture (`C105`), opt-in SurfaceFlinger force-dark (`C106`), opt-in floating heads-up notifications (`C107`), and lockscreen widgets/PIN verification (`LOCK1`).

### Partial / Pending Physical Checks `[~]`
- **Power & Thermal Tuning (`C104` P0 + `C108` P1 done):**
  - **P0 DONE (`C104`, `AC85`):** Switched `cpu0` `scaling_governor` from `userspace@1248 MHz` to `interactive` (`312..1248 MHz`) in `init.pxa988.rc`; settled screen-off idle spends **`95.51%` at `312 MHz`**, dropping `sec-fuelgauge`/`battery/temp` from **`31–32 °C` to `28.0 °C`** (`PW1-P0` in `docs/OPTIMIZATION-LOG.md`). (`devfreq-vpu` `416 MHz` and `devfreq-ddr` `533 MHz` remain to tune if needed.)
  - **P1 DONE (`C108`, `AC89`):** Fixed screen-OFF Wi-Fi SDIO wakeups (`sys.jbr_wifi_ps` -> `mlanutl` `pscfg 0 5 0 0 10 20 1` + `mef.conf` multicast filter + `multicast off`) and stopped unused `5 Hz` `magnetic_sensor` (`input7/poll=0` on display blank, `200` on unblank). Settled screen-off `mmc2` dropped `7–22 evts/s` (`29.6%` `prevent_suspend`) to **`0 events/s` / `0 ms`**, `IRQ 71` dropped `-82%` (`2.54/s`), `input_polled_device_work` dropped `25/5s -> 0/5s`, `IRQ 86` dropped to `43.77/s` (remaining `pm80x_battery_work` 1 Hz floor in stock `zImage`), and `sec-fuelgauge` settled at **`26.0 °C`**.
- **Wi-Fi SoftAP Hotspot & Wi-Fi Direct (`C71`):** Starts `AndroidAP` & restores STA cleanly; connect an external phone/laptop to verify DHCP/internet forwarding.
- **Bluetooth (`C70` + `C68`):** Cold enable + Wi-Fi coexistence verified (`11/11` cycles, `DISCOVERY_STARTED`); pair an external headset/device to verify A2DP audio, OPP transfer, and BT PAN tethering.
- **Audio Paths:** Speaker and 3.5 mm headphone output verified (`STRATEGY_MEDIA` / `STRATEGY_SONIFICATION`); **earpiece**, **built-in/headset microphone recording**, and **BT SCO call audio** not yet physically tested.
- **Proximity Sensor (`GP2A`) & Compass (`HSCDTD`):** `SensorService` exposes both; test `PROXIMITY_SCREEN_OFF_WAKE_LOCK` (ear proximity screen-off) and calibrate/verify compass heading outdoors.
- **GPS / GLONASS (`SiRF`):** Driver/config active and `Organic Maps` (`app.organicmaps`) launches; test **outdoors** for satellite lock, TTFF, and accuracy.
- **microSD Slot (`mmc1`):** `vold.fstab` configured; insert a microSD card (FAT32 / exFAT) to verify mount/read/write.
- **Cellular Modem (`Marvell Ril 1.0`):** Network scan (`28603`) and IMEI confirmed; test with a live SIM card for **registration, mobile data, SMS, and voice call** *(device rule: user initiates any call)*.
- **USB Tethering (`f_rndis`) & USB OTG Host:** Verify `rndis0` tethering on a Windows/Linux host (macOS lacks built-in RNDIS); check if USB OTG cable powers & enumerates a USB flash drive or mouse (`SM5502` / `mv_udc`).

### Known Non-Working / Unimplemented `[ ]`
- **Vibrator (No physical vibration on JB-Reborn; works on stock):**
  - Stock `zImage` (`3.4.5-2848715`) disassembly confirms `android-vibrator` drives `gpio-96 (MOT_EN)` (`gpio_direction_output(96, 1/0)`); `88pm822-vibrator` is unbound and `88PM822` regulators are unrelated; live sysfs/debugfs confirm `gpio-96` switches `out lo -> out hi -> out lo` during `VibratorService` calls and `5000 ms` writes, yet zero vibration is felt.
  - Next diagnostic if revisited: inspect `MOT_EN` pad voltage / motor continuity or capture `pm822_dbg/{base,power}` + `secgpio_check_all/check_init_detail` while booted on stock ROM to diff every PMIC/GPIO bit.
  - **2026-12-24, measured on r128 (accelerometer spread, 200-300 samples each):** rest 28, `MOT_EN` high 27: the motor does not move at all. Same with each unused supply switched on at its normal voltage (LDO4, LDO5, LDO6 = "v_usim1", LDO12, LDO14) and with the 88PM822's own PWM output on. For LDO6 and the PWM the registers and power-good bit were read back. Everything was restored. GPIO 96 reads high at the pad.
  - The whole stock `system.raw.img` was searched: only `libhardware_legacy.so` and `dumpstate` name the vibrator, and both use the same `timed_output` file as ours. So no software difference is left to explain "works on stock". Deciding test: a buzz from the bootloader at power-on (independent of our ROM), or a boot of the stock firmware.
- **FM Radio (`/dev/radio0`):** Kernel driver (`mrvl8xxx_fm.0`) and audio path HAL (`audio_path.fm.mrvl.so`) exist, but no open AOSP FM app/JNI exists (stock `HybridRadio.apk` relies on TouchWiz `com.marvell.fmmanager` / `libfmhal.so` / `libfmradio_jni.so`).
- **WebKit WebView Color Emoji (`EM1` E4):** WebKit's C++ `FontAndroid.cpp` draws via `SkCanvas::drawPosText` + `HarfbuzzSkia`, bypassing Java `Canvas`/`EmojiSprites` (`requires Chromium WebView`).

## USB host (OTG) kernel work, 2026-12-23: compiled, never run

Kernel branch `jbr-k-usb` (9 commits; to be rebased onto the 3.4.113 tree). Off at boot: parameter `golden_otg.host` = 0. The controller can very likely act as host; it is **not proven that the RT9455
charger can put 5 V on the connector** (no schematic; Samsung lists no OTG for this phone; the stock kernel had no USB host). Register meanings come from the mainline `rt9455_charger.c`, not a datasheet.
Safety: 5 V only after a 500 ms debounced OTG plug, never with outside power or below 15 % battery; off at detach, fault, suspend, reboot. Faults are polled every 500 ms.
**Order of tests (OTG adapter + inline USB meter + adb over Wi-Fi needed; never start with a drive):** boot with nothing plugged; PC and charger as before; adapter + meter with `host=0` must show 0 V;
with `host=1` 4.75-5.25 V for 60 s (stop at 0 V or above 5.25 V); 0 V again after `host=0`, suspend and reboot; then a load of 47 ohm and 10 ohm; a spare drive last. With `host=1` never use a powered cable.

## Kernel 3.4.113-jbr1 on the phone, 2026-12-23

Suspend: 16 min 4 s of sleep in about 20 min without cable, clean wake-up, Wi-Fi back, no kernel errors. With a cable the USB driver refuses to sleep (as in the Samsung kernel). Photos, camera video, screen recording, Bluetooth off/on 3 times, selftest 10,520 pass / 0 fail. Not tested: calls, SMS, mobile data (no SIM).
