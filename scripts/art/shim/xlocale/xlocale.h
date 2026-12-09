/* jbr [ART R2]: minimal bionic-5.x xlocale.h for libc++ on the 4.2.2 bionic. locale_t is an opaque pointer; every *_l function libc++ needs is
 * an inline forwarder (support/android/locale_bionic.h); the four management calls below are inert (the C locale only). */
#ifndef JBR_XLOCALE_H
#define JBR_XLOCALE_H
#include <stddef.h>
#include <locale.h>
#include <ctype.h>
#include <wctype.h>
#include <wchar.h>
#ifdef __cplusplus
extern "C" {
#endif
typedef struct __jbr_locale_t* locale_t;
#define LC_GLOBAL_LOCALE ((locale_t)-1L)
#ifndef LC_COLLATE_MASK
#define LC_COLLATE_MASK  (1 << 3)
#define LC_CTYPE_MASK    (1 << 0)
#define LC_MESSAGES_MASK (1 << 5)
#define LC_MONETARY_MASK (1 << 4)
#define LC_NUMERIC_MASK  (1 << 1)
#define LC_TIME_MASK     (1 << 2)
#define LC_ALL_MASK      0x3f
#endif
static inline locale_t newlocale(int mask, const char* name, locale_t base) { (void)mask; (void)name; return base ? base : (locale_t)0x1; }
static inline void freelocale(locale_t l) { (void)l; }
static inline locale_t uselocale(locale_t l) { (void)l; return LC_GLOBAL_LOCALE; }
static inline locale_t duplocale(locale_t l) { return l; }
#ifdef __cplusplus
}
#endif
#endif
