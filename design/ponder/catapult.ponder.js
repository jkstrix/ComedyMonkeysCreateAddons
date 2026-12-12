// The Spring Catapult's Ponder structure -> src/main/resources/assets/comedymonkeysaddons/ponder/spring_catapult.nbt
//   node design/ponder/catapult.ponder.js
// White/light-grey checker plates (y 0) like the mod's other scenes; the camera's side is north (low z).
const fs = require('fs');
const path = require('path');
const { write, T } = require('./nbt.js');

const OUT = path.resolve(__dirname, '../../src/main/resources/assets/comedymonkeysaddons/ponder');
const MOD = 'comedymonkeysaddons';

function structure(name, sx, sy, sz, place) {
  const palette = [], index = new Map(), blocks = new Map();
  const state = (id, props = {}) => {
    const key = id + JSON.stringify(props);
    if (!index.has(key)) {
      index.set(key, palette.length);
      const v = { Name: T.str(id) };
      if (Object.keys(props).length) v.Properties = T.comp(Object.fromEntries(Object.entries(props).map(([k, x]) => [k, T.str(String(x))])));
      palette.push(T.comp(v));
    }
    return index.get(key);
  };
  // a later block at the same place replaces an earlier one (the motor sits in the plate)
  const set = (x, y, z, id, props, nbt) => {
    const b = { pos: T.list([T.int(x), T.int(y), T.int(z)]), state: T.int(state(id, props)) };
    if (nbt) b.nbt = T.comp(nbt);
    blocks.set(`${x},${y},${z}`, T.comp(b));
  };
  for (let x = 0; x < sx; x++)
    for (let z = 0; z < sz; z++)
      set(x, 0, z, (x + z) % 2 ? 'minecraft:light_gray_concrete' : 'minecraft:white_concrete');
  place(set);
  const root = T.comp({
    DataVersion: T.int(3955),
    size: T.list([T.int(sx), T.int(sy), T.int(sz)]),
    palette: T.list(palette),
    blocks: T.list([...blocks.values()]),
    entities: T.list([], 'compound'),
  });
  fs.writeFileSync(path.join(OUT, name + '.nbt'), write(root));
  console.log('wrote ' + name + '.nbt (' + blocks.size + ' blocks)');
}
const be = (id) => ({ id: T.str(id) });

// The Spring Catapult, 9 x 9: a Creative Motor in the plate turning the aiming shaft up into the Catapult Base, the
// Spring Cradle on it, 4 Launch Track laid east from the cradle at its height, a Hand Crank on the Base's west side for
// charging, and a button on the cradle's camera side to fire it.
structure('spring_catapult', 9, 8, 9, (set) => {
  set(4, 0, 4, 'create:creative_motor', { facing: 'up' }, be('create:creative_motor'));
  set(4, 1, 4, 'create:shaft', { axis: 'y', waterlogged: false }, be('create:simple_kinetic'));
  set(4, 2, 4, `${MOD}:catapult_base`, {}, be(`${MOD}:catapult_base`));
  set(4, 3, 4, `${MOD}:spring_cradle`, { facing: 'east', formed: false });
  for (let x = 5; x <= 8; x++) set(x, 3, 4, `${MOD}:launch_track`, { facing: 'east' });
  set(3, 2, 4, 'create:hand_crank', { facing: 'west', waterlogged: false }, be('create:hand_crank'));
  set(4, 3, 3, 'minecraft:stone_button', { face: 'wall', facing: 'north', powered: false });
});
