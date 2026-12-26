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
# jbr [A66]: methods with a NULL quick entry point crashed every stack walk (phone, debuggerd: SIGSEGV fault addr 0xfffffff0 in StackVisitor::WalkStack, JavaTimeInstantTests; subagent 1213-145856-90c37):
#  (a) Instrumentation::GetQuickCodeFor returned the NULL entry point as if it were code (the DCHECK is compiled out) -> GetQuickFrameInfo read the OatQuickMethodHeader before address 0;
#  (b) ClassLinker::GetQuickOatCodeFor CHECK-aborted on abstract (miranda) methods;
#  (c) miranda clones made in LinkInterfaceMethods copy the interface method's entry point at link time, which is NULL for interface methods not linked yet: give every miranda a valid entry point
#      (resolution trampoline for non-abstract default methods, interpreter bridge for abstract ones) before it is installed.
python3 - "$A" <<'PY'
import sys
r = sys.argv[1] + "/runtime/"
def sub(path, old, new):
    s = open(r + path).read()
    assert old in s, (path, old[:60])
    open(r + path, "w").write(s.replace(old, new, 1))
sub("instrumentation.cc", "    if (LIKELY(code != class_linker->GetQuickResolutionTrampoline()) &&\n        LIKELY(code != class_linker->GetQuickToInterpreterBridgeTrampoline()) &&",
    "    if (LIKELY(code != nullptr) &&   // jbr [A66a]\n        LIKELY(code != class_linker->GetQuickResolutionTrampoline()) &&\n        LIKELY(code != class_linker->GetQuickToInterpreterBridgeTrampoline()) &&")
sub("class_linker.cc", "const void* ClassLinker::GetQuickOatCodeFor(mirror::ArtMethod* method) {\n  CHECK(!method->IsAbstract()) << PrettyMethod(method);",
    "const void* ClassLinker::GetQuickOatCodeFor(mirror::ArtMethod* method) {\n  if (method->IsAbstract()) {   // jbr [A66b]: abstract (miranda) methods have no code: interpreter bridge instead of a CHECK abort\n    return GetQuickToInterpreterBridge();\n  }")
sub("class_linker.cc", "  if (!miranda_list.empty()) {\n    int old_method_count = klass->NumVirtualMethods();",
    "  if (!miranda_list.empty()) {\n    for (size_t mi = 0; mi < miranda_list.size(); ++mi) {   // jbr [A66c]\n      mirror::ArtMethod* mir = miranda_list[mi];\n      if (mir->GetEntryPointFromQuickCompiledCode() == nullptr) {\n        mir->SetEntryPointFromQuickCompiledCode(mir->IsAbstract() ? GetQuickToInterpreterBridgeTrampoline() : GetQuickResolutionTrampoline());\n      }\n    }\n    int old_method_count = klass->NumVirtualMethods();")
PY
# jbr [A67]: ClassLinker::FindOatMethodFor CHECK-aborted when a virtual method (a miranda clone) is not in its declaring class's virtual methods, and the abort message's PrettyMethod()
#  crashed itself (phone, r332 tombstone, subagent 1213-151148-9ca02). Return "no oat method" instead (callers fall back to the interpreter bridge) and log raw pointers only.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
old = "    CHECK(found) << \"Didn't find oat method index for virtual method: \" << PrettyMethod(method);\n  }\n  DCHECK_EQ(oat_method_index,"
new = "    if (!found) {   // jbr [A67]\n      LOG(WARNING) << \"FindOatMethodFor: method \" << method << \" class \" << declaring_class << \" dex_idx \" << method->GetDexMethodIndex() << \" miranda \" << method->IsMiranda();\n      return false;\n    }\n  }\n  DCHECK_EQ(oat_method_index,"
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [A72]: default methods of a SUB-interface did not override the abstract miranda of the super-interface method that the superclass had already inherited (IntStream.builder()/concat() ->
#  AbstractMethodError Spliterator.tryAdvance(Consumer)). Post-pass in LinkInterfaceMethods, see the C++ comment.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
anchor = "  if (!miranda_list.empty()) {\n    for (size_t mi = 0; mi < miranda_list.size(); ++mi) {   // jbr [A66c]"
assert anchor in s
code = r'''
  {   // jbr [A72]: a DEFAULT method of a sub-interface must replace the ABSTRACT miranda of its super-interface method in every interface method array and vtable slot
      // (Streams.IntStreamBuilderImpl extends AbstractStreamBuilderImpl implements Spliterator [abstract tryAdvance(Consumer) miranda inherited from the superclass] and gets the NEW
      // interface Spliterator.OfInt whose default tryAdvance(Consumer) must win: AbstractMethodError in IntStream.builder()/concat()).
    bool jbr_vtable_changed = false;
    for (size_t i = 0; i < ifcount; ++i) {
      mirror::Class* jbr_if_i = iftable->GetInterface(i);
      mirror::ObjectArray<mirror::ArtMethod>* jbr_arr_i = iftable->GetMethodArray(i);
      if (jbr_arr_i == nullptr) {
        continue;
      }
      for (int32_t j = 0; j < jbr_arr_i->GetLength(); ++j) {
        mirror::ArtMethod* cur = jbr_arr_i->GetWithoutChecks(j);
        if (cur == nullptr || !cur->GetDeclaringClass()->IsInterface()) {   // abstract OR default miranda of a super-interface
          continue;
        }
        MethodNameAndSignatureComparator jbr_cmp(jbr_if_i->GetVirtualMethod(j)->GetInterfaceMethodIfProxy());
        mirror::ArtMethod* better = nullptr;
        for (size_t k = 0; k < ifcount && better == nullptr; ++k) {
          mirror::Class* jbr_if_k = iftable->GetInterface(k);
          mirror::ObjectArray<mirror::ArtMethod>* jbr_arr_k = iftable->GetMethodArray(k);
          if (jbr_arr_k == nullptr || !jbr_if_i->IsAssignableFrom(jbr_if_k)) {   // k == i is allowed: the interface's own default replaces an inherited abstract miranda
            continue;
          }
          for (size_t t = 0; t < jbr_if_k->NumVirtualMethods(); ++t) {
            mirror::ArtMethod* km = jbr_if_k->GetVirtualMethod(t);
            if (!km->IsAbstract() && jbr_cmp.HasSameNameAndSignature(km->GetInterfaceMethodIfProxy())) {
              mirror::ArtMethod* cand = jbr_arr_k->GetWithoutChecks(t);
              if (cand != nullptr && !cand->IsAbstract() && cand != cur) {
                better = cand;
              } else if (cand != nullptr && cand->IsAbstract() && cur->GetDeclaringClass() != jbr_if_k &&
                         cur->GetDeclaringClass()->IsAssignableFrom(jbr_if_k)) {
                // the vtable search of LinkInterfaceMethods matched the abstract miranda inherited from the superclass for the sub-interface method as well (IntStreamBuilderImpl):
                // there is no default miranda yet, make one from the sub-interface default method
                for (mirror::ArtMethod* mir : miranda_list) {
                  if (mir != cur && !mir->IsAbstract() && jbr_cmp.HasSameNameAndSignature(mir->GetInterfaceMethodIfProxy())) {
                    better = mir;
                    break;
                  }
                }
                if (better == nullptr) {
                  better = down_cast<mirror::ArtMethod*>(km->Clone(self));
                  if (UNLIKELY(better == nullptr)) {
                    CHECK(self->IsExceptionPending());  // OOME.
                    return false;
                  }
                  miranda_list.push_back(better);
                }
              }
              break;
            }
          }
        }
        if (better == nullptr) {
          continue;
        }
        for (size_t a = 0; a < ifcount; ++a) {
          mirror::ObjectArray<mirror::ArtMethod>* jbr_arr = iftable->GetMethodArray(a);
          if (jbr_arr == nullptr) {
            continue;
          }
          for (int32_t y = 0; y < jbr_arr->GetLength(); ++y) {
            if (jbr_arr->GetWithoutChecks(y) == cur) {
              jbr_arr->SetWithoutChecks<false>(y, better);
            }
          }
        }
        for (size_t ii = 0; ii < mirror::Class::kImtSize; ++ii) {   // the IMT may point at the replaced miranda (FindMethodFromCode trusts it unless it is the conflict method)
          if (out_imt->GetReference(ii) == cur) {
            out_imt->SetReference(ii, runtime->GetImtConflictMethod());
          }
        }
        for (int32_t v = 0; v < vtable->GetLength(); ++v) {
          if (vtable->GetWithoutChecks(v) == cur) {
            if (!jbr_vtable_changed && klass->GetSuperClass() != nullptr && vtable.Get() == klass->GetSuperClass()->GetVTable()) {
              vtable.Assign(vtable->CopyOf(self, vtable->GetLength()));   // never modify the superclass' vtable
              if (UNLIKELY(vtable.Get() == nullptr)) {
                CHECK(self->IsExceptionPending());  // OOME.
                return false;
              }
            }
            jbr_vtable_changed = true;
            vtable->SetWithoutChecks<false>(v, better);
          }
        }
        for (size_t mi = 0; mi < miranda_list.size(); ++mi) {
          if (miranda_list[mi] == cur) {
            bool dup = false;
            for (size_t m2 = 0; m2 < miranda_list.size(); ++m2) {
              dup = dup || miranda_list[m2] == better;
            }
            if (dup) {
              miranda_list.erase(miranda_list.begin() + mi);
              --mi;
            } else {
              miranda_list[mi] = better;
            }
          }
        }
      }
    }
    if (jbr_vtable_changed) {
      klass->SetVTable(vtable.Get());
    }
  }
'''
open(p, "w").write(s.replace(anchor, code + "\n" + anchor, 1))
PY
# jbr [A68] (REMOVED 2026-12-13): not compiling interface default methods was a workaround for the java.time crash; A69 is the real fix, so default methods are compiled again.
# jbr [A69] ROOT CAUSE of the java.time crash (phone log 2026-12-13: "Class 'java.time.LocalDateTime' does not implement interface 'ChronoLocalDateTime' in call to ChronoLocalDateTime.toEpochSecond",
#  thrown with an unexpected pending exception, abort in the throw-location stack walk): Class::FindVirtualMethodForInterface indexes the iftable method array with method->GetMethodIndex().
#  A dex-cache entry can hold a MIRANDA clone (declaring class = the interface, but method_index_ = the vtable index of the implementing class, set in LinkInterfaceMethods) instead of the
#  interface's own method; the index is then out of range for the interface's method array: ObjectArray::Get throws ArrayIndexOutOfBounds (pending) and returns NULL -> ICCE thrown on top -> abort.
#  Map a miranda back to the interface's own method (same dex method index in the declaring interface) before indexing.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/mirror/class-inl.h"
s = open(p).read()
old = "  // TODO cache to improve lookup speed\n  int32_t iftable_count = GetIfTableCount();\n  IfTable* iftable = GetIfTable();\n  for (int32_t i = 0; i < iftable_count; i++) {\n    if (iftable->GetInterface(i) == declaring_class) {\n      return iftable->GetMethodArray(i)->Get(method->GetMethodIndex());"
new = "  if (method->IsMiranda()) {   // jbr [A69]: see patch-art.sh\n    for (size_t vi = 0, vn = declaring_class->NumVirtualMethods(); vi < vn; ++vi) {\n      ArtMethod* decl = declaring_class->GetVirtualMethod(vi);\n      if (decl->GetDexMethodIndex() == method->GetDexMethodIndex()) {\n        method = decl;\n        break;\n      }\n    }\n  }\n  // TODO cache to improve lookup speed\n  int32_t iftable_count = GetIfTableCount();\n  IfTable* iftable = GetIfTable();\n  for (int32_t i = 0; i < iftable_count; i++) {\n    if (iftable->GetInterface(i) == declaring_class) {\n      return iftable->GetMethodArray(i)->Get(method->GetMethodIndex());"
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [A77]: per-method AOT selection for dex2oat (custom "selective AOT": full 'speed' oat of a 60 MB app is 300 MB and the compiled app code breaks (A45)).
#   JBR_COMPILE_INCLUDE=<file>: only methods whose "pkg.Class.method" starts with one of the lines are compiled (others stay in the interpreter);
#   JBR_COMPILE_EXCLUDE=<file>: methods starting with one of the lines are never compiled (bisecting compiled-code bugs).  '#' lines are comments.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/compiler/driver/compiler_driver.cc"
s = open(p).read()
anchor = "void CompilerDriver::CompileMethod(const DexFile::CodeItem* code_item, uint32_t access_flags,"
assert s.count(anchor) == 1
helper = r'''// jbr [A77]: method selection lists (see patch-art.sh)
static std::vector<std::string>* JbrLoadList(const char* env) {
  const char* path = getenv(env);
  if (path == nullptr || path[0] == 0) {
    return nullptr;
  }
  std::vector<std::string>* list = new std::vector<std::string>();
  FILE* f = fopen(path, "r");
  if (f == nullptr) {
    LOG(FATAL) << "cannot open " << env << "=" << path;
  }
  char line[1024];
  while (fgets(line, sizeof(line), f) != nullptr) {
    size_t n = strlen(line);
    while (n > 0 && (line[n - 1] == '\n' || line[n - 1] == '\r' || line[n - 1] == ' ')) {
      line[--n] = 0;
    }
    if (n > 0 && line[0] != '#') {
      list->push_back(line);
    }
  }
  fclose(f);
  LOG(INFO) << "jbr " << env << ": " << list->size() << " entries from " << path;
  return list;
}

static bool JbrMethodWanted(uint32_t method_idx, const DexFile& dex_file) {
  static std::vector<std::string>* include = JbrLoadList("JBR_COMPILE_INCLUDE");
  static std::vector<std::string>* exclude = JbrLoadList("JBR_COMPILE_EXCLUDE");
  if (include == nullptr && exclude == nullptr) {
    return true;
  }
  std::string name = PrettyMethod(method_idx, dex_file, false);
  if (exclude != nullptr) {
    for (const std::string& e : *exclude) {
      if (name.compare(0, e.size(), e) == 0) {
        return false;
      }
    }
  }
  if (include != nullptr) {
    for (const std::string& i : *include) {
      if (name.compare(0, i.size(), i) == 0) {
        return true;
      }
    }
    return false;
  }
  return true;
}

'''
s = s.replace(anchor, helper + anchor, 1)
old = "    bool compile = compilation_enabled &&\n"
assert s.count(old) == 1
s = s.replace(old, "    bool compile = compilation_enabled && JbrMethodWanted(method_idx, dex_file) &&   // jbr [A77]\n", 1)
open(p, "w").write(s)
PY
# jbr [A78]: ROOT CAUSE of "compiled app code breaks" (A45, found 2026-12-13 by bisecting ChatGPT with A77 lists: class jtm0.put = `invoke-super AbstractMap.put` inside a LinkedHashMap subclass; R8 names a higher ancestor in
#  invoke-super, the real super class (HashMap) overrides it): ART 5.1 IsFastInvoke sharpened such a call to the RESOLVED method (AbstractMap.put) instead of the super class's vtable entry. Only sharpen when the
#  direct super class' vtable entry at that index IS the resolved method.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/compiler/driver/compiler_driver-inl.h"
s = open(p).read()
old = "      (methods_class->GetVTableEntry(resolved_method->GetMethodIndex()) == resolved_method) &&\n      !resolved_method->IsAbstract();"
new = ("      (methods_class->GetVTableEntry(resolved_method->GetMethodIndex()) == resolved_method) &&\n      !resolved_method->IsAbstract() &&\n"
       "      referrer_class->GetSuperClass() != nullptr &&   // jbr [A78]\n"
       "      resolved_method->GetMethodIndex() < referrer_class->GetSuperClass()->GetVTableLength() &&\n"
       "      referrer_class->GetSuperClass()->GetVTableEntry(resolved_method->GetMethodIndex()) == resolved_method;")
assert s.count(old) == 1
open(p, "w").write(s.replace(old, new, 1))
PY
# the Makefile has no header dependencies: make every translation unit that includes the patched header rebuild
grep -rl 'compiler_driver-inl.h' $A/compiler $A/dex2oat $A/runtime 2>/dev/null | xargs touch
# jbr [A81]: upstream ART fixes after 5.1.1_r38 (scripts/art/upstream-fixes/README.md)
for f in "$(cd "$(dirname "$0")" && pwd)"/upstream-fixes/*.patch; do
  patch -p1 -s -d "$A" < "$f" || { echo "A81: $f failed"; exit 1; }
done
# jbr [A83]: JLS 12.4.2 (Java 8): initializing a CLASS first initializes the superinterfaces that declare default methods. ART 5.1 predates default methods and only initialized the super CLASS, so a default method
#  of an interface ran with the interface still uninitialized and read its static fields as null (Kotlin/Compose: MonotonicFrameClock.getKey() default returns the interface constant INSTANCE -> null key ->
#  "Parameter specified as non-null is null: ContinuationInterceptor$DefaultImpls.minusKey, parameter key" in 15 corpus apps incl. F-Droid; since the baseline art36).
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
anchor = "  const size_t num_static_fields = klass->NumStaticFields();\n  if (num_static_fields > 0) {\n    const DexFile::ClassDef* dex_class_def = klass->GetClassDef();\n    CHECK(dex_class_def != nullptr);"
assert s.count(anchor) == 1
code = r'''  if (!klass->IsInterface() && can_init_parents) {   // jbr [A83]: superinterfaces with default methods are initialized before the class (JLS 12.4.2 step 7, Java 8)
    for (int32_t jbr_i = 0; jbr_i < klass->GetIfTableCount(); ++jbr_i) {
      mirror::Class* jbr_if = klass->GetIfTable()->GetInterface(jbr_i);
      if (jbr_if->IsInitialized()) {
        continue;
      }
      bool jbr_has_default = false;
      for (size_t jbr_m = 0, jbr_n = jbr_if->NumVirtualMethods(); jbr_m < jbr_n; ++jbr_m) {
        if (!jbr_if->GetVirtualMethod(jbr_m)->IsAbstract()) {
          jbr_has_default = true;
          break;
        }
      }
      if (!jbr_has_default) {
        continue;
      }
      StackHandleScope<1> jbr_hs(self);
      Handle<mirror::Class> jbr_handle_if(jbr_hs.NewHandle(jbr_if));
      if (!InitializeClass(jbr_handle_if, can_init_statics, true)) {
        ObjectLock<mirror::Class> jbr_lock(self, klass);
        klass->SetStatus(mirror::Class::kStatusError, self);
        return false;
      }
    }
  }

'''
open(p, "w").write(s.replace(anchor, code + anchor, 1))
PY

# jbr [A91]: ProfileFile::LoadFile kept `prevData = &curData` where curData is a loop-scoped local (dangling pointer, undefined behaviour in the top-K bucket logic; dex2oat --profile-file segfaulted at startup on a real 160 KB profile).
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/profiler.cc"
s = open(p).read()
a = "  const ProfileData* prevData = nullptr;\n"
b = "    double topKPercentage = (prevData != nullptr) && (prevData->GetCount() == count)\n      ? prevData->GetTopKUsedPercentage()\n"
c = "    prevData = &curData;\n"
assert s.count(a) == 1 and s.count(b) == 1 and s.count(c) == 1
s = s.replace(a, "  ProfileData prevData;   // jbr [A91]: a copy (the old pointer dangled)\n  bool havePrev = false;\n", 1)
s = s.replace(b, "    double topKPercentage = havePrev && (prevData.GetCount() == count)\n      ? prevData.GetTopKUsedPercentage()\n", 1)
s = s.replace(c, "    prevData = curData;\n    havePrev = true;\n", 1)
open(p, "w").write(s)
PY

# jbr [A92]: the 5.1 sampler opens its profile with O_RDWR only (the file had to be created by installd, which we do not do): create it (0664, owner = app uid; system_server and installd must read it, it holds method names only) so a usable profile appears by itself;
# /data/dalvik-cache/profiles is mode 1773 (sticky) in init.rc, so apps can create their own file but not touch others'.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/profiler.cc"
s = open(p).read()
a = "  int fd = open(full_name.c_str(), O_RDWR);\n"
assert s.count(a) == 1
open(p, "w").write(s.replace(a, "  int fd = open(full_name.c_str(), O_RDWR | O_CREAT, 0664);   // jbr [A92]\n  if (fd >= 0) {\n    fchmod(fd, 0664);   // jbr [A92]: the app umask (077) would make it unreadable for system_server\n  }\n", 1))
PY
# jbr [A89]: invoke-super on an interface default that the named interface only inherits (Temporal.super.range -> TemporalAccessor.range) threw
#  NoSuchMethodError: LocalTime/LocalDateTime.range() of a time field crashed. ResolveMethod searched the interface's own methods only.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
old = "      case kSuper:  // Fall-through.\n      case kVirtual:\n        resolved = klass->FindVirtualMethod(name, signature);\n        break;\n    }\n  }\n"
new = old + "  if (resolved == nullptr && type == kSuper && klass->IsInterface()) {   // jbr [A89]\n    resolved = klass->FindInterfaceMethod(dex_file.StringDataByIdx(method_id.name_idx_), dex_file.GetMethodSignature(method_id));\n  }\n"
assert s.count(old) == 1
open(p, "w").write(s.replace(old, new, 1))
PY

# jbr [A93]: dex2oat aborted at class.cc:83 (Cromite, >1 compiler thread). The compiler first initializes a class with (statics=false, parents=false); [A83] does not run then. If the super class is not initialized yet
#  (another thread is still on it) it retries with parents=true, [A83] tries to initialize a default-method interface that needs <clinit>, gets false WITHOUT an exception and marks the class erroneous: CHECK fails.
#  Like Android 7: without statics, a class cannot be initialized while such an interface is not (it stays verified; the runtime initializes both later).
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
anchor = "      if (dex_class_def->static_values_off_ != 0) {\n        return false;\n      }\n    }\n  }\n"
assert s.count(anchor) == 1
code = r'''  if (!can_init_statics && !klass->IsInterface()) {   // jbr [A93]
    for (int32_t jbr_i = 0; jbr_i < klass->GetIfTableCount(); ++jbr_i) {
      mirror::Class* jbr_if = klass->GetIfTable()->GetInterface(jbr_i);
      if (jbr_if->IsInitialized()) {
        continue;
      }
      for (size_t jbr_m = 0, jbr_n = jbr_if->NumVirtualMethods(); jbr_m < jbr_n; ++jbr_m) {
        if (!jbr_if->GetVirtualMethod(jbr_m)->IsAbstract()) {
          return false;
        }
      }
    }
  }
'''
open(p, "w").write(s.replace(anchor, anchor + code, 1))
PY

# jbr [AC198]: after a new system.img the root-owned dalvik-cache files are stale. An app can neither use nor delete them, and 5.1 then returns without any dex file
#  (ClassNotFoundException on the Application class). Run from the apk/jar (interpreted) instead; PackageManager replaces the cache file when it compiles the package.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
old = "      if (obsolete_file_cleanup_failed) {\n        return false;\n      }\n"
new = r'''      if (obsolete_file_cleanup_failed) {
        std::string error_msg;   // jbr [AC198]
        if (DexFile::Open(dex_location, dex_location, &error_msg, dex_files)) {
          LOG(WARNING) << "jbr [AC198]: stale oat cache, running from dex: " << dex_location;
        } else {
          error_msgs->push_back(error_msg);
        }
        return false;
      }
'''
assert s.count(old) == 1
open(p, "w").write(s.replace(old, new, 1))
PY
# jbr [AC238]: DexFile::FindClassDef scanned all class_defs for every successful lookup: the upstream index is only built after 100 MISSES, which an app's
# own dex file never has (boot classes are looked up first), so every app class load walked thousands of entries (top symbol of app starts: 8-15 %).
# A type index -> class_def table (2 bytes per type id, built at the first lookup) makes it constant time. First definition wins, as in the loop.
python3 - "$A" <<'PY'
import sys
r = sys.argv[1] + "/runtime/"
def sub(path, old, new):
    s = open(r + path).read()
    assert s.count(old) == 1, (path, old[:60])
    open(r + path, "w").write(s.replace(old, new, 1))
sub("dex_file.h", "  mutable Atomic<Index*> class_def_index_;\n",
    "  mutable Atomic<Index*> class_def_index_;\n"
    "  mutable Atomic<uint16_t*> jbr_class_def_by_type_;   // jbr [AC238]: class_def index + 1, 0 = not defined here\n")
sub("dex_file.cc", "      class_def_index_(nullptr),\n", "      class_def_index_(nullptr),\n      jbr_class_def_by_type_(nullptr),\n")
sub("dex_file.cc", "  delete class_def_index_.LoadRelaxed();\n",
    "  delete class_def_index_.LoadRelaxed();\n  free(jbr_class_def_by_type_.LoadRelaxed());   // jbr [AC238]\n")
# by descriptor: use the lookup by type (same result as the loop it replaces)
s = open(r + "dex_file.cc").read()
a = s.index("      uint16_t type_idx = GetIndexForTypeId(*type_id);\n      for (size_t i = 0;")
b = s.index("  // A miss. If we've had", a)
s = (s[:a] + "      const ClassDef* class_def = FindClassDef(GetIndexForTypeId(*type_id));   // jbr [AC238]\n"
     "      if (class_def != nullptr) {\n        return class_def;\n      }\n    }\n  }\n" + s[b:])
open(r + "dex_file.cc", "w").write(s)
sub("dex_file.cc", "const DexFile::ClassDef* DexFile::FindClassDef(uint16_t type_idx) const {\n  size_t num_class_defs = NumClassDefs();\n",
    "const DexFile::ClassDef* DexFile::FindClassDef(uint16_t type_idx) const {\n  size_t num_class_defs = NumClassDefs();\n"
    "  // jbr [AC238]\n"
    "  if (num_class_defs != 0 && num_class_defs < 0xffff && type_idx < NumTypeIds()) {\n"
    "    uint16_t* table = jbr_class_def_by_type_.LoadSequentiallyConsistent();\n"
    "    if (table == nullptr) {\n"
    "      MutexLock mu(Thread::Current(), build_class_def_index_mutex_);\n"
    "      table = jbr_class_def_by_type_.LoadSequentiallyConsistent();\n"
    "      if (table == nullptr) {\n"
    "        table = reinterpret_cast<uint16_t*>(calloc(NumTypeIds(), sizeof(uint16_t)));\n"
    "        if (table != nullptr) {\n"
    "          for (size_t i = num_class_defs; i-- > 0;) {   // downwards: the first definition wins\n"
    "            uint16_t t = GetClassDef(i).class_idx_;\n"
    "            if (t < NumTypeIds()) {\n"
    "              table[t] = i + 1;\n"
    "            }\n"
    "          }\n"
    "          jbr_class_def_by_type_.StoreSequentiallyConsistent(table);\n"
    "        }\n"
    "      }\n"
    "    }\n"
    "    if (table != nullptr) {\n"
    "      return table[type_idx] == 0 ? nullptr : &GetClassDef(table[type_idx] - 1);\n"
    "    }\n"
    "  }\n")
PY
