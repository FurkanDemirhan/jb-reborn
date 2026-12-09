// jbr [ART R5a]: does the private libc++ (iostream/locale) work on the phone at all? ART's LogMessage uses std::ostringstream.
#include <mutex>
#include <locale>
#include <sstream>
#include <string>
#include <locale>
#include <stdio.h>
#include <unistd.h>
extern "C" void __cxa_end_cleanup() { __builtin_trap(); }
#define P(...) do { printf(__VA_ARGS__); fflush(stdout); } while (0)
int main() {
    P("main\n");
    P("ids at main start: ctype<char> id=%d flag=%lu collate<char> id=%d numpunct id=%d next=%d\n", (int)std::ctype<char>::id.__id_, (unsigned long)std::ctype<char>::id.__flag_.__state_, (int)std::collate<char>::id.__id_, (int)std::numpunct<char>::id.__id_, (int)std::locale::id::__next_id);
    { static std::once_flag f; int n = 0; std::call_once(f, [&]{ n++; }); P("call_once n=%d state=%lu\n", n, (unsigned long)f.__state_); }
    P("ctype id: __id_=%d flag=%lu\n", (int)std::ctype<char>::id.__id_, (unsigned long)std::ctype<char>::id.__flag_.__state_);
    long g = std::ctype<char>::id.__get(); P("id.__get()=%ld __id_=%d\n", g, (int)std::ctype<char>::id.__id_);
    std::locale c = std::locale::classic();
    P("classic ok name=%s\n", c.name().c_str());
    P("has ctype=%d collate=%d numpunct=%d\n", (int)std::has_facet<std::ctype<char> >(c), (int)std::has_facet<std::collate<char> >(c), (int)std::has_facet<std::numpunct<char> >(c));
    const std::ctype<char>& ct = std::use_facet<std::ctype<char> >(c);
    P("ctype facet %p\n", (const void*)&ct);
    P("widen %d\n", (int)ct.widen(' '));
    std::ostringstream s;
    P("ctor ok rdbuf=%p flags=%x\n", (void*)s.rdbuf(), (unsigned)s.flags());
    P("fill=%d\n", (int)s.fill());
    s << "file.cc" << ":" << 42 << " " << 3.5 << " " << std::string("str");
    P("ostringstream: %s\n", s.str().c_str());
    return 0;
}
