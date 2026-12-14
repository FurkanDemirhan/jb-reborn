#!/bin/bash
# bisect over first letters: bisect-letters.sh "a b c ..."  -> trial result for that include set
cd "$(dirname "$0")/../.."; printf '%s\n' $1 > artifacts/aot/inc.txt; echo -n "[$1] -> "; scripts/perf/aot-trial.sh artifacts/aot/inc.txt - balanced
