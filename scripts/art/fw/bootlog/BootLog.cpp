/*
 * jbr: boot log screen. Replaces the boot animation (user request 2026-12-08): while the system boots, the last lines of `logcat` are
 * drawn on the screen (green = info, yellow = warning, red = error).  persist.jbr.bootlog=0 brings the stock animation back.
 * Runs inside the `bootanim` service, which SurfaceFlinger starts as soon as it is up and which is told to stop (service.bootanim.exit=1)
 * when the home screen is ready.  Software drawing only (Skia on a locked surface): no GL, so it works on every GPU, including the emulator.
 */
#define LOG_TAG "BootLog"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#include <poll.h>
#include <errno.h>
#include <signal.h>
#include <sys/types.h>
#include <sys/wait.h>

#include <cutils/properties.h>
#include <utils/Log.h>
#include <binder/ProcessState.h>
#include <ui/PixelFormat.h>
#include <ui/DisplayInfo.h>
#include <gui/ISurfaceComposer.h>
#include <gui/Surface.h>
#include <gui/SurfaceComposerClient.h>

#include <core/SkBitmap.h>
#include <core/SkCanvas.h>
#include <core/SkPaint.h>
#include <core/SkTypeface.h>

namespace android {

enum { MAX_LINES = 256, LINE_LEN = 192 };

static char sLines[MAX_LINES][LINE_LEN];
static int sCount = 0;                       // number of lines ever added

static void addLine(const char* s, size_t n) {
    char* d = sLines[sCount % MAX_LINES];
    if (n >= LINE_LEN) n = LINE_LEN - 1;
    memcpy(d, s, n);
    d[n] = 0;
    sCount++;
}

static SkColor colorFor(const char* line) {
    switch (line[0]) {
        case 'E': case 'F': return SkColorSetRGB(255, 96, 96);
        case 'W': return SkColorSetRGB(255, 214, 64);
        case 'I': return SkColorSetRGB(120, 230, 120);
        default:  return SkColorSetRGB(170, 170, 170);
    }
}

int jbrRunBootLog() {
    sp<ProcessState> proc(ProcessState::self());
    proc->startThreadPool();

    sp<SurfaceComposerClient> client = new SurfaceComposerClient();
    if (client->initCheck() != NO_ERROR) return 1;
    sp<IBinder> dtoken(SurfaceComposerClient::getBuiltInDisplay(ISurfaceComposer::eDisplayIdMain));
    DisplayInfo dinfo;
    if (SurfaceComposerClient::getDisplayInfo(dtoken, &dinfo) != NO_ERROR) return 1;

    sp<SurfaceControl> control = client->createSurface(String8("BootLog"), dinfo.w, dinfo.h, PIXEL_FORMAT_RGBX_8888);
    if (control == NULL || !control->isValid()) return 1;
    SurfaceComposerClient::openGlobalTransaction();
    control->setLayer(0x40000000);
    SurfaceComposerClient::closeGlobalTransaction();
    sp<Surface> surface = control->getSurface();

    int pfd[2];
    if (pipe(pfd) != 0) return 1;
    pid_t child = fork();
    if (child < 0) { ALOGE("cannot fork logcat"); return 1; }
    if (child == 0) {
        dup2(pfd[1], 1); dup2(pfd[1], 2);
        close(pfd[0]); close(pfd[1]);
        execl("/system/bin/logcat", "logcat", "-v", "brief", (char*) NULL);
        _exit(127);
    }
    close(pfd[1]);
    int fd = pfd[0];
    fcntl(fd, F_SETFL, fcntl(fd, F_GETFL) | O_NONBLOCK);

    const float ts = dinfo.w / 60.0f < 11.0f ? 11.0f : dinfo.w / 60.0f;
    const float lineH = ts * 1.18f;
    SkPaint paint;
    paint.setAntiAlias(false);
    paint.setTextSize(SkFloatToScalar(ts));
    SkTypeface* tf = SkTypeface::CreateFromName("monospace", SkTypeface::kNormal);
    if (tf) { paint.setTypeface(tf); tf->unref(); }
    const int rows = (int) (dinfo.h / lineH) - 1;
    const int cols = (int) (dinfo.w / (ts * 0.6f));

    char buf[1024];
    char partial[LINE_LEN]; size_t plen = 0;
    int drawn = -1;
    char exitProp[PROPERTY_VALUE_MAX];
    for (;;) {
        struct pollfd p = { fd, POLLIN, 0 };
        poll(&p, 1, 250);
        ssize_t n;
        while ((n = read(fd, buf, sizeof(buf))) > 0) {
            for (ssize_t i = 0; i < n; i++) {
                if (buf[i] == '\n') { addLine(partial, plen); plen = 0; }
                else if (buf[i] != '\r' && plen < LINE_LEN - 1) partial[plen++] = buf[i];
            }
        }
        if (n == 0) break;                                     // logcat ended
        if (n < 0 && errno != EAGAIN && errno != EINTR) break;

        if (sCount != drawn) {
            Surface::SurfaceInfo info;
            if (surface->lock(&info, NULL) == NO_ERROR) {
                SkBitmap bm;
                bm.setConfig(SkBitmap::kARGB_8888_Config, info.w, info.h, info.s * 4);
                bm.setPixels(info.bits);
                SkCanvas canvas(bm);
                canvas.drawColor(SK_ColorBLACK);
                int first = sCount > rows ? sCount - rows : 0;
                float y = lineH;
                for (int i = first; i < sCount; i++, y += lineH) {
                    const char* l = sLines[i % MAX_LINES];
                    size_t len = strlen(l);
                    if ((int) len > cols) len = cols;
                    paint.setColor(colorFor(l));
                    canvas.drawText(l, len, SkFloatToScalar(2.0f), SkFloatToScalar(y), paint);
                }
                surface->unlockAndPost();
                drawn = sCount;
            }
        }
        property_get("service.bootanim.exit", exitProp, "0");
        if (atoi(exitProp) == 1) break;
    }
    kill(child, SIGKILL);
    waitpid(child, NULL, 0);
    close(fd);
    return 0;
}

}  // namespace android
