// Backpack screen preview (design/briefs/backpack.md "Screen", spec D35/D36/D53/D63), built from the mod's real GUI
// kit textures so it reads as one family with the chests: the storage panel (9 wide, Netherite 12 wide) with the
// fabric band (leather lower edge, tier-metal corner guards, search field and our sort button in it), the upgrade
// column on the left (mounting-plate slots, a tab beside each upgrade that has settings), the selected upgrade's
// settings panel on the right, and the player's inventory panel centred underneath.
// Writes design/gui/backpack/*.png (1x) for backpack-preview.html. Icons: 16 px reductions of the ModelMaker renders.
// Usage: node backpack.gui.js <folder with the ModelMaker render PNGs>
const fs = require('fs');
const path = require('path');
const { readPng, png } = require('../emissive/pnglib.js');

const NS = 'comedymonkeysaddons';
const GUI = path.join(__dirname, '../../src/main/resources/assets', NS, 'textures/gui');
const OUT = path.join(__dirname, 'backpack');
const RENDERS = process.argv[2];
fs.mkdirSync(OUT, { recursive: true });

const HEADER = 14, GAP = 4, TAB = 5;
const chest = readPng(fs.readFileSync(path.join(GUI, 'upgraded_chest.png')));
const widgets = readPng(fs.readFileSync(path.join(GUI, 'widgets.png')));
const hex = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16), 255];
const at = (img, x, y) => { const o = (y * img.w + x) * 4; return [img.data[o], img.data[o + 1], img.data[o + 2], img.data[o + 3]]; };

function canvas(w, h) {
	const data = new Uint8Array(w * h * 4);
	return {
		w, h, data,
		put(x, y, c) {
			if (x < 0 || y < 0 || x >= w || y >= h) return;
			const o = (y * w + x) * 4, a = (c[3] ?? 255) / 255;
			for (let i = 0; i < 3; i++) data[o + i] = Math.round(c[i] * a + data[o + i] * (1 - a));
			data[o + 3] = Math.max(data[o + 3], c[3] ?? 255);
		},
		get(x, y) { const o = (y * w + x) * 4; return [data[o], data[o + 1], data[o + 2], data[o + 3]]; },
	};
}
const rect = (d, x, y, w, h, c) => { for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) d.put(x + i, y + j, c); };
function blit(d, img, dx, dy, sx, sy, w, h) {
	for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) { const c = at(img, sx + x, sy + y); if (c[3]) d.put(dx + x, dy + y, c); }
}

/** A kit panel of any size: the chest panel's corners and edges, its band, its mottled body repeated. */
function panel(d, x0, y0, w, h) {
	for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
		const sx = x < 4 ? x : x >= w - 4 ? 176 - (w - x) : 4 + ((x - 4) % 160);
		const sy = y < HEADER ? y : y >= h - 4 ? 76 - (h - y) : 14 + ((y - 14) % 3);
		d.put(x0 + x, y0 + y, at(chest, sx, sy));
	}
}
/** Multiplies the band by a colour, as GuiKit.tintBand does in game. */
function tint(d, x0, y0, w, colour) {
	const c = hex(colour);
	for (let y = y0 + 1; y < y0 + HEADER - 1; y++) for (let x = x0 + 1; x < x0 + w - 1; x++) {
		const o = (y * d.w + x) * 4;
		for (let i = 0; i < 3; i++) d.data[o + i] = d.data[o + i] * c[i] / 255;
	}
}
const slot = (d, x, y) => blit(d, chest, x - 1, y - 1, 7, 17, 18, 18);

// The pack's band: fabric (or the dye), a leather lower edge, tier-metal L guards on its top corners
const FABRIC_TINT = '#a9aca5', LEATHER = hex('#5a3f2c'), LEATHER_LIGHT = hex('#6a4a33');
const METAL = { plain: ['#26272a', '#3a3b3f'], andesite: ['#4a5159', '#6b747d'], copper: ['#8a5434', '#b87a4e'], brass: ['#8f7638', '#b08f45'], netherite: ['#3f303b', '#5d565d'] };
function packBand(d, x0, w, tier, bandTint) {
	tint(d, x0, 0, w, bandTint);
	for (let x = x0 + 1; x < x0 + w - 1; x++) { d.put(x, 11, LEATHER_LIGHT); d.put(x, 12, LEATHER); }
	const [m, hi] = METAL[tier].map(hex);
	for (const [cx, dir] of [[x0 + 1, 1], [x0 + w - 2, -1]]) {
		for (let i = 0; i < 4; i++) { d.put(cx + dir * i, 1, m); d.put(cx, 1 + i, m); }
		d.put(cx, 1, hi);
	}
}
function searchField(d, x, y, w) {
	rect(d, x, y, w, 10, hex('#1b1c1a'));
	rect(d, x, y, w, 1, hex('#0f100f')); rect(d, x, y, 1, 10, hex('#0f100f'));
	rect(d, x, y + 9, w, 1, hex('#5a5d58')); rect(d, x + w - 1, y, 1, 10, hex('#5a5d58'));
}
/** A plain kit button of any size, edges taken from the sort button sprite. */
function button(d, x, y, w, h) {
	for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
		const sx = i === 0 ? 16 : i === w - 1 ? 31 : 17, sy = j === 0 ? 0 : j === h - 1 ? 11 : 1;
		d.put(x + i, y + j, at(widgets, sx, sy));
	}
}
const sortButton = (d, x, y) => blit(d, widgets, x, y, 16, 0, 16, 12);

/** A mounting-plate slot: andesite rim, dark leather inside. */
function plateSlot(d, x, y) {
	const rim = hex('#4a4d4a'), rimLight = hex('#8a8c86'), pad = hex('#2f241c'), padLight = hex('#3d2f24');
	rect(d, x - 1, y - 1, 18, 18, rim);
	rect(d, x, y, 16, 16, pad);
	rect(d, x + 1, y + 1, 15, 15, padLight);
	rect(d, x - 1, y + 16, 18, 1, rimLight); rect(d, x + 16, y - 1, 1, 18, rimLight);
}
/** The upgrade's on/off switch beside its plate (spec D23): a slot with the nub up and lit when on, down and dark when off. */
function toggle(d, x, y, on) {
	rect(d, x, y, 4, 9, hex('#1a1512'));
	rect(d, x + 1, y + 1, 2, 7, hex('#0f0d0b'));
	if (on) rect(d, x + 1, y + 1, 2, 3, hex('#c8a24a')); else rect(d, x + 1, y + 5, 2, 3, hex('#4a4d4a'));
}
/** A tab on the column's left edge, lit when its upgrade's settings are open. */
function tab(d, x, y, lit, tier) {
	const body = lit ? hex('#4a3d33') : hex('#2a221c'), edge = hex('#1a1512');
	rect(d, x, y, TAB + 1, 12, body);
	rect(d, x, y, TAB + 1, 1, edge); rect(d, x, y + 11, TAB + 1, 1, edge); rect(d, x, y, 1, 12, edge);
	if (lit) rect(d, x + 2, y + 4, 2, 4, hex(METAL[tier][1]));
}

// Icons: the ModelMaker renders shrunk to 16 px, background keyed out
const ICON = {
	base: 'zlhj1c', crafting: 'umfcg1', feeding: '14c0xb', magnet: 'gx81i1', tool_holder: 'e7nqqw', water: 'tu967t',
	lava: 'qq1x4u', stack_1: 'y5pmcj', stack_2: '539tqd', refill: 'm3vjcf', deposit: 'fqon77', void: 'txt2cv',
	compacting: '132428', bedroll: 'xjrju4', led: 'up7g09',
};
const SETTINGS = new Set(['crafting', 'feeding', 'magnet', 'tool_holder', 'water', 'lava', 'deposit', 'void', 'compacting', 'bedroll']);
/** Writes backpack/icons/<name>.png: the render cropped to the model, background keyed out, 64 px. The page draws it
 * over the 16 px slot at the screen's scale, as the game draws a 3D item model at GUI scale. */
const written = new Set();
function writeIcon(name) {
	if (written.has(name)) return;
	written.add(name);
	const file = fs.readdirSync(RENDERS).find((f) => f.endsWith(ICON[name] + '.png'));
	const img = readPng(fs.readFileSync(path.join(RENDERS, file)));
	const bg = at(img, 2, 2);
	const isBg = (c) => Math.abs(c[0] - bg[0]) + Math.abs(c[1] - bg[1]) + Math.abs(c[2] - bg[2]) <= 14;
	let x0 = img.w, y0 = img.h, x1 = 0, y1 = 0;
	for (let y = 0; y < img.h; y++) for (let x = 0; x < img.w; x++) if (!isBg(at(img, x, y))) {
		x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
	}
	const side = Math.max(x1 - x0, y1 - y0) + 1, cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, N = 64, out = canvas(N, N);
	for (let y = 0; y < N; y++) for (let x = 0; x < N; x++) {
		let r = 0, g = 0, b = 0, n = 0, t = 0;
		for (let j = 0; j < 4; j++) for (let i = 0; i < 4; i++) {
			const sx = Math.round(cx - side / 2 + (x + (i + 0.5) / 4) * side / N), sy = Math.round(cy - side / 2 + (y + (j + 0.5) / 4) * side / N);
			t++;
			if (sx < 0 || sy < 0 || sx >= img.w || sy >= img.h) continue;
			const c = at(img, sx, sy);
			if (!isBg(c)) { r += c[0]; g += c[1]; b += c[2]; n++; }
		}
		if (n) out.put(x, y, [r / n, g / n, b / n, 255 * n / t]);
	}
	fs.mkdirSync(path.join(OUT, 'icons'), { recursive: true });
	fs.writeFileSync(path.join(OUT, 'icons', name + '.png'), png(N, N, out.data));
}
const drawIcon = (labels, name, x, y, alpha = 1) => { writeIcon(name); labels.push({ icon: name, x, y, alpha }); };

// Settings panels: [width, height, draw(content origin)]
function settingsPanel(kind, tier) {
	if (kind === 'crafting') return [124, 22 + 54, (d, x, y, labels) => {
		for (let r = 0; r < 3; r++) for (let c = 0; c < 3; c++) slot(d, x + 8 + c * 18, y + 18 + r * 18);
		const ax = x + 8 + 54 + 6, ay = y + 18 + 26, arrow = hex('#6b6e6a');
		rect(d, ax, ay - 1, 12, 3, arrow);
		for (let i = 0; i < 6; i++) rect(d, ax + 12 + i, ay - 5 + i, 1, 11 - 2 * i, arrow);
		// the result box, as the Crafting Barrel's
		const bx = x + 124 - 8 - 26, by = y + 18 + 14;
		rect(d, bx, by, 26, 26, hex('#282a29')); rect(d, bx + 1, by + 1, 24, 24, hex('#626460'));
		rect(d, bx + 1, by + 24, 25, 1, hex('#969994')); rect(d, bx + 25, by + 1, 1, 24, hex('#969994'));
		labels.push({ text: 'Crafting', x: x + 62, y: y + 3, center: true });
	}];
	if (kind === 'lava' || kind === 'water') return [72, 22 + 54 + 12, (d, x, y, labels) => {
		// a recessed gauge, filled from the bottom, with tick marks
		const gx = x + 8, gy = y + 18, fill = kind === 'lava' ? 0.6 : 0.35;
		rect(d, gx - 1, gy - 1, 18, 54, hex('#282a29')); rect(d, gx, gy, 16, 52, hex('#1b1c1a'));
		const top = Math.round(gy + 52 * (1 - fill));
		const [deep, bright] = kind === 'lava' ? [hex('#9a4a22'), hex('#c06a2c')] : [hex('#2f4a63'), hex('#3f5f7a')];
		rect(d, gx, top, 16, gy + 52 - top, deep); rect(d, gx, top, 16, 2, bright);
		for (let t = 1; t < 4; t++) rect(d, gx + 11, gy + Math.round(52 * t / 4), 5, 1, hex('#969994'));
		rect(d, gx - 1, gy + 52, 18, 1, hex('#969994')); rect(d, gx + 16, gy - 1, 1, 54, hex('#969994'));
		// bucket in (top), bucket out (bottom), a small arrow between
		slot(d, x + 72 - 8 - 18 + 1, gy);
		slot(d, x + 72 - 8 - 18 + 1, gy + 36);
		const ax = x + 72 - 8 - 18 + 1 + 6, arrow = hex('#6b6e6a');
		rect(d, ax + 1, gy + 20, 3, 8, arrow);
		for (let i = 0; i < 4; i++) rect(d, ax - 1 + i, gy + 28 + i, 7 - 2 * i, 1, arrow);
		labels.push({ text: kind === 'lava' ? 'Lava Tank' : 'Water Tank', x: x + 36, y: y + 3, center: true });
		labels.push({ text: '38/64 buckets', x: x + 8, y: y + 18 + 56, small: true });
		return { bucketIn: [x + 72 - 8 - 18 + 1, gy], bucketOut: [x + 72 - 8 - 18 + 1, gy + 36] };
	}];
	// Filtered upgrades: the Create filter slot is the whole config (its own whitelist/deny mode decides allow or
	// deny), and on/off is the switch on the upgrade's slot, so the panel holds nothing else
	const FILTERED = { magnet: ['Magnet', 'Range 5 blocks'], feeding: ['Feeding', null], deposit: ['Deposit', null], void: ['Void', null], compacting: ['Compacting', null] };
	if (FILTERED[kind]) return [80, 22 + 18 + (FILTERED[kind][1] ? 16 : 4), (d, x, y, labels) => {
		slot(d, x + 8, y + 18);
		labels.push({ text: FILTERED[kind][0], x: x + 40, y: y + 3, center: true });
		labels.push({ text: 'Filter', x: x + 30, y: y + 19, small: true });
		labels.push({ text: 'Empty: all', x: x + 30, y: y + 27, small: true, dim: true });
		if (FILTERED[kind][1]) labels.push({ text: FILTERED[kind][1], x: x + 8, y: y + 40, small: true });
	}];
	if (kind === 'tool_holder') return [72, 22 + 36, (d, x, y, labels) => {
		for (let r = 0; r < 2; r++) for (let c = 0; c < 3; c++) slot(d, x + 10 + c * 18, y + 18 + r * 18);
		labels.push({ text: 'Tool Holder', x: x + 36, y: y + 3, center: true });
	}];
	if (kind === 'bedroll') return [80, 22 + 30, (d, x, y, labels) => {
		button(d, x + 8, y + 18, 64, 14);
		labels.push({ text: 'Bedroll', x: x + 40, y: y + 3, center: true });
		labels.push({ text: 'Sleep', x: x + 40, y: y + 21, center: true, small: true });
		labels.push({ text: 'Only at night', x: x + 40, y: y + 36, center: true, small: true, dim: true });
	}];
	return null;
}

/** One screen: tier, storage columns and rows, fitted upgrades (null = empty), the open one, band colour. */
function screen(file, tier, title, cols, rows, upgrades, open, bandTint = FABRIC_TINT) {
	const mainW = 14 + cols * 18, mainH = 22 + rows * 18;
	const colW = 30, colH = HEADER + 4 + upgrades.length * 18 + 4;
	const set = open ? settingsPanel(open, tier) : null;
	const colX = TAB, mainX = colX + colW + GAP, setX = mainX + mainW + GAP;
	const W = setX + (set ? set[0] : 0), topH = Math.max(mainH, colH, set ? set[1] : 0);
	const H = topH + GAP + 96;
	const d = canvas(W, H), labels = [];

	// upgrade column
	panel(d, colX, 0, colW, colH);
	packBand(d, colX, colW, tier, bandTint);
	upgrades.forEach((entry, i) => {
		const off = entry && entry.startsWith('!'), u = off ? entry.slice(1) : entry;
		const sx = colX + 5, sy = HEADER + 4 + i * 18;
		plateSlot(d, sx, sy);
		if (u) toggle(d, sx + 19, sy + 4, !off);
		if (u) drawIcon(labels, u, sx, sy, off ? 0.55 : 1); else drawIcon(labels, 'base', sx, sy, 0.3);
		if (u && SETTINGS.has(u)) tab(d, 0, sy + 2, u === open, tier);
	});

	// storage panel
	panel(d, mainX, 0, mainW, mainH);
	packBand(d, mainX, mainW, tier, bandTint);
	for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) slot(d, mainX + 8 + c * 18, 18 + r * 18);
	const sortX = mainX + mainW - 7 - 16, searchW = cols > 9 ? 80 : 48;
	sortButton(d, sortX, 1);
	searchField(d, sortX - 3 - searchW, 2, searchW);
	const bt = hex(bandTint), lum = (0.299 * bt[0] + 0.587 * bt[1] + 0.114 * bt[2]) * 200 / 255;
	const light = lum < 100;
	labels.push({ text: title, x: mainX + 6, y: 3, light });
	labels.push({ text: '↑', x: sortX + 3, y: 3, glyph: true }, { text: '↓', x: sortX + 8, y: 3, glyph: true });
	labels.push({ text: 'Search…', x: sortX - 3 - searchW + 3, y: 3, dim: true });

	// settings panel
	let extra = {};
	if (set) {
		panel(d, setX, 0, set[0], set[1]);
		packBand(d, setX, set[0], tier, bandTint);
		extra = set[2](d, setX, 0, labels) || {};
	}

	// inventory panel, centred under the storage panel
	const invX = mainX + Math.round((mainW - 176) / 2), invY = topH + GAP;
	blit(d, chest, invX, invY - 4, 0, 76, 176, 100);
	labels.push({ text: 'Inventory', x: invX + 8, y: invY + 4 });

	fs.writeFileSync(path.join(OUT, file + '.png'), png(W, H, d.data));
	fs.writeFileSync(path.join(OUT, file + '.json'), JSON.stringify({ w: W, h: H, light, labels }, null, 1));
	console.log('wrote', file, W, 'x', H);
	shots.push({ file, w: W, h: H, light, labels });
}
const shots = [];

screen('plain_27', 'plain', 'Backpack', 9, 3, ['bedroll', null], 'bedroll');
screen('andesite_45', 'andesite', 'Andesite Backpack', 9, 5, ['tool_holder', 'refill', 'led'], 'tool_holder');
screen('copper_63_blue', 'copper', 'Copper Backpack', 9, 7, ['magnet', 'feeding', 'refill', null], 'magnet', '#5e739b');
screen('brass_81', 'brass', 'Brass Backpack', 9, 9, ['crafting', 'magnet', '!feeding', 'tool_holder', 'water', 'led'], 'crafting');
screen('netherite_108', 'netherite', 'Netherite Backpack', 12, 9,
	['lava', 'water', 'crafting', 'magnet', 'feeding', 'tool_holder', 'stack_2', 'compacting'], 'lava');

// The preview page: each screen at 3x, text and item icons laid over it as the game draws them
const K = 3, esc = (t) => t.replace(/&/g, '&amp;').replace(/</g, '&lt;');
const CAPTIONS = {
	plain_27: ['Plain Backpack, 27 slots, 2 upgrade slots', 'Bedroll open: a Sleep button and a dim line saying why it can\'t sleep yet. One upgrade slot empty.'],
	andesite_45: ['Andesite Backpack, 45 slots, 3 upgrade slots', 'Tool Holder open: 6 tool slots, 3x2. Refill and the LED Light have no settings, so no tab; just their on/off switch.'],
	copper_63_blue: ['Copper Backpack, dyed blue, 63 slots, 4 upgrade slots', 'The band takes the dye. The Magnet\'s tab is lit and its panel is open: just the Create filter slot. The filter\'s own mode decides allow or deny; on/off is the switch on the upgrade\'s slot. Feeding, Deposit, Void and Compacting get the same panel.'],
	brass_81: ['Brass Backpack, 81 slots, 6 upgrade slots', 'Crafting open: 3x3 grid and result, like the Crafting Barrel. The Feeding Upgrade is switched off (switch down, icon dimmed).'],
	netherite_108: ['Netherite Backpack, 108 slots (12 wide), 8 upgrade slots', 'Lava Tank open: a recessed gauge, bucket in at the top, empty bucket out below.'],
};
const body = shots.map((sh) => {
	const items = sh.labels.map((l) => {
		if (l.icon) return `<img class="ic" src="backpack/icons/${l.icon}.png" style="left:${l.x * K}px;top:${l.y * K}px;opacity:${l.alpha}">`;
		const band = l.y === 3 && !l.dim && !l.glyph, cls = ['t', band ? (sh.light ? 'title light' : 'title') : l.glyph ? 'glyph' : l.dim ? 'dim' : l.text === 'Inventory' ? 'inv' : 'text', l.small ? 'small' : ''].join(' ');
		const pos = l.center ? `left:${l.x * K - 300}px;width:600px;text-align:center` : `left:${l.x * K}px`;
		return `<div class="${cls}" style="${pos};top:${l.y * K}px">${esc(l.text)}</div>`;
	}).join('\n      ');
	const [h, p] = CAPTIONS[sh.file];
	return `  <section>
    <h2>${h}</h2>
    <p>${p}</p>
    <div class="screen" style="width:${sh.w * K}px;height:${sh.h * K}px;background-image:url(backpack/${sh.file}.png)">
      ${items}
    </div>
  </section>`;
}).join('\n');
fs.writeFileSync(path.join(__dirname, 'backpack-preview.html'), `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Backpack screen (preview)</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=VT323&display=swap">
<style>
  :root { --bg: #23262a; --fg: #d6d8d4; --muted: #8f918b; }
  body { margin: 0; background: var(--bg); color: var(--fg); font: 15px/1.5 system-ui, sans-serif; padding: 24px; }
  h1 { font-size: 20px; margin: 0 0 4px; }
  h2 { font-size: 15px; margin: 0 0 4px; font-weight: 600; }
  p { margin: 0 0 12px; max-width: 90ch; color: var(--muted); }
  ul { color: var(--muted); max-width: 90ch; margin: 0 0 24px; padding-left: 20px; }
  section { margin-bottom: 40px; }
  .screen { position: relative; image-rendering: pixelated; background-repeat: no-repeat; background-size: 100% 100%; }
  .ic { position: absolute; width: 48px; height: 48px; }
  .t { position: absolute; font-family: VT323, monospace; font-size: 27px; line-height: 1; white-space: nowrap; }
  .t.small { font-size: 21px; top: 2px; }
  .title { color: #2b2724; top: 6px; }
  .title.light { color: #e6dee0; }
  .dim { color: #6a6d68; }
  .glyph { color: #fff; text-shadow: 3px 3px 0 #3f3f3f; font-family: system-ui, sans-serif; font-size: 22px; top: 4px !important; }
  .inv { color: #33352f; }
  .text { color: #d6d8d4; }
</style>
</head>
<body>
<h1>Backpack screen (preview)</h1>
<p>Built from the mod's real GUI kit textures, shown at 3x. Icons are the approved upgrade models.</p>
<ul>
  <li><b>Storage panel</b> in the middle: 9 wide, Netherite 12 wide. Its band is the pack's fabric (or dye) with a leather lower edge and tier-metal corner guards, and holds the title, the search field and our sort button.</li>
  <li><b>Upgrade column</b> on the left: the slots are mounting plates (andesite rim, leather inside). Each has an on/off switch beside it. Upgrades with settings get a tab on the left edge; the lit tab's panel is open.</li>
  <li><b>Settings panel</b> on the right: opens from the tab, one at a time; click the lit tab again to close it.</li>
  <li><b>Inventory panel</b> centred underneath, as on every screen.</li>
</ul>
${body}
</body>
</html>
`);
console.log('wrote backpack-preview.html');
