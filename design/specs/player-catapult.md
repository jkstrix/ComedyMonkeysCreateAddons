# Spring Catapult: Systems Spec

Status: ready for development  ·  Quick read: [player-catapult.page.html](player-catapult.page.html)  ·  Related: [Clockwork Jetpack](clockwork-jetpack.md) (its wings open with J or a double-tap, D14 here)

## Concept
User, 2026-12-12: "multiblock create powered player catapult, should be able to be powered by a crank manually, when charged shoots the player at 30 degrees into the air if wearing wings. Shoots you stupid far think wind charge contraption levels of distance of boat launcher (look them up)". Later the same day: "it should always throw you at the perfect angle for distance, it doesn't enable flight early because for distance over 300 blocks you still need a jetpack or an elytra", and "only the load percentage effects distance".

Clarified: the **Spring Catapult** is an early-game Create multiblock, a launch ramp that turns like a turret. It charges a spring from any rotation (a Hand Crank is enough). A redstone pulse throws whatever is in its cradle at the best angle for distance: steep for someone wearing wings, almost flat for everything else. A player who opens their elytra in the air glides about 3,000 blocks. Without wings nothing goes much past 300 blocks, so it's no early substitute for flight. Only the charge decides how far a throw goes.

## Reference: vanilla launchers (researched 2026-12-12)
- **Wind charge launchers (1.21+):** dispensers fire wind charges at a player standing in a small chamber. Simple ones throw a player 40–60 blocks straight up; tuned ones reach ~165 blocks up in Survival (Mojira MC-278770). Elytra versions push the player while gliding and claim **thousands of blocks** of travel, one claiming 27k blocks. Boats and minecarts get only 3–5 blocks from wind charges (MC-273847).
- **Boat tower launchers (older):** a tall stack of boats is dropped onto water and the player rides the collision push up a tube, then opens an elytra at the top.
- **Physics we inherit:** an elytra loses about 1% of its speed a tick, so a launch carries roughly **100 × the launch speed in blocks per tick**, plus whatever the glide from the peak adds. 10 b/t ≈ 1,000 blocks, 30 b/t ≈ 3,000, 100 b/t ≈ 10,000.
- **Best angles at 30 b/t over flat ground** (simulated with vanilla drag, 2026-12-12):

  | Payload | 5° | 10° | 15° | 30° | Best |
  |---|---|---|---|---|---|
  | No wings (player or mob: 0.91 sideways, 0.98 vertical drag) | 331 out, 32 up | 328, 96 up | 322, 176 up | 289, 445 up | almost flat |
  | Boat (0.9 sideways drag, none vertical) | 299 out, 87 up | 295, 342 up | 290, 757 up | 260, **2,820 up** | almost flat |
  | Elytra | n/a | n/a | n/a | n/a | steep: height becomes glide, and the player steers |

- **Server limits:** at tens of blocks a tick the player outruns chunk generation in new land (600 b/s is ~40 chunks a second). Vanilla launchers hit the same wall. Land that's already been explored loads much faster.

## Decisions
| # | Area | Decision | Source |
|---|---|---|---|
| D1 | What it is | A multiblock player catapult | user, 2026-12-12 |
| D2 | Power | Create rotational power; a Hand Crank alone must be able to charge it | user, 2026-12-12 |
| D3 | Charge | It charges up, then fires | user, 2026-12-12 |
| D4 | Angle | **Revised by D34 (2026-12-12):** always the best angle for distance for what's in the cradle. (Was: a fixed 30°) | user, 2026-12-12; revised 2026-12-12 ("it should always throw you at the perfect angle for distance") |
| D5 | Wings | Made for players wearing wings (elytra glide). Without them nothing goes much past 300 blocks, so it doesn't bring flight early | user, 2026-12-12 |
| D6 | Distance | "Stupid far": the scale of the best vanilla wind charge and boat elytra launchers | user, 2026-12-12 |
| D7 | Distance target | A full charge carries a gliding player **~3,000 blocks**, flying level after opening the wings. 30 blocks/tick (600 b/s) is the starting launch speed; `max_launch_speed` is tuned in play to hit 3,000 at the wings angle (D35) | user, round 1; tuning note 2026-12-12 |
| D8 | Multiblock form | **Built from parts**, like Create's steam engine on a tank: a core block plus parts placed in a pattern; it forms when complete and shows a ghost of what's missing | user, round 1 |
| D9 | Charging | A charge meter fills with rotation, faster at higher RPM; a Hand Crank fills it in ~30 s of cranking. It fires at whatever charge it holds, and launch speed scales with charge. Charge is kept until fired. See D37: charge is the only thing that sets distance | user, round 1 |
| D10 | No wings | **Fires anyway.** At the flat angle a full shot skims a player or mob **~330 blocks** out, peaking ~70 up; the landing is usually fatal (revised numbers with D34; was ~400 up and ~300 out at 30°) | user, round 1; numbers 2026-12-12 |
| D11 | Pattern | **Launch ramp:** Launch Track blocks in a 1-wide line from a Spring Cradle; formed, it's a rail rising at the launch angle and what's in the cradle is shot up it (layout in D21) | user, round 2 |
| D12 | Boats | It can throw **boats**, with the players or mobs riding in them | user, round 2 ("redstone but can also fire boats with people/mobs in it") |
| D13 | Aim | **Turntable aim:** a shaft turns the catapult like Create's Turntable, so it faces any direction; the pitch is chosen automatically (D34) | user, round 2 |
| D14 | Wings don't open | The wings **don't open by themselves**: the player leaves as a cannonball and opens them (Jump in the air, as for any elytra; J or a double-tap for the Clockwork Jetpack). Miss it and it's like having no wings. The catapult looks at worn gear only to pick the angle (D34) | user, round 2; wing check for the angle 2026-12-12 |
| D15 | Ramp turning | **The whole ramp swings** round the Spring Cradle like a turret, drawn as one piece. A shaft from below turns it while spinning (Turntable speed rules); it holds aim when the shaft stops. Needs a clear circle of radius 5; a block in the way stops it, like a bearing | user, round 3 |
| D16 | Trigger and payload | **Redstone only** (rising edge). It throws **whatever is in the Spring Cradle**: a player, a mob, or a boat with its riders. Riders fire themselves with a lever or button by the cradle | user, round 3 |
| D17 | Boat flight | **Vanilla boat physics** once thrown: at the flat angle ~300 blocks out, peaking ~200 up. Water landings are safe; on land the boat smashes and riders take fall damage (vanilla rule). (At 30° a boat would have climbed ~2,800 blocks; D34 removes that) | user, round 3; numbers 2026-12-12 |
| D18 | Tier | **Early game, andesite:** andesite and iron only, no Breeze Rods | user, round 3 |
| D19 | Name | **Spring Catapult.** Parts: Catapult Base, Spring Cradle, Launch Track | user, round 4 |
| D20 | Never throws | Only **living entities and boats** (with riders). Never primed TNT, dropped items, projectiles, minecarts, falling blocks or other entities | user, round 4 |
| D21 | Layout | **Catapult Base** (the turntable: aiming shaft from below, charging shaft into any side) with the **Spring Cradle** on top and 4 **Launch Track** laid flat in a line from the cradle. Complete, it forms: the tracks go into the cradle's block entity and the renderer tilts them to the launch angle (D36) | proposed default P1, round 4 |
| D22 | Breaking | Breaking any part drops every part as items and empties the charge. A sneaking wrench unforms it back into blocks along the nearest of the four directions, if there's room | P2, round 4 |
| D23 | Charge amount | A full charge is **16 turns** of the charging shaft (Hand Crank at 32 RPM: 30 s; 256 RPM: under 4 s). Stress **4 SU per RPM** while charging, none when full | P3, round 4 |
| D24 | Shots | One shot empties the charge. **1 s cooldown** between shots. A pulse with nothing valid in the cradle doesn't fire and keeps the charge | P4, round 4 |
| D25 | Several at once | Every valid entity in the cradle's space is thrown together, all at the same speed and angle | P5, round 4 |
| D26 | Readouts | Engineer's Goggles: charge %, aim heading in degrees, launch angle, launch speed. Comparator on the cradle: charge 0–15. The spring visibly compresses as it charges | P6, round 4; angle added 2026-12-12 |
| D27 | Config (server) | `catapult.max_launch_speed` 30 b/t (0–100), `catapult.turns_per_charge` 16, `catapult.stress_per_rpm` 4, `catapult.cooldown_ticks` 20, `catapult.throw_mobs` true, plus the angles (D35) | P7, round 4 |
| D28 | Landing | Vanilla rules, no special protection: fall damage, elytra wall-impact damage at speed; the Nether roof and End void are the player's problem. Mobs killed by the landing drop loot like any fall (no XP) | P8, round 4 |
| D29 | Moving it | Doesn't fire while moved on a contraption or train (keeps its charge). Carry On can't pick up any part. Pistons can't push the parts | P9, round 4 |
| D30 | Recipes | Crafting table. Catapult Base = Andesite Casing + Shaft + Cogwheel. Spring Cradle = Andesite Casing + 2 Iron Sheets + 2 Andesite Alloy. Launch Track ×2 = 2 Andesite Alloy + Iron Sheet | P10, round 4 |
| D31 | Sounds | Staging ladder (design/sound/staging.md): a ratchet click every quarter-turn while charging, a heavy spring "thwang" plus a whoosh on firing, a dull clunk when a pulse finds the cradle empty. No idle or running sound | P11, round 4 |
| D32 | Teaching | One Ponder scene (build, aim, charge with a Hand Crank, fire with a button), JEI recipes, an advancement **"Stupid Far"** for landing 3,000 blocks from the catapult, game tests | P12, round 4 |
| D33 | Server safety | Launch velocity is set on the server; tested on a dedicated server (runServer) for "moved too quickly" kicks and chunk generation at max speed | P13, round 4 |
| D34 | Best angle | **Per payload, automatic.** Anyone in the cradle wearing an elytra or a Clockwork Jetpack (anything that lets them elytra-glide) gets the steep **wings angle**; everything else (wingless players, mobs, boats) gets the flat **ballistic angle**, their furthest | user, 2026-12-12 |
| D35 | Angle values | Server config numbers, not live maths: `catapult.angle_wings` **5°** (was 45°, revised by D40), `catapult.angle_ballistic` **8°**, tuned in play | P14, 2026-12-12; revised 2026-12-12 |
| D36 | Ramp follows the cradle | The ramp tilts to the right angle as soon as something steps or floats into the cradle (over ~0.5 s) and back when it leaves, so a redstone pulse fires at once with no delay | P15, 2026-12-12 |
| D37 | Only charge sets distance | **Charge % is the only thing that changes how far a throw goes.** The payload's weight or kind, how many are in the cradle, the RPM or power source, and the heading never change the launch speed. The angle (D34) only makes sure each kind of payload goes its furthest. Launch speed = charge × `max_launch_speed` | user, 2026-12-12 ("only the load percentage effects distance") |
| D38 | Mixed cradle | If any player in the cradle wears wings, everyone in it goes at the wings angle | P16, 2026-12-12 |
| D39 | Play-test changes | Boats always go at the ballistic angle, even with a winged player in them (D38 applies to everything else). The wooden shuttle is a seat: click the formed cradle empty-handed to sit, or with a boat to set one on it facing down the ramp; a shot throws them off it. The ramp is solid (it can be walked up like stairs). Aiming is geared 16:1 so a Hand Crank steers it finely (~12°/s) | user, 2026-12-12 (play-test) |
| D40 | Winged throws low and fast | At 45° a winged player went ~880 blocks up: too high. The wings angle is now **5°**, and a thrown winged player **keeps the throw's level speed until they open their wings, for 1 s at most** (vanilla air drag would otherwise take 9% a tick while they press jump). ~3,500 blocks, peaking ~60 up, however fast they react. The catapult still never opens their wings. Play-tested: a full charge flew (0,0) to (-3000,-3000), ~4,240 blocks; the user kept 30 b/t ("it's perfect") | user, 2026-12-12 ("throw you really fast ... much lower angle") |

## Open Questions
None. Rounds 1–4 and the angle round (2026-12-12) answered everything. The round 4 proposed defaults and P14–P16 were approved as sets.

Resolved: the boat-height worry (a vanilla boat climbing ~2,800 blocks at 30°) went away with the flat ballistic angle (D17, D34).

Handed on: the look (the turret base, the spring, the tilting track, how charge reads) goes to a voxel-art-director brief at `design/briefs/player-catapult.md`.

## Core Loop
1. Craft the three parts from andesite and iron; lay the Base, the Cradle on it and 4 Tracks in a line. It forms.
2. Turn the aiming shaft until the ramp points where you want to go (Goggles show the heading).
3. Crank it (or run any power into the side) until the spring is wound. More charge, further throw; nothing else matters.
4. Step into the cradle wearing an elytra. The ramp tilts up steep for you. Hit the button beside it.
5. You're flung up and away. Open your wings in the air and glide ~3,000 blocks. Without wings the ramp lies almost flat and skims you ~330 blocks, usually to your death.

## Behaviour / Rules
**Forming**
1. Pattern: Catapult Base; Spring Cradle directly on top; 4 Launch Track in a straight horizontal line from the cradle, at cradle height, in any of the four directions (D21). Missing parts show as a ghost when you look at an incomplete Base or Cradle (D8).
2. Formed, the tracks leave the world and live in the cradle's block entity. The ramp is drawn at the current launch angle and **has no collision**: you can't walk up it or stand on it, only the cradle is solid.
3. Unforming: break any part (everything drops, charge lost) or sneak-wrench the Base (back to blocks along the nearest cardinal direction, if there's room) (D22).

**Aiming**
4. A shaft into the Base from below turns the ramp like Create's Turntable: direction from the shaft's rotation, speed from its RPM. When the shaft stops, the ramp holds its heading (D13, D15).
5. The ramp sweeps a circle of radius 5 round the cradle, from cradle height up to 4 above (at the 45° wings angle the tip is ~3 up). A solid block in the sweep stops the turn at that angle, like a bearing hitting a block.
6. The pitch is never set by hand. The ramp tilts to the wings angle (45°) when a player wearing elytra-glide gear is in the cradle, to the ballistic angle (8°) for anything else, and rests at the ballistic angle when empty (D34–D36, D38).

**Charging**
7. A shaft into any side of the Base charges the spring: 16 turns for a full charge, at 4 SU per RPM, none once full (D23). Charge is saved with the block and kept until fired (D9).
8. Charge shows on Goggles, on a comparator (0–15) and as the spring compressing (D26).

**Firing**
9. A redstone rising edge on the Base or Cradle fires it, unless it's still in the 1 s cooldown (D16, D24).
10. It throws every living entity and boat (with riders) in the space above the cradle, all at once, at one speed and one angle (D16, D20, D25, D38). Nothing valid there: no fire, a clunk, charge kept. `catapult.throw_mobs` false limits it to players and boats carrying players.
11. Launch velocity = charge × `max_launch_speed` (30 b/t), along the heading at the current launch angle. Nothing else changes the speed (D37). The server sets it and syncs it to the client (D33). The charge empties.
12. After launch the entity follows its own vanilla physics: a player who opens their elytra glides (~3,000 blocks from a full charge); a player or mob without wings skims ~330 out, peaking ~70 up; a boat skims ~300 out (D10, D14, D17).
13. Landing is vanilla: fall damage, elytra impact damage, water landings safe (D28).

**Not firing**
14. While moved on a contraption or train it won't fire and keeps its charge. Carry On and pistons can't move its parts (D29).

## Progression
**Early game** (D18). You need andesite alloy, andesite casing, iron sheets and a cogwheel, all things you have soon after starting Create. A Hand Crank is enough to power it (D2).

Early, it's a toy: a boat skimmed onto a lake, a launcher for mobs, a fast (if fatal) way across a valley. Without wings nothing travels much past ~330 blocks (D5, D10), so it can't stand in for flight. The real payoff comes with an **elytra (End game)** or the Clockwork Jetpack: from then on it's a reusable ~3,000-block launch with no rockets, a fast-travel network if you build one at each base. That's the intended curve: cheap to build early, really useful later.

## Balance
- **Cost:** a handful of andesite alloy, 2 casings, iron sheets, a shaft and a cogwheel. Cheap on purpose.
- **Reward:** ~3,000 blocks of travel per shot with an elytra, refilled by 30 s of cranking. Elytra plus firework rockets go further and steer anywhere, but cost gunpowder. The catapult travels for free, and only from where you built it.
- **Risk:** firing without wings, or not opening them, is usually death (D10). Firing into unexplored land at max speed can leave you gliding over terrain that hasn't generated yet.
- **Overpowered check:** it doesn't replace rockets. You can't steer the launch, you need one at the start of every trip, and you still need an elytra to use it well. It does make firework rockets less needed for one-way trips between your own bases. That's accepted, and `max_launch_speed` lets servers tone it down.
- **Useless check:** without an elytra it's a ~330-block novelty. That's fine because the tier is cheap, and boats into water give a safe early use.
- **Early flight check:** the flat ballistic angle is the furthest anything wingless can go, ~330 blocks (D5). Build it early and you still need wings to travel with it.
- **Exploits and fixes:**
  - *Griefing (launching other players to their deaths):* it's redstone only and throws whatever stands in the cradle, so someone has to be lured onto it. Server claims protect bases. `throw_mobs` doesn't stop players being thrown; this is accepted as with any vanilla trap.
  - *TNT cannon:* primed TNT, items, projectiles, minecarts and falling blocks are never thrown (D20).
  - *Mob farm by launching:* mobs dying from the fall drop loot with no XP, the same as a vanilla drop tower (D28). It isn't faster than vanilla because each shot needs a charge and a 1 s cooldown (D24). This fits the rule to balance against vanilla farms.
  - *Wings-angle trick for mobs:* a winged player in the cradle tilts it steep for everyone (D38), so mobs thrown along with them go very high. The landing kills them either way; it adds nothing a drop tower doesn't.
  - *Duplicating parts:* the formed tracks live in the cradle's block entity and drop exactly once on breaking. Contraptions and Carry On can't move the parts (D29). Unforming needs room, so tracks can't vanish into occupied blocks (if there's no room, the wrench does nothing). Game tests cover it.
  - *Lag:* one ticking block entity; firing is a single velocity change. The real load is chunk generation when a player flies at 600 b/s into new land. It's capped by `max_launch_speed` and tested on a dedicated server (D33).
  - *Free power:* charging takes real stress (4 SU/RPM) and the catapult gives nothing back as power.

## Create Integration
| System | Interaction | Notes |
|---|---|---|
| Shafts and gears | Yes | Two inputs on the Base: charging from any side (4 SU/RPM while charging), aiming from below (Turntable rules) |
| Hand Crank | Yes, the headline | 30 s of cranking for a full charge (D2, D23) |
| Belts and depots | No | Nothing to process; items are never thrown (D20) |
| Contraptions | No | Won't fire while moved and keeps its charge. A formed ramp on a contraption would sweep unpredictably (D29) |
| Trains and elevators | No | Same rule as contraptions. Throwing a boat off a moving train isn't a goal |
| Logistics and packages | No | Items and packages are never thrown (D20) |
| Vaults, funnels, chutes | No | It has no inventory |
| Deployers, Mechanical Arms | No | Nothing to feed it. A deployer can't fire it; redstone does |
| Redstone, links, comparators | Yes | Redstone rising edge fires it (Redstone Links work). A comparator reads charge 0–15 |
| Display boards | No (for now) | Goggles and the comparator cover it; not asked for |
| Engineer's Goggles | Yes | Charge %, heading, launch angle, launch speed (D26) |
| Ponder | Yes | One scene: build, aim, charge, fire; shows the ramp tilting for a winged player (D32) |
| Turntable | Look and feel | Aim behaves like Create's Turntable (D13) |
| Wrench | Yes | Sneak-wrench unforms it (D22) |

## Technical Notes
- **Blocks:** `catapult_base`, `spring_cradle`, `launch_track`, each with its own BlockItem (Carry On needs one, but all three go on Carry On's blacklist via tag). None of the ids contain "create".
- **Block entities:** the Base (kinetic: two inputs, aim heading, charge, cooldown) and the Cradle (holds the formed tracks, current and target pitch, renders the ramp). Or one block entity on the Base that owns the cradle: the developer's choice, provided both parts drop correctly.
- **Two shafts on one block:** the Base takes aiming rotation from below and charging rotation from the sides as two separate kinetic inputs. That needs either a split kinetic block entity (like Create's Gearshift/Clutch pattern) or a hidden second block. Prototype it first: this is the riskiest part of the build.
- **Wing check (D34):** a player counts as winged if they could start elytra flight now: a glider-capable chest item (`ElytraItem.isFlyEnabled` / `canElytraFly`), a Clockwork Jetpack in either slot, or Curios elytra slots. Check every few ticks for the target pitch; the cradle space is the 1×2 above it.
- **Saved data:** charge (float), heading (float degrees), pitch (float), cooldown ticks, formed flag, stored track count. Sync charge, heading and pitch to clients for the renderer.
- **Launch:** server-side `setDeltaMovement` + `hurtMarked` on each entity (and the boat, whose riders come with it). Players need the motion packet sent. Teleport each entity to the cradle's top centre first, so every shot starts from the same place. Fire at the angle the ramp is aiming for, even if the tilt animation hasn't finished.
- **Anti-cheat:** the server's "moved too quickly" check allows for server-set velocity, but test it at max speed on a dedicated server (runServer + runClientOnServer).
- **Ramp sweep:** check the circle (radius 5, heights 0–4 above the cradle) for collision blocks each aim tick and stop at the last clear angle.
- **Config (server, `CMConfig`):** the D27 and D35 keys, synced to clients for the Goggles readout.
- **Data:** recipes (D30), loot tables (each part drops itself; the formed cradle drops its tracks), block tags (Carry On blacklist, wrench-pickable), lang with subtitles for each sound, the advancement (D32).
- **Advancement "Stupid Far":** record the launch point on the player when fired; grant it on landing (on ground or in water) 3,000+ blocks horizontally from it, in the same dimension. Clear the record on death or a dimension change.
- **Tests:** forming and unforming (with and without room), charge from a creative motor in N ticks, firing throws a test mob and not an item or primed TNT, launch speed depends on charge only (same speed for a mob, a boat, and two mobs at equal charge), the ballistic angle for an empty or wingless cradle and the wings angle with an elytra-wearing player, cooldown, breaking drops every part exactly once, the contraption rule.

# ONE MINUTE UNDERSTANDING
The Spring Catapult is a cheap andesite launch ramp you build from three parts. Crank a spring into it with any Create power (a Hand Crank works). Turn it to aim with a second shaft. A redstone pulse throws whatever stands in its cradle, always at the best angle for distance. If you're wearing an elytra it tilts up steep, and once you open your wings in the air you glide about 3,000 blocks. For anything without wings it lies almost flat and skims about 330 blocks. The charge is the only thing that sets how far. It throws mobs and boats with their riders, but never TNT or items.

# WHAT IT IS
A Create multiblock launch ramp (Catapult Base + Spring Cradle + 4 Launch Track) that turns like a turret and tilts itself to the best angle for what's in it. Rotation winds its spring and redstone releases it. It's built to throw elytra players as far as a vanilla wind charge launcher.

# WHY IT EXISTS
- A Create-powered answer to vanilla wind charge and boat elytra launchers.
- Rocket-free one-way fast travel between your bases.
- Early-game fun (boat skims into lakes, mob launching, Hand Crank showpieces) that never replaces flight.

# HOW PLAYERS USE IT
- Craft the Base, the Cradle and 4 Tracks; lay them out and it forms.
- Spin the aiming shaft until the Goggles show your heading.
- Crank or power the side shaft: more charge, further throw.
- Step into the cradle wearing an elytra; it tilts up. Press the button.
- Open your wings in the air and glide ~3,000 blocks.

# HOW IT FITS CREATE
- Two kinetic inputs: charge from the side, aim from below.
- Charging costs real stress (4 SU/RPM); a Hand Crank alone is enough.
- Aiming behaves like Create's Turntable.
- Redstone Links fire it; comparators read the charge; Goggles show charge, heading, angle and speed.
- Won't fire on contraptions or trains; has a Ponder scene.

# IMPORTANT RULES
- Fires only on a redstone rising edge.
- Throws living entities and boats with riders; never TNT, items, projectiles or minecarts.
- Charge % is the only thing that sets distance.
- Angle is automatic: 45° if anyone in it wears wings, else 8°.
- Never opens wings; you open them yourself in the air.
- One shot empties the charge; 1 s cooldown.
- Full charge = 16 shaft turns; 4 SU per RPM while charging.
- An empty cradle doesn't fire and keeps the charge.
- The formed ramp has no collision; only the cradle is solid.
- Landing is vanilla: fall and impact damage, water is safe.

# EDGE CASES
- **No wings:** it still fires, flat: ~330 out, ~70 up, usually fatal.
- **Forgot to open the elytra:** a steep cannonball arc; usually fatal.
- **Winged player plus mobs in the cradle:** all go at the wings angle.
- **Boat with riders:** flat, vanilla boat physics, ~300 out.
- **Broken while charged:** every part drops, charge lost, nothing duplicated.
- **Moved on a contraption or train:** won't fire, keeps its charge.
- **Unloaded chunk:** charge, heading and pitch are saved; nothing happens while unloaded.
- **Fired into new land at max speed:** chunks may lag behind; capped by config.
- **The Nether roof or End void:** vanilla consequences; no protection.
- **Wrench unform with no room:** does nothing.

# DEVELOPMENT CHECKLIST
- [ ] Blocks + BlockItems: Catapult Base, Spring Cradle, Launch Track (ids without "create")
- [ ] Multiblock forming check, ghost preview of missing parts, unforming (break + sneak-wrench, with the room check)
- [ ] Base kinetic block entity with two inputs (aim from below, charge from the sides): prototype first
- [ ] Charge logic: 16 turns, 4 SU/RPM while charging, 0 when full, saved
- [ ] Aim logic: Turntable speed rules, holds heading when stopped, sweep collision check (radius 5, height 0–4)
- [ ] Auto pitch: wing check on cradle occupants, target pitch 45°/8°, ~0.5 s tilt, mixed-cradle rule
- [ ] Firing: redstone rising edge, 1 s cooldown, entity filter (living + boats), teleport to the cradle, speed = charge × max only, server-set velocity + motion packet
- [ ] `throw_mobs` config gate
- [ ] Renderer: ramp tilting to the pitch and turning with the heading, spring compressing with charge, release animation
- [ ] Goggles tooltip: charge %, heading, angle, launch speed
- [ ] Comparator output 0–15
- [ ] Contraption/train: no fire, keep charge; Carry On blacklist tag; pistons can't push (PushReaction BLOCK)
- [ ] Config keys in `CMConfig` (D27, D35), synced
- [ ] Recipes (D30), loot tables (formed cradle drops its tracks), block tags, lang + subtitles
- [ ] Sounds: charging ratchet, firing thwang + whoosh, empty clunk (staging ladder)
- [ ] Advancement "Stupid Far" (record launch point, grant on landing ≥ 3,000 blocks away)
- [ ] Ponder scene (build, aim, charge with a Hand Crank, the tilt for a winged player, fire with a button); JEI recipes
- [ ] Game tests: forming/unforming, charge, entity filter (mob yes, item/TNT no), charge-only speed, auto pitch, cooldown, drops once, contraption rule
- [ ] Tune `max_launch_speed` so a level-flying elytra player lands ~3,000 blocks out at 45°
- [ ] Dedicated-server test at max speed: no "moved too quickly" kick, chunk generation load noted

# "IDIOT TEST"
- Three parts: Base, Cradle, four Tracks in a line.
- Any rotation winds the spring; a Hand Crank works.
- A shaft from below turns it to aim.
- Redstone fires it. Nothing else does.
- Only charge decides how far.
- Tilts itself: steep with wings, flat without.
- Open your elytra mid-air: ~3,000 blocks.
- No wings: ~330 blocks, then a hard landing.
- Throws mobs, players and boats. Never TNT or items.
- Andesite and iron. Early game, late-game payoff.

# COMPLETENESS SCORE
Gameplay: 95% (all rules set; launch feel and the 45°/8° angles need tuning in play) · World Integration: 90% (Nether roof and End void left to vanilla on purpose; chunk generation load untested) · Balance: 90% (max speed must be tuned to the 3,000-block target; the 600 b/s server load needs a dedicated-server test) · Progression: 95% (early build, elytra payoff, ~330-block cap without wings) · Automation: 90% (redstone and comparator covered; Display Boards deliberately out) · Edge Cases: 90% (the two-input kinetic Base needs a prototype before its edge cases are known) · **Overall Design Readiness: 90%** (the lowest areas: in-play tuning, a server load test and the two-shaft prototype)
