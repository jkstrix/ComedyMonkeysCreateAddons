// Villager Nursery screen background, in the mod's GUI kit: the Villager Breeder's screen with everything left of the
// output grid (the parent slots, the two gauges and the food row) filled with the body's own pixels from its empty
// right-hand side, so the mottle matches. What's left is the 3 x 2 grid of six cradle slots, centred, with the two
// text lines under it. Each baby's growth is drawn by VillagerNurseryScreen as a bar over its slot.
// Layout constants: VillagerNurseryMenu (slots 62,18) and VillagerNurseryScreen.
// Writes design/gui/villager_nursery.png and the mod's textures/gui/villager_nursery.png (256 x 256, as the Breeder's).
// Usage: node villager-nursery.gui.js (after villager-breeder.gui.js)
const fs = require('fs');
const path = require('path');
const { readPng, png } = require('../emissive/pnglib.js');

const SRC = path.resolve(__dirname, '../../src/main/resources/assets/comedymonkeysaddons/textures/gui/villager_breeder.png');
const OUTS = [path.join(__dirname, 'villager_nursery.png'),
  path.resolve(__dirname, '../../src/main/resources/assets/comedymonkeysaddons/textures/gui/villager_nursery.png')];

const img = readPng(fs.readFileSync(SRC));
const w = img.w, h = img.h, px = Buffer.from(img.data), src = Buffer.from(img.data);
const copy = (sx, sy, dx, dy, cw, ch) => {
  for (let j = 0; j < ch; j++) for (let i = 0; i < cw; i++) {
    const s = ((sy + j) * w + sx + i) * 4, d = ((dy + j) * w + dx + i) * 4;
    src.copy(px, d, s, s + 4);
  }
};
// the Breeder's left-hand parts: parent slots 7..25 x 17..53, gauges 29..55 x 17..73, food 7..43 x 79..97
const BODY_X = 116; // the plain body right of the output grid (61..115), up to the edge at 174
copy(BODY_X, 16, 5, 16, 54, 84);

for (const out of OUTS) {
  fs.writeFileSync(out, png(w, h, px));
  console.log('wrote', out, w + 'x' + h);
}
