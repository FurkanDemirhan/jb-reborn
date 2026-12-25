_kind := $(if $(filter true,$(LOCAL_FORCE_STATIC_EXECUTABLE)),sexe,exe)
include $(MK)/module.mk
