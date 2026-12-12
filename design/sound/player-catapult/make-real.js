// Adds the Stage 2 real recipes (real-recipes.js) to player-catapult.cues.json, each at the level levels.js measured
// for its loudness target, and adds the candidate events the user compares on the board (group "Candidates").
// node make-real.js [--no-candidates]
const fs = require('fs');
const path = require('path');
const file = path.join(__dirname, 'player-catapult.cues.json');
const cues = JSON.parse(fs.readFileSync(file, 'utf8'));
const { recipes, candidates } = require('./real-recipes.js');
let levels = {};
try { levels = JSON.parse(fs.readFileSync(path.join(__dirname, 'levels.json'), 'utf8')); } catch (e) { /* first build */ }
const lvl = (id, r) => ({ ...r, level: levels[`${cues.namespace}.${id}`] ?? r.level ?? 0.5 });
for (const [id, ev] of Object.entries(cues.events)) if (ev.group === 'Candidates') delete cues.events[id];
for (const [id, r] of Object.entries(recipes)) {
  if (!cues.events[id]) throw new Error('real recipe for an unknown event: ' + id);
  cues.events[id].real = lvl(id, r);
}
if (!process.argv.includes('--no-candidates')) {
  for (const [id, c] of Object.entries(candidates)) {
    cues.events[id] = { subtitle: c.subtitle, group: 'Candidates', layers: cues.events[c.of].layers, real: lvl(id, c.real) };
  }
}
fs.writeFileSync(file, JSON.stringify(cues, null, 2) + '\n');
console.log('real recipes:', Object.keys(recipes).length, '+ candidates:', process.argv.includes('--no-candidates') ? 0 : Object.keys(candidates).length);
