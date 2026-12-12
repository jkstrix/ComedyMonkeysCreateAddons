# Villager Breeder: Systems Spec

Status: ready for development; look approved as a [brief](../briefs/villager-breeder.md) (2026-12-11); block, items and six animation clips built in ModelMaker, approved and exported into the mod's assets (2026-12-12); sounds are vanilla villager sounds only, no sound pass (D48); code next  ·  Related: [Animal Pen dossier](../dossiers/animal-pen.md), [Monster Cage & Fish Tank spec](monster-cage-and-fish-tank.md), [Trade Bot spec](trade-bot.md), [Trade Master spec](trade-master.md)

## Concept

The user (2026-12-11): "Time to make a SU powered villager breeder."

Clarified (working): a Create machine, run by a shaft, that breeds villagers from captured parents and turns food into new villagers. It supplies the trading halls of seated villagers that the Trade Bot and Trade Master work, without a vanilla bed-and-door breeder.

## Decisions

| # | Area | Decision | Source |
|---|---|---|---|
| D1 | Power | Runs on rotation (SU) from a shaft | user, 2026-12-11 |
| D2 | Family | A sister of the Animal Pen, Monster Cage and Fish Tank (the "sealed process box" family): shaft into the back only, no stress while empty or idle, items in and out on every other face, a screen (opened by right-click here, D42), comparator, keeps its contents when moved by pistons or contraptions, unless a decision here says otherwise | existing mod rule (Animal Pen dossier; Monster Cage D4) |
| D3 | Screens | The screen uses the Create-style GUI kit, with the quick-move buttons and mouse wheel on its output | existing mod rule |
| D4 | Look | Dark, muted, Create-like; previewed in ModelMaker before it goes into the mod; real villager entities drawn inside, as the pens draw real animals | user's standing art rules; pens |
| D5 | Carry On | A plain BlockItem, so Carry On can pick it up | existing mod rule |
| D6 | Drops | Vanilla rules and rates. The pace is limited by cost (food, power, stress), never by cutting what vanilla gives | existing mod rule (balance against vanilla farms) |
| D7 | Output | **As items, never loose villagers.** Each new villager comes out as a **Baby Villager** item (D15, D16), for hoppers, chutes, funnels, belts, packages and trains; a player lets them out by hand (D43). No loose villagers pile up. *Revised round 3: no empty Capture Bottle goes in* | user, round 1; revised round 3 |
| D8 | Parents | **Two villagers** start it, put in as a pair of bottled villagers. They stay inside as the parents and never leave the machine on their own | user, round 1 |
| D9 | What comes out | **Babies with no profession**, as in vanilla breeding. A baby never grows up as an item (D44); once let out it grows up in the world (vanilla: 20 minutes) and then takes a workstation itself | user, round 1 |
| D10 | Speed | **Fixed, like the pens**: fixed stress and a fixed rate at any speed above zero; no stress while empty or idle. (Unlike the Monster Cages, D19 there) | user, round 1 |

| D11 | Upkeep | **Vanilla food**: 24 food points per baby (what two vanilla parents eat to breed): Bread 4, Carrot, Potato or Beetroot 1 each, in any mix (6 Bread or 24 Carrots a baby). No beds or emeralds | user, round 2 |
| D12 | Catching | The existing **Capture Bottle** also takes villagers (not wandering traders, not zombie villagers), keeping them whole (profession, trades, level, name); they can be let out anywhere. *Refined by D15* | user, round 2 |
| D13 | Tiers | **One tier**, at the Andesite level. Build more breeders for more villagers | user, round 2 |
| D14 | Name | **Villager Breeder** (first named Villager Nursery) | user, round 2; renamed 2026-12-11 ("Lets rename it to villager breeder") |
| D15 | Villager items | **Two new items: a Baby Villager and a jobless adult Villager. They don't stack** (stack size 1) | user, 2026-12-11 (mid round 2: "We need new villager items for babies and adults (with no job)"); round 3 ("two items, non stackable") |
| D16 | Breeder output | **The Breeder puts out Baby Villager items only**, made from food; no Capture Bottle or other container is used up | user, round 3 ("baby items come out only") |
| D17 | Adults | Jobless adult Villager items come from **a separate, later block for raising babies**, with its own spec. The Breeder never grows babies into adults | user, round 3 ("there is going to be another block for raising them") |
| D18 | Villager type | A baby's biome type (plains, desert, taiga…) **comes from its parents**, is kept in the item and shown in its tooltip | user, round 3 |

| D19 | Adult item here | This spec defines **both** items (name, stacking, type, letting out); the raising block's spec only says how it turns a Baby Villager into a Villager | user, round 4 |
| D20 | Capture Bottle | **Kept separate**: a Capture Bottle always holds one particular villager whole (job, trades, level, name). Baby Villager and Villager items come only from the Breeder and the raising block, never from catching | user, round 4 |
| D21 | Parent rules | **Any two adult villagers**, any job, nitwits included, as in vanilla. Babies, wandering traders and zombie villagers are refused. Parents go in **in their Capture Bottles**; the bottle goes in with the villager and comes back out with it, unchanged (job, trades, level, name). Parents don't trade, restock, age or level up while inside | user, round 4 |
| D22 | Rate | **Vanilla's breeding cooldown, exactly**: after each birth the parents wait **6,000 ticks (5 min)**. Like vanilla's, the cooldown counts down **day and night, powered or not**, whenever the Breeder is loaded with two parents. A birth happens once it's over **and** the parents are awake, there are 24 food points and room in the output, and the shaft turns. Until then the finished cooldown simply waits (so a cooldown that ends at night gives a birth at dawn). About 2 babies a Minecraft day | default approved, round 4; "vanilla cooldown" and exact vanilla timing by the user, 2026-12-11 |
| D23 | Stress | **256 SU fixed** while breeding **and while the parents sleep** (D37); 0 while empty, unfed, full or stopped (D10) | default approved, round 4; sleep 2026-12-11 |
| D24 | Slots | **2 food slots** (normal stacks of Bread, Carrots, Potatoes, Beetroots); **6 output slots**, one Baby Villager each (D15) | default approved, round 4; output 9 → 6 by the user, 2026-12-11 |
| D25 | Waiting | With the output full, less than 24 food points stored, the parents asleep or the shaft still, **no birth happens**; the cooldown keeps counting (D22) and the birth comes as soon as everything is ready. Food is taken only when a baby is born, never wasted | default approved, round 4 |
| D26 | Type rule | Each baby takes **either parent's type, 50/50** (vanilla's extra chance of the local biome's type is dropped, per D18) | default approved, round 4 |
| D27 | Letting out | A Baby or Villager item is used on a block **like a spawn egg, by a player only** (D43). Out comes a fresh villager of that type: a baby (vanilla age, grows up in 20 minutes) or a jobless adult, which then looks for a workstation itself. Works in any dimension and on Peaceful | default approved, round 4; by hand only 2026-12-11 (D43) |
| D28 | Freshness | Every new villager is fresh: no trades, XP, gossip, name or reputation. Nothing about the parents is ever copied except the type | default approved, round 4 (follows D20) |
| D29 | Sword | **A sword does nothing** on the Breeder (no cull, no durability used). Villagers aren't farmed for drops | default approved, round 4 |
| D30 | No speed-ups | **Nothing speeds it up**: no Fruitful or other enchantment (the anvil refuses them), no faster shaft (D10), and no config key for the cooldown. *Replaces the approved Fruitful default* | user, 2026-12-11 ("should have vanilla cooldown and no way of speeding it up") |
| D31 | Unloaded, moving | Nothing breeds while unloaded (no catch-up). On a contraption it rides along without working. Pistons and contraptions keep its contents; Carry On can carry it (D5) | default approved, round 4 |
| D32 | Recipe | Shaped: **Bell** top, **Bed** (any colour) left and right, **Andesite Casing** centre, **Hay Bale** bottom, **Andesite Alloy** corners | default approved, round 4 |
| D33 | Info | Goggles: parents ("Farmer + Librarian"), status (Needs rotation, Needs two parents, Needs food, Output full, Asleep: wakes at dawn, Cooldown m:ss, Ready), food points stored. Comparator: how full the output is (0–15). Display Links: babies waiting and status | default approved, round 4 |
| D34 | Teaching | Ponder "Villager Breeder" (catch two villagers, bottles in, food, shaft, babies out through a chute, a player letting one out). Advancement "Baby Boom": first baby from a Breeder | default approved, round 4 |
| D36 | Sleep | **The parents sleep at night**, and **no baby is born** while they do, as vanilla villagers breed only while awake. The cooldown still counts through the night, as in vanilla (D22). They're drawn lying in bunks inside (look: art brief) | user, 2026-12-11 ("villagers should sleep at night"; "Pauses at night"); cooldown through the night 2026-12-11 |
| D37 | Stress asleep | The Breeder **keeps its 256 SU while they sleep**, so a network doesn't swing at dusk and dawn | user, 2026-12-11 |
| D38 | Sleep hours | **Vanilla villager hours**: asleep from 12,000 ticks (dusk) to 10 ticks (dawn), by the day clock. When players skip the night in beds, the parents wake with the morning | user, 2026-12-11 |
| D39 | Other dimensions | **As in vanilla**: the Nether, the End and other dimensions without their own day cycle share the Overworld's clock, so the parents sleep on the Overworld's night there too | user, 2026-12-11 ("whatever it does in vanilla") |
| D40 | Adult parents | **A jobless adult Villager item can be a parent**: used on the Breeder like a bottle (by hand or automation), it comes back out as the same item. Baby Villager items can't | user, 2026-12-11 (OQ1) |
| D41 | World edge cases | Weather, lightning, the moon and difficulty have no effect (night does, D36). Parents inside aren't entities: no iron golems, no village, no raids, no zombification or lightning strikes. A Baby or Villager item that burns, falls in lava or the void, or despawns as a dropped item after 5 minutes is lost. Anyone can use a Breeder (no owner, as the pens) | user, 2026-12-11 (OQ2) |
| D42 | Opening | **Right-click opens the Breeder like a chest**: its screen shows 2 parent slots, 2 food slots and 6 output slots, with the gauges. Using a Capture Bottle, a Villager item or food on it still puts it straight in. The wrench only rotates and picks it up, as on other Create blocks; there's no empty-hand "grab all" shortcut | user, 2026-12-11 ("click to open it up like a chest, 6 slots") |
| D43 | Automation | **Deployers and Dispensers do nothing** with Baby Villager and Villager items: only a player lets one out. **Hoppers, chutes, funnels, arms and the rest** automate the Breeder: food and parents in, babies out | user, 2026-12-11 ("deployer, dispenser does nothing, hoppers, chutes etc to automate") |
| D44 | No growing as items | **Babies never grow up while they're items**: not in the Breeder, not in a chest, vault, package or any other storage. A Baby Villager item stays a newborn until it's let out into the world (or, later, put in the raising block, D17) | user, 2026-12-11 ("babies do not grow up in the breeder or in an item store") |
| D45 | Celebration | **"Hearts and cheers"** at a birth: a burst of heart particles, and the parents hop and cheer (vanilla villager celebrate sound) as the swaddled baby pops into the wicker basket at the front | user, 2026-12-11 (art round) |
| D46 | Animations | The room is animated: **day idle, breeding, birth, going to sleep, sleeping and waking up** (choreography in the brief). Breeding follows vanilla: once a birth is ready (D22), the parents court for **275 ticks** (about 14 s) under hearts, then the birth happens. The renderer plays every phase from synced state, so late arrivals see the right moment | user, 2026-12-11 ("The inside should have animations for sleeping, breeding, birth and waking up"); courtship length from vanilla |
| D47 | Dusk in courtship | **Called off, as vanilla**: if the parents go to bed mid-courtship there's no baby and nothing is spent; they court again at dawn | user, 2026-12-11 (OQ3) |
| D48 | Sounds | **Vanilla villager sounds only**: no new sounds and no sound pass. The parents make vanilla villager noises (their ambient mutters while awake, the celebrate sound at a birth), nothing while asleep, and the box adds no running hum | user, 2026-12-12 ("just vanilla villager noises, we don't need a sound pass") |
| D35 | Breaking | Drops the Breeder, both parents in their Capture Bottles, the food and the waiting babies. Taking a parent out in the screen gives it back as it went in; with fewer than two parents it stops | derived from the family rules (pens D29-style) and D21 |

## Open Questions

None. Every decision is made.

Parked by the user for its own spec: the **raising block** that turns Baby Villagers into Villagers (D17). It is the **Villager Nursery**, specced 2026-12-12 in [villager-nursery.md](villager-nursery.md).

## Core Loop

1. Catch two adult villagers in Capture Bottles and put both bottles into a Villager Breeder.
2. Feed it Bread, Carrots, Potatoes or Beetroots, and turn the shaft in its back.
3. With vanilla's 5-minute cooldown between births, it uses 24 food points and puts out one **Baby Villager** item (either parent's biome type), about twice a Minecraft day. At night the parents sleep and no baby is born. Nothing speeds it up.
4. Hoppers, chutes, funnels, belts, packages and trains take the babies wherever they're needed. They don't grow up on the way; a player lets them out.
5. Let out, a baby grows up in 20 minutes and takes a workstation: a new villager for a trading hall, a Trade Bot or the raising block.

## Behaviour / Rules

1. **Parents in.** A Capture Bottle holding an adult villager (any job, nitwits too), or a jobless adult Villager item (D40), is used on the Breeder, by hand or by automation into the parent slots. Each comes back out the way it went in. It's refused with a hint if it holds a baby, a wandering trader or a zombie villager, or if both parent slots are full (D21).
2. **Food.** Bread (4 points), Carrots, Potatoes and Beetroots (1 point each) go in by hand or automation on any face but the back. Food is counted in points; a birth needs 24 (D11).
3. **Running.** With two parents inside and the chunk loaded, the 6,000-tick cooldown counts down, day or night, powered or not (D22). Once it's over, a birth happens on the first tick that the shaft turns (any speed, not overstressed), there are 24 food points, the output has room, and the parents are awake (day clock 10 to 12,000, D38, D39); then the cooldown starts again (D25, D36). Nothing changes the cooldown (D30). Stress is 256 SU while running or asleep and 0 otherwise (D23, D37).
4. **Breeding and birth.** When a birth is ready (rule 3), the parents court for 275 ticks under hearts (D46). Then it uses 24 food points and puts one Baby Villager item into the output: a fresh baby (D28) of either parent's type, 50/50 (D26), with hearts and cheers (D45). The cooldown starts again from the birth.
5. **Output.** 6 slots, one baby each, emptied by hoppers, chutes, funnels and arms from any face but the back, or taken from the screen. When full, it waits (D25); babies are never thrown out.
6. **Items.** Baby Villager and Villager items stack to 1 and show their type in the tooltip ("Baby Villager · Taiga"). Used on a block by a player, they let out a fresh villager there (D27); Deployers and Dispensers do nothing with them (D43). As items they never grow up (D44). The Capture Bottle never makes or takes these items (D20).
7. **Screen** (right-click, D42). Two parent slots, food slots with a food-points gauge, a cooldown gauge, and the output. Quick-move buttons and the mouse wheel work on the output (D3).
8. **Breaking** (D35), **unloaded and moving** (D31): as decided. A sword does nothing (D29).

## Progression

**Early–mid.** Needs Andesite Casing (the first Create step), two Beds, a Hay Bale and a Bell (found in villages or bought from an Armorer, Weaponsmith or Toolsmith), plus a copper nugget per Capture Bottle and two villagers from a village. A food farm feeds it (an Auto Harvester and a Mechanical Mixer or furnace for bread, or raw carrots and potatoes).

It unlocks a steady supply of new villagers for trading halls, and with them the Trade Bot (mid–late) and Trade Master (late), which trade only with seated villagers. Later, the raising block takes its babies as input.

## Balance

| Setup | Babies per hour | Food per hour | Upkeep |
|---|---|---|---|
| Breeder | 6 (2 per Minecraft day) | 36 Bread or 144 Carrots/Potatoes | 256 SU |

Averages over day and night. A day goes: a birth at dawn (the cooldown ran out overnight), another 5 minutes later, then the next cooldown ends just as they go to bed (D22, D36). Nothing speeds it up (D30), so more babies means more Breeders.

- **Against vanilla:** a vanilla breeder (two villagers, beds, a farmer or dropped food) runs at about the same pace per pair, also only by day, and costs the same food. The Breeder's value is space, safety and automation: the babies come out as items, not loose mobs (D6).
- **Exploits checked:**
  - *Duplicating a good villager:* parents are never copied (D28), and come back out unchanged (D21).
  - *Breaking mid-birth:* a birth happens all at once, with its food used on the same tick, so breaking can't give a free baby or free food.
  - *Iron golems:* parents inside aren't entities and count for no village, so the Breeder spawns no golems. Babies let out in the world join villages and can feed a vanilla golem farm, as vanilla breeders do.
  - *Curing discounts and raids:* unchanged vanilla, outside the Breeder.
  - *Server lag:* babies wait as items, never as entities (D7), so a stalled line can't flood a chunk with villagers.
- **Overpowered check:** it doesn't beat a big vanilla breeder with many pairs; it only makes villagers easy to ship.
- **Useless check:** nothing in Create makes villagers or moves them as items, and the Capture Bottle moves only one at a time.

## Create Integration

| System | Interaction | Notes |
|---|---|---|
| Shafts and gears | Yes | Shaft into the back only; 256 SU fixed at any speed, asleep too (D10, D23, D37) |
| Hoppers, belts, depots, funnels, chutes | Yes | Food and parents in, babies out, on every face but the back (D43) |
| Vaults, chests | Yes | Babies are ordinary items (stack 1) |
| Logistics and packages (Create 6) | Yes | Baby and Villager items ride in packages and frogports like any item |
| Trains and elevators | Yes, as cargo | Ship babies to a far trading hall |
| Deployers | Inserting only | Can put food, Capture Bottles and Villager items in; do nothing with babies on a block (D43) |
| Mechanical arms | Yes | Move food, bottles and babies like any item |
| Dispensers | No | Do nothing with Baby or Villager items (D43) |
| Contraptions | Rides, doesn't work | Contents kept (D31) |
| Comparators, Display Links | Yes | Output fullness 0–15; babies waiting and status (D33) |
| Engineer's Goggles | Yes | Parents, status, cooldown, food points (D33) |
| Ponder | Yes | One scene (D34) |
| Seats, Trade Bot, Trade Master | Indirect | Babies grow into the seated villagers they trade with |
| Cuckoo Clock | No | Parents don't trade or restock inside |

## Technical Notes

- **Classes:** a `VillagerBreederBlock` (kinetic, facing, back shaft) and block entity, sharing the pens' helpers (`FixedStress`, `TrayItems`, the output and food handlers, the GUI kit and quick-move menu). Two new items, `baby_villager` and `villager` (stack size 1), with a `VillagerType` data component; a Dispenser behaviour that only clicks and keeps the item (without one, a Dispenser would throw it out), and the use is refused for fake players, so Deployers do nothing (D43). The items hold no age: a baby is let out as a newborn (D44).
- **Capture Bottle:** `AnimalCapture` widens from `Animal` to also accept `Villager` (adults and babies, D12, D20), but not `WanderingTrader` or `ZombieVillager`. The bottle keeps the full NBT as it already does.
- **Sleep:** awake when `level.getDayTime() % 24000` is from 10 to 12,000 (vanilla `Schedule.VILLAGER_DEFAULT`); derived dimensions return the Overworld's day time, which gives D39 for free. The asleep state is synced for the renderer.
- **Saving:** both parents' bottle stacks, food slots and the eaten-ahead food credit, each parent's own cooldown ticks, the courtship, the asleep state, output.
- **Cooldown per parent (as built):** the cooldown belongs to each parent, as a vanilla villager's age does. A parent taken out (or dropped when the Breeder breaks) carries what's left of it: written back into the bottle's `Age`, or into a Villager item's `breeding_wait` component. Swapping parents or re-placing the Breeder never skips a cooldown; a fresh pair breeds at once, as in vanilla.
- **Sync:** only each parent's `VillagerData` (type, job, level) goes to clients, never the whole bottle, plus the cooldowns, courtship, sleep and birth times for the renderer, goggles and screen.
- **Config (`CMConfig`, server):** `breederStress` 256, `breederFoodPerBaby` 24. Food values per item are data-driven by a data map alone (`data_maps/item/villager_breeder_food.json`: Bread 4, Carrot, Potato, Beetroot 1); any item in it is food, so no item tag is needed. No cooldown key: it's vanilla's 6,000 ticks (D30).
- **Data:** recipe, loot table, lang (names, tooltips, goggles, subtitles), the advancement, Ponder scene, item tags, JEI info.
- **No enchantments:** the Breeder is in none of the `enchantable/*` tags, so Fruitful and the rest never fit it (D30); a game test checks every registered enchantment.
- **Tests (game tests):** a birth uses exactly 24 points (mixed foods); no birth when full, unfed, stopped or asleep, while the cooldown keeps counting; a cooldown ended at night gives a birth at dawn; refuses babies, Baby Villager items, wandering traders and zombie villagers as parents; a Villager item parent comes back as the item; the baby's type is one of the parents'; parents come back unchanged; breaking drops both bottles, the food and the babies; an anvil refuses Fruitful; 256 SU kept while asleep; in the Nether it follows the Overworld's clock; a Dispenser and a Deployer do nothing with a baby item; a baby item doesn't age in a chest; a hopper takes babies out; right-click opens the screen; config defaults.

# ONE MINUTE UNDERSTANDING

The Villager Breeder is a Create box that breeds villagers. Put two bottled villagers in, feed it bread or vegetables, and turn a shaft in its back. With vanilla's 5-minute breeding cooldown it puts out one **Baby Villager item** about twice a Minecraft day (the parents sleep at night, and nothing speeds it up), with no job and either parent's biome look. Babies are items, so belts, funnels, packages and trains move them. They don't grow up as items; a player lets them out, and they grow up in 20 minutes to staff trading halls for the Trade Bot. A later raising block will turn babies into jobless adult **Villager** items.

# WHAT IT IS
A single-tier, shaft-powered machine that turns food into Baby Villager items, bred from two captured parent villagers. It belongs to the Animal Pen family.

# WHY IT EXISTS
- Trading halls (and the Trade Bot and Trade Master) need a steady supply of villagers.
- Vanilla breeders are fiddly, laggy and hard to automate.
- Villagers as items let Create's logistics ship them anywhere.

# HOW PLAYERS USE IT
- Catch two adult villagers in Capture Bottles; put both in.
- Feed Bread, Carrots, Potatoes or Beetroots (24 food points a baby).
- Turn the shaft in the back (256 SU).
- Right-click to open it like a chest; hoppers and chutes automate it.
- Let a baby out by using its item on a block.

# HOW IT FITS CREATE
- Rotation in the back; fixed stress at any speed.
- Hoppers, funnels, belts, chutes and arms on every other face.
- Babies ride packages, trains and vaults as items.
- Deployers and Dispensers do nothing with babies; players let them out.
- Goggles, comparator, Display Links and a Ponder scene.

# IMPORTANT RULES
- Two adult parents, any job; no babies, traders or zombie villagers.
- 24 food points per baby; vanilla's 6,000-tick cooldown between births.
- 256 SU fixed while breeding or asleep; 0 when idle.
- Babies are fresh: only the type comes from the parents.
- A baby takes either parent's type, 50/50.
- Baby and Villager items don't stack.
- The Capture Bottle never makes or takes the new items.
- Full output or no food: the birth waits; the cooldown keeps counting.
- Nothing speeds it up: no Fruitful, no faster shaft.
- A sword does nothing.

# EDGE CASES
- Broken: drops itself, both parents in bottles, the food and the babies.
- Unloaded: nothing breeds and there's no catch-up.
- On a contraption: rides along without working.
- Parents inside spawn no golems and can't be raided.
- A baby item in lava or despawned is lost (D41).
- Taking a parent out stops it until there are two again.
- Parents keep their trades and come back unchanged.
- Night: the parents sleep and it pauses (vanilla hours, Overworld clock everywhere).
- An adult Villager item can be a parent; it comes back as the item (D40).
- A baby left in a chest for days is still a newborn.

# DEVELOPMENT CHECKLIST
- [x] `VillagerBreederBlock` + block entity (kinetic, facing, back-only shaft, fixed 256 SU)
- [x] Parent slots taking Capture Bottles with adult villagers and Villager items; refusal hints
- [x] Food in points (data map for food values), 2 slots
- [x] Vanilla 6,000-tick cooldown, counting always; birth gated on awake, food, room, rotation (D22, D25, D36–D39)
- [x] Birth: fresh baby, type 50/50 from the parents, sound and hearts
- [x] Output of 6 single slots; item handler on every face but the back
- [x] `baby_villager` and `villager` items (stack size 1, type component, tooltip)
- [x] Letting out by a player's use only; Deployer and Dispenser refused; no ageing as items
- [x] `AnimalCapture` accepts villagers (not traders or zombie villagers)
- [x] Renderer: two parents drawn inside (standing by day, lying in bunks at night), babies waiting in the wicker basket, the lantern lit at night (see the brief)
- [x] Right-click screen (GUI kit, quick moves) and menu; 6 output slots
- [x] Goggles, comparator, Display Link source
- [x] Saving and sync of every field
- [x] Config keys in `CMConfig`
- [x] Recipe, loot table, tags, lang, subtitles
- [x] No enchantment fits the Breeder (it is in no `enchantable/*` tag; a game test checks every enchantment)
- [x] Ponder scene; JEI info; "Baby Boom" advancement
- [x] Game tests (Technical Notes list)
- [x] Look: voxel-art-director brief → ModelMaker preview → exported (2026-12-12)
- [x] Sounds: vanilla villager events only (D48)

# "IDIOT TEST"
- Two bottled villagers in, babies out.
- Feed bread or veg: 24 food points per baby.
- Shaft in the back, 256 SU, any speed.
- Vanilla 5-minute cooldown; asleep at night; no speed-ups.
- Babies are items: belts, funnels, packages, trains.
- Right-click opens it; hoppers and chutes automate it.
- Babies never grow as items; let out, 20 minutes.
- Biome look comes from a parent.
- Items don't stack; the Capture Bottle stays separate.
- Full or hungry: it waits, nothing lost.

# COMPLETENESS SCORE
Gameplay: 100% · World Integration: 100% · Balance: 95% · Progression: 95% · Automation: 100% · Edge Cases: 100% · **Overall Design Readiness: 95%**

- Gameplay 100%: every rule decided, sleep included.
- World Integration 100%: day, night, dimensions and world edge cases decided (D36–D41).
- Balance 95%: matches vanilla breeders; the night halving to confirm in play-testing.
- Progression 95%: the raising block's place is only sketched until its own spec.
- Automation 100%: every input and output path decided, Villager-item parents included.
- Edge Cases 100%: all decided.
- Overall 95%: set by Balance and Progression; the look is done and the sounds are vanilla (D48).
