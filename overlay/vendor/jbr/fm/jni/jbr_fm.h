/*
 * FM receiver HAL. A port ships jbr_fm.<board>.so and adds the JbrFm app.
 * All calls come from one thread. Frequencies are in kHz. Errors are < 0.
 */
#ifndef JBR_FM_H
#define JBR_FM_H

#include <stdint.h>
#include <hardware/hardware.h>

#define JBR_FM_HARDWARE_MODULE_ID "jbr_fm"

enum { JBR_FM_ROUTE_OFF = 0, JBR_FM_ROUTE_HEADSET = 1, JBR_FM_ROUTE_SPEAKER = 2 };
enum { JBR_FM_EVENT_RDS = 1, JBR_FM_EVENT_STEREO = 2 };

struct jbr_fm_event {
    int type;
    int stereo;        /* JBR_FM_EVENT_STEREO: 0 or 1 */
    uint16_t rds[4];   /* JBR_FM_EVENT_RDS: blocks A, B, C, D */
};

struct jbr_fm_device {
    struct hw_device_t common;
    /* Power the chip and set the band. Calling it again re-initialises the chip. */
    int (*power_up)(struct jbr_fm_device *dev, int low_khz, int high_khz, int step_khz);
    int (*power_down)(struct jbr_fm_device *dev);
    int (*tune)(struct jbr_fm_device *dev, int khz);
    /* Signal strength of the tuned channel, higher is stronger, chip units. */
    int (*signal)(struct jbr_fm_device *dev);
    /* Signal level that counts as a station for seek and scan, same units. */
    int seek_signal;
    /* volume is 0..255 */
    int (*set_audio)(struct jbr_fm_device *dev, int route, int volume);
    /* Never blocks: 1 = event returned, 0 = none, < 0 = the chip is gone. */
    int (*read_event)(struct jbr_fm_device *dev, struct jbr_fm_event *event);
};

#endif
