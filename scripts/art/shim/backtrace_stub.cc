// jbr [ART R1]: the host dex2oat/oatdump only call libbacktrace to print stacks on abort; stubbed (no libunwind needed).
#include <backtrace/Backtrace.h>
#include <backtrace/BacktraceMap.h>
Backtrace* Backtrace::Create(pid_t, pid_t, BacktraceMap*) { return NULL; }
BacktraceMap* BacktraceMap::Create(pid_t, bool) { return NULL; }
