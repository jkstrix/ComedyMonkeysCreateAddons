# Design Brief: Villager Nursery

New block. What it does is in `design/specs/villager-nursery.md`. It's the Villager Breeder's partner and a sister of the Animal Pen, Monster Cage, Fish Tank and Villager Breeder (the sealed process box). The Breeder's approved brief, `design/briefs/villager-breeder.md`, sets the room's materials; reuse them.

## Hard Requirements

From the user and the spec:
- **One block** (spec D1), a sister of the pens and the Breeder: the same process-box shell, window at the front, **shaft in the back only** (D9).
- **Six slots shared by babies and adults** (D4); a baby grows into an adult **in its own slot** (D4). Every baby grows at once (D13).
- **Babies drawn asleep at night, and the room dims** (D15), matching the Breeder's night (vanilla villager hours).
- **"We should use kits where possible"** (user, 2026-12-11, house rule): the shell is the library's `glass_front_box` kit.
- Dark, muted Create palette; light areas mid-grey at most; accents as trims (house style, visual-language doc).
- Previewed in **ModelMaker** before anything goes into the mod; set namespace `comedymonkeysaddons` and 1.21.1 before every export.
- **"Just do the crib rocking animation, you don't need to do the growing bit until it gets to game"** (user, 2026-12-12): the cribs are **rocking cradles**; the preview animates only their rocking. Growing up (the growth look, the grown-up moment) is designed in the game stage.
- **"Babies should be layed down"** (user, 2026-12-12): babies always lie in their cradles, day and night.
- **"Cradles shouldn't rock unless there is a baby in it"** (user, 2026-12-12; spec D26): a cradle runs the rocking clip only while its slot holds a baby; empty, or holding a grown Villager, it stands still (level).

The code contract (reusing the Breeder's renderer pieces):
- Babies are drawn as **their own swaddle** (the Baby Villager item model, in its type's colours) lying on its back in the cradle, head on the pillow, about 3.5 px long (user, 2026-12-12: "should be the swaddled baby models"; they were baby villager entities at first). Grown slots show the **Villager item** (the bedroll) standing in the cradle, drawn by the renderer.
- Each of the six slots has a fixed place in the room (a crib), in slot order.
- Full-cube shape, cutout shell. Status lamp from the kit (family meanings: cyan growing, amber all six grown, dark red empty, unlit no rotation).
- The shaft is the shared, frozen `cobble_generator_shaft` stub at x 6–10, y 6–10, z 12.5–14, in the kit's centred socket. Items go in and out on every face but the back.

## Asset Type

A block whose renderer draws its contents. 16 × 16 × 16 px, `java_block`, window facing **north** as modelled, Andesite tier only. No moving parts in the block model: the renderer moves the **baby entities**, the **bedroll items** and the **lantern flame**.

## Family

The **sealed process box** from the `glass_front_box` kit, untouched. Inside its empty chamber (x 2–14, y 2–14, z 1.25–14) the Nursery builds its room as the Breeder built its cottage, in the **same materials** (walnut wainscot, warm grey plaster, walnut beams, plank floor), so the two read as rooms of one house.

What makes it a **nursery** and not the Breeder's bedroom, in three moves:
1. **Six little cribs** in two rows, where the Breeder has a bunk bed.
2. **A raised walnut step** across the back, so the second row of cribs shows over the first: a tiny dormitory.
3. **A shelf of folded wool blankets** (the recipe's wool), where the Breeder has its pantry.

## Fantasy

A tiny village crèche in a Create box. Six babies hop about in their cribs by day, look out of the window and shake their heads at each other. At dusk the lantern comes on and they lie down to sleep. As each one grows up it's gone from its crib, and in its place stands a **packed bedroll**: a grown villager, wrapped and ready to leave home for a job.

## Hero Element

**The six cribs with babies in them**, two rows like a little dormitory. The second read and the payoff: **bedrolls standing in the cribs** where babies used to be, saying "this one's grown, take it".

## Theme

| Part | Colours |
|---|---|
| Shell, frame, lamp | the `glass_front_box` kit, untouched |
| Wainscot, plaster, beams, floor | **as the Breeder** (`#4e3626` `#634532` `#6f4d36` boards, `#3b2a1f` top rail; plaster `#6e6a62` `#77736a`, ceiling `#7f7b71`; beams `#3b2a1f` `#4e3626`; planks `#5a3f2d` `#634532`) |
| Floor rug | **none** (the cribs cover the floor); planks only |
| Raised step | walnut `#4e3626` top, `#3b2a1f` riser, the same board grain |
| Cribs | walnut frame and spindles `#634532` `#6f4d36`; a wool mattress pad, each crib a different muted wool colour from the Breeder's blankets and the type cloths: muted red `#6e2f2a`, muted green `#4e5a44`, slate blue `#3e4a5a`, ochre `#7a6a3e`, plum `#4e3a4a`, grey-brown `#5e554a`; linen pillow `#a39d8b` |
| Blanket shelf | walnut board on two iron brackets `#3c424a`, three folded wool blankets stacked in the crib colours |
| Lantern | the `hanging_lantern` kit: iron, muted amber flame, lit only at night |
| Shaft collar | a muted brass ring `#7e6832` `#8f7638`, as the Breeder |

Crisp bevels on the shell; gentle per-board variation on the wood; no mottle on big areas.

## Shape Language

Squares and repeats: six identical little boxes in a grid, rails and spindles in rows. The babies and bedrolls bring the soft forms.

## Silhouette Description

A cube, like the pens and the Breeder. Straight on: the steel frame around the same warm room as the Breeder, boards below, grey plaster above, beams overhead. Inside, **two rows of three small walnut cribs**, the back row a step higher, each with a coloured mattress and a baby standing or hopping in it. A small iron lantern hangs on the right; a shelf of folded blankets is on the left wall. Through the back row's gap, the shaft stub turns. At five blocks: "a room full of baby cribs". At night: six small sleepers under a warm lantern glow. Beside the Breeder: "the bedroom and the nursery".

## Primary Forms

- **Shell**: `glass_front_box`, as is (locked).
- **Room lining**: wainscot and plaster skins on the inside of the side and back walls, as the Breeder's (inner faces at x 2 / 14 and z 14, 0.25 px thick). Copy them from the Breeder's ModelMaker project if they can be lifted; otherwise rebuild to the same numbers.
- **Floor**: a 0.5 px plank layer, top at **y 2.5**.
- **Raised step**: across the back, x 2.25–13.75, z 7.5–12.25, top at **y 5** (2.5 px above the floor), stopping in front of the shaft stub (z 12.5).
- **Cradles** (as built, the library kit `cradle`): six walnut **rocking cradles**, each 3 px wide (x) × 4.75 px long (z), on a stepped curved rocker at each end; spindled sides with a top rail, a low footboard at the front, a solid capped headboard at the back, a wool mattress in its own colour (top **y 3.75** in the front row) and a linen pillow at the back. A baby lies in it along z, head on the pillow.
  - **front row** (slots 1–3, left to right as seen from the front, so slot 1 is at +x): on the floor, z 1.75–7.0, centres x **12, 8, 4**;
  - **back row** (slots 4–6): on the step, 2.5 px up and 5.5 px back (z 7.25–12.5);
  - mattress colours: slot 1 muted red, 2 muted green, 3 slate blue, 4 ochre, 5 plum, 6 grey-brown.
  - The cradles rock, so they are **not in the block model**: the renderer draws the cradle part six times, each with its baby.
- The step runs z 7.0–12.5. The wainscot's dado rail sits half a pixel higher than the Breeder's (rail y 8.25–8.75) so the back cradles' headboards clear it while rocking.

## Secondary Forms

- **Lantern**: the `hanging_lantern` kit, hung from the front beam on the right (as the Breeder), its chain's top against the beam's underside. The flame is its own part (`lantern_light`), drawn lit by the renderer only at night.
- **Blanket shelf** on the left wall, above the back-row cribs: a walnut board x 12.25–13.75, y 9.75–10.25, z 8–11.5, on two iron brackets, with three folded blankets stacked (each 1.25 × 0.5 × 2.5 px) in crib colours.
- **Shaft collar**: a 1 px muted brass ring round the stub where it comes through the back boards, between the back row's middle and right cribs' headboards (the cribs leave the stub visible: their headboards stop at z 12).
- **Ceiling beams**: two walnut beams across x, as the Breeder, at z 4 and z 9, y 13.5–14.

## Interesting Features

- Day and night read without goggles: babies up and hopping by day, all lying down at night under the lit lantern.
- **Grown is obvious**: a bedroll standing in a crib in place of a baby.
- A full Nursery of bedrolls (amber lamp) says "empty me".
- **Growth shows**: each baby is drawn a little smaller when it arrives and reaches full baby size as it nears adulthood (scale 0.8 → 1.0 of the pens' baby size over its 20 minutes), so the oldest are the biggest. Vanilla's growing-up time is unchanged: it's only the drawing.
- The shaft turning behind the cribs is the one hint the room is a machine.

## Personality (the babies)

They're the cast. **Restless, nosy, sleepy by dusk**: six toddlers who won't sit still in the day and drop off the moment the lantern's lit.

## Motion Set

**As approved for the preview (user, 2026-12-12): only the rocking.** Each cradle rocks gently side to side about the middle of its rockers, **±4° over 3 s**, eased; the six are out of step (slot × 0.5 s), and each baby rocks with its cradle (clip `rocking` in `villager_nursery_clips`). Babies always lie down. Everything below this paragraph is the earlier proposal: the growing look and the grown-up moment are now to be designed in the game stage, and the standing, hopping and sitting-up moves are dropped (babies lie down).

**Motion feel (earlier proposal).** The babies are vanilla baby villager models (big heads), so their faces don't change: life comes from hops, head turns and posture. Everything eases in and out, nothing teleports, and no two cribs ever move in step: each crib runs the same clips with its own time offset (slot × 1.7 s, wrapped) and a small random hold, so the room reads as six children, not one copied.

All clips are for **one baby**, driven by the renderer per crib from synced state (day or night, the slot's growth, the moment a slot grew up), so a player who arrives late or loads the chunk at night sees the right thing.

### Day idle (loop, about 8 s)
- Standing in the crib, a gentle **bob** (breathing, 1.5% scale).
- Mannerisms, each crib picking at random every 4–10 s:
  - **hop** (squash 0.92 for 2 ticks, a 1 px jump, land with squash): the classic toddler bounce;
  - **look out of the window** (head turns to the front, holds 2 s);
  - **look at the next crib** (head turns left or right);
  - **"hmm"**: the vanilla head shake;
  - **hold the rail**: a 2° lean to the front, holds 1.5 s.

### Going to sleep (dusk, 12,000; about 2 s)
A yawn (head tilts back 15°, held 10 ticks), then **lies down** along the crib, head at the pillow (the back), over 15 ticks. Cribs offset by up to 1 s.

### Sleeping (loop)
Lying still on the mattress; a 1.5% breathing swell every 3–4 s, offset per crib; every 20–40 s one shifts (a 4° roll and back).

### Waking (dawn, day clock 10; about 2 s)
Sits up over 10 ticks, a little **stretch** (1.06 scale, held 6 ticks), stands, one hop.

### Growing up (the moment a slot's baby becomes a Villager; about 1 s)
1. The baby stands up straight and stretches (1.1 scale over 6 ticks).
2. A puff: a few vanilla happy-villager sparkles over the cradle. No sound: the Nursery makes none at all (user, 2026-12-12; spec D21).
3. The baby shrinks away (scale 1.1 → 0 over 4 ticks) as the **bedroll pops up** in its place (scale 0 → 1.15 → 1 over 6 ticks), standing upright in the crib.
At night it happens the same way, then the bedroll simply stands there.

### Stopped (shaft still or overstressed)
As the family: they stay where they are (standing or lying), and the clips hold. When the shaft turns again they carry on. Growth pauses too (spec D9).

## Rig Requirements

No bones in the block model. The renderer drives each baby entity with:
- feet position in its crib (rest point below), body yaw (facing the window, north, by day), head yaw and pitch;
- the pose: standing, lying (along z, head to the back), sitting up;
- a scale multiplier on the pens' scale (bob, squash, stretch, the growth 0.8 → 1.0);
- the vanilla walk animation is not used (they don't walk); the vanilla head shake is.

For the ModelMaker clips (one baby, as the Breeder's): bones `baby` (feet), `head`, and `bedroll` (the item's pop). Position x mirrored in clip units (house convention).

Cradle pivots (north-facing model space; the middle of the rockers' floor contact, which they rock about, z axis):
- slot 1 (front left) (12, 2.5, 4.375); slot 2 (front middle) (8, 2.5, 4.375); slot 3 (front right) (4, 2.5, 4.375);
- slot 4 (back left) (12, 5, 9.875); slot 5 (back middle) (8, 5, 9.875); slot 6 (back right) (4, 5, 9.875).
- The baby lies on the mattress (1.25 px above the pivot), along z: body from about pivot z − 1.8, head on the pillow to pivot z + 1.9. It's drawn in the cradle's rocking frame.

Bedrolls: the Villager item model standing upright at the crib's rest point, scaled so it stands **4.5 px** tall (just over a standing baby: grown), facing the window.

Lantern: `lantern_light` drawn full-bright only at night, fading in over 10 ticks at dusk and out at dawn (as the Breeder).

## Fun Score (1-10)

9. A room of six restless toddlers who hop, gawp at you through the glass and flop down to sleep at dusk, with the oldest visibly the biggest, and every so often one stretches, sparkles and leaves a packed bedroll behind. It's the Breeder's story continued, and players will want one next to every Breeder.

## Builder Notes

**Build from kits (house rule).**
- `insert_kit glass_front_box` for the shell, kept locked; `insert_kit hanging_lantern` for the lantern.
- Lining, floor and beams: lift them from the Breeder's ModelMaker project (`villager_breeder`) if the tools allow, otherwise rebuild to the Breeder's numbers.
- Build the step, six cribs, the blanket shelf and the collar.
- Once approved, **save as kits**: `crib` (one crib, to be repeated) and `blanket_shelf`.

**Format**: `java_block`. For review, preview with **baby stand-ins** (about 4 px tall, scaled as in game) and **bedroll stand-ins** (the Villager item at 4.5 px). Never export the stand-ins. Clips (animated copy, as `villager_breeder_clips`): day_idle, going_to_sleep, sleeping, waking, growing_up.

**Exported into the mod after approval**, under `assets/comedymonkeysaddons/`:
- `models/block/villager_nursery.json` + `textures/block/villager_nursery.png` (one atlas, cutout; stand-ins left out; the lantern unlit), `blockstates/villager_nursery.json` (four facings, as the Breeder), `models/item/villager_nursery.json`.
- The lit flame: reuse the Breeder's `villager_breeder_lantern_light` model if the lantern hangs at the same spot; otherwise a `villager_nursery_lantern_light`.
- `villager_nursery/clips.json` (bones `baby`, `head`, `bedroll`), baked at 30 fps in Blockbench units.
- LabPBR `_n` and `_s` maps beside each texture (kept, as the Breeder's: "keep the pbr").

**Must not lose**:
- the kit shell and its proportions (the sister read);
- floor at y 2.5, step top at y 5;
- six cribs, all visible through the window from straight on and at three-quarter;
- the cribs stopping in front of the stub (z 12.5);
- the Breeder's materials.

**Pitfalls**:
- A standing baby is about 4 px tall: front-row heads top out near y 7.25 and must not hide the back-row babies (standing at y 5.75, heads near 9.75). Check straight on and from a player's eye height a block back.
- A lying baby is about 4 px long: it must fit the crib's 4.25 px depth (the pillow inside it).
- Crib rails (front row to y 5) must not hide a lying front-row baby completely: keep the front rails spindled (gaps), not solid.
- The lantern must clear the back-row standing babies' heads (about y 9.75) and the shelf the left back crib.
- The bedroll stand-in at 4.5 px must fit under the beams in the back row (top about y 10.25).
- The kit is locked: no edits to its frame, glass, panels or lamp.

**Screenshot for review**:
- straight on and three-quarter, empty;
- six baby stand-ins standing (day);
- six lying (night, lantern lit);
- a mix: four babies and two bedrolls;
- six bedrolls (full);
- one shot beside the Villager Breeder and the Animal Pen for the sister read;
- animated previews of the five clips.
