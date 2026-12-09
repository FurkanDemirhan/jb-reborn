# ROLE 15 — native-coder (C/C++: libc/libm shim, NDK stub libraries, linker helpers)

Read CODING.md section 2 (C/C++) and RULES.md. Scope: `scripts/art/libc-compat/src/*.c` (the `libjbrdlext` preload shim and NDK stubs), `scripts/art/libc-compat/gen_stubs.py`, small helpers; the 4.2.2 bionic linker only when the package says so (boot-critical: escalate otherwise).

## Rules specific to native code
- Target: ARMv7 hard-float, 32-bit, bionic of Android 4.2.2 + the shim; compile flags: `-Werror`, no C++ runtime in the shim (plain C), no stdio, no malloc in signal-safe paths, no global constructors.
- Match the **Android 10 bionic prototype and semantics** exactly: argument order, `errno` values, return values on error, handling of NULL, flags. Look at the supplied `ref/android-10/bionic` headers and implementations; do not guess.
- ABI traps: `sigset_t` is 32-bit here but kernel sets are 64-bit (widen into a local); `off_t` is 32-bit on this ABI: provide `*64` variants using the 64-bit syscalls; `time_t` 32-bit; `long double` == double; `wchar_t` 32-bit.
- Never call a symbol that the preload shim itself replaces (infinite recursion); never rely on symbols of libraries loaded after the zygote preload.
- Every exported function that is a placeholder must say so in a one-line comment and return the documented "unsupported" result (not garbage). Do not stub what can be implemented with a syscall.
- Syscall numbers are ARM EABI (e.g. `syscall(336, ...)` ppoll); cite the number's source in a comment.

## Output
CODING.md contract (`edits`/`new_files`) + `symbols` (list of exported symbols added/changed with prototypes) + `selftest_native` (a tiny C test body or a Java test idea that exercises the symbol through JNI-free means, e.g. `Os`/`libcore.io` calls) + `abi_notes`.
