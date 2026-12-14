# Design Brief: Backpack

Design brief for the Backpack in all five tiers: the worn model, the placed block, the item models, the fourteen upgrade items and the screen. Gameplay is settled in [the spec](../specs/backpack.md) (D1–D85); this brief covers only the look and the little motion it has. Status: **approved** (2026-12-14), with all five proposals in Builder Notes and the upgrade family.

## Hard Requirements
From the user (2026-12-14), word for word where possible:
- **"The look should be like a modern backpack think ltt group backpack"**: the LTT Store backpack is the reference for **shape and feel** (a structured slab, a clamshell zip, a clean face, a modern harness). **Inspiration only**: no LTT logo, lettering, orange or branding, and not a one-to-one copy of its panel layout (spec D82).
- **"light grey with a leather trim"**: light grey technical fabric at the **house's lightest** (andesite's ceiling, inside the mid-grey rule), with leather trim (D84).
- **The tier metal is the only accent** (D83): Andesite, Copper, Brass, Netherite show in the **hardware**: buckles, zip pulls, corner guards, a back-frame plate (D82). No orange, no other accent colour.
- **"Create mod style"**, **"grounded in world"** (D1, D4): it should look like a real object a Create engineer kitted out.
- **Each tier visibly adds its metal**, so other players can read your tier (D68).
- **Dyeable** like leather armour; the colour stays through every tier step (D48). The dye colours the **fabric only**.
- **Bedroll Upgrade** shows on the worn model (D58), under compression straps.
- **LED Light Upgrade** (it replaces the lantern) clips on the pack: a Veil light that follows the wearer, dyeable, a level-15 light when placed (D85).
- **A Create Wrench in the Tool Holder hangs visibly from the pack**; only the wrench shows, never the other tools (D71).
- **Works with the Clockwork Jetpack**: "When work with the clockwork jetpack the models should integrate in some way" (D13). The jetpack's **pack mode** builds its drum into the worn backpack.
- **Forms:** a 3D item model (house rule: real geometry at the standard angle); worn on the back (Curios `back` slot, or the chest slot without Curios), hidden when Curios' render toggle is off (D81); a placed block that faces the player and can be waterlogged (D43); five tiers; fourteen upgrade items (the Upgrade Base + 13 upgrades); the backpack screen in the Create GUI kit.
- **Recipe materials show through** where it's natural: the plain pack is leather, string and a chest (D22); upgrades are built from Create parts (D52, D69, D85).

House rules: dark, muted palette with mid-grey as the ceiling; accents as trims; no hazard stripes; no glow unless it means something; crafted things look new; ModelMaker preview first; nothing from All Rights Reserved mods copied (Create's own wrench is drawn from Create's model at runtime, not copied).

## Asset Type
**Item / wearable** with a **block** form. Not a character: no face, no personality.
- **Worn model:** on the player's body bone, in player-model pixels (1 px = 1/16 block). Body **10 × 11 × 5 px** (wide × tall × deep), standing 0.25 px off a chestplate's back.
- **Placed block:** the same pack at the same scale, standing on its base: about 10 × 12 × 7 px with the straps, inside one block.
- **Item model:** the pack, 3D, at the standard item angle.
- **Upgrade items:** 14 small 3D items sharing one mounting plate.
- **Screen:** Create GUI kit, previewed offline first.
- 16 px per block texture density, as the rest of the mod.

## Fantasy
**An engineer's everyday carry:** a clean, modern tech backpack that a Create engineer bolted good metal onto, with brass corner guards, proper buckles and gear clipped to it, and that they keep upgrading as the workshop grows.

## Hero Element
**The clamshell face.** A clean, light-grey slab framed by a dark zip, with two tier-metal zip pulls meeting at the top and metal corner guards on its corners. It's what everyone behind you sees, and it says the tier before anything else does: bare leather patches on the Plain pack, and dark netherite hardware with a skid rail round the base at the top tier. Everything else (the harness, the bedroll, the light, the wrench) supports that face and never covers its middle.

## Theme
A modern product made by a Create workshop: a technical fabric body in the house's lightest grey, leather where hands and the ground touch it, and **metal fittings in the tier's metal**, laid out as the Upgraded Chest's fittings ladder grows (each tier adds build as well as changing metal).

| Material | Shades (dark → ceiling) | Grain | Used for |
|---|---|---|---|
| Technical fabric (new) | `#6b6e6a` piping/seams, `#73766f` shade, `#7c7f79` field, `#848781`, `#8a8c86` ceiling | A faint ripstop grid: two close shades, a 1-texel line every 4 texels, barely visible | The slab body, side panels, shoulder straps. **Takes the dye** (muted to the house palette, value kept) |
| Leather (trim) | `#5a3f2c` `#6a4a33` `#7a5638` | Gentle, a stitch line one shade darker along edges | Grab handle, base panel (wraps 1 px up every side), strap ends, the wrench loop, the bedroll straps |
| Zip tape and teeth | tape `#3c424a`, teeth `#4a5059` (every other texel) | Clean | The clamshell zip round the face, the wing slots in pack mode |
| Carbon / polymer | `#26272a` `#323337` | Slight | Plain tier's buckles and pulls; the harness's back-panel mesh |
| **Gunmetal steel** (Andesite tier) | `#3f454c` rim, `#4a5159` `#535b63`, glint `#6b747d` | Gentle, smooth | The Andesite tier's hardware: modern steel, cool blue-grey, so it separates from the warm grey fabric by hue (user, 2026-12-14). Andesite-alloy grey was tried and vanished into the fabric |
| **Copper** (house) | `#7a4a2e` `#8a5434` `#9c5f3a` `#b87a4e` (highlights only) | Gentle | Copper hardware |
| **Brass** (on blocks, no highlights) | `#7e6832` `#8f7638` `#a3873f` | Gentle | Brass hardware; Netherite never shows brass |
| **Netherite** (armour ramp, worn gear) | rims `#241f20`, `#322727` `#3f303b` `#49393f` `#51444e`, edge `#5d565d`, highlight `#766a76` sparingly | Plum with warm flecks; the two darkest for rims and seams only | Netherite hardware, replacing every metal part |
| Bedroll canvas | oiled canvas `#6a604e` `#6f6552` `#756a55`, blanket edge `#5a5242` | Faint weave | The rolled bedroll |
| LED lens | cool white `#dfe9ec` core, `#b9cdd3` edge (emissive, takes the dye's colour) | — | The LED Light's lens, only while lit |

It sits beside the **Clockwork Jetpack** (worn together), the **Upgraded Chests and Barrels** (same tier metals and the same fittings ladder), the **Crafting Barrel** (its ash work board appears on the Crafting Upgrade) and the **Electric Lights** (the LED Light is one of the family).

**The fittings ladder** (each tier keeps what the last had and adds to it, all in its own metal):

| Tier | Hardware |
|---|---|
| **Plain** | No metal. Carbon buckles and pulls; **leather corner patches** (2-texel L's) on the face's four corners; leather handle and base |
| **Andesite** | **Modern gunmetal steel** (`#535b63`, not andesite-alloy grey, which vanished into the fabric) on the pulls, buckles and lamp trim, and **four corner guards** (user, modelling 2026-12-14: "Have the andersite accent pieces look like modern steel pieces", "gunmetal and change the top ones too") |
| **Copper** | Copper on all of that, plus **four rivets** along the base panel |
| **Brass** | Brass on all of that, plus **thin brass edge rails** down the side panels (the back frame showing through) and **brass handle anchors** (the flat handle's two end plates; leather on the tiers below) |
| **Netherite** | Netherite armour ramp on every metal part; everything the Brass pack has, plus a **netherite skid rail** round the bottom of the base. (Edge caps over the top corners were tried and dropped: user, modelling 2026-12-14, "extra plates that look bad on the side") |

## Shape Language
**Squares lead**: a structured slab with crisp 1-px chamfered corners, clean flat panels and straight seams, so it reads as modern and engineered. **Circles appear only where something round belongs there**: the Jetpack's drum port in pack mode, the bedroll's roll. No triangles.

## Silhouette Description
- **From behind, worn:** a neat upright rectangle, a little wider than the torso and nearly as tall, with a small leather handle loop on top and a dark zip line framing its face. Metal glints at its corners and at the two pulls up top. It reads as **"a modern backpack"** in one glance, never as a sack or a box.
- **From the side:** a slim, deep slab (5 px), standing straight off the back; the leather base wraps the bottom edge. With a Bedroll, a canvas roll sits under its outer half.
- **From the front:** nothing but the tops of the shoulder straps. The front straps were dropped (user, modelling 2026-12-14: "front straps will clash with things"), so armour, capes and chest items stay clean.
- **Placed:** the same slab standing on its leather base, face to you, straps curving out and down the back to leather ends like a real pack set down on the floor; the back shows **two padded panels with a vent channel** between them (the bare mesh read as black holes). With a Bedroll the roll **moves to the middle of the base** and the pack sits level on it, 3 px up (worn, the roll stays under the outer half for pack mode). **No wrench when placed**: it would hang into the floor; the loop stays (user, modelling 2026-12-14: placed pack approved, wrench hidden).
- **Item:** the slab three-quarters on, handle up, straps tucked behind; the corner guards and pulls tell the tier even at 16 px. **Always the bare pack** (tier and dye only, no Bedroll or lamp), and **drawn by the pack's own renderer** from the placed model, so the 5 tiers × 17 colours need no item JSONs (user, modelling 2026-12-14).

## Primary Forms
1. **Body slab** 10 × 11 × 5 px, chamfered 1 px on all vertical edges, fabric all over. Top edge at y 23.5 (just under the shoulder line, so the head can look up without clipping), bottom at y 12.5 (belt).
2. **Leather base panel**: the bottom 1.5 px, wrapping 1 px up every side.
3. **Harness**: two fabric shoulder straps (2 px wide) from the slab's top to the top of the shoulders, where they stop. No front straps, tabs or sternum strap.

## Secondary Forms
- **Clamshell zip**: a 1-texel dark zip line 1 texel inside the face's edge, all the way round, the face panel very slightly proud (0.25 px), so the slab reads as a case that opens.
- **Zip pulls**: two, tier metal, 1 × 2 texels, meeting near the top centre.
- **Corner guards / patches** as the fittings ladder says.
- **Grab handle**: a flat leather strap 4 px wide lying **flush** on the top centre, held by an anchor at each end: leather up to Copper, tier metal from Brass (user, modelling 2026-12-14: "make the handle sit flush").
- **Side panels**: plain fabric with a vertical seam; in pack mode they open as wing slots (below).
- **Back panel**: carbon-mesh panel against the player, only seen on the placed pack and the item.
- **Compression straps**: two short leather straps on the base that hold the Bedroll (only drawn when it's fitted).

## Interesting Features
- **The tier you can read from across a field.** The fittings ladder makes each step a visible upgrade, as on the chests: leather patches → gunmetal corners → copper rivets → brass rails → netherite skid rail.
- **Bedroll Upgrade:** an oiled-canvas roll, 3 px across and as wide as the pack, under the **outer half** of the base in two leather compression straps with tier-metal buckles. The inner half stays clear on purpose (pack mode).
- **LED Light Upgrade:** a small, squat **square beacon** on the **pack's top, at the right corner beside the handle**: a squat square lens (1.5 px across, 0.5 px tall) between a tier-metal bezel (1.75 px) and a tier-metal cap (1 px), the same accents as the rest of the bag; it lights all round (user: "have the light look like a round beacon so it looks like it will cast in all directions", "make the light smaller, more sleek", "with same accents as bag", then "make the lamp real squat, I liked the square shape before"); it glows cool white or the dye's colour, and the Veil light comes from the lens. Moved off the shoulder strap (user, modelling 2026-12-14: "Put the led on the backpack, front straps will clash with things"). Same place on the placed pack. Unlit (toggled off, or carried in the inventory) the lens is a dull `#4a5059`.
- **The hanging wrench:** shaped like **Create's Wrench** (user, modelling: "should look like the create mod wrench (at least a little)": brass handle, an andesite cog on its gear case, the open jaw); in game **Create's own Wrench model** (drawn from Create's item model at runtime, about 0.45 scale) hanging head-down from a leather loop at the face's **lower-left corner**, beside the corner guard. It **sways** gently as you walk (a pendulum, ±8°, lagging behind the body) and hangs still when you stop.
- **Pack mode (with the Clockwork Jetpack)**, built for our pack, replacing the Sophisticated Backpacks numbers (D13):
  - The **face becomes the drum's port**: a stepped dark-steel flange (`#4a5059`, 9 px across, 0.5 px ring, four rivets in the tier's metal) centred on the drum at **y 18.75** (the face's middle). The drum's face stands **0.65 px proud** of the pack's face and the key turns in the open. The zip still frames the face round it. The pack draws this flange; the jetpack's own flange (made for Sophisticated Backpacks) isn't drawn with ours.
  - The **side panels get zip-edged vertical wing slits** (z 5.75–7.5, y 14.5–23) where the ribs sweep out; the folded wings stow inside and unfold out through them.
  - The **duct mouths hang out under the inner half of the base**. They're 3.5 px deep, more than the 2.25 px the Bedroll leaves, so **with a Bedroll too the roll moves 1.25 px further out** (user, 2026-12-14).
  - The jetpack's pack-mode offsets, measured in ModelMaker (library entity `backpack_pack_mode`, jetpack space): frame **0** (not 1); drum and all it carries **1.25 px down and 1.25 px in**; ducts a further **1.25 px down and 3 px in**. Approved 2026-12-14.
- **The placed pack opens like a clamshell** (proposed, see Builder Notes): the face swings forward 35° from its bottom zip when someone opens it, and shuts when the last person closes it. It says "a case you open", the way the chest lid does.
- **Dye** colours the fabric and the zips (16 hand-tuned colours, spec D48, D86): handle, base, hardware, bedroll, wrench and LED keep their own colours, so a dyed pack still reads as the same well-made object. The approved fabric / zip pairs (2026-12-14) are in `design/visual-language.md` under "Backpack dye colours"; export them as recolour variants of the fabric and zip materials.

### Upgrade items (14)
A family by construction: every upgrade is **the Upgrade Base with one module mounted on it**, so they read as a set in a chest and each still has one big, readable shape at 16 px.
- **Upgrade Base**: a square mounting plate standing **upright**: a leather pad in an andesite-alloy frame (its recipe), with a clip tab on top; modules mount on the pad's face (user, modelling 2026-12-14: upright, not lying flat). Library kit `backpack_upgrade_base`; every item is saved as a library block `backpack_<name>_upgrade`.
- **Crafting**: a tiny 3x3 **ash work board** (the Crafting Barrel's material) on the plate.
- **Feeding**: a small **andesite funnel** with a golden carrot's leaves peeking out.
- **Magnet**: a horseshoe magnet in **muted red paint** (`#7a3a32`) with **bare iron poles** and a pinch of redstone dust at the bend (plain iron read as two grey blocks: user, 2026-12-14).
- **Tool Holder**: Create's **Brass Hand** gripping a leather loop.
- **Water Tank**: a stubby **fluid-tank canister** with a muted blue window.
- **Lava Tank**: the same canister **wrapped in copper sheet**, its window a small, partial lava glow (emissive rules: `_s` map).
- **Stack Upgrade I / II**: a compression block of iron sheets with one brass band (I), or two bands and a precision-mechanism cog on the front (II).
- **Refill**: a short **chute** segment.
- **Deposit**: a **brass funnel**.
- **Void**: a little **iron crucible** with a dark mouth and one ember line inside.
- **Compacting**: a miniature **press head** over a plate.
- **Bedroll**: a round canvas roll, a step lighter than the leather (`#82775f`), darker spiral ends, two leather straps with brass buckles.
- **LED Light**: the glowing square lens in an andesite bezel, **no cap** (facing you, the cap read as a hole: user, 2026-12-14).

### Screen
Create GUI kit (material band, dark body, separate inventory panel):
- **Band**: the pack's fabric with a leather lower edge and the **tier's metal** on its corner guards, so the screen shows the tier.
- **Approved at the GUI preview** (2026-12-14): [backpack-preview.html](../gui/backpack-preview.html), made from the kit textures by [backpack.gui.js](../gui/backpack.gui.js). Spec D87.
- **Storage panel** in the middle: 9 wide (27/45/63/81), Netherite 12 wide (108). Its band holds the title on the left and a recessed **search** field plus our **sort** button on the right; the quick-move buttons as on every screen.
- **Upgrade column** on the left, a kit panel of its own with the same band. Its slots are mounting plates: andesite rim (`#4a4d4a`, light edge `#8a8c86`), dark leather inside (`#2f241c`/`#3d2f24`). Beside each fitted upgrade, an **on/off switch**: a 4×9 slot, nub up and lit brass (`#c8a24a`) when on, down and grey when off; an upgrade switched off has its icon dimmed. Upgrades with settings get a **tab** on the column's left edge (dark leather, lit `#4a3d33` with a tier-metal pip when its panel is open).
- **Settings panel** on the right, one at a time, from its tab: Crafting = 3×3 grid, arrow, result box (as the Crafting Barrel); tanks = a recessed vertical gauge (water `#2f4a63`/`#3f5f7a`, lava `#9a4a22`/`#c06a2c`, tick marks), bucket in above, empty bucket out below, a reading like "38/64 buckets"; filtered upgrades (Magnet, Feeding, Deposit, Void, Compacting) = the Create filter slot alone with "Filter / Empty: all" (the Magnet adds its range line), since the filter's own mode is the allow/deny and on/off is the slot's switch; Tool Holder = 6 tool slots, 3×2; Bedroll = a Sleep button and a dim line saying why it can't sleep yet. Stack I/II, Refill and the LED have no tab.
- **Bands**: every panel's band (column, storage, settings) takes the fabric or dye; the title turns light (`#e6dee0`) on dark dyes.
- **Inventory panel** centred under the storage panel, as on every screen.

## Rig Requirements
Few moving parts; for the modeller:

| Bone | Parent | Pivot | Moves |
|---|---|---|---|
| `root` | player body | 0, 0, 0 | Static; 0.25 px off a chestplate's back face |
| `pack` | `root` | back face | Static |
| `face` | `pack` | bottom front edge of the face (y 12.5, front) | Placed only: swings 0 → 35° open (if approved) |
| `wrench` | `pack` | the loop at the face's lower-left corner | Pendulum sway ±8° while walking, lagging the body; still at rest |
| `bedroll`, `led`, `wrench_loop`, `wing_slots`, `drum_port` | `pack` | — | Shown or hidden by upgrade and pack mode; no motion |
| `harness` | `root` | — | Static (worn only) |

Preview clips: `walk_sway` (wrench, 1 s loop), `place_open` / `place_close` (0.3 s each, overshoot 3° and settle), plus stills of each tier and of pack mode.

## Fun Score (1-10)
**8.** Clean enough to want to wear, with the tier, the bedroll, the light and a Create wrench all readable at a glance, and it turns into the Jetpack's housing when both are worn. The clamshell opening on the placed pack and the swaying wrench give it life without noise.

## Builder Notes
- **Tool:** ModelMaker (namespace `comedymonkeysaddons`, 1.21.1), preview first. Tiers through `export_variants`; save the finished pack as a library entity, and the mounting plate as a **kit** the 14 upgrades build from.
- **Proportions (worn):** body 10 × 11 × 5, y 12.5–23.5, x ±5, z 1.25–6.25 behind the torso (with a chestplate's 1 px). Handle 4 × 0.35, flush. Shoulder straps 2 px wide, stopping at the shoulder tops. Bedroll 3 Ø × 10, under z 3.75–6.75. LED beacon 1.75 × 1 × 1.75. Wrench about 7 px long.
- **Don't lose:** the clean face (nothing covers its middle except the drum in pack mode); the tier ladder's added build; the dark rim on andesite hardware; leather where hands and ground touch.
- **Arms:** the body is 10 wide (x ±5), the narrowest that takes the drum's 10 px flange. It overlaps the arms' path by 1 px at most when they swing back; keep the wrench, buckles and bedroll inside x ±5 so nothing else meets an arm.
- **Head:** top at y 23.5; check with the head looking straight up.
- **Dye:** fabric faces on their own elements with a `tintindex`; leather, metal, zip, carbon and lens never tinted. Test dyes on a black, a white, a red and a lime pack: the dye must read but stay muted.
- **Netherite:** the two darkest armour shades only on rims and seams, never on fields or guards (they read as holes).
- **Pitfalls:** tier hardware vanishing into the grey fabric (why the Andesite tier is gunmetal); the ripstop grid turning into stripes (keep it to a whisper); 0.25 px face lip z-fighting with the zip (offset, don't overlap); Create's wrench model scaled from its item transform, not copied.
- **Screenshots for review:** worn from back, side and front, with and without a chestplate; the five tiers in a row; three dyes; with Bedroll, LED (lit, in a dark cave under Aetheris) and wrench; **pack mode with the Clockwork Jetpack, folded and wings open**; placed in the world (closed and open), alone and on its bedroll; the item row of 5 tiers; the 14 upgrades in a chest; the screen at 27 and 108 slots.
- **Approved by the user, 2026-12-14** (proposed by this brief, not in the spec):
  1. The **placed pack opens like a clamshell** (face swings 35°) while someone has it open.
  2. The **wrench sways** as you walk.
  3. **Placement:** the LED as a squat beacon on the pack's top right (moved off the strap while modelling); the wrench at the face's lower-left corner; the Bedroll under the outer half of the base (leaving room for the jetpack's ducts).
  4. **The fittings ladder** as tabled above (what each tier adds).
  5. The **Upgrade Base as a mounting plate** that every upgrade shares, and the 14 modules listed.
