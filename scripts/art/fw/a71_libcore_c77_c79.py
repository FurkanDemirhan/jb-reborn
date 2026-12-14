#!/usr/bin/env python3
"""A71 (aosp-art/libcore only): SSLParameters get/setAlgorithmConstraints (API 24, stored not enforced) + java.security.AlgorithmConstraints/CryptoPrimitive copied from ref/android-10.
GregorianCalendar WEEK_OF_MONTH honours getMinimalDaysInFirstWeek (C78) is also applied to aosp-4.2.2/libcore (committed there). Idempotent."""
import os, shutil
R = "/Volumes/Android-Source"; T = os.environ.get("JBR_ART", R + "/aosp-art")
for f in ("AlgorithmConstraints.java", "CryptoPrimitive.java"):
    shutil.copyfile(R + "/ref/android-10/libcore/ojluni/src/main/java/java/security/" + f, T + "/libcore/luni/src/main/java/java/security/" + f)
p = T + "/libcore/luni/src/main/java/javax/net/ssl/SSLParameters.java"; s = open(p).read()
if "getAlgorithmConstraints" in s: print("already")
else:
    s = s.replace("    private String endpointIdentificationAlgorithm;", "    private String endpointIdentificationAlgorithm;\n    private java.security.AlgorithmConstraints algorithmConstraints;   // jbr [C79]", 1)
    i = s.rstrip().rfind("}")
    open(p, "w").write(s[:i] + "\n    public java.security.AlgorithmConstraints getAlgorithmConstraints() { return algorithmConstraints; }\n\n    public void setAlgorithmConstraints(java.security.AlgorithmConstraints constraints) { this.algorithmConstraints = constraints; }\n}\n"); print("patched")
