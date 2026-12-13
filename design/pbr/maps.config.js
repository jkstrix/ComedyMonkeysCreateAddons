// Which block textures get LabPBR material maps from design/pbr/pbr-maps.js, and which house material (a ModelMaker
// PBR preset) each pixel is. Keys are paths under textures/block, no .png.
//
// regions: how to tell the materials apart in the texture.
//   { from: 'mask', map: { 'r,g,b': preset } } reads design/pbr/masks/<name>.png as a material mask: one flat value per
//     ModelMaker material (the catapult's are its 2.10.0 maps, as ModelMaker exported them; alpha carries emission). A value may be { classify: [...] } to
//     split a region painted with several real materials by colour (see pbr-maps.js classify).
//   { all: preset } one material over the whole texture.
// normals: false writes the _s only (no _n beside it).

// The ModelMaker materials of the Spring Catapult, as their 2.10.0 export wrote them into its maps (now design/pbr/masks)
const CATAPULT = {
  '115,235,0': 'house_steel', // steel (and the base's back)
  '102,235,0': 'house_steel_recess', // steel_dark
  '140,230,0': 'house_worked_iron{rough:0.2}', // iron: smoother after the in-game check (user, 2026-12-13)
  '38,10,45': 'house_andesite', // andesite
  '38,10,30': 'house_walnut', // walnut
  '25,10,0': 'house_rubber', // rubber
  '77,10,0': 'house_paint', // hazard bands
  // the base's "Base" material: steel plates with andesite edges painted on
  '102,10,0': { classify: ['house_steel', 'house_andesite'] },
};
// The height map at 0.4 of its range, as for the barrels: Aetheris draws it as real depth (user liked it in game, 2026-12-13)
const CATAPULT_DEPTH = 0.4;
const catapult = (normals) => ({ regions: { from: 'mask', map: CATAPULT }, normals, heightScale: CATAPULT_DEPTH });
// The Catapult Base's back plates have andesite frames painted round them, in the same ModelMaker material
const CATAPULT_BASE = { ...CATAPULT, '115,235,0': { classify: ['house_steel', 'house_andesite'] } };

module.exports = (opts = {}) => {
  // The user had the catapult's normal maps taken away on 2026-12-12; whether they come back is theirs to say
  const n = opts.catapultNormals !== false;
  const config = {};
  for (const t of ['catapult_base', 'launch_track', 'spring_cradle', 'spring_catapult_turret', 'spring_catapult_boom_front',
    'spring_catapult_boom_rear', 'spring_catapult_shuttle', 'spring_catapult_spring', 'spring_catapult_buffer_l',
    'spring_catapult_buffer_r', 'spring_catapult_strut_inner', 'spring_catapult_strut_outer'])
    config[t] = catapult(n);
  config.catapult_base = { regions: { from: 'mask', map: CATAPULT_BASE }, normals: n, heightScale: CATAPULT_DEPTH };
  config.crafting_barrel_board = { regions: { all: 'house_work_board' }, normals: true };
  config.crafting_barrel_diamond_stud = { regions: { all: 'house_diamond' }, normals: true };

  // The barrels' tier textures (Upgraded Barrel and Crafting Barrel share them) and the plain Crafting Barrel's copies of
  // vanilla's barrel: shiny metal, matte wood (user, 2026-12-13: "The metal on the barrel should be shiny"). Every colour
  // is named, so a repaint with a new shade stops the tool instead of guessing.
  // the barrel wood keeps its grain as relief, cut deep (user picked B, 2026-12-13: "the wood needs some texture too")
  const WOOD = 'house_walnut{grain:0.08,relief:0.7}';
  // Fixed in game under Aetheris (user, 2026-12-13: "too bumpy in game and shiny things aren't shiny enough", approved
  // after an in-game A/B): the height map at 0.4 of its range (relief at most ~1 px deep) and the metals smoother.
  const DEPTH = 0.4;
  const DARK_IRON = 'house_dark_iron{rough:0.25}', IRON = 'house_worked_iron{rough:0.2}', GOLD = 'house_gold{f0:255,rough:0.25}';
  const all = (hexes, preset) => Object.fromEntries(hexes.map((h) => [h, preset]));
  const BARREL_WOOD = all(['#141010', '#171211', '#191310', '#1a1412', '#1a1614', '#1d1612', '#241a14', '#2a1e16', '#2e2118',
    '#33251b', '#3b2a1f', '#4e3626', '#634532', '#6f4d36', '#45311f', '#5a3f2c'], WOOD);
  const FITTINGS = all(['#2f343b', '#3c424a'], DARK_IRON); // lock fittings, on every tier
  // knobs (user, 2026-12-13: "lets get the nobs some depth"): the front latch (the barrel's top texture faces the
  // player), the corner rivets of every banded face and the rivets on the side's middle hoop. Wood inside a rect stays.
  const CORNERS = [[0, 0], [15, 0], [0, 15], [15, 15]].map(([x, y]) => ({ rect: [x, y, x, y], mode: 'dome' }));
  const LATCH = { netherite: [5, 5, 10, 9] };
  function BARREL_KNOBS(tier, face) {
    if (face === 'top_open') return [];
    const k = [...CORNERS];
    if (face === 'top') k.push({ rect: LATCH[tier] || [6, 6, 9, 9] });
    if (face === 'side') for (const x of [2, 7, 12]) k.push({ rect: [x, 7, x, 7], mode: 'dome' });
    return k;
  }
  const TIER_METAL = {
    copper: all(['#5e3823', '#7a4a2e', '#8a5434', '#9c5f3a', '#b87a4e'], 'house_copper{f0:255,rough:0.25}'), // its own colour as the metal: LabPBR copper went pale pink-grey
    iron: all(['#2a2f35', '#363b42', '#4a5059', '#555b63', '#5f656e', '#767b82'], IRON),
    gold: all(['#6e5a2a', '#8f7638', '#9c8240', '#b08f45', '#c9a75a'], GOLD), // own colour (LabPBR gold went olive)
    diamond: { ...all(['#24282d', '#4a5059', '#5f656e'], DARK_IRON), ...all(['#4f8a96', '#6fb7c4'], 'house_diamond') },
    netherite: all(['#241e1f', '#31292a', '#3a3233', '#443a3b', '#5d5052'], 'house_netherite{rough:0.3}'),
  };
  for (const [tier, metal] of Object.entries(TIER_METAL))
    for (const face of ['top', 'top_open', 'side', 'bottom'])
      config[`upgraded_barrel_${tier}_${face}`] = { regions: { colours: { ...BARREL_WOOD, ...FITTINGS, ...metal } }, normals: true,
        knobs: BARREL_KNOBS(tier, face), heightScale: DEPTH };
  const VANILLA_BARREL = {
    ...all(['#2f1f09', '#38260c', '#463112', '#553a1f', '#5a4424', '#614b2e', '#664d28', '#6b5332', '#70522e', '#785836',
      '#7a5a34', '#805e36', '#82613a', '#886539', '#8b673c', '#997140'], WOOD),
    ...all(['#28221c', '#302c29', '#453f3b'], 'house_dark_iron{f0:230,rough:0.25}'), // the hoops: bare iron (user, 2026-12-13)
    ...all(['#5b5b5b', '#7a7a7a'], IRON), // the lid's latch
  };
  for (const face of ['top', 'top_open', 'side', 'bottom'])
    config[`crafting_barrel_plain_${face}`] = { regions: { colours: VANILLA_BARREL }, normals: true,
      knobs: face === 'top' ? [{ rect: [3, 8, 4, 9] }] : [], heightScale: DEPTH };
  // the Gold tier's corner caps: 1.5 px cubes, each face the texture's top-left 2x2, rounded off as one plate
  config.crafting_barrel_gold_cap = { regions: { all: GOLD }, normals: true, knobs: [{ rect: [0, 0, 1, 1] }], heightScale: DEPTH };
  config.crafting_barrel_board.heightScale = DEPTH;
  config.crafting_barrel_diamond_stud.heightScale = DEPTH;
  return config;
};
