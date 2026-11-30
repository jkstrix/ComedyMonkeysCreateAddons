// Which block textures get an emissive map (NAME_s.png beside the texture), and how emissive-masks.js makes it.
// Keys are paths under textures/block (no .png); `texture` reads another texture's pixels. Only textures shown on a face
// while it gives off light get a map (a lit model, a lit part, a light's step), so nothing glows while it's switched off,
// and a face with a map declares no light of its own (design/models: `map:`), unless a renderer needs that to draw it
// full-bright (the lights' lenses). Faces that glow all over declare their light in the model instead, with no map.
//
// rule 'lava': this mod's lava/ember ramp (5a2a18 / 8a3a1e / a4521f / c06c2c / d08a3e), picked by hue 8-34 deg and
//   saturation >= 0.6 (grey steel and brass casings fall outside it), strength by brightness: V 90 -> 120 (crust),
//   V 208 -> 254 (bright vein); darker than V 90 stays off.
// rule 'levels': exact colours to strengths.
// params.step: a light's brightness step (LightKind.STEPS), dimming the whole map with it (emissive-masks.js `stepped`).
// fixups: explicit {x,y,a} / {x0,y0,x1,y1,a} overrides after the rule (none needed: the rules match the art exactly).
const STEPS = [1, 0.8, 0.5, 0.25];
const suffix = (step) => (step === 0 ? '' : '_' + Math.round(STEPS[step] * 100));

const config = {
  // ---- Magma Engines (lit model): the ember disc inside its trim ring, the exhaust mouths' glowing core ----
  magma_engine_glow_round: { rule: 'lava' },
  supercharged_magma_engine_glow_round: { rule: 'lava' },
  magma_engine_exhaust_lit: { rule: 'lava' },
  supercharged_magma_engine_exhaust_lit: { rule: 'lava' },
  // ---- Incinerator (lit model): the hob in its dark plate (its 5a2a18 halo faint), the embers on the back wall
  // (soot band faint) and the bed ----
  incinerator_top_lit: { rule: 'lava' },
  incinerator_ember: { rule: 'lava' },
  incinerator_ember_bed: { rule: 'lava' },
  // ---- Lava Generator: burning (light 9), and lava only sitting in the tank (light 4): its darker paint tops out at
  // 218 on the same ramp, so it glows less, as the block does ----
  lava_generator_glow: { rule: 'lava' },
  lava_generator_still: { rule: 'lava' },
  // ---- Wellspring (lava source models, light 9 always): the 2x2 dot of lava in each generator cap ----
  wellspring_cap_lava: { rule: 'lava' },
};

// ---- Electric Lights: every lens (lit part models, the Light Strip's and Edge Light's lit diffusers, Festoon bulbs)
// uses one glow texture, a copy per brightness step: white core 254, its paler rim 220, at full ----
for (let step = 0; step < STEPS.length; step++)
  config['light/glow_white' + suffix(step)] = { rule: 'levels', params: { colours: { ffffff: 254, e3e0dc: 220 }, step: STEPS[step] } };
// ---- the High-Bay Lamp's reflector, painted lit, shown only while it's on (a copy per step): its warm centre disc
// 254, the ring round it 190, the outer bell off ----
for (let step = 0; step < STEPS.length; step++)
  config['light/bell_inner_lit' + suffix(step)] = { rule: 'lava',
    params: { hueMin: 25, hueMax: 36, offBelow: 180, vLo: 187, aLo: 190, vHi: 207, aHi: 254, step: STEPS[step] } };

module.exports = config;
