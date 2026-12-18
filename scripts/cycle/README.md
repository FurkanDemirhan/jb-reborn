# scripts/cycle: the build -> flash -> test loop (was /tmp scripts, lost in a reboot on 2026-12-17)
All take the image number NN (r98 -> `98`). Run from anywhere; they `cd` to the repo. Logs go to /tmp.
- `chain.sh NN`    host ART build -> target ART -> device image `artifacts/device-art-rNN2/system.img`. Writes `/tmp/rNN.done` or `/tmp/rNN.bad`. ~12 min. Never flash when `artifacts/logs/art-device-build.log` has `error:`.
- `flash.sh IMG`   phone: recovery v2 `jbr-flash-system`, waits for boot, ends with `flashed-and-booted`. One adb device only (stop the emulator first).
- `selftest.sh NN` waits for the flash and for dex2oat to be idle, runs the phone selftest, prints the totals (also to /tmp/stNN.done).
- `qemu-corpus.sh NN` QEMU app corpus (~70 min): `corpus/run-artNN.json`, `/tmp/cNN.done` or `/tmp/qNN.bad`.
- `corpus-compare.py NN [BASE]` clean count and regressions against a baseline run (default 93).
- `qemu-checks.sh NN` after the QEMU corpus: rebuilds the selftest jar and runs the selftest in QEMU (no phone needed). The app corpus itself already always runs in QEMU (qemu-corpus.sh); the phone is only for flash, the phone selftest and api-diff (those use adb, QEMU is driven over its serial console).
- `full.sh NN`     everything in order: chain, flash, selftest, api-diff (ours), signature check, QEMU corpus, compare. Needs `artifacts/apidiff/ref.tsv` (from the emulator: `scripts/api-diff.py run ref --serial emulator-5584`).
- `require-s3.sh` guard sourced by flash.sh, selftest.sh and full.sh: refuses unless exactly one adb device is attached and it is the GT-I8200 (the owner also plugs other phones in). `SKIP_BUILD=1 full.sh NN` skips the image build.
Colima must run first (`colima start --vm-type vz --vz-rosetta --mount-type virtiofs --cpu 9 --memory 20 --disk 200 --mount /Volumes/Android-Source:w`).
