/* jbr [libm compat, API 21-29]: long double (== double on ARM), C99 complex and <fenv.h> functions that the 4.2.2 libm lacks. */
#include <math.h>
#include <stdint.h>

#define LD long double

LD acoshl(LD x) { return acosh(x); }
LD asinhl(LD x) { return asinh(x); }
LD atanhl(LD x) { return atanh(x); }
LD cbrtl(LD x) { return cbrt(x); }
LD erfcl(LD x) { return erfc(x); }
LD erfl(LD x) { return erf(x); }
LD exp2l(LD x) { return exp2(x); }
LD expm1l(LD x) { return expm1(x); }
LD lgammal(LD x) { return lgamma(x); }
LD log10l(LD x) { return log10(x); }
LD log1pl(LD x) { return log1p(x); }
LD logbl(LD x) { return logb(x); }
LD nearbyintl(LD x) { return nearbyint(x); }
LD rintl(LD x) { return rint(x); }
LD tgammal(LD x) { return tgamma(x); }
LD acosl(LD x) { return acos(x); }
LD asinl(LD x) { return asin(x); }
LD atanl(LD x) { return atan(x); }
LD coshl(LD x) { return cosh(x); }
LD cosl(LD x) { return cos(x); }
LD expl(LD x) { return exp(x); }
LD logl(LD x) { return log(x); }
LD sinhl(LD x) { return sinh(x); }
LD sinl(LD x) { return sin(x); }
LD sqrtl(LD x) { return sqrt(x); }
LD tanhl(LD x) { return tanh(x); }
LD tanl(LD x) { return tan(x); }
LD atan2l(LD x, LD y) { return atan2(x, y); }
LD hypotl(LD x, LD y) { return hypot(x, y); }
LD fmodl(LD x, LD y) { return fmod(x, y); }
LD nextafterl(LD x, LD y) { return nextafter(x, y); }
LD remainderl(LD x, LD y) { return remainder(x, y); }
LD powl(LD x, LD y) { return pow(x, y); }
LD frexpl(LD x, int* e) { return frexp(x, e); }
LD modfl(LD x, LD* i) { double d; double r = modf(x, &d); *i = d; return r; }
LD remquol(LD x, LD y, int* q) { return remquo(x, y, q); }
LD fmal(LD x, LD y, LD z) { return fma(x, y, z); }
LD lgammal_r(LD x, int* s) { return lgamma_r(x, s); }
long lrintl(LD x) { return lrint(x); }
long long llrintl(LD x) { return llrint(x); }
LD significandl(LD x) { return significand(x); }
double nexttoward(double x, LD y) { return nextafter(x, y); }
LD nexttowardl(LD x, LD y) { return nextafter(x, y); }


#undef complex
typedef double _Complex jbr_dc;
static jbr_dc jbr_mk(double r, double i) { jbr_dc z; __real__ z = r; __imag__ z = i; return z; }
#define RE(z) __real__ (z)
#define IM(z) __imag__ (z)
double creal(jbr_dc z) { return RE(z); }
double cimag(jbr_dc z) { return IM(z); }
jbr_dc conj(jbr_dc z) { return jbr_mk(RE(z), -IM(z)); }
jbr_dc cproj(jbr_dc z) { if (isinf(RE(z)) || isinf(IM(z))) return jbr_mk(INFINITY, copysign(0.0, IM(z))); return z; }
double cabs(jbr_dc z) { return hypot(RE(z), IM(z)); }
double carg(jbr_dc z) { return atan2(IM(z), RE(z)); }
static jbr_dc jbr_mul(jbr_dc a, jbr_dc b) { return jbr_mk(RE(a) * RE(b) - IM(a) * IM(b), RE(a) * IM(b) + IM(a) * RE(b)); }
static jbr_dc jbr_div(jbr_dc a, jbr_dc b) { double d = RE(b) * RE(b) + IM(b) * IM(b); return jbr_mk((RE(a) * RE(b) + IM(a) * IM(b)) / d, (IM(a) * RE(b) - RE(a) * IM(b)) / d); }
static jbr_dc jbr_add(jbr_dc a, jbr_dc b) { return jbr_mk(RE(a) + RE(b), IM(a) + IM(b)); }
static jbr_dc jbr_sub(jbr_dc a, jbr_dc b) { return jbr_mk(RE(a) - RE(b), IM(a) - IM(b)); }
static jbr_dc jbr_muli(jbr_dc a) { return jbr_mk(-IM(a), RE(a)); }        /* i * a */
static jbr_dc jbr_mulmi(jbr_dc a) { return jbr_mk(IM(a), -RE(a)); }       /* -i * a */
jbr_dc cexp(jbr_dc z) { double e = exp(RE(z)); if (IM(z) == 0) return jbr_mk(e, IM(z)); return jbr_mk(e * cos(IM(z)), e * sin(IM(z))); }
jbr_dc clog(jbr_dc z) { return jbr_mk(log(cabs(z)), carg(z)); }
jbr_dc csqrt(jbr_dc z) {
    double a = RE(z), b = IM(z); if (a == 0 && b == 0) return jbr_mk(0, b);
    if (isinf(b)) return jbr_mk(INFINITY, b);
    double m = hypot(a, b), r = sqrt((m + fabs(a)) / 2);
    if (a >= 0) return jbr_mk(r, b / (2 * r));
    return jbr_mk(fabs(b) / (2 * r), copysign(r, b));
}
jbr_dc cpow(jbr_dc x, jbr_dc y) { if (RE(x) == 0 && IM(x) == 0) return (RE(y) == 0 && IM(y) == 0) ? jbr_mk(1, 0) : jbr_mk(0, 0); return cexp(jbr_mul(y, clog(x))); }
jbr_dc csinh(jbr_dc z) { return jbr_mk(sinh(RE(z)) * cos(IM(z)), cosh(RE(z)) * sin(IM(z))); }
jbr_dc ccosh(jbr_dc z) { return jbr_mk(cosh(RE(z)) * cos(IM(z)), sinh(RE(z)) * sin(IM(z))); }
jbr_dc ctanh(jbr_dc z) { return jbr_div(csinh(z), ccosh(z)); }
jbr_dc csin(jbr_dc z) { return jbr_mk(sin(RE(z)) * cosh(IM(z)), cos(RE(z)) * sinh(IM(z))); }
jbr_dc ccos(jbr_dc z) { return jbr_mk(cos(RE(z)) * cosh(IM(z)), -sin(RE(z)) * sinh(IM(z))); }
jbr_dc ctan(jbr_dc z) { return jbr_div(csin(z), ccos(z)); }
jbr_dc casinh(jbr_dc z) { return clog(jbr_add(z, csqrt(jbr_add(jbr_mul(z, z), jbr_mk(1, 0))))); }
jbr_dc cacosh(jbr_dc z) { return clog(jbr_add(z, jbr_mul(csqrt(jbr_add(z, jbr_mk(1, 0))), csqrt(jbr_sub(z, jbr_mk(1, 0)))))); }
jbr_dc catanh(jbr_dc z) { jbr_dc l = jbr_sub(clog(jbr_add(jbr_mk(1, 0), z)), clog(jbr_sub(jbr_mk(1, 0), z))); return jbr_mk(RE(l) / 2, IM(l) / 2); }
jbr_dc casin(jbr_dc z) { return jbr_mulmi(clog(jbr_add(jbr_muli(z), csqrt(jbr_sub(jbr_mk(1, 0), jbr_mul(z, z)))))); }
jbr_dc cacos(jbr_dc z) { return jbr_sub(jbr_mk(M_PI / 2, 0), casin(z)); }
jbr_dc catan(jbr_dc z) { jbr_dc iz = jbr_muli(z); jbr_dc l = jbr_sub(clog(jbr_sub(jbr_mk(1, 0), iz)), clog(jbr_add(jbr_mk(1, 0), iz))); return jbr_muli(jbr_mk(RE(l) / 2, IM(l) / 2)); }

typedef float _Complex jbr_cf;
float cabsf(jbr_cf z) { return cabs(jbr_mk((double) __real__ z, (double) __imag__ z)); }
float cargf(jbr_cf z) { return carg(jbr_mk((double) __real__ z, (double) __imag__ z)); }
float crealf(jbr_cf z) { return creal(jbr_mk((double) __real__ z, (double) __imag__ z)); }
float cimagf(jbr_cf z) { return cimag(jbr_mk((double) __real__ z, (double) __imag__ z)); }
jbr_cf conjf(jbr_cf z) { jbr_dc r = conj(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf cprojf(jbr_cf z) { jbr_dc r = cproj(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf cexpf(jbr_cf z) { jbr_dc r = cexp(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf clogf(jbr_cf z) { jbr_dc r = clog(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf csqrtf(jbr_cf z) { jbr_dc r = csqrt(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf csinhf(jbr_cf z) { jbr_dc r = csinh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf ccoshf(jbr_cf z) { jbr_dc r = ccosh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf ctanhf(jbr_cf z) { jbr_dc r = ctanh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf csinf(jbr_cf z) { jbr_dc r = csin(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf ccosf(jbr_cf z) { jbr_dc r = ccos(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf ctanf(jbr_cf z) { jbr_dc r = ctan(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf casinhf(jbr_cf z) { jbr_dc r = casinh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf cacoshf(jbr_cf z) { jbr_dc r = cacosh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf catanhf(jbr_cf z) { jbr_dc r = catanh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf casinf(jbr_cf z) { jbr_dc r = casin(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf cacosf(jbr_cf z) { jbr_dc r = cacos(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf catanf(jbr_cf z) { jbr_dc r = catan(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cf cpowf(jbr_cf x, jbr_cf y) { jbr_dc r = cpow(jbr_mk((double) __real__ x, (double) __imag__ x), jbr_mk((double) __real__ y, (double) __imag__ y)); jbr_cf w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
typedef long double _Complex jbr_cl;
long double cabsl(jbr_cl z) { return cabs(jbr_mk((double) __real__ z, (double) __imag__ z)); }
long double cargl(jbr_cl z) { return carg(jbr_mk((double) __real__ z, (double) __imag__ z)); }
long double creall(jbr_cl z) { return creal(jbr_mk((double) __real__ z, (double) __imag__ z)); }
long double cimagl(jbr_cl z) { return cimag(jbr_mk((double) __real__ z, (double) __imag__ z)); }
jbr_cl conjl(jbr_cl z) { jbr_dc r = conj(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl cprojl(jbr_cl z) { jbr_dc r = cproj(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl cexpl(jbr_cl z) { jbr_dc r = cexp(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl clogl(jbr_cl z) { jbr_dc r = clog(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl csqrtl(jbr_cl z) { jbr_dc r = csqrt(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl csinhl(jbr_cl z) { jbr_dc r = csinh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl ccoshl(jbr_cl z) { jbr_dc r = ccosh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl ctanhl(jbr_cl z) { jbr_dc r = ctanh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl csinl(jbr_cl z) { jbr_dc r = csin(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl ccosl(jbr_cl z) { jbr_dc r = ccos(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl ctanl(jbr_cl z) { jbr_dc r = ctan(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl casinhl(jbr_cl z) { jbr_dc r = casinh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl cacoshl(jbr_cl z) { jbr_dc r = cacosh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl catanhl(jbr_cl z) { jbr_dc r = catanh(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl casinl(jbr_cl z) { jbr_dc r = casin(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl cacosl(jbr_cl z) { jbr_dc r = cacos(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl catanl(jbr_cl z) { jbr_dc r = catan(jbr_mk((double) __real__ z, (double) __imag__ z)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }
jbr_cl cpowl(jbr_cl x, jbr_cl y) { jbr_dc r = cpow(jbr_mk((double) __real__ x, (double) __imag__ x), jbr_mk((double) __real__ y, (double) __imag__ y)); jbr_cl w; __real__ w = RE(r); __imag__ w = IM(r); return w; }

/* <fenv.h> on ARM VFP: the exception flags are FPSCR[4:0], the rounding mode FPSCR[23:22] */
typedef struct { uint32_t __cw; } jbr_fenv_t;
static inline uint32_t jbr_rd(void) { uint32_t v; __asm__ __volatile__("vmrs %0, fpscr" : "=r"(v)); return v; }
static inline void jbr_wr(uint32_t v) { __asm__ __volatile__("vmsr fpscr, %0" : : "r"(v)); }
int feclearexcept(int e) { jbr_wr(jbr_rd() & ~(uint32_t) (e & 0x1f)); return 0; }
int fetestexcept(int e) { return jbr_rd() & e & 0x1f; }
int feraiseexcept(int e) { jbr_wr(jbr_rd() | (e & 0x1f)); return 0; }
int fegetexceptflag(uint32_t* f, int e) { *f = jbr_rd() & e & 0x1f; return 0; }
int fesetexceptflag(const uint32_t* f, int e) { jbr_wr((jbr_rd() & ~(uint32_t) (e & 0x1f)) | (*f & e & 0x1f)); return 0; }
int fegetround(void) { return jbr_rd() & 0xc00000; }
int fesetround(int r) { if (r & ~0xc00000) return -1; jbr_wr((jbr_rd() & ~0xc00000u) | r); return 0; }
/* Android 10 ARM: FE_DFL_ENV is &__fe_dfl_env (an exported object whose control word is 0); apps/libs that use it need the symbol */
const jbr_fenv_t __fe_dfl_env = { 0 };
int fegetenv(jbr_fenv_t* e) { e->__cw = jbr_rd(); return 0; }
int fesetenv(const jbr_fenv_t* e) { jbr_wr(e->__cw); return 0; }
int feholdexcept(jbr_fenv_t* e) { e->__cw = jbr_rd(); jbr_wr(e->__cw & ~0x1fu); return 0; }
int feupdateenv(const jbr_fenv_t* e) { uint32_t f = jbr_rd() & 0x1f; jbr_wr(e->__cw); jbr_wr(jbr_rd() | f); return 0; }
int feenableexcept(int e) { (void) e; return -1; }      /* trapping exceptions are not supported by the Cortex-A9 VFP */
int fedisableexcept(int e) { (void) e; return 0; }
int fegetexcept(void) { return 0; }


/* jbr [AC213]: the classification functions (A10 libc exports them as functions, not only macros) that neither libc nor libm has here. */
#undef isinf
#undef isfinite
#undef isnormal
int isinf(double x) { return __builtin_isinf(x); }
int isinff(float x) { return __builtin_isinf(x); }
int isinfl(LD x) { return __builtin_isinf(x); }
int isfinite(double x) { return __builtin_isfinite(x); }
int isfinitef(float x) { return __builtin_isfinite(x); }
int isfinitel(LD x) { return __builtin_isfinite(x); }
int isnormal(double x) { return __builtin_isnormal(x); }
int isnormalf(float x) { return __builtin_isnormal(x); }
int isnormall(LD x) { return __builtin_isnormal(x); }
int isnanl(LD x) { return __builtin_isnan(x); }
int __isnan(double x) { return __builtin_isnan(x); }
int __isnanf(float x) { return __builtin_isnan(x); }
