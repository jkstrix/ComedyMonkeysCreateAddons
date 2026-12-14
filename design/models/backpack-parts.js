// Splits the Backpack's ModelMaker exports (whole pack groups, java_block, place "keep") into the part models the
// renderers draw, one colour channel per part (spec D48, D68, D86):
//   fabric  - the technical fabric and its seams: tinted by the dye (or the undyed grey)
//   zip     - the zips: tinted by the dye's zip colour
//   metal   - the tier hardware: tinted by the tier's metal
//   lens    - the LED lens: tinted by its dye (BackpackModel.lensTint), its texels left as painted (cool white)
//   (none)  - leather, mesh, lining, canvas: drawn as painted
// Fabric, zip and metal texels are turned into a neutral light grey that keeps every texel's light and shade relative
// to the material's field colour, so tint * texel gives back exactly the approved colours (undyed: unchanged).
// The tint the code must use is round(target * 255 / BASE), BASE per channel below (BackpackColours / BackpackParts).
// The specular maps are copied without any glow: the lens is drawn full-bright in its dye's colour while the LED is on,
// and a map's glow would shine white (the texture's colour) and stay lit when the LED is off.
//
// Usage: node backpack-parts.js <export folder (assets/comedymonkeysaddons inside)> <mod resources folder>
const fs = require('fs');
const path = require('path');
const { readPng, png } = require('../emissive/pnglib.js');

const [SRC, RES] = process.argv.slice(2);
const NS = 'comedymonkeysaddons';
const IN = path.join(SRC, 'assets', NS);
const OUT_MODELS = path.join(RES, 'assets', NS, 'models/block/backpack');
const OUT_TEX = path.join(RES, 'assets', NS, 'textures/block/backpack');

// Field colours as painted, and the neutral grey each channel is exported at
const FIELD = { fabric: [0x7c, 0x7f, 0x79], zip: [0x3c, 0x42, 0x4a], metal: [0x8f, 0x76, 0x38] };
const BASE = { fabric: 0xc8, zip: 0xc0, metal: 0xa0 };

/** Which part a face goes to: [part, channel], or null to leave it out. */
function assign(name, face) {
	if (name.startsWith('wrench_') && name !== 'wrench_loop') return null; // Create's own Wrench is drawn in game
	if (name.startsWith('ref_')) return null;
	if (name === 'body_core') return face === 'north' || face === 'south' ? ['body_plain', null] : ['body', 'fabric'];
	if (name === 'lid_panel') return face === 'north' ? ['lid_lining', null] : ['lid', 'fabric'];
	if (/^body_side_|^strap_(root|top|upper|mid|lower)_|^strap_back_|^pad_/.test(name)) return ['body', 'fabric'];
	if (/^base_|^strap_end_|^wrench_loop$|^handle_bar$/.test(name)) return ['body_plain', null];
	if (/_leather$/.test(name)) return ['handle_feet', null];
	if (/^rivet_/.test(name)) return ['rivets', 'metal'];
	if (/^rail_|^handle_anchor_(left|right)$/.test(name)) return ['brass_trim', 'metal'];
	if (/^skid_rail_/.test(name)) return ['netherite_trim', 'metal'];
	if (/^zip_|^pocket_zip$/.test(name)) return ['lid_zip', 'zip'];
	if (/^pull_/.test(name)) return ['lid_pulls', 'metal'];
	if (/^guard_/.test(name)) return ['lid_guards', 'metal'];
	if (/^patch_/.test(name)) return ['lid_patches', null];
	if (/^bedroll_buckle_/.test(name)) return ['bedroll_buckles', 'metal'];
	if (/^bedroll_/.test(name)) return ['bedroll', null];
	if (/^beacon_(bezel|cap)$/.test(name)) return ['led', 'metal'];
	if (name === 'beacon_lens') return ['led_lens', 'lens'];
	throw new Error('No part for ' + name);
}

/** One export: its model split into parts, its texture neutralised where tinted, written under form/. */
function split(exportName, form, texName) {
	const model = JSON.parse(fs.readFileSync(path.join(IN, 'models/block', exportName + '.json'), 'utf8'));
	const tex = readPng(fs.readFileSync(path.join(IN, 'textures/block', exportName + '.png')));
	const scale = tex.w / 16;
	const parts = {};
	let clipped = 0;
	const done = new Set();
	for (const element of model.elements) {
		for (const [face, data] of Object.entries(element.faces)) {
			const where = assign(element.name, face);
			if (!where) continue;
			const [part, channel] = where;
			const into = (parts[part] ??= { channel, elements: new Map() });
			if (into.channel !== channel) throw new Error(part + ' mixes channels');
			let copy = into.elements.get(element.name);
			if (!copy) {
				copy = { ...element, faces: {} };
				into.elements.set(element.name, copy);
			}
			copy.faces[face] = channel ? { ...data, tintindex: 0 } : { ...data };
			// (the lens keeps its painted texels: lensTint is worked out against them)
			if (!channel || channel === 'lens') continue;
			// neutralise the face's texels (once each)
			const [u0, v0, u1, v1] = data.uv;
			const x0 = Math.round(Math.min(u0, u1) * scale), x1 = Math.round(Math.max(u0, u1) * scale);
			const y0 = Math.round(Math.min(v0, v1) * scale), y1 = Math.round(Math.max(v0, v1) * scale);
			for (let y = y0; y < y1; y++) for (let x = x0; x < x1; x++) {
				const key = x + ',' + y;
				if (done.has(key)) continue;
				done.add(key);
				const o = (y * tex.w + x) * 4;
				// fabric and zip per channel; metal by brightness (brass's tiny blue would blow out its highlights)
				const lum = (c) => 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2];
				const grey = channel === 'metal' ? lum([tex.data[o], tex.data[o + 1], tex.data[o + 2]]) / lum(FIELD.metal) : 0;
				for (let c = 0; c < 3; c++) {
					const v = channel === 'metal' ? grey * BASE.metal : tex.data[o + c] * BASE[channel] / FIELD[channel][c];
					if (v > 255.5) { clipped++; if (clipped < 6) console.log('clip', channel, element.name, face, c, tex.data[o + c], Math.round(v)); }
					tex.data[o + c] = Math.min(255, Math.round(v));
				}
			}
		}
	}
	const texId = `${NS}:block/backpack/${texName}`;
	fs.mkdirSync(path.join(OUT_MODELS, form), { recursive: true });
	fs.mkdirSync(OUT_TEX, { recursive: true });
	for (const [part, { channel, elements }] of Object.entries(parts)) {
		const out = {
			parent: 'block/block',
			render_type: 'minecraft:cutout',
			ambientocclusion: false,
			textures: { 0: texId, particle: texId },
			elements: [...elements.values()],
		};
		fs.writeFileSync(path.join(OUT_MODELS, form, part + '.json'), JSON.stringify(out, null, '\t') + '\n');
		console.log(`${form}/${part}: ${out.elements.length} elements${channel ? ', tinted ' + channel : ''}`);
	}
	fs.writeFileSync(path.join(OUT_TEX, texName + '.png'), png(tex.w, tex.h, tex.data));
	fs.copyFileSync(path.join(IN, 'textures/block', exportName + '_n.png'), path.join(OUT_TEX, texName + '_n.png'));
	// the specular map without glow (emission is alpha under 255, LabPBR)
	const specular = readPng(fs.readFileSync(path.join(IN, 'textures/block', exportName + '_s.png')));
	for (let i = 3; i < specular.data.length; i += 4)
		if (specular.data[i] > 0 && specular.data[i] < 255)
			specular.data[i] = 255;
	fs.writeFileSync(path.join(OUT_TEX, texName + '_s.png'), png(specular.w, specular.h, specular.data));
	console.log(`${texName}.png written (${clipped} channel values clipped)`);
}

split('backpack_placed', 'placed', 'placed');
split('backpack_worn', 'worn', 'worn');
split('backpack_worn_harness', 'worn_harness', 'worn_harness');
