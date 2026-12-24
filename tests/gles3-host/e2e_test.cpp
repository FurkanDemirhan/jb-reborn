// End-to-end host run: gles3check.cpp -> the real gles3_emu.cpp -> macOS OpenGL 2.1 standing in for an ES 2.0 driver with no
// extensions the layer knows (so VAOs, instancing and blit are all emulated, as on a bare ES 2.0 GPU).  macOS only.
#include <dlfcn.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <map>
#include <string>
static void* gGl = 0;
static void* sym(const char* n) { void* p = dlsym(gGl, n); if (!p) { printf("host GL has no %s\n", n); } return p; }
static void* fake_dlopen(const char*, int) { return (void*) 1; }
static void* host_sym(void*, const char* name);
#define dlopen fake_dlopen
#define dlsym host_sym
#include "gles3_emu.cpp"
#undef dlopen
#undef dlsym

#define GL(ret, name, args) ((ret (*) args) sym(#name))
typedef unsigned u32;
static u32 gDefaultFb = 0;   // stands for the pbuffer
static void h_BindFramebuffer(u32 t, u32 f) { GL(void, glBindFramebuffer, (u32, u32))(t, f ? f : gDefaultFb); }
static void h_GetIntegerv(u32 n, int* v) { GL(void, glGetIntegerv, (u32, int*))(n, v); if (n == 0x8CA6 && (u32) *v == gDefaultFb) *v = 0; }
static const unsigned char* h_GetString(u32 n) {
    if (n == GL_EXTENSIONS) return (const unsigned char*) (getenv("E2E_EXT")   // second run: the native paths
        ? "GL_OES_vertex_array_object GL_EXT_instanced_arrays GL_NV_framebuffer_blit GL_EXT_draw_buffers" : "GL_host_fake");
    return GL(const unsigned char*, glGetString, (u32))(n);
}
static void h_ShaderSource(u32 s, int count, const char** str, const int* len) {   // GLSL ES 1.00 -> desktop 1.20
    std::string src;
    for (int i = 0; i < count; i++) src.append(str[i], len && len[i] >= 0 ? (size_t) len[i] : strlen(str[i]));
    size_t p;
    while ((p = src.find("#version 100")) != std::string::npos) src.erase(p, 12);
    while ((p = src.find("precision ")) != std::string::npos) { size_t e = src.find(';', p); src.erase(p, e - p + 1); }
    src = "#version 120\n#define highp\n#define mediump\n#define lowp\n" + src;
    const char* c = src.c_str(); GL(void, glShaderSource, (u32, int, const char**, const int*))(s, 1, &c, 0);
}
static void h_ClearDepthf(float d) { GL(void, glClearDepth, (double))(d); }
static void* host_sym(void*, const char* name) {
    if (!strcmp(name, "glBindFramebuffer")) return (void*) h_BindFramebuffer;
    if (!strcmp(name, "glGetIntegerv")) return (void*) h_GetIntegerv;
    if (!strcmp(name, "glGetString")) return (void*) h_GetString;
    if (!strcmp(name, "glShaderSource")) return (void*) h_ShaderSource;
    if (!strcmp(name, "glClearDepthf")) return (void*) h_ClearDepthf;
    return sym(name);
}

// ---- the EGL side (what eglApi.cpp does)
struct HostContext { bool es3; void* state; void* share; };
static HostContext* gCur = 0;
static void* gCgl = 0;
extern "C" void* jbrEglDriverProc(const char* name) { return host_sym(0, name); }
extern "C" int jbrEglIsEs3(void) { return gCur && gCur->es3; }
extern "C" int jbrEglShareCount(void) { return 1; }
extern "C" void* jbrEglState(int shared, void* (*create)(void), void (*)(void*)) {
    if (!gCur) return 0;
    void*& s = shared ? gCur->share : gCur->state;
    if (!s) s = create();
    return s;
}
extern "C" EGLContext eglGetCurrentContext(void) { return gCur; }
extern "C" __eglMustCastToProperFunctionPointerType eglGetProcAddress(const char* name) {   // extension -> desktop twin
    static const char* const twins[][2] = { { "glGenVertexArraysOES", "glGenVertexArraysAPPLE" }, { "glBindVertexArrayOES", "glBindVertexArrayAPPLE" },
        { "glDeleteVertexArraysOES", "glDeleteVertexArraysAPPLE" }, { "glIsVertexArrayOES", "glIsVertexArrayAPPLE" },
        { "glVertexAttribDivisorEXT", "glVertexAttribDivisorARB" }, { "glDrawArraysInstancedEXT", "glDrawArraysInstancedARB" },
        { "glDrawElementsInstancedEXT", "glDrawElementsInstancedARB" }, { "glBlitFramebufferNV", "glBlitFramebufferEXT" }, { "glDrawBuffersEXT", "glDrawBuffers" } };
    for (size_t i = 0; i < sizeof(twins) / sizeof(twins[0]); i++) if (!strcmp(name, twins[i][0])) return (__eglMustCastToProperFunctionPointerType) sym(twins[i][1]);
    printf("FAIL unexpected eglGetProcAddress(%s)\n", name); return 0;
}
extern "C" {
EGLDisplay eglGetDisplay(EGLNativeDisplayType) { return (EGLDisplay) 1; }
EGLBoolean eglInitialize(EGLDisplay, EGLint*, EGLint*) {
    gGl = ::dlopen("/System/Library/Frameworks/OpenGL.framework/OpenGL", RTLD_NOW | RTLD_LOCAL);
    if (!gGl) return 0;
    int attrs[] = { 99 /*kCGLPFAOpenGLProfile*/, 0x1000 /*legacy*/, 0 };
    void* pf = 0; int n = 0;
    GL(int, CGLChoosePixelFormat, (const int*, void**, int*))(attrs, &pf, &n);
    if (!pf) return 0;
    GL(int, CGLCreateContext, (void*, void*, void**))(pf, 0, &gCgl);
    GL(int, CGLSetCurrentContext, (void*))(gCgl);
    return 1;
}
EGLBoolean eglChooseConfig(EGLDisplay, const EGLint*, EGLConfig* c, EGLint, EGLint* n) { *c = (EGLConfig) 1; *n = 1; return 1; }
EGLSurface eglCreatePbufferSurface(EGLDisplay, EGLConfig, const EGLint*) { return (EGLSurface) 1; }
EGLContext eglCreateContext(EGLDisplay, EGLConfig, EGLContext, const EGLint* a) { HostContext* c = new HostContext(); c->es3 = a[1] == 3; c->state = c->share = 0; return c; }
EGLBoolean eglMakeCurrent(EGLDisplay, EGLSurface, EGLSurface, EGLContext c) {
    gCur = (HostContext*) c;
    if (c) {   // a fresh "default framebuffer"
        u32 color = 0;
        GL(void, glGenTextures, (int, u32*))(1, &color); GL(void, glBindTexture, (u32, u32))(GL_TEXTURE_2D, color);
        GL(void, glTexImage2D, (u32, int, int, int, int, int, u32, u32, const void*))(GL_TEXTURE_2D, 0, GL_RGBA, 32, 32, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
        GL(void, glGenFramebuffers, (int, u32*))(1, &gDefaultFb); GL(void, glBindFramebuffer, (u32, u32))(GL_FRAMEBUFFER, gDefaultFb);
        GL(void, glFramebufferTexture2D, (u32, u32, u32, u32, int))(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0);
        GL(void, glBindTexture, (u32, u32))(GL_TEXTURE_2D, 0);
        // desktop GL draws nothing for attribute 0 disabled; ES 2.0 does
    }
    return 1;
}
EGLBoolean eglDestroyContext(EGLDisplay, EGLContext) { return 1; }
EGLBoolean eglDestroySurface(EGLDisplay, EGLSurface) { return 1; }
EGLBoolean eglTerminate(EGLDisplay) { return 1; }
}
