#!/usr/bin/env python3
"""C70: Bluetooth turn-on hangs at "[BTU] starting" on the GT-I8200 (root cause found by the device agent, 2026-12-06 05:05).
4.2 bte_main_enable() runs bt_hc_if->preload() before GKI_create_task(btu_task). With the Marvell SD8787 the vendor FW_CFG step
finishes in <1 ms (mbt8xxx.ko already loaded the firmware), so preload_cb() sends TASK_MBOX_0_EVT_MASK to BTU_TASK *before* the
task exists; GKI_create_task() then sets OSWaitEvt[BTU_TASK] = 0 and btu_task waits forever (no HCI_RESET). Broadcom UART chips
hid the race (~500 ms .hcd download). Fix = AOSP 4.3 order (also what stock Samsung bplus.default.so does): create the BTU task
first, then init/power/preload the HCI library. Apply when no build runs; commit on jbr-dev in external/bluetooth/bluedroid."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
p = A + "external/bluetooth/bluedroid/main/bte_main.c"; s = open(p).read()
if "jbr [C70]" in s:
    print("already: bte_main.c")
else:
    create = """    GKI_create_task((TASKPTR)btu_task, BTU_TASK, BTE_BTU_TASK_STR,
                    (UINT16 *) ((UINT8 *)bte_btu_stack + BTE_BTU_STACK_SIZE),
                    sizeof(bte_btu_stack));

    GKI_run(0);
}"""
    assert s.count(create) == 1
    s = s.replace(create, """    GKI_run(0);
}""")
    old = """    lpm_enabled = FALSE;

    if (bt_hc_if)
    {
        int result = bt_hc_if->init(&hc_callbacks, local_addr);"""
    assert s.count(old) == 1
    s = s.replace(old, """    lpm_enabled = FALSE;

    /* jbr [C70]: create BTU before preload (AOSP 4.3 order). GKI_create_task() clears OSWaitEvt[BTU_TASK]; a fast preload_cb
       (Marvell SD8787 FW_CFG < 1 ms) would otherwise be wiped and btu_task would wait forever. */
    GKI_create_task((TASKPTR)btu_task, BTU_TASK, BTE_BTU_TASK_STR,
                    (UINT16 *) ((UINT8 *)bte_btu_stack + BTE_BTU_STACK_SIZE),
                    sizeof(bte_btu_stack));

    if (bt_hc_if)
    {
        int result = bt_hc_if->init(&hc_callbacks, local_addr);""")
    open(p, "w").write(s); print("patched: bte_main.c")
