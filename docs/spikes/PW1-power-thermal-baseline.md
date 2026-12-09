# Spike PW1 — Power & Thermal Baseline on GT-I8200Q (2026-12-06)

> **Scope:** Pure measurement baseline on live device (`<device-serial>`, `aosp-4.2.2`, `jbr_goldenve3g` Dalvik). **Zero configuration, governor, hotplug, or service changes were made.**

---

## 1. Test Environment & State

- **Hardware / SoC:** Samsung Galaxy S III Mini Value Edition (`GT-I8200Q`, `ro.hardware=pxa988`, `ro.board.platform=mrvl`, dual-core Cortex-A9 + Vivante GC1000 `galcore` + Marvell `88PM822`/`88PM805`).
- **Build / Props:** `jbr_goldenve3g` (`4.2.2` `JDQ39E`), Dalvik JIT runtime, `persist.jbr.emoji=1`, `persist.jbr.camera2=0`, `persist.jbr.store_sdk_level=27`, `persist.sys.jbr_adb_tcp=0`.
- **Connectivity:** Wi-Fi connected (`Net`, RSSI `-49 dBm`, link `72 Mbps`), Bluetooth service running (`com.android.bluetooth`), cellular SIM absent (`gsm.sim.state=ABSENT`, `Marvell Ril 1.0`), USB ADB cable attached (`mv-udc`, `sec-battery-cable`, `capacity=100%`, `status=Full`, `voltage_now=4271..4328 mV`).
- **Display Settings (unchanged):** auto-brightness enabled (`102/255`), screen timeout `10000 ms`.
- *Caveat on USB tethering:* While USB is plugged in, `mv-udc` and `sec-battery-cable` hold permanent wakelocks (`prevent_suspend_time` 100%) and `cpuidle_block_devices` explicitly blocks states deeper than `C2` (`D1P: mv-udc`), so `suspend_stats success=0` (`D1P=0`, `D1=0`) while tethered. Non-USB blockers (`mmc2`) are measured independently below.

---

## 2. Clock, Governor, Hotplug & Thermal Snapshot

### CPUFreq (`cpu0`)
- Available governors: `interactive conservative ondemand powersave userspace performance`
- Active governor: **`userspace`** (`scaling_cur_freq = 1248000` kHz, min `312000`, max `1248000`)
- Available OPPs (kHz): `312000`, `624000`, `1066000`, `1248000`
- Boot-to-test cumulative `/sys/devices/system/cpu/cpu0/cpufreq/stats/time_in_state` (10 ms jiffies):
  - `312000`: **0**
  - `624000`: **0**
  - `1066000`: **0**
  - `1248000`: **26,624** (`266.24 s`, **100.0%** at maximum OPP)
- `cpufreq_qos`: `Target min 312000`, `Target max 1248000` (no kernel QoS clamp forcing max frequency).
- **Cause:** `device/samsung/goldenve3g/rootdir/init.pxa988.rc` (`lines 86-130`) `chown`/`chmod`s `scaling_governor`, `scaling_setspeed`, `interactive/*`, and `devfreq-vpu/userspace/set_freq`, but never writes a dynamic governor into `scaling_governor`; `/system/lib/hw/power.mrvl.so` only toggles sysfs runtime PM (`device/power/control` on `input`/`graphics`/`video4linux`). Thus CPU0 stays in the kernel's default `userspace` governor at `1248 MHz`.

### Hotplug, DevFreq & GPUFreq
- **CPU Hotplug:** `online=0`, `offline=1` (`bound_freq=312000`, `load_h0=25`, `load_l1=10`, `lock=0`).
- **DDR (`devfreq-ddr`):** `governor=simple_ondemand`, `cur_freq=533000` kHz (range `156000..533000`, remained at `533 MHz` during both idle windows).
- **VPU (`devfreq-vpu`):** `governor=userspace`, `cur_freq=416000` kHz (range `156000..416000`).
- **GPU (`galcore/gpu0/gpufreq`):** `scaling_cur_governor=ondemand`, `scaling_cur_freq=156000` kHz (range `156000..624000`, idles at minimum `156 MHz`).

### Thermal (`/sys/class/thermal/thermal_zone0`, `pxa988-thermal`)
- Idle SoC temperature: **`80000` (80.0 °C)** constant during both screen-off and screen-on idle.
- Trip points: `trip_point_0 = 85000` (`active`, `cdev0..2`), `trip_point_1 = 95000` (`active`), `trip_point_2 = 105000` (`active`), `trip_point_3 = 110000` (`critical`). All `hit_trip_status` = `0 hits`, `cooling_device*/cur_state = 0`.
- Battery/PMIC temps (`power_supply`): `battery/temp = 310` (**31.0 °C**), `sec-fuelgauge/temp = 310..320` (**31.0–32.0 °C**).

---

## 3. Controlled Idle Deltas: Screen-OFF vs Screen-ON

| Metric | Window A: Screen-OFF (`dt = 20.08 s`, `Asleep`) | Window B: Screen-ON (`dt = 5.62 s`, `Awake`) |
|--------|--------------------------------------------------|-------------------------------------------------|
| CPU0 OPP distribution (`time_in_state`) | `100%` at `1248 MHz` (`+2009` jiffies, `0` lower OPPs) | `100%` at `1248 MHz` (`+562` jiffies, `0` lower OPPs) |
| CPU0 `/proc/stat` busy | **0.55%** (`user=5 sys=6 iowait=4 idle=1977`) | **1.80%** (`user=2 sys=8 iowait=0 idle=546`) |
| `cpuidle C1` | `+571` (`28.4/s`), `1.35 s` (`6.7%`) | `+963` (**`171.4/s`**), `0.41 s` (`7.2%`) |
| `cpuidle C2` | `+776` (`38.6/s`), `18.44 s` (`91.8%`) | `+235` (`41.8/s`), `5.04 s` (`89.8%`) |
| `cpuidle D1P / D1` | `0 / 0` (blocked by `mv-udc`) | `0 / 0` (blocked by `mv-udc` + display) |
| DDR / GPU / SoC Temp | `533 MHz` / `156 MHz` / `80.0 °C` | `533 MHz` / `156 MHz` / `80.0 °C` |
| `IRQ 86` (`pxa_i2c-i2c.2` — `88PM822`/`805`) | `+1086` (**`54.1/s`**) | `+324` (**`57.7/s`**) |
| `IRQ 71` (`mmc0, mmc1, mmc2` — SDIO Wi-Fi) | `+277` (**`13.8/s`**) | `+211` (**`37.5/s`**) |
| `IRQ 76` (`mv_udc` USB) | `+64` (`3.2/s`) | `+46` (`8.2/s`) |
| `IRQ 45` (`timer`) / `IRQ 29` (`twd`) | `11.3/s` / `13.0/s` | `20.5/s` / — (`IPI2 31.5/s`, `IPI4 21.4/s`) |
| `IRQ 73` (`GFX Layer`) | `0` | `+20` (`3.6/s`) |
| `mmc2` wakelock (`wakeup_sources`) | `+140` evts (`7.0/s`), **`+5952 ms`** (`29.6%` wall, `5951 ms` `prevent_suspend`) | `+123` evts (`21.9/s`), **`+3894 ms`** (`69.3%` wall) |
| `sec-battery-monitor` + `battery` lock | `+2` evts, `+203 ms` | `+1` evt, `+99 ms` |

---

## 4. Cumulative Wakelocks, Top Processes & JBR Service Footprint

- **Non-USB kernel wakeup sources (`uptime ~300 s`):**
  - `mmc2` (SDIO Wi-Fi): `active_count=126`, `event_count=15,832`, `total_time=103.80 s`, `prevent_suspend_time=76.07 s` (`ksdioirqd/mmc2` `2.49 s` kernel CPU — top kernel thread).
  - Marvell CP / RIL (`gsm.sim.state=ABSENT`): `port_tx_wakeups=1037`, `acipc_wakeup=505`, `port_rx_NVM_wakeups=456`, `port_rx_wakeups=86` (`23.11 s` total, `1.91 s` `prevent_suspend`).
  - `sec-battery-monitor`: `33` events (`3.62 s` total, `2.17 s` `prevent_suspend`); `alarm`: `4` events (`2.20 s`).
- **Userspace CPU / Memory (`dumpsys batteryinfo`, `dumpsys meminfo`, `logcat`):**
  - `com.aurora.store`: **`2m 12.7s` usr + `14.39s` krn** (`androidx.work` `SystemJobService` `50.8s`, `SystemForegroundService` `40.8s`; `19.8 MB` PSS).
  - `surfaceflinger`: `2.62s` usr + `4.10s` krn; `mediaserver`: `1.66s` usr + `0.30s` krn (`AudioOut_2` `53.4s` partial wakelock from test activity).
  - `com.facebook.lite:fbns`: background crash loop on `UnsatisfiedLinkError: libsuperpack-jni.so` triggering repeated `ActivityManager` restarts.
  - `Alarm Stats`: `android` (`TIME_TICK`) `0` wakeups (`1m 32.6s` uptime), `CalendarProvider2` `1` wakeup (`1m 21.7s`).
  - **JB-Reborn features (`persist.jbr.*`):** `EmojiSprites` has no background thread (in-process sprite LRU only when emoji text draws); `JbrTorch` / `JbrBatterySaver` / `Camera2` have 0 idle CPU/RAM when off. `system_server` idle usage was `0.1%` (`40.4 MB` PSS); `com.android.systemui` `0%` (`20.5 MB` PSS).

---

## 5. Ranked Root Causes & Candidate Next Steps

1. **P0 — CPU (`1248 MHz`) & VPU (`416 MHz`) pinned via `userspace` governor (biggest thermal & active-battery win):**
   - With `cpu0` locked at max OPP (`100%` at `1.248 GHz`), idle SoC temperature sits at `80.0 °C`—just `5 °C` below `trip_point_0 (85 °C)`. Any sustained workload (or future **ART `dex2oat` compilation**) will immediately hit thermal throttling (`85/95 °C`).
   - *Candidate fix:* Set `scaling_governor` to `interactive` (with stock `timer_rate`/`hispeed_freq` tunables already chowned in `init.pxa988.rc`) or `ondemand`, and verify `312 MHz` residency + SoC temp drop before running ART AOT builds on-device. Check `devfreq-vpu` (`userspace@416MHz`) and `devfreq-ddr` (`simple_ondemand` staying at `533 MHz`).
2. **P1 — Unplugged deep-sleep & wakeup storm from `mmc2` (`SDIO Wi-Fi`) and `i2c-2` (`54 IRQs/s`):**
   - `mmc2` fired `~7–22 events/s` and held `prevent_suspend_time` for `~30%` of screen-off idle (`76.1 s` / `300 s` uptime). Once USB (`mv-udc`) is unplugged, `mmc2` and `ksdioirqd/mmc2` will become the primary obstacle to `D1P`/`D1` and AP `mem` suspend unless Wi-Fi PM/WOWLAN/suspend optimization (`mUserWantsSuspendOpt=true` already set in WifiStateMachine) or driver SDIO IRQ coalescing works properly.
   - `IRQ 86` (`pxa_i2c-i2c.2`, PMIC `88PM822`/`88PM805`) fires `~54 IRQs/s` continuously during idle; profile which subdevice (`88PM822` DVC / charger / fuelgauge / GPADC) is polling at ~50 Hz.
3. **P2 — Background app wakeups (`aurora.store` / `facebook.lite:fbns`):**
   - `com.aurora.store` WorkManager background jobs consumed `2m 27s` total CPU, and `com.facebook.lite:fbns` loops crashes in the background. Both inflate background wakeups unrelated to OS idle behavior.
4. **P3 — Dalvik vs ART runtime tradeoff (`ART2`/`ART3` note):**
   - Current 4.2.2 Dalvik JIT idles cleanly (`0.55%` screen-off CPU) once background jobs stop. Switching to 5.1 ART (`dex2oat` AOT) removes runtime JIT CPU bursts for heavy apps (`Aurora Store`, `LibreTube`, `F-Droid`) at the cost of higher RAM and intense `dex2oat` CPU/thermal load at first boot/app install — fixing **P0 (`userspace` -> `interactive`)** is an important prerequisite so `dex2oat` doesn't start at `80 °C`.

---

## 6. P0 Verified Result (`C104`, `AC85`)

- **Change:** `device/samsung/goldenve3g/rootdir/init.pxa988.rc` (`on boot`) writes `ondemand` then `interactive` to `cpu0/cpufreq/scaling_governor` plus `312000..1248000` kHz bounds; rebuilt `boot.img` (`4,233,216` B) and flashed via Heimdall.
- **Measured on `<device-serial>` (settled uptime `80.68 s` -> `107.36 s`):**
  - **Screen-OFF (`dt = 20.04 s`):** `312 MHz` **`95.51%`** (`+1914`/`2004` jiffies vs `0%` baseline), `624 MHz` `1.45%` (`+29`), `1248 MHz` `3.04%` (`+61`); `cpuidle C1` `1.54 s` (`7.7%`), `C2` `18.04 s` (`90.0%`).
  - **Screen-ON (`dt = 6.64 s`):** `312 MHz` `64.6%` (`+429`), `624 MHz` `6.3%` (`+42`), `1066 MHz` `2.1%` (`+14`), `1248 MHz` `27.0%` (`+179`).
  - **Thermals:** `sec-fuelgauge/temp` and `battery/temp` dropped from **`310–320` (`31.0–32.0 °C`)** to **`280` (`28.0 °C`)**. (`pxa988-thermal` `thermal_zone0/temp` reads `80000` as a comparator floor below `trip_point_0=85000`.)
  - Logged BEFORE/AFTER in `docs/OPTIMIZATION-LOG.md` (`PW1-P0`) and `docs/04-backport-and-app-compat.md` (`AC85`).

---

## 7. P1 Verified Result (`C108`, `AC89`)

- **Root causes identified (`<device-serial>`, stock prebuilt `zImage` + Marvell/Samsung `wpa_supplicant`):**
  1. **`mmc2` / `IRQ 71` (`~30%` `prevent_suspend_time`, `ksdioirqd/mmc2`):** Pulled `/system/bin/wpa_supplicant`'s `wpa_driver_nl80211_driver_cmd` ignores `SETSUSPENDMODE 1`, leaving `SD8787` at `pscfg = 0 1 0 0 10 1000 1` (`delay_to_ps=1000 ms`) with no firmware MEF multicast filter (`01:00:5e` / `33:33` frames waking `mmc2`).
  2. **Idle `input_polled_device_work` (`5.0 Hz`) + `i2c-2` (`IRQ 86`):** 5 s `/d/tracing` workqueue capture showed `input7` (`magnetic_sensor`, `poll=200`) polling `25 / 5 s` even with `0` active `SensorService` clients (`sensors.mrvl.so` keeps the evdev fd open and never writes `poll`), while `208 / 277` (`75%`) of `IRQ 86` IRQs came from stock kernel `pm80x_battery_work` (`1.0 Hz`, 13 single-byte regmap transactions/s with no userspace tunable).
- **Changes (`C108`, `AC89`):**
  - `frameworks/base/wifi/java/android/net/wifi/WifiStateMachine.java` (built into **`framework-compat.jar`**): mirror `applySuspendOptimizations(true/false)` and driver stop/unload to `SystemProperties.set("sys.jbr_wifi_ps", "1"/"0")`.
  - `device/samsung/goldenve3g/rootdir/init.pxa988.rc` + `configs/wifi/{jbr_wifi_pm.sh,mef.conf,mef_off.conf}`: on `sys.jbr_wifi_ps=1`, `oneshot` service applies `mlanutl wlan0 pscfg 0 5 0 0 10 20 1`, `mefcfg /system/etc/wifi/mef.conf` (`Criteria=2`, drops `01:00:5e` & `33:33` multicast), and `ip link set dev wlan0/p2p0 multicast off`; on `0`, restores `multicast on`, `mef_off.conf`, and `pscfg 0 1 0 0 10 1000 1`.
  - `frameworks/base/services/java/com/android/server/power/PowerManagerService.java` (`DisplayBlankerImpl`): writes `"0"` to `/sys/class/input/input7/poll` when blanking display and `"200"` when unblanking (only if `input7/name` is `magnetic_sensor`).
- **Measured on `<device-serial>` (settled idle, `boot.img` `4,235,264` B):**
  - **Screen-OFF (`dt = 20.06 s`, `mWakefulness=Asleep`, `poll=0`, `sys.jbr_wifi_ps=1`):**
    - `mmc2`: **`active_count=+0`**, **`event_count=+0` (`0.00/s`)**, **`prevent_suspend_time=+0 ms` (`0.00%`)** (down from `+5,952 ms` `29.6%` / `7–22 evts/s`).
    - `IRQ 71` (`mmc0..2`): `+51` (**`2.54/s`**, down `-82%` from `13.84/s` / `-93%` from `34.1/s`).
    - 5 s workqueue trace: **`input_polled_device_work = 0`** (down from `25/5s`), `pm80x_battery_work = 3`.
    - `IRQ 86` (`i2c-2`): `+878` (**`43.77/s`**, down `-19%` from `54.1/s`; remaining floor is `pm80x_battery_work` + fuelgauge in stock prebuilt `zImage`).
    - `cpu0` busy **`1.25%`**, **`97.01% @ 312 MHz`** (`C2` `91.94%`), `sec-fuelgauge/temp` **`260` (`26.0 °C`)** (`-2.0 °C` below `P0`, `-5.0 to -6.0 °C` below baseline).
  - **Screen-ON (`dt = 6.14 s`, `mWakefulness=Awake`, `poll=200`, `sys.jbr_wifi_ps=0`):** `pscfg 0 1 0 0 10 1000 1` & `MULTICAST` auto-restored, `ping -c 2 192.168.1.1` `2/2` (`0%` loss), `cpu0` `87.80% @ 312 MHz`.
  - Logged BEFORE/AFTER in `docs/OPTIMIZATION-LOG.md` (`PW1-P1`) and `docs/04-backport-and-app-compat.md` (`AC89`).
