// jbr [ART R2]: libc++abi minus the unwinder. ART is built -fno-exceptions and so is libc++ here (-D_LIBCPP_NO_EXCEPTIONS): a C++ throw can never happen,
// so the exception entry points just abort. This avoids shipping the LLVM unwinder (and its 5.x _Unwind ABI) on a 4.2.2 system.
#include <stdlib.h>
#include <stddef.h>
#include <exception>
namespace std {
static terminate_handler g_term = 0;
terminate_handler set_terminate(terminate_handler f) noexcept { terminate_handler o = g_term; g_term = f; return o; }
terminate_handler get_terminate() noexcept { return g_term; }
void terminate() noexcept { if (g_term) g_term(); abort(); }
bool uncaught_exception() noexcept { return false; }
unexpected_handler set_unexpected(unexpected_handler f) noexcept { return f; }
unexpected_handler get_unexpected() noexcept { return 0; }
void unexpected() { abort(); }
exception::~exception() noexcept { }
const char* exception::what() const noexcept { return "std::exception"; }
bad_exception::~bad_exception() noexcept { }
const char* bad_exception::what() const noexcept { return "std::bad_exception"; }
}
extern "C" {
void* __cxa_allocate_exception(size_t) { abort(); }
void __cxa_free_exception(void*) { abort(); }
void __cxa_throw(void*, void*, void (*)(void*)) { abort(); }
void* __cxa_begin_catch(void*) { abort(); }
void __cxa_end_catch() { abort(); }
void __cxa_rethrow() { abort(); }
void __cxa_call_unexpected(void*) { abort(); }
void* __cxa_get_exception_ptr(void*) { abort(); }
int __gxx_personality_v0() { abort(); }
void __cxa_pure_virtual() { abort(); }
void __cxa_deleted_virtual() { abort(); }
}
