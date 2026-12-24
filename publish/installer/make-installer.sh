#!/bin/sh
# usage: make-installer.sh SYSTEM_IMG SAMSUNG_LIST BOOT_IMG OUT_ZIP
#   SYSTEM_IMG  blanked image: node ../injector/make-free-image.mjs image system.img free.img CODE_*.tar.md5
#   SAMSUNG_LIST  ../injector/samsung-files.txt ("sha1 size path")
#   BOOT_IMG    the boot.img that matches the system image (same kernel as its modules)
# Refuses to build if a listed file is missing, has another size, or still has its Samsung content.
set -e
[ $# = 4 ] || { sed -n 2,6p "$0"; exit 2; }
H=$(cd "$(dirname "$0")" && pwd)
R=$(cd "$H/../.." && pwd)
TOOLS=${TOOLS:-$R/artifacts/recovery/v3-tools}
[ -f "$TOOLS/busybox" ] && [ -f "$TOOLS/simg2img" ] || { echo "no tools in $TOOLS: run scripts/recovery/build-jbr-recovery-v3.sh"; exit 1; }
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT

# the image must be blank where the list says so; the sha1 of the blanked files let the installer ignore them on a second run
node - "$H/../injector/core.js" "$1" "$2" "$W/blank-sha1.txt" <<'JS'
const fs = require('fs'), [core, image, listFile, out] = process.argv.slice(2);
const { systemImage, openExt4, sha1, parseList } = new Function(fs.readFileSync(core, 'utf8') + '; return { systemImage, openExt4, sha1, parseList };')();
(async () => {
  const fs4 = await openExt4(await systemImage(await fs.openAsBlob(image))), blank = new Set(), list = parseList(fs.readFileSync(listFile, 'utf8'));
  if (!list.length) throw new Error('empty list');
  for (const f of list) {
    const i = await fs4.find(f.path.replace(/^system\//, ''));
    if (!i || i.size !== f.size) throw new Error('missing or wrong size in the image: ' + f.path);
    const s = await sha1(await fs4.read(i));
    if (s === f.sha1) throw new Error('NOT BLANKED, do not publish: ' + f.path);
    blank.add(s);
  }
  fs.writeFileSync(out, [...blank].join('\n') + '\n');
  console.log(list.length + ' listed files are blank in the image');
})().catch(e => { console.error(String(e.message || e)); process.exit(1); });
JS

python3 -I - "$H" "$TOOLS" "$1" "$2" "$3" "$4" "$W/blank-sha1.txt" <<'PY'
import hashlib, os, struct, sys, zipfile
here, tools, system, lst, boot, out, blank = sys.argv[1:]
def sha1(p):
    h = hashlib.sha1()
    with open(p, 'rb') as f:
        for b in iter(lambda: f.read(1 << 20), b''):
            h.update(b)
    return h.hexdigest()
with open(system, 'rb') as f:
    head = f.read(28)
size = os.path.getsize(system)
if head[:4] == b'\x3a\xff\x26\xed':
    blk, blocks = struct.unpack('<II', head[12:20])
    size = blk * blocks
with open(boot, 'rb') as f:
    magic = f.read(8)
n = os.path.getsize(boot)
if magic != b'ANDROID!' or n % 2048 or n > 16777216:
    sys.exit('BOOT_IMG is not a boot image that fits the KERNEL partition')
manifest = 'system_sha1=%s\nsystem_bytes=%d\nboot_sha1=%s\nboot_bytes=%d\n' % (sha1(system), size, sha1(boot), n)
with zipfile.ZipFile(out + '.part', 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as z:
    z.write(os.path.join(here, 'update-binary'), 'META-INF/com/google/android/update-binary')
    z.writestr('META-INF/com/google/android/updater-script', '# the work is done by update-binary (a shell script)\n')
    z.write(os.path.join(tools, 'busybox'), 'tools/busybox')
    z.write(os.path.join(tools, 'simg2img'), 'tools/simg2img')
    z.write(os.path.join(here, 'LICENSES.txt'), 'LICENSES.txt')
    z.write(lst, 'samsung-files.txt')
    z.write(blank, 'blank-sha1.txt')
    z.writestr('manifest.txt', manifest)
    z.write(boot, 'boot.img')
    z.write(system, 'system.img')
os.replace(out + '.part', out)
print('%s: %d bytes' % (out, os.path.getsize(out)))
PY
