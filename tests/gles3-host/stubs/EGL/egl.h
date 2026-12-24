// host-test stub: only what gles3_emu.cpp uses
#pragma once
typedef void* EGLContext;
#define EGL_NO_CONTEXT ((EGLContext) 0)
typedef void (*__eglMustCastToProperFunctionPointerType)(void);
extern "C" EGLContext eglGetCurrentContext(void);
extern "C" __eglMustCastToProperFunctionPointerType eglGetProcAddress(const char* name);
// enough for gles3check.cpp in the end-to-end host run (e2e_test.cpp implements these)
typedef void* EGLDisplay; typedef void* EGLConfig; typedef void* EGLSurface; typedef int EGLint; typedef unsigned EGLBoolean; typedef void* EGLNativeDisplayType;
#define EGL_DEFAULT_DISPLAY ((EGLNativeDisplayType) 0)
#define EGL_NO_SURFACE ((EGLSurface) 0)
#define EGL_NO_DISPLAY ((EGLDisplay) 0)
#define EGL_NONE 0x3038
#define EGL_SURFACE_TYPE 0x3033
#define EGL_PBUFFER_BIT 1
#define EGL_RENDERABLE_TYPE 0x3040
#define EGL_OPENGL_ES2_BIT 4
#define EGL_RED_SIZE 0x3024
#define EGL_GREEN_SIZE 0x3023
#define EGL_BLUE_SIZE 0x3022
#define EGL_WIDTH 0x3057
#define EGL_HEIGHT 0x3056
#define EGL_CONTEXT_CLIENT_VERSION 0x3098
extern "C" {
EGLDisplay eglGetDisplay(EGLNativeDisplayType); EGLBoolean eglInitialize(EGLDisplay, EGLint*, EGLint*);
EGLBoolean eglChooseConfig(EGLDisplay, const EGLint*, EGLConfig*, EGLint, EGLint*);
EGLSurface eglCreatePbufferSurface(EGLDisplay, EGLConfig, const EGLint*);
EGLContext eglCreateContext(EGLDisplay, EGLConfig, EGLContext, const EGLint*);
EGLBoolean eglMakeCurrent(EGLDisplay, EGLSurface, EGLSurface, EGLContext);
EGLBoolean eglDestroyContext(EGLDisplay, EGLContext); EGLBoolean eglDestroySurface(EGLDisplay, EGLSurface); EGLBoolean eglTerminate(EGLDisplay);
}
