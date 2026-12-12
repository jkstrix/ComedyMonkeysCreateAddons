# Sound Design: Spring Catapult

Status: **stage 3, sound keys in the rig's clips**. Real sounds approved by the user, 2026-12-12 ("perfect"), with the A picks: winch-pawl clicks, swish over roller-shutter clatter, sliding-door rollers with the shutter on top. The 20 cues are `add_sound` keys in the ModelMaker rig `spring_catapult_rig_2` (source: block), as `comedymonkeysaddons:spring_catapult.<id>`. The preview reads `preview-pack/` (written by `node export-game.js --preview`); the mod's sounds.json is untouched until the user asks (`node export-game.js`). Waiting on the user's listen in ModelMaker.
Real sounds: `real/` (mono 44.1 kHz OGG), built by `node <skill>/scripts/build-real.js player-catapult.cues.json ../sources real` from `real-recipes.js` (merged into the cue file by `make-real.js`). Cuts: `cuts.js`. Loudness: `levels.js` measures each take and sets its level for the target.
Sources: spec `design/specs/player-catapult.md` (D31), brief `design/briefs/player-catapult.md`, rig clips in
`C:\Users\bones\Documents\ModelMaker\spring_catapult_rig_2\spring_catapult_rig_2.modelmaker.json`.
Cue file: `player-catapult.cues.json` (namespace `spring_catapult`). Loudness follows `design/sound/staging.md`.

## Identity

- **Mechanical:** a steel boom on rubber rollers, a big coil spring wound back by a pawl ratchet, released all at once.
- **Emotional:** a cocked mousetrap: tense while you wind it, one violent snap, then a slightly embarrassed rattle home.
- **Movement:** the boom lifts on a screw-jack strut and settles with a small overshoot. The shuttle runs the length of the boom on metal rollers.

User direction (2026-12-12): *"ratchet noises and then a whoosh, with metallic rollers."*

## Signature sounds

1. **Pawl ratchet click:** steel tooth over steel rack. Every quarter-turn while charging, and the start of the fire sound.
2. **Ratchet release into whoosh:** the pawl lifts, the teeth rip past in a fast burst, and air tears behind the shuttle.
3. **Metallic roller rattle:** the shuttle's rollers over the boom's rail joints. Fast during the shot, slowing on the way back.
4. **Buffer slam:** the shuttle hitting the rubber tip buffers. A dull, heavy bump with a short steel ring.
5. **Screw-jack whir:** the strut lifting and lowering the boom.

The spring's "thwang" (D31) stays, but as a support layer under the whoosh rather than the lead.

## Personality to sound

| Trait | Sound |
|---|---|
| Tense while charging | dry, even clicks; a heavier click and a short ring at full charge |
| Violent on release | the sharpest attack in the set, on the release burst |
| Clumsy afterwards | a loose, slowing rattle and a final clunk as the shuttle settles |

## Events

### charge_click
**Purpose** · Tells the player the crank or shaft is winding the spring. Each click is one quarter-turn of charge.
**Sound Layers** · mechanical: pawl click · material: a steel tick · support: a faint creak of the spring taking load.
**Timing** · click 0 s, steel tick at 4 ms, creak 20–80 ms. About 80 ms in all.
**Variations** · 4 variants, pitch ±4%, volume ±10%. Pitch rises gently with charge (+0% to +12% from empty to full), so a player can hear how full it is.
**Implementation Notes** · One-shot on every quarter-turn of charge (D31). Rate-limited to one every 2 ticks, so a fast Create shaft makes a buzz, not a machine-gun. BLOCKS category. Quiet: about B+2 (-34 LUFS), 12 blocks.
**Source** · Rung 3: a manual winch's pawl clicks (BigSoundBank 0901, `sc_click_winch_1..4`). Rung 2: a Kenney creak under it. **Candidate B** on the board: a strap ratchet's heavier clicks (1824, `sc_click_strap`).

### charge_full *(proposal, not in D31)*
**Purpose** · Tells the player the spring is at 100% and more turning does nothing.
**Sound Layers** · mechanical: a final heavy pawl click and the pawl seating · material: a short steel ring · support: a spring creak.
**Timing** · click 0 s, thud 30 ms, ring 50–400 ms, creak 120–240 ms.
**Variations** · 2 variants, pitch ±3%.
**Implementation Notes** · One-shot once when charge reaches 100%. No repeat while it stays full. About B+5 (-31 LUFS), 16 blocks.
**Source** · Rung 3: a strap-ratchet click (1824). Rung 2: Kenney `impactMetal_medium` for the pawl seating, `impactBell_heavy` pitched up for the ring, `creak2`.

### fire
**Purpose** · The payoff: the spring lets go and the cradle's contents are thrown. Must be the loudest and most recognisable sound the block makes.
**Sound Layers** ·
- mechanical: the ratchet release (a 70-per-second tooth burst), then a faster roller rattle (110 per second) as the shuttle runs;
- motion: a rising whoosh, 400 → 1800 Hz;
- material: a steel clink off the rail; the spring "thwang" (a low, wobbling boing) under it;
- impact: the buffer slam (a heavy bump, 85 → 45 Hz) and a short steel ring.

**Timing** (cue at 0.03 s in the fire clip) ·
- anticipation, 0–70 ms: ratchet release burst;
- movement, 60–280 ms: whoosh with the roller rattle (70–170 ms) and thwang (70–570 ms);
- impact at 170 ms: buffer slam. In the clip that's 0.20 s, the frame the shuttle reaches the buffers;
- settle, 180–580 ms: the steel ring fades.

**Variations** · 3 variants, pitch ±5%. Volume and whoosh length scale with charge %: 25% charge plays at -6 dB with a shorter whoosh, 100% full. The release and slam always play, so even a weak shot reads as a shot.
**Implementation Notes** · One-shot on firing. BLOCKS category. Start/stop level, B+10 (-26 LUFS), heard to 24 blocks, so people nearby notice a launch. The launched player hears it from the cradle and then hears their own elytra wind (no extra sound follows them).
**Source** · Rung 3: the ratchet release is a large ratchet wrench swung hard (0795, `sc_ratchet_burst`), pitched up 1.25x. The whoosh is a sharp swish (whoosh-3 and whoosh-7, 1795 and 1800). The rollers are a metal roller shutter's clatter (2470), sped up 1.8x. Rung 2: the Juggernaut's large spring (`jug_spring_a/b`) for the thwang; Kenney `impactPunch_heavy` and `impactMetal_heavy` for the buffer slam. Rung 4: a synth sub thump under the slam, because the recorded impacts have no low end. **Candidate B** on the board: the Juggernaut's whooshes and a rollercoaster car on steel rails (1456) in place of the swish and the shutter.

### shuttle_return
**Purpose** · Tells the player the catapult is resetting; ready again once it stops.
**Sound Layers** · mechanical: a metallic roller rattle that speeds up (9 → 16 per second) and then slows (8 per second) as the shuttle rolls back down · material: a faint steel shimmer · settle: a soft thud and a pawl click as the shuttle seats.
**Timing** (cue at 0.5 s in the fire clip, 0.8 s long) · rattle 0–0.8 s; shimmer 0.3–0.6 s; thud 0.8 s, the frame the shuttle stops at 1.3 s in the clip; click 0.81 s.
**Variations** · 2 variants, pitch ±4%.
**Implementation Notes** · One-shot 0.5 s after each shot. About B+3 (-33 LUFS), 12 blocks. Ends before the 1 s cooldown (D23) runs out.
**Source** · Rung 3: a car's sliding door closing (1277): its rollers along the track run 0.8 s, then the latch, cut apart so the slam can sit quieter. The roller-shutter clatter (2470) goes on top for the metal, and a winch click (0901) for the pawl. **Candidate B** on the board: the roller shutter alone, ending on a Kenney punch.

### tilt_up *(proposal, not in D31)*
**Purpose** · Tells the player the boom is lifting to the wings angle (45°) because the cradle holds a winged player.
**Sound Layers** · mechanical: the screw-jack whir rising (130 → 240 Hz) with a light scrape · impact: a thud as the boom reaches its stop · settle: a small tick as the overshoot settles.
**Timing** (cue at 0.1 s in tilt_up) · whir 0–0.4 s, thud 0.4 s (the boom's overshoot at 0.5 s in the clip), tick 0.6 s.
**Variations** · 2 variants, pitch ±3%.
**Implementation Notes** · One-shot when the ramp starts changing angle (D35, about 0.5 s). About B+4 (-32 LUFS), 12 blocks.
**Source** · Rung 3: a small electric winch's start-stop runs (0708, `sc_jack_1/2`) for the screw jack. Rung 2: Kenney `impactPlate_heavy` for the stop. Rung 3: a winch click for the settle.

### tilt_down *(proposal, not in D31)*
**Purpose** · The boom dropping back to the flat angle (8°) when the cradle empties or holds a wingless payload.
**Sound Layers** · as tilt_up, with the whir falling (220 → 120 Hz) and a softer thud.
**Timing** · whir 0–0.42 s, thud 0.44 s.
**Variations** · 2 variants, pitch ±3%.
**Implementation Notes** · One-shot when the angle starts going down. About B+3 (-33 LUFS), 12 blocks. No preview clip; it plays tilt_up in reverse.
**Source** · As tilt_up, with the jack pitched down 0.85x and a softer plate.

### empty_clunk
**Purpose** · Tells the player a redstone pulse found nothing in the cradle (D31), so nothing was thrown and the charge was kept.
**Sound Layers** · mechanical: the release trigger clicking · impact: a dull, wooden-steel clunk · settle: a tiny tick.
**Timing** · click 0 s, clunk 20–180 ms, tick 160 ms.
**Variations** · 2 variants, pitch ±5%.
**Implementation Notes** · One-shot on an empty pulse, at most one a second. About B+4 (-32 LUFS), 12 blocks.
**Source** · Rung 3: a strap-ratchet click (1824) for the trigger. Rung 2: Kenney `impactPlate_heavy` pitched down 0.7x and low-passed for the clunk. Rung 3: a quiet winch click.

### form *(proposal, not in D31)*
**Purpose** · Confirms the Catapult Base, Spring Cradle and four Launch Tracks have joined into one machine.
**Sound Layers** · material: a steel clang and a heavy thud · mechanical: a short ratchet run (the boom locking on) · personality: a single spring boing as the coil settles.
**Timing** · clang and thud 0–0.4 s, ratchet 0.15–0.45 s, boing 0.48–0.88 s.
**Variations** · 1 variant.
**Implementation Notes** · One-shot when the multiblock forms. Staging ladder forming level, about B+12 (-24 LUFS), 16 blocks.
**Source** · Rung 2: the Juggernaut's anvil (`jug_anvil_1`) and Kenney `impactMetal_heavy` for the clang, `jug_spring_b` for the coil settling. Rung 3: the ratchet burst (0795) as the boom locks on.

## Stage 2 loudness (max momentary LUFS, measured)

| Event | Target | Ladder |
|---|---|---|
| fire | -26 | start/stop, B+10 |
| form | -24 | forming, B+12 |
| charge_full | -31 | pulse, B+5 |
| empty_clunk, tilt_up | -32 | pulse, B+4 |
| shuttle_return, tilt_down | -33 | pulse, B+3 |
| charge_click | -34 | pulse, B+2 |

Inside the fire sound the ratchet release peaks about 6 dB under the buffer slam, so it reads as ratchet, then whoosh, then slam, and not as just a slam (the first build had it 30 dB under).

## Left out

- **Slewing (turning the turret):** no sound, per D31's "no idle or running sound". Create's own shaft sounds cover the aiming shaft. If wanted, a quiet gear-rub under the staging bed could be added later; that needs the user's OK.
- **A flight sound following the player:** worn-gear rule; the player hears vanilla elytra wind once airborne.

## Clips

| Clip | Time (s) | Event |
|---|---|---|
| tilt_up | 0.1 | tilt_up |
| charge | 0.00, 0.25 … 3.75 (16 clicks) | charge_click |
| charge | 4.0 | charge_full |
| fire | 0.03 | fire (slam lands at 0.20, when the shuttle hits the buffers) |
| fire | 0.5 | shuttle_return (stops at 1.3, when the shuttle seats) |
| aim_sweep | none | none (slewing is silent) |

The charge clip squeezes 16 clicks into 4 s for the preview. In game a full charge is 16 turns, so 64 clicks spread over however long the crank or shaft takes (D21).
