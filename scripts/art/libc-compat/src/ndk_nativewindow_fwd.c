/* jbr: libnativewindow.so (NDK API 26+ home of ANativeWindow_*) forwards to the functions libandroid.so already has. */
#include <dlfcn.h>
#include <stddef.h>
static void* jbr_sym(const char* n) { static void* h; if (!h) h = dlopen("libandroid.so", RTLD_NOW); return h ? dlsym(h, n) : NULL; }
#define FWD0(ret, name, errval) ret name(void* w) { ret (*f)(void*) = (ret (*)(void*)) jbr_sym(#name); return f ? f(w) : (ret) errval; }
FWD0(int, ANativeWindow_getWidth, -1) FWD0(int, ANativeWindow_getHeight, -1) FWD0(int, ANativeWindow_getFormat, -1)
void ANativeWindow_acquire(void* w) { void (*f)(void*) = (void (*)(void*)) jbr_sym("ANativeWindow_acquire"); if (f) f(w); }
void ANativeWindow_release(void* w) { void (*f)(void*) = (void (*)(void*)) jbr_sym("ANativeWindow_release"); if (f) f(w); }
int ANativeWindow_setBuffersGeometry(void* w, int a, int b, int c) { int (*f)(void*, int, int, int) = (int (*)(void*, int, int, int)) jbr_sym("ANativeWindow_setBuffersGeometry"); return f ? f(w, a, b, c) : -1; }
int ANativeWindow_lock(void* w, void* buf, void* rect) { int (*f)(void*, void*, void*) = (int (*)(void*, void*, void*)) jbr_sym("ANativeWindow_lock"); return f ? f(w, buf, rect) : -1; }
int ANativeWindow_unlockAndPost(void* w) { int (*f)(void*) = (int (*)(void*)) jbr_sym("ANativeWindow_unlockAndPost"); return f ? f(w) : -1; }
void* ANativeWindow_fromSurface(void* env, void* surface) { void* (*f)(void*, void*) = (void* (*)(void*, void*)) jbr_sym("ANativeWindow_fromSurface"); return f ? f(env, surface) : NULL; }
int ANativeWindow_setBuffersTransform(void* w, int t) { (void) w; (void) t; return -22; }
void* ANativeWindow_toSurface(void* env, void* w) { (void) env; (void) w; return NULL; }
