// jbr [sTLS]: the few libc++ symbols Conscrypt's JNI uses (std::mutex, std::call_once); there is no ARM libc++ library to link for this ROM.
#include <mutex>
#include <pthread.h>
#include <stdlib.h>
_LIBCPP_BEGIN_NAMESPACE_STD
mutex::~mutex() { pthread_mutex_destroy(&__m_); }
void mutex::lock() { if (pthread_mutex_lock(&__m_) != 0) abort(); }
void mutex::unlock() { pthread_mutex_unlock(&__m_); }
void __call_once(volatile unsigned long& flag, void* arg, void (*func)(void*)) {
    static pthread_mutex_t m = PTHREAD_MUTEX_INITIALIZER;   // one lock for every once_flag: there is one user
    pthread_mutex_lock(&m);
    if (flag != ~0ul) {
        func(arg);
        __sync_synchronize();
        flag = ~0ul;
    }
    pthread_mutex_unlock(&m);
}
_LIBCPP_END_NAMESPACE_STD
