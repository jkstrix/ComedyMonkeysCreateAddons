// LabPBR specular-map (NAME_s.png) emission masks for the mod's glowing block textures: the parts of a texture that
// give off light, and how strongly (masks.config.js says which textures and how; design/emissive/README.md).
// Run it again after a texture changes:
//   node design/emissive/emissive-masks.js --textures src/main/resources/assets/comedymonkeysaddons/textures/block //        --config design/emissive/masks.config.js --maps src/main/resources/assets/comedymonkeysaddons/textures/block
//
// Aetheris reads the _s map's ALPHA as emission: 255 = none, 0..254 = strength (254 strongest).
// RGB is (0,10,0) on every pixel.
//
// Usage:
//   node emissive-masks.js --textures <textures/block dir> --config masks.config.js
//        [--maps <dir>]      write NAME_s.png maps into <dir> (mirrors sub-folders, e.g. light/bell_inner_s.png)
//        [--previews <dir>]  write 8x previews (texture | mask) and contact-sheet.png into <dir>
//        [--uses uses.json]  outline the UV regions models actually show (from survey.js)
//        [--only a,b]        limit to these textures
// Nothing is written unless --maps / --previews is given. Point --maps at src/.../textures/block for the real run.
const fs = require('fs'), path = require('path');
const { readPng, png } = require('./pnglib');

const args = {}; for (let i = 2; i < process.argv.length; i += 2) args[process.argv[i].replace(/^--/, '')] = process.argv[i + 1];
const TEX = args.textures, CONFIG = require(path.resolve(args.config));
const USES = args.uses ? JSON.parse(fs.readFileSync(args.uses, 'utf8')).uses : null;
const ONLY = args.only ? new Set(args.only.split(',')) : null;

function hsv(r, g, b) { const mx = Math.max(r, g, b), mn = Math.min(r, g, b), d = mx - mn; let h = 0; if (d) { if (mx === r) h = ((g - b) / d) % 6; else if (mx === g) h = (b - r) / d + 2; else h = (r - g) / d + 4; h *= 60; if (h < 0) h += 360; } return [h, mx ? d / mx : 0, mx]; }

// ---- rules: pixel -> alpha (255 = no glow) ----
const RULES = {
  // Lava/ember ramp: hue/saturation picks molten pixels, brightness (max channel) picks strength.
  // v <= vLo -> aLo (or off if v < offBelow), v >= vHi -> aHi, linear between.
  lava(px, p, ctx) {
    const [r, g, b, a] = px; if (a < 8) return 255;
    const [h, s, v] = hsv(r, g, b);
    if (h < p.hueMin || h > p.hueMax || s < p.satMin) return 255;
    if (v < p.offBelow) return 255;
    let vLo = p.vLo, vHi = p.vHi;
    if (p.normalise) { vLo = ctx.vMin; vHi = ctx.vMax; }
    const t = vHi === vLo ? 1 : Math.min(1, Math.max(0, (v - vLo) / (vHi - vLo)));
    return Math.round(p.aLo + t * (p.aHi - p.aLo));
  },
  // Every opaque (non-transparent) pixel glows at a fixed strength (e.g. glints on glass).
  opaque(px, p) { return px[3] >= 8 ? p.alpha : 255; },
  // Exact colours to strengths ({ 'ffffff': 254, ... }); any other colour stays off (a texture painted from a few greys).
  levels(px, p) {
    const hex = [px[0], px[1], px[2]].map((v) => v.toString(16).padStart(2, '0')).join('');
    return px[3] >= 8 && hex in p.colours ? p.colours[hex] : 255;
  },
};
// A brightness step (params.step, the light's fraction of full): a glowing pixel's strength is pulled toward the faintest
// (120) by it, so the whole map dims with the step and still keeps its shape: 254 at full -> 120 + 134 * step.
const stepped = (a, step) => (a === 255 || step === undefined ? a : Math.round(120 + (a - 120) * step));
const LAVA = { hueMin: 8, hueMax: 34, satMin: 0.6, offBelow: 90, vLo: 90, aLo: 120, vHi: 208, aHi: 254, normalise: false };

function maskFrame(img, x0, y0, size, entry) {
  const p = Object.assign({}, entry.rule === 'lava' ? LAVA : {}, entry.params || {});
  const ctx = { vMin: 255, vMax: 0 };
  if (entry.rule === 'lava' && p.normalise) // range of the molten pixels in this frame
    for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
      const i = ((y0 + y) * img.w + x0 + x) * 4, [r, g, b, a] = img.data.slice(i, i + 4); const [h, s, v] = hsv(r, g, b);
      if (a >= 8 && h >= p.hueMin && h <= p.hueMax && s >= p.satMin && v >= p.offBelow) { ctx.vMin = Math.min(ctx.vMin, v); ctx.vMax = Math.max(ctx.vMax, v); }
    }
  const m = new Uint8Array(size * size);
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
    const i = ((y0 + y) * img.w + x0 + x) * 4;
    m[y * size + x] = stepped(RULES[entry.rule](img.data.slice(i, i + 4), p, ctx), p.step);
  }
  for (const f of entry.fixups || []) { // explicit per-pixel overrides: {x,y,a} or {x0,y0,x1,y1,a} (inclusive)
    const xs = f.x !== undefined ? [f.x, f.x] : [f.x0, f.x1], ys = f.y !== undefined ? [f.y, f.y] : [f.y0, f.y1];
    for (let y = ys[0]; y <= ys[1]; y++) for (let x = xs[0]; x <= xs[1]; x++) m[y * size + x] = f.a;
  }
  return m;
}

function buildMask(name, entry) {
  const file = path.join(TEX, (entry.texture || name) + '.png');
  const img = readPng(fs.readFileSync(file));
  const animated = fs.existsSync(file + '.mcmeta');
  const size = img.w, frames = animated ? Math.floor(img.h / size) : 1;
  const masks = []; for (let f = 0; f < frames; f++) masks.push(maskFrame(img, 0, f * size, size, entry));
  let moves = false; const out = new Uint8Array(size * size);
  for (let i = 0; i < size * size; i++) {
    const vals = masks.map(m => m[i]); if (new Set(vals).size > 1) moves = true;
    out[i] = entry.frameCombine === 'max' ? Math.max(...vals) : Math.min(...vals); // default: glow wherever any frame glows (min alpha)
  }
  const glowing = out.reduce((n, a) => n + (a < 255 ? 1 : 0), 0);
  const hist = {}; for (const a of out) if (a < 255) hist[a] = (hist[a] || 0) + 1;
  return { img, size, frames, animated, moves, mask: out, glowing, hist };
}

function writeMap(name, r, dir) {
  const d = new Uint8Array(r.size * r.size * 4);
  for (let i = 0; i < r.size * r.size; i++) { d[i * 4] = 0; d[i * 4 + 1] = 10; d[i * 4 + 2] = 0; d[i * 4 + 3] = r.mask[i]; }
  const f = path.join(dir, name + '_s.png'); fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, png(r.size, r.size, d));
  return f;
}

// ---- tiny 3x5 font for labels ----
const FONT = { A: '010101111101101', B: '110101110101110', C: '011100100100011', D: '110101101101110', E: '111100110100111', F: '111100110100100', G: '011100101101011', H: '101101111101101', I: '111010010010111', J: '001001001101010', K: '101101110101101', L: '100100100100111', M: '101111111101101', N: '110101101101101', O: '010101101101010', P: '110101110100100', Q: '010101101110011', R: '110101110101101', S: '011100010001110', T: '111010010010010', U: '101101101101111', V: '101101101101010', W: '101101111111101', X: '101101010101101', Y: '101101010010010', Z: '111001010100111', 0: '111101101101111', 1: '010110010010111', 2: '110001010100111', 3: '110001010001110', 4: '101101111001001', 5: '111100110001110', 6: '011100111101111', 7: '111001010010010', 8: '111101111101111', 9: '111101111001110', _: '000000000000111', '/': '001001010100100', '-': '000000111000000', ' ': '000000000000000', '.': '000000000000010', ':': '000010000010000', '=': '000111000111000' };
function text(buf, W, x, y, s, str, col, sc = 2) {
  for (const ch of str.toUpperCase()) { const g = FONT[ch] || FONT[' ']; for (let j = 0; j < 15; j++) if (g[j] === '1') for (let dy = 0; dy < sc; dy++) for (let dx = 0; dx < sc; dx++) { const px = x + (j % 3) * sc + dx, py = y + Math.floor(j / 3) * sc + dy; if (px < W && py >= 0) { const k = (py * W + px) * 4; buf[k] = col[0]; buf[k + 1] = col[1]; buf[k + 2] = col[2]; buf[k + 3] = 255; } } x += 4 * sc; }
}

function uvRects(name) {
  if (!USES) return [];
  const list = USES['comedymonkeysaddons:block/' + name.split('#')[0]] || [];
  const seen = new Set(), out = [];
  for (const u of list) { const uv = u.uv || [0, 0, 16, 16]; const k = uv.join(','); if (!seen.has(k)) { seen.add(k); out.push(uv); } }
  return out;
}

// Preview: [texture | mask], 8x, label above. Mask: dark background, glow strength as brightness (warm white).
function preview(name, r, entry) {
  const S = 8, cell = r.size * S, pad = 6, labelH = 16, label = name.replace('#', ' ') + '  ' + r.glowing + 'PX', W = Math.max(cell * 2 + pad * 3, label.length * 8 + pad * 2), H = cell + pad * 2 + labelH;
  const buf = new Uint8Array(W * H * 4);
  for (let i = 0; i < W * H; i++) { buf[i * 4] = 34; buf[i * 4 + 1] = 34; buf[i * 4 + 2] = 40; buf[i * 4 + 3] = 255; }
  const put = (x, y, c) => { const k = (y * W + x) * 4; buf[k] = c[0]; buf[k + 1] = c[1]; buf[k + 2] = c[2]; buf[k + 3] = 255; };
  for (let y = 0; y < cell; y++) for (let x = 0; x < cell; x++) {
    const sx = Math.floor(x / S), sy = Math.floor(y / S), i = sy * r.size + sx;
    const s = i * 4, a = r.img.data[s + 3] / 255, chk = (((x >> 3) + (y >> 3)) & 1) ? 46 : 62;
    put(pad + x, pad + labelH + y, [0, 1, 2].map(c => Math.round(r.img.data[s + c] * a + chk * (1 - a))));
    const m = r.mask[i];
    let c;
    if (m === 255) c = r.img.data[s + 3] < 8 ? (chk === 46 ? [10, 10, 14] : [16, 16, 20]) : [18, 20, 28];
    else { const t = Math.max(0, (m - 100) / 154); c = [Math.round(60 + 195 * t), Math.round(40 + 200 * t), Math.round(25 + 175 * t)]; } // 120 -> dim amber, 254 -> near white
    put(pad * 2 + cell + x, pad + labelH + y, c);
  }
  // pixel grid on the mask (faint), UV outlines (cyan) on both panels
  for (const [u0, v0, u1, v1] of uvRects(name)) for (const ox of [pad, pad * 2 + cell]) {
    const x0 = ox + Math.round(Math.min(u0, u1) * S * r.size / 16), x1 = ox + Math.round(Math.max(u0, u1) * S * r.size / 16) - 1;
    const y0 = pad + labelH + Math.round(Math.min(v0, v1) * S * r.size / 16), y1 = pad + labelH + Math.round(Math.max(v0, v1) * S * r.size / 16) - 1;
    for (let x = x0; x <= x1; x++) { put(x, y0, [0, 220, 230]); put(x, y1, [0, 220, 230]); }
    for (let y = y0; y <= y1; y++) { put(x0, y, [0, 220, 230]); put(x1, y, [0, 220, 230]); }
  }
  text(buf, W, pad, 4, 2, label, [235, 235, 235], 2);
  return { W, H, buf };
}

const results = [];
for (const [name, entry] of Object.entries(CONFIG)) {
  if (ONLY && !ONLY.has(name)) continue;
  const r = buildMask(name, entry);
  const histStr = Object.entries(r.hist).sort((a, b) => b[0] - a[0]).map(([a, n]) => a + ':' + n).join(' ');
  console.log([name, 'glowing=' + r.glowing + '/' + (r.size * r.size), r.animated ? 'ANIMATED frames=' + r.frames + (r.moves ? ' GLOW MOVES BETWEEN FRAMES' : ' static glow') : 'static', 'alphas ' + histStr].join('  |  '));
  if (args.maps && !name.includes('#')) console.log('   wrote ' + writeMap(name, r, args.maps));
  if (args.previews) {
    const p = preview(name, r, entry);
    const f = path.join(args.previews, name.replace('/', '__').replace('#', '--') + '.preview.png'); fs.mkdirSync(path.dirname(f), { recursive: true });
    fs.writeFileSync(f, png(p.W, p.H, p.buf)); results.push(p); console.log('   preview ' + f);
  }
}
if (args.previews && results.length) { // contact sheet, 3 columns
  const cols = 3, cw = Math.max(...results.map(p => p.W)), ch = Math.max(...results.map(p => p.H)), rows = Math.ceil(results.length / cols);
  const W = cols * cw, H = rows * ch, buf = new Uint8Array(W * H * 4);
  for (let i = 0; i < W * H; i++) { buf[i * 4] = 20; buf[i * 4 + 1] = 20; buf[i * 4 + 2] = 24; buf[i * 4 + 3] = 255; }
  results.forEach((p, n) => { const ox = (n % cols) * cw, oy = Math.floor(n / cols) * ch; for (let y = 0; y < p.H; y++) Buffer.from(p.buf.buffer, y * p.W * 4, p.W * 4).copy(Buffer.from(buf.buffer), ((oy + y) * W + ox) * 4); });
  const f = path.join(args.previews, 'contact-sheet.png'); fs.writeFileSync(f, png(W, H, buf)); console.log('contact sheet ' + f);
}
