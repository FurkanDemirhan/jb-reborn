# art-crash-analyst — ok

The CHECK in FindOatMethodFor is the trigger but not the root cause: the SIGSEGV inside PrettyMethod proves the ArtMethod* handed to it does not name a valid mirror object (the field read as GetDexCache() is 0x5a, a small integer). The safe fix is to stop aborting there, and to make the miranda lookup tolerant; the corruption of the method pointer itself (callee-save frame/IMT) still needs the symbolised stack.

## BLOCKER [F1] ref/android-5.1/art/runtime/mirror/art_method-inl.h:529  (UNVERIFIED)
`I/DEBUG (  113):     r3 0000005a ... pc 40dbdb80 ...     40dbdb78 e5933010 e5933020 e5931030 ... fault addr 0000007a`
- fact: The faulting instruction at pc 40dbdb80 is 'ldr r3, [r3, #0x20]' with r3 = 0x5a, and 0x5a + 0x20 = 0x7a = the fault address. The preceding instructions are 'ldr r3, [r3, #8]' (ArtMethod::declaring_class_) and 'ldr r3, [r3, #0x10]' (Class::dex_cache_, inlined ArtMethod::GetDexCache(): 'return GetInterfaceMethodIfProxy()->GetDeclaringClass()->GetDexCache();'), then dex_cache->dex_file_ at +0x20.
- why: Arithmetic on the quoted numbers (0x5a + 0x20 = 0x7a) plus the inlined load chain identifies the bad field. PrettyMethod can only crash if method or its declaring_class_ is broken; a merely 'not found' miranda would print fine.
- impact: Whole-process abort during a stack walk (app_process died), so any app hitting this path dies; the abort's own dump then crashes inside PrettyMethod, hiding the real chain. (confidence 0.8, trap None)
```
sketch (scripts/art/patch-art.sh):
sub("runtime/class_linker.cc",
    "    CHECK(found) << \"Didn't find oat method index for virtual method: \" << PrettyMethod(method);",
    "    if (!found) {   // jbr [A67]: never abort here (r332: the abort's PrettyMethod crashed)\n"
    "      return false;   // GetQuickOatCodeFor -> interpreter bridge, GetOatMethodQuickCodeFor -> nullptr\n"
    "    }")
Note: return inside the else block also skips the following DCHECK_EQ(GetOatMethodIndexFromMethodIndex(...)) which would LOG(FATAL) in a debug build. First add a raw-pointer log to learn the real value:
LOG(INFO) << "FindOatMethodFor m=" << method << " dc=" << method->GetDeclaringClass()
          << " dex=" << method->GetDexMethodIndex() << " mi=" << method->GetMethodIndex()
          << " miranda=" << method->IsMiranda();
```
- verify: 1) grep the tombstone for 'FindOatMethodFor' after adding the raw-pointer log line above (no PrettyMethod) and re-running the two-test sequence; 2) nm -n -C libart.so | grep -iE 'FindOat|GetQuickCodeFor|ToDexPc|Instrumentation' to symbolise beb1e920..beb1ea5c; 3) run the same two tests with -Xint: if it no longer crashes, the bad frame is only reached from compiled/trampoline code.

## IMPORTANT [F2] ref/android-5.1/art/runtime/class_linker.cc:2409
`      if (method->GetDexMethodIndex() ==
          declaring_class->GetVirtualMethod(i)->GetDexMethodIndex()) {
        found = true;`
- fact: FindOatMethodFor searches the declaring class's virtual method array by dex method index. For a miranda, LinkInterfaceMethods leaves the declaring class as the interface ('Leave the declaring class alone as type indices are relative to it', class_linker.cc:5328) but overwrites method_index_ with the implementing class's vtable index (method->SetMethodIndex(0xFFFF & (old_vtable_count + i)), line 5330); for interfaces LinkMethods sets method_index_ = i (class_linker.cc:4792-4793). A56 replaces a miranda with 'better = down_cast<mirror::ArtMethod*>(interface_method->Clone(self))', and A46 marks miranda IMT slots CONFLICT.
- why: Mirandas mix two index spaces (interface index vs vtable index) in one field; the supplied code shows where each is written.
- impact: Any default method reached through a miranda during a stack walk or resolution aborts or runs the wrong code. (confidence 0.5, trap None)
```
sketch (patch-art.sh), tolerant miranda lookup:
sub("runtime/class_linker.cc",
    "    oat_method_index = declaring_class->NumDirectMethods();\n    size_t end = declaring_class->NumVirtualMethods();\n    bool found = false;",
    "    mirror::Class* oat_owner = declaring_class;   // jbr [A67]\n"
    "    size_t if_index = 0;\n"
    "    oat_method_index = oat_owner->NumDirectMethods();\n"
    "    size_t end = oat_owner->NumVirtualMethods();\n"
    "    bool found = false;")
/* after the for loop and before the CHECK: if not found and declaring_class is an interface,
   repeat with every interface of its iftable (an interface has an iftable, class_linker.cc:5149):
   oat_owner = declaring_class->GetIfTable()->GetInterface(if_index++);
   then use oat_owner instead of declaring_class for FindOatClass. */
```
- verify: After the log from F1 prints the failing method, compare method->GetDeclaringClass()->GetVirtualMethods() with the dex index; or add a loop logging each declaring_class->GetVirtualMethod(i)->GetDexMethodIndex().

## IMPORTANT [F3] scripts/art/patch-art.sh:207
`mir->SetEntryPointFromQuickCompiledCode(mir->IsAbstract() ? GetQuickToInterpreterBridgeTrampoline() : GetQuickResolutionTrampoline());`
- fact: A66c gives non-abstract mirandas the resolution trampoline. Instrumentation::GetQuickCodeFor (instrumentation.cc:921-934) treats both the resolution trampoline and the interpreter bridge trampoline as 'no code' and calls ClassLinker::GetQuickOatCodeFor(method), which reaches FindOatMethodFor for every non-abstract miranda seen by a stack walk (ArtMethod::GetQuickOatEntryPoint, art_method-inl.h:229-244; StackVisitor::GetThisObject/GetVReg, stack.cc:118-199).
- why: The quoted GetQuickCodeFor conditions list the exact trampolines A66c installs, so the path is certain from the code.
- impact: Every stack walk over a miranda frame (exception throw, ANR dump, instrumentation) does an oat lookup that must never abort. (confidence 0.7, trap None)
```
Preferred: F1 (return false) plus a miranda-aware search (F2). Only if that is not enough, give mirandas the interpreter bridge and stop treating them as 'special' in ToDexPc: art_method.cc:159 already DCHECKs 'IsNative() || IsCalleeSaveMethod() || IsProxyMethod()' for an empty mapping - a miranda frame has no mapping, so treat it as a special method there instead of aborting.
```
- verify: With F1 applied, the two-test sequence should not SIGSEGV; check logcat for the FindOatMethodFor log line and that the j$.time test result is correct (toInstant returns the expected Instant).

### observations
- Reconstructed chain from the dump: FindOatMethodFor+372 (lr 40b8e6a4) calls PrettyMethod+92 (pc 40dbdb80); directly below frame #00 the stack words are ostream frames (xsputn, __pad_and_output, string::resize), i.e. the CHECK message stream, and ip 44ec175d points into the literal 'Didn't find oat method index for virtual method: ' - consistent with CHECK(found) << literal << PrettyMethod(method).
- Only two frames were symbolised, so the caller of FindOatMethodFor cannot be named from the log; candidate return addresses in the dump are 40e981a8/40e98194, 40ee1820, 40b657e4, 40b67710, 40b8e760, 40edd458, 40edfffc, 40d8866c, 40d9c168, 40ba1634, 40a831c8, 40eba5d0/40eb8f68/40eb8f28/40eb9000, 40e9a650.
- r9 (439c9100) points at a vector-like structure (439c9958 439c9988 439c9998), plausibly the class linker's boot class path vector.
- memory near r4 (12d9ca80) is a heap structure of 16-byte stride entries alternating image pointers and small ints; it is not recognisably an ArtMethod (entry 0 would be 12c56200 as klass_, which is not java.lang.reflect.ArtMethod in the image), which supports F1.
- A66a (code != nullptr) only covers a null entry point; the resolution trampoline case remains.
- Any runtime/compiler change here needs libart + host dex2oat rebuild and boot.oat regeneration.

### questions
- Does the two-test sequence still crash with -Xint (interpreter only)?
- Is the r332 libart.so a debug build (kIsDebugBuild)? The DCHECK after the CHECK loop would LOG(FATAL) even if the CHECK were replaced by a return.
- Which method did FindOatMethodFor receive (the raw-pointer log)? Is it IsMiranda()?

### needs
- nm -n -C libart.so of the r332 image (to symbolise the stack words and FindOatMethodFor/PrettyMethod offsets)
- ref/android-5.1/art/runtime/mirror/class.h and class-inl.h (Class field offsets, FindVirtualMethodForInterface)
- Class::CopyOf and ArtMethod::Clone implementations
- the raw-pointer log from FindOatMethodFor in the failing run
