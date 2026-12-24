// On-device check of the ES 3.0 -> ES 2.0 layer: offscreen pbuffer, ES 3.0 calls, glReadPixels, PASS or FAIL per case.
//   adb push gles3check /data/local/tmp/
//   adb shell setprop persist.sys.jbr.gles3 1
//   adb shell setprop persist.sys.jbr.gles3.apps0 /data/local/tmp/gles3check
//   adb shell /data/local/tmp/gles3check
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <EGL/egl.h>
#include <GLES2/gl2.h>

// ---- ES 3.0 (the 4.2.2 headers stop at ES 2.0)
extern "C" {
typedef int64_t i64; typedef uint64_t u64;
void glGenVertexArrays(GLsizei, GLuint*); void glBindVertexArray(GLuint);
void* glMapBufferRange(GLenum, GLintptr, GLsizeiptr, GLbitfield); GLboolean glUnmapBuffer(GLenum);
void glCopyBufferSubData(GLenum, GLenum, GLintptr, GLintptr, GLsizeiptr);
GLuint glGetUniformBlockIndex(GLuint, const GLchar*); void glUniformBlockBinding(GLuint, GLuint, GLuint); void glBindBufferBase(GLenum, GLuint, GLuint);
void glDrawArraysInstanced(GLenum, GLint, GLsizei, GLsizei); void glVertexAttribDivisor(GLuint, GLuint);
void glBlitFramebuffer(GLint, GLint, GLint, GLint, GLint, GLint, GLint, GLint, GLbitfield, GLenum);
void glTexStorage2D(GLenum, GLsizei, GLenum, GLsizei, GLsizei);
void glVertexAttribIPointer(GLuint, GLint, GLenum, GLsizei, const GLvoid*);
void glBeginTransformFeedback(GLenum);
void* glFenceSync(GLenum, GLbitfield); GLenum glClientWaitSync(void*, GLbitfield, u64);
void glClearBufferfv(GLenum, GLint, const GLfloat*);
}

#define W 32
static int fails = 0;
static GLenum drain() { GLenum first = glGetError(); while (glGetError() != GL_NO_ERROR) {} return first; }
static void result(const char* name, bool ok) {
    GLenum e = drain();
    if (!ok || e) fails++;
    printf("%s %s%s", ok && !e ? "PASS" : "FAIL", name, e ? "" : "\n");
    if (e) printf(" (GL error 0x%04x)\n", e);
}
static bool pixel(int x, int y, int r, int g, int b) {
    unsigned char p[4] = { 1, 2, 3, 4 };
    glReadPixels(x, y, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, p);
    bool ok = p[0] > r - 8 && p[0] < r + 8 && p[1] > g - 8 && p[1] < g + 8 && p[2] > b - 8 && p[2] < b + 8;
    if (!ok) printf("  pixel %d,%d is %d,%d,%d, expected %d,%d,%d\n", x, y, p[0], p[1], p[2], r, g, b);
    return ok;
}
static GLuint shader(GLenum type, const char* src) {
    GLuint s = glCreateShader(type); glShaderSource(s, 1, &src, 0); glCompileShader(s);
    GLint ok = 0; glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) { char log[1024] = ""; glGetShaderInfoLog(s, sizeof(log), 0, log); printf("  compile: %s\n", log); }
    return s;
}
static GLuint program(const char* vs, const char* fs) {
    GLuint p = glCreateProgram();
    glAttachShader(p, shader(GL_VERTEX_SHADER, vs)); glAttachShader(p, shader(GL_FRAGMENT_SHADER, fs)); glLinkProgram(p);
    GLint ok = 0; glGetProgramiv(p, GL_LINK_STATUS, &ok);
    if (!ok) { char log[1024] = ""; glGetProgramInfoLog(p, sizeof(log), 0, log); printf("  link: %s\n", log); }
    glUseProgram(p);
    return p;
}
static void clear(float r, float g, float b) { glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT); }

#define HEAD "#version 300 es\n"
#define FS_COLOR HEAD "precision mediump float;\nin vec4 vColor;\nout vec4 o;\nvoid main(){ o = vColor; }\n"

static void es3Cases() {
    const char* v = (const char*) glGetString(GL_VERSION);
    result("version is 3.0", v && strstr(v, "OpenGL ES 3.0"));
    clear(1, 0, 0); result("clear and read back", pixel(1, 1, 255, 0, 0));
    const GLfloat green[4] = { 0, 1, 0, 1 }; glClearBufferfv(0x1800 /*GL_COLOR*/, 0, green); result("glClearBufferfv", pixel(1, 1, 0, 255, 0));

    static const GLfloat quad[] = { -1, -1, 1, -1, -1, 1, 1, 1 };
    GLuint vao, vbo; glGenVertexArrays(1, &vao); glBindVertexArray(vao);
    glGenBuffers(1, &vbo); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, sizeof(quad), 0, GL_STATIC_DRAW);
    void* m = glMapBufferRange(GL_ARRAY_BUFFER, 0, sizeof(quad), 0x0002 /*WRITE*/);
    if (m) memcpy(m, quad, sizeof(quad));
    result("glMapBufferRange", m && glUnmapBuffer(GL_ARRAY_BUFFER));
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 0, 0); glEnableVertexAttribArray(0);
    glBindVertexArray(0);

    program(HEAD "layout(location=0) in vec2 p;\nout vec4 vColor;\nvoid main(){ vColor = vec4(0.0,0.0,1.0,1.0); gl_Position = vec4(p,0.0,1.0); }\n", FS_COLOR);
    glBindVertexArray(vao); clear(0, 0, 0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    result("ES 3.00 shader + vertex array object", pixel(16, 16, 0, 0, 255));

    GLuint p = program(HEAD "layout(location=0) in vec2 p;\nlayout(std140) uniform B { mat3 m; vec4 color; float k[3]; };\nout vec4 vColor;\n"
                       "void main(){ vColor = color * k[2]; gl_Position = vec4((m * vec3(p,1.0)).xy,0.0,1.0); }\n", FS_COLOR);
    float block[28]; memset(block, 0, sizeof(block));
    block[0] = 1; block[5] = 1; block[10] = 1;            // mat3, columns 16 bytes apart
    block[12] = 1; block[13] = 1; block[15] = 1;          // color: yellow
    block[24] = 1;                                        // k[2]
    GLuint ubo; glGenBuffers(1, &ubo); glBindBuffer(0x8A11 /*UNIFORM*/, ubo); glBufferData(0x8A11, sizeof(block), block, GL_DYNAMIC_DRAW);
    glUniformBlockBinding(p, glGetUniformBlockIndex(p, "B"), 2); glBindBufferBase(0x8A11, 2, ubo);
    clear(0, 0, 0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    result("uniform block", pixel(16, 16, 255, 255, 0));

    program(HEAD "layout(location=0) in vec2 p;\nlayout(location=1) in vec3 c;\nout vec4 vColor;\n"
            "void main(){ vColor = vec4(c,1.0); float x = -0.75 + 0.5 * float(gl_InstanceID); gl_Position = vec4(p.x * 0.25 + x, p.y, 0.0, 1.0); }\n", FS_COLOR);
    static const GLfloat colors[] = { 1,0,0, 0,1,0, 0,0,1, 1,1,1 };
    GLuint cbo; glGenBuffers(1, &cbo); glBindBuffer(GL_ARRAY_BUFFER, cbo); glBufferData(GL_ARRAY_BUFFER, sizeof(colors), colors, GL_STATIC_DRAW);
    glVertexAttribPointer(1, 3, GL_FLOAT, GL_FALSE, 0, 0); glEnableVertexAttribArray(1); glVertexAttribDivisor(1, 1);
    clear(0, 0, 0); glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, 4, 4);
    result("instancing", pixel(4, 16, 255, 0, 0) && pixel(12, 16, 0, 255, 0) && pixel(20, 16, 0, 0, 255) && pixel(28, 16, 255, 255, 255));
    glVertexAttribDivisor(1, 0); glDisableVertexAttribArray(1);

    glBindVertexArray(0);
    program(HEAD "out vec4 vColor;\nvoid main(){ float x = float(gl_VertexID - (gl_VertexID / 2) * 2); float y = float(gl_VertexID / 2);\n"
            " vColor = vec4(1.0,0.0,1.0,1.0); gl_Position = vec4(x*4.0-1.0, y*4.0-1.0, 0.0, 1.0); }\n", FS_COLOR);
    clear(0, 0, 0); glDrawArrays(GL_TRIANGLES, 0, 3);
    result("gl_VertexID", pixel(16, 16, 255, 0, 255));

    GLuint tex; glGenTextures(1, &tex); glBindTexture(GL_TEXTURE_2D, tex);
    glTexStorage2D(GL_TEXTURE_2D, 1, 0x8058 /*RGBA8*/, 2, 1);
    static const unsigned char texels[] = { 255,0,0,255, 0,255,255,255 };
    glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 2, 1, GL_RGBA, GL_UNSIGNED_BYTE, texels);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    result("glTexStorage2D", true);
    glBindVertexArray(vao);
    program(HEAD "layout(location=0) in vec2 p;\nvoid main(){ gl_Position = vec4(p,0.0,1.0); }\n",
            HEAD "precision mediump float;\nuniform sampler2D s;\nout vec4 o;\nvoid main(){ ivec2 n = textureSize(s, 0); o = texelFetch(s, ivec2(n.x - 1, 0), 0); }\n");
    clear(0, 0, 0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    result("texelFetch and textureSize", pixel(16, 16, 0, 255, 255));

    // two channels (green must stay green), taken out of a wider image with GL_UNPACK_ROW_LENGTH
    static const unsigned char rg[] = { 9,9, 0,255, 9,9, 9,9 };
    GLuint rgt; glGenTextures(1, &rgt); glBindTexture(GL_TEXTURE_2D, rgt);
    glPixelStorei(0x0CF2 /*UNPACK_ROW_LENGTH*/, 4); glPixelStorei(0x0CF4 /*UNPACK_SKIP_PIXELS*/, 1);
    glTexImage2D(GL_TEXTURE_2D, 0, 0x822B /*RG8*/, 1, 1, 0, 0x8227 /*RG*/, GL_UNSIGNED_BYTE, rg);
    glPixelStorei(0x0CF2, 0); glPixelStorei(0x0CF4, 0);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    program(HEAD "layout(location=0) in vec2 p;\nvoid main(){ gl_Position = vec4(p,0.0,1.0); }\n",
            HEAD "precision mediump float;\nuniform sampler2D s;\nout vec4 o;\nvoid main(){ vec2 v = texture(s, vec2(0.5)).rg; o = vec4(v, 0.0, 1.0); }\n");
    clear(0, 0, 0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    result("RG8 texture and unpack row length", pixel(16, 16, 0, 255, 0));

    // integer attribute fed with glVertexAttribIPointer
    static const unsigned char ids[] = { 2,0,0,0, 2,0,0,0, 2,0,0,0, 2,0,0,0 };
    GLuint ibo; glGenBuffers(1, &ibo); glBindBuffer(GL_ARRAY_BUFFER, ibo); glBufferData(GL_ARRAY_BUFFER, sizeof(ids), ids, GL_STATIC_DRAW);
    GLuint ip = program(HEAD "layout(location=0) in vec2 p;\nin uvec4 joints;\nout vec4 vColor;\nvoid main(){ vColor = vec4(0.0, joints.x == 2u ? 1.0 : 0.0, 1.0, 1.0); gl_Position = vec4(p,0.0,1.0); }\n", FS_COLOR);
    GLint loc = glGetAttribLocation(ip, "joints");
    if (loc >= 0) { glVertexAttribIPointer(loc, 4, GL_UNSIGNED_BYTE, 0, 0); glEnableVertexAttribArray(loc); }
    clear(0, 0, 0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    result("integer vertex attribute", loc >= 0 && pixel(16, 16, 0, 255, 255));
    if (loc >= 0) glDisableVertexAttribArray(loc);

    GLuint fbo, color; glGenFramebuffers(1, &fbo); glGenTextures(1, &color); glBindTexture(GL_TEXTURE_2D, color);
    glTexImage2D(GL_TEXTURE_2D, 0, 0x8058 /*RGBA8*/, W, W, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glBindFramebuffer(GL_FRAMEBUFFER, fbo); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0);
    bool complete = glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE;
    clear(0, 0, 0); glEnable(GL_SCISSOR_TEST); glScissor(0, 0, W / 2, W); clear(1, 1, 0); glDisable(GL_SCISSOR_TEST);   // left half yellow
    glBindFramebuffer(GL_FRAMEBUFFER, 0); clear(0, 0, 0);
    glBindFramebuffer(0x8CA8 /*READ*/, fbo); glBindFramebuffer(0x8CA9 /*DRAW*/, 0);
    glBlitFramebuffer(0, 0, W, W, W, 0, 0, W, GL_COLOR_BUFFER_BIT, GL_NEAREST);      // mirrored
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    result("framebuffer blit (mirrored)", complete && pixel(4, 16, 0, 0, 0) && pixel(28, 16, 255, 255, 0));
    glBindVertexArray(vao); program(HEAD "layout(location=0) in vec2 p;\nout vec4 vColor;\nvoid main(){ vColor = vec4(1.0); gl_Position = vec4(p,0.0,1.0); }\n", FS_COLOR);
    clear(0, 0, 0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    result("drawing still works after the blit", pixel(16, 16, 255, 255, 255));

    GLuint pbo; glGenBuffers(1, &pbo); glBindBuffer(0x88EB /*PIXEL_PACK*/, pbo); glBufferData(0x88EB, 4, 0, GL_STREAM_DRAW);
    glReadPixels(16, 16, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, 0);
    const unsigned char* rp = (const unsigned char*) glMapBufferRange(0x88EB, 0, 4, 0x0001 /*READ*/);
    result("pixel pack buffer", rp && rp[0] == 255 && glUnmapBuffer(0x88EB));
    glBindBuffer(0x88EB, 0);

    void* sync = glFenceSync(0x9117, 0);
    result("fence sync", sync && glClientWaitSync(sync, 1, 1000000000ull) == 0x911A);

    glBeginTransformFeedback(GL_TRIANGLES);
    GLenum e = drain();
    result("transform feedback reports GL_INVALID_OPERATION", e == GL_INVALID_OPERATION);
}

static int run(EGLDisplay dpy, int version) {
    const EGLint want[] = { EGL_SURFACE_TYPE, EGL_PBUFFER_BIT, EGL_RENDERABLE_TYPE, version == 3 ? 0x40 : EGL_OPENGL_ES2_BIT,
                            EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_NONE };
    EGLConfig cfg; EGLint n = 0;
    if (!eglChooseConfig(dpy, want, &cfg, 1, &n) || n < 1) return 0;
    const EGLint size[] = { EGL_WIDTH, W, EGL_HEIGHT, W, EGL_NONE };
    const EGLint attr[] = { EGL_CONTEXT_CLIENT_VERSION, version, EGL_NONE };
    EGLSurface s = eglCreatePbufferSurface(dpy, cfg, size);
    EGLContext c = eglCreateContext(dpy, cfg, EGL_NO_CONTEXT, attr);
    if (c == EGL_NO_CONTEXT || !eglMakeCurrent(dpy, s, s, c)) return 0;
    glViewport(0, 0, W, W);
    if (version == 3) {
        printf("driver: %s / %s\nextensions: %s\n", glGetString(GL_RENDERER), glGetString(GL_VERSION), glGetString(GL_EXTENSIONS));
        es3Cases();
    } else {
        GLuint id = 0; glGenVertexArrays(1, &id);
        result("ES 2.0 context: ES 3.0 call gives GL_INVALID_OPERATION", drain() == GL_INVALID_OPERATION && id == 0);
        clear(1, 0, 0); result("ES 2.0 context still draws", pixel(1, 1, 255, 0, 0));
    }
    eglMakeCurrent(dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    eglDestroyContext(dpy, c); eglDestroySurface(dpy, s);
    return 1;
}

int main() {
    EGLDisplay dpy = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (!eglInitialize(dpy, 0, 0)) { printf("FAIL eglInitialize\n"); return 1; }
    if (!run(dpy, 2)) { printf("FAIL no ES 2.0 context\n"); fails++; }
    if (!run(dpy, 3)) { printf("FAIL no ES 3.0 context: is persist.sys.jbr.gles3 set and this program listed?\n"); fails++; }
    eglTerminate(dpy);
    printf("%d case(s) failed\n", fails);
    return fails != 0;
}
