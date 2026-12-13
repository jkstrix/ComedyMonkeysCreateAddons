// Crafting Barrel (design/briefs/crafting-barrel.md): a barrel lying on its side, lid forward, with a 3x3 work board on
// top inside a 1 px rim. Reuses the Upgraded Barrel's textures for lid, staves and back (plain: its own copies of
// vanilla's barrel); only the work board (and Diamond's studs) are new. Gold's corner caps use a copy of the Gold
// chest's metal texture, made at generation time.
//
//   node design/models/crafting-barrel.gen.js <outRoot> [--preview]
//
// Writes <outRoot>/assets/comedymonkeysaddons/{models/block,textures/block}. With --preview, also writes
// crafting_barrel_<tier>_preview models with a sample recipe (iron pickaxe) lying in the grid, as the renderer will
// draw it (1 px above the board, level with the rim's top).
const fs = require('fs');
const path = require('path');
const { png, hash } = require('./process-box.lib.js');

const NS = 'comedymonkeysaddons';
const TIERS = ['plain', 'copper', 'iron', 'gold', 'diamond', 'netherite'];

// ---------------------------------------------------------------- the work board
// One board for every tier (user, 2026-12-13: "a uniform style on top, lighter so the items stand out").
// 16x16: 1 rim (hidden under the rim) + 4 cell + 1 groove + 4 + 1 + 4 + 1 rim. Even, light cells with a gentle
// mottle and no seams; dark grooves between them.
// Ash, not oak: same lightness, cooler hue, so planks and logs lying on it separate (texture review, 2026-12-13)
const BOARD = { lo: '#8f887a', mid: '#979080', hi: '#9f9888', groove: '#4e4a42' };
function workBoard() {
  const data = new Uint8Array(16 * 16 * 4);
  const rgb = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const line = x === 0 || y === 0 || x === 15 || y === 15 || x === 5 || x === 10 || y === 5 || y === 10;
    const r = hash(x, y, 7);
    const c = line ? BOARD.groove : r > 0.85 ? BOARD.hi : r < 0.15 ? BOARD.lo : BOARD.mid;
    const [R, G, B] = rgb(c); data.set([R, G, B, 255], (y * 16 + x) * 4);
  }
  return png(16, 16, data);
}

function stud() {
  const data = new Uint8Array(16 * 16 * 4);
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const c = (x + y) % 5 === 0 ? [0x8f, 0xc8, 0xd2] : (x * 3 + y) % 4 === 0 ? [0x4f, 0x8a, 0x96] : [0x6f, 0xb7, 0xc4];
    data.set([...c, 255], (y * 16 + x) * 4);
  }
  return png(16, 16, data);
}

// ---------------------------------------------------------------- the model
function textures(tier) {
  // the plain tier has its own copies of vanilla's barrel, so its hoops can shine without touching vanilla barrels
  // (user, 2026-12-13): design/models/crafting-barrel-plain/, copied from Minecraft 1.21.1
  if (tier === 'plain') return { front: `${NS}:block/crafting_barrel_plain_top`, front_open: `${NS}:block/crafting_barrel_plain_top_open`,
    side: `${NS}:block/crafting_barrel_plain_side`, back: `${NS}:block/crafting_barrel_plain_bottom` };
  const u = `${NS}:block/upgraded_barrel_${tier}`;
  return { front: `${u}_top`, front_open: `${u}_top_open`, side: `${u}_side`, back: `${u}_bottom` };
}

const face = (texture, uv, extra = {}) => ({ texture, uv, ...extra });
function elements(tier) {
  const els = [];
  // Body: the barrel on its side. Staves run front to back (side texture turned 90), lid in front, bottom end behind.
  els.push({ name: 'body', from: [0, 0, 0], to: [16, 15, 16], faces: {
    north: face('#front', [0, 1, 16, 16]),
    south: face('#back', [0, 1, 16, 16]),
    east: face('#side', [1, 0, 16, 16], { rotation: 90 }),
    west: face('#side', [1, 0, 16, 16], { rotation: 270 }),
    down: face('#side', [0, 0, 16, 16], { rotation: 90, cullface: 'down' }),
    up: face('#board', [0, 0, 16, 16]),
  } });
  els[0].faces.north.cullface = 'north'; els[0].faces.south.cullface = 'south';
  els[0].faces.east.cullface = 'east'; els[0].faces.west.cullface = 'west';
  // Rim: four strips, painted from the lid's edge (the metal frame, or vanilla's dark ring)
  const row = [0, 0, 16, 1], col = [0, 0, 1, 16];
  const rim = (name, from, to, outer) => {
    const f = {};
    for (const d of ['north', 'south', 'east', 'west']) f[d] = face('#front', d === 'north' || d === 'south' ? [from[0], 0, to[0], 1] : [0, 0, to[2] - from[2], 1]);
    f.up = face('#front', name.includes('north') || name.includes('south') ? row : [0, from[2], 1, to[2]]);
    f[outer].cullface = outer;
    if (outer === 'north') f.north = face('#front', [0, 0, 16, 1], { cullface: 'north' });
    if (outer === 'south') f.south = face('#back', [0, 0, 16, 1], { cullface: 'south' });
    f.up.cullface = 'up';
    return { name, from, to, faces: f };
  };
  els.push(rim('rim_north', [0, 15, 0], [16, 16, 1], 'north'));
  els.push(rim('rim_south', [0, 15, 15], [16, 16, 16], 'south'));
  els.push(rim('rim_west', [0, 15, 1], [1, 16, 15], 'west'));
  els.push(rim('rim_east', [15, 15, 1], [16, 16, 15], 'east'));
  const corners = [[0, 0], [15, 0], [0, 15], [15, 15]];
  if (tier === 'gold') // corner caps a quarter pixel proud, as the Gold chest's
    corners.forEach(([x, z], i) => els.push({ name: `cap_${i}`, from: [x - 0.25, 14.75, z - 0.25], to: [x + 1.25, 16.25, z + 1.25],
      faces: Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map((d) => [d, face('#cap', [0, 0, 2, 2])])) }));
  // a muted cyan stud, 1 px, on each rim corner (texture review: half a pixel didn't read); half a pixel tall so it
  // has depth (user, 2026-12-13: a 1-texel face can't be shaped by a normal map)
  if (tier === 'diamond')
    corners.forEach(([x, z], i) => els.push({ name: `stud_${i}`, from: [x, 16, z], to: [x + 1, 16.5, z + 1],
      faces: Object.fromEntries(['north', 'south', 'east', 'west', 'up'].map((d) => [d, face('#stud', [0, 0, 1, 1])])) }));
  return els;
}

function model(tier, open, items) {
  const t = textures(tier);
  const tex = { particle: t.side, front: open ? t.front_open : t.front, side: t.side, back: t.back,
    board: `${NS}:block/crafting_barrel_board` };
  // the caps have their own copy of the Gold chest's metal, so their material maps leave the Gold chests alone
  // (user, 2026-12-13)
  if (tier === 'gold') tex.cap = `${NS}:block/crafting_barrel_gold_cap`;
  if (tier === 'diamond') tex.stud = `${NS}:block/crafting_barrel_diamond_stud`;
  const els = elements(tier);
  if (items) { // preview only: what the renderer draws. Front = north; grid row 0 is the far side (south)
    const X = [13, 8, 3], Z = [13, 8, 3];
    items.forEach((it, i) => {
      if (!it) return;
      const cx = X[i % 3], cz = Z[Math.floor(i / 3)], k = `item${i}`;
      tex[k] = `minecraft:item/${it}`;
      els.push({ name: `item_${i}`, from: [cx - 1.75, 16, cz - 1.75], to: [cx + 1.75, 16, cz + 1.75],
        faces: { up: face(`#${k}`, [0, 0, 16, 16], { rotation: 180 }), down: face(`#${k}`, [0, 0, 16, 16]) } });
    });
  }
  return { parent: 'minecraft:block/block', textures: tex, elements: els };
}

// ---------------------------------------------------------------- write
const [outRoot, flag] = process.argv.slice(2);
if (!outRoot) throw new Error('usage: crafting-barrel.gen.js <outRoot> [--preview]');
const A = path.join(outRoot, 'assets', NS);
fs.mkdirSync(path.join(A, 'models/block'), { recursive: true });
fs.mkdirSync(path.join(A, 'textures/block'), { recursive: true });
for (const tier of TIERS) {
  for (const open of [false, true])
    fs.writeFileSync(path.join(A, `models/block/crafting_barrel_${tier}${open ? '_open' : ''}.json`), JSON.stringify(model(tier, open), null, 2));
  if (flag === '--preview')
    fs.writeFileSync(path.join(A, `models/block/crafting_barrel_${tier}_preview.json`),
      JSON.stringify(model(tier, false, ['iron_ingot', 'iron_ingot', 'iron_ingot', null, 'stick', null, null, 'stick', null]), null, 2));
}
fs.writeFileSync(path.join(A, 'textures/block/crafting_barrel_board.png'), workBoard());
fs.writeFileSync(path.join(A, 'textures/block/crafting_barrel_diamond_stud.png'), stud());
fs.copyFileSync(path.join(__dirname, '../../src/main/resources/assets', NS, 'textures/block/upgraded_chest_gold_metal.png'),
  path.join(A, 'textures/block/crafting_barrel_gold_cap.png'));
for (const face of ['top', 'top_open', 'side', 'bottom'])
  fs.copyFileSync(path.join(__dirname, 'crafting-barrel-plain', `barrel_${face}.png`), path.join(A, `textures/block/crafting_barrel_plain_${face}.png`));
