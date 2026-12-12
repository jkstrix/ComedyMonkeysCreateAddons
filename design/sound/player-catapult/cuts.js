// Cuts the Spring Catapult's segments out of BigSoundBank recordings (all CC0) into named files under
// design/sound/sources/bigsoundbank/cuts/ (prefix sc_), so a recipe's `pick` list can name each take. Segments were
// found from each recording's onsets and loudness envelope (see player-catapult.md, Stage 2). SOURCES.md records them.
// node cuts.js
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');

const SRC = path.resolve(__dirname, '../sources/bigsoundbank');
const OUT = path.join(SRC, 'cuts');
const SR = 44100;
// name: [recording id, start s, end s]
const CUTS = {
  // A: a manual winch's pawl, one click per cut (the crank's own ratchet)
  sc_click_winch_1: ['0901', 2.29, 2.365], sc_click_winch_2: ['0901', 2.382, 2.457],
  sc_click_winch_3: ['0901', 2.823, 2.898], sc_click_winch_4: ['0901', 3.134, 3.205],
  // B: a strap ratchet tensioner's heavy single clicks
  sc_click_strap_1: ['1824', 0.082, 0.25], sc_click_strap_2: ['1824', 0.903, 0.995],
  sc_click_strap_3: ['1824', 2.743, 2.9], sc_click_strap_4: ['1824', 3.641, 3.8],
  // a large ratchet wrench swung hard: a run of 8-10 clicks that slows (the pawl lifting off the rack)
  sc_ratchet_burst_1: ['0795', 1.232, 1.47], sc_ratchet_burst_2: ['0795', 2.527, 2.74],
  sc_ratchet_burst_3: ['0795', 3.924, 4.15], sc_ratchet_burst_4: ['0795', 5.329, 5.53],
  // a manual metal roller shutter: steel slats clattering over the drum (the shuttle's rollers on the rail joints)
  sc_rattle_shutter_1: ['2470', 0.85, 1.85], sc_rattle_shutter_2: ['2470', 5.9, 7.0], sc_rattle_shutter_3: ['2470', 9.0, 10.0],
  // a rollercoaster car on steel rails (candidate B for the shot's roller roar)
  sc_coaster: ['1456', 9.0, 10.6],
  // a car's sliding door closing: rollers along the track (0.8 s), then the latch and slam, cut apart
  sc_roll_door_1: ['1277', 4.2, 4.985], sc_roll_door_2: ['1277', 11.18, 11.975], sc_roll_door_3: ['1277', 17.75, 18.545],
  sc_slam_door_1: ['1277', 4.985, 5.3], sc_slam_door_2: ['1277', 11.975, 12.3], sc_slam_door_3: ['1277', 18.545, 18.85],
  // short sharp swishes (whoosh 3, 7, 5)
  sc_whoosh_a: ['1795', 0, 0.91], sc_whoosh_b: ['1800', 0, 0.89], sc_whoosh_c: ['1797', 0, 0.54],
  // a small electric winch's start-stop runs (the boom's screw jack)
  sc_jack_1: ['0708', 0.15, 1.15], sc_jack_2: ['0708', 2.2, 3.95],
};

function decode(file) {
  const raw = execFileSync('ffmpeg', ['-loglevel', 'error', '-i', file, '-ac', '1', '-ar', String(SR), '-f', 'f32le', '-'], { maxBuffer: 1 << 28 });
  return new Float32Array(raw.buffer.slice(raw.byteOffset, raw.byteOffset + raw.length));
}
function writeWav(file, s) {
  const tmp = file + '.raw';
  fs.writeFileSync(tmp, Buffer.from(s.buffer, s.byteOffset, s.byteLength));
  execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'f32le', '-ar', String(SR), '-ac', '1', '-i', tmp, '-c:a', 'pcm_s16le', file]);
  fs.unlinkSync(tmp);
}
if (require.main === module) {
  fs.mkdirSync(OUT, { recursive: true });
  const cache = {};
  for (const [name, [id, t0, t1]] of Object.entries(CUTS)) {
    const all = (cache[id] = cache[id] || decode(path.join(SRC, id + '.ogg')));
    const s = all.slice(Math.floor(t0 * SR), Math.floor(t1 * SR));
    const fadeN = Math.min(Math.floor(0.015 * SR), s.length >> 2);
    for (let i = 0; i < fadeN; i++) s[s.length - 1 - i] *= i / fadeN;
    for (let i = 0; i < Math.min(64, s.length); i++) s[i] *= i / 64;
    writeWav(path.join(OUT, name + '.wav'), s);
  }
  console.log('cut', Object.keys(CUTS).length, 'segments into', OUT);
}
module.exports = { CUTS };
