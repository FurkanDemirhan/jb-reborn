// jbr: headless host renderer for the QEMU image: the old emulator's libOpenglRender on Mesa, TCP only.
// usage: jbr-glhost WIDTH HEIGHT   (guest display size); port = $JBR_GL_PORT or 22468
#include <libOpenglRender/render_api.h>
#include <signal.h>
#include <stdio.h>
#include <unistd.h>
int main(int argc, char **argv) {
    signal(SIGPIPE, SIG_IGN);
    setvbuf(stdout, NULL, _IOLBF, 0);
    int w = argc > 2 ? atoi(argv[1]) : 800, h = argc > 2 ? atoi(argv[2]) : 600;
    char addr[256];
    if (!initLibrary()) { fprintf(stderr, "initLibrary failed\n"); return 1; }
    setStreamMode(STREAM_MODE_TCP);
    if (!initOpenGLRenderer(w, h, addr, sizeof(addr))) { fprintf(stderr, "initOpenGLRenderer failed\n"); return 1; }
    const char *v, *r, *ver; getHardwareStrings(&v, &r, &ver);
    printf("jbr-glhost %dx%d port %s: %s / %s / %s\n", w, h, addr, v, r, ver);
    for (;;) pause();
}
