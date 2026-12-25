/*
 * jbr [AC232]: simulator-only sensor hub with the Android 4.4 interface (batch, flush): light, step detector, step counter
 * (two steps a second) and significant motion (fires one second after it is enabled). The light level is the property
 * debug.jbr.fake.lux (default 100). Without persist.jbr.fakehal=1 it lists no sensor.
 */
#define LOG_TAG "jbr-fake-sensors"

#include <errno.h>
#include <pthread.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

#include <cutils/log.h>
#include <cutils/properties.h>
#include <hardware/sensors.h>

#define COUNT 4
#define FIFO 100
#define STEP_NS 500000000LL

#define SENSOR(n, h, t, max, delay, fifo) { .name = "JBR fake " n, .vendor = "jbr", .version = 1, .handle = h, \
        .type = t, .maxRange = max, .resolution = 1.0f, .power = 0.1f, .minDelay = delay, \
        .reserved = { 0, (void*) fifo } }   /* fifoReservedEventCount, fifoMaxEventCount on 32 bit */

static const struct sensor_t sSensors[COUNT] = {
    SENSOR("light", 1, SENSOR_TYPE_LIGHT, 30000.0f, 0, 0),
    SENSOR("step detector", 2, SENSOR_TYPE_STEP_DETECTOR, 1.0f, 0, FIFO),
    SENSOR("step counter", 3, SENSOR_TYPE_STEP_COUNTER, 1000000.0f, 0, FIFO),
    SENSOR("significant motion", 4, SENSOR_TYPE_SIGNIFICANT_MOTION, 1.0f, -1, 0),
};

struct channel {
    int enabled;
    int flushes;
    int count;                      /* queued events */
    int lux;                        /* last reported, -1 = none */
    int64_t next;                   /* next step or motion */
    int64_t timeout;                /* longest report delay */
    sensors_event_t fifo[FIFO];
};

static struct channel sChannels[COUNT];
static pthread_mutex_t sLock = PTHREAD_MUTEX_INITIALIZER;
static int64_t sStart;

static int fake_on(void) {
    char value[PROPERTY_VALUE_MAX];
    property_get("persist.jbr.fakehal", value, "0");
    return value[0] == '1';
}

static int64_t now_ns(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return t.tv_sec * 1000000000LL + t.tv_nsec;
}

static void push(struct channel* c, int index, float value, int64_t now) {
    sensors_event_t* e;
    if (c->count == FIFO) {         /* a full FIFO drops the oldest, as hardware does */
        memmove(c->fifo, c->fifo + 1, (FIFO - 1) * sizeof(c->fifo[0]));
        c->count--;
    }
    e = &c->fifo[c->count++];
    memset(e, 0, sizeof(*e));
    e->version = sizeof(*e);
    e->sensor = sSensors[index].handle;
    e->type = sSensors[index].type;
    e->timestamp = now;
    if (e->type == SENSOR_TYPE_STEP_COUNTER) e->step_counter = (now - sStart) / STEP_NS;
    else e->data[0] = value;
}

static int poll_events(struct sensors_poll_device_t* dev, sensors_event_t* data, int count) {
    for (;;) {
        int n = 0, i;
        char value[PROPERTY_VALUE_MAX];
        property_get("debug.jbr.fake.lux", value, "100");
        int lux = atoi(value);
        pthread_mutex_lock(&sLock);
        int64_t now = now_ns();
        for (i = 0; i < COUNT && n < count; i++) {
            struct channel* c = &sChannels[i];
            int type = sSensors[i].type;
            if (c->enabled) {
                if (type == SENSOR_TYPE_LIGHT) {
                    if (lux != c->lux) push(c, i, c->lux = lux, now);
                } else if (now >= c->next) {
                    push(c, i, 1.0f, now);
                    c->next = now + STEP_NS;
                    if (type == SENSOR_TYPE_SIGNIFICANT_MOTION) c->enabled = 0;
                }
            }
            if (c->count && (c->flushes || c->count == FIFO || now - c->fifo[0].timestamp >= c->timeout)) {
                int out = c->count < count - n ? c->count : count - n;
                memcpy(data + n, c->fifo, out * sizeof(*data));
                n += out;
                c->count -= out;
                memmove(c->fifo, c->fifo + out, c->count * sizeof(c->fifo[0]));
            }
            while (c->flushes && !c->count && n < count) {
                sensors_event_t* e = &data[n++];
                memset(e, 0, sizeof(*e));
                e->version = META_DATA_VERSION;
                e->type = SENSOR_TYPE_META_DATA;
                e->meta_data.what = META_DATA_FLUSH_COMPLETE;
                e->meta_data.sensor = sSensors[i].handle;
                c->flushes--;
            }
        }
        pthread_mutex_unlock(&sLock);
        if (n) return n;
        usleep(50000);
    }
}

static int activate(struct sensors_poll_device_t* dev, int handle, int enabled) {
    if (handle < 1 || handle > COUNT) return -EINVAL;
    struct channel* c = &sChannels[handle - 1];
    pthread_mutex_lock(&sLock);
    if (!enabled || !c->enabled) {
        c->lux = -1;
        c->count = 0;
        c->flushes = 0;
        c->timeout = 0;
        c->next = now_ns() + (handle == 4 ? 2 * STEP_NS : STEP_NS);
    }
    c->enabled = enabled != 0;
    pthread_mutex_unlock(&sLock);
    return 0;
}

static int batch(struct sensors_poll_device_1* dev, int handle, int flags, int64_t period, int64_t timeout) {
    if (handle < 1 || handle > COUNT) return -EINVAL;
    pthread_mutex_lock(&sLock);
    sChannels[handle - 1].timeout = timeout;
    pthread_mutex_unlock(&sLock);
    return 0;
}

static int set_delay(struct sensors_poll_device_t* dev, int handle, int64_t ns) {
    return 0;
}

static int flush(struct sensors_poll_device_1* dev, int handle) {
    if (handle < 1 || handle > COUNT || !sChannels[handle - 1].enabled) return -EINVAL;
    pthread_mutex_lock(&sLock);
    sChannels[handle - 1].flushes++;
    pthread_mutex_unlock(&sLock);
    return 0;
}

static int close_device(struct hw_device_t* dev) {
    free(dev);
    return 0;
}

static int open_device(const struct hw_module_t* module, const char* id, struct hw_device_t** device) {
    sensors_poll_device_1_t* dev = calloc(1, sizeof(*dev));
    if (!dev) return -ENOMEM;
    sStart = now_ns();
    dev->common.tag = HARDWARE_DEVICE_TAG;
    dev->common.version = SENSORS_DEVICE_API_VERSION_1_1;
    dev->common.module = (struct hw_module_t*) module;
    dev->common.close = close_device;
    dev->activate = activate;
    dev->setDelay = set_delay;
    dev->poll = poll_events;
    dev->batch = batch;
    dev->flush = flush;
    *device = &dev->common;
    return 0;
}

static int get_list(struct sensors_module_t* module, struct sensor_t const** list) {
    *list = sSensors;
    return fake_on() ? COUNT : 0;
}

static struct hw_module_methods_t sMethods = { .open = open_device };

struct sensors_module_t HAL_MODULE_INFO_SYM = {
    .common = {
        .tag = HARDWARE_MODULE_TAG,
        .version_major = 1,
        .id = SENSORS_HARDWARE_MODULE_ID,
        .name = "JBR fake sensors",
        .author = "jbr",
        .methods = &sMethods,
    },
    .get_sensors_list = get_list,
};
