#!/bin/sh
# Source fixes for building ART 5.1 with the builder's gcc 4.8 / libstdc++ (5.1 host builds used clang + libc++). Applied to a COPY.
A=$1
# libstdc++ 4.8 std::queue has no allocator-extended constructor
sed -i 's|ScopedArenaQueue<BasicBlock\*> q(allocator.Adapter());|ScopedArenaQueue<BasicBlock*> q((ScopedArenaDeque<BasicBlock*>(allocator.Adapter())));|' $A/compiler/dex/mir_graph.cc
# our libcore/J1 jars are dex 037 (default/static interface methods, Java 8 library); ART 5.1 only knows 035. Accept 035-038 for the host test;
# real support for the 037 bytecode semantics is rung R9 (7.1 runtime).
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/dex_file.cc"
s = open(p).read()
s = s.replace("return (memcmp(version, kDexMagicVersion, sizeof(kDexMagicVersion)) == 0);",
              "return (version[0] == '0' && version[1] == '3' && version[2] >= '5' && version[2] <= '9' && version[3] == 0);   // jbr")
open(p, "w").write(s)
PY
# Rosetta (and Apple) ignore MAP_32BIT: use ART's own low-4GB linear allocator on x86_64 hosts too (mem_map.h hard-codes it off for x86_64 Linux)
sed -i 's|#if defined(__LP64__) \&\& (!defined(__x86_64__) \|\| defined(__APPLE__))|#if defined(__LP64__)|' $A/runtime/mem_map.h
# jbr [A23]: libbacktrace is a stub on 4.2.2 (Backtrace::Create returns NULL) -> any SIGQUIT thread dump (ANR/Watchdog) SEGVs in DumpNativeStack. Skip native stacks.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/utils.cc"
s = open(p).read()
k = "void DumpNativeStack(std::ostream& os, pid_t tid, const char* prefix,"
i = s.index(k)
a = s.index("#ifdef __linux__", i)
s = s[:a] + "#if 0  // jbr [A23]: no libbacktrace on 4.2.2\n" + s[a + len("#ifdef __linux__\n"):]
open(p, "w").write(s)
PY
# jbr [A29]: the 4.2.2 bionic reports a 128 KB stack for the main thread, so deep recursion (Aurora/Compose layout) died with StackOverflowError 'stack size 124KB'
# although the real limit is RLIMIT_STACK (8 MB). Claim min(RLIMIT_STACK, 3 MB) for the main thread (pages are touched once at startup and released by madvise).
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/thread.cc"
s = open(p).read()
old = "    if (stack_limit.rlim_cur == RLIM_INFINITY) {\n      // Find the default stack size for new threads..."
new = ("    if (stack_limit.rlim_cur != RLIM_INFINITY && stack_limit.rlim_cur > read_stack_size) {  // jbr [A29]\n"
       "      size_t want = stack_limit.rlim_cur < (3u << 20) ? stack_limit.rlim_cur - (64u << 10) : (3u << 20);\n"
       "      if (want > read_stack_size) {\n"
       "        byte* top = reinterpret_cast<byte*>(read_stack_base) + read_stack_size;\n"
       "        tlsPtr_.stack_size = want;\n"
       "        tlsPtr_.stack_begin = top - want;\n"
       "      }\n"
       "    }\n" + old)
assert old in s
s = s.replace(old, new, 1)
open(p, "w").write(s)
PY
# jbr [A32]: ClassLinker::ResolveMethodExceptionHandlerTypes used the DEX FILE OF THE CLASS BEING LINKED for every virtual method, but interface default/miranda methods keep the interface as
# declaring class (other dex file in multi-dex apps) -> code item offset applied to the wrong dex -> SIGSEGV in DecodeUnsignedLeb128 (LibreTube, dex2oat AND runtime). Use the method's own dex file.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
old = "  const DexFile::CodeItem* code_item = dex_file.GetCodeItem(method->GetCodeItemOffset());\n  if (code_item == nullptr) {\n    return;  // native or abstract method"
new = "  const DexFile::CodeItem* code_item = method->GetDexFile()->GetCodeItem(method->GetCodeItemOffset());   // jbr [A32]\n  if (code_item == nullptr) {\n    return;  // native or abstract method"
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [A35]: interface default/static/super methods (Java 8, dex 037+) in ART 5.1 - the pieces beyond A32:
#  - ArtMethod::CheckIncompatibleClassChange: invoke-super may target a non-abstract interface method (X.super.m())
#  - FindMethodFromCode<kSuper>: a default method of an interface is called directly (no superclass vtable slot)
#  - MethodVerifier: invoke-static / direct / super are legal on interface classes
python3 - "$A" <<'PY'
import sys
r = sys.argv[1] + "/runtime/"
def sub(path, old, new):
    s = open(r + path).read()
    assert old in s, (path, old[:50])
    open(r + path, "w").write(s.replace(old, new, 1))
sub("mirror/art_method-inl.h", "      return IsConstructor() || IsStatic() || GetDeclaringClass()->IsInterface();",
    "      return IsConstructor() || IsStatic() || (GetDeclaringClass()->IsInterface() && IsAbstract());   // jbr [A35]")
sub("entrypoints/entrypoint_utils-inl.h", "    case kSuper: {\n      mirror::Class* super_class = (*referrer)->GetDeclaringClass()->GetSuperClass();",
    "    case kSuper: {\n      if (resolved_method->GetDeclaringClass()->IsInterface() && !resolved_method->IsAbstract()) {   // jbr [A35]\n        return resolved_method;\n      }\n      mirror::Class* super_class = (*referrer)->GetDeclaringClass()->GetSuperClass();")
sub("verifier/method_verifier.cc", "  if (klass->IsInterface() && method_type != METHOD_INTERFACE) {",
    "  if (klass->IsInterface() && method_type != METHOD_INTERFACE && method_type != METHOD_STATIC &&\n      method_type != METHOD_DIRECT && method_type != METHOD_VIRTUAL) {   // jbr [A35] (invoke-super is METHOD_VIRTUAL)")
PY
# jbr [A36]: the hand-crafted core classes are pre-allocated with a hard-coded vtable size; the J1 Java 8 library gives their interfaces default methods, which ART 5.1 links as
# miranda vtable entries: String (CharSequence.chars/codePoints = +2), Class (reflect.Type.getTypeName = +1). Sizes must match exactly (CHECK_EQ in LinkClass).
python3 - "$A" <<'PY'
import sys
r = sys.argv[1] + "/runtime/mirror/"
def sub(path, old, new):
    s = open(r + path).read()
    assert old in s, (path, old)
    open(r + path, "w").write(s.replace(old, new, 1))
sub("string-inl.h", "uint32_t vtable_entries = Object::kVTableLength + 51;", "uint32_t vtable_entries = Object::kVTableLength + 51 + 2;   // jbr [A36]")
sub("class.h", "uint32_t vtable_entries = Object::kVTableLength + 66;", "uint32_t vtable_entries = Object::kVTableLength + 66 + 4;   // jbr [A36]/[A62] (+1 reflect.Type.getTypeName, +1 Class.getAnnotationsByType, +1 getDeclaredAnnotation, +1 getDeclaredAnnotationsByType)")
PY
# jbr [A37]: D8-compiled Java 8 library code (ConcurrentHashMap, ...) unlocks monitors in an order the 5.1 verifier calls "not unlocking the top of the monitor stack" (soft failure at
# compile time, rejected class at runtime). ART 7 only logs this; do the same.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/verifier/register_line.cc"
s = open(p).read()
old = "      ((verifier_->DexFileVersion() >= 36) ? verifier_->Fail(VERIFY_ERROR_BAD_CLASS_SOFT)\n                                           : verifier_->LogVerifyInfo())\n            << \"monitor-exit not unlocking the top of the monitor stack\";"
new = "      verifier_->LogVerifyInfo() << \"monitor-exit not unlocking the top of the monitor stack\";   // jbr [A37]"
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [A43]: invoke-virtual on a default method of an INTERFACE (D8 min-api 24 output of the Java 8 library, e.g. ChronoZonedDateTime.toInstant): dex2oat aborted ('expected virtual but found interface').
#  - ArtMethod::CheckIncompatibleClassChange(kVirtual): allow non-abstract interface methods
#  - FindMethodFromCode<kVirtual>: such a method is dispatched through the receiver's iftable (its method index is an index in the interface, not in the vtable)
#  - CompilerDriver::ComputeInvokeInfo: no vtable fast path for them (slow path = runtime lookup above)
python3 - "$A" <<'PY'
import sys
r = sys.argv[1]
def sub(path, old, new):
    s = open(r + "/" + path).read()
    assert old in s, (path, old[:60])
    open(r + "/" + path, "w").write(s.replace(old, new, 1))
sub("runtime/mirror/art_method-inl.h", "      return IsDirect() || (methods_class->IsInterface() && !IsMiranda());",
    "      return IsDirect() || (methods_class->IsInterface() && !IsMiranda() && IsAbstract());   // jbr [A43]")
sub("runtime/entrypoints/entrypoint_utils-inl.h", "    case kVirtual: {\n      mirror::Class* klass = (*this_object)->GetClass();\n      uint16_t vtable_index = resolved_method->GetMethodIndex();",
    "    case kVirtual: {\n      mirror::Class* klass = (*this_object)->GetClass();\n      if (resolved_method->GetDeclaringClass()->IsInterface() && !resolved_method->IsMiranda()) {   // jbr [A43] (miranda: method index is a vtable slot, keep the vtable path)\n        mirror::ArtMethod* impl = klass->FindVirtualMethodForInterface(resolved_method);\n        if (UNLIKELY(impl == nullptr)) {\n          ThrowIncompatibleClassChangeError(type, resolved_method->GetInvokeType(), resolved_method, *referrer);\n          return nullptr;\n        }\n        return impl;\n      }\n      uint16_t vtable_index = resolved_method->GetMethodIndex();")
sub("compiler/driver/compiler_driver.cc", "  bool result = false;\n  if (resolved_method != nullptr) {\n    *vtable_idx = GetResolvedMethodVTableIndex(resolved_method, orig_invoke_type);",
    "  bool result = false;\n  if (resolved_method != nullptr && !(orig_invoke_type == kVirtual && resolved_method->GetDeclaringClass()->IsInterface())) {   // jbr [A43]\n    *vtable_idx = GetResolvedMethodVTableIndex(resolved_method, orig_invoke_type);")
PY
# jbr [A46]: IMT dispatch of un-overridden DEFAULT interface methods. ART 5.1 FindMethodFromCode<kInterface> trusts embedded_imt[dex_method_index % 64] unless it is the conflict/unimplemented
# marker. Miranda (= not implemented in the class, i.e. every default method the class does not override) entries were never put in the IMT, so another method hashing to the same slot
# (RippleNode.onRemeasured vs DrawModifierNode.onMeasureResultChanged in Compose) was returned for the call -> garbage receiver / NPE. Mark the slot of every miranda interface method as
# CONFLICT so the call takes the full iftable lookup (also for mirandas inherited from the superclass).
python3 - "$A" <<'PY'
import sys
r = sys.argv[1]
def sub(path, old, new):
    s = open(r + "/" + path).read()
    assert old in s, (path, old[:60])
    open(r + "/" + path, "w").write(s.replace(old, new, 1))
sub("runtime/class_linker.cc", "          method_array->SetWithoutChecks<false>(j, miranda_method);\n",
    "          method_array->SetWithoutChecks<false>(j, miranda_method);\n          out_imt->SetReference(interface_method->GetDexMethodIndex() % mirror::Class::kImtSize, runtime->GetImtConflictMethod());   // jbr [A46]\n")
sub("runtime/class_linker.cc", "          if (method->IsMiranda()) {\n            continue;\n          }",
    "          if (method->IsMiranda()) {\n            out_imt->SetReference(interface->GetVirtualMethod(j)->GetDexMethodIndex() % mirror::Class::kImtSize, conflict_method);   // jbr [A46]\n            continue;\n          }")
PY

# jbr [A56]: default-method diamond resolution. LinkInterfaceMethods makes ONE miranda per (name, signature): the FIRST interface of the iftable that declares it. When a class
# implements an interface hierarchy where a sub-interface overrides an abstract super-interface method with a DEFAULT (ChronoLocalDate.isSupported(TemporalField) overrides
# TemporalAccessor.isSupported(TemporalField) in the desugared j$.time of ChatGPT), the abstract super-interface method could be found first and stayed the miranda ->
# AbstractMethodError when the call dispatched to it.  Rule implemented here (Java 8 semantics): a declaration from a MORE SPECIFIC interface (a subtype of the miranda's declaring
# interface) replaces the existing miranda in the miranda list and in every method array already filled.
python3 - "$A" <<'PY'
import sys
r = sys.argv[1]
def sub(path, old, new):
    s = open(r + "/" + path).read()
    assert old in s, (path, old[:60])
    open(r + "/" + path, "w").write(s.replace(old, new, 1))
sub("runtime/class_linker.cc",
"          mirror::ArtMethod* miranda_method = nullptr;\n          for (mirror::ArtMethod* mir_method : miranda_list) {\n            if (interface_name_comparator.HasSameNameAndSignature(\n                mir_method->GetInterfaceMethodIfProxy())) {\n              miranda_method = mir_method;\n              break;\n            }\n          }\n",
"          mirror::ArtMethod* miranda_method = nullptr;\n          size_t miranda_index = 0;   // jbr [A56]\n          for (size_t mi = 0; mi < miranda_list.size(); ++mi) {\n            mirror::ArtMethod* mir_method = miranda_list[mi];\n            if (interface_name_comparator.HasSameNameAndSignature(\n                mir_method->GetInterfaceMethodIfProxy())) {\n              miranda_method = mir_method;\n              miranda_index = mi;\n              break;\n            }\n          }\n"
"          if (miranda_method != nullptr && miranda_method->GetDeclaringClass() != interface_method->GetDeclaringClass() &&\n              miranda_method->GetDeclaringClass()->IsAssignableFrom(interface_method->GetDeclaringClass())) {   // jbr [A56]: more specific interface wins\n            mirror::ArtMethod* better = down_cast<mirror::ArtMethod*>(interface_method->Clone(self));\n            if (UNLIKELY(better == nullptr)) {\n              CHECK(self->IsExceptionPending());  // OOME.\n              return false;\n            }\n            mirror::ArtMethod* old_miranda = miranda_method;\n            miranda_list[miranda_index] = better;\n            for (size_t x = 0; x < i; ++x) {\n              mirror::ObjectArray<mirror::ArtMethod>* earlier = iftable->GetMethodArray(x);\n              if (earlier == nullptr) continue;\n              for (int32_t y = 0; y < earlier->GetLength(); ++y) {\n                if (earlier->GetWithoutChecks(y) == old_miranda) earlier->SetWithoutChecks<false>(y, better);\n              }\n            }\n            for (size_t y = 0; y < j; ++y) {\n              if (method_array->GetWithoutChecks(y) == old_miranda) method_array->SetWithoutChecks<false>(y, better);\n            }\n            miranda_method = better;\n          }\n")
PY
# jbr [A60]: FindMethodFast<kSuper> (the quick trampoline's fast path, entrypoint_utils-inl.h) indexed the SUPERCLASS vtable with the method index of an interface DEFAULT method
#  (`Iface.super.m()`, e.g. LocalDateTime.query -> ChronoLocalDateTime.super.query): out-of-bounds read -> garbage ArtMethod* -> SIGSEGV (si_addr 0xa14f8) in AOT-compiled boot code
#  (found by tests/selftest CrashProbeTests, subagent triage 1209-043839-e36fb).  A35 only fixed FindMethodFromCode<kSuper>; the fast path has the same rule now.
python3 - "$A" <<'PY'
import sys
r = sys.argv[1] + "/runtime/"
p = r + "entrypoints/entrypoint_utils-inl.h"
s = open(p).read()
old = "  } else if (type == kSuper) {\n    return referrer->GetDeclaringClass()->GetSuperClass()\n                   ->GetVTableEntry(resolved_method->GetMethodIndex());"
new = "  } else if (type == kSuper) {\n    if (resolved_method->GetDeclaringClass()->IsInterface() && !resolved_method->IsAbstract()) {   // jbr [A60]\n      return resolved_method;\n    }\n    return referrer->GetDeclaringClass()->GetSuperClass()\n                   ->GetVTableEntry(resolved_method->GetMethodIndex());"
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [A61]: StackVisitor::GetThisObject() CHECK-aborted the whole process ("Failed to read vreg 4 of kind 0", stack.h:585, then SIGSEGV in the abort's own stack dump) when an
#  exception was thrown from a runtime helper called by a compiled DEFAULT-method frame (selftest JavaTimeInstantTests.testOffsetDateTimeIsEqual, found with scripts/art/tools/segv-tracer).
#  The caller (CurrentMethodVisitor in Thread::GetCurrentLocationForThrow) only needs `this` for the ThrowLocation: use the non-aborting GetVReg and return null when it is not readable.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/stack.cc"
s = open(p).read()
old = "      return reinterpret_cast<mirror::Object*>(GetVReg(m, reg, kReferenceVReg));"
new = "      uint32_t this_val = 0;   // jbr [A61]\n      if (!GetVReg(m, reg, kReferenceVReg, &this_val)) {\n        return nullptr;\n      }\n      return reinterpret_cast<mirror::Object*>(this_val);"
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [A64]: Thread::GetCurrentLocationForThrow() asked CurrentMethodVisitor to ABORT when the dex pc of the top managed frame cannot be found. artInvokeInterfaceTrampoline overwrites the
#  callee-save frame's method slot with the resolved target and tail-calls it (SetTopOfStack pc is 0): a throw from a just-entered default-method clone (LocalDateTime.toInstant -> toEpochSecond)
#  therefore walked (toInstant, pc 0) -> "Failed to find Dex offset for PC offset ..." -> abort + SIGSEGV in the abort's stack dump (subagent triage 1209-081512-8e1bf).  The location is only
#  used for the exception's throw location: tolerate an unknown pc (DexFile::kDexNoIndex) and let the real Java exception propagate.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/thread.cc"
s = open(p).read()
old = "  CurrentMethodVisitor visitor(this, context, true);\n  visitor.WalkStack(false);\n  ReleaseLongJumpContext(context);\n  return ThrowLocation("
new = "  CurrentMethodVisitor visitor(this, context, false);   // jbr [A64]: do not abort when the pc cannot be mapped\n  visitor.WalkStack(false);\n  ReleaseLongJumpContext(context);\n  return ThrowLocation("
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
