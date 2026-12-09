set -e
cd /work/scripts/spike
echo "== versions"
for c in gcc-4.6 gcc-4.7 gcc-4.8; do echo -n "$c: "; $c --version | head -1; done
make --version | head -1; python2.7 --version 2>&1; java -version 2>&1 | head -1
echo "== S0.6 compile+run (gcc-4.6 -O2 -m64)"
gcc-4.6 -std=gnu99 -O2 -m64 bench.c -o /tmp/bench && file /tmp/bench | cut -c1-80
( time /tmp/bench ) 2>&1 | egrep "^[0-9]|real"
echo "== S0.5 javac under Rosetta"
javac Hello.java -d /tmp && java -cp /tmp Hello
echo "== S0.4 small-file IO"
python2.7 io.py /work/scripts/spike/iotmp 20000     # virtiofs bind mount (APFS)
python2.7 io.py /tmp/iotmp 20000                     # container fs (ext4 in VM, ~ named volume)
rm -rf /work/scripts/spike/iotmp
