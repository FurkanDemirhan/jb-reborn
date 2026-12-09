/* jbr [ART R2]: C99 completeness for libc++ on bionic 4.2.2 (long double == double on ARM). Force-included (-include) into the private ART/libc++ build only. */
#ifndef JBR_C99_COMPAT_H
#define JBR_C99_COMPAT_H
#ifdef __cplusplus
#ifdef signgam
extern "C" { extern int signgam; }   /* StrictMath renames fdlibm's signgam; keep C linkage consistent */
#endif
#endif
#include <math.h>
#include <stdlib.h>
#include <wchar.h>
#include <wctype.h>
#include <ctype.h>
#include <errno.h>
#include <unistd.h>
#ifndef __SIGRTMIN
#define __SIGRTMIN 32
#endif
#ifndef CAP_BLOCK_SUSPEND
#define CAP_BLOCK_SUSPEND 36
#endif
#include <sys/types.h>
#ifdef __cplusplus
extern "C" {
#endif
int posix_fallocate64(int fd, off64_t offset, off64_t len);   /* compat64.c */
typedef float float_t;
typedef double double_t;
static inline double log2(double x) { return log(x) / 0.69314718055994530942; }
static inline long double nanl(const char* t) { return __builtin_nan(t); }
static inline void _Exit(int c) { _exit(c); }
#ifndef _CTYPE_U
#define _CTYPE_U 0x01
#define _CTYPE_L 0x02
#define _CTYPE_D 0x04
#define _CTYPE_S 0x08
#define _CTYPE_P 0x10
#define _CTYPE_C 0x20
#define _CTYPE_X 0x40
#define _CTYPE_B 0x80
#define _CTYPE_R (_CTYPE_P|_CTYPE_U|_CTYPE_L|_CTYPE_D|_CTYPE_B)
#define _CTYPE_A (_CTYPE_L|_CTYPE_U|_CTYPE_B)
#define _CTYPE_N _CTYPE_D
#endif
static inline long double sinl(long double x) { return sin((double)x); }
static inline long double cosl(long double x) { return cos((double)x); }
static inline long double tanl(long double x) { return tan((double)x); }
static inline long double asinl(long double x) { return asin((double)x); }
static inline long double acosl(long double x) { return acos((double)x); }
static inline long double atanl(long double x) { return atan((double)x); }
static inline long double sinhl(long double x) { return sinh((double)x); }
static inline long double coshl(long double x) { return cosh((double)x); }
static inline long double tanhl(long double x) { return tanh((double)x); }
static inline long double asinhl(long double x) { return asinh((double)x); }
static inline long double acoshl(long double x) { return acosh((double)x); }
static inline long double atanhl(long double x) { return atanh((double)x); }
static inline long double expl(long double x) { return exp((double)x); }
static inline long double exp2l(long double x) { return exp2((double)x); }
static inline long double expm1l(long double x) { return expm1((double)x); }
static inline long double logl(long double x) { return log((double)x); }
static inline long double log2l(long double x) { return log2((double)x); }
static inline long double log10l(long double x) { return log10((double)x); }
static inline long double log1pl(long double x) { return log1p((double)x); }
static inline long double logbl(long double x) { return logb((double)x); }
static inline long double sqrtl(long double x) { return sqrt((double)x); }
static inline long double cbrtl(long double x) { return cbrt((double)x); }
static inline long double erfl(long double x) { return erf((double)x); }
static inline long double erfcl(long double x) { return erfc((double)x); }
static inline long double lgammal(long double x) { return lgamma((double)x); }
static inline long double tgammal(long double x) { return tgamma((double)x); }
static inline long double rintl(long double x) { return rint((double)x); }
static inline long double nearbyintl(long double x) { return nearbyint((double)x); }
static inline long double atan2l(long double x, long double y) { return atan2((double)x, (double)y); }
static inline long double fmodl(long double x, long double y) { return fmod((double)x, (double)y); }
static inline long double hypotl(long double x, long double y) { return hypot((double)x, (double)y); }
static inline long double powl(long double x, long double y) { return pow((double)x, (double)y); }
static inline long double remainderl(long double x, long double y) { return remainder((double)x, (double)y); }
static inline long double modfl(long double x, long double* ip) { double i; double r = modf((double)x, &i); *ip = i; return r; }
static inline long double remquol(long double x, long double y, int* q) { return remquo((double)x, (double)y, q); }
static inline long lrintl(long double x) { return lrint((double)x); }
static inline long long llrintl(long double x) { return llrint((double)x); }
static inline float log2f(float x) { return (float)log2((double)x); }
static inline int iswblank(wint_t c) { return c == L' ' || c == L'\t'; }
static inline long double strtold(const char* s, char** e) { return strtod(s, e); }
static inline float wcstof(const wchar_t* s, wchar_t** e) { return (float)wcstod(s, e); }
static inline long double wcstold(const wchar_t* s, wchar_t** e) { return wcstod(s, e); }
static inline long long wcstoll(const wchar_t* s, wchar_t** e, int b) { return (long long)wcstol(s, e, b); }
static inline unsigned long long wcstoull(const wchar_t* s, wchar_t** e, int b) { return (unsigned long long)wcstoul(s, e, b); }
size_t wcsnrtombs(char* dst, const wchar_t** src, size_t nwc, size_t len, mbstate_t* ps);
size_t mbsnrtowcs(wchar_t* dst, const char** src, size_t nms, size_t len, mbstate_t* ps);
static inline int vfwscanf(void* f, const wchar_t* fmt, __builtin_va_list ap) { errno = ENOSYS; return -1; }
static inline int vswscanf(const wchar_t* s, const wchar_t* fmt, __builtin_va_list ap) { errno = ENOSYS; return -1; }
static inline int vwscanf(const wchar_t* fmt, __builtin_va_list ap) { errno = ENOSYS; return -1; }
#ifdef __cplusplus
}
#endif
#endif
