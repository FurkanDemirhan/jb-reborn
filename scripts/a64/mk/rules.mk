MODULES := $(sort $(MODULES))
objs = $(addprefix $(OUT)/obj/$(1)/,$(addsuffix .o,$($(1).src)))
allobjs = $(call objs,$(1)) $(foreach w,$($(1).whole),$(call allobjs,static/$(w)))
flags = $(addprefix -I,$($(1).inc) $($(1).path)) $(addprefix -isystem ,$(GLOBAL_INC)) $(GLOBAL_CFLAGS) $($(1).cflags)
cxx = $(CXX) -fno-exceptions -fno-rtti -fvisibility-inlines-hidden $(call flags,$(1)) $($(1).cpp)
out = $(OUT)/$(if $(filter static/%,$(1)),lib/$(notdir $(1)).a,$(if $(filter shared/%,$(1)),lib/$(notdir $(1)).so,bin/$(notdir $(1))))
libs = $(foreach l,$($(1).static),$(OUT)/lib/$(l).a)
solibs = $(foreach l,$($(1).shared),$(OUT)/lib/$(l).so)

define compile
$(OUT)/obj/$(1)/%.c.o: $($(1).path)/%.c
	@mkdir -p $$(@D)
	$(CC) -std=gnu99 $(call flags,$(1)) $($(1).conly) -c $$< -o $$@
$(OUT)/obj/$(1)/%.cpp.o: $($(1).path)/%.cpp
	@mkdir -p $$(@D)
	$(call cxx,$(1)) $$(EXTRA) -c $$< -o $$@
$(OUT)/obj/$(1)/%.cc.o: $($(1).path)/%.cc
	@mkdir -p $$(@D)
	$(call cxx,$(1)) $$(EXTRA) -c $$< -o $$@
$(OUT)/obj/$(1)/%.S.o: $($(1).path)/%.S
	@mkdir -p $$(@D)
	$(CC) -D__ASSEMBLY__ $(call flags,$(1)) $($(1).asm) -c $$< -o $$@
endef
$(foreach m,$(MODULES),$(eval $(call compile,$(m))))

define link_static
$(call out,$(1)): $(call allobjs,$(1))
	@mkdir -p $$(@D); rm -f $$@
	$(AR) cqsP $$@ $$^
endef
define link_shared
$(call out,$(1)): $(call allobjs,$(1)) $(call libs,$(1)) $(call solibs,$(1)) $(if $($(1).nocrt),,$(OUT)/lib/crtbegin_so.o $(OUT)/lib/crtend_so.o)
	@mkdir -p $$(@D)
	$(CXX) -nostdlib -Wl,-shared -Wl,-soname,$(notdir $(call out,$(1))) -Wl,--gc-sections $(GLOBAL_LDFLAGS) -L$(OUT)/lib $(if $($(1).undef),,-Wl$(comma)--no-undefined) \
	  $(if $($(1).nocrt),,$(OUT)/lib/crtbegin_so.o) $(call allobjs,$(1)) -Wl,--start-group $(call libs,$(1)) -Wl,--end-group $(call solibs,$(1)) \
	  $($(1).ld) $(LIBATOMIC) $(LIBGCC) $(if $($(1).nocrt),,$(OUT)/lib/crtend_so.o) -o $$@
endef
define link_exe
$(call out,$(1)): $(call allobjs,$(1)) $(call libs,$(1)) $(call solibs,$(1)) $(OUT)/lib/crtbegin_dynamic.o $(OUT)/lib/crtend_android.o
	@mkdir -p $$(@D)
	$(CXX) -nostdlib -Bdynamic -pie -Wl,-dynamic-linker,/system/bin/linker64 -Wl,--gc-sections -Wl,-z,nocopyreloc $(GLOBAL_LDFLAGS) -Wl,-rpath-link=$(OUT)/lib \
	  $(OUT)/lib/crtbegin_dynamic.o $(call allobjs,$(1)) -Wl,--start-group $(call libs,$(1)) -Wl,--end-group $(call solibs,$(1)) \
	  $($(1).ld) $(LIBATOMIC) $(LIBGCC) $(OUT)/lib/crtend_android.o -o $$@
endef
define link_sexe
$(call out,$(1)): $(call allobjs,$(1)) $(call libs,$(1)) $(OUT)/lib/libc.a $(OUT)/lib/crtbegin_static.o $(OUT)/lib/crtend_android.o
	@mkdir -p $$(@D)
	$(CXX) -nostdlib -Bstatic -Wl,--gc-sections $(GLOBAL_LDFLAGS) $($(1).ld) $(OUT)/lib/crtbegin_static.o $(call allobjs,$(1)) \
	  -Wl,--start-group $(call libs,$(1)) $(OUT)/lib/libc.a $(LIBATOMIC) $(LIBGCC) -Wl,--end-group $(OUT)/lib/crtend_android.o -o $$@
endef
comma := ,
$(foreach m,$(filter static/%,$(MODULES)),$(eval $(call link_static,$(m))))
$(foreach m,$(filter shared/%,$(MODULES)),$(eval $(call link_shared,$(m))))
$(foreach m,$(filter exe/%,$(MODULES)),$(eval $(call link_exe,$(m))))
$(foreach m,$(filter sexe/%,$(MODULES)),$(eval $(call link_sexe,$(m))))

# linker64: what bionic/linker/{Android.mk,linker_executable.mk} do (static, no crt, then every symbol gets a __dl_ prefix)
LK := $(addprefix $(OUT)/obj/linker/,debugger.cpp.o dlfcn.cpp.o linker.cpp.o linker_allocator.cpp.o linker_environ.cpp.o linker_libc_support.c.o linker_phdr.cpp.o rt.cpp.o arch/arm64/begin.S.o)
# linker flags after GLOBAL_CFLAGS: -fno-stack-protector must win (the linker cannot read its GOT before it has relocated itself)
LKF := -I$(BC) $(addprefix -isystem ,$(GLOBAL_INC)) $(GLOBAL_CFLAGS) -fno-stack-protector -fvisibility=hidden
$(OUT)/obj/linker/%.cpp.o: bionic/linker/%.cpp
	@mkdir -p $(@D)
	$(CXX) -std=gnu++11 -fno-exceptions -fno-rtti $(LKF) -c $< -o $@
$(OUT)/obj/linker/%.c.o: bionic/linker/%.c
	@mkdir -p $(@D)
	$(CC) -std=gnu99 $(LKF) -c $< -o $@
$(OUT)/obj/linker/%.S.o: bionic/linker/%.S
	@mkdir -p $(@D)
	$(CC) -D__ASSEMBLY__ $(LKF) -c $< -o $@
$(OUT)/bin/linker64: $(LK) $(OUT)/lib/libc_nomalloc.a
	@mkdir -p $(@D)
	$(CXX) -nostdlib -Bstatic -Wl,--gc-sections $(GLOBAL_LDFLAGS) -shared -Wl,-Bsymbolic -Wl,--exclude-libs,ALL $(LK) \
	  -Wl,--start-group $(OUT)/lib/libc_nomalloc.a $(LIBATOMIC) $(LIBGCC) -Wl,--end-group -o $@
	$(TC)objcopy --prefix-symbols=__dl_ $@

# crt objects: bionic/libc/crt.mk
CRTF := $(addprefix -I,$(BC)/include $(BC)/arch-arm64/include $(BC)/kernel/uapi $(BC)/kernel/uapi/asm-arm64) -DPLATFORM_SDK_VERSION=22 -O2 -fPIC
$(OUT)/lib/crtbrand.o: $(BC)/bionic/crtbrand.c
	@mkdir -p $(@D)
	$(CC) $(CRTF) -S -o $(OUT)/lib/crtbrand.s $<
	sed -i -e '/\.note\.ABI-tag/s/progbits/note/' $(OUT)/lib/crtbrand.s
	$(CC) $(CRTF) -c $(OUT)/lib/crtbrand.s -o $@
$(OUT)/lib/crtbegin_so.o: $(BC)/arch-common/bionic/crtbegin_so.c
	@mkdir -p $(@D)
	$(CC) $(CRTF) -c $< -o $@
$(OUT)/lib/crtend_so.o: $(BC)/arch-common/bionic/crtend_so.S
	@mkdir -p $(@D)
	$(CC) $(CRTF) -c $< -o $@
$(OUT)/lib/crtend_android.o: $(BC)/arch-common/bionic/crtend.S
	@mkdir -p $(@D)
	$(CC) $(CRTF) -c $< -o $@
$(OUT)/lib/crtbegin_dynamic.o $(OUT)/lib/crtbegin_static.o: $(BC)/arch-arm64/bionic/crtbegin.c $(OUT)/lib/crtbrand.o
	@mkdir -p $(@D)
	$(CC) $(CRTF) -c $< -o $@.1
	$(TC)ld -r -o $@ $@.1 $(OUT)/lib/crtbrand.o
