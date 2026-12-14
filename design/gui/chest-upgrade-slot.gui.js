// Preview of the chest upgrade slot moved into the chest's own screen (the separate upgrade popup goes).
// Builds composites from the mod's real GUI textures, band tinted the way GuiKit.tintBand does in game, with the
// upgrade item in the new slot and the Sort button in the band. Writes design/gui/chest-upgrade-slot/*.png for
// chest-upgrade-slot-preview.html. Usage: node chest-upgrade-slot.gui.js
const fs = require('fs');
const path = require('path');
const { readPng, png } = require('../emissive/pnglib.js');

const NS = 'comedymonkeysaddons';
const ASSETS = path.join(__dirname, '../../src/main/resources/assets', NS, 'textures');
const OUT = path.join(__dirname, 'chest-upgrade-slot');
fs.mkdirSync(OUT, { recursive: true });

const HEADER = 14, GAP = 4;
const TIERS = { copper: 0xC4764E, iron: 0xB0B2B2, gold: 0xD6B046, diamond: 0x68B8B2, netherite: 0x807478 };
const load = (p) => readPng(fs.readFileSync(path.join(ASSETS, p)));
const widgets = load('gui/widgets.png');

function canvas(w, h) {
  const data = new Uint8Array(w * h * 4);
  const c = {
    w, h, data,
    get: (x, y) => { const o = (y * w + x) * 4; return [data[o], data[o + 1], data[o + 2], data[o + 3]]; },
    put: (x, y, col) => {
      if (x < 0 || y < 0 || x >= w || y >= h) return;
      const o = (y * w + x) * 4; const a = (col[3] ?? 255) / 255;
      for (let i = 0; i < 3; i++) data[o + i] = Math.round(col[i] * a + data[o + i] * (1 - a));
      data[o + 3] = Math.max(data[o + 3], col[3] ?? 255);
    },
  };
  return c;
}
const at = (img, x, y) => { const o = (y * img.w + x) * 4; return [img.data[o], img.data[o + 1], img.data[o + 2], img.data[o + 3]]; };
function blit(dst, img, dx, dy, sx, sy, w, h) {
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const c = at(img, sx + x, sy + y);
    if (c[3]) dst.put(dx + x, dy + y, c);
  }
}
function tint(dst, x0, y0, w, colour) {
  const r = colour >> 16 & 255, g = colour >> 8 & 255, b = colour & 255;
  for (let y = y0 + 1; y < y0 + HEADER - 1; y++) for (let x = x0 + 1; x < x0 + w - 1; x++) {
    const o = (y * dst.w + x) * 4;
    dst.data[o] = dst.data[o] * r / 255; dst.data[o + 1] = dst.data[o + 1] * g / 255; dst.data[o + 2] = dst.data[o + 2] * b / 255;
  }
}

// The chest panel's own pieces, sampled from upgraded_chest.png (176 wide, panel 76 tall)
const chest = load('gui/upgraded_chest.png');
const SLOT = { x: 7, y: 17 }; // an 18x18 slot box in the source

/** A small panel in the kit's style: band, dark body, 4px corners from the chest panel, one slot. */
function pocket(dst, x0, y0, w, h, slotX, slotY) {
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const sx = x < 4 ? x : x >= w - 4 ? 176 - (w - x) : 40;
    const sy = y < HEADER ? y : y >= h - 4 ? 76 - (h - y) : 16;
    dst.put(x0 + x, y0 + y, at(chest, sx, sy));
  }
  blit(dst, chest, x0 + slotX - 1, y0 + slotY - 1, SLOT.x, SLOT.y, 18, 18);
}

function item(dst, name, x, y) {
  blit(dst, load(`item/${name}_chest_upgrade.png`), x, y, 0, 0, 16, 16);
}
function sort(dst, x, y) {
  blit(dst, widgets, x, y, 16, 0, 16, 12);
}

/**
 * A chest-style screen from its texture: the machine panel (w x h) with the inventory panel under it, plus an
 * upgrade pocket at the given side ('right', 'left') or a widened panel with the slot in an extra column ('column').
 */
function screen(file, tex, panelW, panelH, tier, mode) {
  const src = load(tex);
  const pocketW = 26, pocketH = 40;
  const extra = mode === 'column' ? 22 : 0;
  const side = mode === 'right' || mode === 'left' ? pocketW + GAP : 0;
  const W = panelW + extra + side, H = panelH + GAP + 96;
  const dst = canvas(W, H);
  const px = mode === 'left' ? side : 0;

  if (mode === 'column') {
    // The panel widened to the right: its own columns, then an extra strip of body, then its right edge
    for (let y = 0; y < panelH; y++) for (let x = 0; x < panelW + extra; x++) {
      // (column 5 is plain body, left of the first slot)
      const sx = x < panelW - 6 ? x : x >= panelW + extra - 6 ? x - extra : 5;
      dst.put(x, y, at(src, sx, y));
    }
    // A thin divider down the extra column's left side, in the slot edge colour
    const edge = at(chest, SLOT.x, SLOT.y);
    for (let y = HEADER + 3; y < panelH - 4; y++) dst.put(panelW - 4, y, edge);
    const sx = panelW + 1, sy = 18;
    blit(dst, chest, sx - 1, sy - 1, SLOT.x, SLOT.y, 18, 18);
    item(dst, tier, sx, sy);
  } else {
    blit(dst, src, px, 0, 0, 0, panelW, panelH);
  }
  const fullW = panelW + extra;
  tint(dst, px, 0, fullW, TIERS[tier]);
  sort(dst, px + fullW - 7 - 16, 1);

  // Inventory panel, centred under the machine panel
  const invLeft = px + Math.round((fullW - 176) / 2);
  blit(dst, src, invLeft, panelH + GAP, Math.round((panelW - 176) / 2), panelH + GAP, 176, 96);

  if (mode === 'right' || mode === 'left') {
    const x0 = mode === 'right' ? panelW + GAP : 0;
    pocket(dst, x0, 0, pocketW, pocketH, 5, 18);
    tint(dst, x0, 0, pocketW, TIERS[tier]);
    item(dst, tier, x0 + 5, 18);
  }
  fs.writeFileSync(path.join(OUT, file), png(W, H, dst.data));
  console.log('wrote', file, W, 'x', H, { panelLeft: px });
}

screen('a_right_3row.png', 'gui/upgraded_chest.png', 176, 76, 'gold', 'right');
screen('b_left_3row.png', 'gui/upgraded_chest.png', 176, 76, 'gold', 'left');
screen('c_column_3row.png', 'gui/upgraded_chest.png', 176, 76, 'gold', 'column');
screen('a_right_6row.png', 'gui/upgraded_chest_large.png', 176, 130, 'iron', 'right');
screen('a_right_large.png', 'gui/large_chest.png', 230, 184, 'diamond', 'right');
screen('a_right_crafting.png', 'gui/crafting_barrel.png', 300, 76, 'copper', 'right');

// The pocket's own texture for the mod (untinted; GuiKit.tintBand colours its band in game), on a 64x64 sheet.
// Must match UpgradePocket.WIDTH, HEIGHT, SLOT_X and SLOT_Y.
{
  const sheet = canvas(64, 64);
  pocket(sheet, 0, 0, 26, 40, 5, 18);
  fs.writeFileSync(path.join(ASSETS, 'gui/upgrade_pocket.png'), png(64, 64, sheet.data));
  console.log('wrote textures/gui/upgrade_pocket.png');
}
