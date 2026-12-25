/*
 * jbr [AC233]: fake fingerprint HAL 2.1 for the simulator. Never in a phone image.
 * While enrolling or authenticating it watches the property debug.jbr.fp; every change of the value is one event:
 *   f<n>  finger n touches the sensor     u  a finger nobody enrolled
 *   p     partial touch                   d  dirty sensor      e  the sensor fails
 * Anything after a dot is ignored, so "f1.2" is finger 1 again:  setprop debug.jbr.fp f1; setprop debug.jbr.fp f1.2
 */
#define LOG_TAG "FakeFingerprint"

#include <errno.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

#include <cutils/log.h>
#include <cutils/properties.h>
#include <hardware/hardware.h>
#include <hardware/fingerprint.h>

#define SAMPLES 4
#define MAX_TEMPLATES 16

static struct {
    fingerprint_device_t device;
    pthread_t thread;
    int running;
    volatile int stop;
    int enrolling;
    uint32_t gid, timeout;
    char path[256];
    uint32_t ids[MAX_TEMPLATES];
    int count;
    char last[PROPERTY_VALUE_MAX];
} fp;

static void save(void) {
    FILE* file = fopen(fp.path, "w");
    int i;
    if (file == NULL) return;
    for (i = 0; i < fp.count; i++) fprintf(file, "%u\n", fp.ids[i]);
    fclose(file);
}

static void load(void) {
    FILE* file = fopen(fp.path, "r");
    fp.count = 0;
    if (file == NULL) return;
    while (fp.count < MAX_TEMPLATES && fscanf(file, "%u", &fp.ids[fp.count]) == 1) fp.count++;
    fclose(file);
}

static int find(uint32_t fid) {
    int i;
    for (i = 0; i < fp.count; i++) {
        if (fp.ids[i] == fid) return i;
    }
    return -1;
}

static void send(fingerprint_msg_t* msg) {
    if (fp.device.notify != NULL) fp.device.notify(msg);
}

static void send_error(fingerprint_error_t error) {
    fingerprint_msg_t msg;
    memset(&msg, 0, sizeof(msg));
    msg.type = FINGERPRINT_ERROR;
    msg.data.error = error;
    send(&msg);
}

static void send_acquired(fingerprint_acquired_info_t info) {
    fingerprint_msg_t msg;
    memset(&msg, 0, sizeof(msg));
    msg.type = FINGERPRINT_ACQUIRED;
    msg.data.acquired.acquired_info = info;
    send(&msg);
}

static void* run(void* arg) {
    int remaining = SAMPLES;
    uint32_t candidate = 0;
    uint32_t idle_ms = 0;
    while (!fp.stop) {
        char value[PROPERTY_VALUE_MAX];
        fingerprint_msg_t msg;
        uint32_t finger;
        usleep(100 * 1000);
        property_get("debug.jbr.fp", value, "");
        if (strcmp(value, fp.last) == 0) {
            idle_ms += 100;
            if (fp.enrolling && fp.timeout != 0 && idle_ms >= fp.timeout * 1000) {
                send_error(FINGERPRINT_ERROR_TIMEOUT);
                break;
            }
            continue;
        }
        strcpy(fp.last, value);
        idle_ms = 0;
        if (value[0] == 'e') {
            send_error(FINGERPRINT_ERROR_HW_UNAVAILABLE);
            break;
        }
        if (value[0] == 'd' || value[0] == 'p') {
            send_acquired(value[0] == 'd' ? FINGERPRINT_ACQUIRED_IMAGER_DIRTY : FINGERPRINT_ACQUIRED_PARTIAL);
            continue;
        }
        if (value[0] != 'f' && value[0] != 'u') continue;
        finger = value[0] == 'f' ? (uint32_t) atoi(value + 1) : 0;
        send_acquired(FINGERPRINT_ACQUIRED_GOOD);
        memset(&msg, 0, sizeof(msg));
        if (!fp.enrolling) {
            msg.type = FINGERPRINT_AUTHENTICATED;
            msg.data.authenticated.finger.gid = fp.gid;
            msg.data.authenticated.finger.fid = finger != 0 && find(finger) >= 0 ? finger : 0;
            send(&msg);
            continue;
        }
        /* enrolment: all samples from one finger that is not known yet */
        if (finger == 0 || find(finger) >= 0 || (candidate != 0 && finger != candidate)) {
            send_acquired(FINGERPRINT_ACQUIRED_INSUFFICIENT);
            continue;
        }
        candidate = finger;
        remaining--;
        if (remaining == 0) {
            if (fp.count == MAX_TEMPLATES) {
                send_error(FINGERPRINT_ERROR_NO_SPACE);
                break;
            }
            fp.ids[fp.count++] = candidate;
            save();
        }
        msg.type = FINGERPRINT_TEMPLATE_ENROLLING;
        msg.data.enroll.finger.gid = fp.gid;
        msg.data.enroll.finger.fid = candidate;
        msg.data.enroll.samples_remaining = remaining;
        send(&msg);
        if (remaining == 0) break;
    }
    return NULL;
}

static int fake_cancel(struct fingerprint_device* dev) {
    if (!fp.running) return 0;
    fp.stop = 1;
    pthread_join(fp.thread, NULL);
    fp.running = 0;
    send_error(FINGERPRINT_ERROR_CANCELED);
    return 0;
}

static int start(int enrolling) {
    fake_cancel(&fp.device);
    fp.enrolling = enrolling;
    fp.stop = 0;
    property_get("debug.jbr.fp", fp.last, "");   /* only what changes from now on */
    if (pthread_create(&fp.thread, NULL, run, NULL) != 0) return -EAGAIN;
    fp.running = 1;
    return 0;
}

static int fake_set_notify(struct fingerprint_device* dev, fingerprint_notify_t notify) {
    dev->notify = notify;
    return 0;
}

static uint64_t fake_pre_enroll(struct fingerprint_device* dev) {
    return 1;
}

static int fake_enroll(struct fingerprint_device* dev, const hw_auth_token_t* hat, uint32_t gid, uint32_t timeout_sec) {
    if (hat == NULL || hat->challenge != 1 || gid != fp.gid) return -EINVAL;
    fp.timeout = timeout_sec;
    return start(1);
}

static int fake_post_enroll(struct fingerprint_device* dev) {
    return 0;
}

static uint64_t fake_get_authenticator_id(struct fingerprint_device* dev) {
    return 1;
}

static int fake_enumerate(struct fingerprint_device* dev) {
    return -ENOSYS;   /* not used by the framework */
}

static int fake_remove(struct fingerprint_device* dev, uint32_t gid, uint32_t fid) {
    fingerprint_msg_t msg;
    int i = find(fid);
    if (gid != fp.gid || i < 0) return -ENOENT;
    fp.ids[i] = fp.ids[--fp.count];
    save();
    memset(&msg, 0, sizeof(msg));
    msg.type = FINGERPRINT_TEMPLATE_REMOVED;
    msg.data.removed.finger.gid = gid;
    msg.data.removed.finger.fid = fid;
    send(&msg);
    return 0;
}

static int fake_set_active_group(struct fingerprint_device* dev, uint32_t gid, const char* store_path) {
    fake_cancel(dev);
    fp.gid = gid;
    snprintf(fp.path, sizeof(fp.path), "%s/fake.db", store_path);
    load();
    return 0;
}

static int fake_authenticate(struct fingerprint_device* dev, uint64_t operation_id, uint32_t gid) {
    if (gid != fp.gid) return -EINVAL;
    return start(0);
}

static int fake_close(hw_device_t* dev) {
    fake_cancel(&fp.device);
    return 0;
}

static int fake_open(const hw_module_t* module, const char* id, hw_device_t** device) {
    /* one static device */
    fp.device.common.tag = HARDWARE_DEVICE_TAG;
    fp.device.common.version = FINGERPRINT_MODULE_API_VERSION_2_1;
    fp.device.common.module = (hw_module_t*) module;
    fp.device.common.close = fake_close;
    fp.device.set_notify = fake_set_notify;
    fp.device.pre_enroll = fake_pre_enroll;
    fp.device.enroll = fake_enroll;
    fp.device.post_enroll = fake_post_enroll;
    fp.device.get_authenticator_id = fake_get_authenticator_id;
    fp.device.cancel = fake_cancel;
    fp.device.enumerate = fake_enumerate;
    fp.device.remove = fake_remove;
    fp.device.set_active_group = fake_set_active_group;
    fp.device.authenticate = fake_authenticate;
    *device = &fp.device.common;
    ALOGW("fake fingerprint sensor open");
    return 0;
}

static struct hw_module_methods_t fake_methods = {
    .open = fake_open,
};

fingerprint_module_t HAL_MODULE_INFO_SYM = {
    .common = {
        .tag = HARDWARE_MODULE_TAG,
        .module_api_version = FINGERPRINT_MODULE_API_VERSION_2_1,
        .hal_api_version = HARDWARE_HAL_API_VERSION,
        .id = FINGERPRINT_HARDWARE_MODULE_ID,
        .name = "JB-Reborn fake fingerprint HAL",
        .author = "jbr",
        .methods = &fake_methods,
    },
};
