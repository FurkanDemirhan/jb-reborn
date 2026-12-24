// Reads Samsung firmware (tar / tar.md5) and Android system images (sparse or raw ext4) from Blobs. Used by the page and by make-free-image.mjs.
const SPARSE = 0xed26ff3a, RAW = 0xcac1, FILL = 0xcac2, SKIP = 0xcac3;

const bytes = async (blob, off, len) => {
  const b = new Uint8Array(await blob.slice(off, off + len).arrayBuffer());
  if (b.length !== len) throw new Error('The file ends too early. Is the download complete?');
  return b;
};
const view = b => new DataView(b.buffer, b.byteOffset, b.byteLength);
const text = b => new TextDecoder().decode(b);

// place of system.img in an Odin tar; any other file is taken as the image itself
async function findSystemImage(blob) {
  if (blob.size < 1024 || text(await bytes(blob, 257, 5)) !== 'ustar') return { at: 0, size: blob.size };
  for (let off = 0; off + 512 <= blob.size;) {
    const h = await bytes(blob, off, 512);
    if (!h[0]) break;
    const name = text(h.subarray(0, 100)).split('\0')[0];
    const size = h[124] & 0x80 ? Number(view(h).getBigUint64(128)) : parseInt(text(h.subarray(124, 136)), 8);
    if (!(size >= 0)) throw new Error('The tar file is damaged.');
    if (/(^|\/)system\.img(\.ext4)?$/.test(name)) {
      if (off + 512 + size > blob.size) throw new Error('The firmware file is not complete.');
      return { at: off + 512, size };
    }
    off += 512 + Math.ceil(size / 512) * 512;
  }
  throw new Error('No system.img in this file. Choose the CODE file (or the single .tar.md5 file) of the firmware.');
}

// map(off, len) -> [{at, len}]: at = place in the blob, or null where a sparse image stores no data (fill = the repeated 4 bytes)
async function openImage(blob) {
  const h = view(await bytes(blob, 0, 28));
  if (h.getUint32(0, true) !== SPARSE) {
    return { blob, map: (off, len) => [{ at: off, len }] };
  }
  const hdr = h.getUint16(8, true), chdr = h.getUint16(10, true), bs = h.getUint32(12, true), n = h.getUint32(20, true);
  const chunks = [];
  let at = hdr, out = 0;
  for (let i = 0; i < n; i++) {
    const c = view(await bytes(blob, at, 12)), type = c.getUint16(0, true), len = c.getUint32(4, true) * bs, total = c.getUint32(8, true);
    const fill = type === FILL ? await bytes(blob, at + chdr, 4) : null;
    if (type === RAW || type === FILL || type === SKIP) chunks.push({ out, len, at: type === RAW ? at + chdr : null, fill });
    if (type === RAW && total !== chdr + len) throw new Error('The sparse image is damaged.');
    if (type === RAW || type === FILL || type === SKIP) out += len;
    if (!total) throw new Error('The sparse image is damaged.');
    at += total;
  }
  const map = (off, len) => {
    const r = [];
    let lo = 0, hi = chunks.length - 1;
    while (lo < hi) { const m = (lo + hi + 1) >> 1; if (chunks[m].out <= off) lo = m; else hi = m - 1; }
    for (let i = lo; len > 0; i++) {
      const c = chunks[i];
      if (!c) throw new Error('The image ends too early.');
      const d = off - c.out, l = Math.min(len, c.len - d);
      if (l > 0) { r.push({ at: c.at === null ? null : c.at + d, len: l, fill: c.fill, phase: d }); off += l; len -= l; }
    }
    return r;
  };
  return { blob, map };
}

// byte i of a part that a sparse image does not store
const unstored = (s, i) => s.fill ? s.fill[(s.phase + i) & 3] : 0;

const systemImage = async blob => { const p = await findSystemImage(blob); return openImage(blob.slice(p.at, p.at + p.size)); };

async function readImage(img, off, len) {
  const out = new Uint8Array(len);
  let p = 0;
  for (const s of img.map(off, len)) {
    if (s.at !== null) out.set(await bytes(img.blob, s.at, s.len), p);
    else for (let i = 0; i < s.len; i++) out[p + i] = unstored(s, i);
    p += s.len;
  }
  return out;
}

async function openExt4(img) {
  const sb = view(await readImage(img, 1024, 1024));
  if (sb.getUint16(56, true) !== 0xef53) throw new Error('This is not an ext4 system image.');
  const bs = 1024 << sb.getUint32(24, true), perGroup = sb.getUint32(40, true), isize = sb.getUint16(88, true) || 128;
  const first = sb.getUint32(20, true), dsize = sb.getUint32(96, true) & 0x80 ? sb.getUint16(254, true) : 32;
  const block = n => readImage(img, n * bs, bs);

  async function inode(n) {
    const g = Math.floor((n - 1) / perGroup), i = (n - 1) % perGroup;
    const d = view(await readImage(img, (first + 1) * bs + g * dsize, 32));
    const raw = await readImage(img, d.getUint32(8, true) * bs + i * isize, 128), v = view(raw);
    return { raw, mode: v.getUint16(0, true), size: v.getUint32(4, true) + v.getUint32(108, true) * 2 ** 32, extents: !!(v.getUint32(32, true) & 0x80000) };
  }
  // [{logical, start, count}] in blocks, in file order
  async function extents(ino) {
    const r = [];
    if (ino.extents) {
      const walk = async node => {
        const v = view(node);
        if (v.getUint16(0, true) !== 0xf30a) throw new Error('Damaged extent tree in the image.');
        const n = v.getUint16(2, true), depth = v.getUint16(6, true);
        for (let i = 0, p = 12; i < n; i++, p += 12) {
          if (depth) await walk(await block(v.getUint32(p + 4, true)));
          else r.push({ logical: v.getUint32(p, true), start: v.getUint32(p + 8, true), count: v.getUint16(p + 4, true) });
        }
      };
      await walk(ino.raw.subarray(40, 100));
      return r;
    }
    const total = Math.ceil(ino.size / bs), v = view(ino.raw);
    let logical = 0;
    const add = b => { if (b) { const l = r[r.length - 1]; if (l && l.start + l.count === b && l.logical + l.count === logical) l.count++; else r.push({ logical, start: b, count: 1 }); } logical++; };
    const indirect = async (b, depth) => {
      if (logical >= total) return;
      if (!b) { logical += (bs / 4) ** depth; return; }
      const t = view(await block(b));
      for (let i = 0; i < bs / 4 && logical < total; i++) { const x = t.getUint32(i * 4, true); if (depth > 1) await indirect(x, depth - 1); else add(x); }
    };
    for (let i = 0; i < 12 && logical < total; i++) add(v.getUint32(40 + i * 4, true));
    for (let d = 1; d <= 3; d++) await indirect(v.getUint32(84 + d * 4, true), d);
    return r;
  }
  // places of the file's bytes inside the image: [{pos, off, len}]
  async function spans(ino) {
    return (await extents(ino)).map(e => ({ pos: e.logical * bs, off: e.start * bs, len: Math.min(e.count * bs, ino.size - e.logical * bs) })).filter(s => s.len > 0);
  }
  async function read(ino) {
    const out = new Uint8Array(ino.size);
    if (ino.size < 60 && (ino.mode & 0xf000) === 0xa000) return ino.raw.slice(40, 40 + ino.size);
    for (const s of await spans(ino)) out.set(await readImage(img, s.off, s.len), s.pos);
    return out;
  }
  async function dir(ino) {
    const b = await read(ino), v = view(b), r = new Map();
    for (let p = 0; p + 8 <= b.length;) {
      const n = v.getUint32(p, true), rec = v.getUint16(p + 4, true), l = b[p + 6];
      if (rec < 8) break;
      const name = text(b.subarray(p + 8, p + 8 + l));
      if (n && name !== '.' && name !== '..') r.set(name, n);
      p += rec;
    }
    return r;
  }
  const dirs = new Map();
  // path relative to the partition; null if there is no such regular file
  async function find(path) {
    let n = 2;
    for (const part of path.split('/')) {
      if (!dirs.has(n)) { const i = await inode(n); dirs.set(n, (i.mode & 0xf000) === 0x4000 ? await dir(i) : new Map()); }
      n = dirs.get(n).get(part);
      if (!n) return null;
    }
    const i = await inode(n);
    return (i.mode & 0xf000) === 0x8000 ? i : null;
  }
  async function* walk(n = 2, prefix = '') {
    for (const [name, c] of await dir(await inode(n))) {
      const i = await inode(c), t = i.mode & 0xf000;
      if (t === 0x4000) yield* walk(c, prefix + name + '/'); else if (t === 0x8000) yield { path: prefix + name, inode: i };
    }
  }
  return { find, read, spans, walk };
}

const sha1 = async b => [...new Uint8Array(await crypto.subtle.digest('SHA-1', b))].map(x => x.toString(16).padStart(2, '0')).join('');

// "sha1 size path" lines, path starts with system/
const parseList = t => t.split('\n').filter(l => l && l[0] !== '#').map(l => { const [sha, size, ...p] = l.trim().split(' '); return { sha1: sha, size: +size, path: p.join(' ') }; });

// Puts the files of the firmware into the free image. Returns a Blob; nothing is held in memory but the files themselves.
async function inject(firmware, free, list, progress = () => {}) {
  const from = await openExt4(await systemImage(firmware));
  const base = (await findSystemImage(free)).at, img = await systemImage(free), to = await openExt4(img), bad = [], patches = [];
  for (const [i, f] of list.entries()) {
    progress(i, list.length, f.path);
    const path = f.path.replace(/^system\//, ''), a = await from.find(path), b = await to.find(path);
    if (!b || b.size !== f.size) throw new Error('The JB-Reborn image does not fit this version of the app (' + f.path + ').');
    const data = a && a.size === f.size ? await from.read(a) : null;
    if (!data || await sha1(data) !== f.sha1) { bad.push(f.path + (a ? ' (other version)' : ' (missing)')); continue; }
    for (const s of await to.spans(b)) {
      let pos = s.pos;
      for (const m of img.map(s.off, s.len)) {
        const part = data.subarray(pos, pos + m.len);
        if (m.at !== null) patches.push({ at: base + m.at, data: part });
        else if (part.some((x, i) => x !== unstored(m, i))) throw new Error('The JB-Reborn image has no room for ' + f.path + '.');
        pos += m.len;
      }
    }
  }
  if (bad.length) { const e = new Error('This firmware is not the right version. ' + bad.length + ' of ' + list.length + ' files do not fit.'); e.files = bad; throw e; }
  patches.sort((x, y) => x.at - y.at);
  const parts = [];
  let at = 0;
  for (const p of patches) { if (p.at > at) parts.push(free.slice(at, p.at)); parts.push(p.data); at = p.at + p.data.length; }
  parts.push(free.slice(at));
  const out = new Blob(parts);
  if (out.size !== free.size) throw new Error('Internal error: the finished image has a wrong size.');
  return out;
}
