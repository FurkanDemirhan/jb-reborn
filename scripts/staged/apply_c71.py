#!/usr/bin/env python3
"""C71: Wi-Fi dies when Bluetooth turns off on the GT-I8200 (device agent, 2026-12-06 05:18).
MarvellWirelessDaemon tracks which radios are on; our wifi.c never told it about Wi-Fi (no WIFI_DRIVER_MODULE_PATH: it only set
wlan.driver.status), so on BT_DISABLE the daemon saw wifi_on=0 and ran `rfkill block all`, killing wlan0 until `rfkill unblock all`.
Stock libhardware_legacy wifi_load_driver/wifi_unload_driver call libMarvellWireless.so wifi_enable() (3 tries, wifi_uap_force_poweroff()
between) / wifi_disable() (device agent's disassembly); we do the same via dlopen, as device/samsung/goldenve3g/libbt/bt_vendor_mrvl.c does
for Bluetooth. MRVL_HARDWARE only. Apply when no build runs; commit on jbr-dev in hardware/libhardware_legacy."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
p = A + "hardware/libhardware_legacy/wifi/wifi.c"; s = open(p).read()
if "jbr [C71]" in s:
    print("already: wifi.c")
else:
    pairs = [
        ("""#include "cutils/log.h"
""", """#include "cutils/log.h"
#ifdef MRVL_HARDWARE
#include <dlfcn.h>
/* jbr [C71]: tell MarvellWirelessDaemon that Wi-Fi is on/off (stock libhardware_legacy does), otherwise its BT_DISABLE
   handling sees wifi_on=0 and runs "rfkill block all", killing wlan0. Same dlopen pattern as goldenve3g libbt. */
static int jbr_mrvl_call(const char *sym) {
    static void *h = NULL;
    int (*fn)(void);
    if (h == NULL) h = dlopen("/system/lib/libMarvellWireless.so", RTLD_NOW);
    if (h == NULL) { ALOGE("dlopen libMarvellWireless.so failed: %s", dlerror()); return -1; }
    fn = (int (*)(void)) dlsym(h, sym);
    if (fn == NULL) { ALOGE("libMarvellWireless.so: missing %s", sym); return -1; }
    return fn();
}
#endif
"""),
        ("""#else
    property_set(DRIVER_PROP_NAME, "ok");
    return 0;
#endif
}""", """#else
#ifdef MRVL_HARDWARE
    {   /* jbr [C71]: stock: up to 3 tries, forcing the uAP/Wi-Fi power off between them */
        int i, ret = -1;
        for (i = 0; i < 3 && ret != 0; i++) {
            ret = jbr_mrvl_call("wifi_enable");
            if (ret != 0) {
                ALOGW("wifi_enable attempt %d failed (ret=0x%x)", i + 1, ret);
                jbr_mrvl_call("wifi_uap_force_poweroff");
            }
        }
        if (ret != 0) {
            property_set(DRIVER_PROP_NAME, "failed");
            return -1;
        }
    }
#endif
    property_set(DRIVER_PROP_NAME, "ok");
    return 0;
#endif
}"""),
        ("""#else
    property_set(DRIVER_PROP_NAME, "unloaded");
    return 0;
#endif
}""", """#else
#ifdef MRVL_HARDWARE
    if (jbr_mrvl_call("wifi_disable") != 0) ALOGW("wifi_disable failed");   /* jbr [C71] */
#endif
    property_set(DRIVER_PROP_NAME, "unloaded");
    return 0;
#endif
}"""),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, (old[:60], s.count(old))
        s = s.replace(old, new)
    open(p, "w").write(s); print("patched: wifi.c")
