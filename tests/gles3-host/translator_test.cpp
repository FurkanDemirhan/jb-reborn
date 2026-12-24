// Host test of GLES3stub/shader_translate.inc.  On a Mac the result is also compiled by the system GL as "#version 100" (run.sh).
#define GL_SILENCE_DEPRECATION
#include <OpenGL/OpenGL.h>
#include <OpenGL/gl3.h>
#include <ctype.h>
#include <stdio.h>
#include <stdlib.h>
#include <map>
#include <string>
#include <vector>
#include "shader_translate.inc"

static int fails = 0, checks = 0;
static void check(bool ok, const std::string& what) { checks++; if (!ok) { fails++; printf("FAIL %s\n", what.c_str()); } }
static bool compile(const std::string& src, bool frag, std::string& log) {
    GLuint s = glCreateShader(frag ? GL_FRAGMENT_SHADER : GL_VERTEX_SHADER); const char* p = src.c_str();
    glShaderSource(s, 1, &p, 0); glCompileShader(s); GLint ok = 0; glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    char buf[2048] = ""; glGetShaderInfoLog(s, sizeof(buf), 0, buf); log = buf; glDeleteShader(s); return ok != 0;
}
// wantCompile: the translation must compile.  has / hasNot: '|' separated substrings of the translated source.
static jbrsl::Result run(const char* name, bool frag, const std::string& src, bool wantCompile, const char* has = "", const char* hasNot = "") {
    jbrsl::Result r = jbrsl::translate(src, frag);
    std::string log; bool ok = compile(r.src, frag, log);
    check(ok == wantCompile, std::string(name) + (wantCompile ? " does not compile: " + log : " unexpectedly compiles") + "\n" + r.src);
    for (int neg = 0; neg < 2; neg++) {
        std::string list = neg ? hasNot : has; size_t p = 0;
        while (p < list.size()) {
            size_t e = list.find('|', p); if (e == std::string::npos) e = list.size();
            std::string w = list.substr(p, e - p); p = e + 1;
            check((r.src.find(w) != std::string::npos) != (neg == 1), std::string(name) + (neg ? " still has " : " lacks ") + w + "\n" + r.src);
        }
    }
    return r;
}
// 1-based line of the first occurrence, honouring #line as GLSL ES 1.00 defines it
static int lineOf(const std::string& src, const std::string& what) {
    int line = 1; size_t p = 0;
    while (p < src.size()) {
        size_t e = src.find('\n', p); if (e == std::string::npos) e = src.size();
        std::string l = src.substr(p, e - p); int n;
        if (l.find(what) != std::string::npos) return line;
        if (sscanf(l.c_str(), "#line %d", &n) == 1) line = n + 1; else line++;
        p = e + 1;
    }
    return -1;
}

int main() {
    CGLPixelFormatAttribute a[] = { kCGLPFAOpenGLProfile, (CGLPixelFormatAttribute) kCGLOGLPVersion_3_2_Core, (CGLPixelFormatAttribute) 0 };
    CGLPixelFormatObj pf = 0; GLint n; CGLContextObj c = 0;
    CGLChoosePixelFormat(a, &pf, &n); if (!pf) { printf("no GL context\n"); return 2; }
    CGLCreateContext(pf, 0, &c); CGLSetCurrentContext(c);
    const std::string H = "#version 300 es\n";
    std::string log;
    check(!compile("#version 100\nvoid main(){ gl_Position = vec4(undefinedThing); }", false, log), "compiler sanity: rejects undefined names");

    run("basic vertex", false, H + "layout(location = 0) in vec3 aPos;\nlayout(location=1) in highp vec2 aUv;\nuniform mat4 uMvp;\nout mediump vec2 vUv;\nflat out float vLayer;\n"
        "void main() {\n  vUv = aUv; vLayer = 1.0;\n  gl_Position = uMvp * vec4(aPos, 1.0);\n}\n", true, "#version 100|attribute vec3 aPos|varying mediump vec2 vUv", "layout|flat| in ");
    jbrsl::Result r = run("locations", false, H + "layout(location = 3) in highp vec2 aUv;\nvoid main(){ gl_Position = vec4(aUv,0.,1.); }\n", true);
    check(r.attribLocations.size() == 1 && r.attribLocations[0].first == "aUv" && r.attribLocations[0].second == 3, "attribute location behind a precision qualifier");

    run("basic fragment", true, H + "precision mediump float;\nin vec2 vUv;\nuniform sampler2D uTex;\nout vec4 fragColor;\nvoid main() { fragColor = texture(uTex, vUv); }\n",
        true, "gl_FragData[0] = texture2D(uTex, vUv)", "out vec4|fragColor");
    run("precision on output", true, H + "precision highp float;\nlayout(location = 0) out mediump vec4 o;\nvoid main(){ o = vec4(1.0); }\n", true, "gl_FragData[0] = vec4(1.0)", "#define vec4");
    run("no float precision, #extension stays first", true, H + "#extension GL_ARB_shading_language_100 : warn\nin vec2 v;\nout vec4 c;\nvoid main(){ c = vec4(v.x); }\n", true, "precision highp float");
    run("comments first", true, "// header\n/* more */\n" + H + "precision mediump float;\nout vec4 c; // out vec4 nothing;\n/* in vec3 x; */\nvoid main(){ c = vec4(0.5); }\n", true);
    check(jbrsl::isEs3("// header\n/* m */\n#version 300 es\n"), "isEs3 skips comments");
    check(!jbrsl::isEs3("#version 100\n// 300 es\n") && !jbrsl::isEs3("#version 310 es\n") && !jbrsl::isEs3("void main(){}"), "isEs3 rejects others");
    run("member named like the output", true, H + "precision mediump float;\nstruct L { vec3 color; };\nuniform L l;\nout vec4 color;\nvoid main(){ color = vec4(l.color, 1.0); }\n", true, "l.color|vec3 color; }");
    run("outputs in branches", true, H + "precision mediump float;\n#ifdef A\nout vec4 a;\n#else\nout vec4 b;\n#endif\nvoid main(){\n#ifdef A\n a = vec4(1.);\n#else\n b = vec4(0.);\n#endif\n}\n", true, "", "gl_FragData[1]");
    run("macro with texture", true, H + "precision mediump float;\n#define SAMPLE(t, uv) texture(t, uv) // c\n#define HALF 0.5\nuniform sampler2D s;\nout vec4 o;\nvoid main(){ o = SAMPLE(s, vec2(HALF)); }\n", true, "texture2D(t, uv)");
    run("cube map and lod", false, H + "uniform samplerCube env;\nuniform sampler2D s;\nout vec4 v;\nvoid main(){ v = texture(env, vec3(1.)) + textureLod(s, vec2(0.), 0.0); gl_Position = v; }\n", true, "textureCube(env|texture2DLod(s");
    run("round trunc uint", true, H + "precision mediump float;\nuniform uint n;\nuniform uvec2 sz;\nout vec4 o;\nvoid main(){ uint k = 2u + n; o = vec4(round(1.5), trunc(-1.5), float(k), float(sz.x)); }\n", true, "uniform int n|uniform ivec2 sz", "2u|uint|uvec");

    // uniform blocks
    r = run("block, no instance name", false, H + "layout(std140) uniform Camera {\n  mat4 view;\n  highp vec3 eye;\n  float time;\n  vec2 size[2];\n  mat3 nrm;\n};\n"
        "layout(location=0) in vec4 p;\nvoid main(){ gl_Position = view * p + vec4(eye, time) + vec4(size[1], nrm[0].xy); }\n", true, "uniform JBR_P mat4 view;|uniform highp vec3 eye;", "Camera {");
    check(r.blocks.size() == 1 && r.blocks[0].name == "Camera", "one block");
    if (r.blocks.size() == 1) {
        const std::vector<jbrsl::Member>& m = r.blocks[0].members;
        const char* names[] = { "view", "eye", "time", "size[0]", "size[1]", "nrm" }; const int offs[] = { 0, 64, 76, 80, 96, 112 };
        check(m.size() == 6, "member count");
        for (size_t i = 0; i < m.size() && i < 6; i++) check(m[i].name == names[i] && m[i].offset == offs[i], std::string("std140 offset of ") + names[i]);
        check(r.blocks[0].size == 160, "block size 160");
    }
    r = run("block with instance, structs, arrays", true, H + "precision mediump float;\n#define N 2\nstruct Light { vec3 pos; float range; vec4 color; };\n"
        "layout(std140) uniform Lights {\n  Light l[N];\n  int count;\n  bool on;\n  mat4 bones[3];\n} u;\nout vec4 o;\n"
        "void main(){ o = u.on ? u.l[1].color * float(u.count) + vec4(u.l[0].pos, u.l[0].range) + u.bones[2][0] : vec4(0.); }\n",
        true, "uniform jbrB_Lights u;|struct jbrB_Lights {");
    if (r.blocks.size() == 1) {
        const std::vector<jbrsl::Member>& m = r.blocks[0].members;
        check(m.size() == 9, "member count with structs");
        if (m.size() == 9) {
            check(m[0].name == "u.l[0].pos" && m[0].offset == 0 && m[1].offset == 12 && m[2].offset == 16 && m[3].name == "u.l[1].pos" && m[3].offset == 32, "struct offsets");
            check(m[6].name == "u.count" && m[6].offset == 64 && m[7].offset == 68 && m[8].name == "u.bones" && m[8].offset == 80 && m[8].count == 3, "int/bool/matrix array offsets");
        }
        check(r.blocks[0].size == 272, "block size 272");
    } else check(false, "one Lights block");
    run("layout orders", false, H + "layout(std140) uniform;\nlayout(shared, column_major) uniform B { vec4 a; };\nlayout( location = 0 ) flat out highp vec4 v;\nin layout_dummy;\nvoid main(){ v = a; }\n", false);
    run("layout orders ok", false, H + "layout(std140) uniform;\nlayout(column_major, std140) uniform B { vec4 a; };\nsmooth centroid out highp vec4 v;\nvoid main(){ v = a; gl_Position = a; }\n", true);

    // IDs
    r = run("instance and vertex id", false, H + "uniform vec2 off[4];\nvoid main(){ float x = float((gl_VertexID << 0)); gl_Position = vec4(off[gl_InstanceID], x, 1.0); }\n", false);
    check(r.notes.find("shift") != std::string::npos, "shift is noted");
    r = run("instance and vertex id ok", false, H + "uniform vec2 off[4];\nvoid main(){ float x = float(gl_VertexID); gl_Position = vec4(off[gl_InstanceID] + x, 0.0, 1.0); }\n",
        true, "uniform int jbr_InstanceID;|attribute float jbr_VertexID;|int(jbr_VertexID)", "gl_InstanceID|gl_VertexID");
    check(r.instanceId && r.vertexId, "id flags");

    r = run("integer attributes", false, H + "layout(location=2) in mediump uvec4 joints;\nin int id;\nuniform mat4 bones[4];\n"
        "void main(){ gl_Position = bones[joints.x] * vec4(float(id), float(joints[1]), 0.0, 1.0); }\n", true,
        "attribute vec4 jbr_a_joints;|attribute float jbr_a_id;|ivec4(jbr_a_joints).x|int(jbr_a_id)", "uvec");
    check(r.notes.empty() && r.attribLocations.size() == 1 && r.attribLocations[0].first == "jbr_a_joints", "integer attribute location");

    run("three.js style fragment header", true, H + "#define varying in\nlayout(location = 0) out highp vec4 pc_fragColor;\n#define gl_FragColor pc_fragColor\n#define texture2D texture\n#define textureCube texture\n"
        "precision highp float;\nvarying vec2 vUv;\nuniform sampler2D map;\nuniform samplerCube env;\nvoid main(){ gl_FragColor = texture2D(map, vUv) + textureCube(env, vec3(vUv,1.)); }\n", true,
        "varying vec2 vUv;|gl_FragColor = texture2D(map, vUv)", "#define");
    run("three.js style vertex header", false, H + "#define attribute in\n#define varying out\n#define texture2D texture\nattribute vec3 position;\nvarying vec2 vUv;\nvoid main(){ vUv = position.xy; gl_Position = vec4(position, 1.); }\n",
        true, "attribute vec3 position;|varying vec2 vUv;", "#define");

    run("number suffixes", true, H + "precision mediump float;\nout vec4 o;\nvoid main(){ int h = 0xFF; o = vec4(1.0f, 2.5e-1F, float(h), 1.f); }\n", true, "1.0, 2.5e-1,|0xFF", "1.0f");

    // line numbers survive the prelude, blocks and removed declarations
    std::string src = H + "// c\nlayout(std140) uniform B {\n  vec4 a;\n  vec4 b;\n};\nout vec4\n  o;\nvoid main(){\n  o = a + MARK;\n}\n";
    r = jbrsl::translate(src, true);
    check(lineOf(r.src, "MARK") == 10, "line number kept: got " + std::string(1, '0' + lineOf(r.src, "MARK") % 10) + "\n" + r.src);
    r = jbrsl::translate(H + "#extension GL_EXT_shader_texture_lod : enable\nuniform sampler2D s;\nin vec2 v;\nout vec4 o;\nvoid main(){\n  o = textureLod(s, v, 0.0) + MARK;\n}\n", true);
    check(lineOf(r.src, "MARK") == 7, "line number kept with #extension\n" + r.src);

    // things that must fail, with a reason
    r = run("texelFetch through a parameter", true, H + "precision mediump float;\nuniform sampler2D s;\nout vec4 o;\nvec4 f(sampler2D t){ return texelFetch(t, ivec2(0), 0); }\nvoid main(){ o = f(s); }\n", false);
    check(r.notes.find("texelFetch") != std::string::npos, "texelFetch noted");
    r = run("texelFetch and textureSize", true, H + "precision mediump float;\nuniform highp sampler2D data;\nuniform int i;\nout vec4 o;\n"
        "void main(){ ivec2 s = textureSize(data, 0); o = texelFetch(data, ivec2(i - (i / s.x) * s.x, i / s.x), 0) + vec4(textureSize(data, i).x); }\n",
        true, "jbr_fetch(data, jbr_size_data, ivec2(|jbr_tsize(jbr_size_data, 0)|uniform JBR_P ivec2 jbr_size_data;", "texelFetch|textureSize");
    check(r.sized.size() == 1 && r.sized[0] == "data" && r.notes.empty(), "one sized sampler, no notes");
    r = run("texelFetch from a mip level", true, H + "precision mediump float;\nuniform sampler2D s;\nout vec4 o;\nvoid main(){ o = texelFetch(s, ivec2(0), 1); }\n", false);
    check(r.sized.empty() && r.notes.find("texelFetch") != std::string::npos, "mip fetch noted");
    run("output array", true, H + "precision mediump float;\nlayout(location = 0) out vec4 c[1];\nvoid main(){ c[0] = vec4(1.); }\n", true, "gl_FragData[0] = vec4(1.)");
    run("inactive ES3 code is fine", true, H + "precision mediump float;\nuniform sampler2D s;\nout vec4 o;\n#ifdef HIGH_END\nvec4 f(){ return texelFetch(s, ivec2(0), 0); }\n#endif\nvoid main(){ o = vec4(1.); }\n", true);
    r = run("row_major", false, H + "layout(std140, row_major) uniform B { mat4 m; };\nvoid main(){ gl_Position = m[0]; }\n", false, "#error");
    check(!r.error.empty(), "row_major error text");
    r = run("block array", false, H + "layout(std140) uniform B { vec4 v; } b[2];\nvoid main(){ gl_Position = b[0].v; }\n", false, "#error");
    check(!r.error.empty(), "block array error text");
    r = run("non square", false, H + "layout(std140) uniform B { mat4x3 m; };\nvoid main(){ gl_Position = vec4(m[0],1.); }\n", false, "#error");
    check(!r.error.empty(), "non square error text");
    r = run("integer varying", false, H + "flat out int id;\nvoid main(){ id = 1; gl_Position = vec4(0.); }\n", false);
    check(!r.notes.empty(), "integer varying noted");

    // malformed input must not crash
    const char* junk[] = { "#version 300 es\nuniform B {", "#version 300 es\nlayout(", "#version 300 es\nout", "#version 300 es\nin", "#version 300 es\nout vec4",
                           "#version 300 es\n#define", "#version 300 es\nuniform B { vec4 a[", "#version 300 es\nstruct", "#version 300 es\n/*", "#version 300 es\nprecision", "#" , "" };
    for (size_t i = 0; i < sizeof(junk) / sizeof(junk[0]); i++) { jbrsl::translate(junk[i], i & 1); jbrsl::translate(junk[i], !(i & 1)); checks++; }

    // every prefix and every one-character deletion of a shader that uses everything (under ASan/UBSan)
    const std::string all = H + "#define IN in\n#define N 2\nstruct S { vec3 a[N]; };\nlayout(std140, column_major) uniform B { S s[2]; mat4 m; } b;\n"
        "layout(location = 1) in uvec4 j;\nuniform highp sampler2D d;\nout vec4 o[2];\nvoid main(){ o[0] = texelFetch(d, ivec2(j), 0) + vec4(textureSize(d, 1), 1.0f, float(gl_VertexID)); /* c */ }\n";
    for (size_t i = 0; i <= all.size(); i++) {
        jbrsl::translate(all.substr(0, i), i & 1);
        std::string cut = all; if (i < cut.size()) cut.erase(i, 1);
        jbrsl::translate(cut, false); jbrsl::translate(cut, true);
    }
    checks++;

    // hostile nesting of struct arrays that emit no members must finish (was 4096^4 iterations)
    jbrsl::translate(H + "struct A { float f; }; struct E {}; struct F { E e[4096]; }; struct G { F f[4096]; }; struct I { G g[4096]; };\n"
        "layout(std140) uniform B { I i[4096]; };\nvoid main(){ }\n", false);
    jbrsl::translate(H + "struct A { mat2x3 m; }; struct F { A a[4096]; }; struct G { F f[4096]; }; struct I { G g[4096]; };\n"
        "layout(std140) uniform B { I i[4096]; };\nvoid main(){ }\n", false);
    checks++;

    printf("translator: %d checks, %d failed\n", checks, fails);
    return fails != 0;
}
