#include <stdio.h>
#include <unistd.h>
#include <pthread.h>
#include <android/log.h>
static void* t(void* p) { *static_cast<int*>(p) = gettid(); return 0; }
int main() {
  int tid = 0; pthread_t th; pthread_create(&th, 0, t, &tid); pthread_join(th, 0);
#ifdef STATIC_HELLO
  printf("hello static arm64: sizeof(void*)=%zu pid=%d thread=%d\n", sizeof(void*), getpid(), tid);
#else
  __android_log_print(ANDROID_LOG_INFO, "a64", "hello from liblog");
  printf("hello dynamic arm64: sizeof(void*)=%zu pid=%d thread=%d\n", sizeof(void*), getpid(), tid);
#endif
  return 0;
}
