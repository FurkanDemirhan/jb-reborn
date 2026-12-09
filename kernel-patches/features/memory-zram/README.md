zram needs a device init.rc step (swapon /dev/block/zram0 after writing disksize). Measured benefit decided with the C79 memory overlay.
