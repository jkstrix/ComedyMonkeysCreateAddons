// The Spring Catapult's real sounds (Stage 2): for each event, the recordings it's layered from and the few synth layers
// no recording covers. Rung 2: the Kenney packs and the Juggernaut's BigSoundBank cuts (jug_spring, jug_whoosh,
// jug_anvil). Rung 3: new BigSoundBank CC0 cuts from cuts.js (prefix sc_). `target` is the loudness the event sits at
// (max momentary LUFS), from the staging ladder (design/sound/staging.md); levels.js turns it into each recipe's `level`.
// Pitch is a resample factor applied after trim: 0.5 is an octave down.
// User direction (2026-12-12): "ratchet noises and then a whoosh, with metallic rollers".
const k = (stem, n, from = 0) => Array.from({ length: n }, (_, i) => `${stem}_${String(i + from).padStart(3, '0')}`);
const n = (stem, ids) => ids.map((i) => `${stem}_${i}`);
const WINCH = n('sc_click_winch', [1, 2, 3, 4]), STRAP = n('sc_click_strap', [1, 2, 3, 4]);
const BURST = n('sc_ratchet_burst', [1, 2, 3, 4]), SHUTTER = n('sc_rattle_shutter', [1, 2, 3]);
const ROLL = n('sc_roll_door', [1, 2, 3]), SLAM = n('sc_slam_door', [1, 2, 3]), JACK = n('sc_jack', [1, 2]);
const SWISH = ['sc_whoosh_a', 'sc_whoosh_b'], JUG_WHOOSH = n('jug_whoosh', [1, 2, 3, 4, 5, 6]), SPRING = ['jug_spring_a', 'jug_spring_b'];
const PUNCH = k('impactPunch_heavy', 5), PLATE = k('impactPlate_heavy', 5), METAL_H = k('impactMetal_heavy', 5), METAL_M = k('impactMetal_medium', 5);
const POST = { lowpass: 10000 };

// shared stacks
const release = (at = 0, gain = 6) => ({ pick: BURST, at, gain, pitch: 1.25, trim: [0, 0.12], fadeOut: 0.025 }); // the pawl lifts, the teeth rip past
const thwang = (at, gain) => ({ pick: SPRING, at, gain, trim: [0, 0.55], fadeOut: 0.25, highpass: 80 }); // the coil lets go
const slam = (at) => [
  { pick: PUNCH, at, gain: 0.5, pitch: 0.8, lowpass: 4000 }, // shuttle into the rubber buffers
  { pick: METAL_H, at: at + 0.01, gain: 0.3, pitch: 0.9, fadeOut: 0.2 }, // the boom rings
  // rung 4: a sub thump under the recorded impacts, which have no low end of their own
  { type: 'bump', at, gain: 0.2, f: 75, f2: 45, dur: 0.16 },
];
const fireWith = (whoosh, roll) => ({
  variants: 3, target: -26, vary: { pitch: 0.05, gain: 0.06, at: 0.003 }, post: POST,
  layers: [release(0), whoosh, roll, thwang(0.07, 0.3), ...slam(0.17)],
});

const recipes = {
  charge_click: {
    variants: 4, target: -34, vary: { pitch: 0.04, gain: 0.1, at: 0 }, post: POST,
    layers: [{ pick: WINCH, at: 0, gain: 1 }, { src: 'creak1', at: 0.02, gain: 0.1, pitch: 1.4, trim: [0, 0.08], fadeOut: 0.03 }],
  },
  charge_full: {
    variants: 2, target: -31, vary: { pitch: 0.03, gain: 0.06 }, post: POST,
    layers: [
      { pick: STRAP, at: 0, gain: 1 }, // the last, heaviest click
      { pick: METAL_M, at: 0.03, gain: 0.5, pitch: 0.9 }, // the pawl seats
      { src: 'impactBell_heavy_000', at: 0.05, gain: 0.12, pitch: 1.6, fadeOut: 0.25 }, // a short ring
      { src: 'creak2', at: 0.12, gain: 0.12, pitch: 1.2, trim: [0, 0.14], fadeOut: 0.05 },
    ],
  },
  // A: sharp swishes over a metal roller-shutter clatter
  fire: fireWith(
    { pick: SWISH, at: 0, gain: 1.6, trim: [0.16, 0.7], fadeOut: 0.12 },
    { pick: SHUTTER, at: 0.07, gain: 1.2, pitch: 1.8, trim: [0, 0.2], fadeOut: 0.03, highpass: 400 },
  ),
  shuttle_return: {
    variants: 3, target: -33, vary: { pitch: 0.04, gain: 0.06 }, post: POST,
    layers: [
      { pick: ROLL, at: 0, gain: 1, fadeIn: 0.05 }, // rollers along the track
      { pick: SHUTTER, at: 0.1, gain: 0.22, pitch: 1.2, trim: [0, 0.6], fadeIn: 0.1, fadeOut: 0.3, highpass: 600 }, // metal shimmer
      { pick: SLAM, at: 0.785, gain: 0.3, lowpass: 3000 }, // the shuttle seats
      { pick: WINCH, at: 0.81, gain: 0.5 }, // the pawl catches
    ],
  },
  tilt_up: {
    variants: 2, target: -32, vary: { pitch: 0.03, gain: 0.06 }, post: POST,
    layers: [
      { pick: JACK, at: 0, gain: 1, trim: [0.08, 0.55], fadeIn: 0.03, fadeOut: 0.08, lowpass: 5000 }, // the screw jack
      { pick: PLATE, at: 0.4, gain: 0.7, pitch: 0.8 }, // the boom reaches its stop
      { pick: WINCH, at: 0.6, gain: 0.3, pitch: 1.3 }, // the overshoot settles
    ],
  },
  tilt_down: {
    variants: 2, target: -33, vary: { pitch: 0.03, gain: 0.06 }, post: POST,
    layers: [
      { pick: JACK, at: 0, gain: 1, pitch: 0.85, trim: [0.08, 0.5], fadeIn: 0.03, fadeOut: 0.1, lowpass: 4500 },
      { pick: PLATE, at: 0.44, gain: 0.55, pitch: 0.7 },
    ],
  },
  empty_clunk: {
    variants: 2, target: -32, vary: { pitch: 0.05, gain: 0.06 }, post: POST,
    layers: [
      { pick: STRAP, at: 0, gain: 0.6 }, // the trigger trips
      { pick: PLATE, at: 0.02, gain: 1, pitch: 0.7, lowpass: 3000 }, // nothing to throw: a dull clunk
      { pick: WINCH, at: 0.16, gain: 0.2, pitch: 1.4 },
    ],
  },
  form: {
    variants: 1, target: -24, post: POST,
    layers: [
      { pick: n('jug_anvil', [1]), at: 0, gain: 0.45, pitch: 0.8, fadeOut: 0.3 },
      { pick: METAL_H, at: 0.02, gain: 1, pitch: 0.75 },
      release(0.15, 3), // the boom locks on
      { src: 'jug_spring_b', at: 0.48, gain: 0.45, trim: [0, 0.6], fadeOut: 0.25 }, // the coil settles
    ],
  },
};

// Candidates for the user to compare on the board (group "Candidates"): when two real sources are both plausible.
const candidates = {
  charge_click_b: { subtitle: 'Charge click, B: strap ratchet', of: 'charge_click',
    real: { ...recipes.charge_click, layers: [{ pick: STRAP, at: 0, gain: 1 }, recipes.charge_click.layers[1]] } },
  fire_b: { subtitle: 'Fire, B: rollercoaster rails and the Juggernaut whooshes', of: 'fire',
    real: fireWith(
      { pick: JUG_WHOOSH, at: 0, gain: 1.6, pitch: 1.3, trim: [0, 0.45], fadeOut: 0.12 },
      { src: 'sc_coaster', at: 0.05, gain: 1.2, pitch: 1.6, trim: [0, 0.3], fadeIn: 0.02, fadeOut: 0.05, highpass: 200 },
    ) },
  shuttle_return_b: { subtitle: 'Shuttle return, B: roller shutter only', of: 'shuttle_return',
    real: { ...recipes.shuttle_return, layers: [
      { pick: SHUTTER, at: 0, gain: 0.8, trim: [0, 0.8], fadeIn: 0.05, fadeOut: 0.25 },
      { pick: PUNCH, at: 0.8, gain: 0.5, pitch: 1.1 },
      { pick: WINCH, at: 0.81, gain: 0.5 },
    ] } },
};

module.exports = { recipes, candidates };
