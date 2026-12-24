# compiles jbrProcessChosen() out of eglApi.cpp with a fake property store and process name, and runs cases through it
import subprocess, sys, tempfile, os
src = open(sys.argv[1], encoding='latin-1').read()
fn = src[src.index('static bool jbrProcessChosen()'):src.index('static bool jbrGles3Enabled()')]
fn = fn.replace('open("/proc/self/cmdline", O_RDONLY)', 'open(getenv("CMDLINE"), O_RDONLY)')
prog = '''#include <fcntl.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#define PROPERTY_KEY_MAX 32
#define PROPERTY_VALUE_MAX 92
static int property_get(const char* k, char* v, const char* d) { const char* n = strrchr(k, '.'); const char* e = getenv(n + 1);
    if (strncmp(k, "persist.sys.jbr.gles3.apps", 26) || strlen(k) > 31) exit(2); strcpy(v, e ? e : d); return 0; }
''' + fn + 'int main() { return jbrProcessChosen() ? 0 : 1; }\n'
d = tempfile.mkdtemp()
open(d + '/o.cpp', 'w').write(prog)
subprocess.check_call(['clang++', '-std=c++98', '-fsanitize=address,undefined', d + '/o.cpp', '-o', d + '/o'])
cases = [  # process, properties, chosen
    ('com.a.b', {}, False), ('com.a.b', {'apps0': 'com.a.b'}, True), ('com.a.b', {'apps0': 'com.a'}, False),
    ('com.a', {'apps0': 'com.a.b'}, False), ('com.a.b:render', {'apps0': 'com.a.b'}, True), ('com.a.b:render', {'apps0': 'com.a.b:render'}, True),
    ('com.a.b', {'apps0': 'com.a.b:render'}, False), ('com.a.b', {'apps9': 'x,y, com.a.b'}, True), ('com.a.b', {'apps3': '*'}, True),
    ('com.a.b', {'apps0': ',, ,'}, False), ('com.a.b', {'apps10': 'com.a.b'}, False), ('', {'apps0': 'com.a.b'}, False)]
bad = 0
for name, props, want in cases:
    open(d + '/cmd', 'wb').write(name.encode() + b'\0--extra\0')
    env = dict(os.environ, CMDLINE=d + '/cmd', **props)
    if (subprocess.call([d + '/o'], env=env) == 0) != want:
        bad += 1; print('FAIL', repr(name), props)
print('opt-in: %d cases, %d failed' % (len(cases), bad))
sys.exit(bad != 0)
