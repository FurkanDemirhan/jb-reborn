/*
 * jbr [compat API 29]: libbinder_ndk.so is not part of the 4.2.2 platform (Chromium links it). Classes can be defined
 * (that is static setup); no binder object or parcel can be created, so every transaction fails like on a device
 * without the service. Signatures: Android 10 <android/binder_*.h>, opaque types as void*.
 */
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#include <unistd.h>

#define FAILED (-38)   /* STATUS_INVALID_OPERATION */

static char a_class, status_ok, status_failed;

void* AIBinder_Class_define(const char* descriptor, void* on_create, void* on_destroy, void* on_transact) {
    (void) descriptor; (void) on_create; (void) on_destroy; (void) on_transact;
    return &a_class;
}
void AIBinder_Class_setOnDump(void* clazz, void* on_dump) { (void) clazz; (void) on_dump; }

void* AIBinder_new(const void* clazz, void* args) { (void) clazz; (void) args; return NULL; }
bool AIBinder_associateClass(void* binder, const void* clazz) { (void) binder; (void) clazz; return false; }
void* AIBinder_getUserData(void* binder) { (void) binder; return NULL; }
void AIBinder_incStrong(void* binder) { (void) binder; }
void AIBinder_decStrong(void* binder) { (void) binder; }
bool AIBinder_isRemote(const void* binder) { (void) binder; return false; }
int32_t AIBinder_dump(void* binder, int fd, const char** args, uint32_t n) { (void) binder; (void) fd; (void) args; (void) n; return FAILED; }
pid_t AIBinder_getCallingPid(void) { return getpid(); }   /* Android's answer outside a transaction */
void* AIBinder_Weak_new(void* binder) { (void) binder; return NULL; }
void AIBinder_Weak_delete(void* weak) { (void) weak; }
void* AIBinder_Weak_promote(void* weak) { (void) weak; return NULL; }
void* AIBinder_fromJavaBinder(void* env, void* binder) { (void) env; (void) binder; return NULL; }
void* AIBinder_toJavaBinder(void* env, void* binder) { (void) env; (void) binder; return NULL; }

int32_t AIBinder_prepareTransaction(void* binder, void** in) {
    (void) binder;
    if (in != NULL) *in = NULL;
    return FAILED;
}
/* owns |in| whatever happens */
int32_t AIBinder_transact(void* binder, uint32_t code, void** in, void** out, uint32_t flags) {
    (void) binder; (void) code; (void) flags;
    if (in != NULL) *in = NULL;
    if (out != NULL) *out = NULL;
    return FAILED;
}

void AParcel_delete(void* parcel) { (void) parcel; }
int32_t AParcel_getDataPosition(const void* parcel) { (void) parcel; return 0; }
int32_t AParcel_setDataPosition(const void* parcel, int32_t position) { (void) parcel; (void) position; return FAILED; }
int32_t AParcel_readBool(const void* parcel, bool* v) { (void) parcel; (void) v; return FAILED; }
int32_t AParcel_readInt32(const void* parcel, int32_t* v) { (void) parcel; (void) v; return FAILED; }
int32_t AParcel_readInt64(const void* parcel, int64_t* v) { (void) parcel; (void) v; return FAILED; }
int32_t AParcel_readString(const void* parcel, void* data, void* allocator) { (void) parcel; (void) data; (void) allocator; return FAILED; }
int32_t AParcel_readStringArray(const void* parcel, void* data, void* allocator, void* element_allocator) {
    (void) parcel; (void) data; (void) allocator; (void) element_allocator; return FAILED;
}
int32_t AParcel_readParcelableArray(const void* parcel, void* data, void* allocator, void* element_reader) {
    (void) parcel; (void) data; (void) allocator; (void) element_reader; return FAILED;
}
int32_t AParcel_readParcelFileDescriptor(const void* parcel, int* fd) { (void) parcel; if (fd != NULL) *fd = -1; return FAILED; }
int32_t AParcel_readStrongBinder(const void* parcel, void** binder) { (void) parcel; if (binder != NULL) *binder = NULL; return FAILED; }
int32_t AParcel_readStatusHeader(const void* parcel, void** status) { (void) parcel; if (status != NULL) *status = NULL; return FAILED; }
int32_t AParcel_writeBool(void* parcel, bool v) { (void) parcel; (void) v; return FAILED; }
int32_t AParcel_writeInt32(void* parcel, int32_t v) { (void) parcel; (void) v; return FAILED; }
int32_t AParcel_writeInt64(void* parcel, int64_t v) { (void) parcel; (void) v; return FAILED; }
int32_t AParcel_writeString(void* parcel, const char* s, int32_t length) { (void) parcel; (void) s; (void) length; return FAILED; }
int32_t AParcel_writeParcelFileDescriptor(void* parcel, int fd) { (void) parcel; (void) fd; return FAILED; }
int32_t AParcel_writeStatusHeader(void* parcel, const void* status) { (void) parcel; (void) status; return FAILED; }

void* AStatus_newOk(void) { return &status_ok; }
void* AStatus_fromStatus(int32_t status) { return status == 0 ? &status_ok : &status_failed; }
bool AStatus_isOk(const void* status) { return status == &status_ok; }
void AStatus_delete(void* status) { (void) status; }
