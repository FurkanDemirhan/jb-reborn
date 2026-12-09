/* jbr [libc compat, API 21-29]: the *_l (locale_t) functions of Android 10's libc. The 4.2.2 libc has a single "C/UTF-8" locale, so every locale argument is ignored. */
#include <ctype.h>
#include <wctype.h>
#include <wchar.h>
#include <string.h>
#include <strings.h>
#include <stdlib.h>
#include <stdio.h>
#include <errno.h>
typedef int nl_item;
#include <time.h>

typedef void* jbr_locale_t;

/* wide -> ASCII helper for the wcsto* functions that 4.2.2 does not have (stops at the first non-ASCII wchar) */
static size_t jbr_narrow(const wchar_t* w, char* out, size_t cap) {
    size_t i = 0;
    while (w[i] && w[i] < 128 && i + 1 < cap) { out[i] = (char) w[i]; i++; }
    out[i] = 0;
    return i;
}
int iswblank(wint_t c) { return c == ' ' || c == '\t' || iswspace(c) && c != '\n' && c != '\r' && c != 0x0b && c != 0x0c; }
long long wcstoll(const wchar_t* s, wchar_t** e, int b) {
    char buf[128], *end; jbr_narrow(s, buf, sizeof(buf)); long long v = strtoll(buf, &end, b);
    if (e) *e = (wchar_t*) s + (end - buf); return v;
}
unsigned long long wcstoull(const wchar_t* s, wchar_t** e, int b) {
    char buf[128], *end; jbr_narrow(s, buf, sizeof(buf)); unsigned long long v = strtoull(buf, &end, b);
    if (e) *e = (wchar_t*) s + (end - buf); return v;
}
float wcstof(const wchar_t* s, wchar_t** e) {
    char buf[128], *end; jbr_narrow(s, buf, sizeof(buf)); float v = strtof(buf, &end);
    if (e) *e = (wchar_t*) s + (end - buf); return v;
}

#define CTYPE_L(name) int name##_l(int c, jbr_locale_t l) { (void) l; return name(c); }
CTYPE_L(isalnum) CTYPE_L(isalpha) CTYPE_L(isblank) CTYPE_L(iscntrl) CTYPE_L(isdigit) CTYPE_L(isgraph) CTYPE_L(islower)
CTYPE_L(isprint) CTYPE_L(ispunct) CTYPE_L(isspace) CTYPE_L(isupper) CTYPE_L(isxdigit) CTYPE_L(tolower) CTYPE_L(toupper)
int _tolower(int c) { return (c >= 'A' && c <= 'Z') ? c + 32 : c; }
int _toupper(int c) { return (c >= 'a' && c <= 'z') ? c - 32 : c; }

#define WCTYPE_L(name) int name##_l(wint_t c, jbr_locale_t l) { (void) l; return name(c); }
WCTYPE_L(iswalnum) WCTYPE_L(iswalpha) WCTYPE_L(iswblank) WCTYPE_L(iswcntrl) WCTYPE_L(iswdigit) WCTYPE_L(iswgraph) WCTYPE_L(iswlower)
WCTYPE_L(iswprint) WCTYPE_L(iswpunct) WCTYPE_L(iswspace) WCTYPE_L(iswupper) WCTYPE_L(iswxdigit)
wint_t towlower_l(wint_t c, jbr_locale_t l) { (void) l; return towlower(c); }
wint_t towupper_l(wint_t c, jbr_locale_t l) { (void) l; return towupper(c); }
int iswctype_l(wint_t c, wctype_t t, jbr_locale_t l) { (void) l; return iswctype(c, t); }
wctype_t wctype_l(const char* n, jbr_locale_t l) { (void) l; return wctype(n); }
wctrans_t wctrans(const char* n) { if (!strcmp(n, "tolower")) return (wctrans_t) 1; if (!strcmp(n, "toupper")) return (wctrans_t) 2; return (wctrans_t) 0; }
wctrans_t wctrans_l(const char* n, jbr_locale_t l) { (void) l; return wctrans(n); }
wint_t towctrans(wint_t c, wctrans_t t) { return (int) t == 1 ? towlower(c) : (int) t == 2 ? towupper(c) : c; }
wint_t towctrans_l(wint_t c, wctrans_t t, jbr_locale_t l) { (void) l; return towctrans(c, t); }

int strcasecmp_l(const char* a, const char* b, jbr_locale_t l) { (void) l; return strcasecmp(a, b); }
int strncasecmp_l(const char* a, const char* b, size_t n, jbr_locale_t l) { (void) l; return strncasecmp(a, b, n); }
long strtol_l(const char* s, char** e, int b, jbr_locale_t l) { (void) l; return strtol(s, e, b); }
unsigned long strtoul_l(const char* s, char** e, int b, jbr_locale_t l) { (void) l; return strtoul(s, e, b); }
long long strtoll_l(const char* s, char** e, int b, jbr_locale_t l) { (void) l; return strtoll(s, e, b); }
unsigned long long strtoull_l(const char* s, char** e, int b, jbr_locale_t l) { (void) l; return strtoull(s, e, b); }
double strtod_l(const char* s, char** e, jbr_locale_t l) { (void) l; return strtod(s, e); }
float strtof_l(const char* s, char** e, jbr_locale_t l) { (void) l; return strtof(s, e); }
long double strtold_l(const char* s, char** e, jbr_locale_t l) { (void) l; return strtod(s, e); }
long long strtoq(const char* s, char** e, int b) { return strtoll(s, e, b); }
unsigned long long strtouq(const char* s, char** e, int b) { return strtoull(s, e, b); }
char* strerror_l(int e, jbr_locale_t l) { (void) l; return strerror(e); }
int wcscasecmp_l(const wchar_t* a, const wchar_t* b, jbr_locale_t l) { (void) l; return wcscasecmp(a, b); }
int wcsncasecmp_l(const wchar_t* a, const wchar_t* b, size_t n, jbr_locale_t l) { (void) l; return wcsncasecmp(a, b, n); }
long wcstol_l(const wchar_t* s, wchar_t** e, int b, jbr_locale_t l) { (void) l; return wcstol(s, e, b); }
unsigned long wcstoul_l(const wchar_t* s, wchar_t** e, int b, jbr_locale_t l) { (void) l; return wcstoul(s, e, b); }
long long wcstoll_l(const wchar_t* s, wchar_t** e, int b, jbr_locale_t l) { (void) l; return wcstoll(s, e, b); }
unsigned long long wcstoull_l(const wchar_t* s, wchar_t** e, int b, jbr_locale_t l) { (void) l; return wcstoull(s, e, b); }
double wcstod_l(const wchar_t* s, wchar_t** e, jbr_locale_t l) { (void) l; return wcstod(s, e); }
float wcstof_l(const wchar_t* s, wchar_t** e, jbr_locale_t l) { (void) l; return wcstof(s, e); }
long double wcstold_l(const wchar_t* s, wchar_t** e, jbr_locale_t l) { (void) l; return wcstod(s, e); }
intmax_t wcstoimax(const wchar_t* s, wchar_t** e, int b) { return wcstoll(s, e, b); }
uintmax_t wcstoumax(const wchar_t* s, wchar_t** e, int b) { return wcstoull(s, e, b); }
size_t wcsftime_l(wchar_t* w, size_t n, const wchar_t* f, const struct tm* t, jbr_locale_t l) { (void) l; return wcsftime(w, n, f, t); }
char* strptime_l(const char* s, const char* f, struct tm* t, jbr_locale_t l) { (void) l; return strptime(s, f, t); }

char* nl_langinfo(nl_item item) {
    switch (item) {
    case 14: return (char*) "UTF-8";                       /* CODESET */
    case 0x10000: return (char*) ".";                      /* RADIXCHAR */
    case 0x10001: return (char*) "";                       /* THOUSEP */
    case 0x20000: return (char*) "%a %b %e %H:%M:%S %Y";   /* D_T_FMT */
    case 0x20001: return (char*) "%m/%d/%y";               /* D_FMT */
    case 0x20002: return (char*) "%H:%M:%S";               /* T_FMT */
    case 0x20003: return (char*) "%I:%M:%S %p";            /* T_FMT_AMPM */
    case 0x50000: return (char*) "^[yY]";                  /* YESEXPR */
    case 0x50001: return (char*) "^[nN]";                  /* NOEXPR */
    default: return (char*) "";
    }
}
char* nl_langinfo_l(nl_item item, jbr_locale_t l) { (void) l; return nl_langinfo(item); }

int mblen(const char* s, size_t n) { return s == NULL ? 0 : (int) mbrlen(s, n, NULL) == -2 ? -1 : (int) mbrlen(s, n, NULL); }
int wctomb(char* s, wchar_t w) { if (!s) return 0; mbstate_t st; memset(&st, 0, sizeof(st)); size_t r = wcrtomb(s, w, &st); return r == (size_t) -1 ? -1 : (int) r; }
wchar_t* wmempcpy(wchar_t* d, const wchar_t* s, size_t n) { return wmemcpy(d, s, n) + n; }
