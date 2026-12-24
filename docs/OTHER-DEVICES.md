# Hardware features on other devices

For ports to devices with hardware the GT-I8200 lacks (D-030). Rule: on a device without the hardware, the feature reports absent
(`hasSystemFeature` false, `getSystemService` null, empty lists, or Android 10's "not supported" answer). Never declare a feature XML
for hardware that is not there.

State: the r12-3 work is in `artifacts/stage-m3`. It compiles with host javac only. **Not merged, not built with aidl, not run.**
No vendor service or HAL listed below exists in this tree, so none of these paths has ever carried real data.

## Client API present; a port adds the service

| Feature | Framework now provides | Device tree / HAL still adds |
|---|---|---|
| Wi-Fi Aware | All `android.net.wifi.aware` classes and binder interfaces. `WifiAwareManager` is returned once a `wifiaware` binder service exists | `IWifiAwareManager` service (Android 10 `frameworks/opt/net/wifi` aware code), NAN firmware/HAL, data-path networking in ConnectivityService, `android.hardware.wifi.aware` |
| Wi-Fi RTT | All `android.net.wifi.rtt` classes; `WifiRttManager` once a `wifirtt` service exists | `IWifiRttManager` service, 802.11mc firmware/HAL, `android.hardware.wifi.rtt`. 4.2 `ScanResult` has no information elements (preamble is guessed from channel width) |
| eSIM | `EuiccManager` (always returned; `isEnabled()` false until an `econtroller` binder exists), `DownloadableSubscription`, `EuiccInfo`, `IEuiccController` | `EuiccController` in telephony, an LPA app (`EuiccService`), RIL/APDU access, `android.hardware.telephony.euicc`. Card ids, carrier access rules and card-manager APIs are not ported |
| LTE broadcast (MBMS) | `MbmsDownloadSession`, `MbmsStreamingSession`, `MbmsGroupCallSession`, `android.telephony.mbms.*`, vendor AIDL | A **system** app implementing the vendor AIDL (`android.telephony.mbms.vendor`), modem support. No framework change. Without it: "no middleware" error |
| TV inputs | `android.media.tv`: contract URIs, ratings, tracks, `TvInputInfo`, `TvInputService`, `TvView`, `TvRecordingClient`; `TvInputManager` once a `tv_input` service exists | `TvInputManagerService`, a TV provider app, `android.software.live_tv`. Not ported: HDMI-CEC, `tv_input` HAL, DVB, content-rating system list. Input events are not forwarded to TV inputs (4.2 has no `InputEventSender`) |
| NFC host card emulation | `HostApduService`, `HostNfcFService`, `OffHostApduService`, `CardEmulation`, `NfcFCardEmulation`; `INfcAdapter` returns the card-emulation binders (the Nfc app returns null) | NFC controller, an HCE-capable Nfc app (AID routing, service XML parsing: `ApduServiceInfo`/`NfcFServiceInfo` are not ported, so the hidden `getServices` lists are gone), feature `android.hardware.nfc.hce` / `hcef` |
| NFC reader mode | `NfcAdapter.enableReaderMode` is still a no-op | Reader-mode call in `INfcAdapter` and the Nfc app |

## Camera (camera2 over HAL1, "LEGACY")

| Feature | Framework now provides | Still needed |
|---|---|---|
| Session/output configuration, executor capture, `prepare` | Implemented over the Surface-list session | - |
| FULL level, manual control, RAW, `DngCreator` | Not provided | camera HAL3, a camera2 service, the native DNG writer |
| Reprocessing, high-speed video, multi/logical camera, depth, OIS samples | API answers "unsupported"/empty as an Android 10 legacy device | HAL3 |
| Torch callbacks | `setTorchMode` rejects every id, no callbacks fire | Torch support in the camera service (devices with a flash LED too) |

## Other unusual hardware

| Feature | Today | A port adds |
|---|---|---|
| Two screens (e.g. early dual-screen phones) | 4.2 already supports one second display: `DisplayManager`, `Presentation`; it mirrors the main screen when no app uses it | Report the second panel from hwcomposer as `HWC_DISPLAY_EXTERNAL`; mark its touch controller external (`device.internal = 0` in its `.idc`) so touches map to it. It will show as "HDMI" and be secure-capable only if the HWC says so. **Not provided:** launching a normal activity on the second screen, one activity spanning both, more than two displays (needs multi-display window management) |
| Foldable, display cutout, rotation button | No support; cutout API says none | New window-manager work |
| Stylus | `MotionEvent.TOOL_TYPE_STYLUS` and hover exist | Input driver + `.idc` |
| Infrared transmitter | `ConsumerIrManager` is an unregistered stub | `ConsumerIrService`, its JNI and a `consumerir` HAL |
| Ambient light sensor | 4.2 auto brightness | Sensor HAL, `config_automatic_brightness_available` and lux/backlight arrays |
| Step, batched or other new sensors | 4.2 sensor types only | Newer sensors HAL and `SensorService` work |
| Fingerprint, face, biometrics | Classes exist and answer "no hardware" | Biometric service, HAL, lock screen integration |
| TEE keystore | keystore loads a `keymaster` HAL if present | `keymaster.<board>.so`. No key attestation, StrongBox or Protected Confirmation |
| Bluetooth LE, stylus over BLE, hearing aids, BT5, LDAC/aptX | Not provided (Bluedroid built without GATT) | Newer Bluetooth stack |
| DRM (`MediaDrm`, API 18) | Stub: no scheme supported. Its constructor still succeeds (D-028) | Native IDrm stack (`libmediadrm`, JNI) and DRM HAL plugins |
| Modem: multi-SIM, HD voice, 5G | Not provided | RIL and telephony framework work |
| GLES 3.x, Vulkan, HDR, wide colour, 4K | Not provided (GLES3 translation is planned, D-018) | GPU/display drivers plus framework and codec work |
| Thermal status, VR, sustained performance | Not provided | HAL plus services |
| 64-bit CPU | 32-bit build only | A 64-bit platform port, far beyond a device tree |
| WPA3, file-based encryption, Adiantum, A/B updates, verified boot, Treble, PSI lmkd | Not provided | Kernel, firmware, supplicant and partition work per device |
