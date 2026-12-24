#!/usr/bin/env python3
"""Generate stub libraries for NDK libraries the 4.2.2 platform does not ship, so that dlopen()/DT_NEEDED succeeds and the app sees a clean "unsupported" error instead of a linker failure.
Each entry: library -> (error code returned by int-returning functions, [function names]); functions that return pointers (names matching PTR) return NULL.
usage: gen_stubs.py OUTDIR   -> OUTDIR/ndk_<lib>.c (+ the data symbols that are strings)"""
import os, re, sys
PTR = re.compile(r"(_new$|_create$|Create$|_getInstance$|_getInputBuffer$|_getOutputBuffer$|_open$|_fromWindow$|_getFormat$|_getName$|_toString$|_getMimeType$|ProcAddr$|_get[A-Z]\w*Ptr$|_getBuffer$|_acquire\w*$|_getTrack\w*$|_toSurface$|_allocate$|_getMessage$|_getLocale$|_getFilePath$|_getString\w*$)")
LIBS = {
 "libmediandk": (-10000, """AMediaCodec_configure AMediaCodec_createCodecByName AMediaCodec_createDecoderByType AMediaCodec_createEncoderByType AMediaCodec_delete AMediaCodec_dequeueInputBuffer
AMediaCodec_dequeueOutputBuffer AMediaCodec_flush AMediaCodec_getInputBuffer AMediaCodec_getInputFormat AMediaCodec_getOutputBuffer AMediaCodec_getOutputFormat AMediaCodec_queueInputBuffer
AMediaCodec_releaseOutputBuffer AMediaCodec_releaseOutputBufferAtTime AMediaCodec_setOutputSurface AMediaCodec_setParameters AMediaCodec_setAsyncNotifyCallback AMediaCodec_signalEndOfInputStream
AMediaCodec_start AMediaCodec_stop AMediaCodec_createInputSurface AMediaCodec_createPersistentInputSurface AMediaCodec_setInputSurface AMediaCodec_getName AMediaCodec_releaseName
AMediaCodec_getBufferFormat AMediaCodecActionCode_isRecoverable AMediaCodecActionCode_isTransient AMediaCodecCryptoInfo_new AMediaCodecCryptoInfo_delete AMediaCodecCryptoInfo_setPattern
AMediaCodecCryptoInfo_getNumSubSamples AMediaCodecCryptoInfo_getKey AMediaCodecCryptoInfo_getIV AMediaCodecCryptoInfo_getMode AMediaCodecCryptoInfo_getClearBytes AMediaCodecCryptoInfo_getEncryptedBytes
AMediaCrypto_new AMediaCrypto_delete AMediaCrypto_isCryptoSchemeSupported AMediaCrypto_requiresSecureDecoderComponent
AMediaDataSource_new AMediaDataSource_delete AMediaDataSource_setUserdata AMediaDataSource_setReadAt AMediaDataSource_setGetSize AMediaDataSource_setClose
AMediaDrm_createByUUID AMediaDrm_release AMediaDrm_openSession AMediaDrm_closeSession AMediaDrm_getKeyRequest AMediaDrm_provideKeyResponse AMediaDrm_isCryptoSchemeSupported AMediaDrm_getProvisionRequest
AMediaDrm_provideProvisionResponse AMediaDrm_getPropertyString AMediaDrm_setPropertyString AMediaDrm_getPropertyByteArray AMediaDrm_setPropertyByteArray AMediaDrm_setOnEventListener AMediaDrm_restoreKeys
AMediaDrm_removeKeys AMediaDrm_queryKeyStatus AMediaDrm_getSecureStops AMediaDrm_releaseSecureStops AMediaDrm_encrypt AMediaDrm_decrypt AMediaDrm_sign AMediaDrm_verify
AMediaExtractor_new AMediaExtractor_delete AMediaExtractor_setDataSource AMediaExtractor_setDataSourceFd AMediaExtractor_setDataSourceCustom AMediaExtractor_getTrackCount AMediaExtractor_getTrackFormat
AMediaExtractor_selectTrack AMediaExtractor_unselectTrack AMediaExtractor_readSampleData AMediaExtractor_getSampleFlags AMediaExtractor_getSampleTrackIndex AMediaExtractor_getSampleTime
AMediaExtractor_getSampleSize AMediaExtractor_getSampleFormat AMediaExtractor_advance AMediaExtractor_seekTo AMediaExtractor_getPsshInfo AMediaExtractor_getSampleCryptoInfo AMediaExtractor_getCachedDuration
AMediaFormat_new AMediaFormat_delete AMediaFormat_copy AMediaFormat_clear AMediaFormat_toString AMediaFormat_getInt32 AMediaFormat_getInt64 AMediaFormat_getFloat AMediaFormat_getSize AMediaFormat_getBuffer
AMediaFormat_getString AMediaFormat_getDouble AMediaFormat_getRect AMediaFormat_setInt32 AMediaFormat_setInt64 AMediaFormat_setFloat AMediaFormat_setDouble AMediaFormat_setSize AMediaFormat_setString
AMediaFormat_setBuffer AMediaFormat_setRect
AMediaMuxer_new AMediaMuxer_delete AMediaMuxer_setLocation AMediaMuxer_setOrientationHint AMediaMuxer_addTrack AMediaMuxer_start AMediaMuxer_stop AMediaMuxer_writeSampleData
AImageReader_new AImageReader_newWithUsage AImageReader_delete AImageReader_getWindow AImageReader_getWidth AImageReader_getHeight AImageReader_getFormat AImageReader_getMaxImages AImageReader_acquireNextImage
AImageReader_acquireLatestImage AImageReader_setImageListener AImageReader_acquireNextImageAsync AImageReader_acquireLatestImageAsync AImageReader_setBufferRemovedListener
AImage_delete AImage_deleteAsync AImage_getWidth AImage_getHeight AImage_getFormat AImage_getCropRect AImage_getTimestamp AImage_getNumberOfPlanes AImage_getPlanePixelStride AImage_getPlaneRowStride
AImage_getPlaneData AImage_getHardwareBuffer""".split()),
 "libvulkan": (-3, """vkCreateInstance vkDestroyInstance vkEnumeratePhysicalDevices vkGetInstanceProcAddr vkGetDeviceProcAddr vkEnumerateInstanceExtensionProperties vkEnumerateInstanceLayerProperties
vkEnumerateInstanceVersion vkEnumerateDeviceExtensionProperties vkEnumerateDeviceLayerProperties vkGetPhysicalDeviceProperties vkGetPhysicalDeviceFeatures vkGetPhysicalDeviceQueueFamilyProperties
vkGetPhysicalDeviceMemoryProperties vkGetPhysicalDeviceFormatProperties vkGetPhysicalDeviceImageFormatProperties vkCreateDevice vkDestroyDevice vkDestroySurfaceKHR vkCreateAndroidSurfaceKHR
vkGetPhysicalDeviceSurfaceSupportKHR vkGetPhysicalDeviceSurfaceCapabilitiesKHR vkGetPhysicalDeviceSurfaceFormatsKHR vkGetPhysicalDeviceSurfacePresentModesKHR vkCreateSwapchainKHR vkDestroySwapchainKHR
vkGetSwapchainImagesKHR vkAcquireNextImageKHR vkQueuePresentKHR vkGetDeviceQueue vkQueueSubmit vkQueueWaitIdle vkDeviceWaitIdle vkAllocateMemory vkFreeMemory vkMapMemory vkUnmapMemory vkCreateBuffer
vkDestroyBuffer vkCreateImage vkDestroyImage vkCreateShaderModule vkDestroyShaderModule vkCreateCommandPool vkAllocateCommandBuffers vkBeginCommandBuffer vkEndCommandBuffer vkCreateFence vkWaitForFences
vkResetFences vkCreateSemaphore vkCreateRenderPass vkCreateFramebuffer vkCreateGraphicsPipelines vkCreateComputePipelines vkCreatePipelineLayout vkCreateDescriptorSetLayout""".split()),
 "libcamera2ndk": (-10000, """ACameraManager_create ACameraManager_delete ACameraManager_getCameraIdList ACameraManager_deleteCameraIdList ACameraManager_registerAvailabilityCallback
ACameraManager_unregisterAvailabilityCallback ACameraManager_getCameraCharacteristics ACameraManager_openCamera ACameraMetadata_getConstEntry ACameraMetadata_getAllTags ACameraMetadata_copy
ACameraMetadata_free ACameraDevice_close ACameraDevice_getId ACameraDevice_createCaptureRequest ACameraDevice_createCaptureSession ACaptureRequest_free ACaptureRequest_addTarget ACaptureRequest_removeTarget
ACaptureRequest_setEntry_u8 ACaptureRequest_setEntry_i32 ACaptureRequest_setEntry_float ACaptureRequest_setEntry_i64 ACaptureRequest_setEntry_double ACaptureRequest_setEntry_rational ACaptureRequest_getConstEntry
ACaptureSessionOutputContainer_create ACaptureSessionOutputContainer_free ACaptureSessionOutputContainer_add ACaptureSessionOutputContainer_remove ACaptureSessionOutput_create ACaptureSessionOutput_free
ACameraOutputTarget_create ACameraOutputTarget_free ACameraCaptureSession_close ACameraCaptureSession_capture ACameraCaptureSession_setRepeatingRequest ACameraCaptureSession_stopRepeating
ACameraCaptureSession_abortCaptures ACameraCaptureSession_getDevice""".split()),
 "libaaudio": (-898, """AAudio_convertResultToText AAudio_convertStreamStateToText AAudio_createStreamBuilder AAudioStreamBuilder_setDeviceId AAudioStreamBuilder_setSampleRate AAudioStreamBuilder_setChannelCount
AAudioStreamBuilder_setSamplesPerFrame AAudioStreamBuilder_setFormat AAudioStreamBuilder_setSharingMode AAudioStreamBuilder_setDirection AAudioStreamBuilder_setBufferCapacityInFrames
AAudioStreamBuilder_setPerformanceMode AAudioStreamBuilder_setUsage AAudioStreamBuilder_setContentType AAudioStreamBuilder_setInputPreset AAudioStreamBuilder_setSessionId AAudioStreamBuilder_setDataCallback
AAudioStreamBuilder_setErrorCallback AAudioStreamBuilder_setFramesPerDataCallback AAudioStreamBuilder_openStream AAudioStreamBuilder_delete AAudioStream_close AAudioStream_requestStart AAudioStream_requestPause
AAudioStream_requestFlush AAudioStream_requestStop AAudioStream_getState AAudioStream_waitForStateChange AAudioStream_read AAudioStream_write AAudioStream_setBufferSizeInFrames AAudioStream_getBufferSizeInFrames
AAudioStream_getFramesPerBurst AAudioStream_getBufferCapacityInFrames AAudioStream_getFramesPerDataCallback AAudioStream_getXRunCount AAudioStream_getSampleRate AAudioStream_getChannelCount
AAudioStream_getSamplesPerFrame AAudioStream_getDeviceId AAudioStream_getFormat AAudioStream_getSharingMode AAudioStream_getPerformanceMode AAudioStream_getDirection AAudioStream_getFramesWritten
AAudioStream_getFramesRead AAudioStream_getSessionId AAudioStream_getTimestamp AAudioStream_getUsage AAudioStream_getContentType AAudioStream_getInputPreset""".split()),
 "libnativewindow": (-1, """AHardwareBuffer_allocate AHardwareBuffer_acquire AHardwareBuffer_release AHardwareBuffer_describe
AHardwareBuffer_lock AHardwareBuffer_unlock AHardwareBuffer_isSupported AHardwareBuffer_getNativeHandle AHardwareBuffer_fromHardwareBuffer AHardwareBuffer_toHardwareBuffer
AHardwareBuffer_sendHandleToUnixSocket AHardwareBuffer_recvHandleFromUnixSocket AHardwareBuffer_lockPlanes AHardwareBuffer_lockAndGetInfo""".split()),
 "libamidi": (-1, """AMidiDevice_fromJava AMidiDevice_release AMidiDevice_getType AMidiDevice_getNumInputPorts AMidiDevice_getNumOutputPorts AMidiOutputPort_open AMidiOutputPort_close AMidiOutputPort_receive
AMidiInputPort_open AMidiInputPort_close AMidiInputPort_send AMidiInputPort_sendWithTimestamp AMidiInputPort_sendFlush""".split()),
 "libneuralnetworks": (3, """ANeuralNetworksModel_create ANeuralNetworksModel_free ANeuralNetworksModel_finish ANeuralNetworksModel_addOperand ANeuralNetworksModel_setOperandValue ANeuralNetworksModel_addOperation
ANeuralNetworksModel_identifyInputsAndOutputs ANeuralNetworksModel_relaxComputationFloat32toFloat16 ANeuralNetworksCompilation_create ANeuralNetworksCompilation_free ANeuralNetworksCompilation_setPreference
ANeuralNetworksCompilation_finish ANeuralNetworksExecution_create ANeuralNetworksExecution_free ANeuralNetworksExecution_setInput ANeuralNetworksExecution_setOutput ANeuralNetworksExecution_startCompute
ANeuralNetworksEvent_wait ANeuralNetworksEvent_free ANeuralNetworksMemory_createFromFd ANeuralNetworksMemory_free ANeuralNetworks_getDeviceCount ANeuralNetworks_getDevice""".split()),
}
STR_SYMS = {"libmediandk": {"AMEDIAFORMAT_KEY_MIME": "mime", "AMEDIAFORMAT_KEY_WIDTH": "width", "AMEDIAFORMAT_KEY_HEIGHT": "height", "AMEDIAFORMAT_KEY_CHANNEL_COUNT": "channel-count",
    "AMEDIAFORMAT_KEY_SAMPLE_RATE": "sample-rate", "AMEDIAFORMAT_KEY_BIT_RATE": "bitrate", "AMEDIAFORMAT_KEY_DURATION": "durationUs", "AMEDIAFORMAT_KEY_FRAME_RATE": "frame-rate",
    "AMEDIAFORMAT_KEY_COLOR_FORMAT": "color-format", "AMEDIAFORMAT_KEY_I_FRAME_INTERVAL": "i-frame-interval", "AMEDIAFORMAT_KEY_MAX_INPUT_SIZE": "max-input-size", "AMEDIAFORMAT_KEY_CSD_0": "csd-0",
    "AMEDIAFORMAT_KEY_CSD_1": "csd-1", "AMEDIAFORMAT_KEY_LANGUAGE": "language", "AMEDIAFORMAT_KEY_ROTATION": "rotation-degrees", "AMEDIAFORMAT_KEY_STRIDE": "stride", "AMEDIAFORMAT_KEY_PROFILE": "profile",
    "AMEDIAFORMAT_KEY_LEVEL": "level", "AMEDIAFORMAT_KEY_IS_ADTS": "is-adts", "AMEDIAFORMAT_KEY_AAC_PROFILE": "aac-profile", "AMEDIAFORMAT_KEY_MAX_HEIGHT": "max-height", "AMEDIAFORMAT_KEY_MAX_WIDTH": "max-width",
    "AMEDIAFORMAT_KEY_BITRATE_MODE": "bitrate-mode", "AMEDIAFORMAT_KEY_COLOR_RANGE": "color-range", "AMEDIAFORMAT_KEY_COLOR_STANDARD": "color-standard", "AMEDIAFORMAT_KEY_COLOR_TRANSFER": "color-transfer",
    "AMEDIAFORMAT_KEY_LATENCY": "latency", "AMEDIAFORMAT_KEY_PRIORITY": "priority", "AMEDIAFORMAT_KEY_SLICE_HEIGHT": "slice-height", "AMEDIAFORMAT_KEY_TEMPORAL_LAYERING": "ts-schema"}}
out = sys.argv[1]; os.makedirs(out, exist_ok=True)
# symbols of A10 libandroid / liblog that this platform lacks: generic "unsupported" stubs, compiled into the preload shim (hand-written real ones are excluded in REAL)
REAL = {"ASharedMemory_create", "ASharedMemory_getSize", "ASharedMemory_setProt", "android_get_application_target_sdk_version"}
here = os.path.dirname(os.path.abspath(__file__))
for lib, f, err in (("libandroid", "libandroid_missing.txt", -1), ("liblog", "liblog_missing.txt", -22)):
    body = ["/* generated by gen_stubs.py from the A10 %s map: symbols this platform lacks, answered with \"unsupported\" */" % lib]
    for fn in open(os.path.join(here, f)).read().split():
        if fn in REAL or fn.startswith("_") and not fn.startswith("__android"): continue
        body.append("void* %s() { return (void*) 0; }" % fn if PTR.search(fn) or fn.endswith("_getInstance") else "int %s() { return %d; }" % (fn, err))
    open(os.path.join(out, "stub_%s.c" % lib), "w").write("\n".join(body) + "\n")
names = []
for lib, (err, fns) in LIBS.items():
    body = ["/* generated by gen_stubs.py: %s is not part of the 4.2.2 platform; every function reports \"unsupported\" */" % lib]
    for fn in fns:
        if fn.endswith("ToText"): body.append('const char* %s(int c) { (void) c; return "unsupported"; }' % fn); continue   # *_convert*ToText return strings (audit 2026-12-09)
        body.append("void* %s() { return (void*) 0; }" % fn if PTR.search(fn) else "int %s() { return %d; }" % (fn, err))
    for sym, val in STR_SYMS.get(lib, {}).items(): body.append('const char* %s = "%s";' % (sym, val))
    open(os.path.join(out, "ndk_%s.c" % lib[3:]), "w").write("\n".join(body) + "\n"); names.append(lib)
print("generated", ", ".join(names))
