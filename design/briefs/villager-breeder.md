# Design Brief: Villager Breeder (and the Baby Villager and Villager items)

New block and two new items. What they do is in `design/specs/villager-breeder.md`. It's a sister of the Animal Pen, Monster Cage and Fish Tank (the sealed process box), whose briefs are `design/briefs/animal-pen.md` and `monster-cage.md`.

## Hard Requirements

From the user:
- A sister of the pens and cages (spec D2): the same process-box shell.
- **"Cosy cottage room"** inside: walnut-boarded walls, a plank floor with a small rug, a **bunk bed along the back wall** (two stacked beds), and a **pantry shelf** showing the food (user, 2026-12-11).
- The two parents **stand about by day and sleep in the bunks at night** (spec D36).
- Flair: **"hearts and cheers"** at a birth: the parents celebrate. No prop for it; the bell idea is dropped (user, 2026-12-11).
- **"The inside should have animations for sleeping, breeding, birth and waking up"** (user, 2026-12-11).
- Opening: **screen only**. Nothing on the block moves when the screen opens (user, 2026-12-11).
- **"Replace the trough at the front"** with a **wicker baby basket**, and **"add a lamp or something, with pbr light"**: a **hanging lantern, lit at night**, moved **"to the right"** (user, 2026-12-11, after the first build).
- **"We should use kits where possible"** (user, 2026-12-11): the shell is the library's `glass_front_box` kit.
- Items: **Baby Villager = a swaddled bundle** with the baby's head peeking out. **Villager (jobless adult) = a rolled-up traveller's bedroll** with an adult's head and nose out of one end. Both are cloth, and **the cloth colour follows the biome type**. They are 3D item models (user, 2026-12-11; house rule `item-models-3d`).
- Dark, muted Create palette; light areas mid-grey at most; accents as trims (house style, visual-language doc).
- Previewed in **ModelMaker** before anything goes into the mod.

From the spec (the code contract to come; it reuses the pens' renderer pieces):
- The parents are **real villager entities** drawn by the renderer, scaled as the pens scale animals (`min(0.26, 0.4/size)`, so a villager stands 6.4 px tall). Floor surface at **y 2.5**.
- **Baby basket** in place of the family tray (user): x 3–13, z 1.75–3.75, linen bed at **y 2.75**. It shows 0–3 waiting **Baby Villager** items through the shared `TrayItems` helper, offset to the basket's bed. The output holds 6 babies.
- **Food shown** (0–3 items, like the pens' trough food), here on the pantry shelf.
- Shaft into the **back only**: the shared, frozen `cobble_generator_shaft` stub at x 6–10, y 6–10, z 12.5–14, in the kit's centred socket. Items go in and out on every face but the back; nothing may suggest only one face is a port.
- Full-cube shape, cutout shell. The lantern's glow is a PBR emissive (LabPBR) and full-bright at night (whether it also gives block light is to be decided in the code stage). Status lamp from the kit (family meanings: cyan running, amber output full, dark red short of food or parents, unlit no rotation).

## Asset Type

A block whose renderer draws its contents and choreographs them. 16 × 16 × 16 px, `java_block`, window facing **north** as modelled, Andesite tier only (spec D13). No moving parts in the block model: the animations move the **villager entities**, the **basket babies**, the **lantern** (lit at night) and particles.

Items: two 3D item models with block-style display transforms, each with seven type textures.

## Family

The **sealed process box**, built from the `glass_front_box` kit: frame, glass window set 1.2 px in, side panels, back wall with the centred shaft socket, and the status lamp top-right. Inside the kit's empty chamber (x 2–14, y 2–14, z 1.25–14) the Breeder builds its own room, as the pen has its stall, the cage its cell and the tank its aquarium.

What makes it a **home** and not a stall, in three moves:
1. **Boarded walls under plaster, beams overhead**: a cottage, not a barn.
2. **A bunk bed** across the back, in place of the trough.
3. **A pantry shelf** of bread and vegetables on the wall.

## Fantasy

A tiny villager cottage in a Create box. Two villagers potter about their little room by day. When the time comes they make eyes at each other under a stream of hearts, then cheer and hop when a swaddled baby turns up in the wicker basket out front. At night a lantern glows over the sleeping room. At dusk they climb into their bunks, and at dawn they stretch, climb down and start again.

## Hero Element

**The couple and their little life**, framed like a diorama, as the animals are in the pen. The bunk bed is the set piece that makes them read as a household from five blocks away. The **swaddled babies lined up in the basket** are the second read and the payoff.

## Theme

Create andesite machine on the outside (the kit, unchanged). Inside, a warm cottage at the dark end of the range.

| Part | Colours |
|---|---|
| Shell, frame, lamp | from the `glass_front_box` kit (dark steel, andesite trim), untouched |
| Wainscot (walls, floor to y 8) | walnut boards `#4e3626` `#634532` `#6f4d36`, a darker top rail `#3b2a1f` |
| Plaster (walls above y 8) | warm mid-grey plaster `#6e6a62` `#77736a` `#7f7b71` (ceiling), gentle; never cream-white |
| Ceiling beams | two walnut beams `#3b2a1f` `#4e3626` across x at z 4 and z 8, y 13.5–14 |
| Floor | walnut planks `#5a3f2d` `#634532`, running front to back; a rug painted in (no separate cube): muted red `#6e2f2a` `#7d3a32` with an ochre border `#8a7a4a`, about x 5–11, z 4.5–9.5 |
| Bunk bed | walnut frame `#4e3626` `#634532`; lower blanket muted red `#6e2f2a` `#7d3a32`, upper blanket muted green `#4e5a44` `#5a6a4e`; pillows muted cream `#a39d8b` `#b0aa96` (never white) |
| Ladder | walnut rails and rungs `#634532` |
| Pantry shelf | walnut board on two small iron brackets `#3c424a` |
| Shaft collar | a muted brass ring `#7e6832` `#8f7638` round the stub where it comes through the back boards |
| Baby basket | wicker `#8a7a4a`, plaited rim `#6e5f3a`, linen lining `#a39d8b` |
| Lantern | iron cage and cap `#3c424a` on a short chain; flame glass muted amber `#d99a4a`, emissive, lit only at night; unlit glass `#4a3f30` |

Crisp bevels on the shell (the kit's finish); gentle per-board variation on the wood; no three-shade mottle on big areas.

## Shape Language

Squares and horizontals: boards, beams, a bunk, a shelf: a sturdy little home. The villagers and the swaddles bring the soft forms.

## Silhouette Description

A cube, like the pens. Straight on: the steel frame around a warm room: boards below, grey plaster above, two dark beams under the ceiling. Across the back is a **bunk bed**, red blanket below and green above, with a ladder at its right end. A short shelf of bread is on the left wall, and two villagers stand on a rug in the middle. Along the bottom, a wicker basket of swaddled bundles; a small iron lantern hangs from the middle beam on the right. From the side: the kit's plain panels. At five blocks: "a little house with villagers in it". At night: "they're asleep", under the lantern's warm glow.

## Primary Forms

- **Shell**: the `glass_front_box` kit, as is (locked).
- **Room lining**: wainscot and plaster skins on the inside of the side and back walls (inner faces at x 2 / 14 and z 14, 0.25 px thick, as the pen's boarding), so the wander area stays clear.
- **Floor**: a 0.5 px plank layer, top at **y 2.5**, rug painted in.
- **Bunk bed**: across the back, x 3–13, z 10–12.25 (it stops in front of the shaft stub, z 12.5–14). "Left" and "right" below are as seen from the front, so left is +x (east):
  - corner posts 1 × 1 px at x 3–4 and 12–13, y 2.5–10.5;
  - **lower bunk**: rails y 3–3.5, mattress and blanket y 3.5–4.5 (top **4.5**), x 4–12;
  - **upper bunk**: rails y 8.25–8.75, mattress and blanket y 8.75–9.5 (top **9.5**), x 4–12, with a guard rail along its front (x 6.5–12, y 9.5–10.25) that leaves the ladder end open;
  - pillows at the left end (x 10–11.75) of each bunk, so the sleepers' heads are on the left; a turned-down linen fold beside each pillow.
- **Baby basket**: a low, wide wicker basket along the front (x 3–13, z 1.75–3.75, walls to y 3.75, a plaited rim to y 4), with a linen lining (bed y 2.75) and a small handle at each end.

## Secondary Forms

- **Ladder** at the bunk's right end, from the floor to the upper bunk: two rails at x 3–3.5 and 5–5.5 on the front face of the bunk (z 9.5–10), with three rungs at y 4.5, 6.5 and 8.5. It's the upper sleeper's way up and down.
- **Pantry shelf** on the left wall: a walnut board x 12.25–13.75, y 9.25–9.75, z 4.5–8.5, on two iron brackets. Food sits on it at (13.1, 9.75, 5 / 6.5 / 8), standing upright, at the pens' food scale 0.3 (0–3 items, the pens' count rule).
- **Shaft collar**: where the stub comes through the back boards between the two bunks, a 1 px muted brass ring. The stub stays visible, turning, between the sleepers: it honestly shows the room is wound by the shaft.
- **Ceiling beams**: two, across the room, out of the bunk's way.
- **Lantern**: hanging on a short iron chain from the middle beam, on the right as seen from the front (x 3.75–5.25, z 7.25–8.75, y 10.5–13.5): an iron cap and base, four corner bars, and a glass flame block (x 4–5, y 10.75–12.25, z 7.5–8.5). The flame is its own part (`lantern_light`).

## Interesting Features

- The couple's day and night are readable without goggles: standing on the rug means awake, under blankets means asleep, and hearts mean a baby is on the way.
- Babies pile up as swaddled bundles in the wicker basket, each in its biome's colours.
- The lantern glows while they sleep and is dark by day.
- The pantry empties as they eat; an empty shelf says "feed me".
- The shaft turning between the bunks is the one hint that this cosy room is a machine.

## Personality (the couple)

They're the cast, not the block. They're content homebodies: **cosy, fond, a bit fussy**. They like each other, they like their room, and they're delighted every single time.

## Motion Set

**Motion feel.** The villagers are vanilla models, so their faces don't change; life comes from where they stand, how they turn and how their bodies tilt. Every move eases in and out, and nothing teleports. Turns lead with the head (head yaw first, body follows a few ticks later). Hops squash slightly before take-off and on landing. The two parents never move in lockstep: offset everything by 5–20 ticks so they read as two people.

All clips are driven by the renderer from synced state (phase plus the phase's start tick), so a player who arrives mid-phase sees the right moment. A player who loads the chunk at night sees them already in bed; nothing replays.

### Day idle (awake, no breeding)
- Wander the rug as the pens' animals do: feet x 3.5–12.5, z 4.5–9.5, slow walk, waits of 2–7 s.
- Mannerisms, picked at random every 6–15 s per villager:
  - **look at the nearest player** within 8 blocks, the head tracking for 2–4 s;
  - **look at the other one**;
  - **"hmm"**: the vanilla head shake, once;
  - **browse the pantry**: walk to the shelf, look up at it for 2 s;
  - **window peek**: walk to the front, just behind the basket, and look out.

### Breeding (when a baby is due)
Starts when everything for a birth is ready (spec D22). It takes vanilla's courtship time, **275 ticks (about 14 s)**, then the birth.
1. Both walk to the middle of the rug (0–2 s) and **face each other**, feet 4.5 px apart (x 5.75 and 10.25; closer, their faces collide in the lean).
2. **Hearts**: vanilla heart particles rise from between them every 10–15 ticks; small happy nods.
3. A shared lean in at the end (both tilt 5° towards each other, hold 10 ticks).

### Birth (about 2 s)
1. A **burst of hearts** (5–7 at once) and a few vanilla happy-villager sparkles over the basket.
2. **The cheer**: both hop twice (squash 0.92 for 2 ticks, jump 1.5 px, land with squash), with the vanilla villager celebrate sound.
3. **The baby arrives**: the new swaddle pops into its place in the basket (scale 0 → 1.15 → 1 over 6 ticks) with a tiny bounce.
4. They turn to look at the basket for a beat (hold 20 ticks), then go back to day idle.

### Going to sleep (dusk, day clock 12,000; about 5 s)
1. Each turns towards the bunk, a 1.5 s yawn (head tilts back 15°, held).
2. **Lower sleeper**: walks to the lower bunk's front, turns, sits on the edge (lowered 1 px), then **lies down** onto the mattress (rotates to the sleeping pose over 10 ticks), head on the pillow.
3. **Upper sleeper** (starting 20 ticks later): walks to the ladder, **climbs** (rises along the rails to y 9.5 over 30 ticks, with a small sway per rung), rolls onto the upper bunk and lies down.

### Sleeping (loop)
- Lying in the sleeping pose on their mattresses, along x, heads at the pillows (left).
- **Breathing**: a 1.5% scale swell every 3–4 s, offset between the two.
- Every 30–60 s one **shifts in their sleep** (a 4° roll and back over 20 ticks).
- Stillness otherwise.

### Waking up (dawn, day clock 10; about 5 s)
1. **Upper first**: sits up (sleeping pose → sitting tilt over 10 ticks), a **stretch** (a 1.06 scale stretch up, held 6 ticks, then settle), climbs down the ladder (30 ticks), steps onto the rug.
2. **Lower** (20 ticks later): sits up, swings round to sit on the edge, the vanilla head shake (shaking off sleep), stands.
3. Both look at each other for a beat, then day idle.

### Stopped (shaft still or overstressed)
As in the pens: they stand still where they are, and a sleeper stays lying. When the shaft turns again they pick up from where they are.

## Rig Requirements

No bones in the block model. The renderer drives each villager entity with:
- position (x, y, z inside the room), body yaw and head yaw, and head pitch for "look up" and yawns;
- the pose (standing, sitting tilt, the vanilla sleeping pose) plus a roll for lying shifts;
- a scale multiplier on the pens' scale (squash, stretch, breathing);
- the walk cycle (vanilla walk animation, as `PenAnimal`) and the vanilla head shake.

Fixed points the choreography uses (north-facing model space):
- lower bunk lie point (7.5, 4.5, 11.1), upper bunk lie point (7.5, 9.5, 11.1), heads towards x 11.5;
- the ladder line at x 4.25, z 9.25, from y 2.5 to 9.5;
- the breeding spot: the rug centre (8, 2.5, 7), parents at x 7 and 9 facing each other;
- the window peek: z 4.5; the pantry look-up: (11.8, 2.5, 6.5), facing east.

Basket babies: `TrayItems` (offset to the basket bed, y 2.75) with a pop-in scale on a new item.

Lantern: `lantern_light` (the flame) is a part model the renderer draws full-bright only while the parents sleep; it fades in over 10 ticks at dusk (once both are in bed) and out over 10 ticks at dawn. The block model holds the lantern with unlit glass.

## Items

As built and approved (2026-12-12): both stand **upright**, so the face reads at the standard item angle. They're about 7–9 px wide and the full 16 px tall; the block display transforms scale them in slots.

**Baby Villager**: a swaddled bundle standing up (ModelMaker `baby_villager_<type>`, 23 cubes).
- Stepped wool bundle x 4.5–11.5, y 0–8.25 in the type colour, a darker wrap flap and neck rim, two cord ties with a knot on the front.
- Muted cream linen hood `#8f8772` (x 4.5–11.5, y 7.5–15.75) framing the face with lips.
- The baby's head (5 × 6 px) with a unibrow, green eyes and a small nose pointing down.

**Villager** (jobless adult): standing, wrapped to the chin in a bedroll (ModelMaker `villager_item_<type>`, 17 cubes).
- Stepped wool roll x 4–12, y 0–7.5 in the type colour, a darker seam, a stitched border band near the foot.
- A leather strap `#4a3626` round the middle with a muted brass buckle `#8c7340`.
- The top rolled down into a thick grey-brown lining collar `#6f6458`.
- The adult head (6 × 7 px) with the unibrow, green eyes and the big villager nose (1.5 × 3.5 px).

**Type colours** (sampled from vanilla's `entity/villager/type/*.png`, muted a step). The hood, skin, strap and buckle are the same on every type.

| Type | Cloth | Ties / border |
|---|---|---|
| plains | `#5e4a44` | `#8a7656` |
| desert | `#8a6a45` | `#7a3a1e` |
| jungle | `#4d3322` | `#8f7436` |
| savanna | `#5e2a30` | `#3e1a2a` |
| snow | `#3e5a5a` | `#9a9480` |
| swamp | `#3e3050` | `#4e5a30` |
| taiga | `#4a352c` | `#9a9480` |

On the savanna swaddle the plum ties barely show against the wine red; a lighter tie colour would fix it if wanted.

## Fun Score (1-10)

9. It's a tiny soap opera in a box: they court under hearts, cheer at every baby, climb into their bunks at dusk and stretch at dawn. Players will stop to watch a birth, and the basket of colour-coded swaddles is a treat to collect.

## Builder Notes

**Build from kits (house rule).**
- `insert_kit glass_front_box` for the shell, kept locked.
- Build only the room inside it: lining, floor, bunk, ladder, shelf, collar, basket, lantern.
- Once approved, **save as kits**:
  - `baby_basket` and `hanging_lantern`;
  - `bunk_bed`;
  - `swaddle` and `bedroll`, if they can be reused for the raising block.

**Format**: the block is `java_block`; the items are `java_block` models with display transforms. For review, preview the clips in ModelMaker with **villager stand-ins** (6.4 px tall, scaled as in game): idle, breeding, birth, going to sleep, sleeping, waking. Never export the stand-ins.

**Exported into the mod (2026-12-12, after approval)**, under `assets/comedymonkeysaddons/`:
- `models/block/villager_breeder.json` + `textures/block/villager_breeder.png` (one 128 px atlas, cutout; stand-ins left out, the lantern's flame block in unlit glass), `blockstates/villager_breeder.json` (four facings, as the Animal Pen), `models/item/villager_breeder.json`.
- `models/block/villager_breeder_lantern_light.json` + texture: the lit flame, 0.05 px larger than the unlit one, for the renderer to draw at night.
- `models/item/baby_villager_<type>.json` and `villager_<type>.json` with `textures/item/…`, for the seven types; `baby_villager.json` and `villager.json` point at plains until the code picks the type.
- `villager_breeder/clips.json`: the six approved clips baked at 30 fps in Blockbench units (as Trade Bot's `clips.json`). Bones: `villager_a` (lower sleeper, rest feet at 6, 2.5, 7) with `head_a`, `villager_b` (upper sleeper, rest feet at 10, 2.5, 7) with `head_b`, `baby_1`–`baby_3`, `flame`, and preview hearts `heart_a1`–`a3` (breeding) and `heart_b1`–`b6` (birth). In game the hearts are vanilla heart particles at those moments; the renderer applies the villager bones to the real entities. Position x is mirrored in these units (Blockbench convention).
- Each texture comes with LabPBR `_n` and `_s` maps beside it.
- ModelMaker projects: `villager_breeder` (block), `villager_breeder_clips` (animated copy with the stand-ins and hearts), `baby_villager[_<type>]`, `villager_item[_<type>]`.

The climber's head passes about 0.4 px from the hanging lantern and the roll onto the upper bunk brushes the bunk rail for a moment; the real villagers are the same size, so it'll look the same in game unless the lantern moves.

**Must not lose**:
- the kit shell and its proportions (the sister read);
- floor at y 2.5;
- the bunk heights (lower top 4.5, upper top 9.5) and the bunk stopping in front of the stub;
- a clear wander area (feet x 3.5–12.5, z 4.5–9.5);
- the basket in front;
- the stub socket.

**Pitfalls**:
- A standing villager is 6.4 px tall (head top y 8.9): keep the shelf (y 9.25) and the beams above head height.
- A lying villager is about 6.4 px long and 1.8 px high: check it fits each bunk (x 4–12) and that the upper sleeper clears the ceiling (head top about 11.6, nose 12).
- The ladder rails must not block the lower bunk's front where the lower sleeper sits down: the ladder is at the far right (x 3–5.5), the sitting point at x 7–9.
- The rug is painted into the floor texture; a separate thin cube would z-fight.
- Pillows and blankets are part of the static model; the sleepers lie on top, never under geometry.
- The kit is locked: no edits to its frame, glass, panels or lamp.
- Swaddles are drawn at the helper's item scale: check that the head and nose still read at 0.3.
- The lantern flame must be a separate part, so the block model can show the unlit lantern by day.

**Screenshot for review**:
- straight on and three-quarter, empty;
- with two stand-ins in day idle on the rug;
- stand-ins lying in both bunks (the night look);
- the climb pose on the ladder;
- the breeding spot with facing stand-ins;
- the basket at 0–3 swaddles;
- the lantern lit and unlit;
- the pantry at 0–3 items;
- both item models in all seven type colours, at inventory size and in the hand;
- one shot beside the Animal Pen and the Monster Cage for the sister read;
- animated previews of the six clips.
