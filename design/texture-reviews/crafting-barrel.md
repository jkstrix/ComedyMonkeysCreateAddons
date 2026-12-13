# Texture Review: Crafting Barrel

Family: Upgraded Barrels, Upgraded Chests (Containers), vanilla barrel and crafting table  ·  Brief: design/briefs/crafting-barrel.md  ·  Model: design/models/crafting-barrel.gen.js (ModelMaker library `blocks/crafting_barrel`)  ·  Date: 2026-12-13

| Shot | File |
|---|---|
| All six tiers, closed (pickaxe recipe) and open | `crafting-barrel/family-lineup.png` |
| Primary close-up, Iron, top and 3/4 | `crafting-barrel/close-up.png` |
| Wood-heavy recipe on the current board (right in the top view) and on an ash board (left) | `crafting-barrel/board-wood-recipe.png` (made by `crafting-barrel/board-compare.js`) |
| Gameplay distance, both boards | `crafting-barrel/gameplay-distance.png` |

## Texture Contract
New asset. Only two textures are new; every other face borrows:

| Texture | Size | Used on | Notes |
|---|---|---|---|
| `crafting_barrel_board` (new) | 16x16 | the body's up face, all six tiers | 1 px border hidden under the rim; grooves at x/y 5 and 10 |
| `crafting_barrel_diamond_stud` (new) | 16x16 | Diamond's four rim studs, uv 1x1 | |
| `upgraded_barrel_<tier>_top` / `_top_open` | 16x16 | front (body rows 1-16, rim row 0); rim up and inner faces (edge row or column) | shared with the Upgraded Barrel; not changed |
| `upgraded_barrel_<tier>_side` | 16x16 | east, west (turned 90/270, uv x 1-16), bottom (turned 90) | shared; not changed |
| `upgraded_barrel_<tier>_bottom` | 16x16 | back | shared; not changed |
| `upgraded_chest_gold_metal` | 16x16 | Gold's corner caps | shared with the Gold chest |
| `minecraft:block/barrel_{top,top_open,side,bottom}` | 16x16 | the plain tier | vanilla, not repainted |

No animations, no glow. The grid's items are drawn by the block entity renderer, not textured.

## Design Intent
A barrel lying on its side, lid forward, that a carpenter turned into a workbench: the recipe left out on the work
board is the decoration. Containers family (walnut in the tier's metal); plain is the vanilla barrel. The board must
let any item lying on it read at a glance (user, 2026-12-13: "lighter so the items stand out", one style on every tier).

## Current Strengths
- **Perfect family match**: lid, staves and back are the Upgraded Barrel's own pixels, so a Crafting Barrel next to an
  Upgraded Barrel of the same tier is visibly the same make. Keep borrowing; don't fork copies.
- **The tier reads from every side**: the rim carries the lid's frame metal, so even from above the tier is clear.
- **One board for all tiers** makes a row of mixed tiers read as one product line, and the light board pops against
  the dark walnut and metal; iron, coal, sticks and most coloured items read instantly (`close-up.png`).
- Staves turned to run front to back, with the Iron hoop standing upright, sells "barrel on its side" without new paint.
- At gameplay distance the silhouette (rim + gridded top) still reads as a crafting barrel (`gameplay-distance.png`).

## Current Weaknesses
1. **Wood items blend into the board.** The board (`#a5875e`, grooves `#5a4431`) has the same hue and lightness as
   oak planks (`#a2824e`-ish) and close to birch, jungle and spruce. Planks, logs, slabs, crafting tables and chests are
   the most common things laid in a crafting grid, so the recipe most often shown is the one that reads worst
   (`board-wood-recipe.png`, right). In game block items stand as small cubes with shaded sides, which helps, but their
   top faces still sit on a same-coloured board.
2. **Diamond's studs are sub-pixel** (0.5 x 0.5 px): invisible beyond a block or two, so Diamond looks like a plain
   dark-steel rim. Shape issue, for the modeller.
3. **The board is above the house ceiling** for light areas (mid grey). This was the user's explicit call and is right
   for its job, but it isn't recorded anywhere yet, so a later review would flag it.

## Storytelling Evaluation
Made by the same workshop that upgrades your barrels (same frame, same locks), used daily by the player at the heart
of a base, new (no wear, matching the containers' "crafted machines look new"). Cheap at plain (a barrel and a table),
expensive at Netherite. The board's light, well-kept wood says "work surface", which is the right story; nothing needs
wear marks.

## Material Evaluation
- **Walnut, tier metals, vanilla oak**: borrowed pixels, so identical to the family by construction.
- **Board wood** (new): reads as wood, gentle three-shade mottle, no seams. It's a new material in the mod: a light
  work-surface wood. Its hue collides with the commonest items (Weakness 1).
- **Grooves** `#5a4431`: clear, crisp 1 px lines; they read like a crafting table's grid.
- **Diamond stud** `#6fb7c4` / `#4f8a96`: right colours (visual language), too small to carry them.

## Minecraft Readability Evaluation
- **Primary**: the items on the board, which need the strongest contrast against it. Good for metal, coal, coloured
  items; weak for wood (Weakness 1).
- **Secondary**: the rim and lid metal (tier), the board grid. Good at all distances.
- **Tertiary**: stave grain, rivets, studs. Correctly quiet; the studs too quiet to exist.
- **Texel density**: 1 texel per pixel everywhere, except the studs (2 per px on 0.5 px parts: fine, but too small).
- No gradients, no zoom-only detail on the board.

## Cohesion Evaluation
- **Materials**: shared by construction with the Upgraded Barrels and Chests.
- **Manufacturing language**: same frame profile and locks; the Gold caps reuse the Gold chest's metal.
- **Colour logic** (`design/visual-language.md`): no glow, no colour meanings involved. The light board is new to the
  doc and needs recording as a work-surface exception to the mid-grey ceiling.
- **Age**: factory fresh, as the whole Containers family.

## Recommended Texture Changes
1. **Board: same lightness, cooler, greyer hue ("ash")**, so wood items separate from it while everything else still
   pops. `crafting_barrel_board` from `#9d7f57` / `#a5875e` / `#ad8f66`, grooves `#5a4431` → `#8f887a` / `#979080` /
   `#9f9888`, grooves `#4e4a42`. Keeps the user's "uniform and lighter" call; only the hue moves. Evidence:
   `board-wood-recipe.png`, left. *Alternative if the warm wood should stay*: keep the colour and accept the
   blending.
2. **Diamond studs 1 x 1 px** (for the modeller): `stud_*` from 0.5 x 0.25 x 0.5 to 1 x 0.25 x 1 px, centred on each
   rim corner, so Diamond reads as Diamond at block distance.

## Recommended Retexture Candidates
Now that this asset exists, are there earlier assets that should be revisited for visual consistency?

None. The Crafting Barrel borrows the Upgraded Barrels' textures instead of adding a new look, so it can't make them
look dated, and the board is a surface no other block has. (The Upgraded Barrels' own open questions are in their
brief, `design/briefs/upgraded-barrel.md`, and unaffected.)

## Visual-language updates (proposed; written only once approved)
- **Materials**, new row: *Work board (ash)* `#8f887a` `#979080` `#9f9888`, grooves `#4e4a42`; gentle three-shade
  mottle, no seams; used for the Crafting Barrel's top. "Above the mid-grey ceiling on purpose: items lying on it must
  stand out (user, 2026-12-13)." (Hexes follow change 1, or the current board's if that's declined.)

## Art Director Verdict
**Approved with changes.** It strengthens the Containers family by reusing it exactly, and its one new idea, the
recipe on show, is carried by one new texture. Change 1 makes that idea work for the recipes players lay most; change
2 lets Diamond read. No earlier assets need revisiting.

## Follow-up
- 2026-12-13, user picked both changes. Applied in `design/models/crafting-barrel.gen.js`: board → ash (`#979080`
  family, grooves `#4e4a42`), Diamond studs → 1 x 1 px. Previewed in ModelMaker (six-tier lineup); **approved** by
  the user the same day ("Looks good").
- Visual-language row (Work board, ash) and the house PBR table written into `design/visual-language.md`.
- PBR: the board's `_s` + `_n` come from `design/pbr/pbr-maps.js` (`house_work_board`); approved from
  `design/pbr/review/crafting-barrel-board.png`.
- Retexture candidates: none.
