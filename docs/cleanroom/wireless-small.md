# GT-I8200 clean-room: wireless and small user-space files

Analysis side only (2026-12-23). This file holds interface facts in our own words. **Code writers must work from this
file and public source only**, never from the binaries, disassembly or analysis transcripts.

Scope: `aosp-4.2.2/vendor/samsung/goldenve3g/proprietary/system`. Media, graphics, camera, audio and modem files are
not covered here. Even with everything below replaced, those still make the image non-redistributable.

Proof tags: **[D]** read from disassembly · **[S]** symbol table / strings / ELF headers · **[K]** our GPL kernel
(`artifacts/kwork/mod`, paths below are relative to it) · **[G]** grep of our tree or all shipped ELF files ·
**[U]** public upstream source · **[A]** ASSUMED, not verified. Nothing here was verified on the phone.

## 1. Table

Class: **a** drop · **b** open equivalent exists · **c** write new code (spec below) · **d** not realistic.

### Wireless

| File | Class | Evidence / replacement | Spec |
|---|---|---|---|
| `bin/MarvellWirelessDaemon` | c | started by `init.pxa988.rc` (`mwirelessd`, class main) | §2 |
| `lib/libMarvellWireless.so` | c | used by our `wifi.c`, `libbt`, `fm` HAL [G] | §3 |
| `bin/macloader` | c | init service, class main, oneshot, root | §4 |
| `bin/mlanutl` | b | Marvell `mapp/mlanutl`, **GPL-2.0**, §5 | §5 |
| `bin/mfgloader` | a | init service is `disabled`; nothing starts it [G] | |
| `etc/firmware/mrvl/w8787_*.bin` (data) | a | factory test firmware, only for mfgloader [S] | |
| `bin/rfkill` | a, after §2 | only callers: daemon, mfgloader, `load_*_8787.sh` [G] | |
| `bin/wlandutservice` | a | init points at `wlandutservice.sh`, which does not exist [G] | |
| `bin/load_mfg_8787.sh`, `load_prod_8787.sh` | a | no caller [G] | |

### HALs and their data

| File | Class | Evidence / replacement | Spec |
|---|---|---|---|
| `vendor/lib/hw/lights.mrvl.so` | b | AOSP `device/samsung/tuna/liblight` or `manta/liblights`, Apache-2.0 | §6 |
| `lib/hw/power.mrvl.so` | b | AOSP `hardware/libhardware/modules/power`, Apache-2.0, plus ~40 lines | §7 |
| `lib/hw/sensors.mrvl.so` | c | | §8 |
| `lib/libacdapi_clb.so` | c | compass calibration, loaded only by the sensors HAL [G] | §8 |
| `system/etc/param.dat` (in `device/.../configs`) | a, after §8 | vendor parameter file, only reader is libacdapi_clb [G] | |
| `etc/sensor/sensord_cfg_axis` | a | no reader in any shipped file [G] | |
| `lib/hw/gps.default.so` | c | tiny loader for libagps_hal | §9 |
| `lib/libagps_hal.so` | d | 3.5 MB GPS/A-GPS engine [S]. No open equivalent. See Q9 | |
| `lib/libmtelif.so` | d | loaded by libagps_hal, talks AT commands to the modem [S] | |
| `etc/rom.bin` | d | named by libagps_hal [S], GPS chip image [A] | |
| `etc/AGPS_CA.pem` | b | public CA certificates; take them from AOSP `system/ca-certificates` [A] | |

### Security engine

| File | Class | Evidence / replacement |
|---|---|---|
| `lib/libwtpsp.so`, `libwtpsp_ss.so` | d | users are only `atcmdsrv`, `cploader`, `eeh` (closed modem programs) [G]. Private key-store formats and device-bound keys on `/dev/geu`; a mistake breaks modem boot. Frees nothing while the modem programs stay |
| `lib/libMILV.so` | d | modem image check, used by `cploader`, `eeh` [S] |
| `lib/libparseTim.so` | d | used by `atcmdsrv` only [S] |
| `lib/libomission_avoidance.so` | d | modem NV backup, used by `atcmdsrv` only [S] |

### Small libraries

| File | Class | Evidence / replacement | Spec |
|---|---|---|---|
| `lib/libsecnativefeature.so` | c | camera HAL and RIL link it [S] | §10 |
| `lib/libcontrolcsc.so` | c | audio policy HAL links it [S] | §10 |
| `lib/libaudiodebugtool.so` | c | audio HAL links it; debug dumps only [D] | §10 |
| `lib/libsocketsvr.so` | c | camera and video codec link it [S] | §10 |
| `lib/libionhelper.so`, `libphycontmem.so` | c | camera and codec memory [S] | §11 |
| `lib/libcpufreqinterface.so` | c | RIL only [S] | §10 |
| `lib/libcpufreq.so` | b | cpufrequtils `libcpufreq`, **GPL-2.0**; export names match [S], version unknown. Keep soname `libcpufreq.so` | |
| `lib/libxml2.so` | b | AOSP `external/libxml2`, MIT; check the audio libs still resolve [A] | |
| `lib/libsecril-client.so` | a, after §6 | only linked by lights, which uses none of its symbols [S] | |
| `lib/libsimal.so` | a | no ELF file links or names it [G] | |
| `lib/libreference-ril.so` | a | `rild.libpath` is libmarvell-ril; AOSP builds this anyway | |
| `lib/libril.so`, `bin/rild` | a | not copied; AOSP builds them | |
| `lib/libcups.so`, `libcupssocket.so` | a | not copied into the image | |
| `lib/hw/nfc.PXA986.so` | a | not copied; no NFC on this model | |

### Small programs and scripts

| File | Class | Evidence / replacement |
|---|---|---|
| `bin/simal` | a | EAP-SIM helper; its only client library is unused; our wpa_supplicant has no SIMAL support [G] |
| `bin/ddexe`, `smdexe`, `connfwexe` | a [A] | Samsung PC-suite / factory helpers, started at boot (`init.pxa988.tel.rc`); no client found in our framework [G]. Confirm with Q11. `connfwexe` listens on local sockets and does not check the peer [S] |
| `bin/hwacc`, `bin/hw.sh` | a | raw physical memory tool and the script that opens `/dev/hwmap` to everyone; no caller [G]. **Remove for security** |
| `bin/emmc_fsck` | a | formats USB storage; no init entry, no caller [G] |
| `bin/serial_cfun0`, `serial_client`, `telmon`, `tel_launch*.sh`, `run_composite.sh`, `backup_log.sh` | out of scope | modem |
| `atcmdsrv`, `cploader`, `diag`, `eeh`, `nvm`, `vcm`, `libmarvell-ril.so` | out of scope | modem |

No vendor file exists for vibrator, charger or battery: AOSP code and the kernel already do that.

Data files the wireless spec reads (`cal_data.conf`, `bt_cal_data.conf`, `WlanCalData_ext.conf`, `txpwrlimit_cfg.conf`,
`reg_alpha2`, `bt_init_cfg.conf`) and both firmware images are not programs. Their redistribution terms were not checked
(`sd8787_uapsta.bin` has a redistributable successor in linux-firmware, see DRIVERS-I8200.md).

## 2. Spec: wireless daemon

**Purpose.** One root-started server that loads and unloads the SD8787 modules and switches chip power, so that Wi-Fi,
BT and FM do not turn each other off.

**Process.** init service, class main, started as root. It drops to uid/gid `system`, supplementary groups `bluetooth,
wifi, net_bt_admin, net_bt, inet, net_raw, net_admin`, and keeps capabilities `KILL, NET_BIND_SERVICE, NET_ADMIN,
NET_RAW, IPC_LOCK, SYS_MODULE` [D]. SIGPIPE ignored. SIGTERM/SIGINT: forget all users and power the chip off [D].

**Socket** [D]. AF_UNIX stream, filesystem path `/data/misc/wireless/socket_daemon`, mode 0666, backlog 5. The old
socket file is removed at start. One connection = one request = one reply; requests are handled one at a time.

- Request: command name as ASCII, with its terminating NUL, in one write, at most 256 bytes.
- Reply: `0,OK` or `1,FAIL` (no NUL needed; clients compare the first 4 bytes). Then the server closes.
- Unknown commands are answered `0,OK`.

**Recommended change:** the directory is 0771 and the socket 0666, so by mode any app can connect and switch radios
off [A until Q2]. Check `SO_PEERCRED` and allow uid root, system, bluetooth (callers: system_server, netd,
Bluetooth app, `JbrFm` which runs as `android.uid.system`) [G].

**State.** Four flags, all clear at start: `sta`, `uap`, `bt`, `fm`.

**Chip power** [D][K]. "Power on" = unblock rfkill, "power off" = block it. The device is rfkill name `sd8xxx-wlan`,
soft-blocked at boot (`drivers/misc/sd8x_rfkill.c:257,295`). The write powers the chip and waits for SDIO detection.
The old daemon runs `rfkill block|unblock all`; write `/sys/class/rfkill/rfkillN/state` (`0`/`1`) for the matching name
instead (see Q1). Power off only when all four flags are clear. Before unblocking, call
`AudioSystem::setParameters(0, "mute_cp_and_ap=on")`, and `...=off` afterwards [D].

**Modules.** `/lib/modules/{mlan,sd8xxx,mbt8xxx}.ko`, loaded with `init_module`, skipped when the name is already in
`/proc/modules`. Unload with `delete_module(O_NONBLOCK)`; on `EAGAIN` retry up to 5 times, 500 ms apart (for `sd8xxx`
also bring `p2p0` down) [D]. `mlan` takes no arguments. Argument strings, space separated:

`sd8xxx` (parameters declared in `drivers/marvell/sd8787/wlan_src/mlinux/moal_main.c:5854-5932`,
`reg_alpha2` in `moal_sta_cfg80211.c:3754`):

1. Station: `drv_mode=5 cfg80211_wext=12 sta_name=wlan wfd_name=p2p max_vir_bss=1`
   AP (command `UAP_ENABLE`): `drv_mode=3 cfg80211_wext=0xc`
2. `mac_addr=` + the 17 characters of `/efs/wifi/.mac.info`; if unreadable, a fixed placeholder address.
3. If `/data/.psm.info` starts with `0`: `auto_ds=2 ps_mode=2 hw_test=1`.
4. If `/system/etc/firmware/mrvl/WlanCalData_ext.conf` exists: `cal_data_cfg=mrvl/WlanCalData_ext.conf`.
5. If `/system/etc/firmware/mrvl/reg_alpha2` gives exactly 2 bytes: `reg_alpha2=XX`.

`mbt8xxx` (`drivers/marvell/sd8787/mbtc_src/bt/bt_main.c:2361-2365`):
`bt_mac=` + 17 characters of `/efs/bluetooth/bt_addr` (omit if unreadable), then
`cal_cfg=mrvl/bt_cal_data.conf cal_cfg_ext=mrvl/cal_data.conf`.

**Commands** [D]:

| Command | Behaviour |
|---|---|
| `WIFI_ENABLE` | set `sta`; power on; load mlan, sd8xxx (station args); wait up to 2 s for `/sys/class/net/wlan0`; load TX power limits; property `wlan.driver.status=ok`. Missing interface: status `failed`, reply FAIL |
| `UAP_ENABLE` | set `uap` and `sta`; same load with AP args; wait up to 2 s for `/sys/class/net/uap0` |
| `WIFI_DISABLE` | recovery check; unload sd8xxx, mlan; clear `sta`; power off if unused; `wlan.driver.status=unloaded` (or `failed`) |
| `UAP_DISABLE` | clear `uap`, then as `WIFI_DISABLE` without the property |
| `BT_ENABLE` | if `fm` set: only set `bt`. Else set `bt`, power on, load mbt8xxx |
| `FM_ENABLE` | same with `bt`/`fm` swapped |
| `BT_DISABLE` | if `fm` set: only clear `bt`. Else recovery check; unload mbt8xxx; clear `bt`; power off if unused |
| `FM_DISABLE` | same with `bt`/`fm` swapped |
| `BT_ON` / `BT_OFF` | set / clear `bt` and only apply chip power, no module work |
| `WIFI_GET_FWSTATE` | FAIL if `/proc/mwlan/wlan0/debug` has a line `driver_state=N` with N≠0 (`moal_debug.c:233`), else OK |
| `WIFI_UAP_FORCE_POWER_OFF` | power off regardless of flags; unload sd8xxx, mlan; if `bt` kill the process whose `/proc/<pid>/comm` starts `droid.bluetooth`; if `fm` kill `FMRadioServer` |
| `BT_FM_FORCE_POWER_OFF` | power off regardless of flags; unload mbt8xxx only if neither flag set; kill the same processes as above by flag |

**Recovery property.** `persist.sys.mrvl_wl_recovery`, default `1`. When `0`, the force-off and fwstate commands do
nothing (force-off replies FAIL, fwstate OK). "Recovery check" in the table: if driver_state≠0, do the matching
force-off instead of the normal unload [D].

**TX power limits** (keep: regulatory). After `wlan0` appears, run on
`/system/etc/firmware/mrvl/txpwrlimit_cfg.conf` the hostcmd blocks `txpwrlimit_5g_cfg_set` then
`txpwrlimit_2g_cfg_set` (`mlanutl wlan0 hostcmd <file> <block>`). Failures are logged only [D].

Old behaviour not worth copying: a flag stays set after a failed enable. Note also that the AP arguments have no effect
when the modules are already loaded in station mode [D].

## 3. Spec: libMarvellWireless.so

Keep the file name and SONAME (`audio_path.vt.mrvl.so` links it but imports no symbol) [S]. Exports, all
`int name(void)`, return 0 on `0,OK`, 1 on any error [D]:

`wifi_enable wifi_disable uap_enable uap_disable bluetooth_enable bluetooth_disable bluetooth_poweron
bluetooth_poweroff fm_enable fm_disable wifi_uap_force_poweroff bt_fm_force_poweroff wifi_get_fwstate`

Each connects to the socket of §2, sends the command (`WIFI_ENABLE`, `WIFI_DISABLE`, `UAP_ENABLE`, `UAP_DISABLE`,
`BT_ENABLE`, `BT_DISABLE`, `BT_ON`, `BT_OFF`, `FM_ENABLE`, `FM_DISABLE`, `WIFI_UAP_FORCE_POWER_OFF`,
`BT_FM_FORCE_POWER_OFF`, `WIFI_GET_FWSTATE`), blocks for the reply (no timeout), closes. Our tree calls only
`wifi_enable/disable`, `wifi_uap_force_poweroff`, `bluetooth_enable/disable`, `bt_fm_force_poweroff`,
`fm_enable/disable` [G].

## 4. Spec: macloader

Makes sure `/efs/wifi/.mac.info` holds a usable address: 17 ASCII characters `xx:xx:xx:xx:xx:xx`, no newline,
mode 0664, owner system:radio [D]. Runs once at boot as root.

1. If `/efs/wifi` is not there, wait 0.5 s.
2. If the file exists and is valid, exit 0. Valid = the pattern above (either case), not all zero, not starting
   `00:12:34` or `00:12:35`.
3. Otherwise take the first available source: `/efs/wifi/.mac.cob`, else `/efs/imei/.nvmac.info`,
   `/data/.nvmac.info`, `/data/.mac.info`, `/data/misc/wifi/.mac.info`.
4. If that is not valid, make `00:12:36:XX:XX:XX` with random last bytes.
5. Write it to the file. Never log the address (the old program logs part of it).

## 5. mlanutl (class b)

Source [U]: `wlan_sd8897/mapp/mlanutl/` (`mlanutl.c`, `mlanhostcmd.c`, `mlanutl.h`), Marvell GPL-2.0 header, in
Google's mirror `nest-open-source.googlesource.com/manifest_repos/drivers` (commit `a9df533b`). Not downloaded here.
Check each file's header before import; take nothing marked confidential.

Fit: it uses ioctl `SIOCDEVPRIVATE+14` and prefix `MRVL_CMD`, both matching our driver
(`moal_eth_ioctl.h:44,203`) [U][K]; argument block `android_wifi_priv_cmd` (`moal_eth_ioctl.h:218-225`); hostcmd
handler `moal_eth_ioctl.c:300`. Needed sub-commands: `pscfg`, `mefcfg` (`configs/wifi/jbr_wifi_pm.sh`), `hostcmd`
(daemon) [G]. The driver has no `mefcfg` command: the tool turns it into a host command. **Unproven:** that the newer
tool builds that host command in a layout this older firmware/driver accepts. Test all three before removing the blob.

## 6. lights

`lights` HAL (`hardware/lights.h`), module `lights.mrvl` (or rename to the board name). This phone needs two lights
[K][D]:

| Light id | File | Value |
|---|---|---|
| `backlight` | `/sys/class/backlight/panel/brightness` (`drivers/video/backlight/ktd_bl.c:22`) | `(77R+150G+29B)>>8`, decimal + newline |
| `buttons` | `/sys/class/leds/button-backlight/brightness` (`drivers/input/keyboard/tc360-touchkey.c:1731`) | `1` if RGB≠0 else `0` |

`battery`, `notifications`, `attention` may open and do nothing: no RGB LED on this board [A]. Unknown ids: `-EINVAL`.
The old HAL also probes other paths that do not exist here. Runs inside system_server (user system).

## 7. power

`hardware/power.h`, module id `power`. `init` and `powerHint` do nothing. `setInteractive(on)` [D]: for every entry in
`/sys/class/input`, `/sys/class/graphics`, `/sys/class/graphics_class`, `/sys/class/video4linux` with
`device/power/control`, skip if `device/power/runtime_status` reads `unsupported`, else write `on` (interactive) or
`auto` (not), then poll the status up to 1 s (1 ms steps) for `active` / `suspended`.

Only nodes that init chowns to system can succeed [A, Q10]. Try the AOSP stub first and compare screen-off drain; add
the write only for the nodes that matter.

## 8. sensors

`hardware/sensors.h`, module `sensors.mrvl`, runs in system_server. Sensor list the old HAL reports [S]:

| Handle | Name / vendor | Type | maxRange / resolution / power / minDelay µs |
|---|---|---|---|
| 0 | MPU-6K Accelerometer / Invensense | accelerometer | 39.24 / 0.1533 / 0.2 / 10000 |
| 1 | MPU-6K Gyroscope / Invensense | gyroscope | 2000 / 0.0610 / 0.2 / 10000 |
| 2 | Magnetic Sensor / unknown | magnetic field | 0 / 0 / 0 / 10000 |
| 3 | GP2A Proximity Sensor / SHARP | proximity | 5.0 / 0 / 0 / 0 |

The first two rows do not match the real configuration (±2 g, ±500 °/s below); report true values.

Find each input device by `EVIOCGNAME` under `/dev/input`; control files are `/sys/class/input/<eventN>/device/...`.
Timestamps: the `EV_SYN` event time in ns. Init already sets ownership (`init.pxa988.rc`, sensor block).

**Accelerometer and gyroscope** — device `mpu6k_input` (`drivers/sensor/mpu6500/mpu6500_input.c:2151`), `EV_REL`:
`REL_X/Y/Z` accel, `REL_RX/RY/RZ` gyro.
- m/s² = raw × 9.80665/16384; rad/s = raw × (π/180) × 500/32768 (`:1010`) [D][K].
- No axis change in the HAL: the kernel applies board orientation (`:423`, `board-golden.c:2383-2395`) and the factory
  calibration from `/efs/calibration_data` and `/efs/gyro_cal_data` when enabled (`:1233,1363`) [K].
- `acc_enable`, `gyro_enable`: `0`/`1` (`:1648,1654`). `acc_delay`, `gyro_delay`: **microseconds** as decimal
  (`:1651,1657`; the driver divides by 1000). Old HAL floor: 5 ms [D].

**Proximity** — device `proximity_sensor` (`drivers/sensor/gp2a_proximity.c:633`), `EV_ABS`/`ABS_DISTANCE` 0 or 1
(`:645`). cm = value × 5.0 [D]. `enable`: `0`/`1` (`:447`). On enable, report the current value from
`EVIOCGABS(ABS_DISTANCE)`. The kernel handles `/efs/prox_cal` (`:80`).

**Magnetometer** — device `magnetic_sensor` (`drivers/sensor/alps/alps-input.c:377`), `EV_REL` `REL_X/Y/Z` raw chip
values (`hscdtd008a_i2c.c:318`), then `EV_SYN`.
- `enable`: `0`/`1` (`alps-input.c:332`). `poll_delay`: **milliseconds** (`:327`); the driver rounds to 10, 20, 70 or
  200 ms (`:309`). The old HAL writes nanoseconds here, so it probably always gets 200 ms [D][A].
- Scale to µT: 0.15 µT per count [A, from the chip family data sheet; check Q7].
- **Axes:** the kernel applies none. The mounting rotation is unknown; measure it (Q7).
- **Calibration (write our own).** The vendor library returns corrected x, y, z and an accuracy value; without it the
  old HAL outputs zeros [D]. Use a standard method: collect samples over many orientations, fit offset (sphere or
  ellipsoid fit), subtract, set status by coverage and fit error, smooth over ~12 samples, save offsets under
  `/data/misc/sensor/`. No vendor parameter or cal file needed.

`activate`/`setDelay`/`poll` must be safe across threads (the usual wake pipe in AOSP sensor HALs).

## 9. gps.default

Module id `gps` (`hardware/gps.h`). `open` returns a `gps_device_t` whose `get_gps_interface` does: `dlopen`
`/system/lib/libagps_hal.so`, look up `gps_get_hardware_interface`, call it with no argument, cache and return the
`const GpsInterface *`; NULL on any failure [D][S]. Keep our `MRVL_HARDWARE` 24-byte `GpsSvInfo` layout.

## 10. Stub libraries

Keep file names. Behaviour equals the old library on our image, where its input files are absent.

**libsecnativefeature** [S][D]. The old one reads `/system/csc/feature.xml` and `others.xml` (we ship neither).
Export: `class SecNativeFeature { static SecNativeFeature *getInstance(); const char *getString(const char *); };`
(mangled `_ZN16SecNativeFeature11getInstanceEv`, `_ZN16SecNativeFeature9getStringEPKc`) and
`extern "C" int SecNativeFeature_getEnableStatus(const char *)`. `getInstance` non-NULL, `getString` returns `""`,
status returns 0. Importers: camera HAL (first two), RIL (third).

**libcontrolcsc** [S][D]. One imported symbol:
`void android::ExceptionalCaseData::getSalesCode(char *out)` (non-static). Leave `out` untouched (the old code does
when `/system/csc/sales_code.dat` is missing).

**libaudiodebugtool** [S][D]. `extern "C"`: `stream_dump_AudioHAL_AudioHardware_write`, `..._read`,
`..._after_acoustic_write`, `..._after_acoustic_read`, `record_stream_simulation_read`. All do nothing and return 0
(the caller ignores the last one's result).

**libsocketsvr** [D]. `int ppd_socket_open(void)`: connect to abstract socket `ppd_svr.socket`; fd or -1.
`int ppd_socket_write(int fd, const void *msg)`: msg = `u32 type, u32 len, u8 data[len]`, writes `len+8` bytes; -1 on
bad input. `int ppd_socket_close(int fd)`. No server for this socket exists in our image [G], so `open` may return -1.

**libcpufreqinterface** [S][D]. Imported by the RIL: `set_auto`, `set_profile`. They ask a `ppd_cmd` helper that we do
not ship, then fall back to setting the cpu0 policy themselves through libcpufreq; `set_auto` falls back to governor
`ondemand`. Argument lists and `set_profile`'s fallback were **not determined**. Simplest safe stub: both return 0 and
leave our `interactive` governor alone [A: RIL does not depend on the effect].

## 11. libionhelper and libphycontmem

Kernel interface: `/dev/ion`; `ION_IOC_ALLOC`, `_SHARE`, `_CUSTOM`, `_FREE` (`include/linux/ion.h:250-359`); custom
commands `ION_PXA_PHYS`=1 and `ION_PXA_SYNC`=2 (`include/linux/pxa_ion.h:20-45`, `drivers/gpu/ion/pxa/pxa_ion.c:28`).

**libionhelper** [D]. `ion_malloc(int size, int flag)` → pointer to a record or NULL. `int ion_free(record*)` (0, or
negative). `ion_flush_cache(record*, unsigned offset, unsigned len)`. Record, 28 bytes, seven 32-bit words: ion fd,
rounded size, virtual address, physical address, ion handle, shared buffer fd, unused. Allocation: size rounded up to
4096, align 4096, `heap_mask` 4, `flags` 3 when `flag`≠0 else 0; then share, get physical address, `mmap` read/write
shared. Each `ion_malloc` opens `/dev/ion`; `ion_free` unmaps, frees the handle, closes both fds. Flush = `ION_PXA_SYNC`
with the handle, offset, length, direction 0.

**libphycontmem** [D]. Keeps a locked list of live blocks over libionhelper:
`void *phy_cont_malloc(int size, int attr)` (attr 0 → `flag`=1, else 0; returns virtual address),
`void phy_cont_free(void *va)`, `unsigned phy_cont_getpa(void *va)` (inner addresses allowed, 0 if unknown),
`void *phy_cont_getva(unsigned pa)` (reverse), `void phy_cont_flush_cache(void *va, int dir)` (dir 0..2, whole block),
`void phy_cont_flush_cache_range(void *va, unsigned long len, int dir)` (clip to block end). `dir` outside 0..2: ignore.
Return types of the `flush` functions are not used by us [A].

## 12. Read-only questions for the phone

Run from the Mac with the phone on adb. None of these print serial, IMEI or MAC values.

1. Which rfkill devices exist?
   `adb shell 'for d in /sys/class/rfkill/rfkill*; do echo $d; cat $d/name $d/type $d/state; done'`
2. Who can reach the daemon socket?
   `adb shell 'ls -ld /data /data/misc /data/misc/wireless; ls -l /data/misc/wireless/socket_daemon'`
3. Which optional wireless inputs exist?
   `adb shell 'ls -l /efs/wifi /efs/bluetooth /data/.psm.info /system/etc/firmware/mrvl'`
4. Do the TX power limits load today (Wi-Fi off, then on, first)?
   `adb shell 'logcat -d -s marvellWirelessDaemon | grep -i txpwr'`
5. Driver state field:
   `adb shell 'grep driver_state /proc/mwlan/wlan0/debug'`
6. Sensor input devices and axes:
   `adb shell 'for e in /sys/class/input/event*; do echo $e; cat $e/device/name; done; getevent -p'`
7. Compass scale and rotation (open a sensor app first so the sensors are on; `eventM` = `magnetic_sensor`, `eventA` =
   `mpu6k_input` from Q6):
   `adb shell getevent -l /dev/input/eventM` — turn the phone slowly through all orientations, note min/max per axis;
   then hold it flat, top to the north, then screen down, and note values. Repeat the two still poses with
   `adb shell getevent -l /dev/input/eventA`.
8. Light nodes:
   `adb shell 'ls /sys/class/leds /sys/class/backlight /sys/class/sec/sec_touchkey'`
9. GPS engine's chip report (after one GPS session):
   `adb shell 'ls -l /proc/driver/sirf /dev/ttyS2 /data/system/gps/mrvlgps; cat /data/system/gps/mrvlgps/ver.log'`
10. Which power nodes can system write, and does the old HAL fail?
    `adb shell 'ls -l /sys/class/input/*/device/power/control /sys/class/graphics/*/device/power/control; logcat -d -s PowerHAL | grep -c "Error opening"'`
11. Are the Samsung helpers in use?
    `adb shell 'ps | grep -E "ddexe|smdexe|connfwexe|simal"; grep -E "socket_stream|simal" /proc/net/unix; ls -l /data/.socket_stream /data/.consocket_stream'`
12. `adb shell 'ls /system/csc; cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor'` (stubs of §10 assume no
    `/system/csc`; governor shows whether the RIL changed it).
