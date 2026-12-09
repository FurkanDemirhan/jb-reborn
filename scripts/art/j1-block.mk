# jbr [J1]: the Java 8 library (function/stream/Optional/time + the Collection/List/Map/Iterable/Iterator/Comparator interfaces with default
# methods; tools/j1/build.sh -> jbr-java8/java8.jar, dex 037) is MERGED INTO core's dex with D8, replacing the Java 7 versions of the
# overlapping classes (jbr-java8/overlap.list).  It must live in core.jar itself: as a separate boot jar it cannot be optimized (the first
# entry needs java.lang.Object) and later jars would run against odex files optimized with the old interfaces.  D8 needs a JDK 17 that
# scripts/dsh mounts at /opt/j1 (tools/j1/jdk17-x64, tools/j1/r8.jar).
jbr_core_int := $(call intermediates-dir-for,JAVA_LIBRARIES,core,,COMMON)
jbr_j1_dir := $(LOCAL_PATH)/jbr-java8
$(jbr_core_int)/noproguard.classes-with-local.dex: $(jbr_j1_dir)/java8.jar $(jbr_j1_dir)/overlap.list
$(jbr_core_int)/noproguard.classes-with-local.dex: $(jbr_core_int)/noproguard.classes.jar $(DX)
	@echo "target Dex (core + Java 8 library, D8 merge): core"
	@mkdir -p $(dir $@)
	$(hide) rm -rf $(dir $@)jbrmerge && mkdir -p $(dir $@)jbrmerge
	$(hide) cp $< $(dir $@)jbrmerge/core.jar
	$(hide) cd $(dir $@)jbrmerge && zip -q -d core.jar -@ < $(abspath $(jbr_j1_dir)/overlap.list); true
	$(hide) $(DX) -JXms16M -JXmx2048M --dex --core-library --output=$(abspath $(dir $@))/jbrmerge/core.dex $(abspath $(dir $@))/jbrmerge/core.jar
	$(hide) cd $(dir $@)jbrmerge && unzip -q -o $(abspath $(jbr_j1_dir)/java8.jar) classes.dex -d j8
	$(hide) /opt/j1/jdk17-x64/bin/java -cp /opt/j1/r8.jar com.android.tools.r8.D8 --min-api 24 --output $(abspath $(dir $@))/jbrmerge/merged.zip $(abspath $(dir $@))/jbrmerge/core.dex $(abspath $(dir $@))/jbrmerge/j8/classes.dex
	$(hide) cd $(dir $@)jbrmerge && unzip -q -o merged.zip classes.dex && cp classes.dex $(abspath $@)



