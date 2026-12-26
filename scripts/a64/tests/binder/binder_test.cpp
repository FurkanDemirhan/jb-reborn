// jbr D-042: libbinder on either protocol, between two processes. Run as root (servicemanager lets root register):
//   binder_test              functional test, prints "BINDER PASS protocol N" or the failed checks
//   binder_test bench [N]    round trips per second: empty, 32 bytes, with a binder object, with a file descriptor
// Build: Android.mk next to this file (module binder_test).
#include <binder/Binder.h>
#include <binder/IPCThreadState.h>
#include <binder/IServiceManager.h>
#include <binder/Parcel.h>
#include <binder/ProcessState.h>
#include <utils/String8.h>
#include <linux/binder.h>
#include <sys/ioctl.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <fcntl.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

using namespace android;

enum { T_ECHO = IBinder::FIRST_CALL_TRANSACTION, T_CALLBACK, T_GIVE_BACK, T_GIVE_NEW, T_PIPE, T_APPEND, T_FAIL, T_ONEWAY, T_COUNT, T_LINK, T_NOP };

static int gFailed;
#define CHECK(c) do { if (!(c)) { printf("FAIL line %d: %s\n", __LINE__, #c); gFailed++; } } while (0)

class Leaf : public BBinder {
public:
    int value;
    Leaf(int v) : value(v) {}
    virtual status_t onTransact(uint32_t code, const Parcel& data, Parcel* reply, uint32_t flags) {
        if (code != T_ECHO) return BBinder::onTransact(code, data, reply, flags);
        reply->writeInt32(value + data.readInt32());
        return NO_ERROR;
    }
};

class Death : public IBinder::DeathRecipient {
public:
    volatile bool died;
    Death() : died(false) {}
    virtual void binderDied(const wp<IBinder>&) { died = true; }
};

class Server : public BBinder {
    sp<IBinder> mHeld;
    int mOneway;
public:
    Server() : mOneway(0) {}
    virtual status_t onTransact(uint32_t code, const Parcel& data, Parcel* reply, uint32_t flags) {
        switch (code) {
        case T_ECHO:
            reply->write(data.data(), data.dataSize());
            return NO_ERROR;
        case T_CALLBACK: {   // a nested call into the client while it waits for us
            const int before = data.readInt32();
            sp<IBinder> cb = data.readStrongBinder();
            const int after = data.readInt32();
            Parcel d, r;
            d.writeInt32(after);
            const status_t err = cb != NULL ? cb->transact(T_ECHO, d, &r) : BAD_VALUE;
            reply->writeInt32(err);
            reply->writeInt32(before);
            reply->writeInt32(r.readInt32());
            return NO_ERROR;
        }
        case T_GIVE_BACK:    // the client's own object returns to it
            reply->writeStrongBinder(data.readStrongBinder());
            reply->writeInt32(data.readInt32());
            return NO_ERROR;
        case T_GIVE_NEW:     // an object of ours, plus a null one, between plain data
            reply->writeInt32(11);
            reply->writeStrongBinder(new Leaf(1000));
            reply->writeStrongBinder(NULL);
            reply->writeString16(String16("tail"));
            return NO_ERROR;
        case T_PIPE: {       // a descriptor in, a descriptor out
            const int in = data.readFileDescriptor();
            const int32_t tag = data.readInt32();
            if (write(in, "from server", 11) != 11) return BAD_VALUE;
            int p[2];
            if (pipe(p) != 0 || write(p[1], &tag, 4) != 4) return BAD_VALUE;
            close(p[1]);
            reply->writeFileDescriptor(p[0], true);
            reply->writeInt32(tag);
            return NO_ERROR;
        }
        case T_APPEND: {     // Parcel::appendFrom with objects and descriptors inside (what Bundle does)
            const size_t pos = data.dataPosition();
            Parcel copy;
            if (copy.appendFrom(&data, pos, data.dataSize() - pos) != NO_ERROR) return BAD_VALUE;
            copy.setDataPosition(0);
            sp<IBinder> b = copy.readStrongBinder();
            const int fd = copy.readFileDescriptor();
            const int32_t n = copy.readInt32();
            char c = 0;
            const bool got = read(fd, &c, 1) == 1;
            Parcel d, r;
            d.writeInt32(n);
            if (b == NULL || !got || b->transact(T_ECHO, d, &r) != NO_ERROR) return BAD_VALUE;
            reply->writeInt32(r.readInt32());
            reply->writeInt32(c);
            copy.freeData();   // not setDataSize(0): 4.2.2 frees the offsets array twice then (with or without this patch)
            return NO_ERROR;
        }
        case T_FAIL:
            return PERMISSION_DENIED;
        case T_ONEWAY:
            mOneway += data.readInt32();
            return NO_ERROR;
        case T_COUNT:
            reply->writeInt32(mOneway);
            return NO_ERROR;
        case T_LINK:         // remember a client object; the client dies later
            mHeld = data.readStrongBinder();
            return NO_ERROR;
        case T_NOP:
            return NO_ERROR;
        }
        return BBinder::onTransact(code, data, reply, flags);
    }
};

static sp<IBinder> lookup() {
    sp<IServiceManager> sm = defaultServiceManager();
    for (int i = 0; i < 100; i++) {
        sp<IBinder> b = sm->checkService(String16("jbr.bindertest"));
        if (b != NULL) return b;
        usleep(100000);
    }
    return NULL;
}

static void test(const sp<IBinder>& s) {
    { // data, from empty to large, unchanged both ways
        const size_t sizes[] = { 4, 32, 4096, 200000 };
        for (size_t k = 0; k < 4; k++) {
            Parcel d, r;
            for (size_t i = 0; i < sizes[k] / 4; i++) d.writeInt32(i * 7 + k);
            CHECK(s->transact(T_ECHO, d, &r) == NO_ERROR);
            CHECK(r.dataSize() == sizes[k] && memcmp(r.data(), d.data(), sizes[k]) == 0);
        }
    }
    for (int i = 0; i < 200; i++) { // nested callback; positions around the object stay right
        Parcel d, r;
        d.writeInt32(i);
        d.writeStrongBinder(new Leaf(500));
        d.writeInt32(3);
        CHECK(s->transact(T_CALLBACK, d, &r) == NO_ERROR);
        CHECK(r.readInt32() == NO_ERROR && r.readInt32() == i && r.readInt32() == 503);
    }
    { // our object comes back as itself
        sp<IBinder> mine = new Leaf(7);
        Parcel d, r;
        d.writeStrongBinder(mine);
        d.writeInt32(42);
        CHECK(s->transact(T_GIVE_BACK, d, &r) == NO_ERROR);
        CHECK(r.readStrongBinder() == mine && r.readInt32() == 42);
    }
    { // their object is a proxy that works; a null object is null; data after objects is readable
        Parcel d, r;
        CHECK(s->transact(T_GIVE_NEW, d, &r) == NO_ERROR);
        CHECK(r.readInt32() == 11);
        sp<IBinder> leaf = r.readStrongBinder();
        CHECK(leaf != NULL && leaf->remoteBinder() != NULL);
        CHECK(r.readStrongBinder() == NULL);
        CHECK(r.readString16() == String16("tail"));
        CHECK(r.objectsCount() == 1);   // the null object is not in the offsets array
        Parcel d2, r2;
        d2.writeInt32(5);
        CHECK(leaf != NULL && leaf->transact(T_ECHO, d2, &r2) == NO_ERROR && r2.readInt32() == 1005);
        // Parcel::setDataCapacity on a received parcel copies data and offsets (continueWrite with an owner)
        const size_t n = r.dataSize();
        CHECK(r.setDataCapacity(n + 64) == NO_ERROR);
        r.setDataPosition(4);
        CHECK(r.readStrongBinder() == leaf);
    }
    for (int i = 0; i < 100; i++) { // descriptors both ways
        int p[2];
        CHECK(pipe(p) == 0);
        Parcel d, r;
        d.writeFileDescriptor(p[1]);
        d.writeInt32(i);
        CHECK(s->transact(T_PIPE, d, &r) == NO_ERROR);
        const int fd = r.readFileDescriptor();
        CHECK(r.readInt32() == i);
        char buf[16]; int v = -1;
        CHECK(read(p[0], buf, sizeof(buf)) == 11 && memcmp(buf, "from server", 11) == 0);
        CHECK(fd >= 0 && read(fd, &v, 4) == 4 && v == i);
        close(p[0]); close(p[1]);
    }
    for (int i = 0; i < 100; i++) { // appendFrom
        int p[2];
        CHECK(pipe(p) == 0 && write(p[1], "Z", 1) == 1);
        Parcel d, r;
        d.writeStrongBinder(new Leaf(20));
        d.writeFileDescriptor(p[0]);
        d.writeInt32(2);
        CHECK(s->transact(T_APPEND, d, &r) == NO_ERROR);
        CHECK(r.readInt32() == 22 && r.readInt32() == 'Z');
        close(p[0]); close(p[1]);
    }
    { // weak references: our own object round trip inside one parcel
        sp<IBinder> mine = new Leaf(1);
        Parcel d;
        d.writeWeakBinder(mine);
        d.writeWeakBinder(s);
        d.setDataPosition(0);
        CHECK(d.readWeakBinder().promote() == mine);
        CHECK(d.readWeakBinder().promote() == s);
    }
    { // an error status comes back as the transaction's result
        Parcel d, r;
        CHECK(s->transact(T_FAIL, d, &r) == PERMISSION_DENIED);
    }
    { // one-way calls
        for (int i = 0; i < 50; i++) {
            Parcel d;
            d.writeInt32(2);
            CHECK(s->transact(T_ONEWAY, d, NULL, IBinder::FLAG_ONEWAY) == NO_ERROR);
        }
        int n = 0;   // one-way calls are not ordered against this one: ask until they have arrived
        for (int i = 0; i < 100 && n != 100; i++, usleep(10000)) {
            Parcel d, r;
            CHECK(s->transact(T_COUNT, d, &r) == NO_ERROR);
            n = r.readInt32();
        }
        CHECK(n == 100);
    }
    { // death notification: a child registers a service of its own and exits
        const pid_t pid = fork();
        if (pid == 0) {
            execl("/proc/self/exe", "binder_test", "mortal", (char*)NULL);
            _exit(127);
        }
        sp<IServiceManager> sm = defaultServiceManager();
        sp<IBinder> m;
        for (int i = 0; i < 100 && m == NULL; i++) { usleep(100000); m = sm->checkService(String16("jbr.mortal")); }
        CHECK(m != NULL);
        if (m != NULL) {
            sp<Death> d1 = new Death(), d2 = new Death();
            CHECK(m->linkToDeath(d1) == NO_ERROR);
            CHECK(m->linkToDeath(d2) == NO_ERROR);
            CHECK(m->unlinkToDeath(d2) == NO_ERROR);
            kill(pid, SIGKILL);
            for (int i = 0; i < 100 && !d1->died; i++) usleep(50000);
            CHECK(d1->died && !d2->died);
        }
        waitpid(pid, NULL, 0);
    }
    { // servicemanager's own list
        Vector<String16> l = defaultServiceManager()->listServices();
        bool found = false;
        for (size_t i = 0; i < l.size(); i++) if (l[i] == String16("jbr.bindertest")) found = true;
        CHECK(found);
    }
}

static double now() {
    timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return t.tv_sec + t.tv_nsec * 1e-9;
}

static void bench(const sp<IBinder>& s, int n) {
    char line[512];   // which library is measured (LD_LIBRARY_PATH)
    FILE* maps = fopen("/proc/self/maps", "r");
    while (maps && fgets(line, sizeof(line), maps)) {
        const char* at = strstr(line, "/system/");
        if (at && strstr(line, "libbinder.so") && strstr(line, "r-x")) printf("bench with %s", at);
    }
    if (maps) fclose(maps);
    sp<IBinder> mine = new Leaf(1);
    int p[2];
    if (pipe(p) != 0) return;
    const char* names[] = { "empty", "32 bytes", "binder object", "file descriptor" };
    for (int kind = 0; kind < 4; kind++) {
        for (int i = 0; i < n / 10; i++) { Parcel d, r; s->transact(T_NOP, d, &r); }
        const double t0 = now();
        for (int i = 0; i < n; i++) {
            Parcel d, r;
            if (kind == 1) for (int j = 0; j < 8; j++) d.writeInt32(j);
            if (kind == 2) d.writeStrongBinder(mine);
            if (kind == 3) d.writeFileDescriptor(p[0]);
            s->transact(T_NOP, d, &r);
        }
        printf("bench %-16s %8.0f round trips/s\n", names[kind], n / (now() - t0));
    }
}

int main(int argc, char** argv) {
    setvbuf(stdout, NULL, _IOLBF, 0);
    if (argc > 1 && !strcmp(argv[1], "mortal")) {
        defaultServiceManager()->addService(String16("jbr.mortal"), new Leaf(0));
        ProcessState::self()->startThreadPool();
        IPCThreadState::self()->joinThreadPool();
        return 0;
    }
    const pid_t server = fork();   // before the first binder use in either process
    if (server == 0) {
        const status_t err = defaultServiceManager()->addService(String16("jbr.bindertest"), new Server());
        if (err != NO_ERROR) { printf("FAIL addService %d\n", err); _exit(1); }
        ProcessState::self()->startThreadPool();
        IPCThreadState::self()->joinThreadPool();
        _exit(0);
    }
    ProcessState::self()->startThreadPool();   // death notifications arrive on the pool
    sp<IBinder> s = lookup();
    if (s == NULL) {
        printf("FAIL: no service\n");
        gFailed++;
    } else if (argc > 1 && !strcmp(argv[1], "bench")) {
        bench(s, argc > 2 ? atoi(argv[2]) : 20000);
    } else {
        test(s);
        int vers = 0;
        const int fd = open("/dev/binder", O_RDWR);
        ioctl(fd, BINDER_VERSION, &vers);
        if (!gFailed) printf("BINDER PASS protocol %d\n", vers);
        else printf("BINDER FAIL %d checks, protocol %d\n", gFailed, vers);
    }
    kill(server, SIGKILL);
    return gFailed != 0;
}
