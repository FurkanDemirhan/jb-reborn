// What an engine does at start-up with the loader (volk / SDL style). Build for the device, link -ldl; exit 0 = as
// Android 10 without a Vulkan driver.
#include <dlfcn.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

typedef void (*fn)(void);
typedef fn (*gipa_t)(void*, const char*);
struct ci { int sType; const void* pNext; uint32_t flags; const void* app; uint32_t nl; const char* const* l;
        uint32_t ne; const char* const* e; };
static int failures;
#define CHECK(c) do { if (!(c)) { printf("FAIL line %d: %s\n", __LINE__, #c); failures++; } } while (0)

int main(void) {
    void* lib = dlopen("libvulkan.so", RTLD_NOW);
    if (lib == NULL) { printf("FAIL dlopen: %s\n", dlerror()); return 1; }
    gipa_t gipa = (gipa_t) dlsym(lib, "vkGetInstanceProcAddr");
    CHECK(gipa != NULL);
    int (*version)(uint32_t*) = (void*) gipa(NULL, "vkEnumerateInstanceVersion");
    int (*exts)(const char*, uint32_t*, void*) = (void*) gipa(NULL, "vkEnumerateInstanceExtensionProperties");
    int (*create)(const struct ci*, const void*, void**) = (void*) gipa(NULL, "vkCreateInstance");
    CHECK(version != NULL); CHECK(exts != NULL); CHECK(create != NULL);
    if (failures) { printf("%d failures\n", failures); return 1; }
    uint32_t v = 0, n = 0, devices = 7;
    CHECK(version(&v) == 0 && v == 0x401000);
    CHECK(exts(NULL, &n, NULL) == 0 && n == 4);
    const char* wanted[] = { "VK_KHR_surface", "VK_KHR_android_surface" };
    const char* wrong[] = { "VK_KHR_no_such" };
    struct ci info = { 1, NULL, 0, NULL, 0, NULL, 2, wanted };
    void* instance = NULL;
    CHECK(create(&info, NULL, &instance) == 0 && instance != NULL);
    struct ci bad = { 1, NULL, 0, NULL, 0, NULL, 1, wrong };
    void* none = NULL;
    CHECK(create(&bad, NULL, &none) == -7 && none == NULL);
    int (*devs)(void*, uint32_t*, void*) = (void*) gipa(instance, "vkEnumeratePhysicalDevices");
    CHECK(devs != NULL && devs(instance, &devices, NULL) == 0 && devices == 0);
    CHECK(gipa(instance, "vkCmdDraw") != NULL);
    CHECK(gipa(instance, "vkNoSuchThing") == NULL);
    CHECK(gipa(NULL, "vkCmdDraw") == NULL);
    CHECK(dlsym(lib, "vkCmdPipelineBarrier") != NULL);
    void (*destroy)(void*, const void*) = (void*) gipa(instance, "vkDestroyInstance");
    destroy(instance, NULL);
    printf("vulkantest: %d failures\n", failures);
    return failures != 0;
}
