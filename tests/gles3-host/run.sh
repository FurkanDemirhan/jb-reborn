#!/bin/sh
# host tests of the ES 3 -> ES 2 layer (macOS).  usage: run.sh [GLES3stub dir]
set -e
T=$(cd "$(dirname "$0")" && pwd); R=$(cd "$T/../.." && pwd)
S=${1:-$T/../../aosp-art/frameworks/native/opengl/libs/GLES3stub}
O=$(mktemp -d); trap 'rm -rf "$O"' EXIT
clang++ -std=c++98 -g -fsanitize=address,undefined -fno-sanitize-recover=all -I"$S" "$T/translator_test.cpp" -framework OpenGL -o "$O/t"
"$O/t"
if [ -f "$T/state_test.cpp" ]; then
  clang++ -std=gnu++11 -g -fsanitize=address,undefined -fno-sanitize-recover=all -I"$S" -I"$T/stubs" -I"$R/aosp-art/frameworks/native/opengl/include" "$T/state_test.cpp" -o "$O/s"
  "$O/s"
fi
if [ -f "$T/e2e_test.cpp" ]; then
  G="$R/aosp-art/frameworks/native/opengl/include"
  clang++ -std=gnu++11 -g -Wno-deprecated-declarations -I"$S" -I"$T/stubs" -I"$G" "$T/e2e_test.cpp" "$T/gles3check/gles3check.cpp" -o "$O/e"
  "$O/e"
  echo "-- again, with the extensions"; E2E_EXT=1 "$O/e"
fi
python3 -I "$T/optin_test.py" "$S/../EGL/eglApi.cpp"
