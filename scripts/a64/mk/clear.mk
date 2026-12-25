$(foreach v,$(filter-out LOCAL_PATH,$(filter LOCAL_%,$(.VARIABLES))),$(eval $(v):=))
LOCAL_SYSTEM_SHARED_LIBRARIES := none
