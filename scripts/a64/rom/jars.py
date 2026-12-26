#!/usr/bin/env python3
"""Boot class path jars with the converted classes (runs in jbr-builder: /w repo, /o jbr-out-art, both read-only).
usage: jars.py WORK OUTDIR
A jar is rebuilt when a source of its module was converted: the build's classes.jar with our compiled classes (cls-after.jar) on top,
dexed into a copy of the device jar (resources stay). framework.jar gets a shortened preloaded-classes."""
import glob, json, os, re, shutil, subprocess, sys, tempfile, zipfile

work, out = sys.argv[1:]
P = "/o/target/product/qemu_arm/system/framework/"
I = "/o/target/common/obj/JAVA_LIBRARIES/%s_intermediates/classes.jar"
# parts this image leaves out: their classes must not be initialised by zygote's preload (missing natives are an Error there)
DROP = re.compile(r"^(android\.(webkit|renderscript|media|filterfw|drm|mtp|speech\.srec)\.|.*[Ww]eb[Vv]iew|android\.hardware\.Camera)")

ours = zipfile.ZipFile(work + "/cls-after.jar")
mods = {m.split("/")[-1]: f for m, f in json.load(open(work + "/units-boot.json"))["java"].items() if m.startswith("JAVA_LIBRARIES/")}
mods["jbr-legacy-net"] = [os.path.join(d, n)[len("/w/aosp-art/"):]
                          for d, _, names in os.walk("/w/aosp-art/libcore/jbr-legacy-net/src/main/java") for n in names if n.endswith(".java")]


def changed(f):
    a, b = "/w/aosp-art/" + f, work + "/copy/" + f
    return not f.startswith("out/") and os.path.exists(b) and open(a, "rb").read() != open(b, "rb").read()


def outer(n):
    return n[:-len(".class")].split("$")[0]


os.makedirs(out, exist_ok=True)
for jar in sorted(glob.glob(out + "/*.jar")):
    os.remove(jar)
for mod, files in sorted(mods.items()):
    if not os.path.exists(P + mod + ".jar") or not (any(map(changed, files)) or mod == "framework"):
        continue
    t = tempfile.mkdtemp()
    # framework.jar holds less than its classes.jar: the build moves some classes to framework-compat.jar (jbrsplit)
    z = zipfile.ZipFile(os.path.dirname(I % mod) + "/jbrsplit/fw.jar" if mod == "framework" else I % mod)
    orig = {n: z.read(n) for n in z.namelist() if n.endswith(".class")}
    mine = {outer(n) for n in orig}
    new = {n: ours.read(n) for n in ours.namelist() if n.endswith(".class") and outer(n) in mine}
    if mod == "framework":
        moved = set(zipfile.ZipFile(I % mod).namelist()) - set(orig)
        new = {n: d for n, d in new.items() if n not in moved}
    have = {outer(n) for n in new}
    with zipfile.ZipFile(t + "/in.jar", "w") as z:
        for n, d in sorted(list(new.items()) + [x for x in orig.items() if outer(x[0]) not in have]):
            z.writestr(n, d)
    subprocess.check_call(["/o/host/linux-x86/bin/dx", "-JXmx3g", "--dex", "--core-library", "--output=" + t + "/classes.dex", t + "/in.jar"])
    src = zipfile.ZipFile(P + mod + ".jar")
    with zipfile.ZipFile(out + "/" + mod + ".jar", "w") as z:
        for n in src.namelist():
            if n == "classes.dex":
                continue
            d = src.read(n)
            if n == "preloaded-classes":
                d = b"".join(l for l in d.splitlines(True) if not DROP.match(l.decode()))
            z.writestr(n, d)
        z.write(t + "/classes.dex", "classes.dex")
    shutil.rmtree(t)
    print(mod, "classes", len(new), "converted build,", len(orig), "original")

# framework-compat.jar = the classes the build moved out of framework.jar (they need the converted form too), plus the interfaces with
# default methods merged in by D8, as frameworks/base/Android.mk does it
F = "/w/aosp-art/frameworks/base/"
full = zipfile.ZipFile(I % "framework")
moved = set(full.namelist()) - set(zipfile.ZipFile(os.path.dirname(I % "framework") + "/jbrsplit/fw.jar").namelist())
moved -= {"android/animation/Animator$AnimatorListener.class", "android/content/ServiceConnection.class"}   # in fw-ifaces.dex
have = set(ours.namelist())
t = tempfile.mkdtemp()
with zipfile.ZipFile(t + "/in.jar", "w") as z:
    for n in sorted(n for n in moved if n.endswith(".class")):
        z.writestr(n, (ours if n in have else full).read(n))
subprocess.check_call(["/o/host/linux-x86/bin/dx", "-JXmx3g", "--dex", "--core-library", "--output=" + t + "/compat.dex", t + "/in.jar"])
subprocess.check_call(["/opt/j1/jdk17-x64/bin/java", "-cp", "/opt/j1/r8.jar", "com.android.tools.r8.D8", "--min-api", "24",
                       "--output", t, t + "/compat.dex", F + "jbr-java8/fw-ifaces.dex"])
with zipfile.ZipFile(out + "/framework-compat.jar", "w") as z:
    z.write(t + "/classes.dex", "classes.dex")
shutil.rmtree(t)
print("framework-compat rebuilt")
