/* jbr [ART R2]: bionic 5.x sys/ucontext.h on the 4.2.2 bionic (kernel structs are identical) */
#ifndef JBR_SYS_UCONTEXT_H
#define JBR_SYS_UCONTEXT_H
#include <signal.h>
#include <asm/sigcontext.h>
#pragma push_macro("__unused")
#undef __unused   /* the kernel header uses __unused as a member name */
#include <asm/ucontext.h>
#pragma pop_macro("__unused")
#ifndef _UCONTEXT_T_DEFINED
#define _UCONTEXT_T_DEFINED
typedef struct sigcontext mcontext_t;
typedef struct ucontext ucontext_t;
#endif
#endif
