#!/bin/sh
# apply finished test-writer jobs, build the selftest dex, run it on the phone (default) or --qemu; prints the failing tests
cd "$(dirname "$0")/.." || exit 1
python3 scripts/apply-test-drafts.py || exit 1
if ! tests/selftest/build.sh > /tmp/selftest-build.log 2>&1; then echo "SELFTEST BUILD FAILED"; grep -c "error:" /tmp/selftest-build.log; grep "error:" /tmp/selftest-build.log | sed 's/.*error: //' | sort | uniq -c | sort -rn | head -8; echo "(full log /tmp/selftest-build.log)"; exit 2; fi
tail -2 /tmp/selftest-build.log
python3 scripts/compat-selftest.py ${1:---phone} --tag "$(date +%m%d-%H%M)"
