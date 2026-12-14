# ART 5.1 upstream fix triage, batch A (61 commits)

Scope: the 61 commits in `fixes-part-aa`, checked against our tree `/Volumes/Android-Source/ref/android-5.1/art` (based on `android-5.1.1_r38`). Read-only triage. Nothing was built or run. Diffs were generated against our tree and checked with `patch -p1` in sequence on a scratch copy (16 files, all 14 patches applied, exit 0). They are NOT compiled. Compile them inside the container (`scripts/dsh`) before use.

Method, per commit:
- Read the commit message and diff. Checked whether the buggy lines are present in our file (the tag and our tree agree on every file checked, e.g. `compiler/dex/quick/mir_to_lir.cc`, `compiler/dex/quick/arm/utility_arm.cc`).
- Checked whether the fix is already in the tag: subject and Change-Id search in the tag history. Found four cherry-picks, verified as ancestors of the tag.
- Checked feature presence: DCE, the StringChange pass, JIT (`Runtime::UseJit`), and the default backend (Quick, dex2oat.cc:871).
- Classes: APPLICABLE-WRONGCODE, APPLICABLE-MINOR, NOT-APPLICABLE. Applicable means the buggy code is present. Reproduction was not done.

Counts (61 commits): APPLICABLE-MINOR 8, APPLICABLE-WRONGCODE 8, NOT-APPLICABLE 45.

## (a) All 61 commits

| # | commit | subject | class | note |
|---|---|---|---|---|
| 1 | 0d9982daaf | ART: Fix Quick's DCE+GVN | NOT-APPLICABLE | DCE / gvn_dead_code_elimination.cc absent in 5.1 (NOT-IN-OURS) |
| 2 | d021e166ba | ART: Fix Quick/Optimizing suspend check assumption mismatch. | NOT-APPLICABLE | default backend is Quick (dex2oat.cc:871); the mismatch needs an Optimizing callee; kLeafOptimization=false here. Becomes applicable if --compiler-backend=Optimizing is used with Quick |
| 3 | db05e31018 | ART: Fix opsize in LoadArgDirect | NOT-APPLICABLE | ARM32: kReference and k32 share one LDR (utility_arm.cc:730-733); only 64-bit references are affected |
| 4 | 88802ca358 | ART: Fix kEverything compiler filter | NOT-APPLICABLE | only the non-default kEverything filter; no codegen wrong-code |
| 5 | 1626b91900 | Fix GC map generation edge case | APPLICABLE-MINOR | item I14: GC-map ref bitmap byte count overflows the 13-bit header field (only for >=65529 ref bits) |
| 6 | 3e91a44bc9 | Fix case where block has no predecessor for StringChange. | NOT-APPLICABLE | StringChange pass does not exist in 5.1 |
| 7 | 9f7687cb5c | Quick: Fix optimizations for empty if blocks. | APPLICABLE-WRONGCODE | item W2: empty if blocks treated as null checks (GVN) |
| 8 | a26cb57f46 | ART stack unwinding fixes for libunwind/gdb/lldb. | NOT-APPLICABLE | CFI / unwinding / debug info only |
| 9 | 6ecc296791 | Quick: Fix marking unused registers in DCE. | NOT-APPLICABLE | DCE absent in 5.1 |
| 10 | a8b41003a7 | ART: Fix reporting initialized classes by CompilerDriver. | APPLICABLE-WRONGCODE | item W5: classes initialized at AOT time assumed initialized at runtime |
| 11 | 21cb657159 | Quick: Fix LoopRepeatingTopologicalSortIterator. | APPLICABLE-WRONGCODE | item W3: LoopRepeatingTopologicalSortIterator does not re-push visited loop heads (GVN) |
| 12 | 3b0ee6f06b | Quick: Fix marking high words in DCE. | NOT-APPLICABLE | DCE absent in 5.1 |
| 13 | cc61340df7 | Quick: Fix DCE, clear high word flag in RemoveChange(). | NOT-APPLICABLE | DCE absent in 5.1 |
| 14 | 8db2a6deb8 | Quick: Fix DCE to mark wide register overlaps correctly. | NOT-APPLICABLE | DCE absent; bit_vector change is a refactor (BitsToWords moved into the header) |
| 15 | c96d5c8ac9 | Quick: Fix DCE to rename SSA regs for degenerate Phis. | NOT-APPLICABLE | DCE absent in 5.1 |
| 16 | e0705f51fd | Fix for incorrect encode and parse of PEXTRW instruction | NOT-APPLICABLE | x86 assembler/disassembler |
| 17 | 2bee20b5f0 | Quick: Fix crash on fall-through out of method code. | APPLICABLE-WRONGCODE | item W8: conditional branch / switch as last insn falls out of the method (NULL deref in dex2oat) |
| 18 | c4013ea00d | ART: Fix addpd opcode, add Quick x86 assembler test | NOT-APPLICABLE | x86 assembler |
| 19 | 24d65cce84 | ART: Fix missing dependency between GVN and other passes | NOT-APPLICABLE | GVN cleanup / DCE pass absent in 5.1 |
| 20 | ad67727a49 | Quick: Fix and enable DCE and improve GVN/DCE cleanup. | NOT-APPLICABLE | DCE absent in 5.1 |
| 21 | 084f7d43f4 | Quick: Fix out of temp regs in ArmMir2Lir::GenMulLong(). | APPLICABLE-MINOR | item I9: ARM GenMulLong frees LR too early (dex2oat CHECK on big frames) |
| 22 | f903680dd7 | Fix value used for shift in quick_cfi_test. | NOT-APPLICABLE | test code |
| 23 | 46325a0fae | Fix memory leaks in the CFI tests. | NOT-APPLICABLE | test code |
| 24 | 8f486f3d3f | ART: Fix indent in Mips backend | NOT-APPLICABLE | MIPS backend |
| 25 | 7fa6e279df | Fix GenDivRemLit() for Mips. | NOT-APPLICABLE | MIPS backend |
| 26 | 3c54b0023f | ART: Fix 64-bit ELF file support | NOT-APPLICABLE | ELF / 64-bit tooling |
| 27 | 75c40d419b | Fix JNI compiler for mips64 | NOT-APPLICABLE | MIPS64 JNI |
| 28 | 6f7158927f | Write .debug_line section using the new DWARF library. | NOT-APPLICABLE | DWARF .debug_line |
| 29 | 20f8559782 | Fixed layout for dex caches in boot image. | NOT-APPLICABLE | arm64 PC-relative dex cache layout / image format change; optimisation, not a fix of a wrong-code bug |
| 30 | 6e07183e82 | Quick: Fix "select" pattern to update data used for GC maps. | NOT-APPLICABLE | 5.1 builds GC maps from the verifier (verified_method.cc, CreateNativeGcMap uses GetDexGcMap); the MIR exit-map path this fixes does not exist here |
| 31 | 5b783e66b2 | Fix 003-omnibus-opcodes flaky failures with GSS GC. | NOT-APPLICABLE | only moving collectors (SS/GSS); default foreground collector is CMS, non-moving (heap.cc:531) |
| 32 | f2674eac59 | Fixed maybe used uninitialized | APPLICABLE-MINOR | item I12: ArmMir2Lir::GetEasyMultiplyTwoOps leaves ops[1] uninitialised on the false path |
| 33 | 921d6eb3c4 | Fix 32 bit loads of 64 bit direct code pointers | NOT-APPLICABLE | arm64 / x86 / mips64 call sites only (64-bit code pointers) |
| 34 | 091d238936 | Fix incompatible class change error for JIT stress mode | NOT-APPLICABLE | JIT-only path (dequicken map); no JIT in this tree |
| 35 | 9c8d961636 | Fix dex2dex logic | APPLICABLE-MINOR | item I11: dex2dex skipped for methods that are not compiled (perf, RAM cost) |
| 36 | 6ad40cd6f2 | [MIPS64] Fix GenInlinedPeek and GenInlinedPoke functions. | NOT-APPLICABLE | MIPS64 |
| 37 | 14691c5e78 | Compute the right catch location for the debugger. | NOT-APPLICABLE | debugger catch location and ThrowLocation API cleanup |
| 38 | 4d4eff794f | ART: Fix compile-time-init fail | APPLICABLE-WRONGCODE | item W6: initialized classes with a <clinit> dropped from the boot image |
| 39 | 7b2f09eb6b | ART: Add debuggable compiler flag | NOT-APPLICABLE | feature flag (debuggable compiler option) |
| 40 | 28a3588703 | Fix JIT direct call to interpreter bridge | NOT-APPLICABLE | JIT |
| 41 | 335c555278 | ARM: Fix LIR flags in encoding map. | APPLICABLE-MINOR | item I10: ARM LIR encoding flags (add-pc, add-sp, bx, adcs, fmstat, vcmp) and PC-relative load mem ref type |
| 42 | 2d873b67f9 | [MIPS] Fix mips32 trampoline problem. | NOT-APPLICABLE | MIPS trampoline |
| 43 | c0d5f89d99 | Fix JIT for vmdebug test 99 | NOT-APPLICABLE | JIT |
| 44 | f58c11c92d | Fix argument register allocation for mips32. | NOT-APPLICABLE | MIPS-only branches; the ARM path is unchanged |
| 45 | d7a5e553e0 | Fix core spill mask for x86 special suspend. | NOT-APPLICABLE | x86 spill mask |
| 46 | 37e05bf384 | Quick: Disable DCE until we fix FP/Core reg mismatches. | NOT-APPLICABLE | disables DCE, which is absent in 5.1 |
| 47 | 0d5fd49f22 | ART: Promoted register may be wrong after the load of zero fp constant | APPLICABLE-WRONGCODE | item W4: zero fp constant does not zero a promoted core/ref view (GC safety) |
| 48 | 47d2e48092 | LVN handles const-wide/32 incorrectly | APPLICABLE-WRONGCODE | item W1: LVN const-wide/32 value-number key uses vB>>16 (collisions) |
| 49 | a78ef44266 | ART: Fix InsertCaseLabel to return boundary_lir always | APPLICABLE-MINOR | item I13: InsertCaseLabel returns the new label in verbose dex2oat only |
| 50 | 1c80becf54 | Fix transaction aborting | APPLICABLE-MINOR | not ported: transaction abort state (Transaction::aborted_) absent; fix spans 8 files; boot-image / AOT clinit that catches Throwable only |
| 51 | b3cdf93d70 | ART: Fix to X86Mir2Lir::GenReduceVector | NOT-APPLICABLE | x86 reduce-vector |
| 52 | a2e18ed939 | ART: Fix inlining of Mir2Lir | NOT-APPLICABLE | header includes only (mir_to_lir-inl.h) |
| 53 | 00ca84730a | Quick: Fix range check for intrinsic String.charAt() on x86. | NOT-APPLICABLE | already in tag as 24c846a0df; x86-only (target_x86.cc); the ARM generic charAt path uses a register compare (gen_invoke.cc:1262-1290) |
| 54 | ff87d7bdc2 | ART: Fix GenInlined functions | APPLICABLE-WRONGCODE | item W7: inlined intrinsics generate code even when the result is unused |
| 55 | 582f541b35 | ART: Fix arm64 backend | NOT-APPLICABLE | arm64 backend |
| 56 | ddf05aa4c4 | ART: Fix compiler warning at arm/int_arm.cc:644 | APPLICABLE-MINOR | item I12: GetEasyMultiplyOp lit==0 path leaves shift uninitialised (warning) |
| 57 | 8ebdc2bdbb | ART: Fix indentation in Mips backend | NOT-APPLICABLE | MIPS indentation |
| 58 | ee5e273e4d | Fix wide volatile IGET/IPUT on ARM without atomic ldrd/strd. | NOT-APPLICABLE | already in tag as e7227c628e (cherry-pick); utility_arm.cc in our tree matches the post-fix form |
| 59 | 425f239c29 | Fix handling of long argument spanning register/memory. | NOT-APPLICABLE | ABI convention change (split long args); pre-fix Quick, runtime trampolines and ARM JNI are mutually consistent in our tree; not a miscompile fix on its own |
| 60 | cfe71e59c6 | ART: Fix divide-by-zero for ARM | NOT-APPLICABLE | already in tag as 56e7666fe0 (cherry-pick) |
| 61 | bfe400bb1a | Fix running out of temps when storing invoke-interface result. | NOT-APPLICABLE | already in tag as d6bd06c713 (merged via 091f954303) |

## (b) Applicable items with fixes

Apply all patches from the root of the ART tree: `cd /Volumes/Android-Source/ref/android-5.1/art && patch -p1 < <file>`. Each block below is one unified diff. Paths are relative to the ART root. Per-item patch files are also in `/private/tmp/claude-501/s/565739991146/scratchpad/patches/` (name starts with the item id). Hunk line numbers are the pre-patch line numbers in our tree.

### W1: LVN const-wide/32 value-number key (APPLICABLE-WRONGCODE)

- Commit(s): `47d2e48092` LVN handles const-wide/32 incorrectly
- Our files and hunks: `compiler/dex/local_value_numbering.cc:1523`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Buggy line present: local_value_numbering.cc:1526 uses High16Bits(vB >> 16). Keys for const-wide/32 0x00010000 and 0 collide. Value numbers feed GVN merges and zero-check / null-check decisions, not register CSE (mir_optimization.cc:333 'TUNING: use the returned value number for CSE'). Reach is therefore narrow. Not reproduced.
- Cost / risk: No cost. One-line change.

```diff
--- a/compiler/dex/local_value_numbering.cc
+++ b/compiler/dex/local_value_numbering.cc
@@ -1523,7 +1523,7 @@
     case Instruction::CONST_WIDE_16:
     case Instruction::CONST_WIDE_32: {
         uint16_t low_res = gvn_->LookupValue(Instruction::CONST, Low16Bits(mir->dalvikInsn.vB),
-                                             High16Bits(mir->dalvikInsn.vB >> 16), 1);
+                                             High16Bits(mir->dalvikInsn.vB), 1);
         uint16_t high_res;
         if (mir->dalvikInsn.vB & 0x80000000) {
           high_res = gvn_->LookupValue(Instruction::CONST, 0xffff, 0xffff, 2);
```

### W2: empty if blocks in null-check reasoning (APPLICABLE-WRONGCODE)

- Commit(s): `9f7687cb5c` Quick: Fix optimizations for empty if blocks.
- Our files and hunks: `compiler/dex/global_value_numbering.cc:186`, `compiler/dex/mir_optimization.cc:778`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: global_value_numbering.cc:182-190 (HasNullCheckLastInsn, called at :127 and :204) and mir_optimization.cc:778-790 (single-predecessor null-check propagation). For an empty if both edges reach the same block, so the predecessor list has two entries and GVN treats the branch as a null check. Upstream's BasicBlock helper is inlined here as two extra conditions. Not reproduced; the upstream smali test 800-smali/b_21614284 is not ported.
- Cost / risk: No cost. Removes a wrong null-check elimination.

```diff
--- a/compiler/dex/global_value_numbering.cc
+++ b/compiler/dex/global_value_numbering.cc
@@ -186,7 +186,9 @@
   }
   Instruction::Code last_opcode = pred_bb->last_mir_insn->dalvikInsn.opcode;
   return ((last_opcode == Instruction::IF_EQZ && pred_bb->fall_through == succ_id) ||
-      (last_opcode == Instruction::IF_NEZ && pred_bb->taken == succ_id));
+      (last_opcode == Instruction::IF_NEZ && pred_bb->taken == succ_id)) &&
+      // Make sure the other successor isn't the same (empty if), b/21614284.
+      (pred_bb->fall_through != pred_bb->taken);
 }
 
 bool GlobalValueNumbering::NullCheckedInAllPredecessors(
--- a/compiler/dex/mir_optimization.cc
+++ b/compiler/dex/mir_optimization.cc
@@ -778,13 +778,13 @@
         if (last_insn != nullptr) {
           Instruction::Code last_opcode = last_insn->dalvikInsn.opcode;
           if (last_opcode == Instruction::IF_EQZ) {
-            if (pred_bb->fall_through == bb->id) {
+            if (pred_bb->fall_through == bb->id && pred_bb->fall_through != pred_bb->taken) {
               // The fall-through of a block following a IF_EQZ, set the vA of the IF_EQZ to show that
               // it can't be null.
               ssa_regs_to_check->ClearBit(last_insn->ssa_rep->uses[0]);
             }
           } else if (last_opcode == Instruction::IF_NEZ) {
-            if (pred_bb->taken == bb->id) {
+            if (pred_bb->taken == bb->id && pred_bb->taken != pred_bb->fall_through) {
               // The taken block following a IF_NEZ, set the vA of the IF_NEZ to show that it can't be
               // null.
               ssa_regs_to_check->ClearBit(last_insn->ssa_rep->uses[0]);
```

### W3: LoopRepeatingTopologicalSortIterator loop-head stack (APPLICABLE-WRONGCODE)

- Commit(s): `21cb657159` Quick: Fix LoopRepeatingTopologicalSortIterator.
- Our files and hunks: `compiler/dex/dataflow_iterator-inl.h:162`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: dataflow_iterator-inl.h:165-170 pushes a loop head only inside the `if (!bb->visited)` block (Next() at :124-170). GVN runs in the default Quick pipeline (pass_driver_me_opts.cc:42). Not reproduced; upstream test mir_graph_test UnnaturalLoops is not ported.
- Cost / risk: Possibly extra GVN work on unnatural loops. Not measured.

```diff
--- a/compiler/dex/dataflow_iterator-inl.h
+++ b/compiler/dex/dataflow_iterator-inl.h
@@ -162,10 +162,16 @@
     idx_ += 1;
     BasicBlock* bb = mir_graph_->GetBasicBlock(block_id_list_->Get(idx));
     DCHECK(bb != nullptr);
+    if (loop_ends_->Get(idx) != 0u) {
+      // If bb->visited is false, the loop needs to be processed from scratch.
+      // Otherwise we mark it as recalculating; for a natural loop we will not
+      // need to recalculate any block in the loop anyway, and for unnatural
+      // loops we will recalculate the loop head only if one of its predecessors
+      // actually changes.
+      bool recalculating = bb->visited;
+      loop_head_stack_->Insert(std::make_pair(idx, recalculating));
+    }
     if (!bb->visited) {
-      if (loop_ends_->Get(idx) != 0u) {
-        loop_head_stack_->Insert(std::make_pair(idx, false));  // Not recalculating.
-      }
       return bb;
     }
   }
```

### W4: zero fp constant and promoted core/ref view (APPLICABLE-WRONGCODE)

- Commit(s): `0d5fd49f22` ART: Promoted register may be wrong after the load of zero fp constant
- Our files and hunks: `compiler/dex/quick/gen_loadstore.cc:43`, `compiler/dex/quick/gen_loadstore.cc:60`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: gen_loadstore.cc:43-46 checks only fp promotion. Called from gen_common.cc:1939 (GenConst, value 0), which is generic, so ARM is affected. Not reproduced.
- Cost / risk: Negligible. Adds a zero store only for vregs that are used as references.

```diff
--- a/compiler/dex/quick/gen_loadstore.cc
+++ b/compiler/dex/quick/gen_loadstore.cc
@@ -43,7 +43,9 @@
 void Mir2Lir::Workaround7250540(RegLocation rl_dest, RegStorage zero_reg) {
   if (rl_dest.fp) {
     int pmap_index = SRegToPMap(rl_dest.s_reg_low);
-    if (promotion_map_[pmap_index].fp_location == kLocPhysReg) {
+    const bool is_fp_promoted = promotion_map_[pmap_index].fp_location == kLocPhysReg;
+    const bool is_core_promoted = promotion_map_[pmap_index].core_location == kLocPhysReg;
+    if (is_fp_promoted || is_core_promoted) {
       // Now, determine if this vreg is ever used as a reference.  If not, we're done.
       bool used_as_reference = false;
       int base_vreg = mir_graph_->SRegToVReg(rl_dest.s_reg_low);
@@ -60,7 +62,7 @@
         temp_reg = AllocTemp();
         LoadConstant(temp_reg, 0);
       }
-      if (promotion_map_[pmap_index].core_location == kLocPhysReg) {
+      if (is_core_promoted) {
         // Promoted - just copy in a zero
         OpRegCopy(RegStorage::Solo32(promotion_map_[pmap_index].core_reg), temp_reg);
       } else {
```

### W5: classes assumed initialized at AOT time (AOT-only port) (APPLICABLE-WRONGCODE)

- Commit(s): `a8b41003a7` ART: Fix reporting initialized classes by CompilerDriver.
- Our files and hunks: `compiler/driver/compiler_driver-inl.h:102`, `compiler/driver/compiler_driver-inl.h:150`, `compiler/driver/compiler_driver-inl.h:319`, `compiler/driver/compiler_driver.h:195`, `compiler/driver/compiler_driver.cc:824`, `runtime/oat.cc:23`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: compiler_driver-inl.h:153 (IsFastStaticField) and :322 (NeedsClassInitialization) use IsInitialized() alone. InitializeClass (compiler_driver.cc:1865-1930) initializes trivial app classes during dex2oat, so the flag can be true for classes that are not image classes. Upstream's JIT branch and IsAotCompiler() are dropped (no JIT in this tree). UNSURE: the exact trigger from bug 21847756 is not reproduced. Adapted port.
- Cost / risk: Adds class-init checks for app classes initialised at dex2oat time (perf and code size, NOT measured). oat version bumped 045 -> 046, which forces dexopt of existing oat files on device.

```diff
--- a/compiler/driver/compiler_driver-inl.h
+++ b/compiler/driver/compiler_driver-inl.h
@@ -102,6 +102,20 @@
                                              dex_cache, field_idx);
   bool fast_put = fast_get && (!resolved_field->IsFinal() || fields_class == referrer_class);
   return std::make_pair(fast_get, fast_put);
+}
+
+inline bool CompilerDriver::CanAssumeClassIsInitialized(mirror::Class* klass) {
+  // Being loaded is a pre-requisite for being initialized but let's do the cheap check first.
+  if (!klass->IsInitialized()) {
+    return false;
+  }
+  return CanAssumeClassIsLoaded(klass);
+}
+
+inline bool CompilerDriver::CanReferrerAssumeClassIsInitialized(mirror::Class* referrer_class,
+                                                                mirror::Class* klass) {
+  return (referrer_class != nullptr && referrer_class->IsSubClass(klass)) ||
+      CanAssumeClassIsInitialized(klass);
 }
 
 inline std::pair<bool, bool> CompilerDriver::IsFastStaticField(
@@ -150,7 +164,7 @@
         *field_offset = resolved_field->GetOffset();
         *storage_index = storage_idx;
         *is_referrers_class = false;
-        *is_initialized = fields_class->IsInitialized() &&
+        *is_initialized = CanReferrerAssumeClassIsInitialized(referrer_class, fields_class) &&
             CanAssumeTypeIsPresentInDexCache(*dex_file, storage_idx);
         return std::make_pair(true, !resolved_field->IsFinal());
       }
@@ -319,7 +333,7 @@
   }
   mirror::Class* methods_class = resolved_method->GetDeclaringClass();
   // NOTE: Unlike in IsFastStaticField(), we don't check CanAssumeTypeIsPresentInDexCache() here.
-  return methods_class != referrer_class && !methods_class->IsInitialized();
+  return methods_class != referrer_class && !CanAssumeClassIsInitialized(methods_class);
 }
 
 }  // namespace art
--- a/compiler/driver/compiler_driver.h
+++ b/compiler/driver/compiler_driver.h
@@ -195,6 +195,16 @@
   bool RequiresConstructorBarrier(Thread* self, const DexFile* dex_file, uint16_t class_def_index);
 
   // Callbacks from compiler to see what runtime checks must be generated.
+
+  // Can we assume that the klass is initialized?
+  bool CanAssumeClassIsInitialized(mirror::Class* klass)
+      SHARED_LOCKS_REQUIRED(Locks::mutator_lock_);
+  bool CanReferrerAssumeClassIsInitialized(mirror::Class* referrer_class, mirror::Class* klass)
+      SHARED_LOCKS_REQUIRED(Locks::mutator_lock_);
+
+  // Can we assume that the klass is loaded?
+  bool CanAssumeClassIsLoaded(mirror::Class* klass)
+      SHARED_LOCKS_REQUIRED(Locks::mutator_lock_);
 
   bool CanAssumeTypeIsPresentInDexCache(const DexFile& dex_file, uint32_t type_idx);
 
--- a/compiler/driver/compiler_driver.cc
+++ b/compiler/driver/compiler_driver.cc
@@ -824,6 +824,19 @@
   }
 }
 
+bool CompilerDriver::CanAssumeClassIsLoaded(mirror::Class* klass) {
+  // shortcut: AOT-only (no JIT in this tree), so the UseJit() branch of the upstream fix is dropped.
+  if (!IsImage()) {
+    // Assume loaded only if klass is in the boot image. App classes cannot be assumed
+    // loaded because we don't even know what class loader will be used to load them.
+    gc::space::Space* space = Runtime::Current()->GetHeap()->FindSpaceFromObject(klass, false);
+    return space->IsImageSpace();
+  }
+  std::string temp;
+  const char* descriptor = klass->GetDescriptor(&temp);
+  return IsImageClass(descriptor);
+}
+
 bool CompilerDriver::CanAssumeTypeIsPresentInDexCache(const DexFile& dex_file, uint32_t type_idx) {
   if (IsImage() &&
       IsImageClass(dex_file.StringDataByIdx(dex_file.GetTypeId(type_idx).descriptor_idx_))) {
--- a/runtime/oat.cc
+++ b/runtime/oat.cc
@@ -23,7 +23,7 @@
 namespace art {
 
 const uint8_t OatHeader::kOatMagic[] = { 'o', 'a', 't', '\n' };
-const uint8_t OatHeader::kOatVersion[] = { '0', '4', '5', '\0' };
+const uint8_t OatHeader::kOatVersion[] = { '0', '4', '6', '\0' };
 
 static size_t ComputeOatHeaderSize(const SafeMap<std::string, std::string>* variable_data) {
   size_t estimate = 0U;
```

### W6: initialized classes with <clinit> kept in the boot image (APPLICABLE-WRONGCODE)

- Commit(s): `4d4eff794f` ART: Fix compile-time-init fail
- Our files and hunks: `compiler/driver/compiler_driver.cc:807`, `compiler/driver/compiler_driver.cc:818`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: our UpdateImageClasses (compiler_driver.cc:812-825) only adds classes reachable from heap objects (FindClinitImageClassesCallback). A class that is initialized as a side effect but has no reachable instance is pruned while its status stays initialized. Adapted: a VisitClasses pass adds such classes. UNSURE whether our framework image hits this; check with oatdump on the built boot.oat before relying on it.
- Cost / risk: Boot image contents change (more classes retained, size not measured). Needs a boot image rebuild. Per CLAUDE.md rule 9, measure before/after.

```diff
--- a/compiler/driver/compiler_driver.cc
+++ b/compiler/driver/compiler_driver.cc
@@ -807,6 +807,17 @@
   CompilerDriver* compiler_driver = reinterpret_cast<CompilerDriver*>(arg);
   StackHandleScope<1> hs(Thread::Current());
   MaybeAddToImageClasses(hs.NewHandle(object->GetClass()), compiler_driver->image_classes_.get());
+}
+
+// Initialized classes with a <clinit> must stay in the image even if no object of theirs is
+// reachable from the image (b/19323020), otherwise the runtime would skip the initializer.
+static bool FindClinitImageClassesClassVisitor(mirror::Class* klass, void* arg) {
+  if (klass->IsInitialized() && klass->FindClassInitializer() != nullptr) {
+    StackHandleScope<1> hs(Thread::Current());
+    CompilerDriver* compiler_driver = reinterpret_cast<CompilerDriver*>(arg);
+    MaybeAddToImageClasses(hs.NewHandle(klass), compiler_driver->image_classes_.get());
+  }
+  return true;
 }
 
 void CompilerDriver::UpdateImageClasses(TimingLogger* timings) {
@@ -818,6 +829,7 @@
     gc::Heap* heap = Runtime::Current()->GetHeap();
     // TODO: Image spaces only?
     ScopedObjectAccess soa(Thread::Current());
+    Runtime::Current()->GetClassLinker()->VisitClasses(FindClinitImageClassesClassVisitor, this);
     WriterMutexLock mu(self, *Locks::heap_bitmap_lock_);
     heap->VisitObjects(FindClinitImageClassesCallback, this);
     self->EndAssertNoThreadSuspension(old_cause);
```

### W7: inlined intrinsics with unused result (APPLICABLE-WRONGCODE)

- Commit(s): `ff87d7bdc2` ART: Fix GenInlined functions
- Our files and hunks: `compiler/dex/quick/gen_invoke.cc:1330`, `compiler/dex/quick/gen_invoke.cc:1366`, `compiler/dex/quick/gen_invoke.cc:1383`, `compiler/dex/quick/gen_invoke.cc:1455`, `compiler/dex/quick/gen_invoke.cc:1466`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: gen_invoke.cc:1328 (ReverseBytes), :1364 (AbsInt), :1382 (AbsLong), :1453 (FloatCvt), :1464 (DoubleCvt). They call InlineTarget() (gen_invoke.cc:1113-1121), which returns GetReturn() when the invoke has no move-result. That template is arm_loc_c_return (arm_lir.h:301-303) with s_reg_low = INVALID_SREG, and the code then stores into it. Symptom (crash vs bad code) not reproduced. Upstream test 082-inline-execute not ported. Only the generic Mir2Lir functions are patched; the x86-only upstream hunks (Sqrt, MinMaxFP, Peek, ReverseBits) are not included.
- Cost / risk: No cost. Dead code is no longer emitted.

```diff
--- a/compiler/dex/quick/gen_invoke.cc
+++ b/compiler/dex/quick/gen_invoke.cc
@@ -1330,9 +1330,13 @@
     // TODO - add Mips implementation.
     return false;
   }
+  RegLocation rl_dest = (size == k64) ? InlineTargetWide(info) : InlineTarget(info);  // result reg
+  if (rl_dest.s_reg_low == INVALID_SREG) {
+    // Result is unused, the code is dead. Inlining successful, no code generated.
+    return true;
+  }
   RegLocation rl_src_i = info->args[0];
   RegLocation rl_i = (size == k64) ? LoadValueWide(rl_src_i, kCoreReg) : LoadValue(rl_src_i, kCoreReg);
-  RegLocation rl_dest = (size == k64) ? InlineTargetWide(info) : InlineTarget(info);  // result reg
   RegLocation rl_result = EvalLoc(rl_dest, kCoreReg, true);
   if (size == k64) {
     if (cu_->instruction_set == kArm64 || cu_->instruction_set == kX86_64) {
@@ -1366,9 +1370,13 @@
     // TODO - add Mips implementation
     return false;
   }
+  RegLocation rl_dest = InlineTarget(info);
+  if (rl_dest.s_reg_low == INVALID_SREG) {
+    // Result is unused, the code is dead. Inlining successful, no code generated.
+    return true;
+  }
   RegLocation rl_src = info->args[0];
   rl_src = LoadValue(rl_src, kCoreReg);
-  RegLocation rl_dest = InlineTarget(info);
   RegLocation rl_result = EvalLoc(rl_dest, kCoreReg, true);
   RegStorage sign_reg = AllocTemp();
   // abs(x) = y<=x>>31, (x+y)^y.
@@ -1383,10 +1391,14 @@
   if (cu_->instruction_set == kMips) {
     // TODO - add Mips implementation
     return false;
+  }
+  RegLocation rl_dest = InlineTargetWide(info);
+  if (rl_dest.s_reg_low == INVALID_SREG) {
+    // Result is unused, the code is dead. Inlining successful, no code generated.
+    return true;
   }
   RegLocation rl_src = info->args[0];
   rl_src = LoadValueWide(rl_src, kCoreReg);
-  RegLocation rl_dest = InlineTargetWide(info);
   RegLocation rl_result = EvalLoc(rl_dest, kCoreReg, true);
 
   // If on x86 or if we would clobber a register needed later, just copy the source first.
@@ -1455,8 +1467,12 @@
     // TODO - add Mips implementation
     return false;
   }
-  RegLocation rl_src = info->args[0];
   RegLocation rl_dest = InlineTarget(info);
+  if (rl_dest.s_reg_low == INVALID_SREG) {
+    // Result is unused, the code is dead. Inlining successful, no code generated.
+    return true;
+  }
+  RegLocation rl_src = info->args[0];
   StoreValue(rl_dest, rl_src);
   return true;
 }
@@ -1466,8 +1482,12 @@
     // TODO - add Mips implementation
     return false;
   }
-  RegLocation rl_src = info->args[0];
   RegLocation rl_dest = InlineTargetWide(info);
+  if (rl_dest.s_reg_low == INVALID_SREG) {
+    // Result is unused, the code is dead. Inlining successful, no code generated.
+    return true;
+  }
+  RegLocation rl_src = info->args[0];
   StoreValueWide(rl_dest, rl_src);
   return true;
 }
```

### W8: fall-through out of the method code (APPLICABLE-WRONGCODE)

- Commit(s): `2bee20b5f0` Quick: Fix crash on fall-through out of method code.
- Our files and hunks: `compiler/dex/mir_graph.cc:435`, `compiler/dex/mir_graph.cc:531`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: mir_graph.cc:436-438 (kContinue in ProcessCanBranch) and :533-536 (ProcessCanSwitch fall-through). FindBlock() returns NULL for offset >= insns_size (mir_graph.cc:268-270), and both paths dereference the result. Needs an unreachable conditional or switch as the last instruction (upstream test 472). Not reproduced. Shortcut: punts the whole method instead of pruning the dead block (upstream approach not ported).
- Cost / risk: Methods hitting this run in the interpreter. Only affects dead-code shapes.

```diff
--- a/compiler/dex/mir_graph.cc
+++ b/compiler/dex/mir_graph.cc
@@ -435,6 +435,15 @@
 
   /* Always terminate the current block for conditional branches */
   if (flags & Instruction::kContinue) {
+    if (cur_offset + width >= cu_->code_item->insns_size_in_code_units_) {
+      // Fall-through out of the method code (dead code, b/19988134). Wire it to the exit block
+      // like a return and punt. shortcut: punts the whole method instead of pruning the dead
+      // block, upgrade only if this shows up in real apps.
+      cur_block->fall_through = exit_block_->id;
+      exit_block_->predecessors->Insert(cur_block->id);
+      SetPuntToInterpreter(true);
+      return cur_block;
+    }
     BasicBlock* fallthrough_block = FindBlock(cur_offset +  width,
                                              /*
                                               * If the method is processed
@@ -531,6 +540,13 @@
   }
 
   /* Fall-through case */
+  if (cur_offset + width >= cu_->code_item->insns_size_in_code_units_) {
+    // Fall-through out of the method code: see ProcessCanBranch(). shortcut: punt, not prune.
+    cur_block->fall_through = exit_block_->id;
+    exit_block_->predecessors->Insert(cur_block->id);
+    SetPuntToInterpreter(true);
+    return cur_block;
+  }
   BasicBlock* fallthrough_block = FindBlock(cur_offset +  width, /* split */ false,
                                             /* create */ true, /* immed_pred_block_p */ NULL);
   cur_block->fall_through = fallthrough_block->id;
```

### I9: ARM GenMulLong frees LR before StoreValueWide() (APPLICABLE-MINOR)

- Commit(s): `084f7d43f4` Quick: Fix out of temp regs in ArmMir2Lir::GenMulLong().
- Our files and hunks: `compiler/dex/quick/arm/int_arm.cc:1252`, `compiler/dex/quick/arm/int_arm.cc:1264`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: int_arm.cc:1256-1268. The upstream commit calls this latent 'because ARM_R4_SUSPEND_FLAG is off'. Our arm_lir.h:100 defines ARM_R4_SUSPEND_FLAG, so R4 is reserved and the temp shortage can plausibly be reached. Not reproduced.
- Cost / risk: No cost.

```diff
--- a/compiler/dex/quick/arm/int_arm.cc
+++ b/compiler/dex/quick/arm/int_arm.cc
@@ -1252,11 +1252,6 @@
         FreeTemp(rl_src1.reg.GetLow());
       }
     }
-
-    // Now, restore lr to its non-temp status.
-    FreeTemp(tmp1);
-    Clobber(rs_rARM_LR);
-    UnmarkTemp(rs_rARM_LR);
 
     if (reg_status != 0) {
       // We had manually allocated registers for rl_result.
@@ -1264,8 +1259,15 @@
       rl_result = GetReturnWide(kCoreReg);  // Just using as a template.
       rl_result.reg = RegStorage::MakeRegPair(res_lo, res_hi);
     }
+
+    // Free tmp1 but keep LR as temp for StoreValueWide() if needed.
+    FreeTemp(tmp1);
 
     StoreValueWide(rl_dest, rl_result);
+
+    // Now, restore lr to its non-temp status.
+    Clobber(rs_rARM_LR);
+    UnmarkTemp(rs_rARM_LR);
 }
 
 void ArmMir2Lir::GenArithOpLong(Instruction::Code opcode, RegLocation rl_dest, RegLocation rl_src1,
```

### I10: ARM LIR encoding flags (APPLICABLE-MINOR)

- Commit(s): `335c555278` ARM: Fix LIR flags in encoding map.
- Our files and hunks: `compiler/dex/quick/arm/assemble_arm.cc:114`, `compiler/dex/quick/arm/assemble_arm.cc:179`, `compiler/dex/quick/arm/assemble_arm.cc:690`, `compiler/dex/quick/arm/assemble_arm.cc:828`, `compiler/dex/quick/arm/int_arm.cc:1053`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: assemble_arm.cc:115-121, 180-182, 690-692, 829-839 carry the pre-fix flags; int_arm.cc OpPcRelLoad lacks ScopedMemRefType. Effect is on resource masks used by local optimisation. Impact not reproduced.
- Cost / risk: No cost expected.

```diff
--- a/compiler/dex/quick/arm/assemble_arm.cc
+++ b/compiler/dex/quick/arm/assemble_arm.cc
@@ -114,11 +114,11 @@
                  "add", "!0C, !1C", 2, kFixupNone),
     ENCODING_MAP(kThumbAddPcRel,    0xa000,
                  kFmtBitBlt, 10, 8, kFmtBitBlt, 7, 0, kFmtUnused, -1, -1,
-                 kFmtUnused, -1, -1, IS_TERTIARY_OP | IS_BRANCH | NEEDS_FIXUP,
+                 kFmtUnused, -1, -1, IS_TERTIARY_OP | REG_DEF0 | REG_USE_PC | NEEDS_FIXUP,
                  "add", "!0C, pc, #!1E", 2, kFixupLoad),
     ENCODING_MAP(kThumbAddSpRel,    0xa800,
                  kFmtBitBlt, 10, 8, kFmtSkip, -1, -1, kFmtBitBlt, 7, 0,
-                 kFmtUnused, -1, -1, IS_TERTIARY_OP | REG_DEF_SP | REG_USE_SP,
+                 kFmtUnused, -1, -1, IS_TERTIARY_OP | REG_DEF0 | REG_USE_SP,
                  "add", "!0C, sp, #!2E", 2, kFixupNone),
     ENCODING_MAP(kThumbAddSpI7,      0xb000,
                  kFmtBitBlt, 6, 0, kFmtUnused, -1, -1, kFmtUnused, -1, -1,
@@ -179,7 +179,7 @@
                  "blx", "!0C", 2, kFixupNone),
     ENCODING_MAP(kThumbBx,            0x4700,
                  kFmtBitBlt, 6, 3, kFmtUnused, -1, -1, kFmtUnused, -1, -1,
-                 kFmtUnused, -1, -1, IS_UNARY_OP | IS_BRANCH,
+                 kFmtUnused, -1, -1, IS_UNARY_OP | REG_USE0 | IS_BRANCH,
                  "bx", "!0C", 2, kFixupNone),
     ENCODING_MAP(kThumbCmnRR,        0x42c0,
                  kFmtBitBlt, 2, 0, kFmtBitBlt, 5, 3, kFmtUnused, -1, -1,
@@ -690,7 +690,7 @@
     ENCODING_MAP(kThumb2AdcRRR,  0xeb500000, /* setflags encoding */
                  kFmtBitBlt, 11, 8, kFmtBitBlt, 19, 16, kFmtBitBlt, 3, 0,
                  kFmtShift, -1, -1,
-                 IS_QUAD_OP | REG_DEF0_USE12 | SETS_CCODES,
+                 IS_QUAD_OP | REG_DEF0_USE12 | SETS_CCODES | USES_CCODES,
                  "adcs", "!0C, !1C, !2C!3H", 4, kFixupNone),
     ENCODING_MAP(kThumb2AndRRR,  0xea000000,
                  kFmtBitBlt, 11, 8, kFmtBitBlt, 19, 16, kFmtBitBlt, 3, 0,
@@ -828,15 +828,15 @@
                  "it:!1b", "!0c", 2, kFixupNone),
     ENCODING_MAP(kThumb2Fmstat,  0xeef1fa10,
                  kFmtUnused, -1, -1, kFmtUnused, -1, -1, kFmtUnused, -1, -1,
-                 kFmtUnused, -1, -1, NO_OPERAND | SETS_CCODES,
+                 kFmtUnused, -1, -1, NO_OPERAND | SETS_CCODES | USES_CCODES,
                  "fmstat", "", 4, kFixupNone),
     ENCODING_MAP(kThumb2Vcmpd,        0xeeb40b40,
                  kFmtDfp, 22, 12, kFmtDfp, 5, 0, kFmtUnused, -1, -1,
-                 kFmtUnused, -1, -1, IS_BINARY_OP | REG_USE01,
+                 kFmtUnused, -1, -1, IS_BINARY_OP | REG_USE01 | SETS_CCODES,
                  "vcmp.f64", "!0S, !1S", 4, kFixupNone),
     ENCODING_MAP(kThumb2Vcmps,        0xeeb40a40,
                  kFmtSfp, 22, 12, kFmtSfp, 5, 0, kFmtUnused, -1, -1,
-                 kFmtUnused, -1, -1, IS_BINARY_OP | REG_USE01,
+                 kFmtUnused, -1, -1, IS_BINARY_OP | REG_USE01 | SETS_CCODES,
                  "vcmp.f32", "!0s, !1s", 4, kFixupNone),
     ENCODING_MAP(kThumb2LdrPcRel12,       0xf8df0000,
                  kFmtBitBlt, 15, 12, kFmtBitBlt, 11, 0, kFmtUnused, -1, -1,
--- a/compiler/dex/quick/arm/int_arm.cc
+++ b/compiler/dex/quick/arm/int_arm.cc
@@ -1053,6 +1053,7 @@
 }
 
 LIR* ArmMir2Lir::OpPcRelLoad(RegStorage reg, LIR* target) {
+  ScopedMemRefType mem_ref_type(this, ResourceMask::kLiteral);
   return RawLIR(current_dalvik_offset_, kThumb2LdrPcRel12, reg.GetReg(), 0, 0, 0, 0, target);
 }
 
```

### I11: dex2dex for non-compiled methods (APPLICABLE-MINOR)

- Commit(s): `9c8d961636` Fix dex2dex logic
- Our files and hunks: `compiler/dex/verification_results.cc:50`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: verification_results.cc:50-55 early return. Upstream Caffeinemark interpret-only: 1159 -> 2244 overall. Perf-only.
- Cost / risk: COST NOT MEASURED: a VerifiedMethod is now created for every verified method, so dex2oat time and RAM for those methods go up. Per CLAUDE.md rule 3 and D-012 this must be measured before enabling.

```diff
--- a/compiler/dex/verification_results.cc
+++ b/compiler/dex/verification_results.cc
@@ -50,11 +50,6 @@
   DCHECK(method_verifier != NULL);
   MethodReference ref = method_verifier->GetMethodReference();
   bool compile = IsCandidateForCompilation(ref, method_verifier->GetAccessFlags());
-  // TODO: Check also for virtual/interface invokes when DEX-to-DEX supports devirtualization.
-  if (!compile && !method_verifier->HasCheckCasts()) {
-    return true;
-  }
-
   const VerifiedMethod* verified_method = VerifiedMethod::Create(method_verifier, compile);
   if (verified_method == nullptr) {
     // Do not report an error to the verifier. We'll just punt this later.
```

### I12: ARM easy-multiply uninitialised fields (APPLICABLE-MINOR)

- Commit(s): `f2674eac59` Fixed maybe used uninitialized; `ddf05aa4c4` ART: Fix compiler warning at arm/int_arm.cc:644
- Our files and hunks: `compiler/dex/quick/arm/int_arm.cc:555`, `compiler/dex/quick/arm/int_arm.cc:613`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: int_arm.cc GetEasyMultiplyOp lit==0 branch and GetEasyMultiplyTwoOps tail. Callers only read the fields on the true path, so this is hygiene. It matters if our toolchain warns on it (upstream notes clang treats it as blocking).
- Cost / risk: No cost.

```diff
--- a/compiler/dex/quick/arm/int_arm.cc
+++ b/compiler/dex/quick/arm/int_arm.cc
@@ -555,6 +555,7 @@
     // GenArithOpIntLit will directly generate exception-throwing code, and multiply-by-zero will
     // have been optimized away earlier.
     op->op = kOpInvalid;
+    op->shift = 0;
     return true;
   }
 
@@ -613,6 +614,9 @@
     ops[1].shift = shift;
     return true;
   }
+
+  ops[1].op = kOpInvalid;
+  ops[1].shift = 0;
 
   return false;
 }
```

### I13: InsertCaseLabel in verbose dex2oat (APPLICABLE-MINOR)

- Commit(s): `a78ef44266` ART: Fix InsertCaseLabel to return boundary_lir always
- Our files and hunks: `compiler/dex/quick/codegen_util.cc:840`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: codegen_util.cc:830-846. Only the cu_->verbose branch is affected, so default dex2oat output is unchanged.
- Cost / risk: No cost.

```diff
--- a/compiler/dex/quick/codegen_util.cc
+++ b/compiler/dex/quick/codegen_util.cc
@@ -840,7 +840,6 @@
     DCHECK(!new_label->flags.use_def_invalid);
     new_label->u.m.def_mask = &kEncodeAll;
     InsertLIRAfter(boundary_lir, new_label);
-    res = new_label;
   }
   return res;
 }
```

### I14: GC-map ref bitmap size (APPLICABLE-MINOR)

- Commit(s): `1626b91900` Fix GC map generation edge case
- Our files and hunks: `compiler/dex/verified_method.cc:81`, `compiler/dex/verified_method.cc:113`
- Buggy code in our tree: the `-` lines of the diff below, shown verbatim.
- Verification: Present: verified_method.cc:84-90 and :116. Overflow needs about 65529 or more reference bits in one method. Theoretical in practice.
- Cost / risk: No cost.

```diff
--- a/compiler/dex/verified_method.cc
+++ b/compiler/dex/verified_method.cc
@@ -81,13 +81,15 @@
   size_t num_entries, ref_bitmap_bits, pc_bits;
   ComputeGcMapSizes(method_verifier, &num_entries, &ref_bitmap_bits, &pc_bits);
   // There's a single byte to encode the size of each bitmap.
-  if (ref_bitmap_bits >= (8 /* bits per byte */ * 8192 /* 13-bit size */ )) {
+  const size_t ref_bitmap_bytes = (ref_bitmap_bits + 7) / 8;
+  static constexpr size_t kFormatBits = 3;
+  // We have 16 - kFormatBits available for the ref_bitmap_bytes (b/21888453).
+  if ((ref_bitmap_bytes >> (16u - kFormatBits)) != 0) {
     LOG(WARNING) << "Cannot encode GC map for method with " << ref_bitmap_bits << " registers: "
                  << PrettyMethod(method_verifier->GetMethodReference().dex_method_index,
                                  *method_verifier->GetMethodReference().dex_file);
     return false;
   }
-  size_t ref_bitmap_bytes = (ref_bitmap_bits + 7) / 8;
   // There are 2 bytes to encode the number of entries.
   if (num_entries >= 65536) {
     LOG(WARNING) << "Cannot encode GC map for method with " << num_entries << " entries: "
@@ -113,7 +115,7 @@
   size_t table_size = ((pc_bytes + ref_bitmap_bytes) * num_entries) + 4;
   dex_gc_map_.reserve(table_size);
   // Write table header.
-  dex_gc_map_.push_back(format | ((ref_bitmap_bytes & ~0xFF) >> 5));
+  dex_gc_map_.push_back(format | ((ref_bitmap_bytes & ~0xFF) >> (8 - kFormatBits)));
   dex_gc_map_.push_back(ref_bitmap_bytes & 0xFF);
   dex_gc_map_.push_back(num_entries & 0xFF);
   dex_gc_map_.push_back((num_entries >> 8) & 0xFF);
```

### Not ported (applicable, no minimal diff)

- `1c80becf54` Fix transaction aborting (APPLICABLE-MINOR). The fix adds `Transaction::aborted_` and changes `interpreter_common.cc`, `class_linker.cc`, `runtime.cc`, `transaction.h/.cc` and `compiler_driver.cc`. Our `runtime/transaction.h` has no `aborted_`, so the bug is present. Only relevant to AOT clinit that catches Throwable. Port separately if the boot image is ever shown to need it.
- `21cb657159` also changes a DCHECK_EQ to DCHECK_GE in `mir_optimization.cc` (debug build only). Not needed.

## (c) Open points and follow-ups (read-only triage; nothing was changed in the repo)

- W5 changes the OAT format version (045 -> 046). Existing oat files on a device will be regenerated.
- W6 changes the boot image contents. Rebuild boot.oat and compare with oatdump.
- I11 has a RAM / dex2oat time cost that is not measured. Per CLAUDE.md rule 3 and D-012 it needs an entry in `docs/04-backport-and-app-compat.md` with the cost before it is enabled.
- W5 and W6 may cost perf or boot-image size. Per CLAUDE.md rule 9, record before/after numbers in `docs/OPTIMIZATION-LOG.md`.
- This report does not update `docs/BUILD-LOG.md` or `docs/06-risks-and-decisions.md`. Do that when the patches are actually ported and built.
- Test cases from upstream (smali 800-smali/b_21614284, b_21902684, b_22244733, 472-unreachable-if-regression, 082-inline-execute, mir_graph_test UnnaturalLoops, 435-try) are NOT ported. Port them with the fixes so the regressions stay covered.
- Reproduction for W1, W2, W3, W4, W5, W6, W7, W8 and I9 has not been done. These classes describe presence of the buggy code, not a reproduced failure.

