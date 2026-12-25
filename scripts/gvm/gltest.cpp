// gltest [frames] [window] : ES 2 triangle, checks pixels with glReadPixels, prints fps. "window" = through SurfaceFlinger.
#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/time.h>
#include <unistd.h>
#include <gui/Surface.h>
#include <gui/SurfaceComposerClient.h>
#include <ui/PixelFormat.h>
using namespace android;
static double now() { timeval t; gettimeofday(&t, 0); return t.tv_sec + t.tv_usec * 1e-6; }
static int near(const unsigned char *p, int r, int g, int b) { return abs(p[0]-r) < 3 && abs(p[1]-g) < 3 && abs(p[2]-b) < 3; }
int main(int argc, char **argv) {
    int frames = argc > 1 ? atoi(argv[1]) : 100, window = argc > 2 && !strcmp(argv[2], "window"), es3 = argc > 2 && !strcmp(argv[2], "es3");
    EGLDisplay d = eglGetDisplay(EGL_DEFAULT_DISPLAY); eglInitialize(d, 0, 0);
    EGLint at[] = { EGL_SURFACE_TYPE, window ? EGL_WINDOW_BIT : EGL_PBUFFER_BIT, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
                    EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_NONE };
    EGLConfig c; EGLint n = 0; eglChooseConfig(d, at, &c, 1, &n);
    if (!n) { printf("FAIL no config\n"); return 1; }
    int W = 320, H = 320; EGLSurface s;
    sp<SurfaceComposerClient> client; sp<SurfaceControl> ctl; sp<Surface> surf;
    if (window) {
        client = new SurfaceComposerClient();
        ctl = client->createSurface(String8("gltest"), W, H, PIXEL_FORMAT_RGBA_8888);
        SurfaceComposerClient::openGlobalTransaction(); ctl->setLayer(0x7fffffff); ctl->setPosition(40, 40); ctl->show();
        SurfaceComposerClient::closeGlobalTransaction();
        surf = ctl->getSurface();
        s = eglCreateWindowSurface(d, c, surf.get(), 0);
    } else {
        EGLint pa[] = { EGL_WIDTH, W, EGL_HEIGHT, H, EGL_NONE }; s = eglCreatePbufferSurface(d, c, pa);
    }
    printf("surface %p err 0x%x\n", s, eglGetError());
    EGLint ca[] = { EGL_CONTEXT_CLIENT_VERSION, es3 ? 3 : 2, EGL_NONE };
    EGLContext x = eglCreateContext(d, c, 0, ca);
    if (!eglMakeCurrent(d, s, s, x)) { printf("FAIL makeCurrent 0x%x\n", eglGetError()); return 1; }
    printf("renderer: %s | %s\n", glGetString(GL_RENDERER), glGetString(GL_VERSION));
    const char *vs = "attribute vec2 p; void main(){ gl_Position = vec4(p,0.0,1.0); }";
    const char *fs = "precision mediump float; uniform vec4 col; void main(){ gl_FragColor = col; }";
    if (es3) {   // our ES 3.0 layer translates these to GLSL ES 1.00
        vs = "#version 300 es\nlayout(location=0) in vec2 p; void main(){ gl_Position = vec4(p,0.0,1.0); }";
        fs = "#version 300 es\nprecision mediump float; uniform vec4 col; out vec4 o; void main(){ o = col; }";
    }
    GLuint pr = glCreateProgram(), v = glCreateShader(GL_VERTEX_SHADER), f = glCreateShader(GL_FRAGMENT_SHADER);
    glShaderSource(v, 1, &vs, 0); glCompileShader(v); glShaderSource(f, 1, &fs, 0); glCompileShader(f);
    glAttachShader(pr, v); glAttachShader(pr, f); glBindAttribLocation(pr, 0, "p"); glLinkProgram(pr);
    GLint ok = 0; glGetProgramiv(pr, GL_LINK_STATUS, &ok); glUseProgram(pr);
    GLint col = glGetUniformLocation(pr, "col");
    static const float tri[] = { -0.8f, -0.8f, 0.8f, -0.8f, 0.0f, 0.8f };
    glVertexAttribPointer(0, 2, GL_FLOAT, 0, 0, tri); glEnableVertexAttribArray(0); glViewport(0, 0, W, H);
    double t = now(); unsigned char mid[4], corner[4];
    for (int i = 0; i < frames; i++) {
        glClearColor(0, 0, 1, 1); glClear(GL_COLOR_BUFFER_BIT);
        glUniform4f(col, 1, 0.5f, 0, 1);
        for (int k = 0; k < 20; k++) glDrawArrays(GL_TRIANGLES, 0, 3);
        if (i == frames - 1) { glReadPixels(W/2, H/2, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, mid);
                               glReadPixels(2, 2, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, corner); }
        eglSwapBuffers(d, s);
    }
    glFinish(); t = now() - t;
    {   // what UI toolkits do: vertices and indices in buffer objects, interleaved, with offsets
        static const float v2[] = { 9,9, -1,-1,0, 1,-1,0, -1,1,0, 1,1,0 };
        static const unsigned short ix[] = { 7, 0,1,2, 2,1,3 };
        GLuint b[2]; glGenBuffers(2, b);
        glBindBuffer(GL_ARRAY_BUFFER, b[0]); glBufferData(GL_ARRAY_BUFFER, sizeof(v2), 0, GL_STREAM_DRAW); glBufferSubData(GL_ARRAY_BUFFER, 0, sizeof(v2), v2);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b[1]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, sizeof(ix), ix, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 2, GL_FLOAT, 0, 12, (void*)8);
        unsigned char q[4];
        glClear(GL_COLOR_BUFFER_BIT); glUniform4f(col, 0, 1, 0, 1); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glReadPixels(W/2, H/2 + 20, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, q); printf("vbo drawArrays %d,%d,%d err 0x%x\n", q[0], q[1], q[2], glGetError());
        glClear(GL_COLOR_BUFFER_BIT); glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_SHORT, (void*)2);
        glReadPixels(W/2, H/2 + 20, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, q); printf("vbo drawElements %d,%d,%d err 0x%x\n", q[0], q[1], q[2], glGetError());
        glBindBuffer(GL_ARRAY_BUFFER, 0); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    }
    printf("link %d center %d,%d,%d corner %d,%d,%d\n", ok, mid[0], mid[1], mid[2], corner[0], corner[1], corner[2]);
    int good = near(mid, 255, 128, 0) && near(corner, 0, 0, 255);
    printf("%s %s %d frames %.2f s = %.1f fps err 0x%x\n", good ? "PASS" : "FAIL", window ? "window" : "pbuffer", frames, t, frames / t, glGetError());
    if (window) { fflush(stdout); sleep(40); }
    return !good;
}
