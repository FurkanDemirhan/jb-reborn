// jbr [A64]: a native pointer travels through Java as a long, the same source on 32 and 64 bit.
#ifndef JBR_JLONG_H
#define JBR_JLONG_H
#include <jni.h>
#include <stdint.h>
template <class T> static inline jlong jbr_jlong(T* p) { return static_cast<jlong>(reinterpret_cast<uintptr_t>(p)); }
static inline jlong jbr_jlong(jlong handle) { return handle; }
template <class P> static inline P jbr_ptr(jlong handle) { return reinterpret_cast<P>(static_cast<uintptr_t>(handle)); }
#endif
