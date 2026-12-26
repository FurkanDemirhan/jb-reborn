// jbr [AC237]: libvulkan of a device without a Vulkan driver. Behaves as Android 10's loader with its stub HAL
// (vulkan/libvulkan/stubhal.cpp): the instance can be created, it has no physical device, so engines fall back to GLES.
// Every name of Android 10's libvulkan.map.txt is exported, so that a library linking any of them loads; those that need
// a physical device or a device cannot be reached and answer VK_ERROR_INITIALIZATION_FAILED.
// Difference from Android 10: VK_EXT_debug_report is not offered.
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#define VK_SUCCESS 0
#define VK_INCOMPLETE 5
#define VK_ERROR_OUT_OF_HOST_MEMORY -1
#define VK_ERROR_INITIALIZATION_FAILED -3
#define VK_ERROR_LAYER_NOT_PRESENT -6
#define VK_ERROR_EXTENSION_NOT_PRESENT -7

typedef void (*PFN_vkVoidFunction)(void);
typedef struct { char extensionName[256]; uint32_t specVersion; } VkExtensionProperties;
typedef struct {
    int32_t sType;
    const void* pNext;
    uint32_t flags;
    const void* pApplicationInfo;
    uint32_t enabledLayerCount;
    const char* const* ppEnabledLayerNames;
    uint32_t enabledExtensionCount;
    const char* const* ppEnabledExtensionNames;
} VkInstanceCreateInfo;

static const VkExtensionProperties kExtensions[] = {
    { "VK_KHR_surface", 25 }, { "VK_KHR_android_surface", 6 }, { "VK_EXT_swapchain_colorspace", 4 },
    { "VK_KHR_get_surface_capabilities2", 1 },
};
#define EXTENSIONS (sizeof(kExtensions) / sizeof(kExtensions[0]))

int vkAcquireNextImage2KHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkAcquireNextImageKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkAllocateCommandBuffers(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkAllocateDescriptorSets(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkAllocateMemory(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkBeginCommandBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkBindBufferMemory(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkBindBufferMemory2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkBindImageMemory(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkBindImageMemory2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBeginQuery(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBeginRenderPass(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBindDescriptorSets(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBindIndexBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBindPipeline(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBindVertexBuffers(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdBlitImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdClearAttachments(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdClearColorImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdClearDepthStencilImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdCopyBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdCopyBufferToImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdCopyImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdCopyImageToBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdCopyQueryPoolResults(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDispatch(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDispatchBase(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDispatchIndirect(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDraw(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDrawIndexed(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDrawIndexedIndirect(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdDrawIndirect(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdEndQuery(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdEndRenderPass(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdExecuteCommands(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdFillBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdNextSubpass(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdPipelineBarrier(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdPushConstants(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdResetEvent(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdResetQueryPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdResolveImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetBlendConstants(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetDepthBias(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetDepthBounds(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetDeviceMask(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetEvent(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetLineWidth(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetScissor(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetStencilCompareMask(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetStencilReference(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetStencilWriteMask(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdSetViewport(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdUpdateBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdWaitEvents(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCmdWriteTimestamp(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateBufferView(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateCommandPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateComputePipelines(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateDescriptorPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateDescriptorSetLayout(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateDescriptorUpdateTemplate(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateDevice(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateEvent(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateFence(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateFramebuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateGraphicsPipelines(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateImageView(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreatePipelineCache(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreatePipelineLayout(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateQueryPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateRenderPass(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateSampler(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateSamplerYcbcrConversion(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateSemaphore(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateShaderModule(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkCreateSwapchainKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyBufferView(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyCommandPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyDescriptorPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyDescriptorSetLayout(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyDescriptorUpdateTemplate(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyDevice(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyEvent(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyFence(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyFramebuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyImage(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyImageView(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyPipeline(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyPipelineCache(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyPipelineLayout(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyQueryPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyRenderPass(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroySampler(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroySamplerYcbcrConversion(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroySemaphore(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroyShaderModule(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDestroySwapchainKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkDeviceWaitIdle(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkEndCommandBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkEnumerateDeviceExtensionProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkEnumerateDeviceLayerProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkFlushMappedMemoryRanges(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkFreeCommandBuffers(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkFreeDescriptorSets(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkFreeMemory(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetAndroidHardwareBufferPropertiesANDROID(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetBufferMemoryRequirements(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetBufferMemoryRequirements2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDescriptorSetLayoutSupport(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDeviceGroupPeerMemoryFeatures(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDeviceGroupPresentCapabilitiesKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDeviceGroupSurfacePresentModesKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDeviceMemoryCommitment(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDeviceQueue(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetDeviceQueue2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetEventStatus(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetFenceStatus(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetImageMemoryRequirements(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetImageMemoryRequirements2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetImageSparseMemoryRequirements(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetImageSparseMemoryRequirements2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetImageSubresourceLayout(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetMemoryAndroidHardwareBufferANDROID(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceExternalBufferProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceExternalFenceProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceExternalSemaphoreProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceFeatures(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceFeatures2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceFormatProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceFormatProperties2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceImageFormatProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceImageFormatProperties2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceMemoryProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceMemoryProperties2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDevicePresentRectanglesKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceProperties2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceQueueFamilyProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceQueueFamilyProperties2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceSparseImageFormatProperties(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceSparseImageFormatProperties2(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceSurfaceCapabilitiesKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceSurfaceFormatsKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceSurfacePresentModesKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPhysicalDeviceSurfaceSupportKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetPipelineCacheData(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetQueryPoolResults(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetRenderAreaGranularity(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkGetSwapchainImagesKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkInvalidateMappedMemoryRanges(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkMapMemory(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkMergePipelineCaches(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkQueueBindSparse(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkQueuePresentKHR(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkQueueSubmit(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkQueueWaitIdle(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkResetCommandBuffer(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkResetCommandPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkResetDescriptorPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkResetEvent(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkResetFences(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkSetEvent(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkTrimCommandPool(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkUnmapMemory(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkUpdateDescriptorSetWithTemplate(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkUpdateDescriptorSets(void) { return VK_ERROR_INITIALIZATION_FAILED; }
int vkWaitForFences(void) { return VK_ERROR_INITIALIZATION_FAILED; }

PFN_vkVoidFunction vkGetInstanceProcAddr(void* instance, const char* name);

int vkEnumerateInstanceVersion(uint32_t* version) {
    *version = (1 << 22) | (1 << 12);   // 1.1
    return VK_SUCCESS;
}

int vkEnumerateInstanceExtensionProperties(const char* layer, uint32_t* count, VkExtensionProperties* properties) {
    if (layer != NULL) return VK_ERROR_LAYER_NOT_PRESENT;
    if (properties == NULL) {
        *count = EXTENSIONS;
        return VK_SUCCESS;
    }
    if (*count > EXTENSIONS) *count = EXTENSIONS;
    memcpy(properties, kExtensions, *count * sizeof(kExtensions[0]));
    return *count < EXTENSIONS ? VK_INCOMPLETE : VK_SUCCESS;
}

int vkEnumerateInstanceLayerProperties(uint32_t* count, void* properties) {
    (void) properties;
    *count = 0;
    return VK_SUCCESS;
}

int vkCreateInstance(const VkInstanceCreateInfo* info, const void* allocator, void** instance) {
    uint32_t i, j;
    (void) allocator;
    if (info->enabledLayerCount != 0) return VK_ERROR_LAYER_NOT_PRESENT;
    for (i = 0; i < info->enabledExtensionCount; i++) {
        for (j = 0; j < EXTENSIONS && strcmp(info->ppEnabledExtensionNames[i], kExtensions[j].extensionName); j++) { }
        if (j == EXTENSIONS) return VK_ERROR_EXTENSION_NOT_PRESENT;
    }
    // a dispatchable handle: its first word is the loader magic
    uintptr_t* handle = malloc(sizeof(uintptr_t));
    if (handle == NULL) return VK_ERROR_OUT_OF_HOST_MEMORY;
    *handle = 0x01CDC0DE;
    *instance = handle;
    return VK_SUCCESS;
}

void vkDestroyInstance(void* instance, const void* allocator) {
    (void) allocator;
    free(instance);
}

int vkEnumeratePhysicalDevices(void* instance, uint32_t* count, void* devices) {
    (void) instance; (void) devices;
    *count = 0;
    return VK_SUCCESS;
}

int vkEnumeratePhysicalDeviceGroups(void* instance, uint32_t* count, void* groups) {
    (void) instance; (void) groups;
    *count = 0;
    return VK_SUCCESS;
}

// surfaces are made by the loader, not by the driver
int vkCreateAndroidSurfaceKHR(void* instance, const void* info, const void* allocator, uint64_t* surface) {
    (void) instance; (void) info; (void) allocator;
    void* s = malloc(1);
    if (s == NULL) return VK_ERROR_OUT_OF_HOST_MEMORY;
    *surface = (uintptr_t) s;
    return VK_SUCCESS;
}

void vkDestroySurfaceKHR(void* instance, uint64_t surface, const void* allocator) {
    (void) instance; (void) allocator;
    free((void*) (uintptr_t) surface);
}

void* vkGetDeviceProcAddr(void* device, const char* name) {
    (void) device; (void) name;
    return NULL;   // there is no device
}

// sorted by name
static const struct { const char* name; PFN_vkVoidFunction proc; } kEntries[] = {
    { "vkAcquireNextImage2KHR", (PFN_vkVoidFunction) vkAcquireNextImage2KHR },
    { "vkAcquireNextImageKHR", (PFN_vkVoidFunction) vkAcquireNextImageKHR },
    { "vkAllocateCommandBuffers", (PFN_vkVoidFunction) vkAllocateCommandBuffers },
    { "vkAllocateDescriptorSets", (PFN_vkVoidFunction) vkAllocateDescriptorSets },
    { "vkAllocateMemory", (PFN_vkVoidFunction) vkAllocateMemory },
    { "vkBeginCommandBuffer", (PFN_vkVoidFunction) vkBeginCommandBuffer },
    { "vkBindBufferMemory", (PFN_vkVoidFunction) vkBindBufferMemory },
    { "vkBindBufferMemory2", (PFN_vkVoidFunction) vkBindBufferMemory2 },
    { "vkBindImageMemory", (PFN_vkVoidFunction) vkBindImageMemory },
    { "vkBindImageMemory2", (PFN_vkVoidFunction) vkBindImageMemory2 },
    { "vkCmdBeginQuery", (PFN_vkVoidFunction) vkCmdBeginQuery },
    { "vkCmdBeginRenderPass", (PFN_vkVoidFunction) vkCmdBeginRenderPass },
    { "vkCmdBindDescriptorSets", (PFN_vkVoidFunction) vkCmdBindDescriptorSets },
    { "vkCmdBindIndexBuffer", (PFN_vkVoidFunction) vkCmdBindIndexBuffer },
    { "vkCmdBindPipeline", (PFN_vkVoidFunction) vkCmdBindPipeline },
    { "vkCmdBindVertexBuffers", (PFN_vkVoidFunction) vkCmdBindVertexBuffers },
    { "vkCmdBlitImage", (PFN_vkVoidFunction) vkCmdBlitImage },
    { "vkCmdClearAttachments", (PFN_vkVoidFunction) vkCmdClearAttachments },
    { "vkCmdClearColorImage", (PFN_vkVoidFunction) vkCmdClearColorImage },
    { "vkCmdClearDepthStencilImage", (PFN_vkVoidFunction) vkCmdClearDepthStencilImage },
    { "vkCmdCopyBuffer", (PFN_vkVoidFunction) vkCmdCopyBuffer },
    { "vkCmdCopyBufferToImage", (PFN_vkVoidFunction) vkCmdCopyBufferToImage },
    { "vkCmdCopyImage", (PFN_vkVoidFunction) vkCmdCopyImage },
    { "vkCmdCopyImageToBuffer", (PFN_vkVoidFunction) vkCmdCopyImageToBuffer },
    { "vkCmdCopyQueryPoolResults", (PFN_vkVoidFunction) vkCmdCopyQueryPoolResults },
    { "vkCmdDispatch", (PFN_vkVoidFunction) vkCmdDispatch },
    { "vkCmdDispatchBase", (PFN_vkVoidFunction) vkCmdDispatchBase },
    { "vkCmdDispatchIndirect", (PFN_vkVoidFunction) vkCmdDispatchIndirect },
    { "vkCmdDraw", (PFN_vkVoidFunction) vkCmdDraw },
    { "vkCmdDrawIndexed", (PFN_vkVoidFunction) vkCmdDrawIndexed },
    { "vkCmdDrawIndexedIndirect", (PFN_vkVoidFunction) vkCmdDrawIndexedIndirect },
    { "vkCmdDrawIndirect", (PFN_vkVoidFunction) vkCmdDrawIndirect },
    { "vkCmdEndQuery", (PFN_vkVoidFunction) vkCmdEndQuery },
    { "vkCmdEndRenderPass", (PFN_vkVoidFunction) vkCmdEndRenderPass },
    { "vkCmdExecuteCommands", (PFN_vkVoidFunction) vkCmdExecuteCommands },
    { "vkCmdFillBuffer", (PFN_vkVoidFunction) vkCmdFillBuffer },
    { "vkCmdNextSubpass", (PFN_vkVoidFunction) vkCmdNextSubpass },
    { "vkCmdPipelineBarrier", (PFN_vkVoidFunction) vkCmdPipelineBarrier },
    { "vkCmdPushConstants", (PFN_vkVoidFunction) vkCmdPushConstants },
    { "vkCmdResetEvent", (PFN_vkVoidFunction) vkCmdResetEvent },
    { "vkCmdResetQueryPool", (PFN_vkVoidFunction) vkCmdResetQueryPool },
    { "vkCmdResolveImage", (PFN_vkVoidFunction) vkCmdResolveImage },
    { "vkCmdSetBlendConstants", (PFN_vkVoidFunction) vkCmdSetBlendConstants },
    { "vkCmdSetDepthBias", (PFN_vkVoidFunction) vkCmdSetDepthBias },
    { "vkCmdSetDepthBounds", (PFN_vkVoidFunction) vkCmdSetDepthBounds },
    { "vkCmdSetDeviceMask", (PFN_vkVoidFunction) vkCmdSetDeviceMask },
    { "vkCmdSetEvent", (PFN_vkVoidFunction) vkCmdSetEvent },
    { "vkCmdSetLineWidth", (PFN_vkVoidFunction) vkCmdSetLineWidth },
    { "vkCmdSetScissor", (PFN_vkVoidFunction) vkCmdSetScissor },
    { "vkCmdSetStencilCompareMask", (PFN_vkVoidFunction) vkCmdSetStencilCompareMask },
    { "vkCmdSetStencilReference", (PFN_vkVoidFunction) vkCmdSetStencilReference },
    { "vkCmdSetStencilWriteMask", (PFN_vkVoidFunction) vkCmdSetStencilWriteMask },
    { "vkCmdSetViewport", (PFN_vkVoidFunction) vkCmdSetViewport },
    { "vkCmdUpdateBuffer", (PFN_vkVoidFunction) vkCmdUpdateBuffer },
    { "vkCmdWaitEvents", (PFN_vkVoidFunction) vkCmdWaitEvents },
    { "vkCmdWriteTimestamp", (PFN_vkVoidFunction) vkCmdWriteTimestamp },
    { "vkCreateAndroidSurfaceKHR", (PFN_vkVoidFunction) vkCreateAndroidSurfaceKHR },
    { "vkCreateBuffer", (PFN_vkVoidFunction) vkCreateBuffer },
    { "vkCreateBufferView", (PFN_vkVoidFunction) vkCreateBufferView },
    { "vkCreateCommandPool", (PFN_vkVoidFunction) vkCreateCommandPool },
    { "vkCreateComputePipelines", (PFN_vkVoidFunction) vkCreateComputePipelines },
    { "vkCreateDescriptorPool", (PFN_vkVoidFunction) vkCreateDescriptorPool },
    { "vkCreateDescriptorSetLayout", (PFN_vkVoidFunction) vkCreateDescriptorSetLayout },
    { "vkCreateDescriptorUpdateTemplate", (PFN_vkVoidFunction) vkCreateDescriptorUpdateTemplate },
    { "vkCreateDevice", (PFN_vkVoidFunction) vkCreateDevice },
    { "vkCreateEvent", (PFN_vkVoidFunction) vkCreateEvent },
    { "vkCreateFence", (PFN_vkVoidFunction) vkCreateFence },
    { "vkCreateFramebuffer", (PFN_vkVoidFunction) vkCreateFramebuffer },
    { "vkCreateGraphicsPipelines", (PFN_vkVoidFunction) vkCreateGraphicsPipelines },
    { "vkCreateImage", (PFN_vkVoidFunction) vkCreateImage },
    { "vkCreateImageView", (PFN_vkVoidFunction) vkCreateImageView },
    { "vkCreateInstance", (PFN_vkVoidFunction) vkCreateInstance },
    { "vkCreatePipelineCache", (PFN_vkVoidFunction) vkCreatePipelineCache },
    { "vkCreatePipelineLayout", (PFN_vkVoidFunction) vkCreatePipelineLayout },
    { "vkCreateQueryPool", (PFN_vkVoidFunction) vkCreateQueryPool },
    { "vkCreateRenderPass", (PFN_vkVoidFunction) vkCreateRenderPass },
    { "vkCreateSampler", (PFN_vkVoidFunction) vkCreateSampler },
    { "vkCreateSamplerYcbcrConversion", (PFN_vkVoidFunction) vkCreateSamplerYcbcrConversion },
    { "vkCreateSemaphore", (PFN_vkVoidFunction) vkCreateSemaphore },
    { "vkCreateShaderModule", (PFN_vkVoidFunction) vkCreateShaderModule },
    { "vkCreateSwapchainKHR", (PFN_vkVoidFunction) vkCreateSwapchainKHR },
    { "vkDestroyBuffer", (PFN_vkVoidFunction) vkDestroyBuffer },
    { "vkDestroyBufferView", (PFN_vkVoidFunction) vkDestroyBufferView },
    { "vkDestroyCommandPool", (PFN_vkVoidFunction) vkDestroyCommandPool },
    { "vkDestroyDescriptorPool", (PFN_vkVoidFunction) vkDestroyDescriptorPool },
    { "vkDestroyDescriptorSetLayout", (PFN_vkVoidFunction) vkDestroyDescriptorSetLayout },
    { "vkDestroyDescriptorUpdateTemplate", (PFN_vkVoidFunction) vkDestroyDescriptorUpdateTemplate },
    { "vkDestroyDevice", (PFN_vkVoidFunction) vkDestroyDevice },
    { "vkDestroyEvent", (PFN_vkVoidFunction) vkDestroyEvent },
    { "vkDestroyFence", (PFN_vkVoidFunction) vkDestroyFence },
    { "vkDestroyFramebuffer", (PFN_vkVoidFunction) vkDestroyFramebuffer },
    { "vkDestroyImage", (PFN_vkVoidFunction) vkDestroyImage },
    { "vkDestroyImageView", (PFN_vkVoidFunction) vkDestroyImageView },
    { "vkDestroyInstance", (PFN_vkVoidFunction) vkDestroyInstance },
    { "vkDestroyPipeline", (PFN_vkVoidFunction) vkDestroyPipeline },
    { "vkDestroyPipelineCache", (PFN_vkVoidFunction) vkDestroyPipelineCache },
    { "vkDestroyPipelineLayout", (PFN_vkVoidFunction) vkDestroyPipelineLayout },
    { "vkDestroyQueryPool", (PFN_vkVoidFunction) vkDestroyQueryPool },
    { "vkDestroyRenderPass", (PFN_vkVoidFunction) vkDestroyRenderPass },
    { "vkDestroySampler", (PFN_vkVoidFunction) vkDestroySampler },
    { "vkDestroySamplerYcbcrConversion", (PFN_vkVoidFunction) vkDestroySamplerYcbcrConversion },
    { "vkDestroySemaphore", (PFN_vkVoidFunction) vkDestroySemaphore },
    { "vkDestroyShaderModule", (PFN_vkVoidFunction) vkDestroyShaderModule },
    { "vkDestroySurfaceKHR", (PFN_vkVoidFunction) vkDestroySurfaceKHR },
    { "vkDestroySwapchainKHR", (PFN_vkVoidFunction) vkDestroySwapchainKHR },
    { "vkDeviceWaitIdle", (PFN_vkVoidFunction) vkDeviceWaitIdle },
    { "vkEndCommandBuffer", (PFN_vkVoidFunction) vkEndCommandBuffer },
    { "vkEnumerateDeviceExtensionProperties", (PFN_vkVoidFunction) vkEnumerateDeviceExtensionProperties },
    { "vkEnumerateDeviceLayerProperties", (PFN_vkVoidFunction) vkEnumerateDeviceLayerProperties },
    { "vkEnumerateInstanceExtensionProperties", (PFN_vkVoidFunction) vkEnumerateInstanceExtensionProperties },
    { "vkEnumerateInstanceLayerProperties", (PFN_vkVoidFunction) vkEnumerateInstanceLayerProperties },
    { "vkEnumerateInstanceVersion", (PFN_vkVoidFunction) vkEnumerateInstanceVersion },
    { "vkEnumeratePhysicalDeviceGroups", (PFN_vkVoidFunction) vkEnumeratePhysicalDeviceGroups },
    { "vkEnumeratePhysicalDevices", (PFN_vkVoidFunction) vkEnumeratePhysicalDevices },
    { "vkFlushMappedMemoryRanges", (PFN_vkVoidFunction) vkFlushMappedMemoryRanges },
    { "vkFreeCommandBuffers", (PFN_vkVoidFunction) vkFreeCommandBuffers },
    { "vkFreeDescriptorSets", (PFN_vkVoidFunction) vkFreeDescriptorSets },
    { "vkFreeMemory", (PFN_vkVoidFunction) vkFreeMemory },
    { "vkGetAndroidHardwareBufferPropertiesANDROID", (PFN_vkVoidFunction) vkGetAndroidHardwareBufferPropertiesANDROID },
    { "vkGetBufferMemoryRequirements", (PFN_vkVoidFunction) vkGetBufferMemoryRequirements },
    { "vkGetBufferMemoryRequirements2", (PFN_vkVoidFunction) vkGetBufferMemoryRequirements2 },
    { "vkGetDescriptorSetLayoutSupport", (PFN_vkVoidFunction) vkGetDescriptorSetLayoutSupport },
    { "vkGetDeviceGroupPeerMemoryFeatures", (PFN_vkVoidFunction) vkGetDeviceGroupPeerMemoryFeatures },
    { "vkGetDeviceGroupPresentCapabilitiesKHR", (PFN_vkVoidFunction) vkGetDeviceGroupPresentCapabilitiesKHR },
    { "vkGetDeviceGroupSurfacePresentModesKHR", (PFN_vkVoidFunction) vkGetDeviceGroupSurfacePresentModesKHR },
    { "vkGetDeviceMemoryCommitment", (PFN_vkVoidFunction) vkGetDeviceMemoryCommitment },
    { "vkGetDeviceProcAddr", (PFN_vkVoidFunction) vkGetDeviceProcAddr },
    { "vkGetDeviceQueue", (PFN_vkVoidFunction) vkGetDeviceQueue },
    { "vkGetDeviceQueue2", (PFN_vkVoidFunction) vkGetDeviceQueue2 },
    { "vkGetEventStatus", (PFN_vkVoidFunction) vkGetEventStatus },
    { "vkGetFenceStatus", (PFN_vkVoidFunction) vkGetFenceStatus },
    { "vkGetImageMemoryRequirements", (PFN_vkVoidFunction) vkGetImageMemoryRequirements },
    { "vkGetImageMemoryRequirements2", (PFN_vkVoidFunction) vkGetImageMemoryRequirements2 },
    { "vkGetImageSparseMemoryRequirements", (PFN_vkVoidFunction) vkGetImageSparseMemoryRequirements },
    { "vkGetImageSparseMemoryRequirements2", (PFN_vkVoidFunction) vkGetImageSparseMemoryRequirements2 },
    { "vkGetImageSubresourceLayout", (PFN_vkVoidFunction) vkGetImageSubresourceLayout },
    { "vkGetInstanceProcAddr", (PFN_vkVoidFunction) vkGetInstanceProcAddr },
    { "vkGetMemoryAndroidHardwareBufferANDROID", (PFN_vkVoidFunction) vkGetMemoryAndroidHardwareBufferANDROID },
    { "vkGetPhysicalDeviceExternalBufferProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceExternalBufferProperties },
    { "vkGetPhysicalDeviceExternalFenceProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceExternalFenceProperties },
    { "vkGetPhysicalDeviceExternalSemaphoreProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceExternalSemaphoreProperties },
    { "vkGetPhysicalDeviceFeatures", (PFN_vkVoidFunction) vkGetPhysicalDeviceFeatures },
    { "vkGetPhysicalDeviceFeatures2", (PFN_vkVoidFunction) vkGetPhysicalDeviceFeatures2 },
    { "vkGetPhysicalDeviceFormatProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceFormatProperties },
    { "vkGetPhysicalDeviceFormatProperties2", (PFN_vkVoidFunction) vkGetPhysicalDeviceFormatProperties2 },
    { "vkGetPhysicalDeviceImageFormatProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceImageFormatProperties },
    { "vkGetPhysicalDeviceImageFormatProperties2", (PFN_vkVoidFunction) vkGetPhysicalDeviceImageFormatProperties2 },
    { "vkGetPhysicalDeviceMemoryProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceMemoryProperties },
    { "vkGetPhysicalDeviceMemoryProperties2", (PFN_vkVoidFunction) vkGetPhysicalDeviceMemoryProperties2 },
    { "vkGetPhysicalDevicePresentRectanglesKHR", (PFN_vkVoidFunction) vkGetPhysicalDevicePresentRectanglesKHR },
    { "vkGetPhysicalDeviceProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceProperties },
    { "vkGetPhysicalDeviceProperties2", (PFN_vkVoidFunction) vkGetPhysicalDeviceProperties2 },
    { "vkGetPhysicalDeviceQueueFamilyProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceQueueFamilyProperties },
    { "vkGetPhysicalDeviceQueueFamilyProperties2", (PFN_vkVoidFunction) vkGetPhysicalDeviceQueueFamilyProperties2 },
    { "vkGetPhysicalDeviceSparseImageFormatProperties", (PFN_vkVoidFunction) vkGetPhysicalDeviceSparseImageFormatProperties },
    { "vkGetPhysicalDeviceSparseImageFormatProperties2", (PFN_vkVoidFunction) vkGetPhysicalDeviceSparseImageFormatProperties2 },
    { "vkGetPhysicalDeviceSurfaceCapabilitiesKHR", (PFN_vkVoidFunction) vkGetPhysicalDeviceSurfaceCapabilitiesKHR },
    { "vkGetPhysicalDeviceSurfaceFormatsKHR", (PFN_vkVoidFunction) vkGetPhysicalDeviceSurfaceFormatsKHR },
    { "vkGetPhysicalDeviceSurfacePresentModesKHR", (PFN_vkVoidFunction) vkGetPhysicalDeviceSurfacePresentModesKHR },
    { "vkGetPhysicalDeviceSurfaceSupportKHR", (PFN_vkVoidFunction) vkGetPhysicalDeviceSurfaceSupportKHR },
    { "vkGetPipelineCacheData", (PFN_vkVoidFunction) vkGetPipelineCacheData },
    { "vkGetQueryPoolResults", (PFN_vkVoidFunction) vkGetQueryPoolResults },
    { "vkGetRenderAreaGranularity", (PFN_vkVoidFunction) vkGetRenderAreaGranularity },
    { "vkGetSwapchainImagesKHR", (PFN_vkVoidFunction) vkGetSwapchainImagesKHR },
    { "vkInvalidateMappedMemoryRanges", (PFN_vkVoidFunction) vkInvalidateMappedMemoryRanges },
    { "vkMapMemory", (PFN_vkVoidFunction) vkMapMemory },
    { "vkMergePipelineCaches", (PFN_vkVoidFunction) vkMergePipelineCaches },
    { "vkQueueBindSparse", (PFN_vkVoidFunction) vkQueueBindSparse },
    { "vkQueuePresentKHR", (PFN_vkVoidFunction) vkQueuePresentKHR },
    { "vkQueueSubmit", (PFN_vkVoidFunction) vkQueueSubmit },
    { "vkQueueWaitIdle", (PFN_vkVoidFunction) vkQueueWaitIdle },
    { "vkResetCommandBuffer", (PFN_vkVoidFunction) vkResetCommandBuffer },
    { "vkResetCommandPool", (PFN_vkVoidFunction) vkResetCommandPool },
    { "vkResetDescriptorPool", (PFN_vkVoidFunction) vkResetDescriptorPool },
    { "vkResetEvent", (PFN_vkVoidFunction) vkResetEvent },
    { "vkResetFences", (PFN_vkVoidFunction) vkResetFences },
    { "vkSetEvent", (PFN_vkVoidFunction) vkSetEvent },
    { "vkTrimCommandPool", (PFN_vkVoidFunction) vkTrimCommandPool },
    { "vkUnmapMemory", (PFN_vkVoidFunction) vkUnmapMemory },
    { "vkUpdateDescriptorSetWithTemplate", (PFN_vkVoidFunction) vkUpdateDescriptorSetWithTemplate },
    { "vkUpdateDescriptorSets", (PFN_vkVoidFunction) vkUpdateDescriptorSets },
    { "vkWaitForFences", (PFN_vkVoidFunction) vkWaitForFences },
};

PFN_vkVoidFunction vkGetInstanceProcAddr(void* instance, const char* name) {
    size_t low = 0, high = sizeof(kEntries) / sizeof(kEntries[0]);
    // without an instance only the global functions, as the specification says
    if (instance == NULL && strcmp(name, "vkCreateInstance") && strcmp(name, "vkEnumerateInstanceVersion")
            && strcmp(name, "vkEnumerateInstanceExtensionProperties") && strcmp(name, "vkEnumerateInstanceLayerProperties")) {
        return NULL;
    }
    while (low < high) {
        size_t mid = (low + high) / 2;
        int c = strcmp(name, kEntries[mid].name);
        if (c == 0) return kEntries[mid].proc;
        if (c < 0) high = mid; else low = mid + 1;
    }
    return NULL;
}
