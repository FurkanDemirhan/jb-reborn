// Makes the images that may be published: every Samsung file in system.img keeps its name, size and mode, its content becomes zeros.
//   node make-free-image.mjs list  CODE_*.tar.md5                    -> samsung-files.txt (sha1 size path, from the official firmware)
//   node make-free-image.mjs image SYSTEM_IMG OUT_IMG [CODE_*.tar.md5]  -> blanked image; with the firmware: also looks for Samsung files that are not on the list
//   node make-free-image.mjs page  OUT_HTML                          -> the app (core.js and the list inside one page)
//   node make-free-image.mjs test  CODE_*.tar.md5 FREE_IMG SYSTEM_IMG   -> fills the free image and compares it with the original, byte by byte
import fs, { openAsBlob } from 'fs';
import { dirname } from 'path';
import { fileURLToPath } from 'url';
const here = dirname(fileURLToPath(import.meta.url)), core = fs.readFileSync(here + '/core.js', 'utf8');
const { systemImage, openExt4, sha1, parseList, inject } = new Function(core + '; return { systemImage, openExt4, sha1, parseList, inject };')();
const open = async f => openExt4(await systemImage(await openAsBlob(f)));
const LIST = here + '/samsung-files.txt', list = () => parseList(fs.readFileSync(LIST, 'utf8')), rel = p => p.replace(/^system\//, '');
// Same bytes as the official firmware, but open source or plain Android settings: checked by hand on 2026-12-23
const FREE = /^(bin\/(am|bmgr|bu|content|ime|input|monkey|pm|requestsync|settings|svc|uiautomator)|etc\/(audio_policy\.conf|dbus\.conf|dhcpcd\/.*|gps\.conf|hosts|init\.goldfish\.sh|media_codecs\.xml|media_profiles\.xml|mkshrc|permissions\/.*|system_fonts\.xml|wifi\/wpa_supplicant\.conf)|fonts\/.*|lib\/(crt.*\.o|egl\/egl\.cfg|libclcore.*\.bc)|media\/audio\/ui\/.*|tts\/lang_pico\/.*|usr\/.*)$/;
const [mode, ...a] = process.argv.slice(2);
if (mode === 'list') {
  const fw = await open(a[0]), out = [];
  for (const p of fs.readFileSync(here + '/../proprietary-files.txt', 'utf8').split('\n').filter(l => l && l[0] !== '#')) {
    const i = await fw.find(rel(p));
    if (!i) throw new Error('not in the official firmware: ' + p);
    if (i.size) out.push(await sha1(await fw.read(i)) + ' ' + i.size + ' ' + p);
  }
  fs.writeFileSync(LIST, out.join('\n') + '\n');
  console.log(out.length + ' files');
} else if (mode === 'image') {
  const img = await systemImage(await openAsBlob(a[0])), fs4 = await openExt4(img), names = new Set(), at = [];
  for (const f of list()) {
    const i = await fs4.find(rel(f.path));
    if (!i || i.size !== f.size || await sha1(await fs4.read(i)) !== f.sha1) throw new Error('differs from the official firmware: ' + f.path);
    names.add(rel(f.path));
    for (const s of await fs4.spans(i)) for (const m of img.map(s.off, s.len)) if (m.at !== null) at.push(m);
  }
  if (a[2]) {
    const fw = await open(a[2]), known = new Map(), left = [];
    for await (const f of fw.walk()) if (f.inode.size) known.set(await sha1(await fw.read(f.inode)), f.path);
    for await (const f of fs4.walk()) if (f.inode.size && !names.has(f.path) && !FREE.test(f.path) && known.has(await sha1(await fs4.read(f.inode)))) left.push(f.path);
    if (left.length) throw new Error('Samsung files that are not on the list: ' + left.join(' '));
  }
  fs.copyFileSync(a[0], a[1]);
  const fd = fs.openSync(a[1], 'r+');
  for (const m of at) fs.writeSync(fd, new Uint8Array(m.len), 0, m.len, m.at);
  fs.closeSync(fd);
  const o = await systemImage(await openAsBlob(a[1])), o4 = await openExt4(o);    // parts stored as a fill pattern stay: padding only
  for (const f of list()) for (const s of await o4.spans(await o4.find(rel(f.path)))) for (const m of o.map(s.off, s.len))
    if (m.at !== null && new Uint8Array(await o.blob.slice(m.at, m.at + m.len).arrayBuffer()).some(x => x)) throw new Error('not blank: ' + f.path);
  console.log(names.size + ' files blanked, ' + at.reduce((n, m) => n + m.len, 0) + ' bytes');
} else if (mode === 'page') {
  const put = (s, k, v) => s.replace(k, () => v);
  fs.writeFileSync(a[0], put(put(fs.readFileSync(here + '/page.html', 'utf8'), '/*CORE*/', core), '/*LIST*/', fs.readFileSync(LIST, 'utf8')));
} else if (mode === 'test') {
  const out = await inject(await openAsBlob(a[0]), await openAsBlob(a[1]), list()), want = await openAsBlob(a[2]);
  if (out.size !== want.size) throw new Error('size differs');
  for (let p = 0; p < want.size; p += 1 << 26) if (Buffer.compare(Buffer.from(await out.slice(p, p + (1 << 26)).arrayBuffer()), Buffer.from(await want.slice(p, p + (1 << 26)).arrayBuffer()))) throw new Error('differs near ' + p);
  console.log('OK: identical to the original, ' + want.size + ' bytes');
} else { console.error('usage: see the first lines of this file'); process.exit(2); }
