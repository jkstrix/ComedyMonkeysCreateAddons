# Backpack: Systems Spec

Status: ready for development  ·  Related: [brief](../briefs/backpack.md) (approved 2026-12-14); [Clockwork Jetpack spec](clockwork-jetpack.md) (pack mode, Curios slots), [Crafting Barrel spec](crafting-barrel.md) (crafting grid rules), [Upgraded Chest dossier](../dossiers/upgraded-chest.md) (the chest tiers it deliberately does not use)  ·  Quick read: [backpack.page.html](backpack.page.html)

## Concept
User, 2026-12-14: "I want to create a create mod style backpack, with create mod friendly upgrades, including auto feeding, magnets, upgrade tiers, crafting table, an tool holder that auto switches, and storage upgrades for water and lava. It should feel grounded in world and the lowest tier should be easy to build". Also: "This would replace the backpack mod that is currently in the modpack".

Clarified: a leather backpack you can carry, wear or set down, built up the Create way: wrap it in Andesite Alloy, Copper, then Brass for more room, and finish it in Netherite. Add-on upgrades fit into a few slots that grow with the tier: Feeding, Magnet, Crafting, Tool Holder, Water Tank, Lava Tank and a two-step Stack Upgrade. It replaces Sophisticated Backpacks in the user's Clockwork Commonwealth pack.

## Decisions
| # | Area | Decision | Source |
|---|---|---|---|
| D1 | What it is | A **backpack** in the Create style | user, 2026-12-14 |
| D2 | Upgrades wanted | **Auto-feeding**, **magnet**, **crafting table**, **tool holder that auto-switches**, **water and lava storage** | user, 2026-12-14 |
| D3 | Tiers | The backpack has **upgrade tiers** | user, 2026-12-14 |
| D4 | Feel | **Grounded in the world**: reads and behaves like a real object | user, 2026-12-14 |
| D5 | First tier | The **lowest tier is easy to build** | user, 2026-12-14 |
| D6 | Jetpack | Must work with the Clockwork Jetpack: the jetpack has its own Curios slot and a **pack mode** that builds its drum into a worn backpack | existing rule, Jetpack spec D7, D23; jetpack brief "pack mode" |
| D7 | Screen | Create-style GUI kit (material band, dark body, separate inventory panel), previewed offline first | existing rule ([[gui-kit-create-style]]) |
| D8 | Quick moves | Quick-move buttons, mouse-wheel moves and the sort button (`QuickTransferMenu`) | existing rule ([[quick-transfer-everywhere]]) |
| D9 | Sounds | Worn gear plays only one-shots, never a running loop | existing rule ([[worn-items-no-running-sounds]]) |
| D10 | Mod rules | Mod id has no "create"; anything placeable has a BlockItem (Carry On); item model is real 3D geometry | existing rule |
| D11 | Crafting grid | The crafting upgrade follows the Crafting Barrel's crafting rules (see D33) | existing rule, Crafting Barrel D9 |
| D12 | Replaces | It **replaces Sophisticated Backpacks** in the user's **Clockwork Commonwealth** pack (Thoomp Launcher, `clockwork-commonwealth-5e984a`). Out go `sophisticatedbackpacks-1.21.1-3.26.21`, `sophisticatedbackpackscreateintegration-0.2.3`, `sophisticatedcore-1.5.35` and `sophisticated_jei_index-1.2.4`. Staying: Curios 9.5.1, Corpse 1.1.22 + Corpse Curios Compat 4.2.1, Carry On, Inventory Profiles Next, Create Jetpack (+ Curios) | user, 2026-12-14; revised 2026-12-14 (first check looked at FXNT Create 3, the wrong pack) |
| D13 | Jetpack pack mode | Pack mode is redone for **our** backpack; the jetpack brief's Sophisticated Backpacks measurements no longer apply once it lands. **The two models must integrate when worn together** (art stage), and the Bedroll, LED Light and tier metal (D58, D85, D68) must leave room for the drum and wings | follows D6, D12; confirmed by user, 2026-12-14 |
| D14 | Tier ladder | **Plain** backpack first, then a **Create metal ladder** (its own tiers, not the chest upgrades) | user, round 1 (2026-12-14) |
| D15 | Upgrading a tier | **Wrap the previous tier's backpack in ingots** (backpack in the middle of the crafting grid, 8 ingots round it). Contents and upgrades carry over | user, round 1 |
| D16 | Netherite tier | Top tier at a smithing table (see D21) | user, round 1 |
| D17 | Form | An **inventory item** that works from anywhere in the inventory; it can **also be worn** (back) **or placed** as a block | user, round 1 |
| D18 | Upgrade slots | Add-on upgrades sit in **upgrade slots whose number grows with the tier** (D36) | user, round 1 |
| D19 | Old backpacks | **No conversion** from Sophisticated Backpacks: nobody in the pack has any yet | user, round 1 |
| D20 | Ladder metals | **Plain → Andesite → Copper → Brass → Netherite**. Andesite wraps with Andesite Alloy, Copper with Copper Ingots, Brass with Brass Ingots | user, round 2 (2026-12-14) |
| D21 | Netherite step | Vanilla **Netherite Upgrade Smithing Template** + Brass Backpack + **1 Netherite Ingot**, at a smithing table | user, round 2 |
| D22 | Plain recipe | Day-one vanilla: **leather, string and a chest** (6 leather, 2 string, 1 chest) | user, round 2 |
| D23 | Upgrade power | Upgrades need **no power or fuel**: always on, but **each can be toggled off** ("magnets can be annoying") | user, round 2 |
| D24 | Tool holder | Holds tools. **Starting to break a block** while holding a tool or an empty hand swaps the **best tool** from the holder into the main hand (the held one goes into the holder); **hitting a mob** swaps in the best weapon the same way. Never swaps while holding a block, food or anything else. Real items move, so durability and enchantments stay honest | user, round 3 (2026-12-14) |
| D25 | Magnet | Pulls **dropped items** within a radius into the backpack. **Create-safe**: never takes items off belts, depots, chutes or out of Create machines, nor items the player just dropped. **Filtered with Create's own filters** (a List Filter or Attribute Filter in its filter slot; no filter = everything). The filter is the whole config: its own whitelist/deny mode decides allow or deny, so the upgrade has no allow/deny switch of its own (same for every filtered upgrade: Feeding, Deposit, Void, Compacting). Toggle on its slot and by a key | user, round 3; filters user, 2026-12-14; no own switch user, GUI preview |
| D26 | Feeding | Eats from the backpack as soon as a food's **whole value fits** in the hunger bar (nothing wasted). **Skips harmful foods** (rotten flesh, spider eye, pufferfish, poisonous potato, suspicious stew). **Filtered with Create's own filters**, as the magnet (the filter's own mode decides allow or deny; no filter = any safe food). Eats instantly with the eating sound | user, round 3; filter user, 2026-12-14 |
| D27 | Tanks | **Two upgrades: Water Tank and Lava Tank**, each holding its one fluid; capacity grows with tier (D37); bucket in/out slots on the screen. The **Lava Tank needs Copper tier or higher**. Create pipes and pumps fill and drain a **placed** backpack | user, round 3 |
| D28 | Tier = size only | A tier step adds **slots only**, never bigger stacks | user, 2026-12-14 |
| D29 | Stack Upgrade | Bigger stacks come from a **Stack Upgrade** with **two tiers** (I and II) | user, 2026-12-14 |
| D30 | Stack sizes | **Stack Upgrade I ×2, II ×4** (stackable items only: 64 → 128 → 256). One Stack Upgrade per backpack; II is made from I | user, round 4 (2026-12-14) |
| D31 | Several backpacks | A player may carry several, and **every carried backpack's upgrades work**. Backpacks never go inside backpacks | user, round 4 |
| D32 | Death | **With Corpse** (or another grave mod that catches the death): the backpack goes into the corpse with everything else and **returns to the slot it was in** (Curios back slot via Corpse Curios Compat, chest slot or inventory slot) when the corpse is emptied. **Without one:** it's **set down as a block** where the player died (nearest safe spot if that's lava or the void), never despawns, keeps everything, and only its owner can open or take it until they pick it up | user, rounds 4 and 5 (2026-12-14) |
| D33 | Crafting upgrade | **Crafting Barrel rules**: a 3x3 grid on the backpack screen that keeps its items when closed, refills from the backpack then the player's inventory after a craft, shift-click makes at most one grid's worth, remainders into the emptied slot or to the player | user, round 4; Crafting Barrel D9 |
| D34 | Names | Backpack, Andesite Backpack, Copper Backpack, Brass Backpack, Netherite Backpack. Upgrades: Upgrade Base, Feeding Upgrade, Magnet Upgrade, Crafting Upgrade, Tool Holder Upgrade, Water Tank Upgrade, Lava Tank Upgrade, Stack Upgrade I, Stack Upgrade II | approved defaults, round 5 |
| D35 | Storage slots | Plain **27**, Andesite **45**, Copper **63**, Brass **81**, Netherite **108**. Screen layout: D87 | approved defaults, round 5 |
| D36 | Upgrade slots | Plain **2**, Andesite **3**, Copper **4**, Brass **6**, Netherite **8**. One of each upgrade per backpack (13 kinds, so even Netherite chooses) | user, 2026-12-14 (revised from 1–5 once the extras made 12 kinds) |
| D37 | Tank capacity | Per tank: Plain **4** buckets, Andesite **8**, Copper **16**, Brass **32**, Netherite **64** (config) | approved defaults, round 5 |
| D38 | Magnet details | Radius **5 blocks** (config). Also skips items an Encased Fan is processing and items a funnel just ejected; ignores items the player dropped for **2 s** | approved defaults, round 5 |
| D39 | Tool holder details | **6 tool slots** (was 4; user, GUI preview 2026-12-14). "Best" = fastest tool for the block, or highest attack damage for a mob; swaps only if the holder's tool beats the one in hand | approved defaults, round 5 |
| D40 | Several backpacks, order | The **worn backpack goes first**, then the inventory in slot order. The first magnet with room takes the item; the first holder with a better tool swaps; at most one bite per feeding check | approved defaults, round 5 |
| D41 | Wearing | Curios **`back`** slot, or the chest slot without Curios. It works worn or not; wearing shows it on the back, gives the Jetpack pack mode, and makes it the one the key opens | approved defaults, round 5 |
| D42 | Keys | **B** opens the worn backpack (else the first in the inventory). "Toggle magnet" key, unbound by default. Right-click with it in hand opens it too | approved defaults, round 5 |
| D43 | Placing | **Sneak-right-click a surface** with it in hand to place it (faces the player, waterloggable); right-click opens it; **sneak-right-click with an empty hand** picks it up, and **puts it on if the back slot is empty**: the Curios back slot by default, the chest slot without Curios; if that slot is taken it goes into the inventory (user, 2026-12-14). BlockItem, so Carry On can carry it | approved defaults, round 5 |
| D44 | Other players | Anyone can open a **placed** backpack, as a chest, except a death backpack (owner only, D32). Nobody opens a backpack someone is wearing | approved defaults, round 5 |
| D45 | Automation | A placed backpack is an **item store like a chest**: hoppers, chutes, funnels and arms **put in and take out** on every face (user, 2026-12-14). It offers its **tanks** to Create pipes and pumps. Upgrades, tool slots and the grid are never reachable. On a contraption it moves as **mounted storage** | approved defaults, round 5; item store confirmed by user, 2026-12-14 |
| D46 | Info | Comparator reads storage fill; goggles show tier, fill and tank levels | approved defaults, round 5 |
| D47 | Contents | No backpacks inside backpacks, at any depth (D79); shulker boxes allowed. The Stack Upgrade grows stackable items only | approved defaults, round 5 |
| D48 | Dye | Dyeable with the **16 vanilla dyes**, each a **hand-tuned fabric colour** muted to the house palette (no leather-style mixing: a new dye replaces the old one). The colour carries through every tier step. Undyed is the house-light grey | approved defaults, round 5; changed by the user while modelling, 2026-12-14 ("16 hand-tuned colours") |
| D49 | Fire and blasts | The Netherite Backpack survives lava and fire (item and placed); placed, it's blast-proof like Netherite storage | approved defaults, round 5 |
| D50 | Sounds | Open from hand or the B key: leather rustle + buckle clink. **Open a placed pack (right-click): a zipper.** **No close sound.** **Put on from placed (D43): vanilla leather armour equip.** Tool swap: a soft clink; feeding: vanilla eating; magnet: vanilla item pickup. One-shots only (D9) | approved defaults, round 5; placed zip, no close, put-on user, 2026-12-14 |
| D51 | Teaching | A **Ponder** scene (placed backpack with funnels and pumps), **JEI info** for each upgrade, **advancements** for the first backpack and the Netherite one | approved defaults, round 5 |
| D52 | Upgrade recipes | **Upgrade Base** (×2): Leather in the middle, Andesite Alloy round it. **Crafting**: Base + Crafting Table. **Feeding**: Base + Andesite Funnel + Golden Carrot. **Magnet**: Base + 2 Iron Sheets + Redstone. **Tool Holder**: Base + Brass Hand + Leather. **Water Tank**: Base + Fluid Tank. **Lava Tank**: Base + Fluid Tank + 4 Copper Sheets. **Stack I**: Base + 4 Iron Sheets + Chest. **Stack II**: sequenced assembly on Stack I (Brass Sheet, Precision Mechanism, press). Tuned in play | approved, round 5 |
| D69 | Extras' details | Approved as proposed: Refill = Base + Chute; Deposit = Base + Brass Funnel; Void = Base + Lava Bucket + 2 Iron Sheets; Bedroll = Base + any Bed; Compacting = Base + Mechanical Press. Bedroll: a Sleep button, vanilla sleep rules (night or storm, no monsters near), refuses in the Nether and End. With Deposit fitted, sneak-click on a container deposits instead of placing. Void and Compacting act on items coming in, never on what the player puts in by hand. Rain-fed tank +1 bucket per 30 s (config). Emergency eating skips Enchanted Golden Apples unless the filter allows them. Hotbar swap key unbound, swaps with the pack's top row. Alt-click a slot to lock it | user, 2026-12-14 |
| D70 | Tool choice | In order: **durability guard** (never swaps in a tool with ≤ 10 durability left); **Silk Touch** for blocks that drop nothing without it (glass, ice, ender chests, bookshelves: a `silk_touch_preferred` tag); **Fortune** for `c:ores`; otherwise the fastest | user, 2026-12-14 |
| D71 | Wrench in the holder | The Tool Holder also takes a **Create Wrench**, and a wrench in the holder **hangs visibly from the pack** (art stage). **Only the wrench hangs** on the worn pack; other holder tools don't show | user, 2026-12-14; wrench-only, round 7 |
| D74 | Sneak + scroll | **Sneak and scroll** cycles the Tool Holder's tools (wrench included) into the main hand, with the same rule as the auto-swap: only from a tool or an empty hand; the held tool goes into the holder. Yields to Create's scroll value boxes when looking at one | user, round 7 (2026-12-14) |
| D75 | Refill: broken tools | When a tool **breaks in hand**, Refill puts the same kind of tool (same item) from the backpack in its place | user, round 7 |
| D76 | Magnet HUD | A small icon by the hotbar shows while any carried Magnet is on | user, round 7 |
| D77 | Rejected extras | Water dousing fire; hiding the worn pack | user, round 7 |
| D78 | Nesting | A backpack **may go inside shulker boxes, bundles and Create packages** (so packages can deliver one) | user, round 8 (2026-12-14) |
| D79 | No backpack one layer down | A backpack **refuses any container item that holds a backpack** (a shulker, bundle or package with a backpack in it), so "no backpacks inside backpacks" holds at every depth | user, round 8 |
| D80 | Packed-away packs | Only backpacks **worn or directly in the inventory** are active; one inside a shulker, bundle or package runs nothing | user, round 8; narrows D31 |
| D81 | Curios render toggle | The worn model **hides when Curios' own render toggle** for that slot is off (the eye button in the Curios screen). No toggle of our own (D77) | user, 2026-12-14 |
| D82 | Look | A **modern backpack**, with the LTT Store backpack as the reference for shape and feel: a structured slab silhouette, clean panels, a clamshell zip, a modern harness. **Inspiration only**: no LTT logo, branding or one-to-one copy. **Create hardware**: the tier shows in its metal parts (buckles, zip pulls, corner guards, a back-frame plate), refining D68. The Bedroll, LED Light and wrench sit on modern attachment points (compression straps, a strap clip, a loop), the art stage's call | user, 2026-12-14 |
| D83 | Accent | **The tier metal is the only accent**; no orange or other accent colour (visual-language: one small accent at most, no saturated colour) | user, 2026-12-14 |
| D84 | Body material | **Light grey technical fabric at the house's lightest** (around andesite's ceiling, `#7c7f79`–`#8a8c86`, inside the mid-grey rule) with **leather trim** (grab handle, base panel, strap ends: the recipe's leather). Dye colours the fabric (D48). The art stage adds the fabric to `design/visual-language.md` | user, 2026-12-14 |
| D85 | LED Light Upgrade | Replaces the lantern: an **upgrade** (takes an upgrade slot) that clips on the pack and casts a **Veil point light that follows the wearer**, like the Electric Lights' cast light (Veil ships with Sable and Create Aeronautics). Visual only: no vanilla light level, so mobs still spawn and torches still matter. **Cool white by default, dyeable like the Electric Lights** (right-click the upgrade with a dye, the dye isn't used up). Recipe: **Upgrade Base + Light Strip**. Shines when **worn or placed**; dark when carried in the inventory. **Placed, it's a real light source: block light level 15**, like a lantern (lights blocks, stops mob spawns), plus the Veil light (user, 2026-12-14). Toggle on its slot; no power (D23). Without Veil it only glows on the model | user, 2026-12-14 |
| D86 | What the dye colours | **The fabric and the zips** (the zip takes a darker shade of the dye). Leather, tier metal, the bedroll, the wrench and the LED keep their own colours. So the art needs 16 fabric and zip colour pairs, plus undyed, previewed before the mod | user, modelling 2026-12-14 |
| D87 | Screen layout | Approved at the GUI preview (`design/gui/backpack-preview.html`, made by `design/gui/backpack.gui.js`). **Storage panel** in the middle, **9 wide** (3/5/7/9 rows), **Netherite 12 wide** (12×9); its band holds the title, the **search field** (48 px on 9-wide, 80 on Netherite, so the longest title fits) **and our sort button** (right end). **Upgrade column** on the left, its own kit panel: one mounting-plate slot per upgrade slot (2–8), an **on/off switch beside each slot** (D23), and a **tab on the left edge** for each fitted upgrade that has settings (the lit tab's panel is open). **Settings panel** on the right, one at a time, opened and closed from its tab: Crafting = 3×3 grid + result (as the Crafting Barrel); Water/Lava Tank = recessed vertical gauge, bucket-in slot above an empty-bucket-out slot, "38/64 buckets" reading; Magnet, Feeding, Deposit, Void, Compacting = **the Create filter slot only** ("Empty: all"; the Magnet also shows its range), no allow/deny or on/off buttons (D25); Tool Holder = its 6 tool slots, 3×2 (D39). Bedroll = a tab too, its panel a **Sleep button** (D69) and a line saying why it can't sleep yet (day, monsters near). Stack I/II, Refill and the LED have no settings, so no tab (the LED's colour comes from a dye, D85). **Inventory panel** centred under the storage panel (GAP 4). Every band (column, storage, settings) is the pack's fabric or dye with a leather lower edge and tier-metal corner guards; the title turns light on dark dyes | user, GUI preview 2026-12-14 |
| D72 | Placed pack access | Stays **anyone can open** (D44); no lock | user, 2026-12-14 (confirmed) |
| D73 | Magnet on contraptions | A placed pack riding a contraption, train or Aeronautics ship **keeps running its Magnet** while it moves, Create-safe rules and filter still applied. **When the pack is full, items overflow into the contraption's other mounted storage** (vaults, chests): a vacuum train | user, 2026-12-14; overflow, round 7 |
| D53 | Sorting | **Our sort button only.** Inventory Profiles Next is switched off on the backpack screen (no IPN buttons, sorting or moves there), so stacks over 64 are never clamped | user, 2026-12-14 |
| D54 | Placed magnet | A **placed** backpack keeps running its **Magnet** (no extra upgrade), and hoppers, chutes, funnels and arms pull from it, so a set-down pack sweeps up stray items for a sorting line. Create-safe rules and the filter still apply; the slot toggle turns it off | user, 2026-12-14 |
| D55 | Refill Upgrade | When a hotbar stack runs out, a matching stack (same item and components) moves in from the backpack | user, extras round (2026-12-14) |
| D56 | Deposit Upgrade | Sneak-click a chest, barrel, Item Vault or Crafting Barrel with the backpack to unload items that storage already holds, or that pass the upgrade's Create filter | user, extras round |
| D57 | Void Upgrade | Destroys items that pass its **Create filter** as they come into the backpack (no filter = voids nothing) | user, extras round |
| D58 | Bedroll Upgrade | A bedroll strapped under the pack: **sleep anywhere** it's night, **without setting your spawn**. Shows on the worn model | user, extras round |
| D59 | Compacting Upgrade | Squeezes 2x2 and 3x3 recipes (nuggets → ingots → blocks…) as items arrive; Create filter optional | user, extras round |
| D60 | Rain-fed Water Tank | The Water Tank slowly fills itself in rain or when the wearer stands in water | user, extras round |
| D61 | Lantern hook | **Replaced by the LED Light Upgrade (D85)** | user, extras round; replaced 2026-12-14 |
| D62 | Contents tooltip | Hovering a backpack in the inventory shows its contents, like a bundle (first rows and tanks) | user, extras round |
| D63 | Search box | A search field on the screen dims everything that doesn't match | user, extras round |
| D64 | Slot memory | A slot can be locked to an item: reserved while empty; pickups and refills go there first | user, extras round |
| D65 | Hotbar swap key | A key swaps the whole hotbar with a row of the worn (else first) backpack | user, extras round |
| D66 | Tool swaps back | 2 s after you stop mining or fighting, the item you were holding returns to your hand | user, extras round |
| D67 | Emergency eating | Below **3 hearts**, Feeding eats the best healing food (golden apple, golden carrot) even if some is wasted | user, extras round |
| D68 | Tier on the model | Each tier visibly adds its metal (Andesite buckles, Copper plates, Brass frame, Netherite armour), so others can read your tier (art stage) | user, extras round |
| D88 | Compacting recipes | **Reversible recipes only**: a 2x2 or 3x3 of one item whose result crafts back into the same items (nuggets ↔ ingots ↔ blocks, wheat ↔ hay bale). Sand never becomes sandstone, string never wool. The filter only narrows that further; an empty filter compacts every reversible recipe | user, building 2026-12-14 |
| D89 | Removing a holding upgrade | Taking out an upgrade that holds things (Tool Holder tools, the Crafting grid, a filter item, buckets in a tank's slots) **empties them into the backpack's storage**; what doesn't fit **drops on the floor** (at the player, or at a placed pack). A tank with fluid in it still can't come out (rule 3) | user, building 2026-12-14 |
| D90 | Walk-over pickups | With a carried pack's **Magnet on**, items the player walks over go **into the pack first**, through the same path as the Magnet's pulls (so Void and Compacting see them); what doesn't fit goes to the inventory as normal | user, building 2026-12-14 |
| D91 | Feeding and the filter | **Without a filter** Feeding eats safe food only (D26's list plus anything with a harmful effect, such as raw chicken's Hunger). **With a filter, the filter decides**: whatever it lets through gets eaten, harmful food included | user, building 2026-12-14; refines D26 |
| D92 | Compacting and hand-placed stacks | When something comes in, Compacting squeezes **every matching stack** in the pack, those put in by hand included (this replaces D69's "never on what the player puts in by hand") | user, 2026-12-14 (review) |
| D93 | Emergency eating, once | Below 3 hearts Feeding **waits while Regeneration or Absorption is on**, so one golden apple is eaten, not one a second while the first is still healing | user, 2026-12-14 (review) |
| D94 | LED and a light in hand | Under Aetheris, a light held in a hand (torch, lantern, a glowing tool) **wins over the worn LED** whatever its level; the LED lights the way when the hands hold no light | user, 2026-12-14 (review) |
| D95 | Rearranging upgrades | Moving an upgrade between column slots still counts as taking it out (D89: its contents go into the pack). Left as is for 2.11.0 | user, 2026-12-14 (review) |

## Open Questions
None. Eight rounds (2026-12-14) answered every gap. Numbers (D35–D38, D52, D69) get tuned in play-testing.

## Core Loop
1. Day one: sew a Backpack from leather, string and a chest. It works from your inventory; wear it on your back or set it down like a chest.
2. Fit your first two upgrades: usually a Magnet and a Crafting or Refill Upgrade, all early.
3. As Create comes online, wrap it in Andesite Alloy, then Copper, then Brass: each step gives more room and one more upgrade slot.
4. Choose which upgrades to carry: Feeding and a Bedroll for long trips, Tool Holder, Void and Compacting for mining, tanks and Refill for building, a Stack Upgrade for bulk.
5. At home, set it down: its Magnet sweeps up stray items and hoppers, chutes, funnels and pumps fill or empty it like a chest. Finish with a Netherite Backpack for the Nether.

## Behaviour / Rules
1. **Holding.** Every backpack in the inventory (or worn) is live: its upgrades run (D17, D31) in the order of D40.
2. **Opening.** Right-click in hand, the B key, or right-click a placed one. One screen: storage, upgrade slots, each upgrade's settings, the player's inventory (GUI kit, quick moves, sort).
3. **Upgrade slots.** 2/3/4/6/8 by tier (D36); one of each kind; an upgrade can be toggled off on its slot (D23). Taking an upgrade out is refused if that would break something (a tank with fluid in it, a Stack Upgrade when stacks wouldn't fit).
4. **Tier step.** Backpack + 8 of the next metal in a crafting table; Netherite at a smithing table. The result keeps its contents, upgrades, colour and identity (D15, D21, D48).
5. **Stack Upgrade.** Max stack per slot = item's max stack × 2 (I) or × 4 (II), for stackable items only (D30, D47).
6. **Magnet.** Every 10 ticks, items within 5 blocks that pass the filter and the Create-safe rules move into the first backpack with room (D25, D38, D40). Items that won't fit stay where they are.
7. **Feeding.** Checks every second; eats one food that passes the filter and the harmful list once its whole hunger value fits (D26). Below 3 hearts it eats the best healing food even if some is wasted (D67).
8. **Tool holder.** On starting to break a block, or hitting a mob, swaps in the better tool or weapon (D24, D39). No swap mid-break; no swap if the hand holds a non-tool item.
9. **Crafting.** The Crafting Barrel's grid rules, the backpack standing in for the barrel (D33).
10. **Tanks.** Bucket in/out slots fill and drain each tank; a placed backpack connects to Create pipes. Lava Tank only on Copper and above (D27).
11. **Placing.** Sneak-use places, empty-hand sneak-use picks up, straight onto your back if the back slot is free (D43). A placed backpack is the same backpack (same contents) as the item. It's a chest to hoppers, chutes, funnels and arms, a tank to pipes (D45), and its Magnet keeps sweeping (D54).
12. **Death.** Into the corpse and back to its slot with Corpse; set down and owner-locked without (D32).
13. **Refill, Deposit, Void, Compacting, Bedroll.** Refill tops up an emptied hotbar stack (D55); Deposit unloads into a container on sneak-click (D56); Void destroys filtered incoming items (D57); Compacting packs nuggets, ingots and the like into blocks as they arrive (D59); Bedroll lets you sleep anywhere it's night without moving your spawn (D58); the LED Light lights your way when worn (a Veil light) and makes a placed pack a level-15 light source (D85).
14. **Screen extras.** Contents tooltip (D62), search box (D63), slot memory (D64), hotbar swap key (D65), our sort only (D53).
15. **Choosing a tool.** Durability guard, then Silk Touch for blocks that need it, Fortune for ores, else fastest (D70). Sneak + scroll cycles the holder's tools, wrench included, by hand (D74). A tool that breaks in hand is replaced by Refill (D75).
16. **Nesting.** A backpack can travel in a shulker, bundle or package (D78) but does nothing there (D80), and no backpack accepts a container holding a backpack (D79).

## Progression
| Step | Needs | When |
|---|---|---|
| Backpack (27 slots, 2 upgrades) | leather, string, chest | day one, before Create |
| Andesite (45, 3) | 8 Andesite Alloy | Create's first hour |
| Copper (63, 4) | 8 Copper Ingots | early Create; unlocks the Lava Tank |
| Brass (81, 6) | 8 Brass Ingots | mid game: Mixer + heated basin |
| Netherite (108, 8) | Netherite template + 1 Netherite Ingot | late game, Nether |

Upgrades spread along the same line: Crafting, Water Tank, Magnet and Stack I are early (Andesite Alloy, Iron Sheets, a Fluid Tank); Feeding needs a Golden Carrot; Lava Tank needs Copper Sheets and a Copper backpack; Tool Holder needs a Brass Hand (mid); Stack II needs a Precision Mechanism (mid–late). The extras: Refill (a Chute), Void, Bedroll early; Deposit (a Brass Funnel) and Compacting (a Mechanical Press) mid. Thirteen upgrade kinds and eight slots at most mean even a Netherite pack makes choices.

## Balance
- **Cost vs reward:** the plain pack is a chest's worth of slots for a chest plus leather, so cheap but no better than a chest; every step after that costs Create metal.
- **Storage ceiling:** Netherite + Stack II = 108 × 256 ≈ 27,600 items, half a Netherite Upgraded Chest (54 slots × ×16). Carried storage stays below fixed storage.
- **Overpowered checks:**
  - *All backpacks active (D31):* stacking magnets doesn't widen the radius, feeders eat one bite per check, holders swap once. Carrying five packs mainly costs inventory space. Accepted by the user.
  - *Instant eating:* matches Sophisticated Backpacks, which it replaces; no stronger than what the pack had.
  - *Lava Tank:* stores, never generates; 64 buckets is fuel you had to collect.
- **Useless checks:** each upgrade does something vanilla can't from a pocket; tanks and the placed pack give Create a reason to touch it.
- **Exploits and fixes:**
  - *Duplication by copying the item:* contents live server-side keyed by the backpack's id, not inside the item (Technical Notes). Two items with the same id (creative copy, dupe glitch): the second one gets a fresh, empty storage on first open.
  - *Dupe by placing or dropping while open:* the screen closes the moment the backpack leaves the player's inventory or the block is broken.
  - *Dupe by tier step:* the crafted result takes the old pack's id; the old item is consumed in the same craft.
  - *Oversized stacks lost by sorting:* only our sort button runs on the backpack screen; Inventory Profiles Next is switched off there (D53).
  - *Taking out a Stack Upgrade with oversized stacks:* refused, as the upgrade pocket refuses a downgrade that won't fit.
  - *Magnet stealing from Create setups:* the Create-safe rules (D25, D38).
  - *Magnet griefing other players' drops:* it pulls only what passes the filter; items another player just dropped keep vanilla's pickup delay. Accepted.
  - *Lag:* magnet every 10 ticks per player in a small box; feeding every 20 ticks. A placed pack ticks only while it has an active Magnet (D54), in loaded chunks, and never loads chunks.
  - *Vacuum trains (D73):* a moving placed pack's Magnet runs only in loaded chunks, every 10 ticks, Create-safe and filtered; overflow goes to the contraption's own storage, never loads chunks. Accepted by the user as a feature.
  - *Storage chains (D78):* a shulker of 27 Netherite backpacks is allowed by the user; the cap is that no backpack holds a backpack at any depth (D79), and packed-away packs run nothing (D80).
  - *Placed magnet as a vacuum on someone else's farm:* it obeys the Create-safe rules (belts, depots, fans, funnels untouched) and its filter; protection mods stop the placing.

## Create Integration
| System | Interaction | Notes |
|---|---|---|
| Recipes | Andesite Alloy, Copper, Brass tiers; upgrades from sheets, Fluid Tank, Andesite Funnel, Brass Hand, sequenced assembly | D20, D52 |
| Funnels, chutes, hoppers, mechanical arms | **Placed** pack is a chest to them: in and out, every face; its Magnet keeps sweeping | D45, D54 |
| Pipes, pumps | **Placed** pack: Water and Lava tanks | D27, D45 |
| Spouts, item drains | Not directly; use the bucket slots or a pump | no fluid on belts |
| Belts, depots, encased fans | Magnet never takes from them | D25, D38 |
| Filters | Feeding and Magnet take Create List/Attribute Filters | D25, D26 |
| Contraptions, Aeronautics physics objects, trains, elevators | A placed pack is **mounted storage**; its Magnet keeps running and overflows into the contraption's other storage; tanks keep their fluid but aren't offered while moving | D45, D73 |
| Deployers | Can place a backpack (it's a BlockItem); never open it | |
| Wrench | Lives in the Tool Holder, hangs on the pack, comes out by sneak + scroll | D71, D74 |
| Packages, Stock Links, packagers | A placed pack is an inventory like any other; a backpack item can ride inside a package | D78 |
| Vaults | Deposit Upgrade unloads into an Item Vault | D56 |
| Mechanical Press | Ingredient of the Compacting Upgrade, which does what a press and basin would, in your pocket (2x2/3x3 only) | D59 |
| Comparators, Display Links | Storage fill | D46 |
| Goggles | Tier, fill, tank levels | D46 |
| Redstone links | None | |
| Ponder | Placed backpack with funnels and pumps | D51 |
| Clockwork Jetpack | Pack mode when both are worn | D6, D13 |

## Technical Notes
- **Items and block:** five backpack items, each a BlockItem for one `backpack` block with a `tier` property (or one block per tier: implementer's choice), `HORIZONTAL_FACING`, `WATERLOGGED`. Nine upgrade items including the Upgrade Base. Item models are 3D (D10).
- **Storage:** contents, upgrades, grid and tanks in server-side `SavedData` keyed by a backpack UUID. The item carries only data components for the UUID, tier, colour and a small render summary (which upgrades are fitted, for the worn model and tooltip). This keeps 108 × 256 stacks and two tanks out of item NBT and network packets, and gives the dupe guard (Balance). A placed block entity holds the same UUID.
- **Slots:** reuse the oversized-stack handling (`UpgradedChestItemHandler`, `ChestStacks`, `PartialSafeNBT`) for Stack Upgrade sizes.
- **Menu:** `QuickTransferMenu`, sort, Create GUI kit, an upgrade pocket like the Crafting Barrel's `UpgradePocket`, settings panels (layout D87) for the filtered upgrades' filter slot (Create `FilterItemStack`; the filter's own mode is the only allow/deny), tool slots, tank bucket slots, the crafting grid (reuse `CraftingBarrelMenu` logic). Inventory Profiles Next switched off on the screen (its ignore annotation or config; D53).
- **Ticking:** a player tick handler runs Magnet (10 t), Feeding (20 t), Refill and the rain-fed tank over the worn pack, then inventory packs (D40). Tool Holder hooks `PlayerInteractEvent.LeftClickBlock` and attack events, with a 2 s swap-back timer. A placed pack's block entity ticks only while it has an active Magnet (D54). Void and Compacting run on insertion (one handler path for magnet, pickup and automation).
- **Curios:** register the `back` slot use and a worn render layer; chest-slot wearing without Curios. The Jetpack's pack mode checks for our backpack.
- **Death:** if a grave/corpse mod is loaded, leave the backpack in the drops (Corpse and Corpse Curios Compat restore its slot). Otherwise take it out of the drops and place it at a safe spot with an owner lock. Test with Corpse 1.1.22 + Corpse Curios Compat 4.2.1 that inventory and back-slot packs return to their own slots.
- **Contraptions:** a `MountedItemStorageType` for the placed pack (Create 6), as the Upgraded Barrel does.
- **Nesting check:** the backpack item may sit in containers (no `canFitInsideContainerItems` refusal); our slot check walks an item's `container`, `bundle_contents` and Create package contents and refuses any that hold a backpack (D79).
- **Placed LED:** a `lit` block state (light level 15) on the placed backpack while it holds an active LED Light Upgrade; updates when the upgrade is fitted, removed or toggled.
- **Contraption magnet:** the mounted-storage tick (or a `MovementBehaviour`) runs the Magnet on moving packs, overflowing into the contraption's combined inventory (D73).
- **Curios:** honour the slot's render toggle in the worn layer (D81). HUD icon for an active Magnet (D76). Sneak + scroll handled on the client, sent to the server, skipped when Create's scroll value box is targeted (D74).
- **Keys and network:** B (open), Toggle Magnet (unbound), Swap Hotbar (unbound); packets for opening the worn pack, toggles, slot memory and the Bedroll's sleep.
- **Config (`CMConfig`):** magnet radius, tank capacities per tier, Stack Upgrade multipliers, feeding harmful-food tag override.
- **Data:** recipes (5 tier steps, 9 upgrades, one sequenced assembly), loot table (placed pack drops itself with its id), tags (`comedymonkeysaddons:backpacks` for no-nesting, `curios:back`, `comedymonkeysaddons:feeding_blacklist`, `minecraft:dyeable`), lang (names, upgrade tooltips, key names, subtitles), 2 advancements, JEI info, Ponder.
- **Modpack:** remove the four Sophisticated mods from Clockwork Commonwealth (D12) when this ships.
- **Tests:** game tests for tier step keeping contents, Stack Upgrade sizes and refused removal, magnet Create-safe skips (belt, depot, fan, funnel), feeder never wasting and skipping harmful food, tool swap choosing the fastest tool, death set-down and owner lock, placed-pack funnels and pipes, dupe guard on a copied id; unit tests for the "best tool" and "no waste" rules.

# ONE MINUTE UNDERSTANDING
A leather backpack you craft on day one from leather, string and a chest. Keep it in your inventory, wear it on your back, or set it down, where it acts as a chest for hoppers, chutes and funnels and its Magnet keeps sweeping up stray items. Wrap it in Andesite Alloy, Copper, then Brass for more room and more upgrade slots; finish it in Netherite. Thirteen upgrades: Magnet and Feeding (with Create filters), Crafting, Tool Holder, Water and Lava Tanks, Stack I and II, Refill, Deposit, Void, Compacting, a Bedroll and an LED Light. It integrates with the Clockwork Jetpack when both are worn, and replaces Sophisticated Backpacks in Clockwork Commonwealth.

# WHAT IT IS
A carried, wearable and placeable backpack with five tiers built from Create metals. Each tier adds room and upgrade slots (2 up to 8). Thirteen kinds of upgrade cover feeding, pickup, crafting, tools, fluids, stack size, refilling, depositing, voiding, compacting, sleeping and light.

# WHY IT EXISTS
- To replace Sophisticated Backpacks with something built the Create way.
- To give Create's metals a reason to go on your back.
- To be your first storage upgrade on day one.

# HOW PLAYERS USE IT
- Craft a Backpack from leather, string and a chest.
- Fit upgrades in its slots; toggle any off.
- Wrap it in Andesite, Copper, then Brass for more room.
- Press B, or wear it, or set it down.
- Set it down by hoppers, funnels or pumps.

# HOW IT FITS CREATE
- Tiers are Andesite Alloy, Copper and Brass ingots.
- Upgrades are made from sheets, funnels, chutes, Brass Hands, a press and sequenced assembly.
- Feeding, Magnet, Void and Deposit use Create's List and Attribute Filters.
- A placed pack is a chest to hoppers, chutes, funnels and arms, and a tank to pipes.
- The magnet never steals from belts, depots, fans or funnels.

# IMPORTANT RULES
- Tiers add slots, never bigger stacks.
- Bigger stacks only from Stack Upgrade I (×2) or II (×4).
- Upgrade slots: 2/3/4/6/8 by tier; one of each kind.
- Backpacks worn or in your inventory are active; boxed ones aren't.
- A placed pack's Magnet still works.
- No backpack inside a backpack, at any depth.
- Lava Tank needs a Copper backpack or better.
- Feeding never wastes food, except below 3 hearts.
- Tool Holder swaps only from a tool or empty hand, and swaps back.
- Our sort button only; Inventory Profiles Next is off there.

# EDGE CASES
- Copied backpack item: the copy opens empty.
- Dropped while open: the screen closes first.
- Removing a Stack Upgrade or full tank that won't fit: refused.
- Died with Corpse: back into the same slot.
- Died without a grave mod: set down, owner-locked.
- Two magnets: the worn pack fills first.
- Placed pack on a train: its magnet sweeps and overflows into vaults.
- Void without a filter: voids nothing.
- On a contraption: storage moves, tanks wait.
- Netherite pack in lava: survives.
- Shulker holding a backpack: a backpack refuses it.

# DEVELOPMENT CHECKLIST
- [ ] Backpack block (tier, facing, waterlogged) + five BlockItems, dyeable
- [ ] Server-side backpack storage (SavedData by UUID), item data components, dupe guard
- [ ] Oversized slots for Stack Upgrade I/II; refused removal when stacks won't fit
- [ ] Menu and screen (layout D87): storage 27–108 (9 wide, Netherite 12), upgrade column (2–8) with on/off switches and tabs, side settings panels, GUI kit, quick moves, our sort only (IPN off), search, slot memory, contents tooltip
- [ ] Thirteen upgrade items + Upgrade Base, each with its toggle
- [ ] Magnet: radius, Create filter, Create-safe skips, key toggle; runs when placed
- [ ] Feeding: no-waste rule, emergency eating, harmful-food tag, Create filter
- [ ] Tool Holder: 6 slots + wrench, durability guard, Silk Touch/Fortune/fastest, weapon on attack, swap back after 2 s, sneak + scroll cycling
- [ ] Crafting upgrade: Crafting Barrel grid rules
- [ ] Water and Lava tanks: bucket slots, capacities, Copper-tier rule, rain-fed water, fluid handler when placed
- [ ] Refill (incl. broken tools), Deposit, Void, Compacting, Bedroll, LED Light (Veil point light, dyeable) upgrades; Magnet HUD icon
- [ ] Placing, picking up, Carry On, waterlogging, comparator, goggles
- [ ] Placed pack as an item store (hoppers, chutes, funnels, arms in and out) and a fluid store; mounted storage on contraptions with a running Magnet and overflow
- [ ] Curios back slot + chest-slot wearing + worn render layer (tier metal, bedroll, LED Light, hanging wrench), honouring Curios' render toggle; integrated look with the Clockwork Jetpack
- [ ] Nesting: allowed in shulkers, bundles, packages; refuse containers holding a backpack; boxed packs inactive
- [ ] Keys: B open, Toggle Magnet, Swap Hotbar; network packets
- [ ] Death: Corpse pass-through (slot restored); set-down + owner lock otherwise
- [ ] Netherite: fire-proof item, blast-proof placed
- [ ] Recipes (tier steps, smithing, upgrades, sequenced assembly), loot table, tags, lang, subtitles
- [ ] Sounds (D50): open from hand (rustle + clink), open placed (zipper), put on from placed (vanilla leather equip), tool swap; no close sound
- [ ] Config keys: magnet radius, tank capacities, stack multipliers, rain-fed rate
- [ ] Ponder scene, JEI info, 2 advancements
- [ ] Game tests and unit tests (Technical Notes, plus Void/Compacting on insertion, Refill, Deposit, placed magnet + hopper)
- [ ] Art stage: brief (modern LTT-inspired slab pack, light grey fabric, leather trim, tier-metal hardware, LED clip; D82–D85), models for 5 tiers + upgrades, worn model, jetpack integration, GUI preview
- [ ] Codex site entry; remove the Sophisticated mods from Clockwork Commonwealth

# "IDIOT TEST"
- Leather, string, chest: your first backpack.
- Works from inventory, worn, or placed down.
- Wrap in Andesite, Copper, Brass for more room.
- Netherite: template plus one ingot.
- Tiers add slots, never bigger stacks.
- Stack Upgrade I doubles, II quadruples.
- More tier, more upgrade slots (2 to 8).
- Magnet and Feeding use Create filters.
- Placed pack: a chest to hoppers, magnet still on.
- Tool Holder hands you the right tool.

# COMPLETENESS SCORE
Gameplay: 100% · World Integration: 90% · Balance: 85% · Progression: 100% · Automation: 95% · Edge Cases: 90% · **Overall Design Readiness: 85%**
- Gameplay 100%: every rule is decided.
- World Integration 90%: direction set (D82–D84); the models, hanging wrench and jetpack fit wait on the art stage.
- Balance 85%: sizes, slots, recipes and vacuum trains are approved but untested in play.
- Progression 100%: ladder and every recipe approved.
- Automation 95%: tanks on moving contraptions are deliberately off; the vacuum-train overflow needs a lag check in play.
- Edge Cases 90%: Corpse restoring an inventory-slot backpack to its exact slot needs checking against Corpse 1.1.22.
