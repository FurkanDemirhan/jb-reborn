/* jbr [libc compat, API 28]: iconv for the charsets native apps ask for in practice: UTF-8, ASCII, ISO-8859-1, UTF-16 LE/BE, UCS-2, UTF-32 LE/BE, WCHAR_T. Anything else fails with EINVAL (callers fall back). */
#include <ctype.h>
#include <errno.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

typedef struct { int from, to; int ignore, translit; } jbr_cd;
enum { C_UTF8, C_ASCII, C_LATIN1, C_U16LE, C_U16BE, C_U32LE, C_U32BE };

static int jbr_charset(const char* n, int* ignore, int* translit) {
    char b[32]; size_t i = 0; *ignore = *translit = 0;
    for (; n[i] && n[i] != '/' && i < sizeof(b) - 1; i++) b[i] = (char) toupper((unsigned char) n[i]); b[i] = 0;
    const char* r = n + i; if (strstr(r, "IGNORE")) *ignore = 1; if (strstr(r, "TRANSLIT")) *translit = 1;
    if (!strcmp(b, "UTF-8") || !strcmp(b, "UTF8")) return C_UTF8;
    if (!strcmp(b, "ASCII") || !strcmp(b, "US-ASCII") || !strcmp(b, "ANSI_X3.4-1968") || !strcmp(b, "646")) return C_ASCII;
    if (!strcmp(b, "ISO-8859-1") || !strcmp(b, "ISO8859-1") || !strcmp(b, "LATIN1") || !strcmp(b, "ISO_8859-1")) return C_LATIN1;
    if (!strcmp(b, "UTF-16LE") || !strcmp(b, "UTF-16") || !strcmp(b, "UCS-2LE") || !strcmp(b, "UCS-2") || !strcmp(b, "UCS2")) return C_U16LE;
    if (!strcmp(b, "UTF-16BE") || !strcmp(b, "UCS-2BE")) return C_U16BE;
    if (!strcmp(b, "UTF-32LE") || !strcmp(b, "UTF-32") || !strcmp(b, "UCS-4LE") || !strcmp(b, "WCHAR_T") || !strcmp(b, "UCS-4")) return C_U32LE;
    if (!strcmp(b, "UTF-32BE") || !strcmp(b, "UCS-4BE")) return C_U32BE;
    return -1;
}
void* iconv_open(const char* to, const char* from) {
    int i1, t1, i2, t2; int f = jbr_charset(from, &i1, &t1), t = jbr_charset(to, &i2, &t2);
    if (f < 0 || t < 0) { errno = EINVAL; return (void*) -1; }
    jbr_cd* cd = malloc(sizeof(*cd)); if (!cd) return (void*) -1; cd->from = f; cd->to = t; cd->ignore = i2; cd->translit = t2; return cd;
}
int iconv_close(void* c) { free(c); return 0; }

/* returns bytes consumed, 0 = incomplete input, -1 = invalid */
static int jbr_decode(int cs, const unsigned char* p, size_t n, uint32_t* cp) {
    if (n == 0) return 0;
    switch (cs) {
    case C_ASCII: if (p[0] > 127) return -1; *cp = p[0]; return 1;
    case C_LATIN1: *cp = p[0]; return 1;
    case C_UTF8: {
        unsigned c = p[0]; int len = c < 0x80 ? 1 : (c >> 5) == 6 ? 2 : (c >> 4) == 14 ? 3 : (c >> 3) == 30 ? 4 : 0; if (!len) return -1;
        if (n < (size_t) len) return 0; uint32_t v = len == 1 ? c : c & (0xff >> (len + 1));
        for (int i = 1; i < len; i++) { if ((p[i] & 0xc0) != 0x80) return -1; v = (v << 6) | (p[i] & 0x3f); } *cp = v; return len;
    }
    case C_U16LE: case C_U16BE: {
        if (n < 2) return 0; uint32_t u = cs == C_U16LE ? p[0] | (p[1] << 8) : (p[0] << 8) | p[1];
        if (u >= 0xd800 && u < 0xdc00) { if (n < 4) return 0; uint32_t l = cs == C_U16LE ? p[2] | (p[3] << 8) : (p[2] << 8) | p[3]; if (l < 0xdc00 || l > 0xdfff) return -1; *cp = 0x10000 + ((u - 0xd800) << 10) + (l - 0xdc00); return 4; }
        *cp = u; return 2;
    }
    case C_U32LE: if (n < 4) return 0; *cp = p[0] | (p[1] << 8) | (p[2] << 16) | ((uint32_t) p[3] << 24); return 4;
    case C_U32BE: if (n < 4) return 0; *cp = (uint32_t) p[0] << 24 | (p[1] << 16) | (p[2] << 8) | p[3]; return 4;
    }
    return -1;
}
/* returns bytes written, -1 = unrepresentable, -2 = no room */
static int jbr_encode(int cs, uint32_t cp, unsigned char* o, size_t room) {
    switch (cs) {
    case C_ASCII: if (cp > 127) return -1; if (!room) return -2; o[0] = (unsigned char) cp; return 1;
    case C_LATIN1: if (cp > 255) return -1; if (!room) return -2; o[0] = (unsigned char) cp; return 1;
    case C_UTF8: {
        if (cp < 0x80) { if (room < 1) return -2; o[0] = (unsigned char) cp; return 1; }
        if (cp < 0x800) { if (room < 2) return -2; o[0] = 0xc0 | (cp >> 6); o[1] = 0x80 | (cp & 0x3f); return 2; }
        if (cp < 0x10000) { if (room < 3) return -2; o[0] = 0xe0 | (cp >> 12); o[1] = 0x80 | ((cp >> 6) & 0x3f); o[2] = 0x80 | (cp & 0x3f); return 3; }
        if (cp > 0x10ffff) return -1; if (room < 4) return -2;
        o[0] = 0xf0 | (cp >> 18); o[1] = 0x80 | ((cp >> 12) & 0x3f); o[2] = 0x80 | ((cp >> 6) & 0x3f); o[3] = 0x80 | (cp & 0x3f); return 4;
    }
    case C_U16LE: case C_U16BE: {
        uint32_t u[2]; int n = 1; if (cp >= 0x10000) { cp -= 0x10000; u[0] = 0xd800 + (cp >> 10); u[1] = 0xdc00 + (cp & 0x3ff); n = 2; } else u[0] = cp;
        if (room < (size_t) n * 2) return -2;
        for (int i = 0; i < n; i++) { if (cs == C_U16LE) { o[2 * i] = u[i] & 0xff; o[2 * i + 1] = u[i] >> 8; } else { o[2 * i] = u[i] >> 8; o[2 * i + 1] = u[i] & 0xff; } } return n * 2;
    }
    case C_U32LE: if (room < 4) return -2; o[0] = cp & 0xff; o[1] = (cp >> 8) & 0xff; o[2] = (cp >> 16) & 0xff; o[3] = cp >> 24; return 4;
    case C_U32BE: if (room < 4) return -2; o[3] = cp & 0xff; o[2] = (cp >> 8) & 0xff; o[1] = (cp >> 16) & 0xff; o[0] = cp >> 24; return 4;
    }
    return -1;
}
size_t iconv(void* c, char** in, size_t* inleft, char** out, size_t* outleft) {
    jbr_cd* cd = c; size_t irrev = 0;
    if (!in || !*in) return 0;   /* reset state: stateless */
    while (*inleft > 0) {
        uint32_t cp; int used = jbr_decode(cd->from, (const unsigned char*) *in, *inleft, &cp);
        if (used == 0) { errno = EINVAL; return (size_t) -1; }
        if (used < 0) { if (cd->ignore) { (*in)++; (*inleft)--; continue; } errno = EILSEQ; return (size_t) -1; }
        unsigned char tmp[8]; int w = jbr_encode(cd->to, cp, tmp, sizeof(tmp));
        if (w == -1) { if (cd->translit) { w = jbr_encode(cd->to, '?', tmp, sizeof(tmp)); irrev++; } else if (cd->ignore) { *in += used; *inleft -= used; continue; } else { errno = EILSEQ; return (size_t) -1; } }
        if (w < 0 || (size_t) w > *outleft) { errno = E2BIG; return (size_t) -1; }
        memcpy(*out, tmp, w); *out += w; *outleft -= w; *in += used; *inleft -= used;
    }
    return irrev;
}
