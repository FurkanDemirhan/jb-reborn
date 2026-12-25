#!/usr/bin/env python3
"""arm64 (or arm32) -fsyntax-only of every unit in units.json with NDK clang; collect 64-bit diagnostics.

Run inside an image with an NDK (jbr-spdf-ndk), cwd = the source tree (with out/ mounted):
  syntax.py units.json diags.json [--abi arm64|arm32] [--only REGEX] [--src-root DIR]
AOSP 4.2.2 bionic has no arm64 headers, so NDK's bionic + libc++ replace bionic/libstdc++/stlport: errors of kind
"other" may be header noise. Pointer-size diagnostics are exact.
"""
import collections, concurrent.futures as cf, json, os, re, subprocess, sys

NDK = "/opt/ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/"
WARN = ["int-to-pointer-cast", "pointer-to-int-cast", "int-to-void-pointer-cast", "void-pointer-to-int-cast",
        "shorten-64-to-32", "int-conversion"]
DROP = re.compile(r"^-(W|march|mfloat|mfpu|mthumb|msoft|f(gcse|rerun|rename|no-strict-volatile|reorder|inline-limit|finline)|g$|O|M|D__ARM|DARM|D_FORTIFY)")


def command(u, abi, src_root):
    args, cpp = u["args"], u["src"].endswith((".cpp", ".cc", ".cxx"))
    triple = "aarch64-linux-android21" if abi == "arm64" else "armv7a-linux-androideabi21"
    cmd = [NDK + triple + ("-clang++" if cpp else "-clang"), "-fsyntax-only", "-ferror-limit=0", "-Wno-everything"]
    cmd += ["-W" + w for w in WARN]
    shim = os.environ.get("A64_SHIM", "/work/a64/shim")   # <version> vs external/sqlite/dist/version, char16_t typedefs
    cmd += ["-I" + shim, "-idirafter", "bionic/libc/kernel/common", "-idirafter", "bionic/libc/private"]
    it = iter(args[1:])
    for a in it:
        if a in ("-I", "-isystem", "-include", "-D", "-U"):
            v = next(it)
            if not re.match(r"(bionic/(libc|libstdc|libm|libthread)|external/stlport|prebuilts/ndk/|external/clang/lib/include|out/target/product/\w+/obj/include/clang)", v):
                cmd += [a, v]
        elif a in ("-o", "-MF", "-MT", "-target", "-ccc-gcc-name", "-ccc-host-triple", "-mllvm"):    # clang units: keep our triple
            next(it)
        elif a.startswith(("-ccc-", "-B", "-emit-llvm", "-nostdlibinc", "-gcc-toolchain")):
            continue
        elif a.startswith("-I") or a.startswith("-isystem"):
            if not re.match(r"-(I|isystem)(bionic/(libc|libstdc|libm|libthread)|external/stlport|prebuilts/ndk/|external/clang/lib/include|out/target/product/\w+/obj/include/clang)", a):
                cmd.append(a)
        elif a == "-c" or a == u["src"] or a.endswith(u["src"]):
            continue
        elif a.startswith("-std="):
            cmd.append(a)
        elif not DROP.match(a):
            cmd.append(a)
    if cpp and not any(a.startswith("-std=") for a in cmd):
        cmd.append("-std=gnu++98")
    src = u["src"]
    if src_root and os.path.exists(os.path.join(src_root, src)):
        src = os.path.join(src_root, src)
        cmd += ["-iquote", os.path.dirname(u["src"])]
    return cmd + [src]


KIND = [("ptrcast", r"cast from pointer to smaller|cast to .* from smaller integer|from smaller integer type|to smaller integer type|pointer-to-int|int-to-pointer|int-conversion|incompatible (pointer to integer|integer to pointer)|cannot initialize .*(j?int'|'\w+ \*')"),
        ("trunc", r"implicit conversion loses integer precision"),
        ("arch", r"your platform|your architecture|#error|unknown register|inline asm|invalid .* constraint|unsupported.*(architecture|target)|no member named '.*arm|__ARM")]


def kind(msg):
    return next((k for k, p in KIND if re.search(p, msg)), "other")


def run(u, abi, src_root):
    p = subprocess.run(command(u, abi, src_root), capture_output=True, text=True, errors="replace")
    out = []
    for m in re.finditer(r"^([^\s:]+):(\d+):(\d+): (fatal error|error|warning): (.*)$", p.stderr, re.M):
        f, line, col, sev, msg = m.groups()
        out.append({"file": os.path.normpath(f), "line": int(line), "col": int(col), "sev": sev, "msg": msg, "kind": kind(msg)})
    if p.returncode and not out:
        out.append({"file": u["src"], "line": 0, "col": 0, "sev": "error", "msg": p.stderr[-300:], "kind": "other"})
    return u["module"], u["src"], p.returncode, out


if __name__ == "__main__":
    opt = dict(zip(sys.argv[3::2], sys.argv[4::2]))
    units = [u for u in json.load(open(sys.argv[1]))["cc"] if not u["src"].endswith((".S", ".s"))]
    if "--only" in opt:
        units = [u for u in units if re.search(opt["--only"], u["module"] + " " + u["src"])]
    res = []
    with cf.ThreadPoolExecutor(int(os.environ.get("JOBS", 6))) as ex:
        for i, r in enumerate(ex.map(lambda u: run(u, opt.get("--abi", "arm64"), opt.get("--src-root")), units)):
            res.append(dict(zip(("module", "src", "rc", "diags"), r)))
            if i % 200 == 0:
                print(i, "/", len(units), flush=True)
    json.dump(res, open(sys.argv[2], "w"))
    print(len(res), "units,", sum(r["rc"] == 0 for r in res), "clean")
    seen = {(d["file"], d["line"], d["col"], d["kind"]) for r in res for d in r["diags"]}
    print("unique sites by kind:", dict(collections.Counter(k for *_, k in seen)))
