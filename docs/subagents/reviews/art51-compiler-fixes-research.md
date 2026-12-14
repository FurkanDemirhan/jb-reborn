# ART 5.1 quick compiler: upstream fix research (partial)

Date: 2026-12-14. Scope: upstream AOSP ART changes after the 5.1 cut that could change ARMv7 code produced by the quick compiler, the driver, the dex-to-dex compiler, or the runtime paths they use.

Constraints kept: read-only. No builds, no adb, no git writes, no edits except this file. The only git command run was `git log -1` in the tree (read-only), which showed HEAD `170ecf5` "merge in lmp-mr1-release history after reset to lmp-mr1-dev". I did not confirm that this HEAD matches the lmp-mr1-release / android-5.1.1_r38 tag.

## 0. Bottom line

1. I could not enumerate the upstream commit range. Gitiles log pages for compiler/dex/quick and compiler/driver returned HTTP 403 or 404 to WebFetch (range and refs/heads forms). The GitHub mirror returned 404. The LineageOS mirror timed out. Everything below comes from search hits plus individually fetched commit pages.
2. None of the 20 candidates is a post-5.1 quick-backend wrong-code fix that is live in our tree. The one post-cut quick ARM fix I found (151ab8d, Aug 2015) targets a path our tree already guards (section 3).
3. No upstream fix for the invoke-super sharpening bug was found. The commits that touch super sharpening are either 2012-2014 (already in our tree, but incomplete for this case) or optimizing-only (Dec 2015). Section 1 gives the mechanism and a candidate guard, which is the most useful output here.
4. Our tree lacks regression tests for fixes it already contains: test/800-smali (b_18380491 cases from 920506d) and test/551-invoke-super, 552, 553 (from e523423). Those tests are the natural oracle for section 1.

## 1. invoke-super: mechanism confirmed in our tree

Compiler side. Both the quick and optimizing front ends reach this through ComputeInvokeInfo / IsFastInvoke in compiler/driver/compiler_driver-inl.h:

```
232  bool can_sharpen_super_based_on_type = (*invoke_type == kSuper) &&
233      (referrer_class != methods_class) && referrer_class->IsSubClass(methods_class) &&
234      resolved_method->GetMethodIndex() < methods_class->GetVTableLength() &&
235      (methods_class->GetVTableEntry(resolved_method->GetMethodIndex()) == resolved_method) &&
236      !resolved_method->IsAbstract();
246-253  GetCodeAndMethodForDirectCall(invoke_type, kDirect, ..., resolved_method, ...)  // sharpen
297-300  if (UNLIKELY(*invoke_type == kSuper)) { return 0; }  // unsharpened super -> slow path
```

Runtime reference behaviour, runtime/entrypoints/entrypoint_utils-inl.h:
- 410-427 (FindMethodFromCode, kSuper): `super_class = (*referrer)->GetDeclaringClass()->GetSuperClass();` then `return super_class->GetVTableEntry(vtable_index);`
- 566-568 (kSuper): `return referrer->GetDeclaringClass()->GetSuperClass()->GetVTableEntry(resolved_method->GetMethodIndex());`

The mismatch. Take `invoke-super A.m` in class C, where C extends B, B overrides m, and A is the ancestor that declares m. Here methods_class = A and A's vtable[idx] == A.m, so line 235 passes and the call is sharpened to A.m. The runtime dispatches through B's vtable, which holds B.m. The sharpened quick code calls the wrong implementation. This is consistent with the reported symptom (R8/Kotlin output naming ancestors).

The 2012 guard (section 2, item 5) adds `referrer_class != methods_class` and the methods_class vtable check. It never compares against the direct superclass, so it cannot catch this case.

Other paths checked:
- compiler/dex/dex_to_dex_compiler.cc:141-146 quickens only INVOKE_VIRTUAL and INVOKE_VIRTUAL_RANGE. CompileInvokeVirtual (from line 229) passes kVirtual to ComputeInvokeInfo (line 245). dex2dex never reaches the super sharpening.
- compiler/driver/compiler_driver.cc:1321 has a `*invoke_type == kSuper` branch. I saw it by grep but did not read it.

Candidate minimal ARMv7 fix (code-level only; not applied, not built, not run). Add the direct-superclass check and keep the existing terms:

```
mirror::Class* direct_super = referrer_class->GetSuperClass();
bool can_sharpen_super_based_on_type = (*invoke_type == kSuper) &&
    (referrer_class != methods_class) && referrer_class->IsSubClass(methods_class) &&
    direct_super != nullptr && direct_super->HasVTable() &&
    resolved_method->GetMethodIndex() < direct_super->GetVTableLength() &&
    (direct_super->GetVTableEntry(resolved_method->GetMethodIndex()) == resolved_method) &&
    !resolved_method->IsAbstract();
```

If the direct super overrides the method, the check fails, the code falls through to lines 297-300 and takes the slow path, which the runtime resolves correctly. The length check prevents an out-of-bounds read. If the direct super does not override, the check passes and sharpening still happens.

Caveats:
- The project's own commit c96fff1 (per git history: "A78 invoke-super sharpening root-cause fix") may already implement this. I did not read patches/ or that commit. Check it before applying anything.
- Confidence that the mismatch exists in the 5.1 code as read: high.
- Confidence that the guard above is correct: medium-high. It is based on reading the runtime code, not on a build or a test run.

## 2. Upstream commits examined

Each entry gives the subject, the date, the URL (only URLs I actually saw in search results or fetched), its status in our tree, and a verdict. "Fetched" means the commit page was read. "Search hit" means only the search snippet was seen.

Relevant to the quick path:

1. **151ab8d** "Revert "Revert "ART: DCHECK zero case for CLZ/CTZ""" (body: "Fix up the lit=-1 case in the arm32 Quick backend; add test case."). Author 2015-08-14, Andreas Gampe. URL: https://android.googlesource.com/platform/art/+/151ab8d . Fetched. Files: compiler/dex/quick/arm/int_arm.cc, runtime/base/bit_utils.h, runtime/leb128.h, test/107-int-math2. Diff lines NOT SHOWN.
   Our tree: lit<0 guards exist; the hazard is latent (section 3). Verdict: latent, low priority. Confidence that the subject describes the lit=-1 fix: high. Confidence it matters for us: low.

2. **e523423** "Revert "Revert "Don't use the compiler driver for method resolution."""", 2015-12-02, Nicolas Geoffray. URL: https://android.googlesource.com/platform/art/+/e523423%5E%21/ . Fetched. 33 files: compiler/optimizing/* (builder, code generators for arm/arm64/mips64/x86/x86_64, inliner, intrinsics, nodes.h, sharpening.cc), runtime/entrypoints/entrypoint_utils-inl.h, runtime/entrypoints/quick/quick_trampoline_entrypoints.cc, and tests 464, 492, 536, 551-invoke-super, 552-invoke-non-existent-super, 553-invoke-super. No compiler/driver or compiler/dex/quick file.
   Verdict: not a quick fix. It moves invoke-super resolution off the driver for the optimizing compiler. Useful for its test/551-553 oracle tests (section 4). Diff lines NOT SHOWN.

3. **41844e5071b2540d7b974ba09859170af2720776** "Fix braino when resolving an invoke-super." Bug 26022686, 2015-12-10, Nicolas Geoffray. URL: https://android.googlesource.com/platform/art/+/41844e5071b2540d7b974ba09859170af2720776 . Fetched. Files: compiler/optimizing/builder.cc and test/556-invoke-super.
   Verdict: optimizing only. Not applicable to the quick compiler.

4. **920506d** (cherry-pick of 474123dc) "Do not try to sharpen super calls to abstract methods." Bug 18380491, original author date 2014-11-18, Vladimir Marko. URL: https://android.googlesource.com/platform/art/+/920506d%5E%21/ . Fetched. Files: compiler/driver/compiler_driver-inl.h (adds `!resolved_method->IsAbstract()`), and test/800-smali (b_18380491 smali).
   Status: code PRESENT (compiler_driver-inl.h:236). Test directory test/800-smali ABSENT from our tree. Verdict: pre-cut, already in our code. Port the test if you want the oracle.

5. **4155fcd** (cherry-pick of 6791bdb) "Fix sharpening of super when methods class == referrer class." Original dated 2012-03-21, in the Dalvik-era src/compiler.cc. URL: https://android.googlesource.com/platform/art/+/4155fcd%5E%21/ . Fetched. Diff: adds `referrer_class != methods_class` and the methods_class vtable check to the sharpen condition, and removes a CHECK.
   Status: PRESENT (compiler_driver-inl.h:233 and 235). Verdict: this is the closest upstream commit to our bug, and it is incomplete. It does not cover the direct-super-override case.

6. **56e7666** "ART: Fix divide-by-zero for ARM" (cherry-pick of cfe71e59), Bug 18887754, author 2015-01-05, Andreas Gampe. URL: https://android.googlesource.com/platform/art/+/56e7666 . Fetched. File: compiler/dex/quick/arm/int_arm.cc. Commit message: "There was an infinite loop in the code generation for a divide by literal zero."
   Status: PRESENT. int_arm.cc:553-559 special-cases lit==0 in GetEasyMultiplyOp. Verdict: pre-cut or at the cut, already in our tree. Confidence medium-high (the special case matches the fix's shape; the upstream diff itself was not shown).

7. **fe8cf8b** "Quick Compiler: fix Arm cts failures" (cherry-pick of an internal commit), 2014-05-15. URL: https://android.googlesource.com/platform/art/+/fe8cf8b%5E%21/ . Fetched. Files: call_arm.cc, utility_arm.cc. Fixes two things: (a) the large-frame stack-overflow check overwrote a scratch register; (b) a wrong base register (r_base instead of r_ptr) in the wide ldrd load with an excessive displacement.
   Status: PRESENT. call_arm.cc:359-365 and 430 (large_frame logic). utility_arm.cc:823-847 (helper, r_ptr used at line 840). Verdict: pre-cut, present.

8. **f1f8636** "Quick compiler - fix run-test 019", 2012-07-10, Dalvik-era src/compiler/. URL: https://android.googlesource.com/platform/art/+/f1f8636 . Fetched. Fixes an array-object store that was treated as a regular array store.
   Status: our aput-object path calls runtime helpers (gen_common.cc:809-819, kQuickAputObject*). Verdict: pre-cut, not applicable.

9. **33ad10e** "Optimizing/ARM: Improve shifts of long values by a constant.", 2015-11-10. URL: https://android.googlesource.com/platform/art/+/33ad10e%5E%21/ . Fetched. Files: compiler/optimizing/code_generator_arm.cc and test/538-checker-embed-constants.
   Verdict: optimizing only. I re-read the quick ARM long-shift code (int_arm.cc:1471-1542) against it: the 1-bit SHL uses add/adc, counts 2-31 use the lsl/lsr/orr pattern, counts 32 and 33-63 use lsl (SHL), asr (SHR), lsr (USHR) correctly. No miscompile found by reading.

10. **f9872f0** "ART: Fix size error reported by ARM64 backend" (also removes a spurious LOG in dex2oat), 2014-07-01, Andreas Gampe. URL: https://android.googlesource.com/platform/art/+/f9872f0b5f713af867b4e32e647a1b92f94fb01a . Fetched. Files: compiler/dex/quick/gen_invoke.cc, dex2oat/dex2oat.cc. Pre-cut. Presence in our tree not checked. Low relevance.

Arm64-only or out of scope (fetched, skipped):

11. **98216e5** "Quick compiler (arm64) Fix inline Math.round()", 2014-09-12, b/17411468. https://android.googlesource.com/platform/art/+/98216e5 . arm64 only.
12. **5be30072c5a750617dc3f9380776d074f26d9f32** "ART: Remove wrong DCHECK", 2014-10-01. https://android.googlesource.com/platform/art/+/5be30072c5a750617dc3f9380776d074f26d9f32%5E%21/ . arm64 int_arm64.cc only.
13. **2501595** "Undo arm64 workaround.", 2015-05-12. https://android.googlesource.com/platform/art/+/2501595 . Build flags only.
14. **c4013ea** "ART: Fix addpd opcode, add Quick x86 assembler test", 2015-04-22. https://android.googlesource.com/platform/art/+/c4013ea . x86 only.

Search hits only (not fetched, not verified):

15. "Fix the problem that a long long >> 63 got the wrong answer. The problem was that a shr was used instead of a sar." No commit located. Our ARM SHR_LONG for counts 32-63 already uses kOpAsr (int_arm.cc:1508-1511 and 1518), so the ARM quick path matches the fix's symptom.
16. "Properly store, pass and restore floating point result" (Bug 22047833, 2015, arm32 instrumentation exit stub, Gampe). Title only, no URL retrieved. Relevance low: method-exit instrumentation only.
17. 4fa13f6 "Fuse long and FP compare & condition on ARM in Optimizing" (Bug 21120453). Optimizing only.
18. 5b18053 "ART: Fix shift simplification, x >>> 64" (Bug 27638111). Optimizing simplifier. Not applicable.
19. "Fix a check for method exit hooks in ARM" (Bug 335032759, ARM32 ldr instead of ldrb). Recent, outside this tree's era. Not applicable.
20. fedd91d (Alex Light, Jan 2016, optimizing invoke-super on interfaces) and bd570591ea (later, nterp-era). Not applicable.

Summary of section 2: only item 1 is a post-cut quick ARM fix, and it is latent in our tree. Items 4-7 are pre-cut and already present, though item 5 is incomplete for our bug.

## 3. Latent hazard: IsPowerOfTwo(0) in the ARM easy-multiply path

- runtime/utils.h:85-87: `IsPowerOfTwo(x)` is `(x & (x - 1)) == 0`, so `IsPowerOfTwo(0)` is true.
- compiler/dex/quick/arm/int_arm.cc:552-582 (GetEasyMultiplyOp): lit==0 is special-cased at line 553. The function then tests IsPowerOfTwo(lit), IsPowerOfTwo(lit-1) and IsPowerOfTwo(lit+1). For lit=-1 the last test is IsPowerOfTwo(0), which is true, so the function returns kOpRsub with LowestSetBit(0). CTZ(0) is undefined (runtime/utils.h:267-271).
- Callers exclude the bad values before reaching it:
  - compiler/dex/quick/gen_common.cc:1626-1627: HandleEasyMultiply returns false for lit<0, before the ARM EasyMultiply call at line 1644.
  - compiler/dex/quick/arm/int_arm.cc:494: SmallLiteralDivRem rejects lit<0.
  - The remaining calls are inside GetEasyMultiplyTwoOps (int_arm.cc:585 onward), fed by magic-table literals 0..15 (non-DivideNone) and by lit>=2.
- Verdict: not live in our tree. If this file is touched, add `DCHECK_GT(lit, 0)` at GetEasyMultiplyOp. This is the same root cause as item 6 (lit==0), which upstream fixed.

## 4. Coverage gaps and oracle tests

Not examined:
- patches/ (A72-A79) and commit c96fff1, to see what is already applied.
- compiler/driver/compiler_driver.cc:1321 (kSuper branch).
- runtime/interpreter invoke-super paths beyond the grep.
- Verifier invoke-super checks, GC stack maps, JNI, class linker.
- Dates for the search-only items (section 2, items 15-20).

Existing tests in our tree: test/066-mismatched-super, 086-null-super, 133-static-invoke-super, 083-compiler-regressions, 107-int-math2.

Missing tests (verified absent by directory listing):
- test/800-smali (added with 920506d).
- test/551-invoke-super, 552-invoke-non-existent-super, 553-invoke-super (added with e523423; file list verified on the commit page).

These are the oracle for section 1. Suggested run-test: a three-level hierarchy where the direct superclass overrides the ancestor method named by invoke-super. Compare quick-compiled output against interpreter output.

## 5. Finishing the enumeration locally (not run here)

Use a blobless partial clone. No build is needed.

```
git clone --filter=blob:none --no-checkout https://android.googlesource.com/platform/art <SCRATCH>/art-upstream
git -C <SCRATCH>/art-upstream ls-remote --tags https://android.googlesource.com/platform/art | grep -i "6.0"   # confirm tag names first
git -C <SCRATCH>/art-upstream log --oneline --no-merges lmp-mr1-release..<marshmallow-tag> -- compiler/dex/quick compiler/driver
git -C <SCRATCH>/art-upstream log --oneline --no-merges lmp-mr1-release..<nougat-tag> -- compiler/dex/quick compiler/driver
```

Replace `<SCRATCH>` with a scratch directory and the `<...-tag>` placeholders with tags confirmed by `ls-remote`. Then read each commit for the quick path.

## 6. Ten-line summary

1. Could not enumerate post-5.1 ART commits: googlesource log pages and the GitHub and LineageOS mirrors were unreachable through WebFetch.
2. About 20 candidates examined (fetched or search hits). One post-cut quick ARM fix (151ab8d), latent in our tree.
3. No live post-5.1 quick-backend wrong-code fix found in what was readable.
4. invoke-super mismatch confirmed: compiler_driver-inl.h:232-236 sharpens to the ancestor's method. The runtime uses the direct superclass vtable (entrypoint_utils-inl.h:410-427, 566-568).
5. Candidate guard: require the direct superclass vtable entry to equal resolved_method (section 1). Not applied or tested. Check the project's A78 commit (c96fff1) first.
6. The 2012-2014 upstream guards (4155fcd, 920506d) are present but incomplete for this case.
7. e523423 and 41844e5 (Dec 2015) are optimizing-only. No quick fix there.
8. Missing oracle tests: test/800-smali (920506d) and test/551-553 invoke-super (e523423).
9. dex2dex never sharpens invoke-super (dex_to_dex_compiler.cc:141-146).
10. Next step: run the blobless-clone log commands in section 5 for the Marshmallow and Nougat tags.
