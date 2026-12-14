# art-crash-analyst — ok

The fault address 0xfffffff0 is consistent with GetQuickFrameInfo dereferencing an OatQuickMethodHeader immediately before a NULL code pointer: GetQuickCodeFor returned NULL for a walked ArtMethod with a NULL quick entry point. The most plausible source of such a method is a miranda clone installed by LinkInterfaceMethods (including the A56 'better' clone) without ever passing through LinkCode; the Clone root cause is not fully provable without ArtMethod::Clone.

## BLOCKER [F1] ref/android-5.1/art/runtime/mirror/art_method-inl.h:409
`return reinterpret_cast<const OatQuickMethodHeader*>(code_pointer)[-1].frame_info_;`
- fact: GetQuickFrameInfo(entry_point) converts entry_point to code_pointer at line 402 and line 409 reads the OatQuickMethodHeader immediately before it. With code_pointer == nullptr this reads 16 bytes below address 0 if OatQuickMethodHeader is 16 bytes, i.e. 0xfffffff0.
- why: The fault address matches the [-1] header read exactly. The disassembly places it after GetQuickCodeFor(method) returned r0=0. No other supplied path reads at a fixed negative offset from a NULL code pointer.
- impact: Any stack walk over a method with a NULL quick entry point crashes the whole process; here it happens during DefineClass/ObjectLock teardown. (confidence 0.85, trap None)
- verify: In StackVisitor::WalkStack before GetFrameSizeInBytes, log PrettyMethod(method), method->IsMiranda(), and method->GetEntryPointFromQuickCompiledCode(); rerun the selftest.

## BLOCKER [F2] ref/android-5.1/art/runtime/instrumentation.cc:930
`if (LIKELY(code != class_linker->GetQuickResolutionTrampoline()) &&
        LIKELY(code != class_linker->GetQuickToInterpreterBridgeTrampoline()) &&
        LIKELY(code != GetQuickToInterpreterBridge(`
- fact: When code is NULL, all three comparisons are true, so the next line (930) returns code, i.e. NULL, instead of falling through to ClassLinker::GetQuickOatCodeFor(method). The DCHECK(code != nullptr) at line 925 has no effect in a release build.
- why: The source path is fully visible: NULL is not equal to any of the three trampolines. The only guard is a release-disabled DCHECK.
- impact: Any caller of GetQuickCodeFor that assumes a non-NULL code pointer can crash; GetQuickFrameInfo does exactly that. (confidence 0.9, trap None)
```
sketch (instrumentation.cc):
-    if (LIKELY(code != class_linker->GetQuickResolutionTrampoline()) &&
+    if (LIKELY(code != nullptr) &&
+        LIKELY(code != class_linker->GetQuickResolutionTrampoline()) &&
```
- verify: Rebuild libart with the added code != nullptr condition and rerun JavaTimeInstantTests#testOffsetDateTimeIsEqual.

## IMPORTANT [F3] ref/android-5.1/art/runtime/class_linker.cc:5291
`miranda_method = down_cast<mirror::ArtMethod*>(interface_method->Clone(self));
            if (UNLIKELY(miranda_method == nullptr)) {`
- fact: LinkInterfaceMethods creates miranda methods by cloning interface_method. Later it installs them with SetAccessFlags(kAccMiranda), SetMethodIndex, SetVirtualMethod and vtable->SetWithoutChecks (lines 5329-5332); that block contains no LinkCode, SetEntryPointFromQuickCompiledCode, or UpdateMethodsCode call. A56 adds a second Clone at scripts/art/patch-art.sh:150 for the more-specific-interface replacement and likewise does not initialise its entry point.
- why: Mirandas are appended after the class's declared methods have already been linked. Nothing in the supplied miranda installation block assigns an entry point. The Clone field-copy behaviour is the one missing piece.
- impact: Any class implementing an interface whose method entry point is NULL at link time gets a callable vtable slot with NULL code. The selftest hits it through java.time; j$ desugared types can hit it broadly. (confidence 0.65, trap None)
```
sketch (patch-art.sh):
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/runtime/class_linker.cc"
s = open(p).read()
old = "  if (!miranda_list.empty()) {\n    int old_method_count = klass->NumVirtualMethods();"
new = """  if (!miranda_list.empty()) {
    for (mirror::ArtMethod* mir : miranda_list) {   // jbr [A65]
      mirror::ArtMethod* src = mir->GetInterfaceMethodIfProxy();
      const void* code = src->GetEntryPointFromQuickCompiledCode();
      if (code == nullptr) {
        code = src->IsAbstract() ? GetQuickToInterpreterBridge()
                                 : GetQuickResolutionTrampoline();
      }
      mir->SetEntryPointFromQuickCompiledCode(code);
    }
    int old_method_count = klass->NumVirtualMethods();"""
assert old in s
open(p, "w").write(s.replace(old, new, 1))
PY
```
- verify: Log each miranda's name and entry point just before line 5329, then rerun the selftest; the crashing method's entry point should be NULL before the fix.

## IMPORTANT [F4] ref/android-5.1/art/runtime/class_linker.cc:2434
`const void* ClassLinker::GetQuickOatCodeFor(mirror::ArtMethod* method) {
  CHECK(!method->IsAbstract()) << PrettyMethod(method);`
- fact: GetQuickOatCodeFor aborts on an abstract method. FindOatMethodFor then treats a virtual method by searching the declaring class's virtual methods for the same dex method index (lines 2404-2416). For a miranda clone the declaring class is the interface (line 5328 comment: 'Leave the declaring class alone as type indices are relative to it'), so the interface's oat method can be found, but an abstract miranda has no code.
- why: The CHECK is unconditional. Miranda clones can be abstract because they are clones of abstract interface methods.
- impact: A release build would abort in CHECK instead of SIGSEGV; debug builds abort earlier. (confidence 0.7, trap None)
```
sketch (class_linker.cc):
const void* ClassLinker::GetQuickOatCodeFor(mirror::ArtMethod* method) {
  if (method->IsMiranda() && method->GetDeclaringClass()->IsInterface()) {   // jbr [A65]
    mirror::ArtMethod* src = method->GetInterfaceMethodIfProxy();
    if (src->IsAbstract()) {
      return GetQuickToInterpreterBridge();
    }
    method = src;
  }
  CHECK(!method->IsAbstract()) << PrettyMethod(method);
```
- verify: After the F3 fix, force a miranda of an abstract interface method and call GetQuickOatCodeFor on it; it must return a bridge, not abort.

### observations
- The fault address alone does not prove the method is a miranda; the method name from the backtrace is still needed.
- A56's 'better' clone is covered by the same miranda-list loop in F3 if the loop runs after A56 replacement.
- OatQuickMethodHeader size is not in the supplied files; 0xfffffff0 implies a 16-byte header for the [-1] read.

### questions
- Which ArtMethod is at the crashing frame? Add the F1 log or provide the debuggerd symbolised backtrace.
- Does ArtMethod::Clone copy entry_point_from_quick_compiled_code_ verbatim, or reset it?

### needs
- ref/android-5.1/art/runtime/mirror/art_method.cc: ArtMethod::Clone
- ref/android-5.1/art/runtime/oat.h: OatQuickMethodHeader
- ref/android-5.1/art/runtime/mirror/art_method-inl.h: GetFrameSizeInBytes and GetReturnPcOffsetInBytes
- the symbolised debuggerd backtrace showing the walked method names
