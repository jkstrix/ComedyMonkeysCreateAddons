# Design Brief: Crafting Barrel

Gameplay: `design/specs/crafting-barrel.md` (ready for development). Family: the Upgraded Barrel and Chest
(`design/briefs/upgraded-barrel.md`, `design/briefs/upgraded-chest.md`); read those first: this brief shares their
tier language and only adds what's different.

## Hard Requirements

From the user (2026-12-13):
- "a barrel with a crafting grid on top".
- "can be upgraded using the chest upgrades": plain, Copper, Iron, Gold, Diamond, Netherite each need a look.
- "items aren't removed from the crafting grid when you close it and show on top": the grid's items are drawn on the
  top face, in their grid cells (block entity renderer).
- Always upright, turned horizontally to face the player (spec D11).

From the house rules:
- Same tier language as the Upgraded Barrel and Chest: the same metals, the same 1 px bevelled frame, dark walnut, the
  fittings ladder (`design/briefs/upgraded-chest.md`, Secondary Forms).
- Restrained, Create-like; accents are trims; light areas mid grey at most (`design/visual-language.md`).
- Preview in ModelMaker before anything goes into the mod.

From the spec and code:
- Blockstate: `facing` (4 horizontal), `tier` (plain + 5), `open`.
- Behaves as a full block: occludes, solid on every face for building against.
- The top must give the renderer a **flat, readable 3x3 surface** with fixed cell centres.

## Asset Type

Block, 16 px, `java_block`, NeoForge 1.21.1, namespace `comedymonkeysaddons`. 4 facings x 6 tiers x open/closed.
Static model plus a block entity renderer for the grid items (and the same items on contraptions).

## Fantasy

A barrel lying on its side, lid facing you like a vanilla barrel placed facing forward, that a carpenter turned
into a workbench: its upper side is a gridded work board with the recipe still lying on it, and the barrel holds the
stock behind its lid.

## Hero Element

**The gridded work board on top with the recipe lying in it.** A shallow tray set into the lid, nine cells, and the
player's own items sitting in them. From a few blocks away it says "crafting"; up close it says *what* is crafted
here. No other part competes with it.

## Theme

The Containers family: walnut in a riveted metal frame (Upgraded Chests and Barrels).

| Material | Shades | Where |
|---|---|---|
| Dark walnut | `#3b2a1f` `#4e3626` `#634532` | staves, work board, lid (upgraded tiers) |
| Groove / gap | `#2a1d15` | the grid's dividers, stave gaps |
| Tier metal | from the chest brief's ladder: copper `#7a4a2e` `#9c5f3a` `#b87a4e`; iron `#2f343b` `#3c424a` `#5f656e`; gold `#8f7638` `#b08f45` (`#c9a75a` highlights only); diamond: dark steel with studs `#6fb7c4` `#4f8a96`; netherite block ramp `#241e1f` `#31292a` `#3a3233` `#443a3b`, highlight `#5d5052` | rim, hoops, fittings, lock |
| Plain | **vanilla barrel colours**: oak staves with vanilla's dark bands, vanilla's barrel lid (user, 2026-12-13) | the un-upgraded Crafting Barrel |

Sits beside: the Upgraded Barrel (same staves and hoops), the Upgraded Chest (same lock ladder), Create's casings.

## Shape Language

Squares: a stable, square workbench. Round only for rivet heads and the diamond studs, as in the family.

## Silhouette Description

A barrel lying on its side, lid forward (user, 2026-12-13: "looks like a barrel facing forward, crafting grid on
top"), whose top edge has a 1 px raised rim, so the top reads as a shallow tray. From the front: a barrel lid. From the
side: horizontal staves running front to back, with a lipped top. From above: a framed 3x3 board with items in it. In the inventory (the
standard block angle) the grid and the rim show at once: "a barrel with a crafting grid".

## Primary Forms

1. **Body**: 16 x 15 x 16 cube (y 0 to 15), a barrel lying on its side: the left, right and bottom faces are the
   barrel's staves running **front to back**, hoops at the front and back edges (the Upgraded Barrel's side texture
   turned 90 degrees, as vanilla does for a barrel facing north). The back is the barrel's bottom end.
2. **Rim**: four 1 px-wide, 1 px-tall strips round the top edge (y 15 to 16), in the tier's metal (plain: darkest
   walnut). Together with the body this is still a full 16 px block.
3. **Work board**: the body's top face at y 15, inside the rim: three 4 x 4 cells with 1 px dividers
   (1 rim + 4 + 1 + 4 + 1 + 4 + 1 rim = 16). The cells are calm, low-contrast walnut so items read on them; the
   dividers are the dark groove colour, not metal, so the top never becomes a sheet of brass.
4. **Front = the barrel's lid** (user, 2026-12-13): the front face is the barrel's lid end, as on a vanilla barrel
   facing forward, carrying the tier's lock (the Upgraded Barrel's `_top`; plain: vanilla `barrel_top`). **Open**
   swaps it to the open lid (`_top_open`; plain: vanilla `barrel_top_open`). Because the top is 15 px tall, the
   lid face is painted on the 15 px front plus the rim's front strip, so it still reads as one round-ended lid.

## Secondary Forms (the tier ladder)

The Upgraded Barrel's own ladder, carried by its own textures (painted, no extra geometry on the body):

| Tier | Lid and staves (from the Upgraded Barrel / vanilla) | Rim (new geometry) |
|---|---|---|
| Plain | vanilla barrel: oak staves, dark bands, vanilla's lid | oak, vanilla's dark band colour |
| Copper | the copper frame; copper hasp on the lid | copper |
| Iron | + riveted middle hoop; hasp with a ring | iron |
| Gold | + corner brackets; lock plate with a keyhole | brass, with small corner caps a quarter pixel proud (as the chest's) |
| Diamond | + corner studs; plate with a stud | dark steel, a muted cyan stud at each corner |
| Netherite | + plated corners, recessed staves; heavy lock | netherite (block ramp) |

The work board's cells are walnut on every upgraded tier and oak on the plain one, so the items always sit on a calm
wood surface.

## Interesting Features

- **The recipe is the decoration.** A wall of Crafting Barrels shows nine different recipes on top, like a workshop
  where everyone left their work out. Nothing else needs to be added for interest.
- **Items in the cells** (renderer): each item lies flat, centred in its cell, about 4 px across (scale 0.25), turned
  with the facing so the grid reads the same as in the screen (the top row is the far side, seen from the front).
  Block items sit as small 3 px cubes. They sit ½ px above the board so they never z-fight.
- **The lid is the barrel**: it keeps the family's lock ladder in view from the front, where the player stands to
  use it, and makes a Crafting Barrel and an Upgraded Barrel facing the same way a matched pair.

## Rig Requirements

No animated parts. Changes by state only:
- `open`: lid texture swap (`front` and `front_open`).
- `tier`: per-tier textures; Gold's corner caps and Diamond's studs as rim elements.
- `facing`: blockstate y rotation; the renderer turns the items with it.

## Fun Score (1-10)

8: a familiar barrel with one strong idea, the recipe left out on top, which is readable, useful at a glance and
makes rows of them look like a lived-in workshop.

## Builder Notes

- Reuse the Upgraded Barrel's own textures where a face is the same (lid, open lid, staves) and vanilla's barrel
  textures for the plain tier, so the family matches exactly; only the work board and rim are new.
- New textures: `crafting_barrel_<tier>_top` (the work board) and the rim's; the other faces point at
  `upgraded_barrel_<tier>_{top,top_open,side,bottom}` (plain: `minecraft:block/barrel_*`). Models `crafting_barrel_<tier>` and `_open`; the item uses the
  closed plain or tier model at the standard block angle.
- Don't lose: the 1 px rim (the tray reading), calm cells, the dark dividers, the lid with its lock on the front, the
  staves running front to back.
- Pitfalls: brass dividers or a bright board (items vanish against it); a lock on the top (the items sit there); tools
  or extra props competing with the grid.
- Preview in ModelMaker, with sample items in the cells (an iron-pickaxe recipe: 3 iron, 2 sticks), all six tiers in a
  row, closed and open, from the front at eye level, from above, and at inventory angle.

## Choices agreed (2026-12-13)
1. **Opening**: the barrel lies on its side, lid forward; the lid opens (user: "looks like a barrel facing forward,
   crafting grid on top").
2. **Plain tier**: vanilla barrel colours (user).
3. **Rim**: 1 px raised rim, so the top reads as a tray (user).
Brief approved to build (user, 2026-12-13).
