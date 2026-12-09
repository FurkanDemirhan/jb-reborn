// jbr [A05]: JNI_OnLoad of libjbrnet.so (loaded by NativeCrypto/RawSocket of jbr-legacy-net.jar)
#include <jni.h>
#include "JniConstants.h"
extern int register_org_apache_harmony_xnet_provider_jsse_NativeCrypto(JNIEnv* env);
extern int register_libcore_net_RawSocket(JNIEnv* env);
jint JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) return -1;
    JniConstants::init(env);
    if (register_org_apache_harmony_xnet_provider_jsse_NativeCrypto(env) < 0) return -1;
    if (register_libcore_net_RawSocket(env) < 0) return -1;
    return JNI_VERSION_1_6;
}
// JniException.cpp (4.2.2) names ICU errors with u_errorName; avoid loading the old ICU 4.8 library into an ICU-53 process
extern "C" const char* u_errorName_48(int) { return "ICU error"; }
