# libjbrnet (NativeCrypto of the 4.2.2 OpenSSLProvider + RawSocket, loaded by jbr-legacy-net.jar), as scripts/art/run-legacynet-build.sh
# builds it for 32 bit. NativeCrypto comes converted (handles are long).
LOCAL_PATH := libcore/luni/src
include $(CLEAR_VARS)
LOCAL_MODULE := libjbrnet
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := main.4.2.2/native/org_apache_harmony_xnet_provider_jsse_NativeCrypto.cpp \
	main.4.2.2/native/libcore_net_RawSocket.cpp main.4.2.2/native/AsynchronousSocketCloseMonitor.cpp main.4.2.2/native/NetworkUtilities.cpp \
	main.4.2.2/native/JniException.cpp ../../../jbr-a64/jbrnet/jbrnet_onload.cpp ../../../jbr-a64/jbrnet/jbrnet_JniConstants.cpp
LOCAL_C_INCLUDES := libcore/include libcore/luni/src/main.4.2.2/native external/openssl/include external/icu4c/common
LOCAL_SHARED_LIBRARIES := libnativehelper liblog libcutils libssl libcrypto
include external/stlport/libstlport.mk
LOCAL_SHARED_LIBRARIES += libstlport
include $(BUILD_SHARED_LIBRARY)
