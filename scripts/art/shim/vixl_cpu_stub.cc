// jbr [ART R1]: vixl cpu-a64.cc is arm64 inline asm (cache maintenance); a x86_64 host never executes generated code.
#include "a64/cpu-a64.h"
namespace vixl {
void CPU::SetUp() { }
void CPU::EnsureIAndDCacheCoherency(void*, size_t) { }
}
