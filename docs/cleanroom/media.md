# GT-I8200 media blobs: audio, codecs, camera (clean-room analysis, 2026-12-23)

Analysis side only. Writers use this file, AOSP and the GPL kernel; they do not open the binaries.
No decompiled code is copied here.

**Marks.** PROVED (how): `src` = kernel/AOSP source, `cfg` = our or a vendor config file, `elf` = ELF headers,
symbols or strings, `dis` = disassembly of an interface, `log` = stored boot log. ASSUMED = not verified.
Kernel cites are relative to `artifacts/kwork/mod` (a74bf172). The cited drivers do not differ in branch
`jbr-k-34113`, except ION (handle race fixes; the ioctls used here are the same) (PROVED, `git diff --stat`).

**Scope:** 119 files under `vendor/samsung/goldenve3g/proprietary/system`.
Classes: **a** drop, **b** open equivalent exists, **c** new code, **d** not realistic (cannot be replaced by us).
Counts: a 68, b 22, c 15, d 14.

## 1. File table

"Now" = can be removed today. "After X" = only once the blob that loads it is replaced.

| Files (under `system/`) | n | Class | Note |
|---|---|---|---|
| **Removable now (no reader at all)** | | | PROVED (elf: no `DT_NEEDED` and no name string in any shipped file) |
| lib/libcodecmpeg2dec.so, libcodecpngdec.so, libippimgp.so, lib_Samsung_Resampler.so | 4 | a | about 280 KB |
| etc/audio/*.txt (LVVEFS_Rx/Tx_Configuration, Rx_/Tx_ControlParams_*) | 22 | a | no shipped lib or daemon names them (string search; a path built at run time is ASSUMED absent) |
| **Removable with a config edit** (section 6) | | | |
| lib/libcodech264dec.so, libcodech264enc.so, libcodecmpeg4dec.so, libcodecmpeg4enc.so, libcodecwmvdec.so | 5 | a | `libMrvlOmx` only dlopens them (elf); AOSP soft codecs take over; WMV software decode is lost |
| lib/libaudiosa.so, lib_SA_GoogleFX_ver119h.so, libmysound.so | 3 | a | only `audio_effects.conf` loads them; AOSP `libbundlewrapper` has bass, virtualizer, EQ |
| lib/soundfx/libmrvlpreprocessing.so | 1 | a | AOSP `libaudiopreprocessing` (AEC/NS/AGC) is already listed |
| **Codecs, after libMrvlOmx is replaced** | | | these are `DT_NEEDED` of `libMrvlOmx` (elf): deleting one breaks HW video |
| lib/libcodecaacdec, aacenc, amrnbdec, amrnbenc, amrwbdec, amrwbenc, mp3dec (.so) | 7 | a | AOSP `libstagefright_soft_*`; remove their `media_codecs.xml` lines now, files later |
| lib/libcodech263dec.so, libcodech263enc.so | 2 | a | AOSP soft H.263 |
| lib/libcodecwmadec.so, libcodecddpdec.so | 2 | a | WMA and AC-3 playback is lost (no AOSP decoder) |
| **Video engine** | | | |
| lib/libMrvlOmx.so | 1 | c | new OMX component for CODA only (section 5) |
| lib/libcoda7542.so, libcoda7542hal.so, libcodeccoda7542dec.so, libcodeccoda7542enc.so | 4 | c | new CODA driver code; the firmware inside `libcoda7542hal.so` is class d (5.3) |
| lib/libstagefrighthw.so | 1 | b | Apache-2.0 `hardware/ti/omap4xxx/libstagefrighthw`; change the library it loads |
| lib/libcodecjpegdec.so, libcodecjpegenc.so | 2 | b | `external/jpeg` (IJG), used by the new camera HAL |
| lib/libippsp.so, libippvp.so, libmiscgen.so, libionhelper.so, libphycontmem.so, libsocketsvr.so | 6 | a | helpers of the blobs only (elf); new code uses kernel ION directly. After audio HAL, camera and CODA |
| **Camera** | | | |
| lib/hw/camera.mrvl.so | 1 | c | plain V4L2 HAL (section 4) |
| lib/libcameraengine.so | 1 | a | kernel sensor and CCIC drivers do the work; also frees the camera from libGAL/libgcu |
| **Audio HAL** | | | |
| lib/hw/audio.primary.mrvl.so | 1 | c | tinyalsa HAL (sections 2, 3) |
| lib/hw/audio_path.{hifi,vc,voip,fm}.mrvl.so | 4 | c | folded into the new HAL; no separate modules needed |
| lib/hw/audio_path.{adda,vt}.mrvl.so | 2 | a | with the old HAL; video-telephony and add-on paths |
| lib/hw/audio_policy.mrvl.so | 1 | b | `hardware/libhardware_legacy/audio` (`AudioPolicyManagerDefault`, Apache-2.0) |
| lib/libcontrolcsc.so | 1 | a | only the policy module uses it |
| lib/libacm.so, libacoustic.so, libaudiodebugtool.so, lib_SamsungRec_V03011b.so, libsamsungRecord.so, lib_Samsung_SB_AM_for_ICS_v03008.so, libsamsungSoundbooster.so | 7 | a | loaded only by the old HAL or the alsa plugin. Loses speaker boost and Samsung mic tuning |
| usr/lib/alsa-lib/libasound_module_ctl_phone.so | 1 | c | voice-call protocol, section 3 |
| usr/lib/alsa-lib/libasound_module_pcm_phone.so, libasound_module_ctl_codec.so | 2 | a | pcm_phone = audio into/out of a call (call recording is lost) |
| lib/libasound.so | 1 | b | alsa-lib (LGPL-2.1). The HAL will not need it, but `bin/atcmdsrv` still links it (elf) |
| usr/share/alsa/** | 17 | b | alsa-lib's own config files (LGPL-2.1); go when libasound goes |
| **Config data** | | | |
| etc/audio_path_config.xml, audio_gain_config.xml, audio_coeff_config.xml | 3 | c | replaced by our own route table (2.4) |
| etc/audio_basic_element.xml, audio_swvol_config.xml, audio_swvol_element.xml | 3 | a | with `libacm`/`libacoustic`; register names are in the kernel header |
| etc/audio_swvol_calibration_def.xml | 1 | d | `tel_launch.sh` copies it to `/NVM`; tuning data |
| etc/tel/ttc/audio_*.nvm (12), audio_gain_calibration.xml | 13 | d | DSP tuning read by the closed modem stack: cannot be rewritten or relicensed. Extract from the user's phone |

Not in my set but needed for calls: `bin/vcm`, `atcmdsrv`, `nvm` (modem group, closed).

## 2. Spec: primary audio HAL (tinyalsa)

**Verdict: yes.** The card is fully driven from our kernel; the codec exposes raw registers as ALSA controls.

### 2.1 Module
`audio.primary.mrvl.so`, standard `hw_module_t` "audio"/"primary" from `hardware/libhardware/include/hardware/audio.h`
(exports `HMI`, PROVED elf). Base: `hardware/libhardware/modules/usbaudio` (Apache-2.0, tinyalsa) and
`external/tinyalsa` (BSD). Runs in mediaserver. `/dev/snd/*` is `0660 system audio` (cfg, ueventd.pxa988.rc).

### 2.2 Card and PCM devices (card 0, `emei-dkb-hifi`)
| Device | DAI link | Wire | Rate / format | Use |
|---|---|---|---|---|
| 0 | 88pm805 i2s | SSP1 to codec SAI1 | 44100 only, S16_LE, 2 ch | all media playback and capture |
| 1 | 88pm805 pcm | GSSP (GPIO25-28) | 8000, mono | stock VoIP (`plughw:0,1`, elf) |
| 2, 3 | dummy nb / wb | GSSP | 8000 / 16000, mono, S32 | stock HAL opens them; purpose during calls ASSUMED |

PROVED (src): links `sound/soc/pxa/emei-dkb.c:337-429`; 44.1 kHz forced at `:154-166`; GSSP limits `:207-254`;
codec DAI `sound/soc/codecs/88pm805-codec.c` (`pm805_dai`). Card name `:424-429`.

Buffers, device 0: at most 20 KiB buffer and 4 KiB period (`arch/arm/mach-mmp/pxa988.c:1302-1307`), period at
least 1024 bytes (`sound/soc/pxa/mmp-pcm.c:45-60`). Start with 1024 frames x 4. Capture: open 44.1 kHz stereo and
resample/downmix with `libaudioutils`.

### 2.3 Clock master
Write `1` to `/proc/driver/ssp_master` and `/proc/driver/gssp_master` at start (init sets
`persist.audio.apmaster=1`, `gsspmaster=1`; files `system:media 0660`) (PROVED src `emei-dkb.c:57-130`, cfg).
With the AP as master the codec is slave: register 0x30 bit 0 = 0, and 0x35 likewise.

### 2.4 Mixer controls and routes
Each codec control is one whole 8-bit register, integer 0-255 (PROVED src `88pm805-codec.c:246-452`): names are
`PM805_CODEC_<NAME>` for the addresses in `88pm805-codec.h:18-120`. Speaker amplifier registers live in the PMIC:
`PM822_CLASS_D_1` (0x48), `PM822_MIS_CLASS_D_1` (0x61), `PM822_MIS_CLASS_D_2` (0x62) (`.h:124-146`).
Masked fields = read, modify, write.

Route values below are the end state per route, computed from the vendor XML (PROVED cfg; **not yet verified by
sound**). Notation: `RR=VV` or `RR=VV/MASK` (hex), in this order; `P:` = PMIC; `wNN` = wait NN ms; `G` = gain
register, value from 2.5; `C` = coefficient load (2.6).

| Route | Enable | Disable |
|---|---|---|
| speaker | 30=0e/3f 31=49 32=04/2f 53=f0/f0 51=05/05 C 50=0d/1d 55=20/f0 21=41/7f 20=c1/c7 58=G P:48=f2/f7 P:61=G/0c P:62=G/60 w20 | P:62=20/60 P:61=0c/0c P:48=00/f7 21=00/7f 20=00/c7 53=00/f0 30=00/19 31=00 32=00/2f 51=00/05 50=00/1d 55=00/f0 |
| headphones | 90=7e/7f 30=0e/3f 31=49 32=04/2f 52=ee 51=01/01 C 50=0d/1d 55=20/f0 26=1d w100 56=G 57=G 51=04/04 | 90=00/7f 26=00 30=00/01 31=00 32=00/2f 52=01 51=00/05 50=00/1d 55=00/f0 |
| earpiece | 90=7e/7f 30=0e/3f 31=49 32=04/3f 52=f0/f0 51=05/05 C 50=0d/1d 55=20/f0 29=G/0f 56=G | 29=00/0f 90=44/7f 30=00/01 31=00 32=00/3f 52=00/f0 51=00/05 50=00/1d 55=00/f0 |
| main mic | 11=00/03 16=01/47 10=14/1f 92=56 94=03/0f 30=0e/3f 31=49 32=04/3f 3c=00 51=11/11 12=G/1f w15 50=0e/1e w200 | 51=00/11 16=00/47 10=14/1f 11=00/03 92=00 94=02/0f 30=00/01 31=49 32=00/3f 50=00/1e 3c=01 |
| headset mic | 11=01/03 16=09/7f 10=14/1d 92=56 94=01/07 30=0e/3f 31=49 32=04/3f 51=11/11 3c=00 12=G/1f 50=0e/1e w200 | 51=00/11 16=00/47 10=14/1d 11=00/03 92=02 94=02/07 30=00/01 31=00 32=00/3f 50=00/1e 3c=01 |
| second mic | 11=00/0c 16=10/78 10=14/1f 92=56 94=03/0f 30=0e/3f 31=49 32=04/3f 3c=11 51=11/11 13=G/1f w15 50=0e/1e w200 | 51=00/11 16=00/78 10=14/1f 11=00/0c 92=00 94=02/0f 30=00/01 31=49 32=00/3f 50=00/1e 3c=01 |
| FM to headphones (analog) | 56=00 57=00 26=2b 14=aa 16=11/7f 10=17/1f 92=56 94=01/07 90=7e/7f 52=ee 50=0f/1f 55=20/f0 C w100 56=G 57=G | 26=00 C 14=00 16=00/7f 10=14/1f 92=02 94=02/07 90=44/7f 52=01 50=00/1f 55=00/f0 |
| FM to speaker (analog) | 58=00 14=aa 16=11/7f 10=17/1f 92=56 94=01/07 90=7e/7f 53=f0/f0 50=0f/1f 55=20/f0 C 21=41/7f 20=c1/c7 58=G P:48=f2/f7 P:61=G/0c P:62=G/60 | P:62=20/60 P:61=0c/0c P:48=00/f7 C 21=00/7f 20=00/c7 14=00 16=00/7f 10=14/1f 92=02 94=02/07 90=44/7f 53=01 50=00/1f 55=00/f0 58=00 |

Speaker + headphones (ringtone): vendor route `HiFiPlayToSPKRAndHP`, a union of the two (52=ee, 53=ff).

### 2.5 Gain registers (value at volume 100, cfg)
speaker 58=b7, P:ANA_GAIN=1 (0x62 bits 6:5), P:DIG_GAIN=3 (0x61 bits 3:2); headphones 56=a2 57=a2;
earpiece 56=b4, 29 bit EP_HIGHGAIN=1; mics 12 (mic1) / 13 (mic2) = 14. Use AudioFlinger software volume for media.

### 2.6 Coefficient load `C`
Register 0x5B selects the address, 0x5C takes a burst; control `PM805_CODEC_MIX_EQ_COEFFICIENT_3` takes
value[0]=byte count, value[1..]=bytes (PROVED src `88pm805-codec.c` `pm805_bulk_write_reg`).
The playback routes all load the same three blocks (cfg); which byte of each block is the address is ASSUMED to be
the first: `04 | 80 00`; `0D | 80 00`; `10 | 80 00 80 00 00 00 00 00 40 00 40 00 40 00 40 00 00 00 00 00
80 00 80 00 80 00 80 00 80 00 80 00` (unity mixer gains). FM routes: capture on the phone (Q3).

### 2.7 Behaviour
- Parameters from `device/samsung/goldenve3g/fm/jbr_fm_mrvl.cpp` (our code, PROVED): on the **output stream**
  `FM_STATUS` 0 off / 1 on / 2 volume, `FM_DEVICE` 0x10000 headphones / 0x20000 speaker, `FM_VOLUME`.
  FM audio enters the codec's analog AUX input.
- Also seen in the old HAL (elf): `bt_headset_nrec`, `microphone_mode`, `realcall`. Factory loopback: skip.
- BT SCO outside calls: PCM device 1, 8 kHz mono, AP master (`persist.bt.pcmmaster=0`). ASSUMED (Q4).
- Jack detection is the kernel switch; the framework already handles it (headphone playback works on the phone).
- Errors: if a PCM write fails, sleep for the buffer duration and reopen; never block AudioFlinger.

## 3. Spec: voice call (modem side)

The modem DSP does the call audio. The AP (a) sets codec routes and (b) tells daemon `bin/vcm` which devices are on.

**Codec (cfg).** Voice routes use SAI2 (registers 0x35-0x39), not SAI1:

| Route | Enable | Disable |
|---|---|---|
| call earpiece | 90=7e/7f 35=0c/3f 36=a4 37=02/2f 38=00 39=10 52=f0/f0 51=0a/0a C 50=0d/1d 55=20/f0 29=G/0f 56=G | 29=00/0f 90=44/7f 35=00/3f 36=00 37=00/2f 38=00 39=00 52=00/f0 51=00/0a 50=00/1d 55=00/f0 |
| call speaker | 90=7e/7f 35=0c/3f 36=a4 37=02/2f 38=00 39=10 53=f0/f0 C 51=0a/0a 50=0d/1d 55=20/f0 21=41/7f 20=c1/c7 58=G P:48=f2/f7 P:61=G/0c P:62=G/60 | P:62=20/60 P:61=0c/0c P:48=00/f7 53=00/f0 21=00/7f 20=00/c7 90=44/7f 35=00/3f 36=00 37=00/2f 51=00/0a 50=00/1d 55=00/f0 |
| call headphones | 90=7e/7f 35=0c/3f 36=a4 37=02/3f 38=00 39=10 52=ee C 51=0a/0a 50=0d/1d 55=20/f0 26=2b 56=G 57=G | 26=00 90=44/7f 35=00/3f 36=00 37=00/3f 38=00 39=00 52=01 51=00/0a 50=00/1d 55=00/f0 |
| call main mic | 11=00/03 16=01/07 92=56 94=01/0f 10=14/1f 35=0c/3f 36=a4 37=02/2f 38=00 3d=00 51=20/20 12=G/1f 50=0e/1e | 51=00/20 16=00/07 92=00 94=02/0f 10=14/1f 11=00/03 3d=01 50=00/1e 35=00/3f 36=00 37=00/2f 38=00 |
| call headset mic | 11=01/03 16=49/7f 10=14/1f 92=56 94=01/0f 35=0c/3f 36=a4 37=02/2f 38=00 3d=01 51=22/22 12=G/1f 50=0e/1e | 51=00/22 16=00/7f 10=14/1f 11=00/0f 92=00 94=02/0f 3d=01 50=00/1e 35=00/3f 36=00 37=00/2f 38=00 |

BT call: no codec writes at all (PROVED cfg: modem entries only).

**Protocol (PROVED dis of `ctl_phone`).** Connect a Unix stream socket to `/tmp/sever_mainsock` (spelled so),
one connection per message:
1. send 8 bytes: `int32 type, int32 sub`. Set = {1,1}; query = {1,2}.
2. send 44 bytes: `int32 op, int32 device, int32 gain, int32 param`, then 7 zero int32.
3. read 4 bytes: `int32` result (negative = error; for queries it is the value). Close.

`op`: 1 enable, 2 disable, 3 mute, 4 volume, 5/6 voice stream on/off (not needed), 7 hearing-aid EQ (skip),
8 query narrow/wideband, 9 query mute. For 8 and 9, device/gain/param = 0.

An enable, disable or volume action is **two messages**: output device, then input device.

| Route | output / input code |
|---|---|
| earpiece | 0 / 6 |
| speaker | 1 / 8 |
| wired headset (with mic) | 2 / 17 |
| headphones (no mic) | 66 / 67 |
| Bluetooth; with flag W | 10 / 11; 62 / 63 |
| Bluetooth, headset does no NR/EC ("NREC" set); with flag W | 78 / 79; 64 / 65 |
| earpiece / speaker with extra volume | 68 / 69; 70 / 71 |
| earpiece alternate mic mode (dual mic, ASSUMED) | 88 / 93 |
| loopback variants (ASSUMED meaning) | earpiece 80/83, speaker 81/84, headset 82/85, headphones 82/84 |

Flag W = wideband (ASSUMED). Fields: enable/volume `gain` = the modem digital gain for that direction,
`param` = volume 0-100 (bit 8 set together with the extra-volume codes). Disable: gain=param=0.
Mute: one message, `op`=3, input code (output code to mute downlink), `gain` = 1 mute / 0 unmute (values ASSUMED), `param`=0.
Gain values at full volume (cfg, `audio_gain_config.xml`): output 0x2a narrowband and wideband (0x2d "extra"),
6 volume steps; microphone 0x2F. The volume scale of `param` is ASSUMED (dis shows a scaled 0-100 value).

**Order (ASSUMED except where marked):** `set_mode(IN_CALL)` → hold a wake lock → codec output + mic routes
(vendor XML puts the modem entry after the codec writes, PROVED cfg) → enable pair → `set_voice_volume` sends
op 4. Device change: op 2 old, old route off, new route on, op 1 new. Hang up: op 2, routes off, release lock.
`/tmp` is a tmpfs `uid=1000 gid=1000 mode 0775` (cfg, init.pxa988.tel.rc); whether mediaserver may connect
depends on the socket mode `vcm` sets (Q5). `/proc/driver/pcm_mfp` is used by the old HAL, but golden never
creates it (src `board-golden.c:4611`, no caller): skip.

## 4. Spec: camera HAL (HAL 1.0 on plain V4L2)

Interface: `hardware/libhardware/include/hardware/camera.h`, module `camera.mrvl.so`.
References (Apache-2.0): `development/tools/emulator/system/camera`, `hardware/ti/omap4xxx/camera`.
No ISP or media controller is used: `CONFIG_VIDEO_MVISP` is off; sensors have their own ISP
(PROVED src config). `/dev/media0`, `video5-8`, `v4l-subdev*` in ueventd are not needed.

### 4.1 Devices
- `/dev/video0` rear S5K4ECGX 5 MP, CSI-2 2 lanes, driver `s5k4ecgx_jcam.c` (`CONFIG_CAMERA_J_CAMERA=y`).
- `/dev/video1` front SR030PC30 VGA, parallel.
- Host `mmp_camera.c` under `soc_camera`. PROVED src: `soc_camera.c:1465-1490`, `samsung_camera_golden.c:586-660`.
- Nodes `0660 media camera` (cfg).

### 4.2 Formats and sizes
Capture only, streaming I/O. Sensors give UYVY; the CCIC writes `UYVY`, `YUV422P`, `YUV420`, `YVU420`
(PROVED src `mmp_camera.c:93-123`, `:379-484`). No JPEG: **encode stills with libjpeg**.
- Rear preview (by S_FMT): 176x144, 320x240, 352x288, 640x480, 720x480, 800x480, 960x540, 1280x720.
- Rear still: 640x480, 800x480, 1600x960, 1600x1200, 2048x1152/1232/1536, 2560x1440/1536/1920.
- Front: 640x480, 320x240, 160x120.
(PROVED src `s5k4ecgx_jcam.c:1082-1300`; confirm each size on the phone.)

### 4.3 Buffers
`VB2_MMAP|VB2_USERPTR`, at least 2 buffers (`mmp_camera.c:689-712, 865-`). Kernel runs with `cma=0` (log), so
large MMAP buffers will likely fail: **use USERPTR with ION carveout buffers** (80 MB):
`/dev/ion` `ION_IOC_ALLOC` (heap mask carveout = bit 2) → `ION_IOC_SHARE` → mmap; physical address, if needed,
via `ION_IOC_CUSTOM` + `ION_PXA_PHYS`; cache via `ION_IOC_SYNC` (`include/linux/ion.h:240-360`,
`include/linux/pxa_ion.h`). Use 4-6 preview buffers.

### 4.4 Sensor controls go through the debug-register ioctls
`VIDIOC_S_CTRL` does **not** reach these sensors. Set with `VIDIOC_DBG_S_REGISTER`, read with
`VIDIOC_DBG_G_REGISTER`: `struct v4l2_dbg_register` (`videodev2.h:2306-2321`), `reg` = control ID, `val` = value.
No root needed: on `ARCH_MMP` the capability check is compiled out (PROVED src `v4l2-ioctl.c:1952-1979`,
`soc_camera.c:952-968`, `s5k4ecgx_jcam.c:3347-3520`).

IDs are `V4L2_CID_BASE` (0x00980900) + n (`videodev2.h:1198-1304`); values from `s5k4ecgx.h:140-470`:

| n | Control | Values |
|---|---|---|
| 69 | preview status (set before preview S_FMT) | 0 camera, 1 camcorder |
| 68 | still status (set before still S_FMT) | any |
| 49 | fps | 0 auto, 7, 10, 15, 20, 25, 30 |
| 0 | EV | 0..8, 4 = default |
| 13 | white balance | 0 auto, daylight, cloudy, fluorescent, incandescent |
| 43 / 42 | effect / scene | 0..5 / 0..13 |
| 1, 2, 27 | contrast, saturation, sharpness | 0..4, 2 = default |
| 45 / 44 | metering / ISO | 0..2 / 0 auto,50,100,200,400 |
| 53 | focus mode | 1 normal, 2 macro |
| 54 | autofocus | 1 start, 2 stop |
| 55, 56 (get) | AF status, second stage | 1 running, 2 ok, 3 fail |
| 57, 58, then 59 | touch AF x, y in preview pixels, then start | |
| 61 | AE lock | 0 lock, 1 unlock |
| 76 | flash mode | 0 off, 1 on, 2 auto, 3 torch (kernel fires it during still streamon) |
| 72, 73, 74 (get) | EXIF: exposure = 1/val s, ISO, flash fired | valid after still capture |

The front driver accepts a subset (brightness, white balance, fps, preview status; `sr030pc30.c:1563-1660`).
Torch: write `1`/`0` to `/sys/class/camera/rear/rear_flash` (`samsung_camera_golden.c:723-769`, `media camera`).

### 4.5 Sequences
- Preview: open → op 69 → `S_FMT` → `REQBUFS` → `QBUF` all → `STREAMON`; dequeue, copy/convert to the
  `ANativeWindow` (`YVU420` matches `HAL_PIXEL_FORMAT_YV12` except stride padding) and to callbacks (NV21).
- Still: `STREAMOFF` → free buffers → op 68 → `S_FMT` 2560x1920 → `STREAMON` (blocks: flash, mode switch up to
  about 0.3 s, src `s5k4ecgx_jcam.c:2733-`) → one frame → EXIF gets → `STREAMOFF` → preview again.
- Video: op 69 = 1, preview size = video size; feed frames to the encoder (`CameraSource.cpp` `[C51]` lists the
  color format strings it accepts).
- Errors: dequeue with `poll` and a timeout (1 s); on timeout close and reopen the node. One opener per host
  (`mmp_camera.c:1217`, `-EBUSY`): rear and front cannot run together.
- ASSUMED: drop the first frames after a mode switch; rear mounted 90°, front 270° (Q6).

**Lost:** Samsung shot modes, face detection, HDR/panorama in HAL, zero-shutter-lag; 5 MP JPEG in software takes
about 1-2 s (ASSUMED). Image tuning is mostly inside the sensor tables in the kernel, so quality should stay close.

## 5. Spec: CODA7542 video

### 5.1 Is `uio_coda7542` enough? Yes for new user-space code (PROVED src `drivers/uio/uio_coda7542.c`)
- `/dev/uio0` `0660 media media`. UIO maps (mmap offset = index x page size): 0 registers, 1 a 1 MiB shared
  buffer for firmware/work/parameters, 2 SRAM (71168 bytes, log). Sizes in `/sys/class/uio/uio0/maps/`.
- Interrupt: blocking `read` of 4 bytes; the kernel writes 1 to register 0x0C.
- ioctls `include/linux/uio_coda7542.h`: power on/off, clock on/off, `LOCK`/`UNLOCK` (one command on the engine
  at a time), `GETSET_INFO`. Argument of LOCK and GETSET_INFO is `struct { unsigned off; void *value; }`:
  LOCK `off` = timeout ms, result through `value` (0 = got it). GETSET_INFO `off`: 0 get firmware-loaded flag,
  1 set it, 2 take instance slot, 3 release slot, 4 features, 6 store codec type (`VPU_CODEC_TYPEID_*`).
- At most 10 open files. Close releases the lock and waits about 30 ms for a busy engine. First open powers the
  block and clears the firmware flag; last close powers off. Suspend keeps power if an encoder is open.
- Frame buffers: ION carveout + physical address (4.3). Golden passes no feature data
  (`board-golden.c:5139`): external SRAM setting, no NV21.

### 5.2 Which design
Mainline has a GPL-2.0 `coda` V4L2 driver for the same family (CODA7541 i.MX53, CODA960), **not** 7542.
**GPL-2.0 code cannot be copied into a library loaded by Apache-2.0 mediaserver.** Therefore either
(1) port `coda` into our 3.4 kernel as a V4L2 mem2mem driver and write a thin Apache-2.0 OMX component
(recommended), or (2) write new user-space code on UIO, using the GPL driver only to learn register facts.
That the 7542 register interface is close to 7541 is ASSUMED: check product code and firmware version first.
Chips&Media vendor SDKs under unclear terms must not be used.

OMX side: keep the names `OMX.MARVELL.VIDEO.HW.CODA7542{DECODER,ENCODER}` (C65 in `OMXNodeInstance.cpp` passes
gralloc physical addresses for the `OMX.MARVELL.VIDEO.` prefix). Decode: H.264, MPEG-4, H.263, VC-1/WMV, MJPEG;
encode: H.264, MPEG-4, H.263; 720p30. Interfaces: Khronos OMX IL headers in `frameworks/native/include/media/openmax`,
`HardwareAPI.h`, `OMXPluginBase.h` (`createOMXPlugin`, loaded by `OMXMaster.cpp:47-67`).

### 5.3 Firmware
Yes, firmware is needed. It is embedded in `libcoda7542hal.so` as two data symbols, `bit_code` and
`bit_code_no_jpg_nv21`, 163,840 bytes each (PROVED elf). No redistribution grant is known: the first 400 of
532 KB of linux-firmware `WHENCE` list no CODA7 file; its `cnm/` entries seen are Wave5/6 only.
So **published images must not contain it**: ship a script that extracts it from the user's own stock
`system.img` by symbol name. Variant for golden: ASSUMED `bit_code_no_jpg_nv21`. Byte order / header expected
by the loader: unknown.

### 5.4 Without CODA (fallback)
AOSP 4.2 software H.264 decodes **Baseline only** (PROVED src `codecs/on2/h264dec/SoftAVC.cpp`): most Main/High
video would not play; 720p software encoding is not realistic on 2x Cortex-A9 (ASSUMED); much higher battery use.

## 6. Changes usable today (writer: config only)
1. Remove the 4 orphan libs and `etc/audio/*.txt` from `goldenve3g-vendor-blobs.mk`.
2. `media_codecs.xml`: delete the `OMX.SEC.*` entries (no component exists for them), every
   `OMX.MARVELL.AUDIO.*` entry and the non-`HW` `OMX.MARVELL.VIDEO.*` entries; add
   `OMX.google.h264.encoder`, `OMX.google.mpeg4.encoder`, `OMX.google.h263.encoder`. Today the Marvell audio
   codecs are picked before the Google ones (they are listed first), so this changes which decoder runs: test
   MP3, AAC, AMR, recording and the camcorder. Then remove the 5 dlopen-only video libs.
3. `audio_effects.conf`: remove `soundalive`, `mysound`, `dha`, `mrvl_pre_processing`, `VOIPTX`, `VOIPRX`; point
   bassboost/virtualizer/equalizer at `bundle` with the AOSP UUIDs (`8631f300-…`, `1d4033c0-…`, `ce772f20-…`,
   already in the file as comments). Then remove the 4 effect libs.

## 7. Effort, losses, unproven (all ASSUMED; person-time of a developer with the phone)
| Part | Effort | Main risk |
|---|---|---|
| Config-only drops | 1 day with tests | a codec behaving differently |
| Audio: media play/record | 1-2 weeks | routes untested by ear |
| Audio: calls, BT SCO, FM | 3-5 weeks | vcm protocol, order, gains; earpiece/mics were never tested even with the blobs |
| Camera: preview, stills / video, AF, flash | 2-3 / +2 weeks | buffer handling, sensor mode switching |
| Video (CODA) | 2-4 months, may fail | 7542 differences, firmware loading |

Audio losses: speaker boost, Samsung EQ and mic tuning, WMA/AC-3, call recording. Battery: audio about the same.

## 8. Questions only the phone can answer (all read-only; `adb shell`, eng build is root)
Do not paste `dmesg`/`getprop` wholesale: they contain the serial number.

```sh
# Q1 card and PCM layout
adb shell 'cat /proc/asound/cards /proc/asound/pcm; ls -l /dev/snd /proc/driver/ssp_master /proc/driver/gssp_master /proc/driver/pcm_mfp'
# Q2 formats in use (run while music plays, then while recording)
adb shell 'for f in /proc/asound/card0/pcm*/sub0/hw_params; do echo $f; cat $f; done'
# Q3 real register state per route: run during speaker, headphones, earpiece (call), each mic, FM
adb shell 'cat /sys/kernel/debug/asoc/emei-dkb-hifi/88pm80x-codec/codec_reg' > regs_ROUTE.txt
adb shell 'ls /sys/kernel/debug/regmap'     # then cat <pmic>/registers for 0x48, 0x61, 0x62
# Q4 during a real call (earpiece, speaker, headset, BT) and during a BT voice-dial: which PCMs are open
adb shell 'for f in /proc/asound/card0/pcm*/sub0/status; do echo $f; cat $f; done'
adb logcat -v time | grep -E 'Phone_voicecall|VCMAudio|ALSA-PHONE-CTL'    # device codes, gains, order
# Q5 voice socket
adb shell 'ls -l /tmp; cat /proc/net/unix | grep /tmp; ps | grep -E "vcm|mediaserver"'
# Q6 camera facts
adb shell dumpsys media.camera
adb shell 'ls -l /dev/video*; cat /sys/class/video4linux/video*/name'
adb shell 'dmesg | grep -E "camera: set_fmt|choose .*(Preview|jpeg|Capture)"'   # after preview, photo, video
# Q7 CODA maps and use (run during video playback)
adb shell 'cat /sys/class/uio/uio0/name; for m in /sys/class/uio/uio0/maps/map*; do echo $m; cat $m/size; done'
adb shell 'cat /sys/kernel/debug/ion/carveout_heap'
```
