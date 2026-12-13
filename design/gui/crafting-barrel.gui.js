// Crafting Barrel screen backgrounds, built from the upgraded chest's own GUI textures so the two read as one family:
// the chest panel (grey band, tinted with the tier's colour in game, dark body, storage slots) widened to the right for
// the 3x3 grid, an arrow and the result slot, with the player's inventory panel centred under it.
// Writes src/main/resources/assets/<ns>/textures/gui/crafting_barrel{,_large}.png (512 x 256 sheets).
// Usage: node crafting-barrel.gui.js
const fs = require('fs');
const path = require('path');
const { readPng, png } = require('../emissive/pnglib.js');

const NS = 'comedymonkeysaddons';
const GUI = path.join(__dirname, '../../src/main/resources/assets', NS, 'textures/gui');
const W = 300, TW = 512, TH = 256, SRC_W = 176;
// Must match CraftingBarrelMenu
const GRID_X = 186, GRID_Y = 18, RESULT_X = 272, RESULT_Y = 36;

function build(source, rows, out) {
  const src = readPng(fs.readFileSync(path.join(GUI, source)));
  const H = 22 + rows * 18;
  const data = new Uint8Array(TW * TH * 4);
  const get = (x, y) => { const o = (y * src.w + x) * 4; return [src.data[o], src.data[o + 1], src.data[o + 2], src.data[o + 3]]; };
  const put = (x, y, c) => { const o = (y * TW + x) * 4; data[o] = c[0]; data[o + 1] = c[1]; data[o + 2] = c[2]; data[o + 3] = c[3] ?? 255; };
  const hex = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16), 255];

  // The panel: the chest's own columns on the left, its right edge on the right, its plain body repeated between
  for (let y = 0; y < H; y++)
    for (let x = 0; x < W; x++) {
      const sx = x < 170 ? x : x >= W - 6 ? x - (W - SRC_W) : 170 + ((x - 170) % 4);
      put(x, y, get(sx, y));
    }

  // Slot boxes in the chest's own colours
  const edge = get(7, 17), inside = get(8, 18), light = get(24, 34);
  const box = (x, y, size) => {
    for (let j = 0; j < size; j++)
      for (let i = 0; i < size; i++)
        put(x + i, y + j, i === 0 || j === 0 ? (i === size - 1 || j === size - 1 ? inside : edge)
          : i === size - 1 || j === size - 1 ? light : inside);
  };
  for (let r = 0; r < 3; r++)
    for (let c = 0; c < 3; c++)
      box(GRID_X - 1 + c * 18, GRID_Y - 1 + r * 18, 18);
  box(RESULT_X - 5, RESULT_Y - 5, 26);

  // The arrow from the grid to the result, in the body's lighter tone
  const ARROW = hex('#6b6e6a'), ARROW_DARK = hex('#2a2622');
  const ax = GRID_X + 54 + 4, ay = RESULT_Y + 8;
  const arrow = (dx, dy, c) => {
    for (let x = ax; x < ax + 12; x++) for (let y = ay - 2; y <= ay + 1; y++) put(x + dx, y + dy, c);
    for (let i = 0; i < 7; i++) for (let y = ay - 6 + i; y <= ay + 5 - i; y++) put(ax + 12 + i + dx, y + dy, c);
  };
  arrow(1, 1, ARROW_DARK);
  arrow(0, 0, ARROW);

  // The inventory panel, centred under the wide panel
  const invTop = H + 4, left = (W - SRC_W) / 2;
  for (let y = 0; y < 96; y++)
    for (let x = 0; x < SRC_W; x++)
      put(left + x, invTop + y, get(x, H + 4 + y));

  fs.writeFileSync(path.join(GUI, out), png(TW, TH, data));
  console.log('wrote', out, { W, H, invTop, left });
}

build('upgraded_chest.png', 3, 'crafting_barrel.png');
build('upgraded_chest_large.png', 6, 'crafting_barrel_large.png');
