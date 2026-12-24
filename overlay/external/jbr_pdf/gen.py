#!/usr/bin/env python3
# jbr [AC183] writes build.ninja for pdfium (no GN): usage: gen.py SRC OUT MODE. SRC = fetch.sh DEST; MODE = arm | host | asan
import glob, os, re, shutil, sys

src, out, mode = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]), sys.argv[3]
here = os.path.dirname(os.path.abspath(__file__))
R = out + '/root'          # pdfium tree with the DEPS linked in where the includes expect them
if not os.path.isdir(R):
    shutil.copytree(src + '/pdfium', R)
    for link, dep in (('build', 'build'), ('third_party/abseil-cpp', 'abseil-cpp'),
                      ('third_party/fast_float/src', 'fast_float'), ('third_party/dragonbox/src', 'dragonbox'),
                      ('third_party/highway/src', 'highway'), ('third_party/freetype/src', 'freetype'),
                      ('third_party/libjpeg_turbo', 'libjpeg_turbo')):
        os.symlink(src + '/deps/' + dep, R + '/' + link)

# files GN only builds with XFA, the Rust codecs, Skia, libyuv, PartitionAlloc or on other systems
SKIP = re.compile(r'(_unittest|_embeddertest|test_support|/test|_test\.|/win/|/win32/|_windows|/apple/|/linux/|/skia/|_skia|'
                  r'rust_|libpng|/bmp/|/gif/|/png/|/tiff/|/brotli/|progressive_decoder|fx_memory_pa|libyuv|libjpeg_jpeg_context|'
                  r'cfx_cttnametable|cfx_memorystream|cfx_codec_memory|codec_memory_sk|cpdf_fontsubsetter|/css/|/fpdfxfa/|code_point_view|_win\.)')

def find(*pats):
    fs = [f for p in pats for f in glob.glob(R + '/' + p, recursive=True)]
    return sorted(f[len(R) + 1:] for f in set(fs) if not SKIP.search(f[len(R):]))

gn = open(R + '/third_party/BUILD.gn').read()
def gn_sources(target):     # the .c/.cc/.cpp files a third_party source_set names
    body = gn[gn.index('source_set("%s")' % target):]
    body = body[:body.index('\n  }\n' if target == 'fx_freetype' else '\n}\n')]
    return [f[2:] if f.startswith('//') else 'third_party/' + f for f in re.findall(r'"([^"]+\.(?:c|cc|cpp))"', body)]

jgn = open(R + '/third_party/libjpeg_turbo/BUILD.gn').read()
def gn_list(name):
    m = re.search(r'^%s = (?:(\w+) \+ )?\[(.*?)\]' % name, jgn, re.M | re.S)
    return (gn_list(m.group(1)) if m.group(1) else []) + re.findall(r'"([^"]+\.c)"', m.group(2))

lib = find('core/**/*.cpp', 'core/**/*.cc', 'core/**/*.c', 'constants/*.cpp', 'fpdfsdk/**/*.cpp', 'third_party/bigint/*.cc')
lib += ['fxjs/cjs_event_context_stub.cpp', 'fxjs/cjs_runtimestub.cpp', 'fxjs/ijs_runtime.cpp']
for t in ('fx_agg', 'fx_lcms2', 'fx_libopenjpeg', 'fx_freetype'):
    lib += gn_sources(t)
lib += ['third_party/highway/src/hwy/%s.cc' % n for n in ('abort', 'aligned_allocator', 'per_target', 'print', 'targets', 'timer')]
lib += [f for d in ('base', 'container', 'crc', 'debugging', 'hash', 'numeric', 'profiling', 'strings', 'synchronization', 'time', 'types')
        for f in find('third_party/abseil-cpp/absl/%s/**/*.cc' % d)
        if not re.search(r'(_test|test_|_benchmark|benchmark_|mock|matchers|print_hash_of|gaussian_distribution_gentables)', f)]

# name -> (source, extra flags); libjpeg-turbo builds some files once per sample size
objs = {}
def add(f, extra='', tag=''):
    objs['obj/' + f + tag + '.o'] = (f, extra)
for f in lib:
    add(f, '-DFT2_BUILD_LIBRARY' if f.startswith('third_party/freetype/') else '')
simd = '-DWITH_SIMD -DNEON_INTRINSICS' if mode == 'arm' else ''
J = 'third_party/libjpeg_turbo/'
for f in gn_list('libjpeg_sources'):
    add(J + f, simd)
for bits, name in ((12, 'libjpeg12_sources'), (16, 'libjpeg16_sources')):
    for f in gn_list(name):
        add(J + f, '-DBITS_IN_JSAMPLE=%d' % bits, '.%d' % bits)
if mode == 'arm':
    for f in re.findall(r'"(simd/arm/[^"]+\.c)"', jgn):
        if 'aarch64' not in f:
            add(J + f, simd + ' -I%s/simd/arm' % (R + '/' + J))

inc = ['', '/third_party/abseil-cpp', '/third_party/freetype/include', '/third_party/freetype/src/include',
       '/third_party/libjpeg_turbo/src', '/third_party/libjpeg_turbo/simd', '/third_party/libopenjpeg',
       '/third_party/highway/src']
flags = ['-Os', '-fPIC', '-ffunction-sections', '-fdata-sections', '-fvisibility=hidden', '-DNDEBUG', '-w',
         '-DUSE_SYSTEM_ZLIB', '-DUSE_SYSTEM_ICUUC', '-DPDF_USE_AGG', '-DPDF_ENABLE_FREETYPE', '-DFPDF_IMPLEMENTATION',
         '-DOPJ_STATIC', '-DMANGLE_JPEG_NAMES', '-DUSE_LIBJPEG_TURBO=1', '-DHWY_STATIC_DEFINE',
         "'-DFT_CONFIG_MODULES_H=\"freetype-custom-config/ftmodule.h\"'",
         "'-DFT_CONFIG_OPTIONS_H=\"freetype-custom-config/ftoption.h\"'"] + ['-I' + R + i for i in inc]
if mode == 'arm':
    ndk = os.environ.get('NDK_TC', '/opt/ndk/toolchains/llvm/prebuilt/linux-x86_64/bin')
    cc, cxx, ar = ndk + '/armv7a-linux-androideabi21-clang', ndk + '/armv7a-linux-androideabi21-clang++', ndk + '/llvm-ar'
    flags += ['-mcpu=cortex-a9', '-mfpu=neon', '-mthumb', '-I/icu/common', '-DU_GNUC_UTF16_STRING=1']
else:
    cc, cxx, ar = 'clang', 'clang++', 'ar'
    if mode == 'asan':
        flags += ['-g1', '-fsanitize=address,fuzzer-no-link']
cflags = ' '.join(flags)
cxxflags = cflags + ' -std=c++20 -fno-exceptions -fno-rtti'

n = ['cc = ' + cc, 'cxx = ' + cxx,
     'rule c\n  command = $cc %s $extra -MMD -MF $out.d -c $in -o $out\n  depfile = $out.d' % cflags,
     'rule cxx\n  command = $cxx %s $extra -MMD -MF $out.d -c $in -o $out\n  depfile = $out.d' % cxxflags,
     'rule ar\n  command = rm -f $out && %s rcsD $out @$out.rsp\n  rspfile = $out.rsp\n  rspfile_content = $in' % ar]
for o, (f, extra) in sorted(objs.items()):
    n.append('build %s: %s %s/%s' % (o, 'c' if f.endswith('.c') else 'cxx', R, f))
    if extra:
        n.append('  extra = ' + extra)
n.append('build libpdfium.a: ar ' + ' '.join(sorted(objs)))

jni = here + '/jni_pdf.cpp'
if mode == 'arm':
    # only JNI_OnLoad is exported; libc++ is linked in; z, icuuc (4.2's ICU, symbols _48) and jnigraphics come from the ROM
    n.append('rule so\n  command = $cxx $in -o $out -shared -static-libstdc++ -Wl,--gc-sections -Wl,--exclude-libs,ALL '
             '-Wl,--version-script=%s/exports.map -Wl,--no-undefined -Wl,--hash-style=sysv -Wl,-z,max-page-size=4096 '
             '-Wl,-soname,libjbr_pdf.so /romlib/libicuuc.so -ljnigraphics -llog -lz -lm -ldl' % here)
    n.append('build jni_pdf.o: cxx %s' % jni)
    n.append('build libjbr_pdf.so: so jni_pdf.o libpdfium.a | %s/exports.map' % here)
    n.append('default libjbr_pdf.so')
else:
    n.append('default libpdfium.a')
open(out + '/build.ninja', 'w').write('\n'.join(n) + '\n')
print(mode, len(objs), 'objects')
