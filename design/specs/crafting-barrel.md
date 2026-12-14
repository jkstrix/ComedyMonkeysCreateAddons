# Crafting Barrel: Systems Spec

Status: ready for development  ·  Related: [Upgraded Chest dossier](../dossiers/upgraded-chest.md) (the tier system), brief to come at `../briefs/crafting-barrel.md`

## Concept
User, 2026-12-13: "new block, a barrel with a crafting grid on top that can be upgraded using the chest upgrades. items aren't removed from the crafting grid when you close it and show on top".

Clarified: the **Crafting Barrel** is a barrel and a crafting table in one block. Its storage takes the mod's chest upgrades (Copper to Netherite) like an Upgraded Barrel. Its 3x3 grid keeps whatever is left in it when the screen closes, and those items are drawn lying on the block's top.

## Decisions
| # | Area | Decision | Source |
|---|---|---|---|
| D1 | What it is | One block: a **barrel** (storage) with a **3x3 crafting grid** on top | user, 2026-12-13 |
| D2 | Upgrades | Takes the existing **chest upgrades** (Copper, Iron, Gold, Diamond, Netherite) with the Upgraded Barrel's rules: same stack multipliers (config `copperStackMultiplier` x2, iron x4, gold x8, netherite x16), Diamond and Netherite double the slots (27 to 54), Netherite is blast-proof. Higher tier hands back the old upgrade; sneak-use or wrench opens the upgrade GUI | user, 2026-12-13; existing rule (`ChestTier`, `BarrelUpgrades`) |
| D3 | Grid keeps items | Items left in the grid **stay there when the screen closes** (unlike a crafting table, which hands them back) | user, 2026-12-13 |
| D4 | Grid on show | The items in the grid are **drawn on top of the block**, in their grid positions | user, 2026-12-13 |
| D5 | Quick moves | The screen gets the mod's quick-move buttons and mouse-wheel moves (`QuickTransferMenu`) and the chest sort button, like every storage screen | existing rule ([[quick-transfer-everywhere]]) |
| D6 | Screen style | Create-style GUI kit: material band, dark body, separate inventory panel; previewed offline first | existing rule ([[gui-kit-create-style]]) |
| D7 | Carry On | Has a BlockItem, so Carry On can pick it up with its storage and grid | existing rule |
| D8 | Look | Left to the art stage (voxel-art-director brief, ModelMaker preview first), in the upgraded-barrel tier language | existing rule ([[preview-first]]) |
| D9 | Refill | After a craft, the used grid slots **refill from the barrel's storage, then from the player's inventory**. Refilling only fills the grid: the player still has to take each result. A craft never chains through storage on its own, so nobody drains the barrel by accident. **Shift-clicking the result crafts only what the grid already holds, then refills once, and stops**; another shift-click crafts the next grid's worth | user, round 1; confirmed round 2 (2026-12-13) |
| D10 | Obtaining | Its own block, **crafted shapeless from a Barrel + a Crafting Table**. It starts as a plain **27-slot Crafting Barrel**; a chest upgrade makes it a Copper (Iron...) Crafting Barrel; taking the upgrade out returns it to a plain Crafting Barrel (not a vanilla barrel) | user, round 1 |
| D11 | Facing | **Always upright**: the grid is always on top. It turns horizontally to face the player so the grid and the items on show read the right way round | user, round 1 |
| D12 | Automation | Hoppers, funnels, chutes and arms reach **only the barrel's storage**, as on an Upgraded Barrel. The grid belongs to players (Create's Mechanical Crafters do automated crafting) | user, round 1 |
| D13 | Several players | Two or more players with it open **share one live grid**, as they share the storage. The server owns the grid; every change shows in every open screen and on the block | approved defaults, round 2 |
| D14 | Breaking | Drops the **Crafting Barrel**, its **upgrade** (if any), its **storage** and its **grid items** | approved defaults, round 2 |
| D15 | Contraptions | Works as **mounted storage** like the Upgraded Barrel (funnels, harvesters and the rest fill it while moving). The grid keeps its items and they're **still drawn on top while it moves**. Pistons and Carry On keep everything too | approved defaults, round 2 |
| D16 | Clearing and JEI | A **clear-grid button** moves the grid into the barrel, then the player's inventory (what doesn't fit stays). **JEI's "+"** fills the grid from the barrel, then the player | approved defaults, round 2 |
| D17 | Info | **Comparator** reads the storage only. **Goggles**: tier, storage fill and what the grid makes. **Trade Bot and Helper Bot** treat it as a barrel (`ContainerKind.BARREL`) | approved defaults, round 2 |
| D18 | Opening | **Right-click anywhere** opens one screen: storage, grid and result, the player's inventory. **Vanilla barrel open/close sounds**; crafting is silent, as at a crafting table | approved defaults, round 2 |
| D19 | Teaching | Added to the **Chest Upgrades Ponder scene**, **JEI info**, **no new advancement** (upgrading it counts for the existing barrel-upgrade advancement) | approved defaults, round 2 |
| D20 | Name | **Crafting Barrel**; upgraded: **Copper Crafting Barrel**, Iron, Gold, Diamond, Netherite | follows the barrel names (`ChestTier.barrelName`) |

## Open Questions
None. Rounds 1 and 2 (2026-12-13) answered every gap; round 2 accepted the remaining recommendations.

## Core Loop
1. Craft a Crafting Barrel from a Barrel and a Crafting Table and put it in the base.
2. Fill the barrel with the materials you craft with a lot (planks, ingots, slabs).
3. Lay a recipe in the grid once (or with JEI's "+"). Take the result: the grid refills from the barrel, then from you.
4. Keep clicking or shift-clicking for more; each click makes at most one grid's worth, so storage never drains by accident.
5. Close it: the recipe stays in the grid, shown on top, ready next time. Upgrade it like a barrel as your storage grows.

## Behaviour / Rules
1. **Placing.** Always upright, facing the player horizontally (D11). Behaves as a full block, like a barrel.
2. **Storage.** 27 slots plain; with an upgrade, the Upgraded Barrel's stack sizes and slots (D2). Oversized stacks save the same way (`UpgradedChestItemHandler`, `ChestStacks`).
3. **Grid.** Nine slots, one result. The grid is saved with the block, never handed back on close (D3), and synced to clients for drawing (D4).
4. **Craft.** Taking the result uses one of each ingredient as vanilla does; crafting remainders (buckets, bottles) go into the emptied grid slot if it's free, otherwise to the player, as at a crafting table.
5. **Refill.** After each craft, every grid slot it used is topped back up to what it held before, with the same item (same components), from the barrel first, then the player's inventory. Only the grid is filled; nothing is crafted by the refill (D9).
6. **Shift-click.** Crafts as many times as the grid's current contents allow, puts the results in the player's inventory, refills once and stops (D9).
7. **Upgrades.** Chest upgrade on a plain Crafting Barrel: becomes that tier. On a lower tier: rises and hands back the old upgrade. Its screen has an upgrade pocket (since 1b9898e; it was a separate upgrade GUI): taking the upgrade out leaves a plain Crafting Barrel, if the stacks fit (D2, D10). The grid is untouched by any of this.
8. **Automation.** Storage only, on every face (D12). The grid and result are never offered to item handlers.
9. **Breaking.** Drops everything (D14). Netherite is blast-proof.
10. **Several players.** One shared grid; the server decides each craft, so two players clicking at once can't both take one set of ingredients (D13).

## Progression
Early game: a barrel and a crafting table are first-day blocks, so it's useful from day one as a crafting table that remembers its recipe. The chest-upgrade chain (Create sequenced assembly) is what makes it a crafting station worth building around, growing with the player's storage.

## Balance
- **Cost:** a Barrel + a Crafting Table, so it's never cheaper than the two blocks it replaces. Upgrades cost what they cost on any barrel.
- **Reward:** convenience only. It saves walking between a chest and a table; it makes nothing faster than a player can click. Vanilla recipes and amounts are unchanged.
- **No automated crafting:** automation reaches storage only (D12), so Create's Mechanical Crafters keep their job. *Not overpowered.*
- **Not useless:** the refill and the remembered recipe are things neither vanilla block does.
- **Exploits and fixes:**
  - Duplication by breaking mid-craft or unloading: the grid is server-side block-entity data; a craft takes the ingredients and gives the result in one server step, and breaking closes open screens first (`UpgradedStorage.closeScreens`).
  - Two players taking one result: the server handles crafts one at a time on one shared container (D13).
  - Refill pulling foreign items: refill matches item and components exactly, so it never puts an enchanted or named item in by mistake.
  - Draining storage by accident: shift-click is capped at one grid's worth (D9).
  - Downgrading a full Diamond barrel: the existing upgrade GUI refuses if the stacks don't fit.
  - Lag: no ticking; it updates only when the grid changes.

## Create Integration
| System | Interaction | Notes |
|---|---|---|
| Funnels, chutes, hoppers, mechanical arms | **Storage only**, every face | as the Upgraded Barrel (D12) |
| Deployers | No crafting; a deployer using a chest upgrade on it upgrades it, as it would a barrel, if that already works for barrels | nothing new |
| Mechanical Crafters | Untouched: they stay the way to automate crafting | why the grid is player-only |
| Contraptions, Aeronautics physics objects | **Mounted storage**; grid kept and drawn while moving | D15 |
| Trains, elevators | Through contraptions, as above | |
| Packages, Stock Links | Storage reachable like any barrel through funnels or packagers | no special case |
| Vaults | No link | |
| Comparators | Storage fill only | D17 |
| Display Links | Storage fill, as for barrels | |
| Goggles | Tier, storage fill, what the grid makes | D17 |
| Redstone links | None | |
| Trade Bot, Helper Bot | Treated as a barrel | D17 |
| Ponder | Added to Chest Upgrades | D19 |

## Technical Notes
- **Block:** `crafting_barrel`, `TieredStorageBlock` with a tier property that has a **plain** value (unlike `UpgradedBarrelBlock`, which is always a tier), `HORIZONTAL_FACING`, `OPEN`. Mod id has no "create" (Carry On), and it has a BlockItem.
- **Block entity:** the barrel storage (reuse `UpgradedBarrelBlockEntity` logic: oversized stacks, `UpgradedChestItemHandler`, `PartialSafeNBT`), plus a 9-slot grid container. Grid saved in NBT and sent in the update tag for the renderer.
- **Renderer:** a BER draws the nine grid items lying flat on the top in their grid cells, turned with the facing; a movement behaviour draws them on contraptions (D15).
- **Menu:** storage rows (3 or 6) plus the grid and result; `QuickTransferMenu`, sort button, clear-grid button; Create-style GUI kit; JEI recipe transfer handler pulling from barrel then player.
- **Upgrade code:** `ChestUpgradeItem`, the upgrade pocket (`UpgradePocket`, which replaced `ChestUpgradeMenu`) and `ContraptionUpgradeInteraction` learn the Crafting Barrel; reverting goes to the plain Crafting Barrel.
- **Config:** none new; the stack multipliers are the existing `CMConfig` keys.
- **Data:** shapeless recipe (barrel + crafting_table), loot table (self, with contents in NBT like the barrel), `minecraft:mineable/axe` tag, lang for six names, JEI info, Ponder text.
- **Tests:** game tests for refill (barrel first, then player), the shift-click cap, the grid surviving close and reload, the drops on breaking, upgrade and revert, and two players at once; unit tests for refill matching.

# ONE MINUTE UNDERSTANDING
A barrel with a crafting table on its lid. Put your materials in the barrel, lay a recipe in the grid, and each time you take the result the grid refills itself from the barrel (then from your pockets). The recipe stays in the grid when you close it, and you can see it lying on top of the block. Chest upgrades make the barrel bigger, just like an Upgraded Barrel.

# WHAT IT IS
A barrel and a crafting table in one block. Its grid remembers its recipe, shows it on top and refills itself from the barrel after every craft. It takes the chest upgrades.

# WHY IT EXISTS
- A crafting spot that remembers your recipe.
- No more shuffling materials from a chest into a table.
- Gives the chest upgrades another home.

# HOW PLAYERS USE IT
- Craft it from a Barrel and a Crafting Table.
- Fill it with materials, by hand or by funnel.
- Lay a recipe (or press JEI's "+"); take results.
- The grid refills from the barrel, then from you.
- Upgrade it with chest upgrades for more storage.

# HOW IT FITS CREATE
- Funnels, chutes and arms fill and empty its storage.
- The grid stays player-only: Mechanical Crafters automate crafting.
- Works on contraptions, with the recipe still drawn on top.
- Goggles show tier, fill and what the grid makes.
- Upgrades come from the existing sequenced-assembly chain.

# IMPORTANT RULES
- Always upright; the grid is always on top.
- Grid items stay when the screen closes.
- Refill fills the grid only; it never crafts by itself.
- Shift-click crafts at most one grid's worth.
- Refill takes from the barrel first, then the player.
- Automation reaches storage only, never the grid.
- Several players share one live grid.
- Removing the upgrade leaves a plain Crafting Barrel.
- Breaking drops block, upgrade, storage and grid.
- Netherite is blast-proof, like every Netherite storage.

# EDGE CASES
- Barrel and player out of an ingredient: that slot stays empty.
- Recipe remainder (bucket): into the emptied slot, else to you.
- Two players click at once: the server crafts one at a time.
- Broken while open: screens close, then everything drops.
- Moved by contraption: grid kept and still drawn on top.
- Downgrade too full: the upgrade GUI refuses, as for barrels.
- Clear-grid with a full barrel: overflow goes to you, then stays.
- Named or enchanted ingredients: refill only matches exact items.
- Carry On: picked up with storage and grid intact.
- Chunk unloads: nothing ticks; everything's saved.

# DEVELOPMENT CHECKLIST
- [ ] `crafting_barrel` block: tier with a plain value, horizontal facing, open state, blast resistance by tier
- [ ] Block entity: tiered storage (reuse the Upgraded Barrel's) + saved, synced 9-slot grid
- [ ] Menu and screen: storage, grid, result, player panel; GUI kit; quick moves; sort; clear-grid button
- [ ] Crafting: result slot, remainders, refill from barrel then player, shift-click cap
- [ ] Shared grid for several players, server-side
- [ ] Chest-upgrade support: upgrade item, upgrade GUI, wrench, contraption upgrades, revert to plain
- [ ] Item handler: storage only, every face
- [ ] BER: grid items lying flat on top, turned with facing
- [ ] Mounted storage + contraption rendering of the grid
- [ ] Comparator, goggles, Display Link
- [ ] Trade Bot and Helper Bot treat it as a barrel
- [ ] JEI recipe transfer + JEI info
- [ ] Recipe, loot table, axe tag, lang (6 names), Ponder text in Chest Upgrades
- [ ] Models and textures for plain + 5 tiers (art stage), item model
- [ ] Game tests and unit tests (see Technical Notes)
- [ ] Codex site entry

# "IDIOT TEST"
- Barrel below, crafting grid on top.
- Crafted from Barrel plus Crafting Table.
- Recipe stays in the grid when closed.
- You can see the recipe on top.
- Taking a result refills the grid.
- Refill: barrel first, then your inventory.
- Shift-click makes one grid's worth, no more.
- Funnels reach storage only, never the grid.
- Chest upgrades make the barrel bigger.
- Always upright, faces you.

# COMPLETENESS SCORE
Gameplay: 100% · World Integration: 95% · Balance: 95% · Progression: 100% · Automation: 100% · Edge Cases: 90% · **Overall Design Readiness: 90%**
- Gameplay 100%: every rule is decided.
- World Integration 95%: how the grid items sit on top is for the art stage.
- Balance 95%: it's pure convenience; play testing will confirm the shift-click cap feels right.
- Progression 100%: it uses the existing upgrade chain.
- Automation 100%: storage only, decided.
- Edge Cases 90%: whether a deployer can apply an upgrade depends on what barrels already allow (checked when it's built).
