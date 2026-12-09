#!/bin/sh
# jbr [ART R5a]: 5.1 <__config> hard-disables constexpr for GNU compilers, so `locale::id::id()` and `once_flag::once_flag()` are DYNAMIC initializers.
# locale.cpp's `ctype<char>::id` etc. then got re-zeroed AFTER iostream.cpp's static init had already built the classic locale with them -> empty classic
# locale, use_facet() garbage, every std::ostringstream (ART LogMessage) crashed on the phone. Only these two constructors need constexpr (bitset etc. do
# not compile with it under gcc 4.9), so patched copies of <__locale>/<mutex> are put FIRST on the include path of libc++'s own sources.
S=/w/ref/android-5.1/external/libcxx/include; O=/tmp/artbuild/libcxx-fix
mkdir -p $O
sed 's/_LIBCPP_INLINE_VISIBILITY _LIBCPP_CONSTEXPR id() :__id_(0) {}/_LIBCPP_INLINE_VISIBILITY constexpr id() :__id_(0) {}/' $S/__locale > $O/__locale
python3 - <<'PY'
import re
s=open("/w/ref/android-5.1/external/libcxx/include/mutex").read()
n=s.replace("    _LIBCPP_CONSTEXPR\n        once_flag() _NOEXCEPT : __state_(0) {}","    constexpr\n        once_flag() _NOEXCEPT : __state_(0) {}")
assert n!=s
open("/tmp/artbuild/libcxx-fix/mutex","w").write(n)
PY
grep -c "constexpr id()" $O/__locale
