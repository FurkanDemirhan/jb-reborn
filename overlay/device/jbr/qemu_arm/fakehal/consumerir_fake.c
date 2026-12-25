/*
 * jbr [AC232]: simulator-only infrared transmitter (Android 4.4 interface). It records the last pattern in the property
 * debug.jbr.fake.ir as "carrier,length,total_us". Without persist.jbr.fakehal=1 it cannot be opened.
 */
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>

#include <cutils/properties.h>
#include <hardware/consumerir.h>
#include <hardware/hardware.h>

static const consumerir_freq_range_t sRanges[] = { { 36000, 40000 }, { 56000, 56000 } };

static int transmit(struct consumerir_device* dev, int carrier, const int pattern[], int length) {
    char value[PROPERTY_VALUE_MAX];
    int total = 0, i;
    for (i = 0; i < length; i++) total += pattern[i];
    snprintf(value, sizeof(value), "%d,%d,%d", carrier, length, total);
    property_set("debug.jbr.fake.ir", value);
    return 0;
}

static int get_num_carrier_freqs(struct consumerir_device* dev) {
    return 2;
}

static int get_carrier_freqs(struct consumerir_device* dev, size_t len, consumerir_freq_range_t* ranges) {
    size_t i;
    for (i = 0; i < len && i < 2; i++) ranges[i] = sRanges[i];
    return i;
}

static int close_device(struct hw_device_t* dev) {
    free(dev);
    return 0;
}

static int open_device(const struct hw_module_t* module, const char* id, struct hw_device_t** device) {
    char value[PROPERTY_VALUE_MAX];
    property_get("persist.jbr.fakehal", value, "0");
    if (value[0] != '1') return -ENODEV;
    consumerir_device_t* dev = calloc(1, sizeof(*dev));
    if (!dev) return -ENOMEM;
    dev->common.tag = HARDWARE_DEVICE_TAG;
    dev->common.module = (struct hw_module_t*) module;
    dev->common.close = close_device;
    dev->transmit = transmit;
    dev->get_num_carrier_freqs = get_num_carrier_freqs;
    dev->get_carrier_freqs = get_carrier_freqs;
    *device = &dev->common;
    return 0;
}

static struct hw_module_methods_t sMethods = { .open = open_device };

consumerir_module_t HAL_MODULE_INFO_SYM = {
    .common = {
        .tag = HARDWARE_MODULE_TAG,
        .version_major = 1,
        .id = CONSUMERIR_HARDWARE_MODULE_ID,
        .name = "JBR fake infrared",
        .author = "jbr",
        .methods = &sMethods,
    },
};
