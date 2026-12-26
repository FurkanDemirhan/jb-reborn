#!/usr/bin/env python3
"""Two things the phone's 32-bit bionic has as backports and bionic 5.1 lacks, for apps built with newer NDKs. usage: patch-bionic-a64.py BIONIC
(a copy of ref/android-5.1/bionic): DT_GNU_HASH in the linker (libraries without DT_HASH), __register_atfork, __gnu_strerror_r."""
import sys


def sub(path, old, new):
    p = sys.argv[1] + "/" + path
    s = open(p).read()
    assert s.count(old) == 1, (path, old)
    open(p, "w").write(s.replace(old, new))


sub("linker/linker.h", "  size_t nchain;\n  unsigned* bucket;\n  unsigned* chain;\n",
    "  size_t nchain;\n  unsigned* bucket;\n  unsigned* chain;\n"
    "  uint32_t gnu_nbucket, gnu_symndx, gnu_maskwords, gnu_shift2;   // a64: DT_GNU_HASH (soinfo is zeroed at construction)\n"
    "  const ElfW(Addr)* gnu_bloom;\n  const uint32_t* gnu_bucket;\n  const uint32_t* gnu_chain;\n")

sub("linker/linker.cpp", "  ElfW(Sym)* symtab = si->symtab;\n\n  TRACE_TYPE(LOOKUP, \"SEARCH %s in %s@%p %x %zd\",\n",
    r'''  ElfW(Sym)* symtab = si->symtab;

  if (si->nbucket == 0) {   // a64: DT_GNU_HASH only
    if (si->gnu_nbucket == 0) return nullptr;
    uint32_t h = 5381;
    for (const uint8_t* c = reinterpret_cast<const uint8_t*>(name); *c != 0; ++c) h = h * 33 + *c;
    const uint32_t bits = sizeof(ElfW(Addr)) * 8;
    ElfW(Addr) word = si->gnu_bloom[(h / bits) % si->gnu_maskwords];
    ElfW(Addr) mask = (static_cast<ElfW(Addr)>(1) << (h % bits)) | (static_cast<ElfW(Addr)>(1) << ((h >> si->gnu_shift2) % bits));
    if ((word & mask) != mask) return nullptr;
    uint32_t n = si->gnu_bucket[h % si->gnu_nbucket];
    if (n < si->gnu_symndx) return nullptr;
    for (;; ++n) {
      uint32_t ch = si->gnu_chain[n - si->gnu_symndx];
      ElfW(Sym)* s = symtab + n;
      if (((ch ^ h) >> 1) == 0 && s->st_shndx != SHN_UNDEF && strcmp(si->get_string(s->st_name), name) == 0 &&
          (ELF_ST_BIND(s->st_info) == STB_GLOBAL || ELF_ST_BIND(s->st_info) == STB_WEAK)) {
        return s;
      }
      if (ch & 1) return nullptr;
    }
  }

  TRACE_TYPE(LOOKUP, "SEARCH %s in %s@%p %x %zd",
''')

sub("linker/linker.cpp", "      case DT_HASH:\n",
    '''      case 0x6ffffef5: {   // a64: DT_GNU_HASH
        const uint32_t* h = reinterpret_cast<const uint32_t*>(load_bias + d->d_un.d_ptr);
        gnu_nbucket = h[0]; gnu_symndx = h[1]; gnu_maskwords = h[2]; gnu_shift2 = h[3];
        gnu_bloom = reinterpret_cast<const ElfW(Addr)*>(h + 4);
        gnu_bucket = reinterpret_cast<const uint32_t*>(gnu_bloom + gnu_maskwords);
        gnu_chain = gnu_bucket + gnu_nbucket;
        break;
      }

      case DT_HASH:
''')

sub("linker/linker.cpp", '  if (nbucket == 0) {\n    DL_ERR("empty/missing DT_HASH',
    '''  if (nbucket == 0 && gnu_nbucket != 0) {   // a64: dladdr walks nchain symbols: count them from the last chain
    uint32_t last = 0;
    for (uint32_t i = 0; i < gnu_nbucket; ++i) if (gnu_bucket[i] > last) last = gnu_bucket[i];
    if (last >= gnu_symndx) {
      while ((gnu_chain[last - gnu_symndx] & 1) == 0) ++last;
      nchain = last + 1;
    } else {
      nchain = gnu_symndx;
    }
  }
  if (nbucket == 0 && gnu_nbucket == 0) {
    DL_ERR("empty/missing DT_HASH''')

p = sys.argv[1] + "/libc/bionic/pthread_atfork.cpp"
open(p, "a").write('''
// a64: what the crtbegin of Android 6+ NDKs calls; there is no dlclose()-time unregistration here (the phone's bionic does the same)
extern "C" int __register_atfork(void (*prepare)(void), void (*parent)(void), void (*child)(void), void*) {
  return pthread_atfork(prepare, parent, child);
}

// a64: glibc's strerror_r, API 23 (libc++ of newer NDKs calls it)
#include <string.h>
extern "C" char* __gnu_strerror_r(int error, char* buf, size_t n) {
  strerror_r(error, buf, n);
  return buf;
}
''')

# mainline kernels have no /dev/log: libc's and the linker's fatal messages go to jbrlogd (cutils/jbr_logsock.h), or are lost
sub("libc/bionic/libc_logging.cpp", """  if (main_log_fd == -1) {
    if (errno == ENOTDIR) {""", """  if (main_log_fd == -1 && errno == ENOENT) {
    int s = socket(PF_UNIX, SOCK_DGRAM | SOCK_CLOEXEC, 0);
    sockaddr_un u;
    memset(&u, 0, sizeof(u));
    u.sun_family = AF_UNIX;
    strlcpy(u.sun_path, "/dev/socket/logdw", sizeof(u.sun_path));
    if (s != -1 && connect(s, reinterpret_cast<sockaddr*>(&u), sizeof(u)) == 0) {
      struct __attribute__((packed)) { uint8_t id; uint16_t tid; uint32_t sec, nsec; } h;
      timespec ts;
      clock_gettime(CLOCK_REALTIME, &ts);
      h.id = 0; h.tid = gettid(); h.sec = ts.tv_sec; h.nsec = ts.tv_nsec;
      iovec vec[4] = { { &h, sizeof(h) }, { &priority, 1 }, { const_cast<char*>(tag), strlen(tag) + 1 },
                       { const_cast<char*>(msg), strlen(msg) + 1 } };
      int result = TEMP_FAILURE_RETRY(writev(s, vec, 4));
      close(s);
      return result;
    }
    if (s != -1) close(s);
    errno = ENOENT;
  }
  if (main_log_fd == -1) {
    if (errno == ENOTDIR) {""")

# Linux 5.8+ marks the vDSO with processor tags (DT_AARCH64_BTI_PLT): the warning went to stderr of every program
sub("linker/linker.cpp", "        if (!relocating_linker) {\n          DL_WARN(\"%s: unused DT entry:",
    "        if (!relocating_linker && d->d_tag < DT_LOPROC) {\n          DL_WARN(\"%s: unused DT entry:")
