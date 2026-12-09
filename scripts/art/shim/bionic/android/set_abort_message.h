/* jbr [ART R2]: bionic 5.x android_set_abort_message(); a no-op on the 4.2.2 bionic (libc++abi only calls it before abort). */
#ifndef JBR_ANDROID_SET_ABORT_MESSAGE_H
#define JBR_ANDROID_SET_ABORT_MESSAGE_H
#ifdef __cplusplus
extern "C" {
#endif
static inline void android_set_abort_message(const char* msg) { (void)msg; }
#ifdef __cplusplus
}
#endif
#endif
