# Design Brief: Spring Catapult

Status: approved (user, 2026-12-12), hazard band kept · Gameplay: [spec](../specs/player-catapult.md) · Family: Create-era engineers, andesite tier

## Hard Requirements

From the user and the finished spec (`design/specs/player-catapult.md`):
- **Name and parts:** Spring Catapult = **Catapult Base** + **Spring Cradle** on top + **4 Launch Track** laid flat in a line from the cradle at cradle height (D19, D21).
- **Built from parts** like Create's steam engine: it forms when complete, and shows a **ghost of the missing parts** (D8).
- **Base = the turntable:** the **aiming shaft enters from below**, the **charging shaft enters any side** (D13, D21). Ports at **face centres (8, 8)**, where Create shafts attach (house rule).
- **Formed, the four tracks are drawn as one ramp** that **swings round the cradle like a turret** to any heading (D15), and **tilts itself between 8° (anything without wings, and at rest) and 45° (a winged player)** over ~0.5 s (D34–D36).
- **The spring visibly compresses as it charges** (D26): the charge gauge is the spring itself.
- **A release animation on firing** (user brief request).
- **The ramp has no collision; only the cradle is solid.** A payload (player, mob, or a boat with riders) stands on the cradle's top face (D16, spec rules 2 and 10).
- The ramp sweeps a **circle of radius 5 blocks**, heights 0–4 above the cradle (spec rule 5), so nothing drawn reaches further.
- **Early game, andesite and iron tier** (D18). Andesite trim, no brass (each tier keeps its own trim metal).
- House style: dark, muted, Create-like, mid-grey at most, accents as trims (art memories, `design/visual-language.md`). **Clockwork machines have no glow**: no lamp, the spring is the gauge.
- Made in **ModelMaker**, previewed there before anything goes into the mod. Finished parts are saved to the library as blocks.
- Solid moving parts are drawn through **Flywheel** (PartsVisual). Only the translucent ghost stays on the block entity renderer.

## Asset Type

Block multiblock, `java_block`, 16 px = 1 block.
- **Catapult Base:** 16 × 16 × 16 static model, plus a renderer-drawn slewing ring.
- **Spring Cradle:** a 16³ collision block. Its visible part is a turret head that turns, drawn by the renderer when formed and as a static model when unformed. The boom stub stays inside the block until formed.
- **Launch Track:** 16 × 6 × 16 upper-slab girder block (y 10–16) unformed. Formed, the four tracks become one renderer-drawn **boom** about 64 px long, plus the 8 px breech behind the trunnion.
- Item models: all three in 3D at the standard block angle (house rule).

## Fantasy

An aircraft-carrier launch catapult on a gun turret, cut down to andesite and scrap iron. You crank it until its coil spring is squeezed tight. When something steps on, the boom swings up to meet it. On the pulse, the shuttle shoots up the boom, slams into the stops, and whatever was standing on it is gone over the horizon.

## Hero Element

**The big coil spring in an open breech** at the boom's root, behind the shuttle. It's the name, the gauge and the thing that moves. Charging squeezes it, so you watch the coil bunch up and the shuttle creep back into the breech. On release it bursts long again and wobbles. It's fat enough (6 px across) to read from across a base. The boom carries the silhouette, but the spring is what a player would describe ("the one with the giant spring").

## Theme

The process boxes' andesite tier and the floodlight's turntable-and-yoke, at multiblock scale. Shades from `design/visual-language.md`:

| Material | Shades | Where |
|---|---|---|
| Dark blue-grey steel | `#2f343b` `#3c424a` `#4a5059` (big panels near flat, crisp bevels) | Base body, turret cheeks, boom girder sides |
| Andesite | `#6b6e6a` `#73766f` `#7c7f79` `#8a8c86` (ceiling) | Base trim frame (as the andesite process box), cheek edging, track sleepers |
| Worked iron (the andesite ceiling on metal) | `#73766f` `#7c7f79`, edge `#8a8c86` | **The spring**, the guide rails, the trunnion pins, the strut's inner tube: the lightest thing on the machine, so the spring reads against the dark boom |
| Walnut (one step lighter, as the containers) | `#4e3626` `#634532` `#6f4d36` | The shuttle's saddle deck: the one warm patch, where you stand |
| Carbon / rubber | `#26272a` `#323337` | Buffer faces at the boom tip, roller treads |
| Muted safety yellow + black (**one small accent**, kept by the user 2026-12-12) | `#b39234` / `#25282c` | A short hazard band on the two tip buffers only: the "stand clear, it hits here" mark |

Gentle mottle on andesite; steel fields crisp and near flat (process-box lesson: "muddy" mottle was rejected). Brand new: no wear.

Sits beside: the andesite process boxes (base body and trim), the floodlight (turntable and yoke), Create's Turntable and Mechanical Bearing (a slewing disc on a casing).

## Shape Language

**Squares**, industrial and stable, for the Base, the cheeks and the boom girder. **Circles only where things turn:** the slewing ring and the turret's round deck (it rotates to any angle, so it has to stay inside a circle) and the coil spring. **Triangles only in silhouette:** the boom raised at 45° and its strut make a long, aggressive wedge when it's armed for a flyer.

## Silhouette Description

**At rest (8°):** a squat square tower two blocks tall, a little turret on a box, with a long, low girder running out four blocks from its top, very slightly nose-up, like a ski-jump on a plinth.

**Armed for a flyer (45°):** the same tower with a long boom thrust up at 45°, braced by a strut from the turret's front foot. A triangle of boom, strut and turret reads as "launcher" from 30 blocks.

In the inventory: the Base is a dark steel box with a toothed ring on top. The Cradle is a turret head with a short boom stub and a visible coil. The Track is a low slab of girder with two pale rails.

## Primary Forms

1. **Catapult Base:** a full-cube steel box in the andesite process-box shell language: steel body, 2 px andesite frame on the edges, flanged shaft sockets at the bottom centre and all four side centres. On top, a **slewing ring**: a dark steel toothed ring, 14 px across and 2 px tall, sunk into the lid. It turns with the heading.
2. **Spring Cradle (turret head):** a round **deck disc** 14 px across, 2 px thick, sitting in the ring. On it, two **steel cheek plates** (a U-yoke, like the floodlight's, 12 px apart), rising to the **trunnion** at the block's top centre. Everything on the head stays inside a 14 px circle, so no corner pokes out of the block at any heading.
3. **The boom** (formed tracks): a **box girder** 10 px wide and 4 px deep, 64 px long from the trunnion to the tip, its deck flush with the cradle's top face (y 16) at the trunnion so a payload stands level on the shuttle. Behind the trunnion, an 8 px **breech** cage dips into the turret between the cheeks as the boom rises, like a gun's breech in its carriage.

## Secondary Forms

- **The shuttle:** a 6 × 6 px walnut-decked saddle with an iron push lip on its back edge and two little runner wheels on each side, riding the guide rails. At rest it sits over the trunnion, under the payload's feet.
- **The coil spring** in the breech cage: 6 px across, 12 px long empty, squeezed to 4 px at full charge, anchored to the breech's back plate and pushing on the shuttle's lip.
- **The ratchet:** a toothed rack along one side of the breech with a pawl on the shuttle. Its clicks are the charging sound (D31), so the pawl visibly ticks back a tooth each quarter-turn.
- **Two iron guide rails** along the boom's top edges, with a strip of small **rollers** between them (each a 1 px rubber-treaded drum). This is what stops the tracks reading as Create train track.
- **The telescoping strut:** two nested square tubes from the turret's front foot to the boom's underside about 20 px out. It lengthens as the boom rises and is the visible angle readout. It's one mechanism, so there's no quadrant or dial beside it (no duplicate readouts).
- **Tip stops:** two rubber-faced buffers on short iron stems at the boom's end, where the shuttle slams on release, with the optional hazard band.
- **Unformed Launch Track:** the same girder section as an upper slab: deck at y 16, rails and rollers on top, and two short steel feet under each end (y 10–12) so a lone track reads as a bridge piece, not a floating plank.

## Interesting Features

- **It notices you.** When a winged player steps on, the boom swings up from 8° to 45° over ~0.5 s with a small overshoot and settle, as if it's eager. When they step off, it sinks back. That's the personality moment.
- **The spring is honest.** No lamp and no dial: a quarter charged looks a quarter squeezed, and a full charge has the coil packed tight with the shuttle buried in the breech.
- **The release:** the spring bursts long, the shuttle shoots up the whole boom in 2 ticks, hits the tip buffers (the buffers squash), and the boom kicks down ~2° and recovers. Then the shuttle rolls back to the breech over 0.8 s, inside the 1 s cooldown.
- **Turret sweep:** turning the aiming shaft swings the whole head and boom. The slewing ring's teeth visibly roll, so you can see why it's turning.
- **The ghost:** while incomplete, missing parts show as Create-style schematic ghosts (pale and translucent), exactly where they go.

## Rig Requirements

Blocks with moving parts. Every part is its own model the renderer draws; pivots are given in block-local pixels.

| Part | Moves | Pivot / axis |
|---|---|---|
| `slewing_ring` (Base) | yaw with the heading | vertical axis through (8, ·, 8) |
| `turret_head` (deck disc + cheeks) | yaw with the heading | same axis, sits on the Base's top (y 16 of the Base) |
| `boom` (girder, rails, rollers, tip stops, breech cage, ratchet rack) | pitch 8°–45° | trunnion axis across the cheeks at the cradle's top centre (8, 16, 8 of the cradle) less half the girder depth, so the deck top meets y 16 |
| `shuttle` (+ pawl) | slides along the boom: back into the breech up to 6 px with charge; up to the tip (64 px) on release | the boom's long axis |
| `spring` | scales along the boom axis, 12 px → 4 px with charge, wobble on release | anchored at the breech back plate |
| `strut_outer` / `strut_inner` | the outer tube pivots at the turret's front foot, the inner slides out and pivots at the boom | foot pin on the turret head; head pin 20 px along the boom |
| `buffer_l` / `buffer_r` | squash on impact (scale along the boom, ~2 ticks) | their stems' bases |
| `ghost_*` | translucent copies of each missing part; BER, not Flywheel | each part's own place |

Preview clips (ModelMaker): `charge` (0 → full over 4 s), `tilt_up` / `tilt_down` (8° ↔ 45°, 0.5 s, overshoot), `fire` (release, shuttle run, buffer squash, boom kick, shuttle return), `aim_sweep` (a slow 360°).

## Fun Score (1-10)

**8.** The tilt-up when a flyer steps on gives a block personality without a face. The spring gauge and the carrier-style shuttle slam make every launch a little event. The tip's hazard band is the only colour risk, which is why it's flagged as optional.

## Builder Notes

- **Bench:** one ModelMaker `java_block` multiblock bench with a group per part (`catapult_base`, `spring_cradle`, `launch_track`, and the boom's renderer parts). Export each with `export_minecraft {group, as}` to a scratch folder and install by script (the bench writes a blockstate and item model for every export). Set namespace `comedymonkeysaddons` and **mc_version 1.21.1** right before every export.
- **No kit fits** (the library's kits are process-box shell parts). Use the **process_box** theme's andesite materials so the steel and andesite match the boxes exactly, and build the rest new. Save the finished Base, Cradle and Track to the library with `save_block` once approved. Nothing here is likely to recur, so no new kits.
- **The 14 px circle rule:** check the turret head at 45° yaw. Nothing may cross the block's edge.
- **Clearance:** the payload stands at the cradle's top centre. At 45° the breech dips into the turret, so check it never pokes out under the deck disc or through the Base's lid. At 8° the boom's underside must clear a player standing on the ground next to the cradle (it's 1 block up anyway).
- **Lengths:** the formed boom reaches 64 px (4 blocks) from the trunnion; at 45° the tip is ~45 px out and ~45 px up (≈ 3 blocks). That stays inside the spec's 5-block sweep circle.
- **Don't lose:** the spring's contrast against the dark boom (it's the lightest metal on the machine), the walnut shuttle deck (the one warm patch), the shaft sockets at face centres, and the rollers between the rails (the difference from Create train track).
- **Pitfalls:** overlays closer than ~0.25 px z-fight (run the z-fight check). The spring scaled by the renderer must keep its coil spacing readable at 4 px: build it as discrete turns whose spacing the renderer closes up, not one stretched cube. Faces outside 0–16 on the renderer parts must keep proper UVs, not clamped slivers.
- **Screenshot for review:** the formed catapult at 8° and at 45° from three-quarter front; the side view at full and empty charge (the spring gauge); the three items; an unformed layout with one track missing (the ghost); a 45° yaw (the circle rule). Then the four preview clips.
