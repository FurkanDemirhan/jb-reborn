// Host test of the state logic of GLES3stub/gles3_emu.cpp against a fake ES 2.0 driver (run.sh).
#include <assert.h>
#include <dlfcn.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <map>
#include <set>
#include <string>
#include <vector>
static void* fake_dlopen(const char*, int) { return (void*) 1; }
static void* fake_dlsym(void*, const char* name);
#define dlopen fake_dlopen
#define dlsym fake_dlsym
#include "gles3_emu.cpp"

// ---- fake EGL side (what eglApi.cpp provides)
struct FakeShare { void* state; int refs; FakeShare() : state(0), refs(0) {} };
struct FakeContext { bool es3; void* state; FakeShare* share; };
static FakeContext* gCur = 0;
extern "C" void* jbrEglDriverProc(const char* name) { return fake_dlsym(0, name); }
extern "C" int jbrEglIsEs3(void) { return gCur && gCur->es3; }
extern "C" int jbrEglShareCount(void) { return gCur ? gCur->share->refs : 1; }
extern "C" void* jbrEglState(int shared, void* (*create)(void), void (*)(void*)) {
    if (!gCur) return 0;
    void*& s = shared ? gCur->share->state : gCur->state;
    if (!s) s = create();
    return s;
}
extern "C" EGLContext eglGetCurrentContext(void) { return gCur; }
static int gLookups = 0;
static void trampoline() {}
extern "C" __eglMustCastToProperFunctionPointerType eglGetProcAddress(const char*) { gLookups++; return trampoline; }   // like 4.2.2

// ---- fake ES 2.0 driver
struct FAttr { GLint enabled, size, type, norm, stride, buffer; const void* ptr; float cur[4]; };
static std::string gExt = "GL_OES_texture_3D_not_really GL_X";
static GLenum gError = 0;
static std::map<GLenum, GLint> gInt;
static FAttr gAttr[16];
static std::map<GLuint, std::vector<char> > gData;
static std::map<std::string, GLint> gLoc;
static std::map<GLint, std::vector<float> > gUni;
static std::set<GLenum> gCaps;
static int gDraws = 0, gUploads = 0;
static std::vector<std::string> gTrace;   // per draw: instance uniform and attribute 1
static GLuint gCopyFb = 999;
static GLuint gNextName = 100;
static void setError(GLenum e) { if (!gError) gError = e; }
static GLuint& bufBinding(GLenum t) { static GLuint a, e; a = gInt[GL_ARRAY_BUFFER_BINDING]; e = gInt[GL_ELEMENT_ARRAY_BUFFER_BINDING]; return t == GL_ARRAY_BUFFER ? a : e; }

static const GLubyte* f_GetString(GLenum n) { return (const GLubyte*) (n == GL_EXTENSIONS ? gExt.c_str() : "OpenGL ES 2.0 fake"); }
static void f_GetIntegerv(GLenum n, GLint* v) {
    if (n == GL_VIEWPORT) { for (int i = 0; i < 4; i++) v[i] = gInt[0x10000 + i]; return; }
    if (n == GL_COMPRESSED_TEXTURE_FORMATS) return;
    *v = gInt[n];
}
static void f_TexImage2D(GLenum, GLint, GLint internal, GLsizei w, GLsizei, GLint, GLenum format, GLenum type, const GLvoid* p);
static const void* gTexPixels; static GLint gTexInternal; static GLenum gTexType; static int gTexCalls;
static void f_TexImage2D(GLenum, GLint, GLint internal, GLsizei w, GLsizei, GLint, GLenum format, GLenum type, const GLvoid* p) {
    if ((GLenum) internal != format || (type == GL_UNSIGNED_SHORT_5_6_5 && format != GL_RGB)) { setError(GL_INVALID_OPERATION); return; }
    (void) w; gTexPixels = p; gTexInternal = internal; gTexType = type; gTexCalls++;
}
static void f_BindTexture(GLenum t, GLuint n) { if (t == 0xFFFF) setError(GL_INVALID_ENUM); else gInt[t == GL_TEXTURE_2D ? GL_TEXTURE_BINDING_2D : GL_TEXTURE_BINDING_CUBE_MAP] = n; }
static void f_GenNames(GLsizei n, GLuint* ids) { if (n < 0) setError(GL_INVALID_VALUE); else for (int i = 0; i < n; i++) ids[i] = gNextName++; }
static void f_BindBuffer(GLenum t, GLuint b) { if (t != GL_ARRAY_BUFFER && t != GL_ELEMENT_ARRAY_BUFFER) setError(GL_INVALID_ENUM); else gInt[t == GL_ARRAY_BUFFER ? GL_ARRAY_BUFFER_BINDING : GL_ELEMENT_ARRAY_BUFFER_BINDING] = b; }
static void f_BufferData(GLenum t, GLsizeiptr n, const GLvoid* d, GLenum usage) {
    if (usage != GL_STATIC_DRAW && usage != GL_DYNAMIC_DRAW && usage != GL_STREAM_DRAW) { setError(GL_INVALID_ENUM); return; }
    std::vector<char>& v = gData[bufBinding(t)]; v.assign(n, 0); if (d) memcpy(&v[0], d, n);
}
static void f_BufferSubData(GLenum t, GLintptr o, GLsizeiptr n, const GLvoid* d) { std::vector<char>& v = gData[bufBinding(t)]; if (o + n > (GLintptr) v.size()) setError(GL_INVALID_VALUE); else memcpy(&v[o], d, n); }
static void f_GetVertexAttribiv(GLuint i, GLenum n, GLint* v) {
    const FAttr& a = gAttr[i];
    *v = n == GL_VERTEX_ATTRIB_ARRAY_ENABLED ? a.enabled : n == GL_VERTEX_ATTRIB_ARRAY_SIZE ? a.size : n == GL_VERTEX_ATTRIB_ARRAY_TYPE ? a.type :
         n == GL_VERTEX_ATTRIB_ARRAY_NORMALIZED ? a.norm : n == GL_VERTEX_ATTRIB_ARRAY_STRIDE ? a.stride : a.buffer;
}
static void f_GetVertexAttribfv(GLuint i, GLenum, GLfloat* v) { memcpy(v, gAttr[i].cur, 16); }
static void f_GetVertexAttribPointerv(GLuint i, GLenum, GLvoid** p) { *p = (void*) gAttr[i].ptr; }
static void f_VertexAttribPointer(GLuint i, GLint s, GLenum t, GLboolean n, GLsizei st, const GLvoid* p) { FAttr& a = gAttr[i]; a.size = s; a.type = t; a.norm = n; a.stride = st; a.ptr = p; a.buffer = gInt[GL_ARRAY_BUFFER_BINDING]; }
static void f_Enable(GLuint i) { gAttr[i].enabled = 1; }
static void f_Disable(GLuint i) { gAttr[i].enabled = 0; }
static void f_VertexAttrib4fv(GLuint i, const GLfloat* v) { memcpy(gAttr[i].cur, v, 16); }
static void trace() { char b[96]; snprintf(b, sizeof(b), "%g:%d:%g,%g,%g,%g", gUni.count(50) ? gUni[50][0] : -1.f, gAttr[1].enabled, gAttr[1].cur[0], gAttr[1].cur[1], gAttr[1].cur[2], gAttr[1].cur[3]); gTrace.push_back(b); }
static void f_DrawArrays(GLenum, GLint, GLsizei) { gDraws++; trace(); }
static void f_DrawElements(GLenum, GLsizei, GLenum, const GLvoid*) { gDraws++; trace(); }
static void f_Uniform1i(GLint l, GLint v) { gUni[l].assign(1, v); }
static void f_UniformNfv(GLint l, GLsizei n, const GLfloat* v, int c) { gUni[l].assign(v, v + n * c); gUploads++; }
static void f_Uniform1fv(GLint l, GLsizei n, const GLfloat* v) { f_UniformNfv(l, n, v, 1); }
static void f_Uniform3fv(GLint l, GLsizei n, const GLfloat* v) { f_UniformNfv(l, n, v, 3); }
static void f_Uniform4fv(GLint l, GLsizei n, const GLfloat* v) { f_UniformNfv(l, n, v, 4); }
static void f_Matrix3(GLint l, GLsizei n, GLboolean, const GLfloat* v) { f_UniformNfv(l, n, v, 9); }
static void f_Matrix4(GLint l, GLsizei n, GLboolean, const GLfloat* v) { f_UniformNfv(l, n, v, 16); }
static GLint f_GetUniformLocation(GLuint, const GLchar* n) { if (!strcmp(n, "jbr_InstanceID")) return 50; if (!gLoc.count(n)) { GLint v = gLoc.size(); gLoc[n] = v; } return gLoc[n]; }
static void f_UseProgram(GLuint p) { gInt[GL_CURRENT_PROGRAM] = p; }
static GLuint f_Create(void) { return gNextName++; }
static GLuint f_CreateShader(GLenum t) { GLuint n = gNextName++; gInt[0x20000 + n] = t; return n; }
static std::string gSource;
static void f_ShaderSource(GLuint, GLsizei, const GLchar** s, const GLint*) { gSource = s[0]; }
static void f_GetShaderiv(GLuint s, GLenum n, GLint* v) { *v = n == GL_SHADER_TYPE ? gInt[0x20000 + s] : n == GL_COMPILE_STATUS ? (gSource.find("#error") == std::string::npos) : 0; }
static void f_GetShaderInfoLog(GLuint, GLsizei n, GLsizei* len, GLchar* log) { if (n > 0) log[0] = 0; if (len) *len = 0; }
static void f_GetProgramiv(GLuint, GLenum, GLint* v) { *v = 1; }
static void f_BindFramebuffer(GLenum t, GLuint f) { if (t != GL_FRAMEBUFFER) setError(GL_INVALID_ENUM); else gInt[GL_FRAMEBUFFER_BINDING] = f; }
static void f_CopyTexImage2D(GLenum, GLint, GLenum, GLint, GLint, GLsizei, GLsizei, GLint) { gCopyFb = gInt[GL_FRAMEBUFFER_BINDING]; }
static void f_ActiveTexture(GLenum t) { gInt[GL_ACTIVE_TEXTURE] = t; }
static void f_Viewport(GLint x, GLint y, GLsizei w, GLsizei h) { gInt[0x10000] = x; gInt[0x10001] = y; gInt[0x10002] = w; gInt[0x10003] = h; }
static GLboolean f_IsEnabled(GLenum c) { return gCaps.count(c) != 0; }
static void f_EnableCap(GLenum c) { gCaps.insert(c); }
static void f_DisableCap(GLenum c) { gCaps.erase(c); }
static long f_nothing() { return 0; }

static void* fake_dlsym(void*, const char* name) {
    static std::map<std::string, void*> m;
    if (m.empty()) {
#define F(n, f) m[n] = (void*) f
        F("glGetString", f_GetString); F("glGetIntegerv", f_GetIntegerv); F("glTexImage2D", f_TexImage2D); F("glBindTexture", f_BindTexture);
        F("glGenTextures", f_GenNames); F("glGenBuffers", f_GenNames); F("glBindBuffer", f_BindBuffer); F("glBufferData", f_BufferData); F("glBufferSubData", f_BufferSubData);
        F("glGetVertexAttribiv", f_GetVertexAttribiv); F("glGetVertexAttribfv", f_GetVertexAttribfv); F("glGetVertexAttribPointerv", f_GetVertexAttribPointerv);
        F("glVertexAttribPointer", f_VertexAttribPointer); F("glEnableVertexAttribArray", f_Enable); F("glDisableVertexAttribArray", f_Disable); F("glVertexAttrib4fv", f_VertexAttrib4fv);
        F("glDrawArrays", f_DrawArrays); F("glDrawElements", f_DrawElements); F("glUniform1i", f_Uniform1i);
        F("glUniform1fv", f_Uniform1fv); F("glUniform3fv", f_Uniform3fv); F("glUniform4fv", f_Uniform4fv); F("glUniformMatrix3fv", f_Matrix3); F("glUniformMatrix4fv", f_Matrix4);
        F("glGetUniformLocation", f_GetUniformLocation); F("glGetAttribLocation", f_GetUniformLocation); F("glUseProgram", f_UseProgram); F("glCreateProgram", f_Create); F("glCreateShader", f_CreateShader);
        F("glShaderSource", f_ShaderSource); F("glGetShaderiv", f_GetShaderiv); F("glGetShaderInfoLog", f_GetShaderInfoLog); F("glGetProgramiv", f_GetProgramiv);
        F("glBindFramebuffer", f_BindFramebuffer); F("glCopyTexImage2D", f_CopyTexImage2D); F("glActiveTexture", f_ActiveTexture); F("glViewport", f_Viewport);
        F("glIsEnabled", f_IsEnabled); F("glEnable", f_EnableCap); F("glDisable", f_DisableCap);
    }
    return m.count(name) ? m[name] : (void*) f_nothing;
}

static int fails = 0, checks = 0;
#define CHECK(x) do { checks++; if (!(x)) { fails++; printf("FAIL line %d: %s\n", __LINE__, #x); } } while (0)
static GLenum err() { GLenum e = gError; gError = 0; return e; }
static void reset() { gError = 0; gInt.clear(); memset(gAttr, 0, sizeof(gAttr)); gData.clear(); gUni.clear(); gCaps.clear(); gDraws = gUploads = 0; gTrace.clear(); gInt[GL_MAX_VERTEX_ATTRIBS] = 16; gInt[GL_UNPACK_ALIGNMENT] = 4; gInt[GL_ACTIVE_TEXTURE] = GL_TEXTURE0; }
static FakeContext* context(bool es3, FakeContext* share = 0) { FakeContext* c = new FakeContext(); c->es3 = es3; c->state = 0; c->share = share ? share->share : new FakeShare(); c->share->refs++; return c; }
static GLuint program(const char* vs, const char* fs) {
    GLuint p = glCreateProgram();
    for (int i = 0; i < 2; i++) {
        GLuint s = f_CreateShader(i ? GL_FRAGMENT_SHADER : GL_VERTEX_SHADER);
        const GLchar* src = i ? fs : vs; glShaderSource(s, 1, &src, 0); glAttachShader(p, s);
    }
    glLinkProgram(p); glUseProgram(p);
    return p;
}

int main() {
    reset();
    // ---- no context: nothing may crash or reach the driver with an error
    glGenVertexArrays(1, 0); glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 2); CHECK(!err() && !gDraws);

    // ---- plain ES 2.0 context
    FakeContext* es2c = context(false); gCur = es2c;
    GLuint id = 7; GLint v = 123;
    glGenSamplers(1, &id); CHECK(err() == GL_INVALID_OPERATION && id == 7);
    glBlitFramebuffer(0, 0, 1, 1, 0, 0, 1, 1, GL_COLOR_BUFFER_BIT, GL_NEAREST); CHECK(err() == GL_INVALID_OPERATION);
    CHECK(glMapBufferRange(GL_ARRAY_BUFFER, 0, 4, 2) == 0); CHECK(err() == GL_INVALID_OPERATION);
    glWaitSync(0, 0, ~(GLuint64) 0); CHECK(err() == GL_INVALID_OPERATION);
    glReadBuffer(GL_BACK); CHECK(err() == GL_INVALID_OPERATION);
    glDeleteTransformFeedbacks(1, &id); CHECK(err() == GL_INVALID_OPERATION);
    glGetIntegerv(GL_PIXEL_UNPACK_BUFFER_BINDING_ES3, &v); CHECK(v == 0 && !err());
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8_ES3, 4, 4, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0); CHECK(err() == GL_INVALID_OPERATION);   // passed on untouched: the driver's answer
    CHECK(gLookups == 0);

    // ---- emulated context without any extension
    FakeContext* a = context(true); gCur = a;
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8_ES3, 4, 4, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0); CHECK(!err() && gTexInternal == GL_RGBA);
    glTexImage3D(GL_TEXTURE_3D_ES3, 0, GL_RGBA, 1, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0); CHECK(err() == GL_INVALID_OPERATION);
    glGenVertexArrays(1, &id); glBlitFramebuffer(0, 0, 0, 0, 0, 0, 0, 0, GL_COLOR_BUFFER_BIT, GL_NEAREST);
    CHECK(gLookups == 0);   // no driver extension: eglGetProcAddress is never asked
    CHECK(std::string((const char*) glGetString(GL_VERSION)).compare(0, 13, "OpenGL ES 3.0") == 0);

    // indexed and 64-bit queries write as many values as they should
    GLint arr[3] = { -5, -5, -5 };
    glGetIntegeri_v(GL_UNIFORM_BUFFER_BINDING_ES3, 0, arr); CHECK(arr[0] == 0 && arr[1] == -5);
    glGetIntegeri_v(GL_UNIFORM_BUFFER_BINDING_ES3, 24, arr); CHECK(err() == GL_INVALID_VALUE);
    glGetIntegeri_v(GL_VIEWPORT, 0, arr); CHECK(err() == GL_INVALID_ENUM && arr[1] == -5);
    GLint64 w[5] = { -1, -1, -1, -1, -1 }; gInt[0x10002] = 640; glGetInteger64v(GL_VIEWPORT, w); CHECK(w[2] == 640 && w[4] == -1);
    gInt[GL_NUM_COMPRESSED_TEXTURE_FORMATS] = 40; std::vector<GLint64> big(41, -1); glGetInteger64v(GL_COMPRESSED_TEXTURE_FORMATS, &big[0]); CHECK(big[40] == -1);

    // ---- buffers
    GLuint b[4]; glGenBuffers(4, b);
    unsigned char init[16]; for (int i = 0; i < 16; i++) init[i] = i;
    glBindBuffer(GL_ARRAY_BUFFER, b[0]); glBufferData(GL_ARRAY_BUFFER, 16, init, 0x88E9 /*DYNAMIC_COPY*/); CHECK(!err());
    unsigned char* m = (unsigned char*) glMapBufferRange(GL_ARRAY_BUFFER, 4, 4, GL_MAP_WRITE_BIT_ES3);
    CHECK(m && m[0] == 4); m[1] = 99;
    CHECK(glMapBufferRange(GL_ARRAY_BUFFER, 0, 4, GL_MAP_WRITE_BIT_ES3) == 0 && err() == GL_INVALID_OPERATION);
    CHECK(glUnmapBuffer(GL_ARRAY_BUFFER) == GL_TRUE);
    CHECK((unsigned char) gData[b[0]][4] == 4 && (unsigned char) gData[b[0]][5] == 99);   // untouched bytes are kept
    CHECK(glMapBufferRange(GL_ARRAY_BUFFER, 8, 0x7fffffff, GL_MAP_WRITE_BIT_ES3) == 0 && err() == GL_INVALID_VALUE);
    glBindBuffer(GL_COPY_WRITE_BUFFER_ES3, b[1]); glBufferData(GL_COPY_WRITE_BUFFER_ES3, 16, 0, GL_STATIC_DRAW);
    CHECK(gData[b[1]].size() == 16 && gInt[GL_ARRAY_BUFFER_BINDING] == (GLint) b[0]);
    glCopyBufferSubData(GL_ARRAY_BUFFER, GL_COPY_WRITE_BUFFER_ES3, 4, 8, 4); CHECK(!err() && (unsigned char) gData[b[1]][9] == 99);
    glCopyBufferSubData(GL_ARRAY_BUFFER, GL_COPY_WRITE_BUFFER_ES3, 12, 0, 8); CHECK(err() == GL_INVALID_VALUE);
    glBindBuffer(GL_PIXEL_UNPACK_BUFFER_ES3, b[2]); glBufferData(GL_PIXEL_UNPACK_BUFFER_ES3, 64, 0, GL_STREAM_DRAW);
    glGetIntegerv(GL_PIXEL_UNPACK_BUFFER_BINDING_ES3, &v); CHECK(v == (GLint) b[2]);
    gTexCalls = 0; glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 4, 4, 0, GL_RGBA, GL_UNSIGNED_BYTE, (void*) 0); CHECK(!err() && gTexCalls == 1 && gTexPixels != 0);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 4, 4, 0, GL_RGBA, GL_UNSIGNED_BYTE, (void*) 4); CHECK(err() == GL_INVALID_OPERATION && gTexCalls == 1);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 0x40000000, 0x40000000, 0, GL_RGBA, GL_FLOAT, (void*) 0); CHECK(err() == GL_INVALID_OPERATION && gTexCalls == 1);
    glBindBuffer(GL_PIXEL_UNPACK_BUFFER_ES3, 0);
    gTexCalls = 0; glTexStorage2D(GL_TEXTURE_CUBE_MAP, 2, GL_RGBA8_ES3, 4, 4); CHECK(gTexCalls == 12 && !err());

    // ---- instancing without the extension
    static const char* vsI = "#version 300 es\nlayout(location=1) in vec4 off;\nvoid main(){ gl_Position = off + vec4(float(gl_InstanceID)); }\n";
    static const char* fsI = "#version 300 es\nprecision mediump float;\nout vec4 o;\nvoid main(){ o = vec4(1.); }\n";
    program(vsI, fsI);
    float inst[6] = { 1, 2, 3, 4, 5, 6 };
    glBindBuffer(GL_ARRAY_BUFFER, b[3]); glBufferData(GL_ARRAY_BUFFER, sizeof(inst), inst, GL_STATIC_DRAW);
    glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 0, 0); f_Enable(1); glVertexAttribDivisor(1, 1);
    float cur[4] = { 9, 9, 9, 9 }; f_VertexAttrib4fv(1, cur);
    gDraws = 0; gTrace.clear(); glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 3);
    CHECK(!err() && gDraws == 3);
    CHECK(gTrace.size() == 3 && gTrace[0] == "0:0:1,2,0,1" && gTrace[1] == "1:0:3,4,0,1" && gTrace[2] == "2:0:5,6,0,1");
    CHECK(gAttr[1].enabled == 1 && gAttr[1].cur[0] == 9);   // state restored
    gDraws = 0; glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 4); CHECK(err() == GL_INVALID_OPERATION && gDraws == 0);   // would read past the buffer
    gDraws = 0; glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 0); CHECK(!err() && gDraws == 0);

    // ---- VAOs and divisors are per context and per VAO
    GLuint vao; glGenVertexArrays(1, &vao); glBindVertexArray(vao);
    CHECK(ctx().divMask == 0 && gAttr[1].enabled == 0);
    glDeleteVertexArrays(1, &vao);                                   // deleting the bound one brings object 0 back
    CHECK(ctx().divMask == 2 && gAttr[1].enabled == 1);
    FakeContext* a2 = context(true, a); gCur = a2; CHECK(ctx().divMask == 0 && ctx().curVao == 0); CHECK(glIsVertexArray(vao) == 0);
    glBindVertexArray(4242); CHECK(err() == GL_INVALID_OPERATION);
    gCur = a; glVertexAttribDivisor(1, 0); glVertexAttribDivisor(16, 1); CHECK(err() == GL_INVALID_VALUE);

    // ---- uniform blocks
    static const char* vsU = "#version 300 es\nlayout(std140) uniform B { vec3 eye; float t; mat3 n; };\nvoid main(){ gl_Position = vec4(eye + n[0], t); }\n";
    reset(); FakeContext* u = context(true); gCur = u; gInt[GL_MAX_VERTEX_ATTRIBS] = 16;
    GLuint p = program(vsU, fsI);
    CHECK(glGetUniformBlockIndex(p, "B") == 0 && glGetUniformBlockIndex(p, "C") == 0xFFFFFFFFu);
    GLint sz = 0; glGetActiveUniformBlockiv(p, 0, 0x8A40, &sz); CHECK(sz == 64);
    glDrawArrays(GL_TRIANGLES, 0, 3); CHECK(err() == GL_INVALID_OPERATION && gDraws == 0);   // no buffer bound to the block
    float data[16]; for (int i = 0; i < 16; i++) data[i] = i;
    GLuint ub; glGenBuffers(1, &ub); glBindBuffer(GL_UNIFORM_BUFFER_ES3, ub); glBufferData(GL_UNIFORM_BUFFER_ES3, 64, data, GL_DYNAMIC_DRAW);
    glUniformBlockBinding(p, 0, 3); glBindBufferBase(GL_UNIFORM_BUFFER_ES3, 3, ub); CHECK(!err());
    glDrawArrays(GL_TRIANGLES, 0, 3); CHECK(!err() && gDraws == 1 && gUploads == 3);
    CHECK(gUni[gLoc["eye"]].size() == 3 && gUni[gLoc["eye"]][2] == 2 && gUni[gLoc["t"]][0] == 3);
    CHECK(gUni[gLoc["n"]].size() == 9 && gUni[gLoc["n"]][3] == 8 && gUni[gLoc["n"]][6] == 12);   // columns at 16 byte stride
    glDrawArrays(GL_TRIANGLES, 0, 3); CHECK(gUploads == 3);                          // unchanged: not uploaded again
    float t2 = 42; glBufferSubData(GL_UNIFORM_BUFFER_ES3, 12, 4, &t2); glDrawArrays(GL_TRIANGLES, 0, 3); CHECK(gUploads == 6 && gUni[gLoc["t"]][0] == 42);
    glBindBufferRange(GL_UNIFORM_BUFFER_ES3, 3, ub, 16, 64); glDrawArrays(GL_TRIANGLES, 0, 3); CHECK(err() == GL_INVALID_OPERATION);   // range past the end

    // ---- framebuffer blit by textured quad
    reset(); FakeContext* f = context(true); gCur = f; gInt[GL_MAX_VERTEX_ATTRIBS] = 16;
    glBindFramebuffer(GL_READ_FRAMEBUFFER_ES3, 11); glBindFramebuffer(GL_DRAW_FRAMEBUFFER_ES3, 22);
    CHECK(!err() && gInt[GL_FRAMEBUFFER_BINDING] == 22);
    glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING_ES3, &v); CHECK(v == 11);
    f_Viewport(1, 2, 3, 4); gCaps.insert(GL_BLEND); gCaps.insert(GL_SCISSOR_TEST); f_UseProgram(5); f_ActiveTexture(GL_TEXTURE3); gInt[GL_ARRAY_BUFFER_BINDING] = 6;
    gAttr[0].size = 3; gAttr[0].type = GL_SHORT; gAttr[0].stride = 12; gAttr[0].buffer = 6; gAttr[0].ptr = (void*) 8; gAttr[2].enabled = 1;
    glBlitFramebuffer(0, 0, 8, 8, 0, 0, 16, 16, GL_COLOR_BUFFER_BIT, GL_LINEAR);
    CHECK(!err() && gDraws == 1 && gCopyFb == 11);
    CHECK(gInt[GL_FRAMEBUFFER_BINDING] == 22 && gInt[GL_CURRENT_PROGRAM] == 5 && gInt[GL_ACTIVE_TEXTURE] == GL_TEXTURE3 && gInt[GL_ARRAY_BUFFER_BINDING] == 6);
    CHECK(gInt[0x10000] == 1 && gInt[0x10003] == 4 && gCaps.count(GL_BLEND) && gCaps.count(GL_SCISSOR_TEST));
    CHECK(gAttr[0].size == 3 && gAttr[0].type == GL_SHORT && gAttr[0].stride == 12 && gAttr[0].buffer == 6 && gAttr[0].ptr == (void*) 8 && !gAttr[0].enabled && gAttr[2].enabled);
    glBlitFramebuffer(0, 0, 8, 8, 0, 0, 8, 8, GL_DEPTH_BUFFER_BIT, GL_NEAREST); CHECK(err() == GL_INVALID_OPERATION && gDraws == 1);

    // ---- a shader that cannot be translated says so
    GLuint s = f_CreateShader(GL_VERTEX_SHADER); const GLchar* bad = "#version 300 es\nlayout(std140,row_major) uniform B { mat4 m; };\nvoid main(){}\n";
    glShaderSource(s, 1, &bad, 0); char log[256]; GLsizei n = 0; glGetShaderInfoLog(s, sizeof(log), &n, log);
    CHECK(strstr(log, "row_major") != 0 && n == (GLsizei) strlen(log));
    glGetShaderInfoLog(s, 8, &n, log); CHECK(n == 7 && strlen(log) == 7);

    // ---- sync objects
    GLsync y = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE_ES3, 0); CHECK(y && glIsSync(y));
    glWaitSync(y, 0, ~(GLuint64) 0); CHECK(!err()); glWaitSync(y, 0, 5); CHECK(err() == GL_INVALID_VALUE);
    glDeleteSync(y); CHECK(!glIsSync(y) && glClientWaitSync(y, 0, 0) == GL_WAIT_FAILED_ES3 && err() == GL_INVALID_VALUE);

    // ---- a name buffer of size 0 is not written (the Java binding passes a pointer one past its array)
    { char name = 'x'; glGetTransformFeedbackVarying(1, 0, 0, 0, 0, 0, &name); CHECK(name == 'x' && err() == GL_INVALID_OPERATION); }

    // ---- extensions present: whole words only, then looked up
    CHECK(gLookups == 0);

    printf("state: %d checks, %d failed\n", checks, fails);
    return fails != 0;
}
