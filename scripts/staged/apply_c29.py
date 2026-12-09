#!/usr/bin/env python3
"""C29 (harness only, staged): make the QEMU NIC a network ConnectivityService knows (TYPE_ETHERNET via 4.2's EthernetDataTracker +
dhcpcd_eth0, served by QEMU slirp's DHCP), so getActiveNetworkInfo()/getActiveNetwork() are non-null and apps stop reporting
"no internet" (LibreTube on ac3v). Edits overlay/device/jbr/qemu_arm only (device config, not the ROM)."""
import os
D = "/Volumes/Android-Source/overlay/device/jbr/qemu_arm/"
os.makedirs(D + "overlay/frameworks/base/core/res/res/values", exist_ok=True)
open(D + "overlay/frameworks/base/core/res/res/values/config.xml", "w").write('''<?xml version="1.0" encoding="utf-8"?>
<!-- jbr QEMU harness (C29): the virtio NIC is TYPE_ETHERNET (9), driven by EthernetDataTracker + dhcpcd_eth0. -->
<resources>
    <string-array translatable="false" name="networkAttributes">
        <item>"wifi,1,1,1,-1,true"</item>
        <item>"mobile,0,0,0,-1,true"</item>
        <item>"eth,9,9,2,-1,true"</item>
    </string-array>
    <string-array translatable="false" name="radioAttributes">
        <item>"1,1"</item>
        <item>"0,1"</item>
        <item>"9,1"</item>
    </string-array>
</resources>
''')
mk = D + "jbr_qemu_arm.mk"; s = open(mk).read()
if "DEVICE_PACKAGE_OVERLAYS" not in s:
    s += "\n# C29 harness: ethernet as a ConnectivityService network (overlay/frameworks/base/core/res/res/values/config.xml)\nDEVICE_PACKAGE_OVERLAYS += device/jbr/qemu_arm/overlay\n"
    open(mk, "w").write(s)
rc = D + "init.jbrqemu.rc"; s = open(rc).read()
if "dhcpcd_eth0" not in s:
    s += '''
# C29 harness: DHCP for EthernetDataTracker (QEMU slirp answers with 10.0.2.15, same as jbrnet's static setup)
service dhcpcd_eth0 /system/bin/dhcpcd -ABKL
    class main
    disabled
    oneshot

service iprenew_eth0 /system/bin/dhcpcd -n
    class main
    disabled
    oneshot
'''
    open(rc, "w").write(s)
print("C29 applied (rebuild needed: framework-res overlay + ramdisk)")
