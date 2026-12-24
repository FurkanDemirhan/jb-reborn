// Replaces ext4_utils/wipe.c in the recovery: that one asks for a SECURE erase first. This phone's eMMC (SanDisk SEM08G) has
// non-standard erase commands, and nothing else on the phone ever uses the secure ones. A plain discard is what Android does all day.
#include <linux/fs.h>
#include <stdio.h>
#include <sys/ioctl.h>

#include "ext4_utils.h"
#include "wipe.h"

#ifndef BLKDISCARD
#define BLKDISCARD _IO(0x12,119)
#endif

int wipe_block_device(int fd, s64 len)
{
    u64 range[2] = { 0, len };
    if (ioctl(fd, BLKDISCARD, &range) < 0) {
        printf("discard failed, formatting without it\n");
        return 1;
    }
    return 0;
}
