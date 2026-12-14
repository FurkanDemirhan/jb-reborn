# ART 5.1.1 upstream fix triage, part B (read-only review)

Scope: the 61 commits in `scratchpad/fixes-part-ab` (android-5.1.1_r38..android-6.0.1_r81, compiler/dex/quick, compiler/dex, compiler/driver).
Our tree: `/Volumes/Android-Source/ref/android-5.1/art`, HEAD `170ecf5` = android-5.1.1_r38 (`170ecf559647`). Upstream: `scratchpad/art-upstream`.
Method: every commit read (message and diff); each candidate checked against the pre-fix code in our tree. Nothing built, nothing run on a device, and the ref tree was not modified (`git status` clean; all patches checked with `patch -p1 --dry-run`).
Ancestry: none of the 61 commits is reachable from `android-5.1.1_r38` (checked with `git merge-base --is-ancestor`).

## Summary

1. 61 commits triaged. 2 are APPLICABLE-WRONGCODE (7c02e918e7, fa23645319); 11 are APPLICABLE-MINOR (b5477f0f80 is wrong-code only once LSE is enabled; eacc5f015f is latent).
2. 7 are already present in our tree (2f340a843e, a5f90b6f0f, aa839cc299, adc73cbe86, de0b996661, 3a658077af, 88a6b41494); the rest are NOT-APPLICABLE (other ISAs, vector/x86 code, debug/tests, absent code, reverts that net to our state).
3. Default optimiser flags matter: kLoadStoreElimination is disabled (frontend.cc:44-45) and GVN is disabled (frontend.cc:50); local value numbering stays on. So the LSE fix (b5477f0f80) is latent, the LVN fix (fa23645319) is live.
4. 13 patches in part (b), all dry-run clean with `patch -p1 --dry-run` against the ref tree. Not built. Individual patch files: `/private/tmp/claude-501/s/565739991146/scratchpad/fixb/patches/`.
5. UNSURE: a4426cff8a (GVN wide-Phi detection, our GVN is an older shape, not ported).
6. Residual, not fixed by any commit in the list: Unsafe CAS (arm/int_arm.cc:856, 879) and GenInlinedUnsafePut (gen_invoke.cc:1676) still take the register class from the fp flag (same trigger type as W2).
7. Lead outside the list: 312eb25273 "Quick: Improve the BBCombine pass" (bug 16398693, not in 5.1.1_r38). Upstream CombineBlocks refuses to combine field accesses that can still throw (FastGet/FastPut, clinit for SGET/SPUT); our CombineBlocks (mir_optimization.cc:661-721) has no such gate. Possibly WRONGCODE; needs its own review (L1).
8. Not ported on purpose: 40d3518414 runtime-verifier half; 90a21f8e76 DCHECK half; 27503548bc family (64-bit only).
9. Default-flag note: LSE off means b5477f0f80 must be applied before any LSE re-enable (D-016 optimisation work).
10. Per-commit numbers: see table (a); per-item diffs: section (b); open questions: section (c).

## (a) All 61 commits

| # | commit | subject | class | evidence in our tree |
|---|---|---|---|---|
| 1 | eb54d850cc | AArch64: Fix incorrect use of preceding LIR. | NOT-APPLICABLE | arm64 assembler only |
| 2 | 9af6929d12 | Quick: Fix code layout pass; don't terminate too early. | NOT-APPLICABLE | our LayoutBlocks (mir_optimization.cc) has no visited guard to misfire |
| 3 | dc8b63c21f | ART: Build fix. | NOT-APPLICABLE | the ArtMethod/DexCache LookupClass calls it changes are not in our compiler_driver.cc |
| 4 | 2f340a843e | Quick: Fix neg-long on ARM for overlapping regs. | NOT-APPLICABLE (already present) | int_arm.cc:1153 has the OpRegCopy |
| 5 | ce41062ca4 | Revert "ART: Remove wrong DCHECK" | NOT-APPLICABLE | arm64 int_arm64.cc only |
| 6 | c7a77bfecb | ART: Fix NullCheckElimination, BBCombine, and SplitBlock | NOT-APPLICABLE | NCE is SSA-based in our tree (no temp_.nce vreg array); stale MIR prev/bb links in CombineBlocks have no readers (grep); SplitBlock DCHECK only on CFG-build path |
| 7 | f41b92c7a2 | Fix possible array access issue | NOT-APPLICABLE | DisassembleExtendedInstr absent; the CHECK is in the valgrind-only AllocValgrind path |
| 8 | b72c723bfb | ART: X86 vectorized reduce may use incorrect extract index | NOT-APPLICABLE | x86 vector codegen and verbose dump text only |
| 9 | 8366ca0d7b | Fix the last users of TARGET_CPU_SMP. | NOT-APPLICABLE | build refactor; int_arm.cc:1110 is gated on compile-time ANDROID_SMP, which follows TARGET_CPU_SMP (default true, ref/android-5.1/build/core/config.mk:548) |
| 10 | e8f74e58b4 | Quick compiler: fix x86 special identity | NOT-APPLICABLE | change is in the x86 branch of LoadArgDirect |
| 11 | 130914ed71 | Fix no relocate host tests | NOT-APPLICABLE | quick_compiler.cc GetEntryPointOf; pointer-size distinction is 64-bit/host only |
| 12 | f18b92f1ae | LSRA: Fix X86 shuffle flags | NOT-APPLICABLE | x86 encoding map |
| 13 | e08785bd26 | Quick: Fix arm64 AGET/APUT to use 32-bit index. | NOT-APPLICABLE | arm64 only |
| 14 | 27503548bc | Use correct register class for refs | NOT-APPLICABLE | gen_common.cc:490 pre-fix; on ARM32 kRefReg==kCoreReg and StoreRefDisp==Store32Disp, so no codegen change (64-bit ref width) |
| 15 | 29b55354f5 | Revert "Use correct register class for refs" | NOT-APPLICABLE | same as 27503548bc |
| 16 | 5c2555407d | Use correct register class for refs | NOT-APPLICABLE | same as 27503548bc |
| 17 | d4812a97de | ART: Fix clobbering low part in 32-bit GenNegDouble | NOT-APPLICABLE | x86 fp_x86.cc |
| 18 | 08794a9481 | Fix CombineBlocks optimization | NOT-APPLICABLE (code absent) | our CombineBlocks has no DF_DA FastGet/FastPut gate at all; see lead L1 |
| 19 | c35cda8fc5 | Fix parentheses, tidy code. | NOT-APPLICABLE | braces and formatting only in CompileDalvikInstruction |
| 20 | d24c934613 | ART: GenNegLong incorrectly handled register overlap for x86 | NOT-APPLICABLE | x86 int_x86.cc; ARM variant already fixed (see 2f340a843e) |
| 21 | 40d3518414 | ART: Fix crash with unreachable void check-cast | APPLICABLE-MINOR | item M8 (dex2oat abort on crafted dex) |
| 22 | 02c637e8d6 | Fix LoadValue{Wide} to free temp when reg classes are not matched | APPLICABLE-MINOR | item M9 (temp leak, dex2oat abort) |
| 23 | a4426cff8a | Quick: Fix wide Phi detection in GVN, clean up INVOKEs. | UNSURE | see U1 |
| 24 | cb46ee13a5 | Revert "ART: fix NullCheckElimination to preserve MIR_IGNORE_NULL_CHECK" | NOT-APPLICABLE | net no-op; our mir_optimization.cc:851 is the reverted form |
| 25 | 33c17021c7 | ART: Fix issues with SplitBlock | NOT-APPLICABLE | SplitBlock is only reached from FindBlock during CFG build (mir_graph.cc:287); the relaxed DCHECKs cannot fire there |
| 26 | 504b7882fb | ART: fix NullCheckElimination to preserve MIR_IGNORE_NULL_CHECK | NOT-APPLICABLE | reverted by cb46ee13a5; our tree is the reverted state |
| 27 | 9944b3b792 | Fix to MirGraph::GetSSANameWithConst() | APPLICABLE-MINOR | item M4 (debug DCHECK in verbose dump only) |
| 28 | 7c02e918e7 | Quick compiler: Fix ambiguous LoadValue() | APPLICABLE-WRONGCODE | item W2 |
| 29 | 8ac41af13c | ART: Fix SelectKind to work with nullptr | APPLICABLE-MINOR | item M3 (null deref, reachability not verified) |
| 30 | e767f6ce39 | Fix build_all_egdes in MIRGraph::ProcessCanThrow(). | APPLICABLE-MINOR | item M10 (extra exception edge, precision only) |
| 31 | fa23645319 | Quick: Fix LVN/GVN handling of acquire operations. | APPLICABLE-WRONGCODE | item W3 (LVN is the active value numbering by default) |
| 32 | c8ccf68b80 | ART: Fix some -Wpedantic errors | NOT-APPLICABLE | cosmetic per subject (literal spelling, whitespace); diff too large to line-verify |
| 33 | ae9f3e6ef9 | ART: Fix movnti assembler | NOT-APPLICABLE | x86 assembler |
| 34 | 53cec00aa6 | ART: Fix GenReduceVector and GenSetVector | NOT-APPLICABLE | x86 vector codegen |
| 35 | b7fc629dc5 | Fix instruction flags of kMirOpCheck and kMirOpCheckPart2 | NOT-APPLICABLE | MIR::DecodedInstruction::FlagsOf absent; our DF table (mir_dataflow.cc:835) leaves MIR_CHECK at 0, which its own comment says only limits optimisation |
| 36 | 98cb689a57 | Quick compiler (arm64) Fix inline Math.round() | NOT-APPLICABLE | arm64 fp only |
| 37 | 928f72bd75 | ART: Fix things for valgrind | APPLICABLE-MINOR | item M7 (assembler buffer leak); other hunks not applicable (x86_64 assembler; compiler_driver CanEmbedReferenceTypeInCode absent) |
| 38 | 75bcc3780b | ART: Fix variable formatting and CodeLayout's multiple visits | NOT-APPLICABLE | our LayoutBlocks is the pre-visited shape; nothing to fix |
| 39 | b5477f0f80 | Fix kThumb2Vldrd definition to set correct flag. | APPLICABLE-MINOR (wrong code only if LSE is enabled) | item W1; kLoadStoreElimination is in the default disable mask (frontend.cc:44-45) |
| 40 | 90a21f8e76 | Quick compiler: Fix handling of unused returns | APPLICABLE-MINOR | item M2 (extra copy for unused sqrt result; DCHECK part not ported) |
| 41 | eacc5f015f | Fix Thumb2Stm, ldm definition of EncodingMap for arm | APPLICABLE-MINOR (latent) | item M1; kThumb2Stm has no emitter in our tree |
| 42 | 3f51e7d942 | ART: Fix x86_64 GenSelect case when destination is Ref | NOT-APPLICABLE | x86_64 only |
| 43 | b3a84e2f30 | ART: Vectorization opcode implementation fixes | NOT-APPLICABLE | vector MIRs are only generated by x86 codegen (target_x86.cc, utility_x86.cc) |
| 44 | de0b996661 | ART: Fix read-out-of-bounds in the compiler | NOT-APPLICABLE (already present) | codegen_util.cc:58-65 high_word swap and mir_graph.h:729-730 DCHECKs are present |
| 45 | aa839cc299 | Fix SetupResourceMasks to pass correct parameters | NOT-APPLICABLE (already present) | mir_to_lir-inl.h:252 passes &use_mask, &def_mask |
| 46 | 3a658077af | Quick compiler: Fix MIPS build | NOT-APPLICABLE (already present) | ralloc_util.cc:947-951 has the new form |
| 47 | 88a6b41494 | Quick compiler: fix DCHECK | NOT-APPLICABLE (already present) | ralloc_util.cc:361-377 has the new form |
| 48 | 33ac819bd1 | ART fix oat debug source map operations | NOT-APPLICABLE | debug info only |
| 49 | 09ae022f55 | ART: Fix frontend to allow possibility of multiple code units | NOT-APPLICABLE | InlineMethod has one caller (frontend.cc:720), so cu_->code_item == current_code_item_ |
| 50 | 5d13f12f34 | Quick compiler: fix Arm64 inline locking code | NOT-APPLICABLE | arm64 only |
| 51 | 74de63bb1c | X86: Fix alias info in GenInlinedIndexOf(). | NOT-APPLICABLE | x86 only |
| 52 | e3ea83811d | ART source line debug info in OAT files | NOT-APPLICABLE | debug-info feature, no code effect |
| 53 | 08f8d4cbc5 | [MIPS] Fix the code generated by GenSelectConst32 | NOT-APPLICABLE | MIPS only |
| 54 | a5f90b6f0f | Fix intrinsic Math.abs(double) for ARM. | NOT-APPLICABLE (already present) | fp_arm.cc:386-396 has the new form |
| 55 | f1770fdeb0 | Fix missing operation in CombineBlocks | APPLICABLE-MINOR | item M5 (lost flags, missed layout only) |
| 56 | 90223cc2e0 | Fix missing operation in SplitBlock | APPLICABLE-MINOR | item M6 (stale flags, layout only) |
| 57 | e70f179aca | ART: Fix two small DumpLIRInsn issues for x86_64 port. | NOT-APPLICABLE | x86_64 only |
| 58 | 4fc7853987 | Fixed build breakage due to incorrect class TypeId. | NOT-APPLICABLE | InstallLiteralPools already uses target_dex_file (codegen_util.cc:464-477); our LoadClassType has no dex_file parameter |
| 59 | b9dbab627b | Revert "Temporary fix for bad LIR generation in GenInlinedGet." | NOT-APPLICABLE | GenInlinedGet absent from our tree |
| 60 | adc73cbe86 | Fix checks for kLiteral in local optimizations. | NOT-APPLICABLE (already present) | local_optimizations.cc:203 and 251 have the new form |
| 61 | e1fa1dd692 | Fix analysis_attributes_ to update missing definitions. | NOT-APPLICABLE | only vector opcodes, which ARM32 never emits |

## (b) APPLICABLE items with minimal fixes

Each patch is generated from exact anchors in our tree and is written as a unified diff for `patch -p1` from `/Volumes/Android-Source/ref/android-5.1/art`.

### b5477f0f80 - Fix kThumb2Vldrd definition to set correct flag. - APPLICABLE-MINOR (wrong code only if kLoadStoreElimination is enabled)

- Class: **APPLICABLE-MINOR (wrong code only if kLoadStoreElimination is enabled)**
- Our file and line: `compiler/dex/quick/arm/assemble_arm.cc:430`
- Why: kThumb2Vldrd is IS_LOAD_OFF (scale 1) but its store twin kThumb2Vstrd is IS_STORE_OFF4 (scale 4). ArmMir2Lir::GetInstructionOffset (arm/utility_arm.cc:1170-1182) therefore returns the word index for the load and the byte offset for the store. ApplyLoadStoreElimination (local_optimizations.cc:259-261) compares them, so a double store at Dalvik byte offset D and a double load at byte offset 4*D can compare equal and the load is replaced by a register copy. The default build does not reach this: kLoadStoreElimination is in kCompilerOptimizerDisableFlags (frontend.cc:44-45). Apply this before anyone enables LSE (relevant to the optimisation work in D-016).

Buggy text in our tree (exact pre-fix lines):

```c++
    ENCODING_MAP(kThumb2Vldrd,       0xed900b00,
                 kFmtDfp, 22, 12, kFmtBitBlt, 19, 16, kFmtBitBlt, 7, 0,
                 kFmtUnused, -1, -1, IS_TERTIARY_OP | REG_DEF0_USE1 | IS_LOAD_OFF |
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/quick/arm/assemble_arm.cc
+++ b/compiler/dex/quick/arm/assemble_arm.cc
@@ -427,7 +427,7 @@
                  REG_DEF_LR | NEEDS_FIXUP, "vldr", "!0s, [!1C, #!2E]", 4, kFixupVLoad),
     ENCODING_MAP(kThumb2Vldrd,       0xed900b00,
                  kFmtDfp, 22, 12, kFmtBitBlt, 19, 16, kFmtBitBlt, 7, 0,
-                 kFmtUnused, -1, -1, IS_TERTIARY_OP | REG_DEF0_USE1 | IS_LOAD_OFF |
+                 kFmtUnused, -1, -1, IS_TERTIARY_OP | REG_DEF0_USE1 | IS_LOAD_OFF4 |
                  REG_DEF_LR | NEEDS_FIXUP, "vldr", "!0S, [!1C, #!2E]", 4, kFixupVLoad),
     ENCODING_MAP(kThumb2Vmuls,        0xee200a00,
                  kFmtSfp, 22, 12, kFmtSfp, 7, 16, kFmtSfp, 5, 0,
```

### 7c02e918e7 - Quick compiler: Fix ambiguous LoadValue() - APPLICABLE-WRONGCODE

- Class: **APPLICABLE-WRONGCODE**
- Our file and line: `compiler/dex/quick/gen_common.cc:221-222, 256, 280 (GenCompareAndBranch); 287-288 (GenCompareZeroAndBranch)`
- Why: Both generic compare-and-branch paths call LoadValue(rl), which takes the register class from the RegLocation fp flag (gen_loadstore.cc:169-171, LocToRegClass). A Dalvik register that is also used as a float (the upstream repro shares one constant between if-eq and add-float) is loaded into an FP register and then compared with core instructions. The trigger needs one register used as both an int comparison operand and a float operand; upstream reproduced it with a hand-edited dex. Not verified against dx output. The patch is behaviour-neutral for normal code: for ref/core locations the chosen class is the same as before.

Buggy text in our tree (exact pre-fix lines):

```c++
  DCHECK(!rl_src1.fp);
  DCHECK(!rl_src2.fp);
  ConditionCode cond;
  rl_src1 = LoadValue(rl_src1);
  rl_src2 = LoadValue(rl_src2);
  DCHECK(!rl_src.fp);
  rl_src = LoadValue(rl_src);
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/quick/gen_common.cc
+++ b/compiler/dex/quick/gen_common.cc
@@ -218,9 +218,8 @@
 void Mir2Lir::GenCompareAndBranch(Instruction::Code opcode, RegLocation rl_src1,
                                   RegLocation rl_src2, LIR* taken,
                                   LIR* fall_through) {
-  DCHECK(!rl_src1.fp);
-  DCHECK(!rl_src2.fp);
   ConditionCode cond;
+  RegisterClass reg_class = (rl_src1.ref || rl_src2.ref) ? kRefReg : kCoreReg;
   switch (opcode) {
     case Instruction::IF_EQ:
       cond = kCondEq;
@@ -253,7 +252,7 @@
     cond = FlipComparisonOrder(cond);
   }
 
-  rl_src1 = LoadValue(rl_src1);
+  rl_src1 = LoadValue(rl_src1, reg_class);
   // Is this really an immediate comparison?
   if (rl_src2.is_const) {
     // If it's already live in a register or not easily materialized, just keep going
@@ -277,15 +276,15 @@
     }
   }
 
-  rl_src2 = LoadValue(rl_src2);
+  rl_src2 = LoadValue(rl_src2, reg_class);
   OpCmpBranch(cond, rl_src1.reg, rl_src2.reg, taken);
 }
 
 void Mir2Lir::GenCompareZeroAndBranch(Instruction::Code opcode, RegLocation rl_src, LIR* taken,
                                       LIR* fall_through) {
   ConditionCode cond;
-  DCHECK(!rl_src.fp);
-  rl_src = LoadValue(rl_src);
+  RegisterClass reg_class = rl_src.ref ? kRefReg : kCoreReg;
+  rl_src = LoadValue(rl_src, reg_class);
   switch (opcode) {
     case Instruction::IF_EQZ:
       cond = kCondEq;
```

### fa23645319 - Quick: Fix LVN/GVN handling of acquire operations. - APPLICABLE-WRONGCODE

- Class: **APPLICABLE-WRONGCODE**
- Our file and line: `compiler/dex/local_value_numbering.cc:1148-1152 (HandleIGet), 1249-1258 (HandleSGet), 1382-1386 (MONITOR_ENTER)`
- Why: Acquire operations (MONITOR_ENTER, volatile or unresolved IGET/SGET) must start a new memory version; in our tree they do not. The MONITOR_ENTER branch even says it keeps all aliasing values intact on purpose (local_value_numbering.cc:1384-1386). So a non-volatile field read before the acquire can be reused after it, which is a stale read in race-free code. LVN is the active value numbering by default: kGlobalValueNumbering is in the default disable mask (frontend.cc:50), so LocalValueNumbering runs (mir_optimization.cc:325). Upstream adds test 123-compiler-regressions-mt for bug 17689750 (not in our tree). Cost: fewer CSEs across locks and volatile reads.

Buggy text in our tree (exact pre-fix lines):

```c++
    // Use result s_reg - will be unique.
    res = gvn_->LookupValue(kNoValue, mir->ssa_rep->defs[0], kNoValue, kNoValue);
  } else {
    uint16_t type = opcode - Instruction::IGET;
  if (!field_info.IsInitialized() && (mir->optimization_flags & MIR_IGNORE_CLINIT_CHECK) == 0) {
    // Class initialization can call arbitrary functions, we need to wipe aliasing values.
    HandleInvokeOrClInit(mir);
  }
  uint16_t res;
      // NOTE: Keeping all aliasing values intact. Programs that rely on loads/stores of the
      // same non-volatile locations outside and inside a synchronized block being different
      // contain races that we cannot fix.
      break;
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/local_value_numbering.cc
+++ b/compiler/dex/local_value_numbering.cc
@@ -1149,6 +1149,7 @@
     // Volatile fields always get a new memory version; field id is irrelevant.
     // Unresolved fields may be volatile, so handle them as such to be safe.
     // Use result s_reg - will be unique.
+    HandleInvokeOrClInit(mir);  // Volatile GETs have acquire semantics.
     res = gvn_->LookupValue(kNoValue, mir->ssa_rep->defs[0], kNoValue, kNoValue);
   } else {
     uint16_t type = opcode - Instruction::IGET;
@@ -1246,8 +1247,10 @@
 
 uint16_t LocalValueNumbering::HandleSGet(MIR* mir, uint16_t opcode) {
   const MirSFieldLoweringInfo& field_info = gvn_->GetMirGraph()->GetSFieldLoweringInfo(mir);
-  if (!field_info.IsInitialized() && (mir->optimization_flags & MIR_IGNORE_CLINIT_CHECK) == 0) {
-    // Class initialization can call arbitrary functions, we need to wipe aliasing values.
+  if (!field_info.IsResolved() || field_info.IsVolatile() ||
+      (!field_info.IsInitialized() && (mir->optimization_flags & MIR_IGNORE_CLINIT_CHECK) == 0)) {
+    // Volatile SGETs (and unresolved fields are potentially volatile) have acquire semantics
+    // and class initialization can call arbitrary functions, we need to wipe aliasing values.
     HandleInvokeOrClInit(mir);
   }
   uint16_t res;
@@ -1381,9 +1384,7 @@
 
     case Instruction::MONITOR_ENTER:
       HandleNullCheck(mir, GetOperandValue(mir->ssa_rep->uses[0]));
-      // NOTE: Keeping all aliasing values intact. Programs that rely on loads/stores of the
-      // same non-volatile locations outside and inside a synchronized block being different
-      // contain races that we cannot fix.
+      HandleInvokeOrClInit(mir);  // Acquire operation.
       break;
 
     case Instruction::MONITOR_EXIT:
```

### eacc5f015f - Fix Thumb2Stm, ldm definition of EncodingMap for arm - APPLICABLE-MINOR (latent)

- Class: **APPLICABLE-MINOR (latent)**
- Our file and line: `compiler/dex/quick/arm/assemble_arm.cc:937-938`
- Why: The kThumb2Stm bit-field 12..0 cannot encode r13-r15, so an STM including LR silently drops it. kThumb2Stm has no emitter in our tree (grep: only the enum and the encoding map), so nothing hits it today. Upstream's extra kFmtStmRegList format and DCHECKs are not ported; the field width is the functional part.

Buggy text in our tree (exact pre-fix lines):

```c++
    ENCODING_MAP(kThumb2Stm,          0xe9000000,
                 kFmtBitBlt, 19, 16, kFmtBitBlt, 12, 0, kFmtUnused, -1, -1,
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/quick/arm/assemble_arm.cc
+++ b/compiler/dex/quick/arm/assemble_arm.cc
@@ -935,7 +935,7 @@
                  IS_BINARY_OP | REG_DEF0 | REG_USE_PC | IS_LOAD_OFF,
                  "ldr", "!0C, [r15pc, -#!1d]", 4, kFixupNone),
     ENCODING_MAP(kThumb2Stm,          0xe9000000,
-                 kFmtBitBlt, 19, 16, kFmtBitBlt, 12, 0, kFmtUnused, -1, -1,
+                 kFmtBitBlt, 19, 16, kFmtBitBlt, 15, 0, kFmtUnused, -1, -1,
                  kFmtUnused, -1, -1,
                  IS_BINARY_OP | REG_USE0 | REG_USE_LIST1 | IS_STORE,
                  "stm", "!0C, <!1R>", 4, kFixupNone),
```

### 90a21f8e76 - Quick compiler: Fix handling of unused returns - APPLICABLE-MINOR

- Class: **APPLICABLE-MINOR**
- Our file and line: `compiler/dex/quick/gen_invoke.cc:1116 and 1126`
- Why: For an unused result, InlineTarget/InlineTargetWide always sink into core registers (GetReturn(LocToRegClass) of an invalid location, GetReturnWide(kCoreReg)). For ARM Math.sqrt (fp_arm.cc:405) the result is then reallocated to FP by EvalLoc and copied back: correct, with an extra copy. Upstream also adds DCHECKs (not ported, debug-only). ShortyToRegClass returns kCoreReg for 'V', so void callers are safe.

Buggy text in our tree (exact pre-fix lines):

```c++
  if (info->result.location == kLocInvalid) {
    res = GetReturn(LocToRegClass(info->result));
    res = GetReturnWide(kCoreReg);
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/quick/gen_invoke.cc
+++ b/compiler/dex/quick/gen_invoke.cc
@@ -1113,7 +1113,8 @@
 RegLocation Mir2Lir::InlineTarget(CallInfo* info) {
   RegLocation res;
   if (info->result.location == kLocInvalid) {
-    res = GetReturn(LocToRegClass(info->result));
+    // Unused result: sink into a register of the invoked method's return class.
+    res = GetReturn(ShortyToRegClass(mir_graph_->GetShortyFromTargetIdx(info->index)[0]));
   } else {
     res = info->result;
   }
@@ -1123,7 +1124,8 @@
 RegLocation Mir2Lir::InlineTargetWide(CallInfo* info) {
   RegLocation res;
   if (info->result.location == kLocInvalid) {
-    res = GetReturnWide(kCoreReg);
+    // Unused result: sink into a register of the invoked method's return class.
+    res = GetReturnWide(ShortyToRegClass(mir_graph_->GetShortyFromTargetIdx(info->index)[0]));
   } else {
     res = info->result;
   }
```

### 8ac41af13c - ART: Fix SelectKind to work with nullptr - APPLICABLE-MINOR

- Class: **APPLICABLE-MINOR**
- Our file and line: `compiler/dex/mir_optimization.cc:186-187`
- Why: SelectKind is called on tk->last_mir_insn, ft->first_mir_insn and tk->first_mir_insn (mir_optimization.cc:454-466) with no null check; an empty block would dereference null. Reachability not verified; this is a defensive fix.

Buggy text in our tree (exact pre-fix lines):

```c++
static SelectInstructionKind SelectKind(MIR* mir) {
  switch (mir->dalvikInsn.opcode) {
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/mir_optimization.cc
+++ b/compiler/dex/mir_optimization.cc
@@ -184,6 +184,10 @@
 }
 
 static SelectInstructionKind SelectKind(MIR* mir) {
+  // Work with the case when mir is nullptr.
+  if (mir == nullptr) {
+    return kSelectNone;
+  }
   switch (mir->dalvikInsn.opcode) {
     case Instruction::MOVE:
     case Instruction::MOVE_OBJECT:
```

### 9944b3b792 - Fix to MirGraph::GetSSANameWithConst() - APPLICABLE-MINOR (debug only)

- Class: **APPLICABLE-MINOR (debug only)**
- Our file and line: `compiler/dex/mir_graph.cc:1370`
- Why: GetSSANameWithConst calls ConstantValueWide on the high partner of a wide constant, which DCHECKs in debug builds (only used for verbose dump strings). No release-build effect.

Buggy text in our tree (exact pre-fix lines):

```c++
    if (!singles_only && reg_location_[ssa_reg].wide) {
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/mir_graph.cc
+++ b/compiler/dex/mir_graph.cc
@@ -1367,7 +1367,8 @@
     return GetSSAName(ssa_reg);
   }
   if (IsConst(reg_location_[ssa_reg])) {
-    if (!singles_only && reg_location_[ssa_reg].wide) {
+    if (!singles_only && reg_location_[ssa_reg].wide &&
+        !reg_location_[ssa_reg].high_word) {
       return StringPrintf("v%d_%d#0x%" PRIx64, SRegToVReg(ssa_reg), GetSSASubscript(ssa_reg),
                           ConstantValueWide(reg_location_[ssa_reg]));
     } else {
```

### f1770fdeb0 - Fix missing operation in CombineBlocks - APPLICABLE-MINOR

- Class: **APPLICABLE-MINOR**
- Our file and line: `compiler/dex/mir_optimization.cc:712`
- Why: CombineBlocks drops bb_next->conditional_branch and explicit_throw. LayoutBlocks (CodeLayout) then misses a flip. Layout only, no wrong code found.

Buggy text in our tree (exact pre-fix lines):

```c++
    bb->terminated_by_return = bb_next->terminated_by_return;
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/mir_optimization.cc
+++ b/compiler/dex/mir_optimization.cc
@@ -710,6 +710,8 @@
      * to the newly combined block.
      */
     bb->terminated_by_return = bb_next->terminated_by_return;
+    bb->conditional_branch = bb_next->conditional_branch;
+    bb->explicit_throw = bb_next->explicit_throw;
 
     /*
      * NOTE: we aren't updating all dataflow info here.  Should either make sure this pass
```

### 90223cc2e0 - Fix missing operation in SplitBlock - APPLICABLE-MINOR

- Class: **APPLICABLE-MINOR**
- Our file and line: `compiler/dex/mir_graph.cc:176-177`
- Why: SplitBlock keeps conditional_branch and explicit_throw on the top block and does not move them to the bottom block. Checked: the top block's only successor after the split is the bottom block, so LayoutBlocks cannot flip through the stale flag. Layout only.

Buggy text in our tree (exact pre-fix lines):

```c++
  orig_block->terminated_by_return = false;
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/mir_graph.cc
+++ b/compiler/dex/mir_graph.cc
@@ -175,6 +175,12 @@
   /* If this block was terminated by a return, the flag needs to go with the bottom block */
   bottom_block->terminated_by_return = orig_block->terminated_by_return;
   orig_block->terminated_by_return = false;
+
+  bottom_block->conditional_branch = orig_block->conditional_branch;
+  orig_block->conditional_branch = false;
+
+  bottom_block->explicit_throw = orig_block->explicit_throw;
+  orig_block->explicit_throw = false;
 
   /* Handle the taken path */
   bottom_block->taken = orig_block->taken;
```

### 928f72bd75 - ART: Fix things for valgrind (assembler hunk) - APPLICABLE-MINOR (footprint)

- Class: **APPLICABLE-MINOR (footprint)**
- Our file and line: `compiler/utils/assembler.cc:94-95`
- Why: ExtendCapacity allocates the new buffer with new byte[] (assembler.cc:33-35) and never frees the old one; the destructor frees only the current one (assembler.cc:56-57). Each growth leaks the previous buffer in dex2oat. Memory cost, not wrong code.

Buggy text in our tree (exact pre-fix lines):

```c++
  ptrdiff_t delta = new_contents - contents_;
  contents_ = new_contents;
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/utils/assembler.cc
+++ b/compiler/utils/assembler.cc
@@ -92,6 +92,7 @@
 
   // Compute the relocation delta and switch to the new contents area.
   ptrdiff_t delta = new_contents - contents_;
+  delete[] contents_;
   contents_ = new_contents;
 
   // Update the cursor and recompute the limit.
```

### 40d3518414 - ART: Fix crash with unreachable void check-cast (dex2oat half) - APPLICABLE-MINOR (crafted dex only)

- Class: **APPLICABLE-MINOR (crafted dex only)**
- Our file and line: `compiler/dex/verified_method.cc:282-283`
- Why: GenerateSafeCastSet scans every CHECK_CAST/APUT_OBJECT, including unreachable ones. Upstream: 'IsAssignableFrom(Conflict, Undefined) ... scans for all check-casts across the code, regardless of reachableness'. The guard skips instructions the verifier never visited. The runtime-verifier half (reg_type-inl.h, AssignableFrom with Conflict) is not ported; it is outside the dex2oat path.

Buggy text in our tree (exact pre-fix lines):

```c++
      uint32_t dex_pc = inst->GetDexPc(code_item->insns_);
      const verifier::RegisterLine* line = method_verifier->GetRegLine(dex_pc);
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/verified_method.cc
+++ b/compiler/dex/verified_method.cc
@@ -280,6 +280,10 @@
     Instruction::Code code = inst->Opcode();
     if ((code == Instruction::CHECK_CAST) || (code == Instruction::APUT_OBJECT)) {
       uint32_t dex_pc = inst->GetDexPc(code_item->insns_);
+      if (!method_verifier->GetInstructionFlags(dex_pc).IsVisited()) {
+        // Do not attempt to quicken this instruction, it's unreachable anyway.
+        continue;
+      }
       const verifier::RegisterLine* line = method_verifier->GetRegLine(dex_pc);
       bool is_safe_cast = false;
       if (code == Instruction::CHECK_CAST) {
```

### 02c637e8d6 - Fix LoadValue{Wide} to free temp when reg classes are not matched - APPLICABLE-MINOR

- Class: **APPLICABLE-MINOR**
- Our file and line: `compiler/dex/quick/gen_loadstore.cc:152-153 and 239-240`
- Why: When LoadValue reallocates a register for a different class, the old temp is clobbered but never freed, so temps leak until the method ends. Upstream hit a dex2oat 'no free temp' abort in GenInlinedMinMaxFP (x86). ARM uses the same generic code. FreeTemp only frees temps (ralloc_util.cc:549-557), so promoted registers are untouched.

Buggy text in our tree (exact pre-fix lines):

```c++
      // Clobber the old reg.
      Clobber(rl_src.reg);
      // Clobber the old regs.
      Clobber(rl_src.reg);
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/quick/gen_loadstore.cc
+++ b/compiler/dex/quick/gen_loadstore.cc
@@ -149,8 +149,9 @@
       // Wrong register class, realloc, copy and transfer ownership.
       RegStorage new_reg = AllocTypedTemp(rl_src.fp, op_kind);
       OpRegCopy(new_reg, rl_src.reg);
-      // Clobber the old reg.
+      // Clobber the old reg and free it.
       Clobber(rl_src.reg);
+      FreeTemp(rl_src.reg);
       // ...and mark the new one live.
       rl_src.reg = new_reg;
       MarkLive(rl_src);
@@ -236,8 +237,9 @@
       // Wrong register class, realloc, copy and transfer ownership.
       RegStorage new_regs = AllocTypedTempWide(rl_src.fp, op_kind);
       OpRegCopyWide(new_regs, rl_src.reg);
-      // Clobber the old regs.
+      // Clobber the old regs and free it.
       Clobber(rl_src.reg);
+      FreeTemp(rl_src.reg);
       // ...and mark the new ones live.
       rl_src.reg = new_regs;
       MarkLive(rl_src);
```

### e767f6ce39 - Fix build_all_egdes in MIRGraph::ProcessCanThrow(). - APPLICABLE-MINOR

- Class: **APPLICABLE-MINOR**
- Our file and line: `compiler/dex/mir_graph.cc:546-548 and 586`
- Why: build_all_edges is computed before the try-range update, so it can be true from the initial in_try_block while the final value is false. That yields an extra conservative exception block. Precision only; no wrong code found.

Buggy text in our tree (exact pre-fix lines):

```c++
  bool build_all_edges =
      (cu_->disable_opt & (1 << kSuppressExceptionEdges)) || is_throw || in_try_block;
    in_try_block = (cur_block->successor_block_list_type != kNotUsed);
  }
  if (!in_try_block && build_all_edges) {
```

Minimal fix (`cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`; file below):

```diff
--- a/compiler/dex/mir_graph.cc
+++ b/compiler/dex/mir_graph.cc
@@ -544,8 +544,6 @@
                                       const uint16_t* code_ptr, const uint16_t* code_end) {
   bool in_try_block = try_block_addr->IsBitSet(cur_offset);
   bool is_throw = (insn->dalvikInsn.opcode == Instruction::THROW);
-  bool build_all_edges =
-      (cu_->disable_opt & (1 << kSuppressExceptionEdges)) || is_throw || in_try_block;
 
   /* In try block */
   if (in_try_block) {
@@ -583,6 +581,8 @@
     }
     in_try_block = (cur_block->successor_block_list_type != kNotUsed);
   }
+  bool build_all_edges =
+      (cu_->disable_opt & (1 << kSuppressExceptionEdges)) || is_throw || in_try_block;
   if (!in_try_block && build_all_edges) {
     BasicBlock* eh_block = NewMemBB(kExceptionHandling, num_blocks_++);
     cur_block->taken = eh_block->id;
```


## (c) UNSURE items and leads

- **U1 a4426cff8a** (Quick: Fix wide Phi detection in GVN, clean up INVOKEs). Our `LocalValueNumbering::HandlePhi` (local_value_numbering.cc:1019-1035) decides wideness by checking every incoming sreg in the work LVN's `sreg_wide_value_map_`. Upstream decides from the first merged LVN. Our GVN is an older shape (no `PrepareEntryBlock`, `HandleInvokeArgs`, or `MergeNullChecked(least_entries)`), so the commit does not apply as a whole. Not verified. Would need upstream's `global_value_numbering_test.cc` and a wide-Phi case to decide.
- **U2 Residual, not fixed upstream**: `ArmMir2Lir::GenInlinedCas` (arm/int_arm.cc:856, 879) and `Mir2Lir::GenInlinedUnsafePut` (gen_invoke.cc:1676) call `LoadValue(rl)`, so the class follows the fp flag. Upstream rewrote these as `LocToRegClass(...)`, which is behaviour-identical, so no commit in the list fixes them. Same trigger type as W2 (one register used as int and float). Not verified.
- **U3** 40d3518414 runtime-verifier half (`runtime/verifier/reg_type-inl.h`, AssignableFrom with Conflict) not ported; only the dex2oat guard (M8) is.
- **L1 (outside the input list)** 312eb25273 "Quick: Improve the BBCombine pass" (bug 16398693, 2014-10-07, not reachable from android-5.1.1_r38). Upstream CombineBlocks only combines a throw-check block when the field access is fast (`DF_DA ? FastGet/FastPut`), and for SGET/SPUT only when the class is initialised; the comment says "otherwise weird things can happen". Our CombineBlocks (mir_optimization.cc:661-721) checks only the null/range flags, so it also merges slow field accesses and drops their exception edge. 08794a9481 (in the list) only makes sense on top of that gate. Not verified whether our tree miscompiles; recommend a dedicated review and a test with try/catch around unresolved or uninitialised field access.
- **L2 Default flags** (frontend.cc:44-50): kLoadStoreElimination and kGlobalValueNumbering are disabled by default. b5477f0f80 is therefore latent, and any future LSE enable must include it.
- **c7a77bfecb** is NOT-APPLICABLE, but note: our CombineBlocks still uses the old link maintenance (`*bb->last_mir_insn = *throw_insn;`). No reader of the stale MIR `prev`/`bb` fields exists in our tree (grep), so no effect found.

## (d) How this was checked

- Commit diffs were dumped with `git show -- compiler/dex compiler/driver compiler/utils compiler/compiled_method* compiler/elf_writer_quick.cc build` from the upstream clone.
- Pre-fix text in our tree was confirmed by `grep`/`sed` at the cited lines.
- `patch -p1 --dry-run` on all 13 patch files: all apply cleanly to `/Volumes/Android-Source/ref/android-5.1/art`; no file in that tree was changed.
- Nothing compiled and nothing run. Expected risk on the 13 patches: low, they are local, and every anchor string occurs exactly once in our tree.
