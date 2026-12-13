// LabPBR material maps (NAME_s.png, NAME_n.png) for block textures, from the texture itself: which house material each
// pixel is (maps.config.js), that material's values (a ModelMaker PBR preset plus materials.js) and relief read from the
// texture's own shading, so the maps line up with the pixels the game draws.
//
//   node design/pbr/pbr-maps.js [--textures <dir>] [--out <dir>] [--only a,b] [--sheet <png>] [--no-catapult-normals]
//
// --textures: where the textures are; default the mod's textures/block.
// --out: where the maps go; default --textures (straight into the mod). --sheet: a review picture, one row a texture:
// colour, smoothness, metal, normal, height, AO, and the texture lit by its maps from the top left.
const fs = require('fs');
const path = require('path');
const { readPng, png } = require('../emissive/pnglib.js');
const MATERIALS = require('./materials.js');

const REPO = path.resolve(__dirname, '../..');
const MOD_TEX = path.join(REPO, 'src/main/resources/assets/comedymonkeysaddons/textures/block');
const PRESETS = path.join(REPO, 'modelmaker-library/pbrs');

const arg = (k, d) => { const i = process.argv.indexOf(k); return i > 0 ? process.argv[i + 1] : d; };
const TEX = arg('--textures', MOD_TEX), OUT = arg('--out', TEX), ONLY = arg('--only', null), SHEET = arg('--sheet', null);
const TRY = process.argv.flatMap((a, i) => (a === '--try' ? [process.argv[i + 1]] : []));
const PRESET_DIR = arg('--preset-dir', null);
// --height-scale <k>: how much of the height goes into the height map (the _n alpha). LabPBR renderers with parallax
// (Aetheris) read it as real depth, 0 being a quarter of a block (4 px) down, so the full range sinks a deep seam ~2.5 px
// (user, 2026-12-13: "too bumpy in game"). Scales the depth only; the normals are worked out from the full height.
// A texture's own heightScale in maps.config.js wins over this.
const HEIGHT_SCALE = +arg('--height-scale', 1);
const config = require('./maps.config.js')({ catapultNormals: !process.argv.includes('--no-catapult-normals') });

const materialCache = new Map();
function material(spec) {
  if (!materialCache.has(spec)) materialCache.set(spec, loadMaterial(spec));
  return materialCache.get(spec);
}
// spec: a preset id, or "<id>{k:v,...}" for one texture's own values on top of the preset (the Crafting Barrel's
// walnut keeps more grain than the catapult's, 2026-12-13)
function loadMaterial(spec) {
  const [, id, own] = spec.match(/^(\w+)(?:\{(.*)\})?$/);
  // --preset-dir <dir>: presets proposed but not yet in the library (read when the library has no such preset)
  const lib = path.join(PRESETS, id + '.json'), extra = PRESET_DIR && path.join(PRESET_DIR, id + '.json');
  const preset = JSON.parse(fs.readFileSync(fs.existsSync(lib) || !extra ? lib : extra, 'utf8'));
  const p = { ...preset.values };
  // --try <preset>=metal:0,rough:0.67,f0:40 previews other values for one material without touching its preset
  const sets = [...(own ? [own] : []), ...TRY.filter((t) => t.startsWith(id + '=')).map((t) => t.slice(id.length + 1))];
  for (const s of sets) for (const kv of s.split(',')) {
    const [k, v] = kv.split(':');
    p[k.trim()] = +v;
  }
  const m = MATERIALS[id];
  if (!m) throw new Error('no LabPBR entry for preset ' + id + ' in materials.js');
  // a metal takes its LabPBR metal ID from materials.js; a dielectric its F0 from the preset (ModelMaker 0.6 labF0), else 10.
  // --try f0:<n> overrides either (for a metal, 255 = the texture's own colour as the metal)
  const f0 = p.f0 ?? (p.metal >= 0.5 ? m.f0 : (preset.labF0 ?? 10));
  // grain: how much of the texture's own shade changes count as shape (1 = none, the default 0.35 dead zone; wood's
  // grain is real shape, so wood keeps more of it). --try <preset>=grain:0.1 previews another value
  return { id: spec, smooth: Math.round((1 - p.rough) * 255), f0, porosity: m.porosity, relief: p.relief ?? 0.3, palette: m.palette,
    dead: p.grain ?? m.grain ?? 0.35 };
}
const hexRgb = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
const luma = (r, g, b) => 0.299 * r + 0.587 * g + 0.114 * b;
// Nearest material by colour: distance to its closest shade, with the blue-grey tint weighed in, so a neutral grey
// andesite and a blue-grey steel of the same lightness still fall apart
function classify(rgb, mats) {
  let best = null, bd = Infinity;
  for (const m of mats) for (const h of m.palette) {
    const c = hexRgb(h), tint = (rgb[2] - rgb[0]) - (c[2] - c[0]);
    const d = (rgb[0] - c[0]) ** 2 + (rgb[1] - c[1]) ** 2 + (rgb[2] - c[2]) ** 2 + 6 * tint * tint;
    if (d < bd) { bd = d; best = m; }
  }
  return best;
}

function build(name, cfg) {
  const file = path.join(TEX, name + '.png');
  const t = readPng(fs.readFileSync(file));
  const { w, h } = t, n = w * h, px = (i) => [t.data[i * 4], t.data[i * 4 + 1], t.data[i * 4 + 2], t.data[i * 4 + 3]];
  // 1. material (and region, for relief) per pixel
  const mat = new Array(n).fill(null), region = new Int32Array(n).fill(-1);
  let oldS = null;
  if (cfg.regions.from === 'mask') oldS = readPng(fs.readFileSync(path.join(__dirname, 'masks', name + '.png')));
  const regionIds = new Map();
  for (let i = 0; i < n; i++) {
    const c = px(i);
    if (c[3] === 0) continue;
    let m;
    if (cfg.regions.all) m = material(cfg.regions.all);
    else if (cfg.regions.colours) { // exact colour → material, for textures with a small hand-picked palette
      const hex = '#' + [0, 1, 2].map((j) => c[j].toString(16).padStart(2, '0')).join('');
      const rule = cfg.regions.colours[hex];
      if (!rule) throw new Error(`${name}: colour ${hex} at ${i % w},${(i / w) | 0} isn't in maps.config.js`);
      m = material(rule);
    }
    else {
      const key = [oldS.data[i * 4], oldS.data[i * 4 + 1], oldS.data[i * 4 + 2]].join(',');
      const rule = cfg.regions.map[key];
      if (!rule) throw new Error(`${name}: mask value ${key} at ${i % w},${(i / w) | 0} isn't in maps.config.js`);
      m = typeof rule === 'string' ? material(rule) : classify(c, rule.classify.map(material));
    }
    mat[i] = m;
    if (!regionIds.has(m.id)) regionIds.set(m.id, regionIds.size);
    region[i] = regionIds.get(m.id);
  }
  // 2. relief: within each material, clearly darker than its middle is deeper (seams, gaps, recesses), clearly lighter
  // stands proud
  const stats = new Map();
  for (let i = 0; i < n; i++) if (mat[i]) {
    const s = stats.get(mat[i].id) || { sum: 0, sq: 0, k: 0 }, l = luma(...px(i));
    s.sum += l; s.sq += l * l; s.k++; stats.set(mat[i].id, s);
  }
  const height = new Float32Array(n).fill(1);
  for (let i = 0; i < n; i++) if (mat[i]) {
    const s = stats.get(mat[i].id), mean = s.sum / s.k, sd = Math.max(6, Math.sqrt(Math.max(0, s.sq / s.k - mean * mean)));
    const z0 = Math.max(-1, Math.min(1, (luma(...px(i)) - mean) / (2.5 * sd)));
    // a material's own gentle mottle is grain, not shape: only clear seams and highlights make relief
    const dz = mat[i].dead, z = Math.sign(z0) * Math.max(0, Math.abs(z0) - dz) / (1 - dz);
    height[i] = 1 - mat[i].relief * 0.45 * (1 - (z + 1) / 2) * 2; // 1 = the surface; relief 0.35 sinks the darkest to ~0.69
  }
  // 2b. knobs: small hardware that stands proud of what it sits on (latches, rivets, caps; user, 2026-12-13: "lets get
  // the nobs some depth"). Each is a rect; its pixels of a skipped material (the wood in a latch's slot) stay as they are.
  // plate: a crisp raised plate, its own edges round off, what's round it doesn't slope up to it (only a contact
  // shadow). dome: a 1 px rivet, too small to shape itself, so the pixels round it slope up to it.
  const knob = new Int32Array(n).fill(-1), knobMode = [];
  (cfg.knobs || []).forEach((k, ki) => {
    const [x0, y0, x1, y1] = k.rect, skip = k.skip || ['house_walnut'];
    knobMode[ki] = k.mode || 'plate';
    for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) {
      const i = y * w + x;
      if (!mat[i] || skip.some((s) => mat[i].id.split('{')[0] === s)) continue;
      knob[i] = ki; height[i] = 1;
    }
  });
  const KNOB_DROP = 0.35;
  // 3. the maps
  const S = new Uint8Array(n * 4), N = new Uint8Array(n * 4);
  const same = (i, j) => j >= 0 && j < n && region[j] === region[i];
  const hAt = (i, x, y, dx, dy) => {
    const xx = x + dx, yy = y + dy, off = xx < 0 || yy < 0 || xx >= w || yy >= h, j = yy * w + xx;
    if (knob[i] >= 0) return !off && knob[j] === knob[i] ? height[j] : height[i] - KNOB_DROP; // a knob's edge rounds off
    if (off) return height[i];
    if (knob[j] >= 0) return knobMode[knob[j]] === 'dome' ? height[j] : height[i];
    return same(i, j) ? height[j] : height[i]; // never feel across a material or atlas edge
  };
  // what a pixel's contact shadow sees: knobs beside it, whatever their material
  const aoAt = (i, x, y, dx, dy) => {
    const xx = x + dx, yy = y + dy;
    if (knob[i] < 0 && xx >= 0 && yy >= 0 && xx < w && yy < h && knob[yy * w + xx] >= 0) return height[yy * w + xx];
    return hAt(i, x, y, dx, dy);
  };
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const i = y * w + x, m = mat[i];
    if (!m) { S.set([0, 10, 0, 255], i * 4); N.set([128, 128, 255, 255], i * 4); continue; }
    const deep = 1 - height[i];
    // seams and recesses hold dust: rougher than the face round them
    const smooth = Math.max(0, Math.round(m.smooth - deep * 90));
    const emission = oldS ? oldS.data[i * 4 + 3] : 255;
    S.set([smooth, m.f0, m.porosity, emission], i * 4);
    const k = 3.2; // slope strength
    const ddx = (hAt(i, x, y, 1, 0) - hAt(i, x, y, -1, 0)) * k, ddv = (hAt(i, x, y, 0, 1) - hAt(i, x, y, 0, -1)) * k;
    let nx = -ddx, ny = -ddv, nz = 1; const len = Math.hypot(nx, ny, nz); nx /= len; ny /= len;
    // a corner pixel sloping both ways at once tilts ~1.5x a straight edge and catches the light as a fleck (the
    // Catapult Base's face corners, 2026-12-13): no pixel tilts further than a straight edge does
    const tilt = Math.hypot(nx, ny), MAX_TILT = 0.27;
    if (tilt > MAX_TILT) { nx *= MAX_TILT / tilt; ny *= MAX_TILT / tilt; }
    const around = knob[i] >= 0 ? height[i]
      : (aoAt(i, x, y, 1, 0) + aoAt(i, x, y, -1, 0) + aoAt(i, x, y, 0, 1) + aoAt(i, x, y, 0, -1)) / 4;
    const ao = Math.round(255 - Math.max(0, around - height[i]) * 600);
    N.set([Math.round((nx * 0.5 + 0.5) * 255), Math.round((ny * 0.5 + 0.5) * 255), Math.max(150, ao),
      Math.max(1, Math.round((1 - (1 - height[i]) * (cfg.heightScale ?? HEIGHT_SCALE)) * 255))], i * 4);
  }
  fs.mkdirSync(OUT, { recursive: true });
  fs.writeFileSync(path.join(OUT, name + '_s.png'), png(w, h, S));
  const nFile = path.join(OUT, name + '_n.png');
  if (cfg.normals) fs.writeFileSync(nFile, png(w, h, N));
  else if (fs.existsSync(nFile)) fs.unlinkSync(nFile);
  const count = {};
  for (const m of mat) if (m) count[m.id] = (count[m.id] || 0) + 1;
  const used = Object.entries(count).map(([k, v]) => `${k.replace('house_', '')} ${v}`).join(', ');
  console.log(`${name}: ${w}x${h}, ${used}${cfg.normals ? '' : ' (no _n)'}`);
  return { name, t, S, N, normals: cfg.normals };
}

// ---------------------------------------------------------------- review sheet
// One row a texture, cropped to its painted area: colour, smoothness, metal (white) or F0, normal, height, then the
// texture lit from the top left twice: by its _s alone (shine only), and with its _n too (with relief).
function sheet(rows, file) {
  const C = 192, cols = 7, W = cols * (C + 6), H = rows.length * (C + 6);
  const d = new Uint8Array(W * H * 4).fill(24);
  for (let i = 3; i < d.length; i += 4) d[i] = 255;
  const L = (() => { const v = [-0.55, 0.6, 0.6], l = Math.hypot(...v); return v.map((a) => a / l); })();
  rows.forEach((r, ri) => {
    const { w, h } = r.t;
    let x0 = w, y0 = h, x1 = 0, y1 = 0;
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) if (r.t.data[(y * w + x) * 4 + 3]) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
    const cw = x1 - x0 + 1, ch = y1 - y0 + 1, sc = Math.max(1, Math.floor(C / Math.max(cw, ch)));
    for (let col = 0; col < cols; col++) for (let y = 0; y < ch * sc; y++) for (let x = 0; x < cw * sc; x++) {
      const sx = x0 + Math.floor(x / sc), sy = y0 + Math.floor(y / sc), i = sy * w + sx;
      if (r.t.data[i * 4 + 3] === 0) continue;
      const al = [0, 1, 2].map((c) => r.t.data[i * 4 + c]);
      const s = [0, 1, 2, 3].map((c) => r.S[i * 4 + c]), nn = [0, 1, 2, 3].map((c) => r.N[i * 4 + c]);
      const lit = (relief) => {
        const nx = relief ? nn[0] / 127.5 - 1 : 0, ny = relief ? -(nn[1] / 127.5 - 1) : 0; // green points down
        const nz = Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny));
        const diff = Math.max(0, nx * L[0] + ny * L[1] + nz * L[2]);
        const hv = [L[0], L[1], L[2] + 1], hl = Math.hypot(...hv);
        const nh = Math.max(0, (nx * hv[0] + ny * hv[1] + nz * hv[2]) / hl), sm = s[0] / 255;
        const spec = Math.pow(nh, 2 + sm * sm * 120) * (0.1 + sm * 1.2);
        const metal = s[1] >= 230, ao = relief ? nn[2] / 255 : 1;
        return al.map((c) => Math.min(255, c * (metal ? 0.6 : 1) * (0.45 + 0.75 * diff) * ao + (metal ? c * 1.5 + 20 : 70) * spec));
      };
      const out = [al, [s[0], s[0], s[0]], s[1] >= 230 ? [225, 225, 225] : [s[1] * 3, s[1] * 3, s[1] * 3],
        r.normals ? [nn[0], nn[1], 255] : [60, 60, 60], r.normals ? [nn[3], nn[3], nn[3]] : [60, 60, 60],
        lit(false), r.normals ? lit(true) : [60, 60, 60]][col];
      const o = ((ri * (C + 6) + y) * W + col * (C + 6) + x) * 4;
      d.set([...out.map(Math.round), 255], o);
    }
  });
  fs.writeFileSync(file, png(W, H, d));
  console.log('sheet: ' + file + ' (colour, smoothness, metal, normal, height, lit shine only, lit with relief)');
}

const names = ONLY ? ONLY.split(',') : Object.keys(config);
const rows = [];
for (const name of names) {
  if (!config[name]) throw new Error(name + ' is not in maps.config.js');
  if (!fs.existsSync(path.join(TEX, name + '.png'))) { console.log(`${name}: no texture in ${TEX}, skipped`); continue; }
  rows.push(build(name, config[name]));
}
if (SHEET) sheet(rows, SHEET);
