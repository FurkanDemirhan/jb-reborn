/* jbr [ART R2]: getauxval() for the 4.2.2 bionic (reads /proc/self/auxv; the kernel has provided the auxv since 2.6) */
#ifndef JBR_SYS_AUXV_H
#define JBR_SYS_AUXV_H
#include <elf.h>
#include <stdint.h>
#ifndef JBR_ELF32_AUXV
#define JBR_ELF32_AUXV
typedef struct { uint32_t a_type; union { uint32_t a_val; } a_un; } Elf32_auxv_t;
#endif
#include <stdio.h>
#ifndef AT_HWCAP
#define AT_HWCAP 16
#endif
#ifdef __cplusplus
extern "C" {
#endif
static inline unsigned long getauxval(unsigned long type) {
    Elf32_auxv_t a; unsigned long v = 0; FILE* f = fopen("/proc/self/auxv", "rb");
    if (!f) return 0;
    while (fread(&a, sizeof a, 1, f) == 1 && a.a_type != 0) { if (a.a_type == type) { v = a.a_un.a_val; break; } }
    fclose(f); return v; }
#ifdef __cplusplus
}
#endif
#endif
