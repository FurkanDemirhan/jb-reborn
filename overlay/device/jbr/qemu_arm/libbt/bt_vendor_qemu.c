/*
 * Copyright (C) 2026 The JB-Reborn Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/* libbt-vendor for QEMU only: HCI H4 on the second UART, served by tests/ble-virtual/virtual_bt.py */

#define LOG_TAG "bt_vendor_qemu"

#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <string.h>
#include <termios.h>
#include <unistd.h>
#include <utils/Log.h>

#include "bt_vendor_lib.h"

#define UART "/dev/ttyAMA1"
#define MSG_STACK_TO_HC_HCI_CMD 0x2000

typedef struct {
    uint16_t event;
    uint16_t len;
    uint16_t offset;
    uint16_t layer_specific;
} HC_BT_HDR;

static const bt_vendor_callbacks_t *cbacks;
static int fd = -1;

/* The three commands bt_vendor_mrvl.c sends at start (opcode LE, length, parameters): with them the guest's HCI start-up has
** the same order as the phone's, which virtual_bt.py compares. The virtual controller just accepts them. */
static const uint8_t sco_cmds[3][6] = { {0x1d, 0xfc, 1, 0x01}, {0x28, 0xfc, 3, 0x03, 0x00, 0x03}, {0x07, 0xfc, 1, 0x00} };
static int sco_step;

static void sco_send(void);

static void sco_cback(void *p_mem)
{
    cbacks->dealloc(p_mem);
    if (++sco_step < 3)
        sco_send();
    else
        cbacks->scocfg_cb(BT_VND_OP_RESULT_SUCCESS);
}

static void sco_send(void)
{
    const uint8_t *cmd = sco_cmds[sco_step];
    uint16_t len = 3 + cmd[2];
    HC_BT_HDR *p = (HC_BT_HDR *) cbacks->alloc(sizeof(HC_BT_HDR) + len);

    if (p) {
        p->event = MSG_STACK_TO_HC_HCI_CMD;
        p->len = len;
        p->offset = 0;
        p->layer_specific = 0;
        memcpy(p + 1, cmd, len);
        if (cbacks->xmit_cb(cmd[0] | (cmd[1] << 8), p, sco_cback))
            return;
        cbacks->dealloc(p);
    }
    cbacks->scocfg_cb(BT_VND_OP_RESULT_FAIL);
}

static int vnd_init(const bt_vendor_callbacks_t *p_cb, unsigned char *local_bdaddr)
{
    cbacks = p_cb;
    return 0;
}

static int open_uart(void)
{
    struct termios tio;

    fd = open(UART, O_RDWR | O_NOCTTY);
    if (fd < 0 || tcgetattr(fd, &tio) < 0) {
        ALOGE("open %s: %s", UART, strerror(errno));
        return -1;
    }
    cfmakeraw(&tio);
    tio.c_cflag |= CLOCAL | CREAD;
    tcsetattr(fd, TCSANOW, &tio);
    tcflush(fd, TCIOFLUSH);    /* events left over from before a Bluetooth off */
    return 0;
}

static int vnd_op(bt_vendor_opcode_t opcode, void *param)
{
    int i;

    switch (opcode) {
    case BT_VND_OP_POWER_CTRL:
        return 0;
    case BT_VND_OP_USERIAL_OPEN:
        if (open_uart() < 0)
            return -1;
        for (i = 0; i < CH_MAX; i++)
            (*(int (*)[CH_MAX]) param)[i] = fd;
        return 1;
    case BT_VND_OP_USERIAL_CLOSE:
        if (fd >= 0)
            close(fd);
        fd = -1;
        return 0;
    case BT_VND_OP_FW_CFG:
        cbacks->fwcfg_cb(BT_VND_OP_RESULT_SUCCESS);
        return 0;
    case BT_VND_OP_SCO_CFG:
        sco_step = 0;
        sco_send();
        return 0;
    case BT_VND_OP_GET_LPM_IDLE_TIMEOUT:
        *(uint32_t *) param = 0;
        return 0;
    case BT_VND_OP_LPM_SET_MODE:
        cbacks->lpm_cb(BT_VND_OP_RESULT_SUCCESS);
        return 0;
    default:
        return 0;
    }
}

static void vnd_cleanup(void)
{
    cbacks = NULL;
}

const bt_vendor_interface_t BLUETOOTH_VENDOR_LIB_INTERFACE = {
    sizeof(bt_vendor_interface_t),
    vnd_init,
    vnd_op,
    vnd_cleanup
};
