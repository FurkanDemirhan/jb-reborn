// M2 check: a coloured window through SurfaceFlinger, read back from the framebuffer. Run as user graphics (SurfaceFlinger permission).
#include <fcntl.h>
#include <linux/fb.h>
#include <stdint.h>
#include <stdio.h>
#include <sys/ioctl.h>
#include <sys/mman.h>
#include <unistd.h>
#include <binder/ProcessState.h>
#include <gui/Surface.h>
#include <gui/SurfaceComposerClient.h>
#include <ui/PixelFormat.h>
using namespace android;

int main() {
    const int X = 50, Y = 60, W = 300, H = 200;
    const uint8_t R = 0x20, G = 0xC0, B = 0x60;
    ProcessState::self()->startThreadPool();
    sp<SurfaceComposerClient> client = new SurfaceComposerClient;
    if (client->initCheck() != NO_ERROR) { printf("WINTEST FAIL no composer\n"); return 1; }
    sp<SurfaceControl> control = client->createSurface(String8("wintest"), W, H, PIXEL_FORMAT_RGBA_8888, 0);
    if (control == NULL || !control->isValid()) { printf("WINTEST FAIL createSurface\n"); return 1; }
    SurfaceComposerClient::openGlobalTransaction();
    control->setLayer(0x40000000);
    control->setPosition(X, Y);
    control->show();
    SurfaceComposerClient::closeGlobalTransaction(true);
    sp<Surface> surface = control->getSurface();
    // twice, so that both buffers of the chain have the colour
    for (int pass = 0; pass < 2; pass++) {
        Surface::SurfaceInfo info;
        if (surface->lock(&info) != NO_ERROR) { printf("WINTEST FAIL lock\n"); return 1; }
        for (uint32_t y = 0; y < info.h; y++) {
            uint8_t* p = static_cast<uint8_t*>(info.bits) + y * info.s * 4;
            for (uint32_t x = 0; x < info.w; x++, p += 4) { p[0] = R; p[1] = G; p[2] = B; p[3] = 0xFF; }
        }
        surface->unlockAndPost();
        sleep(1);
    }
    sleep(1);

    int fd = open("/dev/graphics/fb0", O_RDONLY);
    fb_var_screeninfo v; fb_fix_screeninfo f;
    if (fd < 0 || ioctl(fd, FBIOGET_VSCREENINFO, &v) || ioctl(fd, FBIOGET_FSCREENINFO, &f)) { printf("WINTEST FAIL fb0\n"); return 1; }
    size_t len = f.line_length * v.yres_virtual;
    uint8_t* fb = static_cast<uint8_t*>(mmap(NULL, len, PROT_READ, MAP_SHARED, fd, 0));
    if (fb == MAP_FAILED) { printf("WINTEST FAIL mmap\n"); return 1; }
    const uint8_t* line = fb + (v.yoffset + Y + H / 2) * f.line_length;
    int bpp = v.bits_per_pixel / 8;
    uint32_t in = 0, out = 0;
    memcpy(&in, line + (X + W / 2) * bpp, bpp);
    memcpy(&out, line + (X + W + 50) * bpp, bpp);
    int r, g, b;
    if (bpp == 2) { r = ((in >> 11) & 31) << 3; g = ((in >> 5) & 63) << 2; b = (in & 31) << 3; }
    else { r = (in >> v.red.offset) & 255; g = (in >> v.green.offset) & 255; b = (in >> v.blue.offset) & 255; }
    bool ok = abs(r - R) <= 8 && abs(g - G) <= 8 && abs(b - B) <= 8 && in != out;
    printf("WINTEST %s fb %ux%u %u bpp: inside %d,%d,%d (drawn %d,%d,%d) outside raw 0x%x\n",
           ok ? "PASS" : "FAIL", v.xres, v.yres, v.bits_per_pixel, r, g, b, R, G, B, out);
    return !ok;
}
