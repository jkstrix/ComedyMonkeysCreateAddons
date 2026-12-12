// Writes the Spring Catapult's approved sounds as comedymonkeysaddons:spring_catapult.<id>, with subtitles, every take
// and each event's range (attenuation_distance, from player-catapult.md).
//   node export-game.js --preview   -> design/sound/player-catapult/preview-pack (ModelMaker's sound preview reads it;
//                                      the mod is untouched)
//   node export-game.js             -> the mod's src/main/resources (only when the user asks)
const fs = require('fs');
const path = require('path');

const MOD = 'comedymonkeysaddons', NS = 'spring_catapult';
const here = __dirname;
const preview = process.argv.includes('--preview');
const root = preview ? path.join(here, 'preview-pack') : path.resolve(here, '../../../src/main/resources');
const assets = path.join(root, 'assets', MOD);
const cues = JSON.parse(fs.readFileSync(path.join(here, 'player-catapult.cues.json'), 'utf8'));
if (cues.namespace !== NS) throw new Error('cue namespace is ' + cues.namespace);

// ranges in blocks (player-catapult.md): the shot carries 24 so people nearby notice a launch
const RANGE = { fire: 24, charge_full: 16, form: 16 };
const range = (id) => RANGE[id] || 12;

const outDir = path.join(assets, 'sounds', NS);
fs.rmSync(outDir, { recursive: true, force: true });
fs.mkdirSync(outDir, { recursive: true });
const soundsPath = path.join(assets, 'sounds.json');
let sounds = {};
try { sounds = JSON.parse(fs.readFileSync(soundsPath, 'utf8')); } catch (e) { if (!preview) throw e; }
for (const k of Object.keys(sounds)) if (k.startsWith(NS + '.')) delete sounds[k];

const lang = {};
for (const [id, ev] of Object.entries(cues.events)) {
  if (ev.group === 'Candidates') continue;
  const n = Math.max(1, ev.real?.variants || 1);
  const takes = [];
  for (let v = 1; v <= n; v++) {
    let src = path.join(here, 'real', `${id}_${v}.ogg`);
    if (v === 1 && !fs.existsSync(src)) src = path.join(here, 'real', `${id}.ogg`);
    if (!fs.existsSync(src)) throw new Error('missing real take: ' + src);
    fs.copyFileSync(src, path.join(outDir, `${id}_${v}.ogg`));
    takes.push({ name: `${MOD}:${NS}/${id}_${v}`, attenuation_distance: range(id) });
  }
  sounds[`${NS}.${id}`] = { subtitle: `subtitles.${MOD}.${NS}.${id}`, sounds: takes };
  lang[`subtitles.${MOD}.${NS}.${id}`] = ev.subtitle;
}
fs.writeFileSync(soundsPath, JSON.stringify(sounds, null, 2) + '\n');
console.log(`wrote ${Object.keys(lang).length} events to ${assets}`);
if (!preview) console.log('add these subtitles to en_us.json:\n' + JSON.stringify(lang, null, 2));
